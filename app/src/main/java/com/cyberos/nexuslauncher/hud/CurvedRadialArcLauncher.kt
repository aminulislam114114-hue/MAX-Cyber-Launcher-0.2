package com.cyberos.nexuslauncher.hud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.cyberos.nexuslauncher.data.rememberAppIcon
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.edgepanel.AlphabetRailStyle
import com.cyberos.nexuslauncher.gestures.AppDragGhost
import com.cyberos.nexuslauncher.gestures.AppDragState
import com.cyberos.nexuslauncher.gestures.DragTargetId
import com.cyberos.nexuslauncher.gestures.TargetBubble
import com.cyberos.nexuslauncher.gestures.appDragSource
import com.cyberos.nexuslauncher.home.MaxHomeController
import com.cyberos.nexuslauncher.ui.FourCornerExpandIcon
import com.cyberos.nexuslauncher.ui.HackerText
import com.cyberos.nexuslauncher.ui.Hx
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.LocalThemeAssets
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.example.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Curved Edge-Based Radial Launcher closely matching the structural layout, proportions,
 * glowing cyan arc curves, center search crescent + bold section letter badge, smooth
 * inertial scrolling, non-filtering fast alphabetical scroller, and edge-to-edge full-screen look.
 */
@Composable
fun CurvedRadialArcLauncher(
  apps: List<AppItem>,
  recentPackages: List<String> = emptyList(),
  accentColor: Color = NeonCyan,
  showAppLabels: Boolean = true,
  onToggleShowAppLabels: () -> Unit = {},
  iconSizeDp: Int = 48,
  textSizeSp: Float = 10.5f,
  onOpenCustomizationPanel: () -> Unit = {},
  onClose: (() -> Unit)? = null,
  onLaunchApp: (AppItem, Offset?) -> Unit,
  onOpenSearch: () -> Unit,
  onOpenVoice: () -> Unit,
  onOpenAssistiveTouch: () -> Unit,
  onOpenGameBooster: () -> Unit,
  onOpenSettings: () -> Unit,
  onToggleFavorite: ((String) -> Unit)? = null,
  hapticEnabled: Boolean = true,
  soundEnabled: Boolean = true,
  railStyle: AlphabetRailStyle = AlphabetRailStyle.BOLD_INDUSTRIAL,
  modifier: Modifier = Modifier,
  maxHome: MaxHomeController? = null
) {
  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  // UI & Sorting State (Alphabet rail NEVER subsets/filters out apps — it keeps continuous order)
  var isExpandedArc by remember { mutableStateOf(false) }
  var isSortDescending by remember { mutableStateOf(false) }
  var showRecentsOnly by remember { mutableStateOf(false) }
  var explicitSelectedLetter by remember { mutableStateOf<Char?>(null) }
  var activeRailLetter by remember { mutableStateOf<String?>(null) }
  var railSearchBadgeLetter by remember { mutableStateOf<String?>(null) }
  var railBadgeClearJob by remember { mutableStateOf<Job?>(null) }

  // Continuous smooth inertial scroll offset measured in item-index units along the arc
  val scrollItemsAnim = remember { Animatable(0f) }
  val scrollItems by remember { derivedStateOf { scrollItemsAnim.value } }

  // Subtle glow pulse for neon cyan curves
  val infiniteTransition = rememberInfiniteTransition(label = "cyan_arc_glow")
  val glowPulseState = infiniteTransition.animateFloat(
    initialValue = 0.78f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(2400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "glow_pulse"
  )

  // Alphabet rail entries derived from installed apps (always shows ., optional #, and A-Z)
  val alphabetLetters = remember(apps) {
    val letters = apps
      .mapNotNull { it.displayName.firstOrNull()?.uppercaseChar() }
      .distinct()
      .sorted()
    val list = mutableListOf(".")
    if (letters.any { it.isDigit() }) list.add("#")
    letters.filter { it.isLetter() }.forEach { list.add(it.toString()) }
    if (list.size <= 1) {
      listOf(".", "A", "B", "C", "D", "E", "F", "G", "I", "L", "M", "N", "P", "S", "T", "W", "Y")
    } else list
  }

  // Full continuous sorted list — never subset-filtered when jumping via right-side alphabet rail
  val sortedApps = remember(apps, showRecentsOnly, recentPackages, isSortDescending) {
    if (showRecentsOnly) {
      val recents = recentPackages.mapNotNull { pkg -> apps.find { it.packageName == pkg } }
      val others = apps.filterNot { recents.contains(it) }
      if (recents.isNotEmpty()) recents + others else apps
    } else {
      if (isSortDescending) {
        apps.sortedByDescending { it.displayName.lowercase() }
      } else {
        apps.sortedBy { it.displayName.lowercase() }
      }
    }
  }

  fun performActionFeedback(type: HackerEffectType? = null) {
    if (hapticEnabled) {
      try {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      } catch (_: Exception) {}
    }
    if (soundEnabled && type != null && HackerSoundSynthesizer.isHudActionSoundEnabled()) {
      scope.launch {
        HackerSoundSynthesizer.playEffect(type)
      }
    }
  }

  fun findScrollTargetForLetter(letterChar: Char, maxScrollLimit: Float): Float {
    if (sortedApps.isEmpty() || letterChar == '.' || maxScrollLimit <= 0.01f) return 0f
    val exactIdx = sortedApps.indexOfFirst {
      val first = it.displayName.firstOrNull()?.uppercaseChar()
      if (letterChar == '#') first?.isDigit() == true else first == letterChar
    }
    val resolvedIdx = if (exactIdx >= 0) {
      exactIdx
    } else if (letterChar.isLetter()) {
      val fallbackIdx = if (isSortDescending) {
        sortedApps.indexOfFirst {
          val first = it.displayName.firstOrNull()?.uppercaseChar() ?: 'Z'
          first <= letterChar
        }
      } else {
        sortedApps.indexOfFirst {
          val first = it.displayName.firstOrNull()?.uppercaseChar() ?: 'A'
          first >= letterChar
        }
      }
      if (fallbackIdx >= 0) fallbackIdx else sortedApps.lastIndex
    } else {
      0
    }
    return resolvedIdx.toFloat().coerceIn(0f, maxScrollLimit)
  }

  val themedRadialBg = LocalThemeAssets.current.radialArcBg

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF010204))
  ) {
    // Deep black textured background (preserving required test tags for both default & themed modes)
    if (themedRadialBg != null) {
      Image(
        painter = painterResource(id = themedRadialBg),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer(alpha = 0.72f)
          .testTag("radial_arc_themed_bg")
      )
    } else {
      Image(
        painter = painterResource(id = R.drawable.bg_anime_wallpaper),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer(alpha = 0.14f)
          .testTag("radial_arc_default_bg")
      )
    }

    // Deep dark obsidian scrim for sleek pitch-black contrast matching reference design
    if (themedRadialBg == null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.radialGradient(
              colors = listOf(
                Color(0xCC03060B),
                Color(0xED010205),
                Color(0xFA000103)
              )
            )
          )
      )
    }

    val screenWidthPx = constraints.maxWidth.toFloat()
    val screenHeightPx = constraints.maxHeight.toFloat()
    val yCenter = screenHeightPx * 0.50f

    // -------------------------------------------------------------
    // 1. LEFT GLOWING CYAN SPINE ARC GEOMETRY (Matches Reference)
    // -------------------------------------------------------------
    val xSpineApex = screenWidthPx * 0.46f
    val xSpineTop = screenWidthPx * 0.10f
    val ySpineTop = screenHeightPx * 0.175f
    val dxS = xSpineTop - xSpineApex
    val dyS = ySpineTop - yCenter
    val spineRadiusPx = ((dxS * dxS + dyS * dyS) / (-2f * dxS)).coerceIn(
      screenWidthPx * 0.65f,
      screenWidthPx * 1.45f
    )
    val spinePivotX = xSpineApex - spineRadiusPx
    val spineMaxAngleRad = asin(((yCenter - ySpineTop) / spineRadiusPx).coerceIn(0.35f, 0.94f)).toDouble()

    // Inner far-left thin cyan arc sliver & white ▶ handle
    val innerSliverRadiusPx = (spineRadiusPx - (xSpineApex - screenWidthPx * 0.115f)).coerceAtLeast(40f)
    val innerSliverSpanRad = (spineMaxAngleRad * 0.42).coerceIn(0.24, 0.45)

    // Control buttons orbital radius inside the cyan spine
    val controlsRadiusPx = (spineRadiusPx - with(density) { 64.dp.toPx() }).coerceAtLeast(30f)
    val searchHubRadiusPx = (spineRadiusPx - with(density) { 52.dp.toPx() }).coerceAtLeast(36f)

    // -------------------------------------------------------------
    // 2. PARALLEL OUTER ORBITAL APPS ARC GEOMETRY (~14 visible items)
    // -------------------------------------------------------------
    val xAppApex = screenWidthPx * 0.725f
    val xAppTop = screenWidthPx * 0.115f
    val yAppTop = screenHeightPx * 0.072f
    val dxA = xAppTop - xAppApex
    val dyA = yAppTop - yCenter
    val appsRadiusPx = ((dxA * dxA + dyA * dyA) / (-2f * dxA)).coerceIn(
      screenWidthPx * 0.85f,
      screenWidthPx * 1.65f
    )
    val appPivotX = xAppApex - appsRadiusPx
    val maxDyApps = screenHeightPx * 0.455f
    val maxAppAngleRad = asin((maxDyApps / appsRadiusPx).coerceIn(0.45f, 0.975f)).toDouble()

    val itemArcPx = remember(maxAppAngleRad, appsRadiusPx, density) {
      val totalArc = (2.0 * maxAppAngleRad * appsRadiusPx).toFloat()
      (totalArc / 14.2f).coerceIn(
        with(density) { 52.dp.toPx() },
        with(density) { 74.dp.toPx() }
      )
    }
    val currentItemArcPx by rememberUpdatedState(itemArcPx)
    val appAngleStep = (itemArcPx / appsRadiusPx).toDouble()
    val baseStartAngle = -maxAppAngleRad * 0.90
    val bottomStopAngle = maxAppAngleRad * 0.90

    // Exact content-driven scroll boundary:
    // - 0f when all apps fit within [baseStartAngle..bottomStopAngle] (disables unnecessary scrolling)
    // - Otherwise stops cleanly when the last app hits bottomStopAngle (zero empty space below last app)
    val visibleSlotSpan = ((bottomStopAngle - baseStartAngle) / appAngleStep).toFloat().coerceAtLeast(1f)
    val maxScrollItems = remember(sortedApps.size, visibleSlotSpan) {
      if (sortedApps.size <= 1) 0f
      else (sortedApps.lastIndex - visibleSlotSpan).coerceAtLeast(0f)
    }
    val currentMaxScroll by rememberUpdatedState(maxScrollItems)
    val isScrollable = maxScrollItems > 0.01f

    LaunchedEffect(maxScrollItems) {
      scrollItemsAnim.updateBounds(lowerBound = 0f, upperBound = maxScrollItems)
      if (scrollItemsAnim.value > maxScrollItems) {
        scrollItemsAnim.snapTo(maxScrollItems)
      }
    }

    // A. Canvas Layer: Dark Left Wing Fill + Inner Sliver + White ▶ Triangle + Glowing Cyan Spine
    Canvas(modifier = Modifier.fillMaxSize()) {
      val spineCenter = Offset(spinePivotX, yCenter)

      // 1. Subtle dark fill inside the left arc spine
      val wingPath = Path().apply {
        val steps = 48
        moveTo(0f, ySpineTop)
        for (i in 0..steps) {
          val angle = -spineMaxAngleRad + (i.toDouble() / steps) * (2.0 * spineMaxAngleRad)
          val px = spineCenter.x + spineRadiusPx * cos(angle).toFloat()
          val py = spineCenter.y + spineRadiusPx * sin(angle).toFloat()
          lineTo(px, py)
        }
        lineTo(0f, screenHeightPx - ySpineTop)
        close()
      }
      drawPath(
        path = wingPath,
        brush = Brush.horizontalGradient(
          colors = listOf(
            Color(0x9903060B),
            Color(0xCC060B12),
            Color(0xAA04080E)
          ),
          startX = 0f,
          endX = xSpineApex
        )
      )

      // 2. Far-left subtle inner cyan arc sliver + crisp white ▶ triangle
      val sliverPath = Path().apply {
        val steps = 28
        for (i in 0..steps) {
          val angle = -innerSliverSpanRad + (i.toDouble() / steps) * (2.0 * innerSliverSpanRad)
          val px = spineCenter.x + innerSliverRadiusPx * cos(angle).toFloat()
          val py = spineCenter.y + innerSliverRadiusPx * sin(angle).toFloat()
          if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
      }
      drawPath(
        path = sliverPath,
        brush = Brush.verticalGradient(
          colors = listOf(
            Color.Transparent,
            accentColor.copy(alpha = 0.55f),
            accentColor.copy(alpha = 0.78f),
            accentColor.copy(alpha = 0.55f),
            Color.Transparent
          ),
          startY = yCenter - innerSliverRadiusPx * sin(innerSliverSpanRad).toFloat(),
          endY = yCenter + innerSliverRadiusPx * sin(innerSliverSpanRad).toFloat()
        ),
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
      )

      val arrowX = (screenWidthPx * 0.046f).coerceAtLeast(14.dp.toPx())
      val arrowPath = Path().apply {
        moveTo(arrowX - 5.dp.toPx(), yCenter - 8.dp.toPx())
        lineTo(arrowX + 7.dp.toPx(), yCenter)
        lineTo(arrowX - 5.dp.toPx(), yCenter + 8.dp.toPx())
        close()
      }
      drawPath(arrowPath, color = Color.White)

      // 3. Signature Bright Cyan Glowing Curved Spine
      val spinePath = Path().apply {
        val steps = 64
        for (i in 0..steps) {
          val angle = -spineMaxAngleRad + (i.toDouble() / steps) * (2.0 * spineMaxAngleRad)
          val px = spineCenter.x + spineRadiusPx * cos(angle).toFloat()
          val py = spineCenter.y + spineRadiusPx * sin(angle).toFloat()
          if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
      }
      // Outer soft bloom
      drawPath(
        path = spinePath,
        brush = Brush.verticalGradient(
          colors = listOf(
            Color.Transparent,
            accentColor.copy(alpha = 0.22f * glowPulseState.value),
            accentColor.copy(alpha = 0.34f * glowPulseState.value),
            accentColor.copy(alpha = 0.22f * glowPulseState.value),
            Color.Transparent
          ),
          startY = ySpineTop,
          endY = screenHeightPx - ySpineTop
        ),
        style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
      )
      // Bright razor core spine
      drawPath(
        path = spinePath,
        brush = Brush.verticalGradient(
          colors = listOf(
            Color.Transparent,
            accentColor.copy(alpha = 0.80f),
            Color(0xFF28ECFF),
            accentColor.copy(alpha = 0.80f),
            Color.Transparent
          ),
          startY = ySpineTop,
          endY = screenHeightPx - ySpineTop
        ),
        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
      )
    }

    // Invisible 48dp accessible hit target over the left-edge white ▶ sliver to return Home
    if (onClose != null) {
      val arrowCenterX = (screenWidthPx * 0.046f).coerceAtLeast(with(density) { 14.dp.toPx() })
      val halfTapPx = with(density) { 24.dp.toPx() }
      Box(
        modifier = Modifier
          .zIndex(18f)
          .offset {
            IntOffset(
              (arrowCenterX - halfTapPx).roundToInt().coerceAtLeast(0),
              (yCenter - halfTapPx).roundToInt()
            )
          }
          .size(48.dp)
          .clip(CircleShape)
          .semantics { contentDescription = "Return to Home" }
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(bounded = false, radius = 24.dp),
            role = Role.Button
          ) {
            performActionFeedback(HackerEffectType.CHRONO_TIME)
            onClose()
          }
          .testTag("radial_arc_back_to_home_button")
      )
    }

    // B. Outer Concentric Orbital App Stream with Ultra-Smooth Inertial Vertical Scrolling
    val scrollAngleRad = -(scrollItems.toDouble() * appAngleStep)

    Box(
      modifier = Modifier
        .fillMaxSize()
        // Immediately halt ongoing fling when user touches down so scroll catches smoothly
        .pointerInput(maxHome?.drag?.active, isScrollable) {
          awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (maxHome?.drag?.active != true && scrollItemsAnim.isRunning) {
              scope.launch { scrollItemsAnim.stop() }
            }
          }
        }
        // Smooth 1:1 tracking + inertial VelocityTracker decay strictly bounded to [0f, maxScrollItems] (no overscroll/bounce)
        .pointerInput(maxHome?.drag?.active, isScrollable) {
          if (!isScrollable) return@pointerInput
          val velocityTracker = VelocityTracker()
          detectVerticalDragGestures(
            onDragStart = {
              velocityTracker.resetTracking()
              if (maxHome?.drag?.active != true) {
                explicitSelectedLetter = null
                railBadgeClearJob?.cancel()
                railSearchBadgeLetter = null
              }
            },
            onVerticalDrag = { change, dragAmount ->
              if (maxHome?.drag?.active == true || currentMaxScroll <= 0.01f) return@detectVerticalDragGestures
              change.consume()
              velocityTracker.addPosition(change.uptimeMillis, change.position)
              val deltaItems = -dragAmount / currentItemArcPx
              scope.launch {
                val target = (scrollItemsAnim.value + deltaItems).coerceIn(0f, currentMaxScroll)
                scrollItemsAnim.snapTo(target)
              }
            },
            onDragEnd = {
              if (maxHome?.drag?.active == true || currentMaxScroll <= 0.01f) return@detectVerticalDragGestures
              val velocityY = velocityTracker.calculateVelocity().y
              val itemVelocity = -velocityY / currentItemArcPx
              if (abs(itemVelocity) > 0.12f) {
                scope.launch {
                  scrollItemsAnim.updateBounds(lowerBound = 0f, upperBound = currentMaxScroll)
                  scrollItemsAnim.animateDecay(
                    initialVelocity = itemVelocity,
                    animationSpec = exponentialDecay(
                      frictionMultiplier = 1.25f,
                      absVelocityThreshold = 0.05f
                    )
                  )
                }
              }
            }
          )
        }
        .testTag("diagonal_orbital_apps_container")
    ) {
      sortedApps.forEachIndexed { index, app ->
        val appAngle = baseStartAngle + (index * appAngleStep) + scrollAngleRad

        // Render items within visible screen arc bounds
        val visualBound = maxAppAngleRad + 0.14
        if (appAngle in -visualBound..visualBound) {
          val aX = appPivotX + appsRadiusPx * cos(appAngle).toFloat()
          val aY = yCenter + appsRadiusPx * sin(appAngle).toFloat()

          // Keep items sharp and bright along almost the whole arc, fading gently only at far tips
          val normDist = (abs(appAngle) / maxAppAngleRad).toFloat().coerceIn(0f, 1.2f)
          val itemAlpha = if (normDist > 0.90f) {
            (1f - (normDist - 0.90f) * 3.0f).coerceIn(0.25f, 1f)
          } else {
            1f
          }
          val itemScale = (1.03f - (normDist * 0.08f)).coerceIn(0.92f, 1.04f)

          ReferenceAppNode(
            app = app,
            posX = aX,
            posY = aY,
            scale = itemScale,
            alpha = itemAlpha,
            showLabels = showAppLabels,
            iconSizeDp = iconSizeDp,
            textSizeSp = textSizeSp,
            dragState = maxHome?.drag,
            onDropAction = { pkg, target -> maxHome?.perform(pkg, target) },
            onLaunch = { tapOffset ->
              performActionFeedback(HackerEffectType.AI_VOICE)
              onLaunchApp(app, tapOffset)
            },
            onLongPress = {
              performActionFeedback(HackerEffectType.PURGE_RAM)
              onToggleFavorite?.invoke(app.packageName)
            }
          )
        }
      }
    }

    // C. Left Radial Controls (Expand, A̲, Search Hub + Crescent, History, ▲AZ▼) or Drop Targets
    if (maxHome != null && maxHome.drag.active) {
      val dragState = maxHome.drag
      HackerText(
        text = (dragState.hovered?.let { stringResource(it.labelRes) } ?: stringResource(R.string.act_release)).uppercase(),
        color = Hx.cyan,
        size = 13.sp,
        bold = true,
        modifier = Modifier
          .zIndex(25f)
          .align(Alignment.TopCenter)
          .padding(top = 18.dp)
          .testTag("arc_drag_hint_text")
      )
      val bubbleSize = 46.dp
      val halfBubblePx = with(density) { (bubbleSize / 2).toPx() }
      val arcDropTargets = listOf(
        Triple(DragTargetId.EDIT_ICON, Icons.Default.Edit, Hx.cyan) to -0.66,
        Triple(DragTargetId.HIDE, Icons.Default.VisibilityOff, Hx.cyan) to -0.40,
        Triple(DragTargetId.LOCK, Icons.Default.Lock, Hx.cyan) to -0.14,
        Triple(DragTargetId.PLAY_STORE, Icons.Default.PlayArrow, Hx.green) to 0.14,
        Triple(DragTargetId.APP_INFO, Icons.Default.Info, Hx.green) to 0.40,
        Triple(DragTargetId.UNINSTALL, Icons.Default.Delete, Hx.red) to 0.66,
      )
      arcDropTargets.forEach { (spec, fraction) ->
        val (targetId, icon, tint) = spec
        val angle = spineMaxAngleRad * fraction
        val bx = spinePivotX + controlsRadiusPx * cos(angle).toFloat()
        val by = yCenter + controlsRadiusPx * sin(angle).toFloat()
        TargetBubble(
          id = targetId,
          icon = icon,
          state = dragState,
          tint = tint,
          size = bubbleSize,
          modifier = Modifier
            .zIndex(20f)
            .offset {
              IntOffset(
                (bx - halfBubblePx).roundToInt(),
                (by - halfBubblePx).roundToInt()
              )
            }
        )
      }
    } else {
      // 1. Top Control: Expand / Customize `⤢`
      val angleExpand = -spineMaxAngleRad * 0.62
      ReferenceArcIconButton(
        posX = spinePivotX + controlsRadiusPx * cos(angleExpand).toFloat(),
        posY = yCenter + controlsRadiusPx * sin(angleExpand).toFloat(),
        customIcon = {
          FourCornerExpandIcon(
            tint = if (isExpandedArc) accentColor else Color.White,
            modifier = Modifier.size(25.dp)
          )
        },
        contentDescription = "Full Screen Customization",
        isActive = isExpandedArc,
        accentColor = accentColor,
        onClick = {
          performActionFeedback(HackerEffectType.AI_VOICE)
          isExpandedArc = !isExpandedArc
          onOpenCustomizationPanel()
        }
      )

      // 2. Upper Control: App Labels Show/Hide Toggle `A̲`
      val angleLetter = -spineMaxAngleRad * 0.31
      ReferenceArcAppLabelToggle(
        posX = spinePivotX + controlsRadiusPx * cos(angleLetter).toFloat(),
        posY = yCenter + controlsRadiusPx * sin(angleLetter).toFloat(),
        showLabels = showAppLabels,
        onClick = {
          performActionFeedback(HackerEffectType.CHRONO_TIME)
          onToggleShowAppLabels()
        }
      )

      // 3. Center Control: Search Hub `🔍` wrapped by thick glowing cyan C-crescent
      val searchCenterX = spinePivotX + searchHubRadiusPx
      val searchCenterY = yCenter
      ReferenceSearchHub(
        posX = searchCenterX,
        posY = searchCenterY,
        primaryColor = accentColor,
        glowPulse = { glowPulseState.value },
        onClick = {
          performActionFeedback(HackerEffectType.NEWS)
          onOpenSearch()
        }
      )

      // Alphabet-Scroller Active Letter Badge (`G`) — visible ONLY when searching from the Alphabet Scroller
      val badgeX = xSpineApex + with(density) { 12.dp.toPx() }
      AnimatedVisibility(
        visible = railSearchBadgeLetter != null,
        enter = fadeIn(tween(80)) + scaleIn(tween(110), initialScale = 0.85f),
        exit = fadeOut(tween(150)) + scaleOut(tween(120), targetScale = 0.85f),
        modifier = Modifier
          .zIndex(11f)
          .offset {
            IntOffset(
              badgeX.roundToInt(),
              (yCenter - with(density) { 24.dp.toPx() }).roundToInt()
            )
          }
      ) {
        Box(
          modifier = Modifier
            .height(48.dp)
            .testTag("arc_active_letter_badge"),
          contentAlignment = Alignment.CenterStart
        ) {
          Text(
            text = railSearchBadgeLetter ?: "",
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.SansSerif,
            letterSpacing = (-0.5).sp
          )
        }
      }

      // 4. Lower Control: Recent Apps History `🕒`
      val angleRecents = spineMaxAngleRad * 0.31
      ReferenceArcIconButton(
        posX = spinePivotX + controlsRadiusPx * cos(angleRecents).toFloat(),
        posY = yCenter + controlsRadiusPx * sin(angleRecents).toFloat(),
        icon = Icons.Default.History,
        contentDescription = "Recent Apps",
        isActive = showRecentsOnly,
        inactiveTint = Color(0xFF9AA7B2),
        accentColor = accentColor,
        onClick = {
          performActionFeedback(HackerEffectType.CHRONO_TIME)
          showRecentsOnly = !showRecentsOnly
          explicitSelectedLetter = null
          scope.launch {
            scrollItemsAnim.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
          }
        }
      )

      // 5. Bottom Control: Alphabetical Sort Order `▲ AZ ▼`
      val angleSort = spineMaxAngleRad * 0.62
      ReferenceArcSortButton(
        posX = spinePivotX + controlsRadiusPx * cos(angleSort).toFloat(),
        posY = yCenter + controlsRadiusPx * sin(angleSort).toFloat(),
        isDescending = isSortDescending,
        accentColor = accentColor,
        onClick = {
          performActionFeedback(HackerEffectType.CHRONO_TIME)
          isSortDescending = !isSortDescending
          explicitSelectedLetter = null
          scope.launch {
            scrollItemsAnim.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
          }
        }
      )
    }

    // D. Expandable Quick Utility Pills (AI Agent, Booster, Assist, Settings) when `⤢` toggled
    if (isExpandedArc) {
      Row(
        modifier = Modifier
          .zIndex(15f)
          .align(Alignment.TopCenter)
          .padding(top = 12.dp, start = 16.dp, end = 44.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        QuickFeaturePill(
          label = "AI AGENT",
          icon = Icons.Default.AutoAwesome,
          color = MatrixGreen,
          onClick = onOpenVoice
        )
        QuickFeaturePill(
          label = "BOOSTER",
          icon = Icons.Default.SportsEsports,
          color = NeonMagenta,
          onClick = onOpenGameBooster
        )
        QuickFeaturePill(
          label = "ASSIST",
          icon = Icons.Default.TouchApp,
          color = Color(0xFFFFB300),
          onClick = onOpenAssistiveTouch
        )
        QuickFeaturePill(
          label = "SETTINGS",
          icon = Icons.Default.Settings,
          color = accentColor,
          onClick = onOpenSettings
        )
      }
    }

    // E. Right-Side Chamfered Alphabetical Fast Scroller (. # A–Z) — Jumps smoothly without filtering!
    ReferenceAlphabetIndexRail(
      letters = alphabetLetters,
      selectedLetter = explicitSelectedLetter,
      primaryColor = accentColor,
      modifier = Modifier.align(Alignment.CenterEnd),
      onLetterSelected = { letterChar ->
        performActionFeedback(HackerEffectType.CHRONO_TIME)
        railBadgeClearJob?.cancel()
        if (letterChar == '.') {
          explicitSelectedLetter = null
          railSearchBadgeLetter = null
        } else {
          explicitSelectedLetter = letterChar
          railSearchBadgeLetter = letterChar.toString()
          railBadgeClearJob = scope.launch {
            delay(1000L)
            railSearchBadgeLetter = null
          }
        }
        val targetScroll = findScrollTargetForLetter(letterChar, currentMaxScroll)
        scope.launch {
          scrollItemsAnim.animateTo(
            targetValue = targetScroll,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
          )
        }
      },
      onDragActiveLetter = { letterStr, _ ->
        activeRailLetter = letterStr
        railBadgeClearJob?.cancel()
        if (letterStr != null) {
          val ch = letterStr.first()
          explicitSelectedLetter = if (ch == '.') null else ch
          railSearchBadgeLetter = if (ch == '.') null else ch.toString()
          val targetScroll = findScrollTargetForLetter(ch, currentMaxScroll)
          scope.launch {
            scrollItemsAnim.snapTo(targetScroll)
          }
        } else {
          railSearchBadgeLetter = null
        }
      }
    )

    if (maxHome != null) {
      AppDragGhost(maxHome.drag, modifier = Modifier.zIndex(30f))
    }
  }
}

