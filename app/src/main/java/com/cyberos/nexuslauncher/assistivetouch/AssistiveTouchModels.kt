package com.cyberos.nexuslauncher.assistivetouch

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.cyberos.nexuslauncher.ui.theme.NeonCyan

enum class AssistiveTouchAction(
  val id: String,
  val label: String,
  val banglaLabel: String,
  val icon: ImageVector,
  val requiresAccessibility: Boolean = false
) {
  OPEN_MENU("open_menu", "Assistive Menu", "কন্ট্রোল প্যানেল", Icons.Default.Apps, false),
  FLOATING_AI("floating_ai", "Floating AI", "ফ্লোটিং এআই (মেসেঞ্জার স্টাইল)", Icons.Default.AutoAwesome, false),
  AI_ASSISTANT("ai_assistant", "AI Assistant", "এআই অ্যাসিস্ট্যান্ট", Icons.Default.SmartToy, false),
  GAME_BOOSTER("game_booster", "Game Booster", "গেম বুস্টার", Icons.Default.SportsEsports, false),
  RAM_BOOSTER("ram_booster", "RAM Booster", "র‍্যাম বুস্টার", Icons.Default.Speed, false),
  BATTERY("battery", "Battery", "ব্যাটারি স্ট্যাটাস", Icons.Default.BatteryChargingFull, false),
  NETWORK("network", "Network", "নেটওয়ার্ক স্পিড", Icons.Default.Wifi, false),
  BRIGHTNESS("brightness", "Brightness", "উজ্জ্বলতা নিয়ন্ত্রণ", Icons.Default.BrightnessMedium, false),
  VOLUME_UP("volume_up", "Volume Up", "ভলিউম বাড়ান", Icons.Default.VolumeUp, false),
  VOLUME_DOWN("volume_down", "Volume Down", "ভলিউম কমান", Icons.Default.VolumeDown, false),
  SCREENSHOT("screenshot", "Screenshot", "স্ক্রিনশট তুলুন", Icons.Default.CameraAlt, true),
  SCREEN_RECORDER("screen_recorder", "Screen Record", "স্ক্রিন রেকর্ড", Icons.Default.Videocam, false),
  LOCK_SCREEN("lock_screen", "Screen Off / Lock", "স্ক্রিন অফ ও লক", Icons.Default.Lock, true),
  SETTINGS("settings", "Settings", "লঞ্চার সেটিংস", Icons.Default.Settings, false),
  HOME("home", "Home", "হোম স্ক্রিন", Icons.Default.Home, true),
  RECENTS("recents", "Recent Apps", "রিসেন্ট অ্যাপস", Icons.Default.Layers, true),
  APP_DRAWER("app_drawer", "App Drawer", "অ্যাপ ড্রয়ার", Icons.Default.Apps, false),
  BACK("back", "Back", "পিছনে যান", Icons.AutoMirrored.Filled.ArrowBack, true),
  NOTIFICATIONS("notifications", "Notifications", "নোটিফিকেশন প্যানেল", Icons.Default.Notifications, true),
  QUICK_SETTINGS("quick_settings", "Quick Settings", "কুইক সেটিংস", Icons.Default.Tune, true),
  POWER_MENU("power_menu", "Power Menu", "পাওয়ার ডায়ালগ", Icons.Default.PowerSettingsNew, true),
  MUTE("mute", "Mute / Unmute", "মিউট টগল", Icons.Default.VolumeOff, false),
  FLASHLIGHT("flashlight", "Flashlight", "টর্চ লাইট", Icons.Default.FlashlightOn, false),
  SCREEN_ROTATION("screen_rotation", "Auto Rotate", "স্ক্রিন রোটেশন", Icons.Default.ScreenRotation, false),
  MEDIA_PLAY_PAUSE("media_play_pause", "Play / Pause", "মিডিয়া প্লে / পজ", Icons.Default.PlayArrow, false),
  MEDIA_PREVIOUS("media_prev", "Previous Track", "আগের গান", Icons.Default.SkipPrevious, false),
  MEDIA_NEXT("media_next", "Next Track", "পরের গান", Icons.Default.SkipNext, false),
  DEVICE_INFO("device_info", "Device Specs", "ডিভাইস তথ্য", Icons.Default.Info, false);

  companion object {
    fun fromId(id: String): AssistiveTouchAction {
      return entries.find { it.id == id } ?: OPEN_MENU
    }
  }
}

