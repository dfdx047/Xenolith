// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.brand

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.dfd.xenolith.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** The project's name, in one place (the name is still being chosen). */
object Brand {
    const val NAME = "Xenolith"
    const val WORDMARK = "XENOLITH"

    @OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
    val display = FontFamily(
        Font(R.font.cinzel, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
        Font(R.font.cinzel, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
        Font(R.font.cinzel, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
    )

    fun wordmarkStyle(size: TextUnit = 22.sp, spacing: Float = 0.18f) =
        TextStyle(fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = size, letterSpacing = spacing.em)
}

@Composable
fun Wordmark(color: Color, size: TextUnit = 22.sp, modifier: Modifier = Modifier, spacing: Float = 0.18f) {
    Text(Brand.WORDMARK, style = Brand.wordmarkStyle(size, spacing), color = color, maxLines = 1, softWrap = false, modifier = modifier)
}

/**
 * The emblem: a Vitruvian circle and square (Renaissance measure) crossed by an X of light (the
 * console). Every part has its own [progress] so the intros can build it piece by piece.
 */
@Composable
fun Emblem(
    accent: Color,
    metal: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    circle: Float = 1f,
    square: Float = 1f,
    beams: Float = 1f,
    glow: Float = 1f,
) {
    Canvas(modifier.size(size)) { drawEmblem(accent, metal, circle, square, beams, glow) }
}

fun DrawScope.drawEmblem(accent: Color, metal: Color, circle: Float, square: Float, beams: Float, glow: Float) {
    val s = min(size.width, size.height)
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = s * 0.44f
    val line = (s * 0.022f).coerceAtLeast(1.1f)
    // As in the Vitruvian figure: the square stands on the circle's lowest point, so its centre
    // (where the X crosses) sits below the circle's.
    val half = r * 0.80f
    val bottom = c.y + r
    val top = bottom - half * 2f
    val sq = Offset(c.x, (top + bottom) / 2f)
    if (glow > 0f) {
        drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.30f * glow), Color.Transparent), center = sq, radius = s * 0.22f), s * 0.22f, sq)
    }
    // Circle, swept from the top, with measuring ticks at the four quarters.
    if (circle > 0f) {
        drawArc(metal, -90f, 360f * circle, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(line, cap = StrokeCap.Round))
        for (k in 0 until 4) {
            val a = (k * 90f - 90f) * (PI.toFloat() / 180f)
            if (k / 4f > circle) break
            drawLine(metal, Offset(c.x + cos(a) * (r - line * 3.2f), c.y + sin(a) * (r - line * 3.2f)),
                Offset(c.x + cos(a) * (r + line * 3.2f), c.y + sin(a) * (r + line * 3.2f)), line, cap = StrokeCap.Round)
        }
    }
    if (square > 0f) {
        val corners = listOf(Offset(c.x - half, bottom), Offset(c.x + half, bottom), Offset(c.x + half, top), Offset(c.x - half, top), Offset(c.x - half, bottom))
        val path = Path()
        val total = 4f * square
        path.moveTo(corners[0].x, corners[0].y)
        for (i in 0 until 4) {
            val f = (total - i).coerceIn(0f, 1f)
            if (f <= 0f) break
            val a = corners[i]; val b = corners[i + 1]
            path.lineTo(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f)
        }
        drawPath(path, metal.copy(alpha = 0.8f), style = Stroke(line, cap = StrokeCap.Round))
    }
    // The X: the square's diagonals, drawn out from its centre, bright at the crossing.
    if (beams > 0f) {
        val reach = half * beams
        for ((dx, dy) in listOf(-1f to -1f, 1f to -1f, 1f to 1f, -1f to 1f)) {
            val end = Offset(sq.x + dx * reach, sq.y + dy * reach)
            drawLine(Brush.linearGradient(listOf(Color.White, accent), start = sq, end = end), sq, end, strokeWidth = line * 1.9f, cap = StrokeCap.Round)
        }
        val d = s * 0.045f * beams
        val core = Path().apply { moveTo(sq.x, sq.y - d); lineTo(sq.x + d, sq.y); lineTo(sq.x, sq.y + d); lineTo(sq.x - d, sq.y); close() }
        drawPath(core, Color.White)
    }
}
