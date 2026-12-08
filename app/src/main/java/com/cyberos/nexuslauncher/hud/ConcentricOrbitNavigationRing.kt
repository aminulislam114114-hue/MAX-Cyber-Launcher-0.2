package com.cyberos.nexuslauncher.hud

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.ui.pulsingCyberGlow
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Precomputed tick marks along a 360-degree circle (36 ticks = every 10 degrees).
 */
private data class HudOrbitTick(val cosVal: Float, val sinVal: Float, val isMajor: Boolean, val angleDeg: Float)

private val ORBIT_HUD_TICKS: List<HudOrbitTick> = (0 until 36).map { i ->
  val angleDeg = i * 10f
  val angleRad = Math.toRadians(angleDeg.toDouble())
  HudOrbitTick(
    cosVal = cos(angleRad).toFloat(),
    sinVal = sin(angleRad).toFloat(),
    isMajor = (i % 3 == 0),
    angleDeg = angleDeg
  )
}

/**
 * ConcentricOrbitNavigationRing
 *
 * Implements a composable that draws rotating concentric circular orbit rings around a
 * central app icon to create the HUD-style main screen navigation:
 *
 * 1. Rotating Concentric Circular Orbit Rings:
 *    - Outer Ring: Slow clockwise rotation with sweep neon gradients, outer HUD tick marks,
 *      cardinal brackets, and segmented telemetry arcs.
 *    - Middle Ring: Counter-clockwise rotation with dashed techno-path, orbital app nodes,
 *      and radial tracking beacons.
 *    - Inner Ring: Smooth clockwise pulse with precision reticle crosshairs (`[ + ]`).
 *    - Core Ring: Circular rotating bezel and glowing aura housing the central app icon.
 *
 * 2. Central App Icon:
 *    - Prominently positioned at the center of the concentric rings.
 *    - Cradled in a glowing cyber bezel with interactive ripple and launch trigger.
 *    - Displays central app icon, title badge ("CORE // APP"), and status pulse.
 *
 * 3. Orbiting Navigation Apps:
 *    - Configurable apps arranged in angular orbit around the central icon.
 *    - Interactive touch drag allows manual spinning with momentum.
 *    - Launching on tap with position metadata for cyber launch animations.
 */
