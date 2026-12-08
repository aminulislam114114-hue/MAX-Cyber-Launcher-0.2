package com.cyberos.nexuslauncher.hud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary

val DangerCrimson = Color(0xFFFF1744)
val InfoElectricCyan = Color(0xFF00E5FF)

enum class OrbitHoverTarget {
  NONE,
  INFO,
  DELETE
}

/**
 * High-tech Sci-Fi Action HUD Core displayed inside the Orbit Ring
 * when an app is long-pressed in Apps Orbit mode.
 * Features:
 *  - "i" Icon (App Info): Opens system application settings
 *  - "Delete" Icon (Remove): Removes the app from the Orbit Ring
 *  - Dynamic Drag-and-Drop hover targeting with high-energy focus locks
 *  - Cyberpunk rotating reticles, hazard warning sweeps, neon pulsing auras, and telemetry
 */
@Composable
fun OrbitAppActionsCore(
  app: AppItem,
  accentColor: Color = NeonCyan,
  hoveredTarget: OrbitHoverTarget = OrbitHoverTarget.NONE,
  onInfoBoundsChanged: ((Rect) -> Unit)? = null,
  onDeleteBoundsChanged: ((Rect) -> Unit)? = null,
  onOpenInfo: () -> Unit,
  onRemoveApp: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  val infiniteTransition = rememberInfiniteTransition(label = "orbit_action_fx")

  // Rotating holographic target reticle
  val reticleRotation by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(12000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "reticle_rot"
  )

  // Fast pulse for interactive focus
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.04f,
    animationSpec = infiniteRepeatable(
      animation = tween(1400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulse_scale"
  )

  // Hazard scanline rotation for Delete icon
  val hazardAngle by infiniteTransition.animateFloat(
    initialValue = 360f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(6000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "hazard_rot"
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .padding(4.dp),
    contentAlignment = Alignment.Center
  ) {
    // 1. Futuristic Holographic Background Reticle
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = size.width / 2f

      // Outer targeting brackets
      rotate(degrees = reticleRotation, pivot = center) {
        drawCircle(
          color = when (hoveredTarget) {
            OrbitHoverTarget.INFO -> InfoElectricCyan.copy(alpha = 0.35f)
            OrbitHoverTarget.DELETE -> DangerCrimson.copy(alpha = 0.35f)
            OrbitHoverTarget.NONE -> accentColor.copy(alpha = 0.15f)
          },
          radius = radius * 0.96f,
          center = center,
          style = Stroke(
            width = if (hoveredTarget != OrbitHoverTarget.NONE) 2.dp.toPx() else 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 14f), 0f)
          )
        )

        // Accent targeting notches
        drawArc(
          color = InfoElectricCyan.copy(alpha = if (hoveredTarget == OrbitHoverTarget.INFO) 1f else 0.8f),
          startAngle = -25f,
          sweepAngle = 50f,
          useCenter = false,
          topLeft = Offset(radius * 0.05f, radius * 0.05f),
          size = Size(radius * 1.9f, radius * 1.9f),
          style = Stroke(width = if (hoveredTarget == OrbitHoverTarget.INFO) 3.5.dp.toPx() else 2.dp.toPx(), cap = StrokeCap.Round)
        )

        drawArc(
          color = DangerCrimson.copy(alpha = if (hoveredTarget == OrbitHoverTarget.DELETE) 1f else 0.8f),
          startAngle = 155f,
          sweepAngle = 50f,
          useCenter = false,
          topLeft = Offset(radius * 0.05f, radius * 0.05f),
          size = Size(radius * 1.9f, radius * 1.9f),
          style = Stroke(width = if (hoveredTarget == OrbitHoverTarget.DELETE) 3.5.dp.toPx() else 2.dp.toPx(), cap = StrokeCap.Round)
        )
      }

      // Inner subtle dark shield
      drawCircle(
        color = CyberBlack.copy(alpha = 0.86f),
        radius = radius * 0.90f,
        center = center
      )
    }

    // 2. Action UI Card Content
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // Header: App context & Dismiss close button
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        // App icon badge & label
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          if (app.bitmapIcon != null) {
            Image(
              bitmap = app.bitmapIcon,
              contentDescription = app.displayName,
              modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(1.dp, accentColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
          }

          Text(
            text = app.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
          )
        }

        // Close / Dismiss X button
        Box(
          modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(CyberCardSurface.copy(alpha = 0.7f))
            .border(1.dp, CyberCardBorder, CircleShape)
            .clickable { onDismiss() },
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close Action",
            tint = TextSecondary,
            modifier = Modifier.size(13.dp)
          )
        }
      }

      // Middle: Dual Glowing Sci-Fi Action Buttons (INFO & DELETE)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Button 1: "i" (App Information)
        CyberAppActionButton(
          icon = Icons.Outlined.Info,
          label = "INFO",
          primaryColor = InfoElectricCyan,
          glowColor = InfoElectricCyan,
          rotationAngle = reticleRotation,
          pulseScale = pulseScale,
          isHovered = hoveredTarget == OrbitHoverTarget.INFO,
          description = "App Details",
          onPositioned = onInfoBoundsChanged,
          onClick = onOpenInfo
        )

        // Button 2: "ডিলিট" (Delete / Remove from Orbit Ring)
        CyberAppActionButton(
          icon = Icons.Outlined.Delete,
          label = "REMOVE",
          primaryColor = DangerCrimson,
          glowColor = DangerCrimson,
          rotationAngle = hazardAngle,
          pulseScale = pulseScale,
          isHovered = hoveredTarget == OrbitHoverTarget.DELETE,
          description = "Remove from Orbit",
          onPositioned = onDeleteBoundsChanged,
          onClick = onRemoveApp
        )
      }

      // Footer: Telemetry Tag with Dynamic Release Guidance
      val telemetryText = when (hoveredTarget) {
        OrbitHoverTarget.INFO -> ">> RELEASE: OPEN APP INFO <<"
        OrbitHoverTarget.DELETE -> ">> RELEASE: REMOVE APP <<"
        OrbitHoverTarget.NONE -> "// DRAG TO TARGET / RELEASE TO CANCEL //"
      }
      val telemetryColor = when (hoveredTarget) {
        OrbitHoverTarget.INFO -> InfoElectricCyan
        OrbitHoverTarget.DELETE -> DangerCrimson
        OrbitHoverTarget.NONE -> accentColor.copy(alpha = 0.7f)
      }

      Text(
        text = telemetryText,
        style = MaterialTheme.typography.labelSmall,
        color = telemetryColor,
        fontFamily = FontFamily.Monospace,
        fontWeight = if (hoveredTarget != OrbitHoverTarget.NONE) FontWeight.Bold else FontWeight.Normal,
        fontSize = 8.sp,
        letterSpacing = 0.5.sp,
        maxLines = 1,
        textAlign = TextAlign.Center
      )
    }
  }
}

