package com.example.mymusic.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymusic.player.AudioFxManager
import com.example.mymusic.ui.PlayerUiState
import kotlin.math.roundToInt

private val Accent = Color(0xFFFFC46B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EqualizerSheet(
    state: PlayerUiState,
    onDismiss: () -> Unit,
    onSetEnabled: (Boolean) -> Unit,
    onSetPreset: (Int) -> Unit,
    onSetBand: (Int, Int) -> Unit,
    onSetBass: (Int) -> Unit,
    onSetReverb: (Int) -> Unit
) {
    val range = AudioFxManager.bandLevelRange
    val freqs = AudioFxManager.centerFreqsHz
    val presets = AudioFxManager.presets
    val count = if (AudioFxManager.bandCount > 0) AudioFxManager.bandCount else 5
    // Touching any control switches the equalizer on, so the change can be heard.
    fun enable() { if (!state.eqEnabled) onSetEnabled(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF121317),
        contentColor = Color.White,
        dragHandle = null
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .navigationBarsPadding().padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Equalizer", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (state.eqEnabled) "On" else "Off", fontSize = 12.sp, color = Color.White.copy(alpha = 0.55f))
                }
                Switch(
                    checked = state.eqEnabled,
                    onCheckedChange = onSetEnabled,
                    colors = SwitchDefaults.colors(checkedTrackColor = Accent, checkedThumbColor = Color(0xFF2A1C05))
                )
            }
            if (!AudioFxManager.available) {
                Text("Play a song first, then open the equalizer again.", color = Accent, fontSize = 12.sp)
            }
            Spacer(Modifier.height(14.dp))
            Chips(listOf("Custom" to -1) + presets.mapIndexed { i, name -> name to i }, state.eqPreset) {
                enable(); onSetPreset(it)
            }
            Spacer(Modifier.height(16.dp))

            Column(
                Modifier.fillMaxWidth().alpha(if (state.eqEnabled) 1f else 0.45f)
                    .clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.05f))
                    .padding(vertical = 16.dp, horizontal = 8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (i in 0 until count) {
                        val level = state.eqBandLevelsMb.getOrNull(i) ?: 0
                        val hz = freqs.getOrNull(i)
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("%+d".format(level / 100), fontSize = 11.sp, color = Accent)
                            Spacer(Modifier.height(8.dp))
                            BandSlider(level, range.first, range.second) { enable(); onSetBand(i, it) }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = when {
                                    hz == null -> "${i + 1}"
                                    hz >= 1000 -> "${hz / 1000}k"
                                    else -> "$hz"
                                },
                                fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Row {
                Text("Bass boost", fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text("${state.bassBoost / 10}%", fontSize = 13.sp, color = Accent)
            }
            Slider(
                value = state.bassBoost.toFloat(),
                onValueChange = { enable(); onSetBass(it.toInt()) },
                valueRange = 0f..1000f,
                colors = SliderDefaults.colors(thumbColor = Accent, activeTrackColor = Accent, inactiveTrackColor = Color.White.copy(alpha = 0.15f))
            )
            Spacer(Modifier.height(8.dp))
            Text("Reverb", fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            // Numbers are Android's PresetReverb values.
            Chips(
                listOf("None" to 0, "Small room" to 1, "Medium room" to 2, "Large room" to 3, "Medium hall" to 4, "Large hall" to 5, "Plate" to 6),
                state.reverbPreset
            ) { enable(); onSetReverb(it) }
        }
    }
}

@Composable
private fun Chips(items: List<Pair<String, Int>>, selected: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        items.forEach { (label, value) ->
            val active = value == selected
            Box(
                Modifier.padding(end = 8.dp).clip(RoundedCornerShape(999.dp))
                    .background(if (active) Accent else Color.White.copy(alpha = 0.08f))
                    .clickable { onPick(value) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) { Text(label, fontSize = 12.sp, color = if (active) Color(0xFF2A1C05) else Color.White) }
        }
    }
}

/** Vertical slider: drag or tap to set the level. */
@Composable
private fun BandSlider(level: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    val change by rememberUpdatedState(onChange)
    fun valueAt(y: Float, height: Int): Int =
        (max - (y / height).coerceIn(0f, 1f) * (max - min)).roundToInt()

    Canvas(
        Modifier.width(40.dp).height(170.dp)
            .pointerInput(min, max) { detectTapGestures { change(valueAt(it.y, size.height)) } }
            .pointerInput(min, max) {
                detectVerticalDragGestures { pointer, _ ->
                    pointer.consume()
                    change(valueAt(pointer.position.y, size.height))
                }
            }
    ) {
        val trackWidth = 6.dp.toPx()
        val x = size.width / 2f
        val fraction = ((level - min).toFloat() / (max - min).coerceAtLeast(1)).coerceIn(0f, 1f)
        val y = size.height * (1f - fraction)
        val middle = size.height / 2f
        drawRoundRect(Color.White.copy(alpha = 0.12f), Offset(x - trackWidth / 2, 0f), Size(trackWidth, size.height), CornerRadius(trackWidth))
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Accent, Color(0xFFFF8A5B))),
            topLeft = Offset(x - trackWidth / 2, minOf(y, middle)),
            size = Size(trackWidth, kotlin.math.abs(middle - y)),
            cornerRadius = CornerRadius(trackWidth)
        )
        drawCircle(Color.White, radius = 9.dp.toPx(), center = Offset(x, y))
        drawCircle(Accent, radius = 4.dp.toPx(), center = Offset(x, y))
    }
}