enum class AssistiveTouchGesture(
  val id: String,
  val label: String,
  val banglaLabel: String,
  val defaultAction: AssistiveTouchAction
) {
  SINGLE_TAP("single_tap", "Single Tap", "একবার স্পর্শ", AssistiveTouchAction.OPEN_MENU),
  DOUBLE_TAP("double_tap", "Double Tap", "দুইবার স্পর্শ (দ্রুত লক)", AssistiveTouchAction.LOCK_SCREEN),
  LONG_PRESS("long_press", "Long Press", "দীর্ঘক্ষণ চাপুন", AssistiveTouchAction.POWER_MENU),
  SWIPE_UP("swipe_up", "Swipe Up", "উপরে সোয়াইপ", AssistiveTouchAction.HOME),
  SWIPE_DOWN("swipe_down", "Swipe Down", "নিচে সোয়াইপ", AssistiveTouchAction.NOTIFICATIONS),
  SWIPE_LEFT("swipe_left", "Swipe Left", "বামে সোয়াইপ", AssistiveTouchAction.RECENTS),
  SWIPE_RIGHT("swipe_right", "Swipe Right", "ডানে সোয়াইপ", AssistiveTouchAction.QUICK_SETTINGS);

  companion object {
    fun fromId(id: String): AssistiveTouchGesture? = entries.find { it.id == id }
  }
}

enum class AssistiveButtonShape(
  val id: String,
  val label: String,
  val banglaLabel: String
) {
  CIRCLE("circle", "Circle", "গোলাকার"),
  ROUNDED_SQUARE("rounded_square", "Rounded Square", "কোণ গোল চারকোনা"),
  SQUIRCLE("squircle", "Squircle", "স্মুথ স্কোয়্যার্কল"),
  HEXAGON("hexagon", "Sci-Fi Hexagon", "হেক্সাগন"),
  OCTAGON("octagon", "Cyber Octagon", "অক্টাগন");

  companion object {
    fun fromId(id: String): AssistiveButtonShape = entries.find { it.id == id } ?: CIRCLE
  }
}

enum class AssistiveButtonIcon(
  val id: String,
  val label: String,
  val banglaLabel: String
) {
  DOT_HALO("dot_halo", "Assistive Halo", "ক্লাসিক আইওএস হ্যালো"),
  CYBER_CORE("cyber_core", "Cyber Core", "সাইবার রিঅ্যাক্টর কোর"),
  TARGET_CROSSHAIR("crosshair", "Crosshair", "টার্গেট ক্রসহেয়ার"),
  DIAMOND("diamond", "Quantum Diamond", "কোয়ান্টাম ডায়মন্ড"),
  STAR_ORB("star_orb", "Star Orb", "স্টার অরবিটাল"),
  NEXUS_LOGO("nexus_logo", "Nexus Glyph", "নেক্সাস সাই-ফাই গ্লিফ");

  companion object {
    fun fromId(id: String): AssistiveButtonIcon = entries.find { it.id == id } ?: DOT_HALO
  }
}

enum class AssistivePanelLayout(
  val id: String,
  val label: String,
  val banglaLabel: String,
  val columns: Int
) {
  GRID_3X3("grid_3x3", "Grid 3x3", "৩x৩ গ্রিড প্যানেল", 3),
  GRID_4X3("grid_4x3", "Grid 4x3", "৪x৩ কমপ্যাক্ট গ্রিড", 4),
  CIRCULAR_WHEEL("circular_wheel", "Radial Wheel", "বৃত্তাকার সাইবার হুইল", 0),
  LIST("list", "Clean List", "ভার্টিকাল লিস্ট ভিউ", 1);

  companion object {
    fun fromId(id: String): AssistivePanelLayout = entries.find { it.id == id } ?: GRID_3X3
  }
}

