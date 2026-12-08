package com.cyberos.nexuslauncher.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

private val ThemedCyan = Color(0xFF00E5FF)
private val ThemedViolet = Color(0xFF7C4DFF)

/**
 * Card / widget / bar with a themed image background.
 * If [bg] is null (default theme) it renders [content] untouched inside a plain Box,
 * preserving the original launcher appearance.
 */
@Composable
fun ThemedSurface(
  @DrawableRes bg: Int?,
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(16.dp),
  borderColor: Color = ThemedCyan,
  scrimAlpha: Float = 0.45f,
  imageAlpha: Float = 1f,
  contentScale: ContentScale = ContentScale.Crop,
  imageAlignment: Alignment = Alignment.Center,
  imageTestTag: String? = null,
  contentAlignment: Alignment = Alignment.TopStart,
  content: @Composable BoxScope.() -> Unit,
) {
  val animatedImageAlpha by animateFloatAsState(imageAlpha, label = "themedImageAlpha")

  if (bg == null) {
    Box(
      modifier = modifier,
      contentAlignment = contentAlignment,
      content = content
    )
    return
  }

  Box(
    modifier = modifier
      .clip(shape)
      .background(Color.Black)
      .border(1.dp, borderColor.copy(alpha = 0.72f), shape),
    contentAlignment = contentAlignment
  ) {
    Image(
      painter = painterResource(bg),
      contentDescription = null,
      modifier = Modifier
        .matchParentSize()
        .alpha(animatedImageAlpha)
        .then(if (imageTestTag != null) Modifier.testTag(imageTestTag) else Modifier),
      contentScale = contentScale,
      alignment = imageAlignment,
    )
    Box(
      modifier = Modifier
        .matchParentSize()
        .background(
          Brush.verticalGradient(
            listOf(
              Color.Black.copy(alpha = scrimAlpha * 0.6f),
              Color.Black.copy(alpha = scrimAlpha),
            )
          )
        )
    )
    content()
  }
}

/**
 * Round image content with a pulsing neon ring for circular themed buttons
 * (Assistive Touch / Floating AI Flow).
 */
@Composable
fun ThemedCircleImageContent(
  @DrawableRes icon: Int,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  ringColor: Color = ThemedViolet,
  imageAlpha: Float = 1f,
  imageTestTag: String? = null,
) {
  val transition = rememberInfiniteTransition(label = "iconGlow")
  val glow by transition.animateFloat(
    initialValue = 0.45f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(
      animation = tween(1600, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "iconGlowAlpha",
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .drawBehind {
        drawCircle(
          color = ringColor.copy(alpha = glow * 0.38f),
          radius = this.size.minDimension / 2f + 2.dp.toPx(),
          center = Offset(this.size.width / 2f, this.size.height / 2f),
          style = Stroke(width = 2.5.dp.toPx()),
        )
      }
      .clip(CircleShape)
      .border(1.8.dp, ringColor.copy(alpha = glow), CircleShape)
  ) {
    Image(
      painter = painterResource(icon),
      contentDescription = contentDescription,
      modifier = Modifier
        .fillMaxSize()
        .alpha(imageAlpha)
        .then(if (imageTestTag != null) Modifier.testTag(imageTestTag) else Modifier),
      contentScale = ContentScale.Crop,
    )
  }
}

/**
 * Full screen wallpaper backdrop (app drawer). Null [bg] renders [content] untouched.
 */
@Composable
fun ThemedScreenBackground(
  @DrawableRes bg: Int?,
  modifier: Modifier = Modifier,
  scrimAlpha: Float = 0.42f,
  imageTestTag: String? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  if (bg == null) {
    Box(modifier = modifier, content = content)
    return
  }
  Box(modifier = modifier.background(Color.Black)) {
    Image(
      painter = painterResource(bg),
      contentDescription = null,
      modifier = Modifier
        .matchParentSize()
        .then(if (imageTestTag != null) Modifier.testTag(imageTestTag) else Modifier),
      contentScale = ContentScale.Crop,
    )
    Box(
      modifier = Modifier
        .matchParentSize()
        .background(Color.Black.copy(alpha = scrimAlpha))
    )
    content()
  }
}
