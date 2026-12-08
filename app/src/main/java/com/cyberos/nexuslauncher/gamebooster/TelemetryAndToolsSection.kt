package com.cyberos.nexuslauncher.gamebooster

import android.content.Context
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.hud.HudIntents
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import com.cyberos.nexuslauncher.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Telemetry, Network, Distraction Control, Tools & Statistics Section.
 * Implements Features 7-27, 28-35, 44-50, 52-54.
 */

// ----------------------------------------------------
// 1. PERFORMANCE & DEVICE TELEMETRY GAUGES (Features 7 - 16)
// ----------------------------------------------------
@Composable
fun PerformanceTelemetrySection(
  telemetry: RealtimeTelemetry,
  theme: GamingHudTheme,
  onPurgeRam: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    // 4 Key Metric Circular Gauges: FPS, CPU, GPU, RAM
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      MetricDial(
        label = "FPS METER",
        value = "${telemetry.fps.toInt()}",
        subtext = "FRAME RATE",
        color = theme.primary,
        modifier = Modifier.weight(1f)
      )
      MetricDial(
        label = "CPU LOAD",
        value = "${telemetry.cpuLoadPercent}%",
        subtext = "OCTA-CORE",
        color = NeonCyan,
        modifier = Modifier.weight(1f)
      )
      MetricDial(
        label = "GPU LOAD",
        value = "${telemetry.gpuLoadPercent}%",
        subtext = "RENDER FREQ",
        color = WarningAmber,
        modifier = Modifier.weight(1f)
      )
      MetricDial(
        label = "RAM USAGE",
        value = "${telemetry.ramUsedPercent}%",
        subtext = "${telemetry.ramUsedMb} MB",
        color = MatrixGreen,
        modifier = Modifier.weight(1f)
      )
    }

    // Thermal & Device Health Card (Features 11 - 15)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      // CPU & Battery Temp
      Column(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(12.dp))
          .background(Color.White.copy(alpha = 0.04f))
          .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
          .padding(10.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Thermostat,
            contentDescription = null,
            tint = WarningAmber,
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = "THERMALS", color = WarningAmber, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "CPU: ${telemetry.cpuTempCelsius.toInt()}°C",
          color = Color.White,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace
        )
        Text(
          text = "Battery: ${telemetry.batteryTempCelsius.toInt()}°C (${telemetry.batteryHealth})",
          color = TextSecondary,
          fontSize = 9.sp
        )
      }

      // Battery & Storage
      Column(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(12.dp))
          .background(Color.White.copy(alpha = 0.04f))
          .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
          .padding(10.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.BatteryChargingFull,
            contentDescription = null,
            tint = MatrixGreen,
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = "POWER & DISK", color = MatrixGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Battery: ${telemetry.batteryLevel}% ${if (telemetry.isBatteryCharging) "⚡" else ""}",
          color = Color.White,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace
        )
        Text(
          text = "Storage: ${String.format(Locale.US, "%.1f", telemetry.storageUsedGb)} / ${String.format(Locale.US, "%.0f", telemetry.storageTotalGb)} GB",
          color = TextSecondary,
          fontSize = 9.sp
        )
      }
    }

    // Quick RAM Purge Action Banner (Feature 6 & 7)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(theme.primary.copy(alpha = 0.12f))
        .border(1.dp, theme.primary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
        .clickable { onPurgeRam() }
        .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Memory,
            contentDescription = null,
            tint = theme.primary,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Active RAM: ${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB",
            color = TextPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
          )
        }

        Text(
          text = "CLEAN CACHE ❯",
          color = theme.primary,
          fontSize = 9.5.sp,
          fontWeight = FontWeight.ExtraBold
        )
      }
    }
  }
}

