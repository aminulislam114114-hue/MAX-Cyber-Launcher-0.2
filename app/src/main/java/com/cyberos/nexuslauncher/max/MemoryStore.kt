package com.cyberos.nexuslauncher.max

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Fact(
    val id: String,
    val text: String,
    val kind: String = "fact",
    val sentToAi: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

data class ChatMsg(
    val role: String,
    val text: String,
    val ts: Long = System.currentTimeMillis(),
    val agentId: String = "assistant",
    val raw: String = ""
)

data class Conversation(
    val id: String,
    val title: String,
    val messages: List<ChatMsg>,
    val saved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/** এনক্রিপ্টেড পারসোনাল মেমরি (তথ্য + কোনটা AI সার্ভিসে গেছে তা ট্র্যাক) */
object MemoryStore {
    private const val FILE = "max_facts.json"

    @Synchronized
    fun facts(c: Context): List<Fact> {
        val raw = Secure.readText(c, FILE) ?: return emptyList()
        val arr = try { JSONArray(raw) } catch (_: Exception) { return emptyList() }
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val text = o.optString("text")
            if (text.isBlank()) return@mapNotNull null
            Fact(
                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                text = text,
                kind = o.optString("kind", "fact"),
                sentToAi = o.optBoolean("sentToAi", false),
                updatedAt = o.optLong("updatedAt", 0L)
            )
        }
    }

    private fun save(c: Context, list: List<Fact>) {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(
                JSONObject()
                    .put("id", f.id)
                    .put("text", f.text)
                    .put("kind", f.kind)
                    .put("sentToAi", f.sentToAi)
                    .put("updatedAt", f.updatedAt)
            )
        }
        Secure.writeText(c, FILE, arr.toString())
    }

    @Synchronized
    fun add(c: Context, text: String, kind: String = "fact"): Boolean {
        if (!MaxPrefs.memoryOn(c)) return false
        val clean = text.trim()
        if (clean.isEmpty()) return false
        if (LeakGuard.scan(clean).findings.isNotEmpty()) return false
        val existing = facts(c)
        if (existing.any { it.text.equals(clean, ignoreCase = true) }) return false
        val now = System.currentTimeMillis()
        val next = listOf(Fact(UUID.randomUUID().toString(), clean, kind, false, now)) + existing
        save(c, next.take(200))
        return true
    }

    @Synchronized
    fun update(c: Context, id: String, newText: String): Boolean {
        val clean = newText.trim()
        if (clean.isEmpty()) return false
        if (LeakGuard.scan(clean).findings.isNotEmpty()) return false
        val now = System.currentTimeMillis()
        val updated = facts(c).map {
            if (it.id == id) it.copy(text = clean, updatedAt = now) else it
        }
        save(c, updated)
        return true
    }

    @Synchronized
    fun delete(c: Context, id: String) {
        save(c, facts(c).filterNot { it.id == id })
    }

    @Synchronized
    fun forget(c: Context, query: String) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return
        val remaining = facts(c).filterNot {
            val t = it.text.lowercase()
            t.contains(q) || q.contains(t)
        }
        save(c, remaining)
    }

    @Synchronized
    fun relevant(c: Context, query: String, limit: Int = 8): List<Fact> {
        if (!MaxPrefs.memoryOn(c)) return emptyList()
        val all = facts(c)
        if (all.isEmpty()) return emptyList()
        val tokens = query.lowercase()
            .split(Regex("\\s+"))
            .map { it.trim(',', '.', '?', '!') }
            .filter { it.length >= 2 }
            .toSet()

        val scored = all.map { f ->
            val lower = f.text.lowercase()
            val hits = tokens.count { lower.contains(it) }
            f to hits
        }
        val matched = scored.filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<Fact, Int>> { it.second }.thenByDescending { it.first.updatedAt })
            .map { it.first }
            .take(limit)

        val picked = matched.ifEmpty { all.take(limit.coerceAtMost(4)) }
        val pickedIds = picked.map { it.id }.toSet()
        save(c, all.map { if (it.id in pickedIds) it.copy(sentToAi = true) else it })
        return picked.map { it.copy(sentToAi = true) }
    }

    @Synchronized
    fun clear(c: Context) {
        Secure.delete(c, FILE)
    }
}

