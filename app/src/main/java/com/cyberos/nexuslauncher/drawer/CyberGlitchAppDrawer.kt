package com.cyberos.nexuslauncher.drawer

import androidx.activity.compose.BackHandler
import java.util.Locale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.AlertRed
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.LocalThemeAssets
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.CyberDarkSurface
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import com.cyberos.nexuslauncher.ui.theme.TextTertiary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Slide-out CyberOS Glitch App Drawer.
 * Features:
 * - Animated slide-out presentation with swipe-to-dismiss and Android BackHandler.
 * - Dynamic RGB chromatic aberration glitch effect (Cyan & Magenta channel offset splits).
 * - Real-time CRT scanlines and randomized digital horizontal slice tearing.
 * - Strict monospaced typography (FontFamily.Monospace) for terminal-aesthetic telemetry.
 * - High-contrast OLED CyberOS color palette: CyberBlack, NeonCyan, MatrixGreen, NeonMagenta.
 * - Switchable Matrix Terminal List View vs Tactical Cyber Grid View.
 * - App launch coordinate tracking for seamless cyber launch animations.
 */
@Composable
fun SlideOutCyberGlitchDrawer(
  visible: Boolean,
  onDismiss: () -> Unit,
  apps: List<AppItem>,
  onLaunchApp: (AppItem) -> Unit,
  onToggleFavorite: (AppItem) -> Unit,
  onRenameApp: (String, String) -> Unit,
  onSetCategory: (String, AppCategory) -> Unit,
  modifier: Modifier = Modifier,
  onLaunchAppWithPosition: ((AppItem, Offset?) -> Unit)? = null
) {
  if (visible) {
    BackHandler { onDismiss() }
  }

  AnimatedVisibility(
    visible = visible,
    enter = slideInHorizontally(
      initialOffsetX = { -it },
      animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)
    ) + fadeIn(animationSpec = tween(300)),
    exit = slideOutHorizontally(
      targetOffsetX = { -it },
      animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
    ) + fadeOut(animationSpec = tween(250)),
    modifier = modifier.fillMaxSize()
  ) {
    CyberGlitchAppDrawer(
      apps = apps,
      onCloseDrawer = onDismiss,
      onLaunchApp = onLaunchApp,
      onToggleFavorite = onToggleFavorite,
      onRenameApp = onRenameApp,
      onSetCategory = onSetCategory,
      onLaunchAppWithPosition = onLaunchAppWithPosition,
      modifier = Modifier.fillMaxSize()
    )
  }
}

/**
 * Fullscreen or embedded CyberOS Glitch App Drawer.
 */
