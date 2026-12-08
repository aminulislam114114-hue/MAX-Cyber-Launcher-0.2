package com.cyberos.nexuslauncher.hud

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.WarningAmber
import com.example.R
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val CenterDisplayFont = FontFamily(Font(R.font.audiowide))

/**
 * Orbit Center Time HUD matching Pic 1 layout with Transient Holographic Chronometer:
 * - Uppercase bold Weekday & Month/Day at the top
 * - Large bold 12-hour digital clock (`07:51` + `Pm`/`Am`)
 * - Temperature (`24°C`) & uppercase location (`DHAKA`) below the clock
 * - Bottom row of 3 working icons: Alarm (left), Google News (center), Google Workspace (right)
 */
@Composable
fun OrbitCenterTimeDetailCore(
  weather: CyberWeather,
  accentColor: Color = NeonCyan,
  ringMode: OrbitRingMode = OrbitRingMode.SYSTEM,
  spinTrigger: Int = 0,
  onTriggerSpin: () -> Unit = {},
  onToggleMode: () -> Unit = {},
  onTimeClick: () -> Unit = {},
  onWeatherClick: () -> Unit = {},
  onOpenNews: () -> Unit = {},
  onOpenAlarm: () -> Unit = {},
  onOpenGoogleNews: () -> Unit = onOpenNews,
  onOpenGoogleWorkspace: () -> Unit = {},
  isTransparentCenter: Boolean = false,
  orbitCenterDrawableRes: Int? = null,
  modifier: Modifier = Modifier
) {
  val isGlowOn = com.cyberos.nexuslauncher.ui.theme.LauncherTheme.isGlowActive
  val textGlow = com.cyberos.nexuslauncher.ui.theme.LauncherTheme.textGlowEnabled

  val nowState = rememberMinuteClock()

  val detectedLocation = remember {
    try {
      val tz = TimeZone.getDefault().id
      val raw = tz.substringAfterLast("/").replace("_", " ").uppercase(Locale.getDefault())
      if (raw.isNotEmpty() && raw != "GMT" && raw != "UTC") raw else "DHAKA"
    } catch (_: Exception) {
      "DHAKA"
    }
  }

  val animProgress = remember { Animatable(0f) }
  val isAnimActive = animProgress.value > 0f && animProgress.value < 1f

  LaunchedEffect(spinTrigger) {
    if (spinTrigger > 0) {
      animProgress.snapTo(0f)
      animProgress.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 2600, easing = LinearEasing)
      )
    }
  }

  val infiniteTransition = rememberInfiniteTransition(label = "ambient_hud_rot")
  val borderRotationState = infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 18000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "hud_border_rotation"
  )

  var totalDragY by remember { mutableFloatStateOf(0f) }
  var triggeredInSwipe by remember { mutableStateOf(false) }

  val hasReadabilityOverlay = isTransparentCenter || orbitCenterDrawableRes != null

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .clip(CircleShape)
      .background(
        when {
          orbitCenterDrawableRes != null -> Color.Black
          isTransparentCenter -> Color.Transparent
          else -> Color.Black
        }
      )
      .pointerInput(Unit) {
        detectDragGestures(
          onDragStart = {
            totalDragY = 0f
            triggeredInSwipe = false
          },
          onDragEnd = {
            if (!triggeredInSwipe && totalDragY < -35f) {
              onToggleMode()
            }
            totalDragY = 0f
            triggeredInSwipe = false
          },
          onDragCancel = {
            totalDragY = 0f
            triggeredInSwipe = false
          },
          onDrag = { _, dragAmount ->
            totalDragY += dragAmount.y
            if (!triggeredInSwipe && totalDragY < -60f) {
              triggeredInSwipe = true
              onToggleMode()
            }
          }
        )
      }
      .padding(4.dp),
    contentAlignment = Alignment.Center
  ) {
    val scale = (maxWidth.value / 196f).coerceIn(0.76f, 1.35f)

    if (orbitCenterDrawableRes != null) {
      Image(
        painter = painterResource(id = orbitCenterDrawableRes),
        contentDescription = "Orbit Ring Center Theme",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .clip(CircleShape)
          .testTag("orbit_center_theme_image")
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clip(CircleShape)
          .background(Color.Black.copy(alpha = 0.22f))
      )
    }

    // 1. Canvas Layer: Ambient border rings + Transient Holographic Chronometer Overlay
    val p = animProgress.value

    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = size.minDimension / 2f
      val borderRotation = borderRotationState.value

      if (isGlowOn) {
        drawCircle(
          brush = Brush.sweepGradient(
            listOf(
              accentColor.copy(alpha = 0.65f),
              accentColor.copy(alpha = 0.14f),
              MatrixGreen.copy(alpha = 0.55f),
              accentColor.copy(alpha = 0.65f)
            )
          ),
          radius = radius * 0.98f,
          center = center,
          style = Stroke(width = 1.1.dp.toPx())
        )
      }

      if (isGlowOn) {
        drawCircle(
          color = accentColor.copy(alpha = 0.10f),
          radius = radius * 0.91f,
          center = center,
          style = Stroke(
            width = 0.8.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 14f), borderRotation)
          )
        )
      }

      if (isAnimActive) {
        val holoAlpha = when {
          p < 0.16f -> (p / 0.16f)
          p < 0.84f -> 1.0f
          else -> ((1f - p) / 0.16f).coerceIn(0f, 1f)
        }

        val holoScale = when {
          p < 0.16f -> 0.75f + 0.25f * (p / 0.16f)
          p < 0.84f -> 1.0f
          else -> 1.0f + 0.15f * ((p - 0.84f) / 0.16f)
        }

        scale(holoScale, center) {
          val arcAngle1 = p * 720f
          val arcAngle2 = -p * 540f

          drawArc(
            color = accentColor.copy(alpha = 0.65f * holoAlpha),
            startAngle = arcAngle1,
            sweepAngle = 65f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.94f, center.y - radius * 0.94f),
            size = Size(radius * 1.88f, radius * 1.88f),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
          )

          drawArc(
            color = WarningAmber.copy(alpha = 0.75f * holoAlpha),
            startAngle = arcAngle2,
            sweepAngle = 45f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.94f, center.y - radius * 0.94f),
            size = Size(radius * 1.88f, radius * 1.88f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
          )

          for (i in 0 until 12) {
            val angleDeg = i * 30f - 90f
            val angleRad = (angleDeg * PI / 180f).toFloat()
            val isMajorCardinal = (i % 3 == 0)

            val markerRadius = radius * 0.92f
            val nodeX = center.x + markerRadius * cos(angleRad)
            val nodeY = center.y + markerRadius * sin(angleRad)

            val markerColor = if (isMajorCardinal) {
              if (i == 0) WarningAmber else Color.White
            } else {
              accentColor
            }

            drawCircle(
              color = markerColor.copy(alpha = 0.35f * holoAlpha),
              radius = if (isMajorCardinal) 5.dp.toPx() else 3.dp.toPx(),
              center = Offset(nodeX, nodeY)
            )
            drawCircle(
              color = markerColor.copy(alpha = 0.95f * holoAlpha),
              radius = if (isMajorCardinal) 2.4.dp.toPx() else 1.4.dp.toPx(),
              center = Offset(nodeX, nodeY)
            )

            val innerR = markerRadius - if (isMajorCardinal) 8.dp.toPx() else 4.dp.toPx()
            val innerX = center.x + innerR * cos(angleRad)
            val innerY = center.y + innerR * sin(angleRad)

            drawLine(
              color = markerColor.copy(alpha = 0.75f * holoAlpha),
              start = Offset(nodeX, nodeY),
              end = Offset(innerX, innerY),
              strokeWidth = if (isMajorCardinal) 2.dp.toPx() else 1.dp.toPx(),
              cap = StrokeCap.Round
            )
          }

          val calNow = Calendar.getInstance()
          val nowMs = calNow.timeInMillis
          val sec = calNow.get(Calendar.SECOND)
          val ms = (nowMs % 1000).toInt()
          val min = calNow.get(Calendar.MINUTE)
          val hr = calNow.get(Calendar.HOUR)
          val currentSecondAngle = (sec + ms / 1000f) * 6f
          val currentMinuteAngle = (min + sec / 60f) * 6f
          val currentHourAngle = (hr + min / 60f) * 30f

          val spinPhase = (p / 0.72f).coerceIn(0f, 1f)
          val spinAngle = (1f - FastOutSlowInEasing.transform(spinPhase)) * -1080f

          val effHourAngle = currentHourAngle + spinAngle * 0.4f
          val effMinuteAngle = currentMinuteAngle + spinAngle * 0.75f
          val effSecondAngle = currentSecondAngle + spinAngle

          drawArc(
            brush = Brush.sweepGradient(
              listOf(
                Color.Transparent,
                accentColor.copy(alpha = 0.15f * holoAlpha),
                MatrixGreen.copy(alpha = 0.35f * holoAlpha),
                Color.Transparent
              )
            ),
            startAngle = effSecondAngle - 60f,
            sweepAngle = 60f,
            useCenter = true,
            topLeft = Offset(center.x - radius * 0.88f, center.y - radius * 0.88f),
            size = Size(radius * 1.76f, radius * 1.76f)
          )

          val hourRad = ((effHourAngle - 90f) * PI / 180f).toFloat()
          val hourLen = radius * 0.48f
          val hourEnd = Offset(center.x + hourLen * cos(hourRad), center.y + hourLen * sin(hourRad))
          drawLine(
            color = accentColor.copy(alpha = 0.45f * holoAlpha),
            start = center,
            end = hourEnd,
            strokeWidth = 7.dp.toPx(),
            cap = StrokeCap.Round
          )
          drawLine(
            color = accentColor.copy(alpha = 0.95f * holoAlpha),
            start = center,
            end = hourEnd,
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
          )

          val minRad = ((effMinuteAngle - 90f) * PI / 180f).toFloat()
          val minLen = radius * 0.70f
          val minEnd = Offset(center.x + minLen * cos(minRad), center.y + minLen * sin(minRad))
          drawLine(
            color = Color.White.copy(alpha = 0.35f * holoAlpha),
            start = center,
            end = minEnd,
            strokeWidth = 5.dp.toPx(),
            cap = StrokeCap.Round
          )
          drawLine(
            color = Color.White.copy(alpha = 0.98f * holoAlpha),
            start = center,
            end = minEnd,
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
          )

          val secRad = ((effSecondAngle - 90f) * PI / 180f).toFloat()
          val secLen = radius * 0.86f
          val secTailLen = radius * 0.20f
          val secEnd = Offset(center.x + secLen * cos(secRad), center.y + secLen * sin(secRad))
          val secTail = Offset(center.x - secTailLen * cos(secRad), center.y - secTailLen * sin(secRad))

          drawLine(
            color = WarningAmber.copy(alpha = 0.95f * holoAlpha),
            start = secTail,
            end = secEnd,
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
          )
          drawCircle(
            color = Color.White.copy(alpha = holoAlpha),
            radius = 2.8.dp.toPx(),
            center = secEnd
          )
          drawCircle(
            color = WarningAmber.copy(alpha = 0.5f * holoAlpha),
            radius = 5.5.dp.toPx(),
            center = secEnd
          )

          if (p in 0.72f..0.88f) {
            val shockT = (p - 0.72f) / 0.16f
            val waveR = radius * (0.3f + shockT * 0.65f)
            val waveAlpha = ((1f - shockT) * holoAlpha).coerceIn(0f, 1f)

            drawCircle(
              color = Color.White.copy(alpha = waveAlpha * 0.75f),
              radius = waveR,
              center = center,
              style = Stroke(width = (3.dp * (1f - shockT)).toPx())
            )
            drawCircle(
              color = accentColor.copy(alpha = waveAlpha * 0.45f),
              radius = waveR * 0.92f,
              center = center,
              style = Stroke(width = 1.5.dp.toPx())
            )
          }

          drawCircle(
            color = CyberBlack.copy(alpha = holoAlpha),
            radius = 6.dp.toPx(),
            center = center
          )
          drawCircle(
            color = if (p in 0.72f..0.84f) Color.White else accentColor.copy(alpha = holoAlpha),
            radius = 3.6.dp.toPx(),
            center = center
          )
        }
      }
    }

    val readabilityShadow = if (hasReadabilityOverlay) {
      Shadow(color = Color.Black.copy(alpha = 0.90f), offset = Offset(0f, 1.5f), blurRadius = 8f)
    } else if (textGlow && isGlowOn) {
      Shadow(color = accentColor.copy(alpha = 0.75f), offset = Offset.Zero, blurRadius = 8f)
    } else {
      null
    }

    val now = nowState.value

    // 2. Pic-1 Style Clean White Telemetry Stack
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = (8f * scale).dp, vertical = (6f * scale).dp)
    ) {
      // Top Weekday & Month/Day (e.g. SUNDAY / NOVEMBER 29)
      Text(
        text = now.weekdayText.ifEmpty { "SUNDAY" },
        style = TextStyle(
          fontFamily = CenterDisplayFont,
          fontWeight = FontWeight.Bold,
          fontSize = (12.5f * scale).sp,
          letterSpacing = (0.8f * scale).sp,
          color = Color.White,
          shadow = readabilityShadow
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height((2f * scale).dp))

      Text(
        text = now.monthDayText.ifEmpty { "NOVEMBER 29" },
        style = TextStyle(
          fontFamily = CenterDisplayFont,
          fontWeight = FontWeight.Bold,
          fontSize = (11f * scale).sp,
          letterSpacing = (0.6f * scale).sp,
          color = Color.White,
          shadow = readabilityShadow
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height((4f * scale).dp))

      // Prominent 12h Digital Clock (`07:51 Pm`)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
          .testTag("orbit_center_clock_button")
          .semantics { contentDescription = "Spin Clock Hands" }
          .clip(RoundedCornerShape(8.dp))
          .clickable {
            onTimeClick()
            onTriggerSpin()
          }
          .padding(horizontal = (4f * scale).dp, vertical = (1f * scale).dp)
      ) {
        Text(
          text = now.timeText.ifEmpty { "07:51" },
          style = TextStyle(
            fontFamily = CenterDisplayFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (28f * scale).sp,
            letterSpacing = (1.0f * scale).sp,
            color = if (isAnimActive) WarningAmber else Color.White,
            shadow = readabilityShadow
          ),
          maxLines = 1
        )
        Spacer(modifier = Modifier.width((3f * scale).dp))
        Text(
          text = now.amPmText,
          style = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = (12f * scale).sp,
            color = if (isAnimActive) WarningAmber else Color.White,
            shadow = readabilityShadow
          ),
          maxLines = 1
        )
      }

      Spacer(modifier = Modifier.height((2f * scale).dp))

      // Temperature (`24°C`) & Location (`DHAKA`)
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .testTag("orbit_center_weather_button")
          .clip(RoundedCornerShape(6.dp))
          .clickable { onWeatherClick() }
          .padding(horizontal = (6f * scale).dp, vertical = (1f * scale).dp)
      ) {
        Text(
          text = "${weather.temperatureC}°C",
          style = TextStyle(
            fontFamily = CenterDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (15.5f * scale).sp,
            letterSpacing = (0.4f * scale).sp,
            color = Color.White,
            shadow = readabilityShadow
          ),
          maxLines = 1
        )
        Text(
          text = detectedLocation,
          style = TextStyle(
            fontFamily = CenterDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = (9f * scale).sp,
            letterSpacing = (0.7f * scale).sp,
            color = Color.White,
            shadow = readabilityShadow
          ),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Spacer(modifier = Modifier.height((5f * scale).dp))

      // Bottom Row: Alarm (Left), Google News (Center), Google Workspace (Right)
      Row(
        modifier = Modifier.width((122f * scale).dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // 1. Alarm
        Box(
          modifier = Modifier
            .size((32f * scale).dp)
            .testTag("orbit_center_alarm_button")
            .semantics { contentDescription = "Alarm" }
            .clip(CircleShape)
            .clickable { onOpenAlarm() },
          contentAlignment = Alignment.Center
        ) {
          AlarmClockLineIcon(
            modifier = Modifier.size((19f * scale).dp),
            tint = Color.White
          )
        }

        // 2. Google News
        Box(
          modifier = Modifier
            .size((32f * scale).dp)
            .testTag("orbit_center_google_news_button")
            .semantics { contentDescription = "Google News" }
            .clip(CircleShape)
            .clickable { onOpenGoogleNews() },
          contentAlignment = Alignment.Center
        ) {
          GoogleNewsZigzagIcon(
            modifier = Modifier.size((18f * scale).dp),
            tint = Color.White,
            cutoutColor = if (hasReadabilityOverlay) Color(0xFF0A0A0A) else Color.Black
          )
        }

        // 3. Google Workspace (Bell icon matching Pic 1)
        Box(
          modifier = Modifier
            .size((32f * scale).dp)
            .testTag("orbit_center_google_workspace_button")
            .semantics { contentDescription = "Google Workspace" }
            .clip(CircleShape)
            .clickable { onOpenGoogleWorkspace() },
          contentAlignment = Alignment.Center
        ) {
          WorkspaceBellOutlineIcon(
            modifier = Modifier.size((19f * scale).dp),
            tint = Color.White
          )
        }
      }
    }
  }
}