/**
 * Center Search Hub matching reference screenshot:
 * Clean white `🔍` inside dark core, hugged on the right side by a bold glowing cyan C-crescent.
 */
@Composable
private fun ReferenceSearchHub(
  posX: Float,
  posY: Float,
  primaryColor: Color,
  glowPulse: () -> Float,
  onClick: () -> Unit
) {
  val density = LocalDensity.current
  val sizeDp = 78.dp
  val halfSizePx = with(density) { 39.dp.toPx() }

  Box(
    modifier = Modifier
      .zIndex(10f)
      .offset { IntOffset((posX - halfSizePx).roundToInt(), (posY - halfSizePx).roundToInt()) }
      .size(sizeDp)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = false, radius = 38.dp)
      ) { onClick() }
      .testTag("reference_search_hub"),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val r = (size.width / 2f) - 7.dp.toPx()

      // Soft outer cyan glow
      drawArc(
        color = primaryColor.copy(alpha = 0.34f * glowPulse()),
        startAngle = -102f,
        sweepAngle = 204f,
        useCenter = false,
        topLeft = Offset(center.x - r, center.y - r),
        size = Size(r * 2, r * 2),
        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
      )
      // Solid bright cyan right crescent
      drawArc(
        brush = Brush.verticalGradient(
          colors = listOf(
            primaryColor.copy(alpha = 0.85f),
            Color(0xFF1CE4FF),
            primaryColor.copy(alpha = 0.85f)
          )
        ),
        startAngle = -102f,
        sweepAngle = 204f,
        useCenter = false,
        topLeft = Offset(center.x - r, center.y - r),
        size = Size(r * 2, r * 2),
        style = Stroke(width = 7.5.dp.toPx(), cap = StrokeCap.Round)
      )
    }

    Icon(
      imageVector = Icons.Default.Search,
      contentDescription = "Search Apps",
      tint = Color.White,
      modifier = Modifier.size(31.dp)
    )
  }
}

