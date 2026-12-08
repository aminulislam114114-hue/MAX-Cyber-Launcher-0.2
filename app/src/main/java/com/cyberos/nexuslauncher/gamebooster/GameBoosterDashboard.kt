package com.cyberos.nexuslauncher.gamebooster

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.ui.pulsingCyberGlow
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import com.cyberos.nexuslauncher.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class BoosterTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
  VAULT("VAULT", Icons.Default.SportsEsports),
  TELEMETRY("METRICS", Icons.Default.Speed),
  NETWORK("NETWORK", Icons.Default.Wifi),
  SHIELD("DND", Icons.Default.NotificationsOff),
  STATS("STATS", Icons.Default.BarChart),
  THEMES("THEMES", Icons.Default.Palette)
}

/**
 * Master Game Booster Dashboard (Features 1 - 54).
 */
@Composable
fun GameBoosterDashboard(
  manager: GameBoosterManager,
  allInstalledApps: List<AppItem>,
  onClose: () -> Unit,
  onLaunchGameApp: (GameItem) -> Unit,
  modifier: Modifier = Modifier,
  showTopBar: Boolean = true
) {
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  val telemetry by manager.telemetry.collectAsState()
  val currentMode by manager.currentMode.collectAsState()
  val currentTheme by manager.currentTheme.collectAsState()
  val gamesList by manager.gamesList.collectAsState()
  val fpsHistory by manager.fpsHistory.collectAsState()
  val tempHistory by manager.tempHistory.collectAsState()
  val sessionHistory by manager.sessionHistory.collectAsState()

  var selectedTab by remember { mutableStateOf(BoosterTab.VAULT) }
  var showFloatingPanelOverlay by remember { mutableStateOf(false) }
  var lastFreedRamMb by remember { mutableStateOf<Long?>(null) }
  var isBoostingAnimation by remember { mutableStateOf(false) }

  DisposableEffect(manager) {
    manager.setFpsSamplingEnabled(true)
    onDispose {
      manager.setFpsSamplingEnabled(false)
    }
  }

  // Auto-detect games on first load if list is empty
  LaunchedEffect(allInstalledApps) {
    if (gamesList.isEmpty() && allInstalledApps.isNotEmpty()) {
      manager.scanAndDetectGames(allInstalledApps)
    }
  }

  // Listen to boost events
  LaunchedEffect(Unit) {
    manager.boostEvents.collect { freedMb ->
      lastFreedRamMb = freedMb
      delay(3200)
      lastFreedRamMb = null
    }
  }

  // Reactor turbine rotation animation (Feature 54)
  val infiniteTransition = rememberInfiniteTransition(label = "turbine_anim")
  val turbineAngle by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(if (isBoostingAnimation) 600 else 4000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "turbine_rot"
  )

  val theme = LauncherTheme.colors

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = theme.background
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 14.dp, vertical = 8.dp)
      ) {
        // ----------------------------------------------------
        // TOP APP BAR
        // ----------------------------------------------------
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (showTopBar) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onClose()
                },
                modifier = Modifier.size(36.dp)
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Back",
                  tint = currentTheme.primary
                )
              }
              Spacer(modifier = Modifier.width(4.dp))
              Column {
                Text(
                  text = "CYBER GAME BOOSTER",
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 15.sp,
                  letterSpacing = 1.2.sp
                )
                Text(
                  text = "ULTRA GAMING ENGINE 2.0",
                  color = currentTheme.primary,
                  fontSize = 8.5.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.sp
                )
              }
            }
          } else {
            Text(
              text = "ULTRA GAMING ENGINE 2.0",
              color = currentTheme.primary,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.sp
            )
          }

          // Floating Overlay Toggle Pill
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(if (showFloatingPanelOverlay) currentTheme.primary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
              .border(
                1.dp,
                if (showFloatingPanelOverlay) currentTheme.primary else Color.White.copy(alpha = 0.2f),
                RoundedCornerShape(8.dp)
              )
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showFloatingPanelOverlay = !showFloatingPanelOverlay
              }
              .padding(horizontal = 8.dp, vertical = 5.dp)
          ) {
            Text(
              text = if (showFloatingPanelOverlay) "OVERLAY ON" else "FLOAT PANEL",
              color = if (showFloatingPanelOverlay) currentTheme.primary else TextSecondary,
              fontSize = 8.5.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // ----------------------------------------------------
        // HYPER ONE-TAP BOOST REACTOR & TELEMETRY SUMMARY (Features 1 & 54)
        // ----------------------------------------------------
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
              Brush.horizontalGradient(
                listOf(
                  currentTheme.primary.copy(alpha = 0.16f),
                  CyberBlack.copy(alpha = 0.85f),
                  currentTheme.secondary.copy(alpha = 0.12f)
                )
              )
            )
            .border(1.5.dp, currentTheme.primary.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
            .padding(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            // Left: Turbine Boost Trigger Button (Feature 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(54.dp)
                  .pulsingCyberGlow(
                    color = currentTheme.primary,
                    isCircular = true,
                    spread = if (isBoostingAnimation) 8.dp else 4.dp
                  )
                  .clip(CircleShape)
                  .background(currentTheme.primary)
                  .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isBoostingAnimation = true
                    scope.launch {
                      manager.performOneTapBoost()
                      delay(1500)
                      isBoostingAnimation = false
                    }
                  },
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.RocketLaunch,
                  contentDescription = "One-Tap Boost",
                  tint = Color.Black,
                  modifier = Modifier
                    .size(28.dp)
                    .rotate(turbineAngle)
                )
              }

              Spacer(modifier = Modifier.width(12.dp))

              Column {
                Text(
                  text = if (isBoostingAnimation) "PURGING ENGINE..." else "ONE-TAP BOOST",
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 13.5.sp
                )
                Text(
                  text = lastFreedRamMb?.let { "FREED +$it MB OF RAM!" }
                    ?: "Tap to optimize GPU, clear RAM & boost FPS",
                  color = if (lastFreedRamMb != null) MatrixGreen else currentTheme.primary,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }

            // Right: Real-time Live Status Chip
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "${telemetry.fps.toInt()} FPS",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
              )
              Text(
                text = "${telemetry.pingMs}ms • ${telemetry.cpuTempCelsius.toInt()}°C",
                color = MatrixGreen,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // ----------------------------------------------------
        // PERFORMANCE MODES SELECTOR (Features 2, 3, 4, 5)
        // ----------------------------------------------------
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          GamePerformanceMode.entries.forEach { mode ->
            val isSelected = mode == currentMode
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(
                  if (isSelected) currentTheme.primary.copy(alpha = 0.25f)
                  else Color.White.copy(alpha = 0.05f)
                )
                .border(
                  1.dp,
                  if (isSelected) currentTheme.primary else Color.White.copy(alpha = 0.12f),
                  RoundedCornerShape(8.dp)
                )
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  manager.setPerformanceMode(mode)
                }
                .padding(vertical = 7.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = mode.badge,
                color = if (isSelected) Color.White else TextSecondary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // ----------------------------------------------------
        // TAB NAVIGATION BAR (Feature 52)
        // ----------------------------------------------------
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          BoosterTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (isSelected) currentTheme.primary else Color.Transparent)
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  selectedTab = tab
                }
                .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = tab.icon,
                  contentDescription = null,
                  tint = if (isSelected) Color.Black else TextSecondary,
                  modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                  text = tab.label,
                  color = if (isSelected) Color.Black else TextSecondary,
                  fontSize = 8.5.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // ----------------------------------------------------
        // TAB CONTENT
        // ----------------------------------------------------
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState())
        ) {
          when (selectedTab) {
            BoosterTab.VAULT -> {
              GameVaultSection(
                manager = manager,
                theme = currentTheme,
                games = gamesList,
                allInstalledApps = allInstalledApps,
                onLaunchGame = { game ->
                  val freed = manager.onGameLaunch(game)
                  onLaunchGameApp(game)
                }
              )
            }

            BoosterTab.TELEMETRY -> {
              PerformanceTelemetrySection(
                telemetry = telemetry,
                theme = currentTheme,
                onPurgeRam = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  manager.performOneTapBoost()
                }
              )
            }

            BoosterTab.NETWORK -> {
              NetworkAcceleratorSection(
                telemetry = telemetry,
                theme = currentTheme,
                onToggleGamingNet = { manager.toggleGamingNetworkMode(it) }
              )
            }

            BoosterTab.SHIELD -> {
              DistractionControlSection(
                telemetry = telemetry,
                theme = currentTheme,
                manager = manager
              )
            }

            BoosterTab.STATS -> {
              StatsAndChartsSection(
                fpsHistory = fpsHistory,
                tempHistory = tempHistory,
                sessionHistory = sessionHistory,
                theme = currentTheme
              )
            }

            BoosterTab.THEMES -> {
              ThemeSelectorSection(
                currentTheme = currentTheme,
                onSelectTheme = { manager.setGamingHudTheme(it) }
              )
            }
          }
        }
      }

      // ----------------------------------------------------
      // DRAGGABLE FLOATING IN-GAME PANEL OVERLAY (Features 28 & 51)
      // ----------------------------------------------------
      if (showFloatingPanelOverlay) {
        FloatingGamingPanel(
          manager = manager,
          theme = currentTheme,
          onClosePanel = { showFloatingPanelOverlay = false }
        )
      }
    }
  }
}

/**
 * Gaming HUD Themes Selector (Feature 50 & 53)
 */
@Composable
private fun ThemeSelectorSection(
  currentTheme: GamingHudTheme,
  onSelectTheme: (GamingHudTheme) -> Unit
) {
  val haptic = LocalHapticFeedback.current

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Text(
      text = "SELECT GAMING HUD COLOR SYSTEM",
      color = TextSecondary,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 1.sp
    )

    GamingHudTheme.entries.forEach { theme ->
      val isSelected = theme == currentTheme
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color.White.copy(alpha = 0.04f))
          .border(
            1.2.dp,
            if (isSelected) theme.primary else Color.White.copy(alpha = 0.1f),
            RoundedCornerShape(12.dp)
          )
          .clickable {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onSelectTheme(theme)
          }
          .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(24.dp)
              .clip(CircleShape)
              .background(theme.primary)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = theme.displayName,
            color = if (isSelected) Color.White else TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          )
        }

        if (isSelected) {
          Text(
            text = "ACTIVE",
            color = theme.primary,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold
          )
        }
      }
    }
  }
}
