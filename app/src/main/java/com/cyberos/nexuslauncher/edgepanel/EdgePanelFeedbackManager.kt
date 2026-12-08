package com.cyberos.nexuslauncher.edgepanel

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.cyberos.nexuslauncher.hud.HackerSoundSynthesizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Sound synthesis and haptic feedback manager for the Right Edge Swipe Radial Panel.
 * Respects master sound ON/OFF + volume from HackerSoundSynthesizer as well as EdgePanelConfig
 * soundEnabled, soundVolume, and user-selected EdgeSoundStyle.
 */
class EdgePanelFeedbackManager(private val context: Context) {

  private val sampleRate = 44100

  fun playSound(
    soundType: SoundType,
    config: EdgePanelConfig,
    scope: CoroutineScope,
    forcePreview: Boolean = false
  ) {
    val masterMult = if (forcePreview) {
      if (HackerSoundSynthesizer.isMasterSoundEnabled()) {
        HackerSoundSynthesizer.masterVolume().coerceAtLeast(0.55f)
      } else {
        0.75f
      }
    } else {
      if (!HackerSoundSynthesizer.isMasterSoundEnabled() || !config.soundEnabled) return
      HackerSoundSynthesizer.masterVolume()
    }

    val localVol = if (forcePreview) config.soundVolume.coerceAtLeast(0.5f) else config.soundVolume
    val vol = (localVol * masterMult).coerceIn(0f, 1f)
    if (!forcePreview && vol <= 0.01f) return

    val safeVol = vol.coerceIn(0.05f, 1f)
    val style = config.soundStyle

    scope.launch(Dispatchers.Default) {
      try {
        val (buffer, durationMs) = buildSoundBuffer(soundType, style, safeVol)
        writeToAudioTrack(buffer, durationMs)
      } catch (_: Exception) {
        fallbackTone(soundType, safeVol)
      }
    }
  }

