package com.cyberos.nexuslauncher.hud

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.os.BatteryManager
import android.provider.Settings
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ai.AIDeviceContext
import com.cyberos.nexuslauncher.ai.LauncherActionCommand
import com.cyberos.nexuslauncher.data.RingSlot
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.drawer.InstalledAppsRepository
import com.cyberos.nexuslauncher.home.MaxHomeController
import com.cyberos.nexuslauncher.home.MaxScreen
import com.cyberos.nexuslauncher.settings.LauncherSettingsRepository
import com.cyberos.nexuslauncher.ui.pulsingCyberGlow
import com.cyberos.nexuslauncher.voice.VoiceAssistantController
import com.cyberos.nexuslauncher.voice.VoiceCommandExecutor
import android.net.Uri
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.PremiumThemeCatalog
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import com.cyberos.nexuslauncher.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrbitHudScreen(
  apps: List<AppItem>,
  weatherRepo: WeatherRepository,
  ramRepo: RamBoosterRepository,
  settingsRepo: LauncherSettingsRepository,
  appsRepo: InstalledAppsRepository? = null,
  edgePanelRepo: com.cyberos.nexuslauncher.edgepanel.EdgePanelRepository? = null,
  onOpenDrawer: () -> Unit,
  onOpenDialer: () -> Unit,
  onOpenVoice: () -> Unit,
  onOpenNews: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenGameBooster: () -> Unit = {},
  onOpenAssistiveTouch: () -> Unit = {},
  onOpenRadialArcPanel: () -> Unit = {},
  onOpenPullDownSearch: () -> Unit = {},
  onLaunchAppWithPosition: ((AppItem, Offset?) -> Unit)? = null,
  onLaunchApp: (AppItem) -> Unit,
  autoFocusSearch: Boolean = false,
  onSearchFocused: () -> Unit = {},
  maxHomeController: MaxHomeController? = null,
  onOrbitModeChanged: ((OrbitRingMode) -> Unit)? = null,
  voiceController: VoiceAssistantController? = null,
  voiceExecutor: VoiceCommandExecutor? = null,
  deviceContext: AIDeviceContext? = null,
  onExecuteAICommand: ((LauncherActionCommand) -> Unit)? = null
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  val ramInfo by ramRepo.ramState.collectAsState()
  val weather by weatherRepo.weatherState.collectAsState()
  val launcherPrefs by settingsRepo.settings.collectAsState()
  val recentAppsList by (edgePanelRepo?.recentApps ?: remember { kotlinx.coroutines.flow.MutableStateFlow(emptyList<String>()) }).collectAsState()
  val edgeConfig by (edgePanelRepo?.config ?: remember { kotlinx.coroutines.flow.MutableStateFlow(com.cyberos.nexuslauncher.edgepanel.EdgePanelConfig()) }).collectAsState()
  val theme = LauncherTheme.colors
  val activeColor = theme.primary
  val activeHomeBg = remember(launcherPrefs.homeWallpaperCode) {
    PremiumThemeCatalog.resolveActiveTheme(context, launcherPrefs.homeWallpaperCode)
  }

  // State variables
  var batteryLevel by remember { mutableIntStateOf(88) }
  var isCharging by remember { mutableStateOf(false) }
  var showSearchDialog by remember { mutableStateOf(false) }

  LaunchedEffect(autoFocusSearch) {
    if (autoFocusSearch) {
      showSearchDialog = true
      onSearchFocused()
    }
  }
  var orbitRingMode by remember { mutableStateOf(OrbitRingMode.APPS) }
  LaunchedEffect(orbitRingMode) {
    onOrbitModeChanged?.invoke(orbitRingMode)
  }
  var showRamInsideOrbit by remember { mutableStateOf(false) }
  var showVoiceInsideOrbit by remember { mutableStateOf(false) }
  var showMusicInsideOrbit by remember { mutableStateOf(false) }
  var showMusicAppsDialog by remember { mutableStateOf(false) }
  var showGoogleWorkspaceDialog by remember { mutableStateOf(false) }
  var dockActionTargetApp by remember { mutableStateOf<AppItem?>(null) }
  var draggedRingApp by remember { mutableStateOf<AppItem?>(null) }
  var dragPointerInRoot by remember { mutableStateOf<Offset?>(null) }
  var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
  var dockBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
  var isHoveringDockDropZone by remember { mutableStateOf(false) }
  val mediaState = rememberOrbitMediaState()

  val activeStore = maxHomeController?.store ?: remember(context) {
    com.cyberos.nexuslauncher.data.MaxStore.get(context)
  }

  androidx.activity.compose.BackHandler(
    enabled = showMusicAppsDialog || showGoogleWorkspaceDialog ||
      dockActionTargetApp != null || showVoiceInsideOrbit || showMusicInsideOrbit
  ) {
    when {
      dockActionTargetApp != null -> dockActionTargetApp = null
      showGoogleWorkspaceDialog -> showGoogleWorkspaceDialog = false
      showMusicAppsDialog -> showMusicAppsDialog = false
      showVoiceInsideOrbit -> showVoiceInsideOrbit = false
      showMusicInsideOrbit -> showMusicInsideOrbit = false
    }
  }
  var isBoosterOverlayActive by remember { mutableStateOf(false) }
  var freedMbForOverlay by remember { mutableLongStateOf(0L) }
  var activeHackerEffect by remember { mutableStateOf<HackerEffectType?>(null) }
  var pendingHackerAction by remember { mutableStateOf<(() -> Unit)?>(null) }
  val haptic = LocalHapticFeedback.current

  fun triggerHackerSequence(type: HackerEffectType, action: () -> Unit) {
    if (!launcherPrefs.hackerAnimEnabled) {
      action()
      return
    }
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    if (launcherPrefs.soundEffectsEnabled && launcherPrefs.hudActionSoundEnabled) {
      scope.launch {
        HackerSoundSynthesizer.playEffect(type)
      }
    }
    pendingHackerAction = action
    activeHackerEffect = type
  }
  val density = LocalDensity.current
  val targetHitPaddingPx = remember(density) { with(density) { 36.dp.toPx() } }

  var selectedRingAppForAction by remember { mutableStateOf<AppItem?>(null) }
  var fallbackSheetApp by remember { mutableStateOf<AppItem?>(null) }
  var hoveredActionTarget by remember { mutableStateOf(OrbitHoverTarget.NONE) }
  var infoTargetBounds by remember { mutableStateOf<Rect?>(null) }
  var deleteTargetBounds by remember { mutableStateOf<Rect?>(null) }
  var orbitRingCenterInRoot by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
  var orbitRingRadiusPx by remember { mutableFloatStateOf(0f) }
  var clockSpinTrigger by remember { mutableIntStateOf(0) }

  val removedFromRingPrefs = remember {
    context.getSharedPreferences("orbit_ring_removed", Context.MODE_PRIVATE)
  }
  var removedRingPackages by remember {
    mutableStateOf(removedFromRingPrefs.getStringSet("removed_packages", emptySet())?.toSet() ?: emptySet())
  }

  DisposableEffect(removedFromRingPrefs) {
    val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
      if (key == null || key == "removed_packages") {
        removedRingPackages = removedFromRingPrefs.getStringSet("removed_packages", emptySet())?.toSet() ?: emptySet()
      }
    }
    removedFromRingPrefs.registerOnSharedPreferenceChangeListener(listener)
    onDispose {
      removedFromRingPrefs.unregisterOnSharedPreferenceChangeListener(listener)
    }
  }

  val triggerBoost: () -> Unit = {
    showRamInsideOrbit = true
    isBoosterOverlayActive = true
    scope.launch {
      val freed = ramRepo.boostRam()
      freedMbForOverlay = freed
    }
  }

  // Also auto-trigger overlay if voice assistant or external command triggers boostRam
  LaunchedEffect(ramInfo.isBoosting) {
    if (ramInfo.isBoosting) {
      isBoosterOverlayActive = true
      showRamInsideOrbit = true
    }
  }

  // Filter apps taking removed packages into account
  val ringCandidateApps = remember(apps, removedRingPackages) {
    apps.filter { it.packageName !in removedRingPackages }
  }
  val favoriteApps = remember(ringCandidateApps) { ringCandidateApps.filter { it.isFavorite } }
  val ringApps = remember(ringCandidateApps, favoriteApps) {
    if (favoriteApps.isNotEmpty()) {
      if (favoriteApps.size >= 8) favoriteApps.take(8)
      else (favoriteApps + ringCandidateApps.filter { !it.isFavorite }).take(8)
    } else {
      ringCandidateApps.take(8)
    }
  }

  LaunchedEffect(ringApps, maxHomeController) {
    if (maxHomeController != null && ringApps.isNotEmpty() && !removedFromRingPrefs.getBoolean("has_seeded_initial_ring", false)) {
      maxHomeController.store.seedRingIfEmpty(ringApps.map { it.packageName })
      removedFromRingPrefs.edit().putBoolean("has_seeded_initial_ring", true).apply()
    }
  }

  // Seed default bottom dock apps once from installed apps (YouTube, Camera, Chrome, Play Store, Phone)
  LaunchedEffect(apps, activeStore) {
    if (apps.isNotEmpty() && !activeStore.hasSeededDock && activeStore.dockApps.isEmpty()) {
      val preferredSeeds = buildList {
        apps.firstOrNull { it.packageName.contains("youtube") || it.displayName.equals("YouTube", ignoreCase = true) }?.let { add(it.packageName) }
        apps.firstOrNull { it.packageName.contains("camera") || it.displayName.contains("camera", ignoreCase = true) }?.let { add(it.packageName) }
        apps.firstOrNull { it.packageName.contains("chrome") || it.displayName.equals("Chrome", ignoreCase = true) }?.let { add(it.packageName) }
        apps.firstOrNull { it.packageName == "com.android.vending" || it.displayName.contains("play store", ignoreCase = true) }?.let { add(it.packageName) }
        apps.firstOrNull { it.packageName.contains("dialer") || it.displayName.equals("Phone", ignoreCase = true) }?.let { add(it.packageName) }
        apps.forEach { if (size < 5 && it.packageName !in this) add(it.packageName) }
      }.take(5)
      activeStore.seedDockIfEmpty(preferredSeeds)
    }
  }

  val dockAppsList = run {
    val pkgs = activeStore.dockApps.toList()
    pkgs.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
  }

  val activeRingSlots: List<RingSlot>? = if (maxHomeController != null) {
    val hiddenSet = maxHomeController.store.hidden.toSet()
    maxHomeController.store.ring.filter { slot ->
      when (slot) {
        is RingSlot.App -> slot.pkg !in hiddenSet
        else -> true
      }
    }
  } else null

  LaunchedEffect(activeRingSlots) {
    val ringPackages = activeRingSlots?.filterIsInstance<RingSlot.App>()?.map { it.pkg }?.toSet() ?: emptySet()
    if (ringPackages.isNotEmpty() && removedRingPackages.any { it in ringPackages }) {
      val cleaned = removedRingPackages - ringPackages
      removedRingPackages = cleaned
      removedFromRingPrefs.edit().putStringSet("removed_packages", cleaned).apply()
    }
  }

  // Battery receiver
  DisposableEffect(context) {
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(c: Context?, intent: Intent?) {
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        if (level >= 0 && scale > 0) {
          batteryLevel = (level * 100) / scale
        }
        isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
          status == BatteryManager.BATTERY_STATUS_FULL
      }
    }
    try {
      androidx.core.content.ContextCompat.registerReceiver(
        context,
        receiver,
        IntentFilter(Intent.ACTION_BATTERY_CHANGED),
        androidx.core.content.ContextCompat.RECEIVER_EXPORTED
      )
    } catch (_: Exception) {
      try {
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
      } catch (_: Exception) {}
    }
    onDispose {
      try {
        context.unregisterReceiver(receiver)
      } catch (_: Exception) {}
    }
  }

  val toggleOrbitMode: () -> Unit = {
    selectedRingAppForAction = null
    hoveredActionTarget = OrbitHoverTarget.NONE
    orbitRingMode = if (orbitRingMode == OrbitRingMode.SYSTEM) OrbitRingMode.APPS else OrbitRingMode.SYSTEM
  }

  // Define Orbit Ring Actions (Dialer + Song added; existing AI Voice opens right inside Orbit Ring center)
  val orbitActions = remember(activeColor) {
    listOf(
      OrbitAction("game_booster", "Game Booster", Icons.Default.SportsEsports, MatrixGreen) {
        triggerHackerSequence(HackerEffectType.GAME_BOOSTER) { onOpenGameBooster() }
      },
      OrbitAction("dialer", "Dialer", Icons.Default.Phone, activeColor) {
        triggerHackerSequence(HackerEffectType.DIALER_ZOOM) { onOpenDialer() }
      },
      OrbitAction("ai_voice", "AI Voice", Icons.Default.Mic, MatrixGreen) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (launcherPrefs.soundEffectsEnabled && launcherPrefs.hudActionSoundEnabled) {
          scope.launch {
            HackerSoundSynthesizer.playEffect(HackerEffectType.AI_VOICE)
          }
        }
        showRamInsideOrbit = false
        showMusicInsideOrbit = false
        selectedRingAppForAction = null
        hoveredActionTarget = OrbitHoverTarget.NONE
        showVoiceInsideOrbit = true
      },
      OrbitAction("song", "Song", Icons.Default.MusicNote, NeonMagenta) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (launcherPrefs.soundEffectsEnabled && launcherPrefs.hudActionSoundEnabled) {
          scope.launch {
            HackerSoundSynthesizer.playEffect(HackerEffectType.CHRONO_TIME)
          }
        }
        showRamInsideOrbit = false
        showVoiceInsideOrbit = false
        selectedRingAppForAction = null
        hoveredActionTarget = OrbitHoverTarget.NONE
        showMusicInsideOrbit = true
        mediaState.refreshSystemPlayback()
      },
      OrbitAction("time", "Time & Date", Icons.Default.AccessTime, activeColor) {
        triggerHackerSequence(HackerEffectType.CHRONO_TIME) {
          showRamInsideOrbit = false
          showVoiceInsideOrbit = false
          showMusicInsideOrbit = false
          selectedRingAppForAction = null
          hoveredActionTarget = OrbitHoverTarget.NONE
          orbitRingMode = OrbitRingMode.SYSTEM
          clockSpinTrigger++
        }
      },
      OrbitAction("boost", "Purge RAM", Icons.Default.RocketLaunch, activeColor) {
        triggerHackerSequence(HackerEffectType.PURGE_RAM) {
          showVoiceInsideOrbit = false
          showMusicInsideOrbit = false
          triggerBoost()
        }
      }
    )
  }

  // Swipe up to open drawer (accumulate drag distance across events rather than checking single-frame delta)
  var dockDragAccumulatedY by remember { mutableFloatStateOf(0f) }
  var dockDrawerTriggered by remember { mutableStateOf(false) }
  val draggableState = rememberDraggableState { delta ->
    dockDragAccumulatedY += delta
    if (!dockDrawerTriggered && dockDragAccumulatedY < -80f) {
      dockDrawerTriggered = true
      onOpenDrawer()
    }
  }

  val isAppActionActive by rememberUpdatedState(selectedRingAppForAction != null || draggedRingApp != null)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .onGloballyPositioned { coords ->
        rootOriginInRoot = coords.localToRoot(Offset.Zero)
      }
      .background(if (activeHomeBg.code != "0") Color.Black else theme.background)
      .pointerInput(onOpenRadialArcPanel, onOpenPullDownSearch) {
        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
          var totalDx = 0f
          var totalDy = 0f
          var isHorizontalLeftSwipe = false
          var isPullDownSwipe = false
          val touchSlop = viewConfiguration.touchSlop
          val pullDownThreshold = (touchSlop * 2.0f).coerceAtLeast(36.dp.toPx())

          while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (isAppActionActive) break
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
              if (isHorizontalLeftSwipe && totalDx < -touchSlop * 1.5f) {
                onOpenRadialArcPanel()
              } else if (isPullDownSwipe && totalDy > touchSlop * 1.5f) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onOpenPullDownSearch()
              }
              break
            }

            val dx = change.position.x - change.previousPosition.x
            val dy = change.position.y - change.previousPosition.y
            totalDx += dx
            totalDy += dy

            if (!isHorizontalLeftSwipe && !isPullDownSwipe) {
              val absDx = kotlin.math.abs(totalDx)
              val absDy = kotlin.math.abs(totalDy)
              if (absDx > touchSlop || absDy > touchSlop) {
                if (totalDx < -touchSlop && absDx > absDy * 1.25f) {
                  // Right-to-left horizontal swipe to open Radial Arc Panel
                  isHorizontalLeftSwipe = true
                  change.consume()
                } else if (totalDy > touchSlop && absDy > absDx * 1.25f) {
                  // Top-to-bottom vertical swipe to open Pull-Down Search & Newly Installed / Recently Searched
                  isPullDownSwipe = true
                  change.consume()
                } else {
                  break
                }
              }
            } else if (isHorizontalLeftSwipe) {
              change.consume()
              if (totalDx < -pullDownThreshold) {
                onOpenRadialArcPanel()
                break
              }
            } else if (isPullDownSwipe) {
              change.consume()
              if (totalDy > pullDownThreshold) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onOpenPullDownSearch()
                break
              }
            }
          }
        }
      }
  ) {
    // Active Home Screen Background Theme Layer (e.g., Solo Leveling Code 1 or custom theme)
    if (activeHomeBg.drawableRes != null) {
      Image(
        painter = painterResource(id = activeHomeBg.drawableRes),
        contentDescription = activeHomeBg.name,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer(alpha = launcherPrefs.homeWallpaperOpacity)
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color.Black.copy(alpha = 0.34f),
                Color.Black.copy(alpha = 0.04f),
                Color.Black.copy(alpha = 0.36f)
              )
            )
          )
      )
    } else if (activeHomeBg.customImageUri != null) {
      AsyncImage(
        model = Uri.parse(activeHomeBg.customImageUri),
        contentDescription = activeHomeBg.name,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer(alpha = launcherPrefs.homeWallpaperOpacity)
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color.Black.copy(alpha = 0.34f),
                Color.Black.copy(alpha = 0.04f),
                Color.Black.copy(alpha = 0.36f)
              )
            )
          )
      )
    }

    // Holographic Sci-Fi HUD Scanning Line Animation Layer (Turned off)
    if (launcherPrefs.enableHudScanner) {
      CyberScanLineOverlay(
        color = activeColor,
        enabled = launcherPrefs.enableHudScanner
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // 1. Top HUD Header: Search Logo & Settings Shortcut
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Compact Cyber Search Logo
        HudSearchBar(
          onSearchClick = { showSearchDialog = true },
          onVoiceClick = onOpenVoice,
          onDialerClick = onOpenDialer,
          onNewsClick = onOpenNews
        )

        // Direct Settings Cog button
        Box(
          modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(activeColor.copy(alpha = 0.12f))
            .clickable { onOpenSettings() },
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = "Launcher Settings",
            tint = activeColor,
            modifier = Modifier.size(16.dp)
          )
        }
      }

      // 2. Weather & Battery Telemetry HUD Bar (Restored Feature)
      if (launcherPrefs.showWeatherBatteryHud) {
        Box(modifier = Modifier.padding(horizontal = 8.dp)) {
          CyberWeatherBatteryBar(
            weather = weather,
            batteryLevel = batteryLevel,
            isCharging = isCharging,
            accentColor = activeColor,
            onWeatherClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              weatherRepo.refreshWeather()
            },
            onBatteryClick = {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              try {
                context.startActivity(Intent(Intent.ACTION_POWER_USAGE_SUMMARY).apply {
                  flags = Intent.FLAG_ACTIVITY_NEW_TASK
                })
              } catch (_: Exception) {
                try {
                  context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                  })
                } catch (_: Exception) {}
              }
            }
          )
        }
      }

      // 3. Central Rotating Orbit HUD (Expansive Display-Covering Geometry)
      BoxWithConstraints(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center
      ) {
        // Enlarge orbit diameter to fill the Home Screen prominently, scaled further by ringScale
        val availableMax = minOf(maxWidth + 18.dp, maxHeight + 8.dp)
        val baseDiameter = availableMax.coerceIn(378.dp, 500.dp)
        val dynamicRingDiameter = baseDiameter * launcherPrefs.ringScale
        val dialerZoomRingScale by animateFloatAsState(
          targetValue = if (activeHackerEffect == HackerEffectType.DIALER_ZOOM) 1.14f else 1.0f,
          label = "dialer_zoom_ring_scale"
        )

        OrbitRingZoomTransition(
          targetState = orbitRingMode,
          settings = launcherPrefs,
          ringDiameter = dynamicRingDiameter
        ) { currentOrbitMode ->
          OrbitRing(
            modifier = Modifier
              .graphicsLayer {
                scaleX = dialerZoomRingScale
                scaleY = dialerZoomRingScale
              }
              .onGloballyPositioned { coords ->
              val bounds = coords.boundsInRoot()
              orbitRingCenterInRoot = bounds.center
              orbitRingRadiusPx = bounds.width / 2f
            },
            ringDiameter = dynamicRingDiameter,
            mode = currentOrbitMode,
            actions = orbitActions,
            apps = if (activeRingSlots != null) apps else ringApps,
          selectedAppForAction = selectedRingAppForAction,
          hoveredTarget = hoveredActionTarget,
          onAppClick = { app ->
            if (selectedRingAppForAction != null) {
              selectedRingAppForAction = null
              hoveredActionTarget = OrbitHoverTarget.NONE
            } else {
              if (onLaunchAppWithPosition != null) {
                onLaunchAppWithPosition(app, null)
              } else {
                onLaunchApp(app)
              }
            }
          },
          onAppClickWithPosition = { app, offset ->
            if (selectedRingAppForAction != null) {
              selectedRingAppForAction = null
              hoveredActionTarget = OrbitHoverTarget.NONE
            } else {
              if (onLaunchAppWithPosition != null) {
                onLaunchAppWithPosition(app, offset)
              } else {
                onLaunchApp(app)
              }
            }
          },
          onAppLongPressDragStart = { app, startInRoot ->
            if (orbitRingMode == OrbitRingMode.APPS) {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              selectedRingAppForAction = null
              hoveredActionTarget = OrbitHoverTarget.NONE
              draggedRingApp = app
              dragPointerInRoot = startInRoot
              isHoveringDockDropZone = false
            }
          },
          onAppDragMove = { pointerInRoot ->
            if (draggedRingApp != null) {
              dragPointerInRoot = pointerInRoot
              val overDock = dockBoundsInRoot?.let {
                Rect(
                  it.left - targetHitPaddingPx,
                  it.top - targetHitPaddingPx,
                  it.right + targetHitPaddingPx,
                  it.bottom + targetHitPaddingPx
                ).contains(pointerInRoot)
              } == true
              if (overDock != isHoveringDockDropZone) {
                isHoveringDockDropZone = overDock
                if (overDock) {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
              }
            } else if (selectedRingAppForAction != null) {
              val isOverInfo = infoTargetBounds?.let {
                Rect(
                  it.left - targetHitPaddingPx,
                  it.top - targetHitPaddingPx,
                  it.right + targetHitPaddingPx,
                  it.bottom + targetHitPaddingPx
                ).contains(pointerInRoot)
              } ?: run {
                orbitRingCenterInRoot?.let { center ->
                  val dist = (pointerInRoot - center).getDistance()
                  dist <= orbitRingRadiusPx * 0.38f && pointerInRoot.x < (center.x - with(density) { 6.dp.toPx() })
                } ?: false
              }

              val isOverDelete = deleteTargetBounds?.let {
                Rect(
                  it.left - targetHitPaddingPx,
                  it.top - targetHitPaddingPx,
                  it.right + targetHitPaddingPx,
                  it.bottom + targetHitPaddingPx
                ).contains(pointerInRoot)
              } ?: run {
                orbitRingCenterInRoot?.let { center ->
                  val dist = (pointerInRoot - center).getDistance()
                  dist <= orbitRingRadiusPx * 0.38f && pointerInRoot.x > (center.x + with(density) { 6.dp.toPx() })
                } ?: false
              }

              val newTarget = when {
                isOverInfo -> OrbitHoverTarget.INFO
                isOverDelete -> OrbitHoverTarget.DELETE
                else -> OrbitHoverTarget.NONE
              }

              if (newTarget != hoveredActionTarget) {
                hoveredActionTarget = newTarget
                if (newTarget != OrbitHoverTarget.NONE) {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
              }
            }
          },
          onAppDragEnd = {
            val activeDraggedApp = draggedRingApp
            val droppedOnDock = isHoveringDockDropZone
            draggedRingApp = null
            dragPointerInRoot = null
            isHoveringDockDropZone = false

            if (activeDraggedApp != null) {
              if (droppedOnDock) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                activeStore.addDockApps(listOf(activeDraggedApp.packageName))
                android.widget.Toast.makeText(
                  context,
                  "Added ${activeDraggedApp.displayName} to Dock",
                  android.widget.Toast.LENGTH_SHORT
                ).show()
              } else {
                if (maxHomeController != null) {
                  maxHomeController.actionsFor = activeDraggedApp.packageName
                } else {
                  fallbackSheetApp = activeDraggedApp
                }
              }
            } else {
              val targetApp = selectedRingAppForAction
              val currentHover = hoveredActionTarget
              if (targetApp != null) {
                when (currentHover) {
                  OrbitHoverTarget.INFO -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (maxHomeController != null) {
                      maxHomeController.actionsFor = targetApp.packageName
                    } else {
                      HudIntents.launchAppDetails(context, targetApp.packageName)
                    }
                  }
                  OrbitHoverTarget.DELETE -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    maxHomeController?.store?.removeApp(targetApp.packageName)
                    if (targetApp.isFavorite) {
                      appsRepo?.toggleFavorite(targetApp.packageName)
                    }
                    val updated = removedRingPackages + targetApp.packageName
                    removedRingPackages = updated
                    removedFromRingPrefs.edit().putStringSet("removed_packages", updated).apply()
                  }
                  OrbitHoverTarget.NONE -> Unit
                }
              }
              selectedRingAppForAction = null
              hoveredActionTarget = OrbitHoverTarget.NONE
            }
          },
          onAppDragCancel = {
            draggedRingApp = null
            dragPointerInRoot = null
            isHoveringDockDropZone = false
            selectedRingAppForAction = null
            hoveredActionTarget = OrbitHoverTarget.NONE
          },
          onToggleMode = toggleOrbitMode,
          isBoosting = ramInfo.isBoosting || isBoosterOverlayActive,
          isActionActive = selectedRingAppForAction != null || draggedRingApp != null,
          colorTheme = launcherPrefs.colorTheme,
          animationSpeed = launcherPrefs.animationSpeed,
          showTicks = launcherPrefs.showOrbitTicks,
          appIconScale = launcherPrefs.appIconScale,
          showAppNames = launcherPrefs.showOrbitAppNames,
          iconColorMode = launcherPrefs.orbitIconColorMode,
          iconNeonColor = launcherPrefs.orbitIconNeonColor,
          iconInnerGlowEnabled = launcherPrefs.orbitIconInnerGlowEnabled,
          surroundEffectEnabled = launcherPrefs.surroundEffectEnabled,
          surroundEffectStyle = launcherPrefs.surroundEffectStyle,
          surroundMotionMode = launcherPrefs.surroundMotionMode,
          surroundColorMode = launcherPrefs.surroundColorMode,
          surroundCustomColor = launcherPrefs.surroundCustomColor,
          orbitIconDrawableRes = if (currentOrbitMode == OrbitRingMode.SYSTEM) {
            activeHomeBg.orbitIconDrawableRes
          } else {
            null
          },
          ringSlots = activeRingSlots,
          onSlotClick = { slot ->
            when (slot) {
              is RingSlot.Folder -> maxHomeController?.openFolderId = slot.id
              is RingSlot.Special -> if (slot.id == "dialer") maxHomeController?.screen = MaxScreen.DIALER
              is RingSlot.App -> {
                if (selectedRingAppForAction != null) {
                  selectedRingAppForAction = null
                  hoveredActionTarget = OrbitHoverTarget.NONE
                } else {
                  val targetApp = apps.firstOrNull { it.packageName == slot.pkg }
                    ?: ringCandidateApps.firstOrNull { it.packageName == slot.pkg }
                    ?: AppItem(packageName = slot.pkg, activityName = "", label = slot.pkg)
                  if (onLaunchAppWithPosition != null) {
                    onLaunchAppWithPosition(targetApp, null)
                  } else {
                    onLaunchApp(targetApp)
                  }
                }
              }
            }
          },
          onSlotLongPress = { slot ->
            if (slot !is RingSlot.App) {
              maxHomeController?.store?.removeSlot(slot)
            }
          }
        ) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (isBoosterOverlayActive) {
              OrbitInnerBooster(
                isBoosting = ramInfo.isBoosting || isBoosterOverlayActive,
                freedMb = if (ramInfo.lastBoostedFreedMb > 0) ramInfo.lastBoostedFreedMb else freedMbForOverlay,
                onAnimationFinished = {
                  isBoosterOverlayActive = false
                  showRamInsideOrbit = false
                },
                ringDiameter = dynamicRingDiameter,
                themeColor = activeColor
              )
            } else if (showRamInsideOrbit) {
              OrbitCenterRamCore(
                ramInfo = ramInfo,
                onBoostClick = { triggerBoost() },
                onClose = { showRamInsideOrbit = false }
              )
            } else if (showVoiceInsideOrbit) {
              OrbitCenterVoiceAssistant(
                apps = apps,
                weatherRepo = weatherRepo,
                ramRepo = ramRepo,
                accentColor = activeColor,
                voiceController = voiceController,
                voiceExecutor = voiceExecutor,
                deviceContext = deviceContext,
                onExecuteAICommand = onExecuteAICommand,
                onBoostRamRequested = { triggerBoost() },
                onOpenDialer = {
                  showVoiceInsideOrbit = false
                  triggerHackerSequence(HackerEffectType.DIALER_ZOOM) { onOpenDialer() }
                },
                onOpenMusicHub = {
                  showVoiceInsideOrbit = false
                  showMusicInsideOrbit = true
                },
                onOpenFullAIChat = {
                  showVoiceInsideOrbit = false
                  onOpenVoice()
                },
                onClose = { showVoiceInsideOrbit = false }
              )
            } else if (showMusicInsideOrbit) {
              OrbitCenterMusicCore(
                mediaState = mediaState,
                accentColor = activeColor,
                onOpenAppPicker = { showMusicAppsDialog = true },
                onMinimizeToBackground = { showMusicInsideOrbit = false },
                onStopAndClose = {
                  mediaState.stopBackgroundVisualizer()
                  showMusicInsideOrbit = false
                }
              )
            } else if (selectedRingAppForAction != null) {
              val targetApp = selectedRingAppForAction!!
              OrbitAppActionsCore(
                app = targetApp,
                accentColor = activeColor,
                hoveredTarget = hoveredActionTarget,
                onInfoBoundsChanged = { infoTargetBounds = it },
                onDeleteBoundsChanged = { deleteTargetBounds = it },
                onOpenInfo = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  if (maxHomeController != null) {
                    maxHomeController.actionsFor = targetApp.packageName
                  } else {
                    HudIntents.launchAppDetails(context, targetApp.packageName)
                  }
                  selectedRingAppForAction = null
                  hoveredActionTarget = OrbitHoverTarget.NONE
                },
                onRemoveApp = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  maxHomeController?.store?.removeApp(targetApp.packageName)
                  if (targetApp.isFavorite) {
                    appsRepo?.toggleFavorite(targetApp.packageName)
                  }
                  val updated = removedRingPackages + targetApp.packageName
                  removedRingPackages = updated
                  removedFromRingPrefs.edit().putStringSet("removed_packages", updated).apply()
                  selectedRingAppForAction = null
                  hoveredActionTarget = OrbitHoverTarget.NONE
                },
                onDismiss = {
                  selectedRingAppForAction = null
                  hoveredActionTarget = OrbitHoverTarget.NONE
                }
              )
            } else {
              OrbitCenterTimeDetailCore(
                weather = weather,
                accentColor = activeColor,
                ringMode = currentOrbitMode,
                spinTrigger = clockSpinTrigger,
                onTriggerSpin = {
                  triggerHackerSequence(HackerEffectType.CHRONO_TIME) {
                    clockSpinTrigger++
                  }
                },
                onToggleMode = toggleOrbitMode,
                onTimeClick = {
                  triggerHackerSequence(HackerEffectType.CHRONO_TIME) {
                    clockSpinTrigger++
                  }
                },
                onWeatherClick = { weatherRepo.refreshWeather() },
                onOpenNews = {
                  triggerHackerSequence(HackerEffectType.NEWS) {
                    HudIntents.launchGoogleNews(context, fallbackInternalNews = onOpenNews)
                  }
                },
                onOpenAlarm = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  HudIntents.launchAlarm(context)
                },
                onOpenGoogleNews = {
                  triggerHackerSequence(HackerEffectType.NEWS) {
                    HudIntents.launchGoogleNews(context, fallbackInternalNews = onOpenNews)
                  }
                },
                onOpenGoogleWorkspace = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  showGoogleWorkspaceDialog = true
                },
                isTransparentCenter = activeHomeBg.code != "0",
                orbitCenterDrawableRes = if (currentOrbitMode == OrbitRingMode.SYSTEM) {
                  activeHomeBg.orbitCenterDrawableRes
                } else {
                  null
                }
              )
              if (mediaState.shouldAnimateInBackground) {
                OrbitCenterMusicVisualizerBackground(
                  isAnimating = true,
                  accentColor = activeColor,
                  intenseMode = false
                )
              }
            }
          }
        }
      }
    }

      Spacer(modifier = Modifier.height(6.dp))

      // Dedicated Orbit Mode Switch Circle Button with Killer Logo
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 6.dp),
        contentAlignment = Alignment.Center
      ) {
        val isGlowOn = LauncherTheme.isGlowActive
        val isClean = !isGlowOn || launcherPrefs.colorIntensity == com.cyberos.nexuslauncher.settings.ColorIntensity.LOW
        Box(
          modifier = Modifier
            .semantics { contentDescription = "Switch Orbit Mode" }
            .testTag("orbit_mode_circle_button")
            .size(46.dp)
            .clip(CircleShape)
            .background(CyberBlack.copy(alpha = 0.94f))
            .then(
              if (!isGlowOn) {
                Modifier.border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
              } else if (isClean) {
                Modifier.border(1.2.dp, activeColor.copy(alpha = 0.55f), CircleShape)
              } else {
                Modifier.border(
                  width = 1.4.dp,
                  brush = Brush.sweepGradient(
                    listOf(
                      activeColor,
                      Color(0xFFFF0055),
                      MatrixGreen,
                      ElectricBlue,
                      activeColor
                    )
                  ),
                  shape = CircleShape
                )
              }
            )
            .then(
              if (isGlowOn) {
                Modifier.pulsingCyberGlow(
                  color = if (orbitRingMode == OrbitRingMode.APPS) Color(0xFFFF0055) else activeColor,
                  isCircular = true,
                  spread = if (isClean) 3.5.dp else 5.dp
                )
              } else Modifier
            )
            .clickable { toggleOrbitMode() },
          contentAlignment = Alignment.Center
        ) {
          KillerLogoIcon(
            size = 26.dp,
            primaryColor = if (!isGlowOn) Color.White.copy(alpha = 0.90f) else (if (isClean) Color.White.copy(alpha = 0.92f) else (if (orbitRingMode == OrbitRingMode.APPS) MatrixGreen else activeColor)),
            eyeGlowColor = if (!isGlowOn) Color.White.copy(alpha = 0.65f) else (if (isClean) activeColor else Color(0xFFFF0055)),
            bladeColor = if (!isGlowOn) Color.White.copy(alpha = 0.40f) else (if (isClean) Color.White.copy(alpha = 0.65f) else (if (orbitRingMode == OrbitRingMode.APPS) Color(0xFFFF0055) else NeonMagenta))
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      // 4. Bottom Favorites Dock
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp)
          .onGloballyPositioned { coords ->
            dockBoundsInRoot = coords.boundsInRoot()
          }
          .draggable(
            state = draggableState,
            orientation = Orientation.Vertical,
            onDragStarted = {
              dockDragAccumulatedY = 0f
              dockDrawerTriggered = false
            },
            onDragStopped = {
              dockDragAccumulatedY = 0f
              dockDrawerTriggered = false
            }
          )
      ) {
        FavoritesDock(
          favoriteApps = favoriteApps,
          dockApps = dockAppsList,
          onAppClick = { app ->
            if (onLaunchAppWithPosition != null) {
              onLaunchAppWithPosition(app, null)
            } else {
              onLaunchApp(app)
            }
          },
          onAppLongPress = { app -> dockActionTargetApp = app },
          isDraggingFromRing = draggedRingApp != null,
          isDropHighlighted = isHoveringDockDropZone,
          onOpenDrawer = onOpenDrawer,
          onOpenDialer = onOpenDialer,
          onOpenMessages = { HudIntents.launchMessages(context) },
          onOpenBrowser = { HudIntents.launchBrowser(context) }
        )
      }
    }

    // App Search Dialog Overlay
    if (showSearchDialog) {
      AppSearchDialog(
        apps = apps,
        onDismiss = { showSearchDialog = false },
        onLaunchApp = { app ->
          edgePanelRepo?.recordSearchedApp(app.packageName)
          if (onLaunchAppWithPosition != null) {
            onLaunchAppWithPosition(app, null)
          } else {
            onLaunchApp(app)
          }
        },
        onWebSearch = { query ->
          HudIntents.launchBrowser(context, "https://www.google.com/search?q=${Uri.encode(query)}")
        }
      )
    }

    // Fallback Sci-Fi App Actions Sheet if OrbitHudScreen is rendered without MaxHomeController
    fallbackSheetApp?.let { targetApp ->
      com.cyberos.nexuslauncher.home.AppActionsDialog(
        pkg = targetApp.packageName,
        label = targetApp.displayName,
        locked = false,
        showRemoveFromRing = true,
        showAddToDock = true,
        isInDock = targetApp.packageName in activeStore.dockApps,
        onAction = { action ->
          when (action) {
            com.cyberos.nexuslauncher.gestures.DragTargetId.APP_INFO -> {
              HudIntents.launchAppDetails(context, targetApp.packageName)
            }
            com.cyberos.nexuslauncher.gestures.DragTargetId.PLAY_STORE -> {
              try {
                context.startActivity(
                  Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=${targetApp.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
              } catch (_: Exception) {
                try {
                  context.startActivity(
                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://play.google.com/store/apps/details?id=${targetApp.packageName}"))
                      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                  )
                } catch (_: Exception) {}
              }
            }
            com.cyberos.nexuslauncher.gestures.DragTargetId.UNINSTALL -> {
              try {
                context.startActivity(
                  Intent(Intent.ACTION_DELETE, android.net.Uri.parse("package:${targetApp.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
              } catch (_: Exception) {}
            }
            com.cyberos.nexuslauncher.gestures.DragTargetId.ADD_TO_DOCK -> {
              if (targetApp.packageName in activeStore.dockApps) {
                activeStore.removeDockApp(targetApp.packageName)
              } else {
                activeStore.addDockApps(listOf(targetApp.packageName))
              }
            }
            com.cyberos.nexuslauncher.gestures.DragTargetId.REMOVE -> {
              if (targetApp.isFavorite) {
                appsRepo?.toggleFavorite(targetApp.packageName)
              }
              val updated = removedRingPackages + targetApp.packageName
              removedRingPackages = updated
              removedFromRingPrefs.edit().putStringSet("removed_packages", updated).apply()
            }
            else -> Unit
          }
        },
        onDismiss = { fallbackSheetApp = null }
      )
    }

    // Music & Video Apps Connection Dialog
    if (showMusicAppsDialog) {
      MusicVideoAppsDialog(
        allApps = apps,
        connectedPackage = mediaState.connectedPackage,
        onSelectApp = { selectedApp ->
          mediaState.connectApp(selectedApp)
          showMusicAppsDialog = false
          if (onLaunchAppWithPosition != null) {
            onLaunchAppWithPosition(selectedApp, null)
          } else {
            onLaunchApp(selectedApp)
          }
        },
        onOpenSystemMusicFallback = {
          mediaState.toggleVisualizer(true)
          launchFallbackMediaPlayer(context)
        },
        onDismiss = { showMusicAppsDialog = false }
      )
    }

    // Google Workspace Quick Hub Dialog
    if (showGoogleWorkspaceDialog) {
      GoogleWorkspaceDialog(
        onSelectEntry = { entry ->
          HudIntents.launchGoogleWorkspaceApp(context, entry)
        },
        onDismiss = { showGoogleWorkspaceDialog = false }
      )
    }

    // Long-press quick action dialog for Bottom Dock apps
    dockActionTargetApp?.let { targetApp ->
      DockAppQuickActionDialog(
        app = targetApp,
        onLaunch = {
          if (onLaunchAppWithPosition != null) {
            onLaunchAppWithPosition(targetApp, null)
          } else {
            onLaunchApp(targetApp)
          }
        },
        onRemoveFromDock = {
          activeStore.removeDockApp(targetApp.packageName)
        },
        onDismiss = { dockActionTargetApp = null }
      )
    }

    // Floating drag ghost when dragging an app from the Orbit Ring to the Bottom Dock
    val activeDragApp = draggedRingApp
    val activeDragPointer = dragPointerInRoot
    if (activeDragApp != null && activeDragPointer != null) {
      val ghostHalfPx = with(density) { 28.dp.toPx() }
      val ghostBitmap = activeDragApp.bitmapIcon ?: com.cyberos.nexuslauncher.data.rememberAppIcon(activeDragApp.packageName)
      Box(
        modifier = Modifier
          .offset {
            androidx.compose.ui.unit.IntOffset(
              (activeDragPointer.x - rootOriginInRoot.x - ghostHalfPx).toInt(),
              (activeDragPointer.y - rootOriginInRoot.y - ghostHalfPx).toInt()
            )
          }
          .size(56.dp)
          .clip(CircleShape)
          .background(if (isHoveringDockDropZone) activeColor.copy(alpha = 0.28f) else CyberBlack.copy(alpha = 0.85f))
          .border(2.dp, if (isHoveringDockDropZone) activeColor else Color.White, CircleShape)
          .testTag("orbit_ring_drag_ghost"),
        contentAlignment = Alignment.Center
      ) {
        if (ghostBitmap != null) {
          Image(
            bitmap = ghostBitmap,
            contentDescription = activeDragApp.displayName,
            modifier = Modifier.size(38.dp)
          )
        } else {
          Icon(
            imageVector = Icons.Default.Apps,
            contentDescription = activeDragApp.displayName,
            tint = Color.White,
            modifier = Modifier.size(28.dp)
          )
        }
      }
    }

    // Dynamic Sci-Fi Hacker Animation Overlay
    HackerAnimationOverlay(
      effectType = activeHackerEffect,
      onComplete = {
        val action = pendingHackerAction
        pendingHackerAction = null
        activeHackerEffect = null
        action?.invoke()
      },
      settings = launcherPrefs
    )
  }
}


