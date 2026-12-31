// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.controls

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.dfd.x360.look.panel
import dev.dfd.x360.ui.FacetShape
import dev.dfd.xenolith.R
import dev.dfd.xenolith.ui.design.Xd
import dev.dfd.xenolith.ui.design.XdButton
import dev.dfd.xenolith.ui.design.XdButtonKind
import dev.dfd.xenolith.ui.design.XdButtonSize
import dev.dfd.xenolith.ui.design.XdChip
import dev.dfd.xenolith.ui.design.XdIcons
import dev.dfd.xenolith.ui.design.XdSegmented
import dev.dfd.xenolith.ui.design.XdSheet
import dev.dfd.xenolith.ui.design.XdStepper
import dev.dfd.xenolith.ui.design.XdSwitch
import dev.dfd.xenolith.ui.design.XdText
import dev.dfd.xenolith.ui.design.XdTextInput

/** Controls › Macros: the list, and a sheet to make or change one. */
@Composable
fun MacrosSection() {
    val c = Xd.colors
    val context = LocalContext.current
    remember { MacroStore.load(context) }
    val macros by MacroStore.macros.collectAsState()
    var editing by remember { mutableStateOf<Macro?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (macros.isEmpty()) Text(stringResource(R.string.x_mac_none), style = XdText.bodySm, color = c.fg3)
        for (m in macros) {
            Row(Modifier.fillMaxWidth().panel(FacetShape(10.dp, 10.dp), c.s1).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(m.name.take(4), style = XdText.label, color = c.acc, modifier = Modifier.widthIn(min = 44.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(modeLabel(m.mode)), style = XdText.labelSm, color = c.fg)
                    Text(m.steps.joinToString("  ›  ") { stepText(it) }, style = XdText.tiny, color = c.fg3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                XdSwitch(m.enabled, { on -> MacroStore.put(context, m.copy(enabled = on)) })
                XdButton("", { editing = m }, size = XdButtonSize.SM, kind = XdButtonKind.GHOST, icon = XdIcons.sliders)
            }
        }
        XdButton(stringResource(R.string.x_mac_new), {
            editing = Macro(System.currentTimeMillis(), "M${macros.size + 1}", steps = listOf(MacroStep(listOf(dev.dfd.xenolith.gamepad.Kc.A), 80)))
        }, icon = XdIcons.plus, kind = XdButtonKind.PRIMARY, size = XdButtonSize.SM)
    }
    editing?.let { start -> MacroSheet(start, onDone = { editing = null }) }
}

@Composable
private fun pauseText() = stringResource(R.string.x_mac_pause)

private fun stepText(s: MacroStep) = (if (s.keys.isEmpty()) "…" else s.keys.joinToString("+") { MacroStore.label(it) }) + " ${s.ms}ms"

private fun modeLabel(m: MacroMode) = when (m) {
    MacroMode.ONCE -> R.string.x_mac_ONCE; MacroMode.REPEAT -> R.string.x_mac_REPEAT; MacroMode.TURBO -> R.string.x_mac_TURBO
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MacroSheet(start: Macro, onDone: () -> Unit) {
    val c = Xd.colors
    val context = LocalContext.current
    var m by remember { mutableStateOf(start) }
    var selectedStep by remember { mutableStateOf(0) }
    XdSheet(onDismiss = onDone, title = m.name.ifBlank { stringResource(R.string.x_mac_new) }, wide = true, actions = {
        XdButton(stringResource(R.string.x_mac_delete), { MacroStore.remove(context, m.id); onDone() }, kind = XdButtonKind.DANGER)
        XdButton(stringResource(R.string.x_mac_save), { MacroStore.put(context, m); onDone() }, kind = XdButtonKind.PRIMARY)
    }) {
        Text(stringResource(R.string.x_mac_name), style = XdText.labelSm, color = c.fg2)
        XdTextInput(m.name, { m = m.copy(name = it.take(4)) }, mono = false, width = 160.dp)
        Text(stringResource(R.string.x_mac_mode), style = XdText.labelSm, color = c.fg2)
        XdSegmented(MacroMode.entries.map { it to stringResource(modeLabel(it)) }, m.mode, { m = m.copy(mode = it) })
        Text(stringResource(R.string.x_mac_steps), style = XdText.labelSm, color = c.fg2)
        val pause = pauseText()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            m.steps.forEachIndexed { i, s ->
                XdChip("${i + 1}. " + (if (s.keys.isEmpty()) pause else s.keys.joinToString("+") { MacroStore.label(it) }) + " · ${s.ms}ms",
                    i == selectedStep, { selectedStep = i })
            }
            XdChip("+ " + stringResource(R.string.x_mac_step_add), false, {
                m = m.copy(steps = m.steps + MacroStep(emptyList(), 100)); selectedStep = m.steps.lastIndex
            })
        }
        m.steps.getOrNull(selectedStep)?.let { step ->
            Column(Modifier.fillMaxWidth().panel(FacetShape(10.dp, 10.dp), c.s1).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((kc, label) in MacroStore.BUTTONS) XdChip(label, kc in step.keys, {
                        val keys = if (kc in step.keys) step.keys - kc else step.keys + kc
                        m = m.copy(steps = m.steps.toMutableList().also { it[selectedStep] = step.copy(keys = keys) })
                    })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    XdStepper("${step.ms} ms",
                        { m = m.copy(steps = m.steps.toMutableList().also { it[selectedStep] = step.copy(ms = (step.ms - if (step.ms > 100) 50 else 16).coerceAtLeast(16)) }) },
                        { m = m.copy(steps = m.steps.toMutableList().also { it[selectedStep] = step.copy(ms = (step.ms + if (step.ms >= 100) 50 else 16).coerceAtMost(5000)) }) },
                        minLabelWidth = 84.dp)
                    if (m.steps.size > 1) XdButton(stringResource(R.string.x_mac_delete), {
                        m = m.copy(steps = m.steps.filterIndexed { i, _ -> i != selectedStep }); selectedStep = (selectedStep - 1).coerceAtLeast(0)
                    }, size = XdButtonSize.SM, kind = XdButtonKind.GHOST)
                }
            }
        }
        Text(stringResource(R.string.x_mac_place), style = XdText.labelSm, color = c.fg2)
        PlacePad(m) { x, y -> m = m.copy(x = x, y = y) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.x_mac_size), style = XdText.labelSm, color = c.fg2)
            XdStepper("${(m.size * 100).toInt()}%", { m = m.copy(size = (m.size - 0.1f).coerceAtLeast(0.6f)) },
                { m = m.copy(size = (m.size + 0.1f).coerceAtMost(1.8f)) })
        }
    }
}

