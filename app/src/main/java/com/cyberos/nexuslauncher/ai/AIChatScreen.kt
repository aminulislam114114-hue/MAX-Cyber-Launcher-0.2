package com.cyberos.nexuslauncher.ai

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.WarningAmber
import com.cyberos.nexuslauncher.voice.VoiceAssistantController
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIChatScreen(
  aiRepository: AIRepository,
  deviceContext: AIDeviceContext?,
  voiceController: VoiceAssistantController?,
  onExecuteCommand: (LauncherActionCommand) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val clipboardManager = LocalClipboardManager.current
  val theme = LauncherTheme.colors

  val messages by aiRepository.messages.collectAsState()
  val isGenerating by aiRepository.isGenerating.collectAsState()
  val selectedLanguage by aiRepository.selectedLanguage.collectAsState()
  val responseLength by aiRepository.responseLength.collectAsState()
  val enableWebSearch by aiRepository.enableWebSearch.collectAsState()

  var inputText by remember { mutableStateOf("") }
  var showLanguageMenu by remember { mutableStateOf(false) }
  var showOptionsMenu by remember { mutableStateOf(false) }

  val listState = rememberLazyListState()

  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.size - 1)
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(NeonCyan.copy(alpha = 0.2f))
                .border(1.dp, NeonCyan, CircleShape),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.SmartToy, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "CYBER MULTILINGUAL AI",
                color = theme.textColor,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                letterSpacing = 0.8.sp
              )
              Text(
                text = "${selectedLanguage.displayName} • ${responseLength.label}",
                color = NeonCyan,
                fontSize = 9.sp
              )
            }
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onClose,
            modifier = Modifier.testTag("ai_chat_back_button")
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = theme.textColor)
          }
        },
        actions = {
          // Language Selector Button
          IconButton(onClick = { showLanguageMenu = true }) {
            Icon(Icons.Default.Language, contentDescription = "Language", tint = NeonCyan)
          }

          DropdownMenu(
            expanded = showLanguageMenu,
            onDismissRequest = { showLanguageMenu = false },
            modifier = Modifier.background(Color(0xFF0F172A))
          ) {
            AILanguage.entries.forEach { lang ->
              DropdownMenuItem(
                text = {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(lang.displayName, color = Color.White, fontSize = 12.sp)
                    if (selectedLanguage == lang) {
                      Icon(Icons.Default.Check, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                    }
                  }
                },
                onClick = {
                  aiRepository.setLanguage(lang)
                  showLanguageMenu = false
                }
              )
            }
          }

          // Options Menu Button (New Chat, Clear, Concise/Detailed, Web Search)
          IconButton(onClick = { showOptionsMenu = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = theme.textColor)
          }

          DropdownMenu(
            expanded = showOptionsMenu,
            onDismissRequest = { showOptionsMenu = false },
            modifier = Modifier.background(Color(0xFF0F172A))
          ) {
            DropdownMenuItem(
              text = { Text("+ New Chat (নতুন চ্যাট)", color = Color.White, fontSize = 12.sp) },
              onClick = {
                aiRepository.newChat()
                showOptionsMenu = false
              }
            )
            DropdownMenuItem(
              text = {
                Text(
                  text = if (responseLength == AIResponseLength.CONCISE) "Switch to Detailed Mode (বিস্তারিত)" else "Switch to Concise Mode (সংক্ষিপ্ত)",
                  color = Color.White,
                  fontSize = 12.sp
                )
              },
              onClick = {
                val next = if (responseLength == AIResponseLength.CONCISE) AIResponseLength.DETAILED else AIResponseLength.CONCISE
                aiRepository.setResponseLength(next)
                showOptionsMenu = false
              }
            )
            DropdownMenuItem(
              text = {
                Text(
                  text = if (enableWebSearch) "Web Grounding: ACTIVE ✓" else "Enable Web Grounding",
                  color = if (enableWebSearch) MatrixGreen else Color.White,
                  fontSize = 12.sp
                )
              },
              onClick = {
                aiRepository.setEnableWebSearch(!enableWebSearch)
                showOptionsMenu = false
              }
            )
            DropdownMenuItem(
              text = { Text("Clear Chat History", color = WarningAmber, fontSize = 12.sp) },
              onClick = {
                aiRepository.clearChat()
                showOptionsMenu = false
              }
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = theme.background)
      )
    },
    containerColor = theme.background,
    modifier = modifier.fillMaxSize()
  ) { paddingValues ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(paddingValues)
        .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
      // Directives Quick Chips
      LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        val quickChips = listOf(
          Pair("🎮 Game Performance", "আমার ফোনের gaming performance কেমন?"),
          Pair("⚡ 1-Tap RAM Boost", "RAM boost করো"),
          Pair("📱 Device Specs", "আমার ফোনের র‍্যাম, ব্যাটারি ও প্রসেসর তথ্য জানাও"),
          Pair("🖐️ Assistive Touch", "Assistive Touch দেখাও"),
          Pair("🔒 Lock Screen", "ফোন লক করো"),
          Pair("🔆 Brightness", "Brightness settings খোলো")
        )
        items(quickChips) { (label, prompt) ->
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(NeonCyan.copy(alpha = 0.12f))
              .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                aiRepository.sendMessage(
                  userText = prompt,
                  scope = scope,
                  deviceContext = deviceContext,
                  onExecuteCommand = onExecuteCommand
                )
              }
              .padding(horizontal = 10.dp, vertical = 6.dp)
          ) {
            Text(label, color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Messages List
      LazyColumn(
        state = listState,
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(messages, key = { it.id }) { msg ->
          val isUser = msg.role == AIChatRole.USER
          val timeStr = remember(msg.timestamp) {
            SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(msg.timestamp))
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(if (isUser) 0.85f else 0.94f)
                .clip(
                  RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isUser) 16.dp else 4.dp,
                    bottomEnd = if (isUser) 4.dp else 16.dp
                  )
                )
                .background(if (isUser) NeonCyan.copy(alpha = 0.20f) else Color(0xFF101726))
                .border(
                  width = 1.2.dp,
                  color = if (isUser) NeonCyan.copy(alpha = 0.5f) else ElectricBlue.copy(alpha = 0.35f),
                  shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isUser) 16.dp else 4.dp,
                    bottomEnd = if (isUser) 4.dp else 16.dp
                  )
                )
                .padding(12.dp)
            ) {
              Column {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = if (isUser) "YOU (ব্যবহারকারী)" else "CYBER.OS AI AGENT",
                    color = if (isUser) NeonCyan else MatrixGreen,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp
                  )
                  Text(
                    text = timeStr,
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 8.5.sp
                  )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                  text = msg.text,
                  color = Color.White,
                  fontSize = 13.sp,
                  lineHeight = 18.sp
                )

                if (!isUser) {
                  Spacer(modifier = Modifier.height(8.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    // Copy Response Button
                    IconButton(
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        clipboardManager.setText(AnnotatedString(msg.text))
                      },
                      modifier = Modifier.size(24.dp)
                    ) {
                      Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = NeonCyan, modifier = Modifier.size(14.dp))
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Share Response Button
                    IconButton(
                      onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val sendIntent = Intent().apply {
                          action = Intent.ACTION_SEND
                          putExtra(Intent.EXTRA_TEXT, msg.text)
                          type = "text/plain"
                        }
                        val chooserIntent = Intent.createChooser(sendIntent, "Share AI Response").apply {
                          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(chooserIntent) }
                      },
                      modifier = Modifier.size(24.dp)
                    ) {
                      Icon(Icons.Default.Share, contentDescription = "Share", tint = MatrixGreen, modifier = Modifier.size(14.dp))
                    }
                  }
                }
              }
            }
          }
        }
      }

      if (isGenerating) {
        Row(
          modifier = Modifier.padding(vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          CircularProgressIndicator(color = NeonCyan, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Gemini 3.5 Flash is thinking & responding...", color = NeonCyan, fontSize = 10.sp)
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Bottom Input Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(Color(0xFF131B2A))
          .border(1.2.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
        .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Voice Input Mic Button
        IconButton(
          onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            voiceController?.startListening { spoken ->
              inputText = spoken
            }
          },
          modifier = Modifier.size(36.dp)
        ) {
          Icon(Icons.Default.Mic, contentDescription = "Voice Directive", tint = MatrixGreen, modifier = Modifier.size(20.dp))
        }

        BasicTextField(
          value = inputText,
          onValueChange = { inputText = it },
          textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
          cursorBrush = SolidColor(NeonCyan),
          modifier = Modifier
            .weight(1f)
            .padding(horizontal = 8.dp)
            .testTag("ai_chat_input_field"),
          decorationBox = { innerTextField ->
            if (inputText.isEmpty()) {
              Text(
                text = "Ask anything in Bangla, English or any language...",
                color = Color.Gray,
                fontSize = 11.5.sp
              )
            }
            innerTextField()
          }
        )

        IconButton(
          onClick = {
            if (inputText.isNotBlank()) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              val textToSend = inputText
              inputText = ""
              aiRepository.sendMessage(
                userText = textToSend,
                scope = scope,
                deviceContext = deviceContext,
                onExecuteCommand = onExecuteCommand
              )
            }
          },
          modifier = Modifier.size(36.dp)
        ) {
          Icon(Icons.Default.Send, contentDescription = "Send", tint = NeonCyan, modifier = Modifier.size(20.dp))
        }
      }
    }
  }
}
