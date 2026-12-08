package com.cyberos.nexuslauncher.max

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** MAX PIN (ফোনে বায়োমেট্রিক না থাকলে বিকল্প) — শুধু হ্যাশ সংরক্ষিত */
object MaxPin {
    private const val ITER = 120_000
    private fun hash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITER, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }
    fun isSet(c: Context) = Secure.prefs(c).contains("pin_hash")
    fun set(c: Context, pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        Secure.prefs(c).edit().putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("pin_hash", Base64.encodeToString(hash(pin, salt), Base64.NO_WRAP)).apply()
    }
    fun verify(c: Context, pin: String): Boolean {
        val p = Secure.prefs(c)
        val saltStr = p.getString("pin_salt", null) ?: return false
        val wantStr = p.getString("pin_hash", null) ?: return false
        val salt = Base64.decode(saltStr, Base64.NO_WRAP)
        val want = Base64.decode(wantStr, Base64.NO_WRAP)
        return MessageDigest.isEqual(hash(pin, salt), want)
    }
    fun clear(c: Context) { Secure.prefs(c).edit().remove("pin_salt").remove("pin_hash").apply() }
}

/** রিকভারি কোড + এনক্রিপ্টেড ব্যাকআপ/রিস্টোর */
object RecoveryManager {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val ITER = 120_000
    private val MAGIC = "MAXB1".toByteArray()

    /** একবারই দেখানো হয় — কাগজে লিখে রাখুন। ফোনে শুধু হ্যাশ থাকে। */
    fun generateRecoveryCode(c: Context): String {
        val rnd = SecureRandom()
        val raw = (1..20).map { ALPHABET[rnd.nextInt(ALPHABET.length)] }.joinToString("")
        val salt = ByteArray(16).also { rnd.nextBytes(it) }
        val h = derive(raw.toCharArray(), salt)
        Secure.prefs(c).edit()
            .putString("rec_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("rec_hash", Base64.encodeToString(h, Base64.NO_WRAP)).apply()
        return raw.chunked(4).joinToString("-")
    }

    fun verifyRecoveryCode(c: Context, input: String): Boolean {
        val p = Secure.prefs(c)
        val salt = Base64.decode(p.getString("rec_salt", null) ?: return false, Base64.NO_WRAP)
        val want = Base64.decode(p.getString("rec_hash", null) ?: return false, Base64.NO_WRAP)
        val raw = input.uppercase().filter { it in ALPHABET }
        return MessageDigest.isEqual(derive(raw.toCharArray(), salt), want)
    }

    fun hasRecoveryCode(c: Context) = Secure.prefs(c).contains("rec_hash")

    private fun derive(pw: CharArray, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pw, salt, ITER, 256)).encoded

    fun encryptBackup(password: CharArray, data: ByteArray): ByteArray {
        val rnd = SecureRandom()
        val salt = ByteArray(16).also { rnd.nextBytes(it) }
        val iv = ByteArray(12).also { rnd.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(derive(password, salt), "AES"), GCMParameterSpec(128, iv))
        return MAGIC + salt + iv + cipher.doFinal(data)
    }

    /** ভুল পাসওয়ার্ড বা নষ্ট ফাইলে null */
    fun decryptBackup(password: CharArray, blob: ByteArray): ByteArray? = try {
        if (blob.size < MAGIC.size + 28 || !blob.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) null
        else {
            val salt = blob.copyOfRange(MAGIC.size, MAGIC.size + 16)
            val iv = blob.copyOfRange(MAGIC.size + 16, MAGIC.size + 28)
            val body = blob.copyOfRange(MAGIC.size + 28, blob.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(derive(password, salt), "AES"), GCMParameterSpec(128, iv))
            cipher.doFinal(body)
        }
    } catch (_: Exception) { null }

    /** সেটিংস + মেমরি + সেভ করা চ্যাট। API key ডিফল্টভাবে বাদ। */
    fun buildBackupJson(c: Context, includeKeys: Boolean): String {
        val o = JSONObject()
        val prefs = JSONObject()
        MaxPrefs.sp(c).all.forEach { (k, v) -> if (v != null) prefs.put(k, v) }
        o.put("prefs", prefs)
        o.put("facts", JSONArray().also { a ->
            MemoryStore.facts(c).forEach { a.put(JSONObject().put("text", it.text).put("kind", it.kind)) }
        })
        o.put("saved_chats", JSONArray().also { a ->
            ChatStore.list(c).filter { it.saved }.forEach { cv ->
                a.put(JSONObject().put("title", cv.title).put("msgs", JSONArray().also { ms ->
                    cv.messages.forEach { m -> ms.put(JSONObject().put("r", m.role).put("t", m.text)) }
                }))
            }
        })
        if (includeKeys) {
            val keys = JSONObject()
            KeyVault.PROVIDERS.forEach { p ->
                keys.put(p, JSONArray().also { a -> KeyVault.list(c, p).forEach { a.put(it.key) } })
            }
            o.put("keys", keys)
        }
        return o.toString()
    }

    fun restoreFromJson(c: Context, json: String): Boolean = try {
        val o = JSONObject(json)
        val prefs = o.optJSONObject("prefs")
        if (prefs != null) {
            val e = MaxPrefs.sp(c).edit()
            prefs.keys().forEach { k ->
                when (val v = prefs.get(k)) {
                    is Boolean -> e.putBoolean(k, v)
                    is Int -> e.putInt(k, v)
                    is Long -> e.putLong(k, v)
                    is Double -> e.putFloat(k, v.toFloat())
                    is String -> e.putString(k, v)
                }
            }
            e.apply()
        }
        o.optJSONArray("facts")?.let { a ->
            for (i in 0 until a.length()) {
                val obj = a.getJSONObject(i)
                MemoryStore.add(c, obj.getString("text"), obj.optString("kind", "fact"))
            }
        }
        o.optJSONObject("keys")?.let { ks ->
            ks.keys().forEach { p ->
                val a = ks.getJSONArray(p)
                for (i in 0 until a.length()) KeyVault.add(c, p, a.getString(i))
            }
        }
        IncidentLog.add(c, "restore", 0, "ব্যাকআপ থেকে সেটিংস/মেমরি ফেরানো হয়েছে", "আগের সেটিংস ও মেমরি ফিরেছে", "ব্যবহারকারী নিজে রিস্টোর করেছেন")
        true
    } catch (_: Exception) { false }

    /** সব MAX ডেটা মোছে (সেটিংস, মেমরি, চ্যাট, key, লগ, PIN) */
    fun resetAll(c: Context) {
        MaxPrefs.sp(c).edit().clear().apply()
        MemoryStore.clear(c); ChatStore.clearAll(c); IncidentLog.clear(c); KeyVault.clearAll(c)
        MaxPin.clear(c)
        Secure.prefs(c).edit().remove("rec_hash").remove("rec_salt").putBoolean("emergency", false).apply()
    }
}
