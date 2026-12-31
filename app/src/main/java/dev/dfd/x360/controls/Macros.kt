// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.controls

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import dev.dfd.xenolith.gamepad.Kc

/** One step: these console buttons held for [ms] (no buttons: a pause). */
@Serializable
data class MacroStep(val keys: List<Int>, val ms: Int)

@Serializable
enum class MacroMode {
    /** One touch plays the whole sequence. */
    ONCE,
    /** The sequence repeats while the button is held. */
    REPEAT,
    /** The step's buttons are pressed on and off quickly while held (turbo). */
    TURBO,
}

/** A macro button on the touch controls: a name, how it plays, its steps and its place. */
@Serializable
data class Macro(
    val id: Long,
    val name: String,
    val mode: MacroMode = MacroMode.ONCE,
    val steps: List<MacroStep> = emptyList(),
    val x: Float = 0.5f,
    val y: Float = 0.25f,
    val size: Float = 1f,
    val enabled: Boolean = true,
)

/** The macros, kept for every game in the look's process-safe preferences. */
object MacroStore {
    private const val PREFS = "x360_macros"
    private val json = Json { ignoreUnknownKeys = true }
    private val state = MutableStateFlow<List<Macro>>(emptyList())
    val macros: StateFlow<List<Macro>> = state.asStateFlow()

    fun load(context: Context): List<Macro> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("list", null)
        val list = raw?.let { runCatching { json.decodeFromString<List<Macro>>(it) }.getOrNull() }.orEmpty()
        state.value = list
        return list
    }

    fun save(context: Context, list: List<Macro>) {
        state.value = list
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString("list", json.encodeToString(list)) }
    }

    fun put(context: Context, m: Macro) = save(context, state.value.filter { it.id != m.id } + m)
    fun remove(context: Context, id: Long) = save(context, state.value.filter { it.id != id })

    /** Labels for the console buttons a step can press, in the editor's order. */
    val BUTTONS = listOf(
        Kc.A to "A", Kc.B to "B", Kc.X to "X", Kc.Y to "Y",
        Kc.SHOULDER_L to "LB", Kc.SHOULDER_R to "RB", Kc.TRIGGER_L to "LT", Kc.TRIGGER_R to "RT",
        Kc.DPAD_UP to "↑", Kc.DPAD_DOWN to "↓", Kc.DPAD_LEFT to "←", Kc.DPAD_RIGHT to "→",
        Kc.THUMB_PRESS_L to "LS", Kc.THUMB_PRESS_R to "RS", Kc.START to "Start", Kc.BACK to "Back",
    )

    fun label(kc: Int) = BUTTONS.firstOrNull { it.first == kc }?.second ?: "?"
}

/**
 * The macro buttons over the game, on top of the touch controls. Each press plays its steps
 * through [sink] (the same path as the on-screen buttons), and lets go of everything it held.
 */
@Composable
fun MacroOverlay(opacity: Float, sink: (Int, Boolean, Int) -> Unit, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val macros = remember { MacroStore.load(context).filter { it.enabled && it.steps.isNotEmpty() } }
    if (macros.isEmpty()) return
    val scope = rememberCoroutineScope()
    val running = remember { mutableStateMapOf<Long, Job>() }
    val measurer = rememberTextMeasurer()
    val skin = OverlaySkin.current

    fun play(m: Macro, held: () -> Boolean): Job = scope.launch {
        val down = mutableSetOf<Int>()
        try {
            do {
                for (step in m.steps) {
                    if (m.mode == MacroMode.TURBO) {
                        while (isActive && held()) {
                            step.keys.forEach { sink(it, true, Kc.VALUE_UNUSED); down += it }
                            delay(maxOf(16L, step.ms / 2L))
                            step.keys.forEach { sink(it, false, Kc.VALUE_UNUSED); down -= it }
                            delay(maxOf(16L, step.ms / 2L))
                        }
                        break
                    }
                    step.keys.forEach { sink(it, true, Kc.VALUE_UNUSED); down += it }
                    delay(step.ms.toLong().coerceAtLeast(16L))
                    step.keys.forEach { sink(it, false, Kc.VALUE_UNUSED); down -= it }
                }
            } while (isActive && m.mode == MacroMode.REPEAT && held())
        } finally {
            down.forEach { sink(it, false, Kc.VALUE_UNUSED) }
            running.remove(m.id)
        }
    }

    BoxWithConstraints(modifier) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val density = androidx.compose.ui.platform.LocalDensity.current
        for (m in macros) {
            // Each macro is its own small box: touches elsewhere reach the controls below.
            val side = 52.dp * m.size
            val sidePx = with(density) { side.toPx() }
            androidx.compose.foundation.layout.Box(
                Modifier
                    .offset { androidx.compose.ui.unit.IntOffset((m.x * w - sidePx / 2f).toInt(), (m.y * h - sidePx / 2f).toInt()) }
                    .size(side)
                    .pointerInput(m.id) {
                        awaitEachGesture {
                            val first = awaitFirstDown(requireUnconsumed = false)
                            first.consume()
                            var holding = true
                            if (running[m.id]?.isActive != true) running[m.id] = play(m) { holding }
                            while (true) {
                                val e = awaitPointerEvent()
                                val ch = e.changes.firstOrNull { it.id == first.id } ?: break
                                ch.consume()
                                if (!ch.pressed) break
                            }
                            holding = false
                            if (m.mode == MacroMode.TURBO) running[m.id]?.cancel()
                        }
                    },
            ) {
                val active = running[m.id]?.isActive == true
                Canvas(Modifier.fillMaxSize()) {
                    val c = center
                    val r = size.minDimension / 2f
                    drawCircle((if (active) skin.bodyPressed else skin.body).copy(alpha = ((if (active) skin.bodyPressedAlpha else skin.bodyAlpha).coerceAtLeast(0.25f)) * opacity), r, c)
                    drawCircle((if (active) skin.accent else skin.rim).copy(alpha = (if (active) 0.95f else skin.rimAlpha.coerceAtLeast(0.4f)) * opacity),
                        r - 1.5f, c, style = Stroke(3f))
                    val t = measurer.measure(m.name.take(4), TextStyle(color = skin.ink.copy(alpha = 0.92f * opacity), fontSize = (r * 0.55f / this.density).sp,
                        fontWeight = FontWeight.Bold))
                    drawText(t, topLeft = Offset(c.x - t.size.width / 2f, c.y - t.size.height / 2f))
                }
            }
        }
    }
}
