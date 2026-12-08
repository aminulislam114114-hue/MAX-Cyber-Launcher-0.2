package com.cyberos.nexuslauncher.hud

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.cyberos.nexuslauncher.data.rememberAppIcon
import com.cyberos.nexuslauncher.drawer.AppCategory
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val MEDIA_KEYWORDS = listOf(
  "youtube", "ytmusic", "spotify", "music", "video", "vlc", "mxtech", "player",
  "saavn", "gaana", "wynk", "resso", "soundcloud", "tidal", "deezer", "netflix",
  "prime", "hotstar", "plex", "twitch", "kodi", "foobar", "poweramp", "pulsar",
  "musicolet", "lark", "snaptube", "vidmate", "mp3", "mp4", "audio", "radio",
  "podcast", "audify", "boomplay", "shazam", "phonograph", "retro"
)

fun findMediaPlayerApps(apps: List<AppItem>): List<AppItem> {
  return apps.filter { app ->
    if (app.category == AppCategory.MEDIA) return@filter true
    val pkg = app.packageName.lowercase()
    val name = app.displayName.lowercase()
    MEDIA_KEYWORDS.any { kw -> pkg.contains(kw) || name.contains(kw) }
  }.sortedBy { it.displayName.lowercase() }
}

@Stable
class OrbitMediaState(context: Context) {
  private val prefs = context.getSharedPreferences("orbit_media_center", Context.MODE_PRIVATE)
  private val audioManager = runCatching {
    context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
  }.getOrNull()

  var connectedPackage by mutableStateOf(prefs.getString("connected_pkg", null))
    private set
  var connectedAppName by mutableStateOf(prefs.getString("connected_name", null))
    private set
  var isVisualizerEnabled by mutableStateOf(prefs.getBoolean("visualizer_enabled", false))
    private set
  var isSystemAudioActive by mutableStateOf(runCatching { audioManager?.isMusicActive == true }.getOrDefault(false))
    internal set
  var statusLabel by mutableStateOf(
    prefs.getString("connected_name", null)?.let { "LINKED: $it" } ?: "CONNECT MUSIC / VIDEO"
  )
    private set

  val shouldAnimateInBackground: Boolean
    get() = isVisualizerEnabled || isSystemAudioActive

  fun refreshSystemPlayback() {
    isSystemAudioActive = runCatching { audioManager?.isMusicActive == true }.getOrDefault(false)
  }

  fun connectApp(app: AppItem) {
    connectedPackage = app.packageName
    connectedAppName = app.displayName
    isVisualizerEnabled = true
    statusLabel = "PLAYING • ${app.displayName.uppercase()}"
    prefs.edit()
      .putString("connected_pkg", app.packageName)
      .putString("connected_name", app.displayName)
      .putBoolean("visualizer_enabled", true)
      .apply()
  }

  fun toggleVisualizer(enable: Boolean? = null) {
    val next = enable ?: !isVisualizerEnabled
    isVisualizerEnabled = next
    prefs.edit().putBoolean("visualizer_enabled", next).apply()
    statusLabel = if (next) {
      connectedAppName?.let { "VISUALIZER • ${it.uppercase()}" } ?: "MUSICAL VISUALIZER ON"
    } else {
      "VISUALIZER PAUSED"
    }
  }

  fun stopBackgroundVisualizer() {
    isVisualizerEnabled = false
    prefs.edit().putBoolean("visualizer_enabled", false).apply()
    statusLabel = "IDLE"
  }

  fun sendMediaKey(keyCode: Int) {
    val eventTime = SystemClock.uptimeMillis()
    runCatching {
      audioManager?.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0))
      audioManager?.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0))
    }
    if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
      isVisualizerEnabled = !isVisualizerEnabled || isSystemAudioActive
      prefs.edit().putBoolean("visualizer_enabled", isVisualizerEnabled).apply()
    } else {
      isVisualizerEnabled = true
      prefs.edit().putBoolean("visualizer_enabled", true).apply()
    }
    refreshSystemPlayback()
  }

  fun buildAudioCallback(): Any? {
    val am = audioManager ?: return null
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
    val cb = object : AudioManager.AudioPlaybackCallback() {
      override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
        val active = !configs.isNullOrEmpty() || runCatching { am.isMusicActive }.getOrDefault(false)
        isSystemAudioActive = active
      }
    }
    runCatching { am.registerAudioPlaybackCallback(cb, null) }
    return cb
  }

  fun unregisterAudioCallback(callback: Any?) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && callback is AudioManager.AudioPlaybackCallback) {
      runCatching { audioManager?.unregisterAudioPlaybackCallback(callback) }
    }
  }
}

