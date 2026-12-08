package com.cyberos.nexuslauncher.dialer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.ContextCompat

class TelecomCallRepository(private val context: Context) {

  fun makeCall(phoneNumber: String) {
    if (phoneNumber.isBlank()) return

    val cleanNumber = phoneNumber.replace(" ", "").replace("-", "")
    val hasCallPermission = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.CALL_PHONE
    ) == PackageManager.PERMISSION_GRANTED

    try {
      if (hasCallPermission) {
        val callIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$cleanNumber")).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(callIntent)
      } else {
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber")).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(dialIntent)
      }
    } catch (e: Exception) {
      Toast.makeText(context, "Cannot initiate call: ${e.message}", Toast.LENGTH_SHORT).show()
    }
  }
}
