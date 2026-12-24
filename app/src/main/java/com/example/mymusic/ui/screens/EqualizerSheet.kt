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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.mymusic.player.AudioFxManager
import com.example.mymusic.ui.PlayerUiState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// Colours follow the app theme (they change with the player face you pick).
private val Accent: Color @Composable get() = LocalHeaderTheme.current.accent
private val AccentEnd: Color @Composable get() = lerp(LocalHeaderTheme.current.accent, Color.White, 0.30f)
private val OnAccent = Color(0xFF14110C)
private val Background: Color @Composable get() = lerp(LocalHeaderTheme.current.band, Color.Black, 0.88f)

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
    // Reading this makes the screen redraw when the audio effects finish attaching.
    @Suppress("UNUSED_VARIABLE")
    val fxRevision = AudioFxManager.revision

    val range = AudioFxManager.bandLevelRange
    val freqs = AudioFxManager.centerFreqsHz
    val presets = AudioFxManager.presets
    val count = if (AudioFxManager.bandCount > 0) AudioFxManager.bandCount else 5
    val levels = List(count) { i ->
        state.eqBandLevelsMb.getOrNull(i) ?: AudioFxManager.state.bandLevelsMb.getOrNull(i) ?: 0
    }
    val ready = AudioFxManager.available
    val bassOk = !ready || AudioFxManager.bassAvailable
    val reverbOk = !ready || AudioFxManager.reverbAvailable

    // Touching any control switches the equalizer on, so the change is heard straight away.
    fun enable() { if (!state.eqEnabled) onSetEnabled(true) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = Background) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                // ---- Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Equalizer", fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Text(
                            text = if (!ready) "Not ready yet"
                            else listOfNotNull("$count bands", "bass boost".takeIf { AudioFxManager.bassAvailable }, "reverb".takeIf { AudioFxManager.reverbAvailable })
                                .joinToString("  ·  "),
                            fontSize = 12.sp, color = Color.White.copy(alpha = 0.55f)
                        )
                    }
                    Switch(
                        checked = state.eqEnabled,
                        onCheckedChange = onSetEnabled,
                        colors = SwitchDefaults.colors(checkedTrackColor = Accent, checkedThumbColor = OnAccent)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(999.dp))
                        .background(if (ready && state.eqEnabled) Accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.07f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(8.dp).clip(CircleShape)
                            .background(if (ready && state.eqEnabled) Accent else Color.White.copy(alpha = 0.35f))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            !ready -> "Waiting for a song to start"
                            state.eqEnabled -> "On. Changes are applied to the music right now"
                            else -> "Off. Touch any control to switch it on"
                        },
                        fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f)
                    )
                }

                if (!ready) {
                    Spacer(Modifier.height(12.dp))
                    EqCard {
                        Text("The equalizer isn't ready yet.", color = Accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Press play on any song. The equalizer connects to the music as soon as it starts.",
                            color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp
                        )
                        AudioFxManager.lastError?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // ---- Presets
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Presets", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Row(
                        Modifier.clip(RoundedCornerShape(999.dp)).background(Color.White.copy(alpha = 0.08f))
                            .clickable {
                                enable()
                                for (i in 0 until count) onSetBand(i, 0)
                                onSetBass(0)
                                onSetReverb(0)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", color = Color.White, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Chips(listOf("Custom" to -1) + presets.mapIndexed { i, name -> name to i }, state.eqPreset) {
                    enable(); onSetPreset(it)
                }

                Spacer(Modifier.height(16.dp))

                // ---- Curve and band sliders
                Column(Modifier.alpha(if (state.eqEnabled) 1f else 0.5f)) {
                    EqCard {
                        ResponseCurve(levels, range.first, range.second)
                    }
                    Spacer(Modifier.height(12.dp))
                    EqCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            for (i in 0 until count) {
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = formatDb(levels[i]),
                                        fontSize = 12.sp,
                                        color = if (levels[i] == 0) Color.White.copy(alpha = 0.55f) else Accent,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.clip(RoundedCornerShape(6.dp))
                                            .clickable { enable(); onSetBand(i, 0) }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    BandSlider(levels[i], range.first, range.second) { enable(); onSetBand(i, it) }
                                    Spacer(Modifier.height(8.dp))
                                    Text(formatHz(freqs.getOrNull(i), i), fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Drag a band up or down. Tap its number to set it back to 0.",
                            fontSize = 11.sp, color = Color.White.copy(alpha = 0.4f)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ---- Bass boost
                EqCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Bass boost", color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text(if (bassOk) "${state.bassBoost / 10}%" else "Not supported", color = Accent, fontSize = 13.sp)
                    }
                    Slider(
                        value = state.bassBoost.toFloat(),
                        onValueChange = { enable(); onSetBass(it.toInt()) },
                        valueRange = 0f..1000f,
                        enabled = bassOk,
                        colors = SliderDefaults.colors(
                            thumbColor = Accent, activeTrackColor = Accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.15f)
                        )
                    )
                }

                Spacer(Modifier.height(12.dp))

                // ---- Reverb
                EqCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Reverb", color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        if (!reverbOk) Text("Not supported", color = Accent, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    // The numbers are Android's own reverb presets.
                    Chips(
                        listOf("None" to 0, "Small room" to 1, "Medium room" to 2, "Large room" to 3, "Medium hall" to 4, "Large hall" to 5, "Plate" to 6),
                        state.reverbPreset
                    ) { if (reverbOk) { enable(); onSetReverb(it) } }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Reverb only works on some phones. If you hear no change, your phone doesn't allow it.",
                        fontSize = 11.sp, color = Color.White.copy(alpha = 0.4f)
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun EqCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Accent.copy(alpha = 0.07f)).padding(16.dp),
        content = content
    )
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
            ) { Text(label, fontSize = 12.sp, color = if (active) OnAccent else Color.White) }
        }
    }
}

