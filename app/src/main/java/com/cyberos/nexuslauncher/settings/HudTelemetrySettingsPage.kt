package com.cyberos.nexuslauncher.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HudTelemetrySettingsPage(
  settingsRepo: LauncherSettingsRepository,
  modifier: Modifier = Modifier
) {
  val settings by settingsRepo.settings.collectAsState()

  val activeCount = listOf(
    settings.showOrbitTicks,
    settings.enableHudScanner,
    settings.showWeatherBatteryHud
  ).count { it }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // Clean Status Summary Row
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
            imageVector = Icons.Default.Sensors,
            contentDescription = null,
            tint = if (activeCount > 0) CyberSettingsPalette.Accent else CyberSettingsPalette.IconDefault,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(14.dp))
          Column {
            Text(
              text = "HUD Sensor Telemetry",
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium
            )
            Text(
              text = "$activeCount of 3 sub-systems active",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.5.sp
            )
          }
        }

        Text(
          text = if (activeCount > 0) "ONLINE" else "STANDBY",
          color = if (activeCount > 0) CyberSettingsPalette.Accent else CyberSettingsPalette.TextMuted,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.SemiBold
        )
      }
    }

    CyberSettingsSectionLabel("HUD Modules")

    CyberSettingsGroup {
      CyberSettingsSwitchRow(
        icon = Icons.Default.Timer,
        title = "Outer Orbit Compass Ticks",
        subtitle = "60-second compass ticks around the HUD perimeter",
        checked = settings.showOrbitTicks,
        onCheckedChange = { settingsRepo.updateShowTicks(it) }
      )

      CyberSettingsDivider(insetStart = true)

      CyberSettingsSwitchRow(
        icon = Icons.Default.Radar,
        title = "Holographic Scanner Sweep",
        subtitle = "Continuous radar scanline sweeping across the display",
        checked = settings.enableHudScanner,
        onCheckedChange = { settingsRepo.updateEnableHudScanner(it) }
      )

      CyberSettingsDivider(insetStart = true)

      CyberSettingsSwitchRow(
        icon = Icons.Default.BatteryChargingFull,
        title = "Weather & Battery Telemetry",
        subtitle = "Live temperature, weather condition and battery cell indicator",
        checked = settings.showWeatherBatteryHud,
        onCheckedChange = { settingsRepo.updateShowWeatherBatteryHud(it) }
      )
    }
  }
}
