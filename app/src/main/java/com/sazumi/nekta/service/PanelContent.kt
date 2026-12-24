package com.sazumi.nekta.service

import android.accessibilityservice.AccessibilityService
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.sazumi.nekta.data.PadSide
import com.sazumi.nekta.data.Placement
import com.sazumi.nekta.ui.FilledButton
import com.sazumi.nekta.ui.IconView
import com.sazumi.nekta.ui.LineIcon
import com.sazumi.nekta.ui.NektaIcons
import com.sazumi.nekta.ui.PawIcon
import com.sazumi.nekta.ui.VoiceCat
import com.sazumi.nekta.ui.bodyStyle
import com.sazumi.nekta.ui.pressable
import com.sazumi.nekta.ui.sazumi_coral
import com.sazumi.nekta.ui.sazumi_cream
import com.sazumi.nekta.ui.sazumi_ease
import com.sazumi.nekta.ui.sazumi_ink
import com.sazumi.nekta.ui.sazumi_muted
import com.sazumi.nekta.ui.sazumi_panel
import com.sazumi.nekta.ui.sazumi_sky
import com.sazumi.nekta.ui.sazumi_track
import com.sazumi.nekta.ui.titleStyle
import com.sazumi.nekta.voice.Direction
import kotlin.math.max

@Composable
fun PanelContent(sazumi_service: NektaService) {
    val sazumi_state = sazumi_service.sazumi_state
    val sazumi_place = sazumi_state.sazumi_placement ?: return
    val sazumi_open = sazumi_state.sazumi_open
    val sazumi_shown = remember { Animatable(0f) }
    LaunchedEffect(sazumi_open) {
        sazumi_shown.animateTo(
            if (sazumi_open) 1f else 0f,
            tween(if (sazumi_open) 200 else 120, easing = sazumi_ease)
        )
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val sazumi_hidden = 1f - sazumi_shown.value
                when (sazumi_place.sazumi_edge) {
                    PadSide.Top -> translationY = -sazumi_hidden * size.height
                    PadSide.Left -> translationX = -sazumi_hidden * size.width
                    PadSide.Right -> translationX = sazumi_hidden * size.width
                    else -> translationY = sazumi_hidden * size.height
                }
                alpha = if (sazumi_shown.value == 0f) 0f else 1f
            }
    ) {
        when (sazumi_state.sazumi_mode) {
            PanelMode.Pad -> PadPanel(sazumi_service, sazumi_place)
            PanelMode.Voice -> VoicePanel(sazumi_service, sazumi_place)
            PanelMode.Bar -> BarPanel(sazumi_service, sazumi_place)
            PanelMode.Keys -> KeysPanel(sazumi_service)
            PanelMode.Small -> SmallPanel(sazumi_service)
            PanelMode.Hidden -> Unit
        }
    }
}

private fun panelShape(sazumi_edge: PadSide) = when (sazumi_edge) {
    PadSide.Top -> RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp)
    PadSide.Left -> RoundedCornerShape(topEnd = 34.dp, bottomEnd = 34.dp)
    PadSide.Right -> RoundedCornerShape(topStart = 34.dp, bottomStart = 34.dp)
    else -> RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)
}

@Composable
private fun safeSpace(
    sazumi_state: PanelState,
    sazumi_place: Placement,
    sazumi_side: Float,
    sazumi_top: Float,
    sazumi_bottom: Float
): PaddingValues {
    val sazumi_area = sazumi_place.sazumi_area
    val sazumi_safe = sazumi_state.sazumi_safe
    return PaddingValues(
        start = (sazumi_side + if (sazumi_area.sazumi_left < 1f) sazumi_safe.sazumi_left else 0f).dp,
        top = (sazumi_top + if (sazumi_area.sazumi_top < 1f) sazumi_safe.sazumi_top else 0f).dp,
        end = (sazumi_side + if (sazumi_place.sazumi_edge == PadSide.Right) sazumi_safe.sazumi_right else 0f).dp,
        bottom = max(
            sazumi_bottom,
            if (sazumi_place.sazumi_edge != PadSide.Top) sazumi_safe.sazumi_bottom else 0f
        ).dp
    )
}

