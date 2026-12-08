package com.cyberos.nexuslauncher.settings

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.WarningAmber
import com.cyberos.nexuslauncher.ui.theme.LauncherThemeColors
import com.cyberos.nexuslauncher.ui.theme.ThemeManager
import com.cyberos.nexuslauncher.hud.HackerSoundSynthesizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Color theme palette for the Orbit Ring
 */
enum class OrbitColorTheme(val label: String, val primary: Color, val secondary: Color, val accent: Color) {
  NEON_CYAN("Neon Cyan", NeonCyan, ElectricBlue, NeonMagenta),
  MATRIX_GREEN("Matrix Green", MatrixGreen, Color(0xFF00FF66), NeonCyan),
  CYBER_MAGENTA("Cyber Magenta", NeonMagenta, Color(0xFFFF007F), WarningAmber),
  ELECTRIC_BLUE("Electric Blue", ElectricBlue, NeonCyan, Color(0xFF7000FF)),
  SOLAR_AMBER("Solar Amber", WarningAmber, Color(0xFFFF5722), Color(0xFFFFD700)),
  BLOOD_RED("Crimson Protocol", Color(0xFFFF1744), Color(0xFFFF5252), Color(0xFFFF9100))
}

/**
 * Animation profile for the Orbit Ring rotation
 */
enum class OrbitAnimationSpeed(val label: String, val slowDurationMs: Int, val counterDurationMs: Int, val boostMultiplier: Float) {
  SLOW("Calm Orbit", 90000, 50000, 1.8f),
  DEFAULT("Standard", 60000, 35000, 2.5f),
  FAST("Hyperdrive", 30000, 18000, 3.5f),
  STATIC("Fixed / Locked", Int.MAX_VALUE, Int.MAX_VALUE, 1.0f)
}

/**
 * Intensity levels for the Futuristic Cyber App Opening Animation
 */
enum class CyberLaunchIntensity(
  val label: String,
  val description: String,
  val durationMs: Long,
  val particleCount: Int
) {
  LOW("Low", "Ultra-fast snappy pulse & minimal particles (180ms)", 180L, 8),
  MEDIUM("Medium", "Balanced neon scan, glitch slices & data burst (240ms)", 240L, 16),
  HIGH("High", "Full chromatic glitch, dual radar rings & shockwave (300ms)", 300L, 26)
}

/**
 * UI Glow Level settings:
 * OFF (Default clean, flat, no outer bloom or glare)
 * Low (Subtle, soft indicator)
 * Medium (Moderate)
 * High (Full neon glow)
 */
enum class GlowLevel(
  val label: String,
  val banglaLabel: String,
  val spreadMultiplier: Float,
  val alphaMultiplier: Float
) {
  OFF("OFF", "বন্ধ", 0.0f, 0.0f),
  LOW("Low", "মৃদু", 0.35f, 0.30f),
  MEDIUM("Medium", "স্বাভাবিক", 0.70f, 0.65f),
  HIGH("High", "উজ্জ্বল", 1.0f, 1.0f)
}

/**
 * Color Intensity settings:
 * Low (Default: natural, clean accents, dark background, minimal color flooding)
 * Medium (Balanced)
 * High (Vivid cyber)
 */
enum class ColorIntensity(
  val label: String,
  val banglaLabel: String,
  val saturationFactor: Float
) {
  LOW("Low", "মৃদু (ক্লিন)", 0.60f),
  MEDIUM("Medium", "স্বাভাবিক", 0.85f),
  HIGH("High", "উজ্জ্বল", 1.0f)
}

/**
 * Color mode for the icons inside the Orbit Ring
 */
enum class OrbitIconColorMode(val label: String, val banglaLabel: String) {
  CUSTOM("Custom Neon", "কাস্টম নিয়ন"),
  MATCH_FONT("Match Font", "ফন্ট কালার"),
  MATCH_THEME("Match Theme", "থিম কালার"),
  RAINBOW_CYBER("Multi-Color", "বহুরঙা নিয়ন"),
  CLEAN_WHITE("Clean White", "স্বাভাবিক সাদা")
}

/**
 * Visual design style for the surrounding live color effect around the Orbit Ring
 */
enum class OrbitSurroundEffectStyle(
  val id: String,
  val label: String,
  val banglaLabel: String,
  val description: String
) {
  CHROMA_SWEEP(
    id = "chroma_sweep",
    label = "Chroma Sweep",
    banglaLabel = "ক্রোমা সুইপ",
    description = "Dynamic rotating multi-color chromatic energy arcs & gradient aura"
  ),
  PULSE_HALO(
    id = "pulse_halo",
    label = "Pulse Halo",
    banglaLabel = "পালসিং নিয়ন আভা",
    description = "Breathing, rhythmic luminous neon halo surrounding the orbit"
  ),
  TECH_CIRCUIT(
    id = "tech_circuit",
    label = "Tech Circuit",
    banglaLabel = "টেক সার্কিট ও আর্স",
    description = "Dual counter-rotating segmented dashed rings with cyber tech nodes"
  ),
  RADAR_SONAR(
    id = "radar_sonar",
    label = "Radar Sonar",
    banglaLabel = "রাডার সোনার স্ক্যান",
    description = "High-tech rotating radar beam with angular sonar energy sweep"
  ),
  QUANTUM_FLARE(
    id = "quantum_flare",
    label = "Quantum Flare",
    banglaLabel = "কোয়ান্টাম ফ্লেয়ার",
    description = "Multi-layer cosmic gradient ring with shimmering star-flare accents"
  ),
  MINIMAL_CLEAN(
    id = "minimal_clean",
    label = "Minimal Precision",
    banglaLabel = "মিনিমাল সূক্ষ্ম রিং",
    description = "Refined ultra-thin precision sci-fi rings without heavy bloom"
  )
}

