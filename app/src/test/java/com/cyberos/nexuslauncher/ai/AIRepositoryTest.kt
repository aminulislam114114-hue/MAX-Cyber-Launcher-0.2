package com.cyberos.nexuslauncher.ai

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AIRepositoryTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("cyberos_ai_agent_prefs", Context.MODE_PRIVATE)
      .edit().clear().commit()
  }

  @Test
  fun `setChatHeadSizeDp clamps within 44 to 70 and persists across instances`() {
    val repo1 = AIRepository(context)
    assertEquals(54, repo1.chatHeadSizeDp.value)

    repo1.setChatHeadSizeDp(30)
    assertEquals(44, repo1.chatHeadSizeDp.value)

    repo1.setChatHeadSizeDp(99)
    assertEquals(70, repo1.chatHeadSizeDp.value)

    repo1.setChatHeadSizeDp(62)
    assertEquals(62, repo1.chatHeadSizeDp.value)

    val repo2 = AIRepository(context)
    assertEquals(62, repo2.chatHeadSizeDp.value)
  }

  @Test
  fun `language response length and web search preferences persist cleanly`() {
    val repo1 = AIRepository(context)
    repo1.setLanguage(AILanguage.BENGALI)
    repo1.setResponseLength(AIResponseLength.DETAILED)
    repo1.setEnableWebSearch(false)
    repo1.setFloatingChatHeadEnabled(false)

    val repo2 = AIRepository(context)
    assertEquals(AILanguage.BENGALI, repo2.selectedLanguage.value)
    assertEquals(AIResponseLength.DETAILED, repo2.responseLength.value)
    assertEquals(false, repo2.enableWebSearch.value)
    assertEquals(false, repo2.floatingChatHeadEnabled.value)
  }

  @Test
  fun `newChat and clearChat manage history accurately`() {
    val repo = AIRepository(context)
    repo.setLanguage(AILanguage.BENGALI)
    repo.newChat()
    assertEquals(1, repo.messages.value.size)
    assertTrue(repo.messages.value.first().text.contains("নমস্কার"))

    repo.clearChat()
    assertTrue(repo.messages.value.isEmpty())
  }

  @Test
  fun `AICommandHandler recognizes Bengali and English launcher directives`() {
    val boostCmd = AICommandHandler.evaluateCommand("র‍্যাম বুস্ট করো", null)
    assertEquals(LauncherActionType.BOOST_RAM, boostCmd?.actionType)

    val gameCmd = AICommandHandler.evaluateCommand("Open Game Booster", null)
    assertEquals(LauncherActionType.OPEN_GAME_BOOSTER, gameCmd?.actionType)

    val flashCmd = AICommandHandler.evaluateCommand("ফ্ল্যাশলাইট চালু করো", null)
    assertEquals(LauncherActionType.TOGGLE_FLASHLIGHT, flashCmd?.actionType)

    val perfCtx = AIDeviceContext(
      ramTotalMb = 8000L,
      ramUsedMb = 4000L,
      ramAvailMb = 4000L,
      ramPercentage = 50,
      batteryPercent = 82,
      batteryTempCelsius = 33.5f,
      isCharging = false,
      cpuCores = 8,
      networkType = "Wi-Fi",
      androidVersion = "15",
      deviceModel = "CyberTest"
    )
    val perfCmd = AICommandHandler.evaluateCommand("ফোনের performance কেমন চলছে?", perfCtx)
    assertNotNull(perfCmd)
    assertEquals(LauncherActionType.ANALYZE_DEVICE_PERFORMANCE, perfCmd?.actionType)
    assertTrue(perfCmd!!.feedbackMessage.contains("CyberTest"))

    val normalPrompt = AICommandHandler.evaluateCommand("What is quantum computing?", null)
    assertNull(normalPrompt)
  }
}
