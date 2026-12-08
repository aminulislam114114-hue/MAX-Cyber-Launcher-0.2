package com.cyberos.nexuslauncher.assistivetouch

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.cyberos.nexuslauncher.hud.HudIntents
import com.cyberos.nexuslauncher.hud.RamBoosterRepository
import com.cyberos.nexuslauncher.security.LockAccessibilityService
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToInt

data class DeviceFullSpecs(
  val totalRamMb: Long,
  val usedRamMb: Long,
  val freeRamMb: Long,
  val ramPercentage: Int,
  val totalStorageGb: Float,
  val usedStorageGb: Float,
  val freeStorageGb: Float,
  val storagePercentage: Int,
  val batteryPercent: Int,
  val batteryTempCelsius: Float,
  val batteryVoltageMv: Int,
  val isCharging: Boolean,
  val cpuCores: Int,
  val cpuArch: String,
  val androidVersion: String,
  val apiLevel: Int,
  val deviceModel: String,
  val manufacturer: String,
  val networkType: String
)

class AssistiveTouchManager(private val context: Context) {

  private val prefs: SharedPreferences =
    context.getSharedPreferences("assistive_touch_prefs", Context.MODE_PRIVATE)
  private val managerJob = SupervisorJob()
  private val managerScope = CoroutineScope(managerJob + Dispatchers.IO)

  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
  private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
  private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
  private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager

  private val _config = MutableStateFlow(loadConfig())
  val config: StateFlow<AssistiveTouchConfig> = _config.asStateFlow()

  private val _isPanelOpen = MutableStateFlow(false)
  val isPanelOpen: StateFlow<Boolean> = _isPanelOpen.asStateFlow()

  private val _isFlashlightOn = MutableStateFlow(false)
  val isFlashlightOn: StateFlow<Boolean> = _isFlashlightOn.asStateFlow()

  private val _deviceSpecs = MutableStateFlow(
    DeviceFullSpecs(
      totalRamMb = 0L,
      usedRamMb = 0L,
      freeRamMb = 0L,
      ramPercentage = 0,
      totalStorageGb = 0f,
      usedStorageGb = 0f,
      freeStorageGb = 0f,
      storagePercentage = 0,
      batteryPercent = 80,
      batteryTempCelsius = 28f,
      batteryVoltageMv = 3850,
      isCharging = false,
      cpuCores = Runtime.getRuntime().availableProcessors(),
      cpuArch = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
      androidVersion = Build.VERSION.RELEASE ?: "14",
      apiLevel = Build.VERSION.SDK_INT,
      deviceModel = Build.MODEL ?: "Android Device",
      manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
      networkType = "Checking..."
    )
  )
  val deviceSpecs: StateFlow<DeviceFullSpecs> = _deviceSpecs.asStateFlow()

  private val _showDeviceInfoDialog = MutableStateFlow(false)
  val showDeviceInfoDialog: StateFlow<Boolean> = _showDeviceInfoDialog.asStateFlow()

  private val _toastMessage = MutableStateFlow<String?>(null)
  val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

  fun openPanel() {
    _isPanelOpen.value = true
  }

  fun closePanel() {
    _isPanelOpen.value = false
  }

  fun togglePanel() {
    _isPanelOpen.value = !_isPanelOpen.value
  }

  fun setShowDeviceInfoDialog(show: Boolean) {
    _showDeviceInfoDialog.value = show
    if (show) {
      managerScope.launch {
        _deviceSpecs.value = readDeviceSpecs()
      }
    }
  }

  fun destroy() {
    managerJob.cancel()
  }

  suspend fun refreshDeviceSpecsAsync(): DeviceFullSpecs = kotlinx.coroutines.withContext(Dispatchers.IO) {
    val specs = readDeviceSpecs()
    _deviceSpecs.value = specs
    specs
  }

  fun clearToast() {
    _toastMessage.value = null
  }

  fun isAccessibilityServiceEnabled(): Boolean {
    return com.cyberos.nexuslauncher.security.AccessibilityLockRepository.isServiceEnabled(context)
  }

  fun openAccessibilitySettings() {
    try {
      val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    } catch (e: Exception) {
      Toast.makeText(context, "Open Android Settings -> Accessibility", Toast.LENGTH_SHORT).show()
    }
  }

