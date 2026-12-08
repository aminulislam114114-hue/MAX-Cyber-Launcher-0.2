package com.cyberos.nexuslauncher.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.cyberos.nexuslauncher.ai.AIRepository
import com.cyberos.nexuslauncher.assistivetouch.AssistiveTouchManager
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.edgepanel.EdgePanelRepository
import com.cyberos.nexuslauncher.edgepanel.EdgePanelSettingsPage
import com.cyberos.nexuslauncher.faceguard.FaceGuardPrefs
import com.cyberos.nexuslauncher.faceguard.FaceGuardSettingsScreen
import com.cyberos.nexuslauncher.gamebooster.GameBoosterDashboard
import com.cyberos.nexuslauncher.gamebooster.GameBoosterManager
import com.cyberos.nexuslauncher.hud.RamBoosterRepository
import com.cyberos.nexuslauncher.i18n.LanguageManager
import com.cyberos.nexuslauncher.rambooster.RamBoosterScreen
import com.cyberos.nexuslauncher.service.ScreenLocker
import com.cyberos.nexuslauncher.ui.theme.ColorUtils
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.PremiumThemeCatalog
import com.cyberos.nexuslauncher.ui.theme.PremiumThemesScreen
import kotlin.math.roundToInt

private enum class SettingsFilterTab(val label: String) {
  ALL("ALL"),
  VISUALS("VISUALS"),
  ANIMATION("ANIMATION"),
  HUD_LAYOUT("HUD & LAYOUT"),
  SYSTEM("SYSTEM")
}

private data class SettingsModuleGroup(
  val headerTitle: String,
  val sections: List<SettingsSectionType>
)

