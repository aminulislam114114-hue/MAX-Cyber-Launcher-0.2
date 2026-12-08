package com.cyberos.nexuslauncher.max

import android.content.Context

enum class MaxLang(
    val code: String, val label: String, val sttTag: String, val ttsTag: String,
    val promptName: String, val honorific: String, val preview: String
) {
    BN("bn", "বাংলা", "bn-BD", "bn-BD", "Bengali", "মাস্টার", "আপনার জন্য কি করতে পারি মাস্টার?"),
    EN("en", "English", "en-US", "en-US", "English", "Master", "What can I do for you, Master?"),
    HI("hi", "हिन्दी", "hi-IN", "hi-IN", "Hindi", "मास्टर", "आपके लिए क्या कर सकता हूँ, मास्टर?")
}

enum class MaxMode { ASSISTANT, FRIENDLY }
enum class ModelTier { FAST, BALANCED, SMART }

/**
 * ⚠️ মডেলের নামগুলো সময়ের সাথে বদলায়। কাজ না করলে এখানে বদলান।
 * Claude: docs.claude.com | Gemini: aistudio.google.com | ElevenLabs: elevenlabs.io/docs
 */
object MaxConfig {
    const val CLAUDE_URL = "https://api.anthropic.com/v1/messages"
    val CLAUDE_MODELS = mapOf(
        ModelTier.FAST to "claude-haiku-5-5",
        ModelTier.BALANCED to "claude-sonnet-5-5",
        ModelTier.SMART to "claude-opus-5-5"
    )
    const val GEMINI_BASE = "https://generativelanguage.googleapis.com/v1beta/models/"
    val GEMINI_MODELS = mapOf(
        ModelTier.FAST to "gemini-2.5-flash",
        ModelTier.BALANCED to "gemini-2.5-flash",
        ModelTier.SMART to "gemini-2.5-pro"
    )
    const val ELEVEN_BASE = "https://api.elevenlabs.io/v1/text-to-speech/"
    /** বাংলা সাপোর্ট মডেলভেদে আলাদা — ElevenLabs-এ আগে টেস্ট করুন */
    val ELEVEN_MODELS = listOf("eleven_multilingual_v2", "eleven_v3")

    const val HISTORY_FOR_AI = 14
    const val DEFAULT_COUNTRY_CODE = "880"
    const val WAKE_KEYWORD_ASSET = "hey_max.ppn"

    val DEFAULT_VOICE_IDS = listOf(
        "713Bv3p3NNV0DJn7YgBo", "FmBhnvP58BK0vz65OOj7", "SFOUR4eYVddkydV15p4f",
        "sTuFDs5r9KT8f6JSiJbq", "m8xuPUrPnV7Qel198nAA", "QO2wwSVI9F7DwU5uUXDX",
        "Ms9OTvWb99V6DwRHZn6q", "yj30vwTGJxSHezdAGsv9", "kqVT88a5QfII1HNAEPTJ",
        "hpp4J3VqNfWAUOO0d1Us", "17xaa7Tct3jRPmp2KQ4S"
    )
}

/** সাধারণ (এনক্রিপ্টেড নয়) সেটিংস — গোপন কিছু এখানে নেই */
object MaxPrefs {
    fun sp(c: Context) = (c.applicationContext ?: c).getSharedPreferences("max_prefs", Context.MODE_PRIVATE)
    private fun b(c: Context, k: String, d: Boolean) = sp(c).getBoolean(k, d)
    private fun setB(c: Context, k: String, v: Boolean) { sp(c).edit().putBoolean(k, v).apply() }
    private fun s(c: Context, k: String, d: String) = sp(c).getString(k, d) ?: d
    private fun setS(c: Context, k: String, v: String) { sp(c).edit().putString(k, v).apply() }
    private fun f(c: Context, k: String, d: Float) = sp(c).getFloat(k, d)
    private fun setF(c: Context, k: String, v: Float) { sp(c).edit().putFloat(k, v).apply() }

    fun lang(c: Context): MaxLang = MaxLang.entries.firstOrNull { it.code == s(c, "lang", "bn") } ?: MaxLang.BN
    fun setLang(c: Context, l: MaxLang) = setS(c, "lang", l.code)
    fun listenLang(c: Context): MaxLang = MaxLang.entries.firstOrNull { it.code == s(c, "listen_lang", "bn") } ?: MaxLang.BN
    fun setListenLang(c: Context, l: MaxLang) = setS(c, "listen_lang", l.code)

    fun mode(c: Context): MaxMode = if (s(c, "mode", "assistant") == "friendly") MaxMode.FRIENDLY else MaxMode.ASSISTANT
    fun setMode(c: Context, m: MaxMode) = setS(c, "mode", if (m == MaxMode.FRIENDLY) "friendly" else "assistant")

