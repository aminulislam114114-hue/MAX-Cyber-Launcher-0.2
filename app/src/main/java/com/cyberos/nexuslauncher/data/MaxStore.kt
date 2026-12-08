package com.cyberos.nexuslauncher.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

sealed class RingSlot {
  data class App(val pkg: String) : RingSlot()
  data class Folder(val id: String, val name: String, val pkgs: List<String>) : RingSlot()
  data class Special(val id: String) : RingSlot()
}

data class Note(val id: String, val text: String, val updated: Long)

/** One place for all MAX launcher data. Compose-observable, saved in SharedPreferences. */
class MaxStore private constructor(ctx: Context) {
  private val app = ctx.applicationContext
  private val sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  // ---------------- simple settings ----------------
  var brightGlow by mutableStateOf(sp.getBoolean("glow", false))
    private set
  var doubleTapLock by mutableStateOf(sp.getBoolean("double_tap_lock", true))
    private set
  var fontId by mutableStateOf(sp.getString("font", "system_mono") ?: "system_mono")
    private set
  var fingerprintLock by mutableStateOf(sp.getBoolean("lock_finger", false))
    private set

  @JvmName("applyBrightGlow")
  fun setBrightGlow(v: Boolean) { brightGlow = v; sp.edit().putBoolean("glow", v).apply() }
  @JvmName("applyDoubleTapLock")
  fun setDoubleTapLock(v: Boolean) { doubleTapLock = v; sp.edit().putBoolean("double_tap_lock", v).apply() }
  fun setFont(id: String) { fontId = id; sp.edit().putString("font", id).apply() }
  @JvmName("applyFingerprintLock")
  fun setFingerprintLock(v: Boolean) { fingerprintLock = v; sp.edit().putBoolean("lock_finger", v).apply() }

  // ---------------- hidden apps ----------------
  val hidden = mutableStateListOf<String>().apply { addAll(sp.getStringSet("hidden", emptySet()).orEmpty()) }
  fun hide(pkg: String) { if (pkg !in hidden) { hidden.add(pkg); sp.edit().putStringSet("hidden", hidden.toSet()).apply() } }
  fun unhide(pkg: String) { hidden.remove(pkg); sp.edit().putStringSet("hidden", hidden.toSet()).apply() }

  // ---------------- custom app names / icons ----------------
  val customNames = mutableStateMapOf<String, String>().apply { putAll(readMap("names")) }
  val iconStamp = mutableStateMapOf<String, Long>()

  fun label(pkg: String, default: String): String = customNames[pkg] ?: default
  fun setName(pkg: String, name: String?) {
    if (name.isNullOrBlank()) customNames.remove(pkg) else customNames[pkg] = name.trim()
    val o = JSONObject(); customNames.forEach { (k, v) -> o.put(k, v) }
    sp.edit().putString("names", o.toString()).apply()
  }

