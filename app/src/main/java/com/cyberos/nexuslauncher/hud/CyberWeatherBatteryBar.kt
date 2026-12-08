package com.cyberos.nexuslauncher.hud

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.BatteryFull
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.LocalThemeAssets
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import com.cyberos.nexuslauncher.ui.theme.ThemedSurface
import com.cyberos.nexuslauncher.ui.theme.WarningAmber

/**
 * Cyberpunk Telemetry HUD Bar positioned directly above the Orbit Ring.
 * Displays:
 *  - Temperature & Weather (with live condition icon and refresh feedback)
 *  - Battery percentage & status (with dynamic charging bolt and segmented fuel bar)
 */
@Composable
fun CyberWeatherBatteryBar(
  weather: CyberWeather,
  batteryLevel: Int,
  isCharging: Boolean,
  accentColor: Color = NeonCyan,
  onWeatherClick: () -> Unit,
  onBatteryClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  // Pulse animation ONLY when device is charging to avoid unnecessary recomposition
  val pulseAlpha = if (isCharging) {
    val infiniteTransition = rememberInfiniteTransition(label = "hud_metrics_fx")
    infiniteTransition.animateFloat(
      initialValue = 0.5f,
      targetValue = 1.0f,
      animationSpec = infiniteRepeatable(
        animation = tween(1200, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse
      ),
      label = "pulse_alpha"
    ).value
  } else 1.0f

  // Color code battery by level
  val batteryColor by animateColorAsState(
    targetValue = when {
      isCharging -> MatrixGreen
      batteryLevel > 50 -> MatrixGreen
      batteryLevel > 20 -> WarningAmber
      else -> Color(0xFFFF1744)
    },
    label = "battery_color"
  )

  // Weather icon based on condition string
  val weatherIcon = when {
    weather.condition.contains("CLEAR", ignoreCase = true) || weather.condition.contains("SUNNY", ignoreCase = true) -> Icons.Default.WbSunny
    weather.condition.contains("DRIZZLE", ignoreCase = true) || weather.condition.contains("RAIN", ignoreCase = true) -> Icons.Default.WaterDrop
    weather.condition.contains("NIGHT", ignoreCase = true) -> Icons.Default.NightsStay
    else -> Icons.Default.Cloud
  }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 8.dp, vertical = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    val theme = LauncherTheme.colors
    val themeAssets = LocalThemeAssets.current

    // 1. Weather Telemetry Chip (Temperature + Condition)
    ThemedSurface(
      bg = themeAssets.weatherWidgetBg,
      shape = RoundedCornerShape(12.dp),
      borderColor = accentColor,
      scrimAlpha = 0.48f,
      imageTestTag = "weather_widget_themed_bg",
      modifier = Modifier
        .clip(RoundedCornerShape(12.dp))
        .then(
          if (themeAssets.weatherWidgetBg == null) {
            Modifier
              .background(theme.card.copy(alpha = 0.85f))
              .border(1.dp, theme.cardBorder, RoundedCornerShape(12.dp))
          } else Modifier
        )
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true, color = accentColor)
        ) { onWeatherClick() }
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.15f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = weatherIcon,
            contentDescription = "Weather Icon",
            tint = accentColor,
            modifier = Modifier.size(15.dp)
          )
        }

        Spacer(modifier = Modifier.width(7.dp))

        Column {
          val textGlow = com.cyberos.nexuslauncher.ui.theme.LauncherTheme.textGlowEnabled
          val isGlowOn = com.cyberos.nexuslauncher.ui.theme.LauncherTheme.isGlowActive
          Row(verticalAlignment = Alignment.Bottom) {
            Text(
              text = "${weather.temperatureC}°C",
              style = MaterialTheme.typography.labelMedium.copy(
                shadow = if (textGlow && isGlowOn) androidx.compose.ui.graphics.Shadow(
                  color = accentColor.copy(alpha = 0.85f),
                  blurRadius = 6f
                ) else null
              ),
              fontWeight = FontWeight.Bold,
              color = if (themeAssets.weatherWidgetBg != null) Color.White else theme.textColor,
              fontFamily = FontFamily.Monospace,
              fontSize = 12.5.sp
            )
          }
          Text(
            text = weather.condition,
            style = MaterialTheme.typography.labelSmall,
            color = when {
              themeAssets.weatherWidgetBg != null -> Color.White.copy(alpha = 0.86f)
              isGlowOn -> accentColor.copy(alpha = 0.85f)
              else -> theme.textSecondary
            },
            fontFamily = FontFamily.Monospace,
            fontSize = 8.5.sp,
            letterSpacing = 0.5.sp
          )
        }
      }
    }

    // 2. Central Mini Telemetry Dividers
    Canvas(
      modifier = Modifier
        .weight(1f)
        .height(18.dp)
        .padding(horizontal = 8.dp)
    ) {
      val y = size.height / 2f
      drawLine(
        color = accentColor.copy(alpha = 0.25f),
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = 1.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
      )
    }

    // 3. Battery Telemetry Chip (Percentage + Gauge + Charging)
    ThemedSurface(
      bg = themeAssets.chargingWidgetBg,
      shape = RoundedCornerShape(12.dp),
      borderColor = if (isCharging) MatrixGreen else batteryColor,
      scrimAlpha = 0.48f,
      imageTestTag = "charging_widget_themed_bg",
      modifier = Modifier
        .clip(RoundedCornerShape(12.dp))
        .then(
          if (themeAssets.chargingWidgetBg == null) {
            Modifier
              .background(theme.card.copy(alpha = 0.85f))
              .border(1.dp, batteryColor.copy(alpha = if (isCharging) pulseAlpha else 0.45f), RoundedCornerShape(12.dp))
          } else Modifier
        )
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true, color = batteryColor)
        ) { onBatteryClick() }
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(batteryColor.copy(alpha = if (isCharging) 0.25f * pulseAlpha else 0.15f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = if (isCharging) Icons.Default.Bolt else Icons.Outlined.BatteryFull,
            contentDescription = "Battery Status",
            tint = batteryColor,
            modifier = Modifier.size(15.dp)
          )
        }

        Spacer(modifier = Modifier.width(7.dp))

        Column(horizontalAlignment = Alignment.End) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = "$batteryLevel%",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = batteryColor,
              fontFamily = FontFamily.Monospace,
              fontSize = 12.5.sp
            )
          }
          Text(
            text = if (isCharging) "CHARGING" else "PWR CELL",
            style = MaterialTheme.typography.labelSmall,
            color = if (isCharging) MatrixGreen else (if (themeAssets.chargingWidgetBg != null) Color.White.copy(alpha = 0.86f) else TextSecondary),
            fontFamily = FontFamily.Monospace,
            fontSize = 8.5.sp,
            letterSpacing = 0.5.sp
          )
        }
      }
    }
  }
}
