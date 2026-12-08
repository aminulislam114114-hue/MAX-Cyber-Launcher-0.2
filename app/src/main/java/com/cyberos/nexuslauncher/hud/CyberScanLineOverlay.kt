package com.cyberos.nexuslauncher.hud

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.NeonCyan

/**
 * High-tech Sci-Fi HUD Scanning Line Overlay:
 * Sweeps a luminous laser beam and tactical radar trail vertically across the screen
 * every few seconds. Includes phosphor scanlines, high-energy laser filament, and
 * edge HUD telemetry brackets to amplify the cyberpunk futuristic aesthetic.
 */
@Composable
fun CyberScanLineOverlay(
  modifier: Modifier = Modifier,
  color: Color = NeonCyan,
  enabled: Boolean = true,
  cycleDurationMs: Int = 6000,
  sweepDurationMs: Int = 2400
) {
  if (!enabled) return

  val infiniteTransition = rememberInfiniteTransition(label = "hud_scan_transition")
  val textMeasurer = rememberTextMeasurer()
  val leftBracketPath = remember { Path() }
  val rightBracketPath = remember { Path() }
  var lastPct by remember { mutableIntStateOf(-1) }
  var cachedLeftLayout by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
  var cachedRightLayout by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }

  // Scan progress: 0f (top) to 1f (bottom) during sweep duration, then holds off-screen for rest of cycle
  val scanProgress by infiniteTransition.animateFloat(
    initialValue = -0.1f,
    targetValue = -0.1f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = cycleDurationMs
        -0.08f at 0 using LinearEasing
        1.08f at sweepDurationMs using LinearEasing
        1.15f at sweepDurationMs + 100
        1.15f at cycleDurationMs - 100
        -0.08f at cycleDurationMs
      },
      repeatMode = RepeatMode.Restart
    ),
    label = "hud_scan_sweep"
  )

  // Secondary subtle scanline flicker / pulse
  val beamPulse by infiniteTransition.animateFloat(
    initialValue = 0.85f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = keyframes {
        durationMillis = 1200
        0.85f at 0
        1.0f at 300
        0.90f at 600
        1.0f at 900
        0.85f at 1200
      },
      repeatMode = RepeatMode.Reverse
    ),
    label = "beam_pulse"
  )

  Canvas(
    modifier = modifier.fillMaxSize()
  ) {
    val screenWidth = size.width
    val screenHeight = size.height

    // Only render when the scan is active within/near screen bounds
    if (scanProgress < -0.07f || scanProgress > 1.12f) return@Canvas

    val currentY = scanProgress * screenHeight
    val trailHeight = 110.dp.toPx()
    val trailStartY = (currentY - trailHeight).coerceAtLeast(0f)

    // 1. Radar Trail Gradient (Smooth neon wash trailing upward behind the beam)
    if (currentY > 0f) {
      val actualTrailHeight = currentY - trailStartY
      if (actualTrailHeight > 0f) {
        val trailBrush = Brush.verticalGradient(
          0.0f to Color.Transparent,
          0.45f to color.copy(alpha = 0.04f * beamPulse),
          0.85f to color.copy(alpha = 0.12f * beamPulse),
          1.0f to color.copy(alpha = 0.24f * beamPulse),
          startY = trailStartY,
          endY = currentY
        )

        drawRect(
          brush = trailBrush,
          topLeft = Offset(0f, trailStartY),
          size = Size(screenWidth, actualTrailHeight)
        )

        // Subtle CRT Phosphor Scanlines within the illuminated trail
        val scanlineStep = 8.dp.toPx()
        var yLine = ((trailStartY / scanlineStep).toInt() * scanlineStep)
        while (yLine <= currentY) {
          if (yLine >= trailStartY) {
            val proximity = (yLine - trailStartY) / actualTrailHeight
            val lineAlpha = (0.02f + 0.08f * proximity) * beamPulse
            drawLine(
              color = color.copy(alpha = lineAlpha),
              start = Offset(0f, yLine),
              end = Offset(screenWidth, yLine),
              strokeWidth = 1.dp.toPx()
            )
          }
          yLine += scanlineStep
        }
      }
    }

    // 2. High-Energy Laser Beam
    if (currentY in 0f..screenHeight) {
      // Outer soft aura
      drawLine(
        color = color.copy(alpha = 0.32f * beamPulse),
        start = Offset(0f, currentY),
        end = Offset(screenWidth, currentY),
        strokeWidth = 5.dp.toPx(),
        cap = StrokeCap.Square
      )

      // Main vibrant beam core
      val coreBeamBrush = Brush.horizontalGradient(
        0.0f to color.copy(alpha = 0.95f),
        0.08f to color,
        0.5f to Color.White,
        0.92f to color,
        1.0f to color.copy(alpha = 0.95f)
      )
      drawLine(
        brush = coreBeamBrush,
        start = Offset(0f, currentY),
        end = Offset(screenWidth, currentY),
        strokeWidth = 2.2.dp.toPx(),
        cap = StrokeCap.Square
      )

      // Intense white core filament
      drawLine(
        color = Color.White.copy(alpha = 0.88f * beamPulse),
        start = Offset(16.dp.toPx(), currentY),
        end = Offset(screenWidth - 16.dp.toPx(), currentY),
        strokeWidth = 1.0.dp.toPx(),
        cap = StrokeCap.Round
      )

      // 3. Tactical Edge Reticle Brackets (Sci-fi HUD telemetry framing the beam)
      val bracketWidth = 18.dp.toPx()
      val bracketHeight = 10.dp.toPx()
      val bracketColor = color.copy(alpha = 0.90f * beamPulse)
      val strokeW = 1.6.dp.toPx()

      // Left bracket [
      leftBracketPath.reset()
      leftBracketPath.moveTo(bracketWidth, currentY - bracketHeight)
      leftBracketPath.lineTo(4.dp.toPx(), currentY - bracketHeight)
      leftBracketPath.lineTo(4.dp.toPx(), currentY + bracketHeight)
      leftBracketPath.lineTo(bracketWidth, currentY + bracketHeight)
      drawPath(leftBracketPath, color = bracketColor, style = Stroke(width = strokeW))

      // Left reticle tick pointer
      drawLine(
        color = Color.White.copy(alpha = 0.95f),
        start = Offset(1.dp.toPx(), currentY),
        end = Offset(9.dp.toPx(), currentY),
        strokeWidth = 2.dp.toPx()
      )

      // Right bracket ]
      rightBracketPath.reset()
      rightBracketPath.moveTo(screenWidth - bracketWidth, currentY - bracketHeight)
      rightBracketPath.lineTo(screenWidth - 4.dp.toPx(), currentY - bracketHeight)
      rightBracketPath.lineTo(screenWidth - 4.dp.toPx(), currentY + bracketHeight)
      rightBracketPath.lineTo(screenWidth - bracketWidth, currentY + bracketHeight)
      drawPath(rightBracketPath, color = bracketColor, style = Stroke(width = strokeW))

      // Right reticle tick pointer
      drawLine(
        color = Color.White.copy(alpha = 0.95f),
        start = Offset(screenWidth - 9.dp.toPx(), currentY),
        end = Offset(screenWidth - 1.dp.toPx(), currentY),
        strokeWidth = 2.dp.toPx()
      )

      // 4. Subtle Telemetry Text accompanying the scan line (throttled measuring)
      val pct = ((currentY / screenHeight) * 100f).toInt().coerceIn(0, 100)
      val telemetryStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 8.sp,
        fontWeight = FontWeight.Bold,
        color = color.copy(alpha = 0.75f * beamPulse)
      )

      if (pct != lastPct || cachedLeftLayout == null || cachedRightLayout == null) {
        lastPct = pct
        cachedLeftLayout = textMeasurer.measure("SCAN // $pct%", telemetryStyle)
        cachedRightLayout = textMeasurer.measure("0x7F-HUD", telemetryStyle)
      }

      cachedLeftLayout?.let {
        drawText(
          textLayoutResult = it,
          topLeft = Offset(24.dp.toPx(), currentY - 14.dp.toPx())
        )
      }

      cachedRightLayout?.let {
        drawText(
          textLayoutResult = it,
          topLeft = Offset(screenWidth - 24.dp.toPx() - it.size.width, currentY - 14.dp.toPx())
        )
      }
    }
  }
}
