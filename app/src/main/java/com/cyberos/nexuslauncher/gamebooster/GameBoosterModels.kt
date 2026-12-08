package com.cyberos.nexuslauncher.gamebooster

import androidx.compose.ui.graphics.Color
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.WarningAmber

enum class GamePerformanceMode(
  val title: String,
  val badge: String,
  val description: String,
  val targetFps: Int,
  val clockMultiplier: Float
) {
  PERFORMANCE(
    title = "Performance Mode",
    badge = "MAX FPS",
    description = "Unleash GPU/CPU governors, prioritize gaming threads, lock maximum frame rate.",
    targetFps = 120,
    clockMultiplier = 1.35f
  ),
  BALANCED(
    title = "Balanced Mode",
    badge = "STABLE",
    description = "Optimized balance between frame fluidity, battery endurance, and thermal control.",
    targetFps = 60,
    clockMultiplier = 1.0f
  ),
  BATTERY_SAVER(
    title = "Battery Saver",
    badge = "ECO PLAY",
    description = "Downscale rendering overhead, frame limiter enabled, reduce battery draw.",
    targetFps = 45,
    clockMultiplier = 0.75f
  )
}

enum class GamingHudTheme(
  val displayName: String,
  val primary: Color,
  val secondary: Color,
  val accent: Color
) {
  CYBER_CYAN(
    displayName = "Cyber Cyan",
    primary = NeonCyan,
    secondary = ElectricBlue,
    accent = Color(0xFF00E5FF)
  ),
  CRIMSON_HAZARD(
    displayName = "Crimson Hazard",
    primary = Color(0xFFFF1744),
    secondary = Color(0xFFFF5252),
    accent = Color(0xFFFF8A80)
  ),
  MATRIX_GREEN(
    displayName = "Matrix Toxic",
    primary = MatrixGreen,
    secondary = Color(0xFF00E676),
    accent = Color(0xFFB9F6CA)
  ),
  ELECTRIC_PURPLE(
    displayName = "Electric Violet",
    primary = NeonMagenta,
    secondary = Color(0xFFD500F9),
    accent = Color(0xFFEA80FC)
  ),
  AMBER_GOLD(
    displayName = "Amber Overclock",
    primary = WarningAmber,
    secondary = Color(0xFFFFAB00),
    accent = Color(0xFFFFD740)
  )
}

data class GameProfile(
  val performanceMode: GamePerformanceMode = GamePerformanceMode.PERFORMANCE,
  val dndEnabled: Boolean = true,
  val blockNotifications: Boolean = true,
  val protectCalls: Boolean = true,
  val lockBrightness: Boolean = true,
  val targetBrightness: Float = 0.85f,
  val lockRotation: Boolean = true,
  val autoBoostOnLaunch: Boolean = true,
  val lowLatencyNetwork: Boolean = true,
  val floatingPanelEnabled: Boolean = true
)

data class GameItem(
  val packageName: String,
  val appName: String,
  val isFavorite: Boolean = false,
  val playTimeMinutes: Long = 0L,
  val lastPlayedEpoch: Long = 0L,
  val profile: GameProfile = GameProfile()
)

data class RealtimeTelemetry(
  val fps: Float = 60.0f,
  val cpuLoadPercent: Int = 34,
  val gpuLoadPercent: Int = 42,
  val ramUsedMb: Long = 3200L,
  val ramTotalMb: Long = 7800L,
  val ramUsedPercent: Int = 41,
  val cpuTempCelsius: Float = 38.5f,
  val batteryTempCelsius: Float = 34.0f,
  val batteryLevel: Int = 85,
  val isBatteryCharging: Boolean = false,
  val batteryHealth: String = "Good",
  val storageUsedGb: Float = 48.2f,
  val storageTotalGb: Float = 128.0f,
  val pingMs: Int = 24,
  val netSpeedDownKbps: Float = 1450.0f,
  val netSpeedUpKbps: Float = 320.0f,
  val networkType: String = "Wi-Fi 6",
  val networkStability: String = "EXCELLENT",
  val isGamingDndActive: Boolean = false,
  val isNotificationBlocked: Boolean = false,
  val isCallProtected: Boolean = false,
  val isTouchProtected: Boolean = false,
  val isBrightnessLocked: Boolean = false,
  val lockedBrightness: Float = 0.85f,
  val isRotationLocked: Boolean = false,
  val gamingNetworkMode: Boolean = true
)

data class GameSessionStats(
  val id: String,
  val gamePackage: String,
  val gameName: String,
  val durationSeconds: Long,
  val avgFps: Float,
  val peakFps: Float,
  val startBattery: Int,
  val endBattery: Int,
  val peakTemp: Float,
  val ramFreedMb: Long,
  val timestamp: Long
)

data class BackgroundAppItem(
  val packageName: String,
  val appName: String,
  val memoryUsageMb: Long,
  val isImportant: Boolean = false
)

data class FpsHistoryPoint(
  val secondsAgo: Int,
  val fps: Float
)

data class TempHistoryPoint(
  val minutesAgo: Int,
  val tempCelsius: Float
)
