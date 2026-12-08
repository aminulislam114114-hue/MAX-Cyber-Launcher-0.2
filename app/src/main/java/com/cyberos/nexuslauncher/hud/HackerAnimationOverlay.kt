package com.cyberos.nexuslauncher.hud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.cyberos.nexuslauncher.settings.HackerAnimIntensity
import com.cyberos.nexuslauncher.settings.HackerAnimSpeed
import com.cyberos.nexuslauncher.settings.HackerGlowIntensity
import com.cyberos.nexuslauncher.settings.LauncherPreferences
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Precomputed particle offsets for Animation No. 1 to avoid runtime allocation overhead.
 */
private data class HackerParticle(
  val angleRad: Float,
  val speed: Float,
  val baseRadiusRatio: Float,
  val sizePx: Float
)

private val PRECOMPUTED_HACKER_PARTICLES: List<HackerParticle> = (0 until 48).map { i ->
  val angle = (i * (360f / 48f) + (i % 7) * 11f) * PI.toFloat() / 180f
  val speed = 0.4f + (i % 5) * 0.15f
  val baseRadiusRatio = 0.15f + ((i * 17) % 65) / 100f
  val size = 2.0f + (i % 3) * 1.5f
  HackerParticle(angle, speed, baseRadiusRatio, size)
}

/**
 * Full-screen Cyber Hacker Animation Overlay.
 *
 * Implements Animation No. 1 (Preferred Design):
 * - Clean, futuristic cyber-hacker aesthetic with thin cyan lines, subtle digital particles,
 *   scanning laser sweeps, geometric circuit elements, and controlled micro-glitches.
 * - Predominantly black background with subtle cyan accents.
 * - Strict rule: Visuals only - ZERO text overlays, titles, percentages, or status captions.
 * - Smooth, high-performance rendering driven by LauncherPreferences.
 */
@Composable
fun HackerAnimationOverlay(
  effectType: HackerEffectType?,
  onComplete: () -> Unit,
  modifier: Modifier = Modifier,
  settings: LauncherPreferences? = null
) {
  var animProgress by remember { mutableFloatStateOf(0f) }

  val animEnabled = settings?.hackerAnimEnabled ?: true
  val duration = settings?.hackerAnimSpeed?.durationMs ?: 520L
  val intensity = settings?.hackerAnimIntensity ?: HackerAnimIntensity.BALANCED
  val glowIntensity = settings?.hackerGlowIntensity ?: HackerGlowIntensity.MINIMAL
  val primaryColor = settings?.hackerPrimaryColor ?: NeonCyan

  LaunchedEffect(effectType, animEnabled) {
    if (effectType != null) {
      if (!animEnabled) {
        // Instant bypass when animations are disabled
        onComplete()
        return@LaunchedEffect
      }

      animProgress = 0f
      val startTime = System.currentTimeMillis()
      while (true) {
        val elapsed = System.currentTimeMillis() - startTime
        val frac = (elapsed.toFloat() / duration).coerceIn(0f, 1f)
        animProgress = frac
        if (frac >= 1f) break
        delay(16)
      }
      delay(40)
      onComplete()
    }
  }

  AnimatedVisibility(
    visible = effectType != null && animEnabled,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier.fillMaxSize()
  ) {
    if (effectType != null && animEnabled) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(CyberBlack.copy(alpha = 0.88f))
      ) {
        // Pure visual cyber hacker canvas - Zoom-in portal for Dialer or Matrix Scan for other HUD actions
        Canvas(modifier = Modifier.fillMaxSize()) {
          if (effectType == HackerEffectType.DIALER_ZOOM) {
            drawHackerZoomInAnimation(
              progress = animProgress,
              primaryColor = primaryColor,
              intensity = intensity,
              glowIntensity = glowIntensity
            )
          } else {
            drawHackerAnimationNo1(
              progress = animProgress,
              primaryColor = primaryColor,
              intensity = intensity,
              glowIntensity = glowIntensity
            )
          }
        }
      }
    }
  }
}

