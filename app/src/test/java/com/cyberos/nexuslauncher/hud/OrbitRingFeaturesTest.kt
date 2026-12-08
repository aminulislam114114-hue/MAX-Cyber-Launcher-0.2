package com.cyberos.nexuslauncher.hud

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.cyberos.nexuslauncher.ai.LauncherActionCommand
import com.cyberos.nexuslauncher.ai.LauncherActionType
import com.cyberos.nexuslauncher.drawer.AppCategory
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.settings.HackerAnimSpeed
import com.cyberos.nexuslauncher.settings.LauncherSettingsRepository
import com.cyberos.nexuslauncher.ui.theme.LocalLauncherTheme
import com.cyberos.nexuslauncher.ui.theme.PresetThemes
import com.cyberos.nexuslauncher.voice.VoiceAssistantController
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
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class OrbitRingFeaturesTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  private val sampleApps = listOf(
    AppItem("com.google.android.youtube", "", "YouTube", category = AppCategory.MEDIA),
    AppItem("com.spotify.music", "", "Spotify", category = AppCategory.MEDIA),
    AppItem("org.videolan.vlc", "", "VLC Player", category = AppCategory.TOOLS),
    AppItem("com.android.calculator2", "", "Calculator", category = AppCategory.TOOLS)
  )

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("cyberos_nexus_settings", Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences("orbit_media_center", Context.MODE_PRIVATE).edit().clear().commit()
  }

  @Test
  fun `findMediaPlayerApps detects music and video apps cleanly`() {
    val mediaApps = findMediaPlayerApps(sampleApps)
    val pkgs = mediaApps.map { it.packageName }.toSet()
    assertTrue("com.google.android.youtube" in pkgs)
    assertTrue("com.spotify.music" in pkgs)
    assertTrue("org.videolan.vlc" in pkgs)
    assertFalse("com.android.calculator2" in pkgs)
  }

  @Test
  fun `OrbitRing Dialer icon triggers zoom-in hacker animation then opens dialer`() {
    val settingsRepo = LauncherSettingsRepository(context)
    settingsRepo.updateHackerAnimEnabled(true)
    settingsRepo.updateHackerAnimSpeed(HackerAnimSpeed.FAST)
    var dialerOpened = false

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          OrbitHudScreen(
            apps = sampleApps,
            weatherRepo = WeatherRepository(context),
            ramRepo = RamBoosterRepository(context),
            settingsRepo = settingsRepo,
            onOpenDrawer = {},
            onOpenDialer = { dialerOpened = true },
            onOpenVoice = {},
            onOpenNews = {},
            onOpenSettings = {},
            onLaunchApp = {}
          )
        }
      }
    }

    composeTestRule.mainClock.advanceTimeBy(150)
    // Switch from APPS mode to SYSTEM mode where Orbit action icons live
    composeTestRule.onNodeWithTag("orbit_mode_circle_button").performClick()
    repeat(8) { composeTestRule.mainClock.advanceTimeBy(100) }

    // Verify Dialer, Song, and single Voice icon exist (no duplicate voice icons)
    composeTestRule.onNodeWithTag("orbit_action_icon_dialer", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("orbit_action_icon_song", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onAllNodesWithContentDescription("AI Voice", useUnmergedTree = true).assertCountEquals(1)

    // Tap Dialer icon -> starts zoom-in animation, then fires onOpenDialer after animation completes
    composeTestRule.onNodeWithTag("orbit_action_icon_dialer", useUnmergedTree = true).performClick()
    composeTestRule.mainClock.advanceTimeBy(100)
    assertFalse("Dialer should wait for zoom-in animation before opening", dialerOpened)

    repeat(12) { composeTestRule.mainClock.advanceTimeBy(100) }
    assertTrue("Dialer should open after zoom-in hacker animation finishes", dialerOpened)
  }

  @Test
  fun `OrbitRing Song icon connects Music or Video app and keeps background musical visualizer in Orbit center`() {
    val settingsRepo = LauncherSettingsRepository(context)
    var launchedPackage: String? = null

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          OrbitHudScreen(
            apps = sampleApps,
            weatherRepo = WeatherRepository(context),
            ramRepo = RamBoosterRepository(context),
            settingsRepo = settingsRepo,
            onOpenDrawer = {},
            onOpenDialer = {},
            onOpenVoice = {},
            onOpenNews = {},
            onOpenSettings = {},
            onLaunchApp = { app -> launchedPackage = app.packageName }
          )
        }
      }
    }

    composeTestRule.mainClock.advanceTimeBy(150)
    composeTestRule.onNodeWithTag("orbit_mode_circle_button").performClick()
    repeat(8) { composeTestRule.mainClock.advanceTimeBy(100) }

    // Open Song Hub inside Orbit Center
    composeTestRule.onNodeWithTag("orbit_action_icon_song", useUnmergedTree = true).performClick()
    repeat(4) { composeTestRule.mainClock.advanceTimeBy(100) }
    composeTestRule.onNodeWithTag("orbit_center_music_core").assertIsDisplayed()

    // Open Music & Video Apps Picker and connect YouTube
    composeTestRule.onNodeWithTag("orbit_song_connect_apps_btn").performClick()
    repeat(4) { composeTestRule.mainClock.advanceTimeBy(100) }
    composeTestRule.onNodeWithTag("music_video_apps_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("music_app_item_com.google.android.youtube").performClick()
    repeat(4) { composeTestRule.mainClock.advanceTimeBy(100) }

    assertEquals("com.google.android.youtube", launchedPackage)
    composeTestRule.onNodeWithTag("orbit_center_music_visualizer").assertIsDisplayed()

    // Minimize Song Hub to background -> musical animation stays visible in center of Orbit Ring
    composeTestRule.onNodeWithTag("orbit_song_minimize_btn").performClick()
    repeat(4) { composeTestRule.mainClock.advanceTimeBy(100) }
    assertEquals(0, composeTestRule.onAllNodesWithTag("orbit_center_music_core").fetchSemanticsNodes().size)
    composeTestRule.onNodeWithTag("orbit_center_music_visualizer").assertIsDisplayed()
  }

  @Test
  fun `OrbitRing Voice icon opens Voice Animation Logo in Orbit center and executes command`() {
    val settingsRepo = LauncherSettingsRepository(context)
    val voiceController = VoiceAssistantController(context)
    var fullChatOpened = false
    var executedCommand: LauncherActionCommand? = null

    try {
      composeTestRule.mainClock.autoAdvance = false
      composeTestRule.setContent {
        CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
          MaterialTheme {
            OrbitHudScreen(
              apps = sampleApps,
              weatherRepo = WeatherRepository(context),
              ramRepo = RamBoosterRepository(context),
              settingsRepo = settingsRepo,
              onOpenDrawer = {},
              onOpenDialer = {},
              onOpenVoice = { fullChatOpened = true },
              onOpenNews = {},
              onOpenSettings = {},
              onLaunchApp = {},
              voiceController = voiceController,
              onExecuteAICommand = { cmd -> executedCommand = cmd }
            )
          }
        }
      }

      composeTestRule.mainClock.advanceTimeBy(150)
      composeTestRule.onNodeWithTag("orbit_mode_circle_button").performClick()
      repeat(8) { composeTestRule.mainClock.advanceTimeBy(100) }

      // Tap existing AI Voice icon -> displays Voice Animation Logo directly inside Orbit Ring center
      composeTestRule.onNodeWithTag("orbit_action_icon_ai_voice", useUnmergedTree = true).performClick()
      repeat(4) { composeTestRule.mainClock.advanceTimeBy(100) }

      assertFalse("Voice icon should open assistant inside Orbit Ring, not full chat screen", fullChatOpened)
      composeTestRule.onNodeWithTag("orbit_center_voice_assistant").assertIsDisplayed()
      composeTestRule.onNodeWithTag("orbit_voice_logo_button").assertIsDisplayed()

      // Give a directive ("Open Settings") and verify execution
      composeTestRule.onNodeWithTag("orbit_voice_type_cmd_btn").performClick()
      repeat(3) { composeTestRule.mainClock.advanceTimeBy(100) }
      composeTestRule.onNodeWithTag("orbit_voice_command_input").performTextInput("Open Settings")
      composeTestRule.onNodeWithTag("orbit_voice_send_button").performClick()
      repeat(5) { composeTestRule.mainClock.advanceTimeBy(100) }

      assertEquals(LauncherActionType.OPEN_SETTINGS, executedCommand?.actionType)
      composeTestRule.onNodeWithTag("orbit_voice_status_text").assertIsDisplayed()
    } finally {
      voiceController.destroy()
    }
  }
}