@Composable
fun CyberGlitchAppDrawer(
  apps: List<AppItem>,
  onCloseDrawer: () -> Unit,
  onLaunchApp: (AppItem) -> Unit,
  onToggleFavorite: (AppItem) -> Unit,
  onRenameApp: (String, String) -> Unit,
  onSetCategory: (String, AppCategory) -> Unit,
  modifier: Modifier = Modifier,
  onSwitchStyle: (() -> Unit)? = null,
  onLaunchAppWithPosition: ((AppItem, Offset?) -> Unit)? = null,
  onOpenMaxActions: ((AppItem) -> Unit)? = null
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
  var isGridView by remember { mutableStateOf(false) }

  // Context & dialog states
  var contextMenuApp by remember { mutableStateOf<AppItem?>(null) }
  var renameDialogApp by remember { mutableStateOf<AppItem?>(null) }
  var categoryDialogApp by remember { mutableStateOf<AppItem?>(null) }

  // Glitch Effect Engine
  var isGlitching by remember { mutableStateOf(false) }
  var glitchIntensity by remember { mutableFloatStateOf(0f) }
  var glitchOffsetPx by remember { mutableFloatStateOf(0f) }
  var glitchSliceCount by remember { mutableIntStateOf(0) }
  var manualGlitchTrigger by remember { mutableIntStateOf(0) }

  // Periodic and reactive glitch burst loop
  LaunchedEffect(manualGlitchTrigger) {
    while (true) {
      val nextWait = Random.nextLong(2800L, 5200L)
      delay(nextWait)

      // Burst of glitch frames
      val burstFrames = Random.nextInt(2, 5)
      for (i in 0 until burstFrames) {
        isGlitching = true
        glitchIntensity = Random.nextFloat() * 0.9f + 0.1f
        glitchOffsetPx = (Random.nextFloat() * 10f - 5f)
        glitchSliceCount = Random.nextInt(1, 4)
        delay(Random.nextLong(40L, 90L))

        // Quick return
        isGlitching = false
        glitchIntensity = 0f
        glitchOffsetPx = 0f
        delay(Random.nextLong(30L, 70L))
      }
    }
  }

  // Trigger brief glitch upon searching
  LaunchedEffect(searchQuery) {
    if (searchQuery.isNotEmpty()) {
      isGlitching = true
      glitchIntensity = 0.6f
      glitchOffsetPx = 4f
      delay(90L)
      isGlitching = false
      glitchIntensity = 0f
      glitchOffsetPx = 0f
    }
  }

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

  // Swipe gesture for slide-out dismissal
  var dragOffsetX by remember { mutableFloatStateOf(0f) }
  val drawerBg = LocalThemeAssets.current.drawerBackground

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(if (drawerBg != null) Color.Black else CyberBlack)
      .pointerInput(Unit) {
        detectHorizontalDragGestures(
          onDragEnd = {
            if (dragOffsetX < -120f) {
              onCloseDrawer()
            }
            dragOffsetX = 0f
          },
          onDragCancel = { dragOffsetX = 0f },
          onHorizontalDrag = { _, dragAmount ->
            if (dragAmount < 0) {
              dragOffsetX += dragAmount
            }
          }
        )
      }
      .drawWithContent {
        drawContent()

        // Digital horizontal scanlines
        val scanlineSpacing = 6.dp.toPx()
        val numLines = (size.height / scanlineSpacing).toInt()
        for (i in 0 until numLines) {
          val y = i * scanlineSpacing
          drawLine(
            color = Color(0x0F00F0FF),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f
          )
        }

        // Active glitch digital tearing slices
        if (isGlitching && glitchSliceCount > 0) {
          for (s in 0 until glitchSliceCount) {
            val sliceY = Random.nextFloat() * size.height
            val sliceHeight = Random.nextFloat() * 24.dp.toPx() + 6.dp.toPx()
            val sliceColor = if (Random.nextBoolean()) NeonCyan.copy(alpha = 0.25f) else NeonMagenta.copy(alpha = 0.25f)

            drawRect(
              color = sliceColor,
              topLeft = Offset(0f, sliceY),
              size = Size(size.width, sliceHeight)
            )

            drawLine(
              color = if (Random.nextBoolean()) NeonCyan else NeonMagenta,
              start = Offset(0f, sliceY),
              end = Offset(size.width, sliceY),
              strokeWidth = 2f
            )
          }
        }
      }
  ) {
    if (drawerBg != null) {
      Image(
        painter = painterResource(id = drawerBg),
        contentDescription = null,
        modifier = Modifier
          .fillMaxSize()
          .testTag("drawer_themed_bg"),
        contentScale = ContentScale.Crop
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = 0.45f))
      )
    }
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
      // 1. Top Cyber Telemetry & Slide Collapse Bar
      CyberDrawerTopBar(
        onClose = onCloseDrawer,
        isGlitching = isGlitching,
        totalApps = apps.size,
        filteredCount = filteredApps.size,
        isGridView = isGridView,
        onToggleLayout = { isGridView = !isGridView },
        onTriggerGlitch = { manualGlitchTrigger++ },
        onSwitchStyle = onSwitchStyle
      )

      Spacer(modifier = Modifier.height(8.dp))

      // 2. High-Contrast Monospaced Terminal Search Field
      CyberGlitchSearchBar(
        query = searchQuery,
        onQueryChange = { searchQuery = it },
        isGlitching = isGlitching,
        modifier = Modifier.fillMaxWidth()
      )

      Spacer(modifier = Modifier.height(8.dp))

      // 3. Monospaced Category Filter Strip
      CyberCategoryStrip(
        categories = AppCategory.values().toList(),
        selectedCategory = selectedCategory,
        onSelectCategory = {
          selectedCategory = it
          manualGlitchTrigger++
        },
        apps = apps,
        isGlitching = isGlitching
      )

      Spacer(modifier = Modifier.height(8.dp))

      // 4. Apps Content Area (List View vs Grid View)
      Box(modifier = Modifier.weight(1f)) {
        if (filteredApps.isEmpty()) {
          CyberEmptyState(query = searchQuery)
        } else if (isGridView) {
          CyberGlitchGrid(
            apps = filteredApps,
            isGlitching = isGlitching,
            glitchOffsetPx = glitchOffsetPx,
            onLaunchApp = onLaunchApp,
            onLongClickApp = { contextMenuApp = it },
            onLaunchAppWithPosition = onLaunchAppWithPosition
          )
        } else {
          CyberGlitchList(
            apps = filteredApps,
            isGlitching = isGlitching,
            glitchOffsetPx = glitchOffsetPx,
            onLaunchApp = onLaunchApp,
            onLongClickApp = { contextMenuApp = it },
            onToggleFavorite = onToggleFavorite,
            onLaunchAppWithPosition = onLaunchAppWithPosition
          )
        }
      }

      // 5. Bottom System Status Bar
      CyberDrawerFooter(
        appCount = filteredApps.size,
        isGlitching = isGlitching
      )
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

    // Rename Dialog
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

    // Category Dialog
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

