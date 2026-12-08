package com.cyberos.nexuslauncher.settings

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.data.RingSlot
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.home.MaxHomeController
import com.cyberos.nexuslauncher.hud.CyberWeather
import com.cyberos.nexuslauncher.hud.OrbitAction
import com.cyberos.nexuslauncher.hud.OrbitCenterTimeDetailCore
import com.cyberos.nexuslauncher.hud.OrbitHudScreen
import com.cyberos.nexuslauncher.hud.OrbitRing
import com.cyberos.nexuslauncher.hud.OrbitRingMode
import com.cyberos.nexuslauncher.hud.RamBoosterRepository
import com.cyberos.nexuslauncher.hud.WeatherRepository
import com.cyberos.nexuslauncher.ui.theme.LocalLauncherTheme
import com.cyberos.nexuslauncher.ui.theme.PresetThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OrbitRingPreferencesTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  private val sampleApps = listOf(
    AppItem(packageName = "com.test.alpha", activityName = "MainActivity", label = "Alpha"),
    AppItem(packageName = "com.test.beta", activityName = "MainActivity", label = "Beta")
  )

  private val sampleActions = listOf(
    OrbitAction("apps", "Apps", Icons.Default.Apps) {}
  )

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("cyberos_nexus_settings", Context.MODE_PRIVATE)
      .edit().clear().commit()
  }

  @Test
  fun `LauncherSettingsRepository persists ringScale, appIconScale, and showOrbitAppNames with thin ring defaults`() {
    val repo = LauncherSettingsRepository(context)
    assertTrue(repo.settings.value.showOrbitAppNames)
    assertFalse(repo.settings.value.showOrbitTicks)
    assertFalse(repo.settings.value.surroundEffectEnabled)
    assertEquals(OrbitSurroundEffectStyle.MINIMAL_CLEAN, repo.settings.value.surroundEffectStyle)
    assertEquals(1.0f, repo.settings.value.ringScale, 0.001f)
    assertEquals(1.0f, repo.settings.value.appIconScale, 0.001f)

    repo.updateRingScale(1.42f)
    repo.updateAppIconScale(1.60f)
    repo.updateShowOrbitAppNames(false)
    repo.updateSurroundEffectEnabled(true)
    repo.updateShowTicks(true)

    val reloaded = LauncherSettingsRepository(context)
    assertEquals(1.42f, reloaded.settings.value.ringScale, 0.001f)
    assertEquals(1.60f, reloaded.settings.value.appIconScale, 0.001f)
    assertFalse(reloaded.settings.value.showOrbitAppNames)
    assertTrue(reloaded.settings.value.surroundEffectEnabled)
    assertTrue(reloaded.settings.value.showOrbitTicks)

    // Verify bounds clamping
    reloaded.updateRingScale(2.5f)
    assertEquals(1.45f, reloaded.settings.value.ringScale, 0.001f)
    reloaded.updateAppIconScale(0.2f)
    assertEquals(0.60f, reloaded.settings.value.appIconScale, 0.001f)
    reloaded.updateAppIconScale(2.5f)
    assertEquals(1.65f, reloaded.settings.value.appIconScale, 0.001f)

    reloaded.resetToDefaults()
    assertTrue(reloaded.settings.value.showOrbitAppNames)
    assertFalse(reloaded.settings.value.showOrbitTicks)
    assertFalse(reloaded.settings.value.surroundEffectEnabled)
    assertEquals(1.0f, reloaded.settings.value.ringScale, 0.001f)
    assertEquals(1.0f, reloaded.settings.value.appIconScale, 0.001f)
  }

  @Test
  fun `OrbitRing toggles app name labels and scales app icons smaller and larger`() {
    var showNames by mutableStateOf(true)
    var iconScale by mutableFloatStateOf(0.60f)

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          OrbitRing(
            ringDiameter = 400.dp,
            mode = OrbitRingMode.APPS,
            actions = sampleActions,
            apps = sampleApps,
            ringSlots = listOf(
              RingSlot.App("com.test.alpha"),
              RingSlot.Folder("f1", "Games", listOf("com.test.beta"))
            ),
            appIconScale = iconScale,
            showAppNames = showNames
          ) {
            OrbitCenterTimeDetailCore(
              weather = CyberWeather(),
              ringMode = OrbitRingMode.APPS
            )
          }
        }
      }
    }

    composeTestRule.mainClock.advanceTimeBy(120)
    composeTestRule.onNodeWithTag("ring_app_label_com.test.alpha", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("ring_slot_label_ring_folder_f1", useUnmergedTree = true).assertIsDisplayed()

    val smallWidth = composeTestRule
      .onNodeWithTag("ring_app_icon_com.test.alpha", useUnmergedTree = true)
      .getUnclippedBoundsInRoot()
      .width

    composeTestRule.runOnUiThread {
      iconScale = 1.65f
      showNames = false
    }
    repeat(6) { composeTestRule.mainClock.advanceTimeBy(100) }

    val largeWidth = composeTestRule
      .onNodeWithTag("ring_app_icon_com.test.alpha", useUnmergedTree = true)
      .getUnclippedBoundsInRoot()
      .width

    assertTrue("Expected scaled up icon width ($largeWidth) > small width ($smallWidth)", largeWidth > smallWidth)
    assertEquals(0, composeTestRule.onAllNodesWithTag("ring_app_label_com.test.alpha", useUnmergedTree = true).fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithTag("ring_slot_label_ring_folder_f1", useUnmergedTree = true).fetchSemanticsNodes().size)
  }

  @Test
  fun `LauncherSettingsScreen navigates to OrbitRingSettingsPage and toggles showAppNames`() {
    val repo = LauncherSettingsRepository(context)
    assertTrue(repo.settings.value.showOrbitAppNames)

    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          LauncherSettingsScreen(
            settingsRepo = repo,
            installedApps = sampleApps,
            onClose = {}
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_tab_HUD_LAYOUT").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_row_orbit_ring").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("orbit_ring_size_slider")
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("orbit_app_icon_size_slider")
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("orbit_show_app_names_switch")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()

    composeTestRule.waitForIdle()
    assertFalse(repo.settings.value.showOrbitAppNames)

    composeTestRule.onNodeWithTag("orbit_show_app_names_switch").performClick()
    composeTestRule.waitForIdle()
    assertTrue(repo.settings.value.showOrbitAppNames)
  }

  @Test
  fun `OrbitHudScreen displays app logo and name for 9th+ and previously removed apps added via store`() {
    context.getSharedPreferences("orbit_ring_removed", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .putStringSet("removed_packages", setOf("com.test.readd"))
      .putBoolean("has_seeded_initial_ring", false)
      .commit()
    context.getSharedPreferences(MaxStore.PREFS, Context.MODE_PRIVATE).edit().clear().commit()

    val maxHome = MaxHomeController(context)
    maxHome.store.clearRing()
    maxHome.store.hidden.toList().forEach { maxHome.store.unhide(it) }

    val repo = LauncherSettingsRepository(context)
    val dummyLogo = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).asImageBitmap()
    val installedApps = (1..8).map { idx ->
      AppItem(
        packageName = "com.test.app$idx",
        activityName = "MainActivity",
        label = "App $idx",
        bitmapIcon = dummyLogo
      )
    } + listOf(
      AppItem(
        packageName = "com.test.extra9",
        activityName = "MainActivity",
        label = "Extra Nine",
        bitmapIcon = dummyLogo
      ),
      AppItem(
        packageName = "com.test.readd",
        activityName = "MainActivity",
        label = "Readded App",
        bitmapIcon = dummyLogo
      )
    )

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          OrbitHudScreen(
            apps = installedApps,
            weatherRepo = WeatherRepository(context),
            ramRepo = RamBoosterRepository(context),
            settingsRepo = repo,
            onOpenDrawer = {},
            onOpenDialer = {},
            onOpenVoice = {},
            onOpenNews = {},
            onOpenSettings = {},
            onLaunchApp = {},
            maxHomeController = maxHome
          )
        }
      }
    }

    repeat(5) { composeTestRule.mainClock.advanceTimeBy(100) }

    // Add 9th+ app and previously-removed app just as Home long-press Add Apps does
    composeTestRule.runOnUiThread {
      maxHome.store.addApps(listOf("com.test.extra9", "com.test.readd"))
    }
    repeat(6) { composeTestRule.mainClock.advanceTimeBy(100) }

    composeTestRule.onNodeWithTag("ring_app_icon_com.test.extra9", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("ring_app_bitmap_image_com.test.extra9", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("ring_app_label_com.test.extra9", useUnmergedTree = true)
      .assertIsDisplayed()
      .assertTextEquals("Extra Nine")

    composeTestRule.onNodeWithTag("ring_app_icon_com.test.readd", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("ring_app_bitmap_image_com.test.readd", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("ring_app_label_com.test.readd", useUnmergedTree = true)
      .assertIsDisplayed()
      .assertTextEquals("Readded App")
  }
}
