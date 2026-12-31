// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.home

import dev.dfd.x360.look.cachedClip
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dev.dfd.x360.brand.Brand
import dev.dfd.x360.brand.drawEmblem
import dev.dfd.x360.meta.GameMeta
import dev.dfd.xenolith.data.Game
import dev.dfd.xenolith.ui.design.Xd
import dev.dfd.xenolith.ui.design.lerp
import java.io.File

/** What a cover shows: the user's own, the box art, the game's 64 px icon, or a drawn one. */
sealed interface CoverModel {
    data class Image(val model: Any) : CoverModel
    data class Icon(val file: File) : CoverModel
    data object Drawn : CoverModel
}

/** [libraryModel] is the library's (custom cover, extracted icon or the app icon); [custom] when the user picked it. */
fun coverModelOf(game: Game, libraryModel: Any, custom: Boolean): CoverModel {
    if (custom) return CoverModel.Image(libraryModel)
    GameMeta.boxart(game)?.let { return CoverModel.Image(it) }
    if (libraryModel is File && libraryModel.isFile) return CoverModel.Icon(libraryModel)
    return CoverModel.Drawn
}

/** A game cover in [shape], filling its box (3:4 box art). */
@Composable
fun GameCoverArt(game: Game, model: CoverModel, shape: Shape, modifier: Modifier = Modifier, title: Boolean = true) {
    val c = Xd.colors
    Box(modifier.then(Modifier.cachedClip(shape)).background(c.solid(c.s3))) {
        when (model) {
            is CoverModel.Image -> AsyncImage(model.model, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            is CoverModel.Icon -> {
                // A 64 px icon: blown up and blurred behind, crisp and centred in front.
                dev.dfd.x360.ui.SoftImage(model.file, Modifier.fillMaxSize(), alpha = 0.75f, w = 12, h = 16)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)))))
                BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AsyncImage(model.file, null, Modifier.size(maxWidth * 0.55f).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Fit)
                }
                if (title) CoverTitle(game, Modifier.align(Alignment.BottomCenter))
            }
            CoverModel.Drawn -> {
                DrawnCover(game)
                if (title) CoverTitle(game, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun CoverTitle(game: Game, modifier: Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val small = maxWidth < 90.dp
        Text(displayName(game), color = Color.White, maxLines = if (small) 2 else 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            style = androidx.compose.ui.text.TextStyle(fontFamily = Brand.display, fontWeight = FontWeight.SemiBold,
                fontSize = if (small) 9.sp else 13.sp, lineHeight = if (small) 11.sp else 16.sp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = if (small) 5.dp else 10.dp))
    }
}

/** A cover drawn from the game's name: its own two colours, a measured frame and the emblem. */
@Composable
private fun DrawnCover(game: Game) {
    val c = Xd.colors
    val hue = remember(game.name) { (game.name.hashCode() and 0x7fffffff) % 360 }
    val a = remember(hue) { Color(android.graphics.Color.HSVToColor(floatArrayOf(hue.toFloat(), 0.55f, 0.42f))) }
    val b = remember(hue) { Color(android.graphics.Color.HSVToColor(floatArrayOf(((hue + 40) % 360).toFloat(), 0.65f, 0.16f))) }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.linearGradient(listOf(a, b), start = Offset(0f, 0f), end = Offset(size.width, size.height)))
        val m = size.minDimension * 0.08f
        drawRect(Color.White.copy(alpha = 0.18f), Offset(m, m), androidx.compose.ui.geometry.Size(size.width - 2 * m, size.height - 2 * m),
            style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f))
        val es = size.width * 0.42f
        val left = (size.width - es) / 2f
        val top = size.height * 0.20f
        drawContext.transform.translate(left, top)
        val old = drawContext.size
        drawContext.size = androidx.compose.ui.geometry.Size(es, es)
        drawEmblem(lerp(c.acc, Color.White, 0.3f), Color.White.copy(alpha = 0.8f), 1f, 1f, 1f, 0.4f)
        drawContext.size = old
        drawContext.transform.translate(-left, -top)
    }
}

