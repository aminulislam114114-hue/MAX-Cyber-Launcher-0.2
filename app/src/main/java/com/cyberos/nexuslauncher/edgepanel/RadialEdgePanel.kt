package com.cyberos.nexuslauncher.edgepanel

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.cyberos.nexuslauncher.ui.LauncherCustomizationPanel
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.home.MaxHomeController
import com.cyberos.nexuslauncher.hud.CurvedRadialArcLauncher
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import kotlinx.coroutines.launch

/**
 * Slide-accessible Curved Radial Arc Launcher Panel.
 *
 * Requirements:
 * 1. Not the default Home Screen — Home Screen with OrbitRing is the default.
 * 2. Swiping right-to-left from Home Screen opens this Radial Arc Panel with smooth slide-in animation.
 * 3. Left-to-right swipe or Back gesture/button smoothly closes it and returns to Home Screen.
 * 4. Displays the redesigned layout matching Reference Image 2:
 *    - Left wide curved radial panel with cyan glowing border
 *    - Circular Search Hub button surrounded by cyan crescent ring
 *    - Radial Controls (Expand, Active letter, Search, Recents, A-Z Sort)
 *    - Installed apps in diagonal/orbital arrangement flowing across towards the right
 *    - Right-side vertical Alphabetical Index Rail (. A B C ... Z)
 * 5. Full in-panel app search, alphabetical navigation, and app launch.
 */
