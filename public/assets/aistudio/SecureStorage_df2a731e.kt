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
        MasterKey.Builder(c.applicationContext).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()

    fun prefs(c: Context): SharedPreferences {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val app = c.applicationContext
            val p = EncryptedSharedPreferences.create(
                app, "max_secure", masterKey(app),
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
            cached = p
            return p
        }
    }

    @Synchronized
    fun readText(c: Context, name: String): String? {
        val app = c.applicationContext
        val f = File(app.filesDir, name)
        if (!f.exists()) return null
        return try {
            EncryptedFile.Builder(app, f, masterKey(app), EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB)
                .build().openFileInput().bufferedReader().use { it.readText() }
        } catch (e: Exception) { null }
    }

    @Synchronized
    fun writeText(c: Context, name: String, text: String) {
        val app = c.applicationContext
        val f = File(app.filesDir, name)
        if (f.exists()) f.delete()
        EncryptedFile.Builder(app, f, masterKey(app), EncryptedFile.FileEncryptionScheme.AES256_GCM_HKDF_4KB)
            .build().openFileOutput().use { it.write(text.toByteArray()) }
    }

    fun delete(c: Context, name: String) { File(c.applicationContext.filesDir, name).delete() }
}
