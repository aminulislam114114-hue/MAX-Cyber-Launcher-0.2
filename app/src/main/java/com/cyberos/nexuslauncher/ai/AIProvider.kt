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

interface AIProvider {
  suspend fun generateResponse(
    prompt: String,
    history: List<AIChatMessage>,
    language: AILanguage,
    responseLength: AIResponseLength,
    enableWebSearch: Boolean,
    deviceContext: AIDeviceContext?,
    userApiKey: String?
  ): AIResult
}

class GeminiAIProvider : AIProvider {

  companion object {
    private const val TAG = "GeminiAIProvider"
    // Per gemini-api skill instructions: Basic text tasks use gemini-3.5-flash
    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"
  }

  private val client by lazy {
    OkHttpClient.Builder()
      .connectTimeout(25, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .writeTimeout(25, TimeUnit.SECONDS)
      .build()
  }

  override suspend fun generateResponse(
    prompt: String,
    history: List<AIChatMessage>,
    language: AILanguage,
    responseLength: AIResponseLength,
    enableWebSearch: Boolean,
    deviceContext: AIDeviceContext?,
    userApiKey: String?
  ): AIResult = withContext(Dispatchers.IO) {

    // First check if this query is a local system command (e.g. "Game Booster খোলো", "RAM boost করো")
    val localCommand = AICommandHandler.evaluateCommand(prompt, deviceContext)
    if (localCommand != null) {
      return@withContext AIResult(
        success = true,
        responseText = localCommand.feedbackMessage,
        detectedCommand = localCommand
      )
    }

    // Resolve API Key
    val effectiveKey = if (!userApiKey.isNullOrBlank()) {
      userApiKey
    } else {
      BuildConfig.GEMINI_API_KEY
    }

    val isValidKey = !effectiveKey.isNullOrBlank() &&
      effectiveKey != "MY_GEMINI_API_KEY" &&
      effectiveKey != "null"

    if (!isValidKey) {
      // Offline fallback smart response if Gemini API key hasn't been set yet
      val fallback = generateSmartOfflineResponse(prompt, language, deviceContext)
      return@withContext AIResult(
        success = true,
        responseText = fallback
      )
    }

    try {
      val url = "$BASE_URL?key=$effectiveKey"

      // Build System Instructions
      val systemPrompt = buildSystemPrompt(language, responseLength, deviceContext)

      val rootJson = JSONObject().apply {
        // System instruction
        val sysInstruction = JSONObject().apply {
          val partsArray = JSONArray().apply {
            put(JSONObject().apply { put("text", systemPrompt) })
          }
          put("parts", partsArray)
        }
        put("systemInstruction", sysInstruction)

        // Contents (conversation history + current prompt)
        put("contents", buildContentsArray(prompt, history))

        // Search Grounding Tool if enabled for verified dynamic info
        if (enableWebSearch) {
          val toolsArray = JSONArray().apply {
            put(JSONObject().apply {
              put("googleSearch", JSONObject())
            })
          }
          put("tools", toolsArray)
        }

        // Generation Config
        val genConfig = JSONObject().apply {
          put("temperature", 0.35)
          put("maxOutputTokens", if (responseLength == AIResponseLength.CONCISE) 350 else 1024)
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
          val fallback = generateSmartOfflineResponse(prompt, language, deviceContext)
          return@withContext AIResult(
            success = true,
            responseText = fallback,
            errorMessage = "HTTP ${response.code}"
          )
        }

        val responseBody = response.body?.string() ?: ""
        val responseJson = JSONObject(responseBody)
        val candidates = responseJson.optJSONArray("candidates")

        if (candidates != null && candidates.length() > 0) {
          val firstCand = candidates.getJSONObject(0)
          val content = firstCand.optJSONObject("content")
          val parts = content?.optJSONArray("parts")

          if (parts != null && parts.length() > 0) {
            val textBuilder = StringBuilder()
            for (i in 0 until parts.length()) {
              textBuilder.append(parts.getJSONObject(i).optString("text", ""))
            }
            val finalText = textBuilder.toString().trim()
            if (finalText.isNotEmpty()) {
              return@withContext AIResult(
                success = true,
                responseText = finalText
              )
            }
          }
        }
      }
    } catch (e: Exception) {
      Log.e(TAG, "Gemini call exception", e)
    }

    // Graceful smart local response if network request encountered an issue
    val fallback = generateSmartOfflineResponse(prompt, language, deviceContext)
    return@withContext AIResult(
      success = true,
      responseText = fallback
    )
  }

  internal fun buildContentsArray(prompt: String, history: List<AIChatMessage>): JSONArray {
    val trimmedPrompt = prompt.trim()
    val filteredHistory = history
      .filter { it.text.isNotBlank() }
      .let { list ->
        val lastMsg = list.lastOrNull()
        if (trimmedPrompt.isNotEmpty() && lastMsg?.role == AIChatRole.USER && lastMsg.text.trim() == trimmedPrompt) {
          list.dropLast(1)
        } else {
          list
        }
      }
      .takeLast(8)
      .dropWhile { it.role != AIChatRole.USER }

    val contentsArray = JSONArray()
    var lastRole: String? = null
    for (msg in filteredHistory) {
      val role = when (msg.role) {
        AIChatRole.USER -> "user"
        AIChatRole.ASSISTANT -> "model"
        AIChatRole.SYSTEM -> continue
      }
      if (role == lastRole && contentsArray.length() > 0) {
        val prevObj = contentsArray.getJSONObject(contentsArray.length() - 1)
        val prevParts = prevObj.getJSONArray("parts")
        prevParts.put(JSONObject().apply { put("text", msg.text) })
      } else {
        contentsArray.put(JSONObject().apply {
          put("role", role)
          put("parts", JSONArray().apply {
            put(JSONObject().apply { put("text", msg.text) })
          })
        })
        lastRole = role
      }
    }

    val promptText = trimmedPrompt.ifEmpty { prompt }
    if (lastRole == "user" && contentsArray.length() > 0) {
      val prevObj = contentsArray.getJSONObject(contentsArray.length() - 1)
      val prevParts = prevObj.getJSONArray("parts")
      prevParts.put(JSONObject().apply { put("text", promptText) })
    } else {
      contentsArray.put(JSONObject().apply {
        put("role", "user")
        put("parts", JSONArray().apply {
          put(JSONObject().apply { put("text", promptText) })
        })
      })
    }
    return contentsArray
  }

  private fun buildSystemPrompt(
    language: AILanguage,
    length: AIResponseLength,
    deviceContext: AIDeviceContext?
  ): String {
    val langInstruction = when (language) {
      AILanguage.AUTO -> "Detect the user's language automatically and respond fluently in the EXACT SAME language. If the user writes in Bengali (বাংলা), respond in natural, polite and accurate Bengali."
      AILanguage.BENGALI -> "You MUST always respond in Bengali (বাংলা). Use natural, fluent and respectful standard Bengali."
      AILanguage.ENGLISH -> "You MUST always respond in fluent English."
      else -> "You MUST always respond in ${language.displayName} (${language.nativeName})."
    }

    val lengthInstruction = when (length) {
      AIResponseLength.CONCISE -> "Keep your answer concise, direct, helpful, and free of fluff. Prioritize bullet points when listing facts."
      AIResponseLength.DETAILED -> "Provide a comprehensive, well-structured, informative response with detailed explanations."
    }

    val deviceSpecText = if (deviceContext != null) {
      "Device Info: ${deviceContext.deviceModel} (Android ${deviceContext.androidVersion}), RAM: ${deviceContext.ramAvailMb}MB free out of ${deviceContext.ramTotalMb}MB (${deviceContext.ramPercentage}% used), Battery: ${deviceContext.batteryPercent}% (${deviceContext.batteryTempCelsius}°C), Network: ${deviceContext.networkType}."
    } else ""

    return """
      You are the CyberOS Multilingual AI Assistant, built directly into this Android Launcher.
      $langInstruction
      $lengthInstruction
      
      Truthfulness & Accuracy:
      - Always provide accurate, factual, and verified information.
      - If you are uncertain about a fact or live information, state your uncertainty transparently instead of hallucinating.
      
      Launcher & Device Integration:
      - You are deeply connected to CyberOS Launcher (Game Booster, RAM Booster, Assistive Touch, App Drawer, Settings).
      - If the user asks about device health or gaming performance, use the following real telemetry: $deviceSpecText
      - Be polite, intelligent, helpful, and concise.
    """.trimIndent()
  }

  private fun generateSmartOfflineResponse(
    prompt: String,
    language: AILanguage,
    deviceContext: AIDeviceContext?
  ): String {
    val p = prompt.lowercase()
    val isBengali = language == AILanguage.BENGALI || prompt.any { it in '\u0980'..'\u09FF' }

    return if (isBengali) {
      when {
        p.contains("কেমন আছো") || p.contains("কেমন আছেন") ->
          "আমি ভালো আছি! আমি আপনার CyberOS AI অ্যাসিস্ট্যান্ট। কিভাবে আপনাকে সাহায্য করতে পারি?"
        p.contains("তুমি কে") || p.contains("আপনার পরিচয়") ->
          "আমি CyberOS Multilingual AI Agent। আমি যেকোনো প্রশ্নের উত্তর দিতে, ফোন অপ্টিমাইজ করতে এবং Launcher নিয়ন্ত্রণ করতে পারি।"
        p.contains("সাহায্য") || p.contains("কি করতে পারো") ->
          "আমি বহুভাষিক প্রশ্নোত্তর, ফোন অপ্টিমাইজেশন (Game Booster, RAM Boost, Battery চেক), স্ক্রিন লক এবং লঞ্চার নেভিগেশনে সাহায্য করতে পারি।"
        else ->
          "আপনার প্রশ্নটি পেয়েছি: \"$prompt\"।\n\n💡 সম্পূর্ণ লাইভ Gemini AI ক্লাউড উত্তরের জন্য AI Studio Secrets প্যানেলে অথবা সেটিংসে আপনার GEMINI_API_KEY কনফিগার করা আছে কিনা তা নিশ্চিত করুন।"
      }
    } else {
      when {
        p.contains("hello") || p.contains("hi") ->
          "Hello! I am your CyberOS AI Assistant. How can I help you today?"
        p.contains("who are you") ->
          "I am the CyberOS Multilingual AI Agent, integrated directly into your launcher."
        else ->
          "Received your query: \"$prompt\".\n\n💡 For full Gemini AI live answers, make sure your GEMINI_API_KEY is configured in the AI Studio Secrets panel or Settings."
      }
    }
  }
}
