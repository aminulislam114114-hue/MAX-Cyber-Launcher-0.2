package com.cyberos.nexuslauncher.gamebooster

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.cyberos.nexuslauncher.drawer.AppCategory
import com.cyberos.nexuslauncher.drawer.AppItem
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class GameBoosterManagerTest {

  private lateinit var context: Context
  private val createdManagers = mutableListOf<GameBoosterManager>()

  private fun createManager(): GameBoosterManager =
    GameBoosterManager(context).also { createdManagers.add(it) }

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("nexus_game_booster_prefs", Context.MODE_PRIVATE)
      .edit().clear().commit()
  }

  @After
  fun tearDown() {
    createdManagers.forEach { it.destroy() }
    createdManagers.clear()
  }

  @Test
  @Config(sdk = [24])
  fun `scanAndDetectGames does not crash on Android 7_0 API 24`() {
    val manager = createManager()
    val sampleApps = listOf(
      AppItem("com.tencent.ig", "", "PUBG Mobile", category = AppCategory.GAMES),
      AppItem("com.dts.freefireth", "", "Free Fire", category = AppCategory.GAMES),
      AppItem("com.android.calculator2", "", "Calculator", category = AppCategory.TOOLS)
    )

    manager.scanAndDetectGames(sampleApps)

    val games = manager.gamesList.value
    assertEquals(2, games.size)
    assertTrue(games.any { it.packageName == "com.tencent.ig" })
    assertTrue(games.any { it.packageName == "com.dts.freefireth" })
  }

  @Test
  @Config(sdk = [36])
  fun `added games favorites and full profiles persist across manager restarts`() {
    val manager1 = createManager()
    val codApp = AppItem("com.activision.callofduty.shooter", "", "Call of Duty")
    val minecraftApp = AppItem("com.mojang.minecraftpe", "", "Minecraft")

    manager1.addGameManually(codApp)
    manager1.addGameManually(minecraftApp)
    manager1.toggleFavorite(codApp.packageName)

    val customProfile = GameProfile(
      performanceMode = GamePerformanceMode.BATTERY_SAVER,
      dndEnabled = false,
      blockNotifications = false,
      protectCalls = false,
      lockBrightness = false,
      targetBrightness = 0.55f,
      lockRotation = false,
      autoBoostOnLaunch = false,
      lowLatencyNetwork = false
    )
    manager1.updateGameProfile(codApp.packageName, customProfile)

    // Remove second game and verify persistence of remaining game + profile
    manager1.removeGame(minecraftApp.packageName)

    val manager2 = createManager()
    val restoredGames = manager2.gamesList.value
    assertEquals(1, restoredGames.size)

    val restoredCod = restoredGames.first()
    assertEquals(codApp.packageName, restoredCod.packageName)
    assertTrue(restoredCod.isFavorite)
    assertEquals(GamePerformanceMode.BATTERY_SAVER, restoredCod.profile.performanceMode)
    assertFalse(restoredCod.profile.dndEnabled)
    assertFalse(restoredCod.profile.blockNotifications)
    assertFalse(restoredCod.profile.protectCalls)
    assertFalse(restoredCod.profile.lockBrightness)
    assertEquals(0.55f, restoredCod.profile.targetBrightness, 0.01f)
    assertFalse(restoredCod.profile.lockRotation)
    assertFalse(restoredCod.profile.autoBoostOnLaunch)
    assertFalse(restoredCod.profile.lowLatencyNetwork)
  }

  @Test
  @Config(sdk = [36])
  fun `onGameLaunch applies profile and onGameClosed records persistent session stats`() {
    val manager1 = createManager()
    val game = GameItem(
      packageName = "com.supercell.brawlstars",
      appName = "Brawl Stars",
      profile = GameProfile(
        performanceMode = GamePerformanceMode.PERFORMANCE,
        dndEnabled = true,
        lockRotation = true,
        lowLatencyNetwork = true,
        autoBoostOnLaunch = true
      )
    )
    manager1.addGameManually(AppItem(game.packageName, "", game.appName))

    val freedMb = manager1.onGameLaunch(game)
    assertTrue(freedMb >= 240L)
    assertTrue(manager1.telemetry.value.isGamingDndActive)
    assertTrue(manager1.telemetry.value.isRotationLocked)
    assertTrue(manager1.telemetry.value.gamingNetworkMode)

    val stats = manager1.onGameClosed()
    assertNotNull(stats)
    assertEquals(game.packageName, stats?.gamePackage)
    assertNull(manager1.onGameClosed())

    val manager2 = createManager()
    assertEquals(1, manager2.sessionHistory.value.size)
    assertEquals(game.packageName, manager2.sessionHistory.value.first().gamePackage)
  }

  @Test
  @Config(sdk = [36])
  fun `stopwatch and countdown timer state transitions work properly`() {
    val manager = createManager()

    manager.startStopwatch()
    assertTrue(manager.isStopwatchRunning.value)
    manager.pauseStopwatch()
    assertFalse(manager.isStopwatchRunning.value)
    manager.resetStopwatch()
    assertEquals(0L, manager.stopwatchSeconds.value)

    manager.startTimer(120L)
    assertTrue(manager.isTimerRunning.value)
    assertEquals(120L, manager.timerRemainingSeconds.value)
    manager.pauseTimer()
    assertFalse(manager.isTimerRunning.value)
    manager.resetTimer()
    assertEquals(0L, manager.timerRemainingSeconds.value)
  }
}
