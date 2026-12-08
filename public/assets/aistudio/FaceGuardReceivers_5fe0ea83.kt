package com.cyberos.nexuslauncher.faceguard

import android.app.admin.DeviceAdminReceiver
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * ACTION_USER_PRESENT = ফোন unlock হওয়ার সাথে সাথে ব্রডকাস্ট আসে।
 * (AndroidManifest-এ <receiver> হিসেবে রেজিস্টার করতে হবে, কারণ API 24+ এ
 *  এই action implicit broadcast হিসেবে dynamic register করা যায় না)
 */
class UnlockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_USER_PRESENT) {
            if (FaceGuardPrefs.isEnabled(context) && FaceGuardPrefs.isEnrolled(context)) {
                FaceGuardService.start(context)
            }
        }
    }
}

/**
 * dpm.lockNow() কল করার জন্য Device Admin permission বাধ্যতামূলক।
 * Enrollment flow-এর শেষে ইউজারকে স্পষ্টভাবে এই permission চাইতে হবে,
 * সাথে বুঝিয়ে দিতে হবে কেন দরকার ("অপরিচিত মুখ শনাক্ত হলে ফোন লক করতে")।
 */
class FaceGuardDeviceAdminReceiver : DeviceAdminReceiver()
