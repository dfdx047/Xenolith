// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.look

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import dev.dfd.xenolith.ui.design.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** One of the five live wallpapers, drawn at [time] seconds in the look's [p]alette. */
@Composable
fun AnimatedWallpaper(id: WallpaperId, p: WallpaperPalette, time: () -> Float, modifier: Modifier = Modifier) {
    val stars = remember { List(70) { Random(it * 7919).let { r -> floatArrayOf(r.nextFloat(), r.nextFloat(), r.nextFloat(), r.nextFloat()) } } }
    val scratchPath = remember { Path() }
    val scratchBottom = remember { ArrayList<Offset>(48) }
    val scratchEdge = remember { ArrayList<Offset>(48) }
    Canvas(modifier) {
        val t = time()
        when (id) {
            WallpaperId.RIBBONS -> ribbons(p, t, stars, scratchPath, scratchBottom, scratchEdge)
            WallpaperId.ASTROLABE -> astrolabe(p, t, stars, scratchEdge)
            WallpaperId.CORRIDOR -> corridor(p, t)
            WallpaperId.MONOLITHS -> monoliths(p, t, scratchPath)
            WallpaperId.TESSERA -> tessera(p, t, scratchPath)
            else -> drawRect(p.base)
        }
    }
}

private fun DrawScope.sky(p: WallpaperPalette, glowAt: Offset, glow: Color, radius: Float) {
    drawRect(Brush.verticalGradient(listOf(p.deep, p.base)))
    drawRect(Brush.radialGradient(listOf(glow, Color.Transparent), center = glowAt, radius = radius))
}

// ------------------------------------------------------------------ ribbons (the base look)

