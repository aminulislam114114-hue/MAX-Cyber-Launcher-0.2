package com.cyberos.nexuslauncher.faceguard

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.core.content.ContextCompat

/**
 * ১) Unlock রিসিভার রানটাইমে রেজিস্টার করে (Manifest-এ কাজ করে না)।
 * ২) লঞ্চার (MAX) স্ক্রিনে দেখা গেলে অপেক্ষমাণ চেক চালায় — তখন Android ক্যামেরা অনুমতি দেয়।
 *
 * ব্যবহার:
 *   Application.onCreate()      -> FaceGuardWatcher.register(this)
 *   লঞ্চার Activity.onResume()  -> FaceGuardWatcher.onLauncherVisible(this)
 */
object FaceGuardWatcher {

    private var receiver: UnlockReceiver? = null

    @Synchronized
    fun register(context: Context) {
        if (receiver != null) return
        val app = context.applicationContext
        val r = UnlockReceiver()
        ContextCompat.registerReceiver(
            app, r, IntentFilter(Intent.ACTION_USER_PRESENT), ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiver = r
    }

    @Synchronized
    fun unregister(context: Context) {
        receiver?.let {
            try { context.applicationContext.unregisterReceiver(it) } catch (_: Exception) {}
        }
        receiver = null
    }

    fun onLauncherVisible(context: Context) {
        val c = context.applicationContext
        if (!FaceGuardPrefs.isEnabled(c) || !FaceGuardPrefs.isEnrolled(c)) return
        if (FaceGuardService.running) return

        val km = c.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        val pm = c.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (km.isKeyguardLocked || !pm.isInteractive) return

        val intervalMs = FaceGuardPrefs.getIntervalMinutes(c) * 60_000L
        val overdue = System.currentTimeMillis() - FaceGuardPrefs.getLastCheckTime(c) > intervalMs
        if (FaceGuardPrefs.isPending(c) || overdue) {
            FaceGuardService.start(c)
        }
    }
}
