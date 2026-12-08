package com.cyberos.nexuslauncher.hud

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.cyberos.nexuslauncher.ai.AICommandHandler
import com.cyberos.nexuslauncher.ai.AIDeviceContext
import com.cyberos.nexuslauncher.ai.LauncherActionCommand
import com.cyberos.nexuslauncher.ai.LauncherActionType
import com.cyberos.nexuslauncher.dialer.ContactsRepository
import com.cyberos.nexuslauncher.dialer.TelecomCallRepository
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.max.MaxController
import com.cyberos.nexuslauncher.max.MaxSettingsActivity
import com.cyberos.nexuslauncher.max.MaxState
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import com.cyberos.nexuslauncher.voice.VoiceAssistantController
import com.cyberos.nexuslauncher.voice.VoiceCommand
import com.cyberos.nexuslauncher.voice.VoiceCommandExecutor
import kotlinx.coroutines.launch

/**
 * Animated Cyber Voice Animation Logo displayed in the center of the Orbit Ring
 * when AI Voice mode is activated from the Orbit Ring voice icon.
 */
@Composable
fun OrbitVoiceAnimationLogo(
  isListening: Boolean,
  accentColor: Color,
  logoSize: Dp = 84.dp,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val infiniteTransition = rememberInfiniteTransition(label = "orbit_voice_logo_anim")
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.94f,
    targetValue = if (isListening) 1.18f else 1.05f,
    animationSpec = infiniteRepeatable(
      animation = tween(if (isListening) 520 else 1400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "voice_logo_pulse"
  )
  val sweepAngle by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(if (isListening) 2400 else 6500, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "voice_logo_sweep"
  )

  val activeTint = if (isListening) NeonMagenta else accentColor

  Box(
    modifier = modifier
      .size(logoSize)
      .testTag("orbit_voice_logo_button")
      .semantics {
        contentDescription = if (isListening) "Listening Voice Animation Logo, tap to stop" else "AI Voice Animation Logo, tap to speak"
      }
      .clip(CircleShape)
      .clickable { onClick() },
    contentAlignment = Alignment.Center
  ) {
    // Rotating cyber rings & sonar ripples
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .scale(pulseScale)
    ) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = size.minDimension / 2f

      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            activeTint.copy(alpha = if (isListening) 0.36f else 0.22f),
            MatrixGreen.copy(alpha = 0.08f),
            Color.Transparent
          )
        ),
        radius = radius * 0.96f,
        center = center
      )

      rotate(degrees = sweepAngle, pivot = center) {
        drawCircle(
          brush = Brush.sweepGradient(
            listOf(activeTint, MatrixGreen, Color.Transparent, ElectricBlue, activeTint)
          ),
          radius = radius * 0.88f,
          center = center,
          style = Stroke(width = 2.dp.toPx())
        )
      }

      rotate(degrees = -sweepAngle * 1.4f, pivot = center) {
        drawArc(
          color = Color.White.copy(alpha = 0.72f),
          startAngle = 20f,
          sweepAngle = 70f,
          useCenter = false,
          topLeft = Offset(center.x - radius * 0.72f, center.y - radius * 0.72f),
          size = androidx.compose.ui.geometry.Size(radius * 1.44f, radius * 1.44f),
          style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
          color = activeTint.copy(alpha = 0.85f),
          startAngle = 200f,
          sweepAngle = 70f,
          useCenter = false,
          topLeft = Offset(center.x - radius * 0.72f, center.y - radius * 0.72f),
          size = androidx.compose.ui.geometry.Size(radius * 1.44f, radius * 1.44f),
          style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )
      }
    }

    // Inner Voice Core Emblem (Animated Neural Voice Bars + Mic)
    Box(
      modifier = Modifier
        .size(logoSize * 0.56f)
        .clip(CircleShape)
        .background(CyberBlack.copy(alpha = 0.92f))
        .border(1.4.dp, activeTint.copy(alpha = 0.85f), CircleShape),
      contentAlignment = Alignment.Center
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
      ) {
        val baseHeights = listOf(10f, 18f, 26f, 18f, 10f)
        baseHeights.forEachIndexed { idx, maxH ->
          val barH by infiniteTransition.animateFloat(
            initialValue = if (isListening) 6f else maxH * 0.42f,
            targetValue = if (isListening) maxH else maxH * 0.72f,
            animationSpec = infiniteRepeatable(
              animation = tween(240 + idx * 75, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Reverse
            ),
            label = "voice_bar_$idx"
          )
          Box(
            modifier = Modifier
              .width(3.dp)
              .height(maxH.dp)
              .graphicsLayer {
                scaleY = (barH / maxH).coerceIn(0.2f, 1.2f)
              }
              .clip(RoundedCornerShape(2.dp))
              .background(if (idx == 2) Color.White else activeTint)
          )
        }
      }
    }
  }
}

