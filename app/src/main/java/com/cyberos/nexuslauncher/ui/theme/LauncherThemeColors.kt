package com.cyberos.nexuslauncher.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.cyberos.nexuslauncher.settings.ColorIntensity
import com.cyberos.nexuslauncher.settings.GlowLevel
import org.json.JSONObject

/**
 * Slot identifiers for the 7 customizable colors
 */
enum class ThemeColorSlot(val label: String, val description: String) {
  PRIMARY("Primary Color", "Main HUD accents, active rings, glows & primary buttons"),
  SECONDARY("Secondary Color", "Sub-rings, telemetry bars & secondary indicators"),
  ACCENT("Accent Color", "Highlights, high-voltage indicators & alerts"),
  BACKGROUND("Background Color", "Main wallpaper background & screen backdrop"),
  CARD("Card Color", "Panels, HUD cards, dialogs & containers"),
  TEXT("Text Color", "Headings, telemetry labels, readouts & icons"),
  ICON("Icon Color", "App launcher icons, HUD glyphs & shortcut icons")
}

/**
 * Data model representing a complete custom multi-color theme
 */
data class LauncherThemeColors(
  val id: String,
  val name: String,
  val isCustom: Boolean = false,
  val primary: Color,
  val secondary: Color,
  val accent: Color,
  val background: Color,
  val card: Color,
  val textColor: Color,
  val iconColor: Color
) {
  // Derived helper colors for consistency across UI components
  val cardBorder: Color
    get() = if (background.luminance() > 0.4f) {
      primary.copy(alpha = 0.35f)
    } else {
      primary.copy(alpha = 0.28f)
    }

  val textSecondary: Color
    get() = textColor.copy(alpha = 0.65f)

  val textTertiary: Color
    get() = textColor.copy(alpha = 0.40f)

  val primaryGlow: Color
    get() = primary.copy(alpha = 0.30f)

  val iconContainer: Color
    get() = iconColor.copy(alpha = 0.15f)

  fun getColorBySlot(slot: ThemeColorSlot): Color {
    return when (slot) {
      ThemeColorSlot.PRIMARY -> primary
      ThemeColorSlot.SECONDARY -> secondary
      ThemeColorSlot.ACCENT -> accent
      ThemeColorSlot.BACKGROUND -> background
      ThemeColorSlot.CARD -> card
      ThemeColorSlot.TEXT -> textColor
      ThemeColorSlot.ICON -> iconColor
    }
  }

  fun copyWithSlotColor(slot: ThemeColorSlot, newColor: Color): LauncherThemeColors {
    return when (slot) {
      ThemeColorSlot.PRIMARY -> copy(primary = newColor)
      ThemeColorSlot.SECONDARY -> copy(secondary = newColor)
      ThemeColorSlot.ACCENT -> copy(accent = newColor)
      ThemeColorSlot.BACKGROUND -> copy(background = newColor)
      ThemeColorSlot.CARD -> copy(card = newColor)
      ThemeColorSlot.TEXT -> copy(textColor = newColor)
      ThemeColorSlot.ICON -> copy(iconColor = newColor)
    }
  }

  fun toColorScheme(): ColorScheme {
    val isLight = background.luminance() > 0.5f
    val onPrimaryColor = if (primary.luminance() > 0.5f) Color.Black else Color.White
    val onSurfaceColor = textColor

    return darkColorScheme(
      primary = primary,
      onPrimary = onPrimaryColor,
      primaryContainer = primary.copy(alpha = 0.22f),
      onPrimaryContainer = primary,
      secondary = secondary,
      onSecondary = onPrimaryColor,
      secondaryContainer = card,
      onSecondaryContainer = secondary,
      tertiary = accent,
      onTertiary = onPrimaryColor,
      background = background,
      onBackground = onSurfaceColor,
      surface = card,
      onSurface = onSurfaceColor,
      surfaceVariant = card,
      onSurfaceVariant = textSecondary,
      outline = cardBorder,
      outlineVariant = primary.copy(alpha = 0.20f),
      error = Color(0xFFFF3366),
      onError = Color.White
    )
  }

  fun toJson(): String {
    val obj = JSONObject()
    obj.put("id", id)
    obj.put("name", name)
    obj.put("isCustom", isCustom)
    obj.put("primary", primary.toArgb())
    obj.put("secondary", secondary.toArgb())
    obj.put("accent", accent.toArgb())
    obj.put("background", background.toArgb())
    obj.put("card", card.toArgb())
    obj.put("textColor", textColor.toArgb())
    obj.put("iconColor", iconColor.toArgb())
    return obj.toString()
  }

  companion object {
    fun fromJson(jsonStr: String): LauncherThemeColors? {
      return try {
        val obj = JSONObject(jsonStr)
        LauncherThemeColors(
          id = obj.getString("id"),
          name = obj.getString("name"),
          isCustom = obj.optBoolean("isCustom", true),
          primary = Color(obj.getInt("primary")),
          secondary = Color(obj.getInt("secondary")),
          accent = Color(obj.getInt("accent")),
          background = Color(obj.getInt("background")),
          card = Color(obj.getInt("card")),
          textColor = Color(obj.getInt("textColor")),
          iconColor = Color(obj.getInt("iconColor"))
        )
      } catch (_: Exception) {
        null
      }
    }
  }
}