@Composable
private fun PadPanel(sazumi_service: NektaService, sazumi_place: Placement) {
    val sazumi_state = sazumi_service.sazumi_state
    val sazumi_area = sazumi_place.sazumi_area
    val sazumi_short = sazumi_area.sazumi_height < 300f
    val sazumi_thin = sazumi_area.sazumi_width < 300f
    val sazumi_base = Modifier
        .fillMaxSize()
        .background(sazumi_ink, panelShape(sazumi_place.sazumi_edge))
    when {
        !sazumi_place.sazumi_compact -> Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = sazumi_base.padding(safeSpace(sazumi_state, sazumi_place, 14f, 14f, 18f))
        ) {
            Pad(sazumi_service, sazumi_place, 26.dp, Modifier.weight(1f).fillMaxWidth())
            PressRow(sazumi_service, 64.dp, 24.dp, 10.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NavButtons(sazumi_service, Modifier.weight(1f).heightIn(min = 52.dp))
            }
        }
        sazumi_short && !sazumi_thin -> Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = sazumi_base.padding(safeSpace(sazumi_state, sazumi_place, 10f, 10f, 10f))
        ) {
            Pad(sazumi_service, sazumi_place, 22.dp, Modifier.weight(1f).fillMaxHeight())
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
                modifier = Modifier
                    .width(164.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
            ) {
                PressRow(sazumi_service, 48.dp, 18.dp, 8.dp)
                SmallNav(sazumi_service)
            }
        }
        else -> Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = sazumi_base.padding(safeSpace(sazumi_state, sazumi_place, 8f, 8f, 8f))
        ) {
            Pad(sazumi_service, sazumi_place, 22.dp, Modifier.weight(1f).fillMaxWidth())
            if (sazumi_short) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PanelButton("Tap", Modifier.weight(1f), sazumi_coral, 48.dp, 18.dp) { sazumi_service.tap() }
                    HideButton(sazumi_service, Modifier.size(48.dp))
                }
            } else {
                PressRow(sazumi_service, 48.dp, 18.dp, 8.dp)
                SmallNav(sazumi_service)
            }
        }
    }
}

@Composable
private fun PanelButton(
    sazumi_label: String,
    sazumi_modifier: Modifier,
    sazumi_fill: Color,
    sazumi_height: Dp,
    sazumi_radius: Dp,
    sazumi_on_click: () -> Unit
) = FilledButton(
    sazumi_label,
    sazumi_modifier,
    sazumi_fill = sazumi_fill,
    sazumi_height = sazumi_height,
    sazumi_radius = sazumi_radius,
    sazumi_side = 6.dp,
    sazumi_on_click = sazumi_on_click
)

@Composable
private fun PressRow(sazumi_service: NektaService, sazumi_height: Dp, sazumi_radius: Dp, sazumi_gap: Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(sazumi_gap)) {
        PanelButton("Tap", Modifier.weight(1f), sazumi_coral, sazumi_height, sazumi_radius) { sazumi_service.tap() }
        PanelButton("Hold", Modifier.weight(1f), sazumi_cream, sazumi_height, sazumi_radius) { sazumi_service.hold() }
    }
}

@Composable
private fun SmallNav(sazumi_service: NektaService) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NavButtons(sazumi_service, Modifier.size(48.dp))
    }
}

@Composable
private fun NavButton(
    sazumi_icon: LineIcon,
    sazumi_label: String,
    sazumi_modifier: Modifier,
    sazumi_fill: Color = sazumi_panel,
    sazumi_color: Color = sazumi_cream,
    sazumi_on_long: (() -> Unit)? = null,
    sazumi_on_click: () -> Unit
) {
    val sazumi_shape = RoundedCornerShape(20.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .pressable(
                sazumi_shape,
                sazumi_label,
                if (sazumi_on_long != null) "Stop Nekta" else null,
                sazumi_on_long,
                sazumi_on_click
            )
            .then(sazumi_modifier)
            .background(sazumi_fill, sazumi_shape)
    ) {
        IconView(sazumi_icon, sazumi_color)
    }
}

