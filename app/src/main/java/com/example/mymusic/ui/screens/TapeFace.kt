package com.example.mymusic.ui.screens

import android.R
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mymusic.Song
import com.example.mymusic.ui.PlaybackMode
import kotlin.math.abs
import kotlin.math.sin

private val Cream = Color(0xFFEFEBE1)
private val Ink = Color(0xFF222327)
private val LcdBack = Color(0xFFA9B89C)
private val LcdInk = Color(0xFF232B20)
private val StripeBlue = Color(0xFF7F9BE0)
private val StripePink = Color(0xFFE87BAE)
private val StripeTeal = Color(0xFF2CCACC)

/** A see-through cassette whose reels turn while the music plays. */
@Composable
internal fun TapeFace(state: FaceState, actions: FaceActions, modifier: Modifier = Modifier) {
    val spin = rememberSpin(state.isPlaying, 110f)
    val battery = rememberBatteryPercent()
    val progress = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
    val title = state.song?.title ?: "No song selected"
    val artist = state.song?.artist ?: "Unknown Artist"

    Column(
        modifier = modifier
            .fillMaxSize()
                .background(Color(0xFF17181C))
            .statusBarsPadding()
            .background(Cream)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BackArrow(Ink, actions.onBack)
            Spacer(Modifier.weight(1f))
            ModeButton(state.mode, Ink.copy(alpha = 0.55f), Color(0xFFD9363E), actions.onCycleMode)
            FavoriteButton(state.favorite, Ink, actions.onToggleFavorite)
            GearButton(Ink, actions.onOptions)
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            Canvas(
                Modifier.fillMaxSize().semantics { contentDescription = "Cassette: $title by $artist" }
            ) {
                drawCassette(spin.floatValue, progress, title, artist)
            }
            //Screw(30f, Modifier.align(Alignment.TopStart))
            //Screw(-50f, Modifier.align(Alignment.TopEnd))
            //Screw(75f, Modifier.align(Alignment.BottomStart))
            //Screw(10f, Modifier.align(Alignment.BottomEnd))
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            TapeKey("PREVIOUS", Color(0xFF73A6C4), KeyIcon.PREVIOUS, actions.onPrevious, Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            TapeKey("NEXT", Color(0xFF73A6C4), KeyIcon.NEXT, actions.onNext, Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            TapeKey(
                "PLAY / PAUSE", Color(0xFFEE4A50),
                if (state.isPlaying) KeyIcon.PAUSE else KeyIcon.PLAY,
                actions.onPlayPause, Modifier.weight(1f)
            )
        }

        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Stripes(Modifier.weight(1f))
            Text(
                "  THE TAPE RECORDER WITH SPINNING TAPE  ",
                color = Ink, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp
            )
            Stripes(Modifier.weight(1f))
        }

        Lcd(state, progress, battery, spin.floatValue, actions.onSeek)
        Text(
            "CONTROL OF THE TIME",
            color = Ink, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
            modifier = Modifier.padding(vertical = 5.dp)
        )
    }
}

@Composable
private fun Stripes(modifier: Modifier) {
    Canvas(modifier.height(8.dp)) {
        drawLine(StripeTeal, Offset(0f, size.height * 0.2f), Offset(size.width, size.height * 0.2f), 2.dp.toPx())
        drawLine(StripePink, Offset(0f, size.height * 0.8f), Offset(size.width, size.height * 0.8f), 2.dp.toPx())
    }
}

private enum class KeyIcon { PREVIOUS, NEXT, PLAY, PAUSE }