/**
 * Top Telemetry Bar with Slide-out collapse button and diagnostics.
 */
@Composable
private fun CyberDrawerTopBar(
  onClose: () -> Unit,
  isGlitching: Boolean,
  totalApps: Int,
  filteredCount: Int,
  isGridView: Boolean,
  onToggleLayout: () -> Unit,
  onTriggerGlitch: () -> Unit,
  onSwitchStyle: (() -> Unit)? = null
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
      .background(CyberCardSurface.copy(alpha = 0.85f))
      .border(1.dp, if (isGlitching) NeonMagenta else NeonCyan, CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp))
      .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    // Left: Slide-out dismiss button
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier
          .clip(CutCornerShape(4.dp))
          .background(CyberBlack)
          .border(1.dp, NeonCyan, CutCornerShape(4.dp))
          .clickable(onClick = onClose)
          .padding(horizontal = 8.dp, vertical = 6.dp)
          .testTag("drawer_slide_close_button")
          .semantics { contentDescription = "Slide close app drawer" },
        contentAlignment = Alignment.Center
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = null,
            tint = NeonCyan,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "SLIDE_RET",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = NeonCyan
          )
        }
      }

      Spacer(modifier = Modifier.width(10.dp))

      Column {
        GlitchMonospaceText(
          text = "SYS://APP_REGISTRY",
          isGlitching = isGlitching,
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          baseColor = TextPrimary
        )
        Text(
          text = "PKTS: $filteredCount/$totalApps // MEM_OK",
          fontFamily = FontFamily.Monospace,
          fontSize = 9.sp,
          color = MatrixGreen
        )
      }
    }

    // Right: View mode toggle, style switch & Glitch Trigger
    Row(verticalAlignment = Alignment.CenterVertically) {
      if (onSwitchStyle != null) {
        Box(
          modifier = Modifier
            .clip(CutCornerShape(4.dp))
            .background(CyberDarkSurface)
            .border(1.dp, ElectricBlue, CutCornerShape(4.dp))
            .clickable(onClick = onSwitchStyle)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("drawer_switch_style_button")
            .semantics { contentDescription = "Switch to classic drawer styles" }
        ) {
          Text(
            text = "CLASSIC",
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = ElectricBlue
          )
        }
        Spacer(modifier = Modifier.width(4.dp))
      }

      IconButton(
        onClick = onTriggerGlitch,
        modifier = Modifier
          .size(36.dp)
          .testTag("drawer_glitch_trigger_button")
          .semantics { contentDescription = "Trigger glitch burst" }
      ) {
        Icon(
          imageVector = Icons.Default.Refresh,
          contentDescription = null,
          tint = if (isGlitching) NeonMagenta else NeonCyan,
          modifier = Modifier.size(18.dp)
        )
      }

      IconButton(
        onClick = onToggleLayout,
        modifier = Modifier
          .size(36.dp)
          .testTag("drawer_layout_toggle_button")
          .semantics { contentDescription = if (isGridView) "Switch to List View" else "Switch to Grid View" }
      ) {
        Icon(
          imageVector = if (isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
          contentDescription = null,
          tint = if (isGridView) MatrixGreen else NeonCyan,
          modifier = Modifier.size(18.dp)
        )
      }
    }
  }
}

