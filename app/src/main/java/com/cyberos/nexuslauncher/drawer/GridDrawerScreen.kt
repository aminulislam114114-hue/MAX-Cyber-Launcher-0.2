package com.cyberos.nexuslauncher.drawer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GridDrawerScreen(
  apps: List<AppItem>,
  gridState: LazyGridState,
  onLaunchApp: (AppItem) -> Unit,
  onLongClickApp: (AppItem) -> Unit,
  modifier: Modifier = Modifier,
  onLaunchAppWithPosition: ((AppItem, Offset?) -> Unit)? = null
) {
  val grouped = remember(apps) {
    apps.groupBy { it.displayName.firstOrNull()?.uppercaseChar() ?: '#' }
      .toSortedMap()
  }

  LazyVerticalGrid(
    columns = GridCells.Fixed(4),
    state = gridState,
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    grouped.forEach { (char, appList) ->
      item(span = { GridItemSpan(4) }, key = "header_$char") {
        Box(
          modifier = Modifier
            .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
          Text(
            text = "[$char] // SYSTEM SECTION",
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
          )
        }
      }

      items(appList, key = { it.packageName }) { app ->
        var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        Column(
          modifier = Modifier
            .onGloballyPositioned { itemCoords = it }
            .clip(RoundedCornerShape(10.dp))
            .background(CyberCardSurface.copy(alpha = 0.6f))
            .border(1.dp, if (app.isFavorite) NeonCyan.copy(alpha = 0.7f) else CyberCardBorder, RoundedCornerShape(10.dp))
            .combinedClickable(
              onClick = {
                val center = itemCoords?.takeIf { it.isAttached }?.let { coords ->
                  coords.localToRoot(Offset(coords.size.width / 2f, coords.size.height / 2f))
                }
                if (onLaunchAppWithPosition != null) {
                  onLaunchAppWithPosition(app, center)
                } else {
                  onLaunchApp(app)
                }
              },
              onLongClick = { onLongClickApp(app) }
            )
            .padding(vertical = 10.dp, horizontal = 4.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          val bitmap = app.bitmapIcon

          if (bitmap != null) {
            Image(
              bitmap = bitmap,
              contentDescription = app.displayName,
              modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(8.dp))
            )
          } else {
            Box(
              modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(CyberBlack)
                .border(1.dp, NeonCyan, RoundedCornerShape(8.dp)),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = app.displayName.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = NeonCyan
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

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
            fontSize = 11.sp,
            color = theme.textColor,
            maxLines = 1,
            textAlign = TextAlign.Center
          )
        }
      }
    }
  }
}