@Composable
fun RadialEdgePanel(
  config: EdgePanelConfig,
  repository: EdgePanelRepository,
  installedApps: List<AppItem>,
  isExternalOpenRequested: Boolean = false,
  onRequestClose: () -> Unit = {},
  onOpenRequest: () -> Unit = {},
  onOpenHomeSearch: () -> Unit = {},
  onLaunchApp: (AppItem) -> Unit,
  onOpenAIChat: () -> Unit,
  onOpenGameBooster: () -> Unit,
  onOpenAssistiveTouch: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
  settingsViewModel: com.cyberos.nexuslauncher.settings.SettingsViewModel? = null,
  maxHome: MaxHomeController? = null
) {
  if (!config.enabled) return

  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val feedbackManager = remember { EdgePanelFeedbackManager(context) }

  val vmIconSize by (settingsViewModel?.iconSizeDp ?: remember { kotlinx.coroutines.flow.MutableStateFlow(config.iconSizeDp) }).collectAsState()
  val vmTextSize by (settingsViewModel?.textSizeSp ?: remember { kotlinx.coroutines.flow.MutableStateFlow(config.textSizeSp) }).collectAsState()
  val vmShowLabels by (settingsViewModel?.showAppLabels ?: remember { kotlinx.coroutines.flow.MutableStateFlow(config.showAppNamesOnArc) }).collectAsState()
  val vmLayoutMode by (settingsViewModel?.currentLayout ?: remember { kotlinx.coroutines.flow.MutableStateFlow(config.launcherLayoutMode) }).collectAsState()

  val recentAppsList by repository.recentApps.collectAsState()

  val panelAnim = remember { Animatable(0f) }
  val panelProgress = panelAnim.value

  val isOpen by remember { derivedStateOf { panelAnim.value > 0.02f } }

  // Sync external open request
  LaunchedEffect(isExternalOpenRequested) {
    if (isExternalOpenRequested && !isOpen) {
      feedbackManager.playSound(EdgePanelFeedbackManager.SoundType.PANEL_OPEN, config, scope)
      feedbackManager.performHaptic(EdgePanelFeedbackManager.HapticType.PANEL_OPENED, config, haptic)
      panelAnim.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
    } else if (!isExternalOpenRequested && isOpen) {
      panelAnim.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
    }
  }

  val closePanel: () -> Unit = {
    feedbackManager.playSound(EdgePanelFeedbackManager.SoundType.PANEL_CLOSE, config, scope)
    onRequestClose()
    scope.launch {
      panelAnim.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
    }
  }

  var isCustomizationPanelOpen by remember { mutableStateOf(false) }
  var isSearchOverlayOpen by remember { mutableStateOf(false) }

  // Handle Android Back key / gesture
  BackHandler(enabled = isOpen) {
    if (isCustomizationPanelOpen) {
      isCustomizationPanelOpen = false
    } else if (isSearchOverlayOpen) {
      isSearchOverlayOpen = false
    } else {
      closePanel()
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val screenWidthPx = constraints.maxWidth.toFloat()
    val primaryCyan = config.theme.primaryColor

    // Open Radial Arc Panel Layer (Slides in smoothly from right to left, pure opaque black surface)
    if (isOpen) {
      val dragActive by rememberUpdatedState(maxHome?.drag?.active == true)
      Box(
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer {
            translationX = (1f - panelProgress) * screenWidthPx
          }
          .background(Color(0xFF000000))
          .pointerInput(Unit) {
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
              // Allow swiping from anywhere across the screen, except when touching the far-right alphabet scrubber rail (~44dp)
              if (down.position.x > screenWidthPx - 44.dp.toPx() || dragActive) return@awaitEachGesture

              var totalDx = 0f
              var totalDy = 0f
              var isHorizontalSwipe = false
              val touchSlop = viewConfiguration.touchSlop

              while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (dragActive) break
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                  if (isHorizontalSwipe && totalDx > touchSlop * 1.5f) {
                    closePanel()
                  }
                  break
                }

                val dx = change.position.x - change.previousPosition.x
                val dy = change.position.y - change.previousPosition.y
                totalDx += dx
                totalDy += dy

                val absDx = kotlin.math.abs(totalDx)
                val absDy = kotlin.math.abs(totalDy)

                if (!isHorizontalSwipe) {
                  if (absDx > touchSlop || absDy > touchSlop) {
                    // Left-to-right swipe: swiping towards the right to return to Home Screen
                    if (totalDx > touchSlop && absDx > absDy * 1.2f) {
                      isHorizontalSwipe = true
                      change.consume()
                    } else {
                      // Vertical scroll or leftward drag; yield to child controls/draggables
                      break
                    }
                  }
                } else {
                  change.consume()
                  if (totalDx > (touchSlop * 2.2f).coerceAtLeast(44.dp.toPx())) {
                    closePanel()
                    break
                  }
                }
              }
            }
          }
          .testTag("curved_radial_arc_sliding_panel")
      ) {
        // Redesigned Curved Radial Arc Launcher matching Target Reference Image 2
        CurvedRadialArcLauncher(
          apps = installedApps,
          recentPackages = recentAppsList,
          accentColor = primaryCyan,
          showAppLabels = vmShowLabels,
          onToggleShowAppLabels = {
            settingsViewModel?.toggleAppLabels() ?: repository.updateConfig { it.copy(showAppNamesOnArc = !it.showAppNamesOnArc) }
          },
          iconSizeDp = vmIconSize,
          textSizeSp = vmTextSize,
          onOpenCustomizationPanel = {
            isCustomizationPanelOpen = !isCustomizationPanelOpen
          },
          onClose = closePanel,
          onLaunchApp = { app, _ ->
            feedbackManager.playSound(EdgePanelFeedbackManager.SoundType.APP_LAUNCH, config, scope)
            feedbackManager.performHaptic(EdgePanelFeedbackManager.HapticType.APP_LAUNCH, config, haptic)
            repository.recordAppLaunch(app.packageName)
            closePanel()
            onLaunchApp(app)
          },
          onOpenSearch = {
            isSearchOverlayOpen = true
          },
          onOpenVoice = onOpenAIChat,
          onOpenAssistiveTouch = onOpenAssistiveTouch,
          onOpenGameBooster = onOpenGameBooster,
          onOpenSettings = onOpenSettings,
          onToggleFavorite = { pkg ->
            repository.togglePinApp(pkg)
          },
          hapticEnabled = config.hapticEnabled,
          soundEnabled = config.soundEnabled,
          railStyle = config.alphabetRailStyle,
          maxHome = maxHome
        )

        // Reference Image 2: Full Screen Customization Panel at bottom of Arc Panel
        AnimatedVisibility(
          visible = isCustomizationPanelOpen,
          enter = slideInVertically { it } + fadeIn(),
          exit = slideOutVertically { it } + fadeOut(),
          modifier = Modifier.align(Alignment.BottomCenter)
        ) {
          LauncherCustomizationPanel(
            iconSizeDp = vmIconSize,
            textSizeSp = vmTextSize,
            currentLayout = vmLayoutMode,
            onIconSizeChange = { newSize ->
              settingsViewModel?.setIconSize(newSize) ?: repository.updateConfig { it.copy(iconSizeDp = newSize) }
            },
            onTextSizeChange = { newTextSize ->
              settingsViewModel?.setTextSize(newTextSize) ?: repository.updateConfig { it.copy(textSizeSp = newTextSize) }
            },
            onSelectArcLayout = {
              isCustomizationPanelOpen = false
              settingsViewModel?.selectOrbitLayout() ?: repository.updateConfig { it.copy(launcherLayoutMode = LauncherLayoutMode.ORBIT_RING) }
            },
            onSelectGridLayout = {
              isCustomizationPanelOpen = false
              settingsViewModel?.selectGridLayout() ?: repository.updateConfig { it.copy(launcherLayoutMode = LauncherLayoutMode.GRID) }
              closePanel()
            },
            accentColor = primaryCyan
          )
        }

        // In-Panel App Search Overlay
        if (isSearchOverlayOpen) {
          InPanelAppSearchOverlay(
            installedApps = installedApps,
            pinnedPackages = config.pinnedPackageNames,
            recentPackages = recentAppsList,
            theme = config.theme,
            onClose = { isSearchOverlayOpen = false },
            onLaunchApp = { app ->
              isSearchOverlayOpen = false
              feedbackManager.playSound(EdgePanelFeedbackManager.SoundType.APP_LAUNCH, config, scope)
              feedbackManager.performHaptic(EdgePanelFeedbackManager.HapticType.APP_LAUNCH, config, haptic)
              repository.recordAppLaunch(app.packageName)
              repository.recordSearchedApp(app.packageName)
              closePanel()
              onLaunchApp(app)
            },
            onTogglePin = { pkg ->
              repository.togglePinApp(pkg)
            }
          )
        }
      }
    } else {
      // Right-edge touch & swipe listener when panel is closed
      Box(
        modifier = Modifier
          .align(Alignment.CenterEnd)
          .width(28.dp)
          .fillMaxHeight()
          .pointerInput(onOpenRequest) {
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false)
              var totalDx = 0f
              var totalDy = 0f
              var isHorizontalSwipe = false
              val touchSlop = viewConfiguration.touchSlop

              while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break

                val dx = change.position.x - change.previousPosition.x
                val dy = change.position.y - change.previousPosition.y
                totalDx += dx
                totalDy += dy

                if (!isHorizontalSwipe) {
                  val absDx = kotlin.math.abs(totalDx)
                  val absDy = kotlin.math.abs(totalDy)
                  if (absDx > touchSlop || absDy > touchSlop) {
                    if (totalDx < -touchSlop && absDx > absDy * 1.2f) {
                      isHorizontalSwipe = true
                      change.consume()
                    } else {
                      break
                    }
                  }
                } else {
                  change.consume()
                }
              }

              if (isHorizontalSwipe && totalDx < -touchSlop * 1.5f) {
                onOpenRequest()
              }
            }
          }
      )
    }
  }
}