@Composable
private fun ReferenceArcIconButton(
  posX: Float,
  posY: Float,
  icon: ImageVector? = null,
  customIcon: (@Composable () -> Unit)? = null,
  contentDescription: String,
  isActive: Boolean = false,
  inactiveTint: Color = Color.White,
  accentColor: Color,
  onClick: () -> Unit
) {
  val density = LocalDensity.current
  val halfSizePx = with(density) { 24.dp.toPx() }

  Box(
    modifier = Modifier
      .zIndex(10f)
      .offset { IntOffset((posX - halfSizePx).roundToInt(), (posY - halfSizePx).roundToInt()) }
      .size(48.dp)
      .clip(CircleShape)
      .background(if (isActive) accentColor.copy(alpha = 0.20f) else Color.Transparent)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = false, radius = 24.dp)
      ) { onClick() }
      .testTag("arc_btn_${contentDescription.lowercase().replace(" ", "_")}"),
    contentAlignment = Alignment.Center
  ) {
    if (customIcon != null) {
      customIcon()
    } else if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = if (isActive) accentColor else inactiveTint,
        modifier = Modifier.size(26.dp)
      )
    }
  }
}

@Composable
private fun ReferenceArcAppLabelToggle(
  posX: Float,
  posY: Float,
  showLabels: Boolean,
  onClick: () -> Unit
) {
  val density = LocalDensity.current
  val halfSizePx = with(density) { 24.dp.toPx() }

  Box(
    modifier = Modifier
      .zIndex(10f)
      .offset { IntOffset((posX - halfSizePx).roundToInt(), (posY - halfSizePx).roundToInt()) }
      .size(48.dp)
      .clip(CircleShape)
      .background(Color.Transparent)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = false, radius = 24.dp)
      ) { onClick() }
      .testTag("arc_btn_label_toggle"),
    contentAlignment = Alignment.Center
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "A",
        color = Color.White,
        fontSize = 21.sp,
        fontWeight = if (showLabels) FontWeight.ExtraBold else FontWeight.Light,
        fontFamily = FontFamily.SansSerif
      )
      if (showLabels) {
        Box(
          modifier = Modifier
            .width(19.dp)
            .height(2.5.dp)
            .background(Color.White)
        )
      }
    }
  }
}

