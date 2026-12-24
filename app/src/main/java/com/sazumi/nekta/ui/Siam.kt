package com.sazumi.nekta.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.sazumi.nekta.data.Area
import com.sazumi.nekta.data.ScreenMap
import com.sazumi.nekta.data.brokenAreas
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

const val sazumi_paw_data =
    "M-44 70C-40 40 -42 20 -45 8C-52 -34 -36 -52 -20 -44C-14 -60 14 -60 20 -44C36 -52 52 -34 45 8C42 20 40 40 44 70Z"

private val sazumi_fur = Color(0xFFFFF8EC)
private val sazumi_brown = Color(0xFF5A3F38)
private val sazumi_sand = Color(0xFFEBD3B4)
private val sazumi_pink = Color(0xFFF2B5A7)
private val sazumi_muzzle = Color(0xFF8A6455)
private val sazumi_iris = Color(0xFF5AA9E6)
private val sazumi_pupil = Color(0xFF17181D)
private val sazumi_nose = Color(0xFF241816)
private val sazumi_unused = Color(0xFF3A2A25)

private val sazumi_head_path = svgPath(
    "M126 122L206 170Q256 158 306 170L386 122L398 262C398 346 336 392 256 392C176 392 114 346 114 262Z"
)
private val sazumi_left_ear = svgPath("M126 122L206 170L119 206Z")
private val sazumi_right_ear = svgPath("M386 122L306 170L393 206Z")
private val sazumi_low_nose = svgPath("M244 312H268L256 325Z")
private val sazumi_high_nose = svgPath("M244 304H268L256 317Z")
private val sazumi_home_back = svgPath("M560 300C430 330 300 390 236 452C210 476 190 510 180 560H560Z")
private val sazumi_home_chest = svgPath("M174 372C182 436 226 476 312 396L350 560H190Z")
private val sazumi_home_arm = svgPath("M122 150C116 300 118 428 190 478C230 506 280 520 340 520")
private val sazumi_home_sleeve = svgPath("M122 150C119 215 119 265 125 310")
private val sazumi_home_paw = svgPath(
    "M80 179C73 136 88 119 103 127C109 112 135 112 141 127C156 119 171 136 164 179Z"
)
private val sazumi_about_back = svgPath("M176 340C166 410 104 452 88 560H424C408 452 346 410 336 340Z")
private val sazumi_about_chest = svgPath("M256 430C316 430 340 500 340 580H172C172 500 196 430 256 430Z")
private val sazumi_collar = svgPath("M170 388Q256 462 342 388")
private val sazumi_bell_line = svgPath("M240 436H272M256 438V450")
private val sazumi_paw_path = svgPath(sazumi_paw_data)

private val sazumi_fur_stroke = Stroke(28f, join = StrokeJoin.Round)
private val sazumi_nose_stroke = Stroke(8f, join = StrokeJoin.Round)
private val sazumi_arm_stroke = Stroke(84f)
private val sazumi_collar_stroke = Stroke(30f, cap = StrokeCap.Round)
private val sazumi_bell_stroke = Stroke(5f, cap = StrokeCap.Round)
private val sazumi_ring_stroke = Stroke(3f)

private fun DrawScope.oval(sazumi_color: Color, sazumi_x: Float, sazumi_y: Float, sazumi_rx: Float, sazumi_ry: Float) =
    drawOval(sazumi_color, Offset(sazumi_x - sazumi_rx, sazumi_y - sazumi_ry), Size(sazumi_rx * 2, sazumi_ry * 2))

private fun DrawScope.solid(sazumi_path: Path, sazumi_color: Color, sazumi_stroke: Stroke) {
    drawPath(sazumi_path, sazumi_color)
    drawPath(sazumi_path, sazumi_color, style = sazumi_stroke)
}

