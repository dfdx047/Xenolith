// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.look

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import dev.dfd.xenolith.ui.design.InputMode
import dev.dfd.xenolith.ui.design.LocalInputMode
import dev.dfd.xenolith.ui.design.XdTheme
import dev.dfd.xenolith.ui.design.lerp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The look in effect, for screens that draw their own parts (intro, wallpaper picker, home). */
val LocalLook = staticCompositionLocalOf { Look() }

/**
 * The app's look around [content]: the wallpaper behind everything, the tokens built from the
 * user's choices, Glass and the blurred backdrop for glass panels.
 */
@Composable
fun LookTheme(
    mode: InputMode = LocalInputMode.current,
    backdrop: Boolean = true,
    /** Without [backdrop] (over a game): the Glass switch still shows, as a see-through tinted
     *  panel with its bright rim (there is no wallpaper to blur); for the in-game menu. */
    glassOverGame: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    remember { LookStore.init(context) }
    val look by LookStore.look.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    if (!backdrop) {
        // The game process: the look's colours, no wallpaper. It has its own copy of the look,
        // read when the process started: read it again whenever one of its screens opens or the
        // game comes back to the front, so a look changed in the frontend meanwhile is the one drawn.
        val owner = LocalLifecycleOwner.current
        LaunchedEffect(owner) {
            owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                withContext(Dispatchers.IO) { runCatching { LookStore.reload(context) } }
            }
        }
        // Nothing see-through over the game, but the in-game menu's panel when Glass is on.
        val glass = glassOverGame && look.glass
        // The frontend's wallpaper colour too, so the dynamic look matches it in the game's menus.
        val colors = remember(look, mode, systemDark, glass) {
            LookColors.of(context, look.copy(glass = glass), mode, systemDark, LookStore.savedSeed(context)).let { it.copy(screen = it.bg) }
        }
        CompositionLocalProvider(LocalLook provides look, LocalGlass provides glass) { XdTheme(mode, colors, content) }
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
fun paletteOf(c: dev.dfd.xenolith.ui.design.XdColors): WallpaperPalette = if (c.light) WallpaperPalette(
    base = c.bg, deep = lerp(c.bg, c.acc, 0.12f), accent = c.acc, accent2 = c.acc2, ink = c.fg, light = true,
) else WallpaperPalette(
    base = c.bg, deep = lerp(c.bg, Color.Black, 0.5f), accent = c.acc, accent2 = c.acc2, ink = c.fg, light = false,
)
