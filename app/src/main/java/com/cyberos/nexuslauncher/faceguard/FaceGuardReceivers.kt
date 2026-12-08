package com.cyberos.nexuslauncher.faceguard

import android.Manifest
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.R

/**
 * Runtime broadcast receiver for `ACTION_USER_PRESENT` (unlock event).
 * Registered dynamically via `FaceGuardWatcher.register(context)` because Android 8+ stops
 * delivering `USER_PRESENT` to static manifest receivers.
 */
class UnlockReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Intent.ACTION_USER_PRESENT) return
    if (!FaceGuardPrefs.isEnabled(context) || !FaceGuardPrefs.isEnrolled(context)) return
    if (!FaceGuardPrefs.shouldTriggerAndMark(context)) return
    FaceGuardService.start(context, testMode = false, triggerReason = "unlock")
  }
}

/**
 * Re-arms `FaceGuardWatcher`, ongoing status notification, and `FaceCheckScheduler`
 * after device reboot (`BOOT_COMPLETED`).
 */
class BootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action == Intent.ACTION_BOOT_COMPLETED &&
      FaceGuardPrefs.isEnabled(context) &&
      FaceGuardPrefs.isEnrolled(context)
    ) {
      FaceGuardWatcher.register(context)
      FaceCheckScheduler.scheduleNext(context, FaceGuardPrefs.getIntervalMinutes(context))
      FaceGuardStatusHelper.syncProtectionState(context)
    }
  }
}

/**
 * Device Admin receiver required to execute `DevicePolicyManager.lockNow()` when an
 * unrecognized face is detected.
 */
class FaceGuardDeviceAdminReceiver : DeviceAdminReceiver() {
  override fun onEnabled(context: Context, intent: Intent) {
    super.onEnabled(context, intent)
    FaceGuardStatusHelper.syncProtectionState(context)
  }

  override fun onDisabled(context: Context, intent: Intent) {
    super.onDisabled(context, intent)
    FaceGuardStatusHelper.syncProtectionState(context)
  }
}

object FaceGuardAdmin {
  fun component(context: Context): ComponentName =
    ComponentName(context, FaceGuardDeviceAdminReceiver::class.java)

  fun isActive(context: Context): Boolean {
    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
      ?: return false
    return dpm.isAdminActive(component(context))
  }

  fun requestIntent(context: Context): Intent =
    Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
      putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component(context))
      putExtra(
        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
        context.getString(R.string.face_guard_admin_desc)
      )
    }
}

object FaceGuardStatusHelper {

  fun isDeviceAdminActive(context: Context): Boolean = FaceGuardAdmin.isActive(context)

  fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

  fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.POST_NOTIFICATIONS
    ) == PackageManager.PERMISSION_GRANTED
  }

  fun buildDeviceAdminIntent(context: Context): Intent = FaceGuardAdmin.requestIntent(context)

  fun registerDynamicUnlockReceiver(context: Context) {
    FaceGuardWatcher.register(context)
  }

  fun syncProtectionState(context: Context) {
    val appCtx = context.applicationContext ?: context
    if (FaceGuardPrefs.isEnabled(appCtx) && FaceGuardPrefs.isEnrolled(appCtx)) {
      FaceGuardService.showPersistentStatusNotification(
        appCtx,
        if (FaceGuardAdmin.isActive(appCtx)) {
          "Protection active • Next check in ${FaceGuardPrefs.getIntervalMinutes(appCtx)}m"
        } else {
          "Monitoring active • Enable Device Admin for instant lock"
        }
      )
    } else {
      FaceGuardService.clearNotification(appCtx)
    }
  }
}
