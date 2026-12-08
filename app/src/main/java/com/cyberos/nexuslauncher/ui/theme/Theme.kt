package com.cyberos.nexuslauncher.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.cyberos.nexuslauncher.settings.ColorIntensity
import com.cyberos.nexuslauncher.settings.GlowLevel
import com.cyberos.nexuslauncher.ui.LocalLauncherFont

private val CyberColorScheme = darkColorScheme(
  primary = NeonCyan,
  onPrimary = CyberBlack,
  primaryContainer = NeonCyanGlow,
  onPrimaryContainer = NeonCyan,
  secondary = ElectricBlue,
  onSecondary = CyberBlack,
  secondaryContainer = CyberDarkSurface,
  onSecondaryContainer = ElectricBlue,
  tertiary = NeonMagenta,
  onTertiary = CyberBlack,
  background = CyberBlack,
  onBackground = TextPrimary,
  surface = CyberDarkSurface,
  onSurface = TextPrimary,
  surfaceVariant = CyberCardSurface,
  onSurfaceVariant = TextSecondary,
  outline = CyberCardBorder,
  error = AlertRed,
  onError = CyberBlack
)

@Composable
fun CyberOSTheme(
  theme: LauncherThemeColors = PresetThemes.CYBER,
  brightEffectEnabled: Boolean = false,
  glowLevel: GlowLevel = GlowLevel.OFF,
  colorIntensity: ColorIntensity = ColorIntensity.LOW,
  textGlowEnabled: Boolean = false,
  homeWallpaperCode: String = "0",
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit
) {
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as Activity).window
      window.statusBarColor = theme.background.toArgb()
      window.navigationBarColor = theme.background.toArgb()
      val isLight = theme.background.luminance() > 0.5f
      WindowCompat.getInsetsController(window, view).apply {
        isAppearanceLightStatusBars = isLight
        isAppearanceLightNavigationBars = isLight
      }
    }
  }

  val effectiveGlowLevel = if (brightEffectEnabled) glowLevel else GlowLevel.OFF
  val isGlowActive = brightEffectEnabled && effectiveGlowLevel != GlowLevel.OFF && textGlowEnabled
  val fontFamily = LocalLauncherFont.current
  val dynamicTypography = remember(theme.textColor, theme.textSecondary, theme.primary, isGlowActive, effectiveGlowLevel, fontFamily) {
    val textShadow = if (isGlowActive) {
      Shadow(
        color = theme.primary.copy(alpha = 0.75f * effectiveGlowLevel.alphaMultiplier),
        blurRadius = 8f * effectiveGlowLevel.spreadMultiplier,
        offset = Offset.Zero
      )
    } else null

    CyberTypography.copy(
      displayLarge = CyberTypography.displayLarge.copy(color = theme.textColor, shadow = textShadow, fontFamily = fontFamily),
      displayMedium = CyberTypography.displayMedium.copy(color = theme.textColor, shadow = textShadow, fontFamily = fontFamily),
      displaySmall = CyberTypography.displaySmall.copy(color = theme.textColor, shadow = textShadow, fontFamily = fontFamily),
      headlineLarge = CyberTypography.headlineLarge.copy(color = theme.textColor, shadow = textShadow, fontFamily = fontFamily),
      headlineMedium = CyberTypography.headlineMedium.copy(color = theme.textColor, shadow = textShadow, fontFamily = fontFamily),
      headlineSmall = CyberTypography.headlineSmall.copy(color = theme.textColor, shadow = textShadow, fontFamily = fontFamily),
      titleLarge = CyberTypography.titleLarge.copy(color = theme.textColor, shadow = textShadow, fontFamily = fontFamily),
      titleMedium = CyberTypography.titleMedium.copy(color = theme.textColor, shadow = textShadow, fontFamily = fontFamily),
      titleSmall = CyberTypography.titleSmall.copy(color = theme.textColor, shadow = textShadow, fontFamily = fontFamily),
      bodyLarge = CyberTypography.bodyLarge.copy(color = theme.textColor, shadow = textShadow, fontFamily = fontFamily),
      bodyMedium = CyberTypography.bodyMedium.copy(color = theme.textSecondary, shadow = textShadow, fontFamily = fontFamily),
      bodySmall = CyberTypography.bodySmall.copy(color = theme.textSecondary, shadow = textShadow, fontFamily = fontFamily),
      labelLarge = CyberTypography.labelLarge.copy(color = theme.primary, shadow = textShadow, fontFamily = fontFamily),
      labelMedium = CyberTypography.labelMedium.copy(color = theme.textSecondary, shadow = textShadow, fontFamily = fontFamily),
      labelSmall = CyberTypography.labelSmall.copy(color = theme.textSecondary, shadow = textShadow, fontFamily = fontFamily)
    )
  }

  val activeThemeAssets = remember(homeWallpaperCode) {
    ThemeCatalog.byCode(homeWallpaperCode)
  }

  CompositionLocalProvider(
    LocalLauncherTheme provides theme,
    LocalBrightEffectEnabled provides brightEffectEnabled,
    LocalTextGlowEnabled provides isGlowActive,
    LocalGlowLevel provides effectiveGlowLevel,
    LocalColorIntensity provides colorIntensity,
    LocalThemeAssets provides activeThemeAssets
  ) {
    MaterialTheme(
      colorScheme = theme.toColorScheme(),
      typography = dynamicTypography,
      shapes = CyberShapes,
      content = content
    )
  }
}
