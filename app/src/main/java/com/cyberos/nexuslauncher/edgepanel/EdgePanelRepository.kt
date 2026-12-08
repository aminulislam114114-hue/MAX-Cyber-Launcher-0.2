package com.cyberos.nexuslauncher.edgepanel

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class EdgePanelRepository(context: Context) {
  private val prefs = context.getSharedPreferences("cyberos_edge_panel_prefs", Context.MODE_PRIVATE)

  private val _config = MutableStateFlow(loadConfig())
  val config: StateFlow<EdgePanelConfig> = _config.asStateFlow()

  private val _recentApps = MutableStateFlow<List<String>>(loadRecentApps())
  val recentApps: StateFlow<List<String>> = _recentApps.asStateFlow()

  private val _recentlySearchedApps = MutableStateFlow<List<String>>(loadRecentlySearchedApps())
  val recentlySearchedApps: StateFlow<List<String>> = _recentlySearchedApps.asStateFlow()

  private fun loadConfig(): EdgePanelConfig {
    val enabled = prefs.getBoolean("edge_enabled", true)

    val sensName = prefs.getString("edge_sensitivity", EdgeSwipeSensitivity.MEDIUM.name)
    val sensitivity = try {
      EdgeSwipeSensitivity.valueOf(sensName ?: EdgeSwipeSensitivity.MEDIUM.name)
    } catch (_: Exception) { EdgeSwipeSensitivity.MEDIUM }

    val areaName = prefs.getString("edge_activation_area", EdgeActivationArea.CENTER_HALF.name)
    val activationArea = try {
      EdgeActivationArea.valueOf(areaName ?: EdgeActivationArea.CENTER_HALF.name)
    } catch (_: Exception) { EdgeActivationArea.CENTER_HALF }

    val widthDp = prefs.getInt("edge_activation_width", 26)

    val sizeName = prefs.getString("edge_panel_size", EdgePanelSize.NORMAL.name)
    val panelSize = try {
      EdgePanelSize.valueOf(sizeName ?: EdgePanelSize.NORMAL.name)
    } catch (_: Exception) { EdgePanelSize.NORMAL }

    val arcRadius = prefs.getInt("edge_arc_radius", 175)
    val visibleCount = prefs.getInt("edge_visible_icons_count", 7).coerceIn(5, 11)
    val iconSize = prefs.getInt("edge_icon_size", 48).coerceIn(40, 60)

    val speedName = prefs.getString("edge_anim_speed", EdgeAnimationSpeed.NORMAL.name)
    val animSpeed = try {
      EdgeAnimationSpeed.valueOf(speedName ?: EdgeAnimationSpeed.NORMAL.name)
    } catch (_: Exception) { EdgeAnimationSpeed.NORMAL }

    val styleName = prefs.getString("edge_anim_style", EdgeAnimationStyle.SPRING_ELASTIC.name)
    val animStyle = try {
      EdgeAnimationStyle.valueOf(styleName ?: EdgeAnimationStyle.SPRING_ELASTIC.name)
    } catch (_: Exception) { EdgeAnimationStyle.SPRING_ELASTIC }

    val sound = prefs.getBoolean("edge_sound_enabled", true)
    val volume = prefs.getFloat("edge_sound_volume", 0.70f)
    val soundStyleName = prefs.getString("edge_sound_style", EdgeSoundStyle.CYBER_PORTAL.name)
    val soundStyle = try {
      EdgeSoundStyle.valueOf(soundStyleName ?: EdgeSoundStyle.CYBER_PORTAL.name)
    } catch (_: Exception) { EdgeSoundStyle.CYBER_PORTAL }
    val haptic = prefs.getBoolean("edge_haptic_enabled", true)

    val blurName = prefs.getString("edge_blur_style", EdgeBlurStyle.CYBER_NEON.name)
    val blurStyle = try {
      EdgeBlurStyle.valueOf(blurName ?: EdgeBlurStyle.CYBER_NEON.name)
    } catch (_: Exception) { EdgeBlurStyle.CYBER_NEON }

    val themeName = prefs.getString("edge_theme", EdgePanelTheme.CYBER_NEON.name)
    val theme = try {
      EdgePanelTheme.valueOf(themeName ?: EdgePanelTheme.CYBER_NEON.name)
    } catch (_: Exception) { EdgePanelTheme.CYBER_NEON }

    val pinnedSet = prefs.getStringSet("edge_pinned_apps", null)
    val pinned = pinnedSet?.toList() ?: listOf(
      "com.android.chrome",
      "com.google.android.youtube",
      "com.google.android.apps.messaging",
      "com.android.settings",
      "com.google.android.gm"
    )

    val showRails = prefs.getBoolean("edge_show_rails", true)
    val showLabels = prefs.getBoolean("edge_show_labels", true)

    val railStyleName = prefs.getString("edge_rail_style", AlphabetRailStyle.BOLD_INDUSTRIAL.name)
    val railStyle = try {
      AlphabetRailStyle.valueOf(railStyleName ?: AlphabetRailStyle.BOLD_INDUSTRIAL.name)
    } catch (_: Exception) { AlphabetRailStyle.BOLD_INDUSTRIAL }

    val textSize = prefs.getFloat("edge_text_size", 10.5f).coerceIn(8f, 16f)

    val layoutModeName = prefs.getString("launcher_layout_mode", LauncherLayoutMode.ORBIT_RING.name)
    val layoutMode = try {
      LauncherLayoutMode.valueOf(layoutModeName ?: LauncherLayoutMode.ORBIT_RING.name)
    } catch (_: Exception) { LauncherLayoutMode.ORBIT_RING }

    return EdgePanelConfig(
      enabled = enabled,
      sensitivity = sensitivity,
      activationArea = activationArea,
      activationWidthDp = widthDp,
      panelSize = panelSize,
      arcRadiusDp = arcRadius,
      visibleIconsCount = visibleCount,
      iconSizeDp = iconSize,
      animationSpeed = animSpeed,
      animationStyle = animStyle,
      soundEnabled = sound,
      soundVolume = volume,
      soundStyle = soundStyle,
      hapticEnabled = haptic,
      blurStyle = blurStyle,
      theme = theme,
      pinnedPackageNames = pinned,
      showArcRailLines = showRails,
      showAppNamesOnArc = showLabels,
      alphabetRailStyle = railStyle,
      textSizeSp = textSize,
      launcherLayoutMode = layoutMode
    )
  }

  private fun loadRecentApps(): List<String> {
    val raw = prefs.getString("edge_recent_apps", "") ?: ""
    if (raw.isBlank()) return emptyList()
    return raw.split(",").filter { it.isNotBlank() }
  }

  private fun loadRecentlySearchedApps(): List<String> {
    val raw = prefs.getString("recently_searched_apps", "") ?: ""
    if (raw.isBlank()) return emptyList()
    return raw.split(",").filter { it.isNotBlank() }
  }

  fun updateConfig(block: (EdgePanelConfig) -> EdgePanelConfig) {
    val newConfig = block(_config.value)
    _config.value = newConfig
    persistConfig(newConfig)
  }

  private fun persistConfig(c: EdgePanelConfig) {
    prefs.edit()
      .putBoolean("edge_enabled", c.enabled)
      .putString("edge_sensitivity", c.sensitivity.name)
      .putString("edge_activation_area", c.activationArea.name)
      .putInt("edge_activation_width", c.activationWidthDp)
      .putString("edge_panel_size", c.panelSize.name)
      .putInt("edge_arc_radius", c.arcRadiusDp)
      .putInt("edge_visible_icons_count", c.visibleIconsCount)
      .putInt("edge_icon_size", c.iconSizeDp)
      .putString("edge_anim_speed", c.animationSpeed.name)
      .putString("edge_anim_style", c.animationStyle.name)
      .putBoolean("edge_sound_enabled", c.soundEnabled)
      .putFloat("edge_sound_volume", c.soundVolume)
      .putString("edge_sound_style", c.soundStyle.name)
      .putBoolean("edge_haptic_enabled", c.hapticEnabled)
      .putString("edge_blur_style", c.blurStyle.name)
      .putString("edge_theme", c.theme.name)
      .putStringSet("edge_pinned_apps", c.pinnedPackageNames.toSet())
      .putBoolean("edge_show_rails", c.showArcRailLines)
      .putBoolean("edge_show_labels", c.showAppNamesOnArc)
      .putString("edge_rail_style", c.alphabetRailStyle.name)
      .putFloat("edge_text_size", c.textSizeSp)
      .putString("launcher_layout_mode", c.launcherLayoutMode.name)
      .apply()
  }

  fun togglePinApp(packageName: String) {
    val current = _config.value.pinnedPackageNames.toMutableList()
    if (current.contains(packageName)) {
      current.remove(packageName)
    } else {
      current.add(0, packageName)
    }
    updateConfig { it.copy(pinnedPackageNames = current) }
  }

  fun recordAppLaunch(packageName: String) {
    val recents = _recentApps.value.toMutableList()
    recents.remove(packageName)
    recents.add(0, packageName)
    if (recents.size > 20) {
      recents.removeAt(recents.size - 1)
    }
    _recentApps.value = recents
    prefs.edit().putString("edge_recent_apps", recents.joinToString(",")).apply()
  }

  fun recordSearchedApp(packageName: String) {
    val searched = _recentlySearchedApps.value.toMutableList()
    searched.remove(packageName)
    searched.add(0, packageName)
    if (searched.size > 15) {
      searched.removeAt(searched.size - 1)
    }
    _recentlySearchedApps.value = searched
    prefs.edit().putString("recently_searched_apps", searched.joinToString(",")).apply()
  }

  fun clearRecentlySearched() {
    _recentlySearchedApps.value = emptyList()
    prefs.edit().remove("recently_searched_apps").apply()
  }

  fun resetToDefaults() {
    prefs.edit().clear().apply()
    _config.value = loadConfig()
    _recentApps.value = emptyList()
    _recentlySearchedApps.value = emptyList()
  }
}
