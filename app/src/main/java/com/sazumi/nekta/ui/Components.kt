package com.sazumi.nekta.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max

fun svgPath(sazumi_data: String): Path = PathParser().parsePathString(sazumi_data).toPath()

class LineIcon(sazumi_data: String, val sazumi_stroke: Float, val sazumi_round: Boolean = true) {
    val sazumi_path by lazy { svgPath(sazumi_data) }
}

object NektaIcons {
    private const val sazumi_mic_data =
        "M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1 -6 0v-5a3 3 0 0 1 3 -3zM5 11a7 7 0 0 0 14 0M12 18v3"
    val sazumi_info = LineIcon("M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0zM12 11v5M12 7.8v0.1", 2f)
    val sazumi_settings = LineIcon(
        "M4 7h9M19 7h1M4 17h1M11 17h9M13 7a3 3 0 1 0 6 0a3 3 0 1 0 -6 0zM5 17a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z", 2f
    )
    val sazumi_cursor = LineIcon("M5 3l6 16 2.5 -6.5L20 10z", 2f)
    val sazumi_lock = LineIcon(
        "M8 10h8a3 3 0 0 1 3 3v4a3 3 0 0 1 -3 3h-8a3 3 0 0 1 -3 -3v-4a3 3 0 0 1 3 -3zM8 10V7a4 4 0 0 1 8 0v3", 2f
    )
    val sazumi_mic = LineIcon(sazumi_mic_data, 2f)
    val sazumi_mic_bold = LineIcon(sazumi_mic_data, 2.2f)
    val sazumi_mail = LineIcon(
        "M6 5h12a3 3 0 0 1 3 3v8a3 3 0 0 1 -3 3h-12a3 3 0 0 1 -3 -3v-8a3 3 0 0 1 3 -3zM4 7.5l8 6 8 -6", 2f
    )
    val sazumi_next = LineIcon("M9 5l7 7 -7 7", 2.2f)
    val sazumi_back = LineIcon("M15 5l-7 7 7 7", 2.2f)
    val sazumi_home = LineIcon("M4 11l8 -7 8 7v9h-5v-6H9v6H4z", 2.2f, false)
    val sazumi_recent = LineIcon(
        "M7 8h6a3 3 0 0 1 3 3v6a3 3 0 0 1 -3 3h-6a3 3 0 0 1 -3 -3v-6a3 3 0 0 1 3 -3zM9 4h8a3 3 0 0 1 3 3v8",
        2.2f,
        false
    )
    val sazumi_down = LineIcon("M5 9l7 7 7 -7", 2.2f)
    val sazumi_check = LineIcon("M5 12.5l5 5L19 7.5", 2.6f)
    val sazumi_numbers_off = LineIcon("M10 4L8 20M16 4l-2 16M5 9h14M4.5 15h14M3 3l18 18", 2f)
    val sazumi_move = LineIcon("M12 3v18M8 7l4 -4 4 4M8 17l4 4 4 -4", 2.2f)
    val sazumi_up = LineIcon("M5 15l7 -7 7 7", 2.2f)
}

@Composable
fun IconView(sazumi_icon: LineIcon, sazumi_color: Color, sazumi_size: Dp = 24.dp) {
    val sazumi_stroke = remember(sazumi_icon) {
        Stroke(
            width = sazumi_icon.sazumi_stroke,
            cap = if (sazumi_icon.sazumi_round) StrokeCap.Round else StrokeCap.Butt,
            join = StrokeJoin.Round
        )
    }
    Canvas(Modifier.size(sazumi_size)) {
        scale(size.width / 24f, Offset.Zero) {
            drawPath(sazumi_icon.sazumi_path, sazumi_color, style = sazumi_stroke)
        }
    }
}

@Composable
private fun Modifier.focusRing(sazumi_source: InteractionSource, sazumi_shape: Shape): Modifier {
    val sazumi_focused by sazumi_source.collectIsFocusedAsState()
    return if (sazumi_focused) border(3.dp, sazumi_sky, sazumi_shape) else this
}

@Composable
private fun Modifier.pressScale(sazumi_source: InteractionSource): Modifier {
    val sazumi_pressed by sazumi_source.collectIsPressedAsState()
    val sazumi_scale = animateFloatAsState(
        targetValue = if (sazumi_pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 600f),
        label = "press"
    )
    return graphicsLayer {
        scaleX = sazumi_scale.value
        scaleY = sazumi_scale.value
    }
}

