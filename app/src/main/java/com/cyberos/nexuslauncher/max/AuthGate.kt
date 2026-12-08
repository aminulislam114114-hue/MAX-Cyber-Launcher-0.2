package com.cyberos.nexuslauncher.max

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * সংবেদনশীল কাজের আগে মালিক যাচাই: আঙুলের ছাপ/ফোনের PIN-প্যাটার্ন; না থাকলে MAX PIN।
 * কণ্ঠ মিললেও এই যাচাই লাগে — তাই কেউ কণ্ঠ নকল করলেও মেসেজ/কল/লক-বন্ধ করতে পারবে না।
 */
object AuthGate {
    private fun authenticators() =
        if (Build.VERSION.SDK_INT >= 30) BIOMETRIC_STRONG or DEVICE_CREDENTIAL else BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    fun systemAuthAvailable(c: Context) = runCatching {
        BiometricManager.from(c).canAuthenticate(authenticators()) == BiometricManager.BIOMETRIC_SUCCESS
    }.getOrDefault(false)

    /** activity থাকলে সরাসরি, না থাকলে (বাবল/সার্ভিস) স্বচ্ছ AuthActivity দিয়ে */
    fun require(ctx: Context, activity: FragmentActivity?, title: String, cb: (Boolean) -> Unit) {
        if (activity != null) prompt(activity, title, cb) else AuthActivity.request(ctx, title, cb)
    }

    fun prompt(activity: FragmentActivity, title: String, cb: (Boolean) -> Unit) {
        if (!systemAuthAvailable(activity)) {
            if (MaxPin.isSet(activity)) AuthActivity.request(activity, title, cb)
            else {
                Toast.makeText(activity, "ফোনে স্ক্রিন লক বা MAX PIN সেট করুন", Toast.LENGTH_LONG).show()
                cb(false)
            }
            return
        }
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title).setAllowedAuthenticators(authenticators()).build()
        val p = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = cb(true)
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = cb(false)
            })
        p.authenticate(info)
    }
}

class AuthActivity : FragmentActivity() {
    companion object {
        private var pending: ((Boolean) -> Unit)? = null
        fun request(c: Context, title: String, cb: (Boolean) -> Unit) {
            pending = cb
            c.startActivity(Intent(c, AuthActivity::class.java).putExtra("title", title)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private var done = false
    private fun finishWith(ok: Boolean) {
        if (done) return
        done = true
        pending?.invoke(ok); pending = null
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val title = intent.getStringExtra("title") ?: "যাচাই করুন"
        if (AuthGate.systemAuthAvailable(this)) {
            AuthGate.prompt(this, title) { finishWith(it) }
        } else if (MaxPin.isSet(this)) {
            setContent {
                MaterialTheme {
                    var pin by remember { mutableStateOf("") }
                    var err by remember { mutableStateOf(false) }
                    AlertDialog(
                        onDismissRequest = { finishWith(false) },
                        title = { Text(title) },
                        text = {
                            OutlinedTextField(
                                value = pin, onValueChange = { pin = it.filter(Char::isDigit).take(8); err = false },
                                label = { Text(if (err) "ভুল PIN" else "MAX PIN") }, isError = err, singleLine = true,
                                visualTransformation = PasswordVisualTransformation()
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = { if (MaxPin.verify(this@AuthActivity, pin)) finishWith(true) else err = true }) { Text("ঠিক আছে") }
                        },
                        dismissButton = { TextButton(onClick = { finishWith(false) }) { Text("বাতিল") } }
                    )
                }
            }
        } else {
            Toast.makeText(this, "ফোনে স্ক্রিন লক বা MAX PIN সেট করুন", Toast.LENGTH_LONG).show()
            finishWith(false)
        }
    }

    override fun onDestroy() { super.onDestroy(); if (!done) { pending?.invoke(false); pending = null } }
}
