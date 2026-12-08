package com.cyberos.nexuslauncher.theme

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

sealed class RedeemResult {
    data class Success(val theme: ThemeAssets) : RedeemResult()
    object Invalid : RedeemResult()
}

/**
 * Keeps the unlocked premium themes and the active theme (saved in SharedPreferences).
 * State is Compose-observable, so changing the theme updates the whole launcher instantly.
 */
class PremiumThemeManager private constructor(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val unlockedIds = mutableStateListOf<String>().apply {
        addAll(prefs.getStringSet(KEY_UNLOCKED, emptySet()).orEmpty())
    }

    var activeThemeId: String by mutableStateOf(
        prefs.getString(KEY_ACTIVE, ThemeCatalog.DEFAULT_ID) ?: ThemeCatalog.DEFAULT_ID
    )
        private set

    /** The theme currently applied (falls back to default if it is locked/unknown). */
    val activeAssets: ThemeAssets
        get() {
            val theme = ThemeCatalog.byId(activeThemeId)
            return if (isUnlocked(theme)) theme else ThemeCatalog.Default
        }

    fun isUnlocked(theme: ThemeAssets): Boolean =
        !theme.isPremium || unlockedIds.contains(theme.id)

    /** Apply an already unlocked (or free) theme. Returns false if it is still locked. */
    fun apply(theme: ThemeAssets): Boolean {
        if (!isUnlocked(theme)) return false
        activeThemeId = theme.id
        prefs.edit().putString(KEY_ACTIVE, theme.id).apply()
        return true
    }

    /** Enter a premium code. On success the theme is unlocked and applied. */
    fun redeem(code: String): RedeemResult {
        val entered = code.trim()
        val theme = ThemeCatalog.all.firstOrNull { it.isPremium && it.unlockCode == entered }
            ?: return RedeemResult.Invalid
        if (!unlockedIds.contains(theme.id)) {
            unlockedIds.add(theme.id)
            prefs.edit().putStringSet(KEY_UNLOCKED, unlockedIds.toSet()).apply()
        }
        apply(theme)
        return RedeemResult.Success(theme)
    }

    companion object {
        private const val PREFS = "mx_premium_theme"
        private const val KEY_UNLOCKED = "unlocked_ids"
        private const val KEY_ACTIVE = "active_id"

        @Volatile
        private var instance: PremiumThemeManager? = null

        fun get(context: Context): PremiumThemeManager =
            instance ?: synchronized(this) {
                instance ?: PremiumThemeManager(context).also { instance = it }
            }
    }
}

/** Read the active theme anywhere inside LauncherThemeProvider: LocalThemeAssets.current */
val LocalThemeAssets = compositionLocalOf { ThemeCatalog.Default }
