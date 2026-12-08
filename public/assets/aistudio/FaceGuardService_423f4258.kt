package com.cyberos.nexuslauncher.faceguard

import android.app.*
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.cyberos.nexuslauncher.R
import kotlinx.coroutines.launch

/**
 * FaceGuard Foreground Service.
 *
 * ⚠️ এই নোটিফিকেশন বাধ্যতামূলক এবং ongoing (swipe করে বন্ধ করা যায় না) —
 * এটাই নিশ্চিত করে যে ফিচারটা কখনো পুরোপুরি গোপন/hidden না, মালিক সবসময় জানে এটা চালু আছে।
 */
class FaceGuardService : LifecycleService() {

    companion object {
        const val CHANNEL_ID = "face_guard_channel"
        const val NOTIF_ID = 5501
        const val ACTION_CHECK_NOW = "com.cyberos.nexuslauncher.faceguard.CHECK_NOW"

        fun start(context: Context) {
            val intent = Intent(context, FaceGuardService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FaceGuardService::class.java))
        }
    }

    private lateinit var embeddingUtil: FaceEmbeddingUtil
    private lateinit var faceCapture: SilentFaceCapture

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        embeddingUtil = FaceEmbeddingUtil(this)
        faceCapture = SilentFaceCapture(this, this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        startForeground(NOTIF_ID, buildNotification("পর্যবেক্ষণ করছে"))

        if (!FaceGuardPrefs.isEnabled(this) || !FaceGuardPrefs.isEnrolled(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        runFaceCheck()
        return START_STICKY
    }

    private fun runFaceCheck() {
        lifecycleScope.launch {
            val ownerEmbedding = FaceGuardPrefs.loadOwnerEmbedding(this@FaceGuardService)
            if (ownerEmbedding == null) {
                stopSelf()
                return@launch
            }

            val faceBitmap = faceCapture.captureAndDetectFace()

            if (faceBitmap == null) {
                // কোনো মুখ পাওয়া যায়নি (পকেটে, টেবিলে উপুড়, অন্ধকার) — false trigger এড়াতে স্কিপ
                FaceGuardPrefs.setLastCheck(this@FaceGuardService, "no_face")
                updateNotification("কোনো মুখ শনাক্ত হয়নি — এড়িয়ে যাওয়া হলো")
                scheduleNextCheck()
                return@launch
            }

            val capturedEmbedding = embeddingUtil.getEmbedding(faceBitmap)
            val matched = embeddingUtil.isMatch(ownerEmbedding, capturedEmbedding)

            if (matched) {
                FaceGuardPrefs.setLastCheck(this@FaceGuardService, "match")
                updateNotification("যাচাই সফল — সব ঠিক আছে")
                scheduleNextCheck()
            } else {
                FaceGuardPrefs.setLastCheck(this@FaceGuardService, "mismatch")
                updateNotification("অপরিচিত মুখ শনাক্ত — ফোন লক করা হচ্ছে")
                lockDevice()
            }
        }
    }

    /** WorkManager দিয়ে পরের পর্যায়ক্রমিক চেক শিডিউল করে */
    private fun scheduleNextCheck() {
        val intervalMinutes = FaceGuardPrefs.getIntervalMinutes(this)
        FaceCheckScheduler.scheduleNext(this, intervalMinutes)
        stopSelf() // পরের cycle-এ WorkManager আবার সার্ভিস স্টার্ট করবে
    }

    private fun lockDevice() {
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(this, FaceGuardDeviceAdminReceiver::class.java)
        if (dpm.isAdminActive(adminComponent)) {
            dpm.lockNow()
        }
        // Device Admin active না থাকলে Settings-এ গিয়ে অ্যাক্টিভেট করার জন্য ইউজারকে একবার জানানো দরকার
        stopSelf()
    }

    private fun buildNotification(status: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Face Guard সক্রিয়")
            .setContentText(status)
            .setSmallIcon(R.drawable.ic_face_guard_shield)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun updateNotification(status: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIF_ID, buildNotification(status))
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Face Guard",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "ফোনে অপরিচিত মুখ শনাক্ত হলে সতর্ক করে"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        faceCapture.release()
        embeddingUtil.close()
    }
}