@Composable
fun Modifier.pressable(
    sazumi_shape: Shape,
    sazumi_label: String? = null,
    sazumi_long_label: String? = null,
    sazumi_on_long: (() -> Unit)? = null,
    sazumi_on_click: () -> Unit
): Modifier {
    val sazumi_source = remember { MutableInteractionSource() }
    return pressScale(sazumi_source)
        .focusRing(sazumi_source, sazumi_shape)
        .combinedClickable(
            interactionSource = sazumi_source,
            indication = null,
            role = Role.Button,
            onLongClickLabel = sazumi_long_label,
            onLongClick = sazumi_on_long,
            hapticFeedbackEnabled = false,
            onClick = sazumi_on_click
        )
        .then(
            if (sazumi_label != null) Modifier.semantics { contentDescription = sazumi_label } else Modifier
        )
}

@Composable
fun FilledButton(
    sazumi_label: String,
    sazumi_modifier: Modifier = Modifier,
    sazumi_fill: Color = sazumi_cream,
    sazumi_color: Color = sazumi_ink,
    sazumi_height: Dp = 64.dp,
    sazumi_radius: Dp = 32.dp,
    sazumi_font: Int = 18,
    sazumi_side: Dp = 22.dp,
    sazumi_icon: LineIcon? = null,
    sazumi_on_click: () -> Unit
) {
    val sazumi_shape = RoundedCornerShape(sazumi_radius)
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = sazumi_modifier
            .pressable(sazumi_shape, sazumi_on_click = sazumi_on_click)
            .background(sazumi_fill, sazumi_shape)
            .heightIn(min = sazumi_height)
            .padding(horizontal = sazumi_side, vertical = 4.dp)
    ) {
        if (sazumi_icon != null) IconView(sazumi_icon, sazumi_color)
        Text(
            text = sazumi_label,
            style = bodyStyle(sazumi_font, FontWeight.SemiBold, 1.25f),
            color = sazumi_color,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun CircleButton(sazumi_icon: LineIcon, sazumi_label: String, sazumi_size: Dp = 24.dp, sazumi_on_click: () -> Unit) {
    val sazumi_shape = RoundedCornerShape(24.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .pressable(sazumi_shape, sazumi_label, sazumi_on_click = sazumi_on_click)
            .size(48.dp)
            .background(sazumi_panel, sazumi_shape)
    ) {
        IconView(sazumi_icon, sazumi_cream, sazumi_size)
    }
}

@Composable
fun SwitchRow(sazumi_name: String, sazumi_note: String, sazumi_on: Boolean, sazumi_on_change: (Boolean) -> Unit) {
    val sazumi_source = remember { MutableInteractionSource() }
    val sazumi_position = animateFloatAsState(
        targetValue = if (sazumi_on) 26f else 4f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "knob"
    )
    val sazumi_fill = animateColorAsState(if (sazumi_on) sazumi_coral else sazumi_track, tween(160), label = "track")
    val sazumi_knob = animateColorAsState(if (sazumi_on) sazumi_ink else sazumi_cream, tween(160), label = "knob color")
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .focusRing(sazumi_source, RoundedCornerShape(24.dp))
            .toggleable(
                value = sazumi_on,
                interactionSource = sazumi_source,
                indication = null,
                role = Role.Switch,
                onValueChange = sazumi_on_change
            )
            .heightIn(min = 68.dp)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp), modifier = Modifier.weight(1f)) {
            Text(sazumi_name, style = bodyStyle(17, FontWeight.SemiBold))
            Text(sazumi_note, style = bodyStyle(14), color = sazumi_muted)
        }
        Canvas(Modifier.size(56.dp, 34.dp)) {
            drawRoundRect(
                color = sazumi_fill.value,
                cornerRadius = CornerRadius(17.dp.toPx())
            )
            drawCircle(
                color = sazumi_knob.value,
                radius = 13.dp.toPx(),
                center = Offset((sazumi_position.value + 13f).dp.toPx(), 17.dp.toPx())
            )
        }
    }
}