/**
 * Rapid In-Panel App Search with real-time filtering, pin/unpin favorites, and quick launch.
 */
@Composable
private fun InPanelAppSearchOverlay(
  installedApps: List<AppItem>,
  pinnedPackages: List<String>,
  recentPackages: List<String>,
  theme: EdgePanelTheme,
  onClose: () -> Unit,
  onLaunchApp: (AppItem) -> Unit,
  onTogglePin: (String) -> Unit
) {
  var query by remember { mutableStateOf("") }

  val filteredApps = remember(query, installedApps, pinnedPackages, recentPackages) {
    if (query.isBlank()) {
      val pinned = pinnedPackages.mapNotNull { pkg -> installedApps.find { it.packageName == pkg } }
      val recents = recentPackages.mapNotNull { pkg -> installedApps.find { it.packageName == pkg && !pinnedPackages.contains(pkg) } }
      val others = installedApps.filterNot { pinnedPackages.contains(it.packageName) || recentPackages.contains(it.packageName) }
      pinned + recents + others
    } else {
      installedApps.filter {
        it.displayName.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(CyberBlack.copy(alpha = 0.94f))
      .padding(horizontal = 20.dp, vertical = 32.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .fillMaxHeight(0.85f)
        .clip(RoundedCornerShape(18.dp))
        .background(Color(0xFF0F172A))
        .border(1.5.dp, theme.primaryColor, RoundedCornerShape(18.dp))
        .padding(16.dp)
    ) {
      // Header with Search Field and Close
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = theme.primaryColor,
            modifier = Modifier.size(22.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          BasicTextField(
            value = query,
            onValueChange = { query = it },
            textStyle = TextStyle(
              color = Color.White,
              fontSize = 16.sp,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.SemiBold
            ),
            cursorBrush = SolidColor(theme.primaryColor),
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("in_panel_search_input"),
            decorationBox = { innerTextField ->
              if (query.isEmpty()) {
                Text(
                  text = "Search installed apps...",
                  color = Color.Gray,
                  fontSize = 15.sp,
                  fontFamily = FontFamily.Monospace
                )
              }
              innerTextField()
            }
          )
        }

        IconButton(
          onClick = onClose,
          modifier = Modifier.size(36.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close Search",
            tint = Color.LightGray
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = if (query.isBlank()) "PINNED & RECENT APPS (${filteredApps.size})" else "SEARCH RESULTS (${filteredApps.size})",
        color = theme.primaryColor,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
      )

      Spacer(modifier = Modifier.height(8.dp))

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        items(filteredApps, key = { it.packageName }) { app ->
          val isPinned = pinnedPackages.contains(app.packageName)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xFF1E293B).copy(alpha = 0.60f))
              .border(0.8.dp, if (isPinned) theme.primaryColor else Color.Transparent, RoundedCornerShape(10.dp))
              .clickable { onLaunchApp(app) }
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              val bitmap = app.bitmapIcon
              if (bitmap != null) {
                Image(
                  bitmap = bitmap,
                  contentDescription = app.displayName,
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                )
              } else {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(theme.primaryColor.copy(alpha = 0.25f)),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = app.displayName.take(1).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                  )
                }
              }

              Spacer(modifier = Modifier.width(12.dp))

              Column {
                Text(
                  text = app.displayName,
                  color = Color.White,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = app.packageName,
                  color = Color.Gray,
                  fontSize = 10.sp,
                  fontFamily = FontFamily.Monospace,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }

            IconButton(
              onClick = { onTogglePin(app.packageName) },
              modifier = Modifier.size(32.dp)
            ) {
              Icon(
                imageVector = if (isPinned) Icons.Default.Star else Icons.Default.StarBorder,
                contentDescription = if (isPinned) "Unpin" else "Pin",
                tint = if (isPinned) theme.accentColor else Color.Gray,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }
    }
  }
}