  fun updatePosition(xPercent: Float, yPercent: Float) {
    val clampedX = xPercent.coerceIn(0.04f, 0.96f)
    val clampedY = yPercent.coerceIn(0.06f, 0.94f)
    _config.value = _config.value.copy(posXPercent = clampedX, posYPercent = clampedY)
    prefs.edit()
      .putFloat("pos_x", clampedX)
      .putFloat("pos_y", clampedY)
      .apply()
  }

  fun updateConfig(newConfig: AssistiveTouchConfig) {
    _config.value = newConfig
    saveConfig(newConfig)
  }

  fun updateEnabled(enabled: Boolean) {
    val updated = _config.value.copy(isEnabled = enabled)
    _config.value = updated
    prefs.edit().putBoolean("is_enabled", enabled).apply()
  }

  fun updateButtonSize(sizeDp: Int) {
    val updated = _config.value.copy(buttonSizeDp = sizeDp.coerceIn(40, 78))
    _config.value = updated
    prefs.edit().putInt("btn_size", updated.buttonSizeDp).apply()
  }

  fun updateButtonOpacity(opacity: Float) {
    val updated = _config.value.copy(buttonOpacity = opacity.coerceIn(0.2f, 1.0f))
    _config.value = updated
    prefs.edit().putFloat("btn_opacity", updated.buttonOpacity).apply()
  }

  fun updateButtonColor(color: Color) {
    val updated = _config.value.copy(buttonColor = color)
    _config.value = updated
    prefs.edit().putInt("btn_color", color.toArgb()).apply()
  }

  fun updateButtonShape(shape: AssistiveButtonShape) {
    val updated = _config.value.copy(buttonShape = shape)
    _config.value = updated
    prefs.edit().putString("btn_shape", shape.id).apply()
  }

  fun updateButtonIcon(icon: AssistiveButtonIcon) {
    val updated = _config.value.copy(buttonIcon = icon)
    _config.value = updated
    prefs.edit().putString("btn_icon", icon.id).apply()
  }

  fun updateAnimationEnabled(enabled: Boolean) {
    val updated = _config.value.copy(animationEnabled = enabled)
    _config.value = updated
    prefs.edit().putBoolean("anim_enabled", enabled).apply()
  }

  fun updateAnimationSpeed(speed: AssistiveAnimationSpeed) {
    val updated = _config.value.copy(animationSpeed = speed)
    _config.value = updated
    prefs.edit().putString("anim_speed", speed.id).apply()
  }

  fun updatePanelLayout(layout: AssistivePanelLayout) {
    val updated = _config.value.copy(panelLayout = layout)
    _config.value = updated
    prefs.edit().putString("panel_layout", layout.id).apply()
  }

  fun updateGestureAction(gesture: AssistiveTouchGesture, action: AssistiveTouchAction) {
    val map = _config.value.gestureActionMap.toMutableMap()
    map[gesture] = action
    val updated = _config.value.copy(gestureActionMap = map)
    _config.value = updated
    prefs.edit().putString("gesture_" + gesture.id, action.id).apply()
  }

  fun updateActionsOrder(actions: List<AssistiveTouchAction>) {
    val updated = _config.value.copy(actionsOrder = actions)
    _config.value = updated
    val json = JSONArray()
    actions.forEach { json.put(it.id) }
    prefs.edit().putString("actions_order", json.toString()).apply()
  }

  fun addFavoriteApp(packageName: String) {
    if (!_config.value.favoriteAppPackages.contains(packageName)) {
      val updatedList = _config.value.favoriteAppPackages + packageName
      val updated = _config.value.copy(favoriteAppPackages = updatedList)
      _config.value = updated
      saveFavoriteApps(updatedList)
    }
  }

  fun removeFavoriteApp(packageName: String) {
    val updatedList = _config.value.favoriteAppPackages.filter { it != packageName }
    val updated = _config.value.copy(favoriteAppPackages = updatedList)
    _config.value = updated
    saveFavoriteApps(updatedList)
  }

  private fun saveFavoriteApps(list: List<String>) {
    val json = JSONArray()
    list.forEach { json.put(it) }
    prefs.edit().putString("favorite_apps", json.toString()).apply()
  }

