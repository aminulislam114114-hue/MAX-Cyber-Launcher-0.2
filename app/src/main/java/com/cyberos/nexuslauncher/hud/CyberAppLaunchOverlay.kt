package com.cyberos.nexuslauncher.hud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.settings.CyberLaunchIntensity
import com.cyberos.nexuslauncher.settings.LauncherPreferences
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Model representing an active cyber app launch request.
 */
data class CyberLaunchRequest(
  val app: AppItem,
  val centerInRoot: Offset? = null,
  val iconBounds: Rect? = null,
  val timestamp: Long = System.currentTimeMillis()
)

private data class CyberParticle(
  val angleRad: Float,
  val speed: Float,
  val radius: Float,
  val color: Color
)

/**
 * Futuristic Cyber/Hacker-Style App Opening Animation Overlay.
 *
 * Visual Stages:
 * 1. Cyber pulse & expanding radial shockwave glow.
 * 2. Rapid neon radar scan arcs orbiting the app icon.
 * 3. Digital glitch horizontal slicing, chromatic aberration, and particle sparks.
 * 4. Kinetic icon scale zoom, distortion micro-jitter, and holographic HUD tag.
 * 5. Futuristic PCM audio synthesis trigger.
 * 6. Smooth, latency-free launch transition into the target application.
 */
