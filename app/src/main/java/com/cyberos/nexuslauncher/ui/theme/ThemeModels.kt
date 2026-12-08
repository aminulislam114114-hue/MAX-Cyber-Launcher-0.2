package com.cyberos.nexuslauncher.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.runtime.compositionLocalOf
import com.example.R

/**
 * One theme = one set of images for every themed spot in the launcher.
 * A null image means "leave that spot exactly as it is" (used by the default theme).
 */
data class ThemeAssets(
  val id: String,
  val displayName: String,
  val isPremium: Boolean,
  val unlockCode: String? = null,
  @DrawableRes val previewRes: Int? = null,
  /** Home: full-screen wallpaper */
  @DrawableRes val homeWallpaperBg: Int? = null,
  /** Home: Orbit Ring center background (SYSTEM mode) */
  @DrawableRes val orbitCenterBg: Int? = null,
  /** Home: Orbit Ring action icons background (SYSTEM mode) */
  @DrawableRes val orbitIconBg: Int? = null,
  /** Home: battery / charging widget (top right) */
  @DrawableRes val chargingWidgetBg: Int? = null,
  /** Home: weather widget (top left) */
  @DrawableRes val weatherWidgetBg: Int? = null,
  /** Search screen: "Search applications" bar */
  @DrawableRes val searchBarLogo: Int? = null,
  /** Search screen: "Recently searched" card */
  @DrawableRes val recentSearchedBg: Int? = null,
  /** Search screen: "Newly installed apps" card */
  @DrawableRes val newlyInstalledBg: Int? = null,
  /** Home / Global: assistive touch icon (floating circle) */
  @DrawableRes val assistiveTouchIcon: Int? = null,
  /** Home / Global: AI flow icon (floating circle) */
  @DrawableRes val aiFlowIcon: Int? = null,
  /** App drawer: full screen background */
  @DrawableRes val drawerBackground: Int? = null,
  /** Right-to-left swipe Radial Edge Arc panel background */
  @DrawableRes val radialArcBg: Int? = null,
)

object ThemeCatalog {
  const val DEFAULT_ID = "default"
  const val SOLO_LEVELING_ID = "solo_leveling"

  val Default = ThemeAssets(
    id = DEFAULT_ID,
    displayName = "MX Default",
    isPremium = false,
    unlockCode = "0",
  )

  val SoloLeveling = ThemeAssets(
    id = SOLO_LEVELING_ID,
    displayName = "Solo Leveling",
    isPremium = true,
    unlockCode = "1",
    previewRes = R.drawable.sl_drawer_bg,
    homeWallpaperBg = R.drawable.theme_bg_solo_leveling_1,
    orbitCenterBg = R.drawable.theme_orbit_center_solo_leveling_1,
    orbitIconBg = R.drawable.theme_orbit_icon_solo_leveling_1,
    chargingWidgetBg = R.drawable.sl_charging_bg,
    weatherWidgetBg = R.drawable.sl_weather_bg,
    searchBarLogo = R.drawable.sl_search_logo,
    recentSearchedBg = R.drawable.sl_recent_card_bg,
    newlyInstalledBg = R.drawable.sl_newapps_card_bg,
    assistiveTouchIcon = R.drawable.sl_assistive_icon,
    aiFlowIcon = R.drawable.sl_ai_flow_icon,
    drawerBackground = R.drawable.sl_drawer_bg,
    radialArcBg = R.drawable.sl_radial_arc_bg,
  )

  val all: List<ThemeAssets> = listOf(Default, SoloLeveling)

  fun byId(id: String?): ThemeAssets = all.firstOrNull { it.id == id } ?: Default

  fun byCode(code: String?): ThemeAssets = when (code?.trim()) {
    "1" -> SoloLeveling
    else -> Default
  }
}

/** Read the active theme assets anywhere inside CyberOSTheme: LocalThemeAssets.current */
val LocalThemeAssets = compositionLocalOf { ThemeCatalog.Default }
