package com.cyberos.nexuslauncher.gamebooster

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.ui.pulsingCyberGlow
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import com.cyberos.nexuslauncher.ui.theme.WarningAmber

/**
 * Game Vault & Management Section (Features 36 - 43):
 * - Game Launcher shelf
 * - Automatically Detect Games
 * - Add / Remove Games Manually
 * - Favorite Games toggle
 * - Game Profiles & Per-Game Settings dialog
 * - Auto Boost When Game Starts
 */
@Composable
fun GameVaultSection(
  manager: GameBoosterManager,
  theme: GamingHudTheme,
  games: List<GameItem>,
  allInstalledApps: List<AppItem>,
  onLaunchGame: (GameItem) -> Unit,
  modifier: Modifier = Modifier
) {
  val haptic = LocalHapticFeedback.current
  var showAddGameDialog by remember { mutableStateOf(false) }
  var selectedGameForProfile by remember { mutableStateOf<GameItem?>(null) }

  val favoriteGames = remember(games) { games.filter { it.isFavorite } }
  val otherGames = remember(games) { games.filterNot { it.isFavorite } }
  val heroGame = favoriteGames.firstOrNull() ?: games.firstOrNull()

  Column(modifier = modifier.fillMaxWidth()) {
    // Top Controls: Auto Detect Games & Add Game Manually
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.SportsEsports,
          contentDescription = null,
          tint = theme.primary,
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "GAME VAULT (${games.size})",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.sp
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // Auto Detect Button
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(theme.primary.copy(alpha = 0.12f))
            .border(1.dp, theme.primary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              manager.scanAndDetectGames(allInstalledApps)
            }
            .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = "Auto Detect",
              tint = theme.primary,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "DETECT",
              color = theme.primary,
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }

        // Add Game Button
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MatrixGreen.copy(alpha = 0.15f))
            .border(1.dp, MatrixGreen.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .clickable {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              showAddGameDialog = true
            }
            .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = "Add Game",
              tint = MatrixGreen,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "ADD GAME",
              color = MatrixGreen,
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Hero Featured Game Banner (Feature 36 & 42)
    heroGame?.let { hero ->
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(
            Brush.horizontalGradient(
              listOf(
                theme.primary.copy(alpha = 0.22f),
                CyberBlack.copy(alpha = 0.85f),
                Color.Black
              )
            )
          )
          .border(1.2.dp, theme.primary.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
          .padding(14.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(theme.primary.copy(alpha = 0.25f))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(
                  text = "FEATURED TITLE",
                  color = theme.primary,
                  fontSize = 8.sp,
                  fontWeight = FontWeight.Bold
                )
              }
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "${hero.playTimeMinutes}m Played",
                color = TextSecondary,
                fontSize = 8.sp
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = hero.appName,
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Profile: ${hero.profile.performanceMode.badge} • DND ${if (hero.profile.dndEnabled) "ON" else "OFF"}",
              color = MatrixGreen,
              fontSize = 9.sp,
              fontWeight = FontWeight.Medium
            )
          }

          // Launch & Boost Action Button
          Box(
            modifier = Modifier
              .pulsingCyberGlow(
                color = theme.primary,
                isCircular = false,
                cornerRadius = 10.dp,
                spread = 3.dp
              )
              .clip(RoundedCornerShape(10.dp))
              .background(theme.primary)
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLaunchGame(hero)
              }
              .padding(horizontal = 14.dp, vertical = 10.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.RocketLaunch,
                contentDescription = "Launch",
                tint = Color.Black,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "BOOST & PLAY",
                color = Color.Black,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Games Grid (Feature 36 - 41)
    if (games.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(32.dp),
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            imageVector = Icons.Default.SportsEsports,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(36.dp)
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "No Games Detected Yet",
            color = TextSecondary,
            fontSize = 12.sp
          )
          Spacer(modifier = Modifier.height(6.dp))
          Button(
            onClick = { manager.scanAndDetectGames(allInstalledApps) },
            colors = ButtonDefaults.buttonColors(containerColor = theme.primary)
          ) {
            Text("Auto-Detect Games", color = Color.Black, fontWeight = FontWeight.Bold)
          }
        }
      }
    } else {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        games.chunked(2).forEach { rowGames ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            rowGames.forEach { game ->
              GameCard(
                game = game,
                theme = theme,
                onLaunch = { onLaunchGame(game) },
                onToggleFavorite = { manager.toggleFavorite(game.packageName) },
                onOpenSettings = { selectedGameForProfile = game },
                onRemove = { manager.removeGame(game.packageName) },
                modifier = Modifier.weight(1f)
              )
            }
            if (rowGames.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    }
  }

  // Per-Game Settings Dialog (Feature 40 & 41)
  selectedGameForProfile?.let { game ->
    PerGameSettingsDialog(
      game = game,
      theme = theme,
      onSave = { updatedProfile ->
        manager.updateGameProfile(game.packageName, updatedProfile)
        selectedGameForProfile = null
      },
      onDismiss = { selectedGameForProfile = null }
    )
  }

  // Add Game Manually Dialog (Feature 38)
  if (showAddGameDialog) {
    AddGameManualDialog(
      installedApps = allInstalledApps,
      existingPackages = games.map { it.packageName }.toSet(),
      theme = theme,
      onAddApp = { app ->
        manager.addGameManually(app)
        showAddGameDialog = false
      },
      onDismiss = { showAddGameDialog = false }
    )
  }
}

