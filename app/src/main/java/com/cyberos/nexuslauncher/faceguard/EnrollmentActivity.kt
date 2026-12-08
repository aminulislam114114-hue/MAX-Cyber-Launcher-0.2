package com.cyberos.nexuslauncher.faceguard

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.cyberos.nexuslauncher.settings.CyberSettingsPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sqrt

/**
 * Guided Face Guard Enrollment Flow:
 *  0. Transparent explanation of how Face Guard works
 *  1. Runtime CAMERA & POST_NOTIFICATIONS permissions
 *  2. 3-pose guided capture (front, slightly left, slightly right) with live preview
 *  3. Device Admin activation (`lockNow()`) & final protection enablement
 */
class EnrollmentActivity : ComponentActivity() {

  private lateinit var embeddingUtil: FaceEmbeddingUtil
  private lateinit var faceCapture: SilentFaceCapture

  private val cameraPermissionGranted = mutableStateOf(false)
  private val notificationPermissionGranted = mutableStateOf(false)
  private val deviceAdminActive = mutableStateOf(false)
  private val captureProgressPose = mutableIntStateOf(0)

  private val requestCameraPermission = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    cameraPermissionGranted.value = granted
  }

  private val requestNotificationPermission = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    notificationPermissionGranted.value = granted
  }

  private val requestDeviceAdmin = registerForActivityResult(
    ActivityResultContracts.StartActivityForResult()
  ) {
    val active = FaceGuardAdmin.isActive(this)
    deviceAdminActive.value = active
    if (active && FaceGuardPrefs.isEnrolled(this)) {
      FaceGuardPrefs.setEnabled(this, true)
      FaceGuardWatcher.register(this)
      FaceCheckScheduler.scheduleNext(this, FaceGuardPrefs.getIntervalMinutes(this))
      FaceGuardStatusHelper.syncProtectionState(this)
      FaceGuardService.start(this, testMode = false, triggerReason = "enrolled")
      finish()
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    embeddingUtil = FaceEmbeddingUtil(this)
    faceCapture = SilentFaceCapture(this, this)
    refreshPermissions()

    setContent {
      EnrollmentFlow(
        cameraGranted = cameraPermissionGranted.value,
        notificationGranted = notificationPermissionGranted.value,
        deviceAdminActive = deviceAdminActive.value,
        capturePoseIndex = captureProgressPose.intValue,
        onBack = { finish() },
        onRequestCamera = { requestCameraPermission.launch(Manifest.permission.CAMERA) },
        onRequestNotification = {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
          }
        },
        onAttachPreview = { previewView ->
          faceCapture.bindEnrollmentPreview(previewView) { }
        },
        onCapturePoses = { onComplete -> captureThreePoses(onComplete) },
        onRequestDeviceAdmin = {
          requestDeviceAdmin.launch(FaceGuardAdmin.requestIntent(this))
        },
        onFinish = { activateProtection ->
          if (activateProtection && FaceGuardPrefs.isEnrolled(this)) {
            if (FaceGuardAdmin.isActive(this)) {
              FaceGuardPrefs.setEnabled(this, true)
              FaceGuardWatcher.register(this)
              FaceCheckScheduler.scheduleNext(this, FaceGuardPrefs.getIntervalMinutes(this))
              FaceGuardStatusHelper.syncProtectionState(this)
              FaceGuardService.start(this, testMode = false, triggerReason = "enrolled")
              finish()
            } else {
              requestDeviceAdmin.launch(FaceGuardAdmin.requestIntent(this))
            }
          } else {
            finish()
          }
        }
      )
    }
  }

  override fun onResume() {
    super.onResume()
    refreshPermissions()
  }

  private fun refreshPermissions() {
    cameraPermissionGranted.value = ContextCompat.checkSelfPermission(
      this,
      Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED
    notificationPermissionGranted.value = FaceGuardStatusHelper.hasNotificationPermission(this)
    deviceAdminActive.value = FaceGuardStatusHelper.isDeviceAdminActive(this)
  }

  private fun captureThreePoses(onComplete: (Boolean) -> Unit) {
    lifecycleScope.launch {
      val embeddings = mutableListOf<FloatArray>()
      for (poseIndex in 0 until 3) {
        captureProgressPose.intValue = poseIndex
        delay(if (poseIndex == 0) 650L else 900L)
        val face = faceCapture.captureFromBoundPreview()
        if (face != null) {
          embeddings.add(embeddingUtil.getEmbedding(face))
          if (!face.isRecycled) face.recycle()
        }
      }
      if (embeddings.size < 2) {
        onComplete(false)
        return@launch
      }
      val averaged = averageAndNormalize(embeddings)
      FaceGuardPrefs.saveOwnerEmbedding(
        this@EnrollmentActivity,
        averaged,
        embeddingUtil.engineMode
      )
      FaceGuardPrefs.setThreshold(this@EnrollmentActivity, embeddingUtil.matchThreshold)
      onComplete(true)
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    if (::faceCapture.isInitialized) runCatching { faceCapture.release() }
    if (::embeddingUtil.isInitialized) runCatching { embeddingUtil.close() }
  }

  companion object {
    internal fun averageAndNormalize(list: List<FloatArray>): FloatArray {
      if (list.isEmpty()) return FloatArray(0)
      val size = list.first().size
      val result = FloatArray(size)
      for (vec in list) {
        for (i in 0 until size) result[i] += vec[i]
      }
      var sumSq = 0f
      for (i in 0 until size) {
        result[i] /= list.size.toFloat()
        sumSq += result[i] * result[i]
      }
      val norm = sqrt(sumSq).coerceAtLeast(1e-6f)
      for (i in 0 until size) result[i] /= norm
      return result
    }
  }
}

@Composable
fun EnrollmentFlow(
  cameraGranted: Boolean,
  notificationGranted: Boolean = true,
  deviceAdminActive: Boolean = false,
  capturePoseIndex: Int = 0,
  onBack: () -> Unit = {},
  onRequestCamera: () -> Unit,
  onRequestNotification: () -> Unit = {},
  onAttachPreview: ((PreviewView) -> Unit)? = null,
  onCapturePoses: ((Boolean) -> Unit) -> Unit,
  onRequestDeviceAdmin: () -> Unit = {},
  onFinish: (activateProtection: Boolean) -> Unit
) {
  var step by remember { mutableIntStateOf(0) } // 0=explain, 1=permissions, 2=capture, 3=finish
  var captureSuccess by remember { mutableStateOf<Boolean?>(null) }

  BackHandler(enabled = true) {
    if (step in listOf(1, 3)) {
      step = 0
    } else if (step == 0) {
      onBack()
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(CyberSettingsPalette.Background)
      .statusBarsPadding()
      .navigationBarsPadding()
      .testTag("face_guard_enrollment_root")
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 560.dp)
        .align(Alignment.Center)
        .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
      // Top Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = {
            if (step > 0 && step != 2) step -= 1 else onBack()
          },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("enrollment_back_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = CyberSettingsPalette.TextPrimary
          )
        }
        Spacer(Modifier.width(8.dp))
        Column {
          Text(
            text = "FACE GUARD SETUP",
            color = CyberSettingsPalette.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
          )
          Text(
            text = "Step ${step + 1} of 4",
            color = CyberSettingsPalette.Accent,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
          )
        }
      }

      Spacer(Modifier.height(16.dp))

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        when (step) {
          0 -> {
            Surface(
              shape = CircleShape,
              color = CyberSettingsPalette.AccentSubtle,
              border = BorderStroke(1.dp, CyberSettingsPalette.AccentBorder),
              modifier = Modifier.size(76.dp)
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Default.Shield,
                  contentDescription = null,
                  tint = CyberSettingsPalette.Accent,
                  modifier = Modifier.size(36.dp)
                )
              }
            }
            Spacer(Modifier.height(20.dp))
            Text(
              text = "How Face Guard Works",
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 20.sp,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = CyberSettingsPalette.Surface,
              border = BorderStroke(0.8.dp, CyberSettingsPalette.Border),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EnrollmentBullet("Checks the front camera on phone unlock and scheduled intervals.")
                EnrollmentBullet("Automatically locks your device if an unrecognized face is seen.")
                EnrollmentBullet("Only saves an encrypted numeric embedding — never stores photos.")
                EnrollmentBullet("Always shows a visible status bar shield while protection is active.")
              }
            }
            Spacer(Modifier.height(24.dp))
            Button(
              onClick = { step = 1 },
              colors = ButtonDefaults.buttonColors(
                containerColor = CyberSettingsPalette.Accent,
                contentColor = Color.Black
              ),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("enrollment_next_to_permissions")
            ) {
              Text("Continue", fontWeight = FontWeight.SemiBold)
            }
          }

          1 -> {
            Text(
              text = "Permissions Required",
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 19.sp,
              fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Text(
              text = "Grant camera access for face verification and notification access so Face Guard's active status remains visible.",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 13.sp,
              textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))

            PermissionCard(
              icon = Icons.Default.CameraAlt,
              title = "Front Camera Access",
              subtitle = if (cameraGranted) "Granted" else "Required to verify your face",
              granted = cameraGranted,
              actionLabel = "Allow Camera",
              tag = "enrollment_grant_camera_button",
              onAction = onRequestCamera
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              Spacer(Modifier.height(12.dp))
              PermissionCard(
                icon = Icons.Default.NotificationsActive,
                title = "Status Bar Notification",
                subtitle = if (notificationGranted) "Granted" else "Shows transparent ongoing protection indicator",
                granted = notificationGranted,
                actionLabel = "Allow Notifications",
                tag = "enrollment_grant_notif_button",
                onAction = onRequestNotification
              )
            }

            Spacer(Modifier.height(24.dp))
            Button(
              onClick = { step = 2 },
              enabled = cameraGranted,
              colors = ButtonDefaults.buttonColors(
                containerColor = CyberSettingsPalette.Accent,
                contentColor = Color.Black,
                disabledContainerColor = CyberSettingsPalette.SurfaceElevated,
                disabledContentColor = CyberSettingsPalette.TextMuted
              ),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("enrollment_start_capture_button")
            ) {
              Text("Start 3-Pose Scan", fontWeight = FontWeight.SemiBold)
            }
          }

          2 -> {
            val posePrompt = when (capturePoseIndex) {
              0 -> "Pose 1/3 • Look straight into the camera"
              1 -> "Pose 2/3 • Turn head slightly left"
              else -> "Pose 3/3 • Turn head slightly right"
            }

            Box(
              modifier = Modifier
                .size(210.dp)
                .clip(CircleShape)
                .border(2.dp, CyberSettingsPalette.Accent, CircleShape)
                .background(CyberSettingsPalette.Surface),
              contentAlignment = Alignment.Center
            ) {
              if (onAttachPreview != null) {
                AndroidView(
                  factory = { ctx ->
                    PreviewView(ctx).apply {
                      implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                      onAttachPreview(this)
                    }
                  },
                  modifier = Modifier.fillMaxSize()
                )
              } else {
                Icon(
                  imageVector = Icons.Default.Face,
                  contentDescription = null,
                  tint = CyberSettingsPalette.Accent,
                  modifier = Modifier.size(64.dp)
                )
              }
            }

            Spacer(Modifier.height(20.dp))
            CircularProgressIndicator(
              color = CyberSettingsPalette.Accent,
              strokeWidth = 3.dp,
              modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.height(14.dp))
            Text(
              text = posePrompt,
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
              modifier = Modifier.testTag("enrollment_pose_prompt")
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = "Hold steady in good lighting while capturing.",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 12.5.sp,
              textAlign = TextAlign.Center
            )

            LaunchedEffect(Unit) {
              onCapturePoses { success ->
                captureSuccess = success
                step = 3
              }
            }
          }

          3 -> {
            if (captureSuccess == true) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF4ADE80),
                modifier = Modifier.size(56.dp)
              )
              Spacer(Modifier.height(14.dp))
              Text(
                text = "Face Enrolled Successfully",
                color = CyberSettingsPalette.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = "Activate Device Admin so Face Guard can immediately lock your phone when an unrecognized face is detected.",
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
              )
              Spacer(Modifier.height(18.dp))

              PermissionCard(
                icon = Icons.Default.AdminPanelSettings,
                title = "Device Admin Lock Permission",
                subtitle = if (deviceAdminActive) {
                  "Active — instant lock ready"
                } else {
                  "Recommended to auto-lock screen on mismatch"
                },
                granted = deviceAdminActive,
                actionLabel = "Activate Device Admin",
                tag = "enrollment_device_admin_button",
                onAction = onRequestDeviceAdmin
              )

              Spacer(Modifier.height(22.dp))
              Button(
                onClick = { onFinish(true) },
                colors = ButtonDefaults.buttonColors(
                  containerColor = CyberSettingsPalette.Accent,
                  contentColor = Color.Black
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("enrollment_finish_enable_button")
              ) {
                Text("Enable Face Guard & Finish", fontWeight = FontWeight.SemiBold)
              }
            } else {
              Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = CyberSettingsPalette.Danger,
                modifier = Modifier.size(56.dp)
              )
              Spacer(Modifier.height(14.dp))
              Text(
                text = "Face Scan Incomplete",
                color = CyberSettingsPalette.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = "Could not capture at least 2 clear face poses. Check lighting and keep your face centered.",
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
              )
              Spacer(Modifier.height(20.dp))
              Button(
                onClick = { step = 1 },
                colors = ButtonDefaults.buttonColors(
                  containerColor = CyberSettingsPalette.Accent,
                  contentColor = Color.Black
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("enrollment_retry_button")
              ) {
                Text("Try Again", fontWeight = FontWeight.SemiBold)
              }
              Spacer(Modifier.height(10.dp))
              OutlinedButton(
                onClick = { onFinish(false) },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
              ) {
                Text("Cancel", color = CyberSettingsPalette.TextSecondary)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EnrollmentBullet(text: String) {
  Row(verticalAlignment = Alignment.Top) {
    Text("•", color = CyberSettingsPalette.Accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    Spacer(Modifier.width(8.dp))
    Text(text, color = CyberSettingsPalette.TextPrimary, fontSize = 13.sp, lineHeight = 18.sp)
  }
}

@Composable
private fun PermissionCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  granted: Boolean,
  actionLabel: String,
  tag: String,
  onAction: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = CyberSettingsPalette.Surface,
    border = BorderStroke(
      0.8.dp,
      if (granted) CyberSettingsPalette.AccentBorder else CyberSettingsPalette.Border
    ),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (granted) CyberSettingsPalette.Accent else CyberSettingsPalette.IconDefault,
          modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(title, color = CyberSettingsPalette.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
          Text(subtitle, color = CyberSettingsPalette.TextSecondary, fontSize = 12.sp)
        }
        if (granted) {
          Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = "Granted",
            tint = Color(0xFF4ADE80),
            modifier = Modifier.size(20.dp)
          )
        }
      }
      if (!granted) {
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
          onClick = onAction,
          border = BorderStroke(1.dp, CyberSettingsPalette.AccentBorder),
          modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .testTag(tag)
        ) {
          Text(actionLabel, color = CyberSettingsPalette.Accent, fontSize = 13.sp)
        }
      }
    }
  }
}
