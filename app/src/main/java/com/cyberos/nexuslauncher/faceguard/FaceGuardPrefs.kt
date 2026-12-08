package com.cyberos.nexuslauncher.faceguard

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer

/**
 * Encrypted storage for Face Guard settings and facial embedding vectors.
 * Never persists raw camera photos — stores only normalized numeric vectors.
 */
object FaceGuardPrefs {

  private const val PREFS_NAME = "face_guard_secure_prefs"
  private const val FALLBACK_PREFS_NAME = "face_guard_fallback_prefs"
  private const val KEY_ENABLED = "fg_enabled"
  private const val KEY_EMBEDDING = "fg_owner_embedding"
  private const val KEY_EMBEDDING_MODE = "fg_embedding_mode"
  private const val KEY_LAST_CHECK_TIME = "fg_last_check_time"
  private const val KEY_ENROLLED_TIME = "fg_enrolled_time"
  private const val KEY_INTERVAL_MINUTES = "fg_interval_minutes"
  private const val KEY_LAST_RESULT = "fg_last_result"
  private const val KEY_LAST_SCORE = "fg_last_score"
  private const val KEY_THRESHOLD = "fg_threshold"
  private const val KEY_PENDING = "fg_pending_check"
  private const val KEY_LAST_TRIGGER_MS = "fg_last_trigger_ms"

  const val RESULT_NONE = "—"
  const val RESULT_MATCH = "match"
  const val RESULT_MISMATCH = "mismatch"
  const val RESULT_MISMATCH_NO_ADMIN = "mismatch_no_admin"
  const val RESULT_NO_FACE = "no_face"
  const val RESULT_CAMERA_ERROR = "camera_error"
  const val RESULT_SKIPPED_BACKGROUND = "skipped_background"
  const val RESULT_MODEL_MISSING = "model_missing"
  const val RESULT_TEST_MATCH = "test_match"
  const val RESULT_TEST_MISMATCH = "test_mismatch"
  const val RESULT_ERROR = "error"
  const val RESULT_REENROLL_REQUIRED = "reenroll_required"

  const val MIN_INTERVAL_MINUTES = 5L
  const val MAX_INTERVAL_MINUTES = 30L
  const val DEFAULT_INTERVAL_MINUTES = 10L
  const val MIN_THRESHOLD = 0.40f
  const val MAX_THRESHOLD = 0.95f
  private const val TRIGGER_DEBOUNCE_MS = 3_000L

  @Volatile
  private var cachedPrefs: SharedPreferences? = null

  private val _stateVersion = MutableStateFlow(0L)
  val stateVersion: StateFlow<Long> = _stateVersion.asStateFlow()

  private fun notifyChanged() {
    _stateVersion.value = _stateVersion.value + 1L
  }

