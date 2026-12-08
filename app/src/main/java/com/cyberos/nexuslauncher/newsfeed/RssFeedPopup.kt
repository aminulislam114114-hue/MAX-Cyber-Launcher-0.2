package com.cyberos.nexuslauncher.newsfeed

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.hud.HudIntents
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun RssFeedPopup(
  rssRepo: RssRepository,
  onClose: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val news by rssRepo.news.collectAsState()
  val isLoading by rssRepo.isLoading.collectAsState()

  LaunchedEffect(Unit) {
    if (news.isEmpty()) {
      rssRepo.fetchFeed()
    }
  }

  val theme = LauncherTheme.colors

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(theme.background)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(16.dp)
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onClose,
          modifier = Modifier.size(40.dp).semantics { contentDescription = "Close news feed" }
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = theme.primary,
            modifier = Modifier.size(24.dp)
          )
        }

        Text(
          text = "GLOBAL ORBITAL FEED",
          style = MaterialTheme.typography.titleMedium,
          color = theme.primary,
          letterSpacing = 1.sp
        )

        IconButton(
          onClick = { scope.launch { rssRepo.fetchFeed() } },
          modifier = Modifier.size(40.dp).semantics { contentDescription = "Refresh news" }
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Refresh",
            tint = theme.primary,
            modifier = Modifier.size(22.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      if (isLoading && news.isEmpty()) {
        Box(
          modifier = Modifier.weight(1f).fillMaxWidth(),
          contentAlignment = Alignment.Center
        ) {
          CircularProgressIndicator(color = theme.primary)
        }
      } else {
        LazyColumn(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          items(news, key = { it.id }) { item ->
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(theme.card)
                .border(1.dp, theme.cardBorder, RoundedCornerShape(12.dp))
                .clickable {
                  HudIntents.launchBrowser(context, item.url)
                }
                .padding(14.dp)
            ) {
              Column {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Text(
                    text = item.source,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.accent,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = item.timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textSecondary,
                    fontSize = 9.sp
                  )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                  text = item.title,
                  style = MaterialTheme.typography.titleMedium,
                  color = theme.textColor,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                  text = item.summary,
                  style = MaterialTheme.typography.bodySmall,
                  color = theme.textSecondary,
                  fontSize = 12.sp,
                  maxLines = 3
                )
              }
            }
          }
        }
      }
    }
  }
}
