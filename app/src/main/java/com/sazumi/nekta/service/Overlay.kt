package com.sazumi.nekta.service

import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.sazumi.nekta.data.Area
import com.sazumi.nekta.data.NektaSettings
import com.sazumi.nekta.data.Placement
import com.sazumi.nekta.voice.Command

enum class PanelMode { Pad, Voice, Keys, Small }

const val sazumi_pad_hint = "Slide here to move the cursor"

class PanelState {
    var sazumi_mode by mutableStateOf(PanelMode.Pad)
    var sazumi_open by mutableStateOf(false)
    var sazumi_placement by mutableStateOf<Placement?>(null)
    var sazumi_safe by mutableStateOf(Area(0f, 0f, 0f, 0f))
    var sazumi_settings by mutableStateOf(NektaSettings())
    var sazumi_hint by mutableStateOf(sazumi_pad_hint)
    var sazumi_status by mutableStateOf("Press Speak")
    var sazumi_heard by mutableStateOf("Say a command")
    var sazumi_picked by mutableStateOf<Command?>(null)
    var sazumi_listening by mutableStateOf(false)
    var sazumi_level by mutableFloatStateOf(0f)

    fun resetVoice() {
        sazumi_status = "Press Speak"
        sazumi_heard = "Say a command"
        sazumi_picked = null
        sazumi_listening = false
        sazumi_level = 0f
    }
}

class OverlayOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val sazumi_lifecycle = LifecycleRegistry(this)
    private val sazumi_saved = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = sazumi_lifecycle
    override val viewModelStore = ViewModelStore()
    override val savedStateRegistry: SavedStateRegistry get() = sazumi_saved.savedStateRegistry

    fun attach(sazumi_view: View) {
        sazumi_saved.performAttach()
        sazumi_saved.performRestore(null)
        sazumi_view.setViewTreeLifecycleOwner(this)
        sazumi_view.setViewTreeViewModelStoreOwner(this)
        sazumi_view.setViewTreeSavedStateRegistryOwner(this)
        sazumi_lifecycle.currentState = Lifecycle.State.RESUMED
    }

    fun awake(sazumi_on: Boolean) {
        sazumi_lifecycle.currentState = if (sazumi_on) Lifecycle.State.RESUMED else Lifecycle.State.CREATED
    }

    fun close() {
        sazumi_lifecycle.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}

fun overlayParams(sazumi_width: Int, sazumi_height: Int, sazumi_touchable: Boolean) = WindowManager.LayoutParams(
    sazumi_width,
    sazumi_height,
    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
        WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or
        if (sazumi_touchable) 0 else WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
    PixelFormat.TRANSLUCENT
).apply {
    gravity = Gravity.TOP or Gravity.LEFT
    if (Build.VERSION.SDK_INT >= 30) {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        fitInsetsTypes = 0
    } else if (Build.VERSION.SDK_INT >= 28) {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
}
