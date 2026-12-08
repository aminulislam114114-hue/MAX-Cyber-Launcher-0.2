package com.cyberos.nexuslauncher.hud

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.LocalThemeAssets
import com.cyberos.nexuslauncher.ui.theme.ThemedSurface
import com.example.R
import kotlinx.coroutines.delay

/**
 * Top-to-Bottom Pull-Down Search & Apps Overlay for CyberOS Home Screen.
 *
 * Displays:
 * 1. Auto-focused "SEARCH APPLICATIONS" pill bar with Assistant/Voice shortcut.
 * 2. "RECENTLY SEARCHED" card showing previously searched apps.
 * 3. "NEWLY INSTALLED APPS" card showing recently downloaded/installed apps sorted by installTime.
 * 4. Live search results grid + web search fallback when typing.
 */
@Composable
fun PullDownSearchOverlay(
  visible: Boolean,
  apps: List<AppItem>,
  recentlySearchedPackages: List<String>,
  onDismiss: () -> Unit,
  onLaunchApp: (AppItem) -> Unit,
  onRecordSearchedApp: (String) -> Unit,
  onClearRecentlySearched: () -> Unit,
  onVoiceClick: () -> Unit,
  onWebSearch: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  AnimatedVisibility(
    visible = visible,
    enter = slideInVertically(
      initialOffsetY = { -it / 3 },
      animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
    ) + fadeIn(animationSpec = tween(durationMillis = 200)),
    exit = slideOutVertically(
      targetOffsetY = { -it / 3 },
      animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
    ) + fadeOut(animationSpec = tween(durationMillis = 170)),
    modifier = modifier.fillMaxSize()
  ) {
    PullDownSearchContent(
      apps = apps,
      recentlySearchedPackages = recentlySearchedPackages,
      onDismiss = onDismiss,
      onLaunchApp = onLaunchApp,
      onRecordSearchedApp = onRecordSearchedApp,
      onClearRecentlySearched = onClearRecentlySearched,
      onVoiceClick = onVoiceClick,
      onWebSearch = onWebSearch
    )
  }
}

