package com.cyberos.nexuslauncher.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LauncherSettingsRepositoryTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("cyber_os_launcher_prefs", Context.MODE_PRIVATE)
      .edit().clear().commit()
    context.getSharedPreferences("cyber_os_theme_prefs", Context.MODE_PRIVATE)
      .edit().clear().commit()
  }

  @Test
  fun `default settings enforce no-glow dark design and Animation No 1`() {
    val repo = LauncherSettingsRepository(context)
    val s = repo.settings.value

    assertFalse(s.brightEffectEnabled)
    assertEquals(GlowLevel.OFF, s.glowLevel)
    assertFalse(s.textGlowEnabled)
    assertEquals(HackerAnimationStyle.ANIMATION_1, s.hackerAnimationStyle)
    assertTrue(s.hackerAnimEnabled)
    assertTrue(s.orbitZoomTransitionEnabled)
  }

  @Test
  fun `bright glow level updates persist across instances and resetToDefaults clears them`() {
    val repo1 = LauncherSettingsRepository(context)
    repo1.updateGlowLevel(GlowLevel.HIGH)
    assertTrue(repo1.settings.value.isBrightGlowActive)
    assertEquals(GlowLevel.HIGH, repo1.settings.value.glowLevel)

    val repo2 = LauncherSettingsRepository(context)
    assertTrue(repo2.settings.value.isBrightGlowActive)
    assertEquals(GlowLevel.HIGH, repo2.settings.value.glowLevel)

    repo2.resetToDefaults()
    assertFalse(repo2.settings.value.isBrightGlowActive)
    assertEquals(GlowLevel.OFF, repo2.settings.value.glowLevel)

    val repo3 = LauncherSettingsRepository(context)
    assertFalse(repo3.settings.value.isBrightGlowActive)
  }

  @Test
  fun `home background theme catalog exposes Solo Leveling Code 1 and persists selection`() {
    val catalog = com.cyberos.nexuslauncher.ui.theme.PremiumThemeCatalog
    assertEquals("1", catalog.SOLO_LEVELING.code)
    assertEquals("Solo Leveling", catalog.SOLO_LEVELING.name)
    assertEquals(com.example.R.drawable.theme_bg_solo_leveling_1, catalog.SOLO_LEVELING.drawableRes)
    assertEquals(com.example.R.drawable.theme_orbit_center_solo_leveling_1, catalog.SOLO_LEVELING.orbitCenterDrawableRes)
    assertEquals(com.example.R.drawable.theme_orbit_icon_solo_leveling_1, catalog.SOLO_LEVELING.orbitIconDrawableRes)
    assertEquals("0", catalog.DEFAULT_CLEAN.code)
    assertEquals(null, catalog.DEFAULT_CLEAN.orbitCenterDrawableRes)
    assertEquals(null, catalog.DEFAULT_CLEAN.orbitIconDrawableRes)

    val repo1 = LauncherSettingsRepository(context)
    assertEquals("0", repo1.settings.value.homeWallpaperCode)

    repo1.updateHomeWallpaperCode(catalog.SOLO_LEVELING.code)
    repo1.updateHomeWallpaperOpacity(0.75f)
    assertEquals("1", repo1.settings.value.homeWallpaperCode)
    assertEquals(0.75f, repo1.settings.value.homeWallpaperOpacity, 0.001f)

    val repo2 = LauncherSettingsRepository(context)
    assertEquals("1", repo2.settings.value.homeWallpaperCode)
    assertEquals(0.75f, repo2.settings.value.homeWallpaperOpacity, 0.001f)

    repo2.resetToDefaults()
    assertEquals("0", repo2.settings.value.homeWallpaperCode)
  }
}