/** Flowing bands of light over a faint perspective floor: the dashboard's ribbons, our way. */
private fun DrawScope.ribbons(
    p: WallpaperPalette,
    t: Float,
    stars: List<FloatArray>,
    top: Path,
    bottom: ArrayList<Offset>,
    edge: ArrayList<Offset>,
) {
    val w = size.width
    val h = size.height
    sky(p, Offset(w * 0.72f, h * 0.38f), p.accent.copy(alpha = if (p.light) 0.18f else 0.22f), max(w, h) * 0.75f)
    // Floor: perspective lines to a vanishing point, fading out.
    val vp = Offset(w * 0.62f, h * 0.56f)
    val floor = p.ink.copy(alpha = if (p.light) 0.07f else 0.06f)
    for (i in -14..14) {
        drawLine(floor, vp, Offset(vp.x + i * w * 0.16f, h * 1.05f), strokeWidth = 1.2f)
    }
    for (k in 1..9) {
        val z = ((k + (t * 0.08f) % 1f) / 9f)
        val y = vp.y + (h - vp.y) * z * z
        drawLine(floor.copy(alpha = floor.alpha * z), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
    }
    // Ribbons: each a band between two curves, drawn as a gradient fill and a bright edge.
    val bands = 4
    val steps = 32
    for (b in 0 until bands) {
        val phase = b * 1.7f
        val speed = 0.11f + b * 0.03f
        val amp = h * (0.07f + b * 0.025f)
        val baseY = h * (0.30f + b * 0.11f)
        val thick = h * (0.05f + 0.02f * sin(t * 0.3f + b))
        top.reset()
        bottom.clear()
        edge.clear()
        for (s in 0..steps) {
            val x = -w * 0.1f + (w * 1.2f) * s / steps
            val u = x / w
            val y = baseY + amp * sin(u * 3.1f + t * speed * 2f + phase) + amp * 0.45f * sin(u * 7.3f - t * speed * 3f + phase * 2f)
            val th = thick * (0.6f + 0.4f * sin(u * 4f + t * 0.4f + phase))
            if (s == 0) top.moveTo(x, y) else top.lineTo(x, y)
            edge.add(Offset(x, y))
            bottom.add(Offset(x, y + th))
        }
        for (i in bottom.indices.reversed()) top.lineTo(bottom[i].x, bottom[i].y)
        top.close()
        val col = if (b % 2 == 0) p.accent else p.accent2
        drawPath(top, Brush.verticalGradient(listOf(col.copy(alpha = 0.16f), col.copy(alpha = 0.02f)), startY = baseY - amp, endY = baseY + amp + thick),
            blendMode = if (p.light) BlendMode.SrcOver else BlendMode.Plus)
        polyline(edge, col.copy(alpha = 0.42f), 1.6f)
    }
    // Specks of light drifting right.
    for (s in stars) {
        val x = ((s[0] + t * 0.01f * (0.5f + s[2])) % 1f) * w
        val y = s[1] * h * 0.85f
        val a = 0.15f + 0.35f * (0.5f + 0.5f * sin(t * (0.6f + s[3]) + s[0] * 20f))
        drawCircle(p.ink.copy(alpha = a * if (p.light) 0.5f else 0.7f), radius = 0.8f + s[2] * 1.6f, center = Offset(x, y))
    }
}

// ------------------------------------------------------------------ astrolabe (dynamic look)

/** Renaissance astrolabe: nested rings with measured ticks turning at their own pace. */
private fun DrawScope.astrolabe(p: WallpaperPalette, t: Float, stars: List<FloatArray>, spiral: ArrayList<Offset>) {
    val w = size.width
    val h = size.height
    val center = if (w > h) Offset(w * 0.70f, h * 0.52f) else Offset(w * 0.5f, h * 0.36f)
    val r = min(w, h) * 0.62f
    sky(p, center, p.accent.copy(alpha = if (p.light) 0.14f else 0.18f), r * 1.4f)
    for (s in stars) {
        val a = 0.12f + 0.3f * (0.5f + 0.5f * sin(t * 0.7f + s[3] * 30f))
        drawCircle(p.ink.copy(alpha = a * 0.6f), 0.7f + s[2] * 1.3f, Offset(s[0] * w, s[1] * h))
    }
    val line = p.ink.copy(alpha = if (p.light) 0.22f else 0.20f)
    val gold = p.accent2.copy(alpha = 0.55f)
    val rings = floatArrayOf(1.0f, 0.86f, 0.70f, 0.55f, 0.36f)
    for ((i, k) in rings.withIndex()) {
        val rr = r * k
        val dir = if (i % 2 == 0) 1f else -1f
        val ang = t * (4f + i * 2.5f) * dir
        drawCircle(line, rr, center, style = Stroke(1.2f))
        rotate(ang, center) {
            val ticks = 72
            for (n in 0 until ticks) {
                val a = (n * 360f / ticks) * (PI.toFloat() / 180f)
                val long = n % 6 == 0
                val inner = rr - if (long) r * 0.045f else r * 0.018f
                drawLine(if (long) gold else line, Offset(center.x + cos(a) * inner, center.y + sin(a) * inner),
                    Offset(center.x + cos(a) * rr, center.y + sin(a) * rr), strokeWidth = if (long) 1.6f else 1f)
            }
            // A marker on each ring.
            drawCircle(p.accent.copy(alpha = 0.85f), r * 0.012f, Offset(center.x + rr, center.y))
        }
    }
    // The rete: an off-centre circle and the ecliptic, turning slowly.
    rotate(t * 3f, center) {
        drawCircle(gold.copy(alpha = 0.35f), r * 0.52f, Offset(center.x + r * 0.16f, center.y), style = Stroke(1.4f))
        drawLine(line, Offset(center.x - r, center.y), Offset(center.x + r, center.y), 1f)
        drawLine(line, Offset(center.x, center.y - r), Offset(center.x, center.y + r), 1f)
    }
    // Golden spiral, faint, around the hub (multiplicative growth instead of Math.pow per step).
    spiral.clear()
    val stepA = 0.11f
    val growth = Math.pow(1.618034, (stepA / (PI / 2.0))).toFloat()
    var rad = r * 0.012f
    var a = 0f
    while (a < 4.5f * PI.toFloat()) {
        spiral.add(Offset(center.x + cos(a - t * 0.05f) * rad, center.y + sin(a - t * 0.05f) * rad))
        rad *= growth
        a += stepA
    }
    polyline(spiral, p.accent.copy(alpha = 0.30f), 1.4f)
    drawCircle(p.accent.copy(alpha = 0.9f), r * 0.018f, center)
}

// ------------------------------------------------------------------ corridor (megastructure)

/** An endless colonnade in one-point perspective; arches come toward the viewer and pass. */
private fun DrawScope.corridor(p: WallpaperPalette, t: Float) {
    val w = size.width
    val h = size.height
    val vp = Offset(w * 0.5f, h * 0.46f)
    sky(p, vp, p.accent.copy(alpha = if (p.light) 0.20f else 0.30f), max(w, h) * 0.55f)
    val ink = p.ink
    // Floor tiles.
    for (i in -16..16) drawLine(ink.copy(alpha = 0.06f), vp, Offset(vp.x + i * w * 0.12f, h * 1.1f), 1f)
    val count = 9
    val speed = 0.12f
    for (k in count - 1 downTo 0) {
        val z = ((k + 1 - (t * speed) % 1f)) / count            // 1 = far, ~0 = at the viewer
        val scale = 0.06f / (z * z + 0.02f)
        if (scale > 6f) continue
        val halfW = w * 0.22f * scale
        val top = vp.y - h * 0.30f * scale
        val bottom = vp.y + h * 0.38f * scale
        val alpha = (1f - z).coerceIn(0f, 1f) * 0.55f * (if (scale > 3f) (6f - scale) / 3f else 1f)
        val col = lerp(ink, p.accent, 0.25f).copy(alpha = alpha)
        val sw = max(1f, 2.2f * scale)
        // Two piers and a round arch over them.
        drawLine(col, Offset(vp.x - halfW, bottom), Offset(vp.x - halfW, top + halfW * 0.6f), sw)
        drawLine(col, Offset(vp.x + halfW, bottom), Offset(vp.x + halfW, top + halfW * 0.6f), sw)
        drawArc(col, 180f, 180f, false, Offset(vp.x - halfW, top - halfW * 0.4f), Size(halfW * 2f, halfW * 2f), style = Stroke(sw))
        // Cornice line toward the next arch.
        drawLine(col.copy(alpha = alpha * 0.5f), Offset(vp.x - halfW * 1.6f, top), Offset(vp.x + halfW * 1.6f, top), sw * 0.6f)
    }
    // Light at the end of the hall.
    drawCircle(Brush.radialGradient(listOf(p.accent.copy(alpha = 0.55f), Color.Transparent), center = vp, radius = h * 0.12f), h * 0.12f, vp)
    drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.75f to Color.Transparent, 1f to p.deep.copy(alpha = 0.7f)))
}

