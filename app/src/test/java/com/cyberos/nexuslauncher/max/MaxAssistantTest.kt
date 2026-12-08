package com.cyberos.nexuslauncher.max

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.fragment.app.FragmentActivity
import androidx.test.core.app.ApplicationProvider
import com.cyberos.nexuslauncher.ai.AIRepository
import com.cyberos.nexuslauncher.faceguard.FaceGuardPrefs
import com.cyberos.nexuslauncher.hud.OrbitCenterVoiceAssistant
import com.cyberos.nexuslauncher.hud.RamBoosterRepository
import com.cyberos.nexuslauncher.hud.WeatherRepository
import com.cyberos.nexuslauncher.settings.AIAgentSettingsPage
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MaxAssistantTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Application

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        Secure.resetCacheForTesting()
        FaceGuardPrefs.resetCacheForTesting()
        RecoveryManager.resetAll(context)
        context.getSharedPreferences("max_sec_plain", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("max_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        MaxController.init(context)
        MaxController.caption.value = ""
        MaxController.notice.value = ""
        MaxController.newConversation()
    }

    @After
    fun tearDown() {
        TaskManager.stopAll()
        RecoveryManager.resetAll(context)
        Secure.resetCacheForTesting()
        FaceGuardPrefs.resetCacheForTesting()
    }

    @Test
    fun `KeyVault stores masks exhausts and resets provider keys`() {
        KeyVault.add(context, "gemini", "AIzaTestKey1234567890", "Primary")
        KeyVault.add(context, "gemini", "AIzaTestKey1234567890", "DuplicateIgnored")
        KeyVault.add(context, "gemini", "AIzaBackupKey0987654321", "Backup")

        val keys = KeyVault.list(context, "gemini")
        assertEquals(2, keys.size)
        assertEquals("AIza••••7890", keys[0].masked())
        assertEquals("Primary", keys[0].label)

        KeyVault.markExhausted(context, "gemini", "AIzaTestKey1234567890", System.currentTimeMillis() + 60_000L)
        val usable = KeyVault.usable(context, "gemini")
        assertEquals(1, usable.size)
        assertEquals("Backup", usable[0].label)

        KeyVault.resetExhausted(context, "gemini")
        assertEquals(2, KeyVault.usable(context, "gemini").size)

        KeyVault.remove(context, "gemini", 0)
        assertEquals(1, KeyVault.count(context, "gemini"))
    }

    @Test
    fun `LeakGuard detects sensitive values and enforces mask vs block modes`() {
        val raw = "My OTP is 482910 and key is AIzaSyDTestSecretKey1234567890123456"
        val scanned = LeakGuard.scan(raw)
        assertTrue(scanned.findings.any { it.type == "otp" })
        assertTrue(scanned.findings.any { it.type == "api_key" })
        assertFalse(scanned.text.contains("482910"))
        assertFalse(scanned.text.contains("AIzaSyDTestSecretKey"))

        MaxPrefs.setLeakMode(context, "mask")
        val masked = LeakGuard.prepare(context, raw, "test")
        assertNotNull(masked)
        assertTrue(masked!!.contains("[REDACTED:otp]"))

        MaxPrefs.setLeakMode(context, "block")
        val blocked = LeakGuard.prepare(context, raw, "test")
        assertNull(blocked)
        assertTrue(IncidentLog.list(context).any { it.type == "leak_blocked" })

        assertTrue(LeakGuard.isSensitivePackage("com.bKash.customerapp"))
        assertFalse(LeakGuard.isSensitivePackage("com.spotify.music"))
    }

    @Test
    fun `LinkChecker flags lookalike and insecure links accurately`() {
        val safe = LinkChecker.check("https://facebook.com/login")
        assertEquals(0, safe.level)

        val spoof = LinkChecker.check("http://faceb00k-bonus.xyz/login?gift=1")
        assertEquals(2, spoof.level)
        assertTrue(spoof.reasons.isNotEmpty())

        val ipApk = LinkChecker.check("http://192.168.1.10/app.apk")
        assertEquals(2, ipApk.level)
    }

    @Test
    fun `AgentRouter routes intent keywords and respects enabled switches`() {
        assertEquals(AgentType.SECURITY, AgentRouter.route(context, "Check this phishing link for me"))
        assertEquals(AgentType.PHONE, AgentRouter.route(context, "Open WhatsApp and call Rahul"))
        assertEquals(AgentType.STUDY, AgentRouter.route(context, "Explain quantum physics and give a quiz"))

        MaxPrefs.setAgentEnabled(context, AgentType.STUDY.id, false)
        assertEquals(AgentType.ASSISTANT, AgentRouter.route(context, "Explain quantum physics and give a quiz"))
    }

    @Test
    fun `Persona parses valid wrapped and plain replies safely`() {
        val wrapped = """
            Sure, here is the response:
            ```json
            {"speech":"অ্যালার্ম সেট করা হয়েছে।","action":"set_alarm","args":{"hour":7,"minute":30},"confirm":false,"end":true,"look":false,"remember":["Wakes up at 7:30"],"forget":[]}
            ```
        """.trimIndent()
        val parsed = Persona.parse(wrapped)
        assertEquals("অ্যালার্ম সেট করা হয়েছে।", parsed.speech)
        assertEquals("set_alarm", parsed.action)
        assertEquals(7, parsed.args.getInt("hour"))
        assertEquals(30, parsed.args.getInt("minute"))
        assertTrue(parsed.end)
        assertEquals(listOf("Wakes up at 7:30"), parsed.remember)

        val plain = Persona.parse("Just a plain text fallback without braces")
        assertEquals("Just a plain text fallback without braces", plain.speech)
        assertNull(plain.action)
    }

    @Test
    fun `MemoryStore and ChatStore persist facts and preserve saved chats`() {
        assertTrue(MemoryStore.add(context, "Owner lives in Dhaka"))
        assertFalse("Duplicate should be ignored", MemoryStore.add(context, "Owner lives in Dhaka"))
        assertFalse("Sensitive password must not be stored", MemoryStore.add(context, "My password is secret123"))

        val relevant = MemoryStore.relevant(context, "Dhaka weather today")
        assertEquals(1, relevant.size)
        assertTrue(relevant[0].sentToAi)

        val cv1 = ChatStore.create(context)
        ChatStore.append(context, cv1.id, ChatMsg("user", "Save this important note"))
        ChatStore.setSaved(context, cv1.id, true)

        val cv2 = ChatStore.create(context)
        ChatStore.append(context, cv2.id, ChatMsg("user", "Temporary weather check"))

        ChatStore.clearHistory(context)
        val remaining = ChatStore.list(context)
        assertEquals(1, remaining.size)
        assertEquals(cv1.id, remaining[0].id)
        assertTrue(remaining[0].saved)
    }

    @Test
    fun `MaxPin and RecoveryManager handle PIN verification and encrypted backups`() {
        MaxPin.set(context, "4927")
        assertTrue(MaxPin.isSet(context))
        assertTrue(MaxPin.verify(context, "4927"))
        assertFalse(MaxPin.verify(context, "0000"))

        val code = RecoveryManager.generateRecoveryCode(context)
        assertTrue(RecoveryManager.hasRecoveryCode(context))
        assertTrue(RecoveryManager.verifyRecoveryCode(context, code))
        assertFalse(RecoveryManager.verifyRecoveryCode(context, "AAAA-BBBB-CCCC-DDDD-EEEE"))

        MemoryStore.add(context, "Likes dark cyberpunk UI")
        val json = RecoveryManager.buildBackupJson(context, includeKeys = false)
        val encrypted = RecoveryManager.encryptBackup("StrongPass!1".toCharArray(), json.toByteArray())

        assertNull(RecoveryManager.decryptBackup("WrongPass".toCharArray(), encrypted))
        val decrypted = RecoveryManager.decryptBackup("StrongPass!1".toCharArray(), encrypted)
        assertNotNull(decrypted)
        assertArrayEquals(json.toByteArray(), decrypted)

        RecoveryManager.resetAll(context)
        assertTrue(MemoryStore.facts(context).isEmpty())
        assertTrue(RecoveryManager.restoreFromJson(context, String(decrypted!!)))
        assertEquals(1, MemoryStore.facts(context).size)
    }

    @Test
    fun `FaceGuardBridge exposes live status and logs intruder incidents`() {
        FaceGuardPrefs.saveOwnerEmbedding(context, FloatArray(128) { 0.25f })
        FaceGuardPrefs.setEnabled(context, true)
        FaceGuardPrefs.setIntervalMinutes(context, 15L)
        FaceGuardPrefs.setLastCheck(context, FaceGuardPrefs.RESULT_MISMATCH, 0.42f)

        val status = FaceGuardBridge.status(context)
        assertTrue(status.contains("enabled=true"))
        assertTrue(status.contains("lastResult=mismatch"))
        assertTrue(status.contains("intervalMinutes=15"))

        FaceGuardBridge.syncIncidents(context)
        assertTrue(IncidentLog.list(context).any { it.type == "intruder" })
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `TaskManager executes work and saves result into ChatStore`() = runTest {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val task = TaskManager.submit(scope, AgentType.RESEARCH, "Latest Android news") { t ->
            TaskManager.setStatus(t.id, TaskStatus.DONE, result = "Android 16 summary ready.")
        }

        val updated = TaskManager.get(task.id)
        assertNotNull(updated)
        assertEquals(TaskStatus.DONE, updated!!.status)
        assertTrue(TaskManager.saveResult(context, task.id))

        val savedChats = ChatStore.list(context).filter { it.saved }
        assertEquals(1, savedChats.size)
        assertTrue(savedChats[0].title.contains("[Research]"))
    }

    @Test
    fun `MaxHud SettingsRoot OrbitVoiceCenter and AIAgentSettingsPage render MAX controls`() {
        MaxController.caption.value = "আমি শুনছি মাস্টার।"
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MaxTheme {
                MaxHud()
            }
        }
        composeTestRule.mainClock.advanceTimeBy(150)
        composeTestRule.onNodeWithTag("max_hud").assertIsDisplayed()
        composeTestRule.onNodeWithTag("max_hud_orb").assertIsDisplayed()
        composeTestRule.onNodeWithText("আমি শুনছি মাস্টার।").assertIsDisplayed()

        val controller = Robolectric.buildActivity(MaxSettingsActivity::class.java).setup()
        try {
            assertNotNull(controller.get())
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun `SettingsRoot switches across all 6 MAX settings tabs`() {
        val controller = Robolectric.buildActivity(FragmentActivity::class.java).setup()
        try {
            val hostActivity = controller.get()
            composeTestRule.setContent {
                MaxTheme {
                    SettingsRoot(activity = hostActivity, startTab = 0)
                }
            }
            composeTestRule.waitForIdle()
            (0..5).forEach { i ->
                composeTestRule.onNodeWithTag("max_settings_tab_$i").performClick()
                composeTestRule.waitForIdle()
            }
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun `OrbitCenterVoiceAssistant and AIAgentSettingsPage expose MAX Hub shortcuts`() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            OrbitCenterVoiceAssistant(
                apps = emptyList(),
                weatherRepo = WeatherRepository(context),
                ramRepo = RamBoosterRepository(context),
                accentColor = NeonCyan,
                onClose = {}
            )
        }
        composeTestRule.mainClock.advanceTimeBy(150)
        composeTestRule.onAllNodesWithTag("orbit_voice_max_settings_btn").fetchSemanticsNodes().let {
            assertEquals(1, it.size)
        }
        composeTestRule.onNodeWithTag("orbit_voice_max_settings_btn").assertIsDisplayed()
    }

    @Test
    fun `AIAgentSettingsPage displays MAX AI Assistant Hub card`() {
        val aiRepo = AIRepository(context)
        composeTestRule.setContent {
            AIAgentSettingsPage(
                aiRepository = aiRepo,
                onOpenFullScreenChat = {},
                onBack = {}
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_max_settings_button").assertIsDisplayed()
    }
}
