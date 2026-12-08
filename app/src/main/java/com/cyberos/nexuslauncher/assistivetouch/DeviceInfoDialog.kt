package com.cyberos.nexuslauncher.assistivetouch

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.WarningAmber

@Composable
fun DeviceInfoDialog(
  specs: DeviceFullSpecs,
  onDismiss: () -> Unit,
  onRamBoost: () -> Unit,
  modifier: Modifier = Modifier
) {
  val theme = LauncherTheme.colors

  AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      Button(
        onClick = onDismiss,
        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
        shape = RoundedCornerShape(10.dp)
      ) {
        Text("CLOSE", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
      }
    },
    dismissButton = {
      Button(
        onClick = {
          onRamBoost()
          onDismiss()
        },
        colors = ButtonDefaults.buttonColors(containerColor = MatrixGreen.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(10.dp)
      ) {
        Icon(Icons.Default.Speed, contentDescription = null, tint = MatrixGreen, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("BOOST RAM", color = MatrixGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
      }
    },
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.DeveloperBoard, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "DEVICE TELEMETRY & SPECS",
            style = MaterialTheme.typography.titleMedium,
            color = NeonCyan,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            letterSpacing = 1.sp
          )
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Model & OS
        SpecCard(
          title = "DEVICE & PLATFORM",
          items = listOf(
            SpecItem("Model", "${specs.manufacturer} ${specs.deviceModel}", Icons.Default.PhoneAndroid),
            SpecItem("Android OS", "Android ${specs.androidVersion} (API ${specs.apiLevel})", Icons.Default.DeveloperBoard),
            SpecItem("CPU", "${specs.cpuCores} Cores (${specs.cpuArch})", Icons.Default.Memory),
            SpecItem("Network", specs.networkType, Icons.Default.Wifi)
          ),
          accentColor = NeonCyan
        )

        // RAM Details
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0F172A).copy(alpha = 0.8f))
            .border(1.dp, MatrixGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(12.dp)
        ) {
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "RAM (MEMORY)",
                color = MatrixGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
              )
              Text(
                text = "${specs.ramPercentage}% USED",
                color = MatrixGreen,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
              progress = { specs.ramPercentage / 100f },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
              color = MatrixGreen,
              trackColor = MatrixGreen.copy(alpha = 0.2f),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Used: ${specs.usedRamMb} MB",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 10.sp
              )
              Text(
                text = "Free: ${specs.freeRamMb} MB",
                color = MatrixGreen,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Total: ${specs.totalRamMb} MB",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 10.sp
              )
            }
          }
        }

        // Storage Details
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0F172A).copy(alpha = 0.8f))
            .border(1.dp, ElectricBlue.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(12.dp)
        ) {
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "INTERNAL STORAGE",
                color = ElectricBlue,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
              )
              Text(
                text = "${specs.storagePercentage}% USED",
                color = ElectricBlue,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
              progress = { specs.storagePercentage / 100f },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
              color = ElectricBlue,
              trackColor = ElectricBlue.copy(alpha = 0.2f),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "Used: ${"%.1f".format(specs.usedStorageGb)} GB",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 10.sp
              )
              Text(
                text = "Free: ${"%.1f".format(specs.freeStorageGb)} GB",
                color = ElectricBlue,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Total: ${"%.1f".format(specs.totalStorageGb)} GB",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 10.sp
              )
            }
          }
        }

        // Battery & Thermal
        SpecCard(
          title = "BATTERY & THERMAL",
          items = listOf(
            SpecItem("Battery Level", "${specs.batteryPercent}% (${if (specs.isCharging) "Charging ⚡" else "Discharging"})", Icons.Default.BatteryChargingFull),
            SpecItem("Temperature", "${specs.batteryTempCelsius} °C (${if (specs.batteryTempCelsius > 39f) "Hot" else "Optimal"})", Icons.Default.Thermostat),
            SpecItem("Voltage", "${specs.batteryVoltageMv} mV", Icons.Default.Speed)
          ),
          accentColor = WarningAmber
        )
      }
    },
    containerColor = Color(0xFF090D16),
    shape = RoundedCornerShape(20.dp)
  )
}

private data class SpecItem(val label: String, val value: String, val icon: ImageVector)

@Composable
private fun SpecCard(title: String, items: List<SpecItem>, accentColor: Color) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(Color(0xFF0F172A).copy(alpha = 0.8f))
      .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
      .padding(12.dp)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        text = title,
        color = accentColor,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp
      )
      items.forEach { item ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(item.icon, contentDescription = null, tint = accentColor.copy(alpha = 0.8f), modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(item.label, color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
          }
          Text(item.value, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp)
        }
      }
    }
  }
}