enum class AssistiveAnimationSpeed(
  val id: String,
  val label: String,
  val durationMs: Int
) {
  FAST("fast", "Fast (160ms)", 160),
  NORMAL("normal", "Smooth (280ms)", 280),
  SLOW("slow", "Cinematic (420ms)", 420);

  companion object {
    fun fromId(id: String): AssistiveAnimationSpeed = entries.find { it.id == id } ?: NORMAL
  }
}

enum class AssistiveThemeStyle(
  val id: String,
  val label: String,
  val banglaLabel: String
) {
  DARK("dark", "Dark Cyber", "ডার্ক মোড"),
  LIGHT("light", "Clean Light", "লাইট মোড"),
  GLASS_TRANSPARENT("glass", "Glassmorphism", "স্বচ্ছ গ্লাস ইফেক্ট"),
  ACCENT_NEON("accent", "Neon Accent", "নিয়ন একসেন্ট কালার");

  companion object {
    fun fromId(id: String): AssistiveThemeStyle = entries.find { it.id == id } ?: GLASS_TRANSPARENT
  }
}

data class AssistiveTouchConfig(
  val isEnabled: Boolean = true,
  val buttonSizeDp: Int = 54,
  val buttonOpacity: Float = 0.88f,
  val buttonColor: Color = NeonCyan,
  val buttonShape: AssistiveButtonShape = AssistiveButtonShape.CIRCLE,
  val buttonIcon: AssistiveButtonIcon = AssistiveButtonIcon.DOT_HALO,
  val animationEnabled: Boolean = true,
  val animationSpeed: AssistiveAnimationSpeed = AssistiveAnimationSpeed.NORMAL,
  val posXPercent: Float = 0.88f,
  val posYPercent: Float = 0.55f,
  val panelLayout: AssistivePanelLayout = AssistivePanelLayout.GRID_3X3,
  val themeStyle: AssistiveThemeStyle = AssistiveThemeStyle.GLASS_TRANSPARENT,
  val actionsOrder: List<AssistiveTouchAction> = listOf(
    AssistiveTouchAction.FLOATING_AI,
    AssistiveTouchAction.AI_ASSISTANT,
    AssistiveTouchAction.GAME_BOOSTER,
    AssistiveTouchAction.RAM_BOOSTER,
    AssistiveTouchAction.BATTERY,
    AssistiveTouchAction.NETWORK,
    AssistiveTouchAction.BRIGHTNESS,
    AssistiveTouchAction.VOLUME_UP,
    AssistiveTouchAction.VOLUME_DOWN,
    AssistiveTouchAction.SCREENSHOT,
    AssistiveTouchAction.SCREEN_RECORDER,
    AssistiveTouchAction.LOCK_SCREEN,
    AssistiveTouchAction.SETTINGS,
    AssistiveTouchAction.HOME,
    AssistiveTouchAction.RECENTS,
    AssistiveTouchAction.APP_DRAWER
  ),
  val gestureActionMap: Map<AssistiveTouchGesture, AssistiveTouchAction> = mapOf(
    AssistiveTouchGesture.SINGLE_TAP to AssistiveTouchAction.OPEN_MENU,
    AssistiveTouchGesture.DOUBLE_TAP to AssistiveTouchAction.LOCK_SCREEN,
    AssistiveTouchGesture.LONG_PRESS to AssistiveTouchAction.POWER_MENU,
    AssistiveTouchGesture.SWIPE_UP to AssistiveTouchAction.HOME,
    AssistiveTouchGesture.SWIPE_DOWN to AssistiveTouchAction.NOTIFICATIONS,
    AssistiveTouchGesture.SWIPE_LEFT to AssistiveTouchAction.RECENTS,
    AssistiveTouchGesture.SWIPE_RIGHT to AssistiveTouchAction.QUICK_SETTINGS
  ),
  val favoriteAppPackages: List<String> = listOf(
    "com.google.android.youtube",
    "com.android.chrome",
    "com.google.android.apps.photos",
    "com.google.android.apps.camera"
  )
)
