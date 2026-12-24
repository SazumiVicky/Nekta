package com.sazumi.nekta

import android.app.AppOpsManager
import com.sazumi.nekta.data.GuideStep
import com.sazumi.nekta.data.guideStep
import org.junit.Assert.assertEquals
import org.junit.Test

class GuideStepTest {
    @Test
    fun followsDetectedMode() {
        assertEquals(GuideStep.Try, guideStep(AppOpsManager.MODE_ERRORED, true, false, false))
        assertEquals(GuideStep.Allow, guideStep(AppOpsManager.MODE_ERRORED, true, true, false))
        assertEquals(GuideStep.Allow, guideStep(AppOpsManager.MODE_IGNORED, true, true, true))
        assertEquals(GuideStep.Enable, guideStep(AppOpsManager.MODE_ALLOWED, true, true, true))
    }

    @Test
    fun followsProgressWhenModeIsHidden() {
        assertEquals(GuideStep.Enable, guideStep(null, false, false, false))
        assertEquals(GuideStep.Try, guideStep(null, true, false, false))
        assertEquals(GuideStep.Allow, guideStep(null, true, true, false))
        assertEquals(GuideStep.Enable, guideStep(null, true, true, true))
    }
}
