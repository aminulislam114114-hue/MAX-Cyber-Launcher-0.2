package com.cyberos.nexuslauncher.grid

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.edgepanel.LauncherLayoutMode
import com.cyberos.nexuslauncher.hud.AppSearchDialog
import com.cyberos.nexuslauncher.hud.HudIntents
import com.cyberos.nexuslauncher.ui.LauncherCustomizationPanel
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import kotlinx.coroutines.launch

/**
 * 3-Column Grid Layout matching Reference Images 3, 4, and 5:
 * - Reference Image 3: Grid Layout with top cyan-bordered search pill and right Alphabetical Index Rail.
 * - Reference Image 4: Top row of 6 Radial Controls (eye, fullscreen, recents, 'A', AZ sort, settings).
 * - Reference Image 5: Top Radial Controls + Bottom Customization Panel with Icon & Text Sliders + Layout Selector.
 */
@Composable
fun GridLayoutScreen(
  apps: List<AppItem>,
  iconSizeDp: Int,
  textSizeSp: Float,
  showAppLabels: Boolean,
  onIconSizeChange: (Int) -> Unit,
  onTextSizeChange: (Float) -> Unit,
  onToggleShowAppLabels: () -> Unit,
  onSelectArcLayout: () -> Unit,
  onSelectGridLayout: () -> Unit,
  onLaunchApp: (AppItem) -> Unit,
  onOpenSearch: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
  accentColor: Color = NeonCyan,
  settingsViewModel: com.cyberos.nexuslauncher.settings.SettingsViewModel? = null,
  homeWallpaperCode: String = "0",
  homeWallpaperOpacity: Float = 0.88f,
  onBackToOrbit: () -> Unit = onSelectArcLayout
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val coroutineScope = rememberCoroutineScope()
  val gridState = rememberLazyGridState()

  // Reactive settings state from SettingsViewModel with fallback to passed parameters
  val vmIconSize by (settingsViewModel?.iconSizeDp ?: remember { kotlinx.coroutines.flow.MutableStateFlow(iconSizeDp) }).collectAsState()
  val vmTextSize by (settingsViewModel?.textSizeSp ?: remember { kotlinx.coroutines.flow.MutableStateFlow(textSizeSp) }).collectAsState()
  val vmShowLabels by (settingsViewModel?.showAppLabels ?: remember { kotlinx.coroutines.flow.MutableStateFlow(showAppLabels) }).collectAsState()

  // State 3 vs State 4: isSettingsBarVisible toggles top search pill vs top 6-radial-controls row
  var isSettingsBarVisible by remember { mutableStateOf(false) }

  // State 4 vs State 5: isCustomizationPanelOpen toggles bottom slider customization sheet
  var isCustomizationPanelOpen by remember { mutableStateOf(false) }

  // Search Dialog
  var showSearchDialog by remember { mutableStateOf(false) }

  // Sorting & Filtering
  var isSortDescending by remember { mutableStateOf(false) }
  var hideAppFilter by remember { mutableStateOf(false) }
  var selectedLetterFilter by remember { mutableStateOf<Char?>(null) }
  var activeRailLetter by remember { mutableStateOf<String?>(null) }

  // Filtered and Sorted App List
  val sortedApps = remember(apps, isSortDescending, hideAppFilter, selectedLetterFilter) {
    var list = apps.filter { !it.isHidden || !hideAppFilter }
    if (selectedLetterFilter != null) {
      list = list.filter {
        val first = it.displayName.firstOrNull()?.uppercaseChar()
        if (selectedLetterFilter == '#') first?.isDigit() == true else first == selectedLetterFilter
      }
    }
    if (isSortDescending) {
      list.sortedByDescending { it.displayName.lowercase() }
    } else {
      list.sortedBy { it.displayName.lowercase() }
    }
  }

  // Alphabet letter list (. A B C D E F G I L M N P S T W Y)
  val alphabetLetters = remember(apps) {
    val existing = apps.mapNotNull { it.displayName.firstOrNull()?.uppercaseChar() }
      .filter { it in 'A'..'Z' }
      .toSet()
      .sorted()
      .map { it.toString() }
    listOf(".") + (if (existing.isNotEmpty()) existing else ('A'..'Z').map { it.toString() })
  }

  LaunchedEffect(selectedLetterFilter) {
    if (selectedLetterFilter != null) {
      gridState.scrollToItem(0)
    }
  }

  // Handle Back Navigation cleanly
  BackHandler {
    when {
      showSearchDialog -> showSearchDialog = false
      isCustomizationPanelOpen -> isCustomizationPanelOpen = false
      isSettingsBarVisible -> isSettingsBarVisible = false
      selectedLetterFilter != null -> selectedLetterFilter = null
      else -> onBackToOrbit() // Return to Orbit Ring Home Screen without opening edge panel
    }
  }

  val activeHomeBg = remember(homeWallpaperCode) {
    com.cyberos.nexuslauncher.ui.theme.PremiumThemeCatalog.resolveActiveTheme(context, homeWallpaperCode)
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF000000))
      .testTag("grid_layout_screen")
  ) {
    if (activeHomeBg.drawableRes != null) {
      Image(
        painter = androidx.compose.ui.res.painterResource(id = activeHomeBg.drawableRes),
        contentDescription = activeHomeBg.name,
        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer(alpha = homeWallpaperOpacity)
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            androidx.compose.ui.graphics.Brush.verticalGradient(
              colors = listOf(
                Color.Black.copy(alpha = 0.42f),
                Color.Black.copy(alpha = 0.24f),
                Color.Black.copy(alpha = 0.48f)
              )
            )
          )
      )
    } else if (activeHomeBg.customImageUri != null) {
      coil.compose.AsyncImage(
        model = android.net.Uri.parse(activeHomeBg.customImageUri),
        contentDescription = activeHomeBg.name,
        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer(alpha = homeWallpaperOpacity)
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            androidx.compose.ui.graphics.Brush.verticalGradient(
              colors = listOf(
                Color.Black.copy(alpha = 0.42f),
                Color.Black.copy(alpha = 0.24f),
                Color.Black.copy(alpha = 0.48f)
              )
            )
          )
      )
    } else {
      // Background Anime Wallpaper matching Reference Image 3, 4, 5
      Image(
        painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.bg_anime_wallpaper),
        contentDescription = null,
        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer(alpha = 0.50f)
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
    ) {
      // ------------------------------------------------------------------------
      // TOP BAR: State 3 (Search Pill) vs State 4/5 (6 Radial Control Icons Row)
      // ------------------------------------------------------------------------
      if (!isSettingsBarVisible) {
        // Reference Image 3: Futuristic Cyan-Bordered Search Pill
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF070E17))
            .border(1.4.dp, accentColor.copy(alpha = 0.85f), RoundedCornerShape(26.dp))
            .clickable {
              haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
              showSearchDialog = true
              onOpenSearch()
            }
            .padding(horizontal = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          // Left: Search Glass Icon
          Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "Search Applications",
            tint = Color.White,
            modifier = Modifier.size(24.dp)
          )

          // Center: "SEARCH APPLICATIONS"
          Text(
            text = "SEARCH APPLICATIONS",
            color = Color.White,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(horizontal = 8.dp)
          )

          // Right: Settings Icon (Clicking opens Reference Image 4)
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = accentColor),
                onClick = {
                  haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                  isSettingsBarVisible = true
                }
              )
              .testTag("grid_search_bar_settings_icon"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Settings,
              contentDescription = "Open Radial Control Settings",
              tint = Color.White,
              modifier = Modifier.size(22.dp)
            )
          }
        }
      } else {
        // Reference Image 4 & 5: Horizontal Row of 6 Radial Control Icons
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .height(54.dp)
            .testTag("grid_top_radial_controls_bar"),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          // 1. App Visibility / Hidden Apps Toggle
          IconButton(
            onClick = {
              haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
              hideAppFilter = !hideAppFilter
            },
            modifier = Modifier.testTag("control_visibility")
          ) {
            Icon(
              imageVector = if (hideAppFilter) Icons.Default.VisibilityOff else Icons.Default.Visibility,
              contentDescription = "Toggle Hidden Apps",
              tint = if (hideAppFilter) accentColor else Color.White,
              modifier = Modifier.size(24.dp)
            )
          }

          // 2. Full Screen Customization Toggle (Opens Reference Image 5)
          IconButton(
            onClick = {
              haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
              isCustomizationPanelOpen = !isCustomizationPanelOpen
            },
            modifier = Modifier.testTag("control_fullscreen")
          ) {
            com.cyberos.nexuslauncher.ui.FourCornerExpandIcon(
              tint = if (isCustomizationPanelOpen) accentColor else Color.White,
              modifier = Modifier.size(26.dp)
            )
          }

          // 3. Recent Apps History
          IconButton(
            onClick = {
              haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
              // Scroll to top or toggle recents
              coroutineScope.launch { gridState.animateScrollToItem(0) }
            },
            modifier = Modifier.testTag("control_history")
          ) {
            Icon(
              imageVector = Icons.Default.History,
              contentDescription = "Recent Apps",
              tint = Color.White,
              modifier = Modifier.size(26.dp)
            )
          }

          // 4. App Name Visibility Toggle ("A" with underline / bold)
          Box(
            modifier = Modifier
              .size(42.dp)
              .clip(RoundedCornerShape(8.dp))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = accentColor),
                onClick = {
                  haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                  settingsViewModel?.toggleAppLabels()
                  onToggleShowAppLabels()
                }
              )
              .testTag("control_label_toggle_A"),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "A",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = if (vmShowLabels) FontWeight.ExtraBold else FontWeight.Light,
                fontFamily = FontFamily.SansSerif
              )
              if (vmShowLabels) {
                Box(
                  modifier = Modifier
                    .width(16.dp)
                    .height(2.5.dp)
                    .background(Color.White)
                )
              }
            }
          }

          // 5. A–Z Sorting Toggle ("AZ" with up/down indicator)
          Box(
            modifier = Modifier
              .size(42.dp)
              .clip(RoundedCornerShape(8.dp))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = accentColor),
                onClick = {
                  haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                  isSortDescending = !isSortDescending
                }
              )
              .testTag("control_sort_AZ"),
            contentAlignment = Alignment.Center
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = "AZ",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
              )
              Icon(
                imageVector = if (isSortDescending) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                contentDescription = "Sort direction",
                tint = if (isSortDescending) accentColor else Color.White,
                modifier = Modifier.size(14.dp)
              )
            }
          }

          // 6. Settings Gear Icon (Toggle back to search pill or open settings)
          IconButton(
            onClick = {
              haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
              isSettingsBarVisible = false
            },
            modifier = Modifier.testTag("control_settings")
          ) {
            Icon(
              imageVector = Icons.Default.Settings,
              contentDescription = "Close Controls / Settings",
              tint = Color.White,
              modifier = Modifier.size(24.dp)
            )
          }
        }
      }

      // ------------------------------------------------------------------------
      // 3-COLUMN APP GRID (Reference Images 3, 4, 5)
      // ------------------------------------------------------------------------
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
      ) {
        LazyVerticalGrid(
          columns = GridCells.Fixed(3),
          state = gridState,
          contentPadding = PaddingValues(
            start = 10.dp,
            end = 40.dp, // Space for right Alphabetical Index Rail
            top = 16.dp,
            bottom = if (isCustomizationPanelOpen) 310.dp else 50.dp
          ),
          verticalArrangement = Arrangement.spacedBy(22.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxSize()
            .testTag("grid_apps_view")
        ) {
          items(sortedApps, key = { it.packageName }) { app ->
            GridAppItem(
              app = app,
              iconSizeDp = vmIconSize,
              textSizeSp = vmTextSize,
              showLabels = vmShowLabels,
              onClick = { onLaunchApp(app) }
            )
          }
        }

        // Right-Side Vertical Alphabetical Index Rail (. A–Z)
        GridAlphabetIndexRail(
          letters = alphabetLetters,
          selectedLetter = selectedLetterFilter,
          primaryColor = accentColor,
          modifier = Modifier.align(Alignment.CenterEnd),
          onLetterSelected = { ch ->
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            if (ch == '.') {
              selectedLetterFilter = null
              coroutineScope.launch { gridState.animateScrollToItem(0) }
            } else {
              selectedLetterFilter = ch
              val targetIdx = sortedApps.indexOfFirst {
                val first = it.displayName.firstOrNull()?.uppercaseChar()
                if (ch == '#') first?.isDigit() == true else first == ch
              }
              if (targetIdx >= 0) {
                coroutineScope.launch { gridState.animateScrollToItem(targetIdx) }
              }
            }
          },
          onDragActiveLetter = { letterStr ->
            activeRailLetter = letterStr
            if (letterStr != null) {
              val ch = letterStr.first()
              if (ch == '.') {
                selectedLetterFilter = null
                coroutineScope.launch { gridState.scrollToItem(0) }
              } else {
                val targetIdx = sortedApps.indexOfFirst {
                  val first = it.displayName.firstOrNull()?.uppercaseChar()
                  if (ch == '#') first?.isDigit() == true else first == ch
                }
                if (targetIdx >= 0) {
                  coroutineScope.launch { gridState.scrollToItem(targetIdx) }
                }
              }
            }
          }
        )

        // Floating Bubble Preview when scrubbing alphabet index
        if (activeRailLetter != null) {
          Box(
            modifier = Modifier
              .align(Alignment.CenterEnd)
              .padding(end = 52.dp)
              .size(54.dp)
              .clip(CircleShape)
              .background(Color(0xEE0B121C))
              .border(1.5.dp, accentColor, CircleShape),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = activeRailLetter!!,
              color = Color.White,
              fontSize = 26.sp,
              fontWeight = FontWeight.Bold,
              fontFamily = FontFamily.Monospace
            )
          }
        }
      }
    }

    // ------------------------------------------------------------------------
    // BOTTOM CUSTOMIZATION PANEL: Reference Image 5
    // ------------------------------------------------------------------------
    AnimatedVisibility(
      visible = isCustomizationPanelOpen,
      enter = slideInVertically { it } + fadeIn(),
      exit = slideOutVertically { it } + fadeOut(),
      modifier = Modifier.align(Alignment.BottomCenter)
    ) {
      LauncherCustomizationPanel(
        iconSizeDp = vmIconSize,
        textSizeSp = vmTextSize,
        currentLayout = LauncherLayoutMode.GRID,
        onIconSizeChange = { newSize ->
          settingsViewModel?.setIconSize(newSize)
          onIconSizeChange(newSize)
        },
        onTextSizeChange = { newTextSize ->
          settingsViewModel?.setTextSize(newTextSize)
          onTextSizeChange(newTextSize)
        },
        onSelectArcLayout = {
          // Return to Orbit Ring Layout (Reference Image 1) as requested!
          isCustomizationPanelOpen = false
          isSettingsBarVisible = false
          settingsViewModel?.selectOrbitLayout()
          onSelectArcLayout()
        },
        onSelectGridLayout = {
          settingsViewModel?.selectGridLayout()
          onSelectGridLayout()
        },
        accentColor = accentColor
      )
    }

    if (showSearchDialog) {
      AppSearchDialog(
        apps = apps,
        onDismiss = { showSearchDialog = false },
        onLaunchApp = { app ->
          showSearchDialog = false
          onLaunchApp(app)
        },
        onWebSearch = { query ->
          showSearchDialog = false
          val searchUrl = "https://www.google.com/search?q=${android.net.Uri.encode(query)}"
          HudIntents.launchBrowser(context, searchUrl)
        }
      )
    }
  }
}

