// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.look

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.dfd.xenolith.ui.design.Xd
import kotlin.math.max
import kotlin.math.roundToInt

/** True when the Glass switch is on (surfaces show the wallpaper, blurred, through them). */
val LocalGlass = staticCompositionLocalOf { false }

/**
 * A panel's background in the current look: a plain [color], or with Glass the wallpaper seen
 * through frosted glass (tinted by [color], with a light edge). Clips to [shape].
 */
fun Modifier.panel(shape: Shape, color: Color, edge: Boolean = true, clipContent: Boolean = true): Modifier = composed {
    val glass = LocalGlass.current
    val c = Xd.colors
    if (!glass) {
        // A facet clip (cut corner + rounded ones) is rasterised on the CPU each time it is drawn;
        // in its own layer it is drawn once, and again only when the panel's content changes.
        // clipContent = false: the content stays inside the padding, nothing to clip (cheapest).
        val base = (if (clipContent) this.cachedClip(shape) else this).background(color, shape)
        return@composed if (edge) base.outlineBorder(1.dp, c.line, shape) else base
    }
    frosted(shape, color, c.light)
}

/** Frosted glass: the blurred wallpaper behind this node, a tint and a bright rim. */
fun Modifier.frosted(shape: Shape, tint: Color, light: Boolean, rim: Dp = 1.dp): Modifier = composed {
    val backdrop = LocalBackdrop.current
    val view = LocalView.current
    // Stored outside Compose snapshot state so scrolling updates coordinates in drawBehind without recomposing.
    val origin = remember { floatArrayOf(0f, 0f) }
    val rimBrush = remember(light) {
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = if (light) 0.85f else 0.30f), Color.White.copy(alpha = if (light) 0.25f else 0.05f),
                Color.White.copy(alpha = if (light) 0.55f else 0.14f)),
        )
    }
    this
        .onGloballyPositioned {
            val pos = it.positionInWindow()
            origin[0] = pos.x
            origin[1] = pos.y
        }
        .cachedClip(shape)
        .drawBehind {
            if (backdrop != null) {
                val ww = view.rootView.width.toFloat().takeIf { it > 0 } ?: size.width
                val wh = view.rootView.height.toFloat().takeIf { it > 0 } ?: size.height
                // The wallpaper is laid "crop" on the window: same scale and offset here.
                val s = max(ww / backdrop.width, wh / backdrop.height)
                val ox = (ww - backdrop.width * s) / 2f
                val oy = (wh - backdrop.height * s) / 2f
                val sb = s * backdrop.width / backdrop.blurred.width
                val sx = ((origin[0] - ox) / sb).coerceAtLeast(0f)
                val sy = ((origin[1] - oy) / sb).coerceAtLeast(0f)
                val sw = (size.width / sb).coerceAtLeast(1f)
                val sh = (size.height / sb).coerceAtLeast(1f)
                val src = IntOffset(sx.roundToInt().coerceAtMost(backdrop.blurred.width - 1), sy.roundToInt().coerceAtMost(backdrop.blurred.height - 1))
                val srcSize = IntSize(
                    sw.roundToInt().coerceIn(1, backdrop.blurred.width - src.x),
                    sh.roundToInt().coerceIn(1, backdrop.blurred.height - src.y),
                )
                drawImage(backdrop.blurred, src, srcSize, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.Low)
            }
            drawRect(tint)
            // A soft sheen from the top-left, like light on curved glass.
            drawRect(Brush.linearGradient(
                listOf(Color.White.copy(alpha = if (light) 0.22f else 0.07f), Color.Transparent),
                start = Offset.Zero, end = Offset(size.width * 0.6f, size.height * 0.9f),
            ))
        }
        .outlineBorder(rim, rimBrush, shape)
}

/**
 * Draws an inner border along [shape] directly on the canvas without Compose Foundation's
 * generic-outline offscreen bitmap cache, avoiding RecordingCanvas bitmap size crashes on tall cards.
 */
internal fun Modifier.outlineBorder(width: Dp, color: Color, shape: Shape): Modifier =
    outlineBorder(width, SolidColor(color), shape)

internal fun Modifier.outlineBorder(width: Dp, brush: Brush, shape: Shape): Modifier =
    drawWithCache {
        val strokePx = width.toPx().coerceAtLeast(1f)
        val outline = shape.createOutline(size, layoutDirection, this)
        val genericOrRoundedPath = when (outline) {
            is Outline.Generic -> outline.path
            is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
            is Outline.Rectangle -> null
        }
        onDrawWithContent {
            drawContent()
            when (outline) {
                is Outline.Rectangle -> {
                    drawRect(
                        brush = brush,
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(
                            (size.width - strokePx).coerceAtLeast(0f),
                            (size.height - strokePx).coerceAtLeast(0f),
                        ),
                        style = Stroke(strokePx),
                    )
                }
                is Outline.Rounded, is Outline.Generic -> {
                    val path = genericOrRoundedPath ?: return@onDrawWithContent
                    clipPath(path) {
                        drawPath(path, brush, style = Stroke(strokePx * 2f))
                    }
                }
            }
        }
    }

/** A screen-wide band (rail, top bar) in the current look. */
fun Modifier.band(color: Color): Modifier = panel(RectangleShape, color, edge = false)

/**
 * [shape]'s clip inside a layer of its own (an offscreen render node kept between frames), so a
 * path clip is not redone on every frame the window draws (the animated wallpapers draw them all).
 */
fun Modifier.cachedClip(shape: Shape): Modifier =
    if (shape == RectangleShape) this
    else this.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.clip(shape)
