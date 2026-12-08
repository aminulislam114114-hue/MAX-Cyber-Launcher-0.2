package com.cyberos.nexuslauncher.max

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.Locale

// ================= কান (Speech-to-text) =================
class SttEngine(private val ctx: Context, private val cb: Callback) {
    interface Callback {
        fun onPartial(text: String); fun onFinal(text: String); fun onNoSpeech()
        fun onError(msg: String); fun onRms(level: Float)
    }
    private var recognizer: SpeechRecognizer? = null

    fun listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) { cb.onError("এই ফোনে স্পিচ রিকগনিশন নেই"); return }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(ctx).also { r ->
            r.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(p: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rms: Float) { cb.onRms(((rms + 2f) / 12f).coerceIn(0f, 1f)) }
                override fun onBufferReceived(b: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onEvent(t: Int, p: Bundle?) {}
                override fun onPartialResults(b: Bundle?) {
                    b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { cb.onPartial(it) }
                }
                override fun onResults(b: Bundle?) {
                    val t = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (t.isBlank()) cb.onNoSpeech() else cb.onFinal(t)
                }
                override fun onError(code: Int) {
                    when (code) {
                        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> cb.onNoSpeech()
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> cb.onError("মাইক্রোফোন পারমিশন দিন")
                        else -> cb.onError("শুনতে সমস্যা হয়েছে ($code)")
                    }
                }
            })
        }
        val tag = MaxPrefs.listenLang(ctx).sttTag
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, tag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
        }
        recognizer?.startListening(i)
    }

    fun cancel() { recognizer?.cancel() }
    fun destroy() { recognizer?.destroy(); recognizer = null }
}

// ================= ফ্রি অফলাইন মুখ =================
class OfflineTts(private val ctx: Context, private val onStart: () -> Unit, private val onDone: () -> Unit) {
    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    @Volatile private var ready = false

    init {
        runCatching {
            tts = TextToSpeech(ctx.applicationContext ?: ctx) { status ->
                ready = status == TextToSpeech.SUCCESS
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) { main.post { onStart() } }
                    override fun onDone(id: String?) { main.post { onDone() } }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) { main.post { onDone() } }
                })
            }
        }
    }

    /** ফোনে ইনস্টল করা এই ভাষার সব ভয়েস (বেছে নেওয়ার জন্য) */
    fun voices(lang: MaxLang): List<Voice> =
        try { tts?.voices?.filter { it.locale?.language == lang.code }?.sortedBy { it.name } ?: emptyList() }
        catch (_: Exception) { emptyList() }

    fun speak(text: String, lang: MaxLang) {
        val t = tts
        if (!ready || t == null || text.isBlank()) { main.post { onDone() }; return }
        t.setPitch(MaxPrefs.pitch(ctx)); t.setSpeechRate(MaxPrefs.rate(ctx))
        val chosen = MaxPrefs.ttsVoiceName(ctx)
        val v = if (chosen.isNotBlank()) voices(lang).firstOrNull { it.name == chosen } else null
        if (v != null) t.voice = v
        else {
            val r = t.setLanguage(Locale.forLanguageTag(lang.ttsTag))
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) t.setLanguage(Locale.US)
        }
        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "max_${System.nanoTime()}")
    }

    fun stop() { runCatching { tts?.stop() } }
    fun shutdown() { runCatching { tts?.stop(); tts?.shutdown() }; tts = null }
}

// ================= প্রিমিয়াম মুখ (ElevenLabs) =================
object ElevenTts {
    /** mp3 ফাইল ফেরত দেয়। key ঘুরিয়ে চেষ্টা করে; ব্যর্থ হলে exception */
    fun synth(c: Context, text: String, voiceId: String): File {
        val keys = KeyVault.usable(c, "eleven")
        if (keys.isEmpty()) throw LlmError.NoKeys()
        var last: Exception? = null
        for (k in keys) {
            try {
                val body = JSONObject().put("text", text.take(500)).put("model_id", MaxPrefs.elevenModel(c))
                val (code, bytes) = Http.post(
                    "${MaxConfig.ELEVEN_BASE}$voiceId?output_format=mp3_44100_64",
                    mapOf("content-type" to "application/json", "xi-api-key" to k.key, "accept" to "audio/mpeg"),
                    body.toString(), 30000
                )
                if (code in 200..299 && bytes.isNotEmpty()) {
                    KeyVault.markUsed(c, "eleven", k.key)
                    val f = File(c.cacheDir, "max_tts_${System.nanoTime()}.mp3")
                    f.writeBytes(bytes)
                    return f
                }
                val msg = String(bytes)
                when {
                    msg.contains("quota", true) || code == 429 ->
                        KeyVault.markExhausted(c, "eleven", k.key, System.currentTimeMillis() + 6 * 3_600_000L)
                    code == 401 || code == 403 ->
                        KeyVault.markExhausted(c, "eleven", k.key, System.currentTimeMillis() + 24 * 3_600_000L)
                    else -> last = IOException("eleven $code")
                }
            } catch (e: IOException) { last = e }
        }
        throw last ?: LlmError.Exhausted()
    }
}