/**
 * Individual App Item inside the 3-Column Grid
 */
@Composable
private fun GridAppItem(
  app: AppItem,
  iconSizeDp: Int,
  textSizeSp: Float,
  showLabels: Boolean,
  onClick: () -> Unit
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = false, radius = 38.dp),
        onClick = onClick
      )
      .padding(vertical = 4.dp)
      .testTag("grid_app_${app.packageName}")
  ) {
    // App Icon Container
    Box(
      modifier = Modifier
        .size(iconSizeDp.dp)
        .shadow(4.dp, CircleShape, ambientColor = Color.White.copy(alpha = 0.2f))
        .clip(CircleShape)
        .background(Color(0xFF141922)),
      contentAlignment = Alignment.Center
    ) {
      val bitmap = app.bitmapIcon
      if (bitmap != null) {
        Image(
          bitmap = bitmap,
          contentDescription = app.displayName,
          modifier = Modifier
            .size((iconSizeDp * 0.78f).dp)
            .clip(CircleShape)
        )
      } else {
        Text(
          text = app.displayName.take(1).uppercase(),
          color = Color.White,
          fontSize = (iconSizeDp * 0.38f).sp,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace
        )
      }
    }

    // App Label Underneath
    if (showLabels) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = app.displayName.uppercase(),
        color = Color.White,
        fontSize = textSizeSp.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(0.92f)
      )
    }
  }
}

