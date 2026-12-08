package com.cyberos.nexuslauncher.drawer

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary

@Composable
fun StaticCircularGridDrawer(
  apps: List<AppItem>,
  onLaunchApp: (AppItem) -> Unit,
  onLongClickApp: (AppItem) -> Unit,
  modifier: Modifier = Modifier
) {
  LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 74.dp),
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    items(apps, key = { it.packageName }) { app ->
      Column(
        modifier = Modifier
          .clickable { onLaunchApp(app) },
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        val bitmap = app.bitmapIcon

        Box(
          modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(CyberCardSurface)
            .border(1.2.dp, if (app.isFavorite) NeonCyan else CyberCardBorder, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          if (bitmap != null) {
            Image(
              bitmap = bitmap,
              contentDescription = app.displayName,
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
            )
          } else {
            Text(
              text = app.displayName.take(1).uppercase(),
              style = MaterialTheme.typography.titleMedium,
              color = NeonCyan
            )
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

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
          fontSize = 10.sp,
          color = theme.textColor,
          maxLines = 1,
          textAlign = TextAlign.Center
        )
      }
    }
  }
}
