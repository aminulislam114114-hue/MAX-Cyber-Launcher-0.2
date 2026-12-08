package com.cyberos.nexuslauncher.max

import com.cyberos.nexuslauncher.security.LockAccessibilityService

/**
 * Unified bridge to the launcher's single [LockAccessibilityService], avoiding duplicate
 * AccessibilityService declarations in AndroidManifest.xml.
 */
object MaxAccessibilityService {
    val instance: LockAccessibilityService?
        get() = LockAccessibilityService.instance
}
