package com.cyberos.nexuslauncher.settings

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HackerAnimationSettingsTest {

  @Test
  fun `verify hacker animation default preferences`() {
    val prefs = LauncherPreferences()
    assertTrue(prefs.hackerAnimEnabled)
    assertEquals(HackerAnimationStyle.ANIMATION_1, prefs.hackerAnimationStyle)
    assertEquals(HackerAnimSpeed.NORMAL, prefs.hackerAnimSpeed)
    assertEquals(HackerAnimIntensity.BALANCED, prefs.hackerAnimIntensity)
    assertEquals(NeonCyan, prefs.hackerPrimaryColor)
    assertEquals(HackerGlowIntensity.MINIMAL, prefs.hackerGlowIntensity)
    assertTrue(prefs.orbitZoomTransitionEnabled)
  }

  @Test
  fun `verify hacker animation speed and intensity configurations`() {
    // Speed durations
    assertEquals(800L, HackerAnimSpeed.SLOW.durationMs)
    assertEquals(520L, HackerAnimSpeed.NORMAL.durationMs)
    assertEquals(320L, HackerAnimSpeed.FAST.durationMs)

    // Intensity particle counts
    assertTrue(HackerAnimIntensity.SUBTLE.particleCount < HackerAnimIntensity.BALANCED.particleCount)
    assertTrue(HackerAnimIntensity.BALANCED.particleCount < HackerAnimIntensity.STRONG.particleCount)

    // Animation style 1 is preferred
    assertEquals("anim_1", HackerAnimationStyle.ANIMATION_1.id)
    assertTrue(HackerAnimationStyle.ANIMATION_1.label.contains("Animation No. 1"))
  }

  @Test
  fun `verify repository updates and persists hacker animation settings`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LauncherSettingsRepository(context)

    // 1. Toggle master hacker animation
    repo.updateHackerAnimEnabled(false)
    assertFalse(repo.settings.value.hackerAnimEnabled)
    repo.updateHackerAnimEnabled(true)
    assertTrue(repo.settings.value.hackerAnimEnabled)

    // 2. Update speed
    repo.updateHackerAnimSpeed(HackerAnimSpeed.FAST)
    assertEquals(HackerAnimSpeed.FAST, repo.settings.value.hackerAnimSpeed)

    // 3. Update intensity
    repo.updateHackerAnimIntensity(HackerAnimIntensity.STRONG)
    assertEquals(HackerAnimIntensity.STRONG, repo.settings.value.hackerAnimIntensity)

    // 4. Update primary color
    repo.updateHackerPrimaryColor(NeonMagenta)
    assertEquals(NeonMagenta, repo.settings.value.hackerPrimaryColor)

    // 5. Update glow intensity
    repo.updateHackerGlowIntensity(HackerGlowIntensity.MODERATE)
    assertEquals(HackerGlowIntensity.MODERATE, repo.settings.value.hackerGlowIntensity)

    // 6. Update orbit zoom transition
    repo.updateOrbitZoomTransitionEnabled(false)
    assertFalse(repo.settings.value.orbitZoomTransitionEnabled)
    repo.updateOrbitZoomTransitionEnabled(true)
    assertTrue(repo.settings.value.orbitZoomTransitionEnabled)

    // 7. Verify fresh repository loads persisted settings
    val reloadedRepo = LauncherSettingsRepository(context)
    assertEquals(HackerAnimSpeed.FAST, reloadedRepo.settings.value.hackerAnimSpeed)
    assertEquals(HackerAnimIntensity.STRONG, reloadedRepo.settings.value.hackerAnimIntensity)
    assertEquals(HackerGlowIntensity.MODERATE, reloadedRepo.settings.value.hackerGlowIntensity)
    assertTrue(reloadedRepo.settings.value.orbitZoomTransitionEnabled)
  }
}
