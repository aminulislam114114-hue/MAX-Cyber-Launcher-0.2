package com.cyberos.nexuslauncher.security

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Path
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class LockAccessibilityService : AccessibilityService() {

  companion object {
    @Volatile
    var instance: LockAccessibilityService? = null
      private set

    val isRunning: Boolean
      get() = instance != null

    fun performGlobal(action: Int): Boolean {
      val service = instance ?: return false
      return service.performGlobalAction(action)
    }

    fun home(): Boolean = performGlobal(GLOBAL_ACTION_HOME)
    fun back(): Boolean = performGlobal(GLOBAL_ACTION_BACK)
    fun recents(): Boolean = performGlobal(GLOBAL_ACTION_RECENTS)
    fun notifications(): Boolean = performGlobal(GLOBAL_ACTION_NOTIFICATIONS)
    fun quickSettings(): Boolean = performGlobal(GLOBAL_ACTION_QUICK_SETTINGS)
    fun powerDialog(): Boolean = performGlobal(GLOBAL_ACTION_POWER_DIALOG)

    fun lockScreen(): Boolean {
      val service = instance ?: return false
      return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
      } else {
        false
      }
    }

    fun takeScreenshot(): Boolean {
      val service = instance ?: return false
      return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        service.performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
      } else {
        false
      }
    }
  }

  override fun onServiceConnected() {
    super.onServiceConnected()
    instance = this
  }

  override fun onUnbind(intent: Intent?): Boolean {
    if (instance == this) {
      instance = null
    }
    return super.onUnbind(intent)
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

  override fun onInterrupt() {}

  override fun onDestroy() {
    super.onDestroy()
    if (instance == this) {
      instance = null
    }
  }

  fun lockScreen(): Boolean = Companion.lockScreen()
  fun goHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)
  fun goBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)
  fun recents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)

  fun swipe(direction: String): Boolean {
    val w = resources.displayMetrics.widthPixels.toFloat()
    val h = resources.displayMetrics.heightPixels.toFloat()
    val p = Path()
    when (direction) {
      "down" -> {
        p.moveTo(w / 2, h * 0.75f)
        p.lineTo(w / 2, h * 0.25f)
      }
      "up" -> {
        p.moveTo(w / 2, h * 0.25f)
        p.lineTo(w / 2, h * 0.75f)
      }
      "left" -> {
        p.moveTo(w * 0.8f, h / 2)
        p.lineTo(w * 0.2f, h / 2)
      }
      "right" -> {
        p.moveTo(w * 0.2f, h / 2)
        p.lineTo(w * 0.8f, h / 2)
      }
      else -> return false
    }
    return dispatchGesture(
      GestureDescription.Builder()
        .addStroke(GestureDescription.StrokeDescription(p, 0, 300))
        .build(),
      null,
      null
    )
  }

  suspend fun clickByLabels(labels: List<String>, timeoutMs: Long = 8000L): Boolean {
    val end = SystemClock.uptimeMillis() + timeoutMs
    while (SystemClock.uptimeMillis() < end) {
      val node = findByLabels(rootInActiveWindow, labels)
      if (node != null) {
        var n: AccessibilityNodeInfo? = node
        while (n != null && !n.isClickable) n = n.parent
        if (n?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) return true
      }
      delay(400)
    }
    return false
  }

  suspend fun typeText(text: String, timeoutMs: Long = 6000L): Boolean {
    val end = SystemClock.uptimeMillis() + timeoutMs
    while (SystemClock.uptimeMillis() < end) {
      val node = findEditable(rootInActiveWindow)
      if (node != null) {
        node.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val args = Bundle().apply {
          putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        if (node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) return true
      }
      delay(400)
    }
    return false
  }

  fun foregroundPackage(): String? = rootInActiveWindow?.packageName?.toString()

  fun screenHasPassword(): Boolean = hasPassword(rootInActiveWindow)

  private fun hasPassword(n: AccessibilityNodeInfo?): Boolean {
    if (n == null) return false
    if (n.isPassword) return true
    for (i in 0 until n.childCount) {
      if (hasPassword(n.getChild(i))) return true
    }
    return false
  }

  suspend fun takeShot(): Bitmap? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
    return suspendCancellableCoroutine { cont ->
      try {
        takeScreenshot(
          Display.DEFAULT_DISPLAY,
          mainExecutor,
          object : TakeScreenshotCallback {
            override fun onSuccess(result: ScreenshotResult) {
              val hb = result.hardwareBuffer
              val bmp = try {
                Bitmap.wrapHardwareBuffer(hb, result.colorSpace)
                  ?.copy(Bitmap.Config.ARGB_8888, false)
              } catch (_: Exception) {
                null
              }
              try {
                hb.close()
              } catch (_: Exception) {}
              if (cont.isActive) cont.resume(bmp)
            }

            override fun onFailure(errorCode: Int) {
              if (cont.isActive) cont.resume(null)
            }
          }
        )
      } catch (_: Exception) {
        if (cont.isActive) cont.resume(null)
      }
    }
  }

  private fun findByLabels(n: AccessibilityNodeInfo?, labels: List<String>): AccessibilityNodeInfo? {
    if (n == null) return null
    val t = n.text?.toString()
    val d = n.contentDescription?.toString()
    val hit = labels.any { l ->
      t.equals(l, true) || d.equals(l, true) ||
        (l.length > 6 && (t?.contains(l, true) == true || d?.contains(l, true) == true))
    }
    if (hit) return n
    for (i in 0 until n.childCount) {
      findByLabels(n.getChild(i), labels)?.let { return it }
    }
    return null
  }

  private fun findEditable(n: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
    if (n == null) return null
    if (n.isEditable || n.className == "android.widget.EditText") return n
    for (i in 0 until n.childCount) {
      findEditable(n.getChild(i))?.let { return it }
    }
    return null
  }
}
