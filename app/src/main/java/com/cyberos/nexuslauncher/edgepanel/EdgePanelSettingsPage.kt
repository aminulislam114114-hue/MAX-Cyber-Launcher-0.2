package com.cyberos.nexuslauncher.edgepanel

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.settings.CyberSettingsDivider
import com.cyberos.nexuslauncher.settings.CyberSettingsGroup
import com.cyberos.nexuslauncher.settings.CyberSettingsPalette
import com.cyberos.nexuslauncher.settings.CyberSettingsSectionLabel
import com.cyberos.nexuslauncher.settings.CyberSettingsSegmentedBar
import com.cyberos.nexuslauncher.settings.CyberSettingsSliderRow
import com.cyberos.nexuslauncher.settings.CyberSettingsSwitchRow

@Composable
fun EdgePanelSettingsPage(
  repository: EdgePanelRepository,
  onBack: () -> Unit,
  settingsViewModel: com.cyberos.nexuslauncher.settings.SettingsViewModel? = null,
  showTopBar: Boolean = true
) {
  val config by repository.config.collectAsState()
  val scrollState = rememberScrollState()
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val feedbackManager = remember(context) { EdgePanelFeedbackManager(context) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(CyberSettingsPalette.Background)
      .verticalScroll(scrollState)
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    if (showTopBar) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("edge_settings_back_btn")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = CyberSettingsPalette.TextPrimary
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Column {
          Text(
            text = "Right Edge Swipe Panel",
            color = CyberSettingsPalette.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
          )
          Text(
            text = "কার্ভড / রেডিয়াল লাউঞ্চার ইন্টারফেস কাস্টমাইজেশন",
            color = CyberSettingsPalette.TextSecondary,
            fontSize = 11.sp
          )
        }
      }
    }

    // 1. Master Toggle
    CyberSettingsSectionLabel("Edge Swipe Gesture")

    CyberSettingsGroup {
      CyberSettingsSwitchRow(
        icon = Icons.Default.Swipe,
        title = "Right Edge Swipe Gesture",
        subtitle = if (config.enabled) "Active (ডান প্রান্ত থেকে সোয়াইপ করুন)" else "Disabled (বন্ধ)",
        checked = config.enabled,
        onCheckedChange = { isChecked ->
          repository.updateConfig { it.copy(enabled = isChecked) }
          feedbackManager.playSound(EdgePanelFeedbackManager.SoundType.TOGGLE_ACTION, config, scope)
          feedbackManager.performHaptic(EdgePanelFeedbackManager.HapticType.TOGGLE, config, haptic)
        },
        modifier = Modifier.testTag("edge_panel_master_switch")
      )
    }

    if (config.enabled) {
      // 2. Gesture Sensitivity & Activation Area
      CyberSettingsSectionLabel("Gesture & Activation Zone")

      CyberSettingsGroup {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = "Swipe Sensitivity / সংবেদনশীলতা",
            color = CyberSettingsPalette.TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium
          )
          Spacer(modifier = Modifier.height(8.dp))

          val sensitivities = EdgeSwipeSensitivity.values().toList()
          CyberSettingsSegmentedBar(
            options = sensitivities.map { it.label.substringBefore(" (") to it.banglaLabel },
            selectedIndex = sensitivities.indexOf(config.sensitivity).coerceAtLeast(0),
            onSelect = { idx ->
              repository.updateConfig { it.copy(sensitivity = sensitivities[idx]) }
              feedbackManager.performHaptic(EdgePanelFeedbackManager.HapticType.TOGGLE, config, haptic)
            }
          )
        }

        CyberSettingsDivider(insetStart = false)

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
          Text(
            text = "Swipe Trigger Area / সক্রিয় হওয়ার অংশ",
            color = CyberSettingsPalette.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
          )
        }

        val areas = EdgeActivationArea.values()
        areas.forEachIndexed { index, area ->
          val isSelected = config.activationArea == area
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                repository.updateConfig { it.copy(activationArea = area) }
                feedbackManager.performHaptic(EdgePanelFeedbackManager.HapticType.TOGGLE, config, haptic)
              }
              .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = area.label,
                color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp
              )
              Text(
                text = area.banglaLabel,
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 11.sp
              )
            }
            if (isSelected) {
              Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = CyberSettingsPalette.Accent,
                modifier = Modifier.size(16.dp)
              )
            }
          }
          if (index < areas.lastIndex) {
            CyberSettingsDivider(insetStart = false)
          }
        }
      }

      // 3. Radial Arc & Layout Configuration
      CyberSettingsSectionLabel("Radial Arc & Icons")

      CyberSettingsGroup {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Visible Icons on Arc",
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Medium
            )
            Text(
              text = "আর্কে দৃশ্যমান অ্যাপ সংখ্যা: ${config.visibleIconsCount}",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.sp
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(5, 7, 9, 11).forEach { count ->
              val isSelected = config.visibleIconsCount == count
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .background(
                    if (isSelected) CyberSettingsPalette.Accent
                    else CyberSettingsPalette.Background
                  )
                  .border(
                    width = 0.8.dp,
                    color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.Border,
                    shape = CircleShape
                  )
                  .clickable {
                    repository.updateConfig { it.copy(visibleIconsCount = count) }
                    feedbackManager.performHaptic(EdgePanelFeedbackManager.HapticType.TOGGLE, config, haptic)
                  },
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = count.toString(),
                  color = if (isSelected) Color.Black else CyberSettingsPalette.TextPrimary,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 12.sp
                )
              }
            }
          }
        }

        CyberSettingsDivider(insetStart = false)

        CyberSettingsSliderRow(
          title = "Arc Radius / আর্কের ব্যাসার্ধ",
          valueLabel = "${config.arcRadiusDp} dp",
          value = config.arcRadiusDp.toFloat(),
          onValueChange = { newRadius ->
            repository.updateConfig { it.copy(arcRadiusDp = newRadius.toInt()) }
          },
          valueRange = 140f..220f,
          steps = 15
        )

        CyberSettingsDivider(insetStart = false)

        CyberSettingsSwitchRow(
          icon = Icons.Default.TextFields,
          title = "Show App Names on Arc",
          subtitle = "আর্ক আইকনের পাশে নাম দেখানো",
          checked = config.showAppNamesOnArc,
          onCheckedChange = { isChecked ->
            repository.updateConfig { it.copy(showAppNamesOnArc = isChecked) }
          }
        )
      }

      // 4. Right Alphabet Index Rail Style
      CyberSettingsSectionLabel("Alphabet Index Rail Style")

      CyberSettingsGroup {
        val railStyles = AlphabetRailStyle.values()
        railStyles.forEachIndexed { index, style ->
          val isSelected = config.alphabetRailStyle == style
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                repository.updateConfig { it.copy(alphabetRailStyle = style) }
                feedbackManager.playSound(EdgePanelFeedbackManager.SoundType.TOGGLE_ACTION, config, scope)
                feedbackManager.performHaptic(EdgePanelFeedbackManager.HapticType.TOGGLE, config, haptic)
              }
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = style.label,
                  color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                  fontWeight = FontWeight.Medium,
                  fontSize = 13.5.sp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = style.banglaLabel,
                  color = CyberSettingsPalette.TextSecondary,
                  fontSize = 11.sp
                )
              }
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = style.description,
                color = CyberSettingsPalette.TextMuted,
                fontSize = 11.sp
              )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                  if (isSelected) CyberSettingsPalette.AccentSubtle
                  else CyberSettingsPalette.Background
                )
                .border(
                  width = 0.8.dp,
                  color = if (isSelected) CyberSettingsPalette.AccentBorder else CyberSettingsPalette.Border,
                  shape = RoundedCornerShape(8.dp)
                ),
              contentAlignment = Alignment.Center
            ) {
              when (style) {
                AlphabetRailStyle.BOLD_INDUSTRIAL -> {
                  Text(
                    text = "# A B",
                    color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                  )
                }
                AlphabetRailStyle.LINE_ICONS -> {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                      modifier = Modifier
                        .size(3.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextSecondary)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                      text = "A•B",
                      color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextSecondary,
                      fontSize = 10.sp,
                      fontFamily = FontFamily.SansSerif
                    )
                  }
                }
                AlphabetRailStyle.CYBER_GLOW -> {
                  Text(
                    text = "⚡A",
                    color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                  )
                }
                AlphabetRailStyle.FUTURISTIC_TECH -> {
                  Text(
                    text = "[A]",
                    color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextSecondary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                  )
                }
              }
            }
          }
          if (index < railStyles.lastIndex) {
            CyberSettingsDivider(insetStart = false)
          }
        }
      }

      // 5. Animation Dynamics & Audio Effects
      CyberSettingsSectionLabel("Animation & Feedback")

      CyberSettingsGroup {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = "Animation Speed / গতি",
            color = CyberSettingsPalette.TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium
          )
          Spacer(modifier = Modifier.height(8.dp))

          val speeds = EdgeAnimationSpeed.values().toList()
          CyberSettingsSegmentedBar(
            options = speeds.map { it.label.substringBefore(" (") to it.banglaLabel },
            selectedIndex = speeds.indexOf(config.animationSpeed).coerceAtLeast(0),
            onSelect = { idx ->
              repository.updateConfig { it.copy(animationSpeed = speeds[idx]) }
              feedbackManager.performHaptic(EdgePanelFeedbackManager.HapticType.TOGGLE, config, haptic)
            }
          )
        }

        CyberSettingsDivider(insetStart = false)

        CyberSettingsSwitchRow(
          icon = Icons.AutoMirrored.Filled.VolumeUp,
          title = "Animation Sound",
          subtitle = if (config.soundEnabled) "অনুকূল সাইবার অডিও সক্রিয়" else "শব্দ বন্ধ",
          checked = config.soundEnabled,
          onCheckedChange = { isChecked ->
            repository.updateConfig { it.copy(soundEnabled = isChecked) }
            if (isChecked) {
              feedbackManager.playSound(EdgePanelFeedbackManager.SoundType.TOGGLE_ACTION, config.copy(soundEnabled = true), scope)
            }
          }
        )

        if (config.soundEnabled) {
          CyberSettingsDivider(insetStart = false)
          CyberSettingsSliderRow(
            title = "Volume / ভলিউম",
            valueLabel = "${(config.soundVolume * 100).toInt()}%",
            value = config.soundVolume,
            onValueChange = { newVol ->
              repository.updateConfig { it.copy(soundVolume = newVol) }
            },
            valueRange = 0.0f..1.0f
          )

          CyberSettingsDivider(insetStart = false)

          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = "Edge Sound Style / সাউন্ড ইফেক্ট",
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            val soundStyles = EdgeSoundStyle.values()
            soundStyles.forEachIndexed { idx, sStyle ->
              val isSelected = config.soundStyle == sStyle
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .background(if (isSelected) CyberSettingsPalette.AccentSubtle else Color.Transparent)
                  .clickable {
                    repository.updateConfig { it.copy(soundStyle = sStyle) }
                    feedbackManager.playSound(
                      EdgePanelFeedbackManager.SoundType.PANEL_OPEN,
                      config.copy(soundEnabled = true, soundStyle = sStyle),
                      scope,
                      forcePreview = true
                    )
                  }
                  .padding(horizontal = 10.dp, vertical = 9.dp)
                  .testTag("edge_sound_style_${sStyle.name}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${sStyle.label} • ${sStyle.banglaLabel}",
                    color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                  )
                  Text(
                    text = sStyle.description,
                    color = CyberSettingsPalette.TextSecondary,
                    fontSize = 10.5.sp
                  )
                }
                if (isSelected) {
                  Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = CyberSettingsPalette.Accent,
                    modifier = Modifier.size(16.dp)
                  )
                }
              }
              if (idx < soundStyles.lastIndex) {
                Spacer(modifier = Modifier.height(4.dp))
              }
            }
          }
        }

        CyberSettingsDivider(insetStart = false)

        CyberSettingsSwitchRow(
          icon = Icons.Default.Vibration,
          title = "Haptic Vibration Feedback",
          subtitle = if (config.hapticEnabled) "হ্যাপটিক কম্পন চালু" else "কম্পন বন্ধ",
          checked = config.hapticEnabled,
          onCheckedChange = { isChecked ->
            repository.updateConfig { it.copy(hapticEnabled = isChecked) }
            if (isChecked) {
              feedbackManager.performHaptic(EdgePanelFeedbackManager.HapticType.BUTTON_PRESS, config.copy(hapticEnabled = true), haptic)
            }
          }
        )
      }

      // 6. Themes & Visual Presets
      CyberSettingsSectionLabel("Panel Color Theme")

      CyberSettingsGroup {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          EdgePanelTheme.values().forEach { th ->
            val isSelected = config.theme == th
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(
                  if (isSelected) CyberSettingsPalette.AccentSubtle
                  else CyberSettingsPalette.Background
                )
                .border(
                  width = 0.8.dp,
                  color = if (isSelected) CyberSettingsPalette.AccentBorder else CyberSettingsPalette.Border,
                  shape = RoundedCornerShape(10.dp)
                )
                .clickable {
                  repository.updateConfig { it.copy(theme = th) }
                  feedbackManager.playSound(EdgePanelFeedbackManager.SoundType.TOGGLE_ACTION, config, scope)
                  feedbackManager.performHaptic(EdgePanelFeedbackManager.HapticType.TOGGLE, config, haptic)
                }
                .padding(vertical = 10.dp),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                  modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(th.primaryColor)
                    .border(0.6.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = th.label.substringBefore(" "),
                  color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                  fontSize = 11.sp,
                  fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                )
              }
            }
          }
        }
      }

      // 7. Reset to defaults
      OutlinedButton(
        onClick = {
          repository.resetToDefaults()
          feedbackManager.playSound(EdgePanelFeedbackManager.SoundType.TOGGLE_ACTION, config, scope)
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, CyberSettingsPalette.Danger.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = CyberSettingsPalette.Surface,
          contentColor = CyberSettingsPalette.Danger
        )
      ) {
        Icon(imageVector = Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Reset to Default Settings (পুনরায় সেট করুন)",
          fontWeight = FontWeight.SemiBold,
          fontSize = 12.sp
        )
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
