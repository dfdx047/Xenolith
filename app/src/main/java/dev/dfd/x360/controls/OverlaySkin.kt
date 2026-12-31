// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.controls

import android.content.Context
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.x360.look.ControlSkin
import dev.dfd.x360.look.LookStore

/**
 * How the on-screen controls are painted in the modern style: each theme has its own (chosen
 * in Controls, or the theme's). Read again whenever an overlay is created, also in the game's
 * process, from the look's preferences.
 */
data class OverlaySkin(
    val skin: ControlSkin,
    /** The body of buttons, sticks and the d-pad, and how opaque it is idle and pressed. */
    val body: Color,
    val bodyAlpha: Float,
    val bodyPressedAlpha: Float,
    val bodyPressed: Color,
    /** The edge line, idle and pressed. */
    val rim: Color,
    val rimAlpha: Float,
    val rimPressedAlpha: Float,
    /** Lit parts: a pressed d-pad arm, a held stick's rim. */
    val accent: Color,
    /** A, B, X and Y in their colours, or all in [ink]. */
    val colouredLetters: Boolean,
    val ink: Color,
    /** The rim is drawn twice, a fine inner line (the Nexus' blades). */
    val doubleRim: Boolean,
) {
    companion object {
        private val GLASS = Color(0xFF0B0F0D)
        private val GLASS_PRESSED = Color(0xFF26302B)

        @Volatile var current: OverlaySkin = of(ControlSkin.GLASS, Color(0xFF8FDB4F))
            private set

        fun load(context: Context): OverlaySkin {
            val look = runCatching { LookStore.current(context) }.getOrNull()
            val skin = look?.controlSkinShown ?: ControlSkin.GLASS
            val accent = when (skin) {
                ControlSkin.SOLID -> Color(look?.solidTone?.argb ?: 0xFF8FDB4F)
                ControlSkin.MATERIAL -> systemAccent(context) ?: Color(0xFF9CCBFF)
                else -> Color(0xFF8FDB4F)
            }
            return of(skin, accent).also { current = it }
        }

        private fun systemAccent(context: Context): Color? =
            if (Build.VERSION.SDK_INT >= 31) runCatching { Color(context.getColor(android.R.color.system_accent1_200)) }.getOrNull() else null

        fun of(skin: ControlSkin, accent: Color): OverlaySkin = when (skin) {
            ControlSkin.NEXUS -> OverlaySkin(skin, GLASS, 0.50f, 0.78f, Color(0xFF1C2A1C), accent, 0.50f, 0.95f, accent,
                colouredLetters = true, ink = Color.White, doubleRim = true)
            ControlSkin.GLASS -> OverlaySkin(skin, GLASS, 0.46f, 0.72f, GLASS_PRESSED, Color.White, 0.32f, 0.85f, Color.White,
                colouredLetters = true, ink = Color.White, doubleRim = false)
            ControlSkin.MATERIAL -> OverlaySkin(skin, mix(accent, Color.Black, 0.70f), 0.66f, 0.90f, mix(accent, Color.Black, 0.35f),
                accent, 0.0f, 0.0f, accent, colouredLetters = false, ink = mix(accent, Color.White, 0.75f), doubleRim = false)
            ControlSkin.SOLID -> OverlaySkin(skin, mix(accent, Color.Black, 0.55f), 0.72f, 0.92f, accent, mix(accent, Color.White, 0.4f), 0.65f, 1f,
                mix(accent, Color.White, 0.5f), colouredLetters = false, ink = Color.White, doubleRim = false)
            ControlSkin.OUTLINE -> OverlaySkin(skin, Color.Black, 0.0f, 0.30f, Color.Black, Color.White, 0.70f, 1f, Color.White,
                colouredLetters = true, ink = Color.White, doubleRim = false)
        }

        private fun mix(a: Color, b: Color, t: Float) = Color(
            a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, 1f)
    }
}