/**
 * AZ sort toggle matching screenshot with small up/down chevron triangles above & below `AZ`.
 */
@Composable
private fun ReferenceArcSortButton(
  posX: Float,
  posY: Float,
  isDescending: Boolean,
  accentColor: Color,
  onClick: () -> Unit
) {
  val density = LocalDensity.current
  val halfSizePx = with(density) { 24.dp.toPx() }

  Box(
    modifier = Modifier
      .zIndex(10f)
      .offset { IntOffset((posX - halfSizePx).roundToInt(), (posY - halfSizePx).roundToInt()) }
      .size(48.dp)
      .clip(CircleShape)
      .background(if (isDescending) accentColor.copy(alpha = 0.20f) else Color.Transparent)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(bounded = false, radius = 24.dp)
      ) { onClick() }
      .testTag("arc_btn_sort"),
    contentAlignment = Alignment.Center
  ) {
    val tint = if (isDescending) accentColor else Color.White
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Text(
        text = "▲",
        color = if (!isDescending) tint else tint.copy(alpha = 0.45f),
        fontSize = 7.sp,
        lineHeight = 7.sp
      )
      Text(
        text = if (isDescending) "ZA" else "AZ",
        color = tint,
        fontSize = 15.sp,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.SansSerif,
        letterSpacing = 0.5.sp,
        lineHeight = 16.sp
      )
      Text(
        text = "▼",
        color = if (isDescending) tint else tint.copy(alpha = 0.45f),
        fontSize = 7.sp,
        lineHeight = 7.sp
      )
    }
  }
}

