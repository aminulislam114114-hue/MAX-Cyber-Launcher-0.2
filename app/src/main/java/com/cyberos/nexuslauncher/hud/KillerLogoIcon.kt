package com.cyberos.nexuslauncher.hud

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Custom-crafted Cyber Killer Emblem Logo:
 * Features a menacing cybernetic assassin skull, glowing slanted optics,
 * precision cyber mandible grill, crossed blades, and outer target crosshair ticks.
 */
@Composable
fun KillerLogoIcon(
  modifier: Modifier = Modifier,
  size: Dp = 26.dp,
  primaryColor: Color = Color(0xFF00E5FF),
  eyeGlowColor: Color = Color(0xFFFF0055),
  bladeColor: Color = Color(0xFFFF2255)
) {
  val infiniteTransition = rememberInfiniteTransition(label = "killer_eye_pulse")
  val eyePulseAlpha by infiniteTransition.animateFloat(
    initialValue = 0.65f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "killer_eye_alpha"
  )

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = this.size.width
      val h = this.size.height

      // Scale factors to normalize drawing in 0..100 space
      val sx = w / 100f
      val sy = h / 100f

      // 1. Crossed Assassin Blades in Background
      val bladePath1 = Path().apply {
        moveTo(14f * sx, 16f * sy)
        lineTo(22f * sx, 12f * sy)
        lineTo(86f * sx, 78f * sy)
        lineTo(86f * sx, 86f * sy)
        lineTo(78f * sx, 86f * sy)
        lineTo(14f * sx, 24f * sy)
        close()
      }
      drawPath(bladePath1, color = bladeColor.copy(alpha = 0.85f))

      val bladePath2 = Path().apply {
        moveTo(78f * sx, 12f * sy)
        lineTo(86f * sx, 16f * sy)
        lineTo(86f * sx, 24f * sy)
        lineTo(22f * sx, 86f * sy)
        lineTo(14f * sx, 86f * sy)
        lineTo(14f * sx, 78f * sy)
        close()
      }
      drawPath(bladePath2, color = bladeColor.copy(alpha = 0.85f))

      // Blade edges highlights
      drawLine(
        color = Color.White.copy(alpha = 0.7f),
        start = Offset(18f * sx, 18f * sy),
        end = Offset(82f * sx, 82f * sy),
        strokeWidth = 1.2f * sx,
        cap = StrokeCap.Round
      )
      drawLine(
        color = Color.White.copy(alpha = 0.7f),
        start = Offset(82f * sx, 18f * sy),
        end = Offset(18f * sx, 82f * sy),
        strokeWidth = 1.2f * sx,
        cap = StrokeCap.Round
      )

      // 2. Cardinal Crosshair Sniper Ticks
      val tickPath = Path().apply {
        // Top tick
        moveTo(47f * sx, 2f * sy)
        lineTo(53f * sx, 2f * sy)
        lineTo(50f * sx, 12f * sy)
        close()
        // Bottom tick
        moveTo(47f * sx, 98f * sy)
        lineTo(53f * sx, 98f * sy)
        lineTo(50f * sx, 88f * sy)
        close()
        // Left tick
        moveTo(2f * sx, 47f * sy)
        lineTo(2f * sx, 53f * sy)
        lineTo(12f * sx, 50f * sy)
        close()
        // Right tick
        moveTo(98f * sx, 47f * sy)
        lineTo(98f * sx, 53f * sy)
        lineTo(88f * sx, 50f * sy)
        close()
      }
      drawPath(tickPath, color = primaryColor)

      // 3. Cyber Skull Silhouette & Armor
      val skullPath = Path().apply {
        moveTo(30f * sx, 30f * sy)
        cubicTo(30f * sx, 16f * sy, 70f * sx, 16f * sy, 70f * sx, 30f * sy)
        cubicTo(70f * sx, 38f * sy, 68f * sx, 44f * sy, 73f * sx, 50f * sy)
        cubicTo(75f * sx, 53f * sy, 73f * sx, 58f * sy, 66f * sx, 60f * sy)
        lineTo(64f * sx, 73f * sy)
        cubicTo(64f * sx, 77f * sy, 60f * sx, 80f * sy, 56f * sx, 80f * sy)
        lineTo(44f * sx, 80f * sy)
        cubicTo(40f * sx, 80f * sy, 36f * sx, 77f * sy, 36f * sx, 73f * sy)
        lineTo(34f * sx, 60f * sy)
        cubicTo(27f * sx, 58f * sy, 25f * sx, 53f * sy, 27f * sx, 50f * sy)
        cubicTo(32f * sx, 44f * sy, 30f * sx, 38f * sy, 30f * sx, 30f * sy)
        close()
      }

      // Skull Fill (Deep Cyber Dark)
      drawPath(skullPath, color = Color(0xFF0F1116), style = Fill)
      // Skull Outline (Vibrant Neon Cyber Border)
      drawPath(
        skullPath,
        color = primaryColor,
        style = Stroke(
          width = 2.2f * sx,
          cap = StrokeCap.Round,
          join = StrokeJoin.Round
        )
      )

      // Forehead Neural Tech Lines
      drawLine(
        color = primaryColor.copy(alpha = 0.85f),
        start = Offset(50f * sx, 18f * sy),
        end = Offset(50f * sx, 34f * sy),
        strokeWidth = 1.4f * sx
      )
      drawLine(
        color = primaryColor.copy(alpha = 0.85f),
        start = Offset(42f * sx, 25f * sy),
        end = Offset(58f * sx, 25f * sy),
        strokeWidth = 1.4f * sx
      )

      // 4. Killer Slanted Glowing Eyes
      val leftEye = Path().apply {
        moveTo(35f * sx, 43f * sy)
        lineTo(46f * sx, 47f * sy)
        lineTo(43f * sx, 55f * sy)
        lineTo(33f * sx, 50f * sy)
        close()
      }
      val rightEye = Path().apply {
        moveTo(65f * sx, 43f * sy)
        lineTo(54f * sx, 47f * sy)
        lineTo(57f * sx, 55f * sy)
        lineTo(67f * sx, 50f * sy)
        close()
      }

      val eyeGlow = eyeGlowColor.copy(alpha = eyePulseAlpha)
      drawPath(leftEye, color = eyeGlow)
      drawPath(rightEye, color = eyeGlow)

      // Eye center hot-spots (White core)
      drawCircle(
        color = Color.White.copy(alpha = eyePulseAlpha),
        radius = 2.4f * sx,
        center = Offset(39f * sx, 49f * sy)
      )
      drawCircle(
        color = Color.White.copy(alpha = eyePulseAlpha),
        radius = 2.4f * sx,
        center = Offset(61f * sx, 49f * sy)
      )

      // 5. Triangular Angular Nasal Cavity
      val nose = Path().apply {
        moveTo(50f * sx, 54f * sy)
        lineTo(46f * sx, 63f * sy)
        lineTo(54f * sx, 63f * sy)
        close()
      }
      drawPath(nose, color = primaryColor)

      // 6. Cybernetic Mandible Teeth / Grill
      drawLine(
        color = primaryColor,
        start = Offset(38f * sx, 68f * sy),
        end = Offset(62f * sx, 68f * sy),
        strokeWidth = 1.4f * sx
      )

      val teethXs = floatArrayOf(42f, 46f, 50f, 54f, 58f)
      for (tx in teethXs) {
        drawLine(
          color = primaryColor,
          start = Offset(tx * sx, 69f * sy),
          end = Offset(tx * sx, 78f * sy),
          strokeWidth = 1.6f * sx,
          cap = StrokeCap.Round
        )
      }
    }
  }
}
