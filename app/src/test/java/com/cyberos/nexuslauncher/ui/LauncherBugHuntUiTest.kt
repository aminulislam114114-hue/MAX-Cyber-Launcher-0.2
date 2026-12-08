package com.cyberos.nexuslauncher.ui

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import com.cyberos.nexuslauncher.ai.AIChatScreen
import com.cyberos.nexuslauncher.ai.AIRepository
import com.cyberos.nexuslauncher.ai.FloatingAIChatHead
import com.cyberos.nexuslauncher.assistivetouch.AssistiveTouchConfig
import com.cyberos.nexuslauncher.assistivetouch.AssistiveTouchFloatingButton
import com.cyberos.nexuslauncher.data.AppInfo
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.dialer.HackerDialerScreen
import com.cyberos.nexuslauncher.drawer.AppCategory
import com.cyberos.nexuslauncher.drawer.AppDrawerScreen
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.edgepanel.EdgePanelRepository
import com.cyberos.nexuslauncher.gamebooster.GameBoosterManager
import com.cyberos.nexuslauncher.gestures.DragTargetId
import com.cyberos.nexuslauncher.grid.GridLayoutScreen
import com.cyberos.nexuslauncher.home.AppActionsDialog
import com.cyberos.nexuslauncher.home.EditAppDialog
import com.cyberos.nexuslauncher.home.HomeLongPressMenu
import com.cyberos.nexuslauncher.hud.CurvedRadialArcLauncher
import com.cyberos.nexuslauncher.hud.CyberWeather
import com.cyberos.nexuslauncher.hud.CyberWeatherBatteryBar
import com.cyberos.nexuslauncher.hud.OrbitAction
import com.cyberos.nexuslauncher.hud.OrbitCenterTimeDetailCore
import com.cyberos.nexuslauncher.hud.OrbitRing
import com.cyberos.nexuslauncher.hud.OrbitRingMode
import com.cyberos.nexuslauncher.hud.PullDownSearchOverlay
import com.cyberos.nexuslauncher.hud.RamBoosterRepository
import com.cyberos.nexuslauncher.lock.AppLockGate
import com.cyberos.nexuslauncher.rambooster.RamBoosterScreen
import com.cyberos.nexuslauncher.ui.theme.LocalThemeAssets
import com.cyberos.nexuslauncher.ui.theme.PremiumThemeCatalog
import com.cyberos.nexuslauncher.ui.theme.PremiumThemesScreen
import com.cyberos.nexuslauncher.ui.theme.ThemeCatalog
import com.cyberos.nexuslauncher.settings.LauncherSettingsRepository
import com.cyberos.nexuslauncher.settings.LauncherSettingsScreen
import com.cyberos.nexuslauncher.settings.SettingsViewModel
import com.cyberos.nexuslauncher.ui.theme.LocalLauncherTheme
import com.cyberos.nexuslauncher.ui.theme.PresetThemes
import com.cyberos.nexuslauncher.vault.HiddenNotesScreen
import com.cyberos.nexuslauncher.vault.HiddenVaultScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class LauncherBugHuntUiTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  private val sampleApps = listOf(
    AppItem("com.whatsapp.w4b", "", "WhatsApp Business", category = AppCategory.SOCIAL, installTime = 4000L, isSystemApp = false),
    AppItem("com.google.android.apps.bard", "", "Gemini", category = AppCategory.TOOLS, installTime = 3000L, isSystemApp = false),
    AppItem("com.android.calculator2", "", "Calculator", category = AppCategory.TOOLS, installTime = 1000L, isSystemApp = true),
    AppItem("com.tencent.ig", "", "PUBG Mobile", category = AppCategory.GAMES, installTime = 5000L, isSystemApp = false)
  )

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
  }

  @Test
  fun `PullDownSearchOverlay displays both shelves filters live query and triggers clear callback`() {
    var clearClicked = false
    var dismissed = false

    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          PullDownSearchOverlay(
            visible = true,
            apps = sampleApps,
            recentlySearchedPackages = listOf("com.android.calculator2"),
            onDismiss = { dismissed = true },
            onLaunchApp = {},
            onRecordSearchedApp = {},
            onClearRecentlySearched = { clearClicked = true },
            onVoiceClick = {},
            onWebSearch = {}
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("SEARCH APPLICATIONS").assertIsDisplayed()
    composeTestRule.onNodeWithText("RECENTLY SEARCHED").assertIsDisplayed()
    composeTestRule.onNodeWithText("NEWLY INSTALLED APPS").assertIsDisplayed()

    composeTestRule.onNodeWithText("CLEAR").performClick()
    composeTestRule.waitForIdle()
    assertTrue(clearClicked)

    composeTestRule.onNodeWithTag("pulldown_search_input").performTextInput("PUBG")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pulldown_search_results_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("SEARCH RESULTS (1)").assertIsDisplayed()

    composeTestRule.onNodeWithTag("pulldown_clear_search_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("RECENTLY SEARCHED").assertIsDisplayed()
    assertEquals(false, dismissed)
  }

  @Test
  fun `LauncherSettingsScreen tabs navigate subpages and Game Booster receives installedApps`() {
    val settingsRepo = LauncherSettingsRepository(context)
    val gameManager = GameBoosterManager(context)
    val aiRepo = AIRepository(context)
    val edgeRepo = EdgePanelRepository(context)
    var closed = false

    try {
      composeTestRule.setContent {
        CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
          MaterialTheme {
            LauncherSettingsScreen(
              settingsRepo = settingsRepo,
              gameBoosterManager = gameManager,
              aiRepository = aiRepo,
              edgePanelRepo = edgeRepo,
              installedApps = sampleApps,
              onClose = { closed = true }
            )
          }
        }
      }

      composeTestRule.waitForIdle()
      assertEquals("MAX", context.getString(com.example.R.string.app_name))
      composeTestRule.onNodeWithTag("settings_max_logo").assertIsDisplayed()
      composeTestRule.onNodeWithText("MAX").assertIsDisplayed()
      composeTestRule.onNodeWithText("SYSTEM CONFIGURATION").assertIsDisplayed()

      // Filter to ANIMATION tab and verify Hacker Animation is visible
      composeTestRule.onNodeWithTag("settings_tab_ANIMATION").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("settings_row_hacker_animation").assertIsDisplayed()

      // Filter to SYSTEM tab, open Game Booster, verify Detect adds games from passed installedApps & Remove button is present
      composeTestRule.onNodeWithTag("settings_tab_SYSTEM").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("settings_row_game_booster").performClick()
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithText("DETECT").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("game_remove_com.tencent.ig").performScrollTo().assertIsDisplayed()
      composeTestRule.onNodeWithTag("game_remove_com.tencent.ig").performClick()
      composeTestRule.waitForIdle()
      assertEquals(0, composeTestRule.onAllNodesWithTag("game_remove_com.tencent.ig").fetchSemanticsNodes().size)

      // Back from subpage returns to main Settings screen
      composeTestRule.onNodeWithTag("settings_subpage_back_button").performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithText("SYSTEM CONFIGURATION").assertIsDisplayed()

      // Close settings
      composeTestRule.onNodeWithTag("settings_header_close_button").performClick()
      composeTestRule.waitForIdle()
      assertTrue(closed)
    } finally {
      gameManager.destroy()
    }
  }

  @Test
  fun `GridLayoutScreen toggles radial controls labels and sort order`() {
    val edgeRepo = EdgePanelRepository(context)
    val vm = SettingsViewModel(edgeRepo)
    var labelToggled by mutableStateOf(false)

    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          GridLayoutScreen(
            apps = sampleApps,
            iconSizeDp = 52,
            textSizeSp = 11f,
            showAppLabels = true,
            settingsViewModel = vm,
            onIconSizeChange = {},
            onTextSizeChange = {},
            onToggleShowAppLabels = { labelToggled = !labelToggled },
            onSelectArcLayout = {},
            onSelectGridLayout = {},
            onLaunchApp = {},
            onOpenSearch = {},
            onOpenSettings = {}
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("grid_layout_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("grid_search_bar_settings_icon").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("grid_top_radial_controls_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("control_sort_AZ").performClick()
    composeTestRule.onNodeWithTag("control_label_toggle_A").performClick()
    composeTestRule.waitForIdle()
    assertTrue(labelToggled)
  }

  @Test
  fun `RamBoosterScreen renders and fires back callback`() {
    val ramRepo = RamBoosterRepository(context)
    var ramClosed = false

    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          RamBoosterScreen(
            ramRepo = ramRepo,
            onClose = { ramClosed = true }
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("CYBER RAM BOOSTER").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ram_booster_back_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(ramClosed)
  }

  @Test
  fun `AIChatScreen renders and fires back callback`() {
    val aiRepo = AIRepository(context)
    var aiClosed = false

    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          AIChatScreen(
            aiRepository = aiRepo,
            deviceContext = null,
            voiceController = null,
            onExecuteCommand = {},
            onClose = { aiClosed = true }
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("CYBER MULTILINGUAL AI").assertIsDisplayed()
    composeTestRule.onNodeWithTag("ai_chat_back_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue(aiClosed)
  }

  @Test
  fun `PremiumThemesScreen displays Solo Leveling Code 1 and applies Home Screen background`() {
    val settingsRepo = LauncherSettingsRepository(context)
    settingsRepo.updateHomeWallpaperCode("0")

    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          LauncherSettingsScreen(
            settingsRepo = settingsRepo,
            installedApps = sampleApps,
            onClose = {}
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_row_premium_themes").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("premium_themes_screen").assertIsDisplayed()
    composeTestRule.onNodeWithText("Solo Leveling").assertIsDisplayed()
    composeTestRule.onNodeWithText("CODE 1").assertIsDisplayed()

    composeTestRule.onNodeWithTag("theme_card_1").performClick()
    composeTestRule.waitForIdle()
    assertEquals("1", settingsRepo.settings.value.homeWallpaperCode)
    composeTestRule.onNodeWithTag("theme_applied_banner").assertIsDisplayed()
  }

  @Test
  fun `OrbitRing displays Solo Leveling center and icon backgrounds in SYSTEM mode and hides them in APPS mode`() {
    var ringMode by mutableStateOf(OrbitRingMode.APPS)
    val theme = PremiumThemeCatalog.SOLO_LEVELING
    val actions = listOf(
      OrbitAction("game_booster", "Game Booster", Icons.Default.SportsEsports) {},
      OrbitAction("time", "Time & Date", Icons.Default.AccessTime) {}
    )

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          OrbitRing(
            mode = ringMode,
            actions = actions,
            apps = sampleApps,
            orbitIconDrawableRes = if (ringMode == OrbitRingMode.SYSTEM) theme.orbitIconDrawableRes else null
          ) {
            OrbitCenterTimeDetailCore(
              weather = CyberWeather(),
              ringMode = ringMode,
              isTransparentCenter = true,
              orbitCenterDrawableRes = if (ringMode == OrbitRingMode.SYSTEM) theme.orbitCenterDrawableRes else null
            )
          }
        }
      }
    }

    composeTestRule.mainClock.advanceTimeBy(100)
    assertEquals(0, composeTestRule.onAllNodesWithTag("orbit_center_theme_image", useUnmergedTree = true).fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithTag("orbit_ring_icon_theme_bg_game_booster", useUnmergedTree = true).fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithTag("orbit_ring_icon_theme_bg_time", useUnmergedTree = true).fetchSemanticsNodes().size)

    composeTestRule.runOnUiThread {
      ringMode = OrbitRingMode.SYSTEM
    }
    repeat(10) {
      composeTestRule.mainClock.advanceTimeBy(100)
    }

    composeTestRule.onNodeWithTag("orbit_center_theme_image").assertIsDisplayed()
    composeTestRule.onNodeWithTag("orbit_ring_icon_theme_bg_game_booster", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("orbit_ring_icon_theme_bg_time", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `SoloLeveling ThemeCatalog applies all 8 launcher assets and Default leaves all spots untouched`() {
    val aiRepo = AIRepository(context)
    aiRepo.setFloatingChatHeadEnabled(true)

    var activeAssets by mutableStateOf(ThemeCatalog.Default)
    var spotView by mutableStateOf("hud_widgets")

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      CompositionLocalProvider(
        LocalLauncherTheme provides PresetThemes.CYBER,
        LocalThemeAssets provides activeAssets
      ) {
        MaterialTheme {
          Box(modifier = androidx.compose.ui.Modifier.fillMaxSize()) {
            when (spotView) {
              "hud_widgets" -> {
                CyberWeatherBatteryBar(
                  weather = CyberWeather(temperatureC = 28, condition = "CLEAR"),
                  batteryLevel = 84,
                  isCharging = true,
                  onWeatherClick = {},
                  onBatteryClick = {}
                )
                AssistiveTouchFloatingButton(
                  config = AssistiveTouchConfig(isEnabled = true),
                  onGesture = {},
                  onPositionChanged = { _, _ -> }
                )
                FloatingAIChatHead(
                  aiRepository = aiRepo,
                  deviceContext = null,
                  voiceController = null,
                  onOpenFullScreenChat = {},
                  onExecuteCommand = {}
                )
              }
              "search" -> {
                PullDownSearchOverlay(
                  visible = true,
                  apps = sampleApps,
                  recentlySearchedPackages = listOf("com.android.calculator2"),
                  onDismiss = {},
                  onLaunchApp = {},
                  onRecordSearchedApp = {},
                  onClearRecentlySearched = {},
                  onVoiceClick = {},
                  onWebSearch = {}
                )
              }
              "drawer" -> {
                AppDrawerScreen(
                  apps = sampleApps,
                  onCloseDrawer = {},
                  onLaunchApp = {},
                  onToggleFavorite = {},
                  onRenameApp = { _, _ -> },
                  onSetCategory = { _, _ -> }
                )
              }
              "radial_arc" -> {
                CurvedRadialArcLauncher(
                  apps = sampleApps,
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
        }
      }
    }

    // 1. Default theme leaves all spots untouched & uses default radial arc wallpaper
    repeat(4) { composeTestRule.mainClock.advanceTimeBy(100) }
    assertEquals(0, composeTestRule.onAllNodesWithTag("weather_widget_themed_bg", useUnmergedTree = true).fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithTag("charging_widget_themed_bg", useUnmergedTree = true).fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithTag("assistive_touch_themed_icon", useUnmergedTree = true).fetchSemanticsNodes().size)
    assertEquals(0, composeTestRule.onAllNodesWithTag("ai_flow_themed_icon", useUnmergedTree = true).fetchSemanticsNodes().size)

    composeTestRule.runOnUiThread { spotView = "radial_arc" }
    repeat(4) { composeTestRule.mainClock.advanceTimeBy(100) }
    composeTestRule.onNodeWithTag("radial_arc_default_bg", useUnmergedTree = true).assertIsDisplayed()
    assertEquals(0, composeTestRule.onAllNodesWithTag("radial_arc_themed_bg", useUnmergedTree = true).fetchSemanticsNodes().size)

    // 2. Switch to Solo Leveling ("1")
    composeTestRule.runOnUiThread {
      activeAssets = ThemeCatalog.SoloLeveling
      spotView = "hud_widgets"
    }
    repeat(6) { composeTestRule.mainClock.advanceTimeBy(100) }
    composeTestRule.onNodeWithTag("weather_widget_themed_bg", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("charging_widget_themed_bg", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("assistive_touch_themed_icon", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("ai_flow_themed_icon", useUnmergedTree = true).assertIsDisplayed()

    // 3. Search screen assets (logo replaces placeholder + recent/newapps card backgrounds)
    composeTestRule.runOnUiThread { spotView = "search" }
    repeat(6) { composeTestRule.mainClock.advanceTimeBy(100) }
    composeTestRule.onNodeWithTag("pulldown_search_themed_logo", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("pulldown_recent_themed_bg", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("pulldown_newapps_themed_bg", useUnmergedTree = true).assertIsDisplayed()
    assertEquals(0, composeTestRule.onAllNodesWithText("SEARCH APPLICATIONS").fetchSemanticsNodes().size)

    // 4. App Drawer wallpaper background
    composeTestRule.runOnUiThread { spotView = "drawer" }
    repeat(6) { composeTestRule.mainClock.advanceTimeBy(100) }
    composeTestRule.onNodeWithTag("drawer_themed_bg", useUnmergedTree = true).assertIsDisplayed()

    // 5. Right-to-left swipe Radial Arc Panel wallpaper background
    composeTestRule.runOnUiThread { spotView = "radial_arc" }
    repeat(6) { composeTestRule.mainClock.advanceTimeBy(100) }
    composeTestRule.onNodeWithTag("radial_arc_themed_bg", useUnmergedTree = true).assertIsDisplayed()
    assertEquals(0, composeTestRule.onAllNodesWithTag("radial_arc_default_bg", useUnmergedTree = true).fetchSemanticsNodes().size)
  }

  @Test
  fun `PremiumThemesScreen code redeem dialog applies Solo Leveling for Code 1`() {
    val settingsRepo = LauncherSettingsRepository(context)
    settingsRepo.updateHomeWallpaperCode("0")

    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          PremiumThemesScreen(
            settingsRepo = settingsRepo,
            onClose = {}
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("premium_themes_redeem_code_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("theme_code_input").performTextInput("1")
    composeTestRule.onNodeWithTag("theme_code_apply_button").performClick()
    composeTestRule.waitForIdle()

    assertEquals("1", settingsRepo.settings.value.homeWallpaperCode)
    composeTestRule.onNodeWithTag("theme_applied_banner").assertIsDisplayed()
  }

  @Test
  fun `AppLockGate verifies 4-digit PIN and rejects wrong PIN`() {
    val store = MaxStore.get(context)
    store.setFingerprintLock(false)
    store.setPin("1379")
    var unlocked = false

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      MaterialTheme {
        AppLockGate(
          title = "PUBG Mobile",
          store = store,
          onSuccess = { unlocked = true },
          onCancel = {}
        )
      }
    }

    composeTestRule.mainClock.advanceTimeBy(100)
    composeTestRule.onNodeWithTag("app_lock_gate").assertIsDisplayed()

    // Enter wrong PIN 0000
    repeat(4) { composeTestRule.onNodeWithTag("pin_pad_key_0").performClick() }
    repeat(4) { composeTestRule.mainClock.advanceTimeBy(100) }
    assertEquals(false, unlocked)
    composeTestRule.onNodeWithTag("app_lock_error").performScrollTo().assertIsDisplayed()

    // Enter correct PIN 1379
    listOf("1", "3", "7", "9").forEach { d ->
      composeTestRule.onNodeWithTag("pin_pad_key_$d").performClick()
    }
    repeat(4) { composeTestRule.mainClock.advanceTimeBy(100) }
    assertTrue(unlocked)
  }

  @Test
  fun `HomeLongPressMenu AppActionsDialog and EditAppDialog update MaxStore cleanly`() {
    val store = MaxStore.get(context)
    store.setName("com.tencent.ig", null)
    var menuAddClicked = false
    var capturedAction by mutableStateOf<DragTargetId?>(null)
    var showEdit by mutableStateOf(false)

    composeTestRule.setContent {
      MaterialTheme {
        Box(modifier = androidx.compose.ui.Modifier.fillMaxSize()) {
          HomeLongPressMenu(
            anchor = Offset(200f, 300f),
            onDismiss = {},
            onSettings = {},
            onAddApps = { menuAddClicked = true },
            onCreateFolder = {}
          )
          AppActionsDialog(
            pkg = "com.tencent.ig",
            label = "PUBG Mobile",
            locked = false,
            onAction = {
              capturedAction = it
              if (it == DragTargetId.EDIT_ICON) showEdit = true
            },
            onDismiss = {}
          )
          if (showEdit) {
            EditAppDialog(
              pkg = "com.tencent.ig",
              defaultLabel = "PUBG Mobile",
              store = store,
              onDismiss = { showEdit = false }
            )
          }
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_long_press_menu").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_menu_add_apps").performClick()
    composeTestRule.waitForIdle()
    assertTrue(menuAddClicked)

    composeTestRule.onNodeWithTag("app_actions_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("action_edit_icon").performClick()
    composeTestRule.waitForIdle()
    assertEquals(DragTargetId.EDIT_ICON, capturedAction)

    composeTestRule.onNodeWithTag("edit_app_name_input").performTextClearance()
    composeTestRule.onNodeWithTag("edit_app_name_input").performTextInput("Battleground")
    composeTestRule.onNodeWithTag("edit_app_save_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals("Battleground", store.label("com.tencent.ig", "PUBG Mobile"))
  }

  @Test
  fun `HiddenVaultScreen hides and unhides apps and HiddenNotesScreen creates notes`() {
    val store = MaxStore.get(context)
    store.hidden.toList().forEach { store.unhide(it) }
    store.notes.toList().forEach { store.deleteNote(it.id) }
    val appInfos = sampleApps.map { AppInfo(it.packageName, it.label, it.installTime) }
    var showNotes by mutableStateOf(false)

    composeTestRule.setContent {
      MaterialTheme {
        if (!showNotes) {
          HiddenVaultScreen(store = store, apps = appInfos, onClose = {})
        } else {
          HiddenNotesScreen(store = store, onClose = {})
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("vault_add_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("picker_app_com.tencent.ig").performClick()
    composeTestRule.onNodeWithTag("vault_confirm_hide_button").performClick()
    composeTestRule.waitForIdle()
    assertTrue("com.tencent.ig" in store.hidden)

    composeTestRule.onNodeWithTag("vault_unhide_com.tencent.ig").performClick()
    composeTestRule.waitForIdle()
    assertEquals(0, store.hidden.size)

    composeTestRule.runOnUiThread { showNotes = true }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("notes_new_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("notes_editor_field").performTextInput("Cipher key 42")
    composeTestRule.onNodeWithTag("notes_save_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(1, store.notes.size)
    assertEquals("Cipher key 42", store.notes.first().text)
  }

  @Test
  fun `HackerDialerScreen dials digits and saves local caller ID`() {
    val store = MaxStore.get(context)
    store.nameBook.clear()

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      MaterialTheme {
        HackerDialerScreen(store = store, onClose = {})
      }
    }

    composeTestRule.mainClock.advanceTimeBy(100)
    listOf("0", "1", "7", "1", "2", "3").forEach { d ->
      composeTestRule.onNodeWithTag("dialer_key_$d").performScrollTo().performClick()
    }
    repeat(6) { composeTestRule.mainClock.advanceTimeBy(100) }
    composeTestRule.onNodeWithTag("dialer_save_name_button").assertIsDisplayed().performClick()
    repeat(4) { composeTestRule.mainClock.advanceTimeBy(100) }

    composeTestRule.onNodeWithTag("dialer_name_input").performTextInput("Commander")
    composeTestRule.onNodeWithTag("dialer_confirm_save_button").performClick()
    repeat(6) { composeTestRule.mainClock.advanceTimeBy(100) }

    assertEquals("Commander", store.lookupName("017123"))
    composeTestRule.onNodeWithText("ID: COMMANDER").assertIsDisplayed()
  }

  @Test
  fun `LauncherSettingsScreen displays Language App Lock Hidden Vault and Font Picker`() {
    val settingsRepo = LauncherSettingsRepository(context)
    val store = MaxStore.get(context)

    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          LauncherSettingsScreen(
            settingsRepo = settingsRepo,
            installedApps = sampleApps,
            maxStore = store,
            onClose = {}
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_tab_VISUALS").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_row_language").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("lang_item_bn").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("settings_subpage_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_row_font_options").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("font_picker_orbitron").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals("orbitron", store.fontId)

    composeTestRule.onNodeWithTag("settings_subpage_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_tab_SYSTEM").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("settings_row_app_lock"))
    composeTestRule.onNodeWithTag("settings_row_app_lock").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("app_lock_set_pin_btn").performClick()
    composeTestRule.waitForIdle()
    listOf("1", "2", "3", "4").forEach { d ->
      composeTestRule.onNodeWithTag("pin_pad_key_$d").performClick()
    }
    composeTestRule.waitForIdle()
    assertTrue(store.hasPin)
    assertTrue(store.checkPin("1234"))
  }
}
