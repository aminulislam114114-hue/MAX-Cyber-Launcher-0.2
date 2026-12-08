package com.cyberos.nexuslauncher.drawer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArcWheelDrawer(
  apps: List<AppItem>,
  onLaunchApp: (AppItem) -> Unit,
  onLongClickApp: (AppItem) -> Unit,
  modifier: Modifier = Modifier
) {
  if (apps.isEmpty()) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Text(
        text = "NO APPS IN CATEGORY",
        style = MaterialTheme.typography.bodyMedium,
        color = NeonCyan
      )
    }
    return
  }

  var scrollOffset by remember { mutableFloatStateOf(0f) }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .pointerInput(Unit) {
        detectDragGestures { change, dragAmount ->
          change.consume()
          scrollOffset += dragAmount.y * 0.4f
        }
      }
  ) {
    val screenWidth = maxWidth
    val screenHeight = maxHeight
    val arcRadius = screenWidth * 0.72f
    val centerX = screenWidth * 0.15f
    val centerY = screenHeight * 0.5f

    val itemAngleSpan = 24f // degrees between items

    if (apps.isNotEmpty()) {
      val minIdx = ((-85f - scrollOffset) / itemAngleSpan).toInt().coerceIn(0, apps.size - 1)
      val maxIdx = ((85f - scrollOffset) / itemAngleSpan).toInt().coerceIn(0, apps.size - 1)

      for (index in minIdx..maxIdx) {
        val app = apps[index]
        val baseAngle = index * itemAngleSpan + scrollOffset
        val rad = (baseAngle * PI / 180.0)
        val xPos = centerX + (arcRadius.value * cos(rad)).dp
        val yPos = centerY + (arcRadius.value * sin(rad)).dp - 40.dp

        val distFromCenter = abs(baseAngle)
        val scale = (1f - (distFromCenter / 120f)).coerceIn(0.6f, 1.2f)
        val alpha = (1f - (distFromCenter / 90f)).coerceIn(0.2f, 1f)

        Box(
          modifier = Modifier
            .offset(x = xPos - 36.dp, y = yPos)
            .scale(scale)
            .size(76.dp)
            .clickable { onLaunchApp(app) },
          contentAlignment = Alignment.Center
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            val bitmap = app.bitmapIcon

            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(CyberCardSurface.copy(alpha = alpha))
                .border(1.2.dp, if (app.isFavorite) NeonCyan else CyberCardBorder, CircleShape),
              contentAlignment = Alignment.Center
            ) {
              if (bitmap != null) {
                Image(
                  bitmap = bitmap,
                  contentDescription = app.displayName,
                  modifier = Modifier.size(36.dp).clip(CircleShape)
                )
              } else {
                Text(
                  text = app.displayName.take(1).uppercase(),
                  style = MaterialTheme.typography.titleMedium,
                  color = NeonCyan
                )
              }
            }

            Spacer(modifier = Modifier.height(2.dp))

            val theme = com.cyberos.nexuslauncher.ui.theme.LauncherTheme.colors
            val textGlow = com.cyberos.nexuslauncher.ui.theme.LauncherTheme.textGlowEnabled

            Text(
              text = app.displayName,
              style = MaterialTheme.typography.labelSmall.copy(
                shadow = if (textGlow) androidx.compose.ui.graphics.Shadow(
                  color = theme.primary.copy(alpha = 0.85f),
                  blurRadius = 6f
                ) else null
              ),
              fontSize = 9.sp,
              color = theme.textColor.copy(alpha = alpha),
              maxLines = 1,
              textAlign = TextAlign.Center
            )
          }
        }
      }
    }
  }
}
