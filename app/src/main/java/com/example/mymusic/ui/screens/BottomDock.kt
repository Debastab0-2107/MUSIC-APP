package com.example.mymusic.ui.screens

import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Layout
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.withFrameNanos
import kotlin.math.abs
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mymusic.R
import com.example.mymusic.Song
import com.example.mymusic.ui.ArtworkResolver
import kotlinx.coroutines.delay

/**
 * The two floating pieces at the bottom of the app, over a soft black fade:
 *  - Compact: the now-playing pill and a grid button.
 *  - Expanded (tap the grid button): the cover and Home / Library / Search / Settings.
 *    It goes back to the compact pill by itself after 5 seconds.
 * The two pieces swap sizes with a springy wobble, and the highlight bounces between the four places.
 */
@Composable
fun BottomDock(
    song: Song?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    selectedIndex: Int,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onOpenPlayer: () -> Unit,
    onHome: () -> Unit,
    onLibrary: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalHeaderTheme.current
    var expanded by remember { mutableStateOf(false) }
    var touches by remember { mutableIntStateOf(0) }

    // With no song there is no pill to show, so the menu simply stays.
    val showNav = expanded || song == null

    LaunchedEffect(expanded, touches, selectedIndex) {
        if (expanded) {
            delay(2500)
            expanded = false
        }
    }

    // Main dock morph animation: 0 = compact, 1 = menu.
    val t = animateFloatAsState(
        targetValue = if (showNav) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 420f),
        label = "dockMorph"
    )

    // Jelly wobble on every expand and contract.
    val jelly = remember { Animatable(0f) }
    LaunchedEffect(showNav) {
        jelly.animateTo(0f, spring(dampingRatio = 0.22f, stiffness = 450f), initialVelocity = 9f)
    }
    val jellyLayer = Modifier.graphicsLayer {
        val j = jelly.value
        scaleX = 1f + j * 0.18f
        scaleY = 1f - j * 0.35f
    }

    // These change only twice per animation, so the dock is not rebuilt on every frame.
    val showCompact by remember { derivedStateOf { 1f - t.value * 1.6f > 0.01f } }
    val showPlaces by remember { derivedStateOf { (t.value - 0.35f) * 1.6f > 0.01f } }
    val compactLayer = Modifier.graphicsLayer { alpha = (1f - t.value * 1.6f).coerceIn(0f, 1f) }
    val navLayer = Modifier.graphicsLayer { alpha = ((t.value - 0.35f) * 1.6f).coerceIn(0f, 1f) }

    val small = 66.dp
    val gap = 10.dp
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f), Color.Black)
                )
            )
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 110.dp, bottom = 10.dp)
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(small)) {
            val big = maxWidth - small - gap

            // The left piece shrinks from big to small while the right piece grows, and the other way round.
            Layout(content = {

                // ───── Left piece: now-playing pill  <->  cover button
                Box(
                    Modifier
                        .then(jellyLayer)
                        .clip(shape)
                        .background(pillColor(theme.band))
                        .border(BorderStroke(1.dp, theme.accent.copy(alpha = 0.30f)), shape)
                        .bouncyClick(enabled = song != null, onClick = onOpenPlayer)
                ) {
                    if (song != null && showCompact) {
                        CompactPill(
                            song = song,
                            isPlaying = isPlaying,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onPlayPause = onPlayPause,
                            onNext = onNext,
                            modifier = Modifier
                                .then(compactLayer)
                                .wrapContentWidth(Alignment.Start, unbounded = true)
                                .width(big)
                                .height(small)
                        )
                    }
                    if (showPlaces) {
                        Box(Modifier.fillMaxSize().then(navLayer), contentAlignment = Alignment.Center) {
                            if (song != null) Cover(song, 54.dp, 18.dp)
                            else Icon(Icons.Default.MusicNote, null, tint = theme.accent, modifier = Modifier.size(26.dp))
                        }
                    }
                }

                // ───── Right piece: grid button  <->  four places
                Box(
                    Modifier
                        .then(jellyLayer)
                        .clip(shape)
                        .background(pillColor(theme.band))
                        .border(BorderStroke(1.dp, theme.accent.copy(alpha = 0.30f)), shape)
                        .bouncyClick(enabled = !showNav, onClick = { expanded = true })
                ) {
                    if (showCompact) {
                        Box(Modifier.fillMaxSize().then(compactLayer), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.GridView, "Menu", tint = theme.accent, modifier = Modifier.size(28.dp))
                        }
                    }
                    if (showPlaces) {
                        NavPlaces(
                            selectedIndex = selectedIndex,
                            onPick = { action -> touches++; action() },
                            onHome = onHome, onLibrary = onLibrary, onSearch = onSearch, onSettings = onSettings,
                            modifier = Modifier
                                .then(navLayer)
                                .wrapContentWidth(Alignment.End, unbounded = true)
                                .width(big)
                                .height(small)
                        )
                    }
                }
            }) { pieces, constraints ->
                val gapPx = gap.roundToPx()
                val smallPx = small.roundToPx()
                val bigPx = constraints.maxWidth - smallPx - gapPx
                val minPx = 44.dp.roundToPx()
                val v = t.value
                val inside = v.coerceIn(0f, 1f)
                val over = v - inside
                val leftPx = (bigPx + (smallPx - bigPx) * (inside + over * 0.3f))
                    .roundToInt().coerceAtLeast(minPx)
                val rightPx = (constraints.maxWidth - gapPx - leftPx).coerceAtLeast(minPx)
                val left = pieces[0].measure(Constraints.fixed(leftPx, constraints.maxHeight))
                val right = pieces[1].measure(Constraints.fixed(rightPx, constraints.maxHeight))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    left.place(0, 0)
                    right.place(leftPx + gapPx, 0)
                }
            }
        }
    }
}

