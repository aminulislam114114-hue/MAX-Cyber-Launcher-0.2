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
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary

@Composable
fun RenameAppDialog(
  app: AppItem,
  onDismiss: () -> Unit,
  onConfirmRename: (String) -> Unit
) {
  var newName by remember { mutableStateOf(app.displayName) }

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
          text = "OVERRIDE APP ALIAS",
          style = MaterialTheme.typography.titleMedium,
          color = NeonCyan
        )
        Text(
          text = "Original: ${app.label}",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CyberBlack)
            .border(1.dp, CyberCardBorder, RoundedCornerShape(8.dp))
            .padding(12.dp)
        ) {
          BasicTextField(
            value = newName,
            onValueChange = { newName = it },
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(
              color = TextPrimary,
              fontFamily = FontFamily.Monospace,
              fontSize = 15.sp
            ),
            cursorBrush = SolidColor(NeonCyan),
            singleLine = true
          )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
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

          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(NeonCyan.copy(alpha = 0.2f))
              .border(1.dp, NeonCyan, RoundedCornerShape(8.dp))
              .clickable {
                if (newName.isNotBlank()) {
                  onConfirmRename(newName.trim())
                }
              }
              .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "SAVE",
              style = MaterialTheme.typography.labelSmall,
              color = NeonCyan
            )
          }
        }
      }
    }
  }
}
