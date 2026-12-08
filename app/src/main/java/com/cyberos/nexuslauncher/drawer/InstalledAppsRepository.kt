package com.cyberos.nexuslauncher.drawer

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.collection.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

class InstalledAppsRepository(private val context: Context) {

  private val prefs = context.getSharedPreferences("cyberos_installed_apps_prefs", Context.MODE_PRIVATE)

  private val _appsList = MutableStateFlow<List<AppItem>>(emptyList())
  val appsList: StateFlow<List<AppItem>> = _appsList.asStateFlow()

  private val stateLock = Any()
  private val _customLabels = mutableMapOf<String, String>()
  private val _favorites = mutableSetOf<String>()
  private val _customCategories = mutableMapOf<String, AppCategory>()

  // In-memory icon cache to eliminate repeated image decodings
  private val iconCache = LruCache<String, ImageBitmap>(300)

  init {
    loadCustomizations()
  }

  private fun loadCustomizations() {
    prefs.getString("custom_labels_json", null)?.let { raw ->
      try {
        val obj = JSONObject(raw)
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val v = obj.optString(k, "")
          if (v.isNotBlank()) _customLabels[k] = v
        }
      } catch (_: Exception) {}
    }

    prefs.getStringSet("favorites_set", null)?.let { set ->
      _favorites.addAll(set)
    }

