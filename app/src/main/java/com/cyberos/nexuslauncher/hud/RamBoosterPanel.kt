package com.cyberos.nexuslauncher.hud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.pulsingCyberGlow
import com.cyberos.nexuslauncher.ui.theme.AlertRed
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import com.cyberos.nexuslauncher.ui.theme.WarningAmber
import kotlinx.coroutines.delay

@Composable
fun RamBoosterPanel(
  ramInfo: RamInfo,
  onBoostClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val animatedProgress by animateFloatAsState(
    targetValue = (ramInfo.usedPercentage / 100f).coerceIn(0f, 1f),
    animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
    label = "ram_progress"
  )

  val statusColor = when {
    ramInfo.usedPercentage > 85 -> AlertRed
    ramInfo.usedPercentage > 65 -> WarningAmber
    else -> MatrixGreen
  }

  val theme = LauncherTheme.colors

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(theme.card.copy(alpha = 0.85f))
      .border(1.dp, theme.cardBorder, RoundedCornerShape(12.dp))
      .padding(14.dp)
  ) {
    Column {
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
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "SYSTEM MEMORY / TELEMETRY",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            letterSpacing = 1.sp
          )
        }

        Text(
          text = "${ramInfo.usedPercentage}% USED",
          style = MaterialTheme.typography.labelSmall,
          color = statusColor,
          fontWeight = FontWeight.Bold
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Progress bar
      LinearProgressIndicator(
        progress = { animatedProgress },
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(3.dp)),
        color = statusColor,
        trackColor = Color(0x331C2B42),
      )

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = "FREE: ${ramInfo.availMemMb} MB / TOTAL: ${ramInfo.totalMemMb} MB",
            style = MaterialTheme.typography.bodyMedium,
            color = theme.textColor
          )
          if (ramInfo.lastBoostedFreedMb > 0) {
            Text(
              text = "+${ramInfo.lastBoostedFreedMb} MB RELEASED",
              style = MaterialTheme.typography.labelSmall,
              color = MatrixGreen
            )
          }
        }

        // Cyber Boost Button
        Box(
          modifier = Modifier
            .semantics { contentDescription = "Boost RAM" }
            .pulsingCyberGlow(
              color = if (ramInfo.isBoosting) NeonCyan else statusColor,
              isCircular = false,
              cornerRadius = 8.dp,
              spread = 3.5.dp,
              minAlpha = 0.15f,
              maxAlpha = 0.50f
            )
            .clip(RoundedCornerShape(8.dp))
            .background(if (ramInfo.isBoosting) Color(0x4400F0FF) else NeonCyan.copy(alpha = 0.15f))
            .border(1.dp, NeonCyan, RoundedCornerShape(8.dp))
            .clickable(enabled = !ramInfo.isBoosting) { onBoostClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (ramInfo.isBoosting) {
              CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                color = NeonCyan,
                strokeWidth = 2.dp
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "PURGING...",
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan
              )
            } else {
              Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "BOOST",
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun OrbitCenterRamCore(
  ramInfo: RamInfo,
  onBoostClick: () -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier
) {
  var showFreedNotice by remember { mutableStateOf(false) }

  LaunchedEffect(ramInfo.lastBoostedFreedMb) {
    if (ramInfo.lastBoostedFreedMb > 0) {
      showFreedNotice = true
      delay(1800)
      showFreedNotice = false
    }
  }

  val animatedProgress by animateFloatAsState(
    targetValue = (ramInfo.usedPercentage / 100f).coerceIn(0f, 1f),
    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
    label = "center_ram_progress"
  )

  // Cyber Radar rotation animation when boosting
  val infiniteTransition = rememberInfiniteTransition(label = "ram_boost_anim")
  val radarSweepAngle by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 800, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "radar_sweep"
  )

  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.88f,
    targetValue = 1.12f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulse_scale"
  )

  val statusColor = when {
    ramInfo.usedPercentage > 85 -> AlertRed
    ramInfo.usedPercentage > 65 -> WarningAmber
    else -> MatrixGreen
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .clip(CircleShape)
      .clickable { onClose() }
      .padding(6.dp),
    contentAlignment = Alignment.Center
  ) {
    // Cyber radar sweep ring when boosting
    if (ramInfo.isBoosting) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 2.dp.toPx()
        drawCircle(
          brush = Brush.sweepGradient(
            listOf(
              Color.Transparent,
              NeonCyan.copy(alpha = 0.2f),
              NeonCyan.copy(alpha = 0.85f),
              Color.Transparent
            )
          ),
          radius = size.minDimension / 2.1f,
          style = Stroke(width = strokeWidth)
        )
      }
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        Icon(
          imageVector = Icons.Default.Memory,
          contentDescription = null,
          tint = if (ramInfo.isBoosting) NeonCyan else statusColor,
          modifier = Modifier
            .size(15.dp)
            .rotate(if (ramInfo.isBoosting) radarSweepAngle else 0f)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = if (ramInfo.isBoosting) "OPTIMIZING" else "RAM ${ramInfo.usedPercentage}%",
          style = MaterialTheme.typography.titleMedium,
          color = if (ramInfo.isBoosting) NeonCyan else TextPrimary,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.sp
        )
      }

      Spacer(modifier = Modifier.height(4.dp))

      // Progress bar in center core
      LinearProgressIndicator(
        progress = { animatedProgress },
        modifier = Modifier
          .width(100.dp)
          .height(4.dp)
          .clip(RoundedCornerShape(2.dp)),
        color = if (ramInfo.isBoosting) NeonCyan else statusColor,
        trackColor = Color(0x331C2B42)
      )

      Spacer(modifier = Modifier.height(4.dp))

      AnimatedVisibility(
        visible = showFreedNotice,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut()
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MatrixGreen.copy(alpha = 0.22f))
            .border(0.8.dp, MatrixGreen, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 1.dp)
        ) {
          Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MatrixGreen,
            modifier = Modifier.size(10.dp)
          )
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = "FREED +${ramInfo.lastBoostedFreedMb}MB",
            style = MaterialTheme.typography.labelSmall,
            color = MatrixGreen,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      if (!showFreedNotice) {
        Text(
          text = "${ramInfo.availMemMb}M / ${ramInfo.totalMemMb}M",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
          fontSize = 9.sp
        )
      }

      Spacer(modifier = Modifier.height(5.dp))

      // Interactive Boost button
      Box(
        modifier = Modifier
          .semantics { contentDescription = "Boost RAM" }
          .pulsingCyberGlow(
            color = if (ramInfo.isBoosting) NeonCyan else statusColor,
            isCircular = false,
            cornerRadius = 8.dp,
            spread = if (ramInfo.isBoosting) 5.dp else 2.5.dp,
            minAlpha = if (ramInfo.isBoosting) 0.35f else 0.15f,
            maxAlpha = if (ramInfo.isBoosting) 0.75f else 0.50f
          )
          .clip(RoundedCornerShape(8.dp))
          .background(
            if (ramInfo.isBoosting) NeonCyan.copy(alpha = 0.28f)
            else statusColor.copy(alpha = 0.18f)
          )
          .border(
            1.2.dp,
            if (ramInfo.isBoosting) NeonCyan else statusColor,
            RoundedCornerShape(8.dp)
          )
          .clickable(enabled = !ramInfo.isBoosting) { onBoostClick() }
          .padding(horizontal = 11.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (ramInfo.isBoosting) {
            CircularProgressIndicator(
              modifier = Modifier.size(10.dp),
              color = NeonCyan,
              strokeWidth = 1.5.dp
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "PURGING...",
              style = MaterialTheme.typography.labelSmall,
              color = NeonCyan,
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold
            )
          } else {
            Icon(
              imageVector = Icons.Default.Bolt,
              contentDescription = null,
              tint = statusColor,
              modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = "PURGE",
              style = MaterialTheme.typography.labelSmall,
              color = statusColor,
              fontWeight = FontWeight.Bold,
              fontSize = 9.sp
            )
          }
        }
      }
    }
  }
}

