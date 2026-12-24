package com.sazumi.nekta.ui

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sazumi.nekta.BuildConfig
import com.sazumi.nekta.data.GuideStep
import com.sazumi.nekta.data.NektaSettings
import com.sazumi.nekta.data.NektaStore
import com.sazumi.nekta.data.PadSide
import com.sazumi.nekta.data.guideStep
import kotlin.math.min

private fun Context.open(sazumi_intent: Intent): Boolean = try {
    startActivity(sazumi_intent)
    true
} catch (sazumi_error: RuntimeException) {
    false
}

@Composable
fun AboutScreen(sazumi_button_on_top: Boolean, sazumi_on_back: () -> Unit) {
    val sazumi_context = LocalContext.current
    var sazumi_no_mail by remember { mutableStateOf(false) }
    ScreenFrame(
        sazumi_button_on_top = sazumi_button_on_top,
        sazumi_top_space = 20.dp,
        sazumi_gap = 14.dp,
        sazumi_button = { FilledButton("Back to Home", Modifier.fillMaxWidth(), sazumi_on_click = sazumi_on_back) },
        sazumi_footer = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
            ) {
                Text("Made by Viki", style = bodyStyle(15, FontWeight.SemiBold))
                Text("PT Sazumi Cloud Inc.", style = bodyStyle(15), color = sazumi_muted, textAlign = TextAlign.Center)
            }
        }
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(sazumi_coral)
        ) {
            val sazumi_scale = min(1f, maxWidth.value / 350f)
            Box(
                Modifier
                    .matchParentSize()
                    .wrapContentSize(Alignment.BottomEnd, unbounded = true)
            ) {
                AboutCat(sazumi_scale, Modifier.offset(x = 34.dp * sazumi_scale, y = 12.dp * sazumi_scale))
            }
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .heightIn(min = 226.dp)
                    .padding(22.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .padding(bottom = 14.dp)
                        .widthIn(max = 170.dp * sazumi_scale)
                ) {
                    Text(
                        text = "Nekta",
                        style = titleStyle(46, 1f, -0.03f),
                        color = sazumi_ink,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Use your phone when part of the screen is broken",
                        style = bodyStyle(17, FontWeight.Medium, 1.3f),
                        color = sazumi_ink
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .background(sazumi_ink, RoundedCornerShape(17.dp))
                        .heightIn(min = 34.dp)
                        .padding(horizontal = 14.dp)
                ) {
                    Text("Version ${BuildConfig.VERSION_NAME}", style = bodyStyle(14, FontWeight.SemiBold))
                }
            }
        }
        SectionTitle("Your privacy")
        Card(8.dp) {
            InfoRow(NektaIcons.sazumi_cursor, "Accessibility permission", "Lets Nekta move the cursor and tap.")
            InfoRow(NektaIcons.sazumi_lock, "Nothing is saved", "Not your screen, not your words.")
            InfoRow(
                NektaIcons.sazumi_mic,
                "Microphone",
                "On only after you press Speak. Uses your phone's speech service."
            )
        }
        val sazumi_shape = RoundedCornerShape(28.dp)
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .pressable(sazumi_shape) {
                    sazumi_no_mail = !sazumi_context.open(Intent(Intent.ACTION_SENDTO, "mailto:root@sazu.me".toUri()))
                }
                .background(sazumi_panel, sazumi_shape)
                .heightIn(min = 64.dp)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            IconView(NektaIcons.sazumi_mail, sazumi_sky)
            Column(Modifier.weight(1f)) {
                Text("Get help", style = bodyStyle(16, FontWeight.SemiBold))
                Text(
                    if (sazumi_no_mail) "No email app found. Write to root@sazu.me" else "root@sazu.me",
                    style = bodyStyle(15),
                    color = sazumi_muted
                )
            }
            IconView(NektaIcons.sazumi_next, sazumi_muted, 20.dp)
        }
    }
}