@Composable
fun ConcentricOrbitNavigationRing(
  orbitingApps: List<AppItem>,
  onAppClick: (AppItem) -> Unit,
  modifier: Modifier = Modifier,
  centralApp: AppItem? = null,
  onCentralAppClick: ((AppItem) -> Unit)? = null,
  onAppClickWithPosition: ((AppItem, Offset?) -> Unit)? = null,
  ringDiameter: Dp = 320.dp,
  centralIconSize: Dp = 60.dp,
  orbitIconSize: Dp = 44.dp,
  accentColor: Color = NeonCyan,
  secondaryColor: Color = ElectricBlue,
  isGlowEnabled: Boolean = true,
  showAppLabels: Boolean = true,
  onToggleMode: (() -> Unit)? = null
) {
  val haptic = LocalHapticFeedback.current
  val coroutineScope = rememberCoroutineScope()

  // Manual drag rotation offset
  var manualRotation by remember { mutableFloatStateOf(0f) }

  // --------------------------------------------------------------------------
  // ROTATION ANIMATIONS FOR CONCENTRIC CIRCULAR RINGS
  // --------------------------------------------------------------------------
  val infiniteTransition = rememberInfiniteTransition(label = "concentric_orbit_anim")

  // Outer ring rotation (slow, steady, clockwise: 45 seconds)
  val autoRotationOuter by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 45000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "outer_ring_spin"
  )

  // Middle ring rotation (counter-clockwise: 32 seconds)
  val autoRotationMiddle by infiniteTransition.animateFloat(
    initialValue = 360f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 32000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "middle_ring_spin"
  )

  // Inner ring rotation (clockwise: 18 seconds)
  val autoRotationInner by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 18000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "inner_ring_spin"
  )

  // Central core bezel rotation (counter-clockwise: 12 seconds)
  val coreBezelRotation by infiniteTransition.animateFloat(
    initialValue = 360f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 12000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "core_bezel_spin"
  )

  // Pulse effect for central glow aura
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.05f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulse_scale"
  )

  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 0.25f,
    targetValue = 0.65f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulse_alpha"
  )

  // Apps to display in orbit around the center (up to 8 apps)
  val displayedOrbitApps = remember(orbitingApps, centralApp) {
    val filtered = if (centralApp != null) {
      orbitingApps.filterNot { it.packageName == centralApp.packageName }
    } else {
      orbitingApps
    }
    filtered.take(8)
  }

  // Effective central app (only present if explicitly passed)
  val effectiveCentralApp = centralApp

  Box(
    modifier = modifier
      .size(ringDiameter)
      .pointerInput(Unit) {
        detectDragGestures(
          onDrag = { change, dragAmount ->
            change.consume()
            manualRotation += dragAmount.x * 0.28f
          }
        )
      }
      .testTag("concentric_orbit_hud_navigation"),
    contentAlignment = Alignment.Center
  ) {
    // ------------------------------------------------------------------------
    // CONCENTRIC CIRCULAR RINGS (CANVAS LAYER)
    // ------------------------------------------------------------------------
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = size.width / 2f

      // ----------------------------------------------------------------------
      // 1. OUTER RING (Radius ~ 95% of total): Rotating ticks & segmented arcs
      // ----------------------------------------------------------------------
      val outerRadius = radius * 0.95f
      val effectiveOuterRot = autoRotationOuter + manualRotation

      // A. Outer HUD Ticks (36 ticks with 10-degree increments)
      val majorLen = 10.dp.toPx()
      val minorLen = 5.dp.toPx()
      val majorWidth = 2.dp.toPx()
      val minorWidth = 1.dp.toPx()

      for (tick in ORBIT_HUD_TICKS) {
        val rad = Math.toRadians((tick.angleDeg + effectiveOuterRot).toDouble())
        val cosV = cos(rad).toFloat()
        val sinV = sin(rad).toFloat()
        val tickLen = if (tick.isMajor) majorLen else minorLen
        val tickColor = if (tick.isMajor) {
          accentColor.copy(alpha = if (isGlowEnabled) 0.85f else 0.50f)
        } else {
          accentColor.copy(alpha = if (isGlowEnabled) 0.35f else 0.20f)
        }

        val startX = center.x + (outerRadius - tickLen) * cosV
        val startY = center.y + (outerRadius - tickLen) * sinV
        val endX = center.x + outerRadius * cosV
        val endY = center.y + outerRadius * sinV

        drawLine(
          color = tickColor,
          start = Offset(startX, startY),
          end = Offset(endX, endY),
          strokeWidth = if (tick.isMajor) majorWidth else minorWidth,
          cap = StrokeCap.Round
        )
      }

      // B. Rotating Outer Segmented Arcs
      rotate(degrees = effectiveOuterRot, pivot = center) {
        // Glowing Outer Sweep Arc
        drawArc(
          brush = Brush.sweepGradient(
            listOf(
              accentColor.copy(alpha = if (isGlowEnabled) 0.9f else 0.5f),
              Color.Transparent,
              secondaryColor.copy(alpha = if (isGlowEnabled) 0.8f else 0.4f),
              accentColor.copy(alpha = if (isGlowEnabled) 0.9f else 0.5f)
            )
          ),
          startAngle = 15f,
          sweepAngle = 75f,
          useCenter = false,
          topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
          size = androidx.compose.ui.geometry.Size(outerRadius * 2f, outerRadius * 2f),
          style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // Opposing Outer Arc
        drawArc(
          color = secondaryColor.copy(alpha = if (isGlowEnabled) 0.75f else 0.35f),
          startAngle = 195f,
          sweepAngle = 60f,
          useCenter = false,
          topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
          size = androidx.compose.ui.geometry.Size(outerRadius * 2f, outerRadius * 2f),
          style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Cardinal Accent Dots at 0°, 90°, 180°, 270°
        listOf(0f, 90f, 180f, 270f).forEach { cardinalDeg ->
          val rad = Math.toRadians(cardinalDeg.toDouble())
          val dx = center.x + outerRadius * cos(rad).toFloat()
          val dy = center.y + outerRadius * sin(rad).toFloat()
          drawCircle(
            color = accentColor,
            radius = 2.5.dp.toPx(),
            center = Offset(dx, dy)
          )
        }
      }

      // ----------------------------------------------------------------------
      // 2. MIDDLE ORBIT RING (Radius ~ 72% of total): App orbital trajectory
      // ----------------------------------------------------------------------
      val middleRadius = radius * 0.72f
      val effectiveMiddleRot = autoRotationMiddle - manualRotation * 0.5f

      // Dashed circular guide for the app orbit
      rotate(degrees = effectiveMiddleRot, pivot = center) {
        drawCircle(
          color = accentColor.copy(alpha = if (isGlowEnabled) 0.35f else 0.15f),
          radius = middleRadius,
          center = center,
          style = Stroke(
            width = 1.2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
          )
        )

        // Middle Techno Arc highlights
        drawArc(
          color = secondaryColor.copy(alpha = if (isGlowEnabled) 0.65f else 0.30f),
          startAngle = 45f,
          sweepAngle = 50f,
          useCenter = false,
          topLeft = Offset(center.x - middleRadius, center.y - middleRadius),
          size = androidx.compose.ui.geometry.Size(middleRadius * 2f, middleRadius * 2f),
          style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )

        drawArc(
          color = accentColor.copy(alpha = if (isGlowEnabled) 0.65f else 0.30f),
          startAngle = 225f,
          sweepAngle = 45f,
          useCenter = false,
          topLeft = Offset(center.x - middleRadius, center.y - middleRadius),
          size = androidx.compose.ui.geometry.Size(middleRadius * 2f, middleRadius * 2f),
          style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        )
      }

      // ----------------------------------------------------------------------
      // 3. INNER RETICLE RING (Radius ~ 48% of total): Concentric HUD reticle
      // ----------------------------------------------------------------------
      val innerRadius = radius * 0.48f
      val effectiveInnerRot = autoRotationInner + manualRotation * 0.3f

      // Ambient radial bloom behind inner core
      if (isGlowEnabled) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              accentColor.copy(alpha = 0.18f * pulseAlpha),
              Color.Transparent
            )
          ),
          radius = innerRadius * 1.25f * pulseScale,
          center = center
        )
      }

      rotate(degrees = effectiveInnerRot, pivot = center) {
        // Inner dashed hairline circle
        drawCircle(
          color = accentColor.copy(alpha = if (isGlowEnabled) 0.45f else 0.20f),
          radius = innerRadius,
          center = center,
          style = Stroke(
            width = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 14f), 0f)
          )
        )

        // 4 Reticle Crosshair Corner Brackets at 45°, 135°, 225°, 315°
        listOf(45f, 135f, 225f, 315f).forEach { angleDeg ->
          val rad = Math.toRadians(angleDeg.toDouble())
          val cosV = cos(rad).toFloat()
          val sinV = sin(rad).toFloat()
          val bStartX = center.x + (innerRadius - 8.dp.toPx()) * cosV
          val bStartY = center.y + (innerRadius - 8.dp.toPx()) * sinV
          val bEndX = center.x + (innerRadius + 6.dp.toPx()) * cosV
          val bEndY = center.y + (innerRadius + 6.dp.toPx()) * sinV

          drawLine(
            color = accentColor.copy(alpha = 0.8f),
            start = Offset(bStartX, bStartY),
            end = Offset(bEndX, bEndY),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Square
          )
        }
      }

      // ----------------------------------------------------------------------
      // 4. CENTRAL CORE BEZEL (Radius ~ 30% of total): Surrounds central app icon
      // ----------------------------------------------------------------------
      val coreRadius = (centralIconSize.toPx() / 2f) + 8.dp.toPx()

      rotate(degrees = coreBezelRotation, pivot = center) {
        // Rotating segmented border immediately around the central icon
        drawCircle(
          color = accentColor.copy(alpha = if (isGlowEnabled) 0.75f else 0.40f),
          radius = coreRadius,
          center = center,
          style = Stroke(
            width = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
          )
        )

        // Dual accent bracket arcs around central app icon
        drawArc(
          color = secondaryColor,
          startAngle = 10f,
          sweepAngle = 40f,
          useCenter = false,
          topLeft = Offset(center.x - coreRadius, center.y - coreRadius),
          size = androidx.compose.ui.geometry.Size(coreRadius * 2f, coreRadius * 2f),
          style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
          color = secondaryColor,
          startAngle = 190f,
          sweepAngle = 40f,
          useCenter = false,
          topLeft = Offset(center.x - coreRadius, center.y - coreRadius),
          size = androidx.compose.ui.geometry.Size(coreRadius * 2f, coreRadius * 2f),
          style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
      }
    }

    // ------------------------------------------------------------------------
    // CENTRAL APP ICON (HUD HUB CORE)
    // ------------------------------------------------------------------------
    if (effectiveCentralApp != null) {
      CentralAppHubIcon(
        app = effectiveCentralApp,
        size = centralIconSize,
        accentColor = accentColor,
        isGlowEnabled = isGlowEnabled,
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onCentralAppClick?.invoke(effectiveCentralApp)
        },
        onClickWithPosition = onAppClickWithPosition
      )
    }

    // ------------------------------------------------------------------------
    // ORBITING NAVIGATION APP ICONS
    // ------------------------------------------------------------------------
    val count = displayedOrbitApps.size.coerceAtLeast(1)
    val orbitRadiusDp = (ringDiameter / 2f) * 0.72f

    displayedOrbitApps.forEachIndexed { index, app ->
      // Calculate angular position around the concentric circle
      val baseAngleDeg = (360f / count) * index - 90f
      val currentAngleDeg = baseAngleDeg + manualRotation
      val currentAngleRad = (currentAngleDeg * PI / 180.0)

      val offsetX = (orbitRadiusDp.value * cos(currentAngleRad)).dp
      val offsetY = (orbitRadiusDp.value * sin(currentAngleRad)).dp

      Box(
        modifier = Modifier
          .offset(x = offsetX, y = offsetY)
          .align(Alignment.Center)
      ) {
        OrbitingNavAppNode(
          app = app,
          size = orbitIconSize,
          accentColor = accentColor,
          secondaryColor = secondaryColor,
          isGlowEnabled = isGlowEnabled,
          showLabel = showAppLabels,
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onAppClick(app)
          },
          onClickWithPosition = onAppClickWithPosition
        )
      }
    }
  }
}

