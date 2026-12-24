package com.sazumi.nekta.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NektaSettings(
    val sazumi_pad: Boolean = true,
    val sazumi_voice: Boolean = true,
    val sazumi_keys: Boolean = false,
    val sazumi_side: PadSide = PadSide.Auto,
    val sazumi_size: Int = 1,
    val sazumi_speed: Int = 1,
    val sazumi_cursor: Int = 1,
    val sazumi_vibrate: Boolean = true,
    val sazumi_block: Boolean = false,
    val sazumi_english: Boolean = false,
    val sazumi_speak: Boolean = false,
    val sazumi_active: Boolean = false,
    val sazumi_map: ScreenMap? = null
) {
    val sazumi_has_mode get() = sazumi_pad || sazumi_voice || sazumi_keys
    val sazumi_panel_height get() = listOf(312f, 356f, 420f)[sazumi_size]
}

private val Context.sazumi_data by preferencesDataStore(
    name = "nekta",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

object NektaStore {
    private val sazumi_scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var sazumi_context: Context
    lateinit var sazumi_settings: StateFlow<NektaSettings?>
        private set

    private val sazumi_key_pad = booleanPreferencesKey("pad")
    private val sazumi_key_voice = booleanPreferencesKey("voice")
    private val sazumi_key_keys = booleanPreferencesKey("keys")
    private val sazumi_key_side = stringPreferencesKey("side")
    private val sazumi_key_size = intPreferencesKey("size")
    private val sazumi_key_speed = intPreferencesKey("speed")
    private val sazumi_key_cursor = intPreferencesKey("cursor")
    private val sazumi_key_vibrate = booleanPreferencesKey("vibrate")
    private val sazumi_key_block = booleanPreferencesKey("block")
    private val sazumi_key_english = booleanPreferencesKey("english")
    private val sazumi_key_speak = booleanPreferencesKey("speak")
    private val sazumi_key_active = booleanPreferencesKey("active")
    private val sazumi_key_map = stringPreferencesKey("map")

    fun start(sazumi_app: Context) {
        sazumi_context = sazumi_app
        sazumi_settings = sazumi_app.sazumi_data.data
            .map { read(it) }
            .stateIn(sazumi_scope, SharingStarted.Eagerly, null)
    }

    fun update(sazumi_change: (NektaSettings) -> NektaSettings) {
        sazumi_scope.launch {
            sazumi_context.sazumi_data.edit { sazumi_saved ->
                val sazumi_new = sazumi_change(read(sazumi_saved))
                sazumi_saved[sazumi_key_pad] = sazumi_new.sazumi_pad
                sazumi_saved[sazumi_key_voice] = sazumi_new.sazumi_voice
                sazumi_saved[sazumi_key_keys] = sazumi_new.sazumi_keys
                sazumi_saved[sazumi_key_side] = sazumi_new.sazumi_side.name
                sazumi_saved[sazumi_key_size] = sazumi_new.sazumi_size
                sazumi_saved[sazumi_key_speed] = sazumi_new.sazumi_speed
                sazumi_saved[sazumi_key_cursor] = sazumi_new.sazumi_cursor
                sazumi_saved[sazumi_key_vibrate] = sazumi_new.sazumi_vibrate
                sazumi_saved[sazumi_key_block] = sazumi_new.sazumi_block
                sazumi_saved[sazumi_key_english] = sazumi_new.sazumi_english
                sazumi_saved[sazumi_key_speak] = sazumi_new.sazumi_speak
                sazumi_saved[sazumi_key_active] = sazumi_new.sazumi_active
                sazumi_new.sazumi_map?.let { sazumi_saved[sazumi_key_map] = it.encode() }
            }
        }
    }

    private fun read(sazumi_saved: Preferences): NektaSettings {
        val sazumi_base = NektaSettings()
        return NektaSettings(
            sazumi_pad = sazumi_saved[sazumi_key_pad] ?: sazumi_base.sazumi_pad,
            sazumi_voice = sazumi_saved[sazumi_key_voice] ?: sazumi_base.sazumi_voice,
            sazumi_keys = sazumi_saved[sazumi_key_keys] ?: sazumi_base.sazumi_keys,
            sazumi_side = PadSide.entries.find { it.name == sazumi_saved[sazumi_key_side] } ?: sazumi_base.sazumi_side,
            sazumi_size = (sazumi_saved[sazumi_key_size] ?: sazumi_base.sazumi_size).coerceIn(0, 2),
            sazumi_speed = (sazumi_saved[sazumi_key_speed] ?: sazumi_base.sazumi_speed).coerceIn(0, 2),
            sazumi_cursor = (sazumi_saved[sazumi_key_cursor] ?: sazumi_base.sazumi_cursor).coerceIn(0, 2),
            sazumi_vibrate = sazumi_saved[sazumi_key_vibrate] ?: sazumi_base.sazumi_vibrate,
            sazumi_block = sazumi_saved[sazumi_key_block] ?: sazumi_base.sazumi_block,
            sazumi_english = sazumi_saved[sazumi_key_english] ?: sazumi_base.sazumi_english,
            sazumi_speak = sazumi_saved[sazumi_key_speak] ?: sazumi_base.sazumi_speak,
            sazumi_active = sazumi_saved[sazumi_key_active] ?: sazumi_base.sazumi_active,
            sazumi_map = ScreenMap.decode(sazumi_saved[sazumi_key_map])
        )
    }
}
