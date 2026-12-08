package com.cyberos.nexuslauncher.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.cyberos.nexuslauncher.LauncherScreen
import com.cyberos.nexuslauncher.ai.AIChatScreen
import com.cyberos.nexuslauncher.ai.AIDeviceContext
import com.cyberos.nexuslauncher.ai.AIRepository
import com.cyberos.nexuslauncher.ai.FloatingAIChatHead
import com.cyberos.nexuslauncher.ai.LauncherActionCommand
import com.cyberos.nexuslauncher.ai.LauncherActionType
import com.cyberos.nexuslauncher.assistivetouch.AssistiveTouchAction
import com.cyberos.nexuslauncher.assistivetouch.AssistiveTouchFloatingButton
import com.cyberos.nexuslauncher.assistivetouch.AssistiveTouchManager
import com.cyberos.nexuslauncher.assistivetouch.AssistiveTouchPanel
import com.cyberos.nexuslauncher.assistivetouch.DeviceInfoDialog
import com.cyberos.nexuslauncher.data.AppInfo
import com.cyberos.nexuslauncher.dialer.ContactsRepository
import com.cyberos.nexuslauncher.dialer.HackerDialerScreen
import com.cyberos.nexuslauncher.dialer.TelecomCallRepository
import com.cyberos.nexuslauncher.drawer.AppDrawerScreen
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.drawer.InstalledAppsRepository
import com.cyberos.nexuslauncher.edgepanel.EdgePanelRepository
import com.cyberos.nexuslauncher.edgepanel.LauncherLayoutMode
import com.cyberos.nexuslauncher.edgepanel.RadialEdgePanel
import com.cyberos.nexuslauncher.gamebooster.GameBoosterDashboard
import com.cyberos.nexuslauncher.gamebooster.GameBoosterManager
import com.cyberos.nexuslauncher.grid.GridLayoutScreen
import com.cyberos.nexuslauncher.home.HomeMode
import com.cyberos.nexuslauncher.home.MaxHomeLayer
import com.cyberos.nexuslauncher.home.MaxOverlays
import com.cyberos.nexuslauncher.home.MaxScreen
import com.cyberos.nexuslauncher.home.rememberMaxHome
import com.cyberos.nexuslauncher.hud.CyberAppLaunchOverlay
import com.cyberos.nexuslauncher.hud.CyberLaunchRequest
import com.cyberos.nexuslauncher.hud.HudIntents
import com.cyberos.nexuslauncher.hud.OrbitHudScreen
import com.cyberos.nexuslauncher.hud.OrbitRingMode
import com.cyberos.nexuslauncher.hud.PullDownSearchOverlay
import com.cyberos.nexuslauncher.hud.RamBoosterRepository
import com.cyberos.nexuslauncher.hud.WeatherRepository
import com.cyberos.nexuslauncher.newsfeed.RssFeedPopup
import com.cyberos.nexuslauncher.newsfeed.RssRepository
import com.cyberos.nexuslauncher.rambooster.RamBoosterScreen
import com.cyberos.nexuslauncher.settings.LauncherSettingsRepository
import com.cyberos.nexuslauncher.settings.LauncherSettingsScreen
import com.cyberos.nexuslauncher.settings.SettingsSectionType
import com.cyberos.nexuslauncher.settings.SettingsViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.LocalThemeAssets
import com.cyberos.nexuslauncher.ui.theme.ThemeCatalog
import com.cyberos.nexuslauncher.voice.VoiceAssistantController
import com.cyberos.nexuslauncher.voice.VoiceAssistantEntryPoint
import com.cyberos.nexuslauncher.voice.VoiceCommandExecutor
import kotlinx.coroutines.launch