@Composable
private fun NavButtons(sazumi_service: NektaService, sazumi_modifier: Modifier) {
    NavButton(NektaIcons.sazumi_back, "Back", sazumi_modifier) {
        sazumi_service.navigate(AccessibilityService.GLOBAL_ACTION_BACK)
    }
    NavButton(NektaIcons.sazumi_home, "Home", sazumi_modifier) {
        sazumi_service.navigate(AccessibilityService.GLOBAL_ACTION_HOME)
    }
    NavButton(NektaIcons.sazumi_recent, "Recent apps", sazumi_modifier) {
        sazumi_service.navigate(AccessibilityService.GLOBAL_ACTION_RECENTS)
    }
    if (sazumi_service.sazumi_state.sazumi_settings.sazumi_voice) {
        NavButton(NektaIcons.sazumi_mic_bold, "Voice", sazumi_modifier, sazumi_sky, sazumi_ink) {
            sazumi_service.openVoice()
        }
    }
    HideButton(sazumi_service, sazumi_modifier)
}

@Composable
private fun HideButton(sazumi_service: NektaService, sazumi_modifier: Modifier) {
    val sazumi_state = sazumi_service.sazumi_state
    val sazumi_settings = sazumi_state.sazumi_settings
    val sazumi_up = sazumi_state.sazumi_mode == PanelMode.Keys && (sazumi_settings.sazumi_pad || sazumi_settings.sazumi_voice)
    NavButton(
        if (sazumi_up) NektaIcons.sazumi_up else NektaIcons.sazumi_down,
        when {
            sazumi_up -> "Show panel"
            sazumi_state.sazumi_mode == PanelMode.Keys -> "Hide buttons"
            sazumi_state.sazumi_mode == PanelMode.Bar -> "Hide panel"
            else -> "Hide touchpad"
        },
        sazumi_modifier,
        sazumi_on_long = { sazumi_service.stopNekta() }
    ) {
        if (sazumi_up) sazumi_service.openMain() else sazumi_service.hidePanel()
    }
}

private enum class ScrollBar { None, Side, Bottom }

