package com.cyberos.nexuslauncher.hud

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.data.RingSlot
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.home.RingSlotIcon
import com.cyberos.nexuslauncher.settings.OrbitAnimationSpeed
import com.cyberos.nexuslauncher.settings.OrbitColorTheme
import com.cyberos.nexuslauncher.settings.OrbitIconColorMode
import com.cyberos.nexuslauncher.settings.OrbitSurroundColorMode
import com.cyberos.nexuslauncher.settings.OrbitSurroundEffectStyle
import com.cyberos.nexuslauncher.settings.OrbitSurroundMotionMode
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.WarningAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class PrecomputedTick(val cosVal: Float, val sinVal: Float, val isMajor: Boolean)

private val PRECOMPUTED_TICKS: List<PrecomputedTick> = (0 until 36).map { i ->
  val angleRad = Math.toRadians(i * 10.0)
  PrecomputedTick(
    cosVal = cos(angleRad).toFloat(),
    sinVal = sin(angleRad).toFloat(),
    isMajor = (i % 3 == 0)
  )
}

private val APP_RING_COLORS = listOf(
  NeonCyan,
  MatrixGreen,
  ElectricBlue,
  NeonMagenta,
  WarningAmber,
  Color(0xFF00E5FF),
  Color(0xFF76FF03),
  Color(0xFFFF007F)
)