/**
 * Compact App Node along the Outer Concentric Orbital Curve.
 * Displays native/resolved app icon + crisp condensed uppercase label directly below.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReferenceAppNode(
  app: AppItem,
  posX: Float,
  posY: Float,
  scale: Float,
  alpha: Float,
  showLabels: Boolean = true,
  iconSizeDp: Int = 48,
  textSizeSp: Float = 10.5f,
  dragState: AppDragState? = null,
  onDropAction: ((String, DragTargetId?) -> Unit)? = null,
  onLaunch: (Offset) -> Unit,
  onLongPress: () -> Unit
) {
  val density = LocalDensity.current
  val compactIconDp = (iconSizeDp * 0.68f).coerceIn(24f, 44f)
  val compactTextSp = (textSizeSp * 0.80f).coerceIn(7.5f, 13f)
  val nodeWidthDp = 92.dp
  val nodeHeightDp = if (showLabels) 58.dp else 44.dp
  val nodeWidthPx = with(density) { nodeWidthDp.toPx() }
  val nodeHeightPx = with(density) { nodeHeightDp.toPx() }

  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  var centerInRoot by remember { mutableStateOf<Offset?>(null) }

  val resolvedBitmap = app.bitmapIcon ?: rememberAppIcon(app.packageName)

  val clickModifier = if (dragState != null && onDropAction != null) {
    Modifier.appDragSource(
      state = dragState,
      pkg = app.packageName,
      onDrop = onDropAction,
      onTap = { onLaunch(centerInRoot ?: Offset(posX, posY)) }
    )
  } else {
    Modifier.combinedClickable(
      interactionSource = interactionSource,
      indication = ripple(bounded = false, radius = 32.dp),
      onClick = { onLaunch(centerInRoot ?: Offset(posX, posY)) },
      onLongClick = { onLongPress() }
    )
  }

  Box(
    modifier = Modifier
      .offset {
        IntOffset(
          (posX - nodeWidthPx / 2f).roundToInt(),
          (posY - nodeHeightPx / 2f).roundToInt()
        )
      }
      .size(width = nodeWidthDp, height = nodeHeightDp)
      .onGloballyPositioned { coords ->
        centerInRoot = coords.boundsInRoot().center
      }
      .graphicsLayer {
        scaleX = scale * (if (isPressed) 1.14f else 1.0f)
        scaleY = scale * (if (isPressed) 1.14f else 1.0f)
        this.alpha = alpha
      }
      .clip(RoundedCornerShape(10.dp))
      .then(clickModifier)
      .testTag("orbital_app_${app.packageName}"),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      if (resolvedBitmap != null) {
        Image(
          bitmap = resolvedBitmap,
          contentDescription = app.displayName,
          modifier = Modifier
            .size(compactIconDp.dp)
            .clip(CircleShape)
        )
      } else {
        Box(
          modifier = Modifier
            .size(compactIconDp.dp)
            .clip(CircleShape)
            .background(Color(0xFF182230))
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = app.displayName.take(1).uppercase(),
            color = Color.White,
            fontSize = (compactIconDp * 0.42f).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
          )
        }
      }

      if (showLabels) {
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = app.displayName.uppercase(),
          color = Color.White,
          fontSize = compactTextSp.sp,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace,
          letterSpacing = 0.35.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
          modifier = Modifier.width(88.dp)
        )
      }
    }
  }
}

/**
 * Right-Side Chamfered Alphabetical Fast Scroller Rail matching screenshot.
 * Keeps all apps in continuous order and smoothly scrolls selected letter apps to the front.
 */
