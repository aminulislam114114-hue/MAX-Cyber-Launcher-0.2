package com.cyberos.nexuslauncher.data

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppInfo(val pkg: String, val label: String, val installTime: Long)

object AppRepository {
  suspend fun load(ctx: Context): List<AppInfo> = withContext(Dispatchers.IO) {
    val pm = ctx.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    runCatching {
      pm.queryIntentActivities(intent, 0)
        .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
        .distinctBy { it.first }
        .filter { it.first != ctx.packageName }
        .map { (pkg, label) ->
          AppInfo(
            pkg = pkg,
            label = label,
            installTime = runCatching { pm.getPackageInfo(pkg, 0).firstInstallTime }.getOrDefault(0L)
          )
        }
    }.getOrDefault(emptyList())
  }

  fun launch(ctx: Context, pkg: String) {
    ctx.packageManager.getLaunchIntentForPackage(pkg)?.let {
      it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { ctx.startActivity(it) }
    }
  }
}

/** Small in-memory icon cache so scrolling never decodes icons on the main thread. */
object AppIcons {
  private val cache = LruCache<String, ImageBitmap>(300)
  private fun key(pkg: String, stamp: Long) = "$pkg#$stamp"

  fun peek(pkg: String, stamp: Long): ImageBitmap? = cache.get(key(pkg, stamp))

  suspend fun get(ctx: Context, store: MaxStore, pkg: String): ImageBitmap? = withContext(Dispatchers.Default) {
    val stamp = store.iconStamp[pkg] ?: 0L
    cache.get(key(pkg, stamp)) ?: runCatching {
      val file = store.iconFile(pkg)
      val bmp = if (file.exists()) BitmapFactory.decodeFile(file.path)
      else ctx.packageManager.getApplicationIcon(pkg).toBitmap(128, 128)
      bmp?.asImageBitmap()
    }.getOrNull()?.also { cache.put(key(pkg, stamp), it) }
  }

  suspend fun preload(ctx: Context, store: MaxStore, pkgs: List<String>) {
    pkgs.forEach { get(ctx, store, it) }
  }

  fun clear() {
    cache.evictAll()
  }
}

@Composable
fun rememberAppIcon(pkg: String): ImageBitmap? {
  val ctx = LocalContext.current
  val store = remember(ctx) { MaxStore.get(ctx) }
  val stamp = store.iconStamp[pkg] ?: 0L
  return produceState(AppIcons.peek(pkg, stamp), pkg, stamp) {
    value = AppIcons.get(ctx, store, pkg)
  }.value
}

@Composable
fun rememberInstalledApps(): List<AppInfo> {
  val ctx = LocalContext.current
  return produceState(emptyList<AppInfo>()) { value = AppRepository.load(ctx) }.value
}
