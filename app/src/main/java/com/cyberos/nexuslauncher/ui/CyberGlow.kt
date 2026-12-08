package com.cyberos.nexuslauncher.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cyberos.nexuslauncher.settings.GlowLevel
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.NeonCyan

/**
 * Adds a subtle cyberpunk pulsing glow animation behind any active UI component.
 * Respects the user's GlowLevel setting: if OFF, returns instantly with zero glow!
 */
@Composable
fun Modifier.pulsingCyberGlow(
  color: Color = NeonCyan,
  isCircular: Boolean = true,
  cornerRadius: Dp = 8.dp,
  minAlpha: Float = 0.14f,
  maxAlpha: Float = 0.52f,
  spread: Dp = 4.5.dp,
  durationMillis: Int = 1900
): Modifier {
  val isGlowActive = LauncherTheme.isGlowActive
  if (!isGlowActive) {
    return this // ZERO GLOW! Completely clean, flat, and minimal.
  }
  val glowLevel = LauncherTheme.glowLevel
  if (glowLevel == GlowLevel.OFF) {
    return this
  }

  val infiniteTransition = rememberInfiniteTransition(label = "cyber_pulse_transition")
  val pulseProgress by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "cyber_pulse_alpha"
  )

  val alphaMult = glowLevel.alphaMultiplier
  val spreadMult = glowLevel.spreadMultiplier

  return this.drawBehind {
    val progress = pulseProgress
    val currentAlpha = (minAlpha + (maxAlpha - minAlpha) * progress) * alphaMult
    val extraSpreadPx = spread.toPx() * (0.6f + 0.4f * progress) * spreadMult

    if (isCircular) {
      val baseRadius = size.minDimension / 2f

      // Outer ambient diffused glow
      drawCircle(
        color = color.copy(alpha = currentAlpha * 0.42f),
        radius = baseRadius + extraSpreadPx,
        center = center
      )

      // Inner focused energetic halo
      drawCircle(
        color = color.copy(alpha = currentAlpha * 0.85f),
        radius = baseRadius + (extraSpreadPx * 0.35f),
        center = center,
        style = Stroke(width = 1.4.dp.toPx() * (0.85f + 0.35f * progress))
      )
    } else {
      val crPx = cornerRadius.toPx()

      // Outer ambient diffused rounded halo
      drawRoundRect(
        color = color.copy(alpha = currentAlpha * 0.38f),
        topLeft = Offset(-extraSpreadPx, -extraSpreadPx),
        size = Size(size.width + extraSpreadPx * 2, size.height + extraSpreadPx * 2),
        cornerRadius = CornerRadius(crPx + extraSpreadPx, crPx + extraSpreadPx)
      )

      // Inner focused rounded stroke
      val strokeSpread = extraSpreadPx * 0.32f
      drawRoundRect(
        color = color.copy(alpha = currentAlpha * 0.85f),
        topLeft = Offset(-strokeSpread, -strokeSpread),
        size = Size(size.width + strokeSpread * 2, size.height + strokeSpread * 2),
        cornerRadius = CornerRadius(crPx + strokeSpread, crPx + strokeSpread),
        style = Stroke(width = 1.3.dp.toPx() * (0.85f + 0.35f * progress))
      )
    }
  }
}

/**
 * Applies a glowing cyberpunk neon border effect around a container or drawer overlay.
 * Features:
 * - Multi-layered diffused neon radiance (with subtle breathing pulse)
 * - Sharp inner neon stroke
 * - Cyberpunk HUD corner bracket lines and illuminated nodes
 */
@Composable
fun Modifier.cyberNeonGlowBorder(
  glowColor: Color = NeonCyan,
  borderColor: Color = NeonCyan,
  cornerRadius: Dp = 24.dp,
  strokeWidth: Dp = 1.8.dp,
  glowSpread: Dp = 10.dp,
  minAlpha: Float = 0.35f,
  maxAlpha: Float = 0.78f,
  drawCornerAccents: Boolean = true,
  accentColor: Color = Color.White
): Modifier {
  val isGlowActive = LauncherTheme.isGlowActive
  val glowLevel = LauncherTheme.glowLevel
  if (!isGlowActive || glowLevel == GlowLevel.OFF) {
    // Clean, crisp, non-glowing border
    return this.drawBehind {
      val strokePx = 1.dp.toPx()
      val crPx = cornerRadius.toPx()
      drawRoundRect(
        color = borderColor.copy(alpha = 0.50f),
        topLeft = Offset(0f, 0f),
        size = size,
        cornerRadius = CornerRadius(crPx, crPx),
        style = Stroke(width = strokePx)
      )
    }
  }

  val infiniteTransition = rememberInfiniteTransition(label = "cyber_neon_border_transition")
  val pulseProgress by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "cyber_neon_border_pulse"
  )

  val alphaMult = glowLevel.alphaMultiplier
  val spreadMult = glowLevel.spreadMultiplier

  return this.drawBehind {
    val progress = pulseProgress
    val currentAlpha = (minAlpha + (maxAlpha - minAlpha) * progress) * alphaMult
    val spreadPx = glowSpread.toPx() * (0.75f + 0.25f * progress) * spreadMult
    val strokePx = strokeWidth.toPx()
    val crPx = cornerRadius.toPx()

    // 1. Multi-tier outer glow halos
    // Outer ambient diffuse
    drawRoundRect(
      color = glowColor.copy(alpha = currentAlpha * 0.20f),
      topLeft = Offset(-spreadPx, -spreadPx),
      size = Size(size.width + spreadPx * 2, size.height + spreadPx * 2),
      cornerRadius = CornerRadius(crPx + spreadPx, crPx + spreadPx)
    )

    // Mid energetic halo
    val midSpread = spreadPx * 0.45f
    drawRoundRect(
      color = glowColor.copy(alpha = currentAlpha * 0.45f),
      topLeft = Offset(-midSpread, -midSpread),
      size = Size(size.width + midSpread * 2, size.height + midSpread * 2),
      cornerRadius = CornerRadius(crPx + midSpread, crPx + midSpread)
    )

    // 2. Crisp neon perimeter border stroke
    drawRoundRect(
      color = borderColor.copy(alpha = (0.75f + 0.25f * progress).coerceAtMost(1f)),
      topLeft = Offset(0f, 0f),
      size = size,
      cornerRadius = CornerRadius(crPx, crPx),
      style = Stroke(width = strokePx)
    )

    // 3. Cyberpunk HUD corner brackets & node accents
    if (drawCornerAccents) {
      val bracketLen = 16.dp.toPx()
      val bracketStroke = 2.dp.toPx()
      val w = size.width
      val h = size.height

      // Top-Left corner bracket
      drawLine(
        color = accentColor,
        start = Offset(0f, crPx.coerceAtLeast(bracketLen)),
        end = Offset(0f, 0f),
        strokeWidth = bracketStroke
      )
      drawLine(
        color = accentColor,
        start = Offset(0f, 0f),
        end = Offset(bracketLen + 8.dp.toPx(), 0f),
        strokeWidth = bracketStroke
      )

      // Top-Right corner bracket
      drawLine(
        color = accentColor,
        start = Offset(w, crPx.coerceAtLeast(bracketLen)),
        end = Offset(w, 0f),
        strokeWidth = bracketStroke
      )
      drawLine(
        color = accentColor,
        start = Offset(w - bracketLen - 8.dp.toPx(), 0f),
        end = Offset(w, 0f),
        strokeWidth = bracketStroke
      )
    }
  }
}

