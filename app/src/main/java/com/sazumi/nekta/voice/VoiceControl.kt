package com.sazumi.nekta.voice

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.text.format.DateFormat
import android.view.KeyEvent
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
import java.util.Date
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
    private var sazumi_settle: Job? = null
    private var sazumi_apps = emptyList<Pair<String, ActivityInfo>>()
    private var sazumi_apps_time = 0L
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
            sazumi_service.hideAll()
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
        sazumi_state.sazumi_status = "Listening"
        sazumi_state.sazumi_heard = "Say a command"
        sazumi_engine = VoiceEngine(
            sazumi_activity ?: sazumi_service,
            sazumi_english,
            { sazumi_state.sazumi_level = it },
            ::partly,
            ::heard,
            ::failed
        ).also { it.start() }
        sazumi_scope.launch { launchers() }
    }

    private fun partly(sazumi_text: String) {
        sazumi_state.sazumi_heard = sazumi_text
        sazumi_settle?.cancel()
        if (!isQuick(parseCommand(sazumi_text))) return
        sazumi_settle = sazumi_scope.launch {
            delay(800)
            sazumi_engine?.finish()
        }
    }

    private fun silence() {
        sazumi_settle?.cancel()
        sazumi_engine?.close()
        sazumi_engine = null
        sazumi_state.sazumi_listening = false
        sazumi_state.sazumi_level = 0f
    }

    fun cancel() {
        if (!sazumi_state.sazumi_listening) return
        silence()
        sazumi_screen?.finish()
        sazumi_screen = null
        sazumi_state.resetVoice()
        screenChanged()
    }

    private fun heard(sazumi_texts: List<String>) {
        val sazumi_wait = sazumi_screen != null
        silence()
        sazumi_screen?.finish()
        sazumi_screen = null
        run(sazumi_texts, if (sazumi_wait) 450 else 0)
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
        screenChanged()
    }

    fun run(sazumi_texts: List<String>, sazumi_wait: Long = 0) {
        sazumi_work?.cancel()
        val sazumi_new = sazumi_scope.launch {
            delay(sazumi_wait)
            val (sazumi_text, sazumi_commands) = choose(sazumi_texts)
            sazumi_state.sazumi_heard = sazumi_text
            if (sazumi_commands.isEmpty()) {
                reply("I do not know this one. Say \"${if (sazumi_english) "Help" else "Bantuan"}\" for examples")
            }
            sazumi_commands.forEachIndexed { sazumi_index, sazumi_command ->
                if (sazumi_index > 0) delay(if (sazumi_commands[sazumi_index - 1] is Command.Type) 500 else 1500)
                execute(sazumi_command)
            }
        }
        sazumi_work = sazumi_new
        sazumi_new.invokeOnCompletion { screenChanged() }
    }

    private suspend fun choose(sazumi_texts: List<String>): Pair<String, List<Command>> {
        val sazumi_parsed = sazumi_texts.map { it to parseCommands(it) }
        val sazumi_known = sazumi_parsed.filter { it.second.isNotEmpty() }
        if (sazumi_known.size == 1 && sazumi_texts.size == 1) return sazumi_known.first()
        var sazumi_apps: List<String>? = null
        var sazumi_labels: List<List<String>>? = null
        suspend fun apps() = sazumi_apps ?: launchers().map { it.first }.also { sazumi_apps = it }
        suspend fun labels() = sazumi_labels ?: read().map { it.sazumi_parts }.also { sazumi_labels = it }
        for (sazumi_pair in sazumi_known) {
            val sazumi_fits = when (val sazumi_command = sazumi_pair.second.first()) {
                is Command.Open -> bestApp(sazumi_command.sazumi_name, apps()) != null
                is Command.ClickText -> matchText(sazumi_command.sazumi_text, labels()).isNotEmpty()
                is Command.HoldText -> matchText(sazumi_command.sazumi_text, labels()).isNotEmpty()
                is Command.TapNumber -> !sazumi_numbering || sazumi_command.sazumi_number in 1..sazumi_items.size
                is Command.HoldNumber -> !sazumi_numbering || sazumi_command.sazumi_number in 1..sazumi_items.size
                else -> true
            }
            if (sazumi_fits) return sazumi_pair
        }
        if (sazumi_known.isNotEmpty()) return sazumi_known.first()
        for (sazumi_text in sazumi_texts) {
            val sazumi_clean = cleanText(sazumi_text)
            if (labels().count { sazumi_parts -> sazumi_parts.any { cleanText(it) == sazumi_clean } } == 1) {
                return sazumi_text to listOf(Command.ClickText(sazumi_text))
            }
            if (bestApp(sazumi_text, apps(), 0.9f) != null) return sazumi_text to listOf(Command.Open(sazumi_text))
        }
        return sazumi_texts.first() to emptyList()
    }

    private suspend fun execute(sazumi_command: Command) {
        when (sazumi_command) {
            is Command.Open -> openApp(sazumi_command.sazumi_name)
            is Command.Scroll -> {
                repeat(sazumi_command.sazumi_times) { sazumi_index ->
                    if (sazumi_index > 0) delay(500)
                    sazumi_service.scrollScreen(sazumi_command.sazumi_direction)
                }
                reply("Scrolling ${sazumi_command.sazumi_direction.name.lowercase(Locale.ROOT)}")
            }
            is Command.TapNumber -> pressNumber(sazumi_command.sazumi_number, false)
            is Command.HoldNumber -> pressNumber(sazumi_command.sazumi_number, true)
            is Command.ClickText -> pressText(sazumi_command.sazumi_text, false)
            is Command.HoldText -> pressText(sazumi_command.sazumi_text, true)
            is Command.Type -> type(sazumi_command.sazumi_text)
            is Command.Search -> {
                val sazumi_address = if (sazumi_command.sazumi_video) "https://www.youtube.com/results?search_query="
                else "https://www.google.com/search?q="
                start(
                    Intent(Intent.ACTION_VIEW, (sazumi_address + Uri.encode(sazumi_command.sazumi_text)).toUri()),
                    "Searching \"${sazumi_command.sazumi_text}\""
                )
            }
            is Command.Dial -> start(
                Intent(Intent.ACTION_DIAL, "tel:${sazumi_command.sazumi_number}".toUri()),
                "Press the call button to call"
            )
            is Command.Volume -> changeVolume(sazumi_command.sazumi_up)
            is Command.Mute -> mute(sazumi_command.sazumi_on)
            is Command.Torch -> torch(sazumi_command.sazumi_on)
            is Command.Media -> media(sazumi_command.sazumi_action)
            is Command.System -> when (sazumi_command.sazumi_action) {
                SystemAction.Notifications -> global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, "Showing notifications")
                SystemAction.QuickSettings -> global(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS, "Showing quick settings")
                SystemAction.Lock -> global(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN, "Locking the screen")
                SystemAction.Screenshot ->
                    reply(if (sazumi_service.takeScreenshot()) "Screenshot taken" else "Android did not allow this")
                SystemAction.Power -> global(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG, "Showing the power menu")
                SystemAction.Split -> global(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN, "Splitting the screen")
            }
            is Command.Page -> start(
                Intent(
                    when (sazumi_command.sazumi_page) {
                        SettingsPage.Wifi -> Settings.ACTION_WIFI_SETTINGS
                        SettingsPage.Bluetooth -> Settings.ACTION_BLUETOOTH_SETTINGS
                        SettingsPage.Location -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
                        SettingsPage.Battery -> Intent.ACTION_POWER_USAGE_SUMMARY
                        SettingsPage.Display -> Settings.ACTION_DISPLAY_SETTINGS
                        SettingsPage.Sound -> Settings.ACTION_SOUND_SETTINGS
                    }
                ),
                "Opening ${sazumi_command.sazumi_page.name} settings"
            )
            Command.Back -> global(AccessibilityService.GLOBAL_ACTION_BACK, "Going back")
            Command.Home -> global(AccessibilityService.GLOBAL_ACTION_HOME, "Going home")
            Command.Recent -> global(AccessibilityService.GLOBAL_ACTION_RECENTS, "Showing recent apps")
            Command.ShowNumbers -> showNumbers()
            Command.HideNumbers -> {
                hideNumbers()
                sazumi_service.numbersChanged()
                reply("Numbers are hidden")
            }
            Command.MovePanel -> reply(if (sazumi_service.movePanelAway()) "Panel moved" else "No other place works")
            Command.Touchpad -> if (sazumi_state.sazumi_settings.sazumi_pad) {
                sazumi_service.openPad()
            } else {
                reply("Touchpad is off in Nekta")
            }
            Command.ClearText -> type(null)
            Command.Paste -> field("Pasted") { it.performAction(AccessibilityNodeInfo.ACTION_PASTE) }
            Command.Enter -> enter()
            Command.Send -> send()
            Command.Time -> reply("It is ${DateFormat.getTimeFormat(sazumi_service).format(Date())}")
            Command.Help -> reply(
                if (sazumi_english) "Try: Open WhatsApp, Show numbers, Tap four, Scroll down, Search recipes, Flashlight on"
                else "Try: Buka WhatsApp, Tampilkan nomor, Tekan empat, Geser ke bawah, Cari resep, Nyalakan senter"
            )
            Command.Stop -> NektaStore.update { it.copy(sazumi_active = false) }
        }
    }

    private fun global(sazumi_action: Int, sazumi_text: String) {
        reply(if (sazumi_service.performGlobalAction(sazumi_action)) sazumi_text else "Android did not allow this")
    }

    private fun start(sazumi_intent: Intent, sazumi_text: String) = try {
        sazumi_service.startActivity(sazumi_intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        reply(sazumi_text)
    } catch (sazumi_error: RuntimeException) {
        reply("This phone could not open it")
    }

    private suspend fun launchers(): List<Pair<String, ActivityInfo>> {
        val sazumi_now = SystemClock.elapsedRealtime()
        if (sazumi_apps.isNotEmpty() && sazumi_now - sazumi_apps_time < 60000) return sazumi_apps
        val sazumi_found = withContext(Dispatchers.IO) {
            val sazumi_manager = sazumi_service.packageManager
            sazumi_manager
                .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { it.loadLabel(sazumi_manager).toString() to it.activityInfo }
        }
        sazumi_apps = sazumi_found
        sazumi_apps_time = sazumi_now
        return sazumi_found
    }

    private suspend fun openApp(sazumi_name: String) {
        val sazumi_apps = launchers()
        val sazumi_index = bestApp(sazumi_name, sazumi_apps.map { it.first })
        if (sazumi_index == null) {
            reply("No app is called \"$sazumi_name\"")
            return
        }
        val (sazumi_label, sazumi_info) = sazumi_apps[sazumi_index]
        start(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(sazumi_info.packageName, sazumi_info.name)
                .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
            "Opening $sazumi_label"
        )
    }

    private suspend fun scan() = withContext(Dispatchers.Default) {
        ScreenReader(sazumi_service).also { it.read(sazumi_service.sazumi_width, sazumi_service.sazumi_height) }
    }

    private suspend fun read() = scan().sazumi_items

    private suspend fun pressNumber(sazumi_number: Int, sazumi_long: Boolean) {
        if (!sazumi_numbering) {
            val sazumi_found = read()
            val sazumi_same = sazumi_found.filter { "$sazumi_number" in it.sazumi_parts }
            if (sazumi_same.size == 1) {
                press(sazumi_same.first(), "$sazumi_number", sazumi_long)
            } else {
                showNumbers()
                if (sazumi_items.isNotEmpty()) reply("Here are the numbers. Say it again")
            }
            return
        }
        val sazumi_item = sazumi_items.getOrNull(sazumi_number - 1)
        if (sazumi_item == null) reply("There is no number $sazumi_number")
        else press(sazumi_item, "number $sazumi_number", sazumi_long)
    }

    private suspend fun pressText(sazumi_text: String, sazumi_long: Boolean) {
        val sazumi_found = read()
        val sazumi_match = matchText(sazumi_text, sazumi_found.map { it.sazumi_parts })
        when (sazumi_match.size) {
            0 -> reply("No button says \"$sazumi_text\"")
            1 -> press(sazumi_found[sazumi_match.first()], "\"$sazumi_text\"", sazumi_long)
            else -> {
                if (!sazumi_numbering) showNumbers()
                reply("${sazumi_match.size} buttons match. Say the number")
            }
        }
    }

    private fun press(sazumi_item: ScreenItem, sazumi_name: String, sazumi_long: Boolean) {
        val sazumi_x = sazumi_item.sazumi_bounds.exactCenterX()
        val sazumi_y = sazumi_item.sazumi_bounds.exactCenterY()
        val sazumi_action = if (sazumi_long) AccessibilityNodeInfo.ACTION_LONG_CLICK else AccessibilityNodeInfo.ACTION_CLICK
        val sazumi_done = sazumi_item.sazumi_node.performAction(sazumi_action) ||
            if (sazumi_long) sazumi_service.holdAt(sazumi_x, sazumi_y) else sazumi_service.tapAt(sazumi_x, sazumi_y)
        reply(
            when {
                !sazumi_done -> "I could not press $sazumi_name"
                sazumi_long -> "Held $sazumi_name"
                else -> "Pressed $sazumi_name"
            }
        )
    }

    private suspend fun field(sazumi_text: String, sazumi_action: (AccessibilityNodeInfo) -> Boolean) {
        val sazumi_result = withContext(Dispatchers.Default) {
            val sazumi_field = sazumi_service.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            when {
                sazumi_field == null || !sazumi_field.isEditable -> "Press a text field first"
                sazumi_field.isPassword -> "Nekta does not use password fields"
                sazumi_action(sazumi_field) -> sazumi_text
                else -> "This field did not accept it"
            }
        }
        reply(sazumi_result)
    }

    private suspend fun focusField() {
        val sazumi_focused = withContext(Dispatchers.Default) {
            sazumi_service.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        }
        if (sazumi_focused?.isEditable == true) return
        val sazumi_field = read().filter { it.sazumi_node.isEditable }.singleOrNull() ?: return
        if (sazumi_field.sazumi_node.performAction(AccessibilityNodeInfo.ACTION_CLICK) ||
            sazumi_field.sazumi_node.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        ) {
            delay(500)
        }
    }

    private fun insert(sazumi_field: AccessibilityNodeInfo, sazumi_text: String): Boolean {
        if (Build.VERSION.SDK_INT < 33) return false
        val sazumi_method = sazumi_service.inputMethod ?: return false
        if (!sazumi_method.currentInputStarted) return false
        if (sazumi_method.currentInputEditorInfo?.packageName != sazumi_field.packageName?.toString()) return false
        val sazumi_connection = sazumi_method.currentInputConnection ?: return false
        val sazumi_around = sazumi_connection.getSurroundingText(1, 0, 0)
        val sazumi_last = sazumi_around?.let { it.text.getOrNull(it.selectionStart - 1) }
        val sazumi_gap = if (sazumi_last == null || sazumi_last.isWhitespace()) "" else " "
        sazumi_connection.commitText(sazumi_gap + sazumi_text, 1, null)
        return true
    }

    private suspend fun type(sazumi_text: String?) {
        focusField()
        val sazumi_result = withContext(Dispatchers.Default) {
            val sazumi_field = sazumi_service.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            when {
                sazumi_field == null || !sazumi_field.isEditable -> "Press a text field first"
                sazumi_field.isPassword -> "Nekta does not use password fields"
                sazumi_text != null && insert(sazumi_field, sazumi_text) -> "Text added"
                else -> {
                    val sazumi_old = if (Build.VERSION.SDK_INT >= 26) {
                        typedText(
                            sazumi_field.text?.toString(), sazumi_field.hintText?.toString(), sazumi_field.isShowingHintText
                        )
                    } else {
                        typedText(sazumi_field.text?.toString(), null, false)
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

    private suspend fun enter() = field("Pressed enter") {
        Build.VERSION.SDK_INT >= 30 && it.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
    }

    private suspend fun send() {
        val sazumi_button = read().firstOrNull { sazumi_item ->
            sazumi_item.sazumi_parts.any { cleanText(it) in setOf("kirim", "send") }
        }
        if (sazumi_button == null) enter() else press(sazumi_button, "\"Send\"", false)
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

    private fun mute(sazumi_on: Boolean) {
        val sazumi_audio = sazumi_service.getSystemService(AudioManager::class.java)
        val sazumi_step = if (sazumi_on) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE
        sazumi_audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, sazumi_step, AudioManager.FLAG_SHOW_UI)
        if (sazumi_audio.isStreamMute(AudioManager.STREAM_MUSIC) != sazumi_on) {
            VoiceActivity.open(sazumi_service, sazumi_step)
        }
        reply(if (sazumi_on) "Sound is off" else "Sound is on")
    }

    private fun media(sazumi_action: MediaAction) {
        val sazumi_audio = sazumi_service.getSystemService(AudioManager::class.java)
        val sazumi_key = when (sazumi_action) {
            MediaAction.Toggle -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            MediaAction.Next -> KeyEvent.KEYCODE_MEDIA_NEXT
            MediaAction.Previous -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
        }
        sazumi_audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, sazumi_key))
        sazumi_audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, sazumi_key))
        reply(
            when (sazumi_action) {
                MediaAction.Toggle -> "Play or pause"
                MediaAction.Next -> "Next song"
                MediaAction.Previous -> "Previous song"
            }
        )
    }

    private fun torch(sazumi_on: Boolean) {
        val sazumi_cameras = sazumi_service.getSystemService(CameraManager::class.java)
        try {
            val sazumi_id = sazumi_cameras.cameraIdList.firstOrNull {
                sazumi_cameras.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (sazumi_id == null) {
                reply("This phone has no flashlight")
                return
            }
            sazumi_cameras.setTorchMode(sazumi_id, sazumi_on)
            reply(if (sazumi_on) "Flashlight is on" else "Flashlight is off")
        } catch (sazumi_error: CameraAccessException) {
            reply("The camera is busy")
        }
    }

    private suspend fun showNumbers() {
        sazumi_numbering = true
        sazumi_state.sazumi_numbers = true
        sazumi_service.watchScreen(true)
        loadNumbers(true)
        sazumi_service.numbersChanged()
        reply(
            if (sazumi_items.isEmpty()) "No buttons found here"
            else "Say a number"
        )
    }

    private suspend fun loadNumbers(sazumi_first: Boolean) {
        val sazumi_found = scan()
        if (!sazumi_numbering) return
        if (!sazumi_first && busy()) {
            sazumi_changed = true
            return
        }
        sazumi_items = sazumi_service.showLabels(sazumi_found.sazumi_items, sazumi_found.sazumi_floating, sazumi_first)
    }

    private fun busy() = sazumi_state.sazumi_listening || sazumi_screen != null || sazumi_work?.isActive == true

    fun hideNumbers() {
        sazumi_refresh?.cancel()
        sazumi_items = emptyList()
        if (!sazumi_numbering) return
        sazumi_numbering = false
        sazumi_state.sazumi_numbers = false
        sazumi_service.watchScreen(false)
        sazumi_service.showLabels(emptyList(), emptyList(), false)
    }

    fun screenChanged() {
        if (!sazumi_numbering) return
        sazumi_changed = true
        if (sazumi_refresh?.isActive == true) return
        sazumi_refresh = sazumi_scope.launch {
            while (sazumi_changed && !busy()) {
                sazumi_changed = false
                delay(150)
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
