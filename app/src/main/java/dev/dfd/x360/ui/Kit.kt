// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.ui

import dev.dfd.xenolith.ui.design.focusRing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.widthIn
import dev.dfd.x360.look.panel
import dev.dfd.x360.sound.MenuSounds
import dev.dfd.x360.sound.Sfx
import dev.dfd.xenolith.ui.design.Xd
import dev.dfd.xenolith.ui.design.XdText

/**
 * The project's corner: rounded, with one corner cut on the diagonal, like a dressed stone block.
 * [cut] is the cut corner's size, [radius] the others'.
 */
data class FacetShape(val radius: Dp = 14.dp, val cut: Dp = 14.dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { radius.toPx() }.coerceAtMost(size.minDimension / 2f)
        val k = with(density) { cut.toPx() }.coerceAtMost(size.minDimension / 2f)
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(r, 0f)
            lineTo(w - k, 0f)
            lineTo(w, k)
            lineTo(w, h - r)
            quadraticTo(w, h, w - r, h)
            lineTo(r, h)
            quadraticTo(0f, h, 0f, h - r)
            lineTo(0f, r)
            quadraticTo(0f, 0f, r, 0f)
            close()
        }
        return Outline.Generic(p)
    }
}

/** A panel in the look (solid or glass) with the facet corner. */
@Composable
fun XPanel(modifier: Modifier = Modifier, padding: Dp = 16.dp, color: Color = Xd.colors.s1, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.panel(FacetShape(), color).padding(padding), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

/** A section title with the measuring rule under it (a short accent bar and a hairline). */
@Composable
fun XTitle(text: String, modifier: Modifier = Modifier, note: String? = null, collapsibleNote: Boolean = false) {
    val c = Xd.colors
    var noteOpen by remember(text, note) { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text, style = XdText.h2, color = c.fg, modifier = Modifier.weight(1f, fill = false))
            if (collapsibleNote && !note.isNullOrBlank()) HelpButton(noteOpen) { noteOpen = !noteOpen }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(22.dp).height(3.dp).panel(FacetShape(2.dp, 2.dp), c.acc, edge = false))
            Canvas(Modifier.padding(start = 6.dp).width(60.dp).height(3.dp)) {
                drawLine(c.line2, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1f)
                drawCircle(c.acc2.copy(alpha = 0.7f), 2.dp.toPx(), Offset(size.width, size.height / 2))
            }
        }
        if (note != null) {
            if (collapsibleNote) HelpText(noteOpen, note)
            else Text(note, style = XdText.note, color = c.fg2)
        }
    }
}

/**
 * A choice card: selectable, with a picture slot on top, a title and a line under it. Grows a
 * little when focused or pressed; the selection is an accent frame.
 */
@Composable
fun ChoiceCard(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    picture: (@Composable () -> Unit)? = null,
) {
    val c = Xd.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else if (focused) 1.03f else 1f, spring(stiffness = 600f), label = "card")
    val frame by animateColorAsState(if (selected) c.acc else if (focused) c.fg2 else c.line, label = "frame")
    val shape = FacetShape(14.dp, 12.dp)
    Column(
        modifier.scale(scale).panel(shape, if (selected) c.acc.copy(alpha = 0.14f) else c.s1, edge = false)
            .border(BorderStroke(if (selected || focused) 2.dp else 1.dp, frame), shape)
            .clickable(interaction, indication = null, role = Role.RadioButton) { MenuSounds.play(Sfx.SWAP); onClick() }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (picture != null) picture()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) Icon(icon, null, Modifier.size(18.dp), tint = if (selected) c.acc else c.fg2)
            Text(title, style = XdText.label, color = c.fg, modifier = Modifier.weight(1f, fill = false))
            if (selected) Canvas(Modifier.size(10.dp)) {
                val d = size.width / 2
                val p = Path().apply { moveTo(d, 0f); lineTo(size.width, d); lineTo(d, size.height); lineTo(0f, d); close() }
                drawPath(p, c.acc)
            }
        }
        if (subtitle != null) Text(subtitle, style = XdText.note, color = c.fg3)
    }
}

/** A row with a title, an optional note and a control at the end; the whole row is one target. */
@Composable
fun XRow(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    val c = Xd.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = FacetShape(10.dp, 8.dp)
    Row(
        modifier.fillMaxWidth().heightIn(min = if (c.controller) 56.dp else 48.dp)
            .then(if (focused) Modifier.border(2.dp, c.acc, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(interaction, indication = null) { MenuSounds.play(Sfx.CONFIRM); onClick() } else Modifier)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(20.dp), tint = c.fg2)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = XdText.label, color = c.fg)
            if (note != null) Text(note, style = XdText.note, color = c.fg3, overflow = TextOverflow.Clip)
        }
        trailing()
    }
}

/** One category on a hub page: where it leads, its icon, name and a line of what is inside. */
class HomeCard(val id: String, val icon: ImageVector, val title: String, val note: String)

