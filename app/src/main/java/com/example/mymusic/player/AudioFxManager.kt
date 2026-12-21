package com.example.mymusic.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb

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
    @Volatile var available: Boolean = false
        private set
    @Volatile var lastError: String? = null
        private set

    @Synchronized
    fun attach(sessionId: Int) {
        if (sessionId == 0 || sessionId == audioSessionId) return
        release()
        audioSessionId = sessionId
        runCatching {
            equalizer = Equalizer(0, sessionId)
            bassBoost = BassBoost(0, sessionId)
            reverb = PresetReverb(0, sessionId)
            val eq = equalizer!!
            bandCount = eq.numberOfBands.toInt()
            bandLevelRange = eq.bandLevelRange[0].toInt() to eq.bandLevelRange[1].toInt()
            centerFreqsHz = (0 until bandCount).map { eq.getCenterFreq(it.toShort()) / 1000 }
            presets = (0 until eq.numberOfPresets.toInt()).map { eq.getPresetName(it.toShort()) }
            available = true
            lastError = null
            if (state.bandLevelsMb.isEmpty()) {
                state = state.copy(bandLevelsMb = (0 until bandCount).map { eq.getBandLevel(it.toShort()).toInt() })
            }
            applyState(state)
        }.onFailure { e -> available = false; lastError = e.message }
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
        runCatching {
            bassBoost?.enabled = newState.enabled
            val strength = newState.bassBoost.coerceIn(0, 1000)
            bassBoost?.setStrength(strength.toShort())
        }
        runCatching {
            reverb?.enabled = newState.enabled
            reverb?.preset = newState.reverbPreset
        }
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
    }
}