    prefs.getString("custom_categories_json", null)?.let { raw ->
      try {
        val obj = JSONObject(raw)
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val catName = obj.optString(k, "")
          try {
            _customCategories[k] = AppCategory.valueOf(catName)
          } catch (_: Exception) {}
        }
      } catch (_: Exception) {}
    }
  }

  private fun saveCustomLabels() {
    val obj = JSONObject()
    _customLabels.forEach { (k, v) -> obj.put(k, v) }
    prefs.edit().putString("custom_labels_json", obj.toString()).apply()
  }

  private fun saveFavorites() {
    prefs.edit().putStringSet("favorites_set", _favorites.toSet()).apply()
  }

  private fun saveCustomCategories() {
    val obj = JSONObject()
    _customCategories.forEach { (k, v) -> obj.put(k, v.name) }
    prefs.edit().putString("custom_categories_json", obj.toString()).apply()
  }

  suspend fun loadApps() = withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN, null).apply {
      addCategory(Intent.CATEGORY_LAUNCHER)
    }

    val resolveInfos: List<ResolveInfo> = try {
      pm.queryIntentActivities(intent, 0)
    } catch (e: Exception) {
      emptyList()
    }

    val (labelsSnapshot, favoritesSnapshot, categoriesSnapshot) = synchronized(stateLock) {
      Triple(_customLabels.toMap(), _favorites.toSet(), _customCategories.toMap())
    }

    // Step 1: Rapid metadata extraction (instantly show list on UI without waiting for drawables)
    val appItems = resolveInfos.mapNotNull { resolveInfo ->
      val pkg = resolveInfo.activityInfo.packageName
      if (pkg == context.packageName) return@mapNotNull null

      val appLabel = resolveInfo.loadLabel(pm).toString()
      val isSystem = (resolveInfo.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
      val category = categoriesSnapshot[pkg] ?: inferCategory(pkg, isSystem)
      val firstInstallTime = try {
        val pkgInfo = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
          pm.getPackageInfo(pkg, android.content.pm.PackageManager.PackageInfoFlags.of(0))
        } else {
          @Suppress("DEPRECATION")
          pm.getPackageInfo(pkg, 0)
        }
        pkgInfo.firstInstallTime
      } catch (_: Exception) {
        0L
      }

      AppItem(
        packageName = pkg,
        activityName = resolveInfo.activityInfo.name,
        label = appLabel,
        customLabel = labelsSnapshot[pkg],
        icon = null,
        bitmapIcon = iconCache.get(pkg),
        category = category,
        isFavorite = favoritesSnapshot.contains(pkg),
        installTime = firstInstallTime,
        isSystemApp = isSystem
      )
    }.sortedBy { it.displayName.lowercase() }

    val effectiveAppItems = if (appItems.isEmpty()) {
      listOf(
        AppItem("com.android.chrome", "", "Chrome", category = AppCategory.TOOLS),
        AppItem("com.google.android.youtube", "", "YouTube", category = AppCategory.MEDIA),
        AppItem("com.android.settings", "", "Settings", category = AppCategory.SYSTEM),
        AppItem("com.google.android.dialer", "", "Phone", category = AppCategory.SOCIAL),
        AppItem("com.google.android.apps.messaging", "", "Messages", category = AppCategory.SOCIAL),
        AppItem("com.android.camera2", "", "Camera", category = AppCategory.MEDIA),
        AppItem("com.google.android.apps.photos", "", "Gallery", category = AppCategory.MEDIA),
        AppItem("com.android.calculator2", "", "Calculator", category = AppCategory.TOOLS)
      ).map { fallback ->
        fallback.copy(
          customLabel = labelsSnapshot[fallback.packageName],
          isFavorite = favoritesSnapshot.contains(fallback.packageName),
          category = categoriesSnapshot[fallback.packageName] ?: fallback.category
        )
      }.sortedBy { it.displayName.lowercase() }
    } else {
      appItems
    }

    _appsList.value = effectiveAppItems

    // Step 2: Background async icon decoding & caching in chunked batches
    val decodedIcons = effectiveAppItems.associate { item ->
      val cached = iconCache.get(item.packageName)
      if (cached != null) {
        item.packageName to Pair<Drawable?, ImageBitmap?>(item.icon, cached)
      } else {
        try {
          val resInfo = resolveInfos.firstOrNull { it.activityInfo.packageName == item.packageName }
          val drawable = resInfo?.loadIcon(pm) ?: runCatching { pm.getApplicationIcon(item.packageName) }.getOrNull()
          val decodedBitmap = drawable?.toOptimizedImageBitmap(96)
          if (decodedBitmap != null) {
            iconCache.put(item.packageName, decodedBitmap)
          }
          item.packageName to Pair(drawable, decodedBitmap)
        } catch (_: Exception) {
          item.packageName to Pair(item.icon, item.bitmapIcon)
        }
      }
    }

    val updatedList = synchronized(stateLock) {
      effectiveAppItems.map { item ->
        val (drawable, bmp) = decodedIcons[item.packageName] ?: Pair(item.icon, item.bitmapIcon)
        item.copy(
          icon = drawable,
          bitmapIcon = bmp,
          customLabel = _customLabels[item.packageName],
          isFavorite = _favorites.contains(item.packageName),
          category = _customCategories[item.packageName] ?: item.category
        )
      }.sortedBy { it.displayName.lowercase() }
    }

    _appsList.value = updatedList
  }

  private fun Drawable.toOptimizedImageBitmap(sizePx: Int): ImageBitmap? {
    return try {
      if (this is BitmapDrawable && bitmap != null) {
        val bmp = if (bitmap.width == sizePx && bitmap.height == sizePx) {
          bitmap
        } else {
          Bitmap.createScaledBitmap(bitmap, sizePx, sizePx, true)
        }
        bmp.asImageBitmap()
      } else {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        setBounds(0, 0, sizePx, sizePx)
        draw(canvas)
        bitmap.asImageBitmap()
      }
    } catch (_: Throwable) {
      null
    }
  }

  private fun inferCategory(packageName: String, isSystem: Boolean): AppCategory {
    val lower = packageName.lowercase()
    return when {
      lower.contains("camera") || lower.contains("gallery") || lower.contains("video") || lower.contains("music") || lower.contains("youtube") -> AppCategory.MEDIA
      lower.contains("message") || lower.contains("dialer") || lower.contains("contact") || lower.contains("whatsapp") || lower.contains("telegram") || lower.contains("twitter") || lower.contains("instagram") -> AppCategory.SOCIAL
      lower.contains("game") || lower.contains("play.games") -> AppCategory.GAMES
      isSystem || lower.contains("android") || lower.contains("settings") -> AppCategory.SYSTEM
      else -> AppCategory.TOOLS
    }
  }

  fun renameApp(packageName: String, newName: String) {
    synchronized(stateLock) {
      if (newName.isBlank()) {
        _customLabels.remove(packageName)
      } else {
        _customLabels[packageName] = newName
      }
      saveCustomLabels()
      _appsList.value = _appsList.value.map {
        if (it.packageName == packageName) it.copy(customLabel = newName.takeIf { s -> s.isNotBlank() }) else it
      }.sortedBy { it.displayName.lowercase() }
    }
  }

  fun toggleFavorite(packageName: String) {
    synchronized(stateLock) {
      if (_favorites.contains(packageName)) {
        _favorites.remove(packageName)
      } else {
        _favorites.add(packageName)
      }
      saveFavorites()
      _appsList.value = _appsList.value.map {
        if (it.packageName == packageName) it.copy(isFavorite = _favorites.contains(packageName)) else it
      }
    }
  }

  fun setCategory(packageName: String, category: AppCategory) {
    synchronized(stateLock) {
      _customCategories[packageName] = category
      saveCustomCategories()
      _appsList.value = _appsList.value.map {
        if (it.packageName == packageName) it.copy(category = category) else it
      }
    }
  }
}