/**
 * Individual Cybernetic Action Button with Neon Edge Glow & Rotating Tech Rings
 */
@Composable
private fun CyberAppActionButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  primaryColor: Color,
  glowColor: Color,
  rotationAngle: Float,
  pulseScale: Float,
  isHovered: Boolean = false,
  description: String,
  onPositioned: ((Rect) -> Unit)? = null,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  buttonSize: Dp = 54.dp
) {
  val interactionSource = remember { MutableInteractionSource() }

  val targetScale = if (isHovered) 1.32f else pulseScale
  val animatedScale by animateFloatAsState(
    targetValue = targetScale,
    animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
    label = "button_hover_scale"
  )

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier.onGloballyPositioned { coords ->
      onPositioned?.invoke(coords.boundsInRoot())
    }
  ) {
    Box(
      modifier = Modifier
        .size(buttonSize)
        .scale(animatedScale)
        .pulsingCyberGlow(
          color = if (isHovered) Color.White else glowColor,
          isCircular = true,
          spread = if (isHovered) 16.dp else 6.dp,
          minAlpha = if (isHovered) 0.65f else 0.30f,
          maxAlpha = if (isHovered) 1.0f else 0.85f
        )
        .clip(CircleShape)
        .background(
          if (isHovered) primaryColor.copy(alpha = 0.42f) else CyberBlack.copy(alpha = 0.88f)
        )
        .border(
          width = if (isHovered) 2.8.dp else 1.6.dp,
          color = if (isHovered) Color.White else primaryColor,
          shape = CircleShape
        )
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(bounded = true, color = primaryColor)
        ) {
          onClick()
        },
      contentAlignment = Alignment.Center
    ) {
      // Rotating Sci-Fi Accent Arc & Corner Targeting Reticles
      Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.width / 2f

        // When hovered, draw holographic targeting crosshair notches
        if (isHovered) {
          val notchLen = 6.dp.toPx()
          drawLine(color = Color.White, start = Offset(center.x, 2.dp.toPx()), end = Offset(center.x, 2.dp.toPx() + notchLen), strokeWidth = 2.dp.toPx())
          drawLine(color = Color.White, start = Offset(center.x, size.height - 2.dp.toPx() - notchLen), end = Offset(center.x, size.height - 2.dp.toPx()), strokeWidth = 2.dp.toPx())
          drawLine(color = Color.White, start = Offset(2.dp.toPx(), center.y), end = Offset(2.dp.toPx() + notchLen, center.y), strokeWidth = 2.dp.toPx())
          drawLine(color = Color.White, start = Offset(size.width - 2.dp.toPx() - notchLen, center.y), end = Offset(size.width - 2.dp.toPx(), center.y), strokeWidth = 2.dp.toPx())
        }

        rotate(degrees = rotationAngle, pivot = center) {
          drawArc(
            color = if (isHovered) Color.White else primaryColor,
            startAngle = 0f,
            sweepAngle = if (isHovered) 140f else 75f,
            useCenter = false,
            topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
            size = Size((r - 2.dp.toPx()) * 2f, (r - 2.dp.toPx()) * 2f),
            style = Stroke(width = if (isHovered) 3.2.dp.toPx() else 2.dp.toPx(), cap = StrokeCap.Round)
          )

          drawArc(
            color = if (isHovered) primaryColor else Color.White.copy(alpha = 0.8f),
            startAngle = 180f,
            sweepAngle = if (isHovered) 60f else 40f,
            useCenter = false,
            topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
            size = Size((r - 2.dp.toPx()) * 2f, (r - 2.dp.toPx()) * 2f),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
          )
        }
      }

      // Center Icon
      Icon(
        imageVector = icon,
        contentDescription = description,
        tint = if (isHovered) Color.White else primaryColor,
        modifier = Modifier.size(buttonSize * 0.54f)
      )
    }

    Spacer(modifier = Modifier.height(4.dp))

    // Label with cyber styling
    Text(
      text = if (isHovered) ">> $label <<" else label,
      style = MaterialTheme.typography.labelSmall,
      color = if (isHovered) Color.White else primaryColor,
      fontWeight = FontWeight.Bold,
      fontFamily = FontFamily.Monospace,
      fontSize = 9.sp,
      letterSpacing = 0.5.sp
    )
  }
}