/**
 * AI Voice Assistant UI rendered directly inside the center of the Orbit Ring.
 */
@Composable
fun OrbitCenterVoiceAssistant(
  apps: List<AppItem>,
  weatherRepo: WeatherRepository,
  ramRepo: RamBoosterRepository,
  accentColor: Color,
  voiceController: VoiceAssistantController? = null,
  voiceExecutor: VoiceCommandExecutor? = null,
  deviceContext: AIDeviceContext? = null,
  onExecuteAICommand: ((LauncherActionCommand) -> Unit)? = null,
  onBoostRamRequested: () -> Unit = {},
  onOpenDialer: () -> Unit = {},
  onOpenMusicHub: () -> Unit = {},
  onOpenFullAIChat: () -> Unit = {},
  onClose: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  val ownedController = remember(voiceController, context) {
    voiceController == null
  }
  val activeController = remember(voiceController, context) {
    voiceController ?: VoiceAssistantController(context)
  }
  DisposableEffect(activeController, ownedController) {
    onDispose {
      activeController.stopListening()
      if (ownedController) {
        activeController.destroy()
      }
    }
  }

  val activeExecutor = remember(voiceExecutor, apps) {
    voiceExecutor ?: VoiceCommandExecutor(
      context = context,
      apps = apps,
      ramRepo = ramRepo,
      weatherRepo = weatherRepo,
      callRepo = TelecomCallRepository(context),
      contactsRepo = ContactsRepository(context),
      scope = scope
    )
  }

  val sttListening by activeController.isListening.collectAsState()
  val transcription by activeController.transcription.collectAsState()
  val controllerStatus by activeController.statusMessage.collectAsState()
  val maxState by MaxController.state.collectAsState()
  val maxCaption by MaxController.caption.collectAsState()
  val maxNotice by MaxController.notice.collectAsState()
  val isListening = sttListening || maxState == MaxState.LISTENING || maxState == MaxState.SPEAKING

  var executionFeedback by remember { mutableStateOf<String?>(null) }
  var showCommandDialog by remember { mutableStateOf(false) }

  fun executeDirectiveText(rawText: String) {
    val text = rawText.trim()
    if (text.isBlank()) return
    val lower = text.lowercase()

    // Direct HUD shortcuts for newly added Orbit features
    if (lower.contains("open dialer") || lower == "dialer" || lower.contains("ডায়ালার")) {
      executionFeedback = "📞 ডায়ালার খোলা হচ্ছে..."
      onOpenDialer()
      return
    }
    if (lower.contains("play song") || lower.contains("play music") || lower.contains("open song") ||
      lower.contains("গান") || lower.contains("মিউজিক")
    ) {
      executionFeedback = "🎵 মিউজিক হাব চালু হচ্ছে..."
      onOpenMusicHub()
      return
    }

    val aiCmd = AICommandHandler.evaluateCommand(text, deviceContext)
    if (aiCmd != null) {
      executionFeedback = aiCmd.feedbackMessage
      if (aiCmd.actionType == LauncherActionType.BOOST_RAM) {
        onBoostRamRequested()
      }
      onExecuteAICommand?.invoke(aiCmd)
      return
    }

    scope.launch {
      val parsed = VoiceCommand.parse(text)
      if (parsed is VoiceCommand.BoostRam) {
        onBoostRamRequested()
      }
      if (parsed is VoiceCommand.Unknown && MaxController.hasAnyKey()) {
        executionFeedback = null
        MaxController.submitText(text)
      } else {
        val reply = activeExecutor.executeAsync(parsed)
        executionFeedback = reply
      }
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      executionFeedback = null
      if (MaxController.hasAnyKey()) {
        MaxController.toggleVoice()
      } else {
        activeController.startListening { recognized ->
          executeDirectiveText(recognized)
        }
      }
    } else {
      executionFeedback = "MIC PERMISSION NEEDED — TAP CMD TO TYPE"
    }
  }

  fun startOrToggleVoiceListening() {
    if (MaxController.hasAnyKey()) {
      val hasMicPerm = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
      ) == PackageManager.PERMISSION_GRANTED
      if (hasMicPerm) {
        executionFeedback = null
        MaxController.toggleVoice()
      } else {
        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
      }
      return
    }

    if (sttListening) {
      activeController.stopListening()
    } else {
      val hasMicPerm = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
      ) == PackageManager.PERMISSION_GRANTED
      if (hasMicPerm) {
        executionFeedback = null
        activeController.startListening { recognized ->
          executeDirectiveText(recognized)
        }
      } else {
        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
      }
    }
  }

  // Ensure MaxController is initialized and start listening when permitted
  LaunchedEffect(Unit) {
    runCatching { (context.applicationContext as? Application)?.let { MaxController.init(it) } }
    val hasMicPerm = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
    if (hasMicPerm) {
      if (MaxController.hasAnyKey()) {
        MaxController.startVoice(greet = false)
      } else {
        activeController.startListening { recognized ->
          executeDirectiveText(recognized)
        }
      }
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .clip(CircleShape)
      .background(CyberBlack.copy(alpha = 0.92f))
      .border(1.3.dp, MatrixGreen.copy(alpha = 0.80f), CircleShape)
      .padding(8.dp)
      .testTag("orbit_center_voice_assistant"),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.fillMaxSize()
    ) {
      // Header bar with status and close button
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        Icon(
          imageVector = if (isListening) Icons.Default.GraphicEq else Icons.Default.Mic,
          contentDescription = null,
          tint = if (isListening) NeonMagenta else MatrixGreen,
          modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = when {
            maxState == MaxState.THINKING -> "MAX THINKING..."
            maxState == MaxState.SPEAKING -> "MAX SPEAKING..."
            isListening -> "LISTENING..."
            else -> "AI VOICE"
          },
          color = if (isListening) NeonMagenta else MatrixGreen,
          fontSize = 9.5.sp,
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace,
          letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
          modifier = Modifier
            .testTag("orbit_voice_close_button")
            .size(22.dp)
            .semantics { contentDescription = "Close Voice Assistant" }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .clickable {
              activeController.stopListening()
              if (MaxController.isVoiceActive()) {
                MaxController.stopVoice()
              }
              onClose()
            },
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close",
            tint = Color.White,
            modifier = Modifier.size(12.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      // Voice Animation Logo inside Orbit Center
      OrbitVoiceAnimationLogo(
        isListening = isListening,
        accentColor = accentColor,
        logoSize = 78.dp,
        onClick = { startOrToggleVoiceListening() }
      )

      Spacer(modifier = Modifier.height(2.dp))

      // Live recognition / command feedback line
      val statusDisplay = executionFeedback
        ?: maxCaption.takeIf { it.isNotBlank() }
        ?: maxNotice.takeIf { it.isNotBlank() }
        ?: transcription.takeIf { it.isNotBlank() }?.let { "\"$it\"" }
        ?: controllerStatus
      Text(
        text = statusDisplay,
        color = if (executionFeedback != null || maxCaption.isNotBlank()) NeonCyan else TextSecondary,
        fontSize = 8.sp,
        lineHeight = 10.sp,
        fontFamily = FontFamily.Monospace,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
          .padding(horizontal = 10.dp)
          .testTag("orbit_voice_status_text")
      )

      Spacer(modifier = Modifier.height(4.dp))

      // Quick command input trigger + full chat shortcut
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .testTag("orbit_voice_type_cmd_btn")
            .semantics { contentDescription = "Type Voice Command" }
            .clip(RoundedCornerShape(8.dp))
            .background(MatrixGreen.copy(alpha = 0.18f))
            .border(0.8.dp, MatrixGreen.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
            .clickable { showCommandDialog = true }
            .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Keyboard,
            contentDescription = null,
            tint = MatrixGreen,
            modifier = Modifier.size(10.dp)
          )
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = "CMD",
            color = TextPrimary,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .testTag("orbit_voice_fullchat_btn")
            .semantics { contentDescription = "Open Full AI Chat" }
            .clip(RoundedCornerShape(8.dp))
            .background(accentColor.copy(alpha = 0.16f))
            .border(0.8.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .clickable {
              activeController.stopListening()
              onOpenFullAIChat()
            }
            .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Chat,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(10.dp)
          )
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = "CHAT",
            color = accentColor,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .testTag("orbit_voice_max_settings_btn")
            .semantics { contentDescription = "Open MAX AI Settings" }
            .clip(RoundedCornerShape(8.dp))
            .background(NeonCyan.copy(alpha = 0.16f))
            .border(0.8.dp, NeonCyan.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .clickable {
              activeController.stopListening()
              val intent = Intent(context, MaxSettingsActivity::class.java).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
              context.startActivity(intent)
            }
            .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Tune,
            contentDescription = null,
            tint = NeonCyan,
            modifier = Modifier.size(10.dp)
          )
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = "MAX",
            color = NeonCyan,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
          )
        }
      }
    }
  }

  if (showCommandDialog) {
    OrbitVoiceCommandInputDialog(
      onExecute = { cmdText ->
        activeController.submitDirectText(cmdText) { recognized ->
          executeDirectiveText(recognized)
        }
        showCommandDialog = false
      },
      onDismiss = { showCommandDialog = false }
    )
  }
}

