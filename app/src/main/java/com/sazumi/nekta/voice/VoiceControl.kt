package com.sazumi.nekta.voice

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.net.toUri
import com.sazumi.nekta.data.NektaStore
import com.sazumi.nekta.service.NektaService
import com.sazumi.nekta.service.ScreenItem
import com.sazumi.nekta.service.ScreenReader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class VoiceControl(private val sazumi_service: NektaService, private val sazumi_scope: CoroutineScope) {
    private val sazumi_state = sazumi_service.sazumi_state
    private var sazumi_engine: VoiceEngine? = null
    private var sazumi_screen: VoiceActivity? = null
    private var sazumi_blocked = false
    private var sazumi_items = emptyList<ScreenItem>()
    private var sazumi_numbering = false
    private var sazumi_changed = false
    private var sazumi_refresh: Job? = null
    private var sazumi_work: Job? = null
    private var sazumi_reader: TextToSpeech? = null
    private var sazumi_reader_ready = false

    private val sazumi_english get() = sazumi_state.sazumi_settings.sazumi_english

    fun speak() {
        if (sazumi_state.sazumi_listening) {
            sazumi_engine?.finish()
            return
        }
        if (sazumi_service.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            listen(null)
        } else if (sazumi_blocked) {
            sazumi_blocked = false
            sazumi_service.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${sazumi_service.packageName}".toUri())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } else {
            VoiceActivity.open(sazumi_service)
        }
    }

    fun denied(sazumi_forever: Boolean) {
        sazumi_blocked = sazumi_forever
        sazumi_state.sazumi_heard = "Microphone is off"
        sazumi_state.sazumi_status = if (sazumi_forever) "Press Speak to allow it in App info" else "Press Speak to allow it"
    }

    fun listen(sazumi_activity: VoiceActivity?) {
        sazumi_engine?.close()
        sazumi_reader?.stop()
        sazumi_screen = sazumi_activity
        sazumi_state.sazumi_listening = true
        sazumi_state.sazumi_picked = null
        sazumi_state.sazumi_status = "Listening"
        sazumi_state.sazumi_heard = "Say a command"
        sazumi_engine = VoiceEngine(
            sazumi_activity ?: sazumi_service,
            sazumi_english,
            { sazumi_state.sazumi_level = it },
            { sazumi_state.sazumi_heard = it },
            ::heard,
            ::failed
        ).also { it.start() }
    }

    private fun silence() {
        sazumi_engine?.close()
        sazumi_engine = null
        sazumi_state.sazumi_listening = false
        sazumi_state.sazumi_level = 0f
    }

    fun cancel() {
        if (!sazumi_state.sazumi_listening) return
        silence()
        sazumi_screen = null
        sazumi_state.resetVoice()
    }

    private fun heard(sazumi_texts: List<String>) {
        val sazumi_wait = sazumi_screen != null
        silence()
        sazumi_screen?.finish()
        sazumi_screen = null
        val sazumi_text = sazumi_texts.firstOrNull { parseCommand(it) != null } ?: sazumi_texts.first()
        run(sazumi_text, if (sazumi_wait) 450 else 0)
    }

    private fun failed(sazumi_error: Int, sazumi_silent: Boolean) {
        val sazumi_quiet = sazumi_error == SpeechRecognizer.ERROR_NO_MATCH ||
            sazumi_error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
        val sazumi_no_access = sazumi_error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ||
            sazumi_error == SpeechRecognizer.ERROR_AUDIO || sazumi_error == SpeechRecognizer.ERROR_CLIENT
        val sazumi_retry = sazumi_screen == null && (sazumi_no_access || (sazumi_quiet && sazumi_silent))
        silence()
        if (sazumi_retry) {
            VoiceActivity.open(sazumi_service)
            return
        }
        sazumi_screen?.finish()
        sazumi_screen = null
        sazumi_state.sazumi_heard = if (sazumi_quiet) "I did not hear you" else "Voice is not ready"
        sazumi_state.sazumi_status = when (sazumi_error) {
            0 -> "This phone has no speech service"
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Press Speak and try again"
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER ->
                "The speech service needs internet or an offline language"
            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                "Add this language in your phone's speech service"
            else -> "Wait a moment, then press Speak again"
        }
    }

    fun run(sazumi_text: String, sazumi_wait: Long = 0) {
        sazumi_work?.cancel()
        sazumi_work = sazumi_scope.launch {
            delay(sazumi_wait)
            val sazumi_command = parseCommand(sazumi_text)
            sazumi_state.sazumi_heard = sazumi_text
            sazumi_state.sazumi_picked = sazumi_command
            if (sazumi_command == null) {
                val sazumi_example = if (sazumi_english) "Open WhatsApp" else "Buka WhatsApp"
                reply("I do not know this one. Try \"$sazumi_example\"")
            } else {
                execute(sazumi_command)
            }
        }
    }

    private suspend fun execute(sazumi_command: Command) {
        when (sazumi_command) {
            is Command.Open -> openApp(sazumi_command.sazumi_name)
            is Command.Scroll -> {
                sazumi_service.scrollScreen(sazumi_command.sazumi_direction)
                reply("Scrolling ${sazumi_command.sazumi_direction.name.lowercase(Locale.ROOT)}")
            }
            is Command.TapNumber -> {
                val sazumi_item = sazumi_items.getOrNull(sazumi_command.sazumi_number - 1)
                when {
                    !sazumi_numbering -> reply("Say \"${if (sazumi_english) "Show numbers" else "Tampilkan nomor"}\" first")
                    sazumi_item == null -> reply("There is no number ${sazumi_command.sazumi_number}")
                    else -> click(sazumi_item, "number ${sazumi_command.sazumi_number}")
                }
            }
            is Command.ClickText -> {
                val sazumi_found = read()
                val sazumi_match = matchText(sazumi_command.sazumi_text, sazumi_found.map { it.sazumi_parts })
                when (sazumi_match.size) {
                    0 -> reply("No button says \"${sazumi_command.sazumi_text}\"")
                    1 -> click(sazumi_found[sazumi_match.first()], "\"${sazumi_command.sazumi_text}\"")
                    else -> reply("${sazumi_match.size} buttons match. Use numbers instead")
                }
            }
            is Command.Type -> type(sazumi_command.sazumi_text)
            is Command.Volume -> changeVolume(sazumi_command.sazumi_up)
            Command.Back -> global(AccessibilityService.GLOBAL_ACTION_BACK, "Going back")
            Command.Home -> global(AccessibilityService.GLOBAL_ACTION_HOME, "Going home")
            Command.Recent -> global(AccessibilityService.GLOBAL_ACTION_RECENTS, "Showing recent apps")
            Command.ShowNumbers -> showNumbers()
            Command.HideNumbers -> {
                hideNumbers()
                reply("Numbers are hidden")
            }
            Command.ClearText -> type(null)
            Command.Stop -> NektaStore.update { it.copy(sazumi_active = false) }
        }
    }

    private fun global(sazumi_action: Int, sazumi_text: String) {
        reply(if (sazumi_service.performGlobalAction(sazumi_action)) sazumi_text else "Android did not allow this")
    }

    private suspend fun openApp(sazumi_name: String) {
        val sazumi_manager = sazumi_service.packageManager
        val sazumi_apps = withContext(Dispatchers.IO) {
            sazumi_manager
                .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { it.loadLabel(sazumi_manager).toString() to it.activityInfo }
        }
        val sazumi_index = bestApp(sazumi_name, sazumi_apps.map { it.first })
        if (sazumi_index == null) {
            reply("No app is called \"$sazumi_name\"")
            return
        }
        val (sazumi_label, sazumi_info) = sazumi_apps[sazumi_index]
        val sazumi_intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(sazumi_info.packageName, sazumi_info.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try {
            sazumi_service.startActivity(sazumi_intent)
            reply("Opening $sazumi_label")
        } catch (sazumi_error: RuntimeException) {
            reply("$sazumi_label did not open")
        }
    }

    private suspend fun read() = withContext(Dispatchers.Default) {
        ScreenReader(sazumi_service).read(sazumi_service.sazumi_width, sazumi_service.sazumi_height)
    }

    private fun click(sazumi_item: ScreenItem, sazumi_name: String) {
        val sazumi_x = sazumi_item.sazumi_bounds.exactCenterX()
        val sazumi_y = sazumi_item.sazumi_bounds.exactCenterY()
        if (sazumi_item.sazumi_node.performAction(AccessibilityNodeInfo.ACTION_CLICK) ||
            sazumi_service.tapAt(sazumi_x, sazumi_y)
        ) {
            reply("Pressed $sazumi_name")
        } else {
            reply("I could not press $sazumi_name")
        }
    }

    private suspend fun type(sazumi_text: String?) {
        val sazumi_result = withContext(Dispatchers.Default) {
            val sazumi_field = sazumi_service.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            when {
                sazumi_field == null || !sazumi_field.isEditable -> "Press a text field first"
                sazumi_field.isPassword -> "Nekta does not use password fields"
                else -> {
                    val sazumi_old = if (Build.VERSION.SDK_INT >= 26 && !sazumi_field.isShowingHintText) {
                        sazumi_field.text?.toString().orEmpty()
                    } else {
                        ""
                    }
                    val sazumi_new = when {
                        sazumi_text == null -> ""
                        sazumi_old.isBlank() -> sazumi_text
                        else -> "${sazumi_old.trimEnd()} $sazumi_text"
                    }
                    val sazumi_values = Bundle().apply {
                        putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, sazumi_new)
                    }
                    val sazumi_done = sazumi_field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, sazumi_values)
                    when {
                        !sazumi_done -> "This field did not accept text"
                        sazumi_text == null -> "Text cleared"
                        else -> "Text added"
                    }
                }
            }
        }
        reply(sazumi_result)
    }

    private fun changeVolume(sazumi_up: Boolean) {
        val sazumi_audio = sazumi_service.getSystemService(AudioManager::class.java)
        val sazumi_step = if (sazumi_up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        val sazumi_before = sazumi_audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val sazumi_limit = if (sazumi_up) sazumi_audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) else 0
        if (sazumi_before == sazumi_limit) {
            reply(if (sazumi_up) "Volume is at the top" else "Volume is off")
            return
        }
        sazumi_audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, sazumi_step, AudioManager.FLAG_SHOW_UI)
        if (sazumi_audio.getStreamVolume(AudioManager.STREAM_MUSIC) == sazumi_before) {
            VoiceActivity.open(sazumi_service, sazumi_step)
        }
        reply(if (sazumi_up) "Volume up" else "Volume down")
    }

    private suspend fun showNumbers() {
        sazumi_numbering = true
        sazumi_service.watchScreen(true)
        loadNumbers(true)
        reply(if (sazumi_items.isEmpty()) "No buttons found here" else "Every button has a number")
    }

    private suspend fun loadNumbers(sazumi_animated: Boolean) {
        val sazumi_found = read()
        if (!sazumi_numbering) return
        val sazumi_panel = sazumi_service.panelRect()
        sazumi_items = sazumi_service.showLabels(
            sazumi_found.filterNot {
                sazumi_panel.contains(it.sazumi_bounds.centerX(), it.sazumi_bounds.centerY())
            },
            sazumi_animated
        )
    }

    fun hideNumbers() {
        sazumi_refresh?.cancel()
        sazumi_items = emptyList()
        if (!sazumi_numbering) return
        sazumi_numbering = false
        sazumi_service.watchScreen(false)
        sazumi_service.showLabels(emptyList(), false)
    }

    fun screenChanged() {
        if (!sazumi_numbering) return
        sazumi_changed = true
        if (sazumi_refresh?.isActive == true) return
        sazumi_refresh = sazumi_scope.launch {
            while (sazumi_changed) {
                sazumi_changed = false
                delay(250)
                loadNumbers(false)
            }
        }
    }

    private fun reply(sazumi_text: String) {
        sazumi_state.sazumi_status = sazumi_text
        if (!sazumi_state.sazumi_settings.sazumi_speak) return
        val sazumi_old = sazumi_reader
        if (sazumi_old == null) {
            sazumi_reader = TextToSpeech(sazumi_service) { sazumi_result ->
                sazumi_reader_ready = sazumi_result == TextToSpeech.SUCCESS
                if (sazumi_reader_ready) say(sazumi_text)
            }
        } else if (sazumi_reader_ready) {
            say(sazumi_text)
        }
    }

    private fun say(sazumi_text: String) {
        sazumi_reader?.language = Locale.US
        sazumi_reader?.speak(sazumi_text, TextToSpeech.QUEUE_FLUSH, null, "nekta")
    }

    fun close() {
        sazumi_work?.cancel()
        hideNumbers()
        silence()
        sazumi_screen?.finish()
        sazumi_screen = null
        sazumi_reader?.shutdown()
        sazumi_reader = null
        sazumi_reader_ready = false
        sazumi_state.resetVoice()
    }
}
