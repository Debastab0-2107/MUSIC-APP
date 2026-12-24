package com.example.mymusic.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

data class EqState(
    val enabled: Boolean = false,
    val bandLevelsMb: List<Int> = emptyList(), // millibels per band
    val preset: Int = -1, // -1 = custom
    val bassBoost: Int = 0, // 0..1000
    val reverbPreset: Short = PresetReverb.PRESET_NONE
)

object AudioFxManager {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var reverb: PresetReverb? = null
    private var audioSessionId: Int = 0

    @Volatile var state: EqState = EqState()
        private set
    @Volatile var bandCount: Int = 0
        private set
    @Volatile var bandLevelRange: Pair<Int, Int> = -1500 to 1500
        private set
    @Volatile var centerFreqsHz: List<Int> = emptyList()
        private set
    @Volatile var presets: List<String> = emptyList()
        private set

    /** The equalizer itself is ready. */
    @Volatile var available: Boolean = false
        private set
    /** Each extra is checked on its own, so one missing extra no longer switches everything off. */
    @Volatile var bassAvailable: Boolean = false
        private set
    @Volatile var reverbAvailable: Boolean = false
        private set
    @Volatile var lastError: String? = null
        private set

    /** Goes up whenever something here changes, so a screen that reads it redraws. */
    var revision by mutableIntStateOf(0)
        private set

    @Synchronized
    fun attach(sessionId: Int) {
        if (sessionId == 0 || sessionId == audioSessionId) return
        release()
        audioSessionId = sessionId
        val problems = mutableListOf<String>()

        equalizer = runCatching { Equalizer(0, sessionId) }
            .onFailure { problems.add("equalizer: ${it.message}") }.getOrNull()
        bassBoost = runCatching { BassBoost(0, sessionId) }
            .onFailure { problems.add("bass boost: ${it.message}") }.getOrNull()
        reverb = runCatching { PresetReverb(0, sessionId) }
            .onFailure { problems.add("reverb: ${it.message}") }.getOrNull()

        equalizer?.let { eq ->
            runCatching {
                bandCount = eq.numberOfBands.toInt()
                bandLevelRange = eq.bandLevelRange[0].toInt() to eq.bandLevelRange[1].toInt()
                centerFreqsHz = (0 until bandCount).map { eq.getCenterFreq(it.toShort()) / 1000 }
                presets = (0 until eq.numberOfPresets.toInt()).map { eq.getPresetName(it.toShort()) }
                if (state.bandLevelsMb.isEmpty()) {
                    state = state.copy(bandLevelsMb = (0 until bandCount).map { eq.getBandLevel(it.toShort()).toInt() })
                }
            }.onFailure { problems.add("equalizer info: ${it.message}") }
        }

        available = equalizer != null && bandCount > 0
        bassAvailable = runCatching { bassBoost?.strengthSupported == true }.getOrDefault(false)
        reverbAvailable = reverb != null
        lastError = problems.joinToString("; ").ifEmpty { null }
        applyState(state)
    }

    @Synchronized
    fun applyState(newState: EqState) {
        state = newState
        val eq = equalizer
        if (eq != null) {
            runCatching {
                eq.enabled = newState.enabled
                if (newState.preset >= 0 && newState.preset < presets.size) {
                    eq.usePreset(newState.preset.toShort())
                    val levels = (0 until bandCount).map { eq.getBandLevel(it.toShort()).toInt() }
                    state = newState.copy(bandLevelsMb = levels)
                } else {
                    newState.bandLevelsMb.forEachIndexed { i, mb ->
                        if (i < bandCount) {
                            val clamped = mb.coerceIn(bandLevelRange.first, bandLevelRange.second)
                            eq.setBandLevel(i.toShort(), clamped.toShort())
                        }
                    }
                }
            }
        }
        if (bassAvailable) {
            runCatching {
                val strength = newState.bassBoost.coerceIn(0, 1000)
                bassBoost?.setStrength(strength.toShort())
                bassBoost?.enabled = newState.enabled && strength > 0
            }
        }
        reverb?.let { r ->
            runCatching {
                r.preset = newState.reverbPreset
                r.enabled = newState.enabled && newState.reverbPreset != PresetReverb.PRESET_NONE
            }
        }
        revision += 1
    }

    fun setEnabled(enabled: Boolean) = applyState(state.copy(enabled = enabled))
    fun setBand(band: Int, mb: Int) {
        val list = state.bandLevelsMb.toMutableList()
        while (list.size <= band) list.add(0)
        list[band] = mb
        applyState(state.copy(bandLevelsMb = list, preset = -1))
    }
    fun setPreset(preset: Int) = applyState(state.copy(preset = preset))
    fun setBass(boost: Int) = applyState(state.copy(bassBoost = boost))
    fun setReverb(preset: Short) = applyState(state.copy(reverbPreset = preset))

    @Synchronized
    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { reverb?.release() }
        equalizer = null; bassBoost = null; reverb = null; audioSessionId = 0
        available = false; bassAvailable = false; reverbAvailable = false
        revision += 1
    }
}