@Composable
private fun PullDownSearchContent(
  apps: List<AppItem>,
  recentlySearchedPackages: List<String>,
  onDismiss: () -> Unit,
  onLaunchApp: (AppItem) -> Unit,
  onRecordSearchedApp: (String) -> Unit,
  onClearRecentlySearched: () -> Unit,
  onVoiceClick: () -> Unit,
  onWebSearch: (String) -> Unit
) {
  val theme = LauncherTheme.colors
  val themeAssets = LocalThemeAssets.current
  val haptic = LocalHapticFeedback.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val focusRequester = remember { FocusRequester() }
  var searchQuery by remember { mutableStateOf("") }

  BackHandler {
    keyboardController?.hide()
    onDismiss()
  }

  LaunchedEffect(Unit) {
    delay(80)
    try {
      focusRequester.requestFocus()
      keyboardController?.show()
    } catch (_: Exception) {}
  }

  val recentlySearchedApps = remember(apps, recentlySearchedPackages) {
    val appsByPkg = apps.associateBy { it.packageName }
    recentlySearchedPackages.mapNotNull { pkg -> appsByPkg[pkg] }.filter { !it.isHidden }
  }

  val newlyInstalledApps = remember(apps) {
    val visibleApps = apps.filter { !it.isHidden }
    val userDownloaded = visibleApps
      .filter { !it.isSystemApp }
      .sortedWith(compareByDescending<AppItem> { it.installTime }.thenBy { it.displayName.lowercase() })
    if (userDownloaded.size >= 5) {
      userDownloaded.take(10)
    } else {
      val remaining = visibleApps
        .filter { it.isSystemApp }
        .sortedWith(compareByDescending<AppItem> { it.installTime }.thenBy { it.displayName.lowercase() })
      (userDownloaded + remaining).take(10)
    }
  }

  val filteredApps = remember(searchQuery, apps) {
    if (searchQuery.isBlank()) {
      emptyList()
    } else {
      apps.filter {
        !it.isHidden && (
          it.displayName.contains(searchQuery, ignoreCase = true) ||
            it.packageName.contains(searchQuery, ignoreCase = true)
          )
      }
    }
  }

  val closeOverlay: () -> Unit = {
    keyboardController?.hide()
    onDismiss()
  }

  val cardBorderColor = Color.White.copy(alpha = 0.72f)
  val cardBackgroundColor = Color(0x9C06090F)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
      .pointerInput(Unit) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
          var totalDx = 0f
          var totalDy = 0f
          var isUpSwipe = false
          val touchSlop = viewConfiguration.touchSlop

          while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
              if (isUpSwipe && totalDy < -touchSlop * 1.5f) {
                closeOverlay()
              }
              break
            }

            totalDx += change.position.x - change.previousPosition.x
            totalDy += change.position.y - change.previousPosition.y
            val absDx = kotlin.math.abs(totalDx)
            val absDy = kotlin.math.abs(totalDy)

            if (!isUpSwipe) {
              if (absDx > touchSlop || absDy > touchSlop) {
                // Swipe upward to dismiss overlay back to Home Screen
                if (totalDy < -touchSlop && absDy > absDx * 1.25f) {
                  isUpSwipe = true
                  change.consume()
                } else {
                  break
                }
              }
            } else {
              change.consume()
              if (totalDy < -(touchSlop * 2.2f).coerceAtLeast(48.dp.toPx())) {
                closeOverlay()
                break
              }
            }
          }
        }
      }
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = closeOverlay
      )
      .testTag("pulldown_search_overlay")
  ) {
    // Soft darkened wallpaper backdrop matching reference aesthetic
    Image(
      painter = painterResource(id = R.drawable.bg_anime_wallpaper),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer(alpha = 0.42f)
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color(0x88030508))
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // 1. Top Rounded Pill Search Bar ("SEARCH APPLICATIONS" + Voice/Assistant Dots / Solo Leveling Logo)
      ThemedSurface(
        bg = themeAssets.searchBarLogo,
        shape = RoundedCornerShape(25.dp),
        borderColor = if (themeAssets.searchBarLogo != null) Color(0xFFB388FF) else Color.White.copy(alpha = 0.85f),
        contentScale = ContentScale.Fit,
        scrimAlpha = 0.12f,
        imageAlpha = if (searchQuery.isEmpty()) 0.92f else 0.15f,
        imageTestTag = "pulldown_search_themed_logo",
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .clip(RoundedCornerShape(25.dp))
          .then(
            if (themeAssets.searchBarLogo == null) {
              Modifier
                .background(Color(0xAE060A10))
                .border(1.1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(25.dp))
            } else Modifier
          )
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {
              focusRequester.requestFocus()
              keyboardController?.show()
            }
          )
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .padding(start = 30.dp),
            contentAlignment = Alignment.Center
          ) {
            BasicTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .testTag("pulldown_search_input"),
              textStyle = TextStyle(
                color = Color.White,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 1.2.sp,
                textAlign = TextAlign.Center
              ),
              cursorBrush = SolidColor(theme.primary),
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
              keyboardActions = KeyboardActions(
                onSearch = {
                  val topMatch = filteredApps.firstOrNull()
                  if (topMatch != null) {
                    onRecordSearchedApp(topMatch.packageName)
                    keyboardController?.hide()
                    onDismiss()
                    onLaunchApp(topMatch)
                  } else if (searchQuery.isNotBlank()) {
                    keyboardController?.hide()
                    onDismiss()
                    onWebSearch(searchQuery)
                  }
                }
              ),
              decorationBox = { innerTextField ->
                Box(
                  modifier = Modifier.fillMaxWidth(),
                  contentAlignment = Alignment.Center
                ) {
                  if (searchQuery.isEmpty() && themeAssets.searchBarLogo == null) {
                    Text(
                      text = "SEARCH APPLICATIONS",
                      color = Color.White.copy(alpha = 0.95f),
                      fontFamily = FontFamily.Monospace,
                      fontWeight = FontWeight.Bold,
                      fontSize = 12.sp,
                      letterSpacing = 1.6.sp,
                      textAlign = TextAlign.Center,
                      maxLines = 1
                    )
                  }
                  innerTextField()
                }
              }
            )
          }

          if (searchQuery.isNotEmpty()) {
            IconButton(
              onClick = { searchQuery = "" },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(40.dp)
                .testTag("pulldown_clear_search_button")
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Clear search",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
              )
            }
          } else {
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(42.dp)
                .clip(CircleShape)
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = ripple(color = theme.primary, bounded = false),
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    keyboardController?.hide()
                    onDismiss()
                    onVoiceClick()
                  }
                )
                .semantics { contentDescription = "Voice Assistant Search" }
                .testTag("pulldown_voice_button"),
              contentAlignment = Alignment.Center
            ) {
              AssistantDotsIcon(
                color = Color.White,
                modifier = Modifier.size(22.dp)
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      if (searchQuery.isBlank()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          // 2. RECENTLY SEARCHED Card
          SectionAppShelfCard(
            title = "RECENTLY SEARCHED",
            apps = recentlySearchedApps,
            cardBackground = cardBackgroundColor,
            cardBorderColor = cardBorderColor,
            emptyHint = "NO RECENT SEARCHES YET — TYPE ABOVE TO SEARCH",
            trailingActionLabel = if (recentlySearchedApps.isNotEmpty()) "CLEAR" else null,
            onTrailingActionClick = onClearRecentlySearched,
            cardBackgroundRes = themeAssets.recentSearchedBg,
            themedBorderColor = Color(0xFF38BDF8),
            themedImageTestTag = "pulldown_recent_themed_bg",
            onAppClick = { app ->
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              onRecordSearchedApp(app.packageName)
              keyboardController?.hide()
              onDismiss()
              onLaunchApp(app)
            },
            modifier = Modifier.testTag("pulldown_recently_searched_card")
          )

          // 3. NEWLY INSTALLED APPS Card
          SectionAppShelfCard(
            title = "NEWLY INSTALLED APPS",
            apps = newlyInstalledApps,
            cardBackground = cardBackgroundColor,
            cardBorderColor = cardBorderColor,
            emptyHint = "NO NEWLY INSTALLED APPS FOUND",
            cardBackgroundRes = themeAssets.newlyInstalledBg,
            themedBorderColor = Color(0xFFFF1744),
            themedImageTestTag = "pulldown_newapps_themed_bg",
            onAppClick = { app ->
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              keyboardController?.hide()
              onDismiss()
              onLaunchApp(app)
            },
            modifier = Modifier.testTag("pulldown_newly_installed_card")
          )
        }
      } else {
        // 4. Live Search Results Card
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .clip(RoundedCornerShape(16.dp))
            .background(cardBackgroundColor)
            .border(1.dp, cardBorderColor, RoundedCornerShape(16.dp))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {}
            )
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag("pulldown_search_results_card")
        ) {
          Text(
            text = "SEARCH RESULTS (${filteredApps.size})",
            color = Color.White,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            letterSpacing = 1.2.sp
          )

          Spacer(modifier = Modifier.height(14.dp))

          if (filteredApps.isNotEmpty()) {
            LazyVerticalGrid(
              columns = GridCells.Fixed(5),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 280.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              items(filteredApps, key = { it.packageName }) { app ->
                AppShelfTile(
                  app = app,
                  accentColor = theme.primary,
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRecordSearchedApp(app.packageName)
                    keyboardController?.hide()
                    onDismiss()
                    onLaunchApp(app)
                  }
                )
              }
            }
          } else {
            Text(
              text = "NO MATCHING APPS FOUND",
              color = Color.White.copy(alpha = 0.65f),
              fontFamily = FontFamily.Monospace,
              fontSize = 11.sp,
              letterSpacing = 1.sp,
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
              textAlign = TextAlign.Center
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(theme.primary.copy(alpha = 0.14f))
              .border(1.dp, theme.primary.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
              .clickable {
                keyboardController?.hide()
                onDismiss()
                onWebSearch(searchQuery)
              }
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = Icons.Default.OpenInBrowser,
              contentDescription = "Search Web",
              tint = theme.primary,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "WEB SEARCH: \"$searchQuery\"",
              color = Color.White,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              letterSpacing = 0.8.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SectionAppShelfCard(
  title: String,
  apps: List<AppItem>,
  cardBackground: Color,
  cardBorderColor: Color,
  emptyHint: String,
  onAppClick: (AppItem) -> Unit,
  modifier: Modifier = Modifier,
  cardBackgroundRes: Int? = null,
  themedBorderColor: Color = Color(0xFF00E5FF),
  themedImageTestTag: String? = null,
  trailingActionLabel: String? = null,
  onTrailingActionClick: (() -> Unit)? = null
) {
  val theme = LauncherTheme.colors

  ThemedSurface(
    bg = cardBackgroundRes,
    shape = RoundedCornerShape(16.dp),
    borderColor = themedBorderColor,
    scrimAlpha = 0.54f,
    imageTestTag = themedImageTestTag,
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .then(
        if (cardBackgroundRes == null) {
          Modifier
            .background(cardBackground)
            .border(1.dp, cardBorderColor, RoundedCornerShape(16.dp))
        } else Modifier
      )
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = {}
      )
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = title,
        color = Color.White,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        letterSpacing = 1.2.sp
      )

      if (trailingActionLabel != null && onTrailingActionClick != null) {
        Text(
          text = trailingActionLabel,
          color = Color.White.copy(alpha = 0.65f),
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          fontSize = 10.sp,
          letterSpacing = 1.sp,
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onTrailingActionClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    if (apps.isEmpty()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = Icons.Default.Search,
          contentDescription = null,
          tint = Color.White.copy(alpha = 0.45f),
          modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = emptyHint,
          color = Color.White.copy(alpha = 0.60f),
          fontFamily = FontFamily.Monospace,
          fontSize = 10.sp,
          letterSpacing = 0.8.sp,
          textAlign = TextAlign.Center
        )
      }
    } else {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val slotWidth: Dp = (maxWidth / 5f).coerceAtLeast(56.dp)
        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = PaddingValues(horizontal = 0.dp),
          horizontalArrangement = Arrangement.Start
        ) {
          items(apps, key = { it.packageName }) { app ->
            AppShelfTile(
              app = app,
              accentColor = theme.primary,
              onClick = { onAppClick(app) },
              modifier = Modifier.width(slotWidth)
            )
          }
        }
      }
    }
  }
  }
}

