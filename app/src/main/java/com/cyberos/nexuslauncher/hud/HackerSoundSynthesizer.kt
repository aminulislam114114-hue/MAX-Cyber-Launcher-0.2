package com.cyberos.nexuslauncher.hud

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import com.cyberos.nexuslauncher.settings.AppLaunchSoundEffect
import com.cyberos.nexuslauncher.settings.CyberLaunchIntensity
import com.cyberos.nexuslauncher.settings.DialerSoundEffect
import com.cyberos.nexuslauncher.settings.HackerTransitionSoundEffect
import com.cyberos.nexuslauncher.settings.LauncherPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class HackerEffectType(
  val title: String,
  val codeTag: String,
  val primaryColorHex: Long,
  val subtitle: String
) {
  NEWS(
    title = "SATELLITE INTEL DECRYPTION",
    codeTag = "INTERCEPTING_GLOBAL_RSS_STREAM",
    primaryColorHex = 0xFF00FF66,
    subtitle = "DECRYPTING ENCRYPTED NEWS HEADLINES..."
  ),
  GAME_BOOSTER(
    title = "TURBINE OVERCLOCK BREACH",
    codeTag = "BYPASSING_THERMAL_THROTTLING",
    primaryColorHex = 0xFFFF5500,
    subtitle = "MAX CLOCK FREQUENCIES ENGAGED"
  ),
  AI_VOICE(
    title = "NEURAL SYNAPSE LINK",
    codeTag = "QUANTUM_SYNAPSE_CONNECTED",
    primaryColorHex = 0xFF00E5FF,
    subtitle = "SYNTHESIZING NEURAL AUDIO MATRIX..."
  ),
  PURGE_RAM(
    title = "EMP MEMORY PURGE",
    codeTag = "KERNEL_BUFFER_FLUSH_0x00FF",
    primaryColorHex = 0xFF00FFCC,
    subtitle = "BACKGROUND PROCESSES TERMINATED"
  ),
  CHRONO_TIME(
    title = "CHRONO TEMPORAL LOCK",
    codeTag = "TEMPORAL_COORDINATES_SYNCED",
    primaryColorHex = 0xFFFFB300,
    subtitle = "QUANTUM CHRONOMETER LOCKED"
  ),
  DIALER_ZOOM(
    title = "COMM UPLINK ZOOM",
    codeTag = "SECURE_TELECOM_TUNNEL_INIT",
    primaryColorHex = 0xFF00F0FF,
    subtitle = "ESTABLISHING ENCRYPTED DIALER LINK..."
  )
}

/**
 * High-tech Sci-Fi Hacker Sound Synthesizer.
 * Synthesizes customizable cyberpunk audio effects using PCM AudioTrack:
 * - Master ON/OFF & Volume scaling synced with LauncherPreferences
 * - App Launch effects (Cyber Warp, Quantum Chime, Stealth Soft, Matrix Telemetry)
 * - Orbit & Hacker Transition effects (Quantum Scan, Radar Sonar, Turbine Surge, Soft Air)
 * - HUD Action effects (News, Game Booster, AI Voice, Purge RAM, Chrono)
 * - Dialer keypad effects (Classic DTMF, Cyber Synth, Minimal Tick)
 */
object HackerSoundSynthesizer {

  private const val SAMPLE_RATE = 44100

  @Volatile
  private var prefs: LauncherPreferences = LauncherPreferences()

  fun syncPreferences(newPrefs: LauncherPreferences) {
    prefs = newPrefs
  }

  fun currentPreferences(): LauncherPreferences = prefs

  fun isMasterSoundEnabled(): Boolean = prefs.soundEffectsEnabled

  fun masterVolume(): Float =
    if (prefs.soundEffectsEnabled) prefs.soundEffectsVolume.coerceIn(0f, 1f) else 0f

  fun isHudActionSoundEnabled(): Boolean =
    prefs.soundEffectsEnabled && prefs.hudActionSoundEnabled && prefs.soundEffectsVolume > 0.01f

  fun effectiveDialerVolume(): Float {
    val p = prefs
    if (!p.soundEffectsEnabled || !p.dialerSoundEnabled) return 0f
    return (p.soundEffectsVolume * p.dialerSoundVolume).coerceIn(0f, 1f)
  }

