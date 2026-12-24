package com.sazumi.nekta.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.res.ResourcesCompat
import com.sazumi.nekta.R

class NumberView(context: Context) : View(context) {
    private class Label(val sazumi_text: String, val sazumi_box: RectF, val sazumi_small: Boolean)

    private val sazumi_density = resources.displayMetrics.density
    private val sazumi_fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(26, 18, 16) }
    private val sazumi_ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 243, 228)
        textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(context, R.font.bricolage_bold)
    }
    private val sazumi_place = IntArray(2)
    private var sazumi_labels = emptyList<Label>()
    private var sazumi_time = 200f
    private var sazumi_motion: ValueAnimator? = null

    fun show(sazumi_items: List<ScreenItem>, sazumi_covers: List<Rect>, sazumi_animated: Boolean): List<ScreenItem> {
        val sazumi_blocked = sazumi_covers.map { RectF(it) }
        val sazumi_row = 24 * sazumi_density
        val sazumi_sorted = sazumi_items.sortedWith(
            compareBy<ScreenItem>({ (it.sazumi_bounds.centerY() / sazumi_row).toInt() }, { it.sazumi_bounds.left })
        )
        val sazumi_new = mutableListOf<Label>()
        val sazumi_kept = mutableListOf<ScreenItem>()
        for (sazumi_item in sazumi_sorted) {
            if (sazumi_new.size == 99) break
            val sazumi_label = place(sazumi_item, sazumi_new.size + 1, sazumi_blocked + sazumi_new.map { it.sazumi_box }) ?: continue
            sazumi_new += sazumi_label
            sazumi_kept += sazumi_item
        }
        sazumi_labels = sazumi_new
        if (sazumi_animated) {
            sazumi_motion?.cancel()
            sazumi_motion = ValueAnimator.ofFloat(0f, 200f).apply {
                duration = 200
                interpolator = LinearInterpolator()
                addUpdateListener {
                    sazumi_time = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }
        invalidate()
        return sazumi_kept
    }

    fun clear() {
        sazumi_motion?.cancel()
        sazumi_labels = emptyList()
        sazumi_time = 200f
        invalidate()
    }

    private fun place(sazumi_item: ScreenItem, sazumi_number: Int, sazumi_used: List<RectF>): Label? {
        val sazumi_bounds = RectF(sazumi_item.sazumi_bounds)
        val sazumi_text = sazumi_number.toString()
        val sazumi_tight = sazumi_bounds.width() < 110 * sazumi_density || sazumi_bounds.height() < 52 * sazumi_density
        for (sazumi_small in if (sazumi_tight) listOf(true) else listOf(false, true)) {
            val sazumi_high = (if (sazumi_small) 26 else 40) * sazumi_density
            val sazumi_wide = if (sazumi_small && sazumi_text.length > 1) 32 * sazumi_density else sazumi_high
            val sazumi_inset = if (sazumi_small) 2 * sazumi_density else 20 * sazumi_density
            val sazumi_right = sazumi_bounds.right - sazumi_inset - sazumi_wide
            val sazumi_left = sazumi_bounds.left + sazumi_inset
            val sazumi_center = sazumi_bounds.centerX() - sazumi_wide / 2
            val sazumi_middle = sazumi_bounds.centerY() - sazumi_high / 2
            val sazumi_top = sazumi_bounds.top
            val sazumi_bottom = sazumi_bounds.bottom - sazumi_high
            for (sazumi_y in listOf(sazumi_middle, sazumi_top, sazumi_bottom, sazumi_top - sazumi_high, sazumi_bounds.bottom)) {
                for (sazumi_x in listOf(
                    sazumi_right, sazumi_left, sazumi_center, sazumi_bounds.left - sazumi_wide, sazumi_bounds.right
                )) {
                    val sazumi_shown_x = sazumi_x.coerceIn(0f, (width - sazumi_wide).coerceAtLeast(0f))
                    val sazumi_shown_y = sazumi_y.coerceIn(0f, (height - sazumi_high).coerceAtLeast(0f))
                    val sazumi_box = RectF(
                        sazumi_shown_x, sazumi_shown_y, sazumi_shown_x + sazumi_wide, sazumi_shown_y + sazumi_high
                    )
                    if (sazumi_used.none { RectF.intersects(it, sazumi_box) }) {
                        return Label(sazumi_text, sazumi_box, sazumi_small)
                    }
                }
            }
        }
        return null
    }

    override fun onDraw(canvas: Canvas) {
        if (sazumi_labels.isEmpty()) return
        getLocationOnScreen(sazumi_place)
        canvas.translate(-sazumi_place[0].toFloat(), -sazumi_place[1].toFloat())
        val sazumi_wait = minOf(20f, 120f / sazumi_labels.size)
        sazumi_labels.forEachIndexed { sazumi_index, sazumi_label ->
            val sazumi_shown = ((sazumi_time - sazumi_index * sazumi_wait) / 80f).coerceIn(0f, 1f)
            if (sazumi_shown == 0f) return@forEachIndexed
            val sazumi_box = sazumi_label.sazumi_box
            val sazumi_radius = (if (sazumi_label.sazumi_small) 9 else 14) * sazumi_density
            val sazumi_scale = 0.8f + 0.2f * sazumi_shown
            sazumi_fill.alpha = (255 * sazumi_shown).toInt()
            sazumi_ink.alpha = sazumi_fill.alpha
            sazumi_ink.textSize = (if (sazumi_label.sazumi_small) 15 else 22) * sazumi_density
            canvas.save()
            canvas.scale(sazumi_scale, sazumi_scale, sazumi_box.centerX(), sazumi_box.centerY())
            canvas.drawRoundRect(sazumi_box, sazumi_radius, sazumi_radius, sazumi_fill)
            val sazumi_line = sazumi_box.centerY() - (sazumi_ink.ascent() + sazumi_ink.descent()) / 2
            canvas.drawText(sazumi_label.sazumi_text, sazumi_box.centerX(), sazumi_line, sazumi_ink)
            canvas.restore()
        }
    }
}