@Composable
private fun AlarmClockLineIcon(
  modifier: Modifier = Modifier,
  tint: Color = Color.White
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h * 0.54f
    val r = w * 0.37f
    val strokePx = (w * 0.085f).coerceAtLeast(1.5f)

    // Clock circle
    drawCircle(
      color = tint,
      radius = r,
      center = Offset(cx, cy),
      style = Stroke(width = strokePx)
    )

    // Left twin bell arc
    drawArc(
      color = tint,
      startAngle = 195f,
      sweepAngle = 70f,
      useCenter = false,
      topLeft = Offset(cx - r * 1.18f, cy - r * 1.24f),
      size = Size(r * 0.85f, r * 0.72f),
      style = Stroke(width = strokePx * 1.05f, cap = StrokeCap.Round)
    )

    // Right twin bell arc
    drawArc(
      color = tint,
      startAngle = 275f,
      sweepAngle = 70f,
      useCenter = false,
      topLeft = Offset(cx + r * 0.33f, cy - r * 1.24f),
      size = Size(r * 0.85f, r * 0.72f),
      style = Stroke(width = strokePx * 1.05f, cap = StrokeCap.Round)
    )

    // Clock hands (~10:25 matching Pic 1)
    drawLine(
      color = tint,
      start = Offset(cx, cy),
      end = Offset(cx - r * 0.12f, cy - r * 0.56f),
      strokeWidth = strokePx * 0.95f,
      cap = StrokeCap.Round
    )
    drawLine(
      color = tint,
      start = Offset(cx, cy),
      end = Offset(cx + r * 0.40f, cy + r * 0.34f),
      strokeWidth = strokePx * 0.95f,
      cap = StrokeCap.Round
    )
  }
}

