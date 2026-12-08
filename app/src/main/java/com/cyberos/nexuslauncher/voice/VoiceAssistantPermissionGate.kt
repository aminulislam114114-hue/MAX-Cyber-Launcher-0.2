package com.cyberos.nexuslauncher.voice

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect

@Composable
fun VoiceAssistantPermissionGate(
  onPermissionResult: (Boolean) -> Unit
) {
  val launcher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    onPermissionResult(isGranted)
  }

  SideEffect {
    launcher.launch(Manifest.permission.RECORD_AUDIO)
  }
}
