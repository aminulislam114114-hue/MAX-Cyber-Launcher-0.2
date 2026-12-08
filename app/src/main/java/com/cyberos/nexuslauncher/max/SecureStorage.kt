package com.cyberos.nexuslauncher.max

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedFile
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.io.File

/** এনক্রিপ্টেড স্টোরেজ (Android Keystore) — key, মেমরি, চ্যাট, ঘটনার লগ সব এখানে */
object Secure {
    @Volatile private var cached: SharedPreferences? = null

    private fun masterKey(c: Context) =
        MasterKey.Builder(c.applicationContext ?: c)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

    fun prefs(c: Context): SharedPreferences {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val app = c.applicationContext ?: c
            val p = runCatching {
                EncryptedSharedPreferences.create(
                    app,
                    "max_secure",
                    masterKey(app),
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            }.getOrElse {
                app.getSharedPreferences("max_secure_fallback", Context.MODE_PRIVATE)
            }
            cached = p
            return p
        }
    }

    @Synchronized
    fun readText(c: Context, name: String): String? {
        val app = c.applicationContext ?: c
        val f = File(app.filesDir, name)
        val fallback = File(app.filesDir, "${name}.plain")
        if (!f.exists()) {
            return if (fallback.exists()) runCatching { fallback.readText() }.getOrNull() else null
        }
        return runCatching {
            EncryptedFile.Builder(
                app,
                f,
                masterKey(app),
                EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
            ).build().openFileInput().bufferedReader().use { it.readText() }
        }.getOrElse {
            if (fallback.exists()) runCatching { fallback.readText() }.getOrNull() else null
        }
    }

    @Synchronized
    fun writeText(c: Context, name: String, text: String) {
        val app = c.applicationContext ?: c
        val f = File(app.filesDir, name)
        val fallback = File(app.filesDir, "${name}.plain")
        if (f.exists()) f.delete()
        val encryptedOk = runCatching {
            EncryptedFile.Builder(
                app,
                f,
                masterKey(app),
                EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB
            ).build().openFileOutput().use { it.write(text.toByteArray()) }
        }.isSuccess
        if (encryptedOk) {
            if (fallback.exists()) fallback.delete()
        } else {
            if (f.exists()) f.delete()
            fallback.writeText(text)
        }
    }

    fun delete(c: Context, name: String) {
        val app = c.applicationContext ?: c
        File(app.filesDir, name).delete()
        File(app.filesDir, "${name}.plain").delete()
    }

    internal fun resetCacheForTesting() {
        cached = null
    }
}
