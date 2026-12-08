package com.cyberos.nexuslauncher.voice

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary

@Composable
fun VoiceAssistantEntryPoint(
  controller: VoiceAssistantController,
  executor: VoiceCommandExecutor,
  onClose: () -> Unit
) {
  val context = LocalContext.current
  val isListening by controller.isListening.collectAsState()
  val transcription by controller.transcription.collectAsState()
  val statusMessage by controller.statusMessage.collectAsState()

  var executionResponse by remember { mutableStateOf("") }
  var manualInput by remember { mutableStateOf("") }
  val scope = rememberCoroutineScope()

  fun runDirective(text: String) {
    val command = VoiceCommand.parse(text)
    scope.launch {
      val result = executor.executeAsync(command)
      executionResponse = result
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    if (isGranted) {
      controller.startListening { resultText -> runDirective(resultText) }
    }
  }

  val sampleDirectives = remember {
    listOf(
      "Turn on Flashlight",
      "Open Camera",
      "Set Alarm",
      "Boost RAM",
      "Check Weather",
      "Check Battery",
      "Open Wi-Fi",
      "Open Bluetooth",
      "Open Sound",
      "Open Settings",
      "Search Cyberpunk",
      "Call Cyber Command Center"
    )
  }

  DisposableEffect(Unit) {
    onDispose {
      controller.destroy()
    }
  }

  val theme = LauncherTheme.colors

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(theme.background)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(16.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // 1. Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onClose,
          modifier = Modifier.size(40.dp).semantics { contentDescription = "Close voice assistant" }
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = theme.primary,
            modifier = Modifier.size(24.dp)
          )
        }

        Text(
          text = "CYBER.OS // NEURAL VOICE LINK",
          style = MaterialTheme.typography.titleMedium,
          color = theme.primary,
          letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.size(40.dp))
      }

      // 2. Central Voice Orb
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.Center
      ) {
        VoiceMicOrb(
          isListening = isListening,
          onClick = {
            if (isListening) {
              controller.stopListening()
            } else {
              val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
              ) == PackageManager.PERMISSION_GRANTED

              if (hasPermission) {
                controller.startListening { resultText ->
                  runDirective(resultText)
                }
              } else {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
              }
            }
          },
          orbSize = 96.dp
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
          text = statusMessage,
          style = MaterialTheme.typography.bodyMedium,
          color = if (isListening) theme.accent else theme.primary
        )

        if (transcription.isNotBlank()) {
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "\"$transcription\"",
            style = MaterialTheme.typography.titleLarge,
            color = theme.textColor
          )
        }

        if (executionResponse.isNotBlank()) {
          Spacer(modifier = Modifier.height(14.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(theme.card)
              .border(1.dp, theme.primary, RoundedCornerShape(12.dp))
              .padding(14.dp)
          ) {
            Column {
              Text(
                text = "NEURAL LINK RESPONSE",
                style = MaterialTheme.typography.labelSmall,
                color = theme.primary,
                fontSize = 9.sp
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = executionResponse,
                style = MaterialTheme.typography.bodyMedium,
                color = theme.textColor
              )
            }
          }
        }
      }

      // 3. Quick Command Chips
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "QUICK DIRECTIVES",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
          fontSize = 10.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          items(sampleDirectives) { directive ->
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(CyberCardSurface)
                .border(1.dp, CyberCardBorder, RoundedCornerShape(14.dp))
                .clickable {
                  controller.submitDirectText(directive) {
                    runDirective(it)
                  }
                }
                .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
              Text(
                text = directive,
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan,
                fontSize = 11.sp
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 4. Text command input fallback
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(CyberCardSurface)
            .border(1.dp, CyberCardBorder, RoundedCornerShape(24.dp))
            .padding(horizontal = 14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          BasicTextField(
            value = manualInput,
            onValueChange = { manualInput = it },
            modifier = Modifier.weight(1f),
            textStyle = TextStyle(
              color = TextPrimary,
              fontFamily = FontFamily.Monospace,
              fontSize = 14.sp
            ),
            cursorBrush = SolidColor(NeonCyan),
            singleLine = true,
            decorationBox = { inner ->
              if (manualInput.isEmpty()) {
                Text(
                  text = "Type directive (e.g. 'boost ram')...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary
                )
              }
              inner()
            }
          )

          IconButton(
            onClick = {
              if (manualInput.isNotBlank()) {
                val txt = manualInput.trim()
                manualInput = ""
                controller.submitDirectText(txt) { runDirective(it) }
              }
            },
            modifier = Modifier.size(32.dp)
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = "Send",
              tint = NeonCyan,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }
    }
  }
}