/**
 * A hub of categories as cards: two or three columns when there is room, one on a narrow phone.
 * Each card is a big, plain target (no scroll gesture under it eats the tap).
 */
@Composable
fun HomeCards(cards: List<HomeCard>, onOpen: (String) -> Unit) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = maxWidth < 460.dp
        val columns = when { maxWidth >= 760.dp -> 3; maxWidth >= 460.dp -> 2; else -> 1 }
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)) {
            cards.chunked(columns).forEach { row ->
                Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { card -> HubCard(card, compact, Modifier.weight(1f).fillMaxHeight(), onOpen) }
                    repeat(columns - row.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun HubCard(card: HomeCard, compact: Boolean, modifier: Modifier, onOpen: (String) -> Unit) {
    val c = Xd.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.97f else if (focused) 1.02f else 1f, label = "card")
    val shape = FacetShape(12.dp, 12.dp)
    Row(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .panel(shape, if (focused) c.acc.copy(alpha = 0.18f) else c.s1)
            .then(if (focused) Modifier.border(2.dp, c.acc, shape) else Modifier)
            .clickable(interaction, null, role = androidx.compose.ui.semantics.Role.Button) { MenuSounds.play(Sfx.OPEN); onOpen(card.id) }
            .padding(if (compact) 11.dp else 14.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(if (compact) 34.dp else 40.dp).background(c.acc.copy(alpha = 0.16f), FacetShape(9.dp, 7.dp)), contentAlignment = Alignment.Center) {
            Icon(card.icon, null, Modifier.size(if (compact) 19.dp else 22.dp), tint = c.acc)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(card.title, style = if (compact) XdText.labelSm else XdText.label, color = c.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(card.note, style = XdText.tiny, color = c.fg3, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Rows show their explanation behind a "?" instead of always (set false where every word is wanted). */
val LocalHelpBehindButton = androidx.compose.runtime.staticCompositionLocalOf { true }

/** The small "?" that opens a row's explanation, with an accessible 48dp hit target. */
@Composable
fun HelpButton(open: Boolean, onToggle: () -> Unit) {
    val c = dev.dfd.xenolith.ui.design.Xd.colors
    val circle = androidx.compose.foundation.shape.CircleShape
    androidx.compose.foundation.layout.Box(
        Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .focusRing(circle)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = androidx.compose.ui.semantics.Role.Button,
            ) { dev.dfd.x360.sound.MenuSounds.play(dev.dfd.x360.sound.Sfx.OPEN); onToggle() },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier.size(26.dp).clip(circle)
                .background(if (open) c.acc.copy(alpha = 0.22f) else c.s2)
                .border(1.dp, if (open) c.acc else c.line, circle),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Text(
                "?",
                style = dev.dfd.xenolith.ui.design.XdText.labelSm.copy(fontSize = 13.sp),
                color = if (open) c.acc else c.fg2,
            )
        }
    }
}

/**
 * Adaptive option row for settings & preferences: places [control] beside the text on wide
 * layouts with normal font scale, and stacks cleanly below on narrow portrait phones or large fontScale.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun XOptionRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    badge: String? = null,
    badgeTone: XTone = XTone.ACCENT,
    helpText: String? = null,
    control: @Composable () -> Unit,
) {
    val c = Xd.colors
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    var helpOpen by remember(title, helpText) { mutableStateOf(false) }
    val shape = FacetShape(12.dp, 10.dp)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val stacked = maxWidth < 380.dp || fontScale > 1.15f
        Column(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).panel(shape, c.s1)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (icon != null) Icon(icon, null, Modifier.size(20.dp), tint = c.fg2)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            title,
                            style = XdText.label,
                            color = c.fg,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                        if (!badge.isNullOrBlank()) {
                            Box(Modifier.align(Alignment.CenterVertically)) { XBadge(badge, tone = badgeTone) }
                        }
                    }
                    if (!summary.isNullOrBlank()) {
                        Text(summary, style = XdText.note, color = c.fg3)
                    }
                }
                if (!helpText.isNullOrBlank()) HelpButton(helpOpen) { helpOpen = !helpOpen }
                if (!stacked) Box(Modifier.align(Alignment.CenterVertically)) { control() }
            }
            if (stacked) Box(Modifier.fillMaxWidth().padding(top = 2.dp)) { control() }
            HelpText(helpOpen, helpText)
        }
    }
}

/** The explanation a [HelpButton] opens, sliding in under the title. */
@Composable
fun HelpText(open: Boolean, text: String?) {
    if (text.isNullOrBlank()) return
    val c = dev.dfd.xenolith.ui.design.Xd.colors
    androidx.compose.animation.AnimatedVisibility(open) {
        androidx.compose.material3.Text(text, style = dev.dfd.xenolith.ui.design.XdText.note, color = c.fg3,
            modifier = Modifier.padding(top = 4.dp).widthIn(max = 640.dp))
    }
}

/**
 * A soft, blurred-looking backdrop of [model] without a blur pass: the picture decoded tiny
 * ([w]×[h] px) and stretched with bilinear filtering. A RenderEffect blur re-runs on every frame
 * the screen draws; this costs one small texture.
 */
@Composable
fun SoftImage(model: Any?, modifier: Modifier, alpha: Float = 1f, w: Int = 48, h: Int = 28) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val request = remember(model, w, h) { coil.request.ImageRequest.Builder(context).data(model).size(w, h).build() }
    coil.compose.AsyncImage(request, null, modifier, contentScale = androidx.compose.ui.layout.ContentScale.Crop, alpha = alpha,
        filterQuality = androidx.compose.ui.graphics.FilterQuality.Low)
}

/** Semantic tone for [XBadge] and [XNote]. */
enum class XTone { NEUTRAL, INFO, OK, WARN, ERROR, ACCENT }

/** A Xenolith panel card (LookColors + FacetShape) with an optional title bar. */
@Composable
fun XCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    trailing: String? = null,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Xd.colors
    Column(
        modifier.panel(FacetShape(14.dp, 12.dp), c.s1).padding(padding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (title != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (icon != null) Icon(icon, null, Modifier.size(16.dp), tint = c.acc)
                Text(
                    title.uppercase(),
                    style = XdText.cardHead,
                    color = c.fg3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = trailing != null),
                )
                if (trailing != null) Text(trailing, style = XdText.small, color = c.fg2, maxLines = 1)
            }
        }
        content()
    }
}

/** A crisp status or category pill styled exclusively from LookColors. */
@Composable
fun XBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: XTone = XTone.NEUTRAL,
    icon: ImageVector? = null,
) {
    val c = Xd.colors
    val tint = when (tone) {
        XTone.NEUTRAL -> c.fg2
        XTone.INFO -> c.exposed
        XTone.OK -> c.ok
        XTone.WARN -> c.warn
        XTone.ERROR -> c.errText
        XTone.ACCENT -> c.acc
    }
    val bg = when (tone) {
        XTone.NEUTRAL -> c.s2
        else -> tint.copy(alpha = 0.16f)
    }
    val shape = FacetShape(6.dp, 6.dp)
    Row(
        modifier.clip(shape).background(bg).border(1.dp, tint.copy(alpha = 0.30f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(12.dp), tint = tint)
        Text(text, style = XdText.tiny, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** An inline informational or warning callout banner using LookColors. */
@Composable
fun XNote(
    text: String,
    modifier: Modifier = Modifier,
    tone: XTone = XTone.INFO,
    icon: ImageVector? = null,
) {
    val c = Xd.colors
    val tint = when (tone) {
        XTone.NEUTRAL -> c.fg2
        XTone.INFO -> c.exposed
        XTone.OK -> c.ok
        XTone.WARN -> c.warn
        XTone.ERROR -> c.errText
        XTone.ACCENT -> c.acc
    }
    val fg = when (tone) {
        XTone.ERROR -> c.dangerText
        XTone.NEUTRAL -> c.fg2
        else -> c.fg
    }
    Row(
        modifier.fillMaxWidth().panel(FacetShape(10.dp, 8.dp), tint.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(16.dp), tint = tint)
        Text(text, style = XdText.note, color = fg, modifier = Modifier.weight(1f))
    }
}

/** A key-value metadata table built on LookColors. */
@Composable
fun XKv(items: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    val c = Xd.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEachIndexed { idx, (k, v) ->
            if (idx > 0) XDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Text(k, style = XdText.small, color = c.fg3, modifier = Modifier.weight(0.42f))
                Text(v, style = XdText.bodySm, color = c.fg, modifier = Modifier.weight(0.58f))
            }
        }
    }
}

/** A subtle hairline separator using [Xd.colors].line. */
@Composable
fun XDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Xd.colors.line))
}

