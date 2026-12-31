// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.profile

import dev.dfd.xenolith.ioCatching
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.x360.brand.Brand
import dev.dfd.x360.brand.Emblem
import dev.dfd.x360.look.panel
import dev.dfd.x360.meta.GameMeta
import dev.dfd.x360.ui.FacetShape
import dev.dfd.xenolith.R
import dev.dfd.xenolith.sessions.SessionRuns
import dev.dfd.xenolith.sessions.TitleActivity
import dev.dfd.xenolith.ui.design.Xd
import dev.dfd.xenolith.ui.design.XdText
import dev.dfd.xenolith.ui.profile.ProfileAvatar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The active profile's gamer card: avatar in a turning measured ring, gamertag in the display
 * face, and what the runs tell (games played, hours, the most played), in the theme's colours.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamerCard(xuid: String, gamertag: String, hasAvatar: Boolean, line: String?) {
    val c = Xd.colors
    val activity by produceState(emptyList<TitleActivity>()) {
        value = ioCatching { SessionRuns.store().titleActivity() }.getOrDefault(emptyList())
    }
    val hours = activity.sumOf { it.playedMs } / 3_600_000.0
    val top = activity.maxByOrNull { it.playedMs }
    val spin = rememberInfiniteTransition(label = "ring").animateFloat(0f, 360f, infiniteRepeatable(tween(24_000)), label = "a")
    val shape = FacetShape(18.dp, 22.dp)
    Box(Modifier.fillMaxWidth().panel(shape, c.s1)) {
        // The card's own light: a wash of the accent from the avatar's side and fine measure lines.
        Canvas(Modifier.matchParentSize()) {
            drawRect(Brush.horizontalGradient(listOf(c.acc.copy(alpha = 0.22f), c.acc2.copy(alpha = 0.06f), Color.Transparent)))
            val step = size.height / 7f
            for (i in 1..6) drawLine(c.fg.copy(alpha = 0.04f), Offset(size.width * 0.35f, i * step), Offset(size.width, i * step), 1f)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val narrow = maxWidth < 520.dp
            val body: @Composable () -> Unit = {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(104.dp)) {
                        val r = size.minDimension / 2f - 3f
                        drawCircle(c.acc.copy(alpha = 0.35f), r, style = Stroke(1.5f))
                        // Twelve ticks turning slowly, like a dial around the portrait.
                        for (k in 0 until 12) {
                            val a = ((spin.value + k * 30f) * PI / 180f).toFloat()
                            val len = if (k % 3 == 0) 9f else 4f
                            drawLine(if (k % 3 == 0) c.acc else c.fg.copy(alpha = 0.4f),
                                Offset(center.x + cos(a) * (r - len), center.y + sin(a) * (r - len)), Offset(center.x + cos(a) * r, center.y + sin(a) * r), 2f)
                        }
                    }
                    ProfileAvatar(xuid, gamertag, hasAvatar, 80.dp, Modifier.border(2.dp, c.acc, CircleShape))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = if (narrow) Modifier else Modifier.padding(start = 6.dp)) {
                    Text(gamertag, style = Brand.wordmarkStyle(26.sp, 0.06f).copy(fontWeight = FontWeight.Bold), color = c.fg, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Emblem(c.acc, c.acc2, size = 16.dp, glow = 0f)
                        Text("0 G", style = XdText.labelSm, color = c.acc)
                        line?.let { Text("·  $it", style = XdText.labelSm, color = c.fg3, maxLines = 1) }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Stat(stringResource(R.string.x_pf_games_played), activity.size.toString())
                        Stat(stringResource(R.string.x_pf_hours), if (hours < 10) "%.1f".format(hours) else hours.toInt().toString())
                        top?.let { Stat(stringResource(R.string.x_pf_favourite), GameMeta.titleOf(it.titleId) ?: it.titleId, wide = true) }
                    }
                }
            }
            if (narrow) Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.Start) { body() }
            else Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) { body() }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, wide: Boolean = false) {
    val c = Xd.colors
    Column(Modifier.panel(FacetShape(8.dp, 8.dp), c.s2, edge = false).padding(horizontal = 10.dp, vertical = 6.dp)
        .widthIn(min = 76.dp, max = if (wide) 240.dp else 140.dp)) {
        Text(value, style = XdText.h2.copy(fontSize = 17.sp), color = c.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label.uppercase(), style = XdText.eyebrow.copy(fontSize = 9.5.sp), color = c.fg3, maxLines = 1)
    }
}

