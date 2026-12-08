package com.cyberos.nexuslauncher.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cyberos.nexuslauncher.hud.HackerSoundSynthesizer
import com.cyberos.nexuslauncher.hud.OrbitRingZoomTransition
import com.cyberos.nexuslauncher.hud.drawHackerAnimationNo1
import com.cyberos.nexuslauncher.ui.theme.ColorUtils
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val PRESET_HACKER_COLORS = listOf(
  NeonCyan to "Cyan",
  MatrixGreen to "Green",
  ElectricBlue to "Blue",
  NeonMagenta to "Magenta",
  WarningAmber to "Amber",
  Color.White to "White"
)

/**
 * Clean, minimal CyberOS Hacker Animation configuration page.
 * Preserves Animation No. 1 as the preferred primary style and connects every control
 * directly to LauncherSettingsRepository.
 */
@Composable
fun HackerAnimationSettingsSection(
  settingsRepo: LauncherSettingsRepository,
  modifier: Modifier = Modifier
) {
  val settings by settingsRepo.settings.collectAsState()
  val haptic = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current

  var isLivePreviewOpen by remember { mutableStateOf(false) }
  var showColorPicker by remember { mutableStateOf(false) }
  var hexInputText by remember(settings.hackerPrimaryColor) {
    mutableStateOf(ColorUtils.colorToHex(settings.hackerPrimaryColor))
  }
  var hexInputError by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. MASTER PROTOCOL & TRANSITION SWITCHES
    CyberSettingsSectionLabel("Animation Protocol")

    CyberSettingsGroup {
      CyberSettingsSwitchRow(
        icon = Icons.Default.Security,
        title = "Hacker Animations",
        subtitle = "Cyber-hacker transitions using thin cyan lines & digital particles",
        checked = settings.hackerAnimEnabled,
        onCheckedChange = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          settingsRepo.updateHackerAnimEnabled(it)
        }
      )

      CyberSettingsDivider(insetStart = true)

      CyberSettingsSwitchRow(
        icon = Icons.Default.Refresh,
        title = "Orbit Ring Zoom-Out Transition",
        subtitle = "Contract, scan & zoom-in when switching Orbit Ring layouts",
        checked = settings.orbitZoomTransitionEnabled,
        onCheckedChange = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          settingsRepo.updateOrbitZoomTransitionEnabled(it)
        }
      )
    }

    OutlinedButton(
      onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isLivePreviewOpen = true
      },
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
        text = "Preview Selected Animation",
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold
      )
    }

    // 2. ANIMATION STYLE (Animation No. 1 Preferred)
    CyberSettingsSectionLabel("Animation Style")

    CyberSettingsGroup {
      HackerAnimationStyle.values().forEachIndexed { index, style ->
        val isSelected = settings.hackerAnimationStyle == style
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              settingsRepo.updateHackerAnimationStyle(style)
            }
            .padding(horizontal = 16.dp, vertical = 13.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = style.label,
                color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
              )
              if (style == HackerAnimationStyle.ANIMATION_1) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "DEFAULT",
                  color = CyberSettingsPalette.Accent,
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  fontFamily = FontFamily.Monospace
                )
              }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = style.description,
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.5.sp,
              lineHeight = 15.sp
            )
          }

          Spacer(modifier = Modifier.width(12.dp))

          Icon(
            imageVector = if (isSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
            contentDescription = if (isSelected) "Selected" else null,
            tint = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextMuted,
            modifier = Modifier.size(18.dp)
          )
        }
        if (index < HackerAnimationStyle.values().lastIndex) {
          CyberSettingsDivider(insetStart = false)
        }
      }
    }

    // 3. TIMING & PARTICLE INTENSITY
    CyberSettingsSectionLabel("Speed & Intensity")

    CyberSettingsGroup {
      Column(modifier = Modifier.padding(16.dp)) {
        Text(
          text = "Animation Speed",
          color = CyberSettingsPalette.TextPrimary,
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium
        )
        Text(
          text = "Controls transition duration",
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 11.5.sp
        )
        Spacer(modifier = Modifier.height(10.dp))

        val speeds = HackerAnimSpeed.values().toList()
        CyberSettingsSegmentedBar(
          options = speeds.map { it.label to "${it.durationMs}ms" },
          selectedIndex = speeds.indexOf(settings.hackerAnimSpeed).coerceAtLeast(0),
          onSelect = { idx ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            settingsRepo.updateHackerAnimSpeed(speeds[idx])
          }
        )
      }

      CyberSettingsDivider(insetStart = false)

      Column(modifier = Modifier.padding(16.dp)) {
        Text(
          text = "Animation Intensity",
          color = CyberSettingsPalette.TextPrimary,
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium
        )
        Text(
          text = "Particle count, line opacity & stroke density",
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 11.5.sp
        )
        Spacer(modifier = Modifier.height(10.dp))

        val intensities = HackerAnimIntensity.values().toList()
        CyberSettingsSegmentedBar(
          options = intensities.map { it.label to "${it.particleCount} pts" },
          selectedIndex = intensities.indexOf(settings.hackerAnimIntensity).coerceAtLeast(0),
          onSelect = { idx ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            settingsRepo.updateHackerAnimIntensity(intensities[idx])
          }
        )
      }
    }

    // 4. ACCENT COLOR & GLOW LEVEL
    CyberSettingsSectionLabel("Color & Radiance")

    CyberSettingsGroup {
      Column(modifier = Modifier.padding(16.dp)) {
        Text(
          text = "Primary Animation Color",
          color = CyberSettingsPalette.TextPrimary,
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium
        )
        Text(
          text = "Cyan is the default CyberOS hacker accent",
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 11.5.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          items(PRESET_HACKER_COLORS) { pair ->
            val color = pair.first
            val name = pair.second
            val isSelected = settings.hackerPrimaryColor == color
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                settingsRepo.updateHackerPrimaryColor(color)
              }
            ) {
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .background(color)
                  .border(
                    width = if (isSelected) 2.dp else 0.8.dp,
                    color = if (isSelected) Color.White else CyberSettingsPalette.Border,
                    shape = CircleShape
                  ),
                contentAlignment = Alignment.Center
              ) {
                if (isSelected) {
                  Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected $name",
                    tint = if (color == Color.White) Color.Black else Color.Black,
                    modifier = Modifier.size(16.dp)
                  )
                }
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = name,
                color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextSecondary,
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Colorize,
              contentDescription = null,
              tint = CyberSettingsPalette.IconDefault,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Hex: #${ColorUtils.colorToHex(settings.hackerPrimaryColor)}",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 12.sp,
              fontFamily = FontFamily.Monospace
            )
          }

          Text(
            text = if (showColorPicker) "Hide" else "Custom Hex",
            color = CyberSettingsPalette.Accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
              .clickable { showColorPicker = !showColorPicker }
              .padding(4.dp)
          )
        }

        if (showColorPicker) {
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedTextField(
              value = hexInputText,
              onValueChange = {
                val cleaned = it.trim().removePrefix("#").take(6).uppercase()
                hexInputText = cleaned
                hexInputError = false
              },
              modifier = Modifier.weight(1f),
              singleLine = true,
              placeholder = { Text("00F0FF", color = CyberSettingsPalette.TextMuted, fontSize = 12.sp) },
              isError = hexInputError,
              prefix = { Text("#", color = CyberSettingsPalette.Accent, fontWeight = FontWeight.Bold) },
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyberSettingsPalette.Accent,
                unfocusedBorderColor = CyberSettingsPalette.Border,
                focusedTextColor = CyberSettingsPalette.TextPrimary,
                unfocusedTextColor = CyberSettingsPalette.TextPrimary
              ),
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
              keyboardActions = KeyboardActions(onDone = {
                focusManager.clearFocus()
                try {
                  val parsed = Color(android.graphics.Color.parseColor("#$hexInputText"))
                  settingsRepo.updateHackerPrimaryColor(parsed)
                } catch (_: Exception) {
                  hexInputError = true
                }
              })
            )

            OutlinedButton(
              onClick = {
                focusManager.clearFocus()
                try {
                  val parsed = Color(android.graphics.Color.parseColor("#$hexInputText"))
                  settingsRepo.updateHackerPrimaryColor(parsed)
                } catch (_: Exception) {
                  hexInputError = true
                }
              },
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = CyberSettingsPalette.AccentSubtle,
                contentColor = CyberSettingsPalette.Accent
              ),
              border = BorderStroke(0.8.dp, CyberSettingsPalette.AccentBorder)
            ) {
              Text("Apply", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }

      CyberSettingsDivider(insetStart = false)

      Column(modifier = Modifier.padding(16.dp)) {
        Text(
          text = "Animation Glow Intensity",
          color = CyberSettingsPalette.TextPrimary,
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium
        )
        Text(
          text = "Adjust radiance from minimal crisp lines to moderate aura",
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 11.5.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        val glows = HackerGlowIntensity.values().toList()
        CyberSettingsSegmentedBar(
          options = glows.map { it.label to null },
          selectedIndex = glows.indexOf(settings.hackerGlowIntensity).coerceAtLeast(0),
          onSelect = { idx ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            settingsRepo.updateHackerGlowIntensity(glows[idx])
          }
        )
      }
    }
  }

  if (isLivePreviewOpen) {
    HackerAnimationLivePreviewDialog(
      settings = settings,
      onClose = { isLivePreviewOpen = false }
    )
  }
}

