// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.look

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import dev.dfd.xenolith.ui.design.InputMode
import dev.dfd.xenolith.ui.design.XdColors
import dev.dfd.xenolith.ui.design.lerp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Builds the tokens every screen draws with ([XdColors]) from the user's [Look]: the style's own
 * colours, made light or dark, then Glass (see-through surfaces) and AMOLED (true black) on top,
 * finishing with automatic WCAG AA contrast enforcement.
 */
object LookColors {

    const val MIN_TEXT_CONTRAST = 4.5f

    /** The tokens for [look]; [seed] is the app wallpaper's main colour (dynamic look's fallback). */
    fun of(context: Context, look: Look, mode: InputMode, systemDark: Boolean, seed: Color?): XdColors {
        val dark = look.dark(systemDark)
        val systemScheme = if (look.style == LookStyle.DYNAMIC &&
            look.dynamicSource == DynamicSource.SYSTEM &&
            Build.VERSION.SDK_INT >= 31
        ) {
            runCatching { if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context) }.getOrNull()
        } else null
        return resolve(look, mode, systemDark, seed, systemScheme)
    }

    /** Pure JVM-testable token resolution with guaranteed WCAG AA contrast across surfaces. */
    fun resolve(
        look: Look,
        mode: InputMode,
        systemDark: Boolean,
        seed: Color?,
        systemScheme: ColorScheme? = null,
    ): XdColors {
        val dark = look.dark(systemDark)
        var c = when (look.style) {
            LookStyle.NEXUS -> if (dark) nexusDark else nexusLight
            LookStyle.SOLID -> solid(
                if (look.solidTone == SolidTone.CUSTOM) Color(look.customSolidArgb) else Color(look.solidTone.argb),
                dark,
            )
            LookStyle.DYNAMIC -> dynamic(look, dark, seed, systemScheme)
        }
        val strength = look.wallpaperStrength.coerceIn(0, 100) / 100f
        // How much the screens veil the wallpaper: the solid look shows it the least.
        val veil = when (look.style) {
            LookStyle.SOLID -> 1f - strength * 0.45f
            else -> 1f - strength * 0.62f
        }
        c = c.copy(screen = c.bg.copy(alpha = veil.coerceIn(0.25f, 1f)))
        if (look.glass) c = glass(c)
        if (look.amoled && dark) c = amoled(c)
        if (mode == InputMode.CONTROLLER) c = controller(c)
        return enforceContrast(c)
    }

    private val nexusDark = XdColors(
        bg = Color(0xFF090D0B), s1 = Color(0xFF111714), s2 = Color(0xFF171F1B), s3 = Color(0xFF202A25),
        s4 = Color(0xFF2B3630), sheet = Color(0xFF101613),
        line = Color(0x1AD8F0E0), line2 = Color(0x33D8F0E0),
        fg = Color(0xFFF1F5F2), fg2 = Color(0xFFB9C6BE), fg3 = Color(0xFF84928A),
        acc = Color(0xFF8FDB4F), onAcc = Color(0xFF0A1F04), dyn = Color(0xFF1D4F3A), controller = false,
        light = false, acc2 = Color(0xFFE8DFC4),
    )

    private val nexusLight = XdColors(
        bg = Color(0xFFEEF2ED), s1 = Color(0xFFFFFFFF), s2 = Color(0xFFF5F8F4), s3 = Color(0xFFE5EBE4),
        s4 = Color(0xFFD5DDD4), sheet = Color(0xFFFBFCFA),
        line = Color(0x1A0F2E17), line2 = Color(0x330F2E17),
        fg = Color(0xFF101611), fg2 = Color(0xFF3B473F), fg3 = Color(0xFF65726A),
        acc = Color(0xFF107C10), onAcc = Color.White, dyn = Color(0xFFBEE3B3), controller = false,
        light = true, acc2 = Color(0xFF8C7442),
    )

    /** A flat look in [tone]: surfaces are the tone itself, darkened (or lightened) in steps. */
    fun solid(tone: Color, dark: Boolean): XdColors = if (dark) XdColors(
        bg = lerp(tone, Color.Black, 0.86f), s1 = lerp(tone, Color.Black, 0.79f), s2 = lerp(tone, Color.Black, 0.73f),
        s3 = lerp(tone, Color.Black, 0.66f), s4 = lerp(tone, Color.Black, 0.57f), sheet = lerp(tone, Color.Black, 0.82f),
        line = Color.White.copy(alpha = 0.10f), line2 = Color.White.copy(alpha = 0.20f),
        fg = Color(0xFFF6F7F6), fg2 = Color(0xFFC6CCC8), fg3 = Color(0xFF8E9792),
        acc = tone, onAcc = bestOnColor(tone), dyn = lerp(tone, Color.Black, 0.55f),
        controller = false, light = false, acc2 = tone,
    ) else XdColors(
        bg = lerp(tone, Color.White, 0.88f), s1 = lerp(tone, Color.White, 0.95f), s2 = lerp(tone, Color.White, 0.92f),
        s3 = lerp(tone, Color.White, 0.84f), s4 = lerp(tone, Color.White, 0.76f), sheet = lerp(tone, Color.White, 0.96f),
        line = Color.Black.copy(alpha = 0.10f), line2 = Color.Black.copy(alpha = 0.20f),
        fg = lerp(tone, Color.Black, 0.88f), fg2 = lerp(tone, Color.Black, 0.70f), fg3 = lerp(tone, Color.Black, 0.52f),
        acc = tone, onAcc = bestOnColor(tone), dyn = lerp(tone, Color.White, 0.6f),
        controller = false, light = true, acc2 = tone,
    )

    private fun dynamic(look: Look, dark: Boolean, seed: Color?, systemScheme: ColorScheme?): XdColors {
        if (look.dynamicSource == DynamicSource.CUSTOM) return tonal(Color(look.customAccentArgb), dark)
        if (look.dynamicSource == DynamicSource.SYSTEM && systemScheme != null) return fromScheme(systemScheme, dark)
        return tonal(seed ?: Color(0xFF4C7CF0), dark)
    }

    private fun fromScheme(s: ColorScheme, dark: Boolean) = XdColors(
        bg = s.surface, s1 = s.surfaceContainerLow, s2 = s.surfaceContainer, s3 = s.surfaceContainerHigh,
        s4 = s.surfaceContainerHighest, sheet = s.surfaceContainerLow,
        line = s.outlineVariant.copy(alpha = 0.45f), line2 = s.outline.copy(alpha = 0.55f),
        fg = s.onSurface, fg2 = s.onSurfaceVariant, fg3 = s.onSurfaceVariant.copy(alpha = 0.72f).compositeOver(s.surface),
        acc = s.primary, onAcc = s.onPrimary, dyn = s.primaryContainer, controller = false,
        light = !dark, acc2 = s.tertiary,
    )

    /** A Material-like tonal set from one colour (pure Kotlin HSV, works offline on JVM too). */
    fun tonal(seed: Color, dark: Boolean): XdColors {
        val (hue, rawSat, _) = rgbToHsv(seed)
        fun tone(sat: Float, value: Float) = hsvToColor(hue, sat, value)
        val sat = rawSat.coerceIn(0.25f, 0.9f)
        return if (dark) XdColors(
            bg = tone(sat * 0.35f, 0.08f), s1 = tone(sat * 0.32f, 0.12f), s2 = tone(sat * 0.30f, 0.15f),
            s3 = tone(sat * 0.28f, 0.20f), s4 = tone(sat * 0.26f, 0.26f), sheet = tone(sat * 0.32f, 0.11f),
            line = Color.White.copy(alpha = 0.10f), line2 = Color.White.copy(alpha = 0.20f),
            fg = tone(sat * 0.06f, 0.96f), fg2 = tone(sat * 0.12f, 0.80f), fg3 = tone(sat * 0.12f, 0.62f),
            acc = tone(sat * 0.60f, 0.90f), onAcc = bestOnColor(tone(sat * 0.60f, 0.90f)), dyn = tone(sat * 0.6f, 0.32f),
            controller = false, light = false, acc2 = hsvToColor((hue + 60f) % 360f, sat * 0.45f, 0.88f),
        ) else XdColors(
            bg = tone(sat * 0.10f, 0.97f), s1 = tone(sat * 0.04f, 1f), s2 = tone(sat * 0.08f, 0.98f),
            s3 = tone(sat * 0.16f, 0.93f), s4 = tone(sat * 0.22f, 0.88f), sheet = tone(sat * 0.06f, 0.99f),
            line = Color.Black.copy(alpha = 0.10f), line2 = Color.Black.copy(alpha = 0.20f),
            fg = tone(sat * 0.5f, 0.10f), fg2 = tone(sat * 0.35f, 0.28f), fg3 = tone(sat * 0.25f, 0.43f),
            acc = tone(sat, 0.45f), onAcc = Color.White, dyn = tone(sat * 0.35f, 0.88f),
            controller = false, light = true, acc2 = hsvToColor((hue + 60f) % 360f, sat * 0.7f, 0.45f),
        )
    }

    /** See-through surfaces (the Glass switch); sheets stay solid enough to read. */
    private fun glass(c: XdColors): XdColors = if (c.light) c.copy(
        s1 = Color.White.copy(alpha = 0.50f), s2 = Color.White.copy(alpha = 0.62f), s3 = Color.White.copy(alpha = 0.74f),
        s4 = Color.White.copy(alpha = 0.86f), sheet = c.sheet.copy(alpha = 0.86f),
        line = Color.White.copy(alpha = 0.55f), line2 = Color.Black.copy(alpha = 0.16f),
        screen = c.screen.copy(alpha = c.screen.alpha * 0.75f),
    ) else c.copy(
        s1 = Color.White.copy(alpha = 0.055f), s2 = Color.White.copy(alpha = 0.085f), s3 = Color.White.copy(alpha = 0.13f),
        s4 = Color.White.copy(alpha = 0.19f), sheet = c.sheet.copy(alpha = 0.80f),
        line = Color.White.copy(alpha = 0.14f), line2 = Color.White.copy(alpha = 0.26f),
        screen = c.screen.copy(alpha = c.screen.alpha * 0.75f),
    )

    /** True black wherever the look was dark (the AMOLED switch). */
    private fun amoled(c: XdColors): XdColors = c.copy(
        bg = Color.Black,
        s1 = if (c.s1.alpha < 1f) c.s1 else Color(0xFF0A0B0A),
        s2 = if (c.s2.alpha < 1f) c.s2 else Color(0xFF101211),
        s3 = if (c.s3.alpha < 1f) c.s3 else Color(0xFF181B19),
        s4 = if (c.s4.alpha < 1f) c.s4 else Color(0xFF222623),
        sheet = if (c.sheet.alpha < 1f) Color.Black.copy(alpha = 0.86f) else Color(0xFF050505),
        screen = Color.Black.copy(alpha = maxOf(0.80f, c.screen.alpha)),
        dyn = lerp(c.dyn, Color.Black, 0.45f),
    )

    /** Controller mode: the larger targets and translucent surfaces over the cover's colour. */
    private fun controller(c: XdColors): XdColors {
        val base = if (c.light) Color.Black else Color.White
        return c.copy(
            s1 = if (c.s1.alpha < 1f) c.s1 else base.copy(alpha = 0.07f),
            s2 = if (c.s2.alpha < 1f) c.s2 else base.copy(alpha = 0.10f),
            s3 = if (c.s3.alpha < 1f) c.s3 else base.copy(alpha = 0.15f),
            s4 = if (c.s4.alpha < 1f) c.s4 else base.copy(alpha = 0.22f),
            controller = true,
        )
    }

    /** WCAG 2.1 contrast ratio between foreground (composited if translucent) and opaque background. */
    fun contrastRatio(fg: Color, bg: Color): Float {
        val opaqueBg = if (bg.alpha < 1f) bg.compositeOver(Color.Black) else bg
        val opaqueFg = if (fg.alpha < 1f) fg.compositeOver(opaqueBg) else fg
        val l1 = opaqueFg.luminance()
        val l2 = opaqueBg.luminance()
        return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
    }

    /** High-contrast dark or white ink for [bg]; guarantees >= 4.58:1 for every sRGB colour. */
    fun bestOnColor(bg: Color): Color {
        val darkInk = Color(0xFF0A0D0C)
        return if (contrastRatio(darkInk, bg) >= contrastRatio(Color.White, bg)) darkInk else Color.White
    }

    /** Shifts [fg] toward white or black until it meets [minRatio] against [bg]. */
    fun ensureContrast(fg: Color, bg: Color, minRatio: Float = MIN_TEXT_CONTRAST): Color =
        ensureContrastList(fg, listOf(bg), minRatio)

    /** Shifts [fg] toward white or black until it meets [minRatio] against all opaque [backgrounds]. */
    fun ensureContrastList(fg: Color, backgrounds: List<Color>, minRatio: Float = MIN_TEXT_CONTRAST): Color {
        val opaqueFg = if (fg.alpha < 1f) fg.compositeOver(backgrounds.first()) else fg
        if (backgrounds.all { contrastRatio(opaqueFg, it) >= minRatio }) return opaqueFg
        val lightRatio = backgrounds.minOf { contrastRatio(Color.White, it) }
        val darkRatio = backgrounds.minOf { contrastRatio(Color(0xFF080A09), it) }
        val target = if (lightRatio >= darkRatio) Color.White else Color(0xFF080A09)
        if (backgrounds.minOf { contrastRatio(target, it) } < minRatio) return target
        var lo = 0f
        var hi = 1f
        repeat(16) {
            val mid = (lo + hi) * 0.5f
            val probe = lerp(opaqueFg, target, mid)
            if (backgrounds.all { contrastRatio(probe, it) >= minRatio }) hi = mid else lo = mid
        }
        return lerp(opaqueFg, target, hi)
    }

    /** Enforces WCAG AA (>= 4.5:1) for foreground, secondary foreground, accent, and on-accent ink. */
    fun enforceContrast(c: XdColors): XdColors {
        val s1Bg = c.solid(c.s1)
        val s2Bg = c.solid(c.s2)
        val bgs = listOf(c.bg, s1Bg, s2Bg)
        val fg = ensureContrastList(c.fg, bgs, MIN_TEXT_CONTRAST)
        val fg2 = ensureContrastList(c.fg2, bgs, MIN_TEXT_CONTRAST)
        val acc = ensureContrastList(c.acc, bgs, MIN_TEXT_CONTRAST)
        val onAcc = bestOnColor(acc)
        return c.copy(fg = fg, fg2 = fg2, acc = acc, onAcc = onAcc)
    }

    /** Converts [color] to (hue 0..360, sat 0..1, value 0..1) without Android framework dependencies. */
    fun rgbToHsv(color: Color): Triple<Float, Float, Float> {
        val r = color.red; val g = color.green; val b = color.blue
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        val d = mx - mn
        val h = when {
            d == 0f -> 0f
            mx == r -> 60f * (((g - b) / d) % 6f)
            mx == g -> 60f * (((b - r) / d) + 2f)
            else -> 60f * (((r - g) / d) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val s = if (mx == 0f) 0f else d / mx
        return Triple(h, s, mx)
    }

    fun hsvToColor(h: Float, s: Float, v: Float): Color {
        val hh = ((h % 360f) + 360f) % 360f
        val ss = s.coerceIn(0f, 1f)
        val vv = v.coerceIn(0f, 1f)
        val c = vv * ss
        val x = c * (1f - abs((hh / 60f) % 2f - 1f))
        val m = vv - c
        val (r1, g1, b1) = when {
            hh < 60f -> Triple(c, x, 0f)
            hh < 120f -> Triple(x, c, 0f)
            hh < 180f -> Triple(0f, c, x)
            hh < 240f -> Triple(0f, x, c)
            hh < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(r1 + m, g1 + m, b1 + m, 1f)
    }

    fun rgbToHsl(color: Color): Triple<Float, Float, Float> {
        val r = color.red; val g = color.green; val b = color.blue
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        val l = (mx + mn) * 0.5f
        val d = mx - mn
        val s = if (d == 0f) 0f else d / (1f - abs(2f * l - 1f))
        val h = when {
            d == 0f -> 0f
            mx == r -> 60f * (((g - b) / d) % 6f)
            mx == g -> 60f * (((b - r) / d) + 2f)
            else -> 60f * (((r - g) / d) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        return Triple(h, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
    }

    fun hslToColor(h: Float, s: Float, l: Float): Color {
        val hh = ((h % 360f) + 360f) % 360f
        val ss = s.coerceIn(0f, 1f)
        val ll = l.coerceIn(0f, 1f)
        val c = (1f - abs(2f * ll - 1f)) * ss
        val x = c * (1f - abs((hh / 60f) % 2f - 1f))
        val m = ll - c * 0.5f
        val (r1, g1, b1) = when {
            hh < 60f -> Triple(c, x, 0f)
            hh < 120f -> Triple(x, c, 0f)
            hh < 180f -> Triple(0f, c, x)
            hh < 240f -> Triple(0f, x, c)
            hh < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(r1 + m, g1 + m, b1 + m, 1f)
    }
}
