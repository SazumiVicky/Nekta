package com.sazumi.nekta.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlin.math.max
import kotlin.math.min

private val sazumi_indonesian_words = listOf(
    "buka", "tekan nomor", "klik", "tahan nomor", "tulis", "cari", "geser ke atas", "geser ke bawah", "geser ke kiri",
    "geser ke kanan", "tampilkan nomor", "sembunyikan nomor", "pindahkan panel", "kembali", "beranda", "notifikasi",
    "nyalakan senter", "matikan senter", "naikkan suara", "turunkan suara", "tangkapan layar", "kunci layar"
)

private val sazumi_english_words = listOf(
    "open", "tap number", "click", "hold number", "type", "search", "scroll up", "scroll down", "scroll left",
    "scroll right", "show numbers", "hide numbers", "move panel", "back", "home", "notifications",
    "flashlight on", "flashlight off", "volume up", "volume down", "screenshot", "lock screen"
)

class VoiceEngine(
    private val sazumi_context: Context,
    private val sazumi_english: Boolean,
    private val sazumi_on_level: (Float) -> Unit,
    private val sazumi_on_text: (String) -> Unit,
    private val sazumi_on_heard: (List<String>) -> Unit,
    private val sazumi_on_fail: (Int, Boolean) -> Unit
) {
    private var sazumi_recognizer: SpeechRecognizer? = null
    private var sazumi_local = false
    private var sazumi_partial = ""
    private var sazumi_low = Float.MAX_VALUE
    private var sazumi_high = -Float.MAX_VALUE

    fun start() {
        sazumi_local = Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(sazumi_context)
        if (!sazumi_local && !SpeechRecognizer.isRecognitionAvailable(sazumi_context)) {
            sazumi_on_fail(0, false)
            return
        }
        open()
    }

    private fun open() {
        val sazumi_new = if (Build.VERSION.SDK_INT >= 31 && sazumi_local) {
            SpeechRecognizer.createOnDeviceSpeechRecognizer(sazumi_context)
        } else {
            SpeechRecognizer.createSpeechRecognizer(sazumi_context)
        }
        sazumi_recognizer = sazumi_new
        sazumi_new.setRecognitionListener(listener(sazumi_new))
        sazumi_new.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (sazumi_english) "en-US" else "id-ID")
                .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, sazumi_context.packageName)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 10)
                .apply {
                    if (Build.VERSION.SDK_INT >= 33) {
                        putStringArrayListExtra(
                            RecognizerIntent.EXTRA_BIASING_STRINGS,
                            ArrayList(if (sazumi_english) sazumi_english_words else sazumi_indonesian_words)
                        )
                    }
                }
        )
    }

    fun finish() {
        sazumi_recognizer?.stopListening()
    }

    fun close() {
        val sazumi_old = sazumi_recognizer ?: return
        sazumi_recognizer = null
        sazumi_old.cancel()
        sazumi_old.destroy()
    }

    private fun words(sazumi_bundle: Bundle?) =
        sazumi_bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty().filter { it.isNotBlank() }

    private fun listener(sazumi_owner: SpeechRecognizer) = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = sazumi_on_level(0f)
        override fun onEvent(eventType: Int, params: Bundle?) = Unit

        override fun onRmsChanged(rmsdB: Float) {
            if (sazumi_recognizer !== sazumi_owner) return
            sazumi_low = min(sazumi_low, rmsdB)
            sazumi_high = max(sazumi_high, rmsdB)
            sazumi_on_level((rmsdB / 10f).coerceIn(0f, 1f))
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (sazumi_recognizer !== sazumi_owner) return
            sazumi_partial = words(partialResults).firstOrNull() ?: return
            sazumi_on_text(sazumi_partial)
        }

        override fun onResults(results: Bundle?) {
            if (sazumi_recognizer !== sazumi_owner) return
            close()
            val sazumi_words = words(results).ifEmpty { listOf(sazumi_partial).filter { it.isNotBlank() } }
            if (sazumi_words.isEmpty()) sazumi_on_fail(SpeechRecognizer.ERROR_NO_MATCH, false)
            else sazumi_on_heard(sazumi_words)
        }

        override fun onError(error: Int) {
            if (sazumi_recognizer !== sazumi_owner) return
            close()
            val sazumi_no_language = error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
                error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED
            if (sazumi_local && sazumi_no_language && SpeechRecognizer.isRecognitionAvailable(sazumi_context)) {
                sazumi_local = false
                open()
                return
            }
            if (error == SpeechRecognizer.ERROR_NO_MATCH && sazumi_partial.isNotBlank()) {
                sazumi_on_heard(listOf(sazumi_partial))
                return
            }
            sazumi_on_fail(error, sazumi_high - sazumi_low < 0.5f)
        }
    }
}