/**
 * Motion mode for the surrounding effect: Live animated vs Static (non-live)
 */
enum class OrbitSurroundMotionMode(
  val id: String,
  val label: String,
  val banglaLabel: String,
  val description: String
) {
  LIVE(
    id = "live",
    label = "Live Animated",
    banglaLabel = "লাইভ (অ্যানিমেটেড)",
    description = "Dynamic continuous rotation, breathing pulses & flowing chromatic sweeps"
  ),
  STATIC(
    id = "static",
    label = "Static (Non-Live)",
    banglaLabel = "লাইভ ছাড়া (স্থির)",
    description = "Steady, calm, fixed glow without constant movement or spin"
  )
}

/**
 * Color mode for the surrounding Orbit Ring effect
 */
enum class OrbitSurroundColorMode(
  val id: String,
  val label: String,
  val banglaLabel: String
) {
  CUSTOM(
    id = "custom",
    label = "Custom Color",
    banglaLabel = "কাস্টম কালার"
  ),
  MATCH_THEME(
    id = "match_theme",
    label = "Match Theme",
    banglaLabel = "থিম কালার"
  ),
  MATCH_FONT(
    id = "match_font",
    label = "Match Font",
    banglaLabel = "ফন্ট কালার"
  ),
  CYBER_SPECTRUM(
    id = "cyber_spectrum",
    label = "Cyber Spectrum",
    banglaLabel = "বহুরঙা সাইবার"
  )
}

/**
 * Animation Style options for Hacker Transitions
 */
enum class HackerAnimationStyle(
  val id: String,
  val label: String,
  val banglaLabel: String,
  val description: String
) {
  ANIMATION_1(
    id = "anim_1",
    label = "Animation No. 1 (Preferred)",
    banglaLabel = "অ্যানিমেশন ১ (প্রস্তাবিত)",
    description = "Predominantly black aesthetic, thin cyan circuit lines, digital particle sparks, radar sweep & micro-glitches"
  ),
  CIRCUIT_MATRIX(
    id = "circuit_matrix",
    label = "Circuit Matrix",
    banglaLabel = "সার্কিট ম্যাট্রিক্স",
    description = "Geometric matrix grid nodes with linear scan pulse"
  )
}

/**
 * Animation Speed options for Hacker Transitions
 */
enum class HackerAnimSpeed(
  val label: String,
  val banglaLabel: String,
  val durationMs: Long,
  val speedMultiplier: Float
) {
  SLOW("Slow", "ধীর", 800L, 0.70f),
  NORMAL("Normal", "স্বাভাবিক", 520L, 1.0f),
  FAST("Fast", "দ্রুত", 320L, 1.6f)
}

/**
 * Animation Intensity options for Hacker Transitions
 */
enum class HackerAnimIntensity(
  val label: String,
  val banglaLabel: String,
  val particleCount: Int,
  val lineAlphaMultiplier: Float,
  val strokeMultiplier: Float
) {
  SUBTLE("Subtle", "মৃদু", 10, 0.50f, 0.8f),
  BALANCED("Balanced", "স্বাভাবিক", 22, 0.75f, 1.0f),
  STRONG("Strong", "উজ্জ্বল", 36, 1.0f, 1.35f)
}

/**
 * Glow intensity for Hacker Transitions
 */
enum class HackerGlowIntensity(
  val label: String,
  val banglaLabel: String,
  val glowAlpha: Float,
  val blurSpread: Float
) {
  MINIMAL("Minimal (Clean)", "ন্যূনতম (ক্লিন)", 0.15f, 2f),
  LOW("Low", "মৃদু", 0.35f, 4f),
  MODERATE("Moderate", "স্বাভাবিক", 0.65f, 7f)
}

enum class AppLaunchSoundEffect(
  val label: String,
  val banglaLabel: String,
  val description: String
) {
  CYBER_WARP("Cyber Warp", "সাইবার ওয়ার্প", "Dual glitch chirp + plasma warp sweep"),
  QUANTUM_CHIME("Quantum Chime", "কোয়ান্টাম চাইম", "Resonant crystalline harmonic bell chime"),
  STEALTH_TAP("Stealth Soft", "স্টেলথ সফট", "Subtle low-frequency minimal launch pulse"),
  MATRIX_BLIP("Matrix Telemetry", "ম্যাট্রিক্স বিপ", "Fast hacker terminal packet data burst")
}

enum class HackerTransitionSoundEffect(
  val label: String,
  val banglaLabel: String,
  val description: String
) {
  QUANTUM_SCAN("Quantum Scan", "কোয়ান্টাম স্ক্যান", "Contracting sweep + rising lock resonance"),
  SONAR_PING("Radar Sonar", "রাডার সোনার", "Focused cyber sonar ping & digital echo"),
  TURBINE_SURGE("Turbine Surge", "টার্বাইন সার্জ", "Harmonic power-up frequency surge"),
  SOFT_WHOOSH("Soft Air", "সফট হুশ", "Gentle muted transition air sweep")
}