/**
 * Terminal-styled high-contrast search bar with glowing cursor and brackets.
 */
@Composable
private fun CyberGlitchSearchBar(
  query: String,
  onQueryChange: (String) -> Unit,
  isGlitching: Boolean,
  modifier: Modifier = Modifier
) {
  val infiniteTransition = rememberInfiniteTransition(label = "cursor_blink")
  val cursorAlpha by infiniteTransition.animateFloat(
    initialValue = 1f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 500, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "cursor_alpha"
  )

  Box(
    modifier = modifier
      .clip(CutCornerShape(4.dp))
      .background(CyberDarkSurface)
      .border(
        width = 1.dp,
        color = if (isGlitching) NeonMagenta else NeonCyan,
        shape = CutCornerShape(4.dp)
      )
      .padding(horizontal = 10.dp, vertical = 8.dp)
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth()
    ) {
      Text(
        text = "SYS://QUERY>",
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        color = if (isGlitching) NeonMagenta else NeonCyan
      )

      Spacer(modifier = Modifier.width(6.dp))

      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
        BasicTextField(
          value = query,
          onValueChange = onQueryChange,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("drawer_search_input"),
          textStyle = TextStyle(
            color = Color.White,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
          ),
          cursorBrush = SolidColor(NeonCyan),
          singleLine = true,
          decorationBox = { innerTextField ->
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (query.isEmpty()) {
                Text(
                  text = "INPUT_IDENTIFIER...",
                  fontFamily = FontFamily.Monospace,
                  fontSize = 12.sp,
                  color = TextTertiary
                )
              }
              innerTextField()
              if (query.isNotEmpty()) {
                Text(
                  text = "█",
                  fontFamily = FontFamily.Monospace,
                  fontSize = 12.sp,
                  color = NeonCyan.copy(alpha = cursorAlpha)
                )
              }
            }
          }
        )
      }

      if (query.isNotEmpty()) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(AlertRed.copy(alpha = 0.2f))
            .border(1.dp, AlertRed, RoundedCornerShape(4.dp))
            .clickable { onQueryChange("") }
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .testTag("drawer_search_clear_button")
        ) {
          Text(
            text = "CLR",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = AlertRed
          )
        }
      }
    }
  }
}

/**
 * Monospaced Category Filter Strip.
 */
@Composable
private fun CyberCategoryStrip(
  categories: List<AppCategory>,
  selectedCategory: AppCategory,
  onSelectCategory: (AppCategory) -> Unit,
  apps: List<AppItem>,
  isGlitching: Boolean
) {
  LazyRow(
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    modifier = Modifier.fillMaxWidth()
  ) {
    itemsIndexed(categories) { index, category ->
      val isSelected = category == selectedCategory
      val count = when (category) {
        AppCategory.ALL -> apps.size
        AppCategory.FAVORITES -> apps.count { it.isFavorite }
        else -> apps.count { it.category == category }
      }

      val indexTag = String.format(Locale.US, "%02d", index)
      val label = "[$indexTag:${category.id.take(4).uppercase()}]"

      Box(
        modifier = Modifier
          .clip(CutCornerShape(4.dp))
          .background(
            if (isSelected) NeonCyan.copy(alpha = 0.2f) else CyberDarkSurface
          )
          .border(
            width = 1.dp,
            color = when {
              isSelected && isGlitching -> NeonMagenta
              isSelected -> NeonCyan
              else -> CyberCardBorder
            },
            shape = CutCornerShape(4.dp)
          )
          .clickable { onSelectCategory(category) }
          .padding(horizontal = 8.dp, vertical = 5.dp)
          .testTag("category_chip_${category.id}"),
        contentAlignment = Alignment.Center
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) NeonCyan else TextSecondary
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "$count",
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) MatrixGreen else TextTertiary
          )
        }
      }
    }
  }
}

