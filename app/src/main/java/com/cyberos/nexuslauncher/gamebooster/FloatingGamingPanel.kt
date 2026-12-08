package com.cyberos.nexuslauncher.gamebooster

import android.content.Context
import java.util.Locale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.hud.HudIntents
import com.cyberos.nexuslauncher.ui.pulsingCyberGlow
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import com.cyberos.nexuslauncher.ui.theme.WarningAmber
import kotlin.math.roundToInt

/**
 * High-tech In-Game Floating Gaming Panel (Feature 28 & 51).
 * Can be dragged on screen, toggled to expand a floating HUD containing:
 * - Live FPS & Ping
 * - Instant One-Tap Boost
 * - DND & Notification blocker quick toggle
 * - Screenshot trigger
 * - Quick Volume & Brightness sliders
 * - In-game Stopwatch & Respawn Countdown Timer
 * - Quick App Switcher dock
 */
@Composable
fun FloatingGamingPanel(
  manager: GameBoosterManager,
  theme: GamingHudTheme,
  onClosePanel: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current

  val telemetry by manager.telemetry.collectAsState()
  val stopwatchSec by manager.stopwatchSeconds.collectAsState()
  val isStopwatchRunning by manager.isStopwatchRunning.collectAsState()
  val timerSec by manager.timerRemainingSeconds.collectAsState()
  val isTimerRunning by manager.isTimerRunning.collectAsState()

  var isExpanded by remember { mutableStateOf(false) }
  var offsetX by remember { mutableFloatStateOf(16f) }
  var offsetY by remember { mutableFloatStateOf(160f) }

  var currentVolume by remember { mutableFloatStateOf(manager.getVolumeLevel()) }
  var currentBrightness by remember { mutableFloatStateOf(telemetry.lockedBrightness) }

  val infiniteTransition = rememberInfiniteTransition(label = "floating_pulse")
  val pulseGlow by infiniteTransition.animateFloat(
    initialValue = 0.5f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(1200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "glow_anim"
  )

  Box(
    modifier = modifier
      .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
      .pointerInput(Unit) {
        detectDragGestures { change, dragAmount ->
          change.consume()
          offsetX += dragAmount.x
          offsetY += dragAmount.y
        }
      }
  ) {
    if (!isExpanded) {
      // Compact Floating Pill: Shows Live FPS + Pulse Icon
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .pulsingCyberGlow(
            color = theme.primary,
            isCircular = false,
            cornerRadius = 24.dp,
            spread = 3.dp,
            minAlpha = 0.2f,
            maxAlpha = 0.6f
          )
          .clip(RoundedCornerShape(24.dp))
          .background(CyberBlack.copy(alpha = 0.88f))
          .border(1.5.dp, theme.primary.copy(alpha = pulseGlow), RoundedCornerShape(24.dp))
          .clickable {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            isExpanded = true
          }
          .padding(horizontal = 12.dp, vertical = 7.dp)
      ) {
        Icon(
          imageVector = Icons.Default.SportsEsports,
          contentDescription = "Game Panel",
          tint = theme.primary,
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "${telemetry.fps.toInt()} FPS",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White,
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace,
          fontSize = 11.sp
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "${telemetry.pingMs}ms",
          style = MaterialTheme.typography.labelSmall,
          color = if (telemetry.pingMs < 50) MatrixGreen else WarningAmber,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace,
          fontSize = 10.sp
        )
      }
    } else {
      // Expanded Floating Gaming Panel
      Column(
        modifier = Modifier
          .width(310.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(CyberBlack.copy(alpha = 0.96f))
          .border(1.5.dp, theme.primary, RoundedCornerShape(18.dp))
          .padding(14.dp)
      ) {
        // Header: Title & Close
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.SportsEsports,
              contentDescription = null,
              tint = theme.primary,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "CYBER GAMING OVERLAY",
              style = MaterialTheme.typography.titleSmall,
              color = theme.primary,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              letterSpacing = 1.sp
            )
          }

          IconButton(
            onClick = { isExpanded = false },
            modifier = Modifier.size(24.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close",
              tint = TextSecondary,
              modifier = Modifier.size(16.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live Telemetry Bar in Overlay
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(theme.primary.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Speed,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${telemetry.fps.toInt()} FPS",
              color = Color.White,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              fontFamily = FontFamily.Monospace
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Wifi,
              contentDescription = null,
              tint = if (telemetry.pingMs < 50) MatrixGreen else WarningAmber,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${telemetry.pingMs} ms",
              color = if (telemetry.pingMs < 50) MatrixGreen else WarningAmber,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              fontFamily = FontFamily.Monospace
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Thermostat,
              contentDescription = null,
              tint = WarningAmber,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "${telemetry.cpuTempCelsius.toInt()}°C",
              color = WarningAmber,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              fontFamily = FontFamily.Monospace
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Actions Grid (One-Tap Boost, DND, Screenshot)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          // Instant Boost
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(theme.primary.copy(alpha = 0.2f))
              .border(1.dp, theme.primary.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                manager.performOneTapBoost()
              }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = Icons.Default.RocketLaunch,
                contentDescription = "Boost",
                tint = theme.primary,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "BOOST",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp
              )
            }
          }

          // DND Toggle
          val isDnd = telemetry.isGamingDndActive
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(if (isDnd) WarningAmber.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
              .border(
                1.dp,
                if (isDnd) WarningAmber else Color.White.copy(alpha = 0.2f),
                RoundedCornerShape(10.dp)
              )
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                manager.toggleDnd()
              }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = Icons.Default.NotificationsOff,
                contentDescription = "DND",
                tint = if (isDnd) WarningAmber else TextSecondary,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = if (isDnd) "DND ON" else "DND OFF",
                color = if (isDnd) WarningAmber else TextSecondary,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp
              )
            }
          }

          // Screenshot Shortcut
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(Color.White.copy(alpha = 0.08f))
              .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                HudIntents.launchCamera(context)
              }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = Icons.Default.PhotoCamera,
                contentDescription = "Screenshot",
                tint = NeonCyan,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "CAPTURE",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Volume & Brightness Quick Sliders
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
          // Volume
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.VolumeUp,
              contentDescription = "Volume",
              tint = theme.primary,
              modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Slider(
              value = currentVolume,
              onValueChange = {
                currentVolume = it
                manager.adjustVolume((it - manager.getVolumeLevel()))
              },
              modifier = Modifier.weight(1f).height(24.dp),
              colors = SliderDefaults.colors(
                thumbColor = theme.primary,
                activeTrackColor = theme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.15f)
              )
            )
          }

          // Brightness
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
          ) {
            Icon(
              imageVector = Icons.Default.BrightnessMedium,
              contentDescription = "Brightness",
              tint = WarningAmber,
              modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Slider(
              value = currentBrightness,
              onValueChange = {
                currentBrightness = it
                manager.setLockedBrightness(it)
              },
              modifier = Modifier.weight(1f).height(24.dp),
              colors = SliderDefaults.colors(
                thumbColor = WarningAmber,
                activeTrackColor = WarningAmber,
                inactiveTrackColor = Color.White.copy(alpha = 0.15f)
              )
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // In-Game Stopwatch & Countdown Respawn Timer
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          // Stopwatch
          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(Color.White.copy(alpha = 0.05f))
              .border(0.8.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
              .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = "STOPWATCH",
              color = TextSecondary,
              fontSize = 8.sp,
              fontWeight = FontWeight.Bold
            )
            val min = stopwatchSec / 60
            val sec = stopwatchSec % 60
            Text(
              text = String.format(Locale.US, "%02d:%02d", min, sec),
              color = Color.White,
              fontSize = 14.sp,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              Box(
                modifier = Modifier
                  .size(24.dp)
                  .clip(CircleShape)
                  .background(theme.primary.copy(alpha = 0.2f))
                  .clickable {
                    if (isStopwatchRunning) manager.pauseStopwatch() else manager.startStopwatch()
                  },
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = if (isStopwatchRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                  contentDescription = null,
                  tint = theme.primary,
                  modifier = Modifier.size(12.dp)
                )
              }
              Box(
                modifier = Modifier
                  .size(24.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.1f))
                  .clickable { manager.resetStopwatch() },
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = null,
                  tint = TextSecondary,
                  modifier = Modifier.size(12.dp)
                )
              }
            }
          }

          // Respawn Timer (3 min preset or custom)
          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(Color.White.copy(alpha = 0.05f))
              .border(0.8.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
              .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = "RESPAWN TIMER",
              color = WarningAmber,
              fontSize = 8.sp,
              fontWeight = FontWeight.Bold
            )
            val tMin = timerSec / 60
            val tSec = timerSec % 60
            Text(
              text = String.format(Locale.US, "%02d:%02d", tMin, tSec),
              color = if (timerSec in 1..10) WarningAmber else Color.White,
              fontSize = 14.sp,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              Box(
                modifier = Modifier
                  .size(24.dp)
                  .clip(CircleShape)
                  .background(WarningAmber.copy(alpha = 0.2f))
                  .clickable {
                    if (isTimerRunning) manager.pauseTimer() else manager.startTimer(if (timerSec > 0) timerSec else 180L)
                  },
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = if (isTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                  contentDescription = null,
                  tint = WarningAmber,
                  modifier = Modifier.size(12.dp)
                )
              }
              Box(
                modifier = Modifier
                  .size(24.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.1f))
                  .clickable { manager.resetTimer() },
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.Refresh,
                  contentDescription = null,
                  tint = TextSecondary,
                  modifier = Modifier.size(12.dp)
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick In-Game App Switcher Dock
        Text(
          text = "QUICK APP DOCK",
          color = TextSecondary,
          fontSize = 8.5.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          // Browser
          DockAppButton(label = "Browser", color = NeonCyan) {
            HudIntents.launchBrowser(context)
          }
          // Messages
          DockAppButton(label = "Chat", color = MatrixGreen) {
            HudIntents.launchMessages(context)
          }
          // Clock
          DockAppButton(label = "Alarm", color = WarningAmber) {
            HudIntents.launchClock(context)
          }
          // Dial
          DockAppButton(label = "Phone", color = theme.primary) {
            HudIntents.launchDialer(context)
          }
        }
      }
    }
  }
}

@Composable
private fun DockAppButton(
  label: String,
  color: Color,
  onClick: () -> Unit
) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(8.dp))
      .background(color.copy(alpha = 0.15f))
      .border(0.8.dp, color.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
      .clickable { onClick() }
      .padding(horizontal = 8.dp, vertical = 4.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      color = color,
      fontSize = 8.5.sp,
      fontWeight = FontWeight.Bold
    )
  }
}
