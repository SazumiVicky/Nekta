package com.sazumi.nekta.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sazumi.nekta.data.NektaStore
import com.sazumi.nekta.data.PadSide
import com.sazumi.nekta.data.buttonOnTop
import com.sazumi.nekta.service.NektaService
import com.sazumi.nekta.service.PanelMode

enum class Page { Home, Test, Settings, About, Guide }

val sazumi_ease = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

@Composable
private fun panelSpace(sazumi_service: NektaService?): PaddingValues {
    val sazumi_state = sazumi_service?.sazumi_state ?: return PaddingValues(0.dp)
    val sazumi_place = sazumi_state.sazumi_placement
    val sazumi_large = sazumi_state.sazumi_mode == PanelMode.Pad || sazumi_state.sazumi_mode == PanelMode.Voice
    if (!sazumi_large || sazumi_place == null) return PaddingValues(0.dp)
    val sazumi_config = LocalConfiguration.current
    val sazumi_area = sazumi_place.sazumi_area
    val sazumi_low = (sazumi_config.screenHeightDp - sazumi_area.sazumi_top).coerceIn(0f, sazumi_config.screenHeightDp * 0.6f)
    val sazumi_side = sazumi_area.sazumi_width.coerceAtMost(sazumi_config.screenWidthDp * 0.5f)
    return when (sazumi_place.sazumi_edge) {
        PadSide.Top -> PaddingValues(top = sazumi_area.sazumi_bottom.coerceAtMost(sazumi_config.screenHeightDp * 0.6f).dp)
        PadSide.Left -> if (sazumi_config.screenWidthDp >= 600) PaddingValues(start = sazumi_side.dp)
        else PaddingValues(bottom = sazumi_low.dp)
        PadSide.Right -> if (sazumi_config.screenWidthDp >= 600) PaddingValues(end = sazumi_side.dp)
        else PaddingValues(bottom = sazumi_low.dp)
        else -> PaddingValues(bottom = sazumi_low.dp)
    }
}

@Composable
fun NektaApp() {
    val sazumi_loaded by NektaStore.sazumi_settings.collectAsStateWithLifecycle()
    val sazumi_service by NektaService.sazumi_current.collectAsStateWithLifecycle()
    val sazumi_settings = sazumi_loaded ?: return
    var sazumi_page by rememberSaveable { mutableStateOf(Page.Home) }
    LocalConfiguration.current
    val sazumi_rotation = LocalView.current.display?.rotation ?: 0
    val sazumi_on_top = buttonOnTop(sazumi_settings.sazumi_map?.rotated(sazumi_rotation))
    val sazumi_distance = with(LocalDensity.current) { 24.dp.roundToPx() }

    fun startNekta() {
        if (sazumi_service == null) sazumi_page = Page.Guide
        else NektaStore.update { it.copy(sazumi_active = true) }
    }

    LaunchedEffect(sazumi_service, sazumi_page) {
        if (sazumi_page == Page.Guide && sazumi_service != null) {
            NektaStore.update { it.copy(sazumi_active = true) }
            sazumi_page = Page.Home
        }
    }
    LifecycleResumeEffect(sazumi_service) {
        sazumi_service?.showAgain()
        onPauseOrDispose { }
    }
    BackHandler(sazumi_page != Page.Home) { sazumi_page = Page.Home }
    Box(
        Modifier
            .fillMaxSize()
            .background(sazumi_ink)
            .padding(if (sazumi_page == Page.Test) PaddingValues(0.dp) else panelSpace(sazumi_service))
    ) {
        AnimatedContent(
            targetState = sazumi_page,
            transitionSpec = {
                val sazumi_sign = if (targetState == Page.Home) -1 else 1
                (slideInHorizontally(tween(320, easing = sazumi_ease)) { sazumi_sign * sazumi_distance } +
                    scaleIn(tween(320, easing = sazumi_ease), initialScale = 0.97f) +
                    fadeIn(tween(320, easing = sazumi_ease))) togetherWith
                    (slideOutHorizontally(tween(320, easing = sazumi_ease)) { -sazumi_sign * sazumi_distance } +
                        fadeOut(tween(320, easing = sazumi_ease)))
            },
            label = "page"
        ) { sazumi_shown ->
            when (sazumi_shown) {
                Page.Home -> HomeScreen(
                    sazumi_settings = sazumi_settings,
                    sazumi_rotation = sazumi_rotation,
                    sazumi_running = sazumi_service != null && sazumi_settings.sazumi_active && sazumi_settings.sazumi_has_mode,
                    sazumi_button_on_top = sazumi_on_top,
                    sazumi_on_start = { startNekta() },
                    sazumi_open = { sazumi_page = it }
                )
                Page.Test -> ScreenTestScreen { sazumi_page = Page.Home }
                Page.Settings -> SettingsScreen(sazumi_settings) { sazumi_page = Page.Home }
                Page.About -> AboutScreen(sazumi_on_top) { sazumi_page = Page.Home }
                Page.Guide -> GuideScreen(sazumi_on_top) { sazumi_page = Page.Home }
            }
        }
    }
}
