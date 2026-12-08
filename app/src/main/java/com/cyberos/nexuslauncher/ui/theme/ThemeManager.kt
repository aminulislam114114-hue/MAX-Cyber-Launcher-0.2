package com.cyberos.nexuslauncher.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Centralized Manager for Theme State, Custom Theme CRUD & Persistence.
 */
class ThemeManager private constructor(context: Context) {

  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences("cyberos_theme_storage", Context.MODE_PRIVATE)

  private val _customThemes = MutableStateFlow<List<LauncherThemeColors>>(emptyList())
  val customThemes: StateFlow<List<LauncherThemeColors>> = _customThemes.asStateFlow()

  private val _currentTheme = MutableStateFlow(PresetThemes.CYBER)
  val currentTheme: StateFlow<LauncherThemeColors> = _currentTheme.asStateFlow()

  init {
    loadThemesFromStorage()
  }

  private fun loadThemesFromStorage() {
    // 1. Load Custom Themes
    val savedCustomSet = prefs.getStringSet(KEY_CUSTOM_THEMES, emptySet()) ?: emptySet()
    val loadedCustomList = savedCustomSet.mapNotNull { json ->
      LauncherThemeColors.fromJson(json)
    }.sortedBy { it.name.lowercase() }
    _customThemes.value = loadedCustomList

    // 2. Load Selected Theme ID
    val selectedId = prefs.getString(KEY_SELECTED_THEME_ID, PresetThemes.CYBER.id) ?: PresetThemes.CYBER.id
    val activeCustomJson = prefs.getString(KEY_ACTIVE_CUSTOM_JSON, null)

    val restoredTheme: LauncherThemeColors = when {
      // If there's an active custom working copy saved
      activeCustomJson != null && selectedId.startsWith("custom_") -> {
        LauncherThemeColors.fromJson(activeCustomJson)
          ?: loadedCustomList.find { it.id == selectedId }
          ?: PresetThemes.CYBER
      }
      // Preset match
      PresetThemes.findById(selectedId) != null -> {
        PresetThemes.findById(selectedId) ?: PresetThemes.CYBER
      }
      // Custom theme match
      else -> {
        loadedCustomList.find { it.id == selectedId } ?: PresetThemes.CYBER
      }
    }

    _currentTheme.value = restoredTheme
  }

  /**
   * Apply a preset theme or saved custom theme by ID
   */
  fun selectTheme(themeId: String) {
    val preset = PresetThemes.findById(themeId)
    if (preset != null) {
      _currentTheme.value = preset
      prefs.edit()
        .putString(KEY_SELECTED_THEME_ID, preset.id)
        .remove(KEY_ACTIVE_CUSTOM_JSON)
        .apply()
      return
    }

    val custom = _customThemes.value.find { it.id == themeId }
    if (custom != null) {
      _currentTheme.value = custom
      prefs.edit()
        .putString(KEY_SELECTED_THEME_ID, custom.id)
        .putString(KEY_ACTIVE_CUSTOM_JSON, custom.toJson())
        .apply()
    }
  }

  /**
   * Update one of the 7 color slots for the current active theme.
   * If a preset is active, it promotes it to a working custom copy.
   */
  fun updateColor(slot: ThemeColorSlot, newColor: Color) {
    val curr = _currentTheme.value
    val updated = if (curr.isCustom) {
      curr.copyWithSlotColor(slot, newColor)
    } else {
      // Transition from preset to working custom theme
      curr.copyWithSlotColor(slot, newColor).copy(
        id = "custom_working_${System.currentTimeMillis()}",
        name = "${curr.name} (Customized)",
        isCustom = true
      )
    }

    _currentTheme.value = updated
    prefs.edit()
      .putString(KEY_SELECTED_THEME_ID, updated.id)
      .putString(KEY_ACTIVE_CUSTOM_JSON, updated.toJson())
      .apply()

    // If an existing saved custom theme matches this ID, update it in the list too
    val existingIndex = _customThemes.value.indexOfFirst { it.id == updated.id }
    if (existingIndex >= 0) {
      val mutableList = _customThemes.value.toMutableList()
      mutableList[existingIndex] = updated
      saveCustomListToStorage(mutableList)
    }
  }

  /**
   * Save current theme colors as a named custom theme
   */
  fun saveCurrentAsCustomTheme(name: String): LauncherThemeColors {
    val cleanName = name.trim().ifBlank { "Custom Theme" }
    val newId = "custom_${UUID.randomUUID()}"
    val curr = _currentTheme.value

    val newCustomTheme = curr.copy(
      id = newId,
      name = cleanName,
      isCustom = true
    )

    val updatedList = _customThemes.value + newCustomTheme
    saveCustomListToStorage(updatedList)

    _currentTheme.value = newCustomTheme
    prefs.edit()
      .putString(KEY_SELECTED_THEME_ID, newId)
      .putString(KEY_ACTIVE_CUSTOM_JSON, newCustomTheme.toJson())
      .apply()

    return newCustomTheme
  }

  /**
   * Update an existing custom theme's attributes
   */
  fun updateCustomTheme(theme: LauncherThemeColors) {
    val mutableList = _customThemes.value.toMutableList()
    val index = mutableList.indexOfFirst { it.id == theme.id }
    if (index >= 0) {
      mutableList[index] = theme
    } else {
      mutableList.add(theme)
    }
    saveCustomListToStorage(mutableList)

    if (_currentTheme.value.id == theme.id) {
      _currentTheme.value = theme
      prefs.edit().putString(KEY_ACTIVE_CUSTOM_JSON, theme.toJson()).apply()
    }
  }

  /**
   * Delete a custom theme by ID
   */
  fun deleteCustomTheme(themeId: String) {
    val updatedList = _customThemes.value.filter { it.id != themeId }
    saveCustomListToStorage(updatedList)

    // If deleting the active theme, revert to Cyber preset
    if (_currentTheme.value.id == themeId) {
      selectTheme(PresetThemes.CYBER.id)
    }
  }

  /**
   * Reset the theme to factory Cyber preset and clear custom working draft
   */
  fun resetToDefaultTheme() {
    _currentTheme.value = PresetThemes.CYBER
    prefs.edit()
      .putString(KEY_SELECTED_THEME_ID, PresetThemes.CYBER.id)
      .remove(KEY_ACTIVE_CUSTOM_JSON)
      .apply()
  }

  private fun saveCustomListToStorage(list: List<LauncherThemeColors>) {
    _customThemes.value = list
    val jsonSet = list.map { it.toJson() }.toSet()
    prefs.edit().putStringSet(KEY_CUSTOM_THEMES, jsonSet).apply()
  }

  companion object {
    private const val KEY_SELECTED_THEME_ID = "selected_theme_id"
    private const val KEY_CUSTOM_THEMES = "saved_custom_themes_set"
    private const val KEY_ACTIVE_CUSTOM_JSON = "active_custom_theme_json"

    @Volatile
    private var instance: ThemeManager? = null

    fun getInstance(context: Context): ThemeManager {
      return instance ?: synchronized(this) {
        instance ?: ThemeManager(context.applicationContext).also { instance = it }
      }
    }
  }
}
