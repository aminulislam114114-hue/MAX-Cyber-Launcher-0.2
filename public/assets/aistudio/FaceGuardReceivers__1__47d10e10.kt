package com.cyberos.nexuslauncher.faceguard

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * ACTION_USER_PRESENT = ফোন unlock হওয়ার ব্রডকাস্ট।
 * FIX: Android 8+ এ এটা Manifest-এ কাজ করে না। এখন FaceGuardWatcher.register() দিয়ে
 * রানটাইমে রেজিস্টার হয় (Application.onCreate থেকে ডাকুন)।
 */
class UnlockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_USER_PRESENT) {
            if (FaceGuardPrefs.isEnabled(context) && FaceGuardPrefs.isEnrolled(context)) {
                // ব্যাকগ্রাউন্ড থেকে ক্যামেরা সার্ভিস Android বন্ধ করতে পারে;
                // তখন pending হয়ে MAX সামনে এলে চেক হবে।
                FaceGuardService.start(context)
            }
        }
    }
}

/** রিবুটের পর watcher ও শিডিউল আবার চালু করে। Manifest-এ রেজিস্টার (BOOT_COMPLETED চলে)। */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED &&
            FaceGuardPrefs.isEnabled(context) && FaceGuardPrefs.isEnrolled(context)
        ) {
            FaceGuardWatcher.register(context)
            FaceCheckScheduler.scheduleNext(context, FaceGuardPrefs.getIntervalMinutes(context))
        }
    }
}

/** dpm.lockNow() কল করার জন্য Device Admin permission বাধ্যতামূলক। */
class FaceGuardDeviceAdminReceiver : DeviceAdminReceiver()

object FaceGuardAdmin {
    fun component(context: Context) =
        ComponentName(context, FaceGuardDeviceAdminReceiver::class.java)

    fun isActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return dpm.isAdminActive(component(context))
    }

    /** FIX: আগে এই অনুমতি আসলে কখনো চাওয়াই হতো না। */
    fun requestIntent(context: Context): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component(context))
            .putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "অপরিচিত মুখ শনাক্ত হলে ফোন লক করতে এই অনুমতি দরকার।"
            )
}