private fun pillColor(band: Color): Color = lerp(band, Color.Black, 0.62f)

/** Press it and it squashes a little, then springs back with a wobble. */
@Composable
private fun Modifier.bouncyClick(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.30f, stiffness = 500f),
        label = "press"
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
}

@Composable
private fun CompactPill(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier
) {
    val theme = LocalHeaderTheme.current
    val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    Row(
        modifier
            .drawBehind {
                // Thin progress line along the bottom edge.
                val left = 16.dp.toPx()
                val w = size.width - left * 2
                val y = size.height - 5.dp.toPx()
                drawRoundRect(Color.White.copy(alpha = 0.12f), Offset(left, y), Size(w, 2.dp.toPx()), CornerRadius(2.dp.toPx()))
                drawRoundRect(theme.accent, Offset(left, y), Size(w * progress, 2.dp.toPx()), CornerRadius(2.dp.toPx()))
            }
            .padding(start = 9.dp, end = 4.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Cover(song, 46.dp, 13.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                song.artist.ifBlank { "Unknown Artist" }, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        PlayingBars(isPlaying, theme.accent, Modifier.size(width = 22.dp, height = 18.dp))
        IconButton(onClick = onPlayPause, modifier = Modifier.size(42.dp)) {
            if (isPlaying) {
                Icon(painterResource(R.drawable.pause), "Pause", tint = Color.White, modifier = Modifier.size(22.dp))
            } else {
                Icon(Icons.Default.PlayArrow, "Play", tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
        IconButton(onClick = onNext, modifier = Modifier.size(42.dp)) {
            Icon(Icons.Default.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(26.dp))
        }
    }
}

/**
 * Home / Library / Search / Settings.
 * One highlight slides to the chosen place and wobbles when it lands; the chosen icon pops up and shows its name.
 */
@Composable
private fun NavPlaces(
    selectedIndex: Int,
    onPick: (() -> Unit) -> Unit,
    onHome: () -> Unit,
    onLibrary: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier
) {
    val theme = LocalHeaderTheme.current
    val density = LocalDensity.current
    val sidePad = 6.dp

    BoxWithConstraints(modifier) {
        val slot = (maxWidth - sidePad * 2) / 4
        val slotPx = with(density) { slot.toPx() }
        val x = remember { Animatable(selectedIndex.toFloat()) }
        LaunchedEffect(selectedIndex) {
            // Skip the heavy frame that builds the new page, so the whole wobble is seen.
            withFrameNanos { }
            withFrameNanos { }
            x.animateTo(selectedIndex.toFloat(), spring(dampingRatio = 0.48f, stiffness = 420f))
        }
        Box(
            Modifier
                .padding(start = sidePad)
                .width(slot)
                .fillMaxHeight()
                .graphicsLayer {
                    // Draw phase only: no relayout while it moves.
                    translationX = x.value * slotPx
                    val stretch = (abs(x.velocity) * 0.035f).coerceAtMost(0.35f)
                    scaleX = 1f + stretch
                    scaleY = 1f - stretch * 0.45f
                }
                .padding(vertical = 6.dp, horizontal = 2.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(theme.accent.copy(alpha = 0.22f))
                .border(BorderStroke(1.dp, theme.accent.copy(alpha = 0.55f)), RoundedCornerShape(20.dp))
        )

        Row(Modifier.padding(horizontal = sidePad).fillMaxSize()) {
            PlaceItem(Icons.Default.Home, "Home", selectedIndex == 0, Modifier.width(slot)) { onPick(onHome) }
            PlaceItem(Icons.Default.LibraryMusic, "Library", selectedIndex == 1, Modifier.width(slot)) { onPick(onLibrary) }
            PlaceItem(Icons.Default.Search, "Search", selectedIndex == 2, Modifier.width(slot)) { onPick(onSearch) }
            PlaceItem(Icons.Default.Settings, "Settings", selectedIndex == 3, Modifier.width(slot)) { onPick(onSettings) }
        }
    }
}

@Composable
private fun PlaceItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val theme = LocalHeaderTheme.current
    // Low damping = the icon overshoots, wobbles, then settles.
    val pop = remember { Animatable(if (selected) 1f else 0f) }
    LaunchedEffect(selected) {
        withFrameNanos { }
        withFrameNanos { }
        pop.animateTo(if (selected) 1f else 0f, spring(dampingRatio = 0.35f, stiffness = 450f))
    }
    Box(
        modifier
            .fillMaxHeight()
            .bouncyClick(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon, label,
            tint = if (selected) theme.accent else Color.White.copy(alpha = 0.65f),
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = 1f + 0.22f * pop.value
                    scaleY = 1f + 0.14f * pop.value
                    translationY = -7.dp.toPx() * pop.value
                }
        )
        Text(
            label,
            color = theme.accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier
                .offset(y = 15.dp)
                .graphicsLayer { alpha = pop.value.coerceIn(0f, 1f) }
        )
    }
}

/** Four little bars that dance while music plays and rest when it is paused. */
@Composable
fun PlayingBars(playing: Boolean, color: Color, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "bars")
    val a by t.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(0.3f, 1f, infiniteRepeatable(tween(560, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    val c by t.animateFloat(0.2f, 1f, infiniteRepeatable(tween(350, easing = LinearEasing), RepeatMode.Reverse), label = "c")
    val d by t.animateFloat(0.35f, 1f, infiniteRepeatable(tween(490, easing = LinearEasing), RepeatMode.Reverse), label = "d")
    Canvas(modifier) {
        val heights = if (playing) listOf(a, b, c, d) else listOf(0.3f, 0.5f, 0.35f, 0.45f)
        val gap = 3.dp.toPx()
        val barW = (size.width - gap * 3) / 4f
        heights.forEachIndexed { i, h ->
            val bh = size.height * h
            drawRoundRect(
                color,
                Offset(i * (barW + gap), size.height - bh),
                Size(barW, bh),
                CornerRadius(barW / 2f)
            )
        }
    }
}