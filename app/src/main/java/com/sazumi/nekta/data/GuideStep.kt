package com.sazumi.nekta.data

import android.app.AppOpsManager

enum class GuideStep { Try, Allow, Enable }

fun guideStep(sazumi_mode: Int?, sazumi_from_file: Boolean, sazumi_denied: Boolean, sazumi_opened: Boolean) = when {
    sazumi_mode == AppOpsManager.MODE_ALLOWED -> GuideStep.Enable
    sazumi_mode == AppOpsManager.MODE_IGNORED -> GuideStep.Allow
    sazumi_mode == null && !sazumi_from_file -> GuideStep.Enable
    !sazumi_denied -> GuideStep.Try
    sazumi_mode == null && sazumi_opened -> GuideStep.Enable
    else -> GuideStep.Allow
}
