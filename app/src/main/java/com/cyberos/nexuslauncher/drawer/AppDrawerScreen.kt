package com.cyberos.nexuslauncher.drawer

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PanoramaFishEye
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.LocalThemeAssets
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import com.cyberos.nexuslauncher.ui.theme.ThemedScreenBackground
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.launch

enum class DrawerStyle {
  CYBER_GLITCH,
  GRID,
  ARC_WHEEL,
  HEX_CIRCULAR
}

@Composable
fun AppDrawerScreen(
  apps: List<AppItem>,
  onCloseDrawer: () -> Unit,
  onLaunchApp: (AppItem) -> Unit,
  onToggleFavorite: (AppItem) -> Unit,
  onRenameApp: (String, String) -> Unit,
  onSetCategory: (String, AppCategory) -> Unit,
  onLaunchAppWithPosition: ((AppItem, Offset?) -> Unit)? = null,
  onOpenMaxActions: ((AppItem) -> Unit)? = null
) {
  val scope = rememberCoroutineScope()
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
  var drawerStyle by remember { mutableStateOf(DrawerStyle.CYBER_GLITCH) }

  if (drawerStyle == DrawerStyle.CYBER_GLITCH) {
    CyberGlitchAppDrawer(
      apps = apps,
      onCloseDrawer = onCloseDrawer,
      onLaunchApp = onLaunchApp,
      onToggleFavorite = onToggleFavorite,
      onRenameApp = onRenameApp,
      onSetCategory = onSetCategory,
      onSwitchStyle = { drawerStyle = DrawerStyle.GRID },
      onLaunchAppWithPosition = onLaunchAppWithPosition,
      onOpenMaxActions = onOpenMaxActions
    )
    return
  }

  val gridState = rememberLazyGridState()

  var contextMenuApp by remember { mutableStateOf<AppItem?>(null) }
  var renameDialogApp by remember { mutableStateOf<AppItem?>(null) }
  var categoryDialogApp by remember { mutableStateOf<AppItem?>(null) }

  // Filter apps by category and query
  val filteredApps = remember(apps, selectedCategory, searchQuery) {
    apps.filter { app ->
      val matchesCategory = when (selectedCategory) {
        AppCategory.ALL -> true
        AppCategory.FAVORITES -> app.isFavorite
        else -> app.category == selectedCategory
      }
      val matchesQuery = if (searchQuery.isBlank()) true else {
        app.displayName.contains(searchQuery, ignoreCase = true) ||
          app.packageName.contains(searchQuery, ignoreCase = true)
      }
      matchesCategory && matchesQuery
    }
  }

  val letters = remember(filteredApps) {
    filteredApps.mapNotNull { it.displayName.firstOrNull()?.uppercaseChar() }
      .distinct()
      .sorted()
  }

  val theme = LauncherTheme.colors
  val drawerBg = LocalThemeAssets.current.drawerBackground

  ThemedScreenBackground(
    bg = drawerBg,
    modifier = Modifier.fillMaxSize(),
    scrimAlpha = 0.45f,
    imageTestTag = "drawer_themed_bg"
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .then(if (drawerBg == null) Modifier.background(theme.background) else Modifier)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
      // 1. Top Header & Search Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onCloseDrawer,
          modifier = Modifier.size(40.dp).semantics { contentDescription = "Back to Orbit HUD" }
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = theme.primary,
            modifier = Modifier.size(24.dp)
          )
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Search text input
        Box(
          modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(theme.card)
            .border(1.dp, theme.cardBorder, RoundedCornerShape(22.dp))
            .padding(horizontal = 12.dp),
          contentAlignment = Alignment.CenterStart
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Search,
              contentDescription = null,
              tint = theme.primary,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            BasicTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              modifier = Modifier.weight(1f),
              textStyle = TextStyle(
                color = theme.textColor,
                fontFamily = FontFamily.Monospace,
                fontSize = 14.sp
              ),
              cursorBrush = SolidColor(theme.primary),
              singleLine = true,
              decorationBox = { inner ->
                if (searchQuery.isEmpty()) {
                  Text(
                    text = "Filter system apps...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary
                  )
                }
                inner()
              }
            )
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(24.dp)) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Clear",
                  tint = theme.textSecondary,
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Style selector buttons (Grid, Arc, Hex)
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(theme.card)
            .border(1.dp, theme.cardBorder, RoundedCornerShape(12.dp))
            .padding(2.dp)
        ) {
          IconButton(
            onClick = { drawerStyle = DrawerStyle.CYBER_GLITCH },
            modifier = Modifier.size(34.dp)
          ) {
            Icon(
              imageVector = Icons.Default.AutoAwesome,
              contentDescription = "Cyber Glitch",
              tint = if (drawerStyle == DrawerStyle.CYBER_GLITCH) NeonMagenta else theme.textSecondary,
              modifier = Modifier.size(18.dp)
            )
          }

          IconButton(
            onClick = { drawerStyle = DrawerStyle.GRID },
            modifier = Modifier.size(34.dp)
          ) {
            Icon(
              imageVector = Icons.Default.GridOn,
              contentDescription = "Grid",
              tint = if (drawerStyle == DrawerStyle.GRID) theme.primary else theme.textSecondary,
              modifier = Modifier.size(18.dp)
            )
          }

          IconButton(
            onClick = { drawerStyle = DrawerStyle.ARC_WHEEL },
            modifier = Modifier.size(34.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Radio,
              contentDescription = "Arc Wheel",
              tint = if (drawerStyle == DrawerStyle.ARC_WHEEL) theme.primary else theme.textSecondary,
              modifier = Modifier.size(18.dp)
            )
          }

          IconButton(
            onClick = { drawerStyle = DrawerStyle.HEX_CIRCULAR },
            modifier = Modifier.size(34.dp)
          ) {
            Icon(
              imageVector = Icons.Default.PanoramaFishEye,
              contentDescription = "Circular",
              tint = if (drawerStyle == DrawerStyle.HEX_CIRCULAR) theme.primary else theme.textSecondary,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // 2. Categories Row
      CategoryListSection(
        categories = AppCategory.values().toList(),
        selectedCategory = selectedCategory,
        onCategorySelected = { selectedCategory = it },
        getCategoryCount = { cat ->
          when (cat) {
            AppCategory.ALL -> apps.size
            AppCategory.FAVORITES -> apps.count { it.isFavorite }
            else -> apps.count { it.category == cat }
          }
        }
      )

      Spacer(modifier = Modifier.height(8.dp))

      // 3. Main Apps Area
      Box(modifier = Modifier.weight(1f)) {
        Row(modifier = Modifier.fillMaxSize()) {
          Box(modifier = Modifier.weight(1f)) {
            when (drawerStyle) {
              DrawerStyle.CYBER_GLITCH -> {
                CyberGlitchAppDrawer(
                  apps = apps,
                  onCloseDrawer = onCloseDrawer,
                  onLaunchApp = onLaunchApp,
                  onToggleFavorite = onToggleFavorite,
                  onRenameApp = onRenameApp,
                  onSetCategory = onSetCategory,
                  onSwitchStyle = { drawerStyle = DrawerStyle.GRID },
                  onLaunchAppWithPosition = onLaunchAppWithPosition,
                  onOpenMaxActions = onOpenMaxActions
                )
              }
              DrawerStyle.GRID -> {
                GridDrawerScreen(
                  apps = filteredApps,
                  gridState = gridState,
                  onLaunchApp = onLaunchApp,
                  onLongClickApp = { contextMenuApp = it },
                  onLaunchAppWithPosition = onLaunchAppWithPosition
                )
              }
              DrawerStyle.ARC_WHEEL -> {
                ArcWheelDrawer(
                  apps = filteredApps,
                  onLaunchApp = onLaunchApp,
                  onLongClickApp = { contextMenuApp = it }
                )
              }
              DrawerStyle.HEX_CIRCULAR -> {
                StaticCircularGridDrawer(
                  apps = filteredApps,
                  onLaunchApp = onLaunchApp,
                  onLongClickApp = { contextMenuApp = it }
                )
              }
            }
          }

          // Alphabet index scrubber (only in Grid mode)
          if (drawerStyle == DrawerStyle.GRID && searchQuery.isBlank() && letters.isNotEmpty()) {
            AlphabetIndexBar(
              letters = letters,
              selectedLetter = null,
              onLetterSelected = { char ->
                val index = filteredApps.indexOfFirst {
                  it.displayName.startsWith(char, ignoreCase = true)
                }
                if (index >= 0) {
                  scope.launch {
                    gridState.animateScrollToItem(index)
                  }
                }
              }
            )
          }
        }
      }
    }

    // Context Menu Dialog
    contextMenuApp?.let { targetApp ->
      AppContextMenu(
        app = targetApp,
        onDismiss = { contextMenuApp = null },
        onOpenApp = onLaunchApp,
        onToggleFavorite = { onToggleFavorite(it) },
        onRenameApp = { renameDialogApp = it },
        onChangeCategory = { categoryDialogApp = it },
        onOpenMaxActions = onOpenMaxActions
      )
    }

    // Rename App Dialog
    renameDialogApp?.let { targetApp ->
      RenameAppDialog(
        app = targetApp,
        onDismiss = { renameDialogApp = null },
        onConfirmRename = { newName ->
          onRenameApp(targetApp.packageName, newName)
          renameDialogApp = null
        }
      )
    }

    // Add / Change Category Dialog
    categoryDialogApp?.let { targetApp ->
      AddCategoryDialog(
        app = targetApp,
        onDismiss = { categoryDialogApp = null },
        onSelectCategory = { newCategory ->
          onSetCategory(targetApp.packageName, newCategory)
          categoryDialogApp = null
        }
      )
    }
    }
  }
}