@Composable
fun SettingsScreen(sazumi_settings: NektaSettings, sazumi_on_back: () -> Unit) {
    ScreenFrame(
        sazumi_button_on_top = false,
        sazumi_top_space = 28.dp,
        sazumi_gap = 16.dp,
        sazumi_button = null
    ) {
        BackHeader("Settings", sazumi_on_back)
        SectionTitle("Touchpad")
        Card {
            ChoiceRow("Position", PadSide.entries.map { it.name }, sazumi_settings.sazumi_side.ordinal) { sazumi_pick ->
                NektaStore.update { it.copy(sazumi_side = PadSide.entries[sazumi_pick]) }
            }
            ChoiceRow("Size", listOf("Small", "Medium", "Large"), sazumi_settings.sazumi_size) { sazumi_pick ->
                NektaStore.update { it.copy(sazumi_size = sazumi_pick) }
            }
        }
        SectionTitle("Cursor")
        Card {
            ChoiceRow("Cursor speed", listOf("Slow", "Normal", "Fast"), sazumi_settings.sazumi_speed) { sazumi_pick ->
                NektaStore.update { it.copy(sazumi_speed = sazumi_pick) }
            }
            ChoiceRow("Cursor size", listOf("Small", "Medium", "Large"), sazumi_settings.sazumi_cursor) { sazumi_pick ->
                NektaStore.update { it.copy(sazumi_cursor = sazumi_pick) }
            }
        }
        SectionTitle("Voice")
        Card {
            ChoiceRow(
                "Voice language",
                listOf("Indonesia", "English"),
                if (sazumi_settings.sazumi_english) 1 else 0
            ) { sazumi_pick ->
                NektaStore.update { it.copy(sazumi_english = sazumi_pick == 1) }
            }
            SwitchRow("Spoken replies", "Read the answer aloud", sazumi_settings.sazumi_speak) { sazumi_on ->
                NektaStore.update { it.copy(sazumi_speak = sazumi_on) }
            }
        }
        SectionTitle("Touch")
        Card {
            SwitchRow("Vibration", "A short buzz when Nekta presses", sazumi_settings.sazumi_vibrate) { sazumi_on ->
                NektaStore.update { it.copy(sazumi_vibrate = sazumi_on) }
            }
            SwitchRow(
                "Block ghost touches",
                "Ignore touches in the broken part while Nekta is on",
                sazumi_settings.sazumi_block
            ) { sazumi_on ->
                NektaStore.update { it.copy(sazumi_block = sazumi_on) }
            }
        }
        Text(
            text = "To stop Nekta from any app, press and hold the arrow at the end of the panel.",
            style = bodyStyle(15),
            color = sazumi_muted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

private fun Context.openAppManagement(sazumi_direct: Boolean): Boolean {
    val sazumi_main = (packageManager.getLaunchIntentForPackage("com.android.settings") ?: Intent(Settings.ACTION_SETTINGS))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    val sazumi_list = Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)
    val sazumi_info = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri())
    val sazumi_path = if (sazumi_direct) arrayOf(sazumi_main, sazumi_list, sazumi_info) else arrayOf(sazumi_main, sazumi_list)
    return try {
        startActivities(sazumi_path)
        true
    } catch (sazumi_error: RuntimeException) {
        open(sazumi_main)
    }
}

private fun Context.restrictedMode(): Int? {
    if (Build.VERSION.SDK_INT < 33) return AppOpsManager.MODE_ALLOWED
    return try {
        getSystemService(AppOpsManager::class.java)
            .checkOpNoThrow("android:access_restricted_settings", Process.myUid(), packageName)
    } catch (sazumi_error: RuntimeException) {
        null
    }
}

private fun Context.fromFile(): Boolean {
    if (Build.VERSION.SDK_INT < 33) return false
    return try {
        packageManager.getInstallSourceInfo(packageName).packageSource in listOf(
            PackageInstaller.PACKAGE_SOURCE_LOCAL_FILE,
            PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE
        )
    } catch (sazumi_error: PackageManager.NameNotFoundException) {
        true
    }
}

@Composable
private fun PermissionCard() {
    Card(8.dp) {
        InfoRow(
            NektaIcons.sazumi_cursor,
            "Nekta needs the Accessibility permission",
            "It is used to move the cursor, press for you and find buttons on the screen when you give a voice command."
        )
        InfoRow(NektaIcons.sazumi_lock, "Nothing is saved or sent", "Nekta has no internet access.")
    }
}

@Composable
private fun GuideRow(sazumi_row: GuideStep, sazumi_now: GuideStep, sazumi_title: String, sazumi_note: String) {
    val sazumi_done = sazumi_row < sazumi_now
    val sazumi_active = sazumi_row == sazumi_now
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                stateDescription = if (sazumi_done) "Done" else if (sazumi_active) "Current step" else "Later"
            }
            .padding(horizontal = 18.dp, vertical = 11.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .background(
                    if (sazumi_done) sazumi_sky else if (sazumi_active) sazumi_coral else sazumi_track,
                    RoundedCornerShape(16.dp)
                )
        ) {
            if (sazumi_done) {
                IconView(NektaIcons.sazumi_check, sazumi_ink, 20.dp)
            } else {
                Text(
                    "${sazumi_row.ordinal + 1}",
                    style = bodyStyle(16, FontWeight.SemiBold),
                    color = if (sazumi_active) sazumi_ink else sazumi_cream
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp)
        ) {
            Text(
                sazumi_title,
                style = bodyStyle(17, FontWeight.SemiBold),
                color = if (sazumi_active) sazumi_cream else sazumi_muted
            )
            if (sazumi_active) Text(sazumi_note, style = bodyStyle(15), color = sazumi_muted)
        }
    }
}