  fun dialerSoundEffect(): DialerSoundEffect = prefs.dialerSoundEffect

  suspend fun playEffect(
    type: HackerEffectType,
    forcePreview: Boolean = false
  ) = withContext(Dispatchers.Default) {
    val p = prefs
    if (!forcePreview && (!p.soundEffectsEnabled || !p.hudActionSoundEnabled || p.soundEffectsVolume <= 0.01f)) {
      return@withContext
    }
    val volume = if (forcePreview) {
      p.soundEffectsVolume.coerceAtLeast(0.55f).coerceIn(0.05f, 1f)
    } else {
      p.soundEffectsVolume.coerceIn(0.05f, 1f)
    }
    try {
      val (buffer, durationMs) = when (type) {
        HackerEffectType.NEWS -> buildNewsDataStream(volume) to 420L
        HackerEffectType.GAME_BOOSTER -> buildTurbineOverdrive(volume) to 500L
        HackerEffectType.AI_VOICE -> buildNeuralSynapseChime(volume) to 450L
        HackerEffectType.PURGE_RAM -> buildEmpMemoryPurge(volume) to 480L
        HackerEffectType.CHRONO_TIME -> buildChronoTemporalWarp(volume) to 460L
        HackerEffectType.DIALER_ZOOM -> buildDialerZoomWarp(volume) to 460L
      }
      writeAndPlay(buffer, durationMs)
    } catch (_: Exception) {
      playFallbackTone((volume * 85).toInt(), ToneGenerator.TONE_PROP_BEEP2, 160)
    }
  }

  suspend fun playAppLaunchSound(
    intensity: CyberLaunchIntensity = CyberLaunchIntensity.MEDIUM,
    overrideEffect: AppLaunchSoundEffect? = null,
    forcePreview: Boolean = false
  ) = withContext(Dispatchers.Default) {
    val p = prefs
    if (!forcePreview && (!p.soundEffectsEnabled || !p.cyberLaunchSoundEnabled || p.soundEffectsVolume <= 0.01f)) {
      return@withContext
    }
    val effect = overrideEffect ?: p.appLaunchSoundEffect
    val volume = if (forcePreview) {
      p.soundEffectsVolume.coerceAtLeast(0.55f).coerceIn(0.05f, 1f)
    } else {
      p.soundEffectsVolume.coerceIn(0.05f, 1f)
    }
    try {
      val durationMs = when (intensity) {
        CyberLaunchIntensity.LOW -> 150
        CyberLaunchIntensity.MEDIUM -> 210
        CyberLaunchIntensity.HIGH -> 260
      }
      val buffer = buildAppLaunchPcmBuffer(intensity, effect, volume)
      writeAndPlay(buffer, durationMs.toLong())
    } catch (_: Exception) {
      playFallbackTone((volume * 80).toInt(), ToneGenerator.TONE_PROP_BEEP2, 120)
    }
  }

  suspend fun playOrbitTransitionSound(
    overrideEffect: HackerTransitionSoundEffect? = null,
    forcePreview: Boolean = false
  ) = withContext(Dispatchers.Default) {
    val p = prefs
    if (!forcePreview && (!p.soundEffectsEnabled || !p.hackerTransitionSoundEnabled || p.soundEffectsVolume <= 0.01f)) {
      return@withContext
    }
    val effect = overrideEffect ?: p.hackerTransitionSoundEffect
    val volume = if (forcePreview) {
      p.soundEffectsVolume.coerceAtLeast(0.55f).coerceIn(0.05f, 1f)
    } else {
      p.soundEffectsVolume.coerceIn(0.05f, 1f)
    }
    try {
      val buffer = buildTransitionPcmBuffer(effect, volume)
      writeAndPlay(buffer, 280L)
    } catch (_: Exception) {
      playFallbackTone((volume * 75).toInt(), ToneGenerator.TONE_PROP_BEEP2, 90)
    }
  }

