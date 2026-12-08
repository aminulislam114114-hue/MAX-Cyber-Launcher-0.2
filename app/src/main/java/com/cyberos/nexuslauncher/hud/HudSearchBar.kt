package com.cyberos.nexuslauncher.hud

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cyberos.nexuslauncher.ui.pulsingCyberGlow
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.NeonCyan

@Composable
fun HudSearchBar(
  onSearchClick: () -> Unit,
  modifier: Modifier = Modifier,
  onVoiceClick: () -> Unit = {},
  onDialerClick: () -> Unit = {},
  onNewsClick: () -> Unit = {}
) {
  val theme = LauncherTheme.colors
  val isGlowOn = LauncherTheme.isGlowActive
  val isClean = !isGlowOn || LauncherTheme.colorIntensity == com.cyberos.nexuslauncher.settings.ColorIntensity.LOW
  val borderColor = if (!isGlowOn) Color.White.copy(alpha = 0.25f) else (if (isClean) theme.primary.copy(alpha = 0.5f) else theme.primary)

  Box(
    modifier = modifier
      .size(46.dp)
      .semantics { contentDescription = "Search Apps" }
      .then(
        if (isGlowOn) {
          Modifier.pulsingCyberGlow(
            color = theme.primary,
            isCircular = true,
            minAlpha = if (isClean) 0.10f else 0.16f,
            maxAlpha = if (isClean) 0.35f else 0.55f,
            spread = if (isClean) 3.dp else 4.5.dp,
            durationMillis = 2200
          )
        } else Modifier
      )
      .clip(CircleShape)
      .background(theme.card.copy(alpha = 0.85f))
      .border(1.dp, borderColor, CircleShape)
      .clickable { onSearchClick() },
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = Icons.Default.Search,
      contentDescription = "Search Apps",
      tint = theme.iconColor,
      modifier = Modifier.size(22.dp)
    )
  }
}

