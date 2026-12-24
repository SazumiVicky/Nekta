package com.sazumi.nekta.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.provider.Settings
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.graphics.PathParser
import com.sazumi.nekta.ui.sazumi_paw_data
import kotlin.math.cos
import kotlin.math.exp

fun Context.motionOn() = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

class CursorView(context: Context, sazumi_scale: Float) : View(context) {
    private val sazumi_animated = context.motionOn()
    private val sazumi_unit = resources.displayMetrics.density * sazumi_scale
    val sazumi_half = (70 * sazumi_unit).toInt()
    private val sazumi_paw = PathParser.createPathFromPathData(sazumi_paw_data)
    private val sazumi_fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sazumi_line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val sazumi_ring = RectF(-36f, -36f, 36f, 36f)
    private var sazumi_tilt = 0f
    private var sazumi_paw_scale = 1f
    private var sazumi_ring_scale = 1f
    private var sazumi_wave = 1f
    private var sazumi_progress = 0f
    private var sazumi_tilt_motion: ValueAnimator? = null
    private var sazumi_press_motion: ValueAnimator? = null
    private val sazumi_level_out = Runnable { settle() }

    fun lean(sazumi_speed: Float) {
        sazumi_tilt_motion?.cancel()
        if (!sazumi_animated) return
        sazumi_tilt += ((sazumi_speed * 7f).coerceIn(-8f, 8f) - sazumi_tilt) * 0.25f
        invalidate()
        removeCallbacks(sazumi_level_out)
        postDelayed(sazumi_level_out, 60)
    }

    private fun settle() {
        val sazumi_start = sazumi_tilt
        sazumi_tilt_motion = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 520
            interpolator = LinearInterpolator()
            addUpdateListener {
                val sazumi_time = it.animatedFraction
                sazumi_tilt = if (sazumi_time >= 1f) 0f
                else sazumi_start * exp(-5f * sazumi_time) * cos(11f * sazumi_time)
                invalidate()
            }
            start()
        }
    }

    fun tap() {
        animatePress(360) { sazumi_time ->
            val sazumi_down = if (sazumi_time < 0.35f) sazumi_time / 0.35f else 1f - (sazumi_time - 0.35f) / 0.65f
            sazumi_paw_scale = 1f - 0.14f * sazumi_down
            sazumi_ring_scale = 1f - 0.4f * sazumi_down
            sazumi_wave = ((sazumi_time - 0.35f) / 0.65f).coerceIn(0f, 1f).let { if (it == 0f) 1f else it }
        }
    }

    fun hold(sazumi_duration: Long) {
        animatePress(sazumi_duration) { sazumi_time ->
            sazumi_paw_scale = 1f - 0.14f * (sazumi_time * 5f).coerceAtMost(1f)
            sazumi_progress = sazumi_time
        }
    }

    fun release() {
        sazumi_press_motion?.cancel()
        sazumi_paw_scale = 1f
        sazumi_ring_scale = 1f
        sazumi_wave = 1f
        sazumi_progress = 0f
        invalidate()
    }

    private fun animatePress(sazumi_time: Long, sazumi_step: (Float) -> Unit) {
        release()
        sazumi_press_motion = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = sazumi_time
            interpolator = LinearInterpolator()
            addUpdateListener {
                sazumi_step(it.animatedFraction)
                invalidate()
            }
            start()
        }
    }

    fun rest() {
        removeCallbacks(sazumi_level_out)
        sazumi_tilt_motion?.cancel()
        sazumi_tilt = 0f
        release()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(sazumi_half * 2, sazumi_half * 2)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.translate(sazumi_half.toFloat(), sazumi_half.toFloat())
        canvas.scale(sazumi_unit, sazumi_unit)
        if (sazumi_wave < 1f) {
            sazumi_line.color = Color.rgb(31, 111, 168)
            sazumi_line.alpha = ((1f - sazumi_wave) * 200).toInt()
            sazumi_line.strokeWidth = 4f
            canvas.drawCircle(0f, 0f, 36f * (0.6f + 1.2f * sazumi_wave), sazumi_line)
        }
        canvas.save()
        canvas.scale(sazumi_ring_scale, sazumi_ring_scale)
        sazumi_fill.color = Color.argb(82, 124, 199, 255)
        canvas.drawCircle(0f, 0f, 38f, sazumi_fill)
        sazumi_line.color = Color.rgb(31, 111, 168)
        sazumi_line.strokeWidth = 4f
        canvas.drawCircle(0f, 0f, 36f, sazumi_line)
        if (sazumi_progress > 0f) {
            sazumi_line.color = Color.rgb(255, 138, 120)
            canvas.drawArc(sazumi_ring, -90f, 360f * sazumi_progress, false, sazumi_line)
        }
        canvas.restore()
        canvas.rotate(sazumi_tilt)
        canvas.scale(sazumi_paw_scale, sazumi_paw_scale)
        canvas.translate(0f, 2.84f)
        canvas.scale(0.5926f, 0.5926f)
        sazumi_fill.color = Color.rgb(90, 63, 56)
        canvas.drawPath(sazumi_paw, sazumi_fill)
        sazumi_line.color = Color.rgb(255, 243, 228)
        sazumi_line.strokeWidth = 7f
        canvas.drawPath(sazumi_paw, sazumi_line)
        sazumi_fill.color = Color.rgb(242, 181, 167)
        canvas.drawOval(-21f, -13f, 21f, 21f, sazumi_fill)
        canvas.drawCircle(-26f, -21f, 9.5f, sazumi_fill)
        canvas.drawCircle(0f, -32f, 10f, sazumi_fill)
        canvas.drawCircle(26f, -21f, 9.5f, sazumi_fill)
    }
}
