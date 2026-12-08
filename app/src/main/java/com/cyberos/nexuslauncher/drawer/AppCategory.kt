package com.cyberos.nexuslauncher.drawer

import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap

enum class AppCategory(val id: String, val title: String) {
  ALL("all", "ALL APPS"),
  SYSTEM("system", "SYSTEM"),
  TOOLS("tools", "TOOLS"),
  SOCIAL("social", "COMM / SOCIAL"),
  MEDIA("media", "MEDIA"),
  GAMES("games", "GAMES"),
  FAVORITES("favorites", "FAVORITES")
}

data class AppItem(
  val packageName: String,
  val activityName: String,
  val label: String,
  val customLabel: String? = null,
  val icon: Drawable? = null,
  val bitmapIcon: ImageBitmap? = null,
  val category: AppCategory = AppCategory.TOOLS,
  val isFavorite: Boolean = false,
  val isHidden: Boolean = false,
  val installTime: Long = 0L,
  val isSystemApp: Boolean = false
) {
  val displayName: String
    get() = customLabel ?: label
}