  /**
   * Execute Action based on Gesture or Menu Tap
   */
  fun executeAction(
    action: AssistiveTouchAction,
    scope: CoroutineScope,
    ramRepo: RamBoosterRepository? = null,
    onNavigateToGameBooster: (() -> Unit)? = null,
    onNavigateToAIChat: (() -> Unit)? = null,
    onNavigateToSettings: (() -> Unit)? = null,
    onNavigateToAppDrawer: (() -> Unit)? = null,
    onToggleFloatingAI: (() -> Unit)? = null
  ) {
    when (action) {
      AssistiveTouchAction.OPEN_MENU -> {
        togglePanel()
      }

      AssistiveTouchAction.FLOATING_AI -> {
        closePanel()
        onToggleFloatingAI?.invoke()
      }

      AssistiveTouchAction.AI_ASSISTANT -> {
        closePanel()
        onNavigateToAIChat?.invoke()
      }

      AssistiveTouchAction.BATTERY, AssistiveTouchAction.NETWORK, AssistiveTouchAction.DEVICE_INFO -> {
        closePanel()
        setShowDeviceInfoDialog(true)
      }

      AssistiveTouchAction.SETTINGS -> {
        closePanel()
        onNavigateToSettings?.invoke()
      }

      AssistiveTouchAction.APP_DRAWER -> {
        closePanel()
        onNavigateToAppDrawer?.invoke()
      }

      AssistiveTouchAction.SCREEN_RECORDER -> {
        closePanel()
        try {
          val intent = Intent("android.settings.SCREEN_RECORDER_SETTINGS").apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
          }
          context.startActivity(intent)
        } catch (e: Exception) {
          showToast("🎥 Screen Record: Swipe down Quick Settings to start Screen Recorder")
        }
      }

      AssistiveTouchAction.HOME -> {
        closePanel()
        if (!LockAccessibilityService.home()) {
          // Fallback to launcher intent
          try {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
              addCategory(Intent.CATEGORY_HOME)
              flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(homeIntent)
          } catch (_: Exception) {}
        }
      }

      AssistiveTouchAction.BACK -> {
        closePanel()
        if (!LockAccessibilityService.back()) {
          notifyAccessibilityRequired("Back action requires Accessibility Service")
        }
      }

      AssistiveTouchAction.RECENTS -> {
        closePanel()
        if (!LockAccessibilityService.recents()) {
          notifyAccessibilityRequired("Recent Apps requires Accessibility Service")
        }
      }

      AssistiveTouchAction.LOCK_SCREEN -> {
        closePanel()
        val locked = LockAccessibilityService.lockScreen()
        if (!locked) {
          notifyAccessibilityRequired("Screen Lock requires Accessibility Service. Tap to enable.")
        }
      }

      AssistiveTouchAction.SCREENSHOT -> {
        closePanel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          val taken = LockAccessibilityService.takeScreenshot()
          if (!taken) {
            notifyAccessibilityRequired("Screenshot requires Accessibility Service")
          }
        } else {
          showToast("Screenshot requires Android 9.0+")
        }
      }

      AssistiveTouchAction.NOTIFICATIONS -> {
        closePanel()
        if (!LockAccessibilityService.notifications()) {
          try {
            val statusBarService = context.getSystemService("statusbar")
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val expand = statusBarManager.getMethod("expandNotificationsPanel")
            expand.invoke(statusBarService)
          } catch (e: Exception) {
            notifyAccessibilityRequired("Notifications panel requires Accessibility Service")
          }
        }
      }

      AssistiveTouchAction.QUICK_SETTINGS -> {
        closePanel()
        if (!LockAccessibilityService.quickSettings()) {
          try {
            val statusBarService = context.getSystemService("statusbar")
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val expand = statusBarManager.getMethod("expandSettingsPanel")
            expand.invoke(statusBarService)
          } catch (e: Exception) {
            notifyAccessibilityRequired("Quick Settings requires Accessibility Service")
          }
        }
      }

      AssistiveTouchAction.POWER_MENU -> {
        closePanel()
        if (!LockAccessibilityService.powerDialog()) {
          notifyAccessibilityRequired("Power Dialog requires Accessibility Service")
        }
      }

