package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import org.robolectric.Robolectric
// Uses com.example.MainActivity declared in AndroidManifest.xml

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("MAX", appName)
  }

  @Test
  fun `launch MainActivity without crashing`() {
    val activityController = Robolectric.buildActivity(MainActivity::class.java).create()
    val activity = activityController.get()
    org.junit.Assert.assertNotNull(activity)
  }

  @Test
  fun `verify edge panel config and layout mode persistence`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.cyberos.nexuslauncher.edgepanel.EdgePanelRepository(context)

    // Default layout mode is Orbit Ring
    assertEquals(com.cyberos.nexuslauncher.edgepanel.LauncherLayoutMode.ORBIT_RING, repo.config.value.launcherLayoutMode)

    // Switch to Grid Layout
    repo.updateConfig { it.copy(launcherLayoutMode = com.cyberos.nexuslauncher.edgepanel.LauncherLayoutMode.GRID) }
    assertEquals(com.cyberos.nexuslauncher.edgepanel.LauncherLayoutMode.GRID, repo.config.value.launcherLayoutMode)

    // Adjust icon size and text size
    repo.updateConfig { it.copy(iconSizeDp = 64, textSizeSp = 14f) }
    assertEquals(64, repo.config.value.iconSizeDp)
    assertEquals(14f, repo.config.value.textSizeSp)
  }

  @Test
  fun `verify font color and glow settings`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.cyberos.nexuslauncher.settings.LauncherSettingsRepository(context)

    // Toggle glow on
    repo.updateTextGlowEnabled(true)
    assertEquals(true, repo.settings.value.textGlowEnabled)

    // Toggle glow off
    repo.updateTextGlowEnabled(false)
    assertEquals(false, repo.settings.value.textGlowEnabled)

    // Apply normal font mode
    repo.applyNormalFontMode(androidx.compose.ui.graphics.Color.White)
    assertEquals(false, repo.settings.value.textGlowEnabled)
    assertEquals(androidx.compose.ui.graphics.Color.White, repo.themeManager.currentTheme.value.textColor)
  }
}
