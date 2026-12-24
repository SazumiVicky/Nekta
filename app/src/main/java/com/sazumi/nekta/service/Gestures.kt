package com.sazumi.nekta.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlin.math.hypot
import kotlin.math.roundToInt

class Gestures(
    private val sazumi_service: AccessibilityService,
    private val sazumi_before: (() -> Unit) -> Unit,
    private val sazumi_after: () -> Unit,
    private val sazumi_failed: () -> Unit
) {
    private val sazumi_handler = Handler(Looper.getMainLooper())

    private fun point(sazumi_x: Float, sazumi_y: Float) = Path().apply {
        moveTo(sazumi_x.roundToInt().coerceAtLeast(0).toFloat(), sazumi_y.roundToInt().coerceAtLeast(0).toFloat())
    }

    private fun line(sazumi_x: Float, sazumi_y: Float, sazumi_to_x: Float, sazumi_to_y: Float) =
        point(sazumi_x, sazumi_y).apply {
            lineTo(
                sazumi_to_x.roundToInt().coerceAtLeast(0).toFloat(),
                sazumi_to_y.roundToInt().coerceAtLeast(0).toFloat()
            )
        }

    private fun send(sazumi_stroke: GestureDescription.StrokeDescription, sazumi_tries: Int, sazumi_done: () -> Unit) {
        val sazumi_gesture = GestureDescription.Builder().addStroke(sazumi_stroke).build()
        val sazumi_callback = object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) = sazumi_done()

            override fun onCancelled(gestureDescription: GestureDescription?) {
                if (sazumi_tries > 0) {
                    sazumi_handler.postDelayed({ send(sazumi_stroke, sazumi_tries - 1, sazumi_done) }, 140)
                } else {
                    stop()
                }
            }
        }
        if (!sazumi_service.dispatchGesture(sazumi_gesture, sazumi_callback, sazumi_handler)) stop()
    }

    private fun stop() {
        sazumi_after()
        sazumi_failed()
    }

    fun tap(sazumi_x: Float, sazumi_y: Float) = sazumi_before {
        send(GestureDescription.StrokeDescription(point(sazumi_x, sazumi_y), 0, 60), 2, sazumi_after)
    }

    fun press(sazumi_x: Float, sazumi_y: Float, sazumi_time: Long, sazumi_done: () -> Unit) = sazumi_before {
        send(GestureDescription.StrokeDescription(point(sazumi_x, sazumi_y), 0, sazumi_time), 1) {
            sazumi_after()
            sazumi_done()
        }
    }

    fun swipe(sazumi_x: Float, sazumi_y: Float, sazumi_to_x: Float, sazumi_to_y: Float) = sazumi_before {
        val sazumi_path = line(sazumi_x, sazumi_y, sazumi_to_x, sazumi_to_y)
        send(GestureDescription.StrokeDescription(sazumi_path, 0, 320), 0, sazumi_after)
    }

    fun drag(sazumi_x: Float, sazumi_y: Float, sazumi_to_x: Float, sazumi_to_y: Float) = sazumi_before {
        val sazumi_path = line(sazumi_x, sazumi_y, sazumi_to_x, sazumi_to_y)
        val sazumi_time = (hypot(sazumi_to_x - sazumi_x, sazumi_to_y - sazumi_y) * 0.8f).toLong().coerceIn(300, 1200)
        if (Build.VERSION.SDK_INT >= 26) {
            val sazumi_down = GestureDescription.StrokeDescription(point(sazumi_x, sazumi_y), 0, 700, true)
            send(sazumi_down, 0) {
                val sazumi_move = sazumi_down.continueStroke(sazumi_path, 0, sazumi_time, true)
                send(sazumi_move, 0) {
                    val sazumi_up = sazumi_move.continueStroke(point(sazumi_to_x, sazumi_to_y), 0, 200, false)
                    send(sazumi_up, 0, sazumi_after)
                }
            }
        } else {
            send(GestureDescription.StrokeDescription(sazumi_path, 0, sazumi_time), 0, sazumi_after)
        }
    }
}