private fun DrawScope.drawHead(
    sazumi_look: Offset,
    sazumi_shine: Offset,
    sazumi_open: Float = 1f,
    sazumi_level: Float = 0f,
    sazumi_talking: Boolean = false
) {
    solid(sazumi_head_path, sazumi_fur, sazumi_fur_stroke)
    rotate(-7f * sazumi_level, Offset(162f, 188f)) { solid(sazumi_left_ear, sazumi_brown, sazumi_fur_stroke) }
    rotate(7f * sazumi_level, Offset(350f, 188f)) { solid(sazumi_right_ear, sazumi_brown, sazumi_fur_stroke) }
    if (sazumi_talking) {
        oval(sazumi_muzzle, 256f, 318f, 46f, 38f)
    } else {
        oval(sazumi_muzzle, 256f, 318f, 42f, 32f)
    }
    for (sazumi_x in floatArrayOf(190f, 322f)) {
        withTransform({ scale(1f, sazumi_open, Offset(sazumi_x, 264f)) }) {
            drawCircle(sazumi_iris, 33f, Offset(sazumi_x, 264f))
            drawCircle(sazumi_pupil, 19f, Offset(sazumi_x, 264f) + sazumi_look)
            drawCircle(Color.White, 9f, Offset(sazumi_x, 264f) + sazumi_shine)
        }
    }
    solid(if (sazumi_talking) sazumi_high_nose else sazumi_low_nose, sazumi_nose, sazumi_nose_stroke)
    if (sazumi_talking) oval(sazumi_coral, 256f, 339f + 3f * sazumi_level, 13f + 5f * sazumi_level, 11f + 9f * sazumi_level)
}

private fun DrawScope.drawPhone(sazumi_broken: List<Area>, sazumi_pad: Area) {
    fun screen(sazumi_area: Area) = Area(
        11f + sazumi_area.sazumi_left * 96f,
        11f + sazumi_area.sazumi_top * 162f,
        11f + sazumi_area.sazumi_right * 96f,
        11f + sazumi_area.sazumi_bottom * 162f
    )
    drawRoundRect(sazumi_ink, Offset(3f, 3f), Size(112f, 210f), CornerRadius(18f))
    drawRoundRect(sazumi_panel, Offset(11f, 11f), Size(96f, 162f), CornerRadius(10f))
    for (sazumi_area in sazumi_broken) {
        val sazumi_box = screen(sazumi_area)
        val sazumi_radius = min(10f, min(sazumi_box.sazumi_width, sazumi_box.sazumi_height) / 2)
        drawRoundRect(
            sazumi_unused,
            Offset(sazumi_box.sazumi_left, sazumi_box.sazumi_top),
            Size(sazumi_box.sazumi_width, sazumi_box.sazumi_height),
            CornerRadius(sazumi_radius)
        )
        var sazumi_sum = sazumi_box.sazumi_left + sazumi_box.sazumi_top + 30f
        while (sazumi_sum < sazumi_box.sazumi_right + sazumi_box.sazumi_bottom) {
            val sazumi_start = Offset(
                max(sazumi_box.sazumi_left, sazumi_sum - sazumi_box.sazumi_bottom),
                min(sazumi_box.sazumi_bottom, sazumi_sum - sazumi_box.sazumi_left)
            )
            val sazumi_end = Offset(
                min(sazumi_box.sazumi_right, sazumi_sum - sazumi_box.sazumi_top),
                max(sazumi_box.sazumi_top, sazumi_sum - sazumi_box.sazumi_right)
            )
            if (sazumi_end.x - sazumi_start.x > 4f) {
                drawLine(sazumi_coral, sazumi_start, sazumi_end, 4f, StrokeCap.Round, alpha = 0.75f)
            }
            sazumi_sum += 30f
        }
    }
    val sazumi_box = screen(sazumi_pad)
    drawRoundRect(
        sazumi_ink,
        Offset(sazumi_box.sazumi_left, sazumi_box.sazumi_top - 6f),
        Size(sazumi_box.sazumi_width, sazumi_box.sazumi_height + 6f)
    )
    drawRoundRect(
        sazumi_sky,
        Offset(sazumi_box.sazumi_left, sazumi_box.sazumi_top),
        Size(sazumi_box.sazumi_width, sazumi_box.sazumi_height),
        CornerRadius(10f)
    )
    val sazumi_dot = padDot(sazumi_pad)
    drawCircle(sazumi_ink, 11f, sazumi_dot, alpha = 0.85f)
    drawCircle(sazumi_ink, 19f, sazumi_dot, alpha = 0.45f, style = sazumi_ring_stroke)
}

private fun padDot(sazumi_pad: Area) = Offset(
    11f + (sazumi_pad.sazumi_left + sazumi_pad.sazumi_right) * 48f - if (sazumi_pad.sazumi_width > 0.8f) 7f else 0f,
    9f + (sazumi_pad.sazumi_top + sazumi_pad.sazumi_bottom) * 81f
)

