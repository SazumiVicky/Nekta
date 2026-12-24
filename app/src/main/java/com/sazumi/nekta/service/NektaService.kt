package com.sazumi.nekta.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Point
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.ContextCompat
import com.sazumi.nekta.data.Area
import com.sazumi.nekta.data.NektaSettings
import com.sazumi.nekta.data.NektaStore
import com.sazumi.nekta.data.PadSide
import com.sazumi.nekta.data.Placement
import com.sazumi.nekta.data.brokenAreas
import com.sazumi.nekta.data.cursorGain
import com.sazumi.nekta.data.placeAway
import com.sazumi.nekta.data.placePanel
import com.sazumi.nekta.ui.NektaTheme
import com.sazumi.nekta.voice.Direction
import com.sazumi.nekta.voice.VoiceControl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

const val sazumi_bar_width = 330f

class NektaService : AccessibilityService() {
    companion object {
        val sazumi_current = MutableStateFlow<NektaService?>(null)
    }

    val sazumi_state = PanelState()
    var sazumi_width = 0
        private set
    var sazumi_height = 0
        private set

    private val sazumi_scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val sazumi_voice = VoiceControl(this, sazumi_scope)
    private val sazumi_gestures = Gestures(this, ::openBlockers, { touchBlockers(true) }) {
        dropHold()
        sazumi_state.sazumi_hint = "Another touch got in the way. Try again"
    }
    private lateinit var sazumi_windows: WindowManager
    private lateinit var sazumi_displays: DisplayManager

    private var sazumi_settings = NektaSettings()
    private var sazumi_paused = false
    private var sazumi_closing = false
    private var sazumi_watch: Job? = null
    private var sazumi_change: Job? = null

    private var sazumi_root: FrameLayout? = null
    private var sazumi_cursor: CursorView? = null
    private var sazumi_numbers: NumberView? = null
    private var sazumi_panel_view: ComposeView? = null
    private var sazumi_owner: OverlayOwner? = null
    private var sazumi_button: SystemButton? = null
    private val sazumi_blockers = mutableListOf<View>()

    private var sazumi_density = 1f
    private var sazumi_rotation = 0
    private var sazumi_x = 0f
    private var sazumi_y = 0f
    private var sazumi_push = 0f
    private var sazumi_held: Pair<Float, Float>? = null
    private var sazumi_frame = Area(0f, 0f, 0f, 0f)
    private val sazumi_origin = IntArray(2)