/** এনক্রিপ্টেড কথোপকথন ও সেভ করা চ্যাট */
object ChatStore {
    private const val FILE = "max_chats.json"

    private fun readAll(c: Context): List<Conversation> {
        val raw = Secure.readText(c, FILE) ?: return emptyList()
        val arr = try { JSONArray(raw) } catch (_: Exception) { return emptyList() }
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val msgsArr = o.optJSONArray("msgs") ?: JSONArray()
            val msgs = (0 until msgsArr.length()).mapNotNull { j ->
                val m = msgsArr.optJSONObject(j) ?: return@mapNotNull null
                ChatMsg(
                    role = m.optString("r", "user"),
                    text = m.optString("t"),
                    ts = m.optLong("ts", 0L),
                    agentId = m.optString("ag", "assistant"),
                    raw = m.optString("raw", "")
                )
            }
            Conversation(
                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                title = o.optString("title"),
                messages = msgs,
                saved = o.optBoolean("saved", false),
                createdAt = o.optLong("createdAt", 0L),
                updatedAt = o.optLong("updatedAt", 0L)
            )
        }
    }

    private fun writeAll(c: Context, list: List<Conversation>) {
        val arr = JSONArray()
        list.take(100).forEach { cv ->
            val msgsArr = JSONArray()
            cv.messages.takeLast(300).forEach { m ->
                msgsArr.put(
                    JSONObject()
                        .put("r", m.role)
                        .put("t", m.text)
                        .put("ts", m.ts)
                        .put("ag", m.agentId)
                        .put("raw", m.raw)
                )
            }
            arr.put(
                JSONObject()
                    .put("id", cv.id)
                    .put("title", cv.title)
                    .put("msgs", msgsArr)
                    .put("saved", cv.saved)
                    .put("createdAt", cv.createdAt)
                    .put("updatedAt", cv.updatedAt)
            )
        }
        Secure.writeText(c, FILE, arr.toString())
    }

    @Synchronized
    fun create(c: Context): Conversation {
        val now = System.currentTimeMillis()
        val cv = Conversation(UUID.randomUUID().toString(), "", emptyList(), false, now, now)
        writeAll(c, listOf(cv) + readAll(c))
        return cv
    }

    @Synchronized
    fun append(c: Context, id: String, msg: ChatMsg) {
        val all = readAll(c)
        val idx = all.indexOfFirst { it.id == id }
        if (idx < 0) return
        val cur = all[idx]
        val title = cur.title.ifBlank {
            if (msg.role == "user") msg.text.trim().take(36) else ""
        }
        val updated = cur.copy(
            title = title,
            messages = cur.messages + msg,
            updatedAt = System.currentTimeMillis()
        )
        val next = all.toMutableList().apply { set(idx, updated) }
            .sortedByDescending { it.updatedAt }
        writeAll(c, next)
    }

    @Synchronized
    fun get(c: Context, id: String): Conversation? = readAll(c).firstOrNull { it.id == id }

    @Synchronized
    fun list(c: Context): List<Conversation> = readAll(c).sortedByDescending { it.updatedAt }

    @Synchronized
    fun search(c: Context, query: String): List<Conversation> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return list(c)
        return list(c).filter { cv ->
            cv.title.lowercase().contains(q) || cv.messages.any { it.text.lowercase().contains(q) }
        }
    }

    @Synchronized
    fun setSaved(c: Context, id: String, saved: Boolean) {
        writeAll(c, readAll(c).map { if (it.id == id) it.copy(saved = saved) else it })
    }

    @Synchronized
    fun rename(c: Context, id: String, title: String) {
        writeAll(c, readAll(c).map { if (it.id == id) it.copy(title = title.trim()) else it })
    }

    @Synchronized
    fun delete(c: Context, id: String) {
        writeAll(c, readAll(c).filterNot { it.id == id })
    }

    @Synchronized
    fun clearHistory(c: Context) {
        writeAll(c, readAll(c).filter { it.saved })
    }

    @Synchronized
    fun clearAll(c: Context) {
        Secure.delete(c, FILE)
    }
}
