package com.cyberos.nexuslauncher.hud

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.pulsingCyberGlow
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sci-Fi Rocket Booster Animation located strictly INSIDE the Orbit Ring.
 * When activated, a cyber rocket ignites and blasts vertically UPWARDS inside the ring,
 * accompanied by glowing exhaust plasma, upward-streaming particle sparks,
 * radial shockwaves, and an animated "+XXX MB FREED" cyber HUD readout.
 */
@Composable
fun OrbitInnerBooster(
  isBoosting: Boolean,
  freedMb: Long,
  onAnimationFinished: () -> Unit,
  modifier: Modifier = Modifier,
  ringDiameter: Dp = 320.dp,
  themeColor: Color = NeonCyan
) {
  val view = LocalView.current
  val innerDiameter = ringDiameter * 0.48f

  // Rocket vertical takeoff flight path animatable:
  // 0f = ignition at center
  // 0.25f = thruster throttle & rumble
  // 1f = accelerated blast upwards out of orbit ring
  val rocketLaunch = remember { Animatable(0f) }

  // Memory counter animation: 0 -> target MB
  var displayedMb by remember { mutableIntStateOf(0) }
  var isCompleted by remember { mutableStateOf(false) }

  LaunchedEffect(isBoosting) {
    if (isBoosting) {
      isCompleted = false
      displayedMb = 0
      rocketLaunch.snapTo(0f)

      // Initial ignition tactile buzz
      view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)

      // Stage 1: Thrusters rumble & charge (0f -> 0.22f)
      rocketLaunch.animateTo(
        targetValue = 0.22f,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
      ) {
        val target = if (freedMb > 0) freedMb.toInt() else 350
        displayedMb = (value * 2f * target * 0.35f).toInt().coerceAtMost(target)
      }

      view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)

      // Stage 2: Rocket shoots straight UP at warp speed (0.22f -> 1.0f)
      rocketLaunch.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
      ) {
        val target = if (freedMb > 0) freedMb.toInt() else 350
        displayedMb = ((value) * target).toInt().coerceAtMost(target)
      }

      // Stage 3: Boost completed banner & shockwave
      isCompleted = true
      view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)

      // Display completion status inside the ring for a short moment
      delay(1100)
      onAnimationFinished()
    }
  }

  val infiniteTransition = rememberInfiniteTransition(label = "inner_booster_jitter")
  val thrusterFlicker by infiniteTransition.animateFloat(
    initialValue = 0.85f,
    targetValue = 1.35f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 70, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "thruster_flicker"
  )
  val flameColorShift by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 180, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "flame_color_shift"
  )
  val lateralJitter by infiniteTransition.animateFloat(
    initialValue = -1.5f,
    targetValue = 1.5f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 40, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "lateral_jitter"
  )

  val launchValue = rocketLaunch.value

  // Vertical offset of the rocket:
  // Starts centered (offsetY = 16.dp), dips slightly on ignition, then launches up (-innerDiameter)
  val rocketYOffset = when {
    launchValue < 0.22f -> (16.dp - (40.dp * launchValue))
    else -> {
      val progress = (launchValue - 0.22f) / 0.78f
      (8.dp - (innerDiameter * progress))
    }
  }

  // Rocket opacity (fades out as it ascends out of ring)
  val rocketAlpha = when {
    launchValue > 0.85f -> (1f - (launchValue - 0.85f) / 0.15f).coerceIn(0f, 1f)
    else -> 1f
  }

  Box(
    modifier = modifier
      .size(innerDiameter)
      .clip(CircleShape)
      .background(CyberBlack.copy(alpha = 0.90f))
      .border(
        width = 1.8.dp,
        brush = Brush.sweepGradient(
          listOf(
            themeColor,
            themeColor.copy(alpha = 0.4f),
            MatrixGreen,
            themeColor,
            themeColor
          )
        ),
        shape = CircleShape
      )
      .semantics { contentDescription = "RAM Booster Animation" },
    contentAlignment = Alignment.Center
  ) {
    // 1. Background Upward Plasma Trail and Sparks (Canvas)
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = size.minDimension / 2f

      // A. Radial shockwave rings pulsing inside the circle
      val shockwaveRadius = (launchValue * radius * 1.3f) % radius
      val shockAlpha = (1f - (shockwaveRadius / radius)).coerceIn(0f, 0.8f)
      drawCircle(
        color = if (isCompleted) MatrixGreen.copy(alpha = shockAlpha) else themeColor.copy(alpha = shockAlpha),
        radius = shockwaveRadius,
        center = center,
        style = Stroke(
          width = 2.dp.toPx(),
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
        )
      )

      // B. Upward rushing warp / energy particle lines
      val count = 16
      for (i in 0 until count) {
        val xRatio = (i.toFloat() / count) * 0.8f + 0.1f
        val lineX = size.width * xRatio
        val speedFactor = 0.8f + (i % 4) * 0.3f
        val yProgress = ((launchValue * 3.5f * speedFactor) + (i * 0.13f)) % 1f
        val startY = size.height * (1f - yProgress)
        val lineLen = (18f + (i % 3) * 10f).dp.toPx()
        val endY = (startY - lineLen).coerceAtLeast(0f)

        val particleAlpha = (0.25f + 0.75f * (1f - yProgress)).coerceIn(0f, 1f) * (if (isCompleted) 0.3f else 0.9f)
        val lineColor = if (i % 3 == 0) Color.White else if (i % 2 == 0) NeonCyan else NeonMagenta

        drawLine(
          color = lineColor.copy(alpha = particleAlpha),
          start = Offset(lineX, startY),
          end = Offset(lineX, endY),
          strokeWidth = (1.5f + (i % 2)).dp.toPx(),
          cap = StrokeCap.Round
        )
      }

      // C. Flash effect on complete
      if (isCompleted) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              MatrixGreen.copy(alpha = 0.35f),
              Color.Transparent
            ),
            center = center,
            radius = radius
          ),
          radius = radius,
          center = center
        )
      }
    }

    // 2. Rising Rocket with Flaming Exhaust Plume
    if (!isCompleted) {
      Box(
        modifier = Modifier
          .align(Alignment.Center)
          .offset(
            x = (lateralJitter).dp,
            y = rocketYOffset
          )
          .alpha(rocketAlpha),
        contentAlignment = Alignment.Center
      ) {
        // Glowing Exhaust Flame Trail below the rocket
        Canvas(
          modifier = Modifier
            .size(width = 30.dp, height = 48.dp)
            .offset(y = 26.dp)
        ) {
          val flameW = size.width * 0.45f * thrusterFlicker
          val flameH = size.height * (0.6f + launchValue * 0.6f) * thrusterFlicker
          val flameCenter = Offset(size.width / 2f, 0f)

          val exhaustBrush = Brush.verticalGradient(
            colors = listOf(
              Color.White,
              if (flameColorShift > 0.5f) NeonCyan else Color(0xFF00E5FF),
              if (flameColorShift > 0.5f) ElectricBlue else NeonMagenta,
              Color.Transparent
            ),
            startY = 0f,
            endY = flameH
          )

          drawOval(
            brush = exhaustBrush,
            topLeft = Offset(flameCenter.x - flameW / 2f, 0f),
            size = androidx.compose.ui.geometry.Size(flameW, flameH)
          )
        }

        // The Rocket Icon pointing directly UP
        Box(
          modifier = Modifier
            .size(54.dp)
            .pulsingCyberGlow(
              color = NeonCyan,
              isCircular = true,
              spread = 8.dp,
              minAlpha = 0.4f,
              maxAlpha = 0.9f
            )
            .clip(CircleShape)
            .background(CyberBlack.copy(alpha = 0.9f))
            .border(1.5.dp, Color.White, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.RocketLaunch,
            contentDescription = "Launching Rocket",
            tint = NeonCyan,
            modifier = Modifier
              .size(34.dp)
              .rotate(-45f) // RocketLaunch default is 45 deg, rotate -45 to face straight UP ⬆
              .scale(1.1f)
          )
        }
      }
    }

    // 3. Floating Telemetry / RAM Freed HUD (Centered inside the ring)
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 8.dp)
    ) {
      if (isCompleted) {
        // Completion View inside the ring
        Icon(
          imageVector = Icons.Default.CheckCircle,
          contentDescription = "Purge Complete",
          tint = MatrixGreen,
          modifier = Modifier
            .size(38.dp)
            .scale(1.15f)
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = "+${if (freedMb > 0) freedMb else displayedMb} MB",
          style = MaterialTheme.typography.titleLarge,
          color = MatrixGreen,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = 1.sp
        )

        Text(
          text = "RAM PURGED",
          style = MaterialTheme.typography.labelSmall,
          color = TextPrimary,
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.5.sp
        )
      } else {
        // While Launching: Live Counter at the bottom of the orbit circle
        Spacer(modifier = Modifier.weight(1f))

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(CyberBlack.copy(alpha = 0.85f))
            .border(1.dp, NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Text(
              text = if (launchValue < 0.22f) "IGNITING..." else "THRUST >> ",
              style = MaterialTheme.typography.labelSmall,
              color = NeonCyan,
              fontFamily = FontFamily.Monospace,
              fontSize = 8.5.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "+$displayedMb MB",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              fontSize = 9.sp,
              fontWeight = FontWeight.ExtraBold
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }
}
