package com.cyberos.nexuslauncher.theme

import androidx.annotation.DrawableRes
import com.cyberos.nexuslauncher.R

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
    /** Home: assistive touch icon (left circle) */
    @DrawableRes val assistiveTouchIcon: Int? = null,
    /** Home: AI flow icon (right circle) */
    @DrawableRes val aiFlowIcon: Int? = null,
    /** App drawer: full screen background */
    @DrawableRes val drawerBackground: Int? = null,
)

object ThemeCatalog {
    const val DEFAULT_ID = "default"
    const val SOLO_LEVELING_ID = "solo_leveling"

    val Default = ThemeAssets(
        id = DEFAULT_ID,
        displayName = "MX Default",
        isPremium = false,
    )

    val SoloLeveling = ThemeAssets(
        id = SOLO_LEVELING_ID,
        displayName = "Solo Leveling",
        isPremium = true,
        unlockCode = "1",
        previewRes = R.drawable.sl_drawer_bg,
        chargingWidgetBg = R.drawable.sl_charging_bg,
        weatherWidgetBg = R.drawable.sl_weather_bg,
        searchBarLogo = R.drawable.sl_search_logo,
        recentSearchedBg = R.drawable.sl_recent_card_bg,
        newlyInstalledBg = R.drawable.sl_newapps_card_bg,
        assistiveTouchIcon = R.drawable.sl_assistive_icon,
        aiFlowIcon = R.drawable.sl_ai_flow_icon,
        drawerBackground = R.drawable.sl_drawer_bg,
    )

    val all: List<ThemeAssets> = listOf(Default, SoloLeveling)

    fun byId(id: String?): ThemeAssets = all.firstOrNull { it.id == id } ?: Default
}