  fun iconFile(pkg: String): File = File(File(app.filesDir, "app_icons").apply { mkdirs() }, "$pkg.png")
  fun saveIcon(pkg: String, bmp: Bitmap) {
    FileOutputStream(iconFile(pkg)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    iconStamp[pkg] = System.currentTimeMillis()
  }

  fun resetIcon(pkg: String) {
    iconFile(pkg).delete()
    iconStamp[pkg] = System.currentTimeMillis()
  }

  // ---------------- orbit ring ----------------
  val ring = mutableStateListOf<RingSlot>().apply { addAll(readRing()) }

  fun seedRingIfEmpty(pkgs: List<String>) {
    if (ring.isEmpty() && pkgs.isNotEmpty()) {
      pkgs.forEach { ring.add(RingSlot.App(it)) }
      saveRing()
    }
  }

  fun addApps(pkgs: List<String>) {
    pkgs.filter { p -> ring.none { it is RingSlot.App && it.pkg == p } }.forEach { ring.add(RingSlot.App(it)) }
    saveRing()
  }

  fun removeApp(pkg: String) { ring.removeAll { it is RingSlot.App && it.pkg == pkg }; saveRing() }
  fun removeSlot(slot: RingSlot) { ring.remove(slot); saveRing() }
  fun clearRing() { ring.clear(); saveRing() }
  fun ensureSpecial(id: String) { if (ring.none { it is RingSlot.Special && it.id == id }) { ring.add(RingSlot.Special(id)); saveRing() } }

  fun createFolder(name: String, pkgs: List<String>) {
    if (pkgs.isEmpty()) return
    ring.removeAll { it is RingSlot.App && it.pkg in pkgs }
    ring.add(RingSlot.Folder(UUID.randomUUID().toString(), name.ifBlank { "FOLDER" }, pkgs))
    saveRing()
  }

  fun removeFromFolder(folderId: String, pkg: String) {
    val i = ring.indexOfFirst { it is RingSlot.Folder && it.id == folderId }
    if (i < 0) return
    val f = ring[i] as RingSlot.Folder
    val left = f.pkgs - pkg
    if (left.isEmpty()) ring.removeAt(i) else ring[i] = f.copy(pkgs = left)
    if (ring.none { it is RingSlot.App && it.pkg == pkg }) ring.add(RingSlot.App(pkg))
    saveRing()
  }

  private fun saveRing() {
    val arr = JSONArray()
    ring.forEach { s ->
      val o = JSONObject()
      when (s) {
        is RingSlot.App -> o.put("t", "app").put("pkg", s.pkg)
        is RingSlot.Folder -> o.put("t", "folder").put("id", s.id).put("name", s.name).put("pkgs", JSONArray(s.pkgs))
        is RingSlot.Special -> o.put("t", "sp").put("id", s.id)
      }
      arr.put(o)
    }
    sp.edit().putString("ring", arr.toString()).apply()
  }

  private fun readRing(): List<RingSlot> = runCatching {
    val arr = JSONArray(sp.getString("ring", "[]"))
    (0 until arr.length()).mapNotNull { i ->
      val o = arr.getJSONObject(i)
      when (o.getString("t")) {
        "app" -> RingSlot.App(o.getString("pkg"))
        "folder" -> {
          val a = o.getJSONArray("pkgs")
          RingSlot.Folder(o.getString("id"), o.getString("name"), (0 until a.length()).map { a.getString(it) })
        }
        "sp" -> RingSlot.Special(o.getString("id"))
        else -> null
      }
    }
  }.getOrDefault(emptyList())

  // ---------------- bottom dock apps ----------------
  val dockApps = mutableStateListOf<String>().apply { addAll(readDockApps()) }
  var hasSeededDock by mutableStateOf(sp.getBoolean("dock_seeded", false))
    private set

  fun seedDockIfEmpty(pkgs: List<String>) {
    if (!hasSeededDock && dockApps.isEmpty() && pkgs.isNotEmpty()) {
      pkgs.distinct().take(5).forEach { dockApps.add(it) }
      hasSeededDock = true
      saveDockApps(markSeeded = true)
    }
  }

  fun addDockApps(pkgs: List<String>) {
    val toAdd = pkgs.filter { it.isNotBlank() && it !in dockApps }
    if (toAdd.isNotEmpty()) {
      dockApps.addAll(toAdd)
      hasSeededDock = true
      saveDockApps(markSeeded = true)
    }
  }

  fun setDockApps(pkgs: List<String>) {
    dockApps.clear()
    dockApps.addAll(pkgs.filter { it.isNotBlank() }.distinct())
    hasSeededDock = true
    saveDockApps(markSeeded = true)
  }

  fun removeDockApp(pkg: String) {
    if (dockApps.remove(pkg)) {
      hasSeededDock = true
      saveDockApps(markSeeded = true)
    }
  }

  private fun saveDockApps(markSeeded: Boolean = true) {
    val arr = JSONArray()
    dockApps.forEach { arr.put(it) }
    val editor = sp.edit().putString("dock_apps", arr.toString())
    if (markSeeded) editor.putBoolean("dock_seeded", true)
    editor.apply()
  }

  private fun readDockApps(): List<String> = runCatching {
    val arr = JSONArray(sp.getString("dock_apps", "[]"))
    (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf { it.isNotBlank() } }
  }.getOrDefault(emptyList())

  // ---------------- app lock ----------------
  val lockedApps = mutableStateListOf<String>().apply { addAll(sp.getStringSet("locked", emptySet()).orEmpty()) }
  var hasPin by mutableStateOf(sp.contains("pin"))
    private set

  fun isLocked(pkg: String) = pkg in lockedApps
  fun lockApp(pkg: String) { if (pkg !in lockedApps) { lockedApps.add(pkg); sp.edit().putStringSet("locked", lockedApps.toSet()).apply() } }
  fun unlockApp(pkg: String) { lockedApps.remove(pkg); sp.edit().putStringSet("locked", lockedApps.toSet()).apply() }

  private fun derive(pin: String, salt: ByteArray): ByteArray =
    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(PBEKeySpec(pin.toCharArray(), salt, 20000, 160)).encoded

  fun setPin(pin: String) {
    val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
    val v = Base64.encodeToString(salt, Base64.NO_WRAP) + ":" + Base64.encodeToString(derive(pin, salt), Base64.NO_WRAP)
    sp.edit().putString("pin", v).apply()
    hasPin = true
  }

  fun checkPin(pin: String): Boolean {
    val parts = sp.getString("pin", null)?.split(":") ?: return false
    if (parts.size != 2) return false
    return derive(pin, Base64.decode(parts[0], Base64.NO_WRAP)).contentEquals(Base64.decode(parts[1], Base64.NO_WRAP))
  }

  // ---------------- hidden notes ----------------
  val notes = mutableStateListOf<Note>().apply { addAll(readNotes()) }
  fun saveNote(id: String?, text: String) {
    val now = System.currentTimeMillis()
    val i = notes.indexOfFirst { it.id == id }
    if (i >= 0) notes[i] = notes[i].copy(text = text, updated = now) else notes.add(0, Note(UUID.randomUUID().toString(), text, now))
    persistNotes()
  }

  fun deleteNote(id: String) { notes.removeAll { it.id == id }; persistNotes() }

  private fun persistNotes() {
    val arr = JSONArray()
    notes.forEach { arr.put(JSONObject().put("id", it.id).put("text", it.text).put("u", it.updated)) }
    sp.edit().putString("notes", arr.toString()).apply()
  }

  private fun readNotes(): List<Note> = runCatching {
    val arr = JSONArray(sp.getString("notes", "[]"))
    (0 until arr.length()).map { val o = arr.getJSONObject(it); Note(o.getString("id"), o.getString("text"), o.optLong("u")) }
  }.getOrDefault(emptyList())

  // ---------------- local name book (dialer) ----------------
  val nameBook = mutableStateMapOf<String, String>().apply { putAll(readMap("namebook")) }
  private fun norm(number: String) = number.filter { it.isDigit() }.takeLast(10)
  fun lookupName(number: String): String? = nameBook[norm(number)]
  fun saveName(number: String, name: String) {
    val k = norm(number); if (k.length < 3 || name.isBlank()) return
    nameBook[k] = name.trim()
    val o = JSONObject(); nameBook.forEach { (a, b) -> o.put(a, b) }
    sp.edit().putString("namebook", o.toString()).apply()
  }

  private fun readMap(key: String): Map<String, String> = runCatching {
    val o = JSONObject(sp.getString(key, "{}") ?: "{}")
    o.keys().asSequence().associateWith { o.getString(it) }
  }.getOrDefault(emptyMap())

  companion object {
    const val PREFS = "max_launcher"
    @Volatile private var instance: MaxStore? = null
    fun get(ctx: Context): MaxStore =
      instance ?: synchronized(this) { instance ?: MaxStore(ctx).also { instance = it } }
  }
}
