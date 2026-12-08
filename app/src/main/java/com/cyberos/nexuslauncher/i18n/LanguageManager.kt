package com.cyberos.nexuslauncher.i18n

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import com.cyberos.nexuslauncher.data.MaxStore
import java.util.Locale

data class Language(val tag: String, val native: String)

/**
 * In-app language picker supporting 16 languages with locale wrapping and activity recreate.
 */
object LanguageManager {
  val all = listOf(
    Language("en", "English"), Language("bn", "বাংলা"), Language("hi", "हिन्दी"),
    Language("ar", "العربية"), Language("es", "Español"), Language("fr", "Français"),
    Language("de", "Deutsch"), Language("pt", "Português"), Language("ru", "Русский"),
    Language("zh", "中文"), Language("ja", "日本語"), Language("ko", "한국어"),
    Language("tr", "Türkçe"), Language("id", "Bahasa Indonesia"), Language("ur", "اردو"),
    Language("it", "Italiano"),
  )

  private fun savedTag(ctx: Context): String? =
    ctx.getSharedPreferences(MaxStore.PREFS, Context.MODE_PRIVATE).getString("lang", null)

  fun current(ctx: Context): Language = all.firstOrNull { it.tag == savedTag(ctx) } ?: all.first()

  fun wrap(base: Context): Context {
    val tag = savedTag(base) ?: return base
    val locale = Locale.forLanguageTag(tag)
    Locale.setDefault(locale)
    val cfg = Configuration(base.resources.configuration)
    cfg.setLocale(locale)
    cfg.setLayoutDirection(locale)
    return base.createConfigurationContext(cfg)
  }

  fun apply(activity: Activity, tag: String) {
    activity.getSharedPreferences(MaxStore.PREFS, Context.MODE_PRIVATE).edit().putString("lang", tag).apply()
    activity.recreate()
  }
}
