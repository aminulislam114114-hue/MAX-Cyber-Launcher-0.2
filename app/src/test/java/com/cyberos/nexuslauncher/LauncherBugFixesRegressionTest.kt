package com.cyberos.nexuslauncher

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.test.core.app.ApplicationProvider
import com.cyberos.nexuslauncher.ai.AIChatMessage
import com.cyberos.nexuslauncher.ai.AIChatRole
import com.cyberos.nexuslauncher.ai.GeminiAIProvider
import com.cyberos.nexuslauncher.assistivetouch.AssistiveTouchManager
import com.cyberos.nexuslauncher.data.AppInfo
import com.cyberos.nexuslauncher.data.RingSlot
import com.cyberos.nexuslauncher.dialer.TelecomCallRepository
import com.cyberos.nexuslauncher.drawer.AppCategory
import com.cyberos.nexuslauncher.drawer.AppDrawerScreen
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.drawer.InstalledAppsRepository
import com.cyberos.nexuslauncher.gamebooster.GameBoosterManager
import com.cyberos.nexuslauncher.grid.GridLayoutScreen
import com.cyberos.nexuslauncher.home.MaxHomeController
import com.cyberos.nexuslauncher.home.MaxOverlays
import com.cyberos.nexuslauncher.hud.HudIntents
import com.cyberos.nexuslauncher.hud.RamBoosterRepository
import com.cyberos.nexuslauncher.hud.WeatherRepository
import com.cyberos.nexuslauncher.ui.theme.LocalLauncherTheme
import com.cyberos.nexuslauncher.ui.theme.PresetThemes
import com.cyberos.nexuslauncher.voice.VoiceCommand
import com.cyberos.nexuslauncher.voice.VoiceCommandExecutor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LauncherBugFixesRegressionTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var appContext: Application

  @Before
  fun setUp() {
    appContext = ApplicationProvider.getApplicationContext()
    shadowOf(appContext).clearStartedServices()
    while (shadowOf(appContext).nextStartedActivity != null) {
      // Drain activity queue
    }
  }

  @Test
  fun `GeminiAIProvider buildContentsArray strips greeting deduplicates prompt and alternates roles`() {
    val provider = GeminiAIProvider()
    val history = listOf(
      AIChatMessage(id = "welcome", role = AIChatRole.ASSISTANT, text = "Hello! Ask me anything."),
      AIChatMessage(id = "u1", role = AIChatRole.USER, text = "Check RAM"),
      AIChatMessage(id = "a1", role = AIChatRole.ASSISTANT, text = "RAM is 60% used."),
      AIChatMessage(id = "u2", role = AIChatRole.USER, text = "  Explain FPS  ")
    )

    val contents = provider.buildContentsArray("Explain FPS", history)

    assertEquals(3, contents.length())
    assertEquals("user", contents.getJSONObject(0).getString("role"))
    assertEquals("Check RAM", contents.getJSONObject(0).getJSONArray("parts").getJSONObject(0).getString("text"))

    assertEquals("model", contents.getJSONObject(1).getString("role"))
    assertEquals("RAM is 60% used.", contents.getJSONObject(1).getJSONArray("parts").getJSONObject(0).getString("text"))

    assertEquals("user", contents.getJSONObject(2).getString("role"))
    assertEquals("Explain FPS", contents.getJSONObject(2).getJSONArray("parts").getJSONObject(0).getString("text"))
  }

  @Test
  fun `GeminiAIProvider buildContentsArray merges consecutive same role turns`() {
    val provider = GeminiAIProvider()
    val history = listOf(
      AIChatMessage(id = "u1", role = AIChatRole.USER, text = "First question"),
      AIChatMessage(id = "u2", role = AIChatRole.USER, text = "Second detail")
    )

    val contents = provider.buildContentsArray("Final question", history)

    assertEquals(1, contents.length())
    assertEquals("user", contents.getJSONObject(0).getString("role"))
    val parts = contents.getJSONObject(0).getJSONArray("parts")
    assertEquals(3, parts.length())
    assertEquals("Final question", parts.getJSONObject(2).getString("text"))
  }

  @Test
  fun `HudIntents launches include FLAG_ACTIVITY_NEW_TASK from application context`() {
    val shadowApp = shadowOf(appContext)

    HudIntents.launchDialer(appContext)
    val dialIntent = shadowApp.nextStartedActivity
    assertNotNull(dialIntent)
    assertTrue((dialIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

    HudIntents.launchMessages(appContext)
    val msgIntent = shadowApp.nextStartedActivity
    assertNotNull(msgIntent)
    assertTrue((msgIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

    HudIntents.launchCamera(appContext)
    val camIntent = shadowApp.nextStartedActivity
    assertNotNull(camIntent)
    assertTrue((camIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

    HudIntents.launchBrowser(appContext, "https://example.com")
    val browserIntent = shadowApp.nextStartedActivity
    assertNotNull(browserIntent)
    assertTrue((browserIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

    HudIntents.launchSettings(appContext)
    val settingsIntent = shadowApp.nextStartedActivity
    assertNotNull(settingsIntent)
    assertTrue((settingsIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

    HudIntents.launchAlarm(appContext)
    val alarmIntent = shadowApp.nextStartedActivity
    assertNotNull(alarmIntent)
    assertTrue((alarmIntent.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
  }

  @Test
  fun `VoiceCommandExecutor URL-encodes SearchWeb and missing OpenApp queries`() = runTest {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    try {
      val executor = VoiceCommandExecutor(
        context = appContext,
        apps = emptyList(),
        ramRepo = RamBoosterRepository(appContext),
        weatherRepo = WeatherRepository(appContext),
        callRepo = TelecomCallRepository(appContext),
        scope = scope
      )
      val shadowApp = shadowOf(appContext)

      executor.executeAsync(VoiceCommand.SearchWeb("weather & news in Dhaka"))
      val searchIntent = shadowApp.nextStartedActivity
      assertNotNull(searchIntent)
      assertEquals(
        "https://www.google.com/search?q=weather%20%26%20news%20in%20Dhaka",
        searchIntent.dataString
      )

      executor.execute(VoiceCommand.OpenApp("My Missing App+"))
      val appFallbackIntent = shadowApp.nextStartedActivity
      assertNotNull(appFallbackIntent)
      assertEquals(
        "https://www.google.com/search?q=My%20Missing%20App%2B",
        appFallbackIntent.dataString
      )
    } finally {
      scope.cancel()
    }
  }

  @Test
  fun `InstalledAppsRepository remains sorted and thread-safe under concurrent mutations`() = runTest {
    appContext.getSharedPreferences("cyberos_installed_apps_prefs", Context.MODE_PRIVATE)
      .edit().clear().commit()

    val repo = InstalledAppsRepository(appContext)
    repo.loadApps()
    val packages = repo.appsList.value.map { it.packageName }.take(4)
    assertTrue(packages.size >= 4)

    val jobs = packages.mapIndexed { idx, pkg ->
      async(Dispatchers.Default) {
        repo.renameApp(pkg, "Zed_$idx")
        repo.toggleFavorite(pkg)
        repo.setCategory(pkg, AppCategory.GAMES)
      }
    }
    jobs.awaitAll()

    val names = repo.appsList.value.map { it.displayName.lowercase() }
    assertEquals(names.sorted(), names)
    packages.forEach { pkg ->
      val item = repo.appsList.value.first { it.packageName == pkg }
      assertTrue(item.isFavorite)
      assertEquals(AppCategory.GAMES, item.category)
    }
  }

  @Test
  fun `GridLayoutScreen hardware back invokes onBackToOrbit without hijacking arc layout switch`() {
    val dispatcherOwner = object : OnBackPressedDispatcherOwner {
      val registry = LifecycleRegistry(this).apply { currentState = Lifecycle.State.RESUMED }
      override val lifecycle: Lifecycle get() = registry
      override val onBackPressedDispatcher = OnBackPressedDispatcher {}
    }
    var backToOrbitCalls = 0
    var arcLayoutCalls = 0

    try {
      composeTestRule.setContent {
        CompositionLocalProvider(
          LocalLauncherTheme provides PresetThemes.CYBER,
          LocalOnBackPressedDispatcherOwner provides dispatcherOwner
        ) {
          MaterialTheme {
            GridLayoutScreen(
              apps = listOf(AppItem("com.test.app", "", "Alpha")),
              iconSizeDp = 48,
              textSizeSp = 12f,
              showAppLabels = true,
              onIconSizeChange = {},
              onTextSizeChange = {},
              onToggleShowAppLabels = {},
              onSelectArcLayout = { arcLayoutCalls++ },
              onSelectGridLayout = {},
              onLaunchApp = {},
              onOpenSearch = {},
              onOpenSettings = {},
              onBackToOrbit = { backToOrbitCalls++ }
            )
          }
        }
      }

      composeTestRule.waitForIdle()
      composeTestRule.runOnUiThread {
        dispatcherOwner.onBackPressedDispatcher.onBackPressed()
      }
      composeTestRule.waitForIdle()

      assertEquals(1, backToOrbitCalls)
      assertEquals(0, arcLayoutCalls)
    } finally {
      composeTestRule.runOnUiThread {
        dispatcherOwner.registry.currentState = Lifecycle.State.DESTROYED
      }
    }
  }

  @Test
  fun `AppDrawerScreen grid mode derives alphabet index letters from selected category only`() {
    val apps = listOf(
      AppItem("com.alpha", "", "Alpha Tool", category = AppCategory.TOOLS),
      AppItem("com.zebra", "", "Zebra Game", category = AppCategory.GAMES)
    )

    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          AppDrawerScreen(
            apps = apps,
            onCloseDrawer = {},
            onLaunchApp = {},
            onToggleFavorite = {},
            onRenameApp = { _, _ -> },
            onSetCategory = { _, _ -> }
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    // Switch from Cyber Glitch default to Grid mode via CLASSIC button so AlphabetIndexBar is active
    composeTestRule.onNodeWithText("CLASSIC").performClick()
    composeTestRule.waitForIdle()

    // Select GAMES category ("Zebra Game" -> only 'Z', not 'A')
    composeTestRule.onNodeWithText("GAMES").performClick()
    composeTestRule.waitForIdle()

    assertTrue(composeTestRule.onAllNodesWithText("Z").fetchSemanticsNodes().isNotEmpty())
    composeTestRule.onAllNodesWithText("A").assertCountEquals(0)
  }

  @Test
  fun `MaxOverlays clears stale openFolderId when folder is removed from ring`() {
    appContext.getSharedPreferences("max_store", Context.MODE_PRIVATE).edit().clear().commit()
    val controller = MaxHomeController(appContext)
    controller.store.createFolder("Utilities", listOf("com.android.settings"))
    val folder = controller.store.ring.first { it is RingSlot.Folder } as RingSlot.Folder
    val folderId = folder.id
    controller.openFolderId = folderId

    composeTestRule.setContent {
      MaterialTheme {
        MaxOverlays(
          c = controller,
          apps = listOf(AppInfo("com.android.settings", "Settings", 0L)),
          onOpenSettings = {}
        )
      }
    }

    composeTestRule.waitForIdle()
    assertEquals(folderId, controller.openFolderId)

    composeTestRule.runOnUiThread {
      controller.store.removeSlot(folder)
    }
    composeTestRule.waitForIdle()

    assertNull(controller.openFolderId)
  }

  @Test
  fun `AssistiveTouchManager and GameBoosterManager destroy cleanly without exceptions`() {
    val assistive = AssistiveTouchManager(appContext)
    val booster = GameBoosterManager(appContext)

    assistive.destroy()
    assistive.destroy()

    booster.destroy()
    booster.destroy()
    assertFalse(booster.isStopwatchRunning.value)
  }
}
