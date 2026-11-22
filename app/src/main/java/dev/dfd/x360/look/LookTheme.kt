package dev.dfd.x360.look

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import xendroid.compose.ui.design.InputMode
import xendroid.compose.ui.design.LocalInputMode
import xendroid.compose.ui.design.XdTheme
import xendroid.compose.ui.design.lerp

/** The look in effect, for screens that draw their own parts (intro, wallpaper picker, home). */
val LocalLook = staticCompositionLocalOf { Look() }

/**
 * The app's look around [content]: the wallpaper behind everything, the tokens built from the
 * user's choices, Glass and the blurred backdrop for glass panels.
 */
@Composable
fun LookTheme(mode: InputMode = LocalInputMode.current, backdrop: Boolean = true, content: @Composable () -> Unit) {
    val context = LocalContext.current
    remember { LookStore.init(context) }
    val look by LookStore.look.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    if (!backdrop) {
        // The game process: the look's colours, no wallpaper, nothing see-through over the game.
        // The frontend's wallpaper colour too, so the dynamic look matches it in the game's menus.
        val colors = remember(look, mode, systemDark) {
            LookColors.of(context, look.copy(glass = false), mode, systemDark, LookStore.savedSeed(context)).let { it.copy(screen = it.bg) }
        }
        CompositionLocalProvider(LocalLook provides look, LocalGlass provides false) { XdTheme(mode, colors, content) }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val portrait = maxHeight > maxWidth
        ProvideBackdrop(look, portrait) {
            val seed = LocalWallpaperSeed.current
            val colors = remember(look, mode, systemDark, seed) { LookColors.of(context, look, mode, systemDark, seed) }
            val palette = remember(colors) { paletteOf(colors) }
            Backdrop(look, palette)
            CompositionLocalProvider(LocalLook provides look, LocalGlass provides look.glass) {
                XdTheme(mode, colors) {
                    Box(Modifier.fillMaxSize()) { content() }
                }
            }
        }
    }
}

/** The animated wallpapers' colours for a set of tokens. */
fun paletteOf(c: xendroid.compose.ui.design.XdColors): WallpaperPalette = if (c.light) WallpaperPalette(
    base = c.bg, deep = lerp(c.bg, c.acc, 0.12f), accent = c.acc, accent2 = c.acc2, ink = c.fg, light = true,
) else WallpaperPalette(
    base = c.bg, deep = lerp(c.bg, Color.Black, 0.5f), accent = c.acc, accent2 = c.acc2, ink = c.fg, light = false,
)
