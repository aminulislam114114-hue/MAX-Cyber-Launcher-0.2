package com.cyberos.nexuslauncher.hud

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.data.rememberAppIcon
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.example.R

private val DockDisplayFont = FontFamily(Font(R.font.audiowide))
private val TeardropBadgeShape = RoundedCornerShape(
  topStartPercent = 50,
  topEndPercent = 50,
  bottomStartPercent = 50,
  bottomEndPercent = 14
)

/**
 * Transparent Bottom Favorites Dock matching Pic 3:
 * - No card/pill background behind the dock
 * - Top-center crisp white upward triangle ▲ (tap or swipe up for App Drawer)
 * - White teardrop-cornered app logo badges with bold uppercase app labels underneath
 * - Supports drag-and-drop highlighting when dragging an app from the Orbit Ring into the dock
 */
@Composable
fun FavoritesDock(
  favoriteApps: List<AppItem>,
  onAppClick: (AppItem) -> Unit,
  onOpenDrawer: () -> Unit,
  onOpenDialer: () -> Unit,
  onOpenMessages: () -> Unit,
  onOpenBrowser: () -> Unit,
  dockApps: List<AppItem>? = null,
  onAppLongPress: ((AppItem) -> Unit)? = null,
  isDraggingFromRing: Boolean = false,
  isDropHighlighted: Boolean = false,
  modifier: Modifier = Modifier
) {
  val haptic = LocalHapticFeedback.current
  val displayApps = dockApps ?: favoriteApps

  val dropContainerShape = RoundedCornerShape(20.dp)

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(dropContainerShape)
      .then(
        if (isDraggingFromRing) {
          Modifier
            .background(
              if (isDropHighlighted) NeonCyan.copy(alpha = 0.16f)
              else Color.Black.copy(alpha = 0.30f)
            )
            .border(
              width = if (isDropHighlighted) 1.8.dp else 1.dp,
              color = if (isDropHighlighted) NeonCyan else NeonCyan.copy(alpha = 0.45f),
              shape = dropContainerShape
            )
        } else {
          Modifier.background(Color.Transparent)
        }
      )
      .padding(horizontal = 6.dp, vertical = 4.dp)
      .testTag("favorites_dock_container"),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    if (isDraggingFromRing) {
      Text(
        text = if (isDropHighlighted) "RELEASE TO ADD TO DOCK" else "DROP HERE TO ADD TO DOCK",
        style = TextStyle(
          fontFamily = DockDisplayFont,
          fontWeight = FontWeight.Bold,
          fontSize = 9.sp,
          letterSpacing = 0.8.sp,
          color = if (isDropHighlighted) NeonCyan else Color.White.copy(alpha = 0.85f)
        ),
        maxLines = 1,
        modifier = Modifier
          .padding(bottom = 2.dp)
          .testTag("dock_drop_hint")
      )
    }

    // Top Row: Centered white upward triangle ▲ (clean Pic 3 look, no '+' icon)
    Box(
      modifier = Modifier
        .size(width = 56.dp, height = 24.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable { onOpenDrawer() }
        .semantics { contentDescription = "Open App Drawer" }
        .testTag("dock_drawer_handle"),
      contentAlignment = Alignment.Center
    ) {
      Canvas(modifier = Modifier.size(width = 16.dp, height = 9.dp)) {
        val path = Path().apply {
          moveTo(size.width / 2f, 0f)
          lineTo(size.width, size.height)
          lineTo(0f, size.height)
          close()
        }
        drawPath(path = path, color = Color.White)
      }
    }

    Spacer(modifier = Modifier.height(4.dp))

    // App Logo Row (Zero background behind icons)
    if (displayApps.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(66.dp)
          .testTag("dock_empty_hint"),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "HOLD & DRAG ORBIT APPS HERE",
          style = TextStyle(
            fontFamily = DockDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.8.sp,
            color = Color.White.copy(alpha = 0.65f),
            shadow = Shadow(
              color = Color.Black.copy(alpha = 0.85f),
              offset = Offset(0f, 1.5f),
              blurRadius = 6f
            )
          ),
          maxLines = 1,
          textAlign = TextAlign.Center
        )
      }
    } else if (displayApps.size <= 5) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Top
      ) {
        displayApps.forEach { app ->
          DockTeardropAppSlot(
            app = app,
            modifier = Modifier.weight(1f),
            onClick = { onAppClick(app) },
            onLongPress = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onAppLongPress?.invoke(app)
            }
          )
        }
      }
    } else {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
      ) {
        displayApps.forEach { app ->
          DockTeardropAppSlot(
            app = app,
            modifier = Modifier.width(68.dp),
            onClick = { onAppClick(app) },
            onLongPress = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onAppLongPress?.invoke(app)
            }
          )
        }
      }
    }
  }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DockTeardropAppSlot(
  app: AppItem,
  onClick: () -> Unit,
  onLongPress: () -> Unit,
  modifier: Modifier = Modifier
) {
  val labelText = app.displayName.uppercase()
  val fallbackIcon = if (app.bitmapIcon == null) rememberAppIcon(app.packageName) else null
  val resolvedBitmap = app.bitmapIcon ?: fallbackIcon

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongPress
      )
      .padding(horizontal = 2.dp, vertical = 2.dp)
      .testTag("dock_app_item_${app.packageName}"),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(TeardropBadgeShape)
        .background(Color.White)
        .testTag("dock_app_badge_${app.packageName}"),
      contentAlignment = Alignment.Center
    ) {
      if (resolvedBitmap != null) {
        Image(
          bitmap = resolvedBitmap,
          contentDescription = app.displayName,
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .testTag("dock_app_bitmap_${app.packageName}")
        )
      } else {
        Text(
          text = labelText.take(1).ifEmpty { "A" },
          style = TextStyle(
            fontFamily = DockDisplayFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            color = Color(0xFF10141A)
          )
        )
      }
    }

    Spacer(modifier = Modifier.height(5.dp))

    Text(
      text = labelText,
      style = TextStyle(
        fontFamily = DockDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 8.5.sp,
        letterSpacing = 0.2.sp,
        color = Color.White,
        shadow = Shadow(
          color = Color.Black.copy(alpha = 0.90f),
          offset = Offset(0f, 1.5f),
          blurRadius = 6f
        )
      ),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 2.dp)
        .testTag("dock_app_label_${app.packageName}")
    )
  }
}