// ------------------------------------------------------------------ monoliths (surreal)

private val monolithSpecs = List(9) { i ->
    val r = Random(1000 + i * 31)
    floatArrayOf(r.nextFloat(), 0.25f + r.nextFloat() * 0.75f, 0.4f + r.nextFloat() * 0.6f, r.nextFloat() * 6.28f, 0.6f + r.nextFloat() * 0.8f)
}.sortedBy { it[1] }

/** Black slabs floating over an endless plain at dusk, drifting at their own depths. */
private fun DrawScope.monoliths(p: WallpaperPalette, t: Float, shadow: Path) {
    val w = size.width
    val h = size.height
    val horizon = h * 0.62f
    drawRect(Brush.verticalGradient(0f to p.deep, 0.55f to lerp(p.deep, p.accent, 0.35f), 0.62f to lerp(p.base, p.accent2, 0.30f), 1f to p.base))
    val sun = Offset(w * 0.34f, horizon - h * 0.05f)
    drawCircle(Brush.radialGradient(listOf(p.accent2.copy(alpha = 0.55f), Color.Transparent), center = sun, radius = h * 0.35f), h * 0.35f, sun)
    drawCircle(p.accent2.copy(alpha = 0.75f), h * 0.045f, sun)
    // Plain: horizon line and faint receding lines.
    drawLine(p.ink.copy(alpha = 0.25f), Offset(0f, horizon), Offset(w, horizon), 1f)
    for (k in 1..7) {
        val y = horizon + (h - horizon) * (k / 7f) * (k / 7f)
        drawLine(p.ink.copy(alpha = 0.05f + 0.02f * k), Offset(0f, y), Offset(w, y), 1f)
    }
    val slab = if (p.light) lerp(p.ink, p.deep, 0.2f) else Color(0xFF030304)
    for (spec in monolithSpecs) {
        val depth = spec[1]                       // 0.25 far .. 1 near
        val x = ((spec[0] + t * 0.006f * depth) % 1.2f - 0.1f) * w
        val bob = sin(t * 0.25f * spec[4] + spec[3]) * h * 0.015f * depth
        val sh = h * 0.42f * depth * spec[2]
        val sw = sh * 0.22f
        val baseY = horizon + (h - horizon) * (depth - 0.25f) * 0.8f
        val lift = h * 0.07f * depth
        val top = baseY - lift - sh + bob
        val fog = (1f - depth) * 0.75f
        val col = lerp(slab, lerp(p.deep, p.accent, 0.3f), fog)
        // Shadow on the plain, long and to the right (the low sun at the left).
        shadow.reset()
        shadow.moveTo(x - sw / 2, baseY); shadow.lineTo(x + sw / 2, baseY)
        shadow.lineTo(x + sw / 2 + sh * 1.6f, baseY + sh * 0.10f); shadow.lineTo(x - sw / 2 + sh * 1.5f, baseY + sh * 0.12f); shadow.close()
        drawPath(shadow, Color.Black.copy(alpha = 0.18f * depth))
        drawRect(col, Offset(x - sw / 2, top), Size(sw, sh))
        // Lit edge facing the sun.
        drawRect(p.accent2.copy(alpha = 0.22f * (1f - fog)), Offset(x - sw / 2, top), Size(sw * 0.08f, sh))
    }
    drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.8f to Color.Transparent, 1f to p.base.copy(alpha = 0.8f)))
}

