package com.cyberos.nexuslauncher.hud

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.cyberos.nexuslauncher.data.rememberAppIcon
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.ui.pulsingCyberGlow
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.NeonCyan

enum class OrbitRingMode {
  SYSTEM,
  APPS
}

data class OrbitAction(
  val id: String,
  val label: String,
  val icon: ImageVector,
  val tint: Color = NeonCyan,
  val onClick: () -> Unit
)

@Composable
fun RingIcon(
  action: OrbitAction,
  modifier: Modifier = Modifier,
  size: Dp = 46.dp,
  backgroundColor: Color = CyberCardSurface,
  borderColor: Color = NeonCyan,
  iconTint: Color = NeonCyan,
  isSpecialActive: Boolean = false,
  innerHaloColor: Color = Color.Transparent,
  backgroundDrawableRes: Int? = null
) {
  val interactionSource = remember { MutableInteractionSource() }

  // Only run boost shake & scale animation when special active (purging RAM)
  val boostScale: Float
  val boostShake: Float
  if (isSpecialActive) {
    val infiniteTransition = rememberInfiniteTransition(label = "ring_icon_anim")
    boostScale = infiniteTransition.animateFloat(
      initialValue = 1f,
      targetValue = 1.22f,
      animationSpec = infiniteRepeatable(
        animation = tween(120, easing = LinearEasing),
        repeatMode = RepeatMode.Reverse
      ),
      label = "boost_icon_scale"
    ).value
    boostShake = infiniteTransition.animateFloat(
      initialValue = -3f,
      targetValue = 3f,
      animationSpec = infiniteRepeatable(
        animation = tween(60, easing = LinearEasing),
        repeatMode = RepeatMode.Reverse
      ),
      label = "boost_icon_shake"
    ).value
  } else {
    boostScale = 1f
    boostShake = 0f
  }

  val isGlowOn = com.cyberos.nexuslauncher.ui.theme.LauncherTheme.isGlowActive
  val colorIntensity = com.cyberos.nexuslauncher.ui.theme.LauncherTheme.colorIntensity
  val isClean = !isGlowOn || colorIntensity == com.cyberos.nexuslauncher.settings.ColorIntensity.LOW
  val effectiveBorder = if (isClean && innerHaloColor == Color.Transparent) {
    if (isSpecialActive) Color.White else Color.White.copy(alpha = 0.28f)
  } else {
    if (isSpecialActive) Color.White else borderColor
  }
  val effectiveTint = if (isClean && innerHaloColor == Color.Transparent) {
    if (isSpecialActive) Color.White else Color(0xFFE2E8F0)
  } else {
    if (isSpecialActive) Color.White else iconTint
  }

  Box(
    modifier = modifier
      .testTag("orbit_action_icon_${action.id}")
      .size(size)
      .scale(if (isSpecialActive) boostScale else 1f)
      .semantics { contentDescription = action.label }
      .then(
        if (isSpecialActive) {
          Modifier.pulsingCyberGlow(
            color = NeonCyan,
            isCircular = true,
            spread = 6.dp,
            minAlpha = 0.35f,
            maxAlpha = 0.85f
          )
        } else if (isGlowOn) {
          Modifier.drawBehind {
            val r = (size.toPx() / 2f) + 3.dp.toPx()
            drawCircle(
              color = borderColor.copy(alpha = 0.22f),
              radius = r,
              center = center
            )
          }
        } else Modifier
      )
      .clip(CircleShape)
      .background(
        when {
          isSpecialActive -> effectiveTint.copy(alpha = 0.25f)
          backgroundDrawableRes != null -> Color.Black
          else -> backgroundColor
        }
      )
      .then(
        if (innerHaloColor != Color.Transparent && backgroundDrawableRes == null) {
          Modifier.background(
            Brush.radialGradient(
              colors = listOf(
                innerHaloColor.copy(alpha = if (isGlowOn) 0.35f else 0.14f),
                Color.Transparent
              )
            )
          )
        } else Modifier
      )
      .border(
        if (isSpecialActive) 1.6.dp else 1.2.dp,
        effectiveBorder,
        CircleShape
      )
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = true, color = effectiveTint)
      ) {
        action.onClick()
      },
    contentAlignment = Alignment.Center
  ) {
    if (backgroundDrawableRes != null) {
      Image(
        painter = painterResource(id = backgroundDrawableRes),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .clip(CircleShape)
          .testTag("orbit_ring_icon_theme_bg_${action.id}")
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = 0.28f))
      )
    }
    Icon(
      imageVector = action.icon,
      contentDescription = action.label,
      tint = if (backgroundDrawableRes != null && !isSpecialActive) Color.White else effectiveTint,
      modifier = Modifier
        .size(size * 0.50f)
        .rotate(if (isSpecialActive && action.id == "boost") 45f + boostShake else 0f)
    )
  }
}

