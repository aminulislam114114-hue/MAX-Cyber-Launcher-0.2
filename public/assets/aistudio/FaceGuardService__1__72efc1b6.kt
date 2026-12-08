package com.cyberos.nexuslauncher.faceguard

import android.app.*
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.cyberos.nexuslauncher.R
import kotlinx.coroutines.launch

/**
 * FaceGuard Foreground Service.
 * ⚠️ নোটিফিকেশন বাধ্যতামূলক ও ongoing — ফিচার কখনো গোপন নয়।
 *
 * FIX: ব্যাকগ্রাউন্ড থেকে start ব্লক হলে ক্র্যাশ না করে pending চিহ্নিত করে।
 * FIX: ক্যামেরা ব্যর্থ হলে "no_face" না দেখিয়ে "camera_error" দেখায়।
 * FIX: পরের চেক শুরুতেই শিডিউল হয়, তাই চেইন ভাঙে না।
 * FIX: threshold এখন Settings থেকে বদলানো যায়; টেস্ট মোডে লক হয় না।
 */
class FaceGuardService : LifecycleService() {

    companion object {
        const val CHANNEL_ID = "face_guard_channel"
        const val NOTIF_ID = 5501
        const val ACTION_CHECK_NOW = "com.cyberos.nexuslauncher.faceguard.CHECK_NOW"
        const val EXTRA_TEST = "test_mode"

        @Volatile var running = false

        /** true = শুরু হয়েছে, false = Android ব্যাকগ্রাউন্ড থেকে চালাতে দেয়নি */
        fun start(context: Context, testMode: Boolean = false): Boolean {
            val intent = Intent(context, FaceGuardService::class.java)
                .putExtra(EXTRA_TEST, testMode)
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (e: Exception) {
                FaceGuardPrefs.setPending(context, true)
                FaceGuardPrefs.setLastCheck(context, "skipped_background")
                false
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FaceGuardService::class.java))
        }
    }

    private var embeddingUtil: FaceEmbeddingUtil? = null
    private var faceCapture: SilentFaceCapture? = null
    private var testMode = false
    private var checking = false

    override fun onCreate() {
        super.onCreate()
        running = true
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        testMode = intent?.getBooleanExtra(EXTRA_TEST, false) ?: false

        try {
            val n = buildNotification("পর্যবেক্ষণ করছে")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA)
            } else {
                startForeground(NOTIF_ID, n)
            }
        } catch (e: Exception) {
            FaceGuardPrefs.setPending(this, true)
            FaceGuardPrefs.setLastCheck(this, "skipped_background")
            stopSelf()
            return START_NOT_STICKY
        }

        val allowed = if (testMode) FaceGuardPrefs.isEnrolled(this)
        else FaceGuardPrefs.isEnabled(this) && FaceGuardPrefs.isEnrolled(this)
        if (!allowed) { stopSelf(); return START_NOT_STICKY }

        if (!FaceEmbeddingUtil.modelExists(this)) {
            FaceGuardPrefs.setLastCheck(this, "model_missing")
            updateNotification("mobilefacenet.tflite মডেল ফাইল পাওয়া যায়নি")
            stopSelf()
            return START_NOT_STICKY
        }

        if (!checking) { checking = true; runFaceCheck() }
        return START_NOT_STICKY
    }

    private fun runFaceCheck() {
        lifecycleScope.launch {
            try {
                if (!testMode) {
                    FaceCheckScheduler.scheduleNext(
                        this@FaceGuardService, FaceGuardPrefs.getIntervalMinutes(this@FaceGuardService)
                    )
                }
                val owner = FaceGuardPrefs.loadOwnerEmbedding(this@FaceGuardService) ?: return@launch
                val util = FaceEmbeddingUtil(this@FaceGuardService).also { embeddingUtil = it }
                val capture = SilentFaceCapture(this@FaceGuardService, this@FaceGuardService)
                    .also { faceCapture = it }

                val face = capture.captureAndDetectFace()
                if (face == null) {
                    if (capture.cameraFailed) {
                        FaceGuardPrefs.setLastCheck(this@FaceGuardService, "camera_error")
                        FaceGuardPrefs.setPending(this@FaceGuardService, true)
                        updateNotification("ক্যামেরা চালু করা যায়নি — হোমে ফিরলে চেক হবে")
                    } else {
                        FaceGuardPrefs.setLastCheck(this@FaceGuardService, "no_face")
                        updateNotification("কোনো মুখ শনাক্ত হয়নি — এড়িয়ে যাওয়া হলো")
                    }
                    return@launch
                }

                val score = util.similarityScore(owner, util.getEmbedding(face))
                FaceGuardPrefs.setLastScore(this@FaceGuardService, score)
                FaceGuardPrefs.setPending(this@FaceGuardService, false)
                val matched = score >= FaceGuardPrefs.getThreshold(this@FaceGuardService)

                when {
                    matched -> {
                        FaceGuardPrefs.setLastCheck(this@FaceGuardService, if (testMode) "test_match" else "match")
                        updateNotification("যাচাই সফল — সব ঠিক আছে")
                    }
                    testMode -> {
                        FaceGuardPrefs.setLastCheck(this@FaceGuardService, "test_mismatch")
                        updateNotification("টেস্ট: মিল হয়নি (লক করা হয়নি)")
                    }
                    else -> {
                        val locked = lockDevice()
                        FaceGuardPrefs.setLastCheck(
                            this@FaceGuardService, if (locked) "mismatch" else "mismatch_no_admin"
                        )
                        updateNotification(
                            if (locked) "অপরিচিত মুখ শনাক্ত — ফোন লক করা হয়েছে"
                            else "অপরিচিত মুখ, কিন্তু Device Admin চালু নেই — লক করা যায়নি"
                        )
                    }
                }
            } catch (e: Exception) {
                FaceGuardPrefs.setLastCheck(this@FaceGuardService, "error")
            } finally {
                checking = false
                stopSelf()
            }
        }
    }

    private fun lockDevice(): Boolean {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return if (dpm.isAdminActive(FaceGuardAdmin.component(this))) {
            dpm.lockNow(); true
        } else false
    }

    private fun buildNotification(status: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Face Guard সক্রিয়")
            .setContentText(status)
            .setSmallIcon(R.drawable.ic_face_guard_shield)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

    private fun updateNotification(status: String) {
        val m = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        m.notify(NOTIF_ID, buildNotification(status))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Face Guard", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "ফোনে অপরিচিত মুখ শনাক্ত হলে সতর্ক করে" }
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        running = false
        faceCapture?.release()
        embeddingUtil?.close()
    }
}