@Composable
private fun MetricDial(
  label: String,
  value: String,
  subtext: String,
  color: Color,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(Color.White.copy(alpha = 0.04f))
      .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
      .padding(horizontal = 4.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Text(
      text = label,
      color = color,
      fontSize = 7.5.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.5.sp
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = value,
      color = Color.White,
      fontSize = 14.sp,
      fontWeight = FontWeight.ExtraBold,
      fontFamily = FontFamily.Monospace
    )
    Spacer(modifier = Modifier.height(1.dp))
    Text(
      text = subtext,
      color = TextSecondary,
      fontSize = 7.sp,
      maxLines = 1
    )
  }
}

// ----------------------------------------------------
// 2. NETWORK ACCELERATOR (Features 17 - 21)
// ----------------------------------------------------
@Composable
fun NetworkAcceleratorSection(
  telemetry: RealtimeTelemetry,
  theme: GamingHudTheme,
  onToggleGamingNet: (Boolean) -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    // Live Ping & Network Transport Card (Features 17, 19, 20)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      // Ping Meter
      val pingColor = when {
        telemetry.pingMs < 45 -> MatrixGreen
        telemetry.pingMs < 90 -> WarningAmber
        else -> Color.Red
      }
      Column(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(12.dp))
          .background(pingColor.copy(alpha = 0.12f))
          .border(1.2.dp, pingColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
          .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text(text = "LIVE LATENCY", color = pingColor, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "${telemetry.pingMs} ms",
          color = Color.White,
          fontSize = 20.sp,
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace
        )
        Text(
          text = "${telemetry.networkStability} QUALITY",
          color = pingColor,
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold
        )
      }

      // Speeds & Type
      Column(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(12.dp))
          .background(Color.White.copy(alpha = 0.04f))
          .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
          .padding(12.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.SignalCellularAlt,
            contentDescription = null,
            tint = theme.primary,
            modifier = Modifier.size(14.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = telemetry.networkType, color = theme.primary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "↓ ${String.format(Locale.US, "%.1f", telemetry.netSpeedDownKbps)} KB/s",
          color = MatrixGreen,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace
        )
        Text(
          text = "↑ ${String.format(Locale.US, "%.1f", telemetry.netSpeedUpKbps)} KB/s",
          color = NeonCyan,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace
        )
      }
    }

    // Gaming Network Low-Latency Mode Switch (Feature 21)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(Color.White.copy(alpha = 0.05f))
        .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Gaming Network Mode",
          color = TextPrimary,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "Prioritizes UDP game packets & cuts background sync jitter.",
          color = TextSecondary,
          fontSize = 8.5.sp
        )
      }
      Switch(
        checked = telemetry.gamingNetworkMode,
        onCheckedChange = onToggleGamingNet,
        colors = SwitchDefaults.colors(checkedThumbColor = theme.primary, checkedTrackColor = theme.primary.copy(alpha = 0.35f))
      )
    }
  }
}

// ----------------------------------------------------
// 3. DISTRACTION CONTROL (Features 22 - 27)
// ----------------------------------------------------
@Composable
fun DistractionControlSection(
  telemetry: RealtimeTelemetry,
  theme: GamingHudTheme,
  manager: GameBoosterManager,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    ControlToggleRow(
      title = "Gaming Do Not Disturb (DND)",
      desc = "Mute notifications and priority alerts while playing",
      icon = Icons.Default.NotificationsOff,
      checked = telemetry.isGamingDndActive,
      activeColor = WarningAmber,
      onToggle = { manager.toggleDnd() }
    )

    ControlToggleRow(
      title = "Notification Blocking",
      desc = "Block floating heads-up popups during games",
      icon = Icons.Default.Shield,
      checked = telemetry.isNotificationBlocked,
      activeColor = theme.primary,
      onToggle = { manager.toggleNotificationBlocking() }
    )

    ControlToggleRow(
      title = "Incoming Call Protection",
      desc = "Screen calls to prevent full-screen interruption",
      icon = Icons.Default.PhoneDisabled,
      checked = telemetry.isCallProtected,
      activeColor = Color(0xFFFF5252),
      onToggle = { manager.toggleCallProtection() }
    )

    ControlToggleRow(
      title = "Accidental Touch Protection",
      desc = "Locks gestures and navigation bar on device edges",
      icon = Icons.Default.TouchApp,
      checked = telemetry.isTouchProtected,
      activeColor = MatrixGreen,
      onToggle = { manager.toggleTouchProtection() }
    )

    ControlToggleRow(
      title = "Screen Brightness Lock",
      desc = "Locks brightness to optimal gaming setting",
      icon = Icons.Default.BrightnessMedium,
      checked = telemetry.isBrightnessLocked,
      activeColor = WarningAmber,
      onToggle = { manager.toggleBrightnessLock() }
    )

    ControlToggleRow(
      title = "Screen Rotation Lock",
      desc = "Prevents auto-flipping orientation while playing",
      icon = Icons.Default.ScreenRotation,
      checked = telemetry.isRotationLocked,
      activeColor = NeonCyan,
      onToggle = { manager.toggleRotationLock() }
    )
  }
}

