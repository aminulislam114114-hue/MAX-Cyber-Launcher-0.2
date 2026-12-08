package com.cyberos.nexuslauncher.hud

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cyberos.nexuslauncher.settings.HackerAnimIntensity
import com.cyberos.nexuslauncher.settings.HackerGlowIntensity
import com.cyberos.nexuslauncher.settings.LauncherPreferences
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Unique Zoom-Out Hacker Transition for Orbit Ring layout transitions.
 *
 * Requirements:
 * 1. The current Orbit Ring smoothly zooms out toward the center of the screen.
 * 2. Its app icons and circular ring elements subtly contract and fade into the black background.
 * 3. A brief, sophisticated cyan digital scanning effect appears, with thin circuit lines and subtle glitch particles.
 * 4. The previous Orbit Ring disappears completely without leaving visual remnants.
 * 5. The selected Orbit Ring layout smoothly zooms in from the center and settles into its correct position.
 * 6. The new layout becomes fully interactive after the transition completes.
 *
 * If disabled via settings, transitions apply instantaneously with zero lag or delay.
 */
@Composable
fun <T> OrbitRingZoomTransition(
  targetState: T,
  settings: LauncherPreferences,
  ringDiameter: Dp = 320.dp,
  modifier: Modifier = Modifier,
  onTransitionStarted: (() -> Unit)? = null,
  onTransitionFinished: (() -> Unit)? = null,
  content: @Composable (state: T) -> Unit
) {
  val animEnabled = settings.hackerAnimEnabled && settings.orbitZoomTransitionEnabled
  val durationMs = settings.hackerAnimSpeed.durationMs.coerceIn(280L, 850L)
  val primaryColor = settings.hackerPrimaryColor
  val intensity = settings.hackerAnimIntensity
  val glowIntensity = settings.hackerGlowIntensity
  val scope = rememberCoroutineScope()

  var displayedState by remember { mutableStateOf(targetState) }
  var isTransitioning by remember { mutableStateOf(false) }

  val animProgress = remember { Animatable(0f) }

  LaunchedEffect(targetState) {
    if (displayedState != targetState) {
      if (!animEnabled) {
        // Reduced animation / disabled preference: instant snap with zero delay
        displayedState = targetState
        isTransitioning = false
        onTransitionFinished?.invoke()
      } else {
        isTransitioning = true
        onTransitionStarted?.invoke()
        if (settings.soundEffectsEnabled && settings.hackerTransitionSoundEnabled) {
          scope.launch {
            HackerSoundSynthesizer.playOrbitTransitionSound(settings.hackerTransitionSoundEffect)
          }
        }

        // Phase 1: Zoom out & contract outgoing layout (0f to 0.45f)
        animProgress.snapTo(0f)
        animProgress.animateTo(
          targetValue = 0.45f,
          animationSpec = tween(
            durationMillis = (durationMs * 0.42f).toInt(),
            easing = FastOutSlowInEasing
          )
        )

        // Midpoint: Swap to new layout completely (previous disappears with no visual remnants)
        displayedState = targetState

        // Phase 2: Quantum scan & circuit particle burst (0.45f to 0.58f)
        animProgress.animateTo(
          targetValue = 0.58f,
          animationSpec = tween(
            durationMillis = (durationMs * 0.16f).toInt(),
            easing = LinearEasing
          )
        )

        // Phase 3: Zoom in & settle new layout into place (0.58f to 1.0f)
        animProgress.animateTo(
          targetValue = 1.0f,
          animationSpec = tween(
            durationMillis = (durationMs * 0.42f).toInt(),
            easing = FastOutSlowInEasing
          )
        )

        isTransitioning = false
        onTransitionFinished?.invoke()
      }
    }
  }

  // Calculate dynamic scale and opacity based on transition progress
  val progress = animProgress.value
  val (currentScale, currentAlpha) = when {
    !isTransitioning -> 1.0f to 1.0f
    progress <= 0.45f -> {
      // Outgoing zoom out & contract: 1.0f -> 0.20f, alpha 1.0f -> 0.0f
      val frac = (progress / 0.45f).coerceIn(0f, 1f)
      val scale = 1.0f - frac * 0.80f
      val alpha = (1.0f - frac).coerceIn(0f, 1f)
      scale to alpha
    }
    progress <= 0.58f -> {
      // Scanner phase: fully transparent while circuit scan runs
      0.22f to 0.0f
    }
    else -> {
      // Incoming zoom in & settle: 0.22f -> 1.0f, alpha 0.0f -> 1.0f
      val frac = ((progress - 0.58f) / 0.42f).coerceIn(0f, 1f)
      val scale = 0.22f + frac * 0.78f
      val alpha = frac.coerceIn(0f, 1f)
      scale to alpha
    }
  }

  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center
  ) {
    // The Orbit Ring layout container with smooth scale and alpha
    Box(
      modifier = Modifier
        .scale(currentScale)
        .alpha(currentAlpha),
      contentAlignment = Alignment.Center
    ) {
      content(displayedState)
    }

    // Brief, sophisticated cyan digital scanning & circuit particle effect (active between 0.38f and 0.75f)
    if (isTransitioning && progress in 0.35f..0.85f) {
      val scanFrac = ((progress - 0.35f) / 0.50f).coerceIn(0f, 1f)
      Canvas(modifier = Modifier.size(ringDiameter * 1.15f)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.width / 2f

        val strokeScale = intensity.strokeMultiplier
        val lineAlpha = intensity.lineAlphaMultiplier
        val glowAlpha = glowIntensity.glowAlpha

        // 1. Digital Scanning Laser Sweep across the center
        val scanRadius = radius * (0.15f + scanFrac * 0.85f)
        val scanAlpha = (sin(scanFrac * PI.toFloat()) * lineAlpha).coerceIn(0f, 1f)

        // Laser scan ring
        drawCircle(
          color = primaryColor.copy(alpha = scanAlpha * 0.85f),
          radius = scanRadius,
          center = Offset(cx, cy),
          style = Stroke(
            width = 1.8.dp.toPx() * strokeScale,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), scanFrac * 30f)
          )
        )

        if (glowAlpha > 0f) {
          drawCircle(
            color = primaryColor.copy(alpha = scanAlpha * glowAlpha * 0.4f),
            radius = scanRadius,
            center = Offset(cx, cy),
            style = Stroke(width = 6.dp.toPx() * strokeScale)
          )
        }

        // 2. Thin Circuit Lines with 45-Degree Bends Radiating Outward
        val circuitCount = 8
        for (i in 0 until circuitCount) {
          val angleDeg = i * 45f + 22.5f
          val rad = angleDeg * PI / 180.0
          val startR = scanRadius * 0.3f
          val midR = scanRadius * 0.85f
          val endR = scanRadius * 1.15f

          val p1x = (cx + startR * cos(rad)).toFloat()
          val p1y = (cy + startR * sin(rad)).toFloat()
          val p2x = (cx + midR * cos(rad)).toFloat()
          val p2y = (cy + midR * sin(rad)).toFloat()
          val p3x = p2x + (if (cos(rad) >= 0) 18.dp.toPx() else -18.dp.toPx())
          val p3y = p2y

          val circuitPath = Path().apply {
            moveTo(p1x, p1y)
            lineTo(p2x, p2y)
            lineTo(p3x, p3y)
          }

          drawPath(
            path = circuitPath,
            color = primaryColor.copy(alpha = scanAlpha * 0.70f),
            style = Stroke(width = 1.2.dp.toPx() * strokeScale, cap = StrokeCap.Round)
          )

          // Circuit node dot
          drawCircle(
            color = Color.White.copy(alpha = scanAlpha * 0.90f),
            radius = 2.dp.toPx(),
            center = Offset(p3x, p3y)
          )
        }

        // 3. Subtle Glitch Particle Sparks Along Trajectory
        val particleSparks = intensity.particleCount / 2
        for (p in 0 until particleSparks) {
          val pAngle = (p * (360f / particleSparks) + scanFrac * 90f) * PI / 180.0
          val pDist = scanRadius * (0.4f + (p % 4) * 0.2f)
          val px = (cx + pDist * cos(pAngle)).toFloat()
          val py = (cy + pDist * sin(pAngle)).toFloat()

          drawCircle(
            color = if (p % 2 == 0) Color.White.copy(alpha = scanAlpha * 0.85f) else primaryColor.copy(alpha = scanAlpha * 0.85f),
            radius = 1.6.dp.toPx(),
            center = Offset(px, py)
          )
        }

        // 4. Center Precision Reticle Crosshair [ + ]
        val reticleLen = 12.dp.toPx()
        drawLine(
          color = primaryColor.copy(alpha = scanAlpha),
          start = Offset(cx - reticleLen, cy),
          end = Offset(cx + reticleLen, cy),
          strokeWidth = 1.5.dp.toPx() * strokeScale
        )
        drawLine(
          color = primaryColor.copy(alpha = scanAlpha),
          start = Offset(cx, cy - reticleLen),
          end = Offset(cx, cy + reticleLen),
          strokeWidth = 1.5.dp.toPx() * strokeScale
        )
      }
    }
  }
}
