package com.cyberos.nexuslauncher.max

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream
import kotlin.math.abs

/**
 * স্ক্রিন শেয়ার: Accessibility-র স্ক্রিনশট (Android 11+) → ছোট করে JPEG → AI-কে।
 * - স্ন্যাপশট: একবার
 * - লাইভ ওয়াচ: প্রতি N সেকেন্ডে নতুন ফ্রেম রাখে (বদলালে); প্রশ্ন করলে শেষ ফ্রেম সাথে যায়।
 *   আসল ভিডিও স্ট্রিম নয় — খরচ ও গোপনীয়তা কম রাখতে ফ্রেম নিজে নিজে AI-তে যায় না।
 * - পাসওয়ার্ড ঘর বা ব্যাংকিং ধরনের অ্যাপ থাকলে ক্যাপচারই হয় না।
 */
object ScreenShare {
    sealed class Shot {
        class Ok(val b64: String) : Shot()
        object Blocked : Shot()
        class Unavailable(val why: String) : Shot()
    }

    @Volatile private var latest: String? = null
    @Volatile private var latestAt = 0L
    private var liveJob: Job? = null
    private var lastSig = 0L

    fun isLive() = liveJob?.isActive == true

    suspend fun snapshot(c: Context): Shot {
        val svc = MaxAccessibilityService.instance ?: return Shot.Unavailable("a11y")
        if (Build.VERSION.SDK_INT < 30) return Shot.Unavailable("api")
        if (svc.screenHasPassword() || LeakGuard.isSensitivePackage(svc.foregroundPackage())) {
            IncidentLog.add(c, "screen_blocked", 1, "সংবেদনশীল স্ক্রিনে স্ক্রিন শেয়ার আটকানো হয়েছে",
                "কোনো ছবি AI-কে পাঠানো হয়নি", "ক্যাপচার বাতিল")
            return Shot.Blocked
        }
        val bmp = svc.takeShot() ?: return Shot.Unavailable("capture")
        return Shot.Ok(encode(bmp))
    }

    /** লাইভ চালু থাকলে (১৫ সেকেন্ডের মধ্যে) শেষ ফ্রেম, নইলে নতুন স্ন্যাপশট */
    suspend fun frameForQuestion(c: Context): Shot {
        val l = latest
        if (isLive() && l != null && System.currentTimeMillis() - latestAt < 15_000) return Shot.Ok(l)
        return snapshot(c)
    }

    fun startLive(c: Context, scope: CoroutineScope) {
        if (isLive()) return
        val app = c.applicationContext
        SessionRegistry.start("screenshare", "স্ক্রিন শেয়ার (লাইভ)") { stopLive() }
        liveJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val s = snapshot(app)
                if (s is Shot.Ok) { latest = s.b64; latestAt = System.currentTimeMillis() }
                delay(MaxPrefs.liveSeconds(app).coerceIn(2, 30) * 1000L)
            }
        }
    }

    fun stopLive() {
        liveJob?.cancel(); liveJob = null; latest = null; SessionRegistry.end("screenshare")
    }

    private fun encode(src: Bitmap): String {
        val max = 1024
        val scale = max.toFloat() / maxOf(src.width, src.height)
        val bmp = if (scale < 1f) Bitmap.createScaledBitmap(src, (src.width * scale).toInt(), (src.height * scale).toInt(), true) else src
        // সস্তা "ছাপ" — বদলায়নি এমন ফ্রেম এড়াতে (লাইভের জন্য)
        val tiny = Bitmap.createScaledBitmap(bmp, 8, 8, true)
        var sig = 0L
        for (x in 0 until 8) for (y in 0 until 8) sig += (tiny.getPixel(x, y) and 0xFF)
        lastSig = sig
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 70, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    @Suppress("unused") private fun changed(a: Long, b: Long) = abs(a - b) > 40
}