/**
 * High-contrast Matrix Terminal List View.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CyberGlitchList(
  apps: List<AppItem>,
  isGlitching: Boolean,
  glitchOffsetPx: Float,
  onLaunchApp: (AppItem) -> Unit,
  onLongClickApp: (AppItem) -> Unit,
  onToggleFavorite: (AppItem) -> Unit,
  onLaunchAppWithPosition: ((AppItem, Offset?) -> Unit)?
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(6.dp),
    contentPadding = PaddingValues(vertical = 4.dp)
  ) {
    itemsIndexed(apps, key = { _, item -> item.packageName }) { index, app ->
      var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
      val hexIndex = String.format(Locale.US, "0x%02X", index)

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .onGloballyPositioned { itemCoords = it }
          .clip(CutCornerShape(4.dp))
          .background(CyberDarkSurface.copy(alpha = 0.9f))
          .border(
            width = 1.dp,
            color = if (app.isFavorite) NeonMagenta.copy(alpha = 0.8f) else CyberCardBorder,
            shape = CutCornerShape(4.dp)
          )
          .combinedClickable(
            onClick = {
              val center = itemCoords?.takeIf { it.isAttached }?.let { coords ->
                coords.localToRoot(Offset(coords.size.width / 2f, coords.size.height / 2f))
              }
              if (onLaunchAppWithPosition != null) {
                onLaunchAppWithPosition(app, center)
              } else {
                onLaunchApp(app)
              }
            },
            onLongClick = { onLongClickApp(app) }
          )
          .padding(horizontal = 10.dp, vertical = 8.dp)
          .testTag("app_item_${app.packageName}"),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Hex Index
        Text(
          text = hexIndex,
          fontFamily = FontFamily.Monospace,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = MatrixGreen
        )

        Spacer(modifier = Modifier.width(10.dp))

        // App Icon inside Cyber bracket
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CutCornerShape(4.dp))
            .background(CyberBlack)
            .border(1.dp, if (app.isFavorite) NeonMagenta else NeonCyan.copy(alpha = 0.6f), CutCornerShape(4.dp)),
          contentAlignment = Alignment.Center
        ) {
          if (app.bitmapIcon != null) {
            Image(
              bitmap = app.bitmapIcon,
              contentDescription = app.displayName,
              modifier = Modifier.size(30.dp)
            )
          } else {
            Text(
              text = app.displayName.take(1).uppercase(),
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
              color = NeonCyan
            )
          }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // App Name and package telemetry
        Column(modifier = Modifier.weight(1f)) {
          GlitchMonospaceText(
            text = app.displayName.uppercase(),
            isGlitching = isGlitching,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            baseColor = Color.White
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "PKG://${app.packageName.takeLast(28)}",
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        // Category & Favorite Badge
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = "[${app.category.id.take(3).uppercase()}]",
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = ElectricBlue
          )

          IconButton(
            onClick = { onToggleFavorite(app) },
            modifier = Modifier.size(36.dp)
          ) {
            Icon(
              imageVector = if (app.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
              contentDescription = "Toggle favorite",
              tint = if (app.isFavorite) NeonMagenta else TextTertiary,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      }
    }
  }
}

/**
 * Tactical Cyber Grid View.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CyberGlitchGrid(
  apps: List<AppItem>,
  isGlitching: Boolean,
  glitchOffsetPx: Float,
  onLaunchApp: (AppItem) -> Unit,
  onLongClickApp: (AppItem) -> Unit,
  onLaunchAppWithPosition: ((AppItem, Offset?) -> Unit)?
) {
  LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 78.dp),
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 4.dp)
  ) {
    itemsIndexed(apps, key = { _, item -> item.packageName }) { index, app ->
      var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
      val hexIndex = String.format(Locale.US, "%02X", index)

      Column(
        modifier = Modifier
          .onGloballyPositioned { itemCoords = it }
          .clip(CutCornerShape(6.dp))
          .background(CyberDarkSurface.copy(alpha = 0.85f))
          .border(
            width = 1.dp,
            color = if (app.isFavorite) NeonMagenta else NeonCyan.copy(alpha = 0.5f),
            shape = CutCornerShape(6.dp)
          )
          .combinedClickable(
            onClick = {
              val center = itemCoords?.takeIf { it.isAttached }?.let { coords ->
                coords.localToRoot(Offset(coords.size.width / 2f, coords.size.height / 2f))
              }
              if (onLaunchAppWithPosition != null) {
                onLaunchAppWithPosition(app, center)
              } else {
                onLaunchApp(app)
              }
            },
            onLongClick = { onLongClickApp(app) }
          )
          .padding(8.dp)
          .testTag("app_grid_item_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // Hex index badge
        Text(
          text = "#$hexIndex",
          fontFamily = FontFamily.Monospace,
          fontSize = 8.sp,
          color = MatrixGreen,
          textAlign = TextAlign.Start,
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(4.dp))

        // App Icon
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CutCornerShape(6.dp))
            .background(CyberBlack)
            .border(1.dp, if (app.isFavorite) NeonMagenta else CyberCardBorder, CutCornerShape(6.dp)),
          contentAlignment = Alignment.Center
        ) {
          if (app.bitmapIcon != null) {
            Image(
              bitmap = app.bitmapIcon,
              contentDescription = app.displayName,
              modifier = Modifier.size(34.dp)
            )
          } else {
            Text(
              text = app.displayName.take(1).uppercase(),
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold,
              fontSize = 18.sp,
              color = NeonCyan
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Monospace Title
        GlitchMonospaceText(
          text = app.displayName.uppercase(),
          isGlitching = isGlitching,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          baseColor = Color.White,
          maxLines = 1
        )
      }
    }
  }
}

/**
 * Custom RGB Chromatic Aberration Monospaced Text.
 * When isGlitching is true:
 * - Sub-renders Cyan layer shifted right (+2px)
 * - Sub-renders Magenta layer shifted left (-2px)
 * - Main crisp white text rendered on top!
 */