@Composable
private fun OrbitVoiceCommandInputDialog(
  onExecute: (String) -> Unit,
  onDismiss: () -> Unit
) {
  var commandInput by remember { mutableStateOf("") }
  val quickPresets = listOf("Boost RAM", "Open Dialer", "Open Settings", "Check Time", "Flashlight On")

  Dialog(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 400.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(CyberBlack.copy(alpha = 0.96f))
        .border(1.2.dp, MatrixGreen.copy(alpha = 0.78f), RoundedCornerShape(16.dp))
        .padding(16.dp)
        .testTag("orbit_voice_cmd_dialog")
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "VOICE DIRECTIVE TERMINAL",
          color = MatrixGreen,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace
        )
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { onDismiss() },
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(15.dp))
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedTextField(
          value = commandInput,
          onValueChange = { commandInput = it },
          placeholder = {
            Text("e.g. Boost RAM, Open YouTube, Call...", fontSize = 12.sp, color = TextSecondary)
          },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MatrixGreen,
            unfocusedBorderColor = NeonCyan.copy(alpha = 0.4f),
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = MatrixGreen
          ),
          modifier = Modifier
            .weight(1f)
            .testTag("orbit_voice_command_input")
        )

        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MatrixGreen.copy(alpha = 0.24f))
            .border(1.dp, MatrixGreen, RoundedCornerShape(12.dp))
            .clickable {
              if (commandInput.isNotBlank()) {
                onExecute(commandInput)
              }
            }
            .testTag("orbit_voice_send_button"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Send,
            contentDescription = "Execute Voice Command",
            tint = MatrixGreen,
            modifier = Modifier.size(20.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        quickPresets.take(3).forEach { preset ->
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(NeonCyan.copy(alpha = 0.12f))
              .border(0.8.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
              .clickable { onExecute(preset) }
              .padding(horizontal = 6.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = preset,
              color = TextPrimary,
              fontSize = 9.5.sp,
              fontFamily = FontFamily.Monospace,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}