@Composable
fun LauncherSettingsScreen(
  settingsRepo: LauncherSettingsRepository,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
  assistiveManager: AssistiveTouchManager? = null,
  ramRepo: RamBoosterRepository? = null,
  gameBoosterManager: GameBoosterManager? = null,
  aiRepository: AIRepository? = null,
  edgePanelRepo: EdgePanelRepository? = null,
  onOpenGameBooster: (() -> Unit)? = null,
  onOpenRamBooster: (() -> Unit)? = null,
  onOpenAIChat: (() -> Unit)? = null,
  onTestLaunch: () -> Unit = {},
  settingsViewModel: SettingsViewModel? = null,
  installedApps: List<AppItem> = emptyList(),
  onLaunchApp: (AppItem) -> Unit = {},
  maxStore: MaxStore? = null,
  initialSection: SettingsSectionType? = null
) {
  val context = LocalContext.current
  val effectiveAssistiveManager = assistiveManager ?: remember { AssistiveTouchManager(context) }
  if (assistiveManager == null) {
    DisposableEffect(effectiveAssistiveManager) {
      onDispose { effectiveAssistiveManager.destroy() }
    }
  }
  val effectiveRamRepo = ramRepo ?: remember { RamBoosterRepository(context) }
  val effectiveGameBoosterManager = gameBoosterManager ?: remember { GameBoosterManager(context) }
  if (gameBoosterManager == null) {
    DisposableEffect(effectiveGameBoosterManager) {
      onDispose { effectiveGameBoosterManager.destroy() }
    }
  }
  val effectiveAiRepo = aiRepository ?: remember { AIRepository(context) }
  val effectiveEdgePanelRepo = edgePanelRepo ?: remember { EdgePanelRepository(context) }
  val effectiveMaxStore = maxStore ?: remember(context) { MaxStore.get(context) }

  val theme = LauncherTheme.colors
  val settings by settingsRepo.settings.collectAsState()
  val activeHomeTheme = remember(settings.homeWallpaperCode) {
    PremiumThemeCatalog.resolveActiveTheme(context, settings.homeWallpaperCode)
  }
  val activeHomeThemeLabel = if (settings.homeWallpaperCode == "0") {
    "Default"
  } else {
    "${activeHomeTheme.name} • #${activeHomeTheme.code}"
  }
  val assistiveConfig by effectiveAssistiveManager.config.collectAsState()
  val edgeConfig by effectiveEdgePanelRepo.config.collectAsState()
  val faceGuardVersion by FaceGuardPrefs.stateVersion.collectAsState()
  val haptic = LocalHapticFeedback.current

  var currentSubPage by remember { mutableStateOf<SettingsSectionType?>(initialSection) }
  androidx.compose.runtime.LaunchedEffect(initialSection) {
    if (initialSection != null) {
      currentSubPage = initialSection
    }
  }
  var selectedTab by remember { mutableStateOf(SettingsFilterTab.ALL) }

  BackHandler(enabled = true) {
    if (currentSubPage != null) {
      currentSubPage = null
    } else {
      onClose()
    }
  }

  val allModuleGroups = remember {
    listOf(
      SettingsModuleGroup(
        headerTitle = "Appearance & Visuals",
        sections = listOf(
          SettingsSectionType.PREMIUM_THEMES,
          SettingsSectionType.THEME,
          SettingsSectionType.FONT_OPTIONS,
          SettingsSectionType.LANGUAGE
        )
      ),
      SettingsModuleGroup(
        headerTitle = "Animation & Transitions",
        sections = listOf(
          SettingsSectionType.HACKER_ANIMATION,
          SettingsSectionType.APP_OPENING,
          SettingsSectionType.SOUND_EFFECTS
        )
      ),
      SettingsModuleGroup(
        headerTitle = "HUD, Orbit & Navigation",
        sections = listOf(
          SettingsSectionType.ORBIT_RING,
          SettingsSectionType.HUD_INTERFACE,
          SettingsSectionType.EDGE_PANEL,
          SettingsSectionType.ASSISTIVE_TOUCH
        )
      ),
      SettingsModuleGroup(
        headerTitle = "System & Performance",
        sections = listOf(
          SettingsSectionType.AI_AGENT,
          SettingsSectionType.GAME_BOOSTER,
          SettingsSectionType.RAM_BOOSTER,
          SettingsSectionType.SYSTEM_RESET
        )
      ),
      SettingsModuleGroup(
        headerTitle = "Security & Privacy",
        sections = listOf(
          SettingsSectionType.FACE_GUARD,
          SettingsSectionType.APP_LOCK,
          SettingsSectionType.HIDDEN_VAULT
        )
      )
    )
  }

  val visibleGroups = remember(selectedTab, allModuleGroups) {
    when (selectedTab) {
      SettingsFilterTab.ALL -> allModuleGroups
      SettingsFilterTab.VISUALS -> listOf(allModuleGroups[0])
      SettingsFilterTab.ANIMATION -> listOf(allModuleGroups[1])
      SettingsFilterTab.HUD_LAYOUT -> listOf(allModuleGroups[2])
      SettingsFilterTab.SYSTEM -> listOf(allModuleGroups[3], allModuleGroups[4])
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(CyberSettingsPalette.Background)
      .statusBarsPadding()
      .navigationBarsPadding()
      .testTag("launcher_settings_root")
  ) {
    AnimatedContent(
      targetState = currentSubPage,
      transitionSpec = {
        if (targetState != null) {
          (slideInHorizontally(tween(240)) { width -> width / 4 } + fadeIn(tween(200))) togetherWith
            (slideOutHorizontally(tween(200)) { width -> -width / 4 } + fadeOut(tween(180)))
        } else {
          (slideInHorizontally(tween(240)) { width -> -width / 4 } + fadeIn(tween(200))) togetherWith
            (slideOutHorizontally(tween(200)) { width -> width / 4 } + fadeOut(tween(180)))
        }
      },
      label = "settings_navigation_transition"
    ) { subPage ->
      if (subPage == null) {
        // ========================================================
        // 1. MAIN CYBER OS SETTINGS CONTROL CENTER
        // ========================================================
        Column(modifier = Modifier.fillMaxSize()) {
          // Clean Minimal Header
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              IconButton(
                onClick = onClose,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("settings_header_back_button")
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Back to Launcher",
                  tint = CyberSettingsPalette.TextPrimary,
                  modifier = Modifier.size(22.dp)
                )
              }

              Spacer(modifier = Modifier.width(4.dp))

              Image(
                painter = painterResource(id = R.drawable.ic_max_launcher_logo),
                contentDescription = "MAX Launcher Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(30.dp)
                  .clip(CircleShape)
                  .border(1.dp, CyberSettingsPalette.AccentBorder, CircleShape)
                  .testTag("settings_max_logo")
              )

              Spacer(modifier = Modifier.width(10.dp))

              Column {
                Text(
                  text = "MAX",
                  color = CyberSettingsPalette.TextPrimary,
                  fontSize = 17.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.6.sp
                )
                Text(
                  text = "SYSTEM CONFIGURATION",
                  color = CyberSettingsPalette.TextSecondary,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Medium,
                  letterSpacing = 0.8.sp
                )
              }
            }

            IconButton(
              onClick = onClose,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("settings_header_close_button")
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close Settings",
                tint = CyberSettingsPalette.TextSecondary,
                modifier = Modifier.size(20.dp)
              )
            }
          }

          // Compact Underline Category Tabs
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
          ) {
            SettingsFilterTab.values().forEach { tab ->
              val isSelected = selectedTab == tab
              Column(
                modifier = Modifier
                  .width(IntrinsicSize.Max)
                  .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      selectedTab = tab
                    }
                  )
                  .padding(top = 8.dp)
                  .testTag("settings_tab_${tab.name}"),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Text(
                  text = tab.label,
                  color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextSecondary,
                  fontSize = 11.5.sp,
                  fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                  letterSpacing = 0.8.sp,
                  maxLines = 1
                )
                Spacer(modifier = Modifier.height(9.dp))
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                      if (isSelected) CyberSettingsPalette.Accent
                      else CyberSettingsPalette.Background.copy(alpha = 0f)
                    )
                )
              }
            }
          }

          HorizontalDivider(thickness = 0.6.dp, color = CyberSettingsPalette.Divider)

          // Compact Scrollable Settings Groups
          LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("settings_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            // Master Glow Quick Control (Compact row inside clean container)
            if (selectedTab == SettingsFilterTab.ALL || selectedTab == SettingsFilterTab.VISUALS) {
              item(key = "bright_glow_master") {
                Column {
                  CyberSettingsSectionLabel("Display Mode")
                  CyberSettingsGroup {
                    CyberSettingsSwitchRow(
                      icon = Icons.Default.Lightbulb,
                      title = "Bright Glow Effect",
                      subtitle = if (settings.isBrightGlowActive) {
                        "Neon glow enabled (${settings.glowLevel.label})"
                      } else {
                        "Clean minimal dark mode (glow off)"
                      },
                      checked = settings.isBrightGlowActive,
                      onCheckedChange = { isChecked ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        settingsRepo.updateBrightEffectEnabled(isChecked)
                        effectiveMaxStore.setBrightGlow(isChecked)
                      },
                      modifier = Modifier.testTag("settings_bright_glow_switch")
                    )

                    AnimatedVisibility(visible = settings.isBrightGlowActive) {
                      Column {
                        CyberSettingsDivider(insetStart = false)
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                          val levels = listOf(GlowLevel.LOW, GlowLevel.MEDIUM, GlowLevel.HIGH)
                          CyberSettingsSegmentedBar(
                            options = levels.map { it.label to it.banglaLabel },
                            selectedIndex = levels.indexOf(settings.glowLevel).coerceAtLeast(0),
                            onSelect = { idx ->
                              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                              settingsRepo.updateGlowLevel(levels[idx])
                            }
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            // Organized Settings Groups
            visibleGroups.forEachIndexed { groupIndex, group ->
              item(key = group.headerTitle) {
                Column {
                  CyberSettingsSectionLabel(group.headerTitle)
                  CyberSettingsGroup {
                    group.sections.forEachIndexed { index, section ->
                      val (statusText, isHighlighted) = formatSectionStatus(
                        section = section,
                        settings = settings,
                        theme = theme,
                        context = context,
                        maxStore = effectiveMaxStore,
                        activeHomeThemeLabel = activeHomeThemeLabel,
                        assistiveEnabled = assistiveConfig.isEnabled,
                        edgeEnabled = edgeConfig.enabled
                      )
                      CyberSettingsRow(
                        icon = section.icon,
                        title = formatReadableTitle(section),
                        subtitle = section.subtitle,
                        valueText = statusText,
                        isHighlighted = isHighlighted,
                        onClick = {
                          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          currentSubPage = section
                        },
                        modifier = Modifier.testTag("settings_row_${section.id}")
                      )
                      if (index < group.sections.lastIndex) {
                        CyberSettingsDivider(insetStart = true)
                      }
                    }
                  }
                }
              }

              // Double-Tap Home to Lock Screen Quick Control (placed after Appearance & Visuals on ALL tab, or first in HUD_LAYOUT)
              val showDoubleTapHere = (selectedTab == SettingsFilterTab.ALL && groupIndex == 0) ||
                (selectedTab == SettingsFilterTab.HUD_LAYOUT && groupIndex == 0)
              if (showDoubleTapHere) {
                item(key = "double_tap_lock_master") {
                  val lifecycleOwner = LocalLifecycleOwner.current
                  var a11yRunning by remember(context) { mutableStateOf(ScreenLocker.isEnabled(context)) }
                  DisposableEffect(lifecycleOwner, context) {
                    val observer = LifecycleEventObserver { _, event ->
                      if (event == Lifecycle.Event.ON_RESUME) {
                        a11yRunning = ScreenLocker.isEnabled(context)
                      }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                  }
                  Column {
                    CyberSettingsSectionLabel("Home Screen Gestures")
                    CyberSettingsGroup {
                      CyberSettingsSwitchRow(
                        icon = Icons.Default.TouchApp,
                        title = stringResource(R.string.m_double_tap_lock),
                        subtitle = if (a11yRunning) {
                          "Double-tap empty space on Home to lock screen"
                        } else {
                          "Enable MAX Screen Lock in Android Accessibility to lock on double-tap"
                        },
                        checked = effectiveMaxStore.doubleTapLock,
                        onCheckedChange = { enabled ->
                          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                          effectiveMaxStore.setDoubleTapLock(enabled)
                        },
                        modifier = Modifier.testTag("settings_double_tap_lock_switch")
                      )
                      if (effectiveMaxStore.doubleTapLock && !a11yRunning) {
                        CyberSettingsDivider(insetStart = true)
                        CyberSettingsRow(
                          icon = Icons.Default.Lock,
                          title = "Enable Accessibility Service",
                          subtitle = stringResource(R.string.a11y_hint),
                          valueText = "Open Settings",
                          isHighlighted = true,
                          onClick = { ScreenLocker.openAccessibilitySettings(context) },
                          modifier = Modifier.testTag("settings_enable_a11y_row")
                        )
                      }
                    }
                  }
                }
              }
            }

            // Quiet Footer Metadata
            item(key = "settings_footer") {
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "MAX Control Center • v2.4 • ${SettingsSectionType.values().size} Modules",
                color = CyberSettingsPalette.TextMuted,
                fontSize = 11.sp,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
              )
            }
          }
        }
      } else {
        // ========================================================
        // 2. DEDICATED DETAIL CONFIGURATION PAGE
        // ========================================================
        Column(modifier = Modifier.fillMaxSize()) {
          // Single Unified Sub-Page Top Header
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              IconButton(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  currentSubPage = null
                },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("settings_subpage_back_button")
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Back to Settings",
                  tint = CyberSettingsPalette.TextPrimary,
                  modifier = Modifier.size(22.dp)
                )
              }

              Spacer(modifier = Modifier.width(4.dp))

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = formatReadableTitle(subPage),
                  color = CyberSettingsPalette.TextPrimary,
                  fontSize = 16.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = subPage.subtitle,
                  color = CyberSettingsPalette.TextSecondary,
                  fontSize = 11.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }

            IconButton(
              onClick = onClose,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("settings_subpage_close_button")
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close Settings",
                tint = CyberSettingsPalette.TextSecondary,
                modifier = Modifier.size(20.dp)
              )
            }
          }

          HorizontalDivider(thickness = 0.6.dp, color = CyberSettingsPalette.Divider)

          // Sub-page Body
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(CyberSettingsPalette.Background)
          ) {
            when (subPage) {
              SettingsSectionType.AI_AGENT -> {
                AIAgentSettingsPage(
                  aiRepository = effectiveAiRepo,
                  onOpenFullScreenChat = { onOpenAIChat?.invoke() },
                  onBack = { currentSubPage = null },
                  showTopBar = false
                )
              }

              SettingsSectionType.ASSISTIVE_TOUCH -> {
                AssistiveTouchSettingsPage(
                  manager = effectiveAssistiveManager,
                  onBack = { currentSubPage = null },
                  showTopBar = false
                )
              }

              SettingsSectionType.EDGE_PANEL -> {
                EdgePanelSettingsPage(
                  repository = effectiveEdgePanelRepo,
                  onBack = { currentSubPage = null },
                  settingsViewModel = settingsViewModel,
                  showTopBar = false
                )
              }

              SettingsSectionType.RAM_BOOSTER -> {
                RamBoosterScreen(
                  ramRepo = effectiveRamRepo,
                  onClose = { currentSubPage = null },
                  showTopBar = false
                )
              }

              SettingsSectionType.GAME_BOOSTER -> {
                GameBoosterDashboard(
                  manager = effectiveGameBoosterManager,
                  allInstalledApps = installedApps,
                  onClose = { currentSubPage = null },
                  onLaunchGameApp = { game ->
                    val targetApp = installedApps.find { it.packageName == game.packageName }
                      ?: AppItem(
                        packageName = game.packageName,
                        activityName = "",
                        label = game.appName
                      )
                    onLaunchApp(targetApp)
                  },
                  showTopBar = false
                )
              }

              SettingsSectionType.PREMIUM_THEMES -> {
                PremiumThemesScreen(
                  settingsRepo = settingsRepo,
                  onClose = { currentSubPage = null },
                  showTopBar = false,
                  onOpenCustomizer = { currentSubPage = SettingsSectionType.THEME }
                )
              }

              SettingsSectionType.THEME -> {
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                  ThemeCustomizerSection(
                    settingsRepo = settingsRepo,
                    onOpenPremiumThemes = { currentSubPage = SettingsSectionType.PREMIUM_THEMES }
                  )
                }
              }

              SettingsSectionType.FONT_OPTIONS -> {
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                  FontColorSettingsPage(
                    settingsRepo = settingsRepo,
                    maxStore = effectiveMaxStore
                  )
                }
              }

              SettingsSectionType.LANGUAGE -> {
                LanguageSettingsPage()
              }

              SettingsSectionType.APP_LOCK -> {
                AppLockSettingsPage(
                  store = effectiveMaxStore,
                  installedApps = installedApps
                )
              }

              SettingsSectionType.HIDDEN_VAULT -> {
                HiddenVaultSettingsPage(
                  store = effectiveMaxStore,
                  installedApps = installedApps
                )
              }

              SettingsSectionType.FACE_GUARD -> {
                FaceGuardSettingsScreen()
              }

              SettingsSectionType.APP_OPENING -> {
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                  CyberLaunchSettingsSection(
                    settingsRepo = settingsRepo,
                    onTestLaunch = onTestLaunch
                  )
                }
              }

              SettingsSectionType.HACKER_ANIMATION -> {
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                  HackerAnimationSettingsSection(settingsRepo = settingsRepo)
                }
              }

              SettingsSectionType.SOUND_EFFECTS -> {
                SoundEffectsSettingsPage(
                  settingsRepo = settingsRepo,
                  edgePanelRepo = effectiveEdgePanelRepo
                )
              }

              SettingsSectionType.ORBIT_RING -> {
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                  OrbitRingSettingsPage(settingsRepo = settingsRepo)
                }
              }

              SettingsSectionType.HUD_INTERFACE -> {
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                  HudTelemetrySettingsPage(settingsRepo = settingsRepo)
                }
              }

              SettingsSectionType.SYSTEM_RESET -> {
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                  SystemResetSettingsPage(settingsRepo = settingsRepo)
                }
              }
            }
          }
        }
      }
    }
  }
}