/**
 * CentralAppHubIcon: The hero app icon at the center of the concentric HUD orbit rings.
 */
@Composable
private fun CentralAppHubIcon(
  app: AppItem,
  size: Dp,
  accentColor: Color,
  isGlowEnabled: Boolean,
  onClick: () -> Unit,
  onClickWithPosition: ((AppItem, Offset?) -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val haptic = LocalHapticFeedback.current
  var layoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier.semantics { contentDescription = "Central Hub: ${app.displayName}" }
  ) {
    val glowMod = if (isGlowEnabled) {
      Modifier.pulsingCyberGlow(
        color = accentColor,
        isCircular = true,
        spread = 8.dp,
        minAlpha = 0.30f,
        maxAlpha = 0.70f
      )
    } else Modifier

    Box(
      modifier = Modifier
        .size(size)
        .onGloballyPositioned { layoutCoords = it }
        .then(glowMod)
        .clip(CircleShape)
        .background(CyberBlack.copy(alpha = 0.95f))
        .border(1.8.dp, accentColor, CircleShape)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true, color = accentColor)
        ) {
          val centerInRoot = layoutCoords?.takeIf { it.isAttached }?.let { coords ->
            val s = coords.size
            coords.localToRoot(Offset(s.width / 2f, s.height / 2f))
          }
          if (onClickWithPosition != null) {
            onClickWithPosition(app, centerInRoot)
          } else {
            onClick()
          }
        }
        .testTag("central_orbit_app_icon"),
      contentAlignment = Alignment.Center
    ) {
      val bitmap = app.bitmapIcon
      if (bitmap != null) {
        Image(
          bitmap = bitmap,
          contentDescription = app.displayName,
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .size(size * 0.70f)
            .clip(CircleShape)
        )
      } else {
        Box(
          modifier = Modifier
            .size(size * 0.70f)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.25f)),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = app.displayName.take(1).uppercase(),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(4.dp))

    // Cyber HUD Badge below central app icon
    Text(
      text = app.displayName.uppercase(),
      color = Color.White,
      fontSize = 9.5.sp,
      fontWeight = FontWeight.ExtraBold,
      fontFamily = FontFamily.Monospace,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
      modifier = Modifier
        .background(Color(0xCC050E18), RoundedCornerShape(4.dp))
        .border(0.6.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
        .padding(horizontal = 6.dp, vertical = 1.dp)
    )
  }
}

