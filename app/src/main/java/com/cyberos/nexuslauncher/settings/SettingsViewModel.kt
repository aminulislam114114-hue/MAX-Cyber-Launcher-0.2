package com.cyberos.nexuslauncher.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cyberos.nexuslauncher.edgepanel.EdgePanelConfig
import com.cyberos.nexuslauncher.edgepanel.EdgePanelRepository
import com.cyberos.nexuslauncher.edgepanel.LauncherLayoutMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * SettingsViewModel manages user preferences for:
 * 1. Icon size (in dp, between 36dp and 64dp)
 * 2. Text label size (in sp, between 8sp and 16sp)
 * 3. Launcher Layout Mode (Orbit Ring / Arc vs 3-Column Grid)
 * 4. App name label visibility
 *
 * It bridges persistent storage via EdgePanelRepository / SharedPreferences
 * with Jetpack Compose StateFlow streams so changes in Radial Arc Panel or
 * Grid Layout are immediately shared, synchronized, and persistent.
 */
class SettingsViewModel(
  val repository: EdgePanelRepository
) : ViewModel() {

  constructor(context: Context) : this(EdgePanelRepository(context.applicationContext))

  val config: StateFlow<EdgePanelConfig> = repository.config

  val iconSizeDp: StateFlow<Int> = config
    .map { it.iconSizeDp }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = repository.config.value.iconSizeDp
    )

  val textSizeSp: StateFlow<Float> = config
    .map { it.textSizeSp }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = repository.config.value.textSizeSp
    )

  val currentLayout: StateFlow<LauncherLayoutMode> = config
    .map { it.launcherLayoutMode }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = repository.config.value.launcherLayoutMode
    )

  val showAppLabels: StateFlow<Boolean> = config
    .map { it.showAppNamesOnArc }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = repository.config.value.showAppNamesOnArc
    )

  /**
   * Update preferred application icon size and persist immediately.
   */
  fun setIconSize(sizeDp: Int) {
    val clamped = sizeDp.coerceIn(36, 64)
    repository.updateConfig { it.copy(iconSizeDp = clamped) }
  }

  /**
   * Update preferred application label text size and persist immediately.
   */
  fun setTextSize(sizeSp: Float) {
    val clamped = sizeSp.coerceIn(8f, 16f)
    repository.updateConfig { it.copy(textSizeSp = clamped) }
  }

  /**
   * Switch between Orbit Ring / Arc Layout and 3-Column Grid Layout.
   */
  fun setCurrentLayout(layoutMode: LauncherLayoutMode) {
    repository.updateConfig { it.copy(launcherLayoutMode = layoutMode) }
  }

  /**
   * Switch to Orbit Ring / Arc Home screen layout.
   */
  fun selectOrbitLayout() {
    setCurrentLayout(LauncherLayoutMode.ORBIT_RING)
  }

  /**
   * Switch to 3-Column Grid layout.
   */
  fun selectGridLayout() {
    setCurrentLayout(LauncherLayoutMode.GRID)
  }

  /**
   * Toggle between Orbit Ring and Grid layouts.
   */
  fun toggleLayoutMode() {
    val nextMode = if (currentLayout.value == LauncherLayoutMode.GRID) {
      LauncherLayoutMode.ORBIT_RING
    } else {
      LauncherLayoutMode.GRID
    }
    setCurrentLayout(nextMode)
  }

  /**
   * Toggle application name visibility below icons.
   */
  fun toggleAppLabels() {
    repository.updateConfig { it.copy(showAppNamesOnArc = !it.showAppNamesOnArc) }
  }

  /**
   * Set application name visibility explicitly.
   */
  fun setShowAppLabels(visible: Boolean) {
    repository.updateConfig { it.copy(showAppNamesOnArc = visible) }
  }

  /**
   * Reset layout preferences to factory defaults.
   */
  fun resetPreferences() {
    repository.updateConfig {
      it.copy(
        iconSizeDp = 48,
        textSizeSp = 10.5f,
        launcherLayoutMode = LauncherLayoutMode.ORBIT_RING,
        showAppNamesOnArc = true
      )
    }
  }

  class Factory(
    private val repository: EdgePanelRepository
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
        return SettingsViewModel(repository) as T
      }
      throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
  }
}