@Composable
private fun Pad(sazumi_service: NektaService, sazumi_place: Placement, sazumi_radius: Dp, sazumi_modifier: Modifier) {
    var sazumi_active by remember { mutableStateOf(ScrollBar.None) }
    var sazumi_shift by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(sazumi_modifier) {
        val sazumi_bar = min(40.dp, min(maxWidth, maxHeight) * 0.22f)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxSize()
                .systemGestureExclusion()
                .pointerInput(sazumi_place, sazumi_bar) {
                    val sazumi_strip = (sazumi_bar + 3.dp).toPx()
                    val sazumi_slop = 5.dp.toPx()
                    sazumi_active = ScrollBar.None
                    sazumi_shift = 0f
                    awaitEachGesture {
                        val sazumi_down = awaitFirstDown()
                        sazumi_down.consume()
                        val sazumi_start = sazumi_down.position
                        val sazumi_picked = when {
                            sazumi_start.x > size.width - sazumi_strip -> ScrollBar.Side
                            sazumi_start.y > size.height - sazumi_strip -> ScrollBar.Bottom
                            else -> ScrollBar.None
                        }
                        sazumi_active = sazumi_picked
                        var sazumi_many = false
                        var sazumi_scroll = Offset.Zero
                        var sazumi_moved = 0f
                        var sazumi_moving = false
                        var sazumi_end = sazumi_down.uptimeMillis
                        while (true) {
                            val sazumi_event = awaitPointerEvent()
                            val sazumi_fingers = sazumi_event.changes.filter { it.pressed && it.previousPressed }
                            sazumi_event.changes.forEach { sazumi_end = max(sazumi_end, it.uptimeMillis) }
                            if (sazumi_event.changes.count { it.pressed } > 1) sazumi_many = true
                            if (sazumi_fingers.isNotEmpty()) {
                                var sazumi_step = Offset.Zero
                                sazumi_fingers.forEach { sazumi_step += it.positionChange() }
                                sazumi_step /= sazumi_fingers.size.toFloat()
                                sazumi_moved += sazumi_step.getDistance()
                                if (sazumi_many || sazumi_picked != ScrollBar.None) {
                                    sazumi_scroll += when (sazumi_picked) {
                                        ScrollBar.Side -> Offset(0f, sazumi_step.y)
                                        ScrollBar.Bottom -> Offset(sazumi_step.x, 0f)
                                        ScrollBar.None -> sazumi_step
                                    }
                                    sazumi_shift = sazumi_scroll.x + sazumi_scroll.y
                                } else {
                                    if (sazumi_moved > sazumi_slop || sazumi_end - sazumi_down.uptimeMillis > 250) {
                                        sazumi_moving = true
                                    }
                                    if (sazumi_moving && sazumi_step != Offset.Zero) {
                                        val sazumi_finger = sazumi_fingers.first()
                                        sazumi_service.moveCursor(
                                            sazumi_step.x,
                                            sazumi_step.y,
                                            sazumi_finger.uptimeMillis - sazumi_finger.previousUptimeMillis
                                        )
                                    }
                                }
                            }
                            sazumi_event.changes.forEach { it.consume() }
                            if (sazumi_event.changes.none { it.pressed }) break
                        }
                        sazumi_service.endMove()
                        sazumi_active = ScrollBar.None
                        sazumi_shift = 0f
                        val sazumi_quick = sazumi_end - sazumi_down.uptimeMillis <= 250
                        if (sazumi_many || sazumi_picked != ScrollBar.None) {
                            if (sazumi_scroll.getDistance() > sazumi_slop * 2) {
                                sazumi_service.scrollBy(sazumi_scroll.x, sazumi_scroll.y)
                            } else if (!sazumi_many && sazumi_quick) {
                                sazumi_service.scrollScreen(
                                    if (sazumi_picked == ScrollBar.Side) {
                                        if (sazumi_start.y < size.height / 2f) Direction.Up else Direction.Down
                                    } else {
                                        if (sazumi_start.x < (size.width - sazumi_strip) / 2f) Direction.Left else Direction.Right
                                    }
                                )
                            }
                        } else if (!sazumi_moving && sazumi_quick) {
                            sazumi_service.tapPad()
                        }
                    }
                }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(sazumi_panel, RoundedCornerShape(sazumi_radius))
                        .semantics { contentDescription = "Touchpad" }
                ) {
                    Text(
                        text = sazumi_service.sazumi_state.sazumi_hint,
                        style = bodyStyle(16, FontWeight.Normal, 1.35f),
                        color = sazumi_muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
                ScrollStrip(
                    false, sazumi_active == ScrollBar.Bottom, { sazumi_shift },
                    Modifier.fillMaxWidth().height(sazumi_bar)
                )
            }
            ScrollStrip(
                true, sazumi_active == ScrollBar.Side, { sazumi_shift },
                Modifier.width(sazumi_bar).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun ScrollStrip(sazumi_tall: Boolean, sazumi_on: Boolean, sazumi_shift: () -> Float, sazumi_modifier: Modifier) {
    val sazumi_fill = animateColorAsState(if (sazumi_on) sazumi_coral else sazumi_track, tween(140), label = "strip")
    val sazumi_color = if (sazumi_on) sazumi_ink else sazumi_cream
    Box(
        sazumi_modifier
            .background(sazumi_fill.value, RoundedCornerShape(20.dp))
            .semantics { contentDescription = if (sazumi_tall) "Scroll up or down" else "Scroll left or right" }
            .padding(if (sazumi_tall) PaddingValues(vertical = 8.dp) else PaddingValues(horizontal = 8.dp))
    ) {
        Box(Modifier.align(if (sazumi_tall) Alignment.TopCenter else Alignment.CenterStart)) {
            IconView(if (sazumi_tall) NektaIcons.sazumi_up else NektaIcons.sazumi_back, sazumi_color, 20.dp)
        }
        Box(
            Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    val sazumi_limit = 14.dp.toPx()
                    val sazumi_move = if (sazumi_on) (sazumi_shift() * 0.4f).coerceIn(-sazumi_limit, sazumi_limit) else 0f
                    if (sazumi_tall) translationY = sazumi_move else translationX = sazumi_move
                }
                .size(if (sazumi_tall) 5.dp else 32.dp, if (sazumi_tall) 32.dp else 5.dp)
                .background(sazumi_color, RoundedCornerShape(3.dp))
        )
        Box(Modifier.align(if (sazumi_tall) Alignment.BottomCenter else Alignment.CenterEnd)) {
            IconView(if (sazumi_tall) NektaIcons.sazumi_down else NektaIcons.sazumi_next, sazumi_color, 20.dp)
        }
    }
}

@Composable
private fun VoicePanel(sazumi_service: NektaService, sazumi_place: Placement) {
    val sazumi_state = sazumi_service.sazumi_state
    val sazumi_settings = sazumi_state.sazumi_settings
    val sazumi_thin = sazumi_place.sazumi_area.sazumi_width < 300f
    val sazumi_side = if (sazumi_thin) 10f else 20f
    Column(
        Modifier
            .fillMaxSize()
            .background(sazumi_ink, panelShape(sazumi_place.sazumi_edge))
            .padding(safeSpace(sazumi_state, sazumi_place, 0f, 0f, if (sazumi_thin) 10f else 20f))
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Box(Modifier.fillMaxWidth()) {
                if (!sazumi_thin) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .wrapContentSize(Alignment.TopEnd, unbounded = true)
                    ) {
                        VoiceCat({ sazumi_state.sazumi_level }, Modifier.offset(x = (-12).dp, y = 8.dp))
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .padding(
                            start = sazumi_side.dp,
                            top = if (sazumi_thin) 14.dp else 24.dp,
                            end = if (sazumi_thin) sazumi_side.dp else 138.dp
                        )
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Text(sazumi_state.sazumi_status, style = bodyStyle(15, FontWeight.Normal, 1.35f), color = sazumi_muted)
                    Text(sazumi_state.sazumi_heard, style = titleStyle(if (sazumi_thin) 24 else 32, 1.08f, -0.02f))
                }
            }
            Chips(sazumi_service, sazumi_side)
        }
        Actions(sazumi_service, sazumi_settings.sazumi_pad, sazumi_thin, sazumi_side)
    }
}

