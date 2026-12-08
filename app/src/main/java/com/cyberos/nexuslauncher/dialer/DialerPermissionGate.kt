package com.cyberos.nexuslauncher.dialer

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect

@Composable
fun DialerPermissionGate(
  onPermissionsResult: (Boolean) -> Unit
) {
  val launcher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions()
  ) { result ->
    val granted = result[Manifest.permission.READ_CONTACTS] == true ||
      result[Manifest.permission.CALL_PHONE] == true
    onPermissionsResult(granted)
  }

  SideEffect {
    launcher.launch(
      arrayOf(
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.CALL_PHONE
      )
    )
  }
}
