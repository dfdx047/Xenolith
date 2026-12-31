// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.dfd.x360.sound.MenuSounds
import dev.dfd.x360.sound.Sfx
import dev.dfd.x360.ui.FacetShape
import kotlinx.coroutines.launch
import dev.dfd.xenolith.data.Game
import dev.dfd.xenolith.ui.design.Xd
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

/** How far behind each next cover sits: its scale and how much of the step it keeps. */
private const val RATIO = 0.80f

/**
 * The showcase: the chosen cover in front, the next ones behind it, rising and shrinking toward
 * the back like a row of panels in perspective; those already passed slide out to the left.
 * Swipe or use the D-pad to bring the next one forward; tap a cover behind to bring it to the front.
 *
 * [index] is the chosen game; [frontHeight] the front cover's height. Keys: left/right move,
 * A plays, Y opens details, X favourites (the caller's [onKey] gets the others first).
 */
@Composable
fun Showcase(
    games: List<Game>,
    index: Int,
    onIndex: (Int) -> Unit,
    cover: (Game) -> CoverModel,
    frontHeight: Dp,
    /** The first cover behind: its height and where its bottom sits (the rest recede from it). */
    backHeight: Dp,
    backBottom: Dp,
    modifier: Modifier = Modifier,
    focus: FocusRequester = remember { FocusRequester() },
    onPlay: (Game) -> Unit,
    onDetails: (Game) -> Unit,
    onKey: (Key) -> Boolean = { false },
) {
    val c = Xd.colors
    val scope = rememberCoroutineScope()
    // The covers come in from the right the first time the showcase appears.
    val pos = remember { Animatable(index + 2.6f) }
    val currentIndex by rememberUpdatedState(index)
    val count by rememberUpdatedState(games.size)
    // Follow a change made from outside (a tab change, a search pick).
    LaunchedEffect(index, games.size) {
        if (abs(pos.targetValue - index) > 0.01f || abs(pos.value - index) > 0.01f) pos.animateTo(index.toFloat(), spring(dampingRatio = 0.82f, stiffness = 380f))
    }
    val density = LocalDensity.current
    val frontW = frontHeight * 0.75f
    val stepPx = with(density) { (frontW * 0.62f).toPx() }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    fun go(to: Int) {
        val t = to.coerceIn(0, (count - 1).coerceAtLeast(0))
        if (t != currentIndex) { MenuSounds.play(Sfx.COVER); onIndex(t) }
    }

    BoxWithConstraints(
        modifier
            .focusRequester(focus)
            .focusable(interactionSource = interaction)
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.DirectionLeft -> { if (currentIndex > 0) { go(currentIndex - 1); true } else false }
                    Key.DirectionRight -> { go(currentIndex + 1); true }
                    Key.Enter, Key.NumPadEnter, Key.DirectionCenter, Key.ButtonA -> {
                        games.getOrNull(currentIndex)?.let { MenuSounds.play(Sfx.LAUNCH); onPlay(it) }; true
                    }
                    Key.ButtonY -> { games.getOrNull(currentIndex)?.let { MenuSounds.play(Sfx.OPEN); onDetails(it) }; true }
                    else -> onKey(e.key)
                }
            }
            .pointerInput(games) {
                val tracker = VelocityTracker()
                var start = 0f
                detectHorizontalDragGestures(
                    onDragStart = { tracker.resetTracking(); start = pos.value },
                    onDragEnd = {
                        val v = tracker.calculateVelocity().x
                        val fling = (-v / stepPx * 0.18f)
                        val target = (pos.value + fling).roundToInt().coerceIn(0, (count - 1).coerceAtLeast(0))
                        scope.launch { pos.animateTo(target.toFloat(), spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) }
                        if (target != currentIndex) { MenuSounds.play(Sfx.COVER); onIndex(target) }
                    },
                    onDragCancel = { scope.launch { pos.animateTo(currentIndex.toFloat()) } },
                ) { change, dx ->
                    tracker.addPosition(change.uptimeMillis, change.position)
                    val next = (pos.value - dx / stepPx).coerceIn(-0.4f, (count - 1) + 0.4f)
                    scope.launch { pos.snapTo(next) }
                    @Suppress("UNUSED_EXPRESSION") start
                }
            },
    ) {
        // dfd.x360 perf: the covers are composed for the chosen game only; the slide between two
        // games moves and scales them in the layout and draw phases (pos.value is read there),
        // so an animation frame recomposes nothing.
        val first = (index - 3).coerceAtLeast(0)
        val last = (index + 9).coerceAtMost(games.lastIndex)
        val px = { d: Dp -> with(density) { d.toPx() } }
        val frontHpx = px(frontHeight)
        val frontWpx = frontHpx * 0.75f
        val top0 = px(6.dp)
        // The first cover behind, then each next one RATIO smaller, overlapping and rising a little.
        val h1 = px(backHeight)
        val x1 = frontWpx + px(16.dp)
        val bottom1 = px(backBottom)
        val step1 = h1 * 0.75f * 0.70f
        val rise1 = px(7.dp)
        val place = { d: Float, out: FloatArray ->
            val h: Float; val x: Float; val bottom: Float; val alpha: Float; val shade: Float
            when {
                d >= 1f -> {
                    val reach = (1f - RATIO.pow(d - 1f)) / (1f - RATIO)
                    h = h1 * RATIO.pow(d - 1f)
                    x = x1 + step1 * reach
                    bottom = bottom1 - rise1 * reach
                    alpha = 1f - ((d - 6f) / 2f).coerceIn(0f, 1f)
                    shade = (0.18f + (d - 1f) * 0.10f).coerceIn(0f, 0.6f)
                }
                d >= 0f -> {
                    h = frontHpx + (h1 - frontHpx) * d
                    x = x1 * d
                    bottom = (top0 + frontHpx) + (bottom1 - (top0 + frontHpx)) * d
                    alpha = 1f
                    shade = 0.18f * d
                }
                else -> {
                    h = frontHpx
                    x = d * frontWpx * 1.15f
                    bottom = top0 + frontHpx
                    alpha = (1f + d * 1.1f).coerceIn(0f, 1f)
                    shade = (-d * 0.5f).coerceIn(0f, 0.5f)
                }
            }
            out[0] = x; out[1] = bottom - h; out[2] = h / frontHpx; out[3] = alpha; out[4] = shade
        }
        val shadowShape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
        for (i in last downTo first) {
            val game = games[i]
            val front = i == index
            val shape = FacetShape(12.dp, 16.dp)
            key(game.stableId) {
            val geo = remember { FloatArray(5) }
            Box(
                Modifier
                    .zIndex(-abs(i - index).toFloat())
                    .offset { place(i - pos.value, geo); IntOffset(geo[0].roundToInt(), geo[1].roundToInt()) }
                    .size(frontW, frontHeight)
                    .graphicsLayer {
                        place(i - pos.value, geo)
                        scaleX = geo[2]; scaleY = geo[2]
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                        alpha = geo[3]
                        // A rounded-rectangle shadow is drawn analytically (a facet path is not).
                        shadowElevation = px(if (front) 16.dp else 5.dp)
                        this.shape = shadowShape
                        ambientShadowColor = Color.Black; spotShadowColor = Color.Black
                    }
                    .then(if (front && focused) Modifier.border(2.5.dp, c.acc, shape) else Modifier)
                    .pointerInput(i) {
                        detectTapGestures(onTap = {
                            if (i == currentIndex) { MenuSounds.play(Sfx.OPEN); onDetails(game) } else go(i)
                        })
                    },
            ) {
                GameCoverArt(game, cover(game), shape, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().drawBehind {
                    place(i - pos.value, geo)
                    val shade = geo[4]
                    if (shade > 0f) drawRect(Color.Black.copy(alpha = shade))
                })
                if (front) Box(Modifier.fillMaxSize().drawWithContent {
                    // A thin light edge along the top, like the dashboard's glossy blades.
                    drawLine(Color.White.copy(alpha = 0.35f), Offset(size.width * 0.06f, 1.5f), Offset(size.width * 0.72f, 1.5f), 2f)
                })
            }
            }
        }
    }
}