/** A centered empty state message with optional action content. */
@Composable
fun XEmpty(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    val c = Xd.colors
    Column(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text, style = XdText.bodySm, color = c.fg3, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        action?.invoke()
    }
}

/** An animated collapsible panel for advanced or engine-internal options. */
@Composable
fun XCollapsibleSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Xd.colors
    val angle by animateFloatAsState(if (expanded) 180f else 0f, spring(stiffness = 500f), label = "chevron")
    val shape = FacetShape(12.dp, 10.dp)
    Column(
        modifier.fillMaxWidth().panel(shape, c.s1).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = if (c.controller) 48.dp else 44.dp)
                .clickable(role = Role.Button) { MenuSounds.play(Sfx.OPEN); onToggle() }
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = XdText.label, color = c.fg, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false))
                    if (!badge.isNullOrBlank()) XBadge(badge, tone = if (expanded) XTone.ACCENT else XTone.NEUTRAL)
                }
                if (!subtitle.isNullOrBlank()) Text(subtitle, style = XdText.tiny, color = c.fg3)
            }
            Icon(
                dev.dfd.xenolith.ui.design.XdIcons.chevD,
                contentDescription = null,
                modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = angle },
                tint = if (expanded) c.acc else c.fg2,
            )
        }
        androidx.compose.animation.AnimatedVisibility(expanded) {
            Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }
}