@Composable
fun rememberOrbitMediaState(): OrbitMediaState {
  val context = LocalContext.current
  val state = remember(context) { OrbitMediaState(context) }
  DisposableEffect(state) {
    state.refreshSystemPlayback()
    val cb = state.buildAudioCallback()
    onDispose {
      state.unregisterAudioCallback(cb)
    }
  }
  return state
}

fun launchFallbackMediaPlayer(context: Context) {
  runCatching {
    val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  }
}

/**
 * Musical equalizer & spectrum pulse animation rendered inside the Orbit Ring center.
 * Runs in the background (even behind Clock/Apps) whenever music/video is linked or playing.
 */
@Composable
fun OrbitCenterMusicVisualizerBackground(
  isAnimating: Boolean,
  accentColor: Color,
  intenseMode: Boolean = false,
  modifier: Modifier = Modifier
) {
  if (!isAnimating) return

  val infiniteTransition = rememberInfiniteTransition(label = "orbit_music_visualizer")
  val beatPhase by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1500, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "music_beat_phase"
  )
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.88f,
    targetValue = 1.04f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "music_pulse_scale"
  )

  val alphaScale = if (intenseMode) 0.92f else 0.56f

  Canvas(
    modifier = modifier
      .fillMaxSize()
      .clip(CircleShape)
      .testTag("orbit_center_music_visualizer")
  ) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension / 2f

    // 1. Soft musical aurora aura
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          NeonMagenta.copy(alpha = 0.22f * alphaScale),
          accentColor.copy(alpha = 0.14f * alphaScale),
          Color.Transparent
        )
      ),
      radius = radius * 0.96f * pulseScale,
      center = center
    )

    // 2. Pulsing concentric beat ring
    drawCircle(
      brush = Brush.sweepGradient(
        listOf(NeonMagenta, NeonCyan, MatrixGreen, ElectricBlue, NeonMagenta)
      ),
      radius = radius * 0.86f * pulseScale,
      center = center,
      alpha = 0.45f * alphaScale,
      style = Stroke(width = 1.8.dp.toPx())
    )

    // 3. Radial 28-bar stereo equalizer spectrum inside center edge
    val barCount = 28
    val innerBase = radius * 0.72f
    for (i in 0 until barCount) {
      val angle = (i * (360f / barCount)) * PI / 180.0
      val harmonic = abs(sin(beatPhase * 2.0 + i * 0.55)) * 0.65 +
        abs(cos(beatPhase * 3.0 - i * 0.35)) * 0.35
      val barLen = (radius * 0.06f) + (radius * 0.17f * harmonic.toFloat())
      val startX = center.x + (innerBase * cos(angle)).toFloat()
      val startY = center.y + (innerBase * sin(angle)).toFloat()
      val endX = center.x + ((innerBase + barLen) * cos(angle)).toFloat()
      val endY = center.y + ((innerBase + barLen) * sin(angle)).toFloat()

      val barColor = when (i % 3) {
        0 -> NeonMagenta
        1 -> NeonCyan
        else -> accentColor
      }
      drawLine(
        color = barColor.copy(alpha = 0.80f * alphaScale),
        start = Offset(startX, startY),
        end = Offset(endX, endY),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Round
      )
    }

    // 4. Horizontal bottom equalizer bars inside center
    val eqBars = 9
    val eqWidth = radius * 0.82f
    val startEqX = center.x - eqWidth / 2f
    val stepX = eqWidth / (eqBars - 1).coerceAtLeast(1)
    val baseY = center.y + radius * 0.52f
    for (b in 0 until eqBars) {
      val hFactor = abs(sin(beatPhase * 2.5 + b * 0.85)).toFloat()
      val barH = (4f + hFactor * 16f).dp.toPx()
      val bx = startEqX + b * stepX
      drawLine(
        color = if (b % 2 == 0) NeonMagenta.copy(alpha = 0.72f * alphaScale) else NeonCyan.copy(alpha = 0.72f * alphaScale),
        start = Offset(bx, baseY),
        end = Offset(bx, baseY - barH),
        strokeWidth = 2.6.dp.toPx(),
        cap = StrokeCap.Round
      )
    }
  }
}

/**
 * Interactive Song & Media control hub rendered inside the center of the Orbit Ring.
 */
