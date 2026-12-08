package com.cyberos.nexuslauncher.max

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class LlmMessage(val role: String, val text: String, val imageB64: String? = null) // role: user / assistant
data class LlmRequest(
    val system: String, val messages: List<LlmMessage>, val tier: ModelTier,
    val webSearch: Boolean, val maxTokens: Int = 800
)
data class LlmResult(val text: String, val provider: String, val switched: Boolean)

sealed class LlmError(message: String) : Exception(message) {
    class Auth(m: String) : LlmError(m)
    class Quota(m: String, val coolDownMs: Long) : LlmError(m)
    class Transient(m: String) : LlmError(m)
    class ToolUnsupported(m: String) : LlmError(m)
    class NoKeys : LlmError("no keys")
    class Exhausted : LlmError("all keys exhausted")
}

object Http {
    fun post(url: String, headers: Map<String, String>, body: String, readTimeoutMs: Int = 45000): Pair<Int, ByteArray> {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 15000
            conn.readTimeout = readTimeoutMs
            conn.doOutput = true
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            conn.outputStream.use { it.write(body.toByteArray()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)
            return code to bytes
        } finally { conn.disconnect() }
    }
}

private const val MIN = 60_000L
private const val HOUR = 60 * MIN

private object Claude {
    fun call(key: String, req: LlmRequest, web: Boolean): String {
        val msgs = JSONArray()
        req.messages.forEach { m ->
            val content = JSONArray()
            if (m.imageB64 != null) {
                content.put(JSONObject().put("type", "image").put("source",
                    JSONObject().put("type", "base64").put("media_type", "image/jpeg").put("data", m.imageB64)))
            }
            content.put(JSONObject().put("type", "text").put("text", m.text))
            msgs.put(JSONObject().put("role", m.role).put("content", content))
        }
        val body = JSONObject()
            .put("model", MaxConfig.CLAUDE_MODELS[req.tier])
            .put("max_tokens", req.maxTokens)
            .put("system", req.system)
            .put("messages", msgs)
        if (web) {
            body.put("tools", JSONArray().put(JSONObject()
                .put("type", "web_search_20250305").put("name", "web_search").put("max_uses", 3)))
        }
        val (code, bytes) = Http.post(MaxConfig.CLAUDE_URL, mapOf(
            "content-type" to "application/json", "x-api-key" to key, "anthropic-version" to "2023-06-01"
        ), body.toString())
        val text = String(bytes)
        when {
            code in 200..299 -> {
                val arr = JSONObject(text).getJSONArray("content")
                val sb = StringBuilder()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    if (o.optString("type") == "text") sb.append(o.optString("text"))
                }
                return sb.toString()
            }
            code == 401 || code == 403 -> throw LlmError.Auth("claude auth $code")
            code == 402 -> throw LlmError.Quota("claude credit", 24 * HOUR)
            code == 429 -> throw LlmError.Quota("claude rate", 10 * MIN)
            code == 400 && text.contains("credit balance", true) -> throw LlmError.Quota("claude credit", 24 * HOUR)
            code == 400 && web && (text.contains("web_search", true) || text.contains("tool", true)) ->
                throw LlmError.ToolUnsupported("claude tool")
            code >= 500 -> throw LlmError.Transient("claude $code")
            else -> throw LlmError.Transient("claude $code")
        }
    }
}

private object Gemini {
    fun call(key: String, req: LlmRequest, web: Boolean): String {
        val contents = JSONArray()
        req.messages.forEach { m ->
            val parts = JSONArray()
            parts.put(JSONObject().put("text", m.text))
            if (m.imageB64 != null) {
                parts.put(JSONObject().put("inline_data",
                    JSONObject().put("mime_type", "image/jpeg").put("data", m.imageB64)))
            }
            contents.put(JSONObject().put("role", if (m.role == "assistant") "model" else "user").put("parts", parts))
        }
        val body = JSONObject()
            .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", req.system))))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("maxOutputTokens", req.maxTokens))
        if (web) body.put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
        val model = MaxConfig.GEMINI_MODELS[req.tier]
        val (code, bytes) = Http.post("${MaxConfig.GEMINI_BASE}$model:generateContent",
            mapOf("content-type" to "application/json", "x-goog-api-key" to key), body.toString())
        val text = String(bytes)
        when {
            code in 200..299 -> {
                val cands = JSONObject(text).optJSONArray("candidates") ?: throw LlmError.Transient("gemini empty")
                val parts = cands.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts")
                    ?: throw LlmError.Transient("gemini no parts")
                val sb = StringBuilder()
                for (i in 0 until parts.length()) sb.append(parts.getJSONObject(i).optString("text"))
                return sb.toString()
            }
            code == 401 || code == 403 -> throw LlmError.Auth("gemini auth $code")
            code == 400 && (text.contains("API key not valid", true) || text.contains("API_KEY_INVALID")) ->
                throw LlmError.Auth("gemini key")
            code == 429 -> throw LlmError.Quota("gemini rate", 10 * MIN)
            code == 400 && web && (text.contains("google_search", true) || text.contains("tool", true)) ->
                throw LlmError.ToolUnsupported("gemini tool")
            else -> throw LlmError.Transient("gemini $code")
        }
    }
}

/**
 * Claude -> Gemini অটো ফলব্যাক + প্রতিটা সার্ভিসে একাধিক key ঘুরিয়ে ব্যবহার।
 * ক্রেডিট/লিমিট শেষ হলে key কিছুক্ষণের জন্য "বিশ্রামে" যায়, পরে আবার চেষ্টা হয়।
 */
class LlmRouter(private val ctx: Context) {

    suspend fun chat(req: LlmRequest): LlmResult = withContext(Dispatchers.IO) {
        val order = MaxPrefs.providerOrder(ctx).filter { it == "claude" || it == "gemini" }
        var anyKey = false
        var transient: LlmError? = null
        for (prov in order) {
            val keys = KeyVault.usable(ctx, prov)
            if (KeyVault.count(ctx, prov) > 0) anyKey = true
            for (k in keys) {
                try {
                    val text = callWithToolFallback(prov, k.key, req)
                    KeyVault.markUsed(ctx, prov, k.key)
                    return@withContext LlmResult(text, prov, prov != order.first())
                } catch (e: LlmError.Auth) {
                    KeyVault.markExhausted(ctx, prov, k.key, System.currentTimeMillis() + 24 * HOUR)
                } catch (e: LlmError.Quota) {
                    KeyVault.markExhausted(ctx, prov, k.key, System.currentTimeMillis() + e.coolDownMs)
                } catch (e: LlmError.Transient) {
                    transient = e; break // এই সার্ভিসে সমস্যা — পরের সার্ভিসে যাও
                } catch (e: IOException) {
                    transient = LlmError.Transient("network"); break
                }
            }
        }
        when {
            !anyKey -> throw LlmError.NoKeys()
            transient != null -> throw transient
            else -> throw LlmError.Exhausted()
        }
    }

    private fun callWithToolFallback(prov: String, key: String, req: LlmRequest): String {
        fun once(web: Boolean) = if (prov == "claude") Claude.call(key, req, web) else Gemini.call(key, req, web)
        return try { once(req.webSearch) } catch (e: LlmError.ToolUnsupported) { once(false) }
    }

    fun hasAnyKey(): Boolean = MaxPrefs.providerOrder(ctx).any { KeyVault.count(ctx, it) > 0 }
}