@Composable
private fun TapeKey(caption: String, color: Color, icon: KeyIcon, onClick: () -> Unit, modifier: Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = RoundedCornerShape(10.dp)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(caption, color = Ink, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.fillMaxWidth().height(54.dp)
                .background(Color(0xFFD5D0C4), shape)
                .padding(3.dp)
        ) {
            Canvas(
                Modifier.fillMaxSize()
                    .offset(y = if (pressed) 2.dp else 0.dp)
                    .shadow(if (pressed) 1.dp else 4.dp, shape)
                    .clip(shape)
                    .background(color)
                    .clickable(source, null, role = Role.Button, onClickLabel = caption, onClick = onClick)
                    .semantics { contentDescription = caption }
            ) {
                // Bevel: light on top, shade underneath.
                drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.3f), Color.Transparent, Color.Black.copy(alpha = 0.22f))))
                val s = size.height * 0.20f
                val c = center
                fun triangle(x: Float, dir: Float) {
                    drawPath(Path().apply {
                        moveTo(x - s * 0.5f * dir, c.y - s * 0.75f)
                        lineTo(x + s * 0.5f * dir, c.y)
                        lineTo(x - s * 0.5f * dir, c.y + s * 0.75f)
                        close()
                    }, Color.White)
                }
                fun bar(x: Float, w: Float) = drawRect(Color.White, Offset(x - w / 2, c.y - s * 0.75f), Size(w, s * 1.5f))
                when (icon) {
                    KeyIcon.PREVIOUS -> { bar(c.x - s * 1.15f, s * 0.25f); triangle(c.x - s * 0.45f, -1f); triangle(c.x + s * 0.55f, -1f) }
                    KeyIcon.NEXT -> { triangle(c.x - s * 0.55f, 1f); triangle(c.x + s * 0.45f, 1f); bar(c.x + s * 1.15f, s * 0.25f) }
                    KeyIcon.PLAY -> triangle(c.x, 1.4f)
                    KeyIcon.PAUSE -> { bar(c.x - s * 0.4f, s * 0.45f); bar(c.x + s * 0.4f, s * 0.45f) }
                }
            }
        }
    }
}

/** Green screen with title, times, a segmented position bar and a status line. */
@Composable
private fun Lcd(state: FaceState, progress: Float, battery: Int, phase: Float, onSeek: (Long) -> Unit) {
    val latestSeek by rememberUpdatedState(onSeek)
    val duration by rememberUpdatedState(state.durationMs)
    var drag by remember { mutableStateOf<Float?>(null) }
    val shown = drag ?: progress
    val mono = TextStyle(color = LcdInk, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)

    Column(
        Modifier.fillMaxWidth()
            .background(Color(0xFF2C2D30), RoundedCornerShape(10.dp))
            .padding(5.dp)
            .background(LcdBack, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        MarqueeTitle(
            "${state.song?.title ?: "NO SONG"} — ${state.song?.artist ?: "PICK ONE"}  ♫".uppercase(),
            mono.copy(fontSize = 14.sp)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(formatDuration((shown * state.durationMs).toLong()), style = mono)
            Canvas(
                Modifier.weight(1f).padding(horizontal = 8.dp).height(26.dp)
                    .semantics { contentDescription = "Song position" }
                    .pointerInput(Unit) {
                        detectTapGestures { latestSeek(((it.x / size.width).coerceIn(0f, 1f) * duration).toLong()) }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f) },
                            onDragEnd = { drag?.let { f -> latestSeek((f * duration).toLong()) }; drag = null },
                            onDragCancel = { drag = null }
                        ) { change, _ ->
                            change.consume()
                            drag = (change.position.x / size.width).coerceIn(0f, 1f)
                        }
                    }
            ) {
                val count = 48
                val step = size.width / count
                for (i in 0 until count) {
                    val lit = (i + 0.5f) / count <= shown
                    drawRect(LcdInk.copy(alpha = if (lit) 0.95f else 0.18f), Offset(i * step, size.height * 0.25f), Size(step * 0.6f, size.height * 0.5f))
                }
                drawRect(LcdInk, Offset((size.width * shown - 1.dp.toPx()).coerceAtLeast(0f), size.height * 0.12f), Size(2.dp.toPx(), size.height * 0.76f))
            }
            Text(formatDuration(state.durationMs), style = mono)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("BATT $battery%", style = mono)
            Spacer(Modifier.weight(1f))
            Text(if (state.isPlaying) "PLAYING" else "PAUSED", style = mono)
            Spacer(Modifier.weight(1f))
            Text("C'60", style = mono)
            Spacer(Modifier.width(10.dp))
            Canvas(Modifier.width(64.dp).height(16.dp)) {
                val step = size.width / 14
                for (i in 0 until 14) {
                    val level = if (state.isPlaying) {
                        0.2f + 0.8f * abs(sin(Math.toRadians((phase * 7 + i * 53).toDouble())).toFloat())
                    } else 0.15f
                    drawRect(LcdInk, Offset(i * step, size.height * (1 - level)), Size(step * 0.65f, size.height * level))
                }
            }
        }
    }
}

