package com.cyberos.nexuslauncher.max

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.Settings
import com.cyberos.nexuslauncher.security.LockAccessibilityService
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.text.SimpleDateFormat
import java.util.*

// ---------------- Incident log (২০) ----------------
data class Incident(
    val id: String, val ts: Long, val type: String, val severity: Int,
    val what: String, val impact: String, val action: String
)

object IncidentLog {
    private const val FILE = "max_incidents.json"

    @Synchronized fun list(c: Context): List<Incident> {
        val arr = try { JSONArray(Secure.readText(c, FILE) ?: "[]") } catch (_: Exception) { JSONArray() }
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Incident(o.getString("id"), o.optLong("ts"), o.optString("type"), o.optInt("sev"),
                o.optString("what"), o.optString("impact"), o.optString("action"))
        }
    }

    /** ঘটনার লগে কোনো ছবি বা গোপন তথ্য রাখা হয় না — শুধু বর্ণনা */
    @Synchronized fun add(c: Context, type: String, severity: Int, what: String, impact: String, action: String) {
        val l = list(c)
        val arr = JSONArray()
        (listOf(Incident(UUID.randomUUID().toString(), System.currentTimeMillis(), type, severity, what, impact, action)) + l)
            .take(200).forEach {
                arr.put(JSONObject().put("id", it.id).put("ts", it.ts).put("type", it.type).put("sev", it.severity)
                    .put("what", it.what).put("impact", it.impact).put("action", it.action))
            }
        Secure.writeText(c, FILE, arr.toString())
    }

    fun clear(c: Context) { Secure.delete(c, FILE) }

    fun exportText(c: Context): String {
        val f = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val sev = arrayOf("তথ্য", "সতর্কতা", "গুরুতর")
        return list(c).joinToString("\n\n") {
            "[${f.format(Date(it.ts))}] ${sev.getOrElse(it.severity) { "-" }} — ${it.type}\n" +
                "কী ঘটেছে: ${it.what}\nপ্রভাব: ${it.impact}\nপদক্ষেপ: ${it.action}"
        }.ifBlank { "কোনো নিরাপত্তা ঘটনা নেই" }
    }
}

// ---------------- Permission audit ----------------
data class AppRisk(val pkg: String, val label: String, val granted: List<String>, val flags: List<String>, val score: Int)

object PermissionAudit {
    private val DANGEROUS = mapOf(
        "android.permission.RECORD_AUDIO" to "মাইক", "android.permission.CAMERA" to "ক্যামেরা",
        "android.permission.ACCESS_FINE_LOCATION" to "লোকেশন", "android.permission.READ_SMS" to "SMS পড়া",
        "android.permission.RECEIVE_SMS" to "SMS রিসিভ", "android.permission.READ_CONTACTS" to "কনট্যাক্ট",
        "android.permission.READ_CALL_LOG" to "কল লগ", "android.permission.SYSTEM_ALERT_WINDOW" to "অন্য অ্যাপের উপরে দেখানো",
        "android.permission.REQUEST_INSTALL_PACKAGES" to "অ্যাপ ইনস্টল"
    )

    fun accessibilityPackages(c: Context): Set<String> {
        val s = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return emptySet()
        return s.split(":").mapNotNull { it.substringBefore("/").takeIf { p -> p.isNotBlank() } }.toSet()
    }

    fun adminPackages(c: Context): Set<String> {
        val dpm = c.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return emptySet()
        return dpm.activeAdmins?.map { it.packageName }?.toSet() ?: emptySet()
    }