/** A small sample of the chosen look: the face buttons and a stick, as they show in game. */
@androidx.compose.runtime.Composable
fun SkinPreview(look: dev.dfd.x360.look.Look) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val k = androidx.compose.runtime.remember(look.controlSkinShown, look.solidTone) { OverlaySkin.load(context) }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    androidx.compose.foundation.Canvas(
        androidx.compose.ui.Modifier.fillMaxWidthCompat().height(110.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF5E7C8F), Color(0xFF2B3A2E), Color(0xFFB59A6A))))
    ) {
        val r = size.height * 0.16f
        val rim = 1.5.dp.toPx()
        fun disc(center: androidx.compose.ui.geometry.Offset, radius: Float, pressed: Boolean, rimColor: Color? = null) {
            drawCircle((if (pressed) k.bodyPressed else k.body).copy(alpha = if (pressed) k.bodyPressedAlpha else k.bodyAlpha), radius, center)
            val ra = if (pressed) k.rimPressedAlpha else k.rimAlpha
            if (ra > 0f) drawCircle((rimColor ?: k.rim).copy(alpha = ra), radius - rim / 2f, center, style = androidx.compose.ui.graphics.drawscope.Stroke(rim))
            if (k.doubleRim) drawCircle(Color.White.copy(alpha = 0.14f), radius - rim * 3f, center, style = androidx.compose.ui.graphics.drawscope.Stroke(rim * 0.6f))
            if (pressed && ra == 0f) drawCircle(k.accent.copy(alpha = 0.9f), radius - rim, center, style = androidx.compose.ui.graphics.drawscope.Stroke(rim * 1.6f))
        }
        // Stick on the left, held a little up-right.
        val sc = androidx.compose.ui.geometry.Offset(size.width * 0.22f, size.height / 2f)
        val sr = size.height * 0.36f
        drawCircle(k.body.copy(alpha = k.bodyAlpha * 0.75f), sr, sc)
        drawCircle(k.rim.copy(alpha = (k.rimAlpha * 0.7f).coerceAtLeast(0.18f)), sr, sc, style = androidx.compose.ui.graphics.drawscope.Stroke(rim))
        val knob = androidx.compose.ui.geometry.Offset(sc.x + sr * 0.3f, sc.y - sr * 0.25f)
        drawCircle(if (k.bodyAlpha == 0f) Color.Black.copy(alpha = 0.25f) else k.body.copy(alpha = 0.9f), sr * 0.56f, knob)
        drawCircle(k.accent.copy(alpha = 0.9f), sr * 0.56f, knob, style = androidx.compose.ui.graphics.drawscope.Stroke(rim))
        // Face buttons on the right, A pressed.
        val fc = androidx.compose.ui.geometry.Offset(size.width * 0.76f, size.height / 2f)
        val d = r * 1.45f
        val letters = listOf("Y" to Color(0xFFFFD447), "X" to Color(0xFF5DA9FF), "B" to Color(0xFFFF6A5F), "A" to Color(0xFF7BDA55))
        val at = listOf(androidx.compose.ui.geometry.Offset(fc.x, fc.y - d), androidx.compose.ui.geometry.Offset(fc.x - d, fc.y),
            androidx.compose.ui.geometry.Offset(fc.x + d, fc.y), androidx.compose.ui.geometry.Offset(fc.x, fc.y + d))
        letters.forEachIndexed { i, (l, col) ->
            val ink = if (k.colouredLetters) col else k.ink
            val pressed = l == "A"
            disc(at[i], r, pressed, if (pressed) ink else null)
            val t = measurer.measure(l, androidx.compose.ui.text.TextStyle(color = ink, fontSize = (r * 0.9f / density).sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
            drawText(t, topLeft = androidx.compose.ui.geometry.Offset(at[i].x - t.size.width / 2f, at[i].y - t.size.height / 2f))
        }
    }
}

private fun androidx.compose.ui.Modifier.fillMaxWidthCompat() = this.fillMaxWidth().widthIn(max = 420.dp)
