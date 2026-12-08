package com.cyberos.nexuslauncher.ui.theme

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.example.R
import org.json.JSONArray
import org.json.JSONObject

data class HomeBackgroundTheme(
  val code: String,
  val name: String,
  val banglaSubtitle: String,
  val drawableRes: Int? = null,
  val orbitCenterDrawableRes: Int? = null,
  val orbitIconDrawableRes: Int? = null,
  val customImageUri: String? = null,
  val accentColor: Color = NeonCyan,
  val isCustomCreated: Boolean = false
)

object PremiumThemeCatalog {

  private const val PREFS_NAME = "cyberos_custom_home_themes"
  private const val KEY_CUSTOM_LIST = "custom_home_themes_json"

  val DEFAULT_CLEAN = HomeBackgroundTheme(
    code = "0",
    name = "Default Clean",
    banglaSubtitle = "হোম ব্যাকগ্রাউন্ড থিম বন্ধ",
    drawableRes = null,
    accentColor = Color(0xFF22D3EE)
  )

  val SOLO_LEVELING = HomeBackgroundTheme(
    code = "1",
    name = "Solo Leveling",
    banglaSubtitle = "হোম স্ক্রিন ব্যাকগ্রাউন্ড থিম",
    drawableRes = R.drawable.theme_bg_solo_leveling_1,
    orbitCenterDrawableRes = R.drawable.theme_orbit_center_solo_leveling_1,
    orbitIconDrawableRes = R.drawable.theme_orbit_icon_solo_leveling_1,
    accentColor = Color(0xFF38BDF8)
  )

  val BUILT_IN_THEMES: List<HomeBackgroundTheme> = listOf(
    SOLO_LEVELING,
    DEFAULT_CLEAN
  )

  fun findByCode(
    code: String,
    customThemes: List<HomeBackgroundTheme> = emptyList()
  ): HomeBackgroundTheme? {
    return BUILT_IN_THEMES.firstOrNull { it.code == code }
      ?: customThemes.firstOrNull { it.code == code }
  }

  fun resolveActiveTheme(
    context: Context,
    code: String
  ): HomeBackgroundTheme {
    if (code == "0" || code.isBlank()) return DEFAULT_CLEAN
    BUILT_IN_THEMES.firstOrNull { it.code == code }?.let { return it }
    return loadCustomThemes(context).firstOrNull { it.code == code } ?: DEFAULT_CLEAN
  }

  fun loadCustomThemes(context: Context): List<HomeBackgroundTheme> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_CUSTOM_LIST, null) ?: return emptyList()
    return try {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val code = obj.optString("code", "").trim()
          val name = obj.optString("name", "").trim()
          val uri = obj.optString("uri", "").trim()
          if (code.isNotEmpty() && name.isNotEmpty() && uri.isNotEmpty()) {
            add(
              HomeBackgroundTheme(
                code = code,
                name = name,
                banglaSubtitle = "কাস্টম হোম স্ক্রিন থিম",
                drawableRes = null,
                customImageUri = uri,
                accentColor = Color(0xFF22D3EE),
                isCustomCreated = true
              )
            )
          }
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun saveCustomTheme(
    context: Context,
    name: String,
    code: String,
    imageUri: String
  ): HomeBackgroundTheme {
    val cleanCode = code.trim().ifEmpty { System.currentTimeMillis().toString().takeLast(4) }
    val cleanName = name.trim().ifEmpty { "Theme $cleanCode" }
    val newEntry = HomeBackgroundTheme(
      code = cleanCode,
      name = cleanName,
      banglaSubtitle = "কাস্টম হোম স্ক্রিন থিম",
      drawableRes = null,
      customImageUri = imageUri,
      accentColor = Color(0xFF22D3EE),
      isCustomCreated = true
    )
    val existing = loadCustomThemes(context).filterNot { it.code == cleanCode }
    val updated = listOf(newEntry) + existing
    persistCustomList(context, updated)
    return newEntry
  }

  fun deleteCustomTheme(context: Context, code: String) {
    val remaining = loadCustomThemes(context).filterNot { it.code == code }
    persistCustomList(context, remaining)
  }

  private fun persistCustomList(context: Context, list: List<HomeBackgroundTheme>) {
    val arr = JSONArray()
    list.forEach { item ->
      val obj = JSONObject()
      obj.put("code", item.code)
      obj.put("name", item.name)
      obj.put("uri", item.customImageUri ?: "")
      arr.put(obj)
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_CUSTOM_LIST, arr.toString())
      .apply()
  }
}