enum class DialerSoundEffect(
  val label: String,
  val banglaLabel: String,
  val description: String
) {
  DTMF_CLASSIC("Classic DTMF", "ক্লাসিক ডিটিএমএফ", "Standard telephone keypad tones"),
  CYBER_SYNTH("Cyber Synth", "সাইবার সিন্থ", "Futuristic harmonic keypad blips"),
  SOFT_TICK("Minimal Tick", "মিনিমাল টিক", "Crisp soft mechanical keypad click")
}

/**
 * Preferences model for Nexus Orbit Launcher
 */
data class LauncherPreferences(
  val ringScale: Float = 1.0f,            // 0.75f (compact) to 1.45f (expanded display-cover)
  val appIconScale: Float = 1.0f,         // 0.60f (small) to 1.65f (large)
  val showOrbitAppNames: Boolean = true,  // Show/hide app labels underneath Orbit Ring apps
  val colorTheme: OrbitColorTheme = OrbitColorTheme.NEON_CYAN,
  val animationSpeed: OrbitAnimationSpeed = OrbitAnimationSpeed.DEFAULT,
  val showOrbitTicks: Boolean = false,
  val enableHudScanner: Boolean = false,
  val hapticFeedbackEnabled: Boolean = true,
  val showWeatherBatteryHud: Boolean = true,
  val cyberLaunchAnimEnabled: Boolean = true,
  val cyberLaunchIntensity: CyberLaunchIntensity = CyberLaunchIntensity.MEDIUM,
  val cyberLaunchSoundEnabled: Boolean = true,
  val cyberLaunchHapticEnabled: Boolean = true,
  val brightEffectEnabled: Boolean = false,             // Master Bright Glow Effect ON/OFF (Default: OFF / Clean)
  val glowLevel: GlowLevel = GlowLevel.OFF,             // Default: OFF (clean & normal visual style)
  val colorIntensity: ColorIntensity = ColorIntensity.LOW, // Default: Low (natural clean accents)
  val textGlowEnabled: Boolean = false,                // Bright glow effect ON/OFF
  val textGlowIntensity: Float = 4f,                  // Glow blur radius
  val orbitIconColorMode: OrbitIconColorMode = OrbitIconColorMode.CUSTOM,
  val orbitIconNeonColor: Color = NeonCyan,
  val orbitIconInnerGlowEnabled: Boolean = true,
  val surroundEffectEnabled: Boolean = false,
  val surroundEffectStyle: OrbitSurroundEffectStyle = OrbitSurroundEffectStyle.MINIMAL_CLEAN,
  val surroundMotionMode: OrbitSurroundMotionMode = OrbitSurroundMotionMode.LIVE,
  val surroundColorMode: OrbitSurroundColorMode = OrbitSurroundColorMode.CUSTOM,
  val surroundCustomColor: Color = NeonCyan,
  val hackerAnimEnabled: Boolean = true,
  val hackerAnimationStyle: HackerAnimationStyle = HackerAnimationStyle.ANIMATION_1,
  val hackerAnimSpeed: HackerAnimSpeed = HackerAnimSpeed.NORMAL,
  val hackerAnimIntensity: HackerAnimIntensity = HackerAnimIntensity.BALANCED,
  val hackerPrimaryColor: Color = NeonCyan,
  val hackerGlowIntensity: HackerGlowIntensity = HackerGlowIntensity.MINIMAL,
  val orbitZoomTransitionEnabled: Boolean = true,
  val homeWallpaperCode: String = "0",
  val homeWallpaperOpacity: Float = 0.88f,
  val soundEffectsEnabled: Boolean = true,
  val soundEffectsVolume: Float = 0.80f,
  val appLaunchSoundEffect: AppLaunchSoundEffect = AppLaunchSoundEffect.CYBER_WARP,
  val hackerTransitionSoundEnabled: Boolean = true,
  val hackerTransitionSoundEffect: HackerTransitionSoundEffect = HackerTransitionSoundEffect.QUANTUM_SCAN,
  val hudActionSoundEnabled: Boolean = true,
  val dialerSoundEnabled: Boolean = true,
  val dialerSoundVolume: Float = 0.70f,
  val dialerSoundEffect: DialerSoundEffect = DialerSoundEffect.DTMF_CLASSIC
) {
  val isBrightGlowActive: Boolean
    get() = brightEffectEnabled && (glowLevel != GlowLevel.OFF)
}

class LauncherSettingsRepository(context: Context) {
  private val prefs = context.getSharedPreferences("cyberos_nexus_settings", Context.MODE_PRIVATE)

  val themeManager: ThemeManager = ThemeManager.getInstance(context)
  val currentTheme: StateFlow<LauncherThemeColors> = themeManager.currentTheme

  private val _settings = MutableStateFlow(loadSettings())
  val settings: StateFlow<LauncherPreferences> = _settings.asStateFlow()

