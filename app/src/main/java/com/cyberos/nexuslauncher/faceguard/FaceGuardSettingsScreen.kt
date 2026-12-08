package com.cyberos.nexuslauncher.faceguard

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cyberos.nexuslauncher.settings.CyberSettingsDivider
import com.cyberos.nexuslauncher.settings.CyberSettingsGroup
import com.cyberos.nexuslauncher.settings.CyberSettingsPalette
import com.cyberos.nexuslauncher.settings.CyberSettingsRow
import com.cyberos.nexuslauncher.settings.CyberSettingsSectionLabel
import com.cyberos.nexuslauncher.settings.CyberSettingsSwitchRow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

/**
 * CYBER.OS SETTINGS -> Security & Privacy -> Face Guard.
 * Combines CyberSettingsPalette styling with full v2 controls: strictness threshold slider,
 * safe Test Now (no lock), score readout, pending status, Device Admin status, and interval control.
 */
@Composable
fun FaceGuardSettingsScreen(
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val stateVersion by FaceGuardPrefs.stateVersion.collectAsState()

  var enabled by remember(stateVersion) { mutableStateOf(FaceGuardPrefs.isEnabled(context)) }
  val enrolled = remember(stateVersion) { FaceGuardPrefs.isEnrolled(context) }
  var intervalSlider by remember(stateVersion) {
    mutableFloatStateOf(FaceGuardPrefs.getIntervalMinutes(context).toFloat())
  }
  var thresholdSlider by remember(stateVersion) {
    mutableFloatStateOf(FaceGuardPrefs.getThreshold(context))
  }
  val isPending = remember(stateVersion) { FaceGuardPrefs.isPending(context) }
  val lastScore = remember(stateVersion) { FaceGuardPrefs.getLastScore(context) }
  val lastResult = remember(stateVersion) { FaceGuardPrefs.getLastResult(context) }

  var cameraGranted by remember { mutableStateOf(FaceGuardStatusHelper.hasCameraPermission(context)) }
  var notifGranted by remember {
    mutableStateOf(FaceGuardStatusHelper.hasNotificationPermission(context))
  }
  var adminActive by remember {
    mutableStateOf(FaceGuardAdmin.isActive(context))
  }

  val hasTfliteAsset = remember(context) { FaceEmbeddingUtil.modelExists(context) }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted -> cameraGranted = granted }

  val notifPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    notifGranted = granted
    if (granted) FaceGuardStatusHelper.syncProtectionState(context)
  }

  val adminLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.StartActivityForResult()
  ) {
    val active = FaceGuardAdmin.isActive(context)
    adminActive = active
    if (active && FaceGuardPrefs.isEnrolled(context) && !FaceGuardPrefs.isEnabled(context)) {
      enabled = true
      FaceGuardPrefs.setEnabled(context, true)
      FaceGuardWatcher.register(context)
      FaceCheckScheduler.scheduleNext(context, FaceGuardPrefs.getIntervalMinutes(context))
      FaceGuardService.start(context, testMode = false, triggerReason = "admin_enabled")
    } else {
      FaceGuardStatusHelper.syncProtectionState(context)
    }
  }

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        enabled = FaceGuardPrefs.isEnabled(context)
        intervalSlider = FaceGuardPrefs.getIntervalMinutes(context).toFloat()
        thresholdSlider = FaceGuardPrefs.getThreshold(context)
        cameraGranted = FaceGuardStatusHelper.hasCameraPermission(context)
        notifGranted = FaceGuardStatusHelper.hasNotificationPermission(context)
        adminActive = FaceGuardAdmin.isActive(context)
        FaceGuardStatusHelper.syncProtectionState(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 14.dp)
      .testTag("face_guard_settings_root")
  ) {
    CyberSettingsSectionLabel("Protection Control")
    CyberSettingsGroup {
      CyberSettingsSwitchRow(
        icon = Icons.Default.Shield,
        title = "Face Guard Auto-Lock",
        subtitle = "Verifies owner face on unlock & intervals; auto-locks unknown users",
        checked = enabled,
        modifier = Modifier.testTag("face_guard_master_switch"),
        onCheckedChange = { newValue ->
          when {
            newValue && !FaceGuardPrefs.isEnrolled(context) -> {
              context.startActivity(Intent(context, EnrollmentActivity::class.java))
            }
            newValue && !adminActive -> {
              adminLauncher.launch(FaceGuardAdmin.requestIntent(context))
            }
            newValue -> {
              enabled = true
              FaceGuardPrefs.setEnabled(context, true)
              FaceGuardWatcher.register(context)
              FaceCheckScheduler.scheduleNext(context, FaceGuardPrefs.getIntervalMinutes(context))
              FaceGuardService.start(context, testMode = false, triggerReason = "settings_enable")
            }
            else -> {
              enabled = false
              FaceGuardPrefs.setEnabled(context, false)
              FaceGuardService.stop(context)
            }
          }
        }
      )
    }

    Spacer(Modifier.height(14.dp))
    CyberSettingsSectionLabel("Verification Status")
    CyberSettingsGroup {
      if (enrolled) {
        FaceGuardStatusItem(
          label = "Enrolled On",
          value = formatTime(FaceGuardPrefs.getEnrolledTime(context))
        )
        CyberSettingsDivider(insetStart = false)
        FaceGuardStatusItem(
          label = "Last Check",
          value = formatTime(FaceGuardPrefs.getLastCheckTime(context))
        )
        CyberSettingsDivider(insetStart = false)
        FaceGuardStatusItem(
          label = "Last Result",
          value = resultLabel(lastResult),
          valueColor = resultColor(lastResult)
        )
        CyberSettingsDivider(insetStart = false)
        FaceGuardStatusItem(
          label = "Last Match Score",
          value = if (lastScore < 0f) "—" else String.format(Locale.US, "%.2f", lastScore)
        )
        if (isPending) {
          CyberSettingsDivider(insetStart = false)
          FaceGuardStatusItem(
            label = "Queue Status",
            value = "Pending — runs on Home resume",
            valueColor = Color(0xFFFBBF24)
          )
        }
        CyberSettingsDivider(insetStart = false)
        FaceGuardStatusItem(
          label = "Recognition Engine",
          value = if (hasTfliteAsset) {
            "MobileFaceNet TFLite"
          } else {
            "On-Device Biometric Descriptor"
          }
        )
      } else {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = "No owner face enrolled yet.",
            color = CyberSettingsPalette.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Enroll 3 angles of your face so Face Guard can recognize you and lock unknown users.",
            color = CyberSettingsPalette.TextSecondary,
            fontSize = 12.sp
          )
          Spacer(Modifier.height(12.dp))
          Button(
            onClick = {
              context.startActivity(Intent(context, EnrollmentActivity::class.java))
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = CyberSettingsPalette.Accent,
              contentColor = Color.Black
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(46.dp)
              .testTag("face_guard_enroll_now_button")
          ) {
            Text("Enroll Your Face Now", fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }

    if (enrolled) {
      Spacer(Modifier.height(14.dp))
      CyberSettingsSectionLabel("Match Strictness & Safe Test")
      CyberSettingsGroup {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row {
              Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = CyberSettingsPalette.Accent
              )
              Text(
                text = "  Similarity Threshold",
                color = CyberSettingsPalette.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
              )
            }
            Text(
              text = String.format(Locale.US, "%.2f", thresholdSlider),
              color = CyberSettingsPalette.Accent,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.testTag("face_guard_threshold_label")
            )
          }
          Spacer(Modifier.height(4.dp))
          Slider(
            value = thresholdSlider,
            onValueChange = { thresholdSlider = it },
            onValueChangeFinished = {
              FaceGuardPrefs.setThreshold(context, thresholdSlider)
            },
            valueRange = FaceGuardPrefs.MIN_THRESHOLD..FaceGuardPrefs.MAX_THRESHOLD,
            colors = SliderDefaults.colors(
              thumbColor = CyberSettingsPalette.Accent,
              activeTrackColor = CyberSettingsPalette.Accent,
              inactiveTrackColor = CyberSettingsPalette.Border
            ),
            modifier = Modifier.testTag("face_guard_threshold_slider")
          )
          Text(
            text = "Higher = stricter match (may lock owner in poor lighting). Lower = more relaxed.",
            color = CyberSettingsPalette.TextSecondary,
            fontSize = 11.5.sp
          )
          Spacer(Modifier.height(12.dp))
          Button(
            onClick = {
              FaceGuardService.start(context, testMode = true, triggerReason = "safe_test")
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = CyberSettingsPalette.SurfaceElevated,
              contentColor = CyberSettingsPalette.Accent
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(44.dp)
              .testTag("face_guard_safe_test_button")
          ) {
            Icon(
              imageVector = Icons.Default.PlayArrow,
              contentDescription = null
            )
            Text("  Test Now (No Auto-Lock)", fontWeight = FontWeight.SemiBold)
          }
        }
      }

      Spacer(Modifier.height(14.dp))
      CyberSettingsSectionLabel("Check Interval")
      CyberSettingsGroup {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row {
              Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = CyberSettingsPalette.Accent
              )
              Text(
                text = "  Background Verification",
                color = CyberSettingsPalette.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
              )
            }
            Text(
              text = "${intervalSlider.roundToLong()} min",
              color = CyberSettingsPalette.Accent,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.testTag("face_guard_interval_label")
            )
          }
          Spacer(Modifier.height(6.dp))
          Slider(
            value = intervalSlider,
            onValueChange = { intervalSlider = it },
            onValueChangeFinished = {
              val minutes = intervalSlider.roundToLong()
                .coerceIn(FaceGuardPrefs.MIN_INTERVAL_MINUTES, FaceGuardPrefs.MAX_INTERVAL_MINUTES)
              FaceGuardPrefs.setIntervalMinutes(context, minutes)
              if (enabled) {
                FaceCheckScheduler.scheduleNext(context, minutes)
                FaceGuardStatusHelper.syncProtectionState(context)
              }
            },
            valueRange = 5f..30f,
            steps = 4,
            colors = SliderDefaults.colors(
              thumbColor = CyberSettingsPalette.Accent,
              activeTrackColor = CyberSettingsPalette.Accent,
              inactiveTrackColor = CyberSettingsPalette.Border
            ),
            modifier = Modifier.testTag("face_guard_interval_slider")
          )
          Text(
            text = "Runs only while the phone is unlocked. Skips automatically if no face is visible.",
            color = CyberSettingsPalette.TextSecondary,
            fontSize = 11.5.sp
          )
        }
      }
    }

    Spacer(Modifier.height(14.dp))
    CyberSettingsSectionLabel("Permissions & Safety")
    CyberSettingsGroup {
      CyberSettingsRow(
        icon = Icons.Default.CameraAlt,
        title = "Front Camera Permission",
        subtitle = "Required for unlock & periodic face checks",
        valueText = if (cameraGranted) "Granted" else "Grant",
        isHighlighted = cameraGranted,
        modifier = Modifier.testTag("face_guard_camera_perm_row"),
        onClick = {
          if (!cameraGranted) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
          }
        }
      )
      CyberSettingsDivider()
      CyberSettingsRow(
        icon = Icons.Default.AdminPanelSettings,
        title = "Device Admin Auto-Lock",
        subtitle = "Required to call lockNow() when unrecognized face appears",
        valueText = if (adminActive) "Active" else "Activate",
        isHighlighted = adminActive,
        modifier = Modifier.testTag("face_guard_device_admin_row"),
        onClick = {
          adminLauncher.launch(FaceGuardAdmin.requestIntent(context))
        }
      )
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        CyberSettingsDivider()
        CyberSettingsRow(
          icon = Icons.Default.NotificationsActive,
          title = "Status Bar Indicator",
          subtitle = "Keeps visible notification shown whenever Face Guard is ON",
          valueText = if (notifGranted) "Visible" else "Allow",
          isHighlighted = notifGranted,
          modifier = Modifier.testTag("face_guard_notif_perm_row"),
          onClick = {
            if (!notifGranted) {
              notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          }
        )
      }
    }

    if (enrolled) {
      Spacer(Modifier.height(14.dp))
      CyberSettingsSectionLabel("Actions")
      CyberSettingsGroup {
        CyberSettingsRow(
          icon = Icons.Default.PlayArrow,
          title = "Run Verification Check Now",
          subtitle = "Tests full check with auto-lock armed",
          valueText = "Run",
          modifier = Modifier.testTag("face_guard_test_check_row"),
          onClick = {
            if (!enabled) {
              enabled = true
              FaceGuardPrefs.setEnabled(context, true)
            }
            FaceGuardWatcher.register(context)
            FaceGuardService.start(context, testMode = false, triggerReason = "manual_check")
          }
        )
        CyberSettingsDivider()
        CyberSettingsRow(
          icon = Icons.Default.Refresh,
          title = "Re-enroll Owner Face",
          subtitle = "Replace saved facial embedding with 3 fresh angles",
          modifier = Modifier.testTag("face_guard_reenroll_row"),
          onClick = {
            context.startActivity(Intent(context, EnrollmentActivity::class.java))
          }
        )
        CyberSettingsDivider()
        CyberSettingsRow(
          icon = Icons.Default.DeleteOutline,
          title = "Clear Enrolled Face Data",
          subtitle = "Removes saved vector and disables Face Guard",
          modifier = Modifier.testTag("face_guard_clear_row"),
          onClick = {
            FaceGuardService.stop(context)
            FaceGuardPrefs.clearEnrollment(context)
            enabled = false
          }
        )
      }
    }

    Spacer(Modifier.height(20.dp))
  }
}