@Composable
private fun Chips(sazumi_service: NektaService, sazumi_side: Float) {
    val sazumi_commands = if (sazumi_service.sazumi_state.sazumi_settings.sazumi_english) {
        listOf(
            "Show numbers", "Scroll down", "Scroll up", "Back", "Home", "Notifications", "Flashlight on", "Screenshot", "Help"
        )
    } else {
        listOf(
            "Tampilkan nomor", "Geser ke bawah", "Geser ke atas", "Kembali", "Beranda", "Notifikasi",
            "Nyalakan senter", "Tangkapan layar", "Bantuan"
        )
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(start = sazumi_side.dp, top = 4.dp, end = sazumi_side.dp)
    ) {
        sazumi_commands.forEachIndexed { sazumi_index, sazumi_text ->
            FilledButton(
                sazumi_text,
                sazumi_fill = if (sazumi_index == 0) sazumi_cream else sazumi_panel,
                sazumi_color = if (sazumi_index == 0) sazumi_ink else sazumi_cream,
                sazumi_height = 48.dp,
                sazumi_radius = 24.dp,
                sazumi_font = 16,
                sazumi_side = 18.dp
            ) {
                sazumi_service.sazumi_voice.cancel()
                sazumi_service.sazumi_voice.run(listOf(sazumi_text))
            }
        }
    }
}