@Composable
fun GuideScreen(sazumi_button_on_top: Boolean, sazumi_on_back: () -> Unit) {
    val sazumi_context = LocalContext.current
    val sazumi_can_block = Build.VERSION.SDK_INT >= 33
    var sazumi_failed by remember { mutableStateOf(false) }
    var sazumi_tried by rememberSaveable { mutableStateOf(false) }
    var sazumi_denied by rememberSaveable { mutableStateOf(false) }
    var sazumi_opened by rememberSaveable { mutableStateOf(false) }
    var sazumi_step by rememberSaveable {
        mutableStateOf(guideStep(sazumi_context.restrictedMode(), sazumi_context.fromFile(), false, false))
    }
    var sazumi_blocked by rememberSaveable { mutableStateOf(sazumi_step != GuideStep.Enable) }

    fun openSettings() {
        sazumi_failed = !sazumi_context.open(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        if (!sazumi_failed) sazumi_tried = true
    }

    fun openApps(sazumi_direct: Boolean) {
        sazumi_failed = !sazumi_context.openAppManagement(sazumi_direct)
        if (!sazumi_failed) sazumi_opened = true
    }

    fun confirmDenied() {
        sazumi_denied = true
        sazumi_step = guideStep(sazumi_context.restrictedMode(), sazumi_context.fromFile(), true, sazumi_opened)
    }

    val sazumi_asking = sazumi_step == GuideStep.Try && sazumi_tried

    LifecycleResumeEffect(Unit) {
        val sazumi_mode = sazumi_context.restrictedMode()
        val sazumi_waited = sazumi_step == GuideStep.Allow && sazumi_opened
        sazumi_step = guideStep(sazumi_mode, sazumi_context.fromFile(), sazumi_denied, sazumi_opened)
        if (sazumi_waited && sazumi_mode == AppOpsManager.MODE_ALLOWED) openSettings()
        if (sazumi_step != GuideStep.Enable) sazumi_blocked = true
        onPauseOrDispose { }
    }
    ScreenFrame(
        sazumi_button_on_top = sazumi_button_on_top,
        sazumi_top_space = 28.dp,
        sazumi_gap = 16.dp,
        sazumi_button = {
            FilledButton(
                when {
                    sazumi_asking -> "Yes, access was denied"
                    sazumi_step == GuideStep.Allow && sazumi_opened -> "Open app list"
                    sazumi_step == GuideStep.Allow -> "Open Nekta in App management"
                    sazumi_tried -> "Open Accessibility"
                    else -> "I agree, open Accessibility"
                },
                Modifier.fillMaxWidth()
            ) {
                when {
                    sazumi_asking -> confirmDenied()
                    sazumi_step == GuideStep.Allow -> openApps(!sazumi_opened)
                    else -> openSettings()
                }
            }
        }
    ) {
        BackHeader("Turn on Nekta", sazumi_on_back)
        if (sazumi_failed) {
            Text(
                "Settings did not open. Open your phone's Settings and look for it there.",
                style = bodyStyle(15, FontWeight.Medium),
                color = sazumi_coral
            )
        }
        if (!sazumi_tried) PermissionCard()
        if (sazumi_blocked) {
            Text(
                when {
                    sazumi_asking -> "Did the message \"App was denied access\" appear?"
                    sazumi_step == GuideStep.Try -> "Android asks for one extra step on this phone."
                    sazumi_step == GuideStep.Enable -> "One step left. Turn on Nekta."
                    sazumi_opened -> "Not allowed yet. Choose Nekta in the app list this time."
                    else -> "Now allow Nekta in App management."
                },
                style = bodyStyle(17, FontWeight.SemiBold),
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
            Card(8.dp) {
                GuideRow(
                    GuideStep.Try, sazumi_step, "Try to turn on Nekta",
                    "Open Accessibility, choose Nekta and turn it on. Wait until Android says \"App was denied access\" (Aplikasi tidak diberi akses). The three dots for step 2 appear only after this message. Close it and come back here."
                )
                GuideRow(
                    GuideStep.Allow, sazumi_step, "Allow restricted settings",
                    "Nekta opens its own page in App management (Manajemen aplikasi). Press the three dots in the top corner or scroll to the bottom, choose \"Allow restricted settings\" (Izinkan setelan terbatas) and confirm with your PIN. Come back here and Nekta checks it for you."
                )
                GuideRow(
                    GuideStep.Enable, sazumi_step, "Turn on Nekta in Accessibility",
                    "Open Accessibility again, choose Nekta and turn it on. Nekta starts by itself."
                )
            }
        } else {
            SectionTitle("In settings")
            Card(8.dp) {
                Step(1, "Open Installed apps or Downloaded apps, then choose Nekta.")
                Step(2, "Turn it on and allow it. Come back here and Nekta starts by itself.")
            }
        }
        if (sazumi_asking) OtherButton("Not yet, open Accessibility") { openSettings() }
        if (sazumi_step == GuideStep.Allow) {
            Text(
                "No three dots? Go back once to the app list and choose Nekta there. Still missing? Try to turn on Nekta in Accessibility once more.",
                style = bodyStyle(15),
                color = sazumi_muted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            OtherButton("Open Accessibility") { openSettings() }
        }
        if (sazumi_can_block && sazumi_step == GuideStep.Enable && sazumi_tried) {
            Text(
                "Did Android deny access? Allow restricted settings (Izinkan setelan terbatas) in Settings, Apps, App management, Nekta first.",
                style = bodyStyle(15),
                color = sazumi_muted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            OtherButton("Open App management") { openApps(false) }
        }
        if (sazumi_tried) PermissionCard()
        SectionTitle("If a button is in the broken part")
        Card(8.dp) {
            InfoRow(NektaIcons.sazumi_recent, "Turn the phone", "The button moves to another part of the screen.")
            InfoRow(NektaIcons.sazumi_cursor, "Use a mouse", "Connect a USB mouse with an OTG cable.")
        }
    }
}

@Composable
private fun OtherButton(sazumi_label: String, sazumi_on_click: () -> Unit) = FilledButton(
    sazumi_label,
    Modifier.fillMaxWidth(),
    sazumi_fill = sazumi_panel,
    sazumi_color = sazumi_cream,
    sazumi_height = 56.dp,
    sazumi_on_click = sazumi_on_click
)

@Composable
private fun Step(sazumi_number: Int, sazumi_text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 11.dp)
    ) {
        Text(
            text = "$sazumi_number",
            style = bodyStyle(16, FontWeight.SemiBold),
            color = sazumi_sky,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 24.dp)
        )
        Text(sazumi_text, style = bodyStyle(16), modifier = Modifier.weight(1f))
    }
}
