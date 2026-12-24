package com.sazumi.nekta.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.graphics.Region
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

class ScreenItem(val sazumi_node: AccessibilityNodeInfo, val sazumi_bounds: Rect, val sazumi_parts: List<String>)

class ScreenReader(private val sazumi_service: AccessibilityService) {
    val sazumi_items = mutableListOf<ScreenItem>()
    val sazumi_floating = mutableListOf<Rect>()
    private val sazumi_covers = mutableListOf<Rect>()
    private var sazumi_budget = 2500

    fun read(sazumi_width: Int, sazumi_height: Int) {
        if (Build.VERSION.SDK_INT >= 33) sazumi_service.clearCache()
        val sazumi_screen = Rect(0, 0, sazumi_width, sazumi_height)
        val sazumi_windows = sazumi_service.windows.filter { it.type != AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY }
        val sazumi_apps = sazumi_windows.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
        val sazumi_app = sazumi_apps.firstOrNull { it.isFocused } ?: sazumi_apps.firstOrNull()
        for (sazumi_window in sazumi_windows) {
            val sazumi_bounds = Rect()
            sazumi_window.getBoundsInScreen(sazumi_bounds)
            if (sazumi_window.type == AccessibilityWindowInfo.TYPE_SYSTEM) {
                val sazumi_touch = if (Build.VERSION.SDK_INT >= 30) {
                    Region().also { sazumi_window.getRegionInScreen(it) }.bounds
                } else {
                    sazumi_bounds
                }
                if (sazumi_touch.width() < sazumi_width / 2 && sazumi_touch.height() < sazumi_height / 2) {
                    sazumi_floating += Rect(sazumi_touch)
                }
            }
            val sazumi_useful = when (sazumi_window.type) {
                AccessibilityWindowInfo.TYPE_APPLICATION -> sazumi_window == sazumi_app
                AccessibilityWindowInfo.TYPE_INPUT_METHOD -> true
                AccessibilityWindowInfo.TYPE_SYSTEM -> sazumi_bounds.height() > sazumi_height * 0.4f
                else -> false
            }
            if (!sazumi_useful) continue
            val sazumi_root = sazumi_window.root ?: continue
            walk(sazumi_root, sazumi_screen)
            sazumi_covers += sazumi_bounds
        }
    }

    private fun walk(sazumi_node: AccessibilityNodeInfo, sazumi_screen: Rect) {
        if (sazumi_budget-- <= 0 || !sazumi_node.isVisibleToUser || sazumi_node.isPassword) return
        if (sazumi_node.isClickable && sazumi_node.isEnabled) {
            val sazumi_bounds = Rect()
            sazumi_node.getBoundsInScreen(sazumi_bounds)
            val sazumi_seen = sazumi_bounds.intersect(sazumi_screen) &&
                sazumi_bounds.width() > 12 && sazumi_bounds.height() > 12 &&
                sazumi_covers.none { it.contains(sazumi_bounds.centerX(), sazumi_bounds.centerY()) } &&
                sazumi_items.none { it.sazumi_bounds == sazumi_bounds }
            if (sazumi_seen) {
                val sazumi_parts = mutableListOf<String>()
                collect(sazumi_node, sazumi_parts, true)
                sazumi_items += ScreenItem(sazumi_node, sazumi_bounds, sazumi_parts)
            }
        }
        for (sazumi_index in 0 until sazumi_node.childCount) {
            sazumi_node.getChild(sazumi_index)?.let { walk(it, sazumi_screen) }
        }
    }

    private fun collect(sazumi_node: AccessibilityNodeInfo, sazumi_parts: MutableList<String>, sazumi_first: Boolean) {
        if (sazumi_budget-- <= 0 || sazumi_node.isPassword) return
        if (!sazumi_first && sazumi_node.isClickable) return
        listOf(sazumi_node.text, sazumi_node.contentDescription).forEach { sazumi_text ->
            if (!sazumi_text.isNullOrBlank()) sazumi_parts += sazumi_text.toString()
        }
        for (sazumi_index in 0 until sazumi_node.childCount) {
            sazumi_node.getChild(sazumi_index)?.let { collect(it, sazumi_parts, false) }
        }
    }
}
