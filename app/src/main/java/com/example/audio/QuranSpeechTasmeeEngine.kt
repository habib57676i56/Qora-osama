package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SpeechTasmeeState(
    val isListening: Boolean = false,
    val liveRecognizedText: String = "",
    val lastCompletedPhrase: String = "",
    val rmsLevel: Float = 0f,
    val statusNotice: String? = null,
    val isSpeechAvailable: Boolean = true
)

/**
 * Continuous Arabic Speech Recognition & Quranic Verse Matching Engine
 * for live voice-driven Tasmee' (تسميع) and live bottom-of-screen transcription.
 */
class QuranSpeechTasmeeEngine(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var keepListening = false
    private var onRecognizedCallback: ((String) -> Unit)? = null

    private val _state = MutableStateFlow(
        SpeechTasmeeState(isSpeechAvailable = SpeechRecognizer.isRecognitionAvailable(context))
    )
    val state: StateFlow<SpeechTasmeeState> = _state.asStateFlow()

    fun startListening(onRecognized: (String) -> Unit) {
        onRecognizedCallback = onRecognized
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.value = _state.value.copy(
                    isListening = false,
                    isSpeechAvailable = false,
                    statusNotice = "خدمة التعرف على الصوت غير متوفرة على هذا الجهاز — يمكنك الضغط على الآيات لكشفها يدوياً"
                )
                return@post
            }
            keepListening = true
            _state.value = _state.value.copy(
                isListening = true,
                statusNotice = null
            )
            beginSession()
        }
    }

    fun stopListening() {
        keepListening = false
        mainHandler.post {
            runCatching {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            }
            speechRecognizer = null
            _state.value = _state.value.copy(
                isListening = false,
                rmsLevel = 0f
            )
        }
    }

    fun clearLiveText() {
        _state.value = _state.value.copy(liveRecognizedText = "")
    }

    private fun beginSession() {
        if (!keepListening) return
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(isListening = true, statusNotice = null)
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    _state.value = _state.value.copy(rmsLevel = normalized)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(rmsLevel = 0f)
                }

                override fun onError(error: Int) {
                    _state.value = _state.value.copy(rmsLevel = 0f)
                    when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            keepListening = false
                            _state.value = _state.value.copy(
                                isListening = false,
                                statusNotice = "يرجى منح صلاحية الميكروفون للتسميع الصوتي"
                            )
                        }
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                        SpeechRecognizer.ERROR_CLIENT,
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                            if (keepListening) {
                                mainHandler.postDelayed({ beginSession() }, 220L)
                            }
                        }
                        else -> {
                            if (keepListening) {
                                mainHandler.postDelayed({ beginSession() }, 500L)
                            }
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) {
                        _state.value = _state.value.copy(
                            liveRecognizedText = text,
                            lastCompletedPhrase = text
                        )
                        onRecognizedCallback?.invoke(text)
                    }
                    if (keepListening) {
                        mainHandler.postDelayed({ beginSession() }, 150L)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) {
                        _state.value = _state.value.copy(liveRecognizedText = text)
                        onRecognizedCallback?.invoke(text)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-SA")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1600L)
        }
        runCatching { speechRecognizer?.startListening(intent) }
    }

    companion object {
        private val DIACRITICS_REGEX = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
        private val NON_ARABIC_REGEX = Regex("[^\\u0621-\\u064A\\s]")

        fun normalizeArabicForMatch(input: String): String {
            return input
                .replace(DIACRITICS_REGEX, "")
                .replace('أ', 'ا')
                .replace('إ', 'ا')
                .replace('آ', 'ا')
                .replace('ٱ', 'ا')
                .replace('ى', 'ي')
                .replace('ة', 'ه')
                .replace('ؤ', 'و')
                .replace('ئ', 'ي')
                .replace(NON_ARABIC_REGEX, " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        /**
         * Returns a similarity score [0f..1f] between the spoken Arabic phrase and a target Quran verse.
         * Handles Uthmani spelling differences (e.g., الرحمن vs الرحمان, الصلوة vs الصلاه) via stem/char similarity.
         */
        fun scoreVerseMatch(spokenRaw: String, targetRaw: String): Float {
            val spokenWords = normalizeArabicForMatch(spokenRaw).split(" ").filter { it.length >= 2 }
            val targetWords = normalizeArabicForMatch(targetRaw).split(" ").filter { it.length >= 2 }
            if (spokenWords.isEmpty() || targetWords.isEmpty()) return 0f

            var matchedTargetWords = 0
            for (tw in targetWords) {
                val twAlt = tw.replace("ا", "")
                val found = spokenWords.any { sw ->
                    sw == tw ||
                        sw.contains(tw) ||
                        tw.contains(sw) ||
                        (twAlt.length >= 2 && sw.replace("ا", "") == twAlt) ||
                        levenshtein(sw, tw) <= if (tw.length >= 5) 2 else 1
                }
                if (found) matchedTargetWords++
            }
            return matchedTargetWords.toFloat() / targetWords.size.toFloat()
        }

        private fun levenshtein(a: String, b: String): Int {
            val m = a.length
            val n = b.length
            if (m == 0) return n
            if (n == 0) return m
            val dp = IntArray(n + 1) { it }
            for (i in 1..m) {
                var prev = dp[0]
                dp[0] = i
                for (j in 1..n) {
                    val temp = dp[j]
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + cost)
                    prev = temp
                }
            }
            return dp[n]
        }
    }
}
