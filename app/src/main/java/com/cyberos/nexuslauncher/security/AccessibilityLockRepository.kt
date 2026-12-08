package com.cyberos.nexuslauncher.security

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AccessibilityLockRepository(private val context: Context) {

  fun isAccessibilityServiceEnabled(): Boolean = isServiceEnabled(context)

  suspend fun isServiceEnabledAsync(): Boolean = withContext(Dispatchers.IO) {
    isServiceEnabled(context)
  }

  fun requestAccessibilitySettings() {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    context.startActivity(intent)
  }

  fun triggerLock(): Boolean {
    return LockAccessibilityService.lockScreen()
  }

  companion object {
    fun isServiceEnabled(context: Context): Boolean {
      if (LockAccessibilityService.isRunning || LockAccessibilityService.instance != null) return true
      val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
      val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_GENERIC)
      val expectedId = "${context.packageName}/${LockAccessibilityService::class.java.canonicalName}"
      return enabledServices.any { it.id.equals(expectedId, ignoreCase = true) }
    }
  }
}