// The cassette is drawn on a 905 x 1318 grid and scaled to fit.
private const val GRID_W = 905f
private const val GRID_H = 1318f

private fun DrawScope.drawCassette(spin: Float, progress: Float, title: String, artist: String) {
    val scale = minOf(size.width / GRID_W, size.height / GRID_H)
    withTransform({
        translate((size.width - GRID_W * scale) / 2f, (size.height - GRID_H * scale) / 2f)
        scale(scale, scale, Offset.Zero)
    }) {
        // Recess and shell.
        drawRoundRect(Color(0xFFCFCABD), Offset(-14f, -14f), Size(GRID_W + 28f, GRID_H + 28f), CornerRadius(70f))
        drawRoundRect(Color(0xFF17191F), Offset.Zero, Size(GRID_W, GRID_H), CornerRadius(56f))
        drawRoundRect(Color(0xFF2B2E37), Offset(18f, 18f), Size(GRID_W - 36f, GRID_H - 36f), CornerRadius(36f))

        // Left label strip with colour stripes.
        drawRect(Color(0xFF1C2033), Offset(70f, 36f), Size(135f, 1246f))
        listOf(StripeBlue, StripePink, StripeTeal).forEachIndexed { i, c ->
            drawRect(c, Offset(93f + i * 24f, 20f), Size(16f, 280f))
            drawRect(c, Offset(93f + i * 24f, 928f), Size(16f, 370f))
        }
        sideText("WALK·MAN", 150f, 612f, 108f, Color.White, bold = true)
        sideText("DEBASTAB DESIGN", 186f, 170f, 27f, Color.White)
        sideText("STEREO CASSETTE PLAYER", 188f, 1130f, 25f, Color.White)

        // Tape: the top reel empties while the bottom one fills.
        val top = Offset(361f, 351f)
        val bottom = Offset(361f, 971f)
        clipRect(204f, 30f, 515f, 1288f) {
            listOf(top to 285f - 110f * progress, bottom to 175f + 110f * progress).forEach { (c, r) ->
                drawCircle(Color(0xFF4A342D), r, c)
                var ring = 150f
                while (ring < r) {
                    drawCircle(Color.White.copy(alpha = 0.05f), ring, c, style = Stroke(3f))
                    ring += 14f
                }
                drawCircle(Color(0xFF2A1C18), r, c, style = Stroke(5f))
            }
        }
        reel(top, spin)
        reel(bottom, spin)
        drawMovingTape(
            progress = progress,
            spin = spin
        )

        // Tick window between the reels.
        drawRoundRect(Color(0x33FFFFFF), Offset(245f, 505f), Size(230f, 312f), CornerRadius(14f), style = Stroke(4f))
        val tick = Color.White.copy(alpha = 0.55f)
        drawLine(tick, Offset(361f, 520f), Offset(361f, 800f), 3f)
        for (i in 0..8) {
            val half = if (i == 4) 42f else 28f
            drawLine(tick, Offset(361f - half, 520f + i * 35f), Offset(361f + half, 520f + i * 35f), 3f)
        }
        label("STEREO", 351f, 1240f, 46f, Color.White)

        // Paper label with the song written on it.
        drawRoundRect(Color(0xFFF6E7B8), Offset(515f, 80f), Size(146f, 1158f), CornerRadius(16f))
        drawLine(Color(0xFF8A7F5C), Offset(636f, 112f), Offset(636f, 1200f), 3f)
        sideText("A", 564f, 1200f, 48f, Ink)
        sideText("C'60", 564f, 160f, 40f, Ink)
        sideText(fit(artist, 18), 610f, 955f, 40f, Color(0xFF1F2470))
        sideText(fit(title, 24), 610f, 455f, 40f, Color(0xFF1F2470))

        // Clear mechanism on the right.
        val clear = Path().apply {
            moveTo(682f, 265f); lineTo(880f, 218f); lineTo(892f, 1088f); lineTo(682f, 1040f); close()
        }
        drawPath(clear, Color(0x26FFFFFF))
        drawPath(clear, Color(0x66FFFFFF), style = Stroke(4f))
        drawLine(Color(0x55FFFFFF), Offset(700f, 360f), Offset(800f, 650f), 5f)
        drawLine(Color(0x55FFFFFF), Offset(700f, 950f), Offset(800f, 660f), 5f)
        drawRoundRect(Color(0x33FFFFFF), Offset(798f, 540f), Size(72f, 230f), CornerRadius(8f))
        drawRoundRect(Color(0xFF6B3F31), Offset(842f, 630f), Size(24f, 62f), CornerRadius(6f))
        listOf(336f, 970f).forEach { y ->
            drawCircle(Color(0xFF0C0D10), 30f, Offset(840f, y))
            drawCircle(Color(0xFF55585F), 9f, Offset(840f, y))
        }
        listOf(474f, 846f).forEach { y ->
            drawRoundRect(Color(0xFF0C0D10), Offset(800f, y), Size(52f, 46f), CornerRadius(16f))
        }
        roller(Offset(795f, 155f), spin * 1.6f)
        roller(Offset(795f, 1165f), spin * 1.6f)
        // Tape running round the rollers.
        //drawLine(Color(0xFF6B3F31), Offset(852f, 165f), Offset(852f, 1158f), 6f)
        //drawLine(Color(0xFF6B3F31), Offset(361f, 66f), Offset(795f, 100f), 5f)
        //drawLine(Color(0xFF6B3F31), Offset(350f, 1145f), Offset(795f, 1220f), 4f)//1256


        listOf(Offset(52f, 56f), Offset(853f, 56f), Offset(52f, 1262f), Offset(853f, 1262f), Offset(748f, 660f))
            .forEachIndexed { i, p -> crossScrew(p, 20f + i * 31f) }

        // Plastic glare.
        drawRoundRect(
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent, Color.Transparent, Color.White.copy(alpha = 0.07f)), Offset.Zero, Offset(GRID_W, GRID_H)),
            Offset.Zero, Size(GRID_W, GRID_H), CornerRadius(56f)
        )
        drawRoundRect(Color.White.copy(alpha = 0.25f), Offset(30f, 30f), Size(GRID_W - 60f, GRID_H - 60f), CornerRadius(30f), style = Stroke(3f))
    }
}