  init {
    // Ensure HUD scanner animation is turned off
    if (prefs.getBoolean("enable_hud_scanner", false)) {
      prefs.edit().putBoolean("enable_hud_scanner", false).apply()
      _settings.value = _settings.value.copy(enableHudScanner = false)
    }
    // Ensure default state has bright effect completely OFF unless user explicitly turned it ON
    if (!prefs.contains("bright_effect_enabled")) {
      prefs.edit()
        .putBoolean("bright_effect_enabled", false)
        .putString("glow_level", GlowLevel.OFF.name)
        .putBoolean("text_glow_enabled", false)
        .putString("color_intensity", ColorIntensity.LOW.name)
        .apply()
      _settings.value = _settings.value.copy(
        brightEffectEnabled = false,
        glowLevel = GlowLevel.OFF,
        colorIntensity = ColorIntensity.LOW,
        textGlowEnabled = false
      )
    }
    HackerSoundSynthesizer.syncPreferences(_settings.value)
  }

  private fun loadSettings(): LauncherPreferences {
    val ringScale = prefs.getFloat("ring_scale", 1.0f).coerceIn(0.75f, 1.45f)
    val appIconScale = prefs.getFloat("app_icon_scale", 1.0f).coerceIn(0.60f, 1.65f)
    val showOrbitAppNames = prefs.getBoolean("show_orbit_app_names", true)
    val themeName = prefs.getString("color_theme", OrbitColorTheme.NEON_CYAN.name)
    val colorTheme = try {
      OrbitColorTheme.valueOf(themeName ?: OrbitColorTheme.NEON_CYAN.name)
    } catch (_: Exception) {
      OrbitColorTheme.NEON_CYAN
    }
    val animName = prefs.getString("anim_speed", OrbitAnimationSpeed.DEFAULT.name)
    val animSpeed = try {
      OrbitAnimationSpeed.valueOf(animName ?: OrbitAnimationSpeed.DEFAULT.name)
    } catch (_: Exception) {
      OrbitAnimationSpeed.DEFAULT
    }
    val showTicks = prefs.getBoolean("show_ticks", false)
    val hudScanner = prefs.getBoolean("enable_hud_scanner", false)
    val haptic = prefs.getBoolean("haptic_feedback", true)
    val weatherBattery = prefs.getBoolean("show_weather_battery", true)

    val cyberAnim = prefs.getBoolean("cyber_launch_anim_enabled", true)
    val intensityName = prefs.getString("cyber_launch_intensity", CyberLaunchIntensity.MEDIUM.name)
    val cyberIntensity = try {
      CyberLaunchIntensity.valueOf(intensityName ?: CyberLaunchIntensity.MEDIUM.name)
    } catch (_: Exception) {
      CyberLaunchIntensity.MEDIUM
    }
    val cyberSound = prefs.getBoolean("cyber_launch_sound_enabled", true)
    val cyberHaptic = prefs.getBoolean("cyber_launch_haptic_enabled", true)
    val brightEffect = prefs.getBoolean("bright_effect_enabled", false)
    val glowLevelName = prefs.getString("glow_level", GlowLevel.OFF.name)
    val loadedGlowLevel = try {
      GlowLevel.valueOf(glowLevelName ?: GlowLevel.OFF.name)
    } catch (_: Exception) {
      GlowLevel.OFF
    }
    // If brightEffect is false, glowLevel is strictly OFF
    val glowLevel = if (brightEffect) {
      if (loadedGlowLevel == GlowLevel.OFF) GlowLevel.LOW else loadedGlowLevel
    } else {
      GlowLevel.OFF
    }
    val intensityColorName = prefs.getString("color_intensity", ColorIntensity.LOW.name)
    val colorIntensity = try {
      ColorIntensity.valueOf(intensityColorName ?: ColorIntensity.LOW.name)
    } catch (_: Exception) {
      ColorIntensity.LOW
    }
    val textGlow = brightEffect && prefs.getBoolean("text_glow_enabled", false) && (glowLevel != GlowLevel.OFF)
    val textGlowIntensity = prefs.getFloat("text_glow_intensity", 4f)

    val iconColorModeName = prefs.getString("orbit_icon_color_mode", OrbitIconColorMode.CUSTOM.name)
    val iconColorMode = try {
      OrbitIconColorMode.valueOf(iconColorModeName ?: OrbitIconColorMode.CUSTOM.name)
    } catch (_: Exception) {
      OrbitIconColorMode.CUSTOM
    }
    val iconNeonColorInt = prefs.getInt("orbit_icon_neon_color", NeonCyan.toArgb())
    val iconNeonColor = Color(iconNeonColorInt)
    val iconInnerGlow = prefs.getBoolean("orbit_icon_inner_glow", true)

    val surroundEnabled = prefs.getBoolean("surround_effect_enabled", false)
    val surroundStyleName = prefs.getString("surround_effect_style", OrbitSurroundEffectStyle.MINIMAL_CLEAN.name)
    val surroundStyle = try {
      OrbitSurroundEffectStyle.valueOf(surroundStyleName ?: OrbitSurroundEffectStyle.MINIMAL_CLEAN.name)
    } catch (_: Exception) {
      OrbitSurroundEffectStyle.MINIMAL_CLEAN
    }
    val surroundMotionName = prefs.getString("surround_motion_mode", OrbitSurroundMotionMode.LIVE.name)
    val surroundMotion = try {
      OrbitSurroundMotionMode.valueOf(surroundMotionName ?: OrbitSurroundMotionMode.LIVE.name)
    } catch (_: Exception) {
      OrbitSurroundMotionMode.LIVE
    }
    val surroundColorModeName = prefs.getString("surround_color_mode", OrbitSurroundColorMode.CUSTOM.name)
    val surroundColorMode = try {
      OrbitSurroundColorMode.valueOf(surroundColorModeName ?: OrbitSurroundColorMode.CUSTOM.name)
    } catch (_: Exception) {
      OrbitSurroundColorMode.CUSTOM
    }
    val surroundCustomColorInt = prefs.getInt("surround_custom_color", NeonCyan.toArgb())
    val surroundCustomColor = Color(surroundCustomColorInt)

    val hackerEnabled = prefs.getBoolean("hacker_anim_enabled", true)
    val hackerStyleName = prefs.getString("hacker_anim_style", HackerAnimationStyle.ANIMATION_1.name)
    val hackerStyle = try {
      HackerAnimationStyle.valueOf(hackerStyleName ?: HackerAnimationStyle.ANIMATION_1.name)
    } catch (_: Exception) {
      HackerAnimationStyle.ANIMATION_1
    }
    val hackerSpeedName = prefs.getString("hacker_anim_speed", HackerAnimSpeed.NORMAL.name)
    val hackerSpeed = try {
      HackerAnimSpeed.valueOf(hackerSpeedName ?: HackerAnimSpeed.NORMAL.name)
    } catch (_: Exception) {
      HackerAnimSpeed.NORMAL
    }
    val hackerIntensityName = prefs.getString("hacker_anim_intensity", HackerAnimIntensity.BALANCED.name)
    val hackerIntensity = try {
      HackerAnimIntensity.valueOf(hackerIntensityName ?: HackerAnimIntensity.BALANCED.name)
    } catch (_: Exception) {
      HackerAnimIntensity.BALANCED
    }
    val hackerColorInt = prefs.getInt("hacker_primary_color", NeonCyan.toArgb())
    val hackerPrimaryColor = Color(hackerColorInt)
    val hackerGlowName = prefs.getString("hacker_glow_intensity", HackerGlowIntensity.MINIMAL.name)
    val hackerGlow = try {
      HackerGlowIntensity.valueOf(hackerGlowName ?: HackerGlowIntensity.MINIMAL.name)
    } catch (_: Exception) {
      HackerGlowIntensity.MINIMAL
    }
    val orbitZoomTransition = prefs.getBoolean("orbit_zoom_transition_enabled", true)
    val homeWallpaperCode = prefs.getString("home_wallpaper_code", "0") ?: "0"
    val homeWallpaperOpacity = prefs.getFloat("home_wallpaper_opacity", 0.88f).coerceIn(0.35f, 1.0f)

    val soundEffectsEnabled = prefs.getBoolean("sound_effects_enabled", true)
    val soundEffectsVolume = prefs.getFloat("sound_effects_volume", 0.80f).coerceIn(0.0f, 1.0f)
    val appLaunchSoundEffect = try {
      AppLaunchSoundEffect.valueOf(prefs.getString("app_launch_sound_effect", AppLaunchSoundEffect.CYBER_WARP.name) ?: AppLaunchSoundEffect.CYBER_WARP.name)
    } catch (_: Exception) { AppLaunchSoundEffect.CYBER_WARP }
    val hackerTransitionSoundEnabled = prefs.getBoolean("hacker_transition_sound_enabled", true)
    val hackerTransitionSoundEffect = try {
      HackerTransitionSoundEffect.valueOf(prefs.getString("hacker_transition_sound_effect", HackerTransitionSoundEffect.QUANTUM_SCAN.name) ?: HackerTransitionSoundEffect.QUANTUM_SCAN.name)
    } catch (_: Exception) { HackerTransitionSoundEffect.QUANTUM_SCAN }
    val hudActionSoundEnabled = prefs.getBoolean("hud_action_sound_enabled", true)
    val dialerSoundEnabled = prefs.getBoolean("dialer_sound_enabled", true)
    val dialerSoundVolume = prefs.getFloat("dialer_sound_volume", 0.70f).coerceIn(0.0f, 1.0f)
    val dialerSoundEffect = try {
      DialerSoundEffect.valueOf(prefs.getString("dialer_sound_effect", DialerSoundEffect.DTMF_CLASSIC.name) ?: DialerSoundEffect.DTMF_CLASSIC.name)
    } catch (_: Exception) { DialerSoundEffect.DTMF_CLASSIC }

    return LauncherPreferences(
      ringScale = ringScale,
      appIconScale = appIconScale,
      showOrbitAppNames = showOrbitAppNames,
      colorTheme = colorTheme,
      animationSpeed = animSpeed,
      showOrbitTicks = showTicks,
      enableHudScanner = hudScanner,
      hapticFeedbackEnabled = haptic,
      showWeatherBatteryHud = weatherBattery,
      cyberLaunchAnimEnabled = cyberAnim,
      cyberLaunchIntensity = cyberIntensity,
      cyberLaunchSoundEnabled = cyberSound,
      cyberLaunchHapticEnabled = cyberHaptic,
      brightEffectEnabled = brightEffect && (glowLevel != GlowLevel.OFF),
      glowLevel = glowLevel,
      colorIntensity = colorIntensity,
      textGlowEnabled = textGlow,
      textGlowIntensity = textGlowIntensity,
      orbitIconColorMode = iconColorMode,
      orbitIconNeonColor = iconNeonColor,
      orbitIconInnerGlowEnabled = iconInnerGlow,
      surroundEffectEnabled = surroundEnabled,
      surroundEffectStyle = surroundStyle,
      surroundMotionMode = surroundMotion,
      surroundColorMode = surroundColorMode,
      surroundCustomColor = surroundCustomColor,
      hackerAnimEnabled = hackerEnabled,
      hackerAnimationStyle = hackerStyle,
      hackerAnimSpeed = hackerSpeed,
      hackerAnimIntensity = hackerIntensity,
      hackerPrimaryColor = hackerPrimaryColor,
      hackerGlowIntensity = hackerGlow,
      orbitZoomTransitionEnabled = orbitZoomTransition,
      homeWallpaperCode = homeWallpaperCode,
      homeWallpaperOpacity = homeWallpaperOpacity,
      soundEffectsEnabled = soundEffectsEnabled,
      soundEffectsVolume = soundEffectsVolume,
      appLaunchSoundEffect = appLaunchSoundEffect,
      hackerTransitionSoundEnabled = hackerTransitionSoundEnabled,
      hackerTransitionSoundEffect = hackerTransitionSoundEffect,
      hudActionSoundEnabled = hudActionSoundEnabled,
      dialerSoundEnabled = dialerSoundEnabled,
      dialerSoundVolume = dialerSoundVolume,
      dialerSoundEffect = dialerSoundEffect
    )
  }