/** A smooth line through all the bands, so the shape of the sound is easy to see. */
@Composable
private fun ResponseCurve(levels: List<Int>, min: Int, max: Int) {
    val accent = Accent
    val accentEnd = AccentEnd
    val top = "+${max / 100} dB"
    val bottom = "${min / 100} dB"
    Box(Modifier.fillMaxWidth().height(96.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val pad = 10.dp.toPx()
            val w = size.width - pad * 2
            val h = size.height
            val mid = h / 2f
            val half = h / 2f - 8.dp.toPx()
            val span = (maxOf(abs(min), abs(max))).coerceAtLeast(1)

            // Guide lines: top, centre (0 dB) and bottom.
            drawLine(Color.White.copy(alpha = 0.12f), Offset(0f, mid), Offset(size.width, mid), 1.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, mid - half), Offset(size.width, mid - half), 1.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, mid + half), Offset(size.width, mid + half), 1.dp.toPx())

            if (levels.size < 2) return@Canvas
            val pts = levels.mapIndexed { i, l ->
                Offset(pad + w * i / (levels.size - 1), mid - (l.toFloat() / span).coerceIn(-1f, 1f) * half)
            }
            // Catmull-Rom curve drawn as Bezier pieces.
            val line = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                for (i in 0 until pts.size - 1) {
                    val p0 = pts[maxOf(i - 1, 0)]
                    val p1 = pts[i]
                    val p2 = pts[i + 1]
                    val p3 = pts[minOf(i + 2, pts.size - 1)]
                    cubicTo(
                        p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
                        p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
                        p2.x, p2.y
                    )
                }
            }
            val fill = Path().apply {
                addPath(line)
                lineTo(pts.last().x, mid)
                lineTo(pts.first().x, mid)
                close()
            }
            drawPath(fill, Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), Color.Transparent)))
            drawPath(line, Brush.horizontalGradient(listOf(accent, accentEnd)), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            pts.forEach { drawCircle(Color.White, 4.dp.toPx(), it) }
        }
        Text(top, fontSize = 10.sp, color = Color.White.copy(alpha = 0.4f), modifier = Modifier.align(Alignment.TopStart))
        Text(bottom, fontSize = 10.sp, color = Color.White.copy(alpha = 0.4f), modifier = Modifier.align(Alignment.BottomStart))
    }
}

/** Vertical slider. Drag it or tap where you want the level. Snaps to half a decibel and to 0. */
@Composable
private fun BandSlider(level: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    val accent = Accent
    val accentEnd = AccentEnd
    val change by rememberUpdatedState(onChange)

    fun valueAt(y: Float, height: Int, edge: Float): Int {
        val travel = (height - edge * 2).coerceAtLeast(1f)
        val raw = max - ((y - edge) / travel).coerceIn(0f, 1f) * (max - min)
        if (abs(raw) < 60f) return 0
        return ((raw / 50f).roundToInt() * 50).coerceIn(min, max)
    }

    Canvas(
        Modifier.width(44.dp).height(190.dp)
            .pointerInput(min, max) {
                detectTapGestures { change(valueAt(it.y, size.height, 12.dp.toPx())) }
            }
            .pointerInput(min, max) {
                detectVerticalDragGestures(
                    onDragStart = { change(valueAt(it.y, size.height, 12.dp.toPx())) }
                ) { pointer, _ ->
                    pointer.consume()
                    change(valueAt(pointer.position.y, size.height, 12.dp.toPx()))
                }
            }
    ) {
        val edge = 12.dp.toPx()
        val trackWidth = 6.dp.toPx()
        val x = size.width / 2f
        val fraction = ((level - min).toFloat() / (max - min).coerceAtLeast(1)).coerceIn(0f, 1f)
        val y = edge + (size.height - edge * 2) * (1f - fraction)
        val middle = size.height / 2f

        drawRoundRect(Color.White.copy(alpha = 0.12f), Offset(x - trackWidth / 2, edge), Size(trackWidth, size.height - edge * 2), CornerRadius(trackWidth))
        // Little tick at 0 dB.
        drawLine(Color.White.copy(alpha = 0.35f), Offset(x - 12.dp.toPx(), middle), Offset(x + 12.dp.toPx(), middle), 1.dp.toPx())
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(accent, accentEnd)),
            topLeft = Offset(x - trackWidth / 2, minOf(y, middle)),
            size = Size(trackWidth, abs(middle - y)),
            cornerRadius = CornerRadius(trackWidth)
        )
        drawCircle(accent.copy(alpha = 0.25f), 15.dp.toPx(), Offset(x, y))
        drawCircle(Color.White, 10.dp.toPx(), Offset(x, y))
        drawCircle(accent, 4.dp.toPx(), Offset(x, y))
    }
}

private fun formatDb(levelMb: Int): String {
    if (levelMb == 0) return "0"
    return if (levelMb % 100 == 0) String.format(Locale.US, "%+d", levelMb / 100)
    else String.format(Locale.US, "%+.1f", levelMb / 100f)
}

private fun formatHz(hz: Int?, index: Int): String = when {
    hz == null -> "${index + 1}"
    hz >= 1000 -> if (hz % 1000 == 0) "${hz / 1000}k" else String.format(Locale.US, "%.1fk", hz / 1000f)
    else -> "$hz"
}
