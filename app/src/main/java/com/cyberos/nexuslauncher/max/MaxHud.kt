package com.cyberos.nexuslauncher.max

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

val MaxCyan = Color(0xFF00E5FF)
val MaxGreen = Color(0xFF00FF9C)
val MaxAmber = Color(0xFFFFC400)
val MaxRed = Color(0xFFFF3D71)
val MaxBg = Color(0xFF05080D)

@Composable
fun MaxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = MaxCyan, secondary = MaxGreen, background = MaxBg, surface = Color(0xFF0B1118),
            surfaceVariant = Color(0xFF152030), onPrimary = Color.Black, onBackground = Color.White,
            onSurface = Color.White, error = MaxRed
        ),
        content = content
    )
}

fun stateColor(s: MaxState) = when (s) {
    MaxState.IDLE -> MaxCyan; MaxState.LISTENING -> MaxGreen; MaxState.THINKING -> MaxAmber; MaxState.SPEAKING -> MaxRed
}

/** Max-এর ঘূর্ণায়মান ওরব — HUD ও ভাসমান বাবল দুই জায়গাতেই */
@Composable
fun MaxOrb(modifier: Modifier = Modifier, size: Dp = 190.dp, showLabel: Boolean = true) {
    val state by MaxController.state.collectAsState()
    val level by MaxController.level.collectAsState()
    val color by animateColorAsState(stateColor(state), label = "c")
    val inf = rememberInfiniteTransition(label = "orb")
    val spin by inf.animateFloat(0f, 360f,
        infiniteRepeatable(tween(if (state == MaxState.THINKING) 1400 else 9000, easing = LinearEasing)), label = "s")
    val pulse by inf.animateFloat(0.92f, 1.08f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "p")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2
            val amp = when (state) { MaxState.LISTENING -> 1f + level * 0.3f; MaxState.SPEAKING -> pulse; else -> 1f }
            val core = r * 0.5f * amp
            drawCircle(color.copy(alpha = 0.15f), core)
            drawCircle(color, core, style = Stroke(3f))
            val mid = r * 0.72f
            rotate(spin) {
                drawArc(color, 0f, 90f, false, Offset(center.x - mid, center.y - mid), Size(mid * 2, mid * 2), style = Stroke(7f, cap = StrokeCap.Round))
                drawArc(color, 180f, 90f, false, Offset(center.x - mid, center.y - mid), Size(mid * 2, mid * 2), style = Stroke(7f, cap = StrokeCap.Round))
            }
            rotate(-spin * 1.6f) {
                drawCircle(color.copy(alpha = 0.6f), r * 0.92f, style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 14f))))
            }
        }
        if (showLabel) Text("MAX", color = color, fontSize = (size.value / 16f).coerceAtLeast(9f).sp)
    }
}

/** হোম স্ক্রিনের orbit ring-এর মাইক আইকনের জায়গায় বসান / ট্যাপে Max চালু-বন্ধ */
@Composable
fun MaxHud(modifier: Modifier = Modifier, size: Dp = 190.dp) {
    val ctx = LocalContext.current
    val caption by MaxController.caption.collectAsState()
    val notice by MaxController.notice.collectAsState()
    val state by MaxController.state.collectAsState()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r[Manifest.permission.RECORD_AUDIO] == true) MaxController.toggleVoice()
    }
    var locked by remember { mutableStateOf(EmergencyLock.isLocked(ctx)) }
    LaunchedEffect(state) { locked = EmergencyLock.isLocked(ctx) }

    Column(modifier.testTag("max_hud"), horizontalAlignment = Alignment.CenterHorizontally) {
        MaxOrb(
            Modifier
                .testTag("max_hud_orb")
                .clickable(remember { MutableInteractionSource() }, null) {
                    val hasMic = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (hasMic) MaxController.toggleVoice()
                    else launcher.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE))
                }, size
        )
        if (caption.isNotBlank()) {
            Text(caption, color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
        }
        if (notice.isNotBlank()) {
            Text(notice, color = MaxAmber, fontSize = 12.sp, textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp).clickable { MaxController.notice.value = "" })
        }
        if (locked) {
            Text("🛑 ইমার্জেন্সি লক চালু — আনলক করতে ট্যাপ করুন", color = MaxRed, fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp).clickable {
                    AuthGate.require(ctx, ctx as? androidx.fragment.app.FragmentActivity, "ইমার্জেন্সি লক খুলুন") { ok ->
                        if (ok) { EmergencyLock.unlock(ctx); locked = false }
                    }
                })
        }
    }
}
