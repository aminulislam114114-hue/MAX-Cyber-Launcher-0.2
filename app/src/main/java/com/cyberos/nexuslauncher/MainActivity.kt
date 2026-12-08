package com.cyberos.nexuslauncher

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.cyberos.nexuslauncher.core.LauncherRoot
import com.cyberos.nexuslauncher.dialer.ContactsRepository
import com.cyberos.nexuslauncher.dialer.TelecomCallRepository
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.drawer.InstalledAppsRepository
import com.cyberos.nexuslauncher.faceguard.FaceGuardService
import com.cyberos.nexuslauncher.faceguard.FaceGuardStatusHelper
import com.cyberos.nexuslauncher.faceguard.FaceGuardWatcher
import com.cyberos.nexuslauncher.hud.HudIntents
import com.cyberos.nexuslauncher.gamebooster.GameBoosterManager
import com.cyberos.nexuslauncher.hud.RamBoosterRepository
import com.cyberos.nexuslauncher.hud.WeatherRepository
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.i18n.LauncherFontProvider
import com.cyberos.nexuslauncher.i18n.LanguageManager
import com.cyberos.nexuslauncher.max.MaxController
import com.cyberos.nexuslauncher.newsfeed.RssRepository
import com.cyberos.nexuslauncher.settings.LauncherSettingsRepository
import com.cyberos.nexuslauncher.ui.theme.CyberOSTheme
import com.cyberos.nexuslauncher.voice.VoiceAssistantController

enum class LauncherScreen {
  HUD,
  DRAWER,
  DIALER,
  VOICE_ASSISTANT,
  NEWS_FEED,
  SETTINGS,
  GAME_BOOSTER,
  RAM_BOOSTER,
  AI_CHAT,
  PREMIUM_THEMES
}

open class MainActivity : FragmentActivity() {

  private lateinit var weatherRepo: WeatherRepository
  private lateinit var ramRepo: RamBoosterRepository
  private lateinit var appsRepo: InstalledAppsRepository
  private lateinit var contactsRepo: ContactsRepository
  private lateinit var callRepo: TelecomCallRepository
  private lateinit var rssRepo: RssRepository
  private lateinit var voiceController: VoiceAssistantController
  private lateinit var settingsRepo: LauncherSettingsRepository
  private lateinit var gameBoosterManager: GameBoosterManager
  private val openFaceGuardSignal = mutableIntStateOf(0)

  override fun attachBaseContext(newBase: Context) {
    super.attachBaseContext(LanguageManager.wrap(newBase))
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    if (intent.getBooleanExtra(FaceGuardService.EXTRA_OPEN_FACE_GUARD_SETTINGS, false)) {
      openFaceGuardSignal.intValue += 1
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    applyFullScreenMode()

    if (intent?.getBooleanExtra(FaceGuardService.EXTRA_OPEN_FACE_GUARD_SETTINGS, false) == true) {
      openFaceGuardSignal.intValue += 1
    }

    weatherRepo = WeatherRepository(applicationContext)
    ramRepo = RamBoosterRepository(applicationContext)
    appsRepo = InstalledAppsRepository(applicationContext)
    contactsRepo = ContactsRepository(applicationContext)
    callRepo = TelecomCallRepository(applicationContext)
    rssRepo = RssRepository()
    voiceController = VoiceAssistantController(applicationContext)
    settingsRepo = LauncherSettingsRepository(applicationContext)
    gameBoosterManager = GameBoosterManager(applicationContext)

    val maxStore = MaxStore.get(applicationContext)

    setContent {
      val currentTheme by settingsRepo.currentTheme.collectAsState()
      val launcherPrefs by settingsRepo.settings.collectAsState()
      LauncherFontProvider(this, maxStore) {
        CyberOSTheme(
          theme = currentTheme,
          brightEffectEnabled = launcherPrefs.brightEffectEnabled,
          glowLevel = launcherPrefs.glowLevel,
          colorIntensity = launcherPrefs.colorIntensity,
          textGlowEnabled = launcherPrefs.textGlowEnabled,
          homeWallpaperCode = launcherPrefs.homeWallpaperCode
        ) {
          LauncherRoot(
            weatherRepo = weatherRepo,
            ramRepo = ramRepo,
            appsRepo = appsRepo,
            contactsRepo = contactsRepo,
            callRepo = callRepo,
            rssRepo = rssRepo,
            voiceController = voiceController,
            settingsRepo = settingsRepo,
            gameBoosterManager = gameBoosterManager,
            openFaceGuardSignal = openFaceGuardSignal.intValue,
            onLaunchApp = { app ->
              HudIntents.launchPackage(this, app.packageName)
            }
          )
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    applyFullScreenMode()
    FaceGuardWatcher.register(this)
    FaceGuardWatcher.onLauncherVisible(this)
    FaceGuardStatusHelper.syncProtectionState(this)
    MaxController.onLauncherVisible(this)
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) {
      applyFullScreenMode()
    }
  }

  private fun applyFullScreenMode() {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      window.attributes = window.attributes.apply {
        layoutInDisplayCutoutMode =
          WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
      }
    }
    WindowInsetsControllerCompat(window, window.decorView).apply {
      systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      hide(WindowInsetsCompat.Type.systemBars())
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    voiceController.destroy()
    if (::gameBoosterManager.isInitialized) {
      gameBoosterManager.destroy()
    }
  }
}