  internal fun prefs(context: Context): SharedPreferences {
    cachedPrefs?.let { return it }
    synchronized(this) {
      cachedPrefs?.let { return it }
      val appCtx = context.applicationContext ?: context
      val resolved = runCatching {
        val masterKey = MasterKey.Builder(appCtx)
          .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
          .build()
        EncryptedSharedPreferences.create(
          appCtx,
          PREFS_NAME,
          masterKey,
          EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
          EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
      }.getOrElse {
        appCtx.getSharedPreferences(FALLBACK_PREFS_NAME, Context.MODE_PRIVATE)
      }
      cachedPrefs = resolved
      return resolved
    }
  }

  fun isEnabled(context: Context): Boolean =
    prefs(context).getBoolean(KEY_ENABLED, false)

  fun setEnabled(context: Context, enabled: Boolean) {
    prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    notifyChanged()
  }

  fun isEnrolled(context: Context): Boolean =
    !prefs(context).getString(KEY_EMBEDDING, null).isNullOrEmpty()

  fun saveOwnerEmbedding(
    context: Context,
    embedding: FloatArray,
    mode: String = FaceEmbeddingUtil.MODE_DESCRIPTOR
  ) {
    val normalized = FaceEmbeddingUtil.normalize(embedding)
    val bytes = floatArrayToBytes(normalized)
    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
    prefs(context).edit()
      .putString(KEY_EMBEDDING, encoded)
      .putString(KEY_EMBEDDING_MODE, mode)
      .putLong(KEY_ENROLLED_TIME, System.currentTimeMillis())
      .apply()
    notifyChanged()
  }

  fun loadOwnerEmbedding(context: Context): FloatArray? {
    val encoded = prefs(context).getString(KEY_EMBEDDING, null) ?: return null
    return runCatching {
      val bytes = Base64.decode(encoded, Base64.DEFAULT)
      if (bytes.isEmpty() || bytes.size % 4 != 0) null else bytesToFloatArray(bytes)
    }.getOrNull()
  }

  fun getEmbeddingMode(context: Context): String =
    prefs(context).getString(KEY_EMBEDDING_MODE, FaceEmbeddingUtil.MODE_DESCRIPTOR)
      ?: FaceEmbeddingUtil.MODE_DESCRIPTOR

  fun clearEnrollment(context: Context) {
    prefs(context).edit()
      .remove(KEY_EMBEDDING)
      .remove(KEY_EMBEDDING_MODE)
      .remove(KEY_ENROLLED_TIME)
      .remove(KEY_LAST_CHECK_TIME)
      .remove(KEY_LAST_RESULT)
      .remove(KEY_LAST_SCORE)
      .remove(KEY_PENDING)
      .putBoolean(KEY_ENABLED, false)
      .apply()
    notifyChanged()
  }

  fun getEnrolledTime(context: Context): Long =
    prefs(context).getLong(KEY_ENROLLED_TIME, 0L)

  fun setLastCheck(context: Context, resultLabel: String, score: Float = Float.NaN) {
    prefs(context).edit().apply {
      putLong(KEY_LAST_CHECK_TIME, System.currentTimeMillis())
      putString(KEY_LAST_RESULT, resultLabel)
      if (!score.isNaN()) {
        putFloat(KEY_LAST_SCORE, score)
      }
    }.apply()
    notifyChanged()
  }

  fun getLastCheckTime(context: Context): Long =
    prefs(context).getLong(KEY_LAST_CHECK_TIME, 0L)

  fun getLastResult(context: Context): String =
    prefs(context).getString(KEY_LAST_RESULT, RESULT_NONE) ?: RESULT_NONE

  fun getLastScore(context: Context): Float =
    prefs(context).getFloat(KEY_LAST_SCORE, -1f)

  fun setLastScore(context: Context, score: Float) {
    prefs(context).edit().putFloat(KEY_LAST_SCORE, score).apply()
    notifyChanged()
  }

  fun getLastSimilarity(context: Context): Float = getLastScore(context)

  fun getThreshold(context: Context): Float {
    val saved = prefs(context).getFloat(KEY_THRESHOLD, -1f)
    if (saved in MIN_THRESHOLD..MAX_THRESHOLD) return saved
    val defaultForMode = if (FaceEmbeddingUtil.modelExists(context)) {
      FaceEmbeddingUtil.DEFAULT_THRESHOLD
    } else {
      FaceEmbeddingUtil.MATCH_THRESHOLD_DESCRIPTOR
    }
    return defaultForMode
  }

  fun setThreshold(context: Context, value: Float) {
    val clamped = value.coerceIn(MIN_THRESHOLD, MAX_THRESHOLD)
    prefs(context).edit().putFloat(KEY_THRESHOLD, clamped).apply()
    notifyChanged()
  }

  fun isPending(context: Context): Boolean =
    prefs(context).getBoolean(KEY_PENDING, false)

  fun setPending(context: Context, pending: Boolean) {
    prefs(context).edit().putBoolean(KEY_PENDING, pending).apply()
    notifyChanged()
  }

  fun getIntervalMinutes(context: Context): Long =
    prefs(context).getLong(KEY_INTERVAL_MINUTES, DEFAULT_INTERVAL_MINUTES)
      .coerceIn(MIN_INTERVAL_MINUTES, MAX_INTERVAL_MINUTES)

  fun setIntervalMinutes(context: Context, minutes: Long) {
    val clamped = minutes.coerceIn(MIN_INTERVAL_MINUTES, MAX_INTERVAL_MINUTES)
    prefs(context).edit().putLong(KEY_INTERVAL_MINUTES, clamped).apply()
    notifyChanged()
  }

  @Synchronized
  fun shouldTriggerAndMark(context: Context, nowMs: Long = System.currentTimeMillis()): Boolean {
    val last = prefs(context).getLong(KEY_LAST_TRIGGER_MS, 0L)
    if (nowMs - last < TRIGGER_DEBOUNCE_MS) {
      return false
    }
    prefs(context).edit().putLong(KEY_LAST_TRIGGER_MS, nowMs).apply()
    return true
  }

  internal fun resetCacheForTesting() {
    cachedPrefs = null
    notifyChanged()
  }

  private fun floatArrayToBytes(floats: FloatArray): ByteArray {
    val buffer = ByteBuffer.allocate(floats.size * 4)
    floats.forEach { buffer.putFloat(it) }
    return buffer.array()
  }

  private fun bytesToFloatArray(bytes: ByteArray): FloatArray {
    val buffer = ByteBuffer.wrap(bytes)
    val floats = FloatArray(bytes.size / 4)
    for (i in floats.indices) floats[i] = buffer.float
    return floats
  }
}