@Composable
fun OrbitRing(
  modifier: Modifier = Modifier,
  ringDiameter: Dp = 320.dp,
  mode: OrbitRingMode = OrbitRingMode.SYSTEM,
  actions: List<OrbitAction>,
  apps: List<AppItem> = emptyList(),
  selectedAppForAction: AppItem? = null,
  hoveredTarget: OrbitHoverTarget = OrbitHoverTarget.NONE,
  onAppClick: (AppItem) -> Unit = {},
  onAppClickWithPosition: ((AppItem, Offset?) -> Unit)? = null,
  onAppLongPressDragStart: (AppItem, Offset) -> Unit = { _, _ -> },
  onAppDragMove: (Offset) -> Unit = {},
  onAppDragEnd: () -> Unit = {},
  onAppDragCancel: () -> Unit = {},
  onToggleMode: () -> Unit = {},
  isBoosting: Boolean = false,
  isActionActive: Boolean = false,
  colorTheme: OrbitColorTheme = OrbitColorTheme.NEON_CYAN,
  animationSpeed: OrbitAnimationSpeed = OrbitAnimationSpeed.DEFAULT,
  showTicks: Boolean = false,
  appIconScale: Float = 1.0f,
  showAppNames: Boolean = true,
  iconColorMode: OrbitIconColorMode = OrbitIconColorMode.CUSTOM,
  iconNeonColor: Color = NeonCyan,
  iconInnerGlowEnabled: Boolean = true,
  surroundEffectEnabled: Boolean = false,
  surroundEffectStyle: OrbitSurroundEffectStyle = OrbitSurroundEffectStyle.MINIMAL_CLEAN,
  surroundMotionMode: OrbitSurroundMotionMode = OrbitSurroundMotionMode.LIVE,
  surroundColorMode: OrbitSurroundColorMode = OrbitSurroundColorMode.CUSTOM,
  surroundCustomColor: Color = NeonCyan,
  orbitIconDrawableRes: Int? = null,
  ringSlots: List<RingSlot>? = null,
  onSlotClick: ((RingSlot) -> Unit)? = null,
  onSlotLongPress: ((RingSlot) -> Unit)? = null,
  centerContent: @Composable () -> Unit
) {
  var manualRotation by remember { mutableFloatStateOf(0f) }
  val modeSwitchRotation = remember { Animatable(0f) }

  LaunchedEffect(mode) {
    modeSwitchRotation.animateTo(
      targetValue = modeSwitchRotation.targetValue + 180f,
      animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
    )
  }

  val infiniteTransition = rememberInfiniteTransition(label = "hud_spin")

  val isStaticAnim = animationSpeed == OrbitAnimationSpeed.STATIC
  val slowDuration = if (isStaticAnim) Int.MAX_VALUE else animationSpeed.slowDurationMs
  val counterDuration = if (isStaticAnim) Int.MAX_VALUE else animationSpeed.counterDurationMs

  val autoRotationSlow by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = if (isStaticAnim) 0f else 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = slowDuration, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "slow_ring"
  )
  val counterRotation by infiniteTransition.animateFloat(
    initialValue = if (isStaticAnim) 0f else 360f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = counterDuration, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "counter_ring"
  )
  val turboRotation by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1400, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "turbo_ring"
  )

  // Surrounding Live Effect animations (only animated when feature is enabled and live mode)
  val isSurroundLive = surroundMotionMode == OrbitSurroundMotionMode.LIVE
  val shouldAnimateSurround = surroundEffectEnabled && isSurroundLive

  val surroundSweepRotation: Float
  val surroundPulseAlpha: Float
  val surroundPulseScale: Float
  val surroundRadarAngle: Float

  if (shouldAnimateSurround) {
    surroundSweepRotation = infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = if (isBoosting) 2000 else 11000, easing = LinearEasing),
        repeatMode = RepeatMode.Restart
      ),
      label = "surround_sweep_rot"
    ).value

    surroundPulseAlpha = infiniteTransition.animateFloat(
      initialValue = 0.40f,
      targetValue = 0.88f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse
      ),
      label = "surround_pulse_alpha"
    ).value

    surroundPulseScale = infiniteTransition.animateFloat(
      initialValue = 0.985f,
      targetValue = 1.025f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse
      ),
      label = "surround_pulse_scale"
    ).value

    surroundRadarAngle = infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = if (isBoosting) 1200 else 4000, easing = LinearEasing),
        repeatMode = RepeatMode.Restart
      ),
      label = "surround_radar_rot"
    ).value
  } else {
    surroundSweepRotation = 0f
    surroundPulseAlpha = 0.65f
    surroundPulseScale = 1.0f
    surroundRadarAngle = 45f
  }

  val currentTheme = LauncherTheme.colors
  val isGlowOn = LauncherTheme.isGlowActive
  val primaryColor = currentTheme.primary
  val secondaryColor = currentTheme.secondary
  val accentColor = currentTheme.accent

  val effectiveSurroundColor = remember(surroundColorMode, surroundCustomColor, primaryColor, currentTheme.textColor) {
    when (surroundColorMode) {
      OrbitSurroundColorMode.CUSTOM -> surroundCustomColor
      OrbitSurroundColorMode.MATCH_THEME -> primaryColor
      OrbitSurroundColorMode.MATCH_FONT -> currentTheme.textColor
      OrbitSurroundColorMode.CYBER_SPECTRUM -> NeonCyan
    }
  }

  val effectiveSurroundSpectrum = remember(surroundColorMode, effectiveSurroundColor, primaryColor, secondaryColor, accentColor, currentTheme.textColor) {
    when (surroundColorMode) {
      OrbitSurroundColorMode.CUSTOM -> listOf(
        effectiveSurroundColor,
        effectiveSurroundColor.copy(alpha = 0.15f),
        secondaryColor,
        effectiveSurroundColor
      )
      OrbitSurroundColorMode.MATCH_THEME -> listOf(
        primaryColor,
        secondaryColor,
        accentColor,
        primaryColor
      )
      OrbitSurroundColorMode.MATCH_FONT -> listOf(
        currentTheme.textColor,
        primaryColor,
        currentTheme.textColor.copy(alpha = 0.20f),
        currentTheme.textColor
      )
      OrbitSurroundColorMode.CYBER_SPECTRUM -> listOf(
        NeonCyan,
        MatrixGreen,
        ElectricBlue,
        NeonMagenta,
        WarningAmber,
        NeonCyan
      )
    }
  }

  var accumulatedDragY by remember { mutableFloatStateOf(0f) }
  var hasTriggeredModeChangeInGesture by remember { mutableStateOf(false) }

  Box(
    modifier = modifier
      .size(ringDiameter)
      .pointerInput(isActionActive, selectedAppForAction != null) {
        if (!isActionActive && selectedAppForAction == null) {
          detectDragGestures(
            onDragStart = {
              accumulatedDragY = 0f
              hasTriggeredModeChangeInGesture = false
            },
            onDragEnd = {
              if (!hasTriggeredModeChangeInGesture && accumulatedDragY < -40f) {
                onToggleMode()
              }
              accumulatedDragY = 0f
              hasTriggeredModeChangeInGesture = false
            },
            onDragCancel = {
              accumulatedDragY = 0f
              hasTriggeredModeChangeInGesture = false
            },
            onDrag = { change, dragAmount ->
              change.consume()
              manualRotation += dragAmount.x * 0.25f
              accumulatedDragY += dragAmount.y
              if (!hasTriggeredModeChangeInGesture && accumulatedDragY < -65f) {
                hasTriggeredModeChangeInGesture = true
                onToggleMode()
              }
            }
          )
        }
      },
    contentAlignment = Alignment.Center
  ) {
    // Sci-Fi Canvas HUD background
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = size.width / 2f

      // 0. SURROUNDING LIVE / STATIC COLOR EFFECT (রিং-এর চারপাশের লাইভ কালার ইফেক্ট)
      if (surroundEffectEnabled) {
        val liveAngle = if (isSurroundLive) surroundSweepRotation else 0f
        val liveAlpha = if (isSurroundLive) surroundPulseAlpha else 0.65f
        val liveScale = if (isSurroundLive) surroundPulseScale else 1.0f

        when (surroundEffectStyle) {
          OrbitSurroundEffectStyle.CHROMA_SWEEP -> {
            rotate(degrees = liveAngle + manualRotation, pivot = center) {
              drawCircle(
                brush = Brush.sweepGradient(effectiveSurroundSpectrum),
                radius = radius * 0.98f,
                center = center,
                style = Stroke(width = if (isBoosting) 3.5.dp.toPx() else 2.dp.toPx())
              )
              drawArc(
                brush = Brush.sweepGradient(effectiveSurroundSpectrum),
                startAngle = 15f,
                sweepAngle = if (isBoosting) 110f else 80f,
                useCenter = false,
                topLeft = Offset(radius * 0.01f, radius * 0.01f),
                size = androidx.compose.ui.geometry.Size(radius * 1.98f, radius * 1.98f),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
              )
              drawArc(
                color = effectiveSurroundColor,
                startAngle = 195f,
                sweepAngle = if (isBoosting) 90f else 60f,
                useCenter = false,
                topLeft = Offset(radius * 0.01f, radius * 0.01f),
                size = androidx.compose.ui.geometry.Size(radius * 1.98f, radius * 1.98f),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
              )
            }
            drawCircle(
              color = effectiveSurroundColor.copy(alpha = if (isSurroundLive) liveAlpha * 0.12f else 0.07f),
              radius = radius * 1.02f,
              center = center
            )
          }

          OrbitSurroundEffectStyle.PULSE_HALO -> {
            val haloRadius = radius * 0.98f * liveScale
            drawCircle(
              color = effectiveSurroundColor.copy(alpha = liveAlpha * 0.45f),
              radius = haloRadius,
              center = center,
              style = Stroke(width = 3.5.dp.toPx())
            )
            drawCircle(
              color = effectiveSurroundColor.copy(alpha = liveAlpha * 0.20f),
              radius = radius * 1.03f * liveScale,
              center = center,
              style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(
                  effectiveSurroundColor.copy(alpha = liveAlpha * 0.22f),
                  Color.Transparent
                )
              ),
              radius = radius * 1.08f,
              center = center
            )
          }

          OrbitSurroundEffectStyle.TECH_CIRCUIT -> {
            val techRot1 = if (isSurroundLive) autoRotationSlow + manualRotation else manualRotation
            val techRot2 = if (isSurroundLive) counterRotation - manualRotation else -manualRotation

            rotate(degrees = techRot1, pivot = center) {
              drawCircle(
                color = effectiveSurroundColor.copy(alpha = 0.55f),
                radius = radius * 0.99f,
                center = center,
                style = Stroke(
                  width = 2.dp.toPx(),
                  pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 16f, 8f, 16f), 0f)
                )
              )
            }

            rotate(degrees = techRot2, pivot = center) {
              drawCircle(
                color = secondaryColor.copy(alpha = 0.40f),
                radius = radius * 1.03f,
                center = center,
                style = Stroke(
                  width = 1.2.dp.toPx(),
                  pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 20f), 0f)
                )
              )

              listOf(45f, 135f, 225f, 315f).forEach { angle ->
                val rad = Math.toRadians(angle.toDouble())
                val bx = center.x + (radius * 1.03f * cos(rad)).toFloat()
                val by = center.y + (radius * 1.03f * sin(rad)).toFloat()
                drawCircle(
                  color = effectiveSurroundColor,
                  radius = 3.dp.toPx(),
                  center = Offset(bx, by)
                )
              }
            }
          }

          OrbitSurroundEffectStyle.RADAR_SONAR -> {
            val radarRot = if (isSurroundLive) surroundRadarAngle else 45f
            drawCircle(
              color = effectiveSurroundColor.copy(alpha = 0.40f),
              radius = radius * 0.99f,
              center = center,
              style = Stroke(width = 1.5.dp.toPx())
            )
            rotate(degrees = radarRot, pivot = center) {
              drawArc(
                brush = Brush.sweepGradient(
                  listOf(
                    Color.Transparent,
                    effectiveSurroundColor.copy(alpha = 0.05f),
                    effectiveSurroundColor.copy(alpha = 0.35f)
                  )
                ),
                startAngle = -60f,
                sweepAngle = 60f,
                useCenter = true,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f)
              )
              drawLine(
                color = effectiveSurroundColor.copy(alpha = 0.85f),
                start = center,
                end = Offset(center.x + radius, center.y),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
              )
              drawCircle(
                color = effectiveSurroundColor,
                radius = 4.dp.toPx(),
                center = Offset(center.x + radius, center.y)
              )
            }
          }

          OrbitSurroundEffectStyle.QUANTUM_FLARE -> {
            val flareRot = if (isSurroundLive) autoRotationSlow * 0.6f else 0f
            rotate(degrees = flareRot, pivot = center) {
              drawCircle(
                brush = Brush.sweepGradient(effectiveSurroundSpectrum),
                radius = radius * 0.98f,
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
              )
              for (i in 0 until 8) {
                val angRad = Math.toRadians((i * 45.0))
                val fx = center.x + (radius * 0.98f * cos(angRad)).toFloat()
                val fy = center.y + (radius * 0.98f * sin(angRad)).toFloat()
                val flareAlpha = if (isSurroundLive) ((sin(angRad * 2 + liveAngle * 0.05).toFloat() + 1f) / 2f * 0.5f + 0.4f) else 0.70f
                drawCircle(
                  color = effectiveSurroundColor.copy(alpha = flareAlpha),
                  radius = 3.5.dp.toPx(),
                  center = Offset(fx, fy)
                )
              }
            }
          }

          OrbitSurroundEffectStyle.MINIMAL_CLEAN -> {
            val minRot = if (isSurroundLive) autoRotationSlow * 0.25f else 0f
            rotate(degrees = minRot, pivot = center) {
              drawCircle(
                color = effectiveSurroundColor.copy(alpha = 0.35f),
                radius = radius * 0.98f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
              )
              drawCircle(
                color = effectiveSurroundColor.copy(alpha = 0.18f),
                radius = radius * 1.02f,
                center = center,
                style = Stroke(
                  width = 0.8.dp.toPx(),
                  pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 18f), 0f)
                )
              )
            }
          }
        }
      }

      // 1. Outer Ticks ring (using precomputed geometry)
      if (showTicks) {
        val tickRadius = radius * 0.95f
        val majorLen = 12.dp.toPx()
        val minorLen = 6.dp.toPx()
        val majorWidth = 2.dp.toPx()
        val minorWidth = 1.dp.toPx()
        val majorColor = if (isGlowOn) primaryColor else Color.White.copy(alpha = 0.50f)
        val minorColor = if (isGlowOn) primaryColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f)

        for (tick in PRECOMPUTED_TICKS) {
          val tickLen = if (tick.isMajor) majorLen else minorLen
          val tickColor = if (tick.isMajor) majorColor else minorColor
          val startX = center.x + (tickRadius - tickLen) * tick.cosVal
          val startY = center.y + (tickRadius - tickLen) * tick.sinVal
          val endX = center.x + tickRadius * tick.cosVal
          val endY = center.y + tickRadius * tick.sinVal

          drawLine(
            color = tickColor,
            start = Offset(startX, startY),
            end = Offset(endX, endY),
            strokeWidth = if (tick.isMajor) majorWidth else minorWidth,
            cap = StrokeCap.Round
          )
        }
      }

      if (!isGlowOn && !surroundEffectEnabled && !isBoosting) {
        // Default clean mode: no circular ring lines visible around the orbit ring
      } else {
        // 2. Rotating Segmented Arcs (Outer)
        val effectiveOuterRotation = autoRotationSlow + manualRotation + (if (isBoosting) turboRotation * animationSpeed.boostMultiplier else 0f)
        rotate(degrees = effectiveOuterRotation, pivot = center) {
          if (isGlowOn) {
            drawArc(
              brush = Brush.sweepGradient(
                listOf(primaryColor, Color.Transparent, secondaryColor, primaryColor)
              ),
              startAngle = 10f,
              sweepAngle = if (isBoosting) 110f else 70f,
              useCenter = false,
              topLeft = Offset(radius * 0.1f, radius * 0.1f),
              size = androidx.compose.ui.geometry.Size(radius * 1.8f, radius * 1.8f),
              style = Stroke(width = if (isBoosting) 4.dp.toPx() else 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            drawArc(
              color = secondaryColor,
              startAngle = 190f,
              sweepAngle = if (isBoosting) 90f else 55f,
              useCenter = false,
              topLeft = Offset(radius * 0.1f, radius * 0.1f),
              size = androidx.compose.ui.geometry.Size(radius * 1.8f, radius * 1.8f),
              style = Stroke(width = if (isBoosting) 4.dp.toPx() else 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
          } else {
            drawArc(
              color = Color.White.copy(alpha = 0.28f),
              startAngle = 10f,
              sweepAngle = if (isBoosting) 90f else 60f,
              useCenter = false,
              topLeft = Offset(radius * 0.1f, radius * 0.1f),
              size = androidx.compose.ui.geometry.Size(radius * 1.8f, radius * 1.8f),
              style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
            )

            drawArc(
              color = Color.White.copy(alpha = 0.16f),
              startAngle = 190f,
              sweepAngle = if (isBoosting) 70f else 45f,
              useCenter = false,
              topLeft = Offset(radius * 0.1f, radius * 0.1f),
              size = androidx.compose.ui.geometry.Size(radius * 1.8f, radius * 1.8f),
              style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
            )
          }
        }

        // 3. Middle Dashed Ring (Counter-rotating)
        val effectiveCounterRotation = counterRotation - (if (isBoosting) turboRotation * (animationSpeed.boostMultiplier * 0.8f) else 0f)
        rotate(degrees = effectiveCounterRotation, pivot = center) {
          drawCircle(
            color = if (isBoosting) primaryColor.copy(alpha = 0.6f) else (if (isGlowOn) primaryColor.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f)),
            radius = radius * 0.72f,
            center = center,
            style = Stroke(
              width = if (isBoosting) 2.dp.toPx() else 0.8.dp.toPx(),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
            )
          )

          drawArc(
            color = if (isGlowOn) accentColor else Color.White.copy(alpha = 0.15f),
            startAngle = 45f,
            sweepAngle = 40f,
            useCenter = false,
            topLeft = Offset(radius * 0.28f, radius * 0.28f),
            size = androidx.compose.ui.geometry.Size(radius * 1.44f, radius * 1.44f),
            style = Stroke(width = if (isGlowOn) 2.dp.toPx() else 0.9.dp.toPx(), cap = StrokeCap.Square)
          )
        }

        // 4. Inner Ring: concentric circular orbit ring framing the center core
        if (isGlowOn) {
          drawCircle(
            color = primaryColor.copy(alpha = if (isActionActive) 0.16f else 0.08f),
            radius = radius * 0.48f,
            center = center
          )
          drawCircle(
            color = if (isActionActive) Color(0xFF00E5FF).copy(alpha = 0.85f) else primaryColor.copy(alpha = 0.5f),
            radius = radius * 0.48f,
            center = center,
            style = Stroke(width = if (isActionActive) 2.dp.toPx() else 1.4.dp.toPx())
          )
        } else {
          drawCircle(
            color = Color.White.copy(alpha = 0.06f),
            radius = radius * 0.48f,
            center = center,
            style = Stroke(width = 0.8.dp.toPx())
          )
        }
      }

      // 5. High-tech targeting laser beam when app action is active in APPS mode
      if (selectedAppForAction != null && mode == OrbitRingMode.APPS) {
        val activeRingItems: List<Any> = if (!ringSlots.isNullOrEmpty()) ringSlots.take(20) else apps.take(8)
        val selectedIndex = activeRingItems.indexOfFirst { entry ->
          when (entry) {
            is AppItem -> entry.packageName == selectedAppForAction.packageName
            is RingSlot.App -> entry.pkg == selectedAppForAction.packageName
            else -> false
          }
        }
        if (selectedIndex >= 0) {
          val count = activeRingItems.size.coerceAtLeast(1)
          val baseAngleDeg = (360f / count) * selectedIndex - 90f
          val currentAngleDeg = baseAngleDeg + manualRotation + modeSwitchRotation.value
          val currentAngleRad = (currentAngleDeg * Math.PI / 180.0)
          val appPos = Offset(
            center.x + (radius * 0.74f * Math.cos(currentAngleRad)).toFloat(),
            center.y + (radius * 0.74f * Math.sin(currentAngleRad)).toFloat()
          )

          val targetPos = when (hoveredTarget) {
            OrbitHoverTarget.INFO -> Offset(center.x - radius * 0.22f, center.y)
            OrbitHoverTarget.DELETE -> Offset(center.x + radius * 0.22f, center.y)
            OrbitHoverTarget.NONE -> center
          }

          val beamColor = when (hoveredTarget) {
            OrbitHoverTarget.INFO -> InfoElectricCyan
            OrbitHoverTarget.DELETE -> DangerCrimson
            OrbitHoverTarget.NONE -> primaryColor
          }

          // Animated energy pulse laser
          drawLine(
            color = beamColor.copy(alpha = if (hoveredTarget != OrbitHoverTarget.NONE) 0.85f else 0.45f),
            start = appPos,
            end = targetPos,
            strokeWidth = if (hoveredTarget != OrbitHoverTarget.NONE) 3.5.dp.toPx() else 2.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f)
          )

          drawCircle(
            color = beamColor.copy(alpha = if (hoveredTarget != OrbitHoverTarget.NONE) 0.9f else 0.4f),
            radius = if (hoveredTarget != OrbitHoverTarget.NONE) 8.dp.toPx() else 4.dp.toPx(),
            center = targetPos
          )
        }
      }
    }

    // Interactive Action Icons or Apps around the orbit
    val orbitRadiusDp = ringDiameter / 2 * 0.74f
    val baseIconSize = (ringDiameter * 0.135f).coerceIn(44.dp, 58.dp)
    val dynamicIconSize = (baseIconSize * appIconScale).coerceIn(28.dp, 88.dp)

    AnimatedContent(
      targetState = mode,
      transitionSpec = {
        (fadeIn(animationSpec = tween(180))) togetherWith
          (fadeOut(animationSpec = tween(120)))
      },
      label = "orbit_mode_transition"
    ) { currentMode ->
      Box(
        modifier = Modifier.size(ringDiameter),
        contentAlignment = Alignment.Center
      ) {
        if (currentMode == OrbitRingMode.SYSTEM) {
          val count = actions.size
          actions.forEachIndexed { index, action ->
            val baseAngleDeg = (360f / count) * index - 90f
            val currentAngleDeg = baseAngleDeg + manualRotation + modeSwitchRotation.value
            val currentAngleRad = (currentAngleDeg * PI / 180.0)

            val offsetX = (orbitRadiusDp.value * cos(currentAngleRad)).dp
            val offsetY = (orbitRadiusDp.value * sin(currentAngleRad)).dp

            val isGlowOnMode = LauncherTheme.isGlowActive
            val isClean = !isGlowOnMode || LauncherTheme.colorIntensity == com.cyberos.nexuslauncher.settings.ColorIntensity.LOW

            val resolvedNeonColor = when (iconColorMode) {
              OrbitIconColorMode.CUSTOM -> iconNeonColor
              OrbitIconColorMode.MATCH_FONT -> currentTheme.textColor
              OrbitIconColorMode.MATCH_THEME -> primaryColor
              OrbitIconColorMode.RAINBOW_CYBER -> APP_RING_COLORS[index % APP_RING_COLORS.size]
              OrbitIconColorMode.CLEAN_WHITE -> Color.White
            }

            val effectiveTint = if (action.id == "boost") {
              primaryColor
            } else if (!isGlowOnMode) {
              Color.White.copy(alpha = 0.70f)
            } else if (isClean && iconColorMode != OrbitIconColorMode.CUSTOM) {
              Color(0xFFE2E8F0)
            } else {
              resolvedNeonColor
            }

            val effectiveBorder = if (action.id == "boost") {
              primaryColor
            } else if (!isGlowOnMode) {
              Color.White.copy(alpha = 0.28f)
            } else if (isClean && iconColorMode != OrbitIconColorMode.CUSTOM) {
              Color.White.copy(alpha = 0.40f)
            } else {
              resolvedNeonColor
            }

            Box(
              modifier = Modifier.offset(x = offsetX, y = offsetY)
            ) {
              RingIcon(
                action = action,
                size = dynamicIconSize,
                backgroundColor = currentTheme.card,
                borderColor = effectiveBorder,
                iconTint = effectiveTint,
                isSpecialActive = isBoosting && action.id == "boost",
                innerHaloColor = if (iconInnerGlowEnabled) resolvedNeonColor else Color.Transparent,
                backgroundDrawableRes = orbitIconDrawableRes
              )
            }
          }
        } else if (!ringSlots.isNullOrEmpty()) {
          val slots = ringSlots.take(20)
          val count = slots.size.coerceAtLeast(1)
          val slotDensityScale = if (count > 12) (12f / count).coerceAtLeast(0.72f) else 1f
          val slotIconSize = (dynamicIconSize * slotDensityScale).coerceIn(26.dp, 88.dp)
          val isGlowOnMode = LauncherTheme.isGlowActive
          val isClean = !isGlowOnMode || LauncherTheme.colorIntensity == com.cyberos.nexuslauncher.settings.ColorIntensity.LOW
          slots.forEachIndexed { index, slot ->
            val baseAngleDeg = (360f / count) * index - 90f
            val currentAngleDeg = baseAngleDeg + manualRotation + modeSwitchRotation.value
            val currentAngleRad = (currentAngleDeg * PI / 180.0)

            val offsetX = (orbitRadiusDp.value * cos(currentAngleRad)).dp
            val offsetY = (orbitRadiusDp.value * sin(currentAngleRad)).dp

            val resolvedNeonColor = when (iconColorMode) {
              OrbitIconColorMode.CUSTOM -> iconNeonColor
              OrbitIconColorMode.MATCH_FONT -> currentTheme.textColor
              OrbitIconColorMode.MATCH_THEME -> primaryColor
              OrbitIconColorMode.RAINBOW_CYBER -> (if (index == 0) primaryColor else APP_RING_COLORS[index % APP_RING_COLORS.size])
              OrbitIconColorMode.CLEAN_WHITE -> Color.White
            }

            val tintColor = if (!isGlowOnMode) {
              Color.White.copy(alpha = 0.22f)
            } else if (isClean && iconColorMode != OrbitIconColorMode.CUSTOM) {
              primaryColor.copy(alpha = 0.45f)
            } else {
              resolvedNeonColor
            }

            Box(
              modifier = Modifier.offset(x = offsetX, y = offsetY)
            ) {
              when (slot) {
                is RingSlot.App -> {
                  val app = apps.firstOrNull { it.packageName == slot.pkg }
                    ?: AppItem(packageName = slot.pkg, activityName = "", label = slot.pkg)
                  RingAppIcon(
                    app = app,
                    onClick = { onSlotClick?.invoke(slot) ?: onAppClick(app) },
                    onClickWithPosition = if (onAppClickWithPosition != null) { offset ->
                      onAppClickWithPosition(app, offset)
                    } else null,
                    onLongPressDragStart = if (mode == OrbitRingMode.APPS) { offset ->
                      onAppLongPressDragStart(app, offset)
                    } else null,
                    onDragMove = if (mode == OrbitRingMode.APPS) onAppDragMove else null,
                    onDragEnd = if (mode == OrbitRingMode.APPS) onAppDragEnd else null,
                    onDragCancel = if (mode == OrbitRingMode.APPS) onAppDragCancel else null,
                    isSelected = selectedAppForAction?.packageName == app.packageName,
                    size = slotIconSize,
                    borderColor = tintColor,
                    glowColor = resolvedNeonColor,
                    innerHaloColor = if (iconInnerGlowEnabled) resolvedNeonColor else Color.Transparent,
                    showLabel = showAppNames
                  )
                }
                is RingSlot.Folder, is RingSlot.Special -> {
                  val slotTag = when (slot) {
                    is RingSlot.Folder -> "ring_folder_${slot.id}"
                    is RingSlot.Special -> "ring_special_${slot.id}"
                    else -> "ring_slot"
                  }
                  val slotLabel = when (slot) {
                    is RingSlot.Folder -> slot.name
                    is RingSlot.Special -> if (slot.id == "dialer") "Dialer" else slot.id
                    else -> ""
                  }
                  Box(contentAlignment = Alignment.Center) {
                    RingSlotIcon(
                      slot = slot,
                      size = slotIconSize,
                      modifier = Modifier
                        .testTag(slotTag)
                        .pointerInput(slot) {
                          detectTapGestures(
                            onTap = { onSlotClick?.invoke(slot) },
                            onLongPress = { onSlotLongPress?.invoke(slot) }
                          )
                        }
                    )
                    if (showAppNames && slotLabel.isNotBlank()) {
                      val labelFontSize = ((slotIconSize.value * 0.20f).coerceIn(9f, 12.5f)).sp
                      Text(
                        text = slotLabel,
                        color = currentTheme.textColor,
                        fontSize = labelFontSize,
                        fontWeight = FontWeight.Medium,
                        lineHeight = (labelFontSize.value + 2f).sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                          .align(Alignment.BottomCenter)
                          .offset(y = 17.dp)
                          .widthIn(max = (slotIconSize + 26.dp).coerceAtLeast(68.dp))
                          .clip(RoundedCornerShape(6.dp))
                          .background(Color.Black.copy(alpha = 0.62f))
                          .padding(horizontal = 5.dp, vertical = 1.dp)
                          .testTag("ring_slot_label_${slotTag}")
                      )
                    }
                  }
                }
              }
            }
          }
        } else {
          val appList = if (apps.isEmpty()) emptyList() else apps.take(8)
          val count = appList.size.coerceAtLeast(1)
          val isGlowOnMode = LauncherTheme.isGlowActive
          val isClean = !isGlowOnMode || LauncherTheme.colorIntensity == com.cyberos.nexuslauncher.settings.ColorIntensity.LOW
          appList.forEachIndexed { index, app ->
            val baseAngleDeg = (360f / count) * index - 90f
            val currentAngleDeg = baseAngleDeg + manualRotation + modeSwitchRotation.value
            val currentAngleRad = (currentAngleDeg * PI / 180.0)

            val offsetX = (orbitRadiusDp.value * cos(currentAngleRad)).dp
            val offsetY = (orbitRadiusDp.value * sin(currentAngleRad)).dp

            val resolvedNeonColor = when (iconColorMode) {
              OrbitIconColorMode.CUSTOM -> iconNeonColor
              OrbitIconColorMode.MATCH_FONT -> currentTheme.textColor
              OrbitIconColorMode.MATCH_THEME -> primaryColor
              OrbitIconColorMode.RAINBOW_CYBER -> (if (index == 0) primaryColor else APP_RING_COLORS[index % APP_RING_COLORS.size])
              OrbitIconColorMode.CLEAN_WHITE -> Color.White
            }

            val tintColor = if (!isGlowOnMode) {
              Color.White.copy(alpha = 0.22f)
            } else if (isClean && iconColorMode != OrbitIconColorMode.CUSTOM) {
              primaryColor.copy(alpha = 0.45f)
            } else {
              resolvedNeonColor
            }

            Box(
              modifier = Modifier.offset(x = offsetX, y = offsetY)
            ) {
              RingAppIcon(
                app = app,
                onClick = { onAppClick(app) },
                onClickWithPosition = if (onAppClickWithPosition != null) { offset ->
                  onAppClickWithPosition(app, offset)
                } else null,
                onLongPressDragStart = if (mode == OrbitRingMode.APPS) { offset ->
                  onAppLongPressDragStart(app, offset)
                } else null,
                onDragMove = if (mode == OrbitRingMode.APPS) onAppDragMove else null,
                onDragEnd = if (mode == OrbitRingMode.APPS) onAppDragEnd else null,
                onDragCancel = if (mode == OrbitRingMode.APPS) onAppDragCancel else null,
                isSelected = selectedAppForAction?.packageName == app.packageName,
                size = dynamicIconSize,
                borderColor = tintColor,
                glowColor = resolvedNeonColor,
                innerHaloColor = if (iconInnerGlowEnabled) resolvedNeonColor else Color.Transparent,
                showLabel = showAppNames
              )
            }
          }
        }
      }
    }

    // Center Core (Time/Telemetry in SYSTEM mode, Central App Icon in APPS mode, or during boost / app action)
    val centerSize = if (isActionActive) ringDiameter * 0.54f else ringDiameter * 0.48f
    Box(
      modifier = Modifier.size(centerSize),
      contentAlignment = Alignment.Center
    ) {
      centerContent()
    }
  }
}
