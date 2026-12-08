package com.cyberos.nexuslauncher.hud

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.data.rememberAppIcon
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.ui.HackerButton
import com.cyberos.nexuslauncher.ui.HackerDialog
import com.cyberos.nexuslauncher.ui.HackerText
import com.cyberos.nexuslauncher.ui.Hx

@Composable
fun GoogleWorkspaceDialog(
  onSelectEntry: (HudIntents.WorkspaceAppEntry) -> Unit,
  onDismiss: () -> Unit
) {
  HackerDialog(onDismiss = onDismiss, title = "GOOGLE WORKSPACE") {
    Column(modifier = Modifier.testTag("google_workspace_dialog")) {
      HackerText(
        text = "TAP ANY WORKSPACE SERVICE TO LAUNCH",
        color = Hx.dim,
        size = 10.sp
      )
      Spacer(modifier = Modifier.height(10.dp))
      LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 260.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(HudIntents.GOOGLE_WORKSPACE_APPS, key = { it.id }) { entry ->
          val installedIcon = if (entry.packageName.isNotBlank()) rememberAppIcon(entry.packageName) else null
          Column(
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .clickable {
                onSelectEntry(entry)
                onDismiss()
              }
              .padding(vertical = 6.dp, horizontal = 4.dp)
              .testTag("workspace_item_${entry.id}"),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.94f)),
              contentAlignment = Alignment.Center
            ) {
              if (installedIcon != null) {
                Image(
                  bitmap = installedIcon,
                  contentDescription = entry.title,
                  modifier = Modifier.size(30.dp)
                )
              } else {
                val vector = when (entry.id) {
                  "gmail" -> Icons.Default.Email
                  "drive" -> Icons.Default.Cloud
                  "docs" -> Icons.Default.Description
                  "sheets" -> Icons.Default.TableChart
                  "slides" -> Icons.Default.Slideshow
                  "calendar" -> Icons.Default.CalendarMonth
                  "meet" -> Icons.Default.Videocam
                  else -> Icons.Default.Workspaces
                }
                Icon(
                  imageVector = vector,
                  contentDescription = entry.title,
                  tint = Color(0xFF1A73E8),
                  modifier = Modifier.size(24.dp)
                )
              }
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
              text = entry.title.uppercase(),
              color = Hx.green,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              textAlign = TextAlign.Center
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
      ) {
        HackerButton("CLOSE", onDismiss, color = Hx.dim)
      }
    }
  }
}

@Composable
fun DockAppsPickerDialog(
  allApps: List<AppItem>,
  currentDockPackages: List<String>,
  store: MaxStore,
  onSavePackages: (List<String>) -> Unit,
  onDismiss: () -> Unit
) {
  val selected = remember(currentDockPackages) {
    mutableStateListOf<String>().apply { addAll(currentDockPackages) }
  }
  val sortedApps = remember(allApps) {
    allApps.sortedBy { it.displayName.lowercase() }
  }

  HackerDialog(onDismiss = onDismiss, title = "DOCK APPS") {
    Column(modifier = Modifier.testTag("dock_apps_picker_dialog")) {
      HackerText(
        text = "SELECT APPS FOR BOTTOM DOCK [${selected.size}]",
        color = Hx.dim,
        size = 11.sp
      )
      Spacer(modifier = Modifier.height(8.dp))
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 340.dp)
      ) {
        items(sortedApps, key = { it.packageName }) { app ->
          val isChecked = app.packageName in selected
          val icon = app.bitmapIcon ?: rememberAppIcon(app.packageName)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .clickable {
                if (isChecked) {
                  selected.remove(app.packageName)
                } else {
                  selected.add(app.packageName)
                }
              }
              .padding(vertical = 6.dp, horizontal = 4.dp)
              .testTag("dock_picker_app_${app.packageName}"),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (icon != null) {
              Image(
                bitmap = icon,
                contentDescription = app.displayName,
                modifier = Modifier
                  .size(34.dp)
                  .clip(CircleShape)
              )
            } else {
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = app.displayName.take(1).uppercase(),
                  color = Hx.cyan,
                  fontWeight = FontWeight.Bold
                )
              }
            }
            Spacer(modifier = Modifier.width(12.dp))
            HackerText(
              text = store.label(app.packageName, app.displayName),
              color = if (isChecked) Hx.cyan else Hx.green,
              size = 13.sp,
              modifier = Modifier.weight(1f),
              maxLines = 1
            )
            HackerText(
              text = if (isChecked) "[x]" else "[ ]",
              color = if (isChecked) Hx.cyan else Hx.dim,
              size = 14.sp,
              bold = true
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
      ) {
        HackerButton("CANCEL", onDismiss, color = Hx.dim)
        Spacer(modifier = Modifier.width(8.dp))
        HackerButton(
          text = "SAVE",
          onClick = {
            onSavePackages(selected.toList())
            onDismiss()
          },
          modifier = Modifier.testTag("dock_picker_save_button")
        )
      }
    }
  }
}

@Composable
fun DockAppQuickActionDialog(
  app: AppItem,
  onLaunch: () -> Unit,
  onRemoveFromDock: () -> Unit,
  onDismiss: () -> Unit
) {
  HackerDialog(onDismiss = onDismiss, title = app.displayName.uppercase()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("dock_app_action_dialog"),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      DockActionRow(
        label = "OPEN APP",
        icon = Icons.Default.OpenInNew,
        tint = Hx.cyan,
        tag = "dock_action_open_app",
        onClick = {
          onDismiss()
          onLaunch()
        }
      )
      DockActionRow(
        label = "REMOVE FROM DOCK",
        icon = Icons.Default.DeleteOutline,
        tint = Color(0xFFFF6B6B),
        tag = "dock_action_remove_app",
        onClick = {
          onRemoveFromDock()
          onDismiss()
        }
      )
    }
  }
}

@Composable
private fun DockActionRow(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  tint: Color,
  tag: String,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 12.dp)
      .testTag(tag),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
    Spacer(modifier = Modifier.width(10.dp))
    HackerText(text = label, color = tint, size = 12.sp, bold = true)
  }
}
