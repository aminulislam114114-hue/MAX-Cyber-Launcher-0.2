package com.cyberos.nexuslauncher.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.hud.HackerSoundSynthesizer
import kotlinx.coroutines.launch

@Composable
fun CyberLaunchSettingsSection(
  settingsRepo: LauncherSettingsRepository,
  onTestLaunch: () -> Unit,
  modifier: Modifier = Modifier
) {
  val settings by settingsRepo.settings.collectAsState()
  val scope = rememberCoroutineScope()

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    CyberSettingsSectionLabel("App Launch Effect")

    CyberSettingsGroup {
      CyberSettingsSwitchRow(
        icon = Icons.Default.Bolt,
        title = "Cyber Opening Animation",
        subtitle = "Play cyber pulse, scanline radar and particle shockwave on tap",
        checked = settings.cyberLaunchAnimEnabled,
        onCheckedChange = { settingsRepo.updateCyberLaunchAnimEnabled(it) }
      )
    }

    AnimatedVisibility(visible = settings.cyberLaunchAnimEnabled) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CyberSettingsSectionLabel("Animation Intensity")

        CyberSettingsGroup {
          CyberLaunchIntensity.values().forEachIndexed { index, intensity ->
            val isSelected = settings.cyberLaunchIntensity == intensity
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { settingsRepo.updateCyberLaunchIntensity(intensity) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = intensity.label,
                  color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = intensity.description,
                  color = CyberSettingsPalette.TextSecondary,
                  fontSize = 11.5.sp
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Icon(
                imageVector = if (isSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextMuted,
                modifier = Modifier.size(18.dp)
              )
            }
            if (index < CyberLaunchIntensity.values().lastIndex) {
              CyberSettingsDivider(insetStart = false)
            }
          }
        }

        CyberSettingsSectionLabel("Feedback & Audio")

        CyberSettingsGroup {
          CyberSettingsSwitchRow(
            icon = Icons.AutoMirrored.Filled.VolumeUp,
            title = "Futuristic Cyber Sound",
            subtitle = "Synthesize digital warp & glitch audio chirp on tap",
            checked = settings.cyberLaunchSoundEnabled,
            onCheckedChange = { settingsRepo.updateCyberLaunchSoundEnabled(it) }
          )

          if (settings.cyberLaunchSoundEnabled) {
            CyberSettingsDivider(insetStart = false)
            AppLaunchSoundEffect.values().forEachIndexed { idx, sfx ->
              val isSelected = settings.appLaunchSoundEffect == sfx
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    settingsRepo.updateAppLaunchSoundEffect(sfx)
                    scope.launch {
                      HackerSoundSynthesizer.playAppLaunchSound(
                        intensity = settings.cyberLaunchIntensity,
                        overrideEffect = sfx,
                        forcePreview = true
                      )
                    }
                  }
                  .padding(horizontal = 16.dp, vertical = 10.dp)
                  .testTag("app_launch_sound_effect_${sfx.name}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${sfx.label} • ${sfx.banglaLabel}",
                    color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                  )
                  Text(
                    text = sfx.description,
                    color = CyberSettingsPalette.TextSecondary,
                    fontSize = 11.sp
                  )
                }
                Icon(
                  imageVector = if (isSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                  contentDescription = null,
                  tint = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextMuted,
                  modifier = Modifier.size(17.dp)
                )
              }
              if (idx < AppLaunchSoundEffect.values().lastIndex) {
                CyberSettingsDivider(insetStart = false)
              }
            }
          }

          CyberSettingsDivider(insetStart = true)

          CyberSettingsSwitchRow(
            icon = Icons.Default.Vibration,
            title = "Haptic Tactile Pulse",
            subtitle = "Kinetic vibration click when opening apps",
            checked = settings.cyberLaunchHapticEnabled,
            onCheckedChange = { settingsRepo.updateCyberLaunchHapticEnabled(it) }
          )
        }

        OutlinedButton(
          onClick = onTestLaunch,
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CyberSettingsPalette.AccentSubtle,
            contentColor = CyberSettingsPalette.Accent
          ),
          border = BorderStroke(0.8.dp, CyberSettingsPalette.AccentBorder)
        ) {
          Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Preview App Opening Animation",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }
    }
  }
}
