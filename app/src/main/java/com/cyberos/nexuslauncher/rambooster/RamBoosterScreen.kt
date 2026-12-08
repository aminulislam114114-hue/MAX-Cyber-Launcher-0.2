package com.cyberos.nexuslauncher.rambooster

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.hud.ProcessMemItem
import com.cyberos.nexuslauncher.hud.RamBoosterRepository
import com.cyberos.nexuslauncher.ui.theme.AlertRed
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.WarningAmber
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RamBoosterScreen(
  ramRepo: RamBoosterRepository,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
  showTopBar: Boolean = true
) {
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val theme = LauncherTheme.colors
  val ramInfo by ramRepo.ramState.collectAsState()

  var consumingApps by remember { mutableStateOf<List<ProcessMemItem>>(emptyList()) }
  var lastFreedNotice by remember { mutableStateOf<String?>(null) }

  val lifecycleOwner = LocalLifecycleOwner.current
  LaunchedEffect(lifecycleOwner) {
    // অ্যাপ স্ক্রিনে থাকলেই চলবে, ব্যাকগ্রাউন্ডে গেলে নিজে থেকে থামবে
    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
      while (true) {
        val apps = withContext(Dispatchers.IO) {
          ramRepo.refreshAsync()
          ramRepo.getMemoryConsumingAppsAsync()
        }
        consumingApps = apps
        delay(5000)
      }
    }
  }

  val animatedPercentage by animateFloatAsState(
    targetValue = ramInfo.usedPercentage.toFloat(),
    animationSpec = tween(700, easing = FastOutSlowInEasing),
    label = "ram_pct_anim"
  )

  val infiniteTransition = rememberInfiniteTransition(label = "pulse_radar")
  val radarSweepAngle by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(2200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "radar_sweep"
  )

  val statusColor = when {
    ramInfo.usedPercentage > 85 -> AlertRed
    ramInfo.usedPercentage > 65 -> WarningAmber
    else -> MatrixGreen
  }

  Scaffold(
    topBar = {
      if (showTopBar) {
        TopAppBar(
          title = {
            Column {
              Text(
                text = "CYBER RAM BOOSTER",
                style = MaterialTheme.typography.titleMedium,
                color = theme.textColor,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 1.sp
              )
              Text(
                text = "স্মার্ট মেমোরি অ্যানালাইজার ও অপ্টিমাইজার",
                style = MaterialTheme.typography.labelSmall,
                color = theme.textSecondary,
                fontSize = 10.sp
              )
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onClose,
              modifier = Modifier.testTag("ram_booster_back_button")
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = theme.textColor)
            }
          },
          actions = {
            IconButton(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                scope.launch {
                  consumingApps = withContext(Dispatchers.IO) {
                    ramRepo.refreshAsync()
                    ramRepo.getMemoryConsumingAppsAsync()
                  }
                }
              }
            ) {
              Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = NeonCyan)
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = theme.background)
        )
      }
    },
    containerColor = theme.background,
    modifier = modifier.fillMaxSize()
  ) { paddingValues ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(paddingValues)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // 1. Futuristic Circular RAM Gauge with Smooth Radar Sweep
      Box(
        modifier = Modifier
          .size(220.dp)
          .clip(CircleShape)
          .background(CyberBlack.copy(alpha = 0.8f))
          .border(1.6.dp, statusColor.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Canvas(modifier = Modifier.size(190.dp)) {
          val center = Offset(size.width / 2f, size.height / 2f)
          val radius = size.width / 2f

          // Outer Track
          drawCircle(
            color = statusColor.copy(alpha = 0.15f),
            radius = radius * 0.90f,
            style = Stroke(width = 10.dp.toPx())
          )

          // Radar Arc Sweep when Boosting
          if (ramInfo.isBoosting) {
            drawArc(
              brush = Brush.sweepGradient(listOf(statusColor, Color.Transparent, statusColor)),
              startAngle = radarSweepAngle,
              sweepAngle = 120f,
              useCenter = false,
              style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            )
          }

          // Active Memory Arc
          val sweepAngle = (animatedPercentage / 100f) * 360f
          drawArc(
            color = statusColor,
            startAngle = -90f,
            sweepAngle = sweepAngle,
            useCenter = false,
            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
          )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          if (ramInfo.isBoosting) {
            CircularProgressIndicator(color = statusColor, modifier = Modifier.size(36.dp), strokeWidth = 3.dp)
            Spacer(modifier = Modifier.height(6.dp))
            Text("OPTIMIZING...", color = statusColor, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
          } else {
            Text(
              text = "${animatedPercentage.toInt()}%",
              style = MaterialTheme.typography.displayMedium,
              color = statusColor,
              fontWeight = FontWeight.Black,
              fontSize = 38.sp
            )
            Text(
              text = if (ramInfo.usedPercentage > 80) "HIGH USAGE" else "OPTIMAL",
              color = theme.textSecondary,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp,
              letterSpacing = 1.sp
            )
          }
        }
      }

      // Memory Statistics Cards Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        StatPill(
          title = "USED RAM",
          value = "${ramInfo.usedMemMb} MB",
          sub = "${ramInfo.usedPercentage}% Total",
          accentColor = AlertRed,
          modifier = Modifier.weight(1f)
        )
        StatPill(
          title = "AVAILABLE",
          value = "${ramInfo.availMemMb} MB",
          sub = "Free Memory",
          accentColor = MatrixGreen,
          modifier = Modifier.weight(1f)
        )
        StatPill(
          title = "TOTAL RAM",
          value = "${ramInfo.totalMemMb} MB",
          sub = "Physical Capacity",
          accentColor = ElectricBlue,
          modifier = Modifier.weight(1f)
        )
      }

      // Boost Button
      Button(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          scope.launch {
            val freed = ramRepo.boostRam()
            lastFreedNotice = "⚡ Optimization complete! Freed $freed MB RAM cache & closed background processes."
            consumingApps = ramRepo.getMemoryConsumingApps()
          }
        },
        enabled = !ramInfo.isBoosting,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("execute_ram_boost_button"),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = statusColor)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Bolt, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (ramInfo.isBoosting) "OPTIMIZING MEMORY..." else "1-TAP SAFE BOOST (র‍্যাম অপ্টিমাইজ করুন)",
            color = Color.Black,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp
          )
        }
      }

      // Freed Notice Card
      AnimatedVisibility(visible = lastFreedNotice != null) {
        lastFreedNotice?.let { notice ->
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(MatrixGreen.copy(alpha = 0.15f))
              .border(1.dp, MatrixGreen.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
              .padding(12.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MatrixGreen, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(notice, color = MatrixGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }

      // Memory Consuming Apps Section
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = theme.card),
        border = androidx.compose.foundation.BorderStroke(1.dp, theme.cardBorder)
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Memory, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "TOP MEMORY CONSUMING APPS",
                style = MaterialTheme.typography.titleSmall,
                color = theme.textColor,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
              )
            }
            Text(
              text = "${consumingApps.size} detected",
              color = theme.textSecondary,
              fontSize = 10.sp
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          consumingApps.take(6).forEach { appItem ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(theme.background)
                .border(0.8.dp, theme.cardBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(appItem.appName, color = theme.textColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text(appItem.packageName, color = theme.textSecondary, fontSize = 8.sp, maxLines = 1)
              }
              Text(
                text = "~${appItem.memoryMb} MB",
                color = if (appItem.memoryMb > 100) WarningAmber else MatrixGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
              )
            }
          }
        }
      }

      // Safe Optimization Notice Card (Transparent, truthful description)
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color(0xFF0F172A).copy(alpha = 0.7f))
          .border(1.dp, ElectricBlue.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
          .padding(12.dp)
      ) {
        Row {
          Icon(Icons.Default.Security, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "TRUTHFUL & SAFE ANDROID OPTIMIZATION",
              color = ElectricBlue,
              fontWeight = FontWeight.Bold,
              fontSize = 10.5.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "অ্যান্ড্রয়েড লিনাক্স কার্নেলের মেমরি নিয়ম মেনে এই অপ্টিমাইজার অপ্রয়োজনীয় ব্যাকগ্রাউন্ড ক্যাশ এবং ইনঅ্যাক্টিভ প্রোসেস বন্ধ করে ফ্রেশ র‍্যাম প্রস্তুত করে। কোনো বিভ্রান্তিকর বা ক্ষতিকর সিস্টেম মডিফিকেশন করা হয় না।",
              color = theme.textColor.copy(alpha = 0.8f),
              fontSize = 9.sp,
              lineHeight = 13.sp
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun StatPill(
  title: String,
  value: String,
  sub: String,
  accentColor: Color,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(accentColor.copy(alpha = 0.12f))
      .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
      .padding(10.dp)
  ) {
    Column {
      Text(title, color = accentColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
      Spacer(modifier = Modifier.height(2.dp))
      Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
      Text(sub, color = Color.White.copy(alpha = 0.6f), fontSize = 8.sp)
    }
  }
}
