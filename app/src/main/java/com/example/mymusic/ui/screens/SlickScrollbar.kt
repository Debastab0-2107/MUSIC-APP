package com.example.mymusic.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * How much room the floating bottom bar takes. Every list adds this at its bottom,
 * so the last song can always be scrolled up above the bar.
 */
val LocalBottomInset = compositionLocalOf { 0.dp }

/**
 * A slim scroll handle on the right edge of a list.
 * - Appears while the list moves and fades out afterwards.
 * - Grab the handle and drag to jump through a long list. A bubble shows the letter you are at.
 */
@Composable
fun SlickScrollbar(
    state: LazyListState,
    modifier: Modifier = Modifier,
    label: (Int) -> String = { "" }
) {
    val scope = rememberCoroutineScope()
    val accent = LocalHeaderTheme.current.accent
    val density = LocalDensity.current
    val bottomInset = LocalBottomInset.current

    var dragging by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val scrolling = state.isScrollInProgress
    LaunchedEffect(scrolling, dragging) {
        if (scrolling || dragging) {
            visible = true
        } else {
            delay(1100)
            visible = false
        }
    }
    val alpha by animateFloatAsState(if (visible) 1f else 0.45f, tween(250), label = "scrollbarAlpha")

    val total = state.layoutInfo.totalItemsCount
    val shown = state.layoutInfo.visibleItemsInfo.size
    if (total <= shown + 1) return

    val maxIndex = (total - shown).coerceAtLeast(1)
    val listFraction = (state.firstVisibleItemIndex.toFloat() / maxIndex).coerceIn(0f, 1f)
    val fraction = if (dragging) dragFraction else listFraction

    BoxWithConstraints(
        modifier
            .fillMaxHeight()
            .padding(top = 6.dp, bottom = bottomInset)
            .width(34.dp)
    ) {
        val trackPx = with(density) { maxHeight.toPx() }
        val thumbHeight: Dp = 52.dp
        val thumbPx = with(density) { thumbHeight.toPx() }
        val travel = (trackPx - thumbPx).coerceAtLeast(1f)
        val thumbY = (fraction * travel).roundToInt()

        fun jumpTo(y: Float) {
            val f = ((y - thumbPx / 2f) / travel).coerceIn(0f, 1f)
            dragFraction = f
            scope.launch { state.scrollToItem((f * maxIndex).roundToInt()) }
        }

        // Grab anywhere along this right-hand strip and drag to jump through the list.
        Box(
            Modifier
                .fillMaxSize()
                .then(
                    Modifier.pointerInput(total, trackPx) {
                        detectVerticalDragGestures(
                            onDragStart = { dragging = true; jumpTo(it.y) },
                            onDragEnd = { dragging = false },
                            onDragCancel = { dragging = false }
                        ) { change, _ ->
                            change.consume()
                            jumpTo(change.position.y)
                        }
                    }
                )
        )

        // The handle.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(0, thumbY) }
                .padding(end = 4.dp)
                .alpha(alpha)
                .width(if (dragging) 9.dp else if (visible) 6.dp else 4.dp)
                .height(thumbHeight)
                .clip(CircleShape)
                .background(accent.copy(alpha = if (dragging) 1f else 0.8f))
        )

        // The letter bubble while dragging.
        if (dragging) {
            val text = label((fraction * maxIndex).roundToInt().coerceIn(0, total - 1))
            if (text.isNotEmpty()) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset { IntOffset(-with(density) { 26.dp.roundToPx() }, thumbY + with(density) { 6.dp.roundToPx() }) }
                        .width(40.dp)
                        .height(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text, color = Color.Black, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
