package com.cyberos.nexuslauncher.voice

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta

@Composable
fun VoiceMicOrb(
  isListening: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  orbSize: Dp = 100.dp
) {
  val infiniteTransition = rememberInfiniteTransition(label = "mic_orb")

  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 1f,
    targetValue = if (isListening) 1.25f else 1.08f,
    animationSpec = infiniteRepeatable(
      animation = tween(if (isListening) 600 else 1800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "orb_pulse"
  )

  val rotationAngle by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(6000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "orb_rotate"
  )

  Box(
    modifier = modifier
      .size(orbSize * 1.4f)
      .semantics { contentDescription = if (isListening) "Listening microphone" else "Start voice listening" },
    contentAlignment = Alignment.Center
  ) {
    // Outer animated radar ripples
    Canvas(modifier = Modifier.fillMaxSize().scale(pulseScale)) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = (size.width / 2f) * 0.85f

      drawCircle(
        color = if (isListening) NeonMagenta.copy(alpha = 0.35f) else NeonCyan.copy(alpha = 0.2f),
        radius = radius,
        center = center,
        style = Stroke(width = 2.dp.toPx())
      )

      drawCircle(
        brush = Brush.sweepGradient(
          listOf(NeonCyan, Color.Transparent, ElectricBlue, NeonCyan)
        ),
        radius = radius * 0.95f,
        center = center,
        style = Stroke(width = 1.5.dp.toPx())
      )
    }

    // Core Orb button
    Box(
      modifier = Modifier
        .size(orbSize)
        .clip(CircleShape)
        .background(
          Brush.radialGradient(
            listOf(
              if (isListening) NeonMagenta.copy(alpha = 0.4f) else NeonCyan.copy(alpha = 0.3f),
              CyberBlack
            )
          )
        )
        .border(
          width = 2.dp,
          color = if (isListening) NeonMagenta else NeonCyan,
          shape = CircleShape
        )
        .clickable { onClick() },
      contentAlignment = Alignment.Center
    ) {
      if (isListening) {
        // Audio wave indicator
        Row(
          verticalAlignment = Alignment.CenterVertically
        ) {
          repeat(4) { idx ->
            val waveHeight by infiniteTransition.animateFloat(
              initialValue = 8f,
              targetValue = 28f,
              animationSpec = infiniteRepeatable(
                animation = tween(250 + idx * 80, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
              ),
              label = "wave_$idx"
            )
            Box(
              modifier = Modifier
                .width(3.5.dp)
                .height(waveHeight.dp)
                .clip(CircleShape)
                .background(NeonCyan)
            )
            if (idx < 3) Spacer(modifier = Modifier.width(3.dp))
          }
        }
      } else {
        Icon(
          imageVector = Icons.Default.Mic,
          contentDescription = "Voice Assistant",
          tint = NeonCyan,
          modifier = Modifier.size(orbSize * 0.45f)
        )
      }
    }
  }
}
