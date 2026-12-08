package com.cyberos.nexuslauncher.hud

import android.os.Build
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.cyberos.nexuslauncher.MainActivity
import com.cyberos.nexuslauncher.drawer.AppCategory
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.ui.theme.LocalLauncherTheme
import com.cyberos.nexuslauncher.ui.theme.PresetThemes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class CurvedRadialArcTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private val orderedApps = listOf(
    AppItem("com.alpha", "", "Alpha", category = AppCategory.TOOLS),
    AppItem("com.browser", "", "Browser", category = AppCategory.TOOLS),
    AppItem("com.camera", "", "Camera", category = AppCategory.MEDIA),
    AppItem("com.dialer", "", "Dialer", category = AppCategory.SOCIAL),
    AppItem("com.email", "", "Email", category = AppCategory.SOCIAL),
    AppItem("com.files", "", "Files", category = AppCategory.TOOLS),
    AppItem("com.gemini", "", "Gemini", category = AppCategory.TOOLS),
    AppItem("com.gmail", "", "Gmail", category = AppCategory.SOCIAL),
    AppItem("com.google", "", "Google", category = AppCategory.TOOLS),
    AppItem("com.imo", "", "Imo", category = AppCategory.SOCIAL),
    AppItem("com.instagram", "", "Instagram", category = AppCategory.SOCIAL),
    AppItem("com.lite", "", "Lite", category = AppCategory.SOCIAL),
    AppItem("com.maps", "", "Maps", category = AppCategory.TOOLS),
    AppItem("com.max", "", "Max", category = AppCategory.TOOLS),
    AppItem("com.meet", "", "Meet", category = AppCategory.SOCIAL),
    AppItem("com.messages", "", "Messages", category = AppCategory.SOCIAL),
    AppItem("com.messenger", "", "Messenger", category = AppCategory.SOCIAL),
    AppItem("com.notes", "", "Notes", category = AppCategory.TOOLS),
    AppItem("com.phone", "", "Phone", category = AppCategory.SOCIAL),
    AppItem("com.robi", "", "Robi", category = AppCategory.TOOLS),
    AppItem("com.spotify", "", "Spotify", category = AppCategory.MEDIA),
    AppItem("com.telegram", "", "Telegram", category = AppCategory.SOCIAL),
    AppItem("com.viber", "", "Viber", category = AppCategory.SOCIAL),
    AppItem("com.whatsapp", "", "WhatsApp", category = AppCategory.SOCIAL),
    AppItem("com.youtube", "", "YouTube", category = AppCategory.MEDIA),
    AppItem("com.zeta", "", "Zeta", category = AppCategory.TOOLS)
  )

  @Test
  fun `CurvedRadialArcLauncher hides center letter badge at rest and shows it only during alphabet rail search without filtering`() {
    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          CurvedRadialArcLauncher(
            apps = orderedApps,
            onClose = {},
            onLaunchApp = { _, _ -> },
            onOpenSearch = {},
            onOpenVoice = {},
            onOpenAssistiveTouch = {},
            onOpenGameBooster = {},
            onOpenSettings = {}
          )
        }
      }
    }

    composeTestRule.mainClock.advanceTimeBy(150)
    // Marked center badge must NOT be visible on initial load
    assertEquals(0, composeTestRule.onAllNodesWithTag("arc_active_letter_badge", useUnmergedTree = true).fetchSemanticsNodes().size)
    composeTestRule.onNodeWithTag("reference_search_hub").assertIsDisplayed()
    composeTestRule.onNodeWithTag("radial_arc_back_to_home_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("orbital_app_com.alpha").assertIsDisplayed()

    // Tap 'G' on right-side alphabet rail -> shows 'G' badge during search and jumps Gemini to front WITHOUT filtering subsequent apps
    composeTestRule.onNodeWithTag("alphabet_rail_letter_G", useUnmergedTree = true).performClick()
    repeat(3) { composeTestRule.mainClock.advanceTimeBy(120) }

    composeTestRule.onNodeWithTag("arc_active_letter_badge", useUnmergedTree = true)
      .assertIsDisplayed()
      .assertTextEquals("G")
    composeTestRule.onNodeWithTag("orbital_app_com.gemini").assertIsDisplayed()
    composeTestRule.onNodeWithTag("orbital_app_com.imo").assertIsDisplayed()
    composeTestRule.onNodeWithTag("orbital_app_com.max").assertIsDisplayed()

    // After alphabet search indicator expires, the center letter mark hides automatically
    repeat(12) { composeTestRule.mainClock.advanceTimeBy(120) }
    assertEquals(0, composeTestRule.onAllNodesWithTag("arc_active_letter_badge", useUnmergedTree = true).fetchSemanticsNodes().size)

    // Tap '.' to return to top
    composeTestRule.onNodeWithTag("alphabet_rail_letter_dot", useUnmergedTree = true).performClick()
    repeat(5) { composeTestRule.mainClock.advanceTimeBy(120) }
    composeTestRule.onNodeWithTag("orbital_app_com.alpha").assertIsDisplayed()
  }

  @Test
  fun `CurvedRadialArcLauncher stops strictly at last app boundary with zero empty overscroll`() {
    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          CurvedRadialArcLauncher(
            apps = orderedApps,
            onLaunchApp = { _, _ -> },
            onOpenSearch = {},
            onOpenVoice = {},
            onOpenAssistiveTouch = {},
            onOpenGameBooster = {},
            onOpenSettings = {}
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    assertTrue(
      composeTestRule.onAllNodesWithTag("orbital_app_com.zeta").fetchSemanticsNodes().isEmpty()
    )

    // Repeated fast upward swipes should reach Zeta and STOP at the bottom boundary (keeping preceding visible apps on screen, no blank gap)
    repeat(4) {
      composeTestRule.onNodeWithTag("diagonal_orbital_apps_container").performTouchInput {
        swipeUp(startY = centerY + 260f, endY = centerY - 300f, durationMillis = 90)
      }
      composeTestRule.waitForIdle()
    }

    composeTestRule.onNodeWithTag("orbital_app_com.zeta").assertIsDisplayed()
    // Preceding apps filling the arc remain visible (arc didn't scroll past Zeta into empty space)
    composeTestRule.onNodeWithTag("orbital_app_com.messages").assertIsDisplayed()

    // Swiping back down returns strictly to Alpha at top boundary with no overscroll
    repeat(4) {
      composeTestRule.onNodeWithTag("diagonal_orbital_apps_container").performTouchInput {
        swipeDown(startY = centerY - 260f, endY = centerY + 300f, durationMillis = 90)
      }
      composeTestRule.waitForIdle()
    }
    composeTestRule.onNodeWithTag("orbital_app_com.alpha").assertIsDisplayed()
  }

  @Test
  fun `CurvedRadialArcLauncher disables scroll when apps fit on screen and recalculates on app changes`() {
    var dynamicApps by mutableStateOf(orderedApps.take(5))

    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          CurvedRadialArcLauncher(
            apps = dynamicApps,
            onLaunchApp = { _, _ -> },
            onOpenSearch = {},
            onOpenVoice = {},
            onOpenAssistiveTouch = {},
            onOpenGameBooster = {},
            onOpenSettings = {}
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    // With only 5 apps, all 5 fit cleanly — scrolling does NOT move Alpha away
    composeTestRule.onNodeWithTag("diagonal_orbital_apps_container").performTouchInput {
      swipeUp(startY = centerY + 200f, endY = centerY - 260f, durationMillis = 100)
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("orbital_app_com.alpha").assertIsDisplayed()
    composeTestRule.onNodeWithTag("orbital_app_com.email").assertIsDisplayed()

    // Add more apps -> scroll boundary recalculates dynamically so Zeta becomes reachable via scroll
    composeTestRule.runOnUiThread {
      dynamicApps = orderedApps
    }
    composeTestRule.waitForIdle()

    repeat(4) {
      composeTestRule.onNodeWithTag("diagonal_orbital_apps_container").performTouchInput {
        swipeUp(startY = centerY + 260f, endY = centerY - 300f, durationMillis = 90)
      }
      composeTestRule.waitForIdle()
    }
    composeTestRule.onNodeWithTag("orbital_app_com.zeta").assertIsDisplayed()
  }

  @Test
  fun `MainActivity enables full screen shortEdges cutout mode`() {
    val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
    val activity = controller.get()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      assertEquals(
        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES,
        activity.window.attributes.layoutInDisplayCutoutMode
      )
    }
    controller.pause().stop().destroy()
  }
}
