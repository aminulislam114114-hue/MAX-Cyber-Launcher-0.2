package com.cyberos.nexuslauncher.drawer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.cyberos.nexuslauncher.ui.theme.AlertRed
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import com.cyberos.nexuslauncher.ui.theme.WarningAmber

@Composable
fun AppContextMenu(
  app: AppItem,
  onDismiss: () -> Unit,
  onOpenApp: (AppItem) -> Unit,
  onToggleFavorite: (AppItem) -> Unit,
  onRenameApp: (AppItem) -> Unit,
  onChangeCategory: (AppItem) -> Unit,
  onOpenMaxActions: ((AppItem) -> Unit)? = null
) {
  val context = LocalContext.current

  Dialog(onDismissRequest = onDismiss) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(CyberCardSurface)
        .border(1.dp, NeonCyan, RoundedCornerShape(16.dp))
        .padding(16.dp)
    ) {
      Column {
        Text(
          text = app.displayName.uppercase(),
          style = MaterialTheme.typography.titleMedium,
          color = NeonCyan
        )
        Text(
          text = app.packageName,
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 1
        )

        Spacer(modifier = Modifier.height(14.dp))

        ContextMenuItem(
          icon = Icons.Default.PlayArrow,
          label = "LAUNCH APPLICATION",
          iconTint = NeonCyan
        ) {
          onOpenApp(app)
          onDismiss()
        }

        ContextMenuItem(
          icon = if (app.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
          label = if (app.isFavorite) "REMOVE FROM FAVORITES" else "PIN TO FAVORITES",
          iconTint = WarningAmber
        ) {
          onToggleFavorite(app)
          onDismiss()
        }

        ContextMenuItem(
          icon = Icons.Default.Edit,
          label = "RENAME ALIAS",
          iconTint = NeonCyan
        ) {
          onDismiss()
          onRenameApp(app)
        }

        ContextMenuItem(
          icon = Icons.Default.Category,
          label = "CHANGE CATEGORY",
          iconTint = NeonCyan
        ) {
          onDismiss()
          onChangeCategory(app)
        }

        if (onOpenMaxActions != null) {
          ContextMenuItem(
            icon = Icons.Default.Lock,
            label = "ICON / HIDE / LOCK",
            iconTint = WarningAmber
          ) {
            onDismiss()
            onOpenMaxActions(app)
          }
        }

        ContextMenuItem(
          icon = Icons.Default.Info,
          label = "SYSTEM APP DETAILS",
          iconTint = TextSecondary
        ) {
          openAppDetails(context, app.packageName)
          onDismiss()
        }

        ContextMenuItem(
          icon = Icons.Default.Delete,
          label = "UNINSTALL APPLICATION",
          iconTint = AlertRed,
          textColor = AlertRed
        ) {
          uninstallApp(context, app.packageName)
          onDismiss()
        }

        Spacer(modifier = Modifier.height(10.dp))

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
            text = "CLOSE",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
          )
        }
      }
    }
  }
}

@Composable
private fun ContextMenuItem(
  icon: ImageVector,
  label: String,
  iconTint: Color,
  textColor: Color = TextPrimary,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .clickable { onClick() }
      .padding(horizontal = 8.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size(20.dp)
    )
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = textColor
    )
  }
}

private fun openAppDetails(context: Context, packageName: String) {
  try {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
      data = Uri.fromParts("package", packageName, null)
    }
    context.startActivity(intent)
  } catch (_: Exception) {}
}

private fun uninstallApp(context: Context, packageName: String) {
  try {
    val intent = Intent(Intent.ACTION_DELETE).apply {
      data = Uri.fromParts("package", packageName, null)
    }
    context.startActivity(intent)
  } catch (_: Exception) {}
}
