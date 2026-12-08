package com.cyberos.nexuslauncher.faceguard

import android.app.KeyguardManager
import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

object FaceCheckScheduler {

  internal const val WORK_NAME = "face_guard_periodic_check"

  fun scheduleNext(context: Context, intervalMinutes: Long) {
    val safeMinutes = intervalMinutes.coerceIn(
      FaceGuardPrefs.MIN_INTERVAL_MINUTES,
      FaceGuardPrefs.MAX_INTERVAL_MINUTES
    )
    val request = OneTimeWorkRequestBuilder<FaceCheckWorker>()
      .setInitialDelay(safeMinutes, TimeUnit.MINUTES)
      .setConstraints(
        Constraints.Builder()
          .setRequiresBatteryNotLow(false)
          .build()
      )
      .build()

    runCatching {
      WorkManager.getInstance(context).enqueueUniqueWork(
        WORK_NAME,
        ExistingWorkPolicy.REPLACE,
        request
      )
    }
  }

  fun cancel(context: Context) {
    runCatching {
      WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
  }
}

/**
 * Periodic worker that verifies if the device is currently unlocked; if locked, skips camera
 * capture and reschedules cleanly. If unlocked, starts FaceGuardService safely.
 */
class FaceCheckWorker(
  appContext: Context,
  params: WorkerParameters
) : Worker(appContext, params) {

  override fun doWork(): Result {
    val context = applicationContext
    if (!FaceGuardPrefs.isEnabled(context) || !FaceGuardPrefs.isEnrolled(context)) {
      FaceGuardService.clearNotification(context)
      return Result.success()
    }

    val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    if (keyguardManager?.isKeyguardLocked == true) {
      FaceCheckScheduler.scheduleNext(context, FaceGuardPrefs.getIntervalMinutes(context))
      return Result.success()
    }

    if (!FaceGuardService.start(context, testMode = false, triggerReason = "periodic")) {
      FaceCheckScheduler.scheduleNext(context, FaceGuardPrefs.getIntervalMinutes(context))
    }
    return Result.success()
  }
}