/**
 * OrbitingNavAppNode: Navigation node app icon orbiting around the central app icon.
 */
@Composable
private fun OrbitingNavAppNode(
  app: AppItem,
  size: Dp,
  accentColor: Color,
  secondaryColor: Color,
  isGlowEnabled: Boolean,
  showLabel: Boolean,
  onClick: () -> Unit,
  onClickWithPosition: ((AppItem, Offset?) -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  var layoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier.semantics { contentDescription = app.displayName }
  ) {
    val glowMod = if (isGlowEnabled) {
      Modifier.drawBehind {
        drawCircle(
          color = accentColor.copy(alpha = 0.22f),
          radius = (size.toPx() / 2f) + 3.dp.toPx(),
          center = center
        )
      }
    } else Modifier

    Box(
      modifier = Modifier
        .size(size)
        .onGloballyPositioned { layoutCoords = it }
        .then(glowMod)
        .clip(CircleShape)
        .background(Color(0xE60A101D))
        .border(1.2.dp, accentColor.copy(alpha = 0.85f), CircleShape)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = ripple(bounded = true, color = accentColor)
        ) {
          val centerInRoot = layoutCoords?.takeIf { it.isAttached }?.let { coords ->
            val s = coords.size
            coords.localToRoot(Offset(s.width / 2f, s.height / 2f))
          }
          if (onClickWithPosition != null) {
            onClickWithPosition(app, centerInRoot)
          } else {
            onClick()
          }
        }
        .testTag("orbiting_app_node_${app.packageName}"),
      contentAlignment = Alignment.Center
    ) {
      val bitmap = app.bitmapIcon
      if (bitmap != null) {
        Image(
          bitmap = bitmap,
          contentDescription = app.displayName,
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .size(size * 0.68f)
            .clip(CircleShape)
        )
      } else {
        Text(
          text = app.displayName.take(1).uppercase(),
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp
        )
      }
    }

    if (showLabel) {
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = app.displayName,
        color = Color.White.copy(alpha = 0.90f),
        fontSize = 8.5.sp,
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.Monospace,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center
      )
    }
  }
}