@Composable
private fun AppShelfTile(
  app: AppItem,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(12.dp))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(color = accentColor),
        onClick = onClick
      )
      .padding(horizontal = 3.dp, vertical = 6.dp)
      .testTag("pulldown_app_tile_${app.packageName}"),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    val bmp = app.bitmapIcon
    if (bmp != null) {
      Image(
        bitmap = bmp,
        contentDescription = app.displayName,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(14.dp))
      )
    } else {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(Color(0xFF101824))
          .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = app.displayName.take(1).uppercase(),
          color = accentColor,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp
        )
      }
    }

    Spacer(modifier = Modifier.height(7.dp))

    Text(
      text = app.displayName.uppercase(),
      color = Color.White,
      fontFamily = FontFamily.Monospace,
      fontWeight = FontWeight.Bold,
      fontSize = 9.sp,
      letterSpacing = 0.4.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth()
    )
  }
}

@Composable
private fun AssistantDotsIcon(
  color: Color,
  modifier: Modifier = Modifier
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    // Large primary circle on upper-left
    drawCircle(
      color = color,
      radius = w * 0.23f,
      center = Offset(w * 0.34f, h * 0.42f)
    )
    // Medium circle bottom-right
    drawCircle(
      color = color,
      radius = w * 0.12f,
      center = Offset(w * 0.67f, h * 0.72f)
    )
    // Small circle mid-right
    drawCircle(
      color = color,
      radius = w * 0.085f,
      center = Offset(w * 0.67f, h * 0.46f)
    )
    // Tiny accent dot top-right
    drawCircle(
      color = color,
      radius = w * 0.05f,
      center = Offset(w * 0.84f, h * 0.34f)
    )
  }
}
