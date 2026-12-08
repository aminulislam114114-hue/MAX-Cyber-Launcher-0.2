package com.cyberos.nexuslauncher.max

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.cyberos.nexuslauncher.security.LockAccessibilityService
import kotlinx.coroutines.delay
import org.json.JSONObject

/** error = কোড (MaxController ভাষা অনুযায়ী বার্তা বানায়); data = AI-কে ফেরত দেওয়ার ফল (follow-up হয়) */
data class ExecResult(val error: String? = null, val data: String? = null)

/** মালিক-যাচাই (আঙুলের ছাপ/PIN) লাগে এমন কাজ */
object Sensitive {
    val ACTIONS = setOf("call", "whatsapp_send", "facebook_post", "lock_screen", "faceguard_disable", "faceguard_interval")
    val LEAVES_LAUNCHER = setOf("open_app", "call", "whatsapp_send", "facebook_post", "web_search", "set_alarm")
}

class ActionExecutor(private val ctx: Context) {
    private var torchOn = false

    suspend fun execute(action: String, a: JSONObject): ExecResult {
        if (EmergencyLock.isLocked(ctx)) return ExecResult(error = "locked")
        return try {
            when (action) {
                "open_app" -> openApp(a.optString("name"))
                "call" -> call(a.optString("contact"))
                "whatsapp_send" -> whatsappSend(a.optString("contact"), a.optString("text"))
                "facebook_post" -> facebookPost(a.optString("text"))
                "set_alarm" -> setAlarm(a.optInt("hour"), a.optInt("minute"), a.optString("label", "Max"))
                "torch" -> { torch(if (a.has("on")) a.optBoolean("on") else null); ExecResult() }
                "volume" -> volume(a.optString("direction"))
                "lock_screen" -> a11y { if (it.lockScreen()) ExecResult() else ExecResult(error = "failed") }
                "boost_ram" -> { MaxController.onBoostRam(); ExecResult() }
                "go_home" -> a11y { it.goHome(); ExecResult() }
                "go_back" -> a11y { it.goBack(); ExecResult() }
                "recents" -> a11y { it.recents(); ExecResult() }
                "scroll" -> a11y { it.swipe(a.optString("direction")); ExecResult() }
                "web_search" -> webSearch(a.optString("query"))

                "faceguard_status" -> ExecResult(data = FaceGuardBridge.status(ctx))
                "faceguard_enable" -> ExecResult(data = FaceGuardBridge.enable(ctx))
                "faceguard_disable" -> ExecResult(data = FaceGuardBridge.disable(ctx))
                "faceguard_interval" -> ExecResult(data = FaceGuardBridge.setInterval(ctx, a.optInt("minutes", 10)))
                "faceguard_check_now" -> ExecResult(data = FaceGuardBridge.checkNow(ctx))
                "faceguard_open" -> { FaceGuardBridge.openSettings(ctx); ExecResult() }

                "security_audit" -> ExecResult(data = PermissionAudit.summary(ctx))
                "check_link" -> {
                    val u = a.optString("url")
                    ExecResult(data = if (u.isBlank()) "no url given" else LinkChecker.describe(LinkChecker.check(u)))
                }

                "set_mode" -> { MaxPrefs.setMode(ctx, if (a.optString("mode") == "friendly") MaxMode.FRIENDLY else MaxMode.ASSISTANT); ExecResult() }
                "set_language" -> {
                    MaxLang.entries.firstOrNull { it.code == a.optString("lang") }?.let { MaxPrefs.setLang(ctx, it) }
                    ExecResult()
                }
                "bubble" -> { if (a.optBoolean("show", true)) BubbleService.show(ctx) else BubbleService.hide(ctx); ExecResult() }
                "emergency_lock" -> { EmergencyLock.activate(ctx, "কণ্ঠ/AI নির্দেশ"); ExecResult() }
                else -> ExecResult(error = "unsupported")
            }
        } catch (_: SecurityException) { ExecResult(error = "perm") }
        catch (_: Exception) { ExecResult(error = "failed") }
    }

    // ---------- helpers ----------
    private inline fun a11y(block: (LockAccessibilityService) -> ExecResult): ExecResult {
        val s = MaxAccessibilityService.instance ?: return ExecResult(error = "a11y")
        return block(s)
    }