@Composable
private fun FaceGuardStatusItem(
  label: String,
  value: String,
  valueColor: Color = CyberSettingsPalette.TextPrimary
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(
      text = label,
      color = CyberSettingsPalette.TextSecondary,
      fontSize = 13.sp
    )
    Text(
      text = value,
      color = valueColor,
      fontSize = 13.sp,
      fontWeight = FontWeight.Medium
    )
  }
}

internal fun resultLabel(raw: String): String = when (raw) {
  FaceGuardPrefs.RESULT_MATCH -> "Owner verified"
  FaceGuardPrefs.RESULT_MISMATCH -> "Unrecognized face — locked"
  FaceGuardPrefs.RESULT_MISMATCH_NO_ADMIN -> "Unrecognized face — Device Admin off"
  FaceGuardPrefs.RESULT_NO_FACE -> "No face detected — skipped"
  FaceGuardPrefs.RESULT_CAMERA_ERROR -> "Camera could not start"
  FaceGuardPrefs.RESULT_SKIPPED_BACKGROUND -> "Queued from background"
  FaceGuardPrefs.RESULT_MODEL_MISSING -> "TFLite model missing"
  FaceGuardPrefs.RESULT_TEST_MATCH -> "Safe test: matched"
  FaceGuardPrefs.RESULT_TEST_MISMATCH -> "Safe test: did not match"
  FaceGuardPrefs.RESULT_ERROR -> "Verification error"
  FaceGuardPrefs.RESULT_REENROLL_REQUIRED -> "Re-enrollment required"
  else -> "Not checked yet"
}

private fun resultColor(raw: String): Color = when (raw) {
  FaceGuardPrefs.RESULT_MATCH,
  FaceGuardPrefs.RESULT_TEST_MATCH -> Color(0xFF4ADE80)
  FaceGuardPrefs.RESULT_MISMATCH,
  FaceGuardPrefs.RESULT_MISMATCH_NO_ADMIN,
  FaceGuardPrefs.RESULT_TEST_MISMATCH,
  FaceGuardPrefs.RESULT_CAMERA_ERROR,
  FaceGuardPrefs.RESULT_ERROR -> CyberSettingsPalette.Danger
  FaceGuardPrefs.RESULT_SKIPPED_BACKGROUND,
  FaceGuardPrefs.RESULT_REENROLL_REQUIRED -> Color(0xFFFBBF24)
  else -> CyberSettingsPalette.TextPrimary
}

private fun formatTime(millis: Long): String {
  if (millis <= 0L) return "—"
  val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
  return sdf.format(Date(millis))
}