/**
 * Drawing logic for Animation No. 1 (Cyber Circuit & Precision Matrix Scan).
 * Can be reused across the full overlay, orbit transitions, and settings previews.
 */
fun DrawScope.drawHackerAnimationNo1(
  progress: Float,
  primaryColor: Color,
  intensity: HackerAnimIntensity = HackerAnimIntensity.BALANCED,
  glowIntensity: HackerGlowIntensity = HackerGlowIntensity.MINIMAL
) {
  val cx = size.width / 2f
  val cy = size.height / 2f
  val maxDimension = maxOf(size.width, size.height)

  val strokeScale = intensity.strokeMultiplier
  val lineAlpha = intensity.lineAlphaMultiplier
  val particleCount = intensity.particleCount
  val glowAlpha = glowIntensity.glowAlpha

  // 1. Controlled Micro-Glitch Slice Offset (brief 30ms glitch frames around progress 0.25 and 0.70)
  val isGlitching = (progress in 0.22f..0.28f) || (progress in 0.68f..0.74f)
  val glitchShiftX = if (isGlitching) (sin(progress * 100f) * 4f).dp.toPx() else 0f

  // 2. High-Tech Precision Corner Framing Brackets [   ]
  val bracketMargin = 24.dp.toPx()
  val bracketLen = 32.dp.toPx()
  val bracketStroke = 1.2.dp.toPx() * strokeScale
  val bracketColor = primaryColor.copy(alpha = (0.55f * lineAlpha).coerceIn(0.1f, 1f))

  // Top-Left bracket
  drawLine(
    color = bracketColor,
    start = Offset(bracketMargin, bracketMargin + bracketLen),
    end = Offset(bracketMargin, bracketMargin),
    strokeWidth = bracketStroke
  )
  drawLine(
    color = bracketColor,
    start = Offset(bracketMargin, bracketMargin),
    end = Offset(bracketMargin + bracketLen, bracketMargin),
    strokeWidth = bracketStroke
  )

  // Top-Right bracket
  drawLine(
    color = bracketColor,
    start = Offset(size.width - bracketMargin - bracketLen, bracketMargin),
    end = Offset(size.width - bracketMargin, bracketMargin),
    strokeWidth = bracketStroke
  )
  drawLine(
    color = bracketColor,
    start = Offset(size.width - bracketMargin, bracketMargin),
    end = Offset(size.width - bracketMargin, bracketMargin + bracketLen),
    strokeWidth = bracketStroke
  )

  // Bottom-Left bracket
  drawLine(
    color = bracketColor,
    start = Offset(bracketMargin, size.height - bracketMargin - bracketLen),
    end = Offset(bracketMargin, size.height - bracketMargin),
    strokeWidth = bracketStroke
  )
  drawLine(
    color = bracketColor,
    start = Offset(bracketMargin, size.height - bracketMargin),
    end = Offset(bracketMargin + bracketLen, size.height - bracketMargin),
    strokeWidth = bracketStroke
  )

  // Bottom-Right bracket
  drawLine(
    color = bracketColor,
    start = Offset(size.width - bracketMargin - bracketLen, size.height - bracketMargin),
    end = Offset(size.width - bracketMargin, size.height - bracketMargin),
    strokeWidth = bracketStroke
  )
  drawLine(
    color = bracketColor,
    start = Offset(size.width - bracketMargin, size.height - bracketMargin - bracketLen),
    end = Offset(size.width - bracketMargin, size.height - bracketMargin),
    strokeWidth = bracketStroke
  )

  // 3. Central Concentric Circuit Rings & Segmented Precision Arcs
  val baseRadius = size.width * 0.30f
  val ringRadius = baseRadius * (0.85f + progress * 0.35f)

  // Subtle soft outer glow ring if enabled
  if (glowAlpha > 0f) {
    drawCircle(
      color = primaryColor.copy(alpha = glowAlpha * (1f - progress * 0.5f)),
      radius = ringRadius,
      center = Offset(cx + glitchShiftX, cy),
      style = Stroke(width = 6.dp.toPx() * strokeScale)
    )
  }

  // Thin primary precision circle
  drawCircle(
    color = primaryColor.copy(alpha = (0.75f * lineAlpha).coerceIn(0.1f, 1f)),
    radius = ringRadius,
    center = Offset(cx + glitchShiftX, cy),
    style = Stroke(
      width = 1.4.dp.toPx() * strokeScale,
      pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 14f), progress * 40f)
    )
  )

  // Secondary counter-spinning inner segmented ring
  rotate(degrees = -progress * 180f, pivot = Offset(cx, cy)) {
    drawCircle(
      color = primaryColor.copy(alpha = (0.45f * lineAlpha).coerceIn(0.1f, 1f)),
      radius = ringRadius * 0.68f,
      center = Offset(cx, cy),
      style = Stroke(
        width = 1.0.dp.toPx() * strokeScale,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 18f), 0f)
      )
    )
  }

  // 4. Radiating 45-Degree Angular Cyber Circuit Traces
  val numCircuits = 8
  for (c in 0 until numCircuits) {
    val angleDeg = c * 45f + 22.5f
    val rad = angleDeg * PI / 180.0
    val innerR = ringRadius * 0.72f
    val elbowR = ringRadius * (1.15f + (c % 3) * 0.15f)
    val outerR = elbowR + 32.dp.toPx()

    val p1x = (cx + innerR * cos(rad)).toFloat()
    val p1y = (cy + innerR * sin(rad)).toFloat()
    val p2x = (cx + elbowR * cos(rad)).toFloat()
    val p2y = (cy + elbowR * sin(rad)).toFloat()
    // 45-degree angled trace bend
    val p3x = p2x + (if (cos(rad) >= 0) 24.dp.toPx() else -24.dp.toPx())
    val p3y = p2y

    val tracePath = Path().apply {
      moveTo(p1x, p1y)
      lineTo(p2x, p2y)
      lineTo(p3x, p3y)
    }

    drawPath(
      path = tracePath,
      color = primaryColor.copy(alpha = (0.50f * lineAlpha * (1f - progress * 0.3f)).coerceIn(0.05f, 1f)),
      style = Stroke(width = 1.2.dp.toPx() * strokeScale, cap = StrokeCap.Round)
    )

    // Solder joint / circuit node spark
    drawCircle(
      color = primaryColor.copy(alpha = (0.85f * lineAlpha).coerceIn(0.1f, 1f)),
      radius = 2.4.dp.toPx(),
      center = Offset(p3x, p3y)
    )
  }

  // 5. Center Reticle Crosshairs [ + ]
  val reticleSize = 16.dp.toPx()
  val reticleColor = primaryColor.copy(alpha = (0.80f * lineAlpha).coerceIn(0.1f, 1f))
  val reticleStroke = 1.5.dp.toPx() * strokeScale
  drawLine(
    color = reticleColor,
    start = Offset(cx - reticleSize, cy),
    end = Offset(cx + reticleSize, cy),
    strokeWidth = reticleStroke
  )
  drawLine(
    color = reticleColor,
    start = Offset(cx, cy - reticleSize),
    end = Offset(cx, cy + reticleSize),
    strokeWidth = reticleStroke
  )
  drawCircle(
    color = Color.White,
    radius = 2.dp.toPx(),
    center = Offset(cx, cy)
  )

  // 6. Smooth Cyber Laser Scanline (Traversing down from top to bottom)
  val scanY = (progress * (size.height + 120f)) - 60f
  if (scanY in 0f..size.height) {
    // Laser beam core
    drawLine(
      brush = Brush.horizontalGradient(
        colors = listOf(
          Color.Transparent,
          primaryColor.copy(alpha = 0.35f),
          primaryColor.copy(alpha = 0.90f),
          Color.White,
          primaryColor.copy(alpha = 0.90f),
          primaryColor.copy(alpha = 0.35f),
          Color.Transparent
        )
      ),
      start = Offset(0f, scanY),
      end = Offset(size.width, scanY),
      strokeWidth = 2.0.dp.toPx() * strokeScale
    )

    // Soft scanline shadow / aura
    drawRect(
      brush = Brush.verticalGradient(
        colors = listOf(
          primaryColor.copy(alpha = (0.14f * lineAlpha).coerceIn(0f, 1f)),
          Color.Transparent
        ),
        startY = scanY - 45.dp.toPx(),
        endY = scanY
      ),
      topLeft = Offset(0f, maxOf(0f, scanY - 45.dp.toPx())),
      size = Size(size.width, minOf(45.dp.toPx(), scanY))
    )
  }

  // 7. Subtle Digital Particles Floating Along Grid Intersections
  for (i in 0 until minOf(particleCount, PRECOMPUTED_HACKER_PARTICLES.size)) {
    val p = PRECOMPUTED_HACKER_PARTICLES[i]
    val currentR = ringRadius * p.baseRadiusRatio + (progress * 90f * p.speed)
    val px = cx + currentR * cos(p.angleRad.toDouble()).toFloat() + glitchShiftX
    val py = cy + currentR * sin(p.angleRad.toDouble()).toFloat()

    val particleAlpha = ((1f - progress) * lineAlpha * 0.85f).coerceIn(0f, 1f)
    drawCircle(
      color = if (i % 3 == 0) Color.White.copy(alpha = particleAlpha) else primaryColor.copy(alpha = particleAlpha),
      radius = (p.sizePx * 0.5f).dp.toPx(),
      center = Offset(px, py)
    )
  }

  // 8. Subtle Horizontal Scanline Grid (CRT line grid)
  val scanlines = 24
  val step = size.height / scanlines
  for (s in 0 until scanlines) {
    val y = s * step
    drawLine(
      color = primaryColor.copy(alpha = 0.04f * lineAlpha),
      start = Offset(0f, y),
      end = Offset(size.width, y),
      strokeWidth = 1.dp.toPx()
    )
  }
}

