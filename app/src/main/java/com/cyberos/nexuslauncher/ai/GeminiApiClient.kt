package com.cyberos.nexuslauncher.ai

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Direct REST Client for Gemini API.
 * Uses gemini-3.5-flash for real-time intelligent intent analysis, device command routing,
 * and conversational Cyber AI responses.
 */
object GeminiApiClient {

  private const val TAG = "GeminiApiClient"
  private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent"

  private val client by lazy {
    OkHttpClient.Builder()
      .connectTimeout(30, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .writeTimeout(30, TimeUnit.SECONDS)
      .build()
  }

  fun hasValidApiKey(): Boolean {
    val key = BuildConfig.GEMINI_API_KEY
    return !key.isNullOrBlank() && key != "MY_GEMINI_API_KEY" && key != "null"
  }

  /**
   * Generates a conversational or instruction-following AI response for the user's spoken input.
   */
  suspend fun askGemini(prompt: String, systemPrompt: String): String = withContext(Dispatchers.IO) {
    val apiKey = BuildConfig.GEMINI_API_KEY
    if (!hasValidApiKey()) {
      return@withContext ""
    }

    try {
      val url = "$BASE_URL?key=$apiKey"

      val rootJson = JSONObject().apply {
        // System instruction
        val sysInstruction = JSONObject().apply {
          val partsArray = JSONArray().apply {
            put(JSONObject().apply { put("text", systemPrompt) })
          }
          put("parts", partsArray)
        }
        put("systemInstruction", sysInstruction)

        // Contents
        val contentsArray = JSONArray().apply {
          val userContent = JSONObject().apply {
            val userParts = JSONArray().apply {
              put(JSONObject().apply { put("text", prompt) })
            }
            put("parts", userParts)
          }
          put(userContent)
        }
        put("contents", contentsArray)

        // Generation config
        val genConfig = JSONObject().apply {
          put("temperature", 0.3)
          put("maxOutputTokens", 256)
        }
        put("generationConfig", genConfig)
      }

      val requestBody = rootJson.toString().toRequestBody("application/json".toMediaType())
      val request = Request.Builder()
        .url(url)
        .post(requestBody)
        .build()

      client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          Log.e(TAG, "Gemini API error code: ${response.code}")
          return@withContext ""
        }
        val responseBody = response.body?.string() ?: return@withContext ""
        val responseJson = JSONObject(responseBody)
        val candidates = responseJson.optJSONArray("candidates") ?: return@withContext ""
        if (candidates.length() > 0) {
          val firstCand = candidates.getJSONObject(0)
          val content = firstCand.optJSONObject("content") ?: return@withContext ""
          val parts = content.optJSONArray("parts") ?: return@withContext ""
          if (parts.length() > 0) {
            return@withContext parts.getJSONObject(0).optString("text", "").trim()
          }
        }
      }
    } catch (e: Exception) {
      Log.e(TAG, "Gemini API call failed", e)
    }
    ""
  }
}