      AssistiveTouchAction.VOLUME_UP -> {
        try {
          audioManager?.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_RAISE,
            AudioManager.FLAG_SHOW_UI
          )
        } catch (_: Exception) {}
      }

      AssistiveTouchAction.VOLUME_DOWN -> {
        try {
          audioManager?.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
          )
        } catch (_: Exception) {}
      }

      AssistiveTouchAction.MUTE -> {
        try {
          val current = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
          if (current > 0) {
            audioManager?.adjustStreamVolume(
              AudioManager.STREAM_MUSIC,
              AudioManager.ADJUST_MUTE,
              AudioManager.FLAG_SHOW_UI
            )
            showToast("Volume Muted")
          } else {
            audioManager?.adjustStreamVolume(
              AudioManager.STREAM_MUSIC,
              AudioManager.ADJUST_UNMUTE,
              AudioManager.FLAG_SHOW_UI
            )
            showToast("Volume Unmuted")
          }
        } catch (_: Exception) {}
      }

      AssistiveTouchAction.BRIGHTNESS -> {
        try {
          val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
          }
          context.startActivity(intent)
          closePanel()
        } catch (_: Exception) {
          showToast("Display Settings unavailable")
        }
      }

      AssistiveTouchAction.FLASHLIGHT -> {
        toggleFlashlight()
      }

      AssistiveTouchAction.SCREEN_ROTATION -> {
        try {
          val currentRotation = Settings.System.getInt(
            context.contentResolver,
            Settings.System.ACCELEROMETER_ROTATION,
            0
          )
          val newRotation = if (currentRotation == 1) 0 else 1
          val canWrite = Settings.System.canWrite(context)
          if (canWrite) {
            Settings.System.putInt(
              context.contentResolver,
              Settings.System.ACCELEROMETER_ROTATION,
              newRotation
            )
            showToast(if (newRotation == 1) "Auto Rotate: ON" else "Auto Rotate: OFF")
          } else {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
              flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            showToast("Permission needed to toggle auto-rotation")
          }
        } catch (e: Exception) {
          try {
            val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
              flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
          } catch (_: Exception) {}
        }
      }

      AssistiveTouchAction.MEDIA_PLAY_PAUSE -> {
        sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
      }

      AssistiveTouchAction.MEDIA_PREVIOUS -> {
        sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
      }

      AssistiveTouchAction.MEDIA_NEXT -> {
        sendMediaKeyEvent(KeyEvent.KEYCODE_MEDIA_NEXT)
      }

      AssistiveTouchAction.RAM_BOOSTER -> {
        closePanel()
        scope.launch(Dispatchers.Main) {
          val freed = ramRepo?.boostRam() ?: 350L
          showToast("⚡ RAM Boosted! Freed ${freed} MB Memory")
        }
      }

      AssistiveTouchAction.GAME_BOOSTER -> {
        closePanel()
        onNavigateToGameBooster?.invoke()
      }

      AssistiveTouchAction.DEVICE_INFO -> {
        closePanel()
        setShowDeviceInfoDialog(true)
      }
    }
  }

  private fun sendMediaKeyEvent(keyCode: Int) {
    try {
      val downEvent = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
      val upEvent = KeyEvent(KeyEvent.ACTION_UP, keyCode)
      audioManager?.dispatchMediaKeyEvent(downEvent)
      audioManager?.dispatchMediaKeyEvent(upEvent)
    } catch (_: Exception) {}
  }

  private fun toggleFlashlight() {
    try {
      if (cameraManager != null) {
        val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
          val characteristics = cameraManager.getCameraCharacteristics(id)
          val hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) ?: false
          val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
          hasFlash && (facing == CameraCharacteristics.LENS_FACING_BACK)
        } ?: cameraManager.cameraIdList.firstOrNull()

        if (cameraId != null) {
          val newState = !_isFlashlightOn.value
          cameraManager.setTorchMode(cameraId, newState)
          _isFlashlightOn.value = newState
          showToast(if (newState) "🔦 Flashlight ON" else "🔦 Flashlight OFF")
        } else {
          showToast("No Flashlight found on this device")
        }
      } else {
        showToast("Flashlight unavailable on this device")
      }
    } catch (e: Exception) {
      showToast("Could not toggle flashlight")
    }
  }

  private fun notifyAccessibilityRequired(msg: String) {
    _toastMessage.value = msg
    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
  }

  fun showToast(msg: String) {
    _toastMessage.value = msg
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
  }

  fun readDeviceSpecs(): DeviceFullSpecs {
    // RAM
    val memInfo = ActivityManager.MemoryInfo()
    activityManager?.getMemoryInfo(memInfo)
    val totalRamMb = memInfo.totalMem / (1024 * 1024)
    val freeRamMb = memInfo.availMem / (1024 * 1024)
    val usedRamMb = (totalRamMb - freeRamMb).coerceAtLeast(0)
    val ramPct = if (totalRamMb > 0) ((usedRamMb.toDouble() / totalRamMb) * 100).toInt() else 0

    // Storage
    val path = Environment.getDataDirectory()
    val stat = StatFs(path.path)
    val blockSize = stat.blockSizeLong
    val totalBlocks = stat.blockCountLong
    val availableBlocks = stat.availableBlocksLong
    val totalBytes = totalBlocks * blockSize
    val freeBytes = availableBlocks * blockSize
    val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0)
    val totalStorageGb = totalBytes / (1024f * 1024f * 1024f)
    val freeStorageGb = freeBytes / (1024f * 1024f * 1024f)
    val usedStorageGb = usedBytes / (1024f * 1024f * 1024f)
    val storagePct = if (totalBytes > 0) ((usedBytes.toDouble() / totalBytes) * 100).toInt() else 0

    // Battery
    val ifilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
    val batteryStatus = context.registerReceiver(null, ifilter)
    val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 80
    val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: 100
    val batteryPct = if (scale > 0) ((level.toFloat() / scale.toFloat()) * 100).roundToInt() else 80
    val tempInt = batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 280) ?: 280
    val batteryTemp = tempInt / 10f
    val voltage = batteryStatus?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 3850) ?: 3850
    val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
      status == BatteryManager.BATTERY_STATUS_FULL

    // CPU & Model
    val cpuCores = Runtime.getRuntime().availableProcessors()
    val cpuArch = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
    val androidVer = Build.VERSION.RELEASE ?: "14"
    val apiLevel = Build.VERSION.SDK_INT
    val model = Build.MODEL ?: "Android Device"
    val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }

    // Network
    val nw = connectivityManager?.activeNetwork
    val caps = connectivityManager?.getNetworkCapabilities(nw)
    val netType = when {
      caps == null -> "Offline"
      caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi (High Speed)"
      caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular 4G/5G"
      caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet LAN"
      else -> "Connected"
    }

    return DeviceFullSpecs(
      totalRamMb = totalRamMb,
      usedRamMb = usedRamMb,
      freeRamMb = freeRamMb,
      ramPercentage = ramPct,
      totalStorageGb = totalStorageGb,
      usedStorageGb = usedStorageGb,
      freeStorageGb = freeStorageGb,
      storagePercentage = storagePct,
      batteryPercent = batteryPct,
      batteryTempCelsius = batteryTemp,
      batteryVoltageMv = voltage,
      isCharging = isCharging,
      cpuCores = cpuCores,
      cpuArch = cpuArch,
      androidVersion = androidVer,
      apiLevel = apiLevel,
      deviceModel = model,
      manufacturer = manufacturer,
      networkType = netType
    )
  }

  private fun loadConfig(): AssistiveTouchConfig {
    val isEnabled = prefs.getBoolean("is_enabled", true)
    val btnSize = prefs.getInt("btn_size", 54)
    val btnOpacity = prefs.getFloat("btn_opacity", 0.88f)
    val btnColor = Color(prefs.getInt("btn_color", NeonCyan.toArgb()))
    val shapeId = prefs.getString("btn_shape", AssistiveButtonShape.CIRCLE.id) ?: AssistiveButtonShape.CIRCLE.id
    val iconId = prefs.getString("btn_icon", AssistiveButtonIcon.DOT_HALO.id) ?: AssistiveButtonIcon.DOT_HALO.id
    val animEnabled = prefs.getBoolean("anim_enabled", true)
    val animSpeedId = prefs.getString("anim_speed", AssistiveAnimationSpeed.NORMAL.id) ?: AssistiveAnimationSpeed.NORMAL.id
    val posX = prefs.getFloat("pos_x", 0.88f)
    val posY = prefs.getFloat("pos_y", 0.55f)
    val layoutId = prefs.getString("panel_layout", AssistivePanelLayout.GRID_3X3.id) ?: AssistivePanelLayout.GRID_3X3.id
    val themeId = prefs.getString("theme_style", AssistiveThemeStyle.GLASS_TRANSPARENT.id) ?: AssistiveThemeStyle.GLASS_TRANSPARENT.id

    // Actions Order
    val actionsStr = prefs.getString("actions_order", null)
    val actionsList = if (!actionsStr.isNullOrEmpty()) {
      try {
        val arr = JSONArray(actionsStr)
        val list = mutableListOf<AssistiveTouchAction>()
        for (i in 0 until arr.length()) {
          val aId = arr.getString(i)
          list.add(AssistiveTouchAction.fromId(aId))
        }
        list
      } catch (_: Exception) {
        defaultActions()
      }
    } else {
      defaultActions()
    }

    // Gestures
    val gesturesMap = mutableMapOf<AssistiveTouchGesture, AssistiveTouchAction>()
    AssistiveTouchGesture.entries.forEach { gesture ->
      val aId = prefs.getString("gesture_" + gesture.id, gesture.defaultAction.id)
      gesturesMap[gesture] = AssistiveTouchAction.fromId(aId ?: gesture.defaultAction.id)
    }

    // Favorite apps
    val favStr = prefs.getString("favorite_apps", null)
    val favList = if (!favStr.isNullOrEmpty()) {
      try {
        val arr = JSONArray(favStr)
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
          list.add(arr.getString(i))
        }
        list
      } catch (_: Exception) {
        defaultFavoriteApps()
      }
    } else {
      defaultFavoriteApps()
    }

    return AssistiveTouchConfig(
      isEnabled = isEnabled,
      buttonSizeDp = btnSize,
      buttonOpacity = btnOpacity,
      buttonColor = btnColor,
      buttonShape = AssistiveButtonShape.fromId(shapeId),
      buttonIcon = AssistiveButtonIcon.fromId(iconId),
      animationEnabled = animEnabled,
      animationSpeed = AssistiveAnimationSpeed.fromId(animSpeedId),
      posXPercent = posX,
      posYPercent = posY,
      panelLayout = AssistivePanelLayout.fromId(layoutId),
      themeStyle = AssistiveThemeStyle.fromId(themeId),
      actionsOrder = actionsList,
      gestureActionMap = gesturesMap,
      favoriteAppPackages = favList
    )
  }

  private fun saveConfig(cfg: AssistiveTouchConfig) {
    prefs.edit()
      .putBoolean("is_enabled", cfg.isEnabled)
      .putInt("btn_size", cfg.buttonSizeDp)
      .putFloat("btn_opacity", cfg.buttonOpacity)
      .putInt("btn_color", cfg.buttonColor.toArgb())
      .putString("btn_shape", cfg.buttonShape.id)
      .putString("btn_icon", cfg.buttonIcon.id)
      .putBoolean("anim_enabled", cfg.animationEnabled)
      .putString("anim_speed", cfg.animationSpeed.id)
      .putFloat("pos_x", cfg.posXPercent)
      .putFloat("pos_y", cfg.posYPercent)
      .putString("panel_layout", cfg.panelLayout.id)
      .putString("theme_style", cfg.themeStyle.id)
      .apply()
  }

  private fun defaultActions(): List<AssistiveTouchAction> {
    return listOf(
      AssistiveTouchAction.AI_ASSISTANT,
      AssistiveTouchAction.GAME_BOOSTER,
      AssistiveTouchAction.RAM_BOOSTER,
      AssistiveTouchAction.BATTERY,
      AssistiveTouchAction.NETWORK,
      AssistiveTouchAction.BRIGHTNESS,
      AssistiveTouchAction.VOLUME_UP,
      AssistiveTouchAction.VOLUME_DOWN,
      AssistiveTouchAction.SCREENSHOT,
      AssistiveTouchAction.SCREEN_RECORDER,
      AssistiveTouchAction.LOCK_SCREEN,
      AssistiveTouchAction.SETTINGS,
      AssistiveTouchAction.HOME,
      AssistiveTouchAction.RECENTS,
      AssistiveTouchAction.APP_DRAWER
    )
  }

  private fun defaultFavoriteApps(): List<String> {
    return listOf(
      "com.google.android.youtube",
      "com.android.chrome",
      "com.google.android.apps.photos",
      "com.google.android.apps.camera"
    )
  }
}
