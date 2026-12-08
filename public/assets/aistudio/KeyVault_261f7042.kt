package com.cyberos.nexuslauncher.max

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class KeyEntry(val key: String, val label: String, val exhaustedUntil: Long, val lastUsed: Long) {
    fun masked(): String = if (key.length <= 8) "••••" else key.take(4) + "••••" + key.takeLast(4)
    fun usable(now: Long = System.currentTimeMillis()) = exhaustedUntil <= now
}

/**
 * প্রতিটা সার্ভিসের জন্য একাধিক key (আপনার নিজের বৈধ key) — এনক্রিপ্টেড।
 * provider: "claude", "gemini", "eleven", "picovoice"
 */
object KeyVault {
    val PROVIDERS = listOf("claude", "gemini", "eleven", "picovoice")

    fun title(p: String) = when (p) {
        "claude" -> "Claude"; "gemini" -> "Gemini"; "eleven" -> "ElevenLabs"; "picovoice" -> "Picovoice (Hey Max)"
        else -> p
    }

    @Synchronized
    fun list(c: Context, p: String): List<KeyEntry> {
        val raw = Secure.prefs(c).getString("keys_$p", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (e: Exception) { JSONArray() }
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            KeyEntry(o.getString("key"), o.optString("label"), o.optLong("ex", 0), o.optLong("used", 0))
        }
    }

    private fun save(c: Context, p: String, l: List<KeyEntry>) {
        val arr = JSONArray()
        l.forEach {
            arr.put(JSONObject().put("key", it.key).put("label", it.label)
                .put("ex", it.exhaustedUntil).put("used", it.lastUsed))
        }
        Secure.prefs(c).edit().putString("keys_$p", arr.toString()).apply()
    }

    @Synchronized fun add(c: Context, p: String, key: String, label: String = "") {
        val k = key.trim()
        if (k.isEmpty()) return
        val l = list(c, p)
        if (l.any { it.key == k }) return
        save(c, p, l + KeyEntry(k, label.ifBlank { "key ${l.size + 1}" }, 0, 0))
    }

    @Synchronized fun remove(c: Context, p: String, index: Int) {
        val l = list(c, p).toMutableList()
        if (index in l.indices) { l.removeAt(index); save(c, p, l) }
    }

    @Synchronized fun usable(c: Context, p: String): List<KeyEntry> = list(c, p).filter { it.usable() }
    fun count(c: Context, p: String) = list(c, p).size

    @Synchronized fun markExhausted(c: Context, p: String, key: String, untilMs: Long) {
        save(c, p, list(c, p).map { if (it.key == key) it.copy(exhaustedUntil = untilMs) else it })
    }

    @Synchronized fun markUsed(c: Context, p: String, key: String) {
        save(c, p, list(c, p).map { if (it.key == key) it.copy(lastUsed = System.currentTimeMillis()) else it })
    }

    @Synchronized fun resetExhausted(c: Context, p: String) {
        save(c, p, list(c, p).map { it.copy(exhaustedUntil = 0) })
    }

    @Synchronized fun clearAll(c: Context) { PROVIDERS.forEach { Secure.prefs(c).edit().remove("keys_$it").apply() } }
}