/**
 * Interactive Fullscreen Live Preview of Hacker Animation No. 1 and Orbit Zoom Transition.
 */
@Composable
private fun HackerAnimationLivePreviewDialog(
  settings: LauncherPreferences,
  onClose: () -> Unit
) {
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  var previewMode by remember { mutableStateOf(0) } // 0 = Full Hacker Scan, 1 = Orbit Zoom Transition
  var orbitPreviewState by remember { mutableStateOf("SYSTEM_HUD") }
  var animProgress by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(settings.hackerAnimSpeed, previewMode) {
    if (previewMode == 0) {
      val duration = settings.hackerAnimSpeed.durationMs
      while (true) {
        val startTime = System.currentTimeMillis()
        while (true) {
          val elapsed = System.currentTimeMillis() - startTime
          animProgress = (elapsed.toFloat() / duration).coerceIn(0f, 1f)
          if (animProgress >= 1f) break
          delay(16)
        }
        delay(180)
      }
    }
  }

  Dialog(
    onDismissRequest = onClose,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(CyberBlack.copy(alpha = 0.96f))
    ) {
      if (previewMode == 0) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawHackerAnimationNo1(
            progress = animProgress,
            primaryColor = settings.hackerPrimaryColor,
            intensity = settings.hackerAnimIntensity,
            glowIntensity = settings.hackerGlowIntensity
          )
        }
      } else {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center
        ) {
          OrbitRingZoomTransition(
            targetState = orbitPreviewState,
            settings = settings,
            ringDiameter = 300.dp
          ) { state ->
            Box(
              modifier = Modifier
                .size(300.dp)
                .clip(CircleShape)
                .background(CyberSettingsPalette.Surface)
                .border(1.2.dp, settings.hackerPrimaryColor.copy(alpha = 0.7f), CircleShape),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = if (state == "SYSTEM_HUD") Icons.Default.Tune else Icons.Default.Speed,
                  contentDescription = null,
                  tint = settings.hackerPrimaryColor,
                  modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = if (state == "SYSTEM_HUD") "ORBIT // SYSTEM" else "ORBIT // APPS",
                  color = CyberSettingsPalette.TextPrimary,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  fontFamily = FontFamily.Monospace
                )
                Text(
                  text = "Tap button below to trigger transition",
                  color = CyberSettingsPalette.TextSecondary,
                  fontSize = 10.sp
                )
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.TopCenter)
          .padding(top = 40.dp, start = 20.dp, end = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = if (previewMode == 0) "Animation No. 1 Preview" else "Orbit Zoom Transition Preview",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
          )
          Text(
            text = "Live render",
            color = CyberSettingsPalette.TextSecondary,
            fontSize = 11.sp
          )
        }

        IconButton(
          onClick = onClose,
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(CyberSettingsPalette.Surface)
            .border(0.8.dp, CyberSettingsPalette.Border, CircleShape)
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close Preview",
            tint = Color.White,
            modifier = Modifier.size(18.dp)
          )
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.BottomCenter)
          .padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        CyberSettingsSegmentedBar(
          options = listOf("Hacker Scan" to null, "Orbit Zoom-Out" to null),
          selectedIndex = previewMode,
          onSelect = { previewMode = it }
        )

        if (previewMode == 1) {
          Button(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              orbitPreviewState = if (orbitPreviewState == "SYSTEM_HUD") "APPS_RING" else "SYSTEM_HUD"
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = CyberSettingsPalette.Accent,
              contentColor = Color.Black
            )
          ) {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = null,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Trigger Orbit Zoom Transition",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        } else {
          OutlinedButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              scope.launch {
                HackerSoundSynthesizer.playOrbitTransitionSound()
              }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = CyberSettingsPalette.AccentSubtle,
              contentColor = CyberSettingsPalette.Accent
            ),
            border = BorderStroke(0.8.dp, CyberSettingsPalette.AccentBorder)
          ) {
            Text(
              text = "Replay Audio Synthesis Chime",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
      }
    }
  }
}