@Composable
private fun ControlToggleRow(
  title: String,
  desc: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  checked: Boolean,
  activeColor: Color,
  onToggle: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(Color.White.copy(alpha = 0.04f))
      .border(1.dp, if (checked) activeColor.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
      .clickable { onToggle() }
      .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier
          .size(30.dp)
          .clip(CircleShape)
          .background(if (checked) activeColor.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (checked) activeColor else TextSecondary,
          modifier = Modifier.size(16.dp)
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column {
        Text(text = title, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(text = desc, color = TextSecondary, fontSize = 8.sp)
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = { onToggle() },
      colors = SwitchDefaults.colors(
        checkedThumbColor = activeColor,
        checkedTrackColor = activeColor.copy(alpha = 0.35f)
      )
    )
  }
}

// ----------------------------------------------------
// 4. GAMING TOOLS & CHARTS (Features 28 - 35, 44 - 49)
// ----------------------------------------------------
@Composable
fun StatsAndChartsSection(
  fpsHistory: List<FpsHistoryPoint>,
  tempHistory: List<TempHistoryPoint>,
  sessionHistory: List<GameSessionStats>,
  theme: GamingHudTheme,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // FPS History Canvas Chart (Feature 45)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(Color.White.copy(alpha = 0.04f))
        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
        .padding(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "REAL-TIME FPS STABILITY",
          color = theme.primary,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "TARGET: 120 FPS",
          color = MatrixGreen,
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Canvas Line Chart
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(65.dp)
      ) {
        if (fpsHistory.size > 1) {
          val maxVal = 120f
          val stepX = size.width / (fpsHistory.size - 1)
          val path = Path()

          fpsHistory.forEachIndexed { i, pt ->
            val x = i * stepX
            val y = size.height - (pt.fps / maxVal) * size.height
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
          }

          drawPath(
            path = path,
            color = theme.primary,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
          )
        }
      }
    }

    // Recent Game Session Summaries (Feature 49)
    Text(
      text = "GAME SESSION SUMMARIES (${sessionHistory.size})",
      color = TextSecondary,
      fontSize = 9.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 1.sp
    )

    if (sessionHistory.isEmpty()) {
      Text(
        text = "Launch any game from the Vault to generate automated telemetry session logs.",
        color = TextSecondary,
        fontSize = 9.sp
      )
    } else {
      sessionHistory.take(5).forEach { session ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .padding(10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column {
            Text(
              text = session.gameName,
              color = TextPrimary,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "${session.durationSeconds / 60}m ${session.durationSeconds % 60}s • Avg ${session.avgFps.toInt()} FPS",
              color = TextSecondary,
              fontSize = 8.5.sp
            )
          }

          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = "${session.ramFreedMb} MB Freed",
              color = theme.primary,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Peak: ${session.peakTemp.toInt()}°C",
              color = WarningAmber,
              fontSize = 8.5.sp
            )
          }
        }
      }
    }
  }
}