@Composable
fun CyberAppLaunchOverlay(
  request: CyberLaunchRequest?,
  settings: LauncherPreferences,
  onComplete: (AppItem) -> Unit,
  modifier: Modifier = Modifier
) {
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current
  val scope = rememberCoroutineScope()
  val theme = LauncherTheme.colors

  var animProgress by remember { mutableFloatStateOf(0f) }

  val intensity = settings.cyberLaunchIntensity
  val particleCount = intensity.particleCount

  // Pre-generate particles deterministically for each launch request
  val particles = remember(request?.timestamp, particleCount) {
    if (request == null) emptyList() else {
      val rng = Random(request.timestamp)
      val colors = listOf(theme.primary, theme.accent, NeonCyan, Color.White, MatrixGreen)
      List(particleCount) {
        CyberParticle(
          angleRad = (rng.nextFloat() * 2f * PI).toFloat(),
          speed = rng.nextFloat() * 140f + 60f,
          radius = rng.nextFloat() * 2.5f + 1.8f,
          color = colors[rng.nextInt(colors.size)]
        )
      }
    }
  }

  LaunchedEffect(request?.timestamp) {
    if (request != null) {
      animProgress = 0f

      // 1. Play futuristic cyber audio sound
      if (settings.soundEffectsEnabled && settings.cyberLaunchSoundEnabled) {
        scope.launch {
          HackerSoundSynthesizer.playAppLaunchSound(
            intensity = intensity,
            overrideEffect = settings.appLaunchSoundEffect
          )
        }
      }

      // 2. Play haptic feedback
      if (settings.cyberLaunchHapticEnabled) {
        try {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } catch (_: Exception) {}
      }

      // 3. Drive fast, snappy 60fps frame progression
      val durationMs = intensity.durationMs
      val startTime = System.currentTimeMillis()

      while (true) {
        val elapsed = System.currentTimeMillis() - startTime
        val frac = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
        animProgress = frac
        if (frac >= 1f) break
        delay(14)
      }

      // 4. Smooth launch transition completion
      delay(16)
      onComplete(request.app)
    }
  }

  AnimatedVisibility(
    visible = request != null,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier.fillMaxSize()
  ) {
    if (request != null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .semantics { contentDescription = "Cyber Launching ${request.app.displayName}" }
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val iconCenter = request.centerInRoot ?: Offset(size.width / 2f, size.height / 2f)
          val cx = iconCenter.x
          val cy = iconCenter.y

          val primary = theme.primary
          val accent = theme.accent

          // 1. Cyber Focal Vignette Background (Darkening with radial focus)
          val vignetteAlpha = (0.32f * (1f - animProgress * 0.7f)).coerceIn(0f, 0.4f)
          drawRect(Color.Black.copy(alpha = vignetteAlpha))

          // 2. Cyber Pulse Shockwaves (Expanding rings with decay)
          val baseRadius = with(density) { 32.dp.toPx() }
          val pulse1Radius = baseRadius + animProgress * with(density) { 85.dp.toPx() }
          val pulse1Alpha = (1f - animProgress).coerceIn(0f, 1f) * 0.75f

          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(primary.copy(alpha = pulse1Alpha * 0.35f), Color.Transparent),
              center = Offset(cx, cy),
              radius = pulse1Radius
            ),
            radius = pulse1Radius,
            center = Offset(cx, cy)
          )

          drawCircle(
            color = primary.copy(alpha = pulse1Alpha),
            radius = pulse1Radius,
            center = Offset(cx, cy),
            style = Stroke(width = with(density) { 2.dp.toPx() })
          )

          // Secondary echo pulse (Higher intensities)
          if (intensity != CyberLaunchIntensity.LOW) {
            val pulse2Radius = baseRadius * 0.6f + animProgress * with(density) { 130.dp.toPx() }
            val pulse2Alpha = (1f - animProgress).coerceIn(0f, 1f) * 0.45f
            drawCircle(
              color = accent.copy(alpha = pulse2Alpha),
              radius = pulse2Radius,
              center = Offset(cx, cy),
              style = Stroke(width = with(density) { 1.2.dp.toPx() })
            )
          }

          // 3. Neon Radar Scanning Effect (High-speed spinning neon laser arcs)
          val scanAngle = animProgress * 720f // 2 rapid spins
          val scanRadius = baseRadius * 1.18f

          drawArc(
            color = primary,
            startAngle = scanAngle,
            sweepAngle = 75f,
            useCenter = false,
            topLeft = Offset(cx - scanRadius, cy - scanRadius),
            size = Size(scanRadius * 2f, scanRadius * 2f),
            style = Stroke(width = with(density) { 2.5.dp.toPx() }, cap = StrokeCap.Round)
          )

          drawArc(
            color = NeonCyan,
            startAngle = scanAngle + 180f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = Offset(cx - scanRadius, cy - scanRadius),
            size = Size(scanRadius * 2f, scanRadius * 2f),
            style = Stroke(width = with(density) { 2.dp.toPx() }, cap = StrokeCap.Round)
          )

          // 4. Futuristic Corner Reticle Brackets [ + ]
          val bracketSize = with(density) { 38.dp.toPx() }
          val bracketStroke = with(density) { 1.6.dp.toPx() }
          val cornerArm = with(density) { 8.dp.toPx() }

          val bLeft = cx - bracketSize
          val bTop = cy - bracketSize
          val bRight = cx + bracketSize
          val bBottom = cy + bracketSize

          // Top-Left corner
          val pathTL = Path().apply {
            moveTo(bLeft, bTop + cornerArm)
            lineTo(bLeft, bTop)
            lineTo(bLeft + cornerArm, bTop)
          }
          drawPath(pathTL, primary.copy(alpha = 0.85f), style = Stroke(bracketStroke))

          // Top-Right corner
          val pathTR = Path().apply {
            moveTo(bRight - cornerArm, bTop)
            lineTo(bRight, bTop)
            lineTo(bRight, bTop + cornerArm)
          }
          drawPath(pathTR, primary.copy(alpha = 0.85f), style = Stroke(bracketStroke))

          // Bottom-Left corner
          val pathBL = Path().apply {
            moveTo(bLeft, bBottom - cornerArm)
            lineTo(bLeft, bBottom)
            lineTo(bLeft + cornerArm, bBottom)
          }
          drawPath(pathBL, primary.copy(alpha = 0.85f), style = Stroke(bracketStroke))

          // Bottom-Right corner
          val pathBR = Path().apply {
            moveTo(bRight - cornerArm, bBottom)
            lineTo(bRight, bBottom)
            lineTo(bRight, bBottom - cornerArm)
          }
          drawPath(pathBR, primary.copy(alpha = 0.85f), style = Stroke(bracketStroke))

          // 5. Quantum Cyber Particle & Spark Burst
          particles.forEach { p ->
            val dist = p.speed * animProgress * with(density) { 1.dp.toPx() }
            val px = cx + cos(p.angleRad) * dist
            val py = cy + sin(p.angleRad) * dist
            val pAlpha = (1f - animProgress * 1.1f).coerceIn(0f, 1f)

            if (pAlpha > 0f) {
              drawCircle(
                color = p.color.copy(alpha = pAlpha),
                radius = with(density) { p.radius.dp.toPx() },
                center = Offset(px, py)
              )

              // Trailing laser spark line for high intensity
              if (intensity == CyberLaunchIntensity.HIGH) {
                val trailLen = dist * 0.25f
                drawLine(
                  color = p.color.copy(alpha = pAlpha * 0.6f),
                  start = Offset(px - cos(p.angleRad) * trailLen, py - sin(p.angleRad) * trailLen),
                  end = Offset(px, py),
                  strokeWidth = with(density) { 1.dp.toPx() }
                )
              }
            }
          }

          // 6. Digital Glitch Slices & Horizontal Scanlines across Icon center
          if (intensity != CyberLaunchIntensity.LOW && animProgress in 0.20f..0.75f) {
            val glitchPhase = (animProgress - 0.20f) / 0.55f
            val jitterCount = if (intensity == CyberLaunchIntensity.HIGH) 4 else 2
            val sliceH = with(density) { 3.dp.toPx() }

            for (i in 0 until jitterCount) {
              val sliceY = cy - baseRadius + (i * 18f * with(density) { 1.dp.toPx() })
              val glitchXOffset = (sin(glitchPhase * 25f + i * 4f) * 12f * with(density) { 1.dp.toPx() })
              val sliceWidth = baseRadius * 1.6f

              drawLine(
                color = if (i % 2 == 0) NeonCyan.copy(alpha = 0.75f) else NeonMagenta.copy(alpha = 0.75f),
                start = Offset(cx - sliceWidth / 2f + glitchXOffset, sliceY),
                end = Offset(cx + sliceWidth / 2f + glitchXOffset, sliceY),
                strokeWidth = sliceH
              )
            }
          }
        }

        // 7. Icon Presentation Layer with Zoom/Scale & Distortion Jitter
        val iconCenter = request.centerInRoot ?: Offset(
          LocalDensity.current.run { (300.dp).toPx() } / 2f,
          LocalDensity.current.run { (500.dp).toPx() } / 2f
        )

        // Kinetic scale: subtle pop up to 1.14x, then slight rebound
        val scaleFactor = 1f + sin(animProgress * PI.toFloat()) * when (intensity) {
          CyberLaunchIntensity.LOW -> 0.10f
          CyberLaunchIntensity.MEDIUM -> 0.15f
          CyberLaunchIntensity.HIGH -> 0.20f
        }

        // Glitch micro-jitter offset during peak distortion
        val jitterX = if (intensity != CyberLaunchIntensity.LOW && animProgress in 0.25f..0.65f) {
          (sin(animProgress * 45f) * 3f).dp
        } else 0.dp

        val iconDisplaySize = 56.dp

        // If coordinates provided, place exactly over tapped icon; else center in screen
        Box(
          modifier = if (request.centerInRoot != null) {
            Modifier
              .offset {
                IntOffset(
                  x = (request.centerInRoot.x - with(density) { (iconDisplaySize / 2f).toPx() }).toInt(),
                  y = (request.centerInRoot.y - with(density) { (iconDisplaySize / 2f).toPx() }).toInt()
                )
              }
              .offset(x = jitterX)
          } else {
            Modifier.align(Alignment.Center)
          },
          contentAlignment = Alignment.Center
        ) {
          // Chromatic Aberration Red/Blue Glow Shadow Layer
          if (intensity != CyberLaunchIntensity.LOW && animProgress in 0.20f..0.70f) {
            Box(
              modifier = Modifier
                .offset(x = (-3).dp)
                .size(iconDisplaySize * scaleFactor)
                .clip(CircleShape)
                .background(NeonCyan.copy(alpha = 0.35f))
            )
            Box(
              modifier = Modifier
                .offset(x = 3.dp)
                .size(iconDisplaySize * scaleFactor)
                .clip(CircleShape)
                .background(NeonMagenta.copy(alpha = 0.35f))
            )
          }

          // Main Scaled App Icon Container
          Box(
            modifier = Modifier
              .scale(scaleFactor)
              .size(iconDisplaySize)
              .clip(CircleShape)
              .background(theme.card.copy(alpha = 0.95f))
              .border(
                width = 2.dp,
                color = if (animProgress > 0.5f) theme.primary else NeonCyan,
                shape = CircleShape
              ),
            contentAlignment = Alignment.Center
          ) {
            val bitmap = request.app.bitmapIcon
            if (bitmap != null) {
              Image(
                bitmap = bitmap,
                contentDescription = request.app.displayName,
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
              )
            } else {
              Icon(
                imageVector = Icons.Default.Apps,
                contentDescription = request.app.displayName,
                tint = theme.primary,
                modifier = Modifier.size(30.dp)
              )
            }
          }
        }

        // 8. Futuristic Telemetry HUD Tag (Badge below icon)
        val hudCenterOffset = request.centerInRoot?.let {
          with(density) {
            IntOffset(
              x = (it.x - 90.dp.toPx()).toInt(),
              y = (it.y + 44.dp.toPx()).toInt()
            )
          }
        }

        Box(
          modifier = if (hudCenterOffset != null) {
            Modifier.offset { hudCenterOffset }
          } else {
            Modifier
              .align(Alignment.Center)
              .offset(y = 55.dp)
          }
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(theme.card.copy(alpha = 0.90f))
              .border(1.dp, theme.primary.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
              .padding(horizontal = 8.dp, vertical = 4.dp)
          ) {
            Text(
              text = "EXEC // ${request.app.displayName.uppercase().take(14)}",
              style = MaterialTheme.typography.labelSmall,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold,
              fontSize = 9.5.sp,
              color = theme.primary,
              letterSpacing = 0.8.sp
            )
          }
        }
      }
    }
  }
}