private fun DrawScope.drawMovingTape(
    progress: Float,
    spin: Float
) {
    val tapeColor = Color(0xFF6B3F31)
    val tapeHighlight = Color(0xFF9A6550)

    // Roller centres
    val topCenter = Offset(795f, 155f)
    val bottomCenter = Offset(795f, 1165f)

    // Roller radii
    val rollerRadius = 60f

    // A and F move together on the same vertical axis.
    // Their vertical separation remains constant.
    val reelX = 360f  //topReel.x + topRadius
    val adj = 67f + 110f * progress  //Actual progress offset
    val d = 1075f // distance of A and F

    val A = Offset(reelX, adj)
    val F = Offset(reelX, adj+d)

    // Calculate points on the upper roller circumference.
    // B and C are positioned around the left side of the roller.
    val B = Offset(
        topCenter.x,
        topCenter.y - rollerRadius
    )

    val C = Offset(
        topCenter.x + rollerRadius,
        topCenter.y
    )

    // Calculate points on the lower roller circumference.
    // D and E are positioned around the left side of the roller.
    val D = Offset(
        bottomCenter.x + rollerRadius,
        bottomCenter.y
    )

    val E = Offset(
        bottomCenter.x,
        bottomCenter.y + rollerRadius
    )

    // One continuous tape path.
    val tapePath = Path().apply {
        moveTo(A.x, A.y)

        // A -> B
        lineTo(B.x, B.y)

        // B -> C: upper-right quarter circle
        arcTo(
            rect = androidx.compose.ui.geometry.Rect(
                topCenter.x - rollerRadius,
                topCenter.y - rollerRadius,
                topCenter.x + rollerRadius,
                topCenter.y + rollerRadius
            ),
            startAngleDegrees = -90f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false
        )

        // C -> D
        lineTo(D.x, D.y)

        // D -> E: lower-right quarter circle
        arcTo(
            rect = androidx.compose.ui.geometry.Rect(
                bottomCenter.x - rollerRadius,
                bottomCenter.y - rollerRadius,
                bottomCenter.x + rollerRadius,
                bottomCenter.y + rollerRadius
            ),
            startAngleDegrees = 0f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false
        )

        // E -> F
        lineTo(F.x, F.y)
    }
//    drawTapeDebug(
//        points = listOf(
//            "A" to A,
//            "B" to B,
//            "C" to C,
//            "D" to D,
//            "E" to E,
//            "F" to F
//        ),
//        rollerCenters = listOf(
//            topCenter,
//            bottomCenter
//        ),
//        rollerRadius = rollerRadius
//    )

    // Animate gradient based on reel spin.
    val phase = spin % 360f

    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            tapeColor,
            tapeHighlight,
            Color(0xFFD6A18A),
            tapeColor,
            tapeHighlight,
            tapeColor
        ),
        start = Offset(
            x = 250f + phase * 5f,
            y = 100f
        ),
        end = Offset(
            x = 900f + phase * 5f,
            y = 1200f
        ),
        tileMode = TileMode.Mirror
    )