// ================= ভয়েস তালিকা =================
data class VoiceEntry(val id: String, val name: String)

object VoiceStore {
    private const val K = "voices_json"
    fun list(c: Context): List<VoiceEntry> {
        val raw = MaxPrefs.sp(c).getString(K, null)
        if (raw == null) return MaxConfig.DEFAULT_VOICE_IDS.mapIndexed { i, id -> VoiceEntry(id, "Voice ${i + 1}") }
        val a = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        return (0 until a.length()).map { VoiceEntry(a.getJSONObject(it).getString("id"), a.getJSONObject(it).getString("name")) }
    }
    private fun save(c: Context, l: List<VoiceEntry>) {
        val a = JSONArray(); l.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name)) }
        MaxPrefs.sp(c).edit().putString(K, a.toString()).apply()
    }
    fun add(c: Context, name: String, id: String) {
        if (id.isBlank()) return
        val l = list(c); if (l.none { it.id == id.trim() }) save(c, l + VoiceEntry(id.trim(), name.ifBlank { "Voice ${l.size + 1}" }))
    }
    fun rename(c: Context, id: String, name: String) { save(c, list(c).map { if (it.id == id) it.copy(name = name) else it }) }
    fun remove(c: Context, id: String) { save(c, list(c).filter { it.id != id }) }
}

// ================= মুখ: প্রিমিয়াম, ব্যর্থ হলে অফলাইন =================
class VoiceOut(private val ctx: Context, private val cb: Callback) {
    interface Callback { fun onSpeakStart(); fun onSpeakDone(); fun onPremiumFailed() }

    private val offline = OfflineTts(ctx, { cb.onSpeakStart() }, { cb.onSpeakDone() })
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private var player: MediaPlayer? = null
    private var warned = false
    private val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusReq: AudioFocusRequest? = null
    private val attrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()

    fun offlineVoices(lang: MaxLang) = offline.voices(lang)

    /** voiceOverride: সেটিংসে প্রিভিউর জন্য ("offline" বা ElevenLabs আইডি) */
    fun speak(text: String, voiceOverride: String? = null) {
        stop()
        focus()
        val lang = MaxPrefs.lang(ctx)
        val vid = voiceOverride ?: MaxPrefs.voiceId(ctx)
        val premium = (voiceOverride != null || MaxPrefs.premiumVoice(ctx)) && vid != "offline" &&
            KeyVault.usable(ctx, "eleven").isNotEmpty()
        if (!premium) { offline.speak(text, lang); return }
        job = scope.launch {
            try {
                val f = ElevenTts.synth(ctx, text, vid)
                withContext(Dispatchers.Main) { play(f) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    if (!warned) { warned = true; cb.onPremiumFailed() }
                    offline.speak(text, lang)
                }
            }
        }
    }

    private fun play(f: File) {
        val mp = MediaPlayer()
        player = mp
        mp.setAudioAttributes(attrs)
        mp.setDataSource(f.absolutePath)
        mp.setOnPreparedListener { cb.onSpeakStart(); it.start() }
        mp.setOnCompletionListener { release(); f.delete(); cb.onSpeakDone() }
        mp.setOnErrorListener { _, _, _ -> release(); f.delete(); cb.onSpeakDone(); true }
        mp.prepareAsync()
    }

    private fun release() { player?.let { runCatching { it.release() } }; player = null; unfocus() }

    @Suppress("DEPRECATION")
    private fun focus() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val r = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs).build()
                focusReq = r
                am.requestAudioFocus(r)
            } else {
                am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun unfocus() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusReq?.let { am.abandonAudioFocusRequest(it) }
            } else {
                am.abandonAudioFocus(null)
            }
        }
        focusReq = null
    }

    fun stop() {
        job?.cancel(); offline.stop()
        player?.let { runCatching { it.stop() } }
        release()
    }

    fun shutdown() { stop(); offline.shutdown(); scope.cancel() }
}