@Composable
fun GlitchMonospaceText(
  text: String,
  isGlitching: Boolean,
  modifier: Modifier = Modifier,
  fontSize: androidx.compose.ui.unit.TextUnit = 13.sp,
  fontWeight: FontWeight = FontWeight.Bold,
  baseColor: Color = Color.White,
  maxLines: Int = 1
) {
  val displayText = remember(text, isGlitching) {
    if (isGlitching && text.length > 3 && Random.nextFloat() > 0.4f) {
      val chars = text.toCharArray()
      val idx = Random.nextInt(chars.size)
      chars[idx] = listOf('0', '1', 'X', '#', '/', '>', '▓').random()
      String(chars)
    } else {
      text
    }
  }

  Box(modifier = modifier) {
    if (isGlitching) {
      // Magenta channel split
      Text(
        text = displayText,
        fontFamily = FontFamily.Monospace,
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = NeonMagenta.copy(alpha = 0.8f),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.offset(x = (-2).dp, y = 0.dp)
      )

      // Cyan channel split
      Text(
        text = displayText,
        fontFamily = FontFamily.Monospace,
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = NeonCyan.copy(alpha = 0.8f),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.offset(x = 2.dp, y = 0.dp)
      )
    }

    // Pure Foreground Text
    Text(
      text = displayText,
      fontFamily = FontFamily.Monospace,
      fontSize = fontSize,
      fontWeight = fontWeight,
      color = baseColor,
      maxLines = maxLines,
      overflow = TextOverflow.Ellipsis
    )
  }
}

/**
 * Empty search state with tactical warning prompt.
 */
@Composable
private fun CyberEmptyState(query: String) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .clip(CutCornerShape(8.dp))
        .background(CyberDarkSurface)
        .border(1.dp, AlertRed, CutCornerShape(8.dp))
        .padding(20.dp)
    ) {
      Text(
        text = "!! NO_RECORDS_FOUND !!",
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        color = AlertRed
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "TARGET [ $query ] NOT FOUND IN LOCAL APP_INDEX.",
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        color = TextSecondary,
        textAlign = TextAlign.Center
      )
    }
  }
}

/**
 * Bottom diagnostics footer with telemetry stats.
 */
@Composable
private fun CyberDrawerFooter(
  appCount: Int,
  isGlitching: Boolean
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = "[CYBER.OS // V4.2.0]",
      fontFamily = FontFamily.Monospace,
      fontSize = 9.sp,
      color = TextTertiary
    )

    Text(
      text = if (isGlitching) "STATUS://INTERFERENCE_DETECTED" else "STATUS://SECURE_NODE",
      fontFamily = FontFamily.Monospace,
      fontSize = 9.sp,
      fontWeight = FontWeight.Bold,
      color = if (isGlitching) NeonMagenta else MatrixGreen
    )
  }
}
