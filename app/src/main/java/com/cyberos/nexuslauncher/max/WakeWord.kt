package com.cyberos.nexuslauncher.max

import ai.picovoice.porcupine.PorcupineManager
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.R

/** কণ্ঠ যাচাই ইন্টারফেস (ভবিষ্যতে Picovoice Eagle বা অন-ডিভাইস স্পিকার ভেরিফায়ার বসানোর জন্য) */
interface SpeakerVerifier {
    fun isReady(): Boolean
    fun verify(): Boolean = true
}

object NoSpeakerVerifier : SpeakerVerifier {
    override fun isReady(): Boolean = false
}

/**
 * "Hey Max" হট-ওয়ার্ড সার্ভিস (Porcupine)।
 * - assets/hey_max.ppn ও Picovoice API key থাকলেই চালু হয়।
 * - গেম মোড বা Emergency Lock চালু থাকলে বন্ধ থাকে।
 */
class WakeWordService : Service() {

    companion object {
        const val CH = "max_wake_channel"
        const val ID = 6601
        const val ACTION_STOP = "com.cyberos.nexuslauncher.max.WAKE_STOP"

        var verifier: SpeakerVerifier = NoSpeakerVerifier

        @Volatile var running: Boolean = false
            private set

        @Volatile private var activeService: WakeWordService? = null
        @Volatile private var paused: Boolean = false

        fun hasKeywordAsset(c: Context): Boolean = runCatching {
            c.assets.open(MaxConfig.WAKE_KEYWORD_ASSET).use { true }
        }.getOrDefault(false)

        fun start(c: Context) {
            val app = c.applicationContext ?: c
            if (!MaxPrefs.wakeWord(app) || MaxPrefs.gameMode(app) || EmergencyLock.isLocked(app)) return
            if (KeyVault.usable(app, "picovoice").isEmpty() || !hasKeywordAsset(app)) return
            val hasMic = ContextCompat.checkSelfPermission(app, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (!hasMic || running) return
            runCatching {
                ContextCompat.startForegroundService(app, Intent(app, WakeWordService::class.java))
            }
        }

        fun stop(c: Context) {
            val app = c.applicationContext ?: c
            paused = false
            runCatching { app.stopService(Intent(app, WakeWordService::class.java)) }
        }

        fun pause() {
            paused = true
            activeService?.pausePorcupine()
        }

        fun resume() {
            paused = false
            activeService?.resumePorcupine()
        }
    }

    private val main = Handler(Looper.getMainLooper())
    private var porcupine: PorcupineManager? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        activeService = this
        startFg()
        initPorcupine()
        SessionRegistry.start("wakeword", "\"Hey Max\" ওয়েক ওয়ার্ড") { stop(applicationContext) }
    }

    private fun startFg() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(NotificationChannel(CH, "Hey Max Wake Word", NotificationManager.IMPORTANCE_LOW))
        }
        val stopPi = PendingIntent.getService(
            this, 10, Intent(this, WakeWordService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(this, CH)
            .setContentTitle("MAX শুনছে (\"Hey Max\")")
            .setContentText("গেম মোড বা সেটিংস থেকে বন্ধ করা যাবে")
            .setSmallIcon(R.drawable.ic_face_guard_shield)
            .setOngoing(true)
            .addAction(0, "বন্ধ", stopPi)
            .build()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
        runCatching {
            ServiceCompat.startForeground(this, ID, n, fgsType)
        }.onFailure {
            stopSelf()
        }
    }

    private fun initPorcupine() {
        val key = KeyVault.usable(this, "picovoice").firstOrNull()?.key
        if (key.isNullOrBlank() || !hasKeywordAsset(this)) {
            stopSelf()
            return
        }
        runCatching {
            porcupine = PorcupineManager.Builder()
                .setAccessKey(key)
                .setKeywordPath(MaxConfig.WAKE_KEYWORD_ASSET)
                .setSensitivity(0.65f)
                .build(applicationContext) {
                    if (paused || EmergencyLock.isLocked(applicationContext)) return@build
                    if (MaxPrefs.ownerVoiceOnly(applicationContext) && verifier.isReady() && !verifier.verify()) {
                        return@build
                    }
                    main.post { MaxController.onWakeWord(applicationContext) }
                }
            if (!paused) porcupine?.start()
            KeyVault.markUsed(this, "picovoice", key)
        }.onFailure {
            stopSelf()
        }
    }

    private fun pausePorcupine() {
        runCatching { porcupine?.stop() }
    }

    private fun resumePorcupine() {
        if (!running || MaxPrefs.gameMode(this) || EmergencyLock.isLocked(this)) return
        runCatching { porcupine?.start() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            MaxPrefs.setWakeWord(this, false)
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        if (activeService == this) activeService = null
        runCatching { porcupine?.stop(); porcupine?.delete() }
        porcupine = null
        SessionRegistry.end("wakeword")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
