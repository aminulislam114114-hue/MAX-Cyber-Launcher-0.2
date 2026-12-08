package com.cyberos.nexuslauncher.ai

enum class AILanguage(
  val code: String,
  val displayName: String,
  val nativeName: String
) {
  AUTO("auto", "Auto Detect", "স্বয়ংক্রিয় সনাক্ত"),
  BENGALI("bn", "বাংলা (Bengali)", "বাংলা"),
  ENGLISH("en", "English", "English"),
  HINDI("hi", "हिन्दी (Hindi)", "हिन्दी"),
  SPANISH("es", "Español (Spanish)", "Español"),
  ARABIC("ar", "العربية (Arabic)", "العربية"),
  FRENCH("fr", "Français (French)", "Français"),
  GERMAN("de", "Deutsch (German)", "Deutsch"),
  JAPANESE("ja", "日本語 (Japanese)", "日本語"),
  CHINESE("zh", "中文 (Chinese)", "中文"),
  RUSSIAN("ru", "Русский (Russian)", "Русский"),
  PORTUGUESE("pt", "Português", "Português"),
  URDU("ur", "اردو (Urdu)", "اردو"),
  INDONESIAN("id", "Bahasa Indonesia", "Indonesia");

  companion object {
    fun fromCode(code: String): AILanguage = entries.find { it.code == code } ?: AUTO
  }
}

enum class AIResponseLength(
  val id: String,
  val label: String,
  val banglaLabel: String
) {
  CONCISE("concise", "Concise (Fast)", "সংক্ষিপ্ত"),
  DETAILED("detailed", "Detailed (In-depth)", "বিস্তারিত");

  companion object {
    fun fromId(id: String): AIResponseLength = entries.find { it.id == id } ?: CONCISE
  }
}

enum class AIChatRole {
  USER,
  ASSISTANT,
  SYSTEM
}

data class AIChatMessage(
  val id: String,
  val role: AIChatRole,
  val text: String,
  val timestamp: Long = System.currentTimeMillis(),
  val isStreaming: Boolean = false,
  val commandAction: LauncherActionType? = null
)

data class AIDeviceContext(
  val ramTotalMb: Long,
  val ramUsedMb: Long,
  val ramAvailMb: Long,
  val ramPercentage: Int,
  val batteryPercent: Int,
  val batteryTempCelsius: Float,
  val isCharging: Boolean,
  val cpuCores: Int,
  val networkType: String,
  val androidVersion: String,
  val deviceModel: String
)

enum class LauncherActionType(
  val id: String,
  val label: String,
  val banglaLabel: String
) {
  OPEN_GAME_BOOSTER("open_game_booster", "Open Game Booster", "গেম বুস্টার খোলা"),
  OPEN_RAM_BOOSTER("open_ram_booster", "Open RAM Booster", "র‍্যাম বুস্টার খোলা"),
  BOOST_RAM("boost_ram", "Boost RAM Memory", "র‍্যাম মেমোরি খালি করা"),
  OPEN_ASSISTIVE_TOUCH("open_assistive_touch", "Open Assistive Touch", "অ্যাসিস্টিভ টাচ দেখানো"),
  OPEN_BRIGHTNESS("open_brightness", "Open Display Settings", "ব্রাইটনেস সেটিংস খোলা"),
  TOGGLE_FLASHLIGHT("toggle_flashlight", "Toggle Flashlight", "টর্চলাইট অন/অফ"),
  LOCK_SCREEN("lock_screen", "Lock Screen", "স্ক্রিন লক করা"),
  OPEN_APP_DRAWER("open_app_drawer", "Open App Drawer", "অ্যাপ ড্রয়ার খোলা"),
  OPEN_SETTINGS("open_settings", "Open Launcher Settings", "সেটিংস খোলা"),
  OPEN_NOTIFICATIONS("open_notifications", "Expand Notifications", "নোটিফিকেশন প্যানেল"),
  OPEN_QUICK_SETTINGS("open_quick_settings", "Expand Quick Settings", "কুইক সেটিংস প্যানেল"),
  ANALYZE_DEVICE_PERFORMANCE("analyze_device", "Analyze Device Health", "ডিভাইস পারফরম্যান্স বিশ্লেষণ")
}

data class LauncherActionCommand(
  val actionType: LauncherActionType,
  val targetParam: String? = null,
  val feedbackMessage: String
)

data class AIResult(
  val success: Boolean,
  val responseText: String,
  val detectedCommand: LauncherActionCommand? = null,
  val errorMessage: String? = null
)
