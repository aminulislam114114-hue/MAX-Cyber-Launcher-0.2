package com.cyberos.nexuslauncher.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.edgepanel.EdgePanelFeedbackManager
import com.cyberos.nexuslauncher.edgepanel.EdgePanelRepository
import com.cyberos.nexuslauncher.edgepanel.EdgeSoundStyle
import com.cyberos.nexuslauncher.hud.HackerEffectType
import com.cyberos.nexuslauncher.hud.HackerSoundSynthesizer
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SoundEffectsSettingsPage(
  settingsRepo: LauncherSettingsRepository,
  edgePanelRepo: EdgePanelRepository,
  modifier: Modifier = Modifier
) {
  val settings by settingsRepo.settings.collectAsState()
  val edgeConfig by edgePanelRepo.config.collectAsState()
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val edgeFeedbackManager = remember(context) { EdgePanelFeedbackManager(context) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 14.dp)
      .testTag("sound_effects_settings_page"),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. Master Sound Control
    CyberSettingsSectionLabel("Master Sound Control")

    CyberSettingsGroup {
      CyberSettingsSwitchRow(
        icon = if (settings.soundEffectsEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
        title = "Launcher Sound Effects",
        subtitle = if (settings.soundEffectsEnabled) {
          "সব সাউন্ড ইফেক্ট চালু (${(settings.soundEffectsVolume * 100).roundToInt()}%)"
        } else {
          "সব সাউন্ড ইফেক্ট বন্ধ"
        },
        checked = settings.soundEffectsEnabled,
        onCheckedChange = { enabled ->
          settingsRepo.updateSoundEffectsEnabled(enabled)
          if (enabled) {
            scope.launch {
              HackerSoundSynthesizer.playEffect(HackerEffectType.AI_VOICE, forcePreview = true)
            }
          }
        },
        modifier = Modifier.testTag("sound_master_switch")
      )

      CyberSettingsDivider(insetStart = false)

      CyberSettingsSliderRow(
        title = "Master Volume / মূল ভলিউম",
        subtitle = "Adjust loudness for all launcher audio effects",
        valueLabel = "${(settings.soundEffectsVolume * 100).roundToInt()}%",
        value = settings.soundEffectsVolume,
        onValueChange = { newVol ->
          settingsRepo.updateSoundEffectsVolume(newVol)
        },
        valueRange = 0f..1f,
        modifier = Modifier.testTag("sound_master_volume_slider")
      )
    }

    // 2. App Opening Sound Effect
    CyberSettingsSectionLabel("App Opening Sound")

    CyberSettingsGroup {
      CyberSettingsSwitchRow(
        icon = Icons.Default.Bolt,
        title = "App Launch Audio",
        subtitle = "অ্যাপ খোলার সময় সাউন্ড ইফেক্ট",
        checked = settings.cyberLaunchSoundEnabled,
        onCheckedChange = { settingsRepo.updateCyberLaunchSoundEnabled(it) },
        modifier = Modifier.testTag("sound_app_launch_switch")
      )

      CyberSettingsDivider(insetStart = false)

      AppLaunchSoundEffect.values().forEachIndexed { idx, effect ->
        val isSelected = settings.appLaunchSoundEffect == effect
        SoundEffectRadioRow(
          title = "${effect.label} • ${effect.banglaLabel}",
          description = effect.description,
          selected = isSelected,
          onClick = {
            settingsRepo.updateAppLaunchSoundEffect(effect)
            scope.launch {
              HackerSoundSynthesizer.playAppLaunchSound(
                intensity = settings.cyberLaunchIntensity,
                overrideEffect = effect,
                forcePreview = true
              )
            }
          },
          modifier = Modifier.testTag("sound_app_launch_effect_${effect.name}")
        )
        if (idx < AppLaunchSoundEffect.values().lastIndex) {
          CyberSettingsDivider(insetStart = false)
        }
      }
    }

    // 3. Orbit & Hacker Transition Sound
    CyberSettingsSectionLabel("Transition & Orbit Sound")

    CyberSettingsGroup {
      CyberSettingsSwitchRow(
        icon = Icons.Default.Refresh,
        title = "Orbit & Hacker Transition Audio",
        subtitle = "অরবিট জুম ও স্ক্রিন ট্রানজিশন সাউন্ড",
        checked = settings.hackerTransitionSoundEnabled,
        onCheckedChange = { settingsRepo.updateHackerTransitionSoundEnabled(it) },
        modifier = Modifier.testTag("sound_orbit_transition_switch")
      )

      CyberSettingsDivider(insetStart = false)

      HackerTransitionSoundEffect.values().forEachIndexed { idx, effect ->
        val isSelected = settings.hackerTransitionSoundEffect == effect
        SoundEffectRadioRow(
          title = "${effect.label} • ${effect.banglaLabel}",
          description = effect.description,
          selected = isSelected,
          onClick = {
            settingsRepo.updateHackerTransitionSoundEffect(effect)
            scope.launch {
              HackerSoundSynthesizer.playOrbitTransitionSound(
                overrideEffect = effect,
                forcePreview = true
              )
            }
          },
          modifier = Modifier.testTag("sound_transition_effect_${effect.name}")
        )
        if (idx < HackerTransitionSoundEffect.values().lastIndex) {
          CyberSettingsDivider(insetStart = false)
        }
      }
    }

    // 4. HUD & Radial Action Sounds
    CyberSettingsSectionLabel("HUD & Radial Actions")

    CyberSettingsGroup {
      CyberSettingsSwitchRow(
        icon = Icons.Default.Sensors,
        title = "HUD & Radial Arc Action Sounds",
        subtitle = "র‍্যাম বুস্ট, গেম বুস্টার, নিউজ, এআই ও আর্ক বাটন সাউন্ড",
        checked = settings.hudActionSoundEnabled,
        onCheckedChange = { settingsRepo.updateHudActionSoundEnabled(it) },
        modifier = Modifier.testTag("sound_hud_actions_switch")
      )

      CyberSettingsDivider(insetStart = false)

      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = "Preview HUD Action Effects",
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          listOf(
            HackerEffectType.AI_VOICE to "AI",
            HackerEffectType.GAME_BOOSTER to "BOOST",
            HackerEffectType.PURGE_RAM to "RAM",
            HackerEffectType.NEWS to "NEWS",
            HackerEffectType.CHRONO_TIME to "CHRONO"
          ).forEach { (type, shortLabel) ->
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(CyberSettingsPalette.AccentSubtle)
                .border(0.8.dp, CyberSettingsPalette.AccentBorder, RoundedCornerShape(8.dp))
                .clickable {
                  scope.launch {
                    HackerSoundSynthesizer.playEffect(type, forcePreview = true)
                  }
                }
                .padding(vertical = 8.dp)
                .testTag("sound_preview_hud_${type.name}"),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = shortLabel,
                color = CyberSettingsPalette.Accent,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
        }
      }
    }

    // 5. Right Edge Swipe Panel Sound
    CyberSettingsSectionLabel("Edge Swipe Panel Sound")

    CyberSettingsGroup {
      CyberSettingsSwitchRow(
        icon = Icons.Default.Swipe,
        title = "Edge Panel Audio",
        subtitle = "ডান প্রান্ত সোয়াইপ প্যানেল ও অ্যাপ লঞ্চ সাউন্ড",
        checked = edgeConfig.soundEnabled,
        onCheckedChange = { enabled ->
          edgePanelRepo.updateConfig { it.copy(soundEnabled = enabled) }
        },
        modifier = Modifier.testTag("sound_edge_panel_switch")
      )

      CyberSettingsDivider(insetStart = false)

      CyberSettingsSliderRow(
        title = "Edge Panel Volume",
        valueLabel = "${(edgeConfig.soundVolume * 100).roundToInt()}%",
        value = edgeConfig.soundVolume,
        onValueChange = { vol ->
          edgePanelRepo.updateConfig { it.copy(soundVolume = vol.coerceIn(0f, 1f)) }
        },
        valueRange = 0f..1f,
        modifier = Modifier.testTag("sound_edge_volume_slider")
      )

      CyberSettingsDivider(insetStart = false)

      EdgeSoundStyle.values().forEachIndexed { idx, style ->
        val isSelected = edgeConfig.soundStyle == style
        SoundEffectRadioRow(
          title = "${style.label} • ${style.banglaLabel}",
          description = style.description,
          selected = isSelected,
          onClick = {
            edgePanelRepo.updateConfig { it.copy(soundStyle = style) }
            edgeFeedbackManager.playSound(
              EdgePanelFeedbackManager.SoundType.PANEL_OPEN,
              edgeConfig.copy(soundEnabled = true, soundStyle = style),
              scope,
              forcePreview = true
            )
          },
          modifier = Modifier.testTag("sound_edge_effect_${style.name}")
        )
        if (idx < EdgeSoundStyle.values().lastIndex) {
          CyberSettingsDivider(insetStart = false)
        }
      }
    }

    // 6. Dialer Keypad Sound
    CyberSettingsSectionLabel("Dialer Keypad Sound")

    CyberSettingsGroup {
      CyberSettingsSwitchRow(
        icon = Icons.Default.Dialpad,
        title = "Dialer Keypad Audio",
        subtitle = "ডায়ালার কীপ্যাড চাপার সাউন্ড",
        checked = settings.dialerSoundEnabled,
        onCheckedChange = { settingsRepo.updateDialerSoundEnabled(it) },
        modifier = Modifier.testTag("sound_dialer_switch")
      )

      CyberSettingsDivider(insetStart = false)

      CyberSettingsSliderRow(
        title = "Dialer Volume",
        valueLabel = "${(settings.dialerSoundVolume * 100).roundToInt()}%",
        value = settings.dialerSoundVolume,
        onValueChange = { settingsRepo.updateDialerSoundVolume(it) },
        valueRange = 0f..1f,
        modifier = Modifier.testTag("sound_dialer_volume_slider")
      )

      CyberSettingsDivider(insetStart = false)

      DialerSoundEffect.values().forEachIndexed { idx, effect ->
        val isSelected = settings.dialerSoundEffect == effect
        SoundEffectRadioRow(
          title = "${effect.label} • ${effect.banglaLabel}",
          description = effect.description,
          selected = isSelected,
          onClick = {
            settingsRepo.updateDialerSoundEffect(effect)
            scope.launch {
              HackerSoundSynthesizer.playDialerDigitSound(
                digit = "5",
                overrideEffect = effect,
                forcePreview = true
              )
            }
          },
          modifier = Modifier.testTag("sound_dialer_effect_${effect.name}")
        )
        if (idx < DialerSoundEffect.values().lastIndex) {
          CyberSettingsDivider(insetStart = false)
        }
      }
    }

    // Preview active launch effect & Reset defaults
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      OutlinedButton(
        onClick = {
          scope.launch {
            HackerSoundSynthesizer.playAppLaunchSound(settings.cyberLaunchIntensity, forcePreview = true)
          }
        },
        modifier = Modifier
          .weight(1f)
          .testTag("sound_preview_active_button"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, CyberSettingsPalette.AccentBorder),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = CyberSettingsPalette.AccentSubtle,
          contentColor = CyberSettingsPalette.Accent
        )
      ) {
        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Test Sound", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
      }

      OutlinedButton(
        onClick = {
          settingsRepo.resetSoundEffectsToDefaults()
          edgePanelRepo.updateConfig {
            it.copy(
              soundEnabled = true,
              soundVolume = 0.70f,
              soundStyle = EdgeSoundStyle.CYBER_PORTAL
            )
          }
        },
        modifier = Modifier
          .weight(1f)
          .testTag("sound_reset_defaults_button"),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, CyberSettingsPalette.Danger.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = CyberSettingsPalette.Surface,
          contentColor = CyberSettingsPalette.Danger
        )
      ) {
        Icon(imageVector = Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Reset Audio", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
      }
    }

    Spacer(modifier = Modifier.height(16.dp))
  }
}

@Composable
private fun SoundEffectRadioRow(
  title: String,
  description: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .background(if (selected) CyberSettingsPalette.AccentSubtle else Color.Transparent)
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 11.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = Icons.Default.GraphicEq,
        contentDescription = null,
        tint = if (selected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextMuted,
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column {
        Text(
          text = title,
          color = if (selected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
          fontSize = 13.sp,
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
        Text(
          text = description,
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 11.sp
        )
      }
    }
    Spacer(modifier = Modifier.width(10.dp))
    Icon(
      imageVector = if (selected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
      contentDescription = if (selected) "Selected" else null,
      tint = if (selected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextMuted,
      modifier = Modifier.size(18.dp)
    )
  }
}