@Composable
fun HomeArt(sazumi_map: ScreenMap?, sazumi_pad: Area, sazumi_label: String, sazumi_modifier: Modifier = Modifier) {
    val sazumi_broken = remember(sazumi_map) { sazumi_map?.let { brokenAreas(it) }.orEmpty() }
    val sazumi_dot = padDot(sazumi_pad)
    val sazumi_low = sazumi_dot.y > 65f
    val sazumi_rise = remember { Animatable(1f) }
    val sazumi_arm = remember { Animatable(0f) }
    val sazumi_open = remember { Animatable(1f) }
    val sazumi_glance = remember { Animatable(0f) }
    val sazumi_wave_one = remember { Animatable(1f) }
    val sazumi_wave_two = remember { Animatable(1f) }
    val sazumi_owner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        sazumi_rise.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 170f))
        sazumi_arm.animateTo(7f, tween(170))
        sazumi_arm.animateTo(-4f, tween(200))
        sazumi_arm.animateTo(6f, tween(190))
        sazumi_arm.animateTo(-7f, tween(210))
        launch {
            sazumi_wave_one.snapTo(0f)
            sazumi_wave_one.animateTo(1f, tween(620))
        }
        launch {
            delay(140)
            sazumi_wave_two.snapTo(0f)
            sazumi_wave_two.animateTo(1f, tween(620))
        }
        sazumi_arm.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 260f))
    }
    LaunchedEffect(sazumi_owner) {
        sazumi_owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            sazumi_open.snapTo(1f)
            while (true) {
                delay(Random.nextLong(4000, 7000))
                sazumi_glance.animateTo(1f, tween(180))
                sazumi_open.animateTo(0.08f, tween(70))
                sazumi_open.animateTo(1f, tween(110))
                delay(700)
                sazumi_glance.animateTo(0f, tween(220))
            }
        }
    }

    BoxWithConstraints(sazumi_modifier.fillMaxWidth()) {
        val sazumi_scale = min(1f, maxWidth.value / 350f)
        Box(
            Modifier
                .fillMaxWidth()
                .height(214.dp * sazumi_scale)
        ) {
            val sazumi_phone = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 22.dp * sazumi_scale, y = 14.dp * sazumi_scale)
                .size(118.dp * sazumi_scale, 196.dp * sazumi_scale)
            Canvas(sazumi_phone.semantics { contentDescription = sazumi_label }) {
                scale(size.width / 118f, Offset.Zero) { drawPhone(sazumi_broken, sazumi_pad) }
            }
            for (sazumi_wave in listOf(sazumi_wave_one, sazumi_wave_two)) {
                Canvas(
                    sazumi_phone.graphicsLayer {
                        transformOrigin = TransformOrigin(sazumi_dot.x / 118f, sazumi_dot.y / 196f)
                        scaleX = 1f + sazumi_wave.value * 1.6f
                        scaleY = 1f + sazumi_wave.value * 1.6f
                        alpha = (1f - sazumi_wave.value) * 0.6f
                    }
                ) {
                    scale(size.width / 118f, Offset.Zero) {
                        drawCircle(sazumi_ink, 19f, sazumi_dot, style = sazumi_ring_stroke)
                    }
                }
            }
            Box(
                Modifier
                    .matchParentSize()
                    .wrapContentSize(Alignment.BottomEnd, unbounded = true)
                    .offset(x = 14.dp * sazumi_scale, y = 12.dp * sazumi_scale)
                    .size(214.dp * sazumi_scale, 226.dp * sazumi_scale)
                    .graphicsLayer { translationY = sazumi_rise.value * size.height }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    scale(size.width / 512f, Offset.Zero) {
                        drawPath(sazumi_home_back, sazumi_sand)
                        drawPath(sazumi_home_chest, sazumi_sand)
                    }
                }
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(200f / 512f, 490f / 540f)
                            rotationZ = sazumi_arm.value
                        }
                ) {
                    scale(size.width / 512f, Offset.Zero) {
                        drawPath(sazumi_home_arm, sazumi_sand, style = sazumi_arm_stroke)
                        drawPath(sazumi_home_sleeve, sazumi_brown, style = sazumi_arm_stroke)
                        drawPath(sazumi_home_paw, sazumi_brown)
                        oval(sazumi_pink, 122f, 172f, 20f, 16f)
                        drawCircle(sazumi_pink, 9f, Offset(98f, 148f))
                        drawCircle(sazumi_pink, 9.4f, Offset(122f, 138f))
                        drawCircle(sazumi_pink, 9f, Offset(146f, 148f))
                    }
                }
                Canvas(Modifier.fillMaxSize()) {
                    withTransform({
                        scale(size.width / 512f, size.width / 512f, Offset.Zero)
                        translate(350f, 312f)
                        rotate(-20f, Offset.Zero)
                        scale(0.92f, 0.92f, Offset.Zero)
                        translate(-256f, -257f)
                    }) {
                        val sazumi_move = Offset(-6f, if (sazumi_low) 7f else -7f) * sazumi_glance.value
                        drawHead(Offset(-7f, -4f) + sazumi_move, Offset(-15f, -13f) + sazumi_move, sazumi_open.value)
                    }
                }
            }
        }
    }
}

