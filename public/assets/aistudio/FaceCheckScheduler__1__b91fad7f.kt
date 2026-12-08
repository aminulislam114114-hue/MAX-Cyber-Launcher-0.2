package com.cyberos.nexuslauncher.faceguard

import android.app.KeyguardManager
import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

object FaceCheckScheduler {

    private const val WORK_NAME = "face_guard_periodic_check"

    fun scheduleNext(context: Context, intervalMinutes: Long) {
        val request = OneTimeWorkRequestBuilder<FaceCheckWorker>()
            .setInitialDelay(intervalMinutes, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(false)
                    .build()
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}

/**
 * প্রতি N মিনিট পর পর জেগে ওঠে। ফোন unlocked থাকলেই service কে কাজ করতে বলে;
 * locked থাকলে স্কিপ করে পরের cycle শিডিউল করে।
 */
class FaceCheckWorker(appContext: Context, params: WorkerParameters) :
    Worker(appContext, params) {

    override fun doWork(): Result {
        val context = applicationContext

        if (!FaceGuardPrefs.isEnabled(context) || !FaceGuardPrefs.isEnrolled(context)) {
            return Result.success()
        }

        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (keyguardManager.isKeyguardLocked) {
            // ফোন আগে থেকেই লক — চেক করার দরকার নেই, পরের cycle-এর জন্য আবার শিডিউল করো
            FaceCheckScheduler.scheduleNext(context, FaceGuardPrefs.getIntervalMinutes(context))
            return Result.success()
        }

        // FIX: ব্যাকগ্রাউন্ড থেকে শুরু ব্লক হলেও চেইন যেন না ভাঙে
        if (!FaceGuardService.start(context)) {
            FaceCheckScheduler.scheduleNext(context, FaceGuardPrefs.getIntervalMinutes(context))
        }
        return Result.success()
    }
}
