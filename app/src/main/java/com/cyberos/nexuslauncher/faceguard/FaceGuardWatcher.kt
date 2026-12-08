package com.cyberos.nexuslauncher.faceguard

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.core.content.ContextCompat

/**
 * 1) Registers `UnlockReceiver` (`ACTION_USER_PRESENT`) dynamically at runtime (required on Android 8+).
 * 2) Triggers pending or overdue verification when the launcher becomes visible in the foreground
 *    so checks blocked from background can execute cleanly when the user returns Home.
 */
object FaceGuardWatcher {

  private var receiver: UnlockReceiver? = null

  val isRegistered: Boolean
    get() = receiver != null

  @Synchronized
  fun register(context: Context) {
    if (receiver != null) return
    val appCtx = context.applicationContext ?: context
    val r = UnlockReceiver()
    runCatching {
      ContextCompat.registerReceiver(
        appCtx,
        r,
        IntentFilter(Intent.ACTION_USER_PRESENT),
        ContextCompat.RECEIVER_NOT_EXPORTED
      )
      receiver = r
    }
  }

  @Synchronized
  fun unregister(context: Context) {
    val current = receiver ?: return
    val appCtx = context.applicationContext ?: context
    runCatching { appCtx.unregisterReceiver(current) }
    receiver = null
  }

  fun onLauncherVisible(context: Context) {
    val c = context.applicationContext ?: context
    if (!FaceGuardPrefs.isEnabled(c) || !FaceGuardPrefs.isEnrolled(c)) return
    if (FaceGuardService.running) return

    val km = c.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return
    val pm = c.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
    if (km.isKeyguardLocked || !pm.isInteractive) return

    val intervalMs = FaceGuardPrefs.getIntervalMinutes(c) * 60_000L
    val lastCheck = FaceGuardPrefs.getLastCheckTime(c)
    val overdue = lastCheck == 0L || (System.currentTimeMillis() - lastCheck > intervalMs)
    if (FaceGuardPrefs.isPending(c) || overdue) {
      FaceGuardService.start(c, testMode = false, triggerReason = "launcher_visible")
    }
  }
}