@Composable
fun OrbitCenterMusicCore(
  mediaState: OrbitMediaState,
  accentColor: Color,
  onOpenAppPicker: () -> Unit,
  onMinimizeToBackground: () -> Unit,
  onStopAndClose: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .clip(CircleShape)
      .background(CyberBlack.copy(alpha = 0.90f))
      .border(1.3.dp, NeonMagenta.copy(alpha = 0.75f), CircleShape)
      .testTag("orbit_center_music_core"),
    contentAlignment = Alignment.Center
  ) {
    OrbitCenterMusicVisualizerBackground(
      isAnimating = mediaState.shouldAnimateInBackground,
      accentColor = accentColor,
      intenseMode = true
    )

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        Icon(
          imageVector = Icons.Default.MusicNote,
          contentDescription = null,
          tint = NeonMagenta,
          modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = mediaState.connectedAppName?.uppercase() ?: "SONG HUB",
          color = TextPrimary,
          fontSize = 11.sp,
          fontWeight = FontWeight.ExtraBold,
          fontFamily = FontFamily.Monospace,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = if (mediaState.shouldAnimateInBackground) "MUSICAL ANIMATION ACTIVE" else "LINK MUSIC OR VIDEO APP",
        color = if (mediaState.shouldAnimateInBackground) NeonCyan else TextSecondary,
        fontSize = 7.5.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(6.dp))

      // Media transport controls
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        MediaCircleControlButton(
          icon = Icons.Default.SkipPrevious,
          description = "Previous Track",
          tint = NeonCyan,
          tag = "orbit_song_prev_btn",
          onClick = { mediaState.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
        )
        MediaCircleControlButton(
          icon = if (mediaState.shouldAnimateInBackground) Icons.Default.Pause else Icons.Default.PlayArrow,
          description = if (mediaState.shouldAnimateInBackground) "Pause Music" else "Play Music",
          tint = NeonMagenta,
          sizeDp = 36,
          tag = "orbit_song_play_pause_btn",
          onClick = { mediaState.sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
        )
        MediaCircleControlButton(
          icon = Icons.Default.SkipNext,
          description = "Next Track",
          tint = NeonCyan,
          tag = "orbit_song_next_btn",
          onClick = { mediaState.sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      // Connect Music/Video Apps chip
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
          .testTag("orbit_song_connect_apps_btn")
          .semantics { contentDescription = "Connect music and video apps" }
          .clip(RoundedCornerShape(10.dp))
          .background(NeonMagenta.copy(alpha = 0.22f))
          .border(1.dp, NeonMagenta.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
          .clickable { onOpenAppPicker() }
          .padding(horizontal = 10.dp, vertical = 4.dp)
      ) {
        Icon(
          imageVector = Icons.Default.LibraryMusic,
          contentDescription = null,
          tint = NeonMagenta,
          modifier = Modifier.size(12.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "APPS",
          color = Color.White,
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          fontFamily = FontFamily.Monospace
        )
      }

      Spacer(modifier = Modifier.height(5.dp))

      // Bottom utility row: Keep in Background vs Close
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .testTag("orbit_song_minimize_btn")
            .semantics { contentDescription = "Run musical animation in background" }
            .clip(RoundedCornerShape(8.dp))
            .background(NeonCyan.copy(alpha = 0.16f))
            .border(0.8.dp, NeonCyan.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .clickable {
              if (!mediaState.isVisualizerEnabled) {
                mediaState.toggleVisualizer(true)
              }
              onMinimizeToBackground()
            }
            .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
          Icon(
            imageVector = Icons.Default.GraphicEq,
            contentDescription = null,
            tint = NeonCyan,
            modifier = Modifier.size(11.dp)
          )
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = "BG",
            color = NeonCyan,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .testTag("orbit_song_stop_btn")
            .semantics { contentDescription = "Close Song Hub" }
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.8.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(8.dp))
            .clickable { onStopAndClose() }
            .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(11.dp)
          )
        }
      }
    }
  }
}

@Composable
private fun MediaCircleControlButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  description: String,
  tint: Color,
  tag: String,
  sizeDp: Int = 30,
  onClick: () -> Unit
) {
  Box(
    modifier = Modifier
      .testTag(tag)
      .size(sizeDp.dp)
      .semantics { contentDescription = description }
      .clip(CircleShape)
      .background(tint.copy(alpha = 0.18f))
      .border(1.dp, tint.copy(alpha = 0.78f), CircleShape)
      .clickable { onClick() },
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = icon,
      contentDescription = description,
      tint = Color.White,
      modifier = Modifier.size((sizeDp * 0.56f).dp)
    )
  }
}

