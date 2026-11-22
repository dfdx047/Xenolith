package dev.dfd.x360.look

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import xendroid.compose.ui.design.InputMode
import xendroid.compose.ui.design.XdColors
import xendroid.compose.ui.design.lerp

/**
 * Builds the tokens every screen draws with ([XdColors]) from the user's [Look]: the style's own
 * colours, made light or dark, then Glass (see-through surfaces) and AMOLED (true black) on top.
 */
object LookColors {

    /** The tokens for [look]; [seed] is the app wallpaper's main colour (dynamic look's fallback). */
    fun of(context: Context, look: Look, mode: InputMode, systemDark: Boolean, seed: Color?): XdColors {
        val dark = look.dark(systemDark)
        var c = when (look.style) {
            LookStyle.NEXUS -> if (dark) nexusDark else nexusLight
            LookStyle.SOLID -> solid(Color(look.solidTone.argb), dark)
            LookStyle.DYNAMIC -> dynamic(context, look, dark, seed)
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
        return c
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
        acc = readableOnDark(tone), onAcc = onColor(readableOnDark(tone)), dyn = lerp(tone, Color.Black, 0.55f),
        controller = false, light = false, acc2 = tone,
    ) else XdColors(
        bg = lerp(tone, Color.White, 0.88f), s1 = lerp(tone, Color.White, 0.95f), s2 = lerp(tone, Color.White, 0.92f),
        s3 = lerp(tone, Color.White, 0.84f), s4 = lerp(tone, Color.White, 0.76f), sheet = lerp(tone, Color.White, 0.96f),
        line = Color.Black.copy(alpha = 0.10f), line2 = Color.Black.copy(alpha = 0.20f),
        fg = lerp(tone, Color.Black, 0.88f), fg2 = lerp(tone, Color.Black, 0.70f), fg3 = lerp(tone, Color.Black, 0.52f),
        acc = readableOnLight(tone), onAcc = onColor(readableOnLight(tone)), dyn = lerp(tone, Color.White, 0.6f),
        controller = false, light = true, acc2 = tone,
    )

    private fun dynamic(context: Context, look: Look, dark: Boolean, seed: Color?): XdColors {
        val scheme: ColorScheme? = if (look.dynamicSource == DynamicSource.SYSTEM && Build.VERSION.SDK_INT >= 31) {
            runCatching { if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context) }.getOrNull()
        } else null
        if (scheme != null) return fromScheme(scheme, dark)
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

    /** A Material-like tonal set from one colour, for phones without system dynamic colour. */
    fun tonal(seed: Color, dark: Boolean): XdColors {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(seed.toArgb(), hsv)
        fun tone(sat: Float, value: Float) = Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], sat, value)))
        val sat = hsv[1].coerceIn(0.25f, 0.9f)
        return if (dark) XdColors(
            bg = tone(sat * 0.35f, 0.08f), s1 = tone(sat * 0.32f, 0.12f), s2 = tone(sat * 0.30f, 0.15f),
            s3 = tone(sat * 0.28f, 0.20f), s4 = tone(sat * 0.26f, 0.26f), sheet = tone(sat * 0.32f, 0.11f),
            line = Color.White.copy(alpha = 0.10f), line2 = Color.White.copy(alpha = 0.20f),
            fg = tone(sat * 0.06f, 0.96f), fg2 = tone(sat * 0.12f, 0.80f), fg3 = tone(sat * 0.12f, 0.60f),
            acc = tone(sat * 0.55f, 0.92f), onAcc = tone(sat, 0.18f), dyn = tone(sat * 0.6f, 0.32f),
            controller = false, light = false, acc2 = Color(android.graphics.Color.HSVToColor(floatArrayOf((hsv[0] + 60f) % 360f, sat * 0.45f, 0.88f))),
        ) else XdColors(
            bg = tone(sat * 0.10f, 0.97f), s1 = tone(sat * 0.04f, 1f), s2 = tone(sat * 0.08f, 0.98f),
            s3 = tone(sat * 0.16f, 0.93f), s4 = tone(sat * 0.22f, 0.88f), sheet = tone(sat * 0.06f, 0.99f),
            line = Color.Black.copy(alpha = 0.10f), line2 = Color.Black.copy(alpha = 0.20f),
            fg = tone(sat * 0.5f, 0.10f), fg2 = tone(sat * 0.35f, 0.28f), fg3 = tone(sat * 0.25f, 0.45f),
            acc = tone(sat, 0.45f), onAcc = Color.White, dyn = tone(sat * 0.35f, 0.88f),
            controller = false, light = true, acc2 = Color(android.graphics.Color.HSVToColor(floatArrayOf((hsv[0] + 60f) % 360f, sat * 0.7f, 0.45f))),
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

    private fun readableOnDark(c: Color): Color = if (c.luminance() < 0.32f) lerp(c, Color.White, 0.42f) else c
    private fun readableOnLight(c: Color): Color = if (c.luminance() > 0.38f) lerp(c, Color.Black, 0.40f) else c
    private fun onColor(c: Color): Color = if (c.luminance() > 0.42f) Color(0xFF0B0F0D) else Color.White
}