@Composable
fun RingAppIcon(
  app: AppItem,
  onClick: () -> Unit,
  onClickWithPosition: ((Offset?) -> Unit)? = null,
  onLongPressDragStart: ((Offset) -> Unit)? = null,
  onDragMove: ((Offset) -> Unit)? = null,
  onDragEnd: (() -> Unit)? = null,
  onDragCancel: (() -> Unit)? = null,
  isSelected: Boolean = false,
  modifier: Modifier = Modifier,
  size: Dp = 46.dp,
  backgroundColor: Color = CyberBlack.copy(alpha = 0.92f),
  borderColor: Color = NeonCyan,
  glowColor: Color = NeonCyan,
  innerHaloColor: Color = Color.Transparent,
  showLabel: Boolean = false
) {
  var layoutCoords: LayoutCoordinates? by remember { mutableStateOf(null) }
  val coroutineScope = rememberCoroutineScope()
  val context = LocalContext.current
  val resolvedDisplayName = remember(app.packageName, app.displayName) {
    if (app.displayName.isNotBlank() && app.displayName != app.packageName) {
      app.displayName
    } else {
      runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(app.packageName, 0)).toString()
      }.getOrNull()?.takeIf { it.isNotBlank() } ?: app.displayName
    }
  }
  val isGlowOn = com.cyberos.nexuslauncher.ui.theme.LauncherTheme.isGlowActive
  val colorIntensity = com.cyberos.nexuslauncher.ui.theme.LauncherTheme.colorIntensity
  val isClean = !isGlowOn || colorIntensity == com.cyberos.nexuslauncher.settings.ColorIntensity.LOW

  val effectiveBorder = if (isClean && innerHaloColor == Color.Transparent) {
    if (isSelected) Color.White else Color.White.copy(alpha = 0.20f)
  } else {
    if (isSelected) Color.White else borderColor
  }
  val effectiveBg = if (isSelected) Color.White.copy(alpha = 0.20f) else backgroundColor

  val performClick: () -> Unit = {
    val centerInRoot = layoutCoords?.takeIf { it.isAttached }?.let { coords ->
      val s = coords.size
      coords.localToRoot(Offset(s.width / 2f, s.height / 2f))
    }
    if (onClickWithPosition != null) {
      onClickWithPosition(centerInRoot)
    } else {
      onClick()
    }
  }

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
  ) {
    Box(
      modifier = Modifier
        .size(if (isSelected) size * 1.12f else size)
        .testTag("ring_app_icon_${app.packageName}")
        .onGloballyPositioned { layoutCoords = it }
        .semantics { contentDescription = app.displayName }
        .then(
          if (isGlowOn) {
            if (isSelected) {
              Modifier.pulsingCyberGlow(
                color = Color.White,
                isCircular = true,
                spread = 6.dp,
                minAlpha = 0.35f,
                maxAlpha = 0.75f
              )
            } else {
              Modifier.drawBehind {
                val r = (size.toPx() / 2f) + 2.5.dp.toPx()
                drawCircle(
                  color = glowColor.copy(alpha = 0.20f),
                  radius = r,
                  center = center
                )
              }
            }
          } else Modifier
        )
        .clip(CircleShape)
        .background(effectiveBg)
        .then(
          if (innerHaloColor != Color.Transparent) {
            Modifier.background(
              Brush.radialGradient(
                colors = listOf(
                  innerHaloColor.copy(alpha = if (isGlowOn) 0.32f else 0.12f),
                  Color.Transparent
                )
              )
            )
          } else Modifier
        )
        .border(
          if (isSelected) 1.8.dp else 1.2.dp,
          effectiveBorder,
          CircleShape
        )
        .pointerInput(app.packageName, onLongPressDragStart != null) {
          if (onLongPressDragStart != null) {
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false)
              down.consume()
              var isLongPress = false

              val longPressJob = coroutineScope.launch {
                delay(viewConfiguration.longPressTimeoutMillis)
                isLongPress = true
                val startInRoot = layoutCoords?.takeIf { it.isAttached }?.localToRoot(down.position) ?: down.position
                onLongPressDragStart(startInRoot)
              }

              try {
                while (true) {
                  val event = awaitPointerEvent()
                  val change = event.changes.firstOrNull { it.id == down.id }
                  if (change == null || !change.pressed) {
                    longPressJob.cancel()
                    if (!isLongPress) {
                      performClick()
                    } else {
                      onDragEnd?.invoke()
                    }
                    break
                  }

                  val distance = (change.position - down.position).getDistance()
                  if (!isLongPress) {
                    if (distance > viewConfiguration.touchSlop) {
                      longPressJob.cancel()
                    }
                  } else {
                    change.consume()
                    val moveInRoot = layoutCoords?.takeIf { it.isAttached }?.localToRoot(change.position) ?: change.position
                    onDragMove?.invoke(moveInRoot)
                  }
                }
              } finally {
                longPressJob.cancel()
              }
            }
          } else {
            detectTapGestures(onTap = { performClick() })
          }
        },
      contentAlignment = Alignment.Center
    ) {
      val fallbackBitmap = if (app.bitmapIcon == null) rememberAppIcon(app.packageName) else null
      val bitmap = app.bitmapIcon ?: fallbackBitmap
      if (bitmap != null) {
        // Natural original icon shape, flat and clean without circular cropping
        Image(
          bitmap = bitmap,
          contentDescription = resolvedDisplayName,
          modifier = Modifier
            .size(size * 0.70f)
            .testTag("ring_app_bitmap_image_${app.packageName}")
        )
      } else {
        Icon(
          imageVector = Icons.Default.Apps,
          contentDescription = resolvedDisplayName,
          tint = if (isClean) Color.White.copy(alpha = 0.9f) else borderColor,
          modifier = Modifier.size(size * 0.52f)
        )
      }
    }

    if (showLabel) {
      val labelFontSize = ((size.value * 0.20f).coerceIn(9f, 12.5f)).sp
      Text(
        text = resolvedDisplayName,
        color = com.cyberos.nexuslauncher.ui.theme.LauncherTheme.colors.textColor,
        fontSize = labelFontSize,
        fontWeight = FontWeight.Medium,
        lineHeight = (labelFontSize.value + 2f).sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .offset(y = 17.dp)
          .widthIn(max = (size + 26.dp).coerceAtLeast(68.dp))
          .clip(RoundedCornerShape(6.dp))
          .background(Color.Black.copy(alpha = 0.62f))
          .padding(horizontal = 5.dp, vertical = 1.dp)
          .testTag("ring_app_label_${app.packageName}")
      )
    }
  }
}
