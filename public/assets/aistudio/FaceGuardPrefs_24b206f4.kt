package com.cyberos.nexuslauncher.faceguard

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.util.Base64

/**
 * সব FaceGuard সেটিংস ও enrolled face embedding এখানে এনক্রিপ্টেড ভাবে সেভ থাকে।
 * কোনো raw ছবি সেভ হয় না — শুধু embedding (সংখ্যার vector)।
 */
object FaceGuardPrefs {

    private const val PREFS_NAME = "face_guard_secure_prefs"
    private const val KEY_ENABLED = "fg_enabled"
    private const val KEY_EMBEDDING = "fg_owner_embedding"
    private const val KEY_LAST_CHECK_TIME = "fg_last_check_time"
    private const val KEY_ENROLLED_TIME = "fg_enrolled_time"
    private const val KEY_INTERVAL_MINUTES = "fg_interval_minutes"
    private const val KEY_LAST_RESULT = "fg_last_result" // match / mismatch / no_face / camera_error / ...
    private const val KEY_THRESHOLD = "fg_threshold"
    private const val KEY_LAST_SCORE = "fg_last_score"
    private const val KEY_PENDING = "fg_pending_check"

    private fun prefs(context: Context) = EncryptedSharedPreferences.create(
        context,
        PREFS_NAME,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun isEnrolled(context: Context): Boolean =
        prefs(context).contains(KEY_EMBEDDING)

    /** embedding: FaceNet/MobileFaceNet মডেল থেকে পাওয়া FloatArray (সাধারণত ১২৮ বা ১৯২ dimension) */
    fun saveOwnerEmbedding(context: Context, embedding: FloatArray) {
        val bytes = floatArrayToBytes(embedding)
        val encoded = Base64.getEncoder().encodeToString(bytes)
        prefs(context).edit()
            .putString(KEY_EMBEDDING, encoded)
            .putLong(KEY_ENROLLED_TIME, System.currentTimeMillis())
            .apply()
    }

    fun loadOwnerEmbedding(context: Context): FloatArray? {
        val encoded = prefs(context).getString(KEY_EMBEDDING, null) ?: return null
        val bytes = Base64.getDecoder().decode(encoded)
        return bytesToFloatArray(bytes)
    }

    fun clearEnrollment(context: Context) {
        prefs(context).edit().remove(KEY_EMBEDDING).remove(KEY_ENROLLED_TIME).apply()
    }

    fun getEnrolledTime(context: Context): Long =
        prefs(context).getLong(KEY_ENROLLED_TIME, 0L)

    fun setLastCheck(context: Context, resultLabel: String) {
        prefs(context).edit()
            .putLong(KEY_LAST_CHECK_TIME, System.currentTimeMillis())
            .putString(KEY_LAST_RESULT, resultLabel)
            .apply()
    }

    fun getLastCheckTime(context: Context): Long =
        prefs(context).getLong(KEY_LAST_CHECK_TIME, 0L)

    fun getLastResult(context: Context): String =
        prefs(context).getString(KEY_LAST_RESULT, "—") ?: "—"

    fun getIntervalMinutes(context: Context): Long =
        prefs(context).getLong(KEY_INTERVAL_MINUTES, 10L)

    fun setIntervalMinutes(context: Context, minutes: Long) {
        prefs(context).edit().putLong(KEY_INTERVAL_MINUTES, minutes).apply()
    }

    // ---- মিলের কড়াকড়ি (threshold) ----
    fun getThreshold(context: Context): Float =
        prefs(context).getFloat(KEY_THRESHOLD, FaceEmbeddingUtil.DEFAULT_THRESHOLD)

    fun setThreshold(context: Context, value: Float) {
        prefs(context).edit().putFloat(KEY_THRESHOLD, value).apply()
    }

    // ---- শেষ চেকের similarity স্কোর (টিউনিংয়ের জন্য), না থাকলে -1 ----
    fun getLastScore(context: Context): Float =
        prefs(context).getFloat(KEY_LAST_SCORE, -1f)

    fun setLastScore(context: Context, score: Float) {
        prefs(context).edit().putFloat(KEY_LAST_SCORE, score).apply()
    }

    // ---- ব্যাকগ্রাউন্ডে চেক করা যায়নি, MAX সামনে এলে করতে হবে ----
    fun isPending(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PENDING, false)

    fun setPending(context: Context, pending: Boolean) {
        prefs(context).edit().putBoolean(KEY_PENDING, pending).apply()
    }

    private fun floatArrayToBytes(floats: FloatArray): ByteArray {
        val buffer = java.nio.ByteBuffer.allocate(floats.size * 4)
        floats.forEach { buffer.putFloat(it) }
        return buffer.array()
    }

    private fun bytesToFloatArray(bytes: ByteArray): FloatArray {
        val buffer = java.nio.ByteBuffer.wrap(bytes)
        val floats = FloatArray(bytes.size / 4)
        for (i in floats.indices) floats[i] = buffer.float
        return floats
    }
}
