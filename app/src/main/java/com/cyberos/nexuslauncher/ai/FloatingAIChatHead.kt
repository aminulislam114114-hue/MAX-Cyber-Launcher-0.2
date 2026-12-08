package com.cyberos.nexuslauncher.ai

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.LocalThemeAssets
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.ThemedCircleImageContent
import com.cyberos.nexuslauncher.voice.VoiceAssistantController
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun FloatingAIChatHead(
  aiRepository: AIRepository,
  deviceContext: AIDeviceContext?,
  voiceController: VoiceAssistantController?,
  onOpenFullScreenChat: () -> Unit,
  onExecuteCommand: (LauncherActionCommand) -> Unit,
  modifier: Modifier = Modifier
) {
  val isEnabled by aiRepository.floatingChatHeadEnabled.collectAsState()
  if (!isEnabled) return

  val density = LocalDensity.current
  val haptic = LocalHapticFeedback.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val clipboardManager = LocalClipboardManager.current

  val posXPercent by aiRepository.chatHeadPosX.collectAsState()
  val posYPercent by aiRepository.chatHeadPosY.collectAsState()
  val sizeDp by aiRepository.chatHeadSizeDp.collectAsState()
  val isWindowOpen by aiRepository.isFloatingWindowOpen.collectAsState()
  val messages by aiRepository.messages.collectAsState()
  val isGenerating by aiRepository.isGenerating.collectAsState()

  var inputText by remember { mutableStateOf("") }
  val listState = rememberLazyListState()

  val pulseTransition = rememberInfiniteTransition(label = "chat_head_pulse")
  val pulseAnim by pulseTransition.animateFloat(
    initialValue = 0.94f,
    targetValue = 1.06f,
    animationSpec = infiniteRepeatable(
      animation = tween(1200, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulse_scale"
  )

  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.size - 1)
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val screenWidthPx = constraints.maxWidth.toFloat()
    val screenHeightPx = constraints.maxHeight.toFloat()
    val headSizePx = with(density) { sizeDp.dp.toPx() }

    var currentX by remember(posXPercent, screenWidthPx) {
      mutableFloatStateOf(
        (posXPercent * (screenWidthPx - headSizePx)).coerceIn(12f, screenWidthPx - headSizePx - 12f)
      )
    }
    var currentY by remember(posYPercent, screenHeightPx) {
      mutableFloatStateOf(
        (posYPercent * (screenHeightPx - headSizePx)).coerceIn(40f, screenHeightPx - headSizePx - 40f)
      )
    }

    var isDragging by remember { mutableStateOf(false) }

    // Messenger style Bottom Dismiss Target coordinates
    val dismissTargetSize = 64.dp
    val dismissTargetSizePx = with(density) { dismissTargetSize.toPx() }
    val dismissBottomMarginPx = with(density) { 46.dp.toPx() }
    val dismissCenterX = screenWidthPx / 2f
    val dismissCenterY = screenHeightPx - dismissBottomMarginPx - (dismissTargetSizePx / 2f)

    val headCenterX = currentX + (headSizePx / 2f)
    val headCenterY = currentY + (headSizePx / 2f)

    val dxDismiss = headCenterX - dismissCenterX
    val dyDismiss = headCenterY - dismissCenterY
    val distToDismiss = sqrt(dxDismiss * dxDismiss + dyDismiss * dyDismiss)

    val dismissThresholdPx = with(density) { 95.dp.toPx() }
    val isOverDismissZone = isDragging && (
      distToDismiss < dismissThresholdPx ||
      (headCenterY > screenHeightPx - with(density) { 135.dp.toPx() } && abs(dxDismiss) < with(density) { 75.dp.toPx() })
    )
    val currentIsOverDismissZone by rememberUpdatedState(isOverDismissZone)

    var wasOverDismissZone by remember { mutableStateOf(false) }
    LaunchedEffect(isOverDismissZone) {
      if (isOverDismissZone && !wasOverDismissZone) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      }
      wasOverDismissZone = isOverDismissZone
    }

    val headScaleAnim by animateFloatAsState(
      targetValue = if (isOverDismissZone) 0.78f else 1.0f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "head_scale"
    )

    val headBorderColorAnim by animateColorAsState(
      targetValue = if (isOverDismissZone) Color(0xFFFF1744) else NeonCyan,
      animationSpec = tween(150),
      label = "head_border"
    )

    val headShadowColorAnim by animateColorAsState(
      targetValue = if (isOverDismissZone) Color(0xFFFF1744) else NeonCyan,
      animationSpec = tween(150),
      label = "head_shadow"
    )

    val themeAssets = LocalThemeAssets.current
    val themedAiFlowIcon = themeAssets.aiFlowIcon

    // 1. Messenger-Style Draggable Floating AI Chat Head Bubble
    Box(
      modifier = Modifier
        .offset { IntOffset(currentX.roundToInt(), currentY.roundToInt()) }
        .size(sizeDp.dp)
        .scale(headScaleAnim)
        .shadow(
          elevation = if (isOverDismissZone) 18.dp else 12.dp,
          shape = CircleShape,
          ambientColor = headShadowColorAnim,
          spotColor = headShadowColorAnim
        )
        .clip(CircleShape)
        .background(CyberBlack.copy(alpha = 0.92f))
        .then(
          if (themedAiFlowIcon == null || isOverDismissZone) {
            Modifier.border(1.8.dp, headBorderColorAnim, CircleShape)
          } else Modifier
        )
        .pointerInput(Unit) {
          detectTapGestures(
            onTap = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              aiRepository.toggleFloatingWindow()
            }
          )
        }
        .pointerInput(screenWidthPx, screenHeightPx, headSizePx) {
          detectDragGestures(
            onDragStart = { isDragging = true },
            onDrag = { change, dragAmount ->
              change.consume()
              currentX = (currentX + dragAmount.x).coerceIn(10f, screenWidthPx - headSizePx - 10f)
              currentY = (currentY + dragAmount.y).coerceIn(36f, screenHeightPx - headSizePx - 36f)
            },
            onDragEnd = {
              if (currentIsOverDismissZone) {
                isDragging = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                aiRepository.setFloatingChatHeadEnabled(false)
                aiRepository.setFloatingWindowOpen(false)
                Toast.makeText(
                  context,
                  "💬 Floating AI বন্ধ করা হয়েছে (Assistive Touch থেকে আবার চালু করতে পারবেন)",
                  Toast.LENGTH_SHORT
                ).show()
              } else {
                isDragging = false
                // Snap to nearest edge (left or right)
                val snapToLeft = currentX < (screenWidthPx - headSizePx) / 2f
                currentX = if (snapToLeft) 12f else (screenWidthPx - headSizePx - 12f)
                val pctX = currentX / (screenWidthPx - headSizePx)
                val pctY = currentY / (screenHeightPx - headSizePx)
                aiRepository.updateChatHeadPosition(pctX, pctY)
              }
            },
            onDragCancel = { isDragging = false }
          )
        }
        .testTag("floating_ai_chat_head"),
      contentAlignment = Alignment.Center
    ) {
      if (themedAiFlowIcon != null) {
        ThemedCircleImageContent(
          icon = themedAiFlowIcon,
          contentDescription = "AI Assistant",
          ringColor = if (isOverDismissZone) Color(0xFFFF1744) else Color(0xFF7C4DFF),
          imageAlpha = if (isOverDismissZone) 0.55f else 1f,
          imageTestTag = "ai_flow_themed_icon"
        )
      } else {
        // Sci-Fi AI Glyph Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
          val center = Offset(size.width / 2f, size.height / 2f)
          val radius = size.width / 2f

          // Pulsing glowing ring
          drawCircle(
            color = (if (isOverDismissZone) Color(0xFFFF1744) else NeonCyan).copy(alpha = 0.25f),
            radius = radius * 0.85f * pulseAnim,
            center = center
          )
          drawCircle(
            brush = if (isOverDismissZone) {
              Brush.sweepGradient(listOf(Color(0xFFFF1744), Color(0xFFFF5252), Color(0xFFFF1744)))
            } else {
              Brush.sweepGradient(listOf(NeonCyan, MatrixGreen, ElectricBlue, NeonCyan))
            },
            radius = radius * 0.72f,
            center = center,
            style = Stroke(width = 2.dp.toPx())
          )
          drawCircle(
            color = if (isOverDismissZone) Color(0xFFFF8A80) else Color.White,
            radius = radius * 0.28f,
            center = center
          )
        }

        Icon(
          imageVector = Icons.Default.AutoAwesome,
          contentDescription = "AI Assistant",
          tint = if (isOverDismissZone) Color.Red else Color.Black,
          modifier = Modifier.size((sizeDp * 0.38f).dp)
        )
      }
    }

    // 2. Messenger-Style Bottom Dismiss / Close Target Zone
    AnimatedVisibility(
      visible = isDragging,
      enter = fadeIn(animationSpec = tween(160)) + scaleIn(initialScale = 0.55f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
      exit = fadeOut(animationSpec = tween(140)) + scaleOut(targetScale = 0.55f, animationSpec = tween(140)),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 44.dp)
    ) {
      val dismissSizeAnim by animateDpAsState(
        targetValue = if (isOverDismissZone) 78.dp else 60.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "dismiss_size"
      )

      val dismissColorAnim by animateColorAsState(
        targetValue = if (isOverDismissZone) Color(0xFFFF1744) else Color(0xFF1E0A14).copy(alpha = 0.88f),
        animationSpec = tween(150),
        label = "dismiss_color"
      )

      val dismissBorderColor = if (isOverDismissZone) Color.White else Color(0xFFFF3366).copy(alpha = 0.75f)
      val dismissIconSize = if (isOverDismissZone) 32.dp else 24.dp

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Box(
          modifier = Modifier
            .size(dismissSizeAnim)
            .shadow(
              elevation = if (isOverDismissZone) 24.dp else 8.dp,
              shape = CircleShape,
              ambientColor = Color(0xFFFF1744),
              spotColor = Color(0xFFFF1744)
            )
            .clip(CircleShape)
            .background(dismissColorAnim)
            .border(2.dp, dismissBorderColor, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Dismiss Floating AI",
            tint = Color.White,
            modifier = Modifier.size(dismissIconSize)
          )
        }

        // Animated Dismiss Hint Tag
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.80f))
            .border(
              1.dp,
              if (isOverDismissZone) Color(0xFFFF1744) else Color.White.copy(alpha = 0.2f),
              RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
          Text(
            text = if (isOverDismissZone) "ছেড়ে দিলে বন্ধ হবে" else "এখানে টেনে বন্ধ করুন",
            color = if (isOverDismissZone) Color(0xFFFF5252) else Color.White.copy(alpha = 0.85f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }
    }

    // 2. Floating Mini AI Chat Window (when open)
    AnimatedVisibility(
      visible = isWindowOpen,
      enter = fadeIn(animationSpec = spring()) + scaleIn(initialScale = 0.85f, animationSpec = spring()),
      exit = fadeOut(animationSpec = spring()) + scaleOut(targetScale = 0.85f, animationSpec = spring()),
      modifier = Modifier.fillMaxSize()
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(CyberBlack.copy(alpha = 0.5f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) {
            aiRepository.setFloatingWindowOpen(false)
          },
        contentAlignment = Alignment.Center
      ) {
        // Mini Chat Window Card
        Box(
          modifier = Modifier
            .fillMaxWidth(0.92f)
            .heightIn(max = 520.dp)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null
            ) { /* Don't dismiss when clicking window */ }
            .shadow(20.dp, RoundedCornerShape(22.dp), ambientColor = NeonCyan, spotColor = NeonCyan)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0B101B).copy(alpha = 0.96f))
            .border(1.6.dp, NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
            .padding(14.dp)
            .testTag("mini_ai_chat_window")
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            // Window Header
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(NeonCyan.copy(alpha = 0.2f))
                    .border(1.dp, NeonCyan, CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(Icons.Default.SmartToy, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                  Text(
                    text = "CYBER AI AGENT",
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp
                  )
                  Text(
                    text = "Multilingual Launcher Assistant",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 8.5.sp
                  )
                }
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                // Maximize button (opens full screen)
                IconButton(
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    aiRepository.setFloatingWindowOpen(false)
                    onOpenFullScreenChat()
                  },
                  modifier = Modifier.size(28.dp)
                ) {
                  Icon(Icons.Default.OpenInFull, contentDescription = "Maximize", tint = NeonCyan, modifier = Modifier.size(16.dp))
                }

                // Minimize button
                IconButton(
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    aiRepository.setFloatingWindowOpen(false)
                  },
                  modifier = Modifier.size(28.dp)
                ) {
                  Icon(Icons.Default.Remove, contentDescription = "Minimize", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                }

                // Close button
                IconButton(
                  onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    aiRepository.setFloatingWindowOpen(false)
                  },
                  modifier = Modifier.size(28.dp)
                ) {
                  Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Directives / Shortcut Chips
            LazyRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              val quickChips = listOf(
                Pair("🎮 Game Performance", "আমার ফোনের gaming performance কেমন?"),
                Pair("⚡ RAM Boost", "RAM boost করো"),
                Pair("📱 Device Specs", "আমার ফোনের র‍্যাম ও ব্যাটারি স্ট্যাটাস জানাও"),
                Pair("🔒 Lock Screen", "ফোন লক করো")
              )
              items(quickChips) { (label, prompt) ->
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(NeonCyan.copy(alpha = 0.12f))
                    .border(0.8.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .clickable {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      aiRepository.sendMessage(
                        userText = prompt,
                        scope = scope,
                        deviceContext = deviceContext,
                        onExecuteCommand = onExecuteCommand
                      )
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                  Text(label, color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Message History Scrollable Area
            LazyColumn(
              state = listState,
              modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 260.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == AIChatRole.USER
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth(0.88f)
                      .clip(
                        RoundedCornerShape(
                          topStart = 14.dp,
                          topEnd = 14.dp,
                          bottomStart = if (isUser) 14.dp else 2.dp,
                          bottomEnd = if (isUser) 2.dp else 14.dp
                        )
                      )
                      .background(if (isUser) NeonCyan.copy(alpha = 0.22f) else Color(0xFF161F30))
                      .border(
                        width = 1.dp,
                        color = if (isUser) NeonCyan.copy(alpha = 0.6f) else ElectricBlue.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(
                          topStart = 14.dp,
                          topEnd = 14.dp,
                          bottomStart = if (isUser) 14.dp else 2.dp,
                          bottomEnd = if (isUser) 2.dp else 14.dp
                        )
                      )
                      .padding(10.dp)
                  ) {
                    Column {
                      Text(
                        text = if (isUser) "YOU" else "AI AGENT",
                        color = if (isUser) NeonCyan else MatrixGreen,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 8.sp,
                        letterSpacing = 0.8.sp
                      )
                      Spacer(modifier = Modifier.height(3.dp))
                      Text(
                        text = msg.text,
                        color = Color.White,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                      )
                    }
                  }
                }
              }
            }

            if (isGenerating) {
              Row(
                modifier = Modifier
                  .padding(vertical = 4.dp)
                  .align(Alignment.Start),
                verticalAlignment = Alignment.CenterVertically
              ) {
                CircularProgressIndicator(color = NeonCyan, strokeWidth = 2.dp, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Analyzing & thinking...", color = NeonCyan, fontSize = 9.sp)
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Mini Input Bar (Voice + Text + Send)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF151D2A))
                .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              // Voice input button
              IconButton(
                onClick = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  voiceController?.startListening { spoken ->
                    inputText = spoken
                  }
                },
                modifier = Modifier.size(28.dp)
              ) {
                Icon(Icons.Default.Mic, contentDescription = "Voice Directive", tint = MatrixGreen, modifier = Modifier.size(16.dp))
              }

              BasicTextField(
                value = inputText,
                onValueChange = { inputText = it },
                textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                cursorBrush = SolidColor(NeonCyan),
                singleLine = true,
                modifier = Modifier
                  .weight(1f)
                  .padding(horizontal = 6.dp)
                  .testTag("mini_ai_chat_input"),
                decorationBox = { innerTextField ->
                  if (inputText.isEmpty()) {
                    Text("Type or ask in any language...", color = Color.Gray, fontSize = 11.sp)
                  }
                  innerTextField()
                }
              )

              IconButton(
                onClick = {
                  if (inputText.isNotBlank()) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val q = inputText
                    inputText = ""
                    aiRepository.sendMessage(
                      userText = q,
                      scope = scope,
                      deviceContext = deviceContext,
                      onExecuteCommand = onExecuteCommand
                    )
                  }
                },
                modifier = Modifier.size(28.dp)
              ) {
                Icon(Icons.Default.Send, contentDescription = "Send", tint = NeonCyan, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }
    }
  }
}