/**
 * Dialog listing installed Music & Video apps so users can connect an app and launch it
 * with the background Orbit Ring musical visualizer running.
 */
@Composable
fun MusicVideoAppsDialog(
  allApps: List<AppItem>,
  connectedPackage: String?,
  onSelectApp: (AppItem) -> Unit,
  onOpenSystemMusicFallback: () -> Unit,
  onDismiss: () -> Unit
) {
  val mediaApps = remember(allApps) { findMediaPlayerApps(allApps) }
  var showAllApps by remember(mediaApps) { mutableStateOf(mediaApps.isEmpty()) }
  val displayApps = if (showAllApps || mediaApps.isEmpty()) allApps else mediaApps
  val theme = LauncherTheme.colors

  Dialog(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp)
        .heightIn(max = 480.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(CyberBlack.copy(alpha = 0.96f))
        .border(1.2.dp, NeonMagenta.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
        .padding(16.dp)
        .testTag("music_video_apps_dialog")
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.LibraryMusic,
            contentDescription = null,
            tint = NeonMagenta,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = "MUSIC & VIDEO APPS",
              color = TextPrimary,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              fontFamily = FontFamily.Monospace
            )
            Text(
              text = "Tap an app to link & animate orbit center",
              color = TextSecondary,
              fontSize = 10.sp
            )
          }
        }

        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { onDismiss() }
            .testTag("music_dialog_close_btn"),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(if (!showAllApps) NeonMagenta.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
            .border(1.dp, if (!showAllApps) NeonMagenta else Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
            .clickable { showAllApps = false }
            .padding(vertical = 6.dp)
            .testTag("music_filter_media_btn"),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "MEDIA (${mediaApps.size})",
            color = if (!showAllApps) NeonMagenta else TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
          )
        }
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(if (showAllApps) NeonCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
            .border(1.dp, if (showAllApps) NeonCyan else Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
            .clickable { showAllApps = true }
            .padding(vertical = 6.dp)
            .testTag("music_filter_all_btn"),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "ALL APPS (${allApps.size})",
            color = if (showAllApps) NeonCyan else TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      if (displayApps.isEmpty()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = "No matching apps found on device.",
            color = TextSecondary,
            fontSize = 12.sp
          )
          Spacer(modifier = Modifier.height(10.dp))
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(theme.primary.copy(alpha = 0.2f))
              .border(1.dp, theme.primary, RoundedCornerShape(10.dp))
              .clickable {
                onOpenSystemMusicFallback()
                onDismiss()
              }
              .padding(horizontal = 14.dp, vertical = 8.dp)
          ) {
            Text(
              text = "OPEN SYSTEM MUSIC",
              color = TextPrimary,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              fontFamily = FontFamily.Monospace
            )
          }
        }
      } else {
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
        ) {
          items(displayApps, key = { it.packageName }) { app ->
            val isLinked = app.packageName == connectedPackage
            val fallbackIcon = if (app.bitmapIcon == null) rememberAppIcon(app.packageName) else null
            val bmp = app.bitmapIcon ?: fallbackIcon
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("music_app_item_${app.packageName}")
                .clip(RoundedCornerShape(12.dp))
                .background(if (isLinked) NeonMagenta.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
                .border(
                  1.dp,
                  if (isLinked) NeonMagenta else Color.White.copy(alpha = 0.14f),
                  RoundedCornerShape(12.dp)
                )
                .clickable { onSelectApp(app) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              if (bmp != null) {
                Image(
                  bitmap = bmp,
                  contentDescription = app.displayName,
                  modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                )
              } else {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(NeonMagenta.copy(alpha = 0.18f)),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(Icons.Default.Apps, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(18.dp))
                }
              }

              Spacer(modifier = Modifier.width(12.dp))

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = app.displayName,
                  color = TextPrimary,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = if (isLinked) "CONNECTED TO ORBIT" else app.category.title,
                  color = if (isLinked) NeonMagenta else TextSecondary,
                  fontSize = 10.sp,
                  fontFamily = FontFamily.Monospace
                )
              }

              Icon(
                imageVector = if (isLinked) Icons.Default.GraphicEq else Icons.Default.Visibility,
                contentDescription = "Connect and play",
                tint = if (isLinked) NeonMagenta else NeonCyan,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }
    }
  }
}
