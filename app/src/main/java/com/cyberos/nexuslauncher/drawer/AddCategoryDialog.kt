package com.cyberos.nexuslauncher.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary

@Composable
fun AddCategoryDialog(
  app: AppItem,
  onDismiss: () -> Unit,
  onSelectCategory: (AppCategory) -> Unit
) {
  val selectableCategories = listOf(
    AppCategory.SYSTEM,
    AppCategory.TOOLS,
    AppCategory.SOCIAL,
    AppCategory.MEDIA,
    AppCategory.GAMES
  )

  Dialog(onDismissRequest = onDismiss) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(CyberCardSurface)
        .border(1.dp, NeonCyan, RoundedCornerShape(16.dp))
        .padding(20.dp)
    ) {
      Column {
        Text(
          text = "ASSIGN CATEGORY",
          style = MaterialTheme.typography.titleMedium,
          color = NeonCyan
        )
        Text(
          text = "App: ${app.displayName}",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          selectableCategories.forEach { cat ->
            val isCurrent = app.category == cat
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(if (isCurrent) NeonCyan.copy(alpha = 0.15f) else CyberBlack)
                .border(1.dp, if (isCurrent) NeonCyan else CyberCardBorder, RoundedCornerShape(8.dp))
                .clickable {
                  onSelectCategory(cat)
                  onDismiss()
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = cat.title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isCurrent) NeonCyan else TextPrimary
              )
              if (isCurrent) {
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = null,
                  tint = NeonCyan
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CyberBlack)
            .border(1.dp, CyberCardBorder, RoundedCornerShape(8.dp))
            .clickable { onDismiss() }
            .padding(vertical = 10.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "CANCEL",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
          )
        }
      }
    }
  }
}
