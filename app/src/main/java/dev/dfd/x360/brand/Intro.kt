// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.brand

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.x360.look.LookStyle
import dev.dfd.xenolith.ui.design.XdColors
import dev.dfd.xenolith.ui.design.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val INTRO_MS = 3400

/**
 * The opening animation, one per look, over the look's colours. A tap or any key skips it.
 * [onDone] runs once, at the end or on a skip.
 */
@Composable
fun Intro(style: LookStyle, c: XdColors, onDone: () -> Unit) {
    val t = remember { Animatable(0f) }
    val fadeOut = remember { Animatable(1f) }
    val focus = remember { FocusRequester() }
    var finished = remember { booleanArrayOf(false) }
    val finish: () -> Unit = { if (!finished[0]) { finished[0] = true; onDone() } }
    LaunchedEffect(Unit) {
        runCatching { focus.requestFocus() }
        t.animateTo(1f, tween(INTRO_MS, easing = LinearEasing))
        fadeOut.animateTo(0f, tween(420))
        finish()
    }
    Box(
        Modifier.fillMaxSize().alpha(fadeOut.value)
            .background(if (c.light) c.bg else lerp(c.bg, Color.Black, 0.55f))
            .pointerInput(Unit) { detectTapGestures { finish() } }
            .focusRequester(focus).focusable()
            .onKeyEvent { finish(); true },
    ) {
        val p = t.value
        when (style) {
            LookStyle.NEXUS -> NexusIntro(p, c)
            LookStyle.DYNAMIC -> DynamicIntro(p, c)
            LookStyle.SOLID -> SolidIntro(p, c)
        }
    }
}

/** 0..1 of [p] between [a] and [b], eased. */
private fun seg(p: Float, a: Float, b: Float): Float {
    val x = ((p - a) / (b - a)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

@Composable
private fun Mark(p: Float, c: XdColors, circle: Float, square: Float, beams: Float, glow: Float, wordIn: Float, accent: Color = c.acc, metal: Color = c.acc2) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val small = min(maxWidth.value, maxHeight.value)
        val markSize = (small * 0.34f).dp
        val narrow = maxWidth < 420.dp
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Emblem(accent, metal, size = markSize, circle = circle, square = square, beams = beams, glow = glow)
            val spacing = 0.18f + 0.6f * (1f - wordIn)
            Wordmark(c.fg, size = if (narrow) 22.sp else 30.sp, spacing = spacing,
                modifier = Modifier.alpha(wordIn).offset(y = (12 * (1f - wordIn)).dp))
        }
    }
    @Suppress("UNUSED_EXPRESSION") p
}

// ------------------------------------------------------------------ Nexus: ribbons of light gather into the mark

@Composable
private fun NexusIntro(p: Float, c: XdColors) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        val center = Offset(w / 2f, h / 2f - min(w, h) * 0.06f)
        drawRect(Brush.radialGradient(listOf(c.acc.copy(alpha = 0.22f * seg(p, 0.1f, 0.6f)), Color.Transparent), center = center, radius = max(w, h) * 0.6f))
        // Ribbons sweeping in from both sides and converging on the centre.
        val gather = seg(p, 0.0f, 0.42f)
        val vanish = 1f - seg(p, 0.40f, 0.55f)
        for (k in 0 until 6) {
            val side = if (k % 2 == 0) -1f else 1f
            val lane = (k / 2 - 1) * h * 0.09f
            val startX = center.x + side * w * (0.9f - 0.9f * gather)
            val path = androidx.compose.ui.graphics.Path()
            path.moveTo(center.x + side * w * 0.9f, center.y + lane * 3f)
            path.cubicTo(center.x + side * w * 0.5f, center.y + lane * 2.4f + h * 0.1f * sin(k.toFloat()),
                startX + side * w * 0.1f, center.y + lane, startX, center.y + lane * (1f - gather))
            drawPath(path, Brush.horizontalGradient(listOf(c.acc.copy(alpha = 0f), c.acc.copy(alpha = 0.7f * vanish), Color.White.copy(alpha = 0.9f * vanish)),
                startX = if (side < 0) 0f else w, endX = startX), style = Stroke(2.2f + k % 3, cap = StrokeCap.Round), blendMode = BlendMode.Plus)
        }
        // Flash where they meet.
        val flash = seg(p, 0.38f, 0.46f) * (1f - seg(p, 0.46f, 0.70f))
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f * flash), c.acc.copy(alpha = 0.4f * flash), Color.Transparent), center = center,
            radius = min(w, h) * 0.5f), min(w, h) * 0.5f, center)
        // Rings expanding outward after the flash.
        for (i in 0 until 3) {
            val rp = seg(p, 0.45f + i * 0.06f, 0.95f)
            if (rp > 0f && rp < 1f) drawCircle(c.acc.copy(alpha = 0.35f * (1f - rp)), min(w, h) * (0.1f + 0.7f * rp), center, style = Stroke(1.5f))
        }
    }
    Mark(p, c, circle = seg(p, 0.42f, 0.70f), square = seg(p, 0.52f, 0.78f), beams = seg(p, 0.44f, 0.60f), glow = seg(p, 0.44f, 0.8f), wordIn = seg(p, 0.66f, 0.92f))
}