@Composable
private fun GoogleNewsZigzagIcon(
  modifier: Modifier = Modifier,
  tint: Color = Color.White,
  cutoutColor: Color = Color.Black
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val left = w * 0.12f
    val right = w * 0.88f
    val topBase = h * 0.16f
    val bottomBase = h * 0.84f
    val toothH = h * 0.085f
    val teeth = 3
    val step = (right - left) / (teeth * 2f)

    val path = Path().apply {
      moveTo(left, topBase)
      for (i in 0 until teeth) {
        val peakX = left + step * (i * 2 + 1)
        val valleyX = left + step * (i * 2 + 2)
        lineTo(peakX, topBase - toothH)
        lineTo(valleyX, topBase)
      }
      lineTo(right, bottomBase)
      for (i in teeth - 1 downTo 0) {
        val peakX = left + step * (i * 2 + 1)
        val valleyX = left + step * (i * 2)
        lineTo(peakX, bottomBase + toothH)
        lineTo(valleyX, bottomBase)
      }
      close()
    }
    drawPath(path = path, color = tint)

    val barStroke = h * 0.085f
    val barLeft = left + (right - left) * 0.18f
    val barRight = right - (right - left) * 0.18f
    listOf(0.37f, 0.51f, 0.65f).forEach { yFrac ->
      drawRoundRect(
        color = cutoutColor,
        topLeft = Offset(barLeft, h * yFrac - barStroke / 2f),
        size = Size(barRight - barLeft, barStroke),
        cornerRadius = CornerRadius(barStroke / 2f, barStroke / 2f)
      )
    }
  }
}