@Composable
private fun GameCard(
  game: GameItem,
  theme: GamingHudTheme,
  onLaunch: () -> Unit,
  onToggleFavorite: () -> Unit,
  onOpenSettings: () -> Unit,
  onRemove: () -> Unit,
  modifier: Modifier = Modifier
) {
  val haptic = LocalHapticFeedback.current

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(Color.White.copy(alpha = 0.04f))
      .border(
        1.dp,
        if (game.isFavorite) theme.primary.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.12f),
        RoundedCornerShape(12.dp)
      )
      .padding(10.dp)
  ) {
    // Header: Star Favorite & Remove
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(4.dp))
          .background(theme.primary.copy(alpha = 0.15f))
          .padding(horizontal = 5.dp, vertical = 2.dp)
      ) {
        Text(
          text = game.profile.performanceMode.badge,
          color = theme.primary,
          fontSize = 7.5.sp,
          fontWeight = FontWeight.Bold
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        // Favorite Star
        IconButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onToggleFavorite()
          },
          modifier = Modifier.size(22.dp)
        ) {
          Icon(
            imageVector = if (game.isFavorite) Icons.Default.Star else Icons.Default.FavoriteBorder,
            contentDescription = "Favorite",
            tint = if (game.isFavorite) WarningAmber else TextSecondary,
            modifier = Modifier.size(15.dp)
          )
        }

        // Per-Game Tune Settings
        IconButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onOpenSettings()
          },
          modifier = Modifier.size(22.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Tune,
            contentDescription = "Game Profile",
            tint = TextSecondary,
            modifier = Modifier.size(15.dp)
          )
        }

        // Remove Game
        IconButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onRemove()
          },
          modifier = Modifier
            .size(22.dp)
            .testTag("game_remove_${game.packageName}")
        ) {
          Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = "Remove Game",
            tint = TextSecondary,
            modifier = Modifier.size(15.dp)
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // Game Title
    Text(
      text = game.appName,
      style = MaterialTheme.typography.titleSmall,
      color = Color.White,
      fontWeight = FontWeight.Bold,
      fontSize = 12.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )

    Text(
      text = "${game.playTimeMinutes}m played",
      color = TextSecondary,
      fontSize = 8.5.sp
    )

    Spacer(modifier = Modifier.height(8.dp))

    // Launch & Boost Button
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .background(theme.primary.copy(alpha = 0.18f))
        .border(1.dp, theme.primary.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
        .clickable {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          onLaunch()
        }
        .padding(vertical = 6.dp),
      contentAlignment = Alignment.Center
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.PlayArrow,
          contentDescription = null,
          tint = theme.primary,
          modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "LAUNCH",
          color = theme.primary,
          fontSize = 9.5.sp,
          fontWeight = FontWeight.ExtraBold
        )
      }
    }
  }
}

/**
 * Per-Game Custom Settings & Profiles Modal (Features 40 & 41)
 */