private fun formatReadableTitle(section: SettingsSectionType): String {
  return when (section) {
    SettingsSectionType.AI_AGENT -> "Cyber AI Agent"
    SettingsSectionType.ASSISTIVE_TOUCH -> "Assistive Touch & Gestures"
    SettingsSectionType.EDGE_PANEL -> "Right Edge Swipe Panel"
    SettingsSectionType.GAME_BOOSTER -> "Cyber Game Booster"
    SettingsSectionType.RAM_BOOSTER -> "RAM & Memory Booster"
    SettingsSectionType.PREMIUM_THEMES -> "Premium Themes"
    SettingsSectionType.THEME -> "Theme & Color Engine"
    SettingsSectionType.FONT_OPTIONS -> "Font Style & Neon Color"
    SettingsSectionType.LANGUAGE -> "Language (16 Languages)"
    SettingsSectionType.APP_LOCK -> "App Lock & Biometrics"
    SettingsSectionType.HIDDEN_VAULT -> "Hidden Apps Vault"
    SettingsSectionType.FACE_GUARD -> "Face Guard Auto-Lock"
    SettingsSectionType.APP_OPENING -> "App Opening Animation"
    SettingsSectionType.HACKER_ANIMATION -> "Hacker Animation & Transitions"
    SettingsSectionType.SOUND_EFFECTS -> "Sound Effects & Volume"
    SettingsSectionType.ORBIT_RING -> "Orbit Ring & Icons"
    SettingsSectionType.HUD_INTERFACE -> "HUD & Telemetry"
    SettingsSectionType.SYSTEM_RESET -> "System & Data Restore"
  }
}