    @Suppress("DEPRECATION")
    fun run(c: Context): List<AppRisk> {
        val pm = c.packageManager
        val acc = accessibilityPackages(c)
        val adm = adminPackages(c)
        val pkgs = try { pm.getInstalledPackages(PackageManager.GET_PERMISSIONS) } catch (_: Exception) { emptyList() }
        return pkgs.filter { (it.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM == 0 }.map { p ->
            val req = p.requestedPermissions ?: emptyArray()
            val fl = p.requestedPermissionsFlags ?: IntArray(0)
            val granted = req.indices.filter { i ->
                (fl.getOrElse(i) { 0 } and android.content.pm.PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
            }.mapNotNull { DANGEROUS[req[it]] }
            val flags = buildList {
                if (p.packageName in acc) add("Accessibility চালু")
                if (p.packageName in adm) add("Device Admin")
            }
            val label = p.applicationInfo?.loadLabel(pm)?.toString() ?: p.packageName
            AppRisk(p.packageName, label, granted, flags, granted.size + flags.size * 4)
        }.filter { it.score > 0 }.sortedByDescending { it.score }
    }

    /** AI-কে দেওয়ার জন্য ছোট সারাংশ (শুধু অ্যাপের নাম ও অনুমতি) */
    fun summary(c: Context, top: Int = 8): String {
        val r = run(c)
        if (r.isEmpty()) return "কোনো ইনস্টল করা অ্যাপে উল্লেখযোগ্য বিপজ্জনক অনুমতি পাওয়া যায়নি।"
        return r.take(top).joinToString("\n") {
            "${it.label}: ${(it.granted + it.flags).joinToString(", ")}"
        } + "\n(মোট ${r.size}টা অ্যাপে বিপজ্জনক অনুমতি আছে)"
    }
}

// ---------------- Link checker ----------------
data class LinkVerdict(val url: String, val level: Int, val reasons: List<String>) // 0 ঠিক, 1 সাবধান, 2 বিপজ্জনক

object LinkChecker {
    private val shorteners = setOf("bit.ly", "tinyurl.com", "t.co", "goo.gl", "is.gd", "cutt.ly", "rb.gy", "shorturl.at", "ow.ly")
    private val badTlds = setOf("zip", "mov", "top", "xyz", "click", "work", "loan", "gq", "tk", "ml", "cf", "ga", "country", "kim")
    private val brands = mapOf(
        "facebook" to "facebook.com", "whatsapp" to "whatsapp.com", "google" to "google.com", "paypal" to "paypal.com",
        "bkash" to "bkash.com", "nagad" to "nagad.com.bd", "amazon" to "amazon.com", "apple" to "apple.com",
        "microsoft" to "microsoft.com", "instagram" to "instagram.com", "netflix" to "netflix.com"
    )
    private val urlRe = Regex("(?i)\\b((?:https?://|www\\.)[^\\s]+)")

    fun extract(text: String): List<String> = urlRe.findAll(text).map { it.value.trimEnd('.', ',', ')', '!') }.toList()

    private fun registrable(host: String): String {
        val p = host.split(".")
        if (p.size <= 2) return host
        val sld = setOf("co", "com", "org", "net", "gov", "ac", "edu")
        return if (p.last().length == 2 && p[p.size - 2] in sld) p.takeLast(3).joinToString(".") else p.takeLast(2).joinToString(".")
    }

    fun check(raw: String): LinkVerdict {
        val reasons = mutableListOf<String>()
        var score = 0
        val url = if (raw.startsWith("http", true)) raw else "http://$raw"
        val host = try { URI(url).host?.lowercase() ?: "" } catch (_: Exception) { "" }
        if (host.isEmpty()) return LinkVerdict(raw, 1, listOf("লিংকটা ঠিকমত পড়া গেল না"))
        if (url.startsWith("http://", true)) { reasons += "এনক্রিপ্টেড (https) নয়"; score += 1 }
        if (Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(host)) { reasons += "ডোমেইনের বদলে IP ঠিকানা"; score += 3 }
        if (host.contains("xn--")) { reasons += "ছদ্মবেশী (punycode) ডোমেইন"; score += 3 }
        if (host in shorteners) { reasons += "ছোট করা লিংক — গন্তব্য লুকানো"; score += 2 }
        if (host.split(".").size >= 5) { reasons += "অস্বাভাবিক বেশি সাবডোমেইন"; score += 2 }
        if (url.contains("@")) { reasons += "লিংকে '@' চিহ্ন (প্রতারণার কৌশল)"; score += 3 }
        if (host.substringAfterLast(".") in badTlds) { reasons += "ঝুঁকিপূর্ণ ডোমেইন শেষাংশ"; score += 2 }
        if (url.substringBefore("?").endsWith(".apk", true)) { reasons += "সরাসরি APK ডাউনলোড"; score += 3 }
        val norm = host.replace('0', 'o').replace('1', 'l').replace('3', 'e').replace('5', 's')
        val reg = registrable(host)
        brands.forEach { (brand, official) ->
            if ((host.contains(brand) || norm.contains(brand)) && reg != official && !reg.endsWith(".$official")) {
                reasons += "'$brand' এর নকল মনে হচ্ছে (আসল: $official)"; score += 4
            }
        }
        val path = url.lowercase().substringAfter(host, "")
        if (listOf("login", "verify", "secure", "update", "bonus", "gift", "prize").any { path.contains(it) } && score > 0) {
            reasons += "লগইন/যাচাই/পুরস্কার ধরনের শব্দ"; score += 1
        }
        val level = when { score >= 4 -> 2; score >= 1 -> 1; else -> 0 }
        return LinkVerdict(raw, level, reasons)
    }

    fun describe(v: LinkVerdict): String {
        val lv = arrayOf("নিরাপদ মনে হচ্ছে (তবে শতভাগ নিশ্চয়তা নয়)", "সাবধান", "বিপজ্জনক হতে পারে")[v.level]
        return "${v.url}\nফল: $lv" + if (v.reasons.isNotEmpty()) "\nকারণ: " + v.reasons.joinToString("; ") else ""
    }
}

// ---------------- Sessions (১৭) ----------------
object SessionRegistry {
    data class Session(val id: String, val label: String, val since: Long, val stop: (() -> Unit)?)
    private val map = LinkedHashMap<String, Session>()

    @Synchronized fun start(id: String, label: String, stop: (() -> Unit)? = null) {
        map[id] = Session(id, label, System.currentTimeMillis(), stop)
    }
    @Synchronized fun end(id: String) { map.remove(id) }
    @Synchronized fun active(): List<Session> = map.values.toList()
    @Synchronized fun stop(id: String) { map[id]?.stop?.invoke(); map.remove(id) }
    @Synchronized fun stopAll() { map.values.toList().forEach { it.stop?.invoke() }; map.clear() }
}

// ---------------- Emergency lock (১৮) ----------------
object EmergencyLock {
    fun isLocked(c: Context) = Secure.prefs(c).getBoolean("emergency", false)

    fun activate(c: Context, reason: String) {
        val app = c.applicationContext ?: c
        Secure.prefs(app).edit().putBoolean("emergency", true).apply()
        TaskManager.stopAll()
        SessionRegistry.stopAll()
        MaxController.emergencyStop()
        WakeWordService.stop(app)
        IncidentLog.add(app, "emergency_lock", 2, "ইমার্জেন্সি লক চালু হয়েছে ($reason)",
            "সব এজেন্ট, অটোমেশন, মাইক, স্ক্রিন শেয়ার ও ওয়েক ওয়ার্ড বন্ধ", "আনলকের জন্য আঙুলের ছাপ/PIN লাগবে")
        if (MaxPrefs.emergencyLocksPhone(app)) LockAccessibilityService.lockScreen()
    }

    /** শুধু AuthGate সফল হলে ডাকুন */
    fun unlock(c: Context) {
        val app = c.applicationContext ?: c
        Secure.prefs(app).edit().putBoolean("emergency", false).apply()
        IncidentLog.add(app, "emergency_unlock", 0, "ইমার্জেন্সি লক খোলা হয়েছে", "MAX আবার স্বাভাবিক", "যাচাইয়ের পর আনলক")
        if (MaxPrefs.wakeWord(app)) WakeWordService.start(app)
    }
}
