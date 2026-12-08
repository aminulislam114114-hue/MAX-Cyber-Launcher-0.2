package com.cyberos.nexuslauncher.ai

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class AIRepository(
  private val context: Context,
  private val aiProvider: AIProvider = GeminiAIProvider()
) {

  private val prefs: SharedPreferences =
    context.getSharedPreferences("cyberos_ai_agent_prefs", Context.MODE_PRIVATE)

  private val _messages = MutableStateFlow<List<AIChatMessage>>(loadChatHistory())
  val messages: StateFlow<List<AIChatMessage>> = _messages.asStateFlow()

  private val _isGenerating = MutableStateFlow(false)
  val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

  private val _selectedLanguage = MutableStateFlow(
    AILanguage.fromCode(prefs.getString("selected_language", AILanguage.AUTO.code) ?: AILanguage.AUTO.code)
  )
  val selectedLanguage: StateFlow<AILanguage> = _selectedLanguage.asStateFlow()

  private val _responseLength = MutableStateFlow(
    AIResponseLength.fromId(prefs.getString("response_length", AIResponseLength.CONCISE.id) ?: AIResponseLength.CONCISE.id)
  )
  val responseLength: StateFlow<AIResponseLength> = _responseLength.asStateFlow()

  private val _enableWebSearch = MutableStateFlow(prefs.getBoolean("enable_web_search", true))
  val enableWebSearch: StateFlow<Boolean> = _enableWebSearch.asStateFlow()

  private val _floatingChatHeadEnabled = MutableStateFlow(prefs.getBoolean("chat_head_enabled", true))
  val floatingChatHeadEnabled: StateFlow<Boolean> = _floatingChatHeadEnabled.asStateFlow()

  private val _chatHeadSizeDp = MutableStateFlow(prefs.getInt("chat_head_size_dp", 54))
  val chatHeadSizeDp: StateFlow<Int> = _chatHeadSizeDp.asStateFlow()

  private val _chatHeadPosX = MutableStateFlow(prefs.getFloat("chat_head_pos_x", 0.92f))
  val chatHeadPosX: StateFlow<Float> = _chatHeadPosX.asStateFlow()

  private val _chatHeadPosY = MutableStateFlow(prefs.getFloat("chat_head_pos_y", 0.35f))
  val chatHeadPosY: StateFlow<Float> = _chatHeadPosY.asStateFlow()

  private val _isFloatingWindowOpen = MutableStateFlow(false)
  val isFloatingWindowOpen: StateFlow<Boolean> = _isFloatingWindowOpen.asStateFlow()

  private val _customApiKey = MutableStateFlow(prefs.getString("custom_gemini_api_key", "") ?: "")
  val customApiKey: StateFlow<String> = _customApiKey.asStateFlow()

  fun setLanguage(lang: AILanguage) {
    _selectedLanguage.value = lang
    prefs.edit().putString("selected_language", lang.code).apply()
  }

  fun setResponseLength(length: AIResponseLength) {
    _responseLength.value = length
    prefs.edit().putString("response_length", length.id).apply()
  }

  fun setEnableWebSearch(enabled: Boolean) {
    _enableWebSearch.value = enabled
    prefs.edit().putBoolean("enable_web_search", enabled).apply()
  }

  fun setFloatingChatHeadEnabled(enabled: Boolean) {
    _floatingChatHeadEnabled.value = enabled
    prefs.edit().putBoolean("chat_head_enabled", enabled).apply()
    if (enabled && _chatHeadPosY.value > 0.72f) {
      _chatHeadPosY.value = 0.35f
      prefs.edit().putFloat("chat_head_pos_y", 0.35f).apply()
    }
  }

  fun setChatHeadSizeDp(sizeDp: Int) {
    val clamped = sizeDp.coerceIn(44, 70)
    _chatHeadSizeDp.value = clamped
    prefs.edit().putInt("chat_head_size_dp", clamped).apply()
  }

  fun updateChatHeadPosition(xPercent: Float, yPercent: Float) {
    val clampedX = xPercent.coerceIn(0.04f, 0.96f)
    val clampedY = yPercent.coerceIn(0.06f, 0.92f)
    _chatHeadPosX.value = clampedX
    _chatHeadPosY.value = clampedY
    prefs.edit()
      .putFloat("chat_head_pos_x", clampedX)
      .putFloat("chat_head_pos_y", clampedY)
      .apply()
  }

  fun setFloatingWindowOpen(open: Boolean) {
    _isFloatingWindowOpen.value = open
  }

  fun toggleFloatingWindow() {
    _isFloatingWindowOpen.value = !_isFloatingWindowOpen.value
  }

  fun setCustomApiKey(key: String) {
    _customApiKey.value = key
    prefs.edit().putString("custom_gemini_api_key", key).apply()
  }

  fun clearChat() {
    _messages.value = emptyList()
    prefs.edit().remove("chat_history_json").apply()
  }

  fun newChat() {
    clearChat()
    // Add polite welcome greeting
    val welcome = if (_selectedLanguage.value == AILanguage.BENGALI) {
      "👋 নমস্কার! আমি আপনার CyberOS Multilingual AI Assistant। যেকোনো প্রশ্ন করুন বা ফোন নিয়ন্ত্রণের নির্দেশ দিন।"
    } else {
      "👋 Hello! I am your CyberOS Multilingual AI Assistant. Ask me anything, or give launcher directives!"
    }
    val welcomeMsg = AIChatMessage(
      id = UUID.randomUUID().toString(),
      role = AIChatRole.ASSISTANT,
      text = welcome,
      timestamp = System.currentTimeMillis()
    )
    _messages.value = listOf(welcomeMsg)
    saveChatHistory(_messages.value)
  }

  fun sendMessage(
    userText: String,
    scope: CoroutineScope,
    deviceContext: AIDeviceContext? = null,
    onExecuteCommand: ((LauncherActionCommand) -> Unit)? = null
  ) {
    if (userText.isBlank() || _isGenerating.value) return

    val userMessage = AIChatMessage(
      id = UUID.randomUUID().toString(),
      role = AIChatRole.USER,
      text = userText.trim(),
      timestamp = System.currentTimeMillis()
    )

    val currentList = _messages.value + userMessage
    _messages.value = currentList
    saveChatHistory(currentList)

    // Prepare assistant placeholder for streaming feel
    val placeholderId = UUID.randomUUID().toString()
    val placeholderMsg = AIChatMessage(
      id = placeholderId,
      role = AIChatRole.ASSISTANT,
      text = "...",
      timestamp = System.currentTimeMillis(),
      isStreaming = true
    )
    _messages.value = currentList + placeholderMsg
    _isGenerating.value = true

    scope.launch(Dispatchers.IO) {
      val result = aiProvider.generateResponse(
        prompt = userText,
        history = currentList,
        language = _selectedLanguage.value,
        responseLength = _responseLength.value,
        enableWebSearch = _enableWebSearch.value,
        deviceContext = deviceContext,
        userApiKey = _customApiKey.value.takeIf { it.isNotBlank() }
      )

      val fullResponse = result.responseText

      // Stream / Typewriter effect for natural cyber presentation
      val streamStep = 18
      for (i in 1..fullResponse.length step streamStep) {
        val partial = fullResponse.take(i)
        _messages.value = _messages.value.map {
          if (it.id == placeholderId) it.copy(text = partial, isStreaming = true) else it
        }
        delay(25)
      }

      val finalMessage = AIChatMessage(
        id = placeholderId,
        role = AIChatRole.ASSISTANT,
        text = fullResponse,
        timestamp = System.currentTimeMillis(),
        isStreaming = false,
        commandAction = result.detectedCommand?.actionType
      )

      _messages.value = _messages.value.map {
        if (it.id == placeholderId) finalMessage else it
      }
      _isGenerating.value = false
      saveChatHistory(_messages.value)

      // Execute detected launcher command if any
      if (result.detectedCommand != null) {
        launch(Dispatchers.Main) {
          onExecuteCommand?.invoke(result.detectedCommand)
        }
      }
    }
  }

  private fun loadChatHistory(): List<AIChatMessage> {
    val jsonStr = prefs.getString("chat_history_json", null)
    if (jsonStr.isNullOrEmpty()) {
      return listOf(
        AIChatMessage(
          id = "welcome",
          role = AIChatRole.ASSISTANT,
          text = "👋 CyberOS AI Assistant-এ স্বাগতম! আমি বহুভাষিক সহায়তা, ডিভাইস অপ্টিমাইজেশন ও কমান্ড কন্ট্রোলে প্রস্তুত।",
          timestamp = System.currentTimeMillis()
        )
      )
    }

    return try {
      val arr = JSONArray(jsonStr)
      val list = mutableListOf<AIChatMessage>()
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        list.add(
          AIChatMessage(
            id = obj.getString("id"),
            role = AIChatRole.valueOf(obj.getString("role")),
            text = obj.getString("text"),
            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
          )
        )
      }
      list
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun saveChatHistory(list: List<AIChatMessage>) {
    try {
      val arr = JSONArray()
      // Keep up to last 40 messages to maintain clean performance
      list.takeLast(40).forEach { msg ->
        val obj = JSONObject().apply {
          put("id", msg.id)
          put("role", msg.role.name)
          put("text", msg.text)
          put("timestamp", msg.timestamp)
        }
        arr.put(obj)
      }
      prefs.edit().putString("chat_history_json", arr.toString()).apply()
    } catch (_: Exception) {}
  }
}