@Composable
private fun BarPanel(sazumi_service: NektaService, sazumi_place: Placement) {
    val sazumi_state = sazumi_service.sazumi_state
    val sazumi_shape = RoundedCornerShape(28.dp)
    if (sazumi_place.sazumi_area.sazumi_width < sazumi_bar_width) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            modifier = Modifier
                .fillMaxSize()
                .background(sazumi_ink, sazumi_shape)
                .padding(10.dp)
        ) { BarButtons(sazumi_service, 52.dp) }
        return
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .background(sazumi_ink, sazumi_shape)
            .padding(start = 16.dp, end = 10.dp)
    ) {
        Column(
            Modifier
                .weight(1f)
                .semantics { liveRegion = LiveRegionMode.Polite }
        ) {
            Text(
                sazumi_state.sazumi_heard,
                style = bodyStyle(15, FontWeight.SemiBold, 1.25f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                sazumi_state.sazumi_status,
                style = bodyStyle(12, FontWeight.Normal, 1.25f),
                color = sazumi_muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        BarButtons(sazumi_service, 48.dp)
    }
}

@Composable
private fun BarButtons(sazumi_service: NektaService, sazumi_size: Dp) {
    val sazumi_state = sazumi_service.sazumi_state
    val sazumi_modifier = Modifier.size(sazumi_size)
    NavButton(
        NektaIcons.sazumi_mic_bold,
        if (sazumi_state.sazumi_listening) "Listening" else "Speak",
        sazumi_modifier,
        if (sazumi_state.sazumi_listening) sazumi_coral else sazumi_sky,
        sazumi_ink
    ) { sazumi_service.sazumi_voice.speak() }
    NavButton(NektaIcons.sazumi_numbers_off, "Hide numbers", sazumi_modifier) {
        sazumi_service.sazumi_voice.cancel()
        sazumi_service.sazumi_voice.run(listOf("Hide numbers"))
    }
    NavButton(NektaIcons.sazumi_move, "Move panel", sazumi_modifier) { sazumi_service.movePanelAway() }
    HideButton(sazumi_service, sazumi_modifier)
}

@Composable
private fun Actions(sazumi_service: NektaService, sazumi_pad_on: Boolean, sazumi_thin: Boolean, sazumi_side: Float) {
    val sazumi_listening = sazumi_service.sazumi_state.sazumi_listening
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(start = sazumi_side.dp, top = 14.dp, end = sazumi_side.dp)
    ) {
        val sazumi_height = if (sazumi_thin) 48.dp else 64.dp
        FilledButton(
            if (sazumi_pad_on) "Touchpad" else "Hide",
            sazumi_fill = sazumi_panel,
            sazumi_color = sazumi_cream,
            sazumi_height = sazumi_height,
            sazumi_font = 17
        ) {
            if (sazumi_pad_on) sazumi_service.openPad() else sazumi_service.hidePanel()
        }
        FilledButton(
            if (sazumi_listening) "Listening" else "Speak",
            Modifier.weight(1f),
            sazumi_fill = if (sazumi_listening) sazumi_coral else sazumi_sky,
            sazumi_height = sazumi_height,
            sazumi_side = 12.dp,
            sazumi_icon = NektaIcons.sazumi_mic_bold
        ) {
            sazumi_service.sazumi_voice.speak()
        }
    }
}

@Composable
private fun KeysPanel(sazumi_service: NektaService) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        modifier = Modifier
            .fillMaxSize()
            .background(sazumi_ink, RoundedCornerShape(28.dp))
            .padding(10.dp)
    ) {
        NavButtons(sazumi_service, Modifier.size(52.dp))
    }
}

@Composable
private fun SmallPanel(sazumi_service: NektaService) {
    val sazumi_shape = RoundedCornerShape(28.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .pressable(
                sazumi_shape,
                "Show Nekta",
                "Stop Nekta",
                { sazumi_service.stopNekta() }
            ) { sazumi_service.openMain() }
            .background(sazumi_ink, sazumi_shape)
    ) {
        PawIcon()
    }
}
