package com.sazumi.nekta.ui

import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.sazumi.nekta.data.NektaSettings
import com.sazumi.nekta.data.NektaStore
import com.sazumi.nekta.data.describeMap
import com.sazumi.nekta.data.placePanel

@Composable
private fun talkBackOn(): Boolean {
    val sazumi_context = LocalContext.current
    val sazumi_manager = remember { sazumi_context.getSystemService(AccessibilityManager::class.java) }
    var sazumi_on by remember { mutableStateOf(sazumi_manager.isTouchExplorationEnabled) }
    DisposableEffect(sazumi_manager) {
        val sazumi_listener = AccessibilityManager.TouchExplorationStateChangeListener { sazumi_on = it }
        sazumi_manager.addTouchExplorationStateChangeListener(sazumi_listener)
        onDispose { sazumi_manager.removeTouchExplorationStateChangeListener(sazumi_listener) }
    }
    return sazumi_on
}

@Composable
fun HomeScreen(
    sazumi_settings: NektaSettings,
    sazumi_rotation: Int,
    sazumi_running: Boolean,
    sazumi_button_on_top: Boolean,
    sazumi_on_start: () -> Unit,
    sazumi_open: (Page) -> Unit
) {
    val sazumi_talkback = talkBackOn()
    var sazumi_warned by remember { mutableStateOf(false) }
    BoxWithConstraints {
        val sazumi_wide = maxWidth >= 600.dp && maxWidth > maxHeight
        val sazumi_hero_height = (maxHeight - 508.dp).coerceIn(290.dp, 336.dp)
        ScreenFrame(
            sazumi_button_on_top = sazumi_button_on_top,
            sazumi_top_space = 28.dp,
            sazumi_gap = 16.dp,
            sazumi_max_width = if (sazumi_wide) 960.dp else 560.dp,
            sazumi_button = {
                FilledButton(
                    if (sazumi_running) "Stop Nekta" else "Start Nekta",
                    Modifier.fillMaxWidth()
                ) {
                    sazumi_warned = !sazumi_settings.sazumi_has_mode
                    if (sazumi_running) {
                        NektaStore.update { it.copy(sazumi_active = false) }
                    } else if (sazumi_settings.sazumi_has_mode) {
                        sazumi_on_start()
                    }
                }
            }
        ) {
            HomeBar(sazumi_open)
            if (sazumi_wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Hero(sazumi_settings, sazumi_rotation, Modifier.weight(1f).heightIn(min = 336.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.weight(1f)) {
                        HomeControls(sazumi_settings, sazumi_talkback, sazumi_warned, sazumi_open)
                    }
                }
            } else {
                Hero(sazumi_settings, sazumi_rotation, Modifier.heightIn(min = sazumi_hero_height))
                HomeControls(sazumi_settings, sazumi_talkback, sazumi_warned, sazumi_open)
            }
        }
    }
}

@Composable
private fun HomeBar(sazumi_open: (Page) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Nekta", style = titleStyle(26, 1.4f, -0.02f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircleButton(NektaIcons.sazumi_info, "About") { sazumi_open(Page.About) }
            CircleButton(NektaIcons.sazumi_settings, "Settings", 22.dp) { sazumi_open(Page.Settings) }
        }
    }
}

@Composable
private fun Hero(sazumi_settings: NektaSettings, sazumi_rotation: Int, sazumi_modifier: Modifier) {
    val sazumi_config = LocalConfiguration.current
    val sazumi_turned = sazumi_rotation % 2 == 1
    val sazumi_width = (if (sazumi_turned) sazumi_config.screenHeightDp else sazumi_config.screenWidthDp).toFloat()
    val sazumi_height = (if (sazumi_turned) sazumi_config.screenWidthDp else sazumi_config.screenHeightDp).toFloat()
    val sazumi_map = sazumi_settings.sazumi_map
    val sazumi_place = remember(sazumi_settings, sazumi_width, sazumi_height) {
        placePanel(
            sazumi_map,
            sazumi_settings.sazumi_side,
            sazumi_width,
            sazumi_height,
            sazumi_settings.sazumi_panel_height
        )
    }
    val sazumi_pad = remember(sazumi_place) {
        sazumi_place.sazumi_area.scaled(1f / sazumi_width, 1f / sazumi_height)
    }
    val sazumi_side = sazumi_place.sazumi_edge.name.lowercase()
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = sazumi_modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(sazumi_coral)
    ) {
        Text(
            text = "Half a screen is enough",
            style = titleStyle(34, 1.04f, -0.025f),
            color = sazumi_ink,
            modifier = Modifier
                .padding(start = 22.dp, top = 22.dp, end = 22.dp)
                .widthIn(max = 300.dp)
                .semantics { heading() }
        )
        HomeArt(
            sazumi_map,
            sazumi_pad,
            "Map of your screen. ${describeMap(sazumi_map)}. The touchpad is at the $sazumi_side."
        )
    }
}

@Composable
private fun HomeControls(
    sazumi_settings: NektaSettings,
    sazumi_talkback: Boolean,
    sazumi_warned: Boolean,
    sazumi_open: (Page) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Text(
            describeMap(sazumi_settings.sazumi_map),
            style = bodyStyle(15),
            color = sazumi_muted,
            modifier = Modifier.weight(1f)
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .pressable(RoundedCornerShape(14.dp)) { sazumi_open(Page.Test) }
                .heightIn(min = 48.dp)
        ) {
            Text(
                text = if (sazumi_settings.sazumi_map == null) "Test screen" else "Test again",
                style = bodyStyle(15, FontWeight.SemiBold).copy(textDecoration = TextDecoration.Underline)
            )
        }
    }
    if (sazumi_warned && !sazumi_settings.sazumi_has_mode) {
        Text(
            text = "Turn on Touchpad, Voice or Floating buttons first.",
            style = bodyStyle(15, FontWeight.Medium),
            color = sazumi_coral,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
    if (sazumi_talkback) {
        Text(
            text = "TalkBack is on. Its touch gestures can clash with the Nekta touchpad.",
            style = bodyStyle(15, FontWeight.Medium),
            color = sazumi_coral,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
    Card {
        SwitchRow("Touchpad", "Move a cursor over the broken part", sazumi_settings.sazumi_pad) { sazumi_on ->
            NektaStore.update { it.copy(sazumi_pad = sazumi_on) }
        }
        SwitchRow("Voice", "Say \"Buka WhatsApp\"", sazumi_settings.sazumi_voice) { sazumi_on ->
            NektaStore.update { it.copy(sazumi_voice = sazumi_on) }
        }
        SwitchRow("Floating buttons", "Back, Home and Recent", sazumi_settings.sazumi_keys) { sazumi_on ->
            NektaStore.update { it.copy(sazumi_keys = sazumi_on) }
        }
    }
}
