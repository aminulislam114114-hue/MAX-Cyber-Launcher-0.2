package com.cyberos.nexuslauncher.core

import android.app.Application
import com.cyberos.nexuslauncher.faceguard.FaceGuardStatusHelper
import com.cyberos.nexuslauncher.faceguard.FaceGuardWatcher
import com.cyberos.nexuslauncher.hud.RamBoosterRepository
import com.cyberos.nexuslauncher.max.MaxController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LauncherApplication : Application() {
  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onCreate() {
    super.onCreate()
    FaceGuardWatcher.register(this)
    FaceGuardStatusHelper.syncProtectionState(this)
    MaxController.init(this)
    MaxController.onBoostRam = {
      appScope.launch {
        runCatching { RamBoosterRepository(this@LauncherApplication).boostRam() }
      }
    }
  }
}