@Composable
fun ChoiceRow(
    sazumi_name: String,
    sazumi_options: List<String>,
    sazumi_picked: Int,
    sazumi_on_pick: (Int) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(sazumi_name, style = bodyStyle(17, FontWeight.SemiBold))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sazumi_options.forEachIndexed { sazumi_index, sazumi_option ->
                val sazumi_on = sazumi_index == sazumi_picked
                val sazumi_shape = RoundedCornerShape(24.dp)
                val sazumi_source = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .pressScale(sazumi_source)
                        .focusRing(sazumi_source, sazumi_shape)
                        .selectable(
                            selected = sazumi_on,
                            interactionSource = sazumi_source,
                            indication = null,
                            role = Role.RadioButton,
                            onClick = { sazumi_on_pick(sazumi_index) }
                        )
                        .background(if (sazumi_on) sazumi_coral else sazumi_dead, sazumi_shape)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 18.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = sazumi_option,
                        style = bodyStyle(16, FontWeight.SemiBold),
                        color = if (sazumi_on) sazumi_ink else sazumi_cream
                    )
                }
            }
        }
    }
}

@Composable
fun Card(sazumi_space: Dp = 6.dp, sazumi_content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(sazumi_panel, RoundedCornerShape(28.dp))
            .padding(vertical = sazumi_space)
    ) {
        sazumi_content()
    }
}

@Composable
fun InfoRow(sazumi_icon: LineIcon, sazumi_title: String, sazumi_note: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 11.dp)
    ) {
        Box(Modifier.padding(top = 1.dp)) { IconView(sazumi_icon, sazumi_sky) }
        Column(Modifier.weight(1f)) {
            Text(sazumi_title, style = bodyStyle(16, FontWeight.SemiBold))
            Text(sazumi_note, style = bodyStyle(15), color = sazumi_muted)
        }
    }
}

@Composable
fun SectionTitle(sazumi_text: String) {
    Text(
        text = sazumi_text,
        style = bodyStyle(17, FontWeight.SemiBold),
        modifier = Modifier
            .padding(start = 4.dp, top = 4.dp, end = 4.dp)
            .semantics { heading() }
    )
}

@Composable
fun BackHeader(sazumi_title: String, sazumi_on_back: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        CircleButton(NektaIcons.sazumi_back, "Back", sazumi_on_click = sazumi_on_back)
        Text(
            text = sazumi_title,
            style = titleStyle(26, 1.4f, -0.02f),
            modifier = Modifier.semantics { heading() }
        )
    }
}

@Composable
fun ScreenFrame(
    sazumi_button_on_top: Boolean,
    sazumi_top_space: Dp,
    sazumi_gap: Dp,
    sazumi_max_width: Dp = 560.dp,
    sazumi_button: (@Composable () -> Unit)?,
    sazumi_footer: (@Composable () -> Unit)? = null,
    sazumi_content: @Composable () -> Unit
) {
    val sazumi_insets = WindowInsets.safeDrawing.asPaddingValues()
    val sazumi_top = max(sazumi_top_space, sazumi_insets.calculateTopPadding() + 8.dp)
    val sazumi_bottom = max(24.dp, sazumi_insets.calculateBottomPadding() + 8.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(sazumi_ink)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 20.dp)
    ) {
        if (sazumi_button != null && sazumi_button_on_top) {
            Box(
                Modifier
                    .widthIn(max = sazumi_max_width)
                    .padding(top = sazumi_top)
            ) { sazumi_button() }
        }
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .widthIn(max = sazumi_max_width)
                .fillMaxWidth()
        ) {
            val sazumi_view_height = maxHeight
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = sazumi_view_height)
                    .padding(
                        top = if (sazumi_button != null && sazumi_button_on_top) sazumi_gap else sazumi_top,
                        bottom = if (sazumi_button != null && !sazumi_button_on_top) sazumi_gap else sazumi_bottom
                    )
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(sazumi_gap)) { sazumi_content() }
                if (sazumi_footer != null) sazumi_footer()
            }
        }
        if (sazumi_button != null && !sazumi_button_on_top) {
            Box(
                Modifier
                    .widthIn(max = sazumi_max_width)
                    .padding(bottom = sazumi_bottom)
            ) { sazumi_button() }
        }
    }
}