  fun performHaptic(
    hapticType: HapticType,
    config: EdgePanelConfig,
    hapticFeedback: HapticFeedback?
  ) {
    if (!config.hapticEnabled || hapticFeedback == null) return
    try {
      when (hapticType) {
        HapticType.GESTURE_START,
        HapticType.ICON_HOVER,
        HapticType.TOGGLE -> {
          hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        HapticType.BUTTON_PRESS,
        HapticType.APP_LAUNCH -> {
          hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        HapticType.PANEL_OPENED -> {
          hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
      }
    } catch (_: Exception) {}
  }

  internal fun buildSoundBuffer(
    soundType: SoundType,
    style: EdgeSoundStyle,
    volume: Float
  ): Pair<ShortArray, Long> {
    val vol = volume.coerceIn(0f, 1f)
    val durationMs = when (soundType) {
      SoundType.PANEL_OPEN -> 110
      SoundType.PANEL_CLOSE -> 85
      SoundType.ICON_SELECT -> 32
      SoundType.APP_LAUNCH -> 140
      SoundType.TOGGLE_ACTION -> 50
    }
    val totalSamples = (sampleRate * durationMs) / 1000
    val buffer = ShortArray(totalSamples)

    for (i in 0 until totalSamples) {
      val frac = i.toDouble() / totalSamples
      val waveSample = when (style) {
        EdgeSoundStyle.CYBER_PORTAL -> when (soundType) {
          SoundType.PANEL_OPEN -> {
            val freq = 480.0 + frac * 850.0
            val env = sin(PI * frac) * vol * 0.45
            (0.7 * sin(2.0 * PI * i * freq / sampleRate) +
              0.3 * sin(2.0 * PI * i * (freq * 1.5) / sampleRate)) * env
          }
          SoundType.PANEL_CLOSE -> {
            val freq = 980.0 - frac * 520.0
            sin(2.0 * PI * i * freq / sampleRate) * (1.0 - frac) * vol * 0.35
          }
          SoundType.ICON_SELECT -> {
            val freq = 2400.0 + frac * 400.0
            sin(2.0 * PI * i * freq / sampleRate) * (1.0 - frac) * (1.0 - frac) * vol * 0.30
          }
          SoundType.APP_LAUNCH -> {
            val freq = 880.0 + frac * 1240.0
            val env = sin(PI * frac) * vol * 0.50
            (0.65 * sin(2.0 * PI * i * freq / sampleRate) +
              0.35 * sin(2.0 * PI * i * (freq * 0.5) / sampleRate)) * env
          }
          SoundType.TOGGLE_ACTION -> {
            val freq = if (frac < 0.5) 1200.0 else 1650.0
            sin(2.0 * PI * i * freq / sampleRate) * sin(PI * ((frac * 2) % 1.0)) * vol * 0.35
          }
        }

        EdgeSoundStyle.CRYSTAL_GLASS -> {
          val baseFreq = when (soundType) {
            SoundType.PANEL_OPEN -> 1320.0
            SoundType.PANEL_CLOSE -> 990.0
            SoundType.ICON_SELECT -> 2640.0
            SoundType.APP_LAUNCH -> 1760.0
            SoundType.TOGGLE_ACTION -> 1980.0
          }
          val env = exp(-frac * 4.5) * vol * 0.50
          (0.6 * sin(2.0 * PI * i * baseFreq / sampleRate) +
            0.4 * sin(2.0 * PI * i * (baseFreq * 1.5) / sampleRate)) * env
        }

        EdgeSoundStyle.TACTICAL_CLICK -> {
          val freq = when (soundType) {
            SoundType.PANEL_OPEN -> 620.0
            SoundType.PANEL_CLOSE -> 440.0
            SoundType.ICON_SELECT -> 1850.0
            SoundType.APP_LAUNCH -> 960.0
            SoundType.TOGGLE_ACTION -> 1350.0
          }
          val env = exp(-frac * 10.0) * vol * 0.55
          sin(2.0 * PI * i * freq / sampleRate) * env
        }

        EdgeSoundStyle.MATRIX_TERMINAL -> {
          val fA = if ((i / 90) % 2 == 0) 1450.0 else 2150.0
          val freq = when (soundType) {
            SoundType.PANEL_OPEN -> fA
            SoundType.PANEL_CLOSE -> if (frac < 0.5) 1600.0 else 1100.0
            SoundType.ICON_SELECT -> 2900.0
            SoundType.APP_LAUNCH -> 1600.0 + frac * 1400.0
            SoundType.TOGGLE_ACTION -> fA
          }
          val env = sin(PI * frac) * vol * 0.42
          sin(2.0 * PI * i * freq / sampleRate) * env
        }
      }
      val sample = (waveSample * Short.MAX_VALUE).toInt()
      buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return buffer to durationMs.toLong()
  }

  private suspend fun writeToAudioTrack(buffer: ShortArray, durationMs: Long) {
    var track: AudioTrack? = null
    try {
      val minBufSize = AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT
      )
      val trackSize = maxOf(minBufSize, buffer.size * 2)

      track = AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        )
        .setBufferSizeInBytes(trackSize)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()

      track.write(buffer, 0, buffer.size)
      track.play()
      if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
        delay(durationMs + 20L)
      }
    } finally {
      runCatching { track?.stop() }
      runCatching { track?.release() }
    }
  }

  private suspend fun fallbackTone(soundType: SoundType, volume: Float) {
    var tg: ToneGenerator? = null
    try {
      val toneVol = (volume * 80).toInt().coerceIn(10, 100)
      tg = ToneGenerator(AudioManager.STREAM_MUSIC, toneVol)
      val tone = when (soundType) {
        SoundType.PANEL_OPEN -> ToneGenerator.TONE_PROP_PROMPT
        SoundType.PANEL_CLOSE -> ToneGenerator.TONE_PROP_ACK
        SoundType.ICON_SELECT -> ToneGenerator.TONE_PROP_BEEP
        SoundType.APP_LAUNCH -> ToneGenerator.TONE_PROP_BEEP2
        SoundType.TOGGLE_ACTION -> ToneGenerator.TONE_PROP_BEEP
      }
      if (tg.startTone(tone, 60)) {
        delay(80L)
      }
    } catch (_: Exception) {
    } finally {
      runCatching { tg?.release() }
    }
  }

  enum class SoundType {
    PANEL_OPEN,
    PANEL_CLOSE,
    ICON_SELECT,
    APP_LAUNCH,
    TOGGLE_ACTION
  }

  enum class HapticType {
    GESTURE_START,
    ICON_HOVER,
    PANEL_OPENED,
    BUTTON_PRESS,
    APP_LAUNCH,
    TOGGLE
  }
}
