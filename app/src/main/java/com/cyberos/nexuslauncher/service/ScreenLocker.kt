package com.cyberos.nexuslauncher.service

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import com.cyberos.nexuslauncher.security.AccessibilityLockRepository
import com.cyberos.nexuslauncher.security.LockAccessibilityService
import com.example.R

/**
 * Uses the unified LockAccessibilityService to lock the screen on double-tap.
 * Avoids registering a duplicate AccessibilityService in AndroidManifest.xml.
 */
object ScreenLocker {
  val isEnabled: Boolean get() = LockAccessibilityService.isRunning

  fun isEnabled(ctx: Context): Boolean = AccessibilityLockRepository.isServiceEnabled(ctx)

  /** Locks the screen. If the accessibility service is off, prompts and opens Accessibility settings. */
  fun lock(ctx: Context): Boolean {
    if (LockAccessibilityService.lockScreen()) {
      return true
    }
    Toast.makeText(ctx, ctx.getString(R.string.a11y_hint), Toast.LENGTH_LONG).show()
    openAccessibilitySettings(ctx)
    return false
  }

  fun openAccessibilitySettings(ctx: Context) {
    runCatching {
      ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
  }
}