@Composable
fun LauncherRoot(
  weatherRepo: WeatherRepository,
  ramRepo: RamBoosterRepository,
  appsRepo: InstalledAppsRepository,
  contactsRepo: ContactsRepository,
  callRepo: TelecomCallRepository,
  rssRepo: RssRepository,
  voiceController: VoiceAssistantController,
  settingsRepo: LauncherSettingsRepository,
  gameBoosterManager: GameBoosterManager,
  openFaceGuardSignal: Int = 0,
  onLaunchApp: (AppItem) -> Unit
) {
  val scope = rememberCoroutineScope()
  val apps by appsRepo.appsList.collectAsState()
  val launcherPrefs by settingsRepo.settings.collectAsState()
  val maxHome = rememberMaxHome()
  var currentScreen by remember { mutableStateOf(LauncherScreen.HUD) }
  var pendingSettingsSection by remember { mutableStateOf<SettingsSectionType?>(null) }
  LaunchedEffect(openFaceGuardSignal) {
    if (openFaceGuardSignal > 0) {
      pendingSettingsSection = SettingsSectionType.FACE_GUARD
      currentScreen = LauncherScreen.SETTINGS
    }
  }
  var isSystemOrbitMode by remember { mutableStateOf(false) }
  var activeCyberLaunch by remember { mutableStateOf<CyberLaunchRequest?>(null) }

  val hiddenSet = maxHome.store.hidden.toSet()
  val customNamesMap = maxHome.store.customNames.toMap()
  val iconStampMap = maxHome.store.iconStamp.toMap()
  val customIconBitmaps by produceState<Map<String, ImageBitmap>>(
    initialValue = emptyMap(),
    apps,
    iconStampMap
  ) {
    value = withContext(Dispatchers.IO) {
      val map = HashMap<String, ImageBitmap>()
      apps.forEach { app ->
        val f = maxHome.store.iconFile(app.packageName)
        if (f.exists()) {
          runCatching { BitmapFactory.decodeFile(f.path)?.asImageBitmap() }
            .getOrNull()
            ?.let { map[app.packageName] = it }
        }
      }
      map
    }
  }
  val customizedApps = remember(apps, hiddenSet, customNamesMap, customIconBitmaps) {
    apps.filter { it.packageName !in hiddenSet }.map { app ->
      val customName = customNamesMap[app.packageName]
      val customBmp = customIconBitmaps[app.packageName]
      if (customName != null || customBmp != null) {
        app.copy(
          customLabel = customName ?: app.customLabel,
          bitmapIcon = customBmp ?: app.bitmapIcon
        )
      } else app
    }
  }
  val appInfos = remember(apps) {
    apps.map { AppInfo(pkg = it.packageName, label = it.label, installTime = it.installTime) }
  }

  val assistiveManager = remember { AssistiveTouchManager(weatherRepo.context) }
  DisposableEffect(assistiveManager) {
    onDispose {
      assistiveManager.destroy()
    }
  }
  val assistiveConfig by assistiveManager.config.collectAsState()
  val isPanelOpen by assistiveManager.isPanelOpen.collectAsState()
  val showDeviceInfo by assistiveManager.showDeviceInfoDialog.collectAsState()
  val deviceSpecs by assistiveManager.deviceSpecs.collectAsState()

  // Right Edge Swipe Radial / Curved Panel System (Image 1 Arc Layout)
  var isRadialArcPanelOpen by remember { mutableStateOf(false) }
  var isPullDownSearchOpen by remember { mutableStateOf(false) }
  var autoFocusHomeSearch by remember { mutableStateOf(false) }
  val edgePanelRepo = remember { EdgePanelRepository(weatherRepo.context) }
  val recentlySearchedApps by edgePanelRepo.recentlySearchedApps.collectAsState()
  val settingsViewModel: SettingsViewModel = viewModel(
    factory = SettingsViewModel.Factory(edgePanelRepo)
  )
  val edgeConfig by edgePanelRepo.config.collectAsState()
  val iconSizeDp by settingsViewModel.iconSizeDp.collectAsState()
  val textSizeSp by settingsViewModel.textSizeSp.collectAsState()
  val currentLayout by settingsViewModel.currentLayout.collectAsState()
  val showAppLabels by settingsViewModel.showAppLabels.collectAsState()

  // AI Agent System
  val aiRepository = remember { AIRepository(weatherRepo.context) }
  val isFloatingAIWindowOpen by aiRepository.isFloatingWindowOpen.collectAsState()
  val ramInfo by ramRepo.ramState.collectAsState()

  val deviceContext = remember(ramInfo, deviceSpecs) {
    AIDeviceContext(
      ramTotalMb = ramInfo.totalMemMb,
      ramUsedMb = ramInfo.usedMemMb,
      ramAvailMb = ramInfo.availMemMb,
      ramPercentage = ramInfo.usedPercentage,
      batteryPercent = deviceSpecs.batteryPercent,
      batteryTempCelsius = deviceSpecs.batteryTempCelsius,
      isCharging = deviceSpecs.isCharging,
      cpuCores = deviceSpecs.cpuCores,
      networkType = deviceSpecs.networkType,
      androidVersion = deviceSpecs.androidVersion,
      deviceModel = deviceSpecs.deviceModel
    )
  }

  val handleAICommand: (LauncherActionCommand) -> Unit = { cmd ->
    when (cmd.actionType) {
      LauncherActionType.OPEN_GAME_BOOSTER -> currentScreen = LauncherScreen.GAME_BOOSTER
      LauncherActionType.OPEN_RAM_BOOSTER -> currentScreen = LauncherScreen.RAM_BOOSTER
      LauncherActionType.BOOST_RAM -> {
        scope.launch {
          val freed = ramRepo.boostRam()
          assistiveManager.showToast("⚡ RAM Boosted! Freed ${freed} MB")
        }
      }
      LauncherActionType.OPEN_ASSISTIVE_TOUCH -> assistiveManager.openPanel()
      LauncherActionType.OPEN_BRIGHTNESS -> assistiveManager.executeAction(AssistiveTouchAction.BRIGHTNESS, scope)
      LauncherActionType.TOGGLE_FLASHLIGHT -> assistiveManager.executeAction(AssistiveTouchAction.FLASHLIGHT, scope)
      LauncherActionType.LOCK_SCREEN -> assistiveManager.executeAction(AssistiveTouchAction.LOCK_SCREEN, scope)
      LauncherActionType.OPEN_APP_DRAWER -> currentScreen = LauncherScreen.DRAWER
      LauncherActionType.OPEN_SETTINGS -> currentScreen = LauncherScreen.SETTINGS
      LauncherActionType.OPEN_NOTIFICATIONS -> assistiveManager.executeAction(AssistiveTouchAction.NOTIFICATIONS, scope)
      LauncherActionType.OPEN_QUICK_SETTINGS -> assistiveManager.executeAction(AssistiveTouchAction.QUICK_SETTINGS, scope)
      LauncherActionType.ANALYZE_DEVICE_PERFORMANCE -> {
        // Output is returned directly in AI text
      }
    }
  }

  val rawLaunch: (AppItem, Offset?) -> Unit = { app, center ->
    if (launcherPrefs.cyberLaunchAnimEnabled) {
      activeCyberLaunch = CyberLaunchRequest(
        app = app,
        centerInRoot = center,
        timestamp = System.currentTimeMillis()
      )
    } else {
      onLaunchApp(app)
    }
  }

  val initiateLaunch: (AppItem, Offset?) -> Unit = { app, center ->
    maxHome.launch(app.packageName) {
      rawLaunch(app, center)
    }
  }

  val voiceExecutor = remember(apps) {
    VoiceCommandExecutor(
      context = weatherRepo.context,
      apps = apps,
      ramRepo = ramRepo,
      weatherRepo = weatherRepo,
      callRepo = callRepo,
      contactsRepo = contactsRepo,
      scope = scope
    )
  }

  LaunchedEffect(Unit) {
    appsRepo.loadApps()
    weatherRepo.refreshWeather()
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  var hasLockGestureEnabled by remember { mutableStateOf(false) }

  LaunchedEffect(lifecycleOwner) {
    // অ্যাপ স্ক্রিনে থাকলেই চলবে, ব্যাকগ্রাউন্ডে গেলে নিজে থেকে থামবে
    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
      gameBoosterManager.setForegroundActive(true)
      try {
        while (true) {
          // Binder কলগুলো মেইন থ্রেডের বাইরে
          val snapshot = withContext(Dispatchers.IO) {
            ramRepo.refreshAsync()
            assistiveManager.refreshDeviceSpecsAsync()
            com.cyberos.nexuslauncher.security.AccessibilityLockRepository.isServiceEnabled(weatherRepo.context)
          }
          hasLockGestureEnabled = snapshot
          delay(5000)
        }
      } finally {
        gameBoosterManager.setForegroundActive(false)
      }
    }
  }

  // Listen for newly installed / removed apps in real time so "NEWLY INSTALLED APPS" stays updated
  DisposableEffect(weatherRepo.context) {
    val pkgReceiver = object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        scope.launch {
          appsRepo.loadApps()
        }
      }
    }
    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_PACKAGE_ADDED)
      addAction(Intent.ACTION_PACKAGE_REMOVED)
      addAction(Intent.ACTION_PACKAGE_CHANGED)
      addDataScheme("package")
    }
    try {
      androidx.core.content.ContextCompat.registerReceiver(
        weatherRepo.context,
        pkgReceiver,
        filter,
        androidx.core.content.ContextCompat.RECEIVER_EXPORTED
      )
    } catch (_: Exception) {
      try {
        weatherRepo.context.registerReceiver(pkgReceiver, filter)
      } catch (_: Exception) {}
    }
    onDispose {
      try {
        weatherRepo.context.unregisterReceiver(pkgReceiver)
      } catch (_: Exception) {}
    }
  }

  val hasMaxModalOpen = maxHome.popupAt != null ||
    maxHome.showAddApps ||
    maxHome.showCreateFolder ||
    maxHome.openFolderId != null ||
    maxHome.actionsFor != null ||
    maxHome.editFor != null ||
    maxHome.pendingLaunch != null ||
    maxHome.screen != MaxScreen.NONE

  BackHandler(
    enabled = hasMaxModalOpen || isPullDownSearchOpen || isFloatingAIWindowOpen || isRadialArcPanelOpen || isPanelOpen || showDeviceInfo || currentScreen != LauncherScreen.HUD
  ) {
    when {
      maxHome.pendingLaunch != null -> {
        maxHome.pendingLaunch = null
        maxHome.pendingLaunchAction = null
      }
      maxHome.editFor != null -> maxHome.editFor = null
      maxHome.actionsFor != null -> maxHome.actionsFor = null
      maxHome.openFolderId != null -> maxHome.openFolderId = null
      maxHome.showAddApps -> maxHome.showAddApps = false
      maxHome.showCreateFolder -> maxHome.showCreateFolder = false
      maxHome.popupAt != null -> maxHome.popupAt = null
      maxHome.screen != MaxScreen.NONE -> maxHome.screen = MaxScreen.NONE
      isPullDownSearchOpen -> isPullDownSearchOpen = false
      isFloatingAIWindowOpen -> aiRepository.setFloatingWindowOpen(false)
      isRadialArcPanelOpen -> isRadialArcPanelOpen = false
      showDeviceInfo -> assistiveManager.setShowDeviceInfoDialog(false)
      isPanelOpen -> assistiveManager.closePanel()
      currentScreen != LauncherScreen.HUD -> currentScreen = LauncherScreen.HUD
    }
  }

  val theme = LauncherTheme.colors

  CompositionLocalProvider(
    LocalThemeAssets provides ThemeCatalog.byCode(launcherPrefs.homeWallpaperCode)
  ) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(theme.background)
  ) {
    if (currentScreen == LauncherScreen.HUD) {
      MaxHomeLayer(
        controller = maxHome,
        homeMode = if (isSystemOrbitMode) HomeMode.SWITCH else HomeMode.RING,
        apps = apps,
        onOpenSettings = { currentScreen = LauncherScreen.SETTINGS },
        onLaunchPkg = { pkg ->
          val targetApp = customizedApps.find { it.packageName == pkg }
            ?: AppItem(packageName = pkg, activityName = "", label = pkg)
          rawLaunch(targetApp, null)
        },
        showOverlays = false
      ) {
        androidx.compose.animation.AnimatedContent(
          targetState = currentLayout,
          transitionSpec = {
            if (launcherPrefs.hackerAnimEnabled && launcherPrefs.orbitZoomTransitionEnabled) {
              (androidx.compose.animation.scaleIn(initialScale = 0.30f, animationSpec = androidx.compose.animation.core.tween(380, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + fadeIn(animationSpec = androidx.compose.animation.core.tween(350)))
                .togetherWith(androidx.compose.animation.scaleOut(targetScale = 0.20f, animationSpec = androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)) + fadeOut(animationSpec = androidx.compose.animation.core.tween(220)))
            } else {
              fadeIn(animationSpec = androidx.compose.animation.core.tween(120)) togetherWith fadeOut(animationSpec = androidx.compose.animation.core.tween(100))
            }
          },
          label = "layout_mode_transition"
        ) { layoutMode ->
          if (layoutMode == LauncherLayoutMode.GRID) {
            GridLayoutScreen(
              apps = customizedApps,
              iconSizeDp = iconSizeDp,
              textSizeSp = textSizeSp,
              showAppLabels = showAppLabels,
              settingsViewModel = settingsViewModel,
              onIconSizeChange = { newSize ->
                settingsViewModel.setIconSize(newSize)
              },
              onTextSizeChange = { newTextSize ->
                settingsViewModel.setTextSize(newTextSize)
              },
              onToggleShowAppLabels = {
                settingsViewModel.toggleAppLabels()
              },
              onSelectArcLayout = {
                settingsViewModel.selectOrbitLayout()
                isRadialArcPanelOpen = true
              },
              onSelectGridLayout = {
                settingsViewModel.selectGridLayout()
              },
              onLaunchApp = { app -> initiateLaunch(app, null) },
              onOpenSearch = { autoFocusHomeSearch = true },
              onOpenSettings = { currentScreen = LauncherScreen.SETTINGS },
              accentColor = edgeConfig.theme.primaryColor,
              homeWallpaperCode = launcherPrefs.homeWallpaperCode,
              homeWallpaperOpacity = launcherPrefs.homeWallpaperOpacity,
              onBackToOrbit = {
                settingsViewModel.selectOrbitLayout()
              }
            )
          } else {
            OrbitHudScreen(
              apps = customizedApps,
              weatherRepo = weatherRepo,
              ramRepo = ramRepo,
              settingsRepo = settingsRepo,
              appsRepo = appsRepo,
              edgePanelRepo = edgePanelRepo,
              onOpenDrawer = { currentScreen = LauncherScreen.DRAWER },
              onOpenDialer = { currentScreen = LauncherScreen.DIALER },
              onOpenVoice = { currentScreen = LauncherScreen.AI_CHAT },
              onOpenNews = { currentScreen = LauncherScreen.NEWS_FEED },
              onOpenSettings = { currentScreen = LauncherScreen.SETTINGS },
              onOpenGameBooster = { currentScreen = LauncherScreen.GAME_BOOSTER },
              onOpenAssistiveTouch = { assistiveManager.openPanel() },
              onOpenRadialArcPanel = { isRadialArcPanelOpen = true },
              onOpenPullDownSearch = { isPullDownSearchOpen = true },
              onLaunchAppWithPosition = initiateLaunch,
              onLaunchApp = { app -> initiateLaunch(app, null) },
              autoFocusSearch = autoFocusHomeSearch,
              onSearchFocused = { autoFocusHomeSearch = false },
              maxHomeController = maxHome,
              onOrbitModeChanged = { isSystemOrbitMode = it == OrbitRingMode.SYSTEM },
              voiceController = voiceController,
              voiceExecutor = voiceExecutor,
              deviceContext = deviceContext,
              onExecuteAICommand = handleAICommand
            )
          }
        }
      }
    } else {
      AnimatedContent(
        targetState = currentScreen,
        transitionSpec = {
          if (targetState == LauncherScreen.DRAWER || initialState == LauncherScreen.DRAWER) {
            (slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(320)) + fadeIn(animationSpec = tween(300)))
              .togetherWith(slideOutHorizontally(targetOffsetX = { -it }, animationSpec = tween(280)) + fadeOut(animationSpec = tween(250)))
          } else {
            fadeIn() togetherWith fadeOut()
          }
        },
        label = "screen_transition"
      ) { screen ->
        when (screen) {
          LauncherScreen.DRAWER -> {
            AppDrawerScreen(
              apps = customizedApps,
              onCloseDrawer = { currentScreen = LauncherScreen.HUD },
              onLaunchApp = { app ->
                currentScreen = LauncherScreen.HUD
                initiateLaunch(app, null)
              },
              onLaunchAppWithPosition = { app, offset ->
                currentScreen = LauncherScreen.HUD
                initiateLaunch(app, offset)
              },
              onToggleFavorite = { app -> appsRepo.toggleFavorite(app.packageName) },
              onRenameApp = { pkg, newName ->
                maxHome.store.setName(pkg, newName)
                appsRepo.renameApp(pkg, newName)
              },
              onSetCategory = { pkg, cat -> appsRepo.setCategory(pkg, cat) },
              onOpenMaxActions = { app -> maxHome.actionsFor = app.packageName }
            )
          }

          LauncherScreen.DIALER -> {
            HackerDialerScreen(
              store = maxHome.store,
              onClose = { currentScreen = LauncherScreen.HUD }
            )
          }

          LauncherScreen.VOICE_ASSISTANT, LauncherScreen.AI_CHAT -> {
            AIChatScreen(
              aiRepository = aiRepository,
              deviceContext = deviceContext,
              voiceController = voiceController,
              onExecuteCommand = handleAICommand,
              onClose = { currentScreen = LauncherScreen.HUD }
            )
          }

          LauncherScreen.NEWS_FEED -> {
            RssFeedPopup(
              rssRepo = rssRepo,
              onClose = { currentScreen = LauncherScreen.HUD }
            )
          }

          LauncherScreen.SETTINGS -> {
            LauncherSettingsScreen(
              settingsRepo = settingsRepo,
              assistiveManager = assistiveManager,
              ramRepo = ramRepo,
              gameBoosterManager = gameBoosterManager,
              aiRepository = aiRepository,
              edgePanelRepo = edgePanelRepo,
              settingsViewModel = settingsViewModel,
              installedApps = apps,
              maxStore = maxHome.store,
              initialSection = pendingSettingsSection,
              onLaunchApp = { app -> initiateLaunch(app, null) },
              onOpenGameBooster = { currentScreen = LauncherScreen.GAME_BOOSTER },
              onOpenRamBooster = { currentScreen = LauncherScreen.RAM_BOOSTER },
              onOpenAIChat = { currentScreen = LauncherScreen.AI_CHAT },
              onClose = {
                pendingSettingsSection = null
                currentScreen = LauncherScreen.HUD
              },
              onTestLaunch = {
                initiateLaunch(
                  AppItem(
                    packageName = "com.cyberos.preview",
                    activityName = "",
                    label = "TERMINAL // CYBER.OS"
                  ),
                  null
                )
              }
            )
          }

          LauncherScreen.GAME_BOOSTER -> {
            GameBoosterDashboard(
              manager = gameBoosterManager,
              allInstalledApps = apps,
              onClose = { currentScreen = LauncherScreen.HUD },
              onLaunchGameApp = { game ->
                val targetApp = apps.find { it.packageName == game.packageName }
                  ?: AppItem(
                    packageName = game.packageName,
                    activityName = "",
                    label = game.appName
                  )
                initiateLaunch(targetApp, null)
              }
            )
          }

          LauncherScreen.RAM_BOOSTER -> {
            RamBoosterScreen(
              ramRepo = ramRepo,
              onClose = { currentScreen = LauncherScreen.HUD }
            )
          }

          LauncherScreen.PREMIUM_THEMES -> {
            com.cyberos.nexuslauncher.ui.theme.PremiumThemesScreen(
              settingsRepo = settingsRepo,
              onClose = { currentScreen = LauncherScreen.HUD },
              showTopBar = true,
              onOpenCustomizer = { currentScreen = LauncherScreen.SETTINGS }
            )
          }

          else -> Unit
        }
      }
    }

    // Fullscreen Futuristic Cyber/Hacker App Opening Animation Overlay
    CyberAppLaunchOverlay(
      request = activeCyberLaunch,
      settings = launcherPrefs,
      onComplete = { app ->
        activeCyberLaunch = null
        if (app.packageName != "com.cyberos.preview") {
          onLaunchApp(app)
        }
      }
    )

    val isFloatingAIHeadEnabled by aiRepository.floatingChatHeadEnabled.collectAsState()

    val handleToggleFloatingAI: () -> Unit = {
      val willEnable = !aiRepository.floatingChatHeadEnabled.value
      aiRepository.setFloatingChatHeadEnabled(willEnable)
      if (willEnable) {
        aiRepository.setFloatingWindowOpen(false)
        assistiveManager.closePanel()
        assistiveManager.showToast("💬 Floating AI Chat Head চালু করা হয়েছে! (নিচে টেনে ক্লোজ করতে পারবেন)")
      } else {
        aiRepository.setFloatingWindowOpen(false)
        assistiveManager.showToast("💬 Floating AI বন্ধ করা হয়েছে")
      }
    }

    // Global Floating Assistive Touch Button
    AssistiveTouchFloatingButton(
      config = assistiveConfig,
      onGesture = { gesture ->
        val assignedAction = assistiveConfig.gestureActionMap[gesture] ?: gesture.defaultAction
        assistiveManager.executeAction(
          action = assignedAction,
          scope = scope,
          ramRepo = ramRepo,
          onNavigateToGameBooster = { currentScreen = LauncherScreen.GAME_BOOSTER },
          onNavigateToAIChat = { currentScreen = LauncherScreen.AI_CHAT },
          onNavigateToSettings = { currentScreen = LauncherScreen.SETTINGS },
          onNavigateToAppDrawer = { currentScreen = LauncherScreen.DRAWER },
          onToggleFloatingAI = handleToggleFloatingAI
        )
      },
      onPositionChanged = { px, py ->
        assistiveManager.updatePosition(px, py)
      }
    )

    // Modern Animated Floating Assistive Touch Control Panel
    AssistiveTouchPanel(
      isOpen = isPanelOpen,
      config = assistiveConfig,
      manager = assistiveManager,
      installedApps = customizedApps,
      onActionClicked = { action ->
        assistiveManager.executeAction(
          action = action,
          scope = scope,
          ramRepo = ramRepo,
          onNavigateToGameBooster = { currentScreen = LauncherScreen.GAME_BOOSTER },
          onNavigateToAIChat = { currentScreen = LauncherScreen.AI_CHAT },
          onNavigateToSettings = { currentScreen = LauncherScreen.SETTINGS },
          onNavigateToAppDrawer = { currentScreen = LauncherScreen.DRAWER },
          onToggleFloatingAI = handleToggleFloatingAI
        )
      },
      onAppClicked = { pkg ->
        val targetApp = customizedApps.find { it.packageName == pkg } ?: AppItem(packageName = pkg, activityName = "", label = pkg)
        initiateLaunch(targetApp, null)
      },
      onOpenSettings = {
        currentScreen = LauncherScreen.SETTINGS
      },
      onOpenAIChat = {
        currentScreen = LauncherScreen.AI_CHAT
      },
      isFloatingAIActive = isFloatingAIHeadEnabled,
      onToggleFloatingAI = handleToggleFloatingAI,
      onClose = {
        assistiveManager.closePanel()
      }
    )

    // Device Information Dialog
    if (showDeviceInfo) {
      DeviceInfoDialog(
        specs = deviceSpecs,
        onDismiss = { assistiveManager.setShowDeviceInfoDialog(false) },
        onRamBoost = {
          assistiveManager.executeAction(
            action = com.cyberos.nexuslauncher.assistivetouch.AssistiveTouchAction.RAM_BOOSTER,
            scope = scope,
            ramRepo = ramRepo
          )
        }
      )
    }

    // Messenger-style Floating AI Chat Head & Mini Floating Chat Window
    FloatingAIChatHead(
      aiRepository = aiRepository,
      deviceContext = deviceContext,
      voiceController = voiceController,
      onOpenFullScreenChat = {
        currentScreen = LauncherScreen.AI_CHAT
      },
      onExecuteCommand = handleAICommand
    )

    // Advanced Right Edge Swipe Curved / Radial Launcher Panel
    RadialEdgePanel(
      config = edgeConfig,
      repository = edgePanelRepo,
      settingsViewModel = settingsViewModel,
      installedApps = customizedApps,
      maxHome = maxHome,
      isExternalOpenRequested = isRadialArcPanelOpen,
      onRequestClose = { isRadialArcPanelOpen = false },
      onOpenRequest = { isRadialArcPanelOpen = true },
      onOpenHomeSearch = {
        isRadialArcPanelOpen = false
        currentScreen = LauncherScreen.HUD
        autoFocusHomeSearch = true
      },
      onLaunchApp = { app ->
        initiateLaunch(app, null)
      },
      onOpenAIChat = {
        currentScreen = LauncherScreen.AI_CHAT
      },
      onOpenGameBooster = {
        currentScreen = LauncherScreen.GAME_BOOSTER
      },
      onOpenAssistiveTouch = {
        assistiveManager.openPanel()
      },
      onOpenSettings = {
        currentScreen = LauncherScreen.SETTINGS
      }
    )

    // Home Screen Top-to-Bottom Pull-Down Search Overlay (Recently Searched & Newly Installed Apps)
    PullDownSearchOverlay(
      visible = isPullDownSearchOpen,
      apps = customizedApps,
      recentlySearchedPackages = recentlySearchedApps,
      onDismiss = { isPullDownSearchOpen = false },
      onLaunchApp = { app ->
        edgePanelRepo.recordAppLaunch(app.packageName)
        initiateLaunch(app, null)
      },
      onRecordSearchedApp = { pkg ->
        edgePanelRepo.recordSearchedApp(pkg)
      },
      onClearRecentlySearched = {
        edgePanelRepo.clearRecentlySearched()
      },
      onVoiceClick = {
        currentScreen = LauncherScreen.AI_CHAT
      },
      onWebSearch = { query ->
        val encoded = android.net.Uri.encode(query)
        HudIntents.launchBrowser(weatherRepo.context, "https://www.google.com/search?q=$encoded")
      }
    )

    // Root-level MAX Overlays: AppLockGate, AppActionsDialog, EditAppDialog, FolderDialog, Vault, Notes, Dialer
    MaxOverlays(
      c = maxHome,
      apps = appInfos,
      onOpenSettings = { currentScreen = LauncherScreen.SETTINGS },
      onLaunchPkg = { pkg ->
        val targetApp = customizedApps.find { it.packageName == pkg }
          ?: AppItem(packageName = pkg, activityName = "", label = pkg)
        rawLaunch(targetApp, null)
      }
    )
  }
  }
}
