package com.cyberos.nexuslauncher.assistivetouch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.WarningAmber

import androidx.compose.material.icons.filled.SmartToy

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistiveTouchPanel(
  isOpen: Boolean,
  config: AssistiveTouchConfig,
  manager: AssistiveTouchManager,
  installedApps: List<AppItem>,
  onActionClicked: (AssistiveTouchAction) -> Unit,
  onAppClicked: (String) -> Unit,
  onOpenSettings: () -> Unit,
  onOpenAIChat: (() -> Unit)? = null,
  isFloatingAIActive: Boolean = false,
  onToggleFloatingAI: (() -> Unit)? = null,
  onClose: () -> Unit,
  modifier: Modifier = Modifier
) {
  val haptic = LocalHapticFeedback.current
  val theme = LauncherTheme.colors

  var isEditMode by remember { mutableStateOf(false) }
  var showAddActionDialog by remember { mutableStateOf(false) }
  var showAddAppDialog by remember { mutableStateOf(false) }

  AnimatedVisibility(
    visible = isOpen,
    enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
      scaleIn(initialScale = 0.82f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)),
    exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessHigh)) +
      scaleOut(targetScale = 0.82f, animationSpec = spring(stiffness = Spring.StiffnessHigh)),
    modifier = modifier.fillMaxSize()
  ) {
    // Backdrop Scrim
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(CyberBlack.copy(alpha = 0.65f))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null
        ) {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onClose()
        },
      contentAlignment = Alignment.Center
    ) {
      // Main Floating Control Panel Card
      val cardBgColor = when (config.themeStyle) {
        AssistiveThemeStyle.LIGHT -> Color(0xFFF5F7FA).copy(alpha = 0.96f)
        AssistiveThemeStyle.DARK -> Color(0xFF10141D).copy(alpha = 0.94f)
        AssistiveThemeStyle.GLASS_TRANSPARENT -> CyberBlack.copy(alpha = 0.86f)
        AssistiveThemeStyle.ACCENT_NEON -> Color(0xFF07111E).copy(alpha = 0.92f)
      }

      val contentTextColor = if (config.themeStyle == AssistiveThemeStyle.LIGHT) Color(0xFF1E293B) else Color.White
      val accentColor = config.buttonColor

      Box(
        modifier = Modifier
          .fillMaxWidth(0.92f)
          .heightIn(max = 660.dp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { /* Prevent dismissing when clicking card */ }
          .shadow(24.dp, RoundedCornerShape(24.dp), ambientColor = accentColor, spotColor = accentColor)
          .clip(RoundedCornerShape(24.dp))
          .background(cardBgColor)
          .border(1.6.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
          .padding(18.dp)
          .testTag("assistive_touch_panel_card")
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          // Panel Header
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(accentColor)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  text = "ASSISTIVE TOUCH",
                  style = MaterialTheme.typography.titleMedium,
                  color = accentColor,
                  fontWeight = FontWeight.ExtraBold,
                  letterSpacing = 1.2.sp,
                  fontSize = 14.sp
                )
                Text(
                  text = "Cyber.OS Quick Control Center",
                  style = MaterialTheme.typography.labelSmall,
                  color = contentTextColor.copy(alpha = 0.6f),
                  fontSize = 9.sp
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              // Edit Mode Toggle Button
              IconButton(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  isEditMode = !isEditMode
                },
                modifier = Modifier.size(34.dp)
              ) {
                Icon(
                  imageVector = if (isEditMode) Icons.Default.Close else Icons.Default.Edit,
                  contentDescription = "Edit Menu Actions",
                  tint = if (isEditMode) WarningAmber else accentColor,
                  modifier = Modifier.size(18.dp)
                )
              }

              // Layout Switcher Pill
              IconButton(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  val nextLayout = when (config.panelLayout) {
                    AssistivePanelLayout.GRID_3X3 -> AssistivePanelLayout.GRID_4X3
                    AssistivePanelLayout.GRID_4X3 -> AssistivePanelLayout.CIRCULAR_WHEEL
                    AssistivePanelLayout.CIRCULAR_WHEEL -> AssistivePanelLayout.LIST
                    AssistivePanelLayout.LIST -> AssistivePanelLayout.GRID_3X3
                  }
                  manager.updatePanelLayout(nextLayout)
                },
                modifier = Modifier.size(34.dp)
              ) {
                Icon(
                  imageVector = when (config.panelLayout) {
                    AssistivePanelLayout.GRID_3X3, AssistivePanelLayout.GRID_4X3 -> Icons.Default.GridView
                    AssistivePanelLayout.CIRCULAR_WHEEL -> Icons.Default.Apps
                    AssistivePanelLayout.LIST -> Icons.Default.ViewList
                  },
                  contentDescription = "Toggle Layout",
                  tint = accentColor,
                  modifier = Modifier.size(18.dp)
                )
              }

              // Close Button
              IconButton(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onClose()
                },
                modifier = Modifier.size(34.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Close Assistive Touch",
                  tint = contentTextColor.copy(alpha = 0.8f),
                  modifier = Modifier.size(20.dp)
                )
              }
            }
          }

          if (isEditMode) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(WarningAmber.copy(alpha = 0.15f))
                .border(1.dp, WarningAmber.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "ACTION EDIT MODE (অ্যাকশন কাস্টমাইজ করুন)",
                style = MaterialTheme.typography.labelSmall,
                color = WarningAmber,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
              )
              Button(
                onClick = { showAddActionDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
              ) {
                Text("+ ADD ACTION", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Black)
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Actions Content based on Layout
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f, fill = false)
          ) {
            when (config.panelLayout) {
              AssistivePanelLayout.GRID_3X3, AssistivePanelLayout.GRID_4X3, AssistivePanelLayout.CIRCULAR_WHEEL -> {
                val cols = if (config.panelLayout == AssistivePanelLayout.GRID_4X3) 4 else 3
                LazyVerticalGrid(
                  columns = GridCells.Fixed(cols),
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  items(config.actionsOrder, key = { it.id }) { action ->
                    ActionGridItem(
                      action = action,
                      accentColor = accentColor,
                      textColor = contentTextColor,
                      isEditMode = isEditMode,
                      onActionClicked = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onActionClicked(action)
                      },
                      onRemove = {
                        val updated = config.actionsOrder.filter { it != action }
                        manager.updateActionsOrder(updated)
                      },
                      onMoveUp = {
                        val idx = config.actionsOrder.indexOf(action)
                        if (idx > 0) {
                          val mutable = config.actionsOrder.toMutableList()
                          mutable.removeAt(idx)
                          mutable.add(idx - 1, action)
                          manager.updateActionsOrder(mutable)
                        }
                      },
                      onMoveDown = {
                        val idx = config.actionsOrder.indexOf(action)
                        if (idx < config.actionsOrder.size - 1) {
                          val mutable = config.actionsOrder.toMutableList()
                          mutable.removeAt(idx)
                          mutable.add(idx + 1, action)
                          manager.updateActionsOrder(mutable)
                        }
                      }
                    )
                  }
                }
              }

              AssistivePanelLayout.LIST -> {
                LazyColumn(
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  items(config.actionsOrder, key = { it.id }) { action ->
                    ActionListItem(
                      action = action,
                      accentColor = accentColor,
                      textColor = contentTextColor,
                      isEditMode = isEditMode,
                      onActionClicked = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onActionClicked(action)
                      },
                      onRemove = {
                        val updated = config.actionsOrder.filter { it != action }
                        manager.updateActionsOrder(updated)
                      }
                    )
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // App Shortcuts Section
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "APP SHORTCUTS (প্রিয় অ্যাপস):",
              style = MaterialTheme.typography.labelSmall,
              color = accentColor,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp,
              letterSpacing = 0.8.sp
            )
            Text(
              text = "+ ADD APP",
              style = MaterialTheme.typography.labelSmall,
              color = MatrixGreen,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 9.sp,
              modifier = Modifier
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  showAddAppDialog = true
                }
                .padding(4.dp)
            )
          }

          Spacer(modifier = Modifier.height(6.dp))

          // App Shortcuts Row
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            config.favoriteAppPackages.forEach { pkg ->
              val appItem = installedApps.find { it.packageName == pkg }
              val appName = appItem?.label ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }

              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(12.dp))
                  .background(accentColor.copy(alpha = 0.14f))
                  .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                  .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAppClicked(pkg)
                    onClose()
                  }
                  .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Box(
                  modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MatrixGreen)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = appName,
                  style = MaterialTheme.typography.labelSmall,
                  color = contentTextColor,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 10.sp,
                  maxLines = 1
                )
                if (isEditMode) {
                  Spacer(modifier = Modifier.width(4.dp))
                  Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove App",
                    tint = WarningAmber,
                    modifier = Modifier
                      .size(12.dp)
                      .clickable {
                        manager.removeFavoriteApp(pkg)
                      }
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Messenger-style Floating AI Toggle Banner
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(if (isFloatingAIActive) NeonCyan.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
              .border(
                1.2.dp,
                if (isFloatingAIActive) NeonCyan.copy(alpha = 0.7f) else contentTextColor.copy(alpha = 0.15f),
                RoundedCornerShape(14.dp)
              )
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleFloatingAI?.invoke()
              }
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .background(if (isFloatingAIActive) NeonCyan.copy(alpha = 0.25f) else Color.DarkGray.copy(alpha = 0.4f))
                  .border(1.dp, if (isFloatingAIActive) NeonCyan else Color.Gray, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.AutoAwesome,
                  contentDescription = "Floating AI",
                  tint = if (isFloatingAIActive) NeonCyan else Color.White.copy(alpha = 0.7f),
                  modifier = Modifier.size(18.dp)
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = "FLOATING AI (CHAT HEAD)",
                    color = if (isFloatingAIActive) NeonCyan else contentTextColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(4.dp))
                      .background(if (isFloatingAIActive) MatrixGreen.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.2f))
                      .padding(horizontal = 5.dp, vertical = 1.dp)
                  ) {
                    Text(
                      text = if (isFloatingAIActive) "ON" else "OFF",
                      color = if (isFloatingAIActive) MatrixGreen else Color.Gray,
                      fontSize = 8.sp,
                      fontWeight = FontWeight.ExtraBold
                    )
                  }
                }
                Text(
                  text = if (isFloatingAIActive) "মেসেঞ্জার স্টাইল বাবল চালু আছে • নিচে টেনে ক্লোজ করতে পারবেন" else "ট্যাপ করে মেসেঞ্জার স্টাইল ফ্লোটিং এআই চালু করুন",
                  color = contentTextColor.copy(alpha = 0.65f),
                  fontSize = 9.sp,
                  maxLines = 1
                )
              }
            }

            Switch(
              checked = isFloatingAIActive,
              onCheckedChange = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleFloatingAI?.invoke()
              },
              colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = NeonCyan,
                uncheckedThumbColor = Color.LightGray,
                uncheckedTrackColor = Color.DarkGray.copy(alpha = 0.6f)
              ),
              modifier = Modifier.scale(0.85f)
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Bottom Quick Bar: AI Assistant, Quick Boost, Device Info, Settings
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenAIChat?.invoke()
                onClose()
              },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.25f)),
              contentPadding = PaddingValues(vertical = 6.dp)
            ) {
              Icon(Icons.Default.SmartToy, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(13.dp))
              Spacer(modifier = Modifier.width(3.dp))
              Text("AI CHAT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
            }

            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onActionClicked(AssistiveTouchAction.RAM_BOOSTER)
              },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = MatrixGreen.copy(alpha = 0.25f)),
              contentPadding = PaddingValues(vertical = 6.dp)
            ) {
              Icon(Icons.Default.Speed, contentDescription = null, tint = MatrixGreen, modifier = Modifier.size(13.dp))
              Spacer(modifier = Modifier.width(3.dp))
              Text("RAM BOOST", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MatrixGreen)
            }

            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                manager.setShowDeviceInfoDialog(true)
                onClose()
              },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue.copy(alpha = 0.25f)),
              contentPadding = PaddingValues(vertical = 6.dp)
            ) {
              Icon(Icons.Default.Info, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(13.dp))
              Spacer(modifier = Modifier.width(3.dp))
              Text("SPECS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = ElectricBlue)
            }

            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenSettings()
                onClose()
              },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(containerColor = accentColor.copy(alpha = 0.25f)),
              contentPadding = PaddingValues(vertical = 6.dp)
            ) {
              Icon(Icons.Default.Settings, contentDescription = null, tint = accentColor, modifier = Modifier.size(13.dp))
              Spacer(modifier = Modifier.width(3.dp))
              Text("SETTINGS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = accentColor)
            }
          }
        }
      }
    }
  }

  // Dialog: Add Action
  if (showAddActionDialog) {
    val remainingActions = AssistiveTouchAction.entries.filter { !config.actionsOrder.contains(it) && it != AssistiveTouchAction.OPEN_MENU }
    AlertDialog(
      onDismissRequest = { showAddActionDialog = false },
      title = {
        Text("Add Action to Assistive Menu", fontWeight = FontWeight.Bold, fontSize = 14.sp)
      },
      text = {
        if (remainingActions.isEmpty()) {
          Text("All available actions are already added!")
        } else {
          LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
            items(remainingActions) { action ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    manager.updateActionsOrder(config.actionsOrder + action)
                    showAddActionDialog = false
                  }
                  .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(action.icon, contentDescription = null, tint = config.buttonColor, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(action.label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                  Text(action.banglaLabel, color = Color.Gray, fontSize = 9.sp)
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showAddActionDialog = false }) {
          Text("CLOSE")
        }
      }
    )
  }

  // Dialog: Add App Shortcut
  if (showAddAppDialog) {
    AlertDialog(
      onDismissRequest = { showAddAppDialog = false },
      title = {
        Text("Add App Shortcut", fontWeight = FontWeight.Bold, fontSize = 14.sp)
      },
      text = {
        LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
          items(installedApps) { app ->
            val isAlreadyAdded = config.favoriteAppPackages.contains(app.packageName)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  if (!isAlreadyAdded) {
                    manager.addFavoriteApp(app.packageName)
                    showAddAppDialog = false
                  }
                }
                .padding(vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(app.label, fontWeight = FontWeight.Medium, fontSize = 12.sp)
                Text(app.packageName, color = Color.Gray, fontSize = 8.sp, maxLines = 1)
              }
              if (isAlreadyAdded) {
                Text("ADDED", color = MatrixGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
              } else {
                Text("+ ADD", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showAddAppDialog = false }) {
          Text("CLOSE")
        }
      }
    )
  }
}

@Composable
private fun ActionGridItem(
  action: AssistiveTouchAction,
  accentColor: Color,
  textColor: Color,
  isEditMode: Boolean,
  onActionClicked: () -> Unit,
  onRemove: () -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit
) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(16.dp))
      .background(accentColor.copy(alpha = 0.12f))
      .border(1.2.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
      .clickable(enabled = !isEditMode) { onActionClicked() }
      .padding(vertical = 10.dp, horizontal = 4.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(accentColor.copy(alpha = 0.20f))
          .border(1.dp, accentColor.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = action.icon,
          contentDescription = action.label,
          tint = accentColor,
          modifier = Modifier.size(20.dp)
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = action.label,
        style = MaterialTheme.typography.labelSmall,
        color = textColor,
        fontWeight = FontWeight.Bold,
        fontSize = 9.5.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      Text(
        text = action.banglaLabel,
        style = MaterialTheme.typography.labelSmall,
        color = textColor.copy(alpha = 0.65f),
        fontSize = 7.5.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )

      if (isEditMode) {
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.KeyboardArrowUp,
            contentDescription = "Move Left",
            tint = accentColor,
            modifier = Modifier
              .size(16.dp)
              .clickable { onMoveUp() }
          )
          Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = "Remove Action",
            tint = WarningAmber,
            modifier = Modifier
              .size(14.dp)
              .clickable { onRemove() }
          )
          Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = "Move Right",
            tint = accentColor,
            modifier = Modifier
              .size(16.dp)
              .clickable { onMoveDown() }
          )
        }
      }
    }
  }
}

@Composable
private fun ActionListItem(
  action: AssistiveTouchAction,
  accentColor: Color,
  textColor: Color,
  isEditMode: Boolean,
  onActionClicked: () -> Unit,
  onRemove: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(accentColor.copy(alpha = 0.10f))
      .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
      .clickable(enabled = !isEditMode) { onActionClicked() }
      .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier
          .size(32.dp)
          .clip(CircleShape)
          .background(accentColor.copy(alpha = 0.2f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(action.icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(action.label, color = textColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        Text(action.banglaLabel, color = textColor.copy(alpha = 0.6f), fontSize = 8.5.sp)
      }
    }

    if (isEditMode) {
      Icon(
        imageVector = Icons.Default.Delete,
        contentDescription = "Remove Action",
        tint = WarningAmber,
        modifier = Modifier
          .size(16.dp)
          .clickable { onRemove() }
      )
    }
  }
}
