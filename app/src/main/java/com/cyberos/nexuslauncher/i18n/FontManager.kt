package com.cyberos.nexuslauncher.i18n

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.ui.LocalLauncherFont
import com.example.R

data class LauncherFont(val id: String, val label: String, val family: FontFamily)

/**
 * Font catalog combining system font families and bundled local Google Fonts (.ttf in res/font/).
 */
object FontCatalog {
  private val bundledFonts = listOf(
    Triple("share_tech_mono", "Share Tech Mono", R.font.share_tech_mono),
    Triple("orbitron", "Orbitron", R.font.orbitron),
    Triple("rajdhani", "Rajdhani", R.font.rajdhani),
    Triple("audiowide", "Audiowide", R.font.audiowide),
    Triple("jetbrains_mono", "JetBrains Mono", R.font.jetbrains_mono),
    Triple("fira_code", "Fira Code", R.font.fira_code),
  )

  fun all(ctx: Context): List<LauncherFont> {
    val list = mutableListOf(
      LauncherFont("system_mono", "System Mono", FontFamily.Monospace),
      LauncherFont("system_default", "System Default", FontFamily.Default),
      LauncherFont("system_sans", "System Sans", FontFamily.SansSerif),
      LauncherFont("system_serif", "System Serif", FontFamily.Serif),
      LauncherFont("system_cursive", "System Cursive", FontFamily.Cursive),
    )
    bundledFonts.forEach { (id, label, resId) ->
      runCatching { FontFamily(Font(resId)) }.getOrNull()?.let { family ->
        list.add(LauncherFont(id, label, family))
      }
    }
    return list
  }

  fun find(ctx: Context, id: String): LauncherFont = all(ctx).firstOrNull { it.id == id } ?: all(ctx).first()
}

fun Typography.withFamily(f: FontFamily) = copy(
  displayLarge = displayLarge.copy(fontFamily = f), displayMedium = displayMedium.copy(fontFamily = f),
  displaySmall = displaySmall.copy(fontFamily = f), headlineLarge = headlineLarge.copy(fontFamily = f),
  headlineMedium = headlineMedium.copy(fontFamily = f), headlineSmall = headlineSmall.copy(fontFamily = f),
  titleLarge = titleLarge.copy(fontFamily = f), titleMedium = titleMedium.copy(fontFamily = f),
  titleSmall = titleSmall.copy(fontFamily = f), bodyLarge = bodyLarge.copy(fontFamily = f),
  bodyMedium = bodyMedium.copy(fontFamily = f), bodySmall = bodySmall.copy(fontFamily = f),
  labelLarge = labelLarge.copy(fontFamily = f), labelMedium = labelMedium.copy(fontFamily = f),
  labelSmall = labelSmall.copy(fontFamily = f),
)

/** Wrap launcher UI so the chosen font applies everywhere. */
@Composable
fun LauncherFontProvider(ctx: Context, store: MaxStore, content: @Composable () -> Unit) {
  val family = FontCatalog.find(ctx, store.fontId).family
  CompositionLocalProvider(LocalLauncherFont provides family) {
    MaterialTheme(typography = MaterialTheme.typography.withFamily(family), content = content)
  }
}
