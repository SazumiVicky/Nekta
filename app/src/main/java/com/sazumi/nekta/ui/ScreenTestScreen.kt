package com.sazumi.nekta.ui

import android.os.SystemClock
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sazumi.nekta.data.NektaStore
import com.sazumi.nekta.data.ScreenMap
import com.sazumi.nekta.data.gridSize
import com.sazumi.nekta.service.NektaService
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ScreenTestScreen(sazumi_on_done: () -> Unit) {
    val sazumi_view = LocalView.current
    val sazumi_activity = LocalActivity.current
    LifecycleResumeEffect(Unit) {
        NektaService.sazumi_current.value?.pause(true)
        val sazumi_bars = sazumi_activity?.window?.let { WindowCompat.getInsetsController(it, sazumi_view) }
        sazumi_bars?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        sazumi_bars?.hide(WindowInsetsCompat.Type.systemBars())
        onPauseOrDispose {
            sazumi_bars?.show(WindowInsetsCompat.Type.systemBars())
            NektaService.sazumi_current.value?.pause(false)
        }
    }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(sazumi_ink)
            .systemGestureExclusion()
    ) {
        val sazumi_grid = gridSize(maxWidth.value, maxHeight.value)
        val sazumi_columns = sazumi_grid.first
        val sazumi_rows = sazumi_grid.second
        val sazumi_cells = remember(sazumi_columns, sazumi_rows) {
            mutableStateListOf<Boolean>().apply { repeat(sazumi_columns * sazumi_rows) { add(false) } }
        }
        val sazumi_beside = maxWidth > maxHeight
        val sazumi_panel_width = if (sazumi_beside) min(420.dp, maxWidth * 0.48f - 24.dp) else min(560.dp, maxWidth - 24.dp)
        val sazumi_panel_height = if (sazumi_beside) maxHeight - 24.dp else maxHeight * 0.46f
        val sazumi_width = constraints.maxWidth.toFloat()
        val sazumi_height = constraints.maxHeight.toFloat()
        var sazumi_far by remember { mutableStateOf(false) }
        var sazumi_flipped by remember { mutableLongStateOf(0L) }
        var sazumi_rest by remember { mutableIntStateOf(0) }
        var sazumi_panel_size by remember { mutableStateOf(IntSize.Zero) }
        var sazumi_message by remember { mutableStateOf<String?>(null) }

        fun flip() {
            val sazumi_now = SystemClock.uptimeMillis()
            if (sazumi_now - sazumi_flipped < 450) return
            sazumi_flipped = sazumi_now
            sazumi_far = !sazumi_far
        }

        fun panelRect(sazumi_edge: Float): Rect {
            val sazumi_w = sazumi_panel_size.width.toFloat()
            val sazumi_h = sazumi_panel_size.height.toFloat()
            val sazumi_x = if (sazumi_beside && sazumi_far) sazumi_edge
            else if (sazumi_beside) sazumi_width - sazumi_w - sazumi_edge
            else (sazumi_width - sazumi_w) / 2
            val sazumi_y = if (!sazumi_beside && sazumi_far) sazumi_edge
            else if (!sazumi_beside) sazumi_height - sazumi_h - sazumi_edge
            else (sazumi_height - sazumi_h) / 2
            return Rect(Offset(sazumi_x, sazumi_y), Size(sazumi_w, sazumi_h))
        }

        fun paint(sazumi_from: Offset, sazumi_to: Offset) {
            val sazumi_cell_width = sazumi_width / sazumi_columns
            val sazumi_cell_height = sazumi_height / sazumi_rows
            val sazumi_steps = ceil(
                (sazumi_to - sazumi_from).getDistance() / (kotlin.math.min(sazumi_cell_width, sazumi_cell_height) / 8)
            ).toInt().coerceAtLeast(1)
            for (sazumi_step in 0..sazumi_steps) {
                val sazumi_point = sazumi_from + (sazumi_to - sazumi_from) * (sazumi_step.toFloat() / sazumi_steps)
                if (sazumi_point.x < 0 || sazumi_point.y < 0) continue
                val sazumi_column = (sazumi_point.x / sazumi_cell_width).toInt()
                val sazumi_row = (sazumi_point.y / sazumi_cell_height).toInt()
                if (sazumi_column >= sazumi_columns || sazumi_row >= sazumi_rows) continue
                val sazumi_index = sazumi_row * sazumi_columns + sazumi_column
                if (!sazumi_cells[sazumi_index]) sazumi_cells[sazumi_index] = true
            }
        }

        fun share(sazumi_far_side: Boolean): Float {
            val sazumi_part = sazumi_cells.filterIndexed { sazumi_index, _ ->
                val sazumi_low = if (sazumi_beside) sazumi_index % sazumi_columns < sazumi_columns / 2
                else sazumi_index / sazumi_columns < sazumi_rows / 2
                sazumi_low == sazumi_far_side
            }
            return sazumi_part.count { it }.toFloat() / max(1, sazumi_part.size)
        }

        LaunchedEffect(sazumi_rest) {
            if (sazumi_rest == 0) return@LaunchedEffect
            delay(2500)
            if (share(!sazumi_far) - share(sazumi_far) > 0.25f) flip()
        }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(sazumi_columns, sazumi_rows, sazumi_width, sazumi_height) {
                    val sazumi_margin = 12.dp.toPx()
                    val sazumi_near = 40.dp.toPx()
                    val sazumi_fingers = HashMap<PointerId, Offset>()
                    awaitPointerEventScope {
                        while (true) {
                            val sazumi_event = awaitPointerEvent(PointerEventPass.Initial)
                            sazumi_event.changes.forEach { sazumi_change ->
                                val sazumi_last = sazumi_fingers[sazumi_change.id]
                                if (sazumi_change.changedToDownIgnoreConsumed()) {
                                    if (!panelRect(sazumi_margin).contains(sazumi_change.position)) {
                                        sazumi_fingers[sazumi_change.id] = sazumi_change.position
                                        paint(sazumi_change.position, sazumi_change.position)
                                        sazumi_message = null
                                    }
                                } else if (sazumi_last != null) {
                                    var sazumi_from: Offset = sazumi_last
                                    sazumi_change.historical.forEach {
                                        paint(sazumi_from, it.position)
                                        sazumi_from = it.position
                                    }
                                    paint(sazumi_from, sazumi_change.position)
                                    if (sazumi_change.pressed) {
                                        sazumi_fingers[sazumi_change.id] = sazumi_change.position
                                        if (panelRect(sazumi_margin).inflate(sazumi_near).contains(sazumi_change.position)) {
                                            flip()
                                        }
                                    } else {
                                        sazumi_fingers.remove(sazumi_change.id)
                                        if (sazumi_fingers.isEmpty()) sazumi_rest++
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                for (sazumi_row in 0 until sazumi_rows) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                        for (sazumi_column in 0 until sazumi_columns) {
                            Cell(Modifier.weight(1f)) { sazumi_cells[sazumi_row * sazumi_columns + sazumi_column] }
                        }
                    }
                }
            }
            val sazumi_shift = animateFloatAsState(if (sazumi_far) 1f else 0f, tween(320, easing = sazumi_ease), label = "panel")
            TestPanel(
                sazumi_cells = sazumi_cells,
                sazumi_message = sazumi_message,
                sazumi_modifier = Modifier
                    .align(if (sazumi_beside) Alignment.CenterEnd else Alignment.BottomCenter)
                    .graphicsLayer {
                        if (sazumi_beside) {
                            translationX = -sazumi_shift.value * (sazumi_width - size.width)
                        } else {
                            translationY = -sazumi_shift.value * (sazumi_height - size.height)
                        }
                    }
                    .padding(12.dp)
                    .onSizeChanged { sazumi_panel_size = it }
                    .width(sazumi_panel_width)
                    .heightIn(max = sazumi_panel_height),
                sazumi_on_clear = {
                    for (sazumi_index in sazumi_cells.indices) sazumi_cells[sazumi_index] = false
                    sazumi_message = null
                },
                sazumi_on_use = {
                    if (sazumi_activity?.isInMultiWindowMode == true) {
                        sazumi_message = "Open Nekta in full screen, then test again."
                    } else if (sazumi_cells.none { it }) {
                        sazumi_message = "Swipe your finger over the screen first, then save the map."
                    } else {
                        val sazumi_rotation = sazumi_view.display?.rotation ?: 0
                        val sazumi_map = ScreenMap(
                            sazumi_columns,
                            sazumi_rows,
                            sazumi_cells.joinToString("") { if (it) "1" else "0" }
                        ).rotated(4 - sazumi_rotation)
                        NektaStore.update { it.copy(sazumi_map = sazumi_map) }
                        sazumi_on_done()
                    }
                }
            )
        }
    }
}

@Composable
private fun Cell(sazumi_modifier: Modifier, sazumi_on: () -> Boolean) {
    val sazumi_light = animateFloatAsState(if (sazumi_on()) 1f else 0f, tween(140), label = "cell")
    Box(
        sazumi_modifier
            .fillMaxSize()
            .background(sazumi_dead, RoundedCornerShape(14.dp))
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = sazumi_light.value
                    scaleX = 0.86f + 0.14f * sazumi_light.value
                    scaleY = 0.86f + 0.14f * sazumi_light.value
                }
                .background(sazumi_sky, RoundedCornerShape(14.dp))
        )
    }
}