    fun tier(c: Context): ModelTier = tierOf(s(c, "tier", "BALANCED"))
    fun setTier(c: Context, t: ModelTier) = setS(c, "tier", t.name)
    fun tierOf(name: String): ModelTier = ModelTier.entries.firstOrNull { it.name == name } ?: ModelTier.BALANCED

    fun webSearch(c: Context) = b(c, "web", true)
    fun setWebSearch(c: Context, v: Boolean) = setB(c, "web", v)
    fun providerOrder(c: Context): List<String> =
        s(c, "provider_order", "claude,gemini").split(",").filter { it.isNotBlank() }
    fun setProviderOrder(c: Context, l: List<String>) = setS(c, "provider_order", l.joinToString(","))
    fun notifyFallback(c: Context) = b(c, "notify_fallback", true)
    fun setNotifyFallback(c: Context, v: Boolean) = setB(c, "notify_fallback", v)

    fun wakeWord(c: Context) = b(c, "wake", false)
    fun setWakeWord(c: Context, v: Boolean) = setB(c, "wake", v)
    fun ownerVoiceOnly(c: Context) = b(c, "owner_voice", false)
    fun setOwnerVoiceOnly(c: Context, v: Boolean) = setB(c, "owner_voice", v)
    fun gameMode(c: Context) = b(c, "game_mode", false)
    fun setGameMode(c: Context, v: Boolean) = setB(c, "game_mode", v)
    fun bubbleOn(c: Context) = b(c, "bubble", false)
    fun setBubbleOn(c: Context, v: Boolean) = setB(c, "bubble", v)
    fun bubbleX(c: Context) = sp(c).getInt("bubble_x", 0)
    fun bubbleY(c: Context) = sp(c).getInt("bubble_y", 400)
    fun setBubblePos(c: Context, x: Int, y: Int) { sp(c).edit().putInt("bubble_x", x).putInt("bubble_y", y).apply() }

    fun memoryOn(c: Context) = b(c, "memory_on", true)
    fun setMemoryOn(c: Context, v: Boolean) = setB(c, "memory_on", v)

    fun premiumVoice(c: Context) = b(c, "premium_voice", false)
    fun setPremiumVoice(c: Context, v: Boolean) = setB(c, "premium_voice", v)
    fun voiceId(c: Context) = s(c, "voice_id", "offline")
    fun setVoiceId(c: Context, v: String) = setS(c, "voice_id", v)
    fun elevenModel(c: Context) = s(c, "eleven_model", MaxConfig.ELEVEN_MODELS[0])
    fun setElevenModel(c: Context, v: String) = setS(c, "eleven_model", v)
    fun ttsVoiceName(c: Context) = s(c, "tts_voice_name", "")
    fun setTtsVoiceName(c: Context, v: String) = setS(c, "tts_voice_name", v)
    fun pitch(c: Context) = f(c, "pitch", 0.85f)
    fun setPitch(c: Context, v: Float) = setF(c, "pitch", v)
    fun rate(c: Context) = f(c, "rate", 1.0f)
    fun setRate(c: Context, v: Float) = setF(c, "rate", v)

    /** "mask" = ঢেকে পাঠাও, "block" = পাঠিও না, "off" = বন্ধ */
    fun leakMode(c: Context) = s(c, "leak_mode", "mask")
    fun setLeakMode(c: Context, v: String) = setS(c, "leak_mode", v)

    fun liveSeconds(c: Context) = sp(c).getInt("live_sec", 3)
    fun setLiveSeconds(c: Context, v: Int) { sp(c).edit().putInt("live_sec", v).apply() }
    fun emergencyLocksPhone(c: Context) = b(c, "emergency_lock_phone", false)
    fun setEmergencyLocksPhone(c: Context, v: Boolean) = setB(c, "emergency_lock_phone", v)

    fun agentEnabled(c: Context, id: String) = b(c, "agent_on_$id", true)
    fun setAgentEnabled(c: Context, id: String, v: Boolean) = setB(c, "agent_on_$id", v)
    fun agentTier(c: Context, id: String, default: ModelTier): ModelTier = tierOf(s(c, "agent_tier_$id", default.name))
    fun setAgentTier(c: Context, id: String, t: ModelTier) = setS(c, "agent_tier_$id", t.name)
    fun agentPerm(c: Context, id: String, group: String, default: Boolean) = b(c, "perm_${id}_$group", default)
    fun setAgentPerm(c: Context, id: String, group: String, v: Boolean) = setB(c, "perm_${id}_$group", v)
}
