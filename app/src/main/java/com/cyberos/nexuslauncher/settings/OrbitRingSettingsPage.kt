package com.cyberos.nexuslauncher.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShortText
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Flare
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.ColorUtils
import com.cyberos.nexuslauncher.ui.theme.CyberColorPickerDialog
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.NeonPurple
import com.cyberos.nexuslauncher.ui.theme.ThemeColorSlot
import com.cyberos.nexuslauncher.ui.theme.WarningAmber
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrbitRingSettingsPage(
  settingsRepo: LauncherSettingsRepository,
  modifier: Modifier = Modifier
) {
  val theme = LauncherTheme.colors
  val settings by settingsRepo.settings.collectAsState()
  val activeColor = theme.primary
  val haptic = LocalHapticFeedback.current

  val surroundEffect = settings.surroundEffectEnabled
  val surroundStyle = settings.surroundEffectStyle
  val surroundMotion = settings.surroundMotionMode
  val surroundColorMode = settings.surroundColorMode
  val surroundCustomColor = settings.surroundCustomColor

  val effectiveSurroundColor = when (surroundColorMode) {
    OrbitSurroundColorMode.CUSTOM -> surroundCustomColor
    OrbitSurroundColorMode.MATCH_THEME -> activeColor
    OrbitSurroundColorMode.MATCH_FONT -> theme.textColor
    OrbitSurroundColorMode.CYBER_SPECTRUM -> NeonCyan
  }

  var showSurroundColorPicker by remember { mutableStateOf(false) }
  var surroundHexInputText by remember(surroundCustomColor) {
    mutableStateOf(ColorUtils.colorToHex(surroundCustomColor))
  }
  var surroundHexInputError by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. LIVE RING SIMULATION PREVIEW
    CyberSettingsSectionLabel("Live Ring Simulation")

    CyberSettingsGroup {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Geometry & Motion Preview",
            color = CyberSettingsPalette.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
          )
          Text(
            text = "${(settings.ringScale * 100).roundToInt()}% SCALE",
            color = CyberSettingsPalette.Accent,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        val infiniteTransition = rememberInfiniteTransition(label = "ring_preview_anim")
        val rotationAngle by infiniteTransition.animateFloat(
          initialValue = 0f,
          targetValue = 360f,
          animationSpec = infiniteRepeatable(
            animation = tween(
              durationMillis = when (settings.animationSpeed) {
                OrbitAnimationSpeed.SLOW -> 8000
                OrbitAnimationSpeed.DEFAULT -> 5000
                OrbitAnimationSpeed.FAST -> 2500
                OrbitAnimationSpeed.STATIC -> 1000000
              },
              easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
          ),
          label = "ring_preview_rotation"
        )

        Box(
          modifier = Modifier
            .size(134.dp)
            .clip(CircleShape)
            .background(CyberSettingsPalette.Background)
            .border(0.8.dp, CyberSettingsPalette.Border, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Canvas(modifier = Modifier.size(120.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = (size.width / 2.85f) * (settings.ringScale / 1.0f).coerceIn(0.75f, 1.35f)
            val outerRingRadius = (baseRadius * 1.26f).coerceAtMost(size.minDimension * 0.48f)

            if (settings.surroundEffectEnabled) {
              val isLive = settings.surroundMotionMode == OrbitSurroundMotionMode.LIVE
              val simColor = effectiveSurroundColor
              val simOuterRadius = baseRadius * 1.18f

              drawCircle(
                color = simColor.copy(alpha = if (isLive) 0.55f else 0.35f),
                radius = simOuterRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
              )
              if (settings.surroundEffectStyle == OrbitSurroundEffectStyle.CHROMA_SWEEP) {
                drawCircle(
                  brush = Brush.sweepGradient(listOf(simColor, MatrixGreen, ElectricBlue, simColor)),
                  radius = simOuterRadius,
                  center = center,
                  style = Stroke(width = 2.2.dp.toPx())
                )
              }
              drawCircle(
                color = activeColor.copy(alpha = 0.35f),
                radius = baseRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
              )
            } else {
              val arcTopLeft = Offset(center.x - outerRingRadius, center.y - outerRingRadius)
              val arcSize = androidx.compose.ui.geometry.Size(outerRingRadius * 2f, outerRingRadius * 2f)
              val previewStroke = Stroke(width = 0.9.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
              val previewColor = Color.White.copy(alpha = 0.45f)
              drawArc(
                color = previewColor,
                startAngle = 202f,
                sweepAngle = 136f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = previewStroke
              )
              drawArc(
                color = previewColor,
                startAngle = 22f,
                sweepAngle = 136f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = previewStroke
              )
            }

            val nodeCount = 6
            val nodeRadius = 5.dp.toPx() * settings.appIconScale
            for (i in 0 until nodeCount) {
              val angleDeg = rotationAngle + (i * (360f / nodeCount))
              val angleRad = Math.toRadians(angleDeg.toDouble())
              val nx = center.x + (baseRadius * cos(angleRad)).toFloat()
              val ny = center.y + (baseRadius * sin(angleRad)).toFloat()

              val nodeColor = when (settings.orbitIconColorMode) {
                OrbitIconColorMode.CUSTOM -> settings.orbitIconNeonColor
                OrbitIconColorMode.MATCH_FONT -> theme.textColor
                OrbitIconColorMode.MATCH_THEME -> activeColor
                OrbitIconColorMode.RAINBOW_CYBER -> if (i % 2 == 0) activeColor else theme.secondary
                OrbitIconColorMode.CLEAN_WHITE -> Color.White
              }

              drawCircle(
                color = nodeColor,
                radius = nodeRadius,
                center = Offset(nx, ny)
              )

              if (settings.showOrbitAppNames) {
                val barHalfW = (nodeRadius * 1.15f).coerceAtLeast(4.dp.toPx())
                val barY = ny + nodeRadius + 2.5.dp.toPx()
                drawLine(
                  color = theme.textColor.copy(alpha = 0.78f),
                  start = Offset(nx - barHalfW, barY),
                  end = Offset(nx + barHalfW, barY),
                  strokeWidth = 1.6.dp.toPx()
                )
              }
            }

            drawCircle(
              color = activeColor.copy(alpha = 0.2f),
              radius = 12.dp.toPx(),
              center = center
            )
            drawCircle(
              color = activeColor,
              radius = 4.dp.toPx(),
              center = center
            )
          }
        }
      }
    }

    // 2. SURROUNDING LIVE / STATIC COLOR EFFECT
    CyberSettingsSectionLabel("Surrounding Aura Effect")

    CyberSettingsGroup(modifier = Modifier.testTag("surround_effect_card")) {
      CyberSettingsSwitchRow(
        icon = Icons.Default.Flare,
        title = "Surrounding Color Effect",
        subtitle = if (surroundEffect) "Active: Surround aura around orbit ring (চারপাশের ইফেক্ট)" else "Disabled: Orbit outer aura hidden",
        checked = surroundEffect,
        onCheckedChange = { isChecked ->
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          settingsRepo.updateSurroundEffectEnabled(isChecked)
        },
        modifier = Modifier.testTag("surround_effect_switch")
      )

      AnimatedVisibility(visible = surroundEffect) {
        Column(modifier = Modifier.fillMaxWidth()) {
          CyberSettingsDivider(insetStart = false)

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            // A. Motion Mode
            Column {
              Text(
                text = "Motion Mode (লাইভ বনাম স্থির)",
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
              )
              Spacer(modifier = Modifier.height(8.dp))
              val modes = OrbitSurroundMotionMode.values().toList()
              CyberSettingsSegmentedBar(
                options = modes.map { it.label to it.banglaLabel },
                selectedIndex = modes.indexOf(surroundMotion).coerceAtLeast(0),
                onSelect = { idx ->
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  settingsRepo.updateSurroundMotionMode(modes[idx])
                }
              )
            }

            // B. Effect Design & Pattern
            Column {
              Text(
                text = "Effect Design & Pattern (ডিজাইন নির্বাচন)",
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
              )
              Spacer(modifier = Modifier.height(8.dp))

              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OrbitSurroundEffectStyle.entries.chunked(2).forEach { rowStyles ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    rowStyles.forEach { styleOpt ->
                      val isSelected = surroundStyle == styleOpt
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
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            settingsRepo.updateSurroundEffectStyle(styleOpt)
                          }
                          .padding(horizontal = 10.dp, vertical = 9.dp)
                      ) {
                        Column {
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                          ) {
                            Text(
                              text = styleOpt.label,
                              color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                              fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                              fontSize = 11.sp,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                              modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                              Spacer(modifier = Modifier.width(4.dp))
                              Icon(
                                imageVector = Icons.Default.RadioButtonChecked,
                                contentDescription = "Selected",
                                tint = CyberSettingsPalette.Accent,
                                modifier = Modifier.size(13.dp)
                              )
                            }
                          }
                          Text(
                            text = styleOpt.banglaLabel,
                            color = if (isSelected) CyberSettingsPalette.Accent.copy(alpha = 0.85f) else CyberSettingsPalette.TextSecondary,
                            fontSize = 9.sp,
                            maxLines = 1
                          )
                          Spacer(modifier = Modifier.height(2.dp))
                          Text(
                            text = styleOpt.description,
                            color = CyberSettingsPalette.TextMuted,
                            fontSize = 9.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 12.sp
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            // C. Color Mode & Swatches
            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Surround Color Mode (রঙের মোড)",
                  color = CyberSettingsPalette.TextSecondary,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium
                )

                OutlinedButton(
                  onClick = { showSurroundColorPicker = true },
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CyberSettingsPalette.AccentSubtle,
                    contentColor = CyberSettingsPalette.Accent
                  ),
                  border = BorderStroke(0.8.dp, CyberSettingsPalette.AccentBorder),
                  modifier = Modifier
                    .height(30.dp)
                    .testTag("open_surround_color_picker_button")
                ) {
                  Icon(
                    imageVector = Icons.Default.ColorLens,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp)
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                  Text(
                    text = "Picker",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                  )
                }
              }

              Spacer(modifier = Modifier.height(8.dp))

              val colorModes = OrbitSurroundColorMode.values().toList()
              CyberSettingsSegmentedBar(
                options = colorModes.map { it.label to it.banglaLabel },
                selectedIndex = colorModes.indexOf(surroundColorMode).coerceAtLeast(0),
                onSelect = { idx ->
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  settingsRepo.updateSurroundColorMode(colorModes[idx])
                }
              )

              Spacer(modifier = Modifier.height(10.dp))

              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                val surroundPresets = listOf(
                  Pair("Cyan", NeonCyan),
                  Pair("Green", MatrixGreen),
                  Pair("Blue", ElectricBlue),
                  Pair("Magenta", NeonMagenta),
                  Pair("Amber", WarningAmber),
                  Pair("Crimson", Color(0xFFFF1744)),
                  Pair("Orange", Color(0xFFFF6D00)),
                  Pair("Purple", NeonPurple),
                  Pair("White", Color(0xFFFFFFFF)),
                  Pair("Lime", Color(0xFFCCFF00))
                )

                surroundPresets.forEach { (name, color) ->
                  val isCurrent = surroundColorMode == OrbitSurroundColorMode.CUSTOM && surroundCustomColor == color
                  Row(
                    modifier = Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .background(
                        if (isCurrent) CyberSettingsPalette.AccentSubtle
                        else CyberSettingsPalette.Background
                      )
                      .border(
                        width = 0.8.dp,
                        color = if (isCurrent) CyberSettingsPalette.AccentBorder else CyberSettingsPalette.Border,
                        shape = RoundedCornerShape(8.dp)
                      )
                      .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        settingsRepo.updateSurroundCustomColor(color)
                        surroundHexInputText = ColorUtils.colorToHex(color)
                      }
                      .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Box(
                      modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(0.6.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = name,
                      color = if (isCurrent) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                      fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                      fontSize = 11.sp
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(10.dp))

              // Hex Input
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(CyberSettingsPalette.Background)
                  .border(0.8.dp, CyberSettingsPalette.Border, RoundedCornerShape(10.dp))
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                  Box(
                    modifier = Modifier
                      .size(18.dp)
                      .clip(CircleShape)
                      .background(effectiveSurroundColor)
                      .border(0.8.dp, CyberSettingsPalette.Border, CircleShape)
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column {
                    Text(
                      text = "Surround Hex Code",
                      color = CyberSettingsPalette.TextSecondary,
                      fontSize = 9.5.sp
                    )
                    BasicTextField(
                      value = surroundHexInputText,
                      onValueChange = { input ->
                        surroundHexInputText = input
                        surroundHexInputError = false
                      },
                      textStyle = TextStyle(
                        color = CyberSettingsPalette.TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                      ),
                      cursorBrush = SolidColor(CyberSettingsPalette.Accent),
                      singleLine = true,
                      modifier = Modifier
                        .fillMaxWidth()
                        .testTag("surround_hex_color_input")
                    )
                  }
                }

                OutlinedButton(
                  onClick = {
                    val parsed = ColorUtils.hexToColor(surroundHexInputText, Color.Unspecified)
                    if (parsed != Color.Unspecified) {
                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      settingsRepo.updateSurroundCustomColor(parsed)
                      surroundHexInputError = false
                    } else {
                      surroundHexInputError = true
                    }
                  },
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(0.8.dp, CyberSettingsPalette.Border),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberSettingsPalette.Accent),
                  modifier = Modifier.testTag("apply_surround_hex_button")
                ) {
                  Text("Apply", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
              }

              if (surroundHexInputError) {
                Text(
                  text = "Invalid hex format. Use #RRGGBB (e.g. #00F5FF)",
                  color = CyberSettingsPalette.Danger,
                  fontSize = 10.sp,
                  modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
              }

              Spacer(modifier = Modifier.height(10.dp))

              // Quick Actions
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                OutlinedButton(
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    settingsRepo.updateSurroundColorMode(OrbitSurroundColorMode.MATCH_FONT)
                    surroundHexInputText = ColorUtils.colorToHex(theme.textColor)
                  },
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(0.8.dp, CyberSettingsPalette.Border),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberSettingsPalette.TextPrimary),
                  contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                  modifier = Modifier.weight(1f)
                ) {
                  Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(13.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Sync Font", fontSize = 10.5.sp, maxLines = 1)
                }

                OutlinedButton(
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    settingsRepo.updateSurroundColorMode(OrbitSurroundColorMode.MATCH_THEME)
                    surroundHexInputText = ColorUtils.colorToHex(activeColor)
                  },
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(0.8.dp, CyberSettingsPalette.Border),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberSettingsPalette.TextPrimary),
                  contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                  modifier = Modifier.weight(1f)
                ) {
                  Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(13.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Theme", fontSize = 10.5.sp, maxLines = 1)
                }

                OutlinedButton(
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    settingsRepo.updateSurroundCustomColor(NeonCyan)
                    settingsRepo.updateSurroundEffectStyle(OrbitSurroundEffectStyle.CHROMA_SWEEP)
                    settingsRepo.updateSurroundMotionMode(OrbitSurroundMotionMode.LIVE)
                    surroundHexInputText = ColorUtils.colorToHex(NeonCyan)
                  },
                  shape = RoundedCornerShape(8.dp),
                  border = BorderStroke(0.8.dp, CyberSettingsPalette.Border),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberSettingsPalette.TextSecondary),
                  contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                  modifier = Modifier.weight(1f)
                ) {
                  Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(13.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("Default", fontSize = 10.5.sp, maxLines = 1)
                }
              }
            }
          }
        }
      }
    }

    // 3. ORBIT GEOMETRY & ICON SCALE
    CyberSettingsSectionLabel("Ring Geometry & Scale")

    CyberSettingsGroup {
      CyberSettingsSliderRow(
        title = "Orbit Ring Diameter",
        subtitle = "অরবিট রিং বড় বা ছোট করুন (Adjust ring size)",
        valueLabel = "${(settings.ringScale * 100).roundToInt()}%",
        value = settings.ringScale,
        onValueChange = { settingsRepo.updateRingScale(it) },
        valueRange = 0.75f..1.45f,
        steps = 13,
        modifier = Modifier
          .testTag("orbit_ring_size_slider")
          .semantics { contentDescription = "Orbit Ring Size Slider" }
      )

      CyberSettingsDivider(insetStart = false)

      CyberSettingsSliderRow(
        title = "Orbit Ring Apps Size",
        subtitle = "অরবিট রিংয়ের অ্যাপ আইকন বড় বা ছোট করুন",
        valueLabel = "${(settings.appIconScale * 100).roundToInt()}%",
        value = settings.appIconScale,
        onValueChange = { settingsRepo.updateAppIconScale(it) },
        valueRange = 0.60f..1.65f,
        steps = 20,
        modifier = Modifier
          .testTag("orbit_app_icon_size_slider")
          .semantics { contentDescription = "Orbit App Icon Size Slider" }
      )

      CyberSettingsDivider(insetStart = false)

      CyberSettingsSwitchRow(
        icon = Icons.AutoMirrored.Filled.ShortText,
        title = "Show App Names Below Icons",
        subtitle = if (settings.showOrbitAppNames) {
          "অরবিট রিংয়ে অ্যাপের নিচে নাম দেখানো হচ্ছে (ON)"
        } else {
          "অরবিট রিংয়ে অ্যাপের নাম লুকানো আছে (OFF)"
        },
        checked = settings.showOrbitAppNames,
        onCheckedChange = { isChecked ->
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          settingsRepo.updateShowOrbitAppNames(isChecked)
        },
        modifier = Modifier.testTag("orbit_show_app_names_switch")
      )
    }

    // 4. KINETIC ROTATION SPEED
    CyberSettingsSectionLabel("Kinetic Rotation Speed")

    CyberSettingsGroup {
      val speeds = OrbitAnimationSpeed.values()
      speeds.forEachIndexed { index, speed ->
        val isSelected = settings.animationSpeed == speed
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              settingsRepo.updateAnimationSpeed(speed)
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = speed.label,
              color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = when (speed) {
                OrbitAnimationSpeed.SLOW -> "Smooth continuous slow drift"
                OrbitAnimationSpeed.DEFAULT -> "Balanced kinetic rotation"
                OrbitAnimationSpeed.FAST -> "Rapid telemetry orbit spin"
                OrbitAnimationSpeed.STATIC -> "Stationary geometric orientation"
              },
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.5.sp
            )
          }

          Icon(
            imageVector = if (isSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextMuted,
            modifier = Modifier.size(18.dp)
          )
        }
        if (index < speeds.lastIndex) {
          CyberSettingsDivider(insetStart = false)
        }
      }
    }
  }

  if (showSurroundColorPicker) {
    CyberColorPickerDialog(
      slot = ThemeColorSlot.PRIMARY,
      initialColor = surroundCustomColor,
      onColorSelected = { selected ->
        settingsRepo.updateSurroundCustomColor(selected)
        surroundHexInputText = ColorUtils.colorToHex(selected)
        showSurroundColorPicker = false
      },
      onDismiss = { showSurroundColorPicker = false }
    )
  }
}
