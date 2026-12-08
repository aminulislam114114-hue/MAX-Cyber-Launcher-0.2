package com.cyberos.nexuslauncher.faceguard

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.cyberos.nexuslauncher.security.LockAccessibilityService
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Foreground service executing on-device face verification.
 * Maintains a transparent ongoing notification whenever Face Guard is active.
 */
class FaceGuardService : LifecycleService() {

  companion object {
    const val CHANNEL_ID = "face_guard_channel"
    const val NOTIF_ID = 5501
    const val ACTION_CHECK_NOW = "com.cyberos.nexuslauncher.faceguard.CHECK_NOW"
    const val EXTRA_TEST = "test_mode"
    const val EXTRA_TRIGGER_REASON = "trigger_reason"
    const val EXTRA_OPEN_FACE_GUARD_SETTINGS = "open_face_guard_settings"

    @Volatile
    var running: Boolean = false
      private set

    /**
     * Attempts to launch verification service.
     * @return `true` if started, `false` if blocked (e.g. Android 14+ background camera FGS limit).
     */
    fun start(
      context: Context,
      testMode: Boolean = false,
      triggerReason: String = "manual"
    ): Boolean {
      val appCtx = context.applicationContext ?: context
      val allowed = if (testMode) {
        FaceGuardPrefs.isEnrolled(appCtx)
      } else {
        FaceGuardPrefs.isEnabled(appCtx) && FaceGuardPrefs.isEnrolled(appCtx)
      }
      if (!allowed) {
        if (!FaceGuardPrefs.isEnabled(appCtx)) clearNotification(appCtx)
        return false
      }

      if (!FaceGuardStatusHelper.hasCameraPermission(appCtx)) {
        FaceGuardPrefs.setLastCheck(appCtx, FaceGuardPrefs.RESULT_CAMERA_ERROR)
        showPersistentStatusNotification(
          appCtx,
          "Camera permission required — tap to review Face Guard"
        )
        return false
      }

      val intent = Intent(appCtx, FaceGuardService::class.java).apply {
        action = ACTION_CHECK_NOW
        putExtra(EXTRA_TEST, testMode)
        putExtra(EXTRA_TRIGGER_REASON, triggerReason)
      }

      return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          appCtx.startForegroundService(intent)
        } else {
          appCtx.startService(intent)
        }
        true
      } catch (_: Exception) {
        if (!testMode) {
          FaceGuardPrefs.setPending(appCtx, true)
          FaceGuardPrefs.setLastCheck(appCtx, FaceGuardPrefs.RESULT_SKIPPED_BACKGROUND)
          showPersistentStatusNotification(
            appCtx,
            "Pending verification — runs automatically when MAX returns"
          )
          FaceCheckScheduler.scheduleNext(appCtx, FaceGuardPrefs.getIntervalMinutes(appCtx))
        }
        false
      }
    }

    fun stop(context: Context) {
      val appCtx = context.applicationContext ?: context
      FaceCheckScheduler.cancel(appCtx)
      FaceGuardPrefs.setPending(appCtx, false)
      appCtx.stopService(Intent(appCtx, FaceGuardService::class.java))
      clearNotification(appCtx)
    }

    fun ensureNotificationChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
          ?: return
        val channel = NotificationChannel(
          CHANNEL_ID,
          context.getString(R.string.face_guard_channel_name),
          NotificationManager.IMPORTANCE_LOW
        ).apply {
          description = context.getString(R.string.face_guard_channel_desc)
          setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
      }
    }

    fun buildStatusNotification(context: Context, status: String): Notification {
      ensureNotificationChannel(context)
      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_OPEN_FACE_GUARD_SETTINGS, true)
      }
      val pendingIntent = PendingIntent.getActivity(
        context,
        NOTIF_ID,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

      return NotificationCompat.Builder(context, CHANNEL_ID)
        .setContentTitle(context.getString(R.string.face_guard_title))
        .setContentText(status)
        .setSmallIcon(R.drawable.ic_face_guard_shield)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setCategory(NotificationCompat.CATEGORY_STATUS)
        .setContentIntent(pendingIntent)
        .build()
    }

    fun showPersistentStatusNotification(context: Context, status: String) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return
      if (!FaceGuardStatusHelper.hasNotificationPermission(context)) return
      runCatching {
        manager.notify(NOTIF_ID, buildStatusNotification(context, status))
      }
    }

    fun clearNotification(context: Context) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return
      runCatching { manager.cancel(NOTIF_ID) }
    }
  }

  private var embeddingUtil: FaceEmbeddingUtil? = null
  private var faceCapture: SilentFaceCapture? = null
  private var testMode: Boolean = false
  private val checkInFlight = AtomicBoolean(false)

  override fun onCreate() {
    super.onCreate()
    running = true
    ensureNotificationChannel(this)
    embeddingUtil = FaceEmbeddingUtil(this)
    faceCapture = SilentFaceCapture(this, this)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    super.onStartCommand(intent, flags, startId)
    testMode = intent?.getBooleanExtra(EXTRA_TEST, false) ?: false

    val initialNotification = buildStatusNotification(
      this,
      if (testMode) "Running safe verification test..." else "Verifying owner face..."
    )

    try {
      val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
      } else {
        0
      }
      ServiceCompat.startForeground(this, NOTIF_ID, initialNotification, fgsType)
    } catch (_: Exception) {
      if (!testMode) {
        FaceGuardPrefs.setPending(this, true)
        FaceGuardPrefs.setLastCheck(this, FaceGuardPrefs.RESULT_SKIPPED_BACKGROUND)
        FaceCheckScheduler.scheduleNext(this, FaceGuardPrefs.getIntervalMinutes(this))
      }
      stopSelf()
      return START_NOT_STICKY
    }

    val allowed = if (testMode) {
      FaceGuardPrefs.isEnrolled(this)
    } else {
      FaceGuardPrefs.isEnabled(this) && FaceGuardPrefs.isEnrolled(this)
    }
    if (!allowed) {
      finishCycle(keepOngoingNotification = FaceGuardPrefs.isEnabled(this))
      return START_NOT_STICKY
    }

    if (checkInFlight.compareAndSet(false, true)) {
      runFaceCheck()
    }
    return START_NOT_STICKY
  }

  private fun runFaceCheck() {
    lifecycleScope.launch {
      try {
        if (!testMode) {
          // Schedule next check upfront so the periodic chain cannot break on error
          FaceCheckScheduler.scheduleNext(
            this@FaceGuardService,
            FaceGuardPrefs.getIntervalMinutes(this@FaceGuardService)
          )
        }

        val ownerEmbedding = FaceGuardPrefs.loadOwnerEmbedding(this@FaceGuardService)
        val util = embeddingUtil
        val capture = faceCapture
        if (ownerEmbedding == null || ownerEmbedding.isEmpty() || util == null || capture == null) {
          finishCycle(keepOngoingNotification = FaceGuardPrefs.isEnabled(this@FaceGuardService))
          return@launch
        }

        if (FaceGuardPrefs.getEmbeddingMode(this@FaceGuardService) != util.engineMode) {
          FaceGuardPrefs.setLastCheck(
            this@FaceGuardService,
            FaceGuardPrefs.RESULT_REENROLL_REQUIRED
          )
          showPersistentStatusNotification(
            this@FaceGuardService,
            "Recognition engine changed — please re-enroll your face"
          )
          return@launch
        }

        val faceBitmap = capture.captureAndDetectFace()
        if (faceBitmap == null) {
          if (capture.cameraFailed) {
            FaceGuardPrefs.setLastCheck(this@FaceGuardService, FaceGuardPrefs.RESULT_CAMERA_ERROR)
            if (!testMode) FaceGuardPrefs.setPending(this@FaceGuardService, true)
            showPersistentStatusNotification(
              this@FaceGuardService,
              "Camera unavailable — will retry on Home"
            )
          } else {
            FaceGuardPrefs.setLastCheck(this@FaceGuardService, FaceGuardPrefs.RESULT_NO_FACE)
            if (!testMode) FaceGuardPrefs.setPending(this@FaceGuardService, false)
            showPersistentStatusNotification(
              this@FaceGuardService,
              "No face detected — check skipped"
            )
          }
          return@launch
        }

        val capturedEmbedding = util.getEmbedding(faceBitmap)
        if (!faceBitmap.isRecycled) {
          faceBitmap.recycle()
        }

        val score = util.similarityScore(ownerEmbedding, capturedEmbedding)
        FaceGuardPrefs.setLastScore(this@FaceGuardService, score)
        if (!testMode) FaceGuardPrefs.setPending(this@FaceGuardService, false)

        val threshold = FaceGuardPrefs.getThreshold(this@FaceGuardService)
        val matched = score >= threshold

        when {
          matched -> {
            FaceGuardPrefs.setLastCheck(
              this@FaceGuardService,
              if (testMode) FaceGuardPrefs.RESULT_TEST_MATCH else FaceGuardPrefs.RESULT_MATCH,
              score
            )
            if (!testMode) {
              showPersistentStatusNotification(
                this@FaceGuardService,
                "Owner verified • Next check in ${FaceGuardPrefs.getIntervalMinutes(this@FaceGuardService)}m"
              )
            }
          }
          testMode -> {
            FaceGuardPrefs.setLastCheck(
              this@FaceGuardService,
              FaceGuardPrefs.RESULT_TEST_MISMATCH,
              score
            )
          }
          else -> {
            val locked = lockDevice()
            FaceGuardPrefs.setLastCheck(
              this@FaceGuardService,
              if (locked) FaceGuardPrefs.RESULT_MISMATCH else FaceGuardPrefs.RESULT_MISMATCH_NO_ADMIN,
              score
            )
            showPersistentStatusNotification(
              this@FaceGuardService,
              if (locked) {
                "Unrecognized face detected — device locked"
              } else {
                "Unrecognized face! Enable Device Admin in Face Guard settings to auto-lock"
              }
            )
          }
        }
      } catch (_: Exception) {
        FaceGuardPrefs.setLastCheck(this@FaceGuardService, FaceGuardPrefs.RESULT_ERROR)
      } finally {
        checkInFlight.set(false)
        finishCycle(keepOngoingNotification = FaceGuardPrefs.isEnabled(this@FaceGuardService))
      }
    }
  }

  private fun lockDevice(): Boolean {
    val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
    return when {
      dpm != null && dpm.isAdminActive(FaceGuardAdmin.component(this)) -> {
        dpm.lockNow()
        true
      }
      LockAccessibilityService.lockScreen() -> true
      else -> false
    }
  }

  private fun finishCycle(keepOngoingNotification: Boolean) {
    if (keepOngoingNotification && FaceGuardPrefs.isEnabled(this)) {
      ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
    } else {
      ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
      clearNotification(this)
    }
    stopSelf()
  }

  override fun onDestroy() {
    super.onDestroy()
    running = false
    runCatching { faceCapture?.release() }
    runCatching { embeddingUtil?.close() }
  }
}