@Composable
private fun TestPanel(
    sazumi_cells: List<Boolean>,
    sazumi_message: String?,
    sazumi_modifier: Modifier,
    sazumi_on_clear: () -> Unit,
    sazumi_on_use: () -> Unit
) {
    val sazumi_share = sazumi_cells.count { it }.toFloat() / sazumi_cells.size
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = sazumi_modifier
            .background(sazumi_cream, RoundedCornerShape(30.dp))
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, top = 22.dp, end = 20.dp, bottom = 20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Swipe the whole screen",
                style = titleStyle(30, 1.08f, -0.02f),
                color = sazumi_ink,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = sazumi_message
                    ?: "Squares that stay dark do not feel your finger. Nekta will work around them.",
                style = bodyStyle(16, if (sazumi_message == null) FontWeight.Normal else FontWeight.SemiBold),
                color = Color(0xFF5E4A40),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(
                Modifier
                    .weight(1f)
                    .height(10.dp)
            ) {
                val sazumi_corner = CornerRadius(5.dp.toPx())
                drawRoundRect(Color(0xFFE3D0BE), cornerRadius = sazumi_corner)
                if (sazumi_share > 0f) {
                    drawRoundRect(
                        sazumi_sky_dark,
                        size = Size(max(size.height, size.width * sazumi_share), size.height),
                        cornerRadius = sazumi_corner
                    )
                }
            }
            Text(
                text = "${(sazumi_share * 100).roundToInt()}% works",
                style = bodyStyle(15, FontWeight.SemiBold).copy(fontFeatureSettings = "tnum"),
                color = sazumi_ink
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledButton(
                "Clear",
                sazumi_fill = Color(0xFFE9D7C5),
                sazumi_height = 60.dp,
                sazumi_radius = 30.dp,
                sazumi_font = 17,
                sazumi_on_click = sazumi_on_clear
            )
            FilledButton(
                "Use this map",
                Modifier.weight(1f),
                sazumi_fill = sazumi_ink,
                sazumi_color = sazumi_cream,
                sazumi_height = 60.dp,
                sazumi_radius = 30.dp,
                sazumi_font = 17,
                sazumi_on_click = sazumi_on_use
            )
        }
    }
}
