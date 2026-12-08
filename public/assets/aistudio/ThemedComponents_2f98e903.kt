package com.cyberos.nexuslauncher.theme

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val NeonCyan = Color(0xFF00E5FF)
private val NeonViolet = Color(0xFF7C4DFF)

/**
 * Card / widget / bar with a themed image background.
 * If [bg] is null (default theme) it just shows [content] untouched,
 * so your original look stays exactly the same.
 */
@Composable
fun ThemedSurface(
    @DrawableRes bg: Int?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    borderColor: Color = NeonCyan,
    scrimAlpha: Float = 0.45f,
    imageAlpha: Float = 1f,
    contentScale: ContentScale = ContentScale.Crop,
    imageAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val animatedImageAlpha by animateFloatAsState(imageAlpha, label = "themedImageAlpha")

    if (bg == null) {
        Box(modifier = modifier, content = content)
        return
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.Black)
            .border(1.dp, borderColor.copy(alpha = 0.7f), shape)
    ) {
        Image(
            painter = painterResource(bg),
            contentDescription = null,
            modifier = Modifier
                .matchParentSize()
                .alpha(animatedImageAlpha),
            contentScale = contentScale,
            alignment = imageAlignment,
        )
        // dark overlay so text and icons on top stay readable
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
 * Round icon with a pulsing neon ring (assistive touch / AI flow).
 * If [icon] is null (default theme) it shows [fallback], your original icon.
 */
@Composable
fun ThemedCircleIcon(
    @DrawableRes icon: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    ringColor: Color = NeonViolet,
    fallback: @Composable () -> Unit,
) {
    if (icon == null) {
        fallback()
        return
    }

    val transition = rememberInfiniteTransition(label = "iconGlow")
    val glow by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "iconGlowAlpha",
    )

    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                drawCircle(
                    color = ringColor.copy(alpha = glow * 0.5f),
                    radius = this.size.minDimension / 2f + 6.dp.toPx(),
                    center = Offset(this.size.width / 2f, this.size.height / 2f),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
            .clip(CircleShape)
            .border(2.dp, ringColor.copy(alpha = glow), CircleShape)
            .clickable(onClick = onClick)
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

/**
 * Full screen wallpaper (app drawer). Null [bg] shows [content] untouched.
 */
@Composable
fun ThemedScreenBackground(
    @DrawableRes bg: Int?,
    modifier: Modifier = Modifier,
    scrimAlpha: Float = 0.35f,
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
            modifier = Modifier.matchParentSize(),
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