/**
 * Vertical Alphabetical Index Rail (. A–Z) on the right edge
 */
@Composable
private fun GridAlphabetIndexRail(
  letters: List<String>,
  selectedLetter: Char?,
  primaryColor: Color,
  onLetterSelected: (Char) -> Unit,
  onDragActiveLetter: (String?) -> Unit,
  modifier: Modifier = Modifier
) {
  val railWidth = 32.dp
  val displayLetters = letters

  Box(
    modifier = modifier
      .fillMaxHeight()
      .width(railWidth)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(vertical = 12.dp)
      .pointerInput(displayLetters) {
        var lastDraggedLetter: String? = null
        detectDragGestures(
          onDragStart = { offset ->
            if (displayLetters.isEmpty() || size.height <= 0) return@detectDragGestures
            val idx = ((offset.y / size.height) * displayLetters.size)
              .toInt()
              .coerceIn(0, displayLetters.size - 1)
            val letter = displayLetters[idx]
            lastDraggedLetter = letter
            onLetterSelected(letter.first())
            onDragActiveLetter(letter)
          },
          onDrag = { change, _ ->
            change.consume()
            if (displayLetters.isEmpty() || size.height <= 0) return@detectDragGestures
            val idx = ((change.position.y / size.height) * displayLetters.size)
              .toInt()
              .coerceIn(0, displayLetters.size - 1)
            val letter = displayLetters[idx]
            if (letter != lastDraggedLetter) {
              lastDraggedLetter = letter
              onLetterSelected(letter.first())
              onDragActiveLetter(letter)
            }
          },
          onDragEnd = {
            lastDraggedLetter = null
            onDragActiveLetter(null)
          },
          onDragCancel = {
            lastDraggedLetter = null
            onDragActiveLetter(null)
          }
        )
      }
      .testTag("grid_alphabet_rail"),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier.fillMaxHeight(),
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      displayLetters.forEach { letterStr ->
        val letterChar = letterStr.first()
        val isSelected = selectedLetter == letterChar

        Text(
          text = letterStr,
          color = if (isSelected) primaryColor else Color.White.copy(alpha = 0.85f),
          fontSize = 11.sp,
          fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
          fontFamily = FontFamily.Monospace,
          modifier = Modifier
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = { onLetterSelected(letterChar) }
            )
            .padding(vertical = 1.dp)
        )
      }
    }
  }
}