@Composable
private fun PerGameSettingsDialog(
  game: GameItem,
  theme: GamingHudTheme,
  onSave: (GameProfile) -> Unit,
  onDismiss: () -> Unit
) {
  var mode by remember { mutableStateOf(game.profile.performanceMode) }
  var dnd by remember { mutableStateOf(game.profile.dndEnabled) }
  var blockNotif by remember { mutableStateOf(game.profile.blockNotifications) }
  var protectCalls by remember { mutableStateOf(game.profile.protectCalls) }
  var lockBright by remember { mutableStateOf(game.profile.lockBrightness) }
  var autoBoost by remember { mutableStateOf(game.profile.autoBoostOnLaunch) }
  var lowLatencyNet by remember { mutableStateOf(game.profile.lowLatencyNetwork) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column {
        Text(
          text = "GAME PROFILE",
          color = theme.primary,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = game.appName,
          color = TextPrimary,
          fontSize = 15.sp,
          fontWeight = FontWeight.ExtraBold
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          text = "Select Performance Governor:",
          color = TextSecondary,
          fontSize = 10.sp
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          GamePerformanceMode.entries.forEach { m ->
            val isSel = m == mode
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isSel) theme.primary else Color.White.copy(alpha = 0.08f))
                .clickable { mode = m }
                .padding(vertical = 6.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = m.badge,
                color = if (isSel) Color.Black else TextSecondary,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Switches
        DialogSwitchRow("Auto Boost on Launch", autoBoost, theme.primary) { autoBoost = it }
        DialogSwitchRow("Gaming Do Not Disturb (DND)", dnd, theme.primary) { dnd = it }
        DialogSwitchRow("Block Heads-Up Notifications", blockNotif, theme.primary) { blockNotif = it }
        DialogSwitchRow("Incoming Call Protection", protectCalls, theme.primary) { protectCalls = it }
        DialogSwitchRow("Lock Screen Brightness", lockBright, theme.primary) { lockBright = it }
        DialogSwitchRow("Low Latency Network Priority", lowLatencyNet, theme.primary) { lowLatencyNet = it }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            game.profile.copy(
              performanceMode = mode,
              dndEnabled = dnd,
              blockNotifications = blockNotif,
              protectCalls = protectCalls,
              lockBrightness = lockBright,
              autoBoostOnLaunch = autoBoost,
              lowLatencyNetwork = lowLatencyNet
            )
          )
        },
        colors = ButtonDefaults.buttonColors(containerColor = theme.primary)
      ) {
        Text("SAVE PROFILE", color = Color.Black, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("CANCEL", color = TextSecondary)
      }
    },
    containerColor = CyberBlack,
    shape = RoundedCornerShape(16.dp)
  )
}

@Composable
private fun DialogSwitchRow(
  label: String,
  checked: Boolean,
  activeColor: Color,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(text = label, color = TextPrimary, fontSize = 10.sp, modifier = Modifier.weight(1f))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = activeColor,
        checkedTrackColor = activeColor.copy(alpha = 0.35f),
        uncheckedThumbColor = TextSecondary,
        uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
      )
    )
  }
}

/**
 * Add Game Manually Dialog (Feature 38)
 */
@Composable
private fun AddGameManualDialog(
  installedApps: List<AppItem>,
  existingPackages: Set<String>,
  theme: GamingHudTheme,
  onAddApp: (AppItem) -> Unit,
  onDismiss: () -> Unit
) {
  val candidates = remember(installedApps, existingPackages) {
    installedApps.filterNot { existingPackages.contains(it.packageName) }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = "ADD GAME TO VAULT",
        color = theme.primary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(modifier = Modifier.fillMaxWidth().height(300.dp)) {
        Text(
          text = "Select an installed app to add to your game booster library:",
          color = TextSecondary,
          fontSize = 10.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          items(candidates, key = { it.packageName }) { app ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .clickable { onAddApp(app) }
                .padding(horizontal = 10.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = app.displayName,
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add",
                tint = theme.primary,
                modifier = Modifier.size(16.dp)
              )
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("CLOSE", color = TextSecondary)
      }
    },
    containerColor = CyberBlack,
    shape = RoundedCornerShape(16.dp)
  )
}
