package com.cyberos.nexuslauncher.hud

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast

object HudIntents {

  fun launchDialer(context: Context) {
    try {
      val intent = Intent(Intent.ACTION_DIAL).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
    } catch (e: Exception) {
      Toast.makeText(context, "Cannot launch dialer", Toast.LENGTH_SHORT).show()
    }
  }

  fun launchMessages(context: Context) {
    try {
      val intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_APP_MESSAGING)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
    } catch (e: Exception) {
      try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("sms:")).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
      } catch (ex: Exception) {
        Toast.makeText(context, "Cannot launch messaging app", Toast.LENGTH_SHORT).show()
      }
    }
  }

  fun launchCamera(context: Context) {
    try {
      val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
    } catch (e: Exception) {
      Toast.makeText(context, "Cannot launch camera", Toast.LENGTH_SHORT).show()
    }
  }

  fun launchBrowser(context: Context, url: String = "https://www.google.com") {
    try {
      val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
    } catch (e: Exception) {
      Toast.makeText(context, "Cannot open browser", Toast.LENGTH_SHORT).show()
    }
  }

  fun launchSettings(context: Context) {
    try {
      val intent = Intent(Settings.ACTION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
    } catch (e: Exception) {
      Toast.makeText(context, "Cannot open settings", Toast.LENGTH_SHORT).show()
    }
  }

  fun launchClock(context: Context) {
    try {
      val pm = context.packageManager
      val knownClockPackages = listOf(
        "com.google.android.deskclock",
        "com.android.deskclock",
        "com.sec.android.app.clockpackage",
        "com.coloros.alarmclock"
      )
      var launched = false
      for (pkg in knownClockPackages) {
        val launchIntent = pm.getLaunchIntentForPackage(pkg)
        if (launchIntent != null) {
          launchIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
          context.startActivity(launchIntent)
          launched = true
          break
        }
      }
      if (!launched) {
        val clockIntent = Intent(Intent.ACTION_MAIN).apply {
          addCategory(Intent.CATEGORY_DESK_DOCK)
          flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(clockIntent)
      }
    } catch (_: Exception) {
      try {
        val fallback = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(fallback)
      } catch (ex: Exception) {
        Toast.makeText(context, "Cannot open clock app", Toast.LENGTH_SHORT).show()
      }
    }
  }

  data class WorkspaceAppEntry(
    val id: String,
    val title: String,
    val packageName: String,
    val webUrl: String
  )

  val GOOGLE_WORKSPACE_APPS = listOf(
    WorkspaceAppEntry("gmail", "Gmail", "com.google.android.gm", "https://mail.google.com"),
    WorkspaceAppEntry("drive", "Drive", "com.google.android.apps.docs", "https://drive.google.com"),
    WorkspaceAppEntry("docs", "Docs", "com.google.android.apps.docs.editors.docs", "https://docs.google.com"),
    WorkspaceAppEntry("sheets", "Sheets", "com.google.android.apps.docs.editors.sheets", "https://sheets.google.com"),
    WorkspaceAppEntry("slides", "Slides", "com.google.android.apps.docs.editors.slides", "https://slides.google.com"),
    WorkspaceAppEntry("calendar", "Calendar", "com.google.android.calendar", "https://calendar.google.com"),
    WorkspaceAppEntry("meet", "Meet", "com.google.android.apps.meetings", "https://meet.google.com"),
    WorkspaceAppEntry("workspace", "Workspace", "", "https://workspace.google.com")
  )

  fun launchAlarm(context: Context) {
    val alarmIntents = listOf(
      Intent(AlarmClock.ACTION_SHOW_ALARMS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
      Intent(AlarmClock.ACTION_SET_ALARM).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    )
    for (intent in alarmIntents) {
      try {
        if (intent.resolveActivity(context.packageManager) != null) {
          context.startActivity(intent)
          return
        }
      } catch (_: Exception) {}
    }
    try {
      context.startActivity(alarmIntents.first())
    } catch (_: Exception) {
      launchClock(context)
    }
  }

  fun launchGoogleNews(context: Context, fallbackInternalNews: (() -> Unit)? = null) {
    val pm = context.packageManager
    try {
      val appIntent = pm.getLaunchIntentForPackage("com.google.android.apps.magazines")
      if (appIntent != null) {
        appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(appIntent)
        return
      }
    } catch (_: Exception) {}

    try {
      val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://news.google.com")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      if (webIntent.resolveActivity(pm) != null) {
        context.startActivity(webIntent)
        return
      }
    } catch (_: Exception) {}

    if (fallbackInternalNews != null) {
      fallbackInternalNews()
    } else {
      launchBrowser(context, "https://news.google.com")
    }
  }

  fun launchGoogleWorkspaceApp(context: Context, entry: WorkspaceAppEntry) {
    val pm = context.packageManager
    if (entry.packageName.isNotBlank()) {
      try {
        val appIntent = pm.getLaunchIntentForPackage(entry.packageName)
        if (appIntent != null) {
          appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          context.startActivity(appIntent)
          return
        }
      } catch (_: Exception) {}
    }
    launchBrowser(context, entry.webUrl)
  }

  fun launchPackage(context: Context, packageName: String) {
    try {
      val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
      if (launchIntent != null) {
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
      } else {
        Toast.makeText(context, "App not found: $packageName", Toast.LENGTH_SHORT).show()
      }
    } catch (e: Exception) {
      Toast.makeText(context, "Failed to launch app: ${e.message}", Toast.LENGTH_SHORT).show()
    }
  }

  private var isTorchOn = false

  fun toggleTorch(context: Context, enable: Boolean? = null): Boolean {
    return try {
      val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? android.hardware.camera2.CameraManager
      val cameraId = cameraManager?.cameraIdList?.firstOrNull() ?: return false
      val targetState = enable ?: !isTorchOn
      cameraManager.setTorchMode(cameraId, targetState)
      isTorchOn = targetState
      isTorchOn
    } catch (e: Exception) {
      false
    }
  }

  fun launchWifiSettings(context: Context) {
    try {
      val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    } catch (_: Exception) {
      launchSettings(context)
    }
  }

  fun launchBluetoothSettings(context: Context) {
    try {
      val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    } catch (_: Exception) {
      launchSettings(context)
    }
  }

  fun launchDisplaySettings(context: Context) {
    try {
      val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    } catch (_: Exception) {
      launchSettings(context)
    }
  }

  fun launchSoundSettings(context: Context) {
    try {
      val intent = Intent(Settings.ACTION_SOUND_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    } catch (_: Exception) {
      launchSettings(context)
    }
  }

  fun launchAppDetails(context: Context, packageName: String) {
    try {
      val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.parse("package:$packageName")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      context.startActivity(intent)
    } catch (_: Exception) {
      try {
        val intent = Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
      } catch (ex: Exception) {
        Toast.makeText(context, "Cannot open app settings", Toast.LENGTH_SHORT).show()
      }
    }
  }
}
