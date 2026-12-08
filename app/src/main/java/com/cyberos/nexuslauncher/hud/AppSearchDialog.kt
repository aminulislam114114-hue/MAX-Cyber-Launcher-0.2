package com.cyberos.nexuslauncher.hud

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary

@Composable
fun AppSearchDialog(
  apps: List<AppItem>,
  onDismiss: () -> Unit,
  onLaunchApp: (AppItem) -> Unit,
  onWebSearch: (String) -> Unit
) {
  var searchQuery by remember { mutableStateOf("") }
  val focusRequester = remember { FocusRequester() }
  val context = LocalContext.current
  val keyboardController = LocalSoftwareKeyboardController.current

  val filteredApps = remember(searchQuery, apps) {
    if (searchQuery.isBlank()) {
      apps.take(8)
    } else {
      apps.filter {
        it.displayName.contains(searchQuery, ignoreCase = true) ||
          it.packageName.contains(searchQuery, ignoreCase = true)
      }
    }
  }

  LaunchedEffect(Unit) {
    focusRequester.requestFocus()
    keyboardController?.show()
  }

  val theme = LauncherTheme.colors

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(theme.background.copy(alpha = 0.90f))
        .padding(horizontal = 16.dp, vertical = 24.dp),
      contentAlignment = Alignment.TopCenter
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .fillMaxHeight(0.9f)
          .clip(RoundedCornerShape(16.dp))
          .background(theme.card)
          .border(1.dp, theme.primary, RoundedCornerShape(16.dp))
          .padding(16.dp)
      ) {
        // Search Input Row
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(theme.background)
            .border(1.dp, theme.cardBorder, RoundedCornerShape(25.dp))
            .padding(horizontal = 14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = theme.primary,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))

          BasicTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
              .weight(1f)
              .focusRequester(focusRequester),
            textStyle = TextStyle(
              color = theme.textColor,
              fontFamily = FontFamily.Monospace,
              fontSize = 15.sp
            ),
            cursorBrush = SolidColor(theme.primary),
            singleLine = true,
            decorationBox = { innerTextField ->
              if (searchQuery.isEmpty()) {
                Text(
                  text = "Type app name or query...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = theme.textSecondary
                )
              }
              innerTextField()
            }
          )

          if (searchQuery.isNotEmpty()) {
            IconButton(
              onClick = { searchQuery = "" },
              modifier = Modifier.size(28.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Clear",
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Web search action if query is typed
        if (searchQuery.isNotBlank()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(ElectricBlue.copy(alpha = 0.12f))
              .border(1.dp, ElectricBlue.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
              .clickable {
                onWebSearch(searchQuery)
                onDismiss()
              }
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.OpenInBrowser,
              contentDescription = null,
              tint = ElectricBlue,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = "Search web for \"$searchQuery\"",
              style = MaterialTheme.typography.bodyMedium,
              color = ElectricBlue
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
        }

        // App Results List
        Text(
          text = if (searchQuery.isBlank()) "QUICK ACCESS (${filteredApps.size})" else "SEARCH RESULTS (${filteredApps.size})",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          items(filteredApps, key = { it.packageName }) { app ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(CyberBlack.copy(alpha = 0.6f))
                .border(1.dp, CyberCardBorder, RoundedCornerShape(10.dp))
                .clickable {
                  onLaunchApp(app)
                  onDismiss()
                }
                .padding(10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              val bitmap = app.bitmapIcon

              if (bitmap != null) {
                Image(
                  bitmap = bitmap,
                  contentDescription = app.displayName,
                  modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                )
              } else {
                Box(
                  modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(CyberCardSurface)
                    .border(1.dp, NeonCyan, CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = app.displayName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = NeonCyan
                  )
                }
              }

              Spacer(modifier = Modifier.width(12.dp))

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = app.displayName,
                  style = MaterialTheme.typography.titleMedium,
                  color = theme.textColor
                )
                Text(
                  text = app.packageName,
                  style = MaterialTheme.typography.bodySmall,
                  color = theme.textSecondary,
                  maxLines = 1
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Dismiss button
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(CyberBlack)
            .border(1.dp, CyberCardBorder, RoundedCornerShape(10.dp))
            .clickable { onDismiss() }
            .padding(vertical = 12.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "CLOSE SCANNER",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary
          )
        }
      }
    }
  }
}