    private fun start(i: Intent) { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); ctx.startActivity(i) }

    private fun launchPackage(pkg: String): Boolean {
        val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        start(i); return true
    }

    private fun hasPerm(p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED

    private fun openApp(name: String): ExecResult {
        val q = name.trim().lowercase()
        if (q.isEmpty()) return ExecResult(error = "no_app:?")
        val pm = ctx.packageManager
        val apps = runCatching {
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        }.getOrElse { emptyList() }
        val best = apps.map { ri ->
            val label = ri.loadLabel(pm).toString().lowercase()
            ri to when {
                label == q -> 3; label.startsWith(q) -> 2
                label.contains(q) || q.contains(label) -> 1; else -> 0
            }
        }.filter { it.second > 0 }.maxByOrNull { it.second }?.first ?: return ExecResult(error = "no_app:$name")
        return if (launchPackage(best.activityInfo.packageName)) ExecResult() else ExecResult(error = "no_app:$name")
    }

    private fun findNumber(nameOrNumber: String): String? {
        if (nameOrNumber.count { it.isDigit() } >= 6) return nameOrNumber.filter { it.isDigit() || it == '+' }
        if (!hasPerm(Manifest.permission.READ_CONTACTS)) return null
        ctx.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?", arrayOf("%$nameOrNumber%"), null
        )?.use { c -> if (c.moveToFirst()) return c.getString(0) }
        return null
    }

    private fun intl(number: String): String {
        val d = number.filter { it.isDigit() }
        return when {
            number.startsWith("+") -> d
            d.startsWith("00") -> d.drop(2)
            d.startsWith("0") -> MaxConfig.DEFAULT_COUNTRY_CODE + d.drop(1)
            else -> d
        }
    }

    private fun call(contact: String): ExecResult {
        val num = findNumber(contact) ?: return ExecResult(error = "no_number:$contact")
        val act = if (hasPerm(Manifest.permission.CALL_PHONE)) Intent.ACTION_CALL else Intent.ACTION_DIAL
        start(Intent(act, Uri.parse("tel:${Uri.encode(num)}")))
        return ExecResult()
    }

    private suspend fun whatsappSend(contact: String, text: String): ExecResult {
        val num = findNumber(contact) ?: return ExecResult(error = "no_number:$contact")
        val pkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull {
            ctx.packageManager.getLaunchIntentForPackage(it) != null
        } ?: return ExecResult(error = "no_wa")
        val svc = MaxAccessibilityService.instance ?: return ExecResult(error = "a11y")
        start(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/${intl(num)}?text=${Uri.encode(text)}")).setPackage(pkg))
        delay(1500)
        return if (svc.clickByLabels(listOf("Send", "পাঠান", "भेजें"), 9000)) ExecResult() else ExecResult(error = "send_failed")
    }

    private suspend fun facebookPost(text: String): ExecResult {
        val s = MaxAccessibilityService.instance ?: return ExecResult(error = "a11y")
        if (!launchPackage("com.facebook.katana")) return ExecResult(error = "no_fb")
        delay(3000)
        val opened = s.clickByLabels(listOf("What's on your mind?", "What's on your mind", "আপনার মনে কী আছে?", "আপনার মনের কথা"), 9000)
        if (!opened) return ExecResult(error = "post_failed")
        delay(1200)
        if (!s.typeText(text)) return ExecResult(error = "post_failed")
        delay(600)
        return if (s.clickByLabels(listOf("POST", "Post", "পোস্ট"), 6000)) ExecResult() else ExecResult(error = "post_failed")
    }

    private fun setAlarm(h: Int, m: Int, label: String): ExecResult {
        start(Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, h); putExtra(AlarmClock.EXTRA_MINUTES, m)
            putExtra(AlarmClock.EXTRA_MESSAGE, label); putExtra(AlarmClock.EXTRA_SKIP_UI, true)
        })
        return ExecResult()
    }

    private fun torch(on: Boolean?) {
        val cm = ctx.getSystemService(CameraManager::class.java) ?: return
        val id = cm.cameraIdList.firstOrNull {
            cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return
        torchOn = on ?: !torchOn
        cm.setTorchMode(id, torchOn)
    }

    private fun volume(dir: String): ExecResult {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val d = when (dir) {
            "up" -> AudioManager.ADJUST_RAISE; "down" -> AudioManager.ADJUST_LOWER
            "mute" -> AudioManager.ADJUST_TOGGLE_MUTE; else -> return ExecResult(error = "failed")
        }
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, d, AudioManager.FLAG_SHOW_UI)
        return ExecResult()
    }

    private fun webSearch(q: String): ExecResult {
        start(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(q)}")))
        return ExecResult()
    }
}