@Composable
fun AboutCat(sazumi_scale: Float, sazumi_modifier: Modifier = Modifier) {
    val sazumi_pop = remember { Animatable(0.5f) }
    val sazumi_bell = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch {
            delay(260)
            sazumi_bell.animateTo(24f, tween(130))
            sazumi_bell.animateTo(0f, spring(dampingRatio = 0.22f, stiffness = 220f))
        }
        sazumi_pop.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 260f))
    }
    Box(sazumi_modifier.size(226.dp * sazumi_scale, 232.dp * sazumi_scale)) {
        Canvas(Modifier.fillMaxSize()) {
            scale(size.width / 500f, Offset.Zero) {
                drawPath(sazumi_about_back, sazumi_sand)
                drawPath(sazumi_about_chest, sazumi_fur)
            }
        }
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(256f / 500f, 420f / 514f)
                    scaleX = sazumi_pop.value
                    scaleY = sazumi_pop.value
                }
        ) {
            withTransform({
                scale(size.width / 500f, size.width / 500f, Offset.Zero)
                rotate(-8f, Offset(256f, 257f))
            }) {
                drawHead(Offset(-8f, -2f), Offset(-16f, -11f))
                drawPath(sazumi_collar, sazumi_sky_dark, style = sazumi_collar_stroke)
                rotate(sazumi_bell.value, Offset(256f, 415f)) {
                    drawCircle(Color(0xFFFFD25E), 21f, Offset(256f, 436f))
                    drawPath(sazumi_bell_line, Color(0xFF7A4E0C), style = sazumi_bell_stroke)
                }
            }
        }
    }
}

@Composable
fun VoiceCat(sazumi_level: () -> Float, sazumi_modifier: Modifier = Modifier) {
    val sazumi_smooth = animateFloatAsState(sazumi_level(), spring(dampingRatio = 0.7f, stiffness = 900f), label = "voice")
    Canvas(sazumi_modifier.size(124.dp, 132.dp)) {
        withTransform({
            rotate(6f, center)
            translate(0f, (size.height - size.width * 330f / 372f) / 2)
            scale(size.width / 372f, size.width / 372f, Offset.Zero)
            translate(-70f, -90f)
        }) {
            drawHead(
                Offset(-4f, -9f),
                Offset(-13f, -18f),
                sazumi_level = sazumi_smooth.value.coerceIn(0f, 1f),
                sazumi_talking = true
            )
        }
    }
}

@Composable
fun PawIcon(sazumi_modifier: Modifier = Modifier) {
    Canvas(sazumi_modifier.size(28.dp, 36.dp)) {
        withTransform({
            scale(size.width / 108f, size.width / 108f, Offset.Zero)
            translate(54f, 62f)
        }) {
            drawPath(sazumi_paw_path, sazumi_brown)
            drawPath(sazumi_paw_path, sazumi_cream, style = Stroke(7f, join = StrokeJoin.Round))
            oval(sazumi_pink, 0f, 4f, 21f, 17f)
            drawCircle(sazumi_pink, 9.5f, Offset(-26f, -21f))
            drawCircle(sazumi_pink, 10f, Offset(0f, -32f))
            drawCircle(sazumi_pink, 9.5f, Offset(26f, -21f))
        }
    }
}