  suspend fun playDialerDigitSound(
    digit: String,
    overrideEffect: DialerSoundEffect? = null,
    forcePreview: Boolean = false
  ) = withContext(Dispatchers.Default) {
    val effVol = effectiveDialerVolume()
    if (!forcePreview && effVol <= 0.01f) {
      return@withContext
    }
    val volume = if (forcePreview) {
      effVol.coerceAtLeast(0.55f).coerceIn(0.05f, 1f)
    } else {
      effVol.coerceIn(0.05f, 1f)
    }
    val effect = overrideEffect ?: prefs.dialerSoundEffect
    try {
      val buffer = buildDialerDigitPcmBuffer(digit, effect, volume)
      writeAndPlay(buffer, 80L)
    } catch (_: Exception) {
      playFallbackTone((volume * 80).toInt(), ToneGenerator.TONE_PROP_BEEP, 70)
    }
  }

  internal fun buildAppLaunchPcmBuffer(
    intensity: CyberLaunchIntensity,
    effect: AppLaunchSoundEffect,
    volume: Float
  ): ShortArray {
    val durationMs = when (intensity) {
      CyberLaunchIntensity.LOW -> 150
      CyberLaunchIntensity.MEDIUM -> 210
      CyberLaunchIntensity.HIGH -> 260
    }
    val totalSamples = (SAMPLE_RATE * durationMs) / 1000
    val buffer = ShortArray(totalSamples)
    val vol = volume.coerceIn(0f, 1f)

    when (effect) {
      AppLaunchSoundEffect.CYBER_WARP -> {
        val p1Samples = (totalSamples * 0.35).toInt()
        for (i in 0 until p1Samples) {
          val frac = i.toDouble() / p1Samples
          val tone = if ((i / 40) % 2 == 0) 1950.0 else 2750.0
          val env = sin(PI * frac) * vol
          val sample = (sin(2.0 * PI * i * tone / SAMPLE_RATE) * env * Short.MAX_VALUE * 0.42).toInt()
          buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        val p2Samples = totalSamples - p1Samples
        for (i in 0 until p2Samples) {
          val idx = p1Samples + i
          val frac = i.toDouble() / p2Samples
          val baseFreq = 980.0 + frac * frac * 2420.0
          val overtone = baseFreq * 1.5
          val env = (1.0 - frac) * 0.55 * vol
          val wave = 0.65 * sin(2.0 * PI * idx * baseFreq / SAMPLE_RATE) +
            0.35 * sin(2.0 * PI * idx * overtone / SAMPLE_RATE)
          val sample = (wave * env * Short.MAX_VALUE).toInt()
          buffer[idx] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
      }

      AppLaunchSoundEffect.QUANTUM_CHIME -> {
        for (i in 0 until totalSamples) {
          val frac = i.toDouble() / totalSamples
          val env = exp(-frac * 4.2) * sin(PI * frac.coerceAtMost(0.25) * 2.0) * vol
          val wave = 0.55 * sin(2.0 * PI * i * 1320.0 / SAMPLE_RATE) +
            0.30 * sin(2.0 * PI * i * 1980.0 / SAMPLE_RATE) +
            0.15 * sin(2.0 * PI * i * 2640.0 / SAMPLE_RATE)
          val sample = (wave * env * Short.MAX_VALUE * 0.65).toInt()
          buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
      }

      AppLaunchSoundEffect.STEALTH_TAP -> {
        for (i in 0 until totalSamples) {
          val frac = i.toDouble() / totalSamples
          val freq = 340.0 + (1.0 - frac) * 220.0
          val env = exp(-frac * 6.5) * vol
          val sample = (sin(2.0 * PI * i * freq / SAMPLE_RATE) * env * Short.MAX_VALUE * 0.45).toInt()
          buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
      }

      AppLaunchSoundEffect.MATRIX_BLIP -> {
        val steps = 5
        val perStep = (totalSamples / steps).coerceAtLeast(1)
        val freqs = doubleArrayOf(1500.0, 2100.0, 1750.0, 2600.0, 3100.0)
        for (i in 0 until totalSamples) {
          val stepIdx = (i / perStep).coerceIn(0, steps - 1)
          val localFrac = (i % perStep).toDouble() / perStep
          val env = sin(PI * localFrac) * vol
          val sample = (sin(2.0 * PI * i * freqs[stepIdx] / SAMPLE_RATE) * env * Short.MAX_VALUE * 0.48).toInt()
          buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
      }
    }
    return buffer
  }

  internal fun buildTransitionPcmBuffer(
    effect: HackerTransitionSoundEffect,
    volume: Float
  ): ShortArray {
    val durationMs = 280
    val totalSamples = (SAMPLE_RATE * durationMs) / 1000
    val buffer = ShortArray(totalSamples)
    val vol = volume.coerceIn(0f, 1f)

    when (effect) {
      HackerTransitionSoundEffect.QUANTUM_SCAN -> {
        val p1Samples = (totalSamples * 0.45).toInt()
        for (i in 0 until p1Samples) {
          val frac = i.toDouble() / p1Samples
          val freq = 1800.0 - frac * 1160.0
          val env = (1.0 - frac * 0.5) * 0.35 * vol
          val sample = (sin(2.0 * PI * i * freq / SAMPLE_RATE) * env * Short.MAX_VALUE).toInt()
          buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        val p2Samples = (totalSamples * 0.10).toInt()
        for (i in 0 until p2Samples) {
          val idx = p1Samples + i
          val chirp = if ((i / 20) % 2 == 0) 2400.0 else 3200.0
          val sample = (sin(2.0 * PI * idx * chirp / SAMPLE_RATE) * 0.40 * vol * Short.MAX_VALUE).toInt()
          buffer[idx] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        val p3Start = p1Samples + p2Samples
        val p3Samples = totalSamples - p3Start
        for (i in 0 until p3Samples) {
          val idx = p3Start + i
          val frac = i.toDouble() / p3Samples
          val freq = 800.0 + frac * 800.0
          val env = sin(PI * frac) * 0.42 * vol
          val sample = (sin(2.0 * PI * idx * freq / SAMPLE_RATE) * env * Short.MAX_VALUE).toInt()
          buffer[idx] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
      }

      HackerTransitionSoundEffect.SONAR_PING -> {
        for (i in 0 until totalSamples) {
          val frac = i.toDouble() / totalSamples
          val pingFreq = if (frac < 0.5) 1480.0 else 2220.0
          val echoWeight = if (frac < 0.5) 1.0 else 0.55
          val localFrac = (frac * 2.0) % 1.0
          val env = exp(-localFrac * 5.0) * echoWeight * vol
          val sample = (sin(2.0 * PI * i * pingFreq / SAMPLE_RATE) * env * Short.MAX_VALUE * 0.55).toInt()
          buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
      }

      HackerTransitionSoundEffect.TURBINE_SURGE -> {
        for (i in 0 until totalSamples) {
          val frac = i.toDouble() / totalSamples
          val freq = 220.0 + frac * frac * 1280.0
          val env = sin(PI * frac) * vol
          val wave = 0.7 * sin(2.0 * PI * i * freq / SAMPLE_RATE) +
            0.3 * sin(2.0 * PI * i * (freq * 1.5) / SAMPLE_RATE)
          val sample = (wave * env * Short.MAX_VALUE * 0.50).toInt()
          buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
      }

      HackerTransitionSoundEffect.SOFT_WHOOSH -> {
        for (i in 0 until totalSamples) {
          val frac = i.toDouble() / totalSamples
          val freq = 420.0 + sin(PI * frac) * 320.0
          val env = sin(PI * frac) * 0.35 * vol
          val wave = sin(2.0 * PI * i * freq / SAMPLE_RATE)
          val sample = (wave * env * Short.MAX_VALUE).toInt()
          buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
      }
    }
    return buffer
  }

  internal fun buildDialerDigitPcmBuffer(
    digit: String,
    effect: DialerSoundEffect,
    volume: Float
  ): ShortArray {
    val durationMs = 75
    val totalSamples = (SAMPLE_RATE * durationMs) / 1000
    val buffer = ShortArray(totalSamples)
    val vol = volume.coerceIn(0f, 1f)

    val (lowFreq, highFreq) = when (digit) {
      "1" -> 697.0 to 1209.0
      "2" -> 697.0 to 1336.0
      "3" -> 697.0 to 1477.0
      "4" -> 770.0 to 1209.0
      "5" -> 770.0 to 1336.0
      "6" -> 770.0 to 1477.0
      "7" -> 852.0 to 1209.0
      "8" -> 852.0 to 1336.0
      "9" -> 852.0 to 1477.0
      "*" -> 941.0 to 1209.0
      "0", "+" -> 941.0 to 1336.0
      "#" -> 941.0 to 1477.0
      else -> 770.0 to 1336.0
    }

    when (effect) {
      DialerSoundEffect.DTMF_CLASSIC -> {
        for (i in 0 until totalSamples) {
          val frac = i.toDouble() / totalSamples
          val env = sin(PI * frac.coerceAtMost(0.15) / 0.15) *
            (if (frac > 0.85) (1.0 - frac) / 0.15 else 1.0) * vol
          val wave = 0.5 * sin(2.0 * PI * i * lowFreq / SAMPLE_RATE) +
            0.5 * sin(2.0 * PI * i * highFreq / SAMPLE_RATE)
          val sample = (wave * env * Short.MAX_VALUE * 0.45).toInt()
          buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
      }

      DialerSoundEffect.CYBER_SYNTH -> {
        val base = highFreq * 1.15
        for (i in 0 until totalSamples) {
          val frac = i.toDouble() / totalSamples
          val freq = base + frac * 420.0
          val env = exp(-frac * 4.5) * vol
          val wave = 0.65 * sin(2.0 * PI * i * freq / SAMPLE_RATE) +
            0.35 * sin(2.0 * PI * i * (freq * 1.5) / SAMPLE_RATE)
          val sample = (wave * env * Short.MAX_VALUE * 0.50).toInt()
          buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
      }

      DialerSoundEffect.SOFT_TICK -> {
        val tickFreq = 1650.0 + (lowFreq - 697.0) * 0.8
        for (i in 0 until totalSamples) {
          val frac = i.toDouble() / totalSamples
          val env = exp(-frac * 10.0) * vol
          val wave = sin(2.0 * PI * i * tickFreq / SAMPLE_RATE)
          val sample = (wave * env * Short.MAX_VALUE * 0.40).toInt()
          buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
      }
    }
    return buffer
  }

  private fun buildNewsDataStream(volume: Float): ShortArray {
    val durationMs = 420
    val totalSamples = (SAMPLE_RATE * durationMs) / 1000
    val buffer = ShortArray(totalSamples)
    val tones = intArrayOf(1200, 1650, 1400, 1900, 1350, 2200, 1750, 2400)
    val samplesPerTone = totalSamples / tones.size

    for (i in 0 until totalSamples) {
      val toneIdx = (i / samplesPerTone).coerceIn(0, tones.size - 1)
      val freq = tones[toneIdx].toDouble()
      val envelope = sin(PI * (i % samplesPerTone) / samplesPerTone) * volume
      val sample = (sin(2.0 * PI * i * freq / SAMPLE_RATE) * envelope * Short.MAX_VALUE * 0.45).toInt()
      buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return buffer
  }

  private fun buildTurbineOverdrive(volume: Float): ShortArray {
    val durationMs = 500
    val totalSamples = (SAMPLE_RATE * durationMs) / 1000
    val buffer = ShortArray(totalSamples)

    for (i in 0 until totalSamples) {
      val progress = i.toDouble() / totalSamples
      val freq = 140.0 + progress * progress * 810.0
      val decay = (if (progress > 0.8) (1.0 - progress) * 5.0 else 1.0) * volume
      val wave = sin(2.0 * PI * i * freq / SAMPLE_RATE) + 0.3 * sin(4.0 * PI * i * freq / SAMPLE_RATE)
      val sample = (wave * decay * Short.MAX_VALUE * 0.55).toInt()
      buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return buffer
  }

  private fun buildNeuralSynapseChime(volume: Float): ShortArray {
    val durationMs = 450
    val totalSamples = (SAMPLE_RATE * durationMs) / 1000
    val buffer = ShortArray(totalSamples)
    val f1 = 1100.0
    val f2 = 1650.0
    val f3 = 2200.0

    for (i in 0 until totalSamples) {
      val progress = i.toDouble() / totalSamples
      val env = exp(-progress * 4.5) * volume
      val wave = 0.5 * sin(2.0 * PI * i * f1 / SAMPLE_RATE) +
        0.3 * sin(2.0 * PI * i * f2 / SAMPLE_RATE) +
        0.2 * sin(2.0 * PI * i * f3 / SAMPLE_RATE)
      val sample = (wave * env * Short.MAX_VALUE * 0.6).toInt()
      buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return buffer
  }

  private fun buildEmpMemoryPurge(volume: Float): ShortArray {
    val durationMs = 480
    val totalSamples = (SAMPLE_RATE * durationMs) / 1000
    val buffer = ShortArray(totalSamples)

    for (i in 0 until totalSamples) {
      val progress = i.toDouble() / totalSamples
      val freq = 320.0 * (1.0 - progress * 0.8)
      val noise = (Math.random() * 2.0 - 1.0) * exp(-progress * 8.0) * 0.25
      val env = exp(-progress * 3.5) * volume
      val wave = sin(2.0 * PI * i * freq / SAMPLE_RATE) * 0.7 + noise
      val sample = (wave * env * Short.MAX_VALUE * 0.6).toInt()
      buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return buffer
  }

  private fun buildChronoTemporalWarp(volume: Float): ShortArray {
    val durationMs = 460
    val totalSamples = (SAMPLE_RATE * durationMs) / 1000
    val buffer = ShortArray(totalSamples)

    for (i in 0 until totalSamples) {
      val progress = i.toDouble() / totalSamples
      val freq = 800.0 + sin(progress * PI * 4.0) * 350.0
      val env = (1.0 - progress) * (if ((i % 1800) < 600) 1.0 else 0.3) * volume
      val wave = sin(2.0 * PI * i * freq / SAMPLE_RATE)
      val sample = (wave * env * Short.MAX_VALUE * 0.5).toInt()
      buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return buffer
  }

  private fun buildDialerZoomWarp(volume: Float): ShortArray {
    val durationMs = 460
    val totalSamples = (SAMPLE_RATE * durationMs) / 1000
    val buffer = ShortArray(totalSamples)

    for (i in 0 until totalSamples) {
      val progress = i.toDouble() / totalSamples
      val baseFreq = 260.0 + progress * progress * 1750.0
      val pulse = if (progress > 0.72) sin(2.0 * PI * i * 2400.0 / SAMPLE_RATE) * 0.35 else 0.0
      val env = sin(PI * progress.coerceAtMost(0.92)) * volume
      val wave = 0.65 * sin(2.0 * PI * i * baseFreq / SAMPLE_RATE) +
        0.35 * sin(2.0 * PI * i * (baseFreq * 1.5) / SAMPLE_RATE) +
        pulse
      val sample = (wave * env * Short.MAX_VALUE * 0.52).toInt()
      buffer[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return buffer
  }

  private suspend fun writeAndPlay(buffer: ShortArray, durationMs: Long) {
    var track: AudioTrack? = null
    try {
      val minBuf = AudioTrack.getMinBufferSize(
        SAMPLE_RATE,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT
      )
      val bufSize = maxOf(buffer.size * 2, minBuf)

      val audioAttrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

      val audioFormat = AudioFormat.Builder()
        .setSampleRate(SAMPLE_RATE)
        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
        .build()

      track = AudioTrack(
        audioAttrs,
        audioFormat,
        bufSize,
        AudioTrack.MODE_STATIC,
        AudioManager.AUDIO_SESSION_ID_GENERATE
      )

      track.write(buffer, 0, buffer.size)
      track.play()
      if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
        delay(durationMs + 25L)
      }
    } catch (_: Exception) {
      // Graceful fallback handled by caller
    } finally {
      runCatching { track?.stop() }
      runCatching { track?.release() }
    }
  }

  private suspend fun playFallbackTone(volumePercent: Int, toneType: Int, durationMs: Int) {
    var tg: ToneGenerator? = null
    try {
      tg = ToneGenerator(AudioManager.STREAM_MUSIC, volumePercent.coerceIn(5, 100))
      if (tg.startTone(toneType, durationMs)) {
        delay(durationMs.toLong() + 20L)
      }
    } catch (_: Exception) {
    } finally {
      runCatching { tg?.release() }
    }
  }
}
