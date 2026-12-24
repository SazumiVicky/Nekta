package com.sazumi.nekta.service

import android.accessibilityservice.AccessibilityButtonController
import android.accessibilityservice.AccessibilityService
import androidx.annotation.RequiresApi

@RequiresApi(26)
class SystemButton(
    sazumi_service: AccessibilityService,
    sazumi_on_click: () -> Unit,
    sazumi_on_ready: () -> Unit
) {
    private val sazumi_controller = sazumi_service.accessibilityButtonController
    private val sazumi_callback = object : AccessibilityButtonController.AccessibilityButtonCallback() {
        override fun onClicked(controller: AccessibilityButtonController) = sazumi_on_click()

        override fun onAvailabilityChanged(controller: AccessibilityButtonController, available: Boolean) {
            if (available) sazumi_on_ready()
        }
    }

    init {
        sazumi_controller.registerAccessibilityButtonCallback(sazumi_callback)
    }

    fun ready() = sazumi_controller.isAccessibilityButtonAvailable

    fun close() = sazumi_controller.unregisterAccessibilityButtonCallback(sazumi_callback)
}
