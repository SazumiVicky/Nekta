package com.sazumi.nekta.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.sazumi.nekta.service.NektaService

class VoiceActivity : ComponentActivity() {
    private var sazumi_asked = false
    private var sazumi_started = false
    private var sazumi_waiting = false

    private val sazumi_request = registerForActivityResult(ActivityResultContracts.RequestPermission()) { sazumi_granted ->
        showPanel()
        if (!sazumi_granted) {
            val sazumi_blocked = !shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)
            NektaService.sazumi_current.value?.sazumi_voice?.denied(sazumi_blocked)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        if (sazumi_started || isFinishing) return
        val sazumi_voice = NektaService.sazumi_current.value?.sazumi_voice
        val sazumi_volume = intent.getIntExtra(sazumi_volume_key, 0)
        when {
            sazumi_volume != 0 -> {
                sazumi_started = true
                getSystemService(AudioManager::class.java)
                    .adjustStreamVolume(AudioManager.STREAM_MUSIC, sazumi_volume, AudioManager.FLAG_SHOW_UI)
                finish()
            }
            sazumi_voice == null -> finish()
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> {
                sazumi_started = true
                sazumi_voice.listen(this)
            }
            !sazumi_asked -> {
                sazumi_asked = true
                sazumi_waiting = true
                NektaService.sazumi_current.value?.hideAll()
                sazumi_request.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    private fun showPanel() {
        if (!sazumi_waiting) return
        sazumi_waiting = false
        NektaService.sazumi_current.value?.openVoice()
    }

    override fun onDestroy() {
        super.onDestroy()
        showPanel()
    }

    override fun onStop() {
        super.onStop()
        if (sazumi_started && !isFinishing) {
            NektaService.sazumi_current.value?.sazumi_voice?.cancel()
            finish()
        }
    }

    companion object {
        private const val sazumi_volume_key = "volume"

        fun open(sazumi_context: Context, sazumi_volume: Int = 0) = sazumi_context.startActivity(
            Intent(sazumi_context, VoiceActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                .putExtra(sazumi_volume_key, sazumi_volume)
        )
    }
}
