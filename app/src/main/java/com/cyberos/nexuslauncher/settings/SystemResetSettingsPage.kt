package com.cyberos.nexuslauncher.settings

import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SystemResetSettingsPage(
  settingsRepo: LauncherSettingsRepository,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current

  val removedPrefs = remember {
    context.getSharedPreferences("orbit_ring_removed", Context.MODE_PRIVATE)
  }
  var removedCount by remember {
    mutableIntStateOf(removedPrefs.getStringSet("removed_packages", emptySet())?.size ?: 0)
  }
  androidx.compose.runtime.DisposableEffect(removedPrefs) {
    val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
      if (key == null || key == "removed_packages") {
        removedCount = removedPrefs.getStringSet("removed_packages", emptySet())?.size ?: 0
      }
    }
    removedPrefs.registerOnSharedPreferenceChangeListener(listener)
    onDispose {
      removedPrefs.unregisterOnSharedPreferenceChangeListener(listener)
    }
  }

  var showResetConfirmDialog by remember { mutableStateOf(false) }
  var resetSuccessFeedback by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    CyberSettingsSectionLabel("System Information")

    CyberSettingsGroup {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Security,
            contentDescription = null,
            tint = CyberSettingsPalette.Accent,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(14.dp))
          Column {
            Text(
              text = "CyberOS System Core",
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium
            )
            Text(
              text = "Kernel Build v2.4.0-NEXUS",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.5.sp
            )
          }
        }

        Text(
          text = "ONLINE",
          color = CyberSettingsPalette.Accent,
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold,
          fontFamily = FontFamily.Monospace
        )
      }

      CyberSettingsDivider(insetStart = false)

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        TelemetryMiniStat("STATUS", "ONLINE", CyberSettingsPalette.Accent)
        TelemetryMiniStat("ENGINE", "COMPOSE M3", CyberSettingsPalette.TextPrimary)
        TelemetryMiniStat("SANDBOX", "ACTIVE", CyberSettingsPalette.Accent)
      }
    }

    CyberSettingsSectionLabel("Apps & Storage")

    CyberSettingsGroup {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Apps,
            contentDescription = null,
            tint = CyberSettingsPalette.IconDefault,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(14.dp))
          Column {
            Text(
              text = "Restore Orbit Ring Apps",
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium
            )
            Text(
              text = if (removedCount > 0) "$removedCount apps hidden from ring" else "All installed apps available in Orbit",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.5.sp
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
          onClick = {
            removedPrefs.edit()
              .remove("removed_packages")
              .remove("has_seeded_initial_ring")
              .apply()
            removedCount = 0
          },
          enabled = removedCount > 0,
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (removedCount > 0) CyberSettingsPalette.AccentSubtle else CyberSettingsPalette.SurfaceElevated,
            contentColor = if (removedCount > 0) CyberSettingsPalette.Accent else CyberSettingsPalette.TextMuted,
            disabledContentColor = CyberSettingsPalette.TextMuted
          ),
          border = BorderStroke(
            0.8.dp,
            if (removedCount > 0) CyberSettingsPalette.AccentBorder else CyberSettingsPalette.Border
          )
        ) {
          Icon(
            imageVector = if (removedCount > 0) Icons.Default.Refresh else Icons.Default.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (removedCount > 0) "Restore $removedCount Apps to Ring" else "Orbit Ring Fully Populated",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium
          )
        }
      }
    }

    CyberSettingsSectionLabel("Reset")

    CyberSettingsGroup {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.RestartAlt,
            contentDescription = null,
            tint = CyberSettingsPalette.Danger,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(14.dp))
          Column {
            Text(
              text = "Factory Reset Configuration",
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium
            )
            Text(
              text = "Revert ring scale, speed, telemetry and animation to defaults",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.5.sp
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
          onClick = { showResetConfirmDialog = true },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CyberSettingsPalette.Danger.copy(alpha = 0.08f),
            contentColor = CyberSettingsPalette.Danger
          ),
          border = BorderStroke(0.8.dp, CyberSettingsPalette.Danger.copy(alpha = 0.45f))
        ) {
          Icon(
            imageVector = Icons.Default.RestartAlt,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Reset All Settings to Default",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
          )
        }

        if (resetSuccessFeedback) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Settings restored to default presets",
            color = CyberSettingsPalette.Accent,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
          )
        }
      }
    }
  }

  if (showResetConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showResetConfirmDialog = false },
      title = {
        Text(
          text = "Reset Settings?",
          fontWeight = FontWeight.SemiBold,
          color = CyberSettingsPalette.TextPrimary
        )
      },
      text = {
        Text(
          text = "Are you sure you want to reset all launcher preferences (ring size, icon scale, rotation speed, animations, and telemetry) to defaults?",
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 13.sp
        )
      },
      confirmButton = {
        Button(
          onClick = {
            settingsRepo.resetToDefaults()
            showResetConfirmDialog = false
            resetSuccessFeedback = true
          },
          colors = ButtonDefaults.buttonColors(containerColor = CyberSettingsPalette.Danger)
        ) {
          Text("Reset", fontWeight = FontWeight.SemiBold, color = Color.White)
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showResetConfirmDialog = false },
          border = BorderStroke(0.8.dp, CyberSettingsPalette.Border)
        ) {
          Text("Cancel", color = CyberSettingsPalette.TextPrimary)
        }
      },
      containerColor = CyberSettingsPalette.Surface
    )
  }
}

@Composable
private fun TelemetryMiniStat(label: String, value: String, valueColor: Color) {
  Column {
    Text(
      text = label,
      color = CyberSettingsPalette.TextMuted,
      fontSize = 9.5.sp,
      fontWeight = FontWeight.Medium,
      letterSpacing = 0.6.sp
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = value,
      color = valueColor,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.SemiBold,
      fontFamily = FontFamily.Monospace
    )
  }
}
