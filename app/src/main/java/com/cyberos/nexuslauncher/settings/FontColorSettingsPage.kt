package com.cyberos.nexuslauncher.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.FormatColorReset
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.i18n.FontCatalog
import com.cyberos.nexuslauncher.ui.LocalLauncherFont
import com.cyberos.nexuslauncher.ui.theme.ColorUtils
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberColorPickerDialog
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.NeonPurple
import com.cyberos.nexuslauncher.ui.theme.ThemeColorSlot
import com.cyberos.nexuslauncher.ui.theme.WarningAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FontColorSettingsPage(
  settingsRepo: LauncherSettingsRepository,
  modifier: Modifier = Modifier,
  maxStore: MaxStore? = null
) {
  val context = LocalContext.current
  val effectiveStore = maxStore ?: remember(context) { MaxStore.get(context) }
  val availableFonts = remember(context) { FontCatalog.all(context) }
  val activeFontFamily = LocalLauncherFont.current
  val theme = LauncherTheme.colors
  val settings by settingsRepo.settings.collectAsState()
  val activeColor = theme.primary
  val fontColor = theme.textColor
  val textGlowEnabled = settings.textGlowEnabled
  val glowIntensity = settings.textGlowIntensity
  val haptic = LocalHapticFeedback.current

  val orbitIconColorMode = settings.orbitIconColorMode
  val orbitIconNeonColor = settings.orbitIconNeonColor
  val orbitIconInnerGlow = settings.orbitIconInnerGlowEnabled

  val activeOrbitIconNeonColor = when (orbitIconColorMode) {
    OrbitIconColorMode.CUSTOM -> orbitIconNeonColor
    OrbitIconColorMode.MATCH_FONT -> fontColor
    OrbitIconColorMode.MATCH_THEME -> activeColor
    OrbitIconColorMode.RAINBOW_CYBER -> NeonCyan
    OrbitIconColorMode.CLEAN_WHITE -> Color.White
  }

  var showColorPicker by remember { mutableStateOf(false) }
  var hexInputText by remember { mutableStateOf(ColorUtils.colorToHex(fontColor)) }
  var hexInputError by remember { mutableStateOf(false) }

  var showOrbitIconColorPicker by remember { mutableStateOf(false) }
  var orbitHexInputText by remember(orbitIconNeonColor) { mutableStateOf(ColorUtils.colorToHex(orbitIconNeonColor)) }
  var orbitHexInputError by remember { mutableStateOf(false) }

  val normalColorPresets = listOf(
    NormalFontOption("Pure White (বিশুদ্ধ সাদা)", Color(0xFFFFFFFF), "Default clean contrast"),
    NormalFontOption("Soft Off-White (নরম সাদা)", Color(0xFFEDEDED), "Eye-friendly reading"),
    NormalFontOption("Silver Gray (সিলভার গ্রে)", Color(0xFFD1D5DB), "Subdued low glare"),
    NormalFontOption("Ice White (আইস হোয়াইট)", Color(0xFFE2F1FF), "Slight cool tint"),
    NormalFontOption("Warm Cream (ওয়ার্ম ক্রিম)", Color(0xFFFFFBEB), "Warm, calm night reading"),
    NormalFontOption("Slate Gray (স্লেট গ্রে)", Color(0xFF90A4AE), "Minimal stealth tint")
  )

  val cyberColorPresets = listOf(
    Pair("Cyan", NeonCyan),
    Pair("Green", MatrixGreen),
    Pair("Blue", ElectricBlue),
    Pair("Magenta", NeonMagenta),
    Pair("Amber", WarningAmber),
    Pair("Crimson", Color(0xFFFF1744)),
    Pair("Orange", Color(0xFFFF6D00)),
    Pair("Purple", NeonPurple)
  )

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. LIVE TYPOGRAPHY & ICON PREVIEW
    CyberSettingsSectionLabel("Live Font & Icon Preview")

    CyberSettingsGroup(modifier = Modifier.testTag("font_preview_card")) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Typography & Orbit Ring Simulation",
            color = CyberSettingsPalette.TextPrimary,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp
          )

          Text(
            text = if (textGlowEnabled) "GLOW ON" else "NORMAL",
            color = if (textGlowEnabled) CyberSettingsPalette.Accent else CyberSettingsPalette.TextSecondary,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(theme.background)
            .border(0.8.dp, CyberSettingsPalette.Border, RoundedCornerShape(10.dp))
            .padding(14.dp)
        ) {
          val previewShadow = if (textGlowEnabled) {
            Shadow(
              color = activeColor.copy(alpha = 0.85f),
              blurRadius = glowIntensity,
              offset = Offset.Zero
            )
          } else null

          Column(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "21:45:08",
              style = MaterialTheme.typography.headlineMedium.copy(
                shadow = previewShadow,
                fontFamily = activeFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp
              ),
              color = fontColor
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
              text = "MONDAY • 26 SEPTEMBER, 2026",
              style = MaterialTheme.typography.labelSmall.copy(
                shadow = previewShadow,
                fontFamily = activeFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
              ),
              color = fontColor.copy(alpha = 0.85f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              listOf("Chrome", "Settings", "Camera", "Dialer").forEach { appName ->
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CyberSettingsPalette.Surface)
                    .border(0.6.dp, CyberSettingsPalette.Border, RoundedCornerShape(8.dp))
                    .padding(vertical = 6.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = appName,
                    style = MaterialTheme.typography.labelSmall.copy(
                      shadow = previewShadow,
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Medium
                    ),
                    color = fontColor,
                    maxLines = 1
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "Orbit Ring Icons",
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
              )
              Text(
                text = orbitIconColorMode.banglaLabel,
                color = CyberSettingsPalette.Accent,
                fontSize = 10.sp
              )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceAround,
              verticalAlignment = Alignment.CenterVertically
            ) {
              val sampleIcons = listOf(
                Pair("Phone", Icons.Default.Phone),
                Pair("Mic", Icons.Default.Mic),
                Pair("Apps", Icons.Default.Apps),
                Pair("Booster", Icons.Default.Bolt)
              )
              sampleIcons.forEachIndexed { idx, (label, iconVec) ->
                val sampleColor = when (orbitIconColorMode) {
                  OrbitIconColorMode.CUSTOM -> orbitIconNeonColor
                  OrbitIconColorMode.MATCH_FONT -> fontColor
                  OrbitIconColorMode.MATCH_THEME -> activeColor
                  OrbitIconColorMode.RAINBOW_CYBER -> listOf(NeonCyan, MatrixGreen, NeonMagenta, WarningAmber)[idx % 4]
                  OrbitIconColorMode.CLEAN_WHITE -> Color.White
                }
                Box(
                  modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(CyberBlack.copy(alpha = 0.85f))
                    .then(
                      if (orbitIconInnerGlow) {
                        Modifier.background(
                          Brush.radialGradient(
                            colors = listOf(
                              sampleColor.copy(alpha = if (textGlowEnabled) 0.35f else 0.15f),
                              Color.Transparent
                            )
                          )
                        )
                      } else Modifier
                    )
                    .border(
                      width = 1.dp,
                      color = if (!textGlowEnabled && orbitIconColorMode == OrbitIconColorMode.CLEAN_WHITE) {
                        Color.White.copy(alpha = 0.4f)
                      } else sampleColor,
                      shape = CircleShape
                    ),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = iconVec,
                    contentDescription = label,
                    tint = if (!textGlowEnabled && orbitIconColorMode == OrbitIconColorMode.CLEAN_WHITE) Color.White else sampleColor,
                    modifier = Modifier.size(18.dp)
                  )
                }
              }
            }
          }
        }
      }
    }

    // 1.5 FONT STYLE PICKER (SYSTEM + BUNDLED GOOGLE FONTS)
    CyberSettingsSectionLabel("Font Style (ফন্ট স্টাইল)")

    CyberSettingsGroup(modifier = Modifier.testTag("font_style_picker_card")) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "Select Typeface across MAX Launcher",
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 11.5.sp
        )

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          availableFonts.forEach { launcherFont ->
            val selected = effectiveStore.fontId == launcherFont.id
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(
                  if (selected) CyberSettingsPalette.AccentSubtle
                  else CyberSettingsPalette.Background
                )
                .border(
                  width = if (selected) 1.2.dp else 0.8.dp,
                  color = if (selected) CyberSettingsPalette.Accent else CyberSettingsPalette.Border,
                  shape = RoundedCornerShape(10.dp)
                )
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  effectiveStore.setFont(launcherFont.id)
                }
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("font_picker_${launcherFont.id}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text(
                text = "Aa",
                fontFamily = launcherFont.family,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (selected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextSecondary
              )
              Text(
                text = launcherFont.label,
                fontFamily = launcherFont.family,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 11.5.sp,
                color = if (selected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              if (selected) {
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = "Selected Font",
                  tint = CyberSettingsPalette.Accent,
                  modifier = Modifier.size(13.dp)
                )
              }
            }
          }
        }
      }
    }

    // 2. BRIGHT GLOW EFFECT TOGGLE
    CyberSettingsSectionLabel("Text Glow & Clarity")

    CyberSettingsGroup(modifier = Modifier.testTag("glow_toggle_card")) {
      CyberSettingsSwitchRow(
        icon = Icons.Default.Lightbulb,
        title = "Bright Glow Effect (উজ্জ্বল ইফেক্ট)",
        subtitle = if (textGlowEnabled) "Active: Text has neon aura" else "Off: Clean glare-free normal font",
        checked = textGlowEnabled,
        onCheckedChange = { isChecked ->
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          settingsRepo.updateTextGlowEnabled(isChecked)
        },
        modifier = Modifier.testTag("text_glow_switch")
      )

      CyberSettingsDivider(insetStart = false)

      Column(modifier = Modifier.padding(16.dp)) {
        Text(
          text = "Global Glow Level (ডিফল্ট: OFF)",
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(8.dp))

        val levels = GlowLevel.values().toList()
        CyberSettingsSegmentedBar(
          options = levels.map { it.label to it.banglaLabel },
          selectedIndex = levels.indexOf(settings.glowLevel).coerceAtLeast(0),
          onSelect = { idx ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            settingsRepo.updateGlowLevel(levels[idx])
          }
        )

        AnimatedVisibility(visible = textGlowEnabled && settings.glowLevel != GlowLevel.OFF) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 14.dp)
          ) {
            Text(
              text = "Blur Intensity (আভার তীব্রতা)",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))

            val intensities = listOf(
              Triple("Subtle", 4f, "4px"),
              Triple("Standard", 8f, "8px"),
              Triple("Vivid", 14f, "14px")
            )
            CyberSettingsSegmentedBar(
              options = intensities.map { it.first to it.third },
              selectedIndex = intensities.indexOfFirst { it.second == glowIntensity }.coerceAtLeast(0),
              onSelect = { idx ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                settingsRepo.updateTextGlowIntensity(intensities[idx].second)
              }
            )
          }
        }
      }
    }

    // 3. ORBIT RING ICONS COLOR
    CyberSettingsSectionLabel("Orbit Ring Icons Color")

    CyberSettingsGroup(modifier = Modifier.testTag("orbit_icon_neon_card")) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Default.DonutLarge,
              contentDescription = null,
              tint = CyberSettingsPalette.IconDefault,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "Orbit Ring Icons (অরবিট আইকন)",
                color = CyberSettingsPalette.TextPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
              )
              Text(
                text = "Customize ring icon color & inner halo",
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 11.sp
              )
            }
          }

          OutlinedButton(
            onClick = { showOrbitIconColorPicker = true },
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = CyberSettingsPalette.AccentSubtle,
              contentColor = CyberSettingsPalette.Accent
            ),
            border = BorderStroke(0.8.dp, CyberSettingsPalette.AccentBorder),
            modifier = Modifier
              .height(32.dp)
              .testTag("open_orbit_color_picker_button")
          ) {
            Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text("Picker", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
          }
        }

        Column {
          Text(
            text = "Icon Color Mode (রঙের মোড)",
            color = CyberSettingsPalette.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
          )
          Spacer(modifier = Modifier.height(6.dp))

          val iconModes = OrbitIconColorMode.values().toList()
          CyberSettingsSegmentedBar(
            options = iconModes.map { it.label.substringBefore(" ") to it.banglaLabel },
            selectedIndex = iconModes.indexOf(orbitIconColorMode).coerceAtLeast(0),
            onSelect = { idx ->
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              settingsRepo.updateOrbitIconColorMode(iconModes[idx])
            }
          )
        }
      }

      CyberSettingsDivider(insetStart = false)

      CyberSettingsSwitchRow(
        icon = Icons.Default.AutoAwesome,
        title = "Inner Glow Halo (ভেতরের আভা)",
        subtitle = if (orbitIconInnerGlow) "Subtle inner radiance active" else "Flat icon surface without inner glow",
        checked = orbitIconInnerGlow,
        onCheckedChange = { isChecked ->
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          settingsRepo.updateOrbitIconInnerGlowEnabled(isChecked)
        },
        modifier = Modifier.testTag("orbit_inner_glow_switch")
      )

      CyberSettingsDivider(insetStart = false)

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "Color Swatches",
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium
        )

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          val orbitPresets = listOf(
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

          orbitPresets.forEach { (name, color) ->
            val isCurrent = orbitIconColorMode == OrbitIconColorMode.CUSTOM && orbitIconNeonColor == color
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
                  settingsRepo.updateOrbitIconNeonColor(color)
                  orbitHexInputText = ColorUtils.colorToHex(color)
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

        // Orbit Hex Input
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
                .background(activeOrbitIconNeonColor)
                .border(0.8.dp, CyberSettingsPalette.Border, CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "Orbit Icon Hex Code",
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 9.5.sp
              )
              BasicTextField(
                value = orbitHexInputText,
                onValueChange = { input ->
                  orbitHexInputText = input
                  orbitHexInputError = false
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
                  .testTag("orbit_hex_color_input")
              )
            }
          }

          OutlinedButton(
            onClick = {
              val parsed = ColorUtils.hexToColor(orbitHexInputText, Color.Unspecified)
              if (parsed != Color.Unspecified) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                settingsRepo.updateOrbitIconNeonColor(parsed)
                orbitHexInputError = false
              } else {
                orbitHexInputError = true
              }
            },
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(0.8.dp, CyberSettingsPalette.Border),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberSettingsPalette.Accent),
            modifier = Modifier.testTag("apply_orbit_hex_button")
          ) {
            Text("Apply", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
          }
        }

        if (orbitHexInputError) {
          Text(
            text = "Invalid hex format. Use #RRGGBB (e.g. #00F5FF)",
            color = CyberSettingsPalette.Danger,
            fontSize = 10.sp
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              settingsRepo.updateOrbitIconColorMode(OrbitIconColorMode.MATCH_FONT)
              orbitHexInputText = ColorUtils.colorToHex(fontColor)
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
              settingsRepo.updateOrbitIconColorMode(OrbitIconColorMode.MATCH_THEME)
              orbitHexInputText = ColorUtils.colorToHex(activeColor)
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
              settingsRepo.updateOrbitIconNeonColor(NeonCyan)
              orbitHexInputText = ColorUtils.colorToHex(NeonCyan)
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

    // 4. NORMAL FONT COLOR MODE
    CyberSettingsSectionLabel("Normal Font Color")

    CyberSettingsGroup(modifier = Modifier.testTag("normal_font_card")) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Default.FormatColorReset,
              contentDescription = null,
              tint = CyberSettingsPalette.IconDefault,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "Normal Font Shades (নরমাল ফ্রন্ট)",
                color = CyberSettingsPalette.TextPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp
              )
              Text(
                text = "Glare-free natural contrast",
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 11.sp
              )
            }
          }

          OutlinedButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              settingsRepo.applyNormalFontMode(Color.White)
              hexInputText = "#FFFFFF"
            },
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            border = BorderStroke(0.8.dp, CyberSettingsPalette.Border),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberSettingsPalette.TextPrimary),
            modifier = Modifier
              .height(32.dp)
              .testTag("apply_normal_font_button")
          ) {
            Text(
              text = "Set White",
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          normalColorPresets.chunked(2).forEach { rowPresets ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              rowPresets.forEach { opt ->
                val isSelected = fontColor == opt.color && !textGlowEnabled
                Row(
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
                      settingsRepo.applyNormalFontMode(opt.color)
                      hexInputText = ColorUtils.colorToHex(opt.color)
                    }
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                      modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(opt.color)
                        .border(0.6.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = opt.label,
                      color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                      fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                      fontSize = 10.5.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }

                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = "Selected",
                      tint = CyberSettingsPalette.Accent,
                      modifier = Modifier.size(13.dp)
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // 5. CUSTOMIZE FONT COLOR
    CyberSettingsSectionLabel("Custom Font Color")

    CyberSettingsGroup(modifier = Modifier.testTag("custom_font_card")) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Accent & Hex Font Color",
              color = CyberSettingsPalette.TextPrimary,
              fontWeight = FontWeight.Medium,
              fontSize = 13.5.sp
            )
            Text(
              text = "Pick cyber hues or enter custom hex code",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.sp
            )
          }

          OutlinedButton(
            onClick = { showColorPicker = true },
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = CyberSettingsPalette.AccentSubtle,
              contentColor = CyberSettingsPalette.Accent
            ),
            border = BorderStroke(0.8.dp, CyberSettingsPalette.AccentBorder),
            modifier = Modifier
              .height(32.dp)
              .testTag("open_color_picker_button")
          ) {
            Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text("Picker", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
          }
        }

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          cyberColorPresets.forEach { (name, color) ->
            val isCurrent = fontColor == color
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
                  settingsRepo.updateTextColor(color)
                  hexInputText = ColorUtils.colorToHex(color)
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
                .background(fontColor)
                .border(0.8.dp, CyberSettingsPalette.Border, CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "Font Hex Code",
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 9.5.sp
              )
              BasicTextField(
                value = hexInputText,
                onValueChange = { input ->
                  hexInputText = input
                  hexInputError = false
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
                  .testTag("hex_color_input")
              )
            }
          }

          OutlinedButton(
            onClick = {
              val parsed = ColorUtils.hexToColor(hexInputText, Color.Unspecified)
              if (parsed != Color.Unspecified) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                settingsRepo.updateTextColor(parsed)
                hexInputError = false
              } else {
                hexInputError = true
              }
            },
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(0.8.dp, CyberSettingsPalette.Border),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberSettingsPalette.Accent),
            modifier = Modifier.testTag("apply_hex_button")
          ) {
            Text("Apply", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
          }
        }

        if (hexInputError) {
          Text(
            text = "Invalid hex format. Use #RRGGBB (e.g. #FFFFFF)",
            color = CyberSettingsPalette.Danger,
            fontSize = 10.sp
          )
        }
      }
    }

    // 6. QUICK ACTIONS
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      OutlinedButton(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          settingsRepo.updateTextColor(activeColor)
          hexInputText = ColorUtils.colorToHex(activeColor)
        },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.8.dp, CyberSettingsPalette.Border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberSettingsPalette.TextPrimary),
        modifier = Modifier.weight(1f)
      ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Match Theme", fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
      }

      OutlinedButton(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          settingsRepo.applyNormalFontMode(Color.White)
          hexInputText = "#FFFFFF"
        },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.8.dp, CyberSettingsPalette.Border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberSettingsPalette.TextSecondary),
        modifier = Modifier.weight(1f)
      ) {
        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Reset Default", fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
      }
    }
  }

  if (showColorPicker) {
    CyberColorPickerDialog(
      slot = ThemeColorSlot.TEXT,
      initialColor = fontColor,
      onColorSelected = { selected ->
        settingsRepo.updateTextColor(selected)
        hexInputText = ColorUtils.colorToHex(selected)
        showColorPicker = false
      },
      onDismiss = { showColorPicker = false }
    )
  }

  if (showOrbitIconColorPicker) {
    CyberColorPickerDialog(
      slot = ThemeColorSlot.ICON,
      initialColor = orbitIconNeonColor,
      onColorSelected = { selected ->
        settingsRepo.updateOrbitIconNeonColor(selected)
        orbitHexInputText = ColorUtils.colorToHex(selected)
        showOrbitIconColorPicker = false
      },
      onDismiss = { showOrbitIconColorPicker = false }
    )
  }
}

private data class NormalFontOption(
  val label: String,
  val color: Color,
  val desc: String
)
