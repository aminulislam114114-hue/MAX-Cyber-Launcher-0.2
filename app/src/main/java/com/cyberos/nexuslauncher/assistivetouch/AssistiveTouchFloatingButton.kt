package com.cyberos.nexuslauncher.assistivetouch

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.LocalThemeAssets
import com.cyberos.nexuslauncher.ui.theme.ThemedCircleImageContent
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun AssistiveTouchFloatingButton(
  config: AssistiveTouchConfig,
  onGesture: (AssistiveTouchGesture) -> Unit,
  onPositionChanged: (Float, Float) -> Unit,
  modifier: Modifier = Modifier
) {
  if (!config.isEnabled) return

  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current

  val pulseAnim = if (config.animationEnabled) {
    val infiniteTransition = rememberInfiniteTransition(label = "assistive_button_anim")
    infiniteTransition.animateFloat(
      initialValue = 0.85f,
      targetValue = 1.15f,
      animationSpec = infiniteRepeatable(
        animation = tween(
          durationMillis = config.animationSpeed.durationMs * 4,
          easing = FastOutSlowInEasing
        ),
        repeatMode = RepeatMode.Reverse
      ),
      label = "assistive_button_pulse"
    ).value
  } else 1.0f

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val screenWidthPx = constraints.maxWidth.toFloat()
    val screenHeightPx = constraints.maxHeight.toFloat()
    val btnSizePx = with(density) { config.buttonSizeDp.dp.toPx() }

    var currentX by remember(config.posXPercent, screenWidthPx) {
      mutableFloatStateOf(
        (config.posXPercent * (screenWidthPx - btnSizePx)).coerceIn(12f, screenWidthPx - btnSizePx - 12f)
      )
    }
    var currentY by remember(config.posYPercent, screenHeightPx) {
      mutableFloatStateOf(
        (config.posYPercent * (screenHeightPx - btnSizePx)).coerceIn(40f, screenHeightPx - btnSizePx - 40f)
      )
    }

    var dragAccumulatedX by remember { mutableFloatStateOf(0f) }
    var dragAccumulatedY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    var lastTapTime by remember { mutableLongStateOf(0L) }

    val shapeModifier = when (config.buttonShape) {
      AssistiveButtonShape.CIRCLE -> CircleShape
      AssistiveButtonShape.ROUNDED_SQUARE -> RoundedCornerShape(12.dp)
      AssistiveButtonShape.SQUIRCLE -> RoundedCornerShape(18.dp)
      AssistiveButtonShape.HEXAGON -> RoundedCornerShape(8.dp)
      AssistiveButtonShape.OCTAGON -> RoundedCornerShape(10.dp)
    }

    val themeAssets = LocalThemeAssets.current
    val themedAssistiveIcon = themeAssets.assistiveTouchIcon

    Box(
      modifier = Modifier
        .offset { IntOffset(currentX.roundToInt(), currentY.roundToInt()) }
        .size(config.buttonSizeDp.dp)
        .shadow(
          elevation = if (isDragging) 12.dp else 6.dp,
          shape = shapeModifier,
          ambientColor = if (themedAssistiveIcon != null) Color(0xFF7C4DFF) else config.buttonColor,
          spotColor = if (themedAssistiveIcon != null) Color(0xFF7C4DFF) else config.buttonColor
        )
        .clip(shapeModifier)
        .background(CyberBlack.copy(alpha = config.buttonOpacity * 0.92f))
        .then(
          if (themedAssistiveIcon == null) {
            Modifier.border(
              width = 1.6.dp,
              color = config.buttonColor.copy(alpha = config.buttonOpacity),
              shape = shapeModifier
            )
          } else Modifier
        )
        .pointerInput(config) {
          detectTapGestures(
            onTap = {
              val now = System.currentTimeMillis()
              if (now - lastTapTime < 320) {
                // Double tap detected! Fast & reliable action (e.g. Lock screen)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onGesture(AssistiveTouchGesture.DOUBLE_TAP)
                lastTapTime = 0L
              } else {
                lastTapTime = now
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onGesture(AssistiveTouchGesture.SINGLE_TAP)
              }
            },
            onLongPress = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onGesture(AssistiveTouchGesture.LONG_PRESS)
            }
          )
        }
        .pointerInput(config, screenWidthPx, screenHeightPx) {
          detectDragGestures(
            onDragStart = {
              isDragging = true
              dragAccumulatedX = 0f
              dragAccumulatedY = 0f
            },
            onDrag = { change, dragAmount ->
              change.consume()
              dragAccumulatedX += dragAmount.x
              dragAccumulatedY += dragAmount.y
              currentX = (currentX + dragAmount.x).coerceIn(10f, screenWidthPx - btnSizePx - 10f)
              currentY = (currentY + dragAmount.y).coerceIn(36f, screenHeightPx - btnSizePx - 36f)
            },
            onDragEnd = {
              isDragging = false
              val totalDist = abs(dragAccumulatedX) + abs(dragAccumulatedY)
              if (totalDist > 80f) {
                // Determine swipe gesture direction if flicked
                val isHorizontal = abs(dragAccumulatedX) > abs(dragAccumulatedY)
                if (isHorizontal) {
                  if (dragAccumulatedX > 110f) {
                    onGesture(AssistiveTouchGesture.SWIPE_RIGHT)
                  } else if (dragAccumulatedX < -110f) {
                    onGesture(AssistiveTouchGesture.SWIPE_LEFT)
                  }
                } else {
                  if (dragAccumulatedY > 110f) {
                    onGesture(AssistiveTouchGesture.SWIPE_DOWN)
                  } else if (dragAccumulatedY < -110f) {
                    onGesture(AssistiveTouchGesture.SWIPE_UP)
                  }
                }
              }

              // Auto snap to closest edge (left or right) for clean ergonomics
              val snapToLeft = currentX < (screenWidthPx - btnSizePx) / 2f
              val targetX = if (snapToLeft) 14f else (screenWidthPx - btnSizePx - 14f)
              currentX = targetX

              val percentX = currentX / (screenWidthPx - btnSizePx)
              val percentY = currentY / (screenHeightPx - btnSizePx)
              onPositionChanged(percentX, percentY)
            },
            onDragCancel = {
              isDragging = false
            }
          )
        }
        .testTag("assistive_touch_floating_button"),
      contentAlignment = Alignment.Center
    ) {
      if (themedAssistiveIcon != null) {
        ThemedCircleImageContent(
          icon = themedAssistiveIcon,
          contentDescription = "Assistive Touch",
          ringColor = Color(0xFF7C4DFF),
          imageAlpha = config.buttonOpacity.coerceIn(0.65f, 1f),
          imageTestTag = "assistive_touch_themed_icon"
        )
      } else {
        // Custom Button Icon Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.width / 2f
        val color = config.buttonColor
        val scale = if (config.animationEnabled) pulseAnim else 1f

        when (config.buttonIcon) {
          AssistiveButtonIcon.DOT_HALO -> {
            // Classic Assistive Touch triple concentric rings
            drawCircle(
              color = color.copy(alpha = 0.22f),
              radius = radius * 0.85f * scale,
              center = center
            )
            drawCircle(
              color = color.copy(alpha = 0.55f),
              radius = radius * 0.65f,
              center = center,
              style = Stroke(width = 1.8.dp.toPx())
            )
            drawCircle(
              color = Color.White,
              radius = radius * 0.35f,
              center = center
            )
          }

          AssistiveButtonIcon.CYBER_CORE -> {
            // Sci-Fi rotating reactor core
            drawCircle(
              brush = Brush.radialGradient(
                colors = listOf(color, color.copy(alpha = 0.1f)),
                center = center,
                radius = radius * 0.9f
              ),
              radius = radius * 0.8f * scale,
              center = center
            )
            drawCircle(
              color = Color.White,
              radius = radius * 0.30f,
              center = center
            )
            for (i in 0 until 4) {
              val ang = Math.toRadians((i * 90.0) + (if (config.animationEnabled) pulseAnim * 40f else 0f))
              val p1 = Offset((center.x + cos(ang) * radius * 0.45f).toFloat(), (center.y + sin(ang) * radius * 0.45f).toFloat())
              val p2 = Offset((center.x + cos(ang) * radius * 0.80f).toFloat(), (center.y + sin(ang) * radius * 0.80f).toFloat())
              drawLine(color = color, start = p1, end = p2, strokeWidth = 2.dp.toPx())
            }
          }

          AssistiveButtonIcon.TARGET_CROSSHAIR -> {
            drawCircle(
              color = color.copy(alpha = 0.7f),
              radius = radius * 0.65f,
              center = center,
              style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
              color = Color.White,
              radius = radius * 0.18f,
              center = center
            )
            drawLine(color = color, start = Offset(center.x - radius * 0.8f, center.y), end = Offset(center.x + radius * 0.8f, center.y), strokeWidth = 1.5.dp.toPx())
            drawLine(color = color, start = Offset(center.x, center.y - radius * 0.8f), end = Offset(center.x, center.y + radius * 0.8f), strokeWidth = 1.5.dp.toPx())
          }

          AssistiveButtonIcon.DIAMOND -> {
            val path = Path().apply {
              moveTo(center.x, center.y - radius * 0.75f * scale)
              lineTo(center.x + radius * 0.75f * scale, center.y)
              lineTo(center.x, center.y + radius * 0.75f * scale)
              lineTo(center.x - radius * 0.75f * scale, center.y)
              close()
            }
            drawPath(path = path, color = color.copy(alpha = 0.25f))
            drawPath(path = path, color = color, style = Stroke(width = 2.dp.toPx()))
            drawCircle(color = Color.White, radius = radius * 0.25f, center = center)
          }

          AssistiveButtonIcon.STAR_ORB -> {
            drawCircle(
              brush = Brush.sweepGradient(listOf(color, Color.White, color)),
              radius = radius * 0.75f * scale,
              center = center,
              style = Stroke(width = 2.2.dp.toPx())
            )
            drawCircle(color = color.copy(alpha = 0.4f), radius = radius * 0.45f, center = center)
            drawCircle(color = Color.White, radius = radius * 0.20f, center = center)
          }

          AssistiveButtonIcon.NEXUS_LOGO -> {
            drawCircle(color = color.copy(alpha = 0.4f), radius = radius * 0.8f, center = center, style = Stroke(width = 1.2.dp.toPx()))
            for (i in 0 until 6) {
              val ang = Math.toRadians((i * 60.0) + (if (config.animationEnabled) pulseAnim * 20f else 0f))
              val dotCenter = Offset(
                (center.x + cos(ang) * radius * 0.55f).toFloat(),
                (center.y + sin(ang) * radius * 0.55f).toFloat()
              )
              drawCircle(color = color, radius = 2.2.dp.toPx(), center = dotCenter)
            }
            drawCircle(color = Color.White, radius = radius * 0.28f, center = center)
          }
        }
      }
      }
    }
  }
}