/**
 * Drawing logic for Zoom-In Hacker Animation (used when opening Dialer from Orbit Ring).
 * Renders converging cyber tunnel depth rings, radial hyperspace warp beams, and zooming target lock.
 */
fun DrawScope.drawHackerZoomInAnimation(
  progress: Float,
  primaryColor: Color,
  intensity: HackerAnimIntensity = HackerAnimIntensity.BALANCED,
  glowIntensity: HackerGlowIntensity = HackerGlowIntensity.MINIMAL
) {
  val cx = size.width / 2f
  val cy = size.height / 2f
  val maxRadius = maxOf(size.width, size.height) * 0.78f
  val strokeScale = intensity.strokeMultiplier
  val lineAlpha = intensity.lineAlphaMultiplier
  val glowAlpha = glowIntensity.glowAlpha

  val isGlitching = (progress in 0.20f..0.26f) || (progress in 0.72f..0.78f)
  val glitchShiftX = if (isGlitching) (sin(progress * 140f) * 5f).dp.toPx() else 0f

  // 1. Expanding depth tunnel rings zooming toward viewer
  val layers = 6
  for (layer in 0 until layers) {
    val phase = (progress * 1.6f + layer.toFloat() / layers) % 1.0f
    val zoomScale = phase * phase
    val r = maxRadius * (0.08f + zoomScale * 1.15f)
    val ringAlpha = ((1f - phase) * 0.85f * lineAlpha).coerceIn(0.05f, 1f)

    if (glowAlpha > 0f) {
      drawCircle(
        color = primaryColor.copy(alpha = glowAlpha * (1f - phase)),
        radius = r,
        center = Offset(cx + glitchShiftX, cy),
        style = Stroke(width = (5f * strokeScale).dp.toPx())
      )
    }

    rotate(degrees = (if (layer % 2 == 0) 1 else -1) * progress * 150f + layer * 28f, pivot = Offset(cx, cy)) {
      drawCircle(
        color = if (layer % 2 == 0) primaryColor.copy(alpha = ringAlpha) else Color.White.copy(alpha = ringAlpha * 0.65f),
        radius = r,
        center = Offset(cx + glitchShiftX, cy),
        style = Stroke(
          width = (1.3f + zoomScale * 1.4f).dp.toPx() * strokeScale,
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 14f), 0f)
        )
      )
    }
  }

  // 2. Radial hyperspace warp beams shooting outward from center
  val beamCount = 16
  for (b in 0 until beamCount) {
    val angle = (b * (360f / beamCount) + progress * 35f) * PI / 180.0
    val innerR = maxRadius * (0.08f + progress * 0.25f)
    val outerR = maxRadius * (0.35f + progress * 0.90f)
    val bx1 = (cx + innerR * cos(angle)).toFloat()
    val by1 = (cy + innerR * sin(angle)).toFloat()
    val bx2 = (cx + outerR * cos(angle)).toFloat()
    val by2 = (cy + outerR * sin(angle)).toFloat()
    drawLine(
      brush = Brush.linearGradient(
        colors = listOf(Color.Transparent, primaryColor.copy(alpha = 0.78f * lineAlpha), Color.White.copy(alpha = 0.65f)),
        start = Offset(bx1, by1),
        end = Offset(bx2, by2)
      ),
      start = Offset(bx1, by1),
      end = Offset(bx2, by2),
      strokeWidth = (1.1f + progress * 0.8f).dp.toPx() * strokeScale,
      cap = StrokeCap.Round
    )
  }

  // 3. Converging Zoom Target Brackets [  +  ]
  val spread = (1f - progress * 0.68f) * (size.width * 0.34f)
  val bracketLen = 22.dp.toPx() * (0.85f + progress * 0.45f)
  val bracketColor = primaryColor.copy(alpha = (0.90f * lineAlpha).coerceIn(0.2f, 1f))
  val bracketStroke = 2.0.dp.toPx() * strokeScale

  // Top-Left
  drawLine(bracketColor, Offset(cx - spread, cy - spread + bracketLen), Offset(cx - spread, cy - spread), strokeWidth = bracketStroke)
  drawLine(bracketColor, Offset(cx - spread, cy - spread), Offset(cx - spread + bracketLen, cy - spread), strokeWidth = bracketStroke)
  // Top-Right
  drawLine(bracketColor, Offset(cx + spread - bracketLen, cy - spread), Offset(cx + spread, cy - spread), strokeWidth = bracketStroke)
  drawLine(bracketColor, Offset(cx + spread, cy - spread), Offset(cx + spread, cy - spread + bracketLen), strokeWidth = bracketStroke)
  // Bottom-Left
  drawLine(bracketColor, Offset(cx - spread, cy + spread - bracketLen), Offset(cx - spread, cy + spread), strokeWidth = bracketStroke)
  drawLine(bracketColor, Offset(cx - spread, cy + spread), Offset(cx - spread + bracketLen, cy + spread), strokeWidth = bracketStroke)
  // Bottom-Right
  drawLine(bracketColor, Offset(cx + spread - bracketLen, cy + spread), Offset(cx + spread, cy + spread), strokeWidth = bracketStroke)
  drawLine(bracketColor, Offset(cx + spread, cy + spread - bracketLen), Offset(cx + spread, cy + spread), strokeWidth = bracketStroke)

  // Center core pulse expanding on breach lock
  val coreRadius = (10f + progress * progress * 85f).dp.toPx()
  drawCircle(
    color = primaryColor.copy(alpha = (0.35f * (1f - progress * 0.3f) * lineAlpha).coerceIn(0.05f, 1f)),
    radius = coreRadius,
    center = Offset(cx, cy),
    style = Stroke(width = 2.2.dp.toPx() * strokeScale)
  )
  drawCircle(
    color = Color.White.copy(alpha = (0.85f * lineAlpha).coerceIn(0.1f, 1f)),
    radius = (3f + progress * 4f).dp.toPx(),
    center = Offset(cx, cy)
  )
}
