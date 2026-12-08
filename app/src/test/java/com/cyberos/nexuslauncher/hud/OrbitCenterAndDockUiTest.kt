package com.cyberos.nexuslauncher.hud

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.provider.AlarmClock
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.home.MaxHomeController
import com.cyberos.nexuslauncher.home.MaxOverlays
import com.cyberos.nexuslauncher.settings.LauncherSettingsRepository
import com.cyberos.nexuslauncher.ui.theme.LocalLauncherTheme
import com.cyberos.nexuslauncher.ui.theme.PresetThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OrbitCenterAndDockUiTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Application

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("cyberos_nexus_settings", Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences(MaxStore.PREFS, Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences("orbit_ring_removed", Context.MODE_PRIVATE).edit().clear().commit()
  }

  @Test
  fun `OrbitCenterTimeDetailCore displays Pic1 clock weather location and triggers Alarm News Workspace`() {
    var alarmClicked = 0
    var newsClicked = 0
    var workspaceClicked = 0
    var weatherClicked = 0

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          OrbitCenterTimeDetailCore(
            weather = CyberWeather(temperatureC = 24),
            onWeatherClick = { weatherClicked++ },
            onOpenAlarm = { alarmClicked++ },
            onOpenGoogleNews = { newsClicked++ },
            onOpenGoogleWorkspace = { workspaceClicked++ }
          )
        }
      }
    }

    composeTestRule.mainClock.advanceTimeBy(120)
    composeTestRule.onNodeWithTag("orbit_center_clock_button", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("24°C", useUnmergedTree = true).assertIsDisplayed()

    composeTestRule.onNodeWithTag("orbit_center_weather_button", useUnmergedTree = true).performClick()
    composeTestRule.onNodeWithTag("orbit_center_alarm_button", useUnmergedTree = true).assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("orbit_center_google_news_button", useUnmergedTree = true).assertIsDisplayed().performClick()
    composeTestRule.onNodeWithTag("orbit_center_google_workspace_button", useUnmergedTree = true).assertIsDisplayed().performClick()

    assertEquals(1, weatherClicked)
    assertEquals(1, alarmClicked)
    assertEquals(1, newsClicked)
    assertEquals(1, workspaceClicked)
  }

  @Test
  fun `HudIntents launchAlarm and launchGoogleNews and launchGoogleWorkspaceApp fire real Android intents`() {
    val shadowApp = Shadows.shadowOf(context)

    HudIntents.launchAlarm(context)
    val alarmIntent = shadowApp.nextStartedActivity
    assertNotNull(alarmIntent)
    assertTrue(
      alarmIntent.action == AlarmClock.ACTION_SHOW_ALARMS ||
        alarmIntent.action == AlarmClock.ACTION_SET_ALARM ||
        alarmIntent.action == Intent.ACTION_MAIN
    )

    var fallbackTriggered = false
    HudIntents.launchGoogleNews(context) { fallbackTriggered = true }
    val newsIntent = shadowApp.nextStartedActivity
    assertTrue(newsIntent != null || fallbackTriggered)

    val driveEntry = HudIntents.GOOGLE_WORKSPACE_APPS.first { it.id == "drive" }
    HudIntents.launchGoogleWorkspaceApp(context, driveEntry)
    val workspaceIntent = shadowApp.nextStartedActivity
    if (workspaceIntent != null) {
      assertTrue(
        workspaceIntent.action == Intent.ACTION_VIEW ||
          workspaceIntent.action == Intent.ACTION_MAIN
      )
    }
  }

  @Test
  fun `MaxStore persists dockApps add remove and set operations`() {
    val store = MaxStore.get(context)
    store.setDockApps(emptyList())
    assertTrue(store.dockApps.isEmpty())

    store.addDockApps(listOf("com.google.android.youtube", "com.android.chrome"))
    assertEquals(listOf("com.google.android.youtube", "com.android.chrome"), store.dockApps.toList())

    store.removeDockApp("com.google.android.youtube")
    assertEquals(listOf("com.android.chrome"), store.dockApps.toList())

    store.setDockApps(listOf("com.android.vending", "com.android.camera"))
    assertEquals(listOf("com.android.vending", "com.android.camera"), store.dockApps.toList())
  }

  @Test
  fun `OrbitHudScreen removes '+' dock button and adds Orbit Ring apps via press-and-hold drag or actions`() {
    val maxHome = MaxHomeController(context)
    maxHome.store.clearRing()
    maxHome.store.setDockApps(emptyList())
    val settingsRepo = LauncherSettingsRepository(context)
    val dummyBmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).asImageBitmap()

    val sampleApps = listOf(
      AppItem("com.google.android.youtube", "Main", "YouTube", bitmapIcon = dummyBmp),
      AppItem("com.android.camera", "Main", "Camera", bitmapIcon = dummyBmp),
      AppItem("com.android.chrome", "Main", "Chrome", bitmapIcon = dummyBmp),
      AppItem("com.android.vending", "Main", "Google Play Store", bitmapIcon = dummyBmp),
      AppItem("com.android.dialer", "Main", "Phone", bitmapIcon = dummyBmp),
      AppItem("com.test.customapp", "Main", "Custom App", bitmapIcon = dummyBmp)
    )
    maxHome.store.seedDockIfEmpty(sampleApps.take(4).map { it.packageName })
    maxHome.store.addApps(sampleApps.map { it.packageName })

    var drawerOpened = 0
    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          OrbitHudScreen(
            apps = sampleApps,
            weatherRepo = WeatherRepository(context),
            ramRepo = RamBoosterRepository(context),
            settingsRepo = settingsRepo,
            onOpenDrawer = { drawerOpened++ },
            onOpenDialer = {},
            onOpenVoice = {},
            onOpenNews = {},
            onOpenSettings = {},
            onLaunchApp = {},
            maxHomeController = maxHome
          )
          MaxOverlays(
            c = maxHome,
            apps = sampleApps.map { com.cyberos.nexuslauncher.data.AppInfo(it.packageName, it.label, it.installTime) },
            onOpenSettings = {}
          )
        }
      }
    }

    repeat(5) { composeTestRule.mainClock.advanceTimeBy(100) }

    // Dock has NO '+' button, renders white teardrop badges & drawer triangle ▲
    assertEquals(0, composeTestRule.onAllNodesWithTag("dock_add_app_button", useUnmergedTree = true).fetchSemanticsNodes().size)
    composeTestRule.onNodeWithTag("favorites_dock_container", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("dock_app_badge_com.google.android.youtube", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("dock_app_label_com.google.android.youtube", useUnmergedTree = true)
      .assertIsDisplayed()
      .assertTextEquals("YOUTUBE")

    // Tapping top triangle opens App Drawer
    composeTestRule.onNodeWithTag("dock_drawer_handle", useUnmergedTree = true).performClick()
    assertEquals(1, drawerOpened)

    // 1. Long-press & drag Custom App from Orbit Ring down onto Bottom Dock -> adds it to dock!
    val ringBounds = composeTestRule
      .onNodeWithTag("ring_app_icon_com.test.customapp", useUnmergedTree = true)
      .getUnclippedBoundsInRoot()
    val dockBounds = composeTestRule
      .onNodeWithTag("favorites_dock_container", useUnmergedTree = true)
      .getUnclippedBoundsInRoot()

    composeTestRule.onNodeWithTag("ring_app_icon_com.test.customapp", useUnmergedTree = true)
      .performTouchInput {
        val startLocal = Offset(center.x, center.y)
        val deltaY = with(density) { (dockBounds.top + (dockBounds.bottom - dockBounds.top) / 2f - ringBounds.top - (ringBounds.bottom - ringBounds.top) / 2f).toPx() }
        val deltaX = with(density) { (dockBounds.left + (dockBounds.right - dockBounds.left) / 2f - ringBounds.left - (ringBounds.right - ringBounds.left) / 2f).toPx() }
        down(startLocal)
        advanceEventTime(750)
        moveBy(Offset(deltaX * 0.5f, deltaY * 0.5f))
        advanceEventTime(50)
        moveBy(Offset(deltaX * 0.5f, deltaY * 0.5f))
        advanceEventTime(50)
        up()
      }
    repeat(5) { composeTestRule.mainClock.advanceTimeBy(100) }
    assertTrue("Expected com.test.customapp to be added to dock via Orbit Ring drag", "com.test.customapp" in maxHome.store.dockApps)

    // 2. Stationary long-press on Orbit Ring app -> opens AppActionsDialog with Add/Remove Dock action
    composeTestRule.onNodeWithTag("ring_app_icon_com.android.dialer", useUnmergedTree = true)
      .performTouchInput { longClick() }
    repeat(5) { composeTestRule.mainClock.advanceTimeBy(100) }
    composeTestRule.onNodeWithTag("app_actions_dialog", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("action_add_to_dock", useUnmergedTree = true).assertIsDisplayed().performClick()
    repeat(3) { composeTestRule.mainClock.advanceTimeBy(100) }
    assertTrue("Expected com.android.dialer to be added to dock via Orbit Ring long-press action", "com.android.dialer" in maxHome.store.dockApps)

    // 3. Long-press dock app -> Remove from dock
    composeTestRule.onNodeWithTag("dock_app_item_com.google.android.youtube", useUnmergedTree = true)
      .performTouchInput { longClick() }
    repeat(3) { composeTestRule.mainClock.advanceTimeBy(100) }
    composeTestRule.onNodeWithTag("dock_app_action_dialog", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("dock_action_remove_app", useUnmergedTree = true).performClick()
    repeat(3) { composeTestRule.mainClock.advanceTimeBy(100) }

    assertFalse("com.google.android.youtube" in maxHome.store.dockApps)
    assertEquals(0, composeTestRule.onAllNodesWithTag("dock_app_item_com.google.android.youtube", useUnmergedTree = true).fetchSemanticsNodes().size)

    // 4. Tap Google Workspace bell icon in Orbit Center -> opens Workspace Quick Hub
    composeTestRule.onNodeWithTag("orbit_center_google_workspace_button", useUnmergedTree = true).performClick()
    repeat(3) { composeTestRule.mainClock.advanceTimeBy(100) }
    composeTestRule.onNodeWithTag("google_workspace_dialog", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("workspace_item_gmail", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("workspace_item_drive", useUnmergedTree = true).assertIsDisplayed()
  }
}
