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

fun Context.motionOn() = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

class CursorView(context: Context, sazumi_scale: Float) : View(context) {
    private val sazumi_unit = resources.displayMetrics.density * sazumi_scale
    val sazumi_half = (30 * sazumi_unit).toInt()
    private val sazumi_arrow =
        PathParser.createPathFromPathData("M0 0V20.5L4.8 16.1L8 23.4L11.6 21.8L8.5 14.7H15z")
    private val sazumi_fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sazumi_line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val sazumi_ring = RectF(-18f, -18f, 18f, 18f)
    private var sazumi_arrow_scale = 1f
    private var sazumi_wave = 1f
    private var sazumi_progress = 0f
    private var sazumi_press_motion: ValueAnimator? = null

    fun tap() {
        animatePress(320) { sazumi_time ->
            val sazumi_down = if (sazumi_time < 0.35f) sazumi_time / 0.35f else 1f - (sazumi_time - 0.35f) / 0.65f
            sazumi_arrow_scale = 1f - 0.14f * sazumi_down
            sazumi_wave = sazumi_time
        }
    }

    fun hold(sazumi_duration: Long) {
        animatePress(sazumi_duration) { sazumi_time ->
            sazumi_arrow_scale = 1f - 0.14f * (sazumi_time * 5f).coerceAtMost(1f)
            sazumi_progress = sazumi_time
        }
    }

    fun release() {
        sazumi_press_motion?.cancel()
        sazumi_arrow_scale = 1f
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

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(sazumi_half * 2, sazumi_half * 2)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.translate(sazumi_half.toFloat(), sazumi_half.toFloat())
        canvas.scale(sazumi_unit, sazumi_unit)
        if (sazumi_wave < 1f) {
            sazumi_line.color = Color.rgb(31, 111, 168)
            sazumi_line.alpha = ((1f - sazumi_wave) * 220).toInt()
            sazumi_line.strokeWidth = 3f
            canvas.drawCircle(0f, 0f, 5f + 17f * sazumi_wave, sazumi_line)
        }
        if (sazumi_progress > 0f) {
            sazumi_line.color = Color.rgb(26, 18, 16)
            sazumi_line.strokeWidth = 5f
            canvas.drawCircle(0f, 0f, 18f, sazumi_line)
            sazumi_line.color = Color.rgb(255, 138, 120)
            sazumi_line.strokeWidth = 3f
            canvas.drawArc(sazumi_ring, -90f, 360f * sazumi_progress, false, sazumi_line)
        }
        canvas.scale(sazumi_arrow_scale, sazumi_arrow_scale)
        sazumi_line.color = Color.rgb(26, 18, 16)
        sazumi_line.strokeWidth = 3f
        canvas.drawPath(sazumi_arrow, sazumi_line)
        sazumi_fill.color = Color.WHITE
        canvas.drawPath(sazumi_arrow, sazumi_fill)
    }
}
