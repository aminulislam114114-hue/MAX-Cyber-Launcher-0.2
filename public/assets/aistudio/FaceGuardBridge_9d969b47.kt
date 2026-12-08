package com.cyberos.nexuslauncher.max

import android.content.Context
import android.content.Intent
import com.cyberos.nexuslauncher.faceguard.FaceCheckScheduler
import com.cyberos.nexuslauncher.faceguard.FaceEmbeddingUtil
import com.cyberos.nexuslauncher.faceguard.FaceGuardAdmin
import com.cyberos.nexuslauncher.faceguard.FaceGuardPrefs
import com.cyberos.nexuslauncher.faceguard.FaceGuardService
import com.cyberos.nexuslauncher.faceguard.FaceGuardWatcher
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * FaceGuard ↔ Max সেতু। AI-কে শুধু লেখা অবস্থা যায় — মুখের ছাপ বা ছবি কখনো নয়।
 * বন্ধ করা/ব্যবধান বদলানো ActionExecutor-এ AuthGate (আঙুলের ছাপ/PIN) পার হয়ে আসে।
 */
object FaceGuardBridge {

    fun status(c: Context): String {
        val last = FaceGuardPrefs.getLastCheckTime(c)
        val f = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        return buildString {
            append("enabled=").append(FaceGuardPrefs.isEnabled(c)).append("; ")
            append("enrolled=").append(FaceGuardPrefs.isEnrolled(c)).append("; ")
            append("deviceAdmin=").append(FaceGuardAdmin.isActive(c)).append("; ")
            append("modelFile=").append(FaceEmbeddingUtil.modelExists(c)).append("; ")
            append("intervalMinutes=").append(FaceGuardPrefs.getIntervalMinutes(c)).append("; ")
            append("lastResult=").append(FaceGuardPrefs.getLastResult(c)).append("; ")
            append("lastCheck=").append(if (last == 0L) "never" else f.format(Date(last))).append("; ")
            append("pendingBackgroundCheck=").append(FaceGuardPrefs.isPending(c))
        }
    }

    fun enable(c: Context): String {
        if (!FaceGuardPrefs.isEnrolled(c)) { openSettings(c); return "not_enrolled: user must enroll their face first; settings opened" }
        if (!FaceGuardAdmin.isActive(c)) {
            c.startActivity(FaceGuardAdmin.requestIntent(c).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return "needs_device_admin: permission screen opened"
        }
        FaceGuardPrefs.setEnabled(c, true)
        FaceGuardWatcher.register(c)
        FaceGuardService.start(c)
        return "enabled"
    }

    fun disable(c: Context): String {
        FaceGuardPrefs.setEnabled(c, false)
        FaceGuardService.stop(c)
        FaceCheckScheduler.cancel(c)
        IncidentLog.add(c, "faceguard_off", 1, "Face Guard বন্ধ করা হয়েছে (Max-এর মাধ্যমে, যাচাইসহ)",
            "মুখ যাচাই আর চলবে না", "মালিক যাচাই করে বন্ধ করেছেন")
        return "disabled"
    }

    fun setInterval(c: Context, minutes: Int): String {
        val m = minutes.coerceIn(5, 30)
        FaceGuardPrefs.setIntervalMinutes(c, m.toLong())
        return "interval_set=$m"
    }

    fun checkNow(c: Context): String = if (FaceGuardService.start(c)) "check_started" else "blocked_in_background_will_run_when_launcher_visible"

    fun openSettings(c: Context) {
        c.startActivity(Intent(c, MaxSettingsActivity::class.java).putExtra("tab", 5).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** FaceGuard-এর শেষ ফল ঘটনার লগে তুলে আনে (অচেনা মুখ ইত্যাদি) */
    fun syncIncidents(c: Context) {
        val t = FaceGuardPrefs.getLastCheckTime(c)
        val p = Secure.prefs(c)
        if (t <= p.getLong("fg_seen", 0L)) return
        when (FaceGuardPrefs.getLastResult(c)) {
            "mismatch" -> IncidentLog.add(c, "intruder", 2, "অচেনা মুখ শনাক্ত হয়েছে",
                "ফোন লক করা হয়েছে (ছবি সংরক্ষিত নেই)", "Face Guard স্বয়ংক্রিয়ভাবে লক করেছে")
            "mismatch_no_admin" -> IncidentLog.add(c, "intruder", 2, "অচেনা মুখ শনাক্ত হয়েছে",
                "Device Admin বন্ধ থাকায় ফোন লক হয়নি", "Device Admin চালু করুন")
        }
        p.edit().putLong("fg_seen", t).apply()
    }
}