/**
 * 8 Built-in Presets:
 * Cyber, Neon, Blue, Purple, Red, Green, Orange, AMOLED Black
 */
object PresetThemes {
  val CYBER = LauncherThemeColors(
    id = "preset_cyber",
    name = "Cyber",
    isCustom = false,
    primary = Color(0xFF00F0FF),       // Neon Cyan
    secondary = Color(0xFF0080FF),     // Electric Blue
    accent = Color(0xFFFF007A),        // Neon Magenta
    background = Color(0xFF06090E),    // Sci-Fi Deep Black
    card = Color(0xFF101928),          // Deep Slate Surface
    textColor = Color(0xFFE2F1FF),     // Ice Cyan White
    iconColor = Color(0xFF00F0FF)      // Neon Cyan
  )

  val NEON = LauncherThemeColors(
    id = "preset_neon",
    name = "Neon",
    isCustom = false,
    primary = Color(0xFF39FF14),       // Hyper Neon Green
    secondary = Color(0xFF00FFCC),     // Neon Aquamarine
    accent = Color(0xFFFFFF00),        // Electric Yellow
    background = Color(0xFF080D09),    // Deep Matrix Void
    card = Color(0xFF0F1A13),          // Phosphor Surface
    textColor = Color(0xFFE8FDE8),     // Neon Phosphor White
    iconColor = Color(0xFF39FF14)      // Hyper Neon Green
  )

  val BLUE = LauncherThemeColors(
    id = "preset_blue",
    name = "Blue",
    isCustom = false,
    primary = Color(0xFF00A2FF),       // Cobalt Blue
    secondary = Color(0xFF00E5FF),     // Deep Sky Cyan
    accent = Color(0xFF3D5AFE),        // Electric Indigo
    background = Color(0xFF050B14),    // Midnight Oceanic Black
    card = Color(0xFF0C192E),          // Deep Navy Card
    textColor = Color(0xFFE0EEFF),     // Starlight Blue
    iconColor = Color(0xFF00A2FF)      // Cobalt Blue
  )

  val PURPLE = LauncherThemeColors(
    id = "preset_purple",
    name = "Purple",
    isCustom = false,
    primary = Color(0xFFB026FF),       // Neon Purple
    secondary = Color(0xFFE040FB),     // Electric Orchid
    accent = Color(0xFFFF00E5),        // Vivid Magenta
    background = Color(0xFF0A0512),    // Dark Nebula Black
    card = Color(0xFF170C2A),          // Cosmic Violet Card
    textColor = Color(0xFFF3E8FF),     // Pale Lavender
    iconColor = Color(0xFFB026FF)      // Neon Purple
  )

  val RED = LauncherThemeColors(
    id = "preset_red",
    name = "Red",
    isCustom = false,
    primary = Color(0xFFFF1744),       // Crimson Protocol
    secondary = Color(0xFFFF5252),     // Bright Coral
    accent = Color(0xFFFF9100),        // Inferno Amber
    background = Color(0xFF120507),    // Crimson Abyss Black
    card = Color(0xFF220C11),          // Crimson Card Surface
    textColor = Color(0xFFFFE8EA),     // Pale Crimson White
    iconColor = Color(0xFFFF1744)      // Crimson Protocol
  )

  val GREEN = LauncherThemeColors(
    id = "preset_green",
    name = "Green",
    isCustom = false,
    primary = Color(0xFF00FF88),       // Matrix Green
    secondary = Color(0xFF00E676),     // Emerald Pulse
    accent = Color(0xFF00F0FF),        // Cyber Turquoise
    background = Color(0xFF040E08),    // Matrix Dark Core
    card = Color(0xFF0A1D11),          // Bio-Grid Card Surface
    textColor = Color(0xFFE4FFE8),     // Bio Phosphor White
    iconColor = Color(0xFF00FF88)      // Matrix Green
  )

  val ORANGE = LauncherThemeColors(
    id = "preset_orange",
    name = "Orange",
    isCustom = false,
    primary = Color(0xFFFF6D00),       // Solar Flare Orange
    secondary = Color(0xFFFFAB00),     // Amber Glow
    accent = Color(0xFFFFD600),        // Electric Gold
    background = Color(0xFF120904),    // Solar Void Black
    card = Color(0xFF221308),          // Solar Card Surface
    textColor = Color(0xFFFFF3E0),     // Warm Sun White
    iconColor = Color(0xFFFF6D00)      // Solar Flare Orange
  )

