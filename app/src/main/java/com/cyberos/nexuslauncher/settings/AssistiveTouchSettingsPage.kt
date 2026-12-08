package com.cyberos.nexuslauncher.settings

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
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.assistivetouch.AssistiveAnimationSpeed
import com.cyberos.nexuslauncher.assistivetouch.AssistiveButtonIcon
import com.cyberos.nexuslauncher.assistivetouch.AssistiveButtonShape
import com.cyberos.nexuslauncher.assistivetouch.AssistivePanelLayout
import com.cyberos.nexuslauncher.assistivetouch.AssistiveTouchAction
import com.cyberos.nexuslauncher.assistivetouch.AssistiveTouchGesture
import com.cyberos.nexuslauncher.assistivetouch.AssistiveTouchManager
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.NeonPurple
import com.cyberos.nexuslauncher.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssistiveTouchSettingsPage(
  manager: AssistiveTouchManager,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  showTopBar: Boolean = true
) {
  val haptic = LocalHapticFeedback.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val config by manager.config.collectAsState()
  var isAccessibilityActive by remember { mutableStateOf(false) }

  LaunchedEffect(lifecycleOwner) {
    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
      while (true) {
        isAccessibilityActive = withContext(Dispatchers.IO) {
          manager.isAccessibilityServiceEnabled()
        }
        delay(3000)
      }
    }
  }

  var selectedGestureForEdit by remember { mutableStateOf<AssistiveTouchGesture?>(null) }

  Scaffold(
    topBar = {
      if (showTopBar) {
        TopAppBar(
          title = {
            Column {
              Text(
                text = "Assistive Touch",
                color = CyberSettingsPalette.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
              )
              Text(
                text = "অ্যাসিস্টিভ টাচ ও জেসচার নিয়ন্ত্রণ",
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 11.sp
              )
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.testTag("assistive_settings_back_button")
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = CyberSettingsPalette.TextPrimary
              )
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberSettingsPalette.Background)
        )
      }
    },
    contentWindowInsets = if (showTopBar) ScaffoldDefaults.contentWindowInsets else WindowInsets(0),
    containerColor = CyberSettingsPalette.Background,
    modifier = modifier.fillMaxSize()
  ) { paddingValues ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(paddingValues)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // 1. Accessibility Service Status
      CyberSettingsGroup(
        borderColor = if (isAccessibilityActive) CyberSettingsPalette.Border else WarningAmber.copy(alpha = 0.5f)
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.AccessibilityNew,
                contentDescription = null,
                tint = if (isAccessibilityActive) CyberSettingsPalette.Accent else WarningAmber,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = if (isAccessibilityActive) "Accessibility Active (সচল)" else "Accessibility Permission Required",
                color = if (isAccessibilityActive) CyberSettingsPalette.Accent else WarningAmber,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
              )
            }
            if (isAccessibilityActive) {
              Icon(
                Icons.Default.Check,
                contentDescription = "Active",
                tint = CyberSettingsPalette.Accent,
                modifier = Modifier.size(16.dp)
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = if (isAccessibilityActive) {
              "System gestures (Home, Back, Recents, Screen Lock, Screenshot & Notifications) are fully enabled."
            } else {
              "Screen Off / Lock, Home, Back, Recents, Screenshot ও Notifications অ্যাকশন কাজ করার জন্য Accessibility Service চালু করা আবশ্যক।"
            },
            color = CyberSettingsPalette.TextSecondary,
            fontSize = 11.sp,
            lineHeight = 15.sp
          )

          if (!isAccessibilityActive) {
            Spacer(modifier = Modifier.height(10.dp))
            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                manager.openAccessibilitySettings()
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = WarningAmber,
                contentColor = Color.Black
              ),
              shape = RoundedCornerShape(8.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
              Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Enable in Settings (অনুমতি দিন)", fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
            }
          }
        }
      }

      // 2. Enable Switch & Live Preview
      CyberSettingsSectionLabel("Floating Trigger")

      CyberSettingsGroup {
        CyberSettingsSwitchRow(
          icon = Icons.Default.TouchApp,
          title = "Enable Assistive Touch",
          subtitle = "Show draggable floating button on screen",
          checked = config.isEnabled,
          onCheckedChange = { isChecked ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            manager.updateEnabled(isChecked)
          }
        )

        CyberSettingsDivider(insetStart = false)

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp)
            .height(104.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(CyberSettingsPalette.Background)
            .border(0.8.dp, CyberSettingsPalette.Border, RoundedCornerShape(10.dp)),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val shapeSpec = when (config.buttonShape) {
              AssistiveButtonShape.CIRCLE -> CircleShape
              AssistiveButtonShape.ROUNDED_SQUARE -> RoundedCornerShape(10.dp)
              AssistiveButtonShape.SQUIRCLE -> RoundedCornerShape(16.dp)
              AssistiveButtonShape.HEXAGON -> RoundedCornerShape(6.dp)
              AssistiveButtonShape.OCTAGON -> RoundedCornerShape(8.dp)
            }
            Box(
              modifier = Modifier
                .size(config.buttonSizeDp.dp)
                .clip(shapeSpec)
                .background(CyberBlack.copy(alpha = config.buttonOpacity))
                .border(
                  width = 1.4.dp,
                  color = config.buttonColor.copy(alpha = config.buttonOpacity),
                  shape = shapeSpec
                ),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "TOUCH",
                color = config.buttonColor,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Preview (${config.buttonSizeDp}dp • ${(config.buttonOpacity * 100).toInt()}% Opacity)",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 10.sp
            )
          }
        }
      }

      // 3. Floating Button Customization
      CyberSettingsSectionLabel("Button Appearance")

      CyberSettingsGroup {
        CyberSettingsSliderRow(
          title = "Button Size (বাটনের আকার)",
          valueLabel = "${config.buttonSizeDp} dp",
          value = config.buttonSizeDp.toFloat(),
          onValueChange = { manager.updateButtonSize(it.toInt()) },
          valueRange = 40f..74f
        )

        CyberSettingsDivider(insetStart = false)

        CyberSettingsSliderRow(
          title = "Opacity (স্বচ্ছতা)",
          valueLabel = "${(config.buttonOpacity * 100).toInt()}%",
          value = config.buttonOpacity,
          onValueChange = { manager.updateButtonOpacity(it) },
          valueRange = 0.25f..1.0f
        )

        CyberSettingsDivider(insetStart = false)

        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Column {
            Text(
              "Button Shape (বাটনের আকৃতি)",
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              AssistiveButtonShape.entries.forEach { shape ->
                val isSelected = config.buttonShape == shape
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                      if (isSelected) CyberSettingsPalette.AccentSubtle
                      else CyberSettingsPalette.Background
                    )
                    .border(
                      width = 0.8.dp,
                      color = if (isSelected) CyberSettingsPalette.AccentBorder else CyberSettingsPalette.Border,
                      shape = RoundedCornerShape(8.dp)
                    )
                    .clickable {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      manager.updateButtonShape(shape)
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                  Text(
                    text = shape.banglaLabel,
                    color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 11.sp
                  )
                }
              }
            }
          }

          Column {
            Text(
              "Button Glyph / Icon (আইকন ডিজাইন)",
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              AssistiveButtonIcon.entries.forEach { icon ->
                val isSelected = config.buttonIcon == icon
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                      if (isSelected) CyberSettingsPalette.AccentSubtle
                      else CyberSettingsPalette.Background
                    )
                    .border(
                      width = 0.8.dp,
                      color = if (isSelected) CyberSettingsPalette.AccentBorder else CyberSettingsPalette.Border,
                      shape = RoundedCornerShape(8.dp)
                    )
                    .clickable {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      manager.updateButtonIcon(icon)
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                  Text(
                    text = icon.banglaLabel,
                    color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 11.sp
                  )
                }
              }
            }
          }

          Column {
            Text(
              "Button Accent Color (বাটনের রঙ)",
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            val colorPresets = listOf(
              Pair("Cyan", NeonCyan),
              Pair("Green", MatrixGreen),
              Pair("Blue", ElectricBlue),
              Pair("Magenta", NeonMagenta),
              Pair("Amber", WarningAmber),
              Pair("Purple", NeonPurple),
              Pair("White", Color.White)
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              colorPresets.forEach { (name, color) ->
                val isCurrent = config.buttonColor == color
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
                      manager.updateButtonColor(color)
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
                    name,
                    color = if (isCurrent) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
                  )
                }
              }
            }
          }
        }

        CyberSettingsDivider(insetStart = false)

        CyberSettingsSwitchRow(
          icon = Icons.Default.Animation,
          title = "Animation Aura (পালসিং অ্যানিমেশন)",
          subtitle = "Breathing glow ring on floating button",
          checked = config.animationEnabled,
          onCheckedChange = { manager.updateAnimationEnabled(it) }
        )

        CyberSettingsDivider(insetStart = false)

        Column(modifier = Modifier.padding(16.dp)) {
          val speeds = AssistiveAnimationSpeed.entries.toList()
          CyberSettingsSegmentedBar(
            options = speeds.map { it.label to null },
            selectedIndex = speeds.indexOf(config.animationSpeed).coerceAtLeast(0),
            onSelect = { idx -> manager.updateAnimationSpeed(speeds[idx]) }
          )
        }
      }

      // 4. Gesture Customization
      CyberSettingsSectionLabel("Gesture Actions")

      CyberSettingsGroup {
        val gestures = AssistiveTouchGesture.entries
        gestures.forEachIndexed { index, gesture ->
          val assignedAction = config.gestureActionMap[gesture] ?: gesture.defaultAction
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                selectedGestureForEdit = gesture
              }
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                gesture.label,
                color = CyberSettingsPalette.TextPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = 13.5.sp
              )
              Text(
                gesture.banglaLabel,
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 11.sp
              )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                assignedAction.icon,
                contentDescription = null,
                tint = CyberSettingsPalette.Accent,
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                assignedAction.label,
                color = CyberSettingsPalette.Accent,
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp
              )
            }
          }
          if (index < gestures.lastIndex) {
            CyberSettingsDivider(insetStart = false)
          }
        }
      }

      // 5. Control Panel Layout Selector
      CyberSettingsSectionLabel("Control Panel Layout")

      CyberSettingsGroup {
        Column(modifier = Modifier.padding(16.dp)) {
          val layouts = AssistivePanelLayout.entries.toList()
          CyberSettingsSegmentedBar(
            options = layouts.map { it.label to it.banglaLabel },
            selectedIndex = layouts.indexOf(config.panelLayout).coerceAtLeast(0),
            onSelect = { idx -> manager.updatePanelLayout(layouts[idx]) }
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }

  // Dialog: Select Action for Gesture
  if (selectedGestureForEdit != null) {
    val gesture = selectedGestureForEdit!!
    AlertDialog(
      onDismissRequest = { selectedGestureForEdit = null },
      containerColor = CyberSettingsPalette.Surface,
      title = {
        Text(
          "Select Action for ${gesture.label}",
          color = CyberSettingsPalette.TextPrimary,
          fontWeight = FontWeight.SemiBold,
          fontSize = 15.sp
        )
      },
      text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          AssistiveTouchAction.entries.forEach { action ->
            val isCurrent = config.gestureActionMap[gesture] == action
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  manager.updateGestureAction(gesture, action)
                  selectedGestureForEdit = null
                }
                .padding(vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                action.icon,
                contentDescription = null,
                tint = if (isCurrent) CyberSettingsPalette.Accent else CyberSettingsPalette.IconDefault,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  action.label,
                  color = if (isCurrent) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                  fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                  fontSize = 13.sp
                )
                Text(
                  action.banglaLabel,
                  color = CyberSettingsPalette.TextSecondary,
                  fontSize = 10.5.sp
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { selectedGestureForEdit = null }) {
          Text("Cancel", color = CyberSettingsPalette.TextSecondary)
        }
      }
    )
  }
}
