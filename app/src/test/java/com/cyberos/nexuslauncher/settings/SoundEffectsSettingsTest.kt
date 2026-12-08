package com.cyberos.nexuslauncher.settings

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.cyberos.nexuslauncher.edgepanel.EdgePanelFeedbackManager
import com.cyberos.nexuslauncher.edgepanel.EdgePanelRepository
import com.cyberos.nexuslauncher.edgepanel.EdgeSoundStyle
import com.cyberos.nexuslauncher.hud.HackerSoundSynthesizer
import com.cyberos.nexuslauncher.ui.theme.LocalLauncherTheme
import com.cyberos.nexuslauncher.ui.theme.PresetThemes
import org.junit.Assert.assertArrayEquals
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
class SoundEffectsSettingsTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("cyberos_nexus_settings", Context.MODE_PRIVATE)
      .edit().clear().commit()
    context.getSharedPreferences("cyberos_edge_panel_prefs", Context.MODE_PRIVATE)
      .edit().clear().commit()
    HackerSoundSynthesizer.syncPreferences(LauncherPreferences())
  }

  @Test
  fun `LauncherSettingsRepository persists sound controls and syncs HackerSoundSynthesizer`() {
    val repo = LauncherSettingsRepository(context)

    repo.updateSoundEffectsEnabled(false)
    assertFalse(repo.settings.value.soundEffectsEnabled)
    assertFalse(HackerSoundSynthesizer.isMasterSoundEnabled())
    assertEquals(0f, HackerSoundSynthesizer.masterVolume(), 0.001f)
    assertEquals(0f, HackerSoundSynthesizer.effectiveDialerVolume(), 0.001f)

    repo.updateSoundEffectsEnabled(true)
    repo.updateSoundEffectsVolume(0.5f)
    repo.updateAppLaunchSoundEffect(AppLaunchSoundEffect.QUANTUM_CHIME)
    repo.updateHackerTransitionSoundEnabled(false)
    repo.updateHackerTransitionSoundEffect(HackerTransitionSoundEffect.SONAR_PING)
    repo.updateHudActionSoundEnabled(false)
    repo.updateDialerSoundEnabled(true)
    repo.updateDialerSoundVolume(0.4f)
    repo.updateDialerSoundEffect(DialerSoundEffect.CYBER_SYNTH)

    // Verify computed volumes and sync
    assertEquals(0.5f, HackerSoundSynthesizer.masterVolume(), 0.001f)
    assertEquals(0.2f, HackerSoundSynthesizer.effectiveDialerVolume(), 0.001f)
    assertFalse(HackerSoundSynthesizer.isHudActionSoundEnabled())
    assertEquals(DialerSoundEffect.CYBER_SYNTH, HackerSoundSynthesizer.dialerSoundEffect())

    // Verify persistence across new repository instance
    val reloaded = LauncherSettingsRepository(context)
    assertEquals(0.5f, reloaded.settings.value.soundEffectsVolume, 0.001f)
    assertEquals(AppLaunchSoundEffect.QUANTUM_CHIME, reloaded.settings.value.appLaunchSoundEffect)
    assertFalse(reloaded.settings.value.hackerTransitionSoundEnabled)
    assertEquals(HackerTransitionSoundEffect.SONAR_PING, reloaded.settings.value.hackerTransitionSoundEffect)
    assertFalse(reloaded.settings.value.hudActionSoundEnabled)
    assertEquals(0.4f, reloaded.settings.value.dialerSoundVolume, 0.001f)
    assertEquals(DialerSoundEffect.CYBER_SYNTH, reloaded.settings.value.dialerSoundEffect)

    reloaded.resetSoundEffectsToDefaults()
    assertTrue(reloaded.settings.value.soundEffectsEnabled)
    assertEquals(0.80f, reloaded.settings.value.soundEffectsVolume, 0.001f)
    assertEquals(AppLaunchSoundEffect.CYBER_WARP, reloaded.settings.value.appLaunchSoundEffect)
    assertEquals(HackerTransitionSoundEffect.QUANTUM_SCAN, reloaded.settings.value.hackerTransitionSoundEffect)
    assertEquals(DialerSoundEffect.DTMF_CLASSIC, reloaded.settings.value.dialerSoundEffect)
  }

  @Test
  fun `Synthesizers generate distinct waveforms per effect and honor zero volume`() {
    val mutedApp = HackerSoundSynthesizer.buildAppLaunchPcmBuffer(
      CyberLaunchIntensity.MEDIUM,
      AppLaunchSoundEffect.CYBER_WARP,
      0f
    )
    assertTrue(mutedApp.all { it.toInt() == 0 })

    val warp = HackerSoundSynthesizer.buildAppLaunchPcmBuffer(
      CyberLaunchIntensity.MEDIUM,
      AppLaunchSoundEffect.CYBER_WARP,
      0.8f
    )
    val chime = HackerSoundSynthesizer.buildAppLaunchPcmBuffer(
      CyberLaunchIntensity.MEDIUM,
      AppLaunchSoundEffect.QUANTUM_CHIME,
      0.8f
    )
    assertTrue(warp.any { it.toInt() != 0 })
    assertFalse(warp.contentEquals(chime))

    val scan = HackerSoundSynthesizer.buildTransitionPcmBuffer(
      HackerTransitionSoundEffect.QUANTUM_SCAN,
      0.8f
    )
    val sonar = HackerSoundSynthesizer.buildTransitionPcmBuffer(
      HackerTransitionSoundEffect.SONAR_PING,
      0.8f
    )
    assertFalse(scan.contentEquals(sonar))

    val dtmf = HackerSoundSynthesizer.buildDialerDigitPcmBuffer("5", DialerSoundEffect.DTMF_CLASSIC, 0.8f)
    val synth = HackerSoundSynthesizer.buildDialerDigitPcmBuffer("5", DialerSoundEffect.CYBER_SYNTH, 0.8f)
    assertFalse(dtmf.contentEquals(synth))

    val feedbackManager = EdgePanelFeedbackManager(context)
    val (portal, _) = feedbackManager.buildSoundBuffer(
      EdgePanelFeedbackManager.SoundType.PANEL_OPEN,
      EdgeSoundStyle.CYBER_PORTAL,
      0.7f
    )
    val (crystal, _) = feedbackManager.buildSoundBuffer(
      EdgePanelFeedbackManager.SoundType.PANEL_OPEN,
      EdgeSoundStyle.CRYSTAL_GLASS,
      0.7f
    )
    assertFalse(portal.contentEquals(crystal))
  }

  @Test
  fun `LauncherSettingsScreen navigates to SoundEffectsSettingsPage and updates all sound preferences`() {
    val settingsRepo = LauncherSettingsRepository(context)
    val edgeRepo = EdgePanelRepository(context)

    composeTestRule.setContent {
      CompositionLocalProvider(LocalLauncherTheme provides PresetThemes.CYBER) {
        MaterialTheme {
          LauncherSettingsScreen(
            settingsRepo = settingsRepo,
            edgePanelRepo = edgeRepo,
            onClose = {}
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_tab_ANIMATION").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_row_sound_effects").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("sound_effects_settings_page").assertIsDisplayed()

    // Select App Launch sound effect
    composeTestRule.onNodeWithTag("sound_app_launch_effect_QUANTUM_CHIME")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    assertEquals(AppLaunchSoundEffect.QUANTUM_CHIME, settingsRepo.settings.value.appLaunchSoundEffect)

    // Select Transition sound effect
    composeTestRule.onNodeWithTag("sound_transition_effect_SONAR_PING")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    assertEquals(HackerTransitionSoundEffect.SONAR_PING, settingsRepo.settings.value.hackerTransitionSoundEffect)

    // Select Edge Panel sound style
    composeTestRule.onNodeWithTag("sound_edge_effect_CRYSTAL_GLASS")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    assertEquals(EdgeSoundStyle.CRYSTAL_GLASS, edgeRepo.config.value.soundStyle)

    // Select Dialer sound effect & toggle dialer off
    composeTestRule.onNodeWithTag("sound_dialer_effect_CYBER_SYNTH")
      .performScrollTo()
      .performClick()
    composeTestRule.onNodeWithTag("sound_dialer_switch")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    assertEquals(DialerSoundEffect.CYBER_SYNTH, settingsRepo.settings.value.dialerSoundEffect)
    assertFalse(settingsRepo.settings.value.dialerSoundEnabled)

    // Toggle Master sound OFF
    composeTestRule.onNodeWithTag("sound_master_switch")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    assertFalse(settingsRepo.settings.value.soundEffectsEnabled)

    // Reset Audio defaults
    composeTestRule.onNodeWithTag("sound_reset_defaults_button")
      .performScrollTo()
      .performClick()
    composeTestRule.waitForIdle()
    assertTrue(settingsRepo.settings.value.soundEffectsEnabled)
    assertEquals(AppLaunchSoundEffect.CYBER_WARP, settingsRepo.settings.value.appLaunchSoundEffect)
    assertEquals(EdgeSoundStyle.CYBER_PORTAL, edgeRepo.config.value.soundStyle)
    assertEquals(DialerSoundEffect.DTMF_CLASSIC, settingsRepo.settings.value.dialerSoundEffect)
  }
}