  /**
   * Master Bright / Glow Effect Toggle for the ENTIRE Launcher
   */
  fun updateBrightEffectEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("bright_effect_enabled", enabled).apply()
    val level = if (enabled) {
      val saved = prefs.getString("saved_glow_level", GlowLevel.LOW.name)
      try {
        val l = GlowLevel.valueOf(saved ?: GlowLevel.LOW.name)
        if (l == GlowLevel.OFF) GlowLevel.LOW else l
      } catch (_: Exception) {
        GlowLevel.LOW
      }
    } else {
      GlowLevel.OFF
    }
    prefs.edit().putString("glow_level", level.name).apply()
    prefs.edit().putBoolean("text_glow_enabled", enabled).apply()
    _settings.value = _settings.value.copy(
      brightEffectEnabled = enabled,
      glowLevel = level,
      textGlowEnabled = enabled
    )
  }

  fun updateGlowLevel(level: GlowLevel) {
    if (level != GlowLevel.OFF) {
      prefs.edit().putString("saved_glow_level", level.name).apply()
    }
    val isBright = (level != GlowLevel.OFF)
    prefs.edit().putString("glow_level", level.name).apply()
    prefs.edit().putBoolean("bright_effect_enabled", isBright).apply()
    prefs.edit().putBoolean("text_glow_enabled", isBright).apply()
    _settings.value = _settings.value.copy(
      brightEffectEnabled = isBright,
      glowLevel = level,
      textGlowEnabled = isBright
    )
  }

  fun updateColorIntensity(intensity: ColorIntensity) {
    prefs.edit().putString("color_intensity", intensity.name).apply()
    _settings.value = _settings.value.copy(colorIntensity = intensity)
  }

  fun updateTextGlowEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("text_glow_enabled", enabled).apply()
    if (enabled && _settings.value.glowLevel == GlowLevel.OFF) {
      updateGlowLevel(GlowLevel.LOW)
    } else {
      _settings.value = _settings.value.copy(textGlowEnabled = enabled)
    }
  }

  fun updateTextGlowIntensity(intensity: Float) {
    prefs.edit().putFloat("text_glow_intensity", intensity).apply()
    _settings.value = _settings.value.copy(textGlowIntensity = intensity)
  }

  fun updateTextColor(color: Color) {
    themeManager.updateColor(com.cyberos.nexuslauncher.ui.theme.ThemeColorSlot.TEXT, color)
  }

  fun applyNormalFontMode(normalColor: Color = Color.White) {
    updateBrightEffectEnabled(false)
    updateTextColor(normalColor)
  }

  fun updateCyberLaunchAnimEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("cyber_launch_anim_enabled", enabled).apply()
    _settings.value = _settings.value.copy(cyberLaunchAnimEnabled = enabled)
  }

  fun updateCyberLaunchIntensity(intensity: CyberLaunchIntensity) {
    prefs.edit().putString("cyber_launch_intensity", intensity.name).apply()
    _settings.value = _settings.value.copy(cyberLaunchIntensity = intensity)
  }

  fun updateCyberLaunchSoundEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("cyber_launch_sound_enabled", enabled).apply()
    val updated = _settings.value.copy(cyberLaunchSoundEnabled = enabled)
    _settings.value = updated
    HackerSoundSynthesizer.syncPreferences(updated)
  }

  fun updateCyberLaunchHapticEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("cyber_launch_haptic_enabled", enabled).apply()
    _settings.value = _settings.value.copy(cyberLaunchHapticEnabled = enabled)
  }

  fun updateShowWeatherBatteryHud(show: Boolean) {
    prefs.edit().putBoolean("show_weather_battery", show).apply()
    _settings.value = _settings.value.copy(showWeatherBatteryHud = show)
  }

  fun updateRingScale(scale: Float) {
    val clamped = scale.coerceIn(0.75f, 1.45f)
    prefs.edit().putFloat("ring_scale", clamped).apply()
    _settings.value = _settings.value.copy(ringScale = clamped)
  }

  fun updateAppIconScale(scale: Float) {
    val clamped = scale.coerceIn(0.60f, 1.65f)
    prefs.edit().putFloat("app_icon_scale", clamped).apply()
    _settings.value = _settings.value.copy(appIconScale = clamped)
  }

  fun updateShowOrbitAppNames(show: Boolean) {
    prefs.edit().putBoolean("show_orbit_app_names", show).apply()
    _settings.value = _settings.value.copy(showOrbitAppNames = show)
  }

  fun updateColorTheme(theme: OrbitColorTheme) {
    prefs.edit().putString("color_theme", theme.name).apply()
    _settings.value = _settings.value.copy(colorTheme = theme)
  }

  fun updateAnimationSpeed(speed: OrbitAnimationSpeed) {
    prefs.edit().putString("anim_speed", speed.name).apply()
    _settings.value = _settings.value.copy(animationSpeed = speed)
  }

  fun updateShowTicks(show: Boolean) {
    prefs.edit().putBoolean("show_ticks", show).apply()
    _settings.value = _settings.value.copy(showOrbitTicks = show)
  }

  fun updateEnableHudScanner(enabled: Boolean) {
    prefs.edit().putBoolean("enable_hud_scanner", enabled).apply()
    _settings.value = _settings.value.copy(enableHudScanner = enabled)
  }

  fun updateOrbitIconColorMode(mode: OrbitIconColorMode) {
    prefs.edit().putString("orbit_icon_color_mode", mode.name).apply()
    _settings.value = _settings.value.copy(orbitIconColorMode = mode)
  }

  fun updateOrbitIconNeonColor(color: Color) {
    prefs.edit()
      .putInt("orbit_icon_neon_color", color.toArgb())
      .putString("orbit_icon_color_mode", OrbitIconColorMode.CUSTOM.name)
      .apply()
    themeManager.updateColor(com.cyberos.nexuslauncher.ui.theme.ThemeColorSlot.ICON, color)
    _settings.value = _settings.value.copy(
      orbitIconNeonColor = color,
      orbitIconColorMode = OrbitIconColorMode.CUSTOM
    )
  }

  fun updateOrbitIconInnerGlowEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("orbit_icon_inner_glow", enabled).apply()
    _settings.value = _settings.value.copy(orbitIconInnerGlowEnabled = enabled)
  }

  fun updateSurroundEffectEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("surround_effect_enabled", enabled).apply()
    _settings.value = _settings.value.copy(surroundEffectEnabled = enabled)
  }

  fun updateSurroundEffectStyle(style: OrbitSurroundEffectStyle) {
    prefs.edit().putString("surround_effect_style", style.name).apply()
    _settings.value = _settings.value.copy(surroundEffectStyle = style)
  }

  fun updateSurroundMotionMode(mode: OrbitSurroundMotionMode) {
    prefs.edit().putString("surround_motion_mode", mode.name).apply()
    _settings.value = _settings.value.copy(surroundMotionMode = mode)
  }

  fun updateSurroundColorMode(mode: OrbitSurroundColorMode) {
    prefs.edit().putString("surround_color_mode", mode.name).apply()
    _settings.value = _settings.value.copy(surroundColorMode = mode)
  }

  fun updateSurroundCustomColor(color: Color) {
    prefs.edit()
      .putInt("surround_custom_color", color.toArgb())
      .putString("surround_color_mode", OrbitSurroundColorMode.CUSTOM.name)
      .apply()
    _settings.value = _settings.value.copy(
      surroundCustomColor = color,
      surroundColorMode = OrbitSurroundColorMode.CUSTOM
    )
  }

  fun updateHackerAnimEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("hacker_anim_enabled", enabled).apply()
    _settings.value = _settings.value.copy(hackerAnimEnabled = enabled)
  }

  fun updateHackerAnimationStyle(style: HackerAnimationStyle) {
    prefs.edit().putString("hacker_anim_style", style.name).apply()
    _settings.value = _settings.value.copy(hackerAnimationStyle = style)
  }

  fun updateHackerAnimSpeed(speed: HackerAnimSpeed) {
    prefs.edit().putString("hacker_anim_speed", speed.name).apply()
    _settings.value = _settings.value.copy(hackerAnimSpeed = speed)
  }

  fun updateHackerAnimIntensity(intensity: HackerAnimIntensity) {
    prefs.edit().putString("hacker_anim_intensity", intensity.name).apply()
    _settings.value = _settings.value.copy(hackerAnimIntensity = intensity)
  }

  fun updateHackerPrimaryColor(color: Color) {
    prefs.edit().putInt("hacker_primary_color", color.toArgb()).apply()
    _settings.value = _settings.value.copy(hackerPrimaryColor = color)
  }

  fun updateHackerGlowIntensity(glow: HackerGlowIntensity) {
    prefs.edit().putString("hacker_glow_intensity", glow.name).apply()
    _settings.value = _settings.value.copy(hackerGlowIntensity = glow)
  }

  fun updateOrbitZoomTransitionEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("orbit_zoom_transition_enabled", enabled).apply()
    _settings.value = _settings.value.copy(orbitZoomTransitionEnabled = enabled)
  }

  fun updateHomeWallpaperCode(code: String) {
    val cleanCode = code.trim().ifEmpty { "0" }
    prefs.edit().putString("home_wallpaper_code", cleanCode).apply()
    _settings.value = _settings.value.copy(homeWallpaperCode = cleanCode)
  }

  fun updateHomeWallpaperOpacity(opacity: Float) {
    val clamped = opacity.coerceIn(0.35f, 1.0f)
    prefs.edit().putFloat("home_wallpaper_opacity", clamped).apply()
    _settings.value = _settings.value.copy(homeWallpaperOpacity = clamped)
  }

  fun updateSoundEffectsEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("sound_effects_enabled", enabled).apply()
    val updated = _settings.value.copy(soundEffectsEnabled = enabled)
    _settings.value = updated
    HackerSoundSynthesizer.syncPreferences(updated)
  }

  fun updateSoundEffectsVolume(volume: Float) {
    val clamped = volume.coerceIn(0.0f, 1.0f)
    prefs.edit().putFloat("sound_effects_volume", clamped).apply()
    val updated = _settings.value.copy(soundEffectsVolume = clamped)
    _settings.value = updated
    HackerSoundSynthesizer.syncPreferences(updated)
  }

  fun updateAppLaunchSoundEffect(effect: AppLaunchSoundEffect) {
    prefs.edit().putString("app_launch_sound_effect", effect.name).apply()
    val updated = _settings.value.copy(appLaunchSoundEffect = effect)
    _settings.value = updated
    HackerSoundSynthesizer.syncPreferences(updated)
  }

  fun updateHackerTransitionSoundEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("hacker_transition_sound_enabled", enabled).apply()
    val updated = _settings.value.copy(hackerTransitionSoundEnabled = enabled)
    _settings.value = updated
    HackerSoundSynthesizer.syncPreferences(updated)
  }

  fun updateHackerTransitionSoundEffect(effect: HackerTransitionSoundEffect) {
    prefs.edit().putString("hacker_transition_sound_effect", effect.name).apply()
    val updated = _settings.value.copy(hackerTransitionSoundEffect = effect)
    _settings.value = updated
    HackerSoundSynthesizer.syncPreferences(updated)
  }

  fun updateHudActionSoundEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("hud_action_sound_enabled", enabled).apply()
    val updated = _settings.value.copy(hudActionSoundEnabled = enabled)
    _settings.value = updated
    HackerSoundSynthesizer.syncPreferences(updated)
  }

  fun updateDialerSoundEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("dialer_sound_enabled", enabled).apply()
    val updated = _settings.value.copy(dialerSoundEnabled = enabled)
    _settings.value = updated
    HackerSoundSynthesizer.syncPreferences(updated)
  }

  fun updateDialerSoundVolume(volume: Float) {
    val clamped = volume.coerceIn(0.0f, 1.0f)
    prefs.edit().putFloat("dialer_sound_volume", clamped).apply()
    val updated = _settings.value.copy(dialerSoundVolume = clamped)
    _settings.value = updated
    HackerSoundSynthesizer.syncPreferences(updated)
  }

  fun updateDialerSoundEffect(effect: DialerSoundEffect) {
    prefs.edit().putString("dialer_sound_effect", effect.name).apply()
    val updated = _settings.value.copy(dialerSoundEffect = effect)
    _settings.value = updated
    HackerSoundSynthesizer.syncPreferences(updated)
  }

  fun resetSoundEffectsToDefaults() {
    prefs.edit()
      .putBoolean("sound_effects_enabled", true)
      .putFloat("sound_effects_volume", 0.80f)
      .putBoolean("cyber_launch_sound_enabled", true)
      .putString("app_launch_sound_effect", AppLaunchSoundEffect.CYBER_WARP.name)
      .putBoolean("hacker_transition_sound_enabled", true)
      .putString("hacker_transition_sound_effect", HackerTransitionSoundEffect.QUANTUM_SCAN.name)
      .putBoolean("hud_action_sound_enabled", true)
      .putBoolean("dialer_sound_enabled", true)
      .putFloat("dialer_sound_volume", 0.70f)
      .putString("dialer_sound_effect", DialerSoundEffect.DTMF_CLASSIC.name)
      .apply()
    val updated = _settings.value.copy(
      soundEffectsEnabled = true,
      soundEffectsVolume = 0.80f,
      cyberLaunchSoundEnabled = true,
      appLaunchSoundEffect = AppLaunchSoundEffect.CYBER_WARP,
      hackerTransitionSoundEnabled = true,
      hackerTransitionSoundEffect = HackerTransitionSoundEffect.QUANTUM_SCAN,
      hudActionSoundEnabled = true,
      dialerSoundEnabled = true,
      dialerSoundVolume = 0.70f,
      dialerSoundEffect = DialerSoundEffect.DTMF_CLASSIC
    )
    _settings.value = updated
    HackerSoundSynthesizer.syncPreferences(updated)
  }

  fun resetToDefaults() {
    prefs.edit().clear().apply()
    val defaults = LauncherPreferences()
    _settings.value = defaults
    HackerSoundSynthesizer.syncPreferences(defaults)
  }
}