// ------------------------------------------------------------------ tessera (mosaic)

/** An isometric mosaic of cubes; waves of light run across it like a living floor. */
private fun DrawScope.tessera(p: WallpaperPalette, t: Float, path: Path) {
    val w = size.width
    val h = size.height
    drawRect(Brush.linearGradient(listOf(p.deep, p.base), start = Offset(0f, 0f), end = Offset(w, h)))
    val cell = max(w, h) / 14f
    val dx = cell * sqrt(3f) / 2f
    val cols = (w / dx).toInt() + 3
    val rows = (h / (cell * 1.5f)).toInt() + 3
    val wave1 = Offset(w * (0.5f + 0.4f * sin(t * 0.13f)), h * (0.5f + 0.4f * cos(t * 0.11f)))
    val top = lerp(p.base, p.ink, if (p.light) 0.10f else 0.10f)
    val left = lerp(p.base, p.deep, 0.5f)
    val right = lerp(p.base, p.ink, if (p.light) 0.04f else 0.05f)
    for (row in -1 until rows) {
        for (col in -1 until cols) {
            val cx = col * dx * 2f + (if (row % 2 == 0) 0f else dx)
            val cy = row * cell * 1.5f
            val d = (Offset(cx, cy) - wave1).getDistance() / max(w, h)
            val pulse = (0.5f + 0.5f * sin(d * 18f - t * 1.4f)).let { it * it * it }
            val lit = pulse * (1f - min(1f, d * 1.4f))
            // three rhombi
            path.reset(); path.moveTo(cx, cy - cell); path.lineTo(cx + dx, cy - cell / 2); path.lineTo(cx, cy); path.lineTo(cx - dx, cy - cell / 2); path.close()
            drawPath(path, lerp(top, p.accent, lit * 0.55f))
            path.reset(); path.moveTo(cx - dx, cy - cell / 2); path.lineTo(cx, cy); path.lineTo(cx, cy + cell); path.lineTo(cx - dx, cy + cell / 2); path.close()
            drawPath(path, lerp(left, p.accent, lit * 0.25f))
            path.reset(); path.moveTo(cx + dx, cy - cell / 2); path.lineTo(cx + dx, cy + cell / 2); path.lineTo(cx, cy + cell); path.lineTo(cx, cy); path.close()
            drawPath(path, lerp(right, p.accent2, lit * 0.35f))
        }
    }
    // Veil so the UI reads over it.
    drawRect(Brush.radialGradient(listOf(Color.Transparent, p.base.copy(alpha = 0.65f)), center = Offset(w / 2, h / 2), radius = max(w, h) * 0.75f))
    @Suppress("UNUSED_VARIABLE") val unused = abs(floor(0f))
}

/**
 * A thin open curve as straight segments: a stroked [Path] that changes every frame is
 * rasterised on the CPU and uploaded as a texture each time; lines are drawn by the GPU.
 */
private fun DrawScope.polyline(points: List<Offset>, color: Color, width: Float) {
    for (i in 1 until points.size) drawLine(color, points[i - 1], points[i], strokeWidth = width)
}
