package com.cyberos.nexuslauncher.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class VoiceAssistantController(private val context: Context) {

  private val _isListening = MutableStateFlow(false)
  val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

  private val _transcription = MutableStateFlow("")
  val transcription: StateFlow<String> = _transcription.asStateFlow()

  private val _statusMessage = MutableStateFlow("Tap orb to start voice directive...")
  val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

  private var speechRecognizer: SpeechRecognizer? = null

  fun startListening(onResult: (String) -> Unit) {
    if (!SpeechRecognizer.isRecognitionAvailable(context)) {
      _statusMessage.value = "Speech recognition unavailable. Select a preset or type below."
      _isListening.value = false
      return
    }

    try {
      speechRecognizer?.destroy()
      speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
        setRecognitionListener(object : RecognitionListener {
          override fun onReadyForSpeech(params: Bundle?) {
            _isListening.value = true
            _statusMessage.value = "LISTENING... Speak directive."
          }

          override fun onBeginningOfSpeech() {
            _statusMessage.value = "PROCESSING AUDIO STREAM..."
          }

          override fun onRmsChanged(rmsdB: Float) {}
          override fun onBufferReceived(buffer: ByteArray?) {}
          override fun onEndOfSpeech() {
            _isListening.value = false
            _statusMessage.value = "ANALYZING DIRECTIVE..."
          }

          override fun onError(error: Int) {
            _isListening.value = false
            _statusMessage.value = "Recognition standby. Select quick directive or retry."
          }

          override fun onResults(results: Bundle?) {
            _isListening.value = false
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val recognizedText = matches?.firstOrNull() ?: ""
            _transcription.value = recognizedText
            _statusMessage.value = "DIRECTIVE PARSED: \"$recognizedText\""
            if (recognizedText.isNotBlank()) {
              onResult(recognizedText)
            }
          }

          override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (!partial.isNullOrBlank()) {
              _transcription.value = partial
            }
          }

          override fun onEvent(eventType: Int, params: Bundle?) {}
        })
      }

      val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
      }

      speechRecognizer?.startListening(intent)
      _isListening.value = true
    } catch (e: Exception) {
      _isListening.value = false
      _statusMessage.value = "Microphone error: ${e.message}"
    }
  }

  fun stopListening() {
    try {
      speechRecognizer?.stopListening()
    } catch (_: Exception) {}
    _isListening.value = false
  }

  fun submitDirectText(text: String, onResult: (String) -> Unit) {
    _transcription.value = text
    _statusMessage.value = "DIRECTIVE PARSED: \"$text\""
    onResult(text)
  }

  fun destroy() {
    try {
      speechRecognizer?.destroy()
      speechRecognizer = null
    } catch (_: Exception) {}
  }
}