// ------------------------------------------------------------------ Dynamic: shapes that morph and ripple

@Composable
private fun DynamicIntro(p: Float, c: XdColors) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        val center = Offset(w / 2f, h / 2f - min(w, h) * 0.06f)
        val unit = min(w, h)
        // A dot grows into a blob, ripples spread from it.
        val grow = seg(p, 0.0f, 0.30f)
        val split = seg(p, 0.30f, 0.55f)
        val settle = seg(p, 0.55f, 0.75f)
        for (i in 0 until 4) {
            val rp = seg(p, 0.08f + i * 0.08f, 0.70f + i * 0.05f)
            if (rp in 0.001f..0.999f) drawCircle(c.acc.copy(alpha = 0.30f * (1f - rp)), unit * (0.08f + 0.9f * rp), center, style = Stroke(unit * 0.012f * (1f - rp) + 1f))
        }
        val colors = listOf(c.acc, c.acc2, lerp(c.acc, c.fg, 0.35f), lerp(c.acc2, c.acc, 0.5f))
        val blob = unit * 0.11f * grow * (1f - settle * 0.9f)
        if (split < 1f) drawCircle(c.acc, blob * (1f - split * 0.3f), center)
        // Four rounded squares fly out from the blob, turn and settle as the X's arms.
        for (k in 0 until 4) {
            val a = (45f + 90f * k) * (PI.toFloat() / 180f)
            val dist = unit * 0.16f * split * (1f - settle * 0.55f)
            val pos = Offset(center.x + cos(a) * dist, center.y + sin(a) * dist)
            val sz = unit * 0.075f * split * (1f - settle * 0.85f)
            if (sz <= 0.5f) continue
            rotate(180f * split + 45f * settle, pos) {
                drawRoundRect(colors[k], Offset(pos.x - sz / 2, pos.y - sz / 2), Size(sz, sz), CornerRadius(sz * (0.5f - 0.3f * split)))
            }
        }
    }
    Mark(p, c, circle = seg(p, 0.55f, 0.80f), square = seg(p, 0.62f, 0.86f), beams = seg(p, 0.58f, 0.74f), glow = seg(p, 0.6f, 0.9f), wordIn = seg(p, 0.70f, 0.94f))
}

// ------------------------------------------------------------------ Solid: construction lines, then blocks

@Composable
private fun SolidIntro(p: Float, c: XdColors) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        val center = Offset(w / 2f, h / 2f - min(w, h) * 0.06f)
        val unit = min(w, h)
        val ink = c.fg.copy(alpha = 0.22f)
        // Perspective lines rush in to the centre.
        val lines = seg(p, 0.0f, 0.30f)
        val fade = 1f - seg(p, 0.55f, 0.80f)
        for (i in 0 until 16) {
            val a = i * (360f / 16f) * (PI.toFloat() / 180f)
            val far = Offset(center.x + cos(a) * max(w, h), center.y + sin(a) * max(w, h))
            val near = Offset(far.x + (center.x - far.x) * lines, far.y + (center.y - far.y) * lines)
            drawLine(ink.copy(alpha = ink.alpha * fade), far, near, 1.2f)
        }
        // A compass arc sweeps the circle of construction.
        val arc = seg(p, 0.18f, 0.48f)
        val r = unit * 0.30f
        drawArc(c.acc2.copy(alpha = 0.6f * fade), -90f, 360f * arc, false, Offset(center.x - r, center.y - r), Size(r * 2, r * 2), style = Stroke(1.6f))
        // Solid blocks drop into place: a slab under the mark, two pillars.
        val drop = seg(p, 0.40f, 0.62f)
        val slabY = center.y + unit * 0.24f + (1f - drop) * h * 0.4f
        drawRect(c.acc.copy(alpha = drop), Offset(center.x - unit * 0.30f, slabY), Size(unit * 0.60f, unit * 0.022f))
        for (side in listOf(-1f, 1f)) {
            val d = seg(p, 0.46f, 0.66f)
            val x = center.x + side * unit * 0.27f - unit * 0.011f
            val y = slabY - unit * 0.30f - (1f - d) * h * 0.5f
            drawRect(c.acc.copy(alpha = 0.55f * d * fade), Offset(x, y), Size(unit * 0.022f, unit * 0.30f))
        }
        val thump = seg(p, 0.60f, 0.64f) * (1f - seg(p, 0.64f, 0.80f))
        if (thump > 0f) scale(1f + 0.02f * thump, center) { drawRect(c.acc.copy(alpha = 0.10f * thump)) }
    }
    Mark(p, c, circle = seg(p, 0.48f, 0.72f), square = seg(p, 0.55f, 0.75f), beams = seg(p, 0.62f, 0.76f), glow = seg(p, 0.65f, 0.9f) * 0.6f, wordIn = seg(p, 0.70f, 0.94f))
}

@Suppress("unused")
private fun DrawScope.unused() = Unit
