package com.cyberos.nexuslauncher.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.ColorUtils
import com.cyberos.nexuslauncher.ui.theme.CyberColorPickerDialog
import com.cyberos.nexuslauncher.ui.theme.LauncherThemeColors
import com.cyberos.nexuslauncher.ui.theme.PresetThemes
import com.cyberos.nexuslauncher.ui.theme.ThemeColorSlot

@Composable
fun ThemeCustomizerSection(
  settingsRepo: LauncherSettingsRepository,
  modifier: Modifier = Modifier,
  onOpenPremiumThemes: (() -> Unit)? = null
) {
  val themeManager = settingsRepo.themeManager
  val currentTheme by themeManager.currentTheme.collectAsState()
  val customThemes by themeManager.customThemes.collectAsState()
  val settings by settingsRepo.settings.collectAsState()
  val haptic = LocalHapticFeedback.current

  var editingSlot by remember { mutableStateOf<ThemeColorSlot?>(null) }
  var showSaveDialog by remember { mutableStateOf(false) }
  var customThemeNameInput by remember { mutableStateOf("") }
  var themeToDelete by remember { mutableStateOf<LauncherThemeColors?>(null) }
  var showResetConfirm by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. ACTIVE THEME STATUS BAR
    CyberSettingsGroup {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Default.Palette,
            contentDescription = null,
            tint = CyberSettingsPalette.Accent,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(14.dp))
          Column {
            Text(
              text = currentTheme.name,
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              text = if (currentTheme.isCustom) "Custom Palette Active" else "Preset Palette Active",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.5.sp
            )
          }
        }

        IconButton(
          onClick = { showResetConfirm = true },
          modifier = Modifier.size(36.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Reset Theme",
            tint = CyberSettingsPalette.TextSecondary,
            modifier = Modifier.size(18.dp)
          )
        }
      }
    }

    if (onOpenPremiumThemes != null) {
      CyberSettingsGroup(borderColor = CyberSettingsPalette.AccentBorder) {
        CyberSettingsRow(
          icon = Icons.Default.AutoAwesome,
          title = "Premium Themes Studio",
          subtitle = "হোম স্ক্রিন ব্যাকগ্রাউন্ড থিম (Solo Leveling #1)",
          valueText = "Open",
          isHighlighted = true,
          onClick = onOpenPremiumThemes
        )
      }
    }

    // 2. PRESET THEMES
    CyberSettingsSectionLabel("Preset Themes")

    CyberSettingsGroup {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        PresetThemes.ALL_PRESETS.chunked(2).forEach { rowPresets ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            rowPresets.forEach { preset ->
              val isSelected = currentTheme.id == preset.id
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
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    themeManager.selectTheme(preset.id)
                  }
                  .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f)
                ) {
                  Box(
                    modifier = Modifier
                      .size(14.dp)
                      .clip(CircleShape)
                      .background(preset.primary)
                      .border(0.6.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = preset.name,
                    color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }

                if (isSelected) {
                  Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = CyberSettingsPalette.Accent,
                    modifier = Modifier.size(14.dp)
                  )
                }
              }
            }
          }
        }
      }
    }

    // 3. LIVE THEME PREVIEW
    CyberSettingsSectionLabel("Live Theme Preview")

    CyberSettingsGroup {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(currentTheme.background)
            .border(0.8.dp, CyberSettingsPalette.Border, RoundedCornerShape(10.dp))
            .padding(12.dp)
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(currentTheme.primary)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "CYBER.OS HUD",
                  color = currentTheme.textColor,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  fontFamily = FontFamily.Monospace
                )
              }
              Text(
                text = currentTheme.name.uppercase(),
                color = currentTheme.accent,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(currentTheme.card)
                .border(0.6.dp, CyberSettingsPalette.Border, RoundedCornerShape(8.dp))
                .padding(10.dp),
              horizontalArrangement = Arrangement.SpaceAround,
              verticalAlignment = Alignment.CenterVertically
            ) {
              listOf(
                "Primary" to currentTheme.primary,
                "Secondary" to currentTheme.secondary,
                "Accent" to currentTheme.accent,
                "Icon" to currentTheme.iconColor,
                "Text" to currentTheme.textColor
              ).forEach { (label, swatchColor) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(label, color = CyberSettingsPalette.TextSecondary, fontSize = 9.sp)
                  Spacer(modifier = Modifier.height(4.dp))
                  Box(
                    modifier = Modifier
                      .size(16.dp)
                      .clip(CircleShape)
                      .background(swatchColor)
                      .border(0.6.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                  )
                }
              }
            }
          }
        }
      }
    }

    // 4. 7 CUSTOMIZABLE COLOR SLOTS
    CyberSettingsSectionLabel("Color Slots (Tap to Edit)")

    CyberSettingsGroup {
      val slots = ThemeColorSlot.values()
      slots.forEachIndexed { index, slot ->
        val slotColor = currentTheme.getColorBySlot(slot)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              editingSlot = slot
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Box(
              modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(slotColor)
                .border(0.8.dp, Color.White.copy(alpha = 0.45f), CircleShape)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
              Text(
                text = slot.label,
                color = CyberSettingsPalette.TextPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp
              )
              Text(
                text = slot.description,
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }

          Spacer(modifier = Modifier.width(8.dp))

          Row(verticalAlignment = Alignment.CenterVertically) {
            if (slot == ThemeColorSlot.TEXT) {
              Text(
                text = if (settings.textGlowEnabled) "GLOW ON" else "NORMAL",
                color = if (settings.textGlowEnabled) CyberSettingsPalette.Accent else CyberSettingsPalette.TextSecondary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace
              )
              Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
              text = "#${ColorUtils.colorToHex(slotColor)}",
              fontFamily = FontFamily.Monospace,
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
              imageVector = Icons.Default.Edit,
              contentDescription = "Edit ${slot.label}",
              tint = CyberSettingsPalette.TextMuted,
              modifier = Modifier.size(15.dp)
            )
          }
        }
        if (index < slots.lastIndex) {
          CyberSettingsDivider(insetStart = true)
        }
      }
    }

    // 5. GLOW & COLOR INTENSITY
    CyberSettingsSectionLabel("UI Glow & Intensity")

    CyberSettingsGroup {
      CyberSettingsSwitchRow(
        icon = Icons.Default.Lightbulb,
        title = "UI Glow Level",
        subtitle = if (settings.isBrightGlowActive) {
          "Active: ${settings.glowLevel.label} (${settings.glowLevel.banglaLabel})"
        } else {
          "OFF (উজ্জ্বল ইফেক্ট সম্পূর্ণ বন্ধ)"
        },
        checked = settings.isBrightGlowActive,
        onCheckedChange = { isChecked ->
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          settingsRepo.updateBrightEffectEnabled(isChecked)
        }
      )

      CyberSettingsDivider(insetStart = false)

      Column(modifier = Modifier.padding(16.dp)) {
        val levels = GlowLevel.values().toList()
        CyberSettingsSegmentedBar(
          options = levels.map { it.label to it.banglaLabel },
          selectedIndex = levels.indexOf(settings.glowLevel).coerceAtLeast(0),
          onSelect = { idx ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            settingsRepo.updateGlowLevel(levels[idx])
          }
        )
      }

      CyberSettingsDivider(insetStart = false)

      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Color Intensity (কালার ইনটেনসিটি)",
              color = CyberSettingsPalette.TextPrimary,
              fontWeight = FontWeight.Medium,
              fontSize = 13.5.sp
            )
            Text(
              text = "Default: Low (প্রাকৃতিক ও ক্লিন কালার অ্যাকসেন্ট)",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.sp
            )
          }
          Text(
            text = settings.colorIntensity.label,
            color = CyberSettingsPalette.Accent,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        val intensities = ColorIntensity.values().toList()
        CyberSettingsSegmentedBar(
          options = intensities.map { it.label to it.banglaLabel },
          selectedIndex = intensities.indexOf(settings.colorIntensity).coerceAtLeast(0),
          onSelect = { idx ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            settingsRepo.updateColorIntensity(intensities[idx])
          }
        )
      }

      CyberSettingsDivider(insetStart = false)

      CyberSettingsSwitchRow(
        icon = Icons.Default.Lightbulb,
        title = "Text Glow / Bright Effect",
        subtitle = if (settings.textGlowEnabled) "Turn off for glare-free normal font" else "Turn on for luminous aura",
        checked = settings.isBrightGlowActive,
        onCheckedChange = { isChecked ->
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          settingsRepo.updateBrightEffectEnabled(isChecked)
        }
      )
    }

    // 6. SAVE CURRENT THEME
    OutlinedButton(
      onClick = {
        customThemeNameInput = if (currentTheme.isCustom) currentTheme.name else "My ${currentTheme.name}"
        showSaveDialog = true
      },
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(12.dp),
      colors = ButtonDefaults.outlinedButtonColors(
        containerColor = CyberSettingsPalette.AccentSubtle,
        contentColor = CyberSettingsPalette.Accent
      ),
      border = BorderStroke(0.8.dp, CyberSettingsPalette.AccentBorder),
      contentPadding = PaddingValues(vertical = 12.dp)
    ) {
      Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(17.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "Save as Custom Theme",
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp
      )
    }

    // 7. SAVED CUSTOM THEMES
    if (customThemes.isNotEmpty()) {
      CyberSettingsSectionLabel("Saved Custom Themes (${customThemes.size})")

      CyberSettingsGroup {
        customThemes.forEachIndexed { index, ct ->
          val isCurrent = currentTheme.id == ct.id
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                themeManager.selectTheme(ct.id)
              }
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = ct.name,
                  color = if (isCurrent) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                  fontWeight = FontWeight.Medium,
                  fontSize = 13.5.sp
                )
                if (isCurrent) {
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "ACTIVE",
                    color = CyberSettingsPalette.Accent,
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                  )
                }
              }

              Spacer(modifier = Modifier.height(6.dp))

              Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(
                  ct.primary,
                  ct.secondary,
                  ct.accent,
                  ct.background,
                  ct.card,
                  ct.textColor,
                  ct.iconColor
                ).forEach { dotColor ->
                  Box(
                    modifier = Modifier
                      .size(10.dp)
                      .clip(CircleShape)
                      .background(dotColor)
                      .border(0.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                  )
                }
              }
            }

            IconButton(
              onClick = { themeToDelete = ct },
              modifier = Modifier.size(34.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Delete Theme",
                tint = CyberSettingsPalette.Danger,
                modifier = Modifier.size(17.dp)
              )
            }
          }
          if (index < customThemes.lastIndex) {
            CyberSettingsDivider(insetStart = false)
          }
        }
      }
    }
  }

  // --- DIALOGS ---
  editingSlot?.let { slot ->
    CyberColorPickerDialog(
      slot = slot,
      initialColor = currentTheme.getColorBySlot(slot),
      onColorSelected = { selectedColor ->
        themeManager.updateColor(slot, selectedColor)
        editingSlot = null
      },
      onDismiss = { editingSlot = null }
    )
  }

  if (showSaveDialog) {
    AlertDialog(
      onDismissRequest = { showSaveDialog = false },
      containerColor = CyberSettingsPalette.Surface,
      title = {
        Text(
          text = "Save Custom Theme",
          color = CyberSettingsPalette.TextPrimary,
          fontSize = 16.sp,
          fontWeight = FontWeight.SemiBold
        )
      },
      text = {
        Column {
          Text(
            text = "Enter a name for your custom multi-color palette:",
            color = CyberSettingsPalette.TextSecondary,
            fontSize = 12.sp
          )
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedTextField(
            value = customThemeNameInput,
            onValueChange = { customThemeNameInput = it },
            placeholder = { Text("Theme Name...", color = CyberSettingsPalette.TextMuted) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyberSettingsPalette.Accent,
              unfocusedBorderColor = CyberSettingsPalette.Border,
              focusedTextColor = CyberSettingsPalette.TextPrimary,
              unfocusedTextColor = CyberSettingsPalette.TextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (customThemeNameInput.isNotBlank()) {
              themeManager.saveCurrentAsCustomTheme(customThemeNameInput)
              showSaveDialog = false
            }
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = CyberSettingsPalette.Accent,
            contentColor = Color.Black
          )
        ) {
          Text("Save", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showSaveDialog = false },
          border = BorderStroke(0.8.dp, CyberSettingsPalette.Border)
        ) {
          Text("Cancel", color = CyberSettingsPalette.TextSecondary)
        }
      }
    )
  }

  themeToDelete?.let { theme ->
    AlertDialog(
      onDismissRequest = { themeToDelete = null },
      containerColor = CyberSettingsPalette.Surface,
      title = {
        Text(
          text = "Delete Custom Theme?",
          color = CyberSettingsPalette.Danger,
          fontSize = 16.sp,
          fontWeight = FontWeight.SemiBold
        )
      },
      text = {
        Text(
          text = "Are you sure you want to delete '${theme.name}'? This action cannot be undone.",
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 12.5.sp
        )
      },
      confirmButton = {
        Button(
          onClick = {
            themeManager.deleteCustomTheme(theme.id)
            themeToDelete = null
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = CyberSettingsPalette.Danger,
            contentColor = Color.White
          )
        ) {
          Text("Delete", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { themeToDelete = null },
          border = BorderStroke(0.8.dp, CyberSettingsPalette.Border)
        ) {
          Text("Cancel", color = CyberSettingsPalette.TextSecondary)
        }
      }
    )
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      containerColor = CyberSettingsPalette.Surface,
      title = {
        Text(
          text = "Reset to Default Theme?",
          color = CyberSettingsPalette.TextPrimary,
          fontSize = 16.sp,
          fontWeight = FontWeight.SemiBold
        )
      },
      text = {
        Text(
          text = "This will restore the factory Cyber theme palette. Your saved custom themes will remain intact.",
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 12.5.sp
        )
      },
      confirmButton = {
        Button(
          onClick = {
            themeManager.resetToDefaultTheme()
            showResetConfirm = false
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = CyberSettingsPalette.Accent,
            contentColor = Color.Black
          )
        ) {
          Text("Reset", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showResetConfirm = false },
          border = BorderStroke(0.8.dp, CyberSettingsPalette.Border)
        ) {
          Text("Cancel", color = CyberSettingsPalette.TextSecondary)
        }
      }
    )
  }
}