@Composable
private fun WorkspaceBellOutlineIcon(
  modifier: Modifier = Modifier,
  tint: Color = Color.White
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val strokePx = (w * 0.082f).coerceAtLeast(1.5f)

    // Top ring loop
    drawCircle(
      color = tint,
      radius = w * 0.065f,
      center = Offset(cx, h * 0.13f),
      style = Stroke(width = strokePx * 0.9f)
    )

    // Bell outline body
    val bellPath = Path().apply {
      moveTo(cx, h * 0.20f)
      cubicTo(
        w * 0.28f, h * 0.20f,
        w * 0.24f, h * 0.44f,
        w * 0.23f, h * 0.62f
      )
      cubicTo(
        w * 0.22f, h * 0.70f,
        w * 0.13f, h * 0.73f,
        w * 0.13f, h * 0.78f
      )
      lineTo(w * 0.87f, h * 0.78f)
      cubicTo(
        w * 0.87f, h * 0.73f,
        w * 0.78f, h * 0.70f,
        w * 0.77f, h * 0.62f
      )
      cubicTo(
        w * 0.76f, h * 0.44f,
        w * 0.72f, h * 0.20f,
        cx, h * 0.20f
      )
      close()
    }
    drawPath(
      path = bellPath,
      color = tint,
      style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Clapper arc at bottom center
    drawArc(
      color = tint,
      startAngle = 0f,
      sweepAngle = 180f,
      useCenter = false,
      topLeft = Offset(cx - w * 0.09f, h * 0.76f),
      size = Size(w * 0.18f, h * 0.14f),
      style = Stroke(width = strokePx, cap = StrokeCap.Round)
    )
  }
}