private fun formatSectionStatus(
  section: SettingsSectionType,
  settings: LauncherPreferences,
  theme: com.cyberos.nexuslauncher.ui.theme.LauncherThemeColors,
  context: android.content.Context,
  maxStore: MaxStore,
  activeHomeThemeLabel: String = "Default",
  assistiveEnabled: Boolean = true,
  edgeEnabled: Boolean = true
): Pair<String, Boolean> {
  return when (section) {
    SettingsSectionType.AI_AGENT -> "Gemini" to true
    SettingsSectionType.ASSISTIVE_TOUCH -> {
      if (assistiveEnabled) "Active" to true else "OFF" to false
    }
    SettingsSectionType.EDGE_PANEL -> {
      if (edgeEnabled) "Radial Arc" to true else "OFF" to false
    }
    SettingsSectionType.GAME_BOOSTER -> "Ready" to false
    SettingsSectionType.RAM_BOOSTER -> "Ready" to false
    SettingsSectionType.PREMIUM_THEMES -> activeHomeThemeLabel to (settings.homeWallpaperCode != "0")
    SettingsSectionType.THEME -> theme.name to true
    SettingsSectionType.FONT_OPTIONS -> {
      val hex = ColorUtils.colorToHex(theme.textColor)
      "#$hex" to false
    }
    SettingsSectionType.LANGUAGE -> LanguageManager.current(context).native to true
    SettingsSectionType.APP_LOCK -> {
      if (maxStore.hasPin) "${maxStore.lockedApps.size} locked" to (maxStore.lockedApps.isNotEmpty())
      else "No PIN" to false
    }
    SettingsSectionType.HIDDEN_VAULT -> {
      val count = maxStore.hidden.size
      "$count hidden" to (count > 0)
    }
    SettingsSectionType.FACE_GUARD -> {
      when {
        FaceGuardPrefs.isEnabled(context) && FaceGuardPrefs.isEnrolled(context) -> "Active" to true
        FaceGuardPrefs.isEnrolled(context) -> "OFF" to false
        else -> "Setup" to false
      }
    }
    SettingsSectionType.APP_OPENING -> {
      if (settings.cyberLaunchAnimEnabled) "ON • ${settings.cyberLaunchIntensity.label}" to true
      else "OFF" to false
    }
    SettingsSectionType.HACKER_ANIMATION -> {
      if (settings.hackerAnimEnabled) "Anim 1 • ${settings.hackerAnimSpeed.label}" to true
      else "OFF" to false
    }
    SettingsSectionType.SOUND_EFFECTS -> {
      if (settings.soundEffectsEnabled) "ON • ${(settings.soundEffectsVolume * 100).roundToInt()}%" to true
      else "OFF" to false
    }
    SettingsSectionType.ORBIT_RING -> {
      "${(settings.ringScale * 100).roundToInt()}% • Apps ${(settings.appIconScale * 100).roundToInt()}%" to false
    }
    SettingsSectionType.HUD_INTERFACE -> {
      val count = listOf(
        settings.showOrbitTicks,
        settings.enableHudScanner,
        settings.showWeatherBatteryHud
      ).count { it }
      "$count/3 active" to (count > 0)
    }
    SettingsSectionType.SYSTEM_RESET -> "v2.4" to false
  }
}