// Main animated tape
    drawPath(
        path = tapePath,
        brush = gradientBrush,
        style = Stroke(
            width = 6f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )

// Subtle highlight
    drawPath(
        path = tapePath,
        color = Color.White.copy(alpha = 0.25f),
        style = Stroke(
            width = 1.5f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

private fun DrawScope.drawTapeDebug(
    points: List<Pair<String, Offset>>,
    rollerCenters: List<Offset>,
    rollerRadius: Float
) {
    // Draw roller boundaries
    rollerCenters.forEach { center ->
        drawCircle(
            color = Color.Cyan.copy(alpha = 0.5f),
            radius = rollerRadius,
            center = center,
            style = Stroke(width = 2f)
        )

        // Roller centre crosshair
        drawLine(
            Color.Cyan,
            Offset(center.x - 12f, center.y),
            Offset(center.x + 12f, center.y),
            2f
        )
        drawLine(
            Color.Cyan,
            Offset(center.x, center.y - 12f),
            Offset(center.x, center.y + 12f),
            2f
        )
    }

    // Draw point markers and labels
    points.forEach { (name, point) ->

        drawCircle(
            color = Color.Yellow,
            radius = 9f,
            center = point
        )

        drawCircle(
            color = Color.Black,
            radius = 9f,
            center = point,
            style = Stroke(width = 2f)
        )

        // Coordinate crosshair
        drawLine(
            Color.Red,
            Offset(point.x - 14f, point.y),
            Offset(point.x + 14f, point.y),
            2f
        )

        drawLine(
            Color.Red,
            Offset(point.x, point.y - 14f),
            Offset(point.x, point.y + 14f),
            2f
        )

        // Point name and coordinates
        label(
            "$name (${point.x.toInt()}, ${point.y.toInt()})",
            point.x + 45f,
            point.y - 15f,
            20f,
            Color.White,
            bold = true
        )
    }
}



private fun DrawScope.reel(c: Offset, spin: Float) {
    drawCircle(Color.Black.copy(alpha = 0.45f), 148f, c + Offset(0f, 8f))
    drawCircle(Brush.linearGradient(listOf(Color.White, Color(0xFFB9BCC1)), c - Offset(140f, 140f), c + Offset(140f, 140f)), 142f, c)
    rotate(spin, c) {
        for (i in 0 until 18) rotate(i * 20f, c) {
            drawRect(Color(0xFF6B6E74), Offset(c.x - 10f, c.y - 130f), Size(20f, 24f))
        }
        drawCircle(Color(0xFFD9DBDF), 98f, c)
        drawCircle(Color(0xFF1A1B20), 76f, c)
        for (i in 0 until 6) rotate(i * 60f, c) {
            drawRect(Color(0xFFECEDEF), Offset(c.x - 12f, c.y - 76f), Size(24f, 26f))
        }
        // The copper clip that holds the tape.
        //drawRoundRect(Color(0xFFB0644E), Offset(c.x + 82f, c.y + 62f), Size(44f, 30f), CornerRadius(6f)) // mysterious rectangles
    }
    drawCircle(Color(0xFF3A3C43), 34f, c)
    drawCircle(Color(0xFFC9CBD0), 13f, c)
}

private fun DrawScope.roller(c: Offset, spin: Float) {
    drawCircle(Color(0xFFDCDEE2), 60f, c)
    drawCircle(Color(0xFF8D9096), 44f, c)
    rotate(spin, c) {
        for (i in 0 until 6) rotate(i * 60f, c) {
            drawLine(Color(0xFFECEDEF), c, c - Offset(0f, 46f), 9f)
        }
    }
    drawCircle(Color(0xFFE4E5E8), 18f, c)
    drawCircle(Color(0xFF55585F), 7f, c)
}

private fun DrawScope.crossScrew(c: Offset, degrees: Float) {
    drawCircle(Color.Black.copy(alpha = 0.5f), 24f, c + Offset(0f, 3f))
    drawCircle(Brush.linearGradient(listOf(Color(0xFFE6E2D6), Color(0xFF6D675A)), c - Offset(22f, 22f), c + Offset(22f, 22f)), 22f, c)
    rotate(degrees, c) {
        drawLine(Color(0xFF2B2924), c - Offset(13f, 0f), c + Offset(13f, 0f), 6f, StrokeCap.Round)
        drawLine(Color(0xFF2B2924), c - Offset(0f, 13f), c + Offset(0f, 13f), 6f, StrokeCap.Round)
    }
}

private fun fit(text: String, max: Int) = if (text.length <= max) text else text.take(max - 1).trimEnd() + "…"

private fun DrawScope.label(
    text: String, x: Float, y: Float, textSize: Float, color: Color,
    bold: Boolean = false, hand: Boolean = false
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        this.textSize = textSize
        textAlign = Paint.Align.CENTER
        typeface = when {
            hand -> Typeface.create("casual", Typeface.NORMAL)
            bold -> Typeface.create("sans-serif-black", Typeface.BOLD)
            else -> Typeface.SANS_SERIF
        }
    }
    drawIntoCanvas { it.nativeCanvas.drawText(text, x, y, paint) }
}

/** Text that reads from bottom to top, centred on (x, y). */
private fun DrawScope.sideText(
    text: String, x: Float, y: Float, textSize: Float, color: Color,
    bold: Boolean = false, hand: Boolean = false
) {
    rotate(-90f, Offset(x, y)) { label(text, x, y, textSize, color, bold, hand) }
}

@Preview(
    name = "Cassette Player Preview",
    showBackground = true,
    backgroundColor = 0xFF17181C,
    showSystemUi = true
)
@Composable
private fun TapeFacePreview() {
    val previewState = FaceState(
        song = Song(
            id = 1L,
            title = "Midnight City",
            artist = "M83",
            albumid = 1L,
            durationMs = 240000L,
            albumName = "Hurry Up, We're Dreaming",
            dateAddedSec = 1735000000L
        ),
        artModel = "",
        fallbackRes = R.drawable.ic_media_play,
        isPlaying = true,
        positionMs = 160000L,//65000
        durationMs = 240000L,
        favorite = true,
        mode = PlaybackMode.NORMAL
    )

    val previewActions = FaceActions(
        onBack = {},
        onCycleMode = {},
        onToggleFavorite = {},
        onOptions = {},
        onPrevious = {},
        onNext = {},
        onPlayPause = {},
        onSeek = {}
    )

    TapeFace(
        state = previewState,
        actions = previewActions
    )
}
