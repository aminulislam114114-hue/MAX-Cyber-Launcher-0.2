package com.cyberos.nexuslauncher.settings

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ai.AILanguage
import com.cyberos.nexuslauncher.ai.AIRepository
import com.cyberos.nexuslauncher.ai.AIResponseLength
import com.cyberos.nexuslauncher.max.MaxSettingsActivity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AIAgentSettingsPage(
  aiRepository: AIRepository,
  onOpenFullScreenChat: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  showTopBar: Boolean = true
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current

  val isHeadEnabled by aiRepository.floatingChatHeadEnabled.collectAsState()
  val headSizeDp by aiRepository.chatHeadSizeDp.collectAsState()
  val selectedLanguage by aiRepository.selectedLanguage.collectAsState()
  val responseLength by aiRepository.responseLength.collectAsState()
  val enableWebSearch by aiRepository.enableWebSearch.collectAsState()
  val customApiKey by aiRepository.customApiKey.collectAsState()

  var apiKeyInput by remember(customApiKey) { mutableStateOf(customApiKey) }

  Scaffold(
    topBar = {
      if (showTopBar) {
        TopAppBar(
          title = {
            Column {
              Text(
                text = "Cyber AI Agent",
                color = CyberSettingsPalette.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
              )
              Text(
                text = "মাল্টিলিঙ্গুয়াল এআই ও ফ্লোটিং চ্যাট হেড",
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 11.sp
              )
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.testTag("ai_settings_back_button")
            ) {
              Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = CyberSettingsPalette.TextPrimary
              )
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = CyberSettingsPalette.Background)
        )
      }
    },
    contentWindowInsets = if (showTopBar) ScaffoldDefaults.contentWindowInsets else WindowInsets(0),
    containerColor = CyberSettingsPalette.Background,
    modifier = modifier.fillMaxSize()
  ) { paddingValues ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(paddingValues)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // 1. Launch Chat Banner
      CyberSettingsGroup(borderColor = CyberSettingsPalette.AccentBorder) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Default.SmartToy,
              contentDescription = null,
              tint = CyberSettingsPalette.Accent,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "Gemini AI Assistant",
                color = CyberSettingsPalette.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "বাংলা, English সহ বিশ্বভাষায় প্রশ্ন করুন ও ফোন নিয়ন্ত্রণ করুন।",
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
              )
            }
          }

          Spacer(modifier = Modifier.width(10.dp))

          Button(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onOpenFullScreenChat()
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = CyberSettingsPalette.Accent,
              contentColor = Color.Black
            ),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
          ) {
            Text("Open Chat", fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
          }
        }
      }

      // 1b. MAX AI Operating Assistant Hub
      CyberSettingsGroup(borderColor = CyberSettingsPalette.AccentBorder) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Default.Security,
              contentDescription = null,
              tint = CyberSettingsPalette.Accent,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "MAX AI Assistant Hub",
                color = CyberSettingsPalette.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = "Hey MAX ওয়েক ওয়ার্ড, মাল্টি-কি AI, এজেন্ট, মেমোরি ও নিরাপত্তা কনসোল।",
                color = CyberSettingsPalette.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
              )
            }
          }

          Spacer(modifier = Modifier.width(10.dp))

          OutlinedButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              val intent = Intent(context, MaxSettingsActivity::class.java).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              }
              context.startActivity(intent)
            },
            modifier = Modifier.testTag("open_max_settings_button"),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(0.8.dp, CyberSettingsPalette.AccentBorder),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = CyberSettingsPalette.AccentSubtle,
              contentColor = CyberSettingsPalette.Accent
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
          ) {
            Text("MAX Hub", fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
          }
        }
      }

      // 2. Floating Chat Head
      CyberSettingsSectionLabel("Floating Chat Head")

      CyberSettingsGroup {
        CyberSettingsSwitchRow(
          icon = Icons.Default.ChatBubbleOutline,
          title = "Floating Chat Head (মেসেঞ্জার স্টাইল)",
          subtitle = "Show draggable floating AI bubble on screen",
          checked = isHeadEnabled,
          onCheckedChange = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            aiRepository.setFloatingChatHeadEnabled(it)
          }
        )

        if (isHeadEnabled) {
          CyberSettingsDivider(insetStart = false)
          CyberSettingsSliderRow(
            title = "Chat Head Size",
            valueLabel = "$headSizeDp dp",
            value = headSizeDp.toFloat(),
            onValueChange = { aiRepository.setChatHeadSizeDp(it.toInt()) },
            valueRange = 44f..70f
          )
        }
      }

      // 3. Language & Response Preferences
      CyberSettingsSectionLabel("Language & Response")

      CyberSettingsGroup {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text(
            text = "Language Configuration (ভাষা নির্বাচন)",
            color = CyberSettingsPalette.TextPrimary,
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            AILanguage.entries.take(8).forEach { lang ->
              val isSelected = selectedLanguage == lang
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(
                    if (isSelected) CyberSettingsPalette.AccentSubtle
                    else CyberSettingsPalette.Background
                  )
                  .border(
                    width = 0.8.dp,
                    color = if (isSelected) CyberSettingsPalette.AccentBorder else CyberSettingsPalette.Border,
                    shape = RoundedCornerShape(8.dp)
                  )
                  .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    aiRepository.setLanguage(lang)
                  }
                  .padding(horizontal = 10.dp, vertical = 6.dp)
              ) {
                Text(
                  text = lang.nativeName,
                  color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                  fontSize = 11.sp,
                  fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(4.dp))

          Text(
            text = "Response Length (উত্তরের ধরন)",
            color = CyberSettingsPalette.TextPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium
          )

          val lengths = AIResponseLength.entries.toList()
          CyberSettingsSegmentedBar(
            options = lengths.map { it.label to it.banglaLabel },
            selectedIndex = lengths.indexOf(responseLength).coerceAtLeast(0),
            onSelect = { idx ->
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              aiRepository.setResponseLength(lengths[idx])
            }
          )
        }

        CyberSettingsDivider(insetStart = false)

        CyberSettingsSwitchRow(
          icon = Icons.Default.Public,
          title = "Google Web Search Grounding",
          subtitle = "Verify real-time current facts with Google Search",
          checked = enableWebSearch,
          onCheckedChange = { aiRepository.setEnableWebSearch(it) }
        )
      }

      // 4. Custom API Key Section
      CyberSettingsSectionLabel("Custom Credentials")

      CyberSettingsGroup {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Default.Key,
              contentDescription = null,
              tint = CyberSettingsPalette.IconDefault,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
              text = "Gemini API Key (ঐচ্ছিক কাস্টম কি)",
              color = CyberSettingsPalette.TextPrimary,
              fontWeight = FontWeight.Medium,
              fontSize = 13.5.sp
            )
          }

          Text(
            text = "AI Studio Secrets প্যানেলে কি কনফিগার করা থাকলে এটি খালি রাখতে পারেন। নিজস্ব Google AI API Key ব্যবহার করতে চাইলে নিচে লিখুন:",
            color = CyberSettingsPalette.TextSecondary,
            fontSize = 11.sp,
            lineHeight = 15.sp
          )

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(CyberSettingsPalette.Background)
              .border(0.8.dp, CyberSettingsPalette.Border, RoundedCornerShape(10.dp))
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            BasicTextField(
              value = apiKeyInput,
              onValueChange = { apiKeyInput = it },
              textStyle = TextStyle(
                color = CyberSettingsPalette.TextPrimary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
              ),
              cursorBrush = SolidColor(CyberSettingsPalette.Accent),
              singleLine = true,
              modifier = Modifier.weight(1f),
              decorationBox = { inner ->
                if (apiKeyInput.isEmpty()) {
                  Text(
                    "Enter custom AI key (optional)...",
                    color = CyberSettingsPalette.TextMuted,
                    fontSize = 11.5.sp
                  )
                }
                inner()
              }
            )
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                aiRepository.setCustomApiKey(apiKeyInput.trim())
              },
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(0.8.dp, CyberSettingsPalette.AccentBorder),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = CyberSettingsPalette.AccentSubtle,
                contentColor = CyberSettingsPalette.Accent
              )
            ) {
              Text("Save", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }

      // 5. Actions / Clear History
      OutlinedButton(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          aiRepository.clearChat()
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, CyberSettingsPalette.Danger.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = CyberSettingsPalette.Surface,
          contentColor = CyberSettingsPalette.Danger
        )
      ) {
        Text(
          "Clear Chat History (চ্যাট ইতিহাস মুছুন)",
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold
        )
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}