@Immutable
private data class MinuteClockSnapshot(
  val timeText: String,
  val amPmText: String,
  val weekdayText: String,
  val monthDayText: String
)

private fun readMinuteClockSnapshot(
  timeFormat: SimpleDateFormat,
  amPmFormat: SimpleDateFormat,
  dayFormat: SimpleDateFormat,
  monthDayFormat: SimpleDateFormat
): MinuteClockSnapshot {
  val now = Date(System.currentTimeMillis())
  val rawAmPm = amPmFormat.format(now).trim().lowercase(Locale.ENGLISH)
  val formattedAmPm = when {
    rawAmPm.startsWith("p") -> "Pm"
    rawAmPm.startsWith("a") -> "Am"
    else -> rawAmPm.replaceFirstChar { it.uppercase(Locale.getDefault()) }
  }
  return MinuteClockSnapshot(
    timeText = timeFormat.format(now),
    amPmText = formattedAmPm,
    weekdayText = dayFormat.format(now).uppercase(Locale.getDefault()),
    monthDayText = monthDayFormat.format(now).uppercase(Locale.getDefault())
  )
}

@Composable
private fun rememberMinuteClock(): State<MinuteClockSnapshot> {
  val timeFormat = remember { SimpleDateFormat("hh:mm", Locale.getDefault()) }
  val amPmFormat = remember { SimpleDateFormat("a", Locale.ENGLISH) }
  val dayFormat = remember { SimpleDateFormat("EEEE", Locale.getDefault()) }
  val monthDayFormat = remember { SimpleDateFormat("MMMM d", Locale.getDefault()) }
  val state = remember {
    mutableStateOf(readMinuteClockSnapshot(timeFormat, amPmFormat, dayFormat, monthDayFormat))
  }
  LaunchedEffect(Unit) {
    while (true) {
      state.value = readMinuteClockSnapshot(timeFormat, amPmFormat, dayFormat, monthDayFormat)
      delay((60_000L - System.currentTimeMillis() % 60_000L).coerceAtLeast(100L))
    }
  }
  return state
}