  val AMOLED_BLACK = LauncherThemeColors(
    id = "preset_amoled_black",
    name = "AMOLED Black",
    isCustom = false,
    primary = Color(0xFFECEFF1),       // Monolith Ice White
    secondary = Color(0xFF90A4AE),     // Titanium Slate
    accent = Color(0xFF00F0FF),        // Cyber Ice Beacon
    background = Color(0xFF000000),    // 100% Pure AMOLED Black
    card = Color(0xFF121212),          // Deep AMOLED Slate (12% black)
    textColor = Color(0xFFFFFFFF),     // Pure White
    iconColor = Color(0xFFECEFF1)      // Monolith Ice White
  )

  val ALL_PRESETS: List<LauncherThemeColors> = listOf(
    CYBER, NEON, BLUE, PURPLE, RED, GREEN, ORANGE, AMOLED_BLACK
  )

  fun findById(id: String): LauncherThemeColors? {
    return ALL_PRESETS.firstOrNull { it.id == id }
  }
}

/**
 * CompositionLocal for retrieving the active launcher theme anywhere in Compose.
 */
val LocalLauncherTheme = staticCompositionLocalOf { PresetThemes.CYBER }

/**
 * CompositionLocal for retrieving whether font/text bright glow effect is enabled.
 */
val LocalTextGlowEnabled = staticCompositionLocalOf { false }

/**
 * CompositionLocal for retrieving whether Master Bright / Glow Effect is enabled across the launcher.
 */
val LocalBrightEffectEnabled = staticCompositionLocalOf { false }

/**
 * CompositionLocal for retrieving the active GlowLevel (OFF, Low, Medium, High).
 */
val LocalGlowLevel = staticCompositionLocalOf { GlowLevel.OFF }

/**
 * CompositionLocal for retrieving the active ColorIntensity (Low, Medium, High).
 */
val LocalColorIntensity = staticCompositionLocalOf { ColorIntensity.LOW }

/**
 * Convenience accessor object: `LauncherTheme.colors`, `LauncherTheme.glowLevel`, etc.
 */
object LauncherTheme {
  val colors: LauncherThemeColors
    @Composable
    @ReadOnlyComposable
    get() = LocalLauncherTheme.current

  val textGlowEnabled: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalBrightEffectEnabled.current && LocalTextGlowEnabled.current && LocalGlowLevel.current != GlowLevel.OFF

  val brightEffectEnabled: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalBrightEffectEnabled.current && LocalGlowLevel.current != GlowLevel.OFF

  val isGlowActive: Boolean
    @Composable
    @ReadOnlyComposable
    get() = LocalBrightEffectEnabled.current && LocalGlowLevel.current != GlowLevel.OFF

  val glowLevel: GlowLevel
    @Composable
    @ReadOnlyComposable
    get() = if (LocalBrightEffectEnabled.current) LocalGlowLevel.current else GlowLevel.OFF

  val colorIntensity: ColorIntensity
    @Composable
    @ReadOnlyComposable
    get() = LocalColorIntensity.current
}

/**
 * Utilities for Color / Hex conversions
 */
object ColorUtils {
  fun colorToHex(color: Color): String {
    val argb = color.toArgb()
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    return String.format("#%02X%02X%02X", r, g, b)
  }

  fun hexToColor(hex: String, fallback: Color = Color.White): Color {
    val clean = hex.trim().removePrefix("#")
    return try {
      when (clean.length) {
        6 -> {
          val r = clean.substring(0, 2).toInt(16)
          val g = clean.substring(2, 4).toInt(16)
          val b = clean.substring(4, 6).toInt(16)
          Color(r, g, b)
        }
        8 -> {
          val a = clean.substring(0, 2).toInt(16)
          val r = clean.substring(2, 4).toInt(16)
          val g = clean.substring(4, 6).toInt(16)
          val b = clean.substring(6, 8).toInt(16)
          Color(r, g, b, a)
        }
        3 -> {
          val r = clean.substring(0, 1).repeat(2).toInt(16)
          val g = clean.substring(1, 2).repeat(2).toInt(16)
          val b = clean.substring(2, 3).repeat(2).toInt(16)
          Color(r, g, b)
        }
        else -> fallback
      }
    } catch (_: Exception) {
      fallback
    }
  }

  fun colorToHsv(color: Color): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    return hsv
  }

  fun hsvToColor(h: Float, s: Float, v: Float, alpha: Float = 1f): Color {
    val hsv = floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))
    val argb = android.graphics.Color.HSVToColor((alpha * 255).toInt().coerceIn(0, 255), hsv)
    return Color(argb)
  }
}