    private val sazumi_display_listener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) refreshDisplay()
        }
    }

    private val sazumi_screen_receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val sazumi_on = intent.action == Intent.ACTION_SCREEN_ON
            sazumi_owner?.awake(sazumi_on)
            if (!sazumi_on) sazumi_voice.cancel()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        sazumi_windows = getSystemService(WindowManager::class.java)
        sazumi_displays = getSystemService(DisplayManager::class.java)
        sazumi_current.value = this
        if (Build.VERSION.SDK_INT >= 26) {
            sazumi_button?.close()
            sazumi_button = SystemButton(this, ::togglePanel)
        }
        sazumi_watch?.cancel()
        sazumi_watch = sazumi_scope.launch {
            NektaStore.sazumi_settings.filterNotNull().collect { applySettings(it) }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = sazumi_voice.screenChanged()

    override fun onInterrupt() = sazumi_voice.cancel()

    override fun onUnbind(intent: Intent?): Boolean {
        shutDown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        shutDown()
        sazumi_scope.cancel()
        super.onDestroy()
    }

    private fun shutDown() {
        sazumi_watch?.cancel()
        sazumi_change?.cancel()
        removeWindows()
        if (Build.VERSION.SDK_INT >= 26) sazumi_button?.close()
        sazumi_button = null
        if (sazumi_current.value === this) sazumi_current.value = null
    }

    fun pause(sazumi_on: Boolean) {
        sazumi_paused = sazumi_on
        applySettings(sazumi_settings)
    }

    private fun applySettings(sazumi_new: NektaSettings) {
        val sazumi_old = sazumi_settings
        sazumi_settings = sazumi_new
        sazumi_state.sazumi_settings = sazumi_new
        val sazumi_open = sazumi_panel_view != null
        if (!sazumi_new.sazumi_active || !sazumi_new.sazumi_has_mode || sazumi_paused) {
            if (sazumi_open && !sazumi_closing) closeWindows()
            return
        }
        if (sazumi_closing) {
            sazumi_change?.cancel()
            removeWindows()
        }
        if (sazumi_panel_view == null) {
            openWindows()
            return
        }
        if (sazumi_old.sazumi_cursor != sazumi_new.sazumi_cursor) replaceCursor()
        val sazumi_modes = sazumi_old.sazumi_pad != sazumi_new.sazumi_pad ||
            sazumi_old.sazumi_voice != sazumi_new.sazumi_voice || sazumi_old.sazumi_keys != sazumi_new.sazumi_keys
        val sazumi_layout = sazumi_old.sazumi_side != sazumi_new.sazumi_side ||
            sazumi_old.sazumi_size != sazumi_new.sazumi_size || sazumi_old.sazumi_map != sazumi_new.sazumi_map ||
            sazumi_old.sazumi_block != sazumi_new.sazumi_block
        if (sazumi_modes) show(mainMode(), findPlace()) else if (sazumi_layout) show(sazumi_state.sazumi_mode, findPlace())
    }

    private fun mainMode() = when {
        sazumi_settings.sazumi_pad -> PanelMode.Pad
        sazumi_settings.sazumi_voice -> PanelMode.Voice
        else -> PanelMode.Keys
    }

    private fun measure() {
        val sazumi_display = sazumi_displays.getDisplay(Display.DEFAULT_DISPLAY)
        val sazumi_size = Point()
        @Suppress("DEPRECATION")
        sazumi_display.getRealSize(sazumi_size)
        sazumi_width = sazumi_size.x
        sazumi_height = sazumi_size.y
        sazumi_rotation = sazumi_display.rotation
        sazumi_density = resources.displayMetrics.density
        sazumi_state.sazumi_safe = if (Build.VERSION.SDK_INT >= 30) {
            val sazumi_insets = sazumi_windows.maximumWindowMetrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            Area(
                sazumi_insets.left / sazumi_density,
                sazumi_insets.top / sazumi_density,
                sazumi_insets.right / sazumi_density,
                min(24f, sazumi_insets.bottom / sazumi_density)
            )
        } else {
            Area(0f, 24f, 0f, 0f)
        }
    }

    private fun screenMap() = sazumi_settings.sazumi_map?.rotated(sazumi_rotation)

    private fun findPlace() = placePanel(
        screenMap(),
        sazumi_settings.sazumi_side,
        sazumi_width / sazumi_density,
        sazumi_height / sazumi_density,
        sazumi_settings.sazumi_panel_height
    )

    private fun openWindows() {
        measure()
        val sazumi_place = findPlace()
        val sazumi_layer = FrameLayout(this)
        val sazumi_labels = NumberView(this)
        sazumi_layer.addView(
            sazumi_labels, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        )
        sazumi_layer.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        sazumi_windows.addView(sazumi_layer, overlayParams(sazumi_width, sazumi_height, false))
        sazumi_root = sazumi_layer
        sazumi_numbers = sazumi_labels

        val sazumi_view = ComposeView(this)
        val sazumi_life = OverlayOwner()
        sazumi_life.attach(sazumi_view)
        sazumi_view.setContent {
            NektaTheme { PanelContent(this@NektaService) }
        }
        sazumi_windows.addView(sazumi_view, overlayParams(1, 1, true))
        sazumi_panel_view = sazumi_view
        sazumi_owner = sazumi_life

        sazumi_frame = frameFor(mainMode(), sazumi_place)
        centerCursor()
        replaceCursor()
        sazumi_displays.registerDisplayListener(sazumi_display_listener, null)
        ContextCompat.registerReceiver(
            this,
            sazumi_screen_receiver,
            IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_SCREEN_OFF) },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        sazumi_state.sazumi_hint =
            if (getSystemService(AccessibilityManager::class.java).isTouchExplorationEnabled) {
                "TalkBack is on and can clash with this touchpad"
            } else {
                sazumi_pad_hint
            }
        show(mainMode(), sazumi_place)
    }

    private fun closeWindows() {
        sazumi_closing = true
        sazumi_change?.cancel()
        sazumi_state.sazumi_open = false
        sazumi_change = sazumi_scope.launch {
            delay(if (motionOn()) 120 else 0)
            removeWindows()
        }
    }

    private fun removeWindows() {
        sazumi_closing = false
        sazumi_state.sazumi_open = false
        val sazumi_view = sazumi_panel_view ?: return
        sazumi_voice.close()
        sazumi_displays.unregisterDisplayListener(sazumi_display_listener)
        unregisterReceiver(sazumi_screen_receiver)
        clearBlockers()
        sazumi_cursor?.release()
        sazumi_root?.let { sazumi_windows.removeViewImmediate(it) }
        sazumi_windows.removeViewImmediate(sazumi_view)
        sazumi_view.disposeComposition()
        sazumi_owner?.close()
        sazumi_owner = null
        sazumi_state.sazumi_placement = null
        sazumi_panel_view = null
        sazumi_root = null
        sazumi_cursor = null
        sazumi_numbers = null
        sazumi_held = null
    }

    private fun refreshDisplay() {
        val sazumi_view = sazumi_root ?: return
        val sazumi_old_width = sazumi_width
        val sazumi_old_height = sazumi_height
        val sazumi_old_rotation = sazumi_rotation
        measure()
        if (sazumi_old_width == sazumi_width && sazumi_old_height == sazumi_height && sazumi_old_rotation == sazumi_rotation) {
            return
        }
        sazumi_windows.updateViewLayout(sazumi_view, overlayParams(sazumi_width, sazumi_height, false))
        sazumi_x = sazumi_x * sazumi_width / sazumi_old_width
        sazumi_y = sazumi_y * sazumi_height / sazumi_old_height
        dropHold()
        clearBlockers()
        show(sazumi_state.sazumi_mode, findPlace())
        sazumi_voice.screenChanged()
    }

    private fun show(sazumi_mode: PanelMode, sazumi_place: Placement) {
        if (sazumi_closing) return
        sazumi_change?.cancel()
        sazumi_change = sazumi_scope.launch {
            if (sazumi_state.sazumi_open && sazumi_state.sazumi_mode != PanelMode.Hidden) {
                sazumi_state.sazumi_open = false
                delay(if (motionOn()) 120 else 0)
            }
            val sazumi_view = sazumi_panel_view ?: return@launch
            if (sazumi_mode != PanelMode.Voice && sazumi_mode != PanelMode.Bar) {
                sazumi_voice.cancel()
                sazumi_voice.hideNumbers()
            }
            sazumi_frame = frameFor(sazumi_mode, sazumi_place)
            val sazumi_params = overlayParams(
                (sazumi_frame.sazumi_width * sazumi_density).roundToInt().coerceAtLeast(1),
                (sazumi_frame.sazumi_height * sazumi_density).roundToInt().coerceAtLeast(1),
                true
            )
            sazumi_params.x = (sazumi_frame.sazumi_left * sazumi_density).roundToInt()
            sazumi_params.y = (sazumi_frame.sazumi_top * sazumi_density).roundToInt()
            sazumi_windows.updateViewLayout(sazumi_view, sazumi_params)
            sazumi_view.visibility = if (sazumi_mode == PanelMode.Hidden) View.GONE else View.VISIBLE
            sazumi_state.sazumi_mode = sazumi_mode
            sazumi_state.sazumi_placement = sazumi_place
            sazumi_cursor?.visibility = if (sazumi_mode == PanelMode.Pad) View.VISIBLE else View.GONE
            if (panelRect().contains(sazumi_x.toInt(), sazumi_y.toInt())) centerCursor()
            placeCursor()
            buildBlockers(sazumi_place)
            sazumi_state.sazumi_open = true
            sazumi_voice.screenChanged()
        }
    }

    private fun frameFor(sazumi_mode: PanelMode, sazumi_place: Placement): Area {
        val sazumi_area = sazumi_place.sazumi_area
        if (sazumi_mode == PanelMode.Pad || sazumi_mode == PanelMode.Voice) return sazumi_area
        if (sazumi_mode == PanelMode.Hidden) return Area(0f, 0f, 0f, 0f)
        val sazumi_screen_width = sazumi_width / sazumi_density
        val sazumi_screen_height = sazumi_height / sazumi_density
        val sazumi_safe = sazumi_state.sazumi_safe
        var sazumi_wide = 56f
        var sazumi_high = 56f
        if (sazumi_mode == PanelMode.Bar && sazumi_area.sazumi_width >= sazumi_bar_width) {
            sazumi_wide = min(sazumi_area.sazumi_width - 16f, 460f)
            sazumi_high = 72f
        } else if (sazumi_mode == PanelMode.Keys || sazumi_mode == PanelMode.Bar) {
            val sazumi_count = if (sazumi_mode == PanelMode.Keys && sazumi_settings.sazumi_voice) 5 else 4
            val sazumi_fit = ((sazumi_area.sazumi_width - 16f) / 60f).toInt().coerceIn(1, sazumi_count)
            sazumi_wide = sazumi_fit * 60f + 16f
            sazumi_high = ceil(sazumi_count.toFloat() / sazumi_fit) * 60f + 16f
        }
        val sazumi_left = ((sazumi_area.sazumi_left + sazumi_area.sazumi_right - sazumi_wide) / 2)
            .coerceIn(0f, max(0f, sazumi_screen_width - sazumi_wide))
        val sazumi_top = (if (sazumi_place.sazumi_edge == PadSide.Top) sazumi_area.sazumi_top + max(12f, sazumi_safe.sazumi_top)
        else sazumi_area.sazumi_bottom - sazumi_high - max(12f, sazumi_safe.sazumi_bottom))
            .coerceIn(0f, max(0f, sazumi_screen_height - sazumi_high))
        return Area(sazumi_left, sazumi_top, sazumi_left + sazumi_wide, sazumi_top + sazumi_high)
    }

    fun panelRect(): Rect {
        val sazumi_area = sazumi_frame.scaled(sazumi_density, sazumi_density)
        return Rect(
            sazumi_area.sazumi_left.toInt(),
            sazumi_area.sazumi_top.toInt(),
            ceil(sazumi_area.sazumi_right).toInt(),
            ceil(sazumi_area.sazumi_bottom).toInt()
        )
    }

    fun openPad() = change(PanelMode.Pad)

    fun openVoice() = change(PanelMode.Voice)

    fun openMain() = change(mainMode())

    fun hideAll() = change(PanelMode.Hidden)

    fun showAgain() {
        if (sazumi_state.sazumi_mode == PanelMode.Hidden) openMain()
    }

    private fun change(sazumi_mode: PanelMode) {
        val sazumi_place = sazumi_state.sazumi_placement ?: return
        show(if (sazumi_mode == PanelMode.Voice && sazumi_state.sazumi_numbers) PanelMode.Bar else sazumi_mode, sazumi_place)
    }

    fun numbersChanged() {
        val sazumi_mode = sazumi_state.sazumi_mode
        val sazumi_wanted = if (sazumi_state.sazumi_numbers) PanelMode.Bar else PanelMode.Voice
        if (sazumi_mode != sazumi_wanted && (sazumi_mode == PanelMode.Voice || sazumi_mode == PanelMode.Bar)) {
            change(sazumi_wanted)
        }
    }

    fun movePanelAway(): Boolean {
        val sazumi_place = placeAway(
            screenMap(),
            sazumi_width / sazumi_density,
            sazumi_height / sazumi_density,
            sazumi_settings.sazumi_panel_height,
            (sazumi_frame.sazumi_left + sazumi_frame.sazumi_right) / 2,
            (sazumi_frame.sazumi_top + sazumi_frame.sazumi_bottom) / 2
        ) ?: return false
        show(sazumi_state.sazumi_mode, sazumi_place)
        return true
    }

    private fun togglePanel() {
        val sazumi_mode = sazumi_state.sazumi_mode
        when {
            !sazumi_settings.sazumi_active -> NektaStore.update { it.copy(sazumi_active = true) }
            sazumi_mode == PanelMode.Hidden ||
                (sazumi_mode == PanelMode.Keys && mainMode() != PanelMode.Keys) -> openMain()
            else -> hidePanel()
        }
    }

    fun hidePanel() {
        val sazumi_place = sazumi_state.sazumi_placement ?: return
        val sazumi_tiny = sazumi_place.sazumi_area.sazumi_width < 300f && sazumi_place.sazumi_area.sazumi_height < 300f
        val sazumi_keys = sazumi_state.sazumi_mode != PanelMode.Keys && (sazumi_settings.sazumi_keys || sazumi_tiny)
        dropHold()
        show(if (sazumi_keys) PanelMode.Keys else PanelMode.Hidden, sazumi_place)
    }

    fun stopNekta() {
        vibrate(HapticFeedbackConstants.LONG_PRESS)
        NektaStore.update { it.copy(sazumi_active = false) }
    }

    private fun replaceCursor() {
        val sazumi_layer = sazumi_root ?: return
        sazumi_cursor?.let {
            it.release()
            sazumi_layer.removeView(it)
        }
        val sazumi_new = CursorView(this, listOf(0.75f, 1f, 1.4f)[sazumi_settings.sazumi_cursor])
        sazumi_layer.addView(sazumi_new, FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT)
        sazumi_new.visibility = if (sazumi_state.sazumi_mode == PanelMode.Pad) View.VISIBLE else View.GONE
        sazumi_cursor = sazumi_new
        dropHold()
        placeCursor()
    }

    private fun placeCursor() {
        val sazumi_view = sazumi_cursor ?: return
        sazumi_root?.getLocationOnScreen(sazumi_origin)
        sazumi_view.translationX = sazumi_x - sazumi_origin[0] - sazumi_view.sazumi_half
        sazumi_view.translationY = sazumi_y - sazumi_origin[1] - sazumi_view.sazumi_half
    }

    private fun freeArea(): Rect {
        val sazumi_panel = panelRect()
        return listOf(
            Rect(0, 0, sazumi_width, sazumi_panel.top),
            Rect(0, sazumi_panel.bottom, sazumi_width, sazumi_height),
            Rect(0, 0, sazumi_panel.left, sazumi_height),
            Rect(sazumi_panel.right, 0, sazumi_width, sazumi_height)
        ).maxBy { max(0, it.width()).toLong() * max(0, it.height()) }
    }

    private fun centerCursor() {
        val sazumi_free = freeArea()
        sazumi_x = sazumi_free.exactCenterX()
        sazumi_y = sazumi_free.exactCenterY()
    }

    fun moveCursor(sazumi_dx: Float, sazumi_dy: Float, sazumi_time: Long) {
        val sazumi_ms = sazumi_time.coerceAtLeast(1)
        val sazumi_speed = hypot(sazumi_dx, sazumi_dy) / sazumi_density / sazumi_ms
        val sazumi_gain = cursorGain(sazumi_speed) * listOf(0.7f, 1.1f, 1.7f)[sazumi_settings.sazumi_speed]
        val sazumi_to_x = (sazumi_x + sazumi_dx * sazumi_gain).coerceIn(0f, sazumi_width - 1f)
        val sazumi_to_y = (sazumi_y + sazumi_dy * sazumi_gain).coerceIn(0f, sazumi_height - 1f)
        val sazumi_panel = panelRect()
        fun inside(sazumi_at_x: Float, sazumi_at_y: Float) =
            sazumi_at_x >= sazumi_panel.left && sazumi_at_x <= sazumi_panel.right &&
                sazumi_at_y >= sazumi_panel.top && sazumi_at_y <= sazumi_panel.bottom

        var sazumi_new_x = sazumi_to_x
        var sazumi_new_y = sazumi_to_y
        if (inside(sazumi_to_x, sazumi_to_y)) {
            if (!inside(sazumi_to_x, sazumi_y)) sazumi_new_y = sazumi_y
            else {
                sazumi_new_x = sazumi_x
                if (inside(sazumi_x, sazumi_to_y)) sazumi_new_y = sazumi_y
            }
            sazumi_push += hypot(sazumi_to_x - sazumi_new_x, sazumi_to_y - sazumi_new_y)
            if (sazumi_push > 72 * sazumi_density) {
                sazumi_push = 0f
                movePanel(sazumi_to_x, sazumi_to_y)
            }
        }
        sazumi_x = sazumi_new_x
        sazumi_y = sazumi_new_y
        placeCursor()
        sazumi_held?.let {
            sazumi_state.sazumi_hint =
                if (heldFar(it)) "Tap here to drop, or press Tap" else "Slide to drag, or press Tap"
        }
    }

    fun endMove() {
        sazumi_push = 0f
    }

    private fun movePanel(sazumi_to_x: Float, sazumi_to_y: Float) {
        val sazumi_place = placeAway(
            screenMap(),
            sazumi_width / sazumi_density,
            sazumi_height / sazumi_density,
            sazumi_settings.sazumi_panel_height,
            sazumi_to_x / sazumi_density,
            sazumi_to_y / sazumi_density
        )
        if (sazumi_place == null) sazumi_state.sazumi_hint = "No other place works. Hide the panel to see behind it"
        else show(PanelMode.Pad, sazumi_place)
    }

    private fun heldFar(sazumi_from: Pair<Float, Float>) =
        hypot(sazumi_x - sazumi_from.first, sazumi_y - sazumi_from.second) > 12 * sazumi_density

    private fun dropHold() {
        if (sazumi_held != null) sazumi_state.sazumi_hint = sazumi_pad_hint
        sazumi_held = null
        sazumi_cursor?.release()
    }

    fun tapPad() {
        val sazumi_from = sazumi_held
        if (sazumi_from == null || !heldFar(sazumi_from)) {
            tap()
            return
        }
        dropHold()
        sazumi_cursor?.tap()
        vibrate(HapticFeedbackConstants.VIRTUAL_KEY)
        sazumi_state.sazumi_hint = "Dropped"
        sazumi_gestures.drag(sazumi_from.first, sazumi_from.second, sazumi_x, sazumi_y)
    }

    fun tap() {
        dropHold()
        sazumi_cursor?.tap()
        vibrate(HapticFeedbackConstants.VIRTUAL_KEY)
        sazumi_state.sazumi_hint = "Tapped"
        sazumi_gestures.tap(sazumi_x, sazumi_y)
    }

    fun hold() {
        dropHold()
        val sazumi_from = sazumi_x to sazumi_y
        sazumi_cursor?.hold(700)
        sazumi_state.sazumi_hint = "Holding"
        sazumi_gestures.press(sazumi_from.first, sazumi_from.second, 700) {
            vibrate(HapticFeedbackConstants.LONG_PRESS)
            sazumi_held = sazumi_from
            sazumi_state.sazumi_hint = "Slide to drag, or press Tap"
        }
    }

    fun tapAt(sazumi_at_x: Float, sazumi_at_y: Float): Boolean {
        if (panelRect().contains(sazumi_at_x.toInt(), sazumi_at_y.toInt())) return false
        sazumi_gestures.tap(sazumi_at_x, sazumi_at_y)
        return true
    }

    fun holdAt(sazumi_at_x: Float, sazumi_at_y: Float): Boolean {
        if (panelRect().contains(sazumi_at_x.toInt(), sazumi_at_y.toInt())) return false
        sazumi_gestures.press(sazumi_at_x, sazumi_at_y, 700) {}
        return true
    }

    fun scrollBy(sazumi_dx: Float, sazumi_dy: Float) {
        val sazumi_free = freeArea()
        val sazumi_inside = sazumi_free.contains(sazumi_x.toInt(), sazumi_y.toInt())
        val sazumi_from_x = if (sazumi_inside) sazumi_x else sazumi_free.exactCenterX()
        val sazumi_from_y = if (sazumi_inside) sazumi_y else sazumi_free.exactCenterY()
        if (abs(sazumi_dy) >= abs(sazumi_dx)) {
            val sazumi_line = slide(sazumi_from_y, sazumi_dy * 2.5f, sazumi_free.top, sazumi_free.bottom)
            sazumi_gestures.swipe(sazumi_from_x, sazumi_line.first, sazumi_from_x, sazumi_line.second)
        } else {
            val sazumi_line = slide(sazumi_from_x, sazumi_dx * 2.5f, sazumi_free.left, sazumi_free.right)
            sazumi_gestures.swipe(sazumi_line.first, sazumi_from_y, sazumi_line.second, sazumi_from_y)
        }
    }

    private fun slide(sazumi_start: Float, sazumi_move: Float, sazumi_from: Int, sazumi_to: Int): Pair<Float, Float> {
        val sazumi_edge = (sazumi_to - sazumi_from) * 0.12f
        val sazumi_low = sazumi_from + sazumi_edge
        val sazumi_high = max(sazumi_low, sazumi_to - sazumi_edge)
        val sazumi_end = (sazumi_start + sazumi_move).coerceIn(sazumi_low, sazumi_high)
        return (sazumi_end - sazumi_move).coerceIn(sazumi_low, sazumi_high) to sazumi_end
    }

    fun scrollScreen(sazumi_direction: Direction) {
        val sazumi_free = freeArea()
        val sazumi_mid_x = sazumi_free.exactCenterX()
        val sazumi_mid_y = sazumi_free.exactCenterY()
        val sazumi_half_x = sazumi_free.width() * 0.3f
        val sazumi_half_y = sazumi_free.height() * 0.3f
        when (sazumi_direction) {
            Direction.Down -> sazumi_gestures.swipe(sazumi_mid_x, sazumi_mid_y + sazumi_half_y, sazumi_mid_x, sazumi_mid_y - sazumi_half_y)
            Direction.Up -> sazumi_gestures.swipe(sazumi_mid_x, sazumi_mid_y - sazumi_half_y, sazumi_mid_x, sazumi_mid_y + sazumi_half_y)
            Direction.Right -> sazumi_gestures.swipe(sazumi_mid_x + sazumi_half_x, sazumi_mid_y, sazumi_mid_x - sazumi_half_x, sazumi_mid_y)
            Direction.Left -> sazumi_gestures.swipe(sazumi_mid_x - sazumi_half_x, sazumi_mid_y, sazumi_mid_x + sazumi_half_x, sazumi_mid_y)
        }
    }

    suspend fun takeScreenshot(): Boolean {
        val sazumi_views = listOfNotNull(sazumi_root, sazumi_panel_view) + sazumi_blockers
        sazumi_views.forEach { it.alpha = 0f }
        try {
            delay(250)
            val sazumi_done = performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            if (sazumi_done) delay(1200)
            return sazumi_done
        } finally {
            sazumi_views.forEach { it.alpha = 1f }
        }
    }

    fun navigate(sazumi_action: Int) {
        vibrate(HapticFeedbackConstants.VIRTUAL_KEY)
        dropHold()
        performGlobalAction(sazumi_action)
    }

    private fun vibrate(sazumi_kind: Int) {
        if (sazumi_settings.sazumi_vibrate) sazumi_panel_view?.performHapticFeedback(sazumi_kind)
    }

    fun watchScreen(sazumi_on: Boolean) {
        serviceInfo = (serviceInfo ?: return).apply {
            eventTypes = if (sazumi_on) {
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                    AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                    AccessibilityEvent.TYPE_WINDOWS_CHANGED or
                    AccessibilityEvent.TYPE_VIEW_SCROLLED
            } else {
                0
            }
        }
    }

    fun showLabels(sazumi_items: List<ScreenItem>, sazumi_floating: List<Rect>, sazumi_animated: Boolean): List<ScreenItem> {
        val sazumi_view = sazumi_numbers ?: return emptyList()
        if (sazumi_items.isEmpty()) {
            sazumi_view.clear()
            return emptyList()
        }
        return sazumi_view.show(sazumi_items, sazumi_floating + panelRect(), sazumi_animated)
    }

    private fun buildBlockers(sazumi_place: Placement) {
        clearBlockers()
        val sazumi_map = screenMap() ?: return
        if (!sazumi_settings.sazumi_block) return
        val sazumi_across = sazumi_density / sazumi_width
        val sazumi_down = sazumi_density / sazumi_height
        val sazumi_keep = listOf(
            sazumi_place.sazumi_area.scaled(sazumi_across, sazumi_down),
            sazumi_frame.scaled(sazumi_across, sazumi_down)
        )
        brokenAreas(sazumi_map, sazumi_keep)
            .sortedByDescending { it.sazumi_width * it.sazumi_height }
            .take(16)
            .forEach { sazumi_area ->
                val sazumi_box = sazumi_area.scaled(sazumi_width.toFloat(), sazumi_height.toFloat())
                val sazumi_params = overlayParams(
                    sazumi_box.sazumi_width.roundToInt(), sazumi_box.sazumi_height.roundToInt(), true
                )
                sazumi_params.x = sazumi_box.sazumi_left.roundToInt()
                sazumi_params.y = sazumi_box.sazumi_top.roundToInt()
                val sazumi_view = View(this)
                sazumi_view.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                sazumi_windows.addView(sazumi_view, sazumi_params)
                sazumi_blockers += sazumi_view
            }
    }

    private fun clearBlockers() {
        sazumi_blockers.forEach { sazumi_windows.removeViewImmediate(it) }
        sazumi_blockers.clear()
    }

    private fun touchBlockers(sazumi_on: Boolean) {
        sazumi_blockers.forEach {
            val sazumi_params = it.layoutParams as WindowManager.LayoutParams
            sazumi_params.flags = if (sazumi_on) {
                sazumi_params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            } else {
                sazumi_params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            }
            sazumi_windows.updateViewLayout(it, sazumi_params)
        }
    }

    private fun openBlockers(sazumi_then: () -> Unit) {
        if (sazumi_blockers.isEmpty()) {
            sazumi_then()
            return
        }
        touchBlockers(false)
        sazumi_scope.launch {
            delay(60)
            sazumi_then()
        }
    }
}