/** A small 16:9 screen with the other macros faint and this one to drag or tap into place. */
@Composable
private fun PlacePad(m: Macro, onMove: (Float, Float) -> Unit) {
    val c = Xd.colors
    val others by MacroStore.macros.collectAsState()
    Canvas(Modifier.fillMaxWidth().widthIn(max = 460.dp).aspectRatio(16f / 9f).clip(FacetShape(10.dp, 10.dp)).background(c.s2)
        .border(1.dp, c.line2, FacetShape(10.dp, 10.dp))
        .pointerInput(Unit) { detectTapGestures { p -> onMove((p.x / size.width).coerceIn(0.04f, 0.96f), (p.y / size.height).coerceIn(0.06f, 0.94f)) } }
        .pointerInput(Unit) { detectDragGestures { ch, _ -> onMove((ch.position.x / size.width).coerceIn(0.04f, 0.96f), (ch.position.y / size.height).coerceIn(0.06f, 0.94f)) } }
    ) {
        val r = size.height * 0.07f
        // Where the usual controls sit: sticks and the face buttons, for reference.
        for ((x, y) in listOf(0.12f to 0.72f, 0.88f to 0.6f, 0.7f to 0.85f, 0.25f to 0.88f)) drawCircle(Color.White.copy(alpha = 0.10f), r * 1.6f, Offset(x * size.width, y * size.height))
        for (o in others) if (o.id != m.id) drawCircle(Color.White.copy(alpha = 0.25f), r * o.size, Offset(o.x * size.width, o.y * size.height), style = Stroke(2f))
        drawCircle(c.acc, r * m.size, Offset(m.x * size.width, m.y * size.height))
    }
}