@Composable
private fun ReferenceAlphabetIndexRail(
  letters: List<String>,
  selectedLetter: Char?,
  primaryColor: Color,
  onLetterSelected: (Char) -> Unit,
  onDragActiveLetter: (String?, Float) -> Unit,
  modifier: Modifier = Modifier
) {
  val railWidth = 34.dp
  val displayLetters = letters

  Box(
    modifier = modifier
      .fillMaxHeight()
      .width(railWidth)
      .padding(top = 18.dp, bottom = 18.dp)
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
            onDragActiveLetter(letter, offset.y)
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
            }
            onDragActiveLetter(letter, change.position.y)
          },
          onDragEnd = {
            lastDraggedLetter = null
            onDragActiveLetter(null, 0f)
          },
          onDragCancel = {
            lastDraggedLetter = null
            onDragActiveLetter(null, 0f)
          }
        )
      }
      .testTag("reference_alphabet_rail"),
    contentAlignment = Alignment.CenterEnd
  ) {
    // Stylized Cyan Chamfered Rail Border (`/`, straight vertical, `\`)
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val insetX = 28.dp.toPx()
      val chamferH = 22.dp.toPx()

      val framePath = Path().apply {
        moveTo(w, 0f)
        lineTo(w - insetX, chamferH)
        lineTo(w - insetX, h - chamferH)
        lineTo(w, h)
      }

      drawPath(
        path = framePath,
        color = primaryColor.copy(alpha = 0.30f),
        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
      )
      drawPath(
        path = framePath,
        color = primaryColor,
        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
      )
    }

    Column(
      modifier = Modifier
        .fillMaxHeight()
        .padding(start = 6.dp, end = 4.dp, top = 24.dp, bottom = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      displayLetters.forEach { letterStr ->
        val ch = letterStr.first()
        val isSelected = selectedLetter == ch
        val letterTag = when (letterStr) {
          "." -> "dot"
          "#" -> "hash"
          else -> letterStr
        }

        Text(
          text = letterStr,
          color = if (isSelected) primaryColor else Color(0xFFE2E8F0),
          fontSize = if (isSelected) 11.5.sp else 10.sp,
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace,
          fontStyle = FontStyle.Italic,
          modifier = Modifier
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null
            ) { onLetterSelected(ch) }
            .padding(horizontal = 4.dp, vertical = 0.5.dp)
            .testTag("alphabet_rail_letter_$letterTag")
        )
      }
    }
  }
}

@Composable
private fun QuickFeaturePill(
  label: String,
  icon: ImageVector,
  color: Color,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .clip(RoundedCornerShape(12.dp))
      .background(Color(0xDD0B121C))
      .border(1.2.dp, color.copy(alpha = 0.70f), RoundedCornerShape(12.dp))
      .clickable { onClick() }
      .padding(horizontal = 10.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = color,
      modifier = Modifier.size(14.dp)
    )
    Text(
      text = label,
      color = Color.White,
      fontSize = 9.sp,
      fontWeight = FontWeight.Bold,
      fontFamily = FontFamily.Monospace
    )
  }
}
