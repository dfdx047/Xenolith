// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.ui

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.dfd.x360.look.AnimatedWallpaper
import dev.dfd.x360.look.Brightness
import dev.dfd.x360.look.ControlSkin
import dev.dfd.x360.look.DynamicSource
import dev.dfd.x360.look.Look
import dev.dfd.x360.look.LookColors
import dev.dfd.x360.look.LookStore
import dev.dfd.x360.look.LookStyle
import dev.dfd.x360.look.MusicId
import dev.dfd.x360.look.SolidTone
import dev.dfd.x360.look.WallpaperFiles
import dev.dfd.x360.look.WallpaperId
import dev.dfd.x360.look.animationClock
import dev.dfd.x360.look.paletteOf
import dev.dfd.x360.sound.MenuSounds
import dev.dfd.x360.sound.Sfx
import dev.dfd.xenolith.R
import dev.dfd.xenolith.ui.design.InputMode
import dev.dfd.xenolith.ui.design.Xd
import dev.dfd.xenolith.ui.design.XdColors
import dev.dfd.xenolith.ui.design.XdSegmented
import dev.dfd.xenolith.ui.design.XdSlider
import dev.dfd.xenolith.ui.design.XdSwitch
import dev.dfd.xenolith.ui.design.XdText

@Composable
fun rememberLook(): Look {
    val context = LocalContext.current
    remember { LookStore.init(context) }
    val look by LookStore.look.collectAsStateWithLifecycle()
    return look
}

/** Changes the look and plays the "swap" sound. */
@Composable
fun lookEditor(): ((Look) -> Look) -> Unit {
    val context = LocalContext.current
    return { change -> LookStore.update(context, change) }
}

@Composable
fun styleName(s: LookStyle) = stringResource(when (s) {
    LookStyle.NEXUS -> R.string.x_style_nexus
    LookStyle.DYNAMIC -> R.string.x_style_dynamic
    LookStyle.SOLID -> R.string.x_style_solid
})

@Composable
private fun styleNote(s: LookStyle) = stringResource(when (s) {
    LookStyle.NEXUS -> R.string.x_style_nexus_note
    LookStyle.DYNAMIC -> R.string.x_style_dynamic_note
    LookStyle.SOLID -> R.string.x_style_solid_note
})

@Composable
fun wallpaperName(id: WallpaperId): String {
    val context = LocalContext.current
    return when (id) {
        WallpaperId.CUSTOM -> stringResource(R.string.x_wp_custom)
        WallpaperId.NONE -> stringResource(R.string.x_wp_none)
        else -> context.resources.getIdentifier("x_wp_${id.name}", "string", context.packageName)
            .takeIf { it != 0 }?.let { stringResource(it) } ?: id.name
    }
}

@Composable
private fun named(prefix: String, e: Enum<*>): String {
    val context = LocalContext.current
    val id = context.resources.getIdentifier("$prefix${e.name}", "string", context.packageName)
    return if (id != 0) stringResource(id) else e.name
}

/** The three looks as cards with a small drawing of each, side by side (horizontal strip when narrow). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StylePicker(look: Look, edit: ((Look) -> Look) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth < 480.dp) {
            LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(LookStyle.entries) { s ->
                    val preview = remember(look, s) { LookColors.of(context, look.copy(style = s), InputMode.TOUCH, true, null) }
                    ChoiceCard(styleName(s), look.style == s, { edit { it.copy(style = s) } },
                        Modifier.width(210.dp), subtitle = styleNote(s)) {
                        StyleThumb(preview)
                    }
                }
            }
        } else {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 3) {
                for (s in LookStyle.entries) {
                    val preview = remember(look, s) { LookColors.of(context, look.copy(style = s), InputMode.TOUCH, true, null) }
                    ChoiceCard(styleName(s), look.style == s, { edit { it.copy(style = s) } },
                        Modifier.weight(1f).widthIn(min = 150.dp), subtitle = styleNote(s)) {
                        StyleThumb(preview)
                    }
                }
            }
        }
    }
}


/** A tiny screen in the look's colours: background, a rail, a hero cover, two covers behind. */
@Composable
fun StyleThumb(c: XdColors) {
    Canvas(Modifier.fillMaxWidth().aspectRatio(16f / 8f).clip(FacetShape(10.dp, 8.dp))) {
        val w = size.width; val h = size.height
        drawRect(c.bg)
        drawRect(androidx.compose.ui.graphics.Brush.radialGradient(listOf(c.acc.copy(alpha = 0.25f), Color.Transparent),
            center = Offset(w * 0.7f, h * 0.4f), radius = w * 0.6f))
        drawRect(c.solid(c.s1), Offset.Zero, Size(w * 0.09f, h))
        for (i in 0 until 4) drawCircle(if (i == 0) c.acc else c.fg3.copy(alpha = 0.6f), w * 0.012f, Offset(w * 0.045f, h * (0.18f + i * 0.13f)))
        // covers, back to front
        for (k in 2 downTo 0) {
            val s = 1f - k * 0.18f
            val cw = w * 0.17f * s; val ch = cw * 1.4f
            val x = w * 0.18f + k * w * 0.16f; val y = h * 0.20f + k * h * 0.04f
            drawRoundRect(if (k == 0) c.acc2.copy(alpha = 0.9f) else c.solid(c.s3).copy(alpha = 1f - k * 0.25f), Offset(x, y), Size(cw, ch), CornerRadius(w * 0.01f))
        }
        drawRoundRect(c.acc, Offset(w * 0.18f, h * 0.84f), Size(w * 0.16f, h * 0.07f), CornerRadius(h * 0.035f))
        drawRoundRect(c.fg.copy(alpha = 0.8f), Offset(w * 0.60f, h * 0.30f), Size(w * 0.30f, h * 0.06f), CornerRadius(h * 0.03f))
        drawRoundRect(c.fg3.copy(alpha = 0.7f), Offset(w * 0.60f, h * 0.42f), Size(w * 0.22f, h * 0.04f), CornerRadius(h * 0.02f))
    }
}

/** Light/dark/system, Glass, AMOLED and the style's own options. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LookOptions(look: Look, edit: ((Look) -> Look) -> Unit) {
    val c = Xd.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.x_brightness), style = XdText.labelSm, color = c.fg2)
        XdSegmented(
            listOf(Brightness.SYSTEM to stringResource(R.string.x_bright_system), Brightness.DARK to stringResource(R.string.x_bright_dark),
                Brightness.LIGHT to stringResource(R.string.x_bright_light)), look.brightness,
            { b -> MenuSounds.play(Sfx.SWAP); edit { it.copy(brightness = b) } },
        )
    }
    XRow(stringResource(R.string.x_glass), note = stringResource(R.string.x_glass_note), onClick = { edit { it.copy(glass = !it.glass) } }) {
        XdSwitch(look.glass, { v -> edit { it.copy(glass = v) } })
    }
    XRow(stringResource(R.string.x_amoled), note = stringResource(R.string.x_amoled_note), onClick = { edit { it.copy(amoled = !it.amoled) } }) {
        XdSwitch(look.amoled, { v -> edit { it.copy(amoled = v) } })
    }
    when (look.style) {
        LookStyle.SOLID -> {
            Text(stringResource(R.string.x_solid_tone), style = XdText.labelSm, color = c.fg2)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (t in SolidTone.entries) {
                    val dotArgb = if (t == SolidTone.CUSTOM) look.customSolidArgb else t.argb
                    ToneDot(t, dotArgb, look.solidTone == t) { edit { it.copy(solidTone = t) } }
                }
            }
            if (look.solidTone == SolidTone.CUSTOM) {
                CustomColorPicker(
                    argb = look.customSolidArgb,
                    resolvedColors = c,
                    onChange = { nextArgb -> edit { it.copy(solidTone = SolidTone.CUSTOM, customSolidArgb = nextArgb) } },
                )
            }
        }
        LookStyle.DYNAMIC -> {
            Text(stringResource(R.string.x_dynamic_source), style = XdText.labelSm, color = c.fg2)
            XdSegmented(
                listOf(
                    DynamicSource.SYSTEM to stringResource(R.string.x_dynamic_system),
                    DynamicSource.WALLPAPER to stringResource(R.string.x_dynamic_wallpaper),
                    DynamicSource.CUSTOM to stringResource(R.string.x_dynamic_custom),
                ),
                look.dynamicSource,
                { s -> MenuSounds.play(Sfx.SWAP); edit { it.copy(dynamicSource = s) } },
            )
            if (look.dynamicSource == DynamicSource.CUSTOM) {
                CustomColorPicker(
                    argb = look.customAccentArgb,
                    resolvedColors = c,
                    onChange = { nextArgb -> edit { it.copy(dynamicSource = DynamicSource.CUSTOM, customAccentArgb = nextArgb) } },
                )
            } else if (Build.VERSION.SDK_INT < 31) {
                Text(stringResource(R.string.x_dynamic_old), style = XdText.note, color = c.fg3)
            }
        }
        LookStyle.NEXUS -> Unit
    }
}

@Composable
private fun ToneDot(t: SolidTone, argb: Long, selected: Boolean, onClick: () -> Unit) {
    val c = Xd.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.clickable(role = Role.RadioButton) { MenuSounds.play(Sfx.SWAP); onClick() }.padding(4.dp)) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(Color(argb))
            .border(if (selected) 3.dp else 1.dp, if (selected) c.fg else c.line2, CircleShape))
        Text(named("x_tone_", t), style = XdText.tiny, color = if (selected) c.fg else c.fg3)
    }
}

private val CUSTOM_SWATCHES = listOf(
    0xFF3E8E7EL, 0xFF107C10L, 0xFF2563EBL, 0xFF7C3AEDL,
    0xFFDB2777L, 0xFFD97706L, 0xFFDC2626L, 0xFF0D9488L,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomColorPicker(
    argb: Long,
    resolvedColors: XdColors,
    onChange: (Long) -> Unit,
) {
    val c = Xd.colors
    val initialColor = Color(argb)
    val (h0, s0, l0) = remember(argb) { dev.dfd.x360.look.LookColors.rgbToHsl(initialColor) }
    var hexText by remember(argb) { androidx.compose.runtime.mutableStateOf("#%06X".format(argb.toInt() and 0xFFFFFF)) }
    val contrast = remember(resolvedColors) {
        dev.dfd.x360.look.LookColors.contrastRatio(resolvedColors.acc, resolvedColors.solid(resolvedColors.s1))
    }

    fun emitHsl(h: Float, s: Float, l: Float) {
        val col = dev.dfd.x360.look.LookColors.hslToColor(h, s, l)
        val r = (col.red * 255f).toInt().coerceIn(0, 255)
        val g = (col.green * 255f).toInt().coerceIn(0, 255)
        val b = (col.blue * 255f).toInt().coerceIn(0, 255)
        onChange((0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong())
    }

    XPanel(Modifier.fillMaxWidth(), padding = 14.dp, color = c.s2) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(Color(argb)).border(2.dp, c.fg, CircleShape))
            Text(stringResource(R.string.x_color_custom_title), style = XdText.labelSm, color = c.fg, modifier = Modifier.weight(1f))
            XBadge(stringResource(R.string.x_color_contrast_aa, contrast), tone = XTone.OK)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (swatch in CUSTOM_SWATCHES) {
                val active = (swatch.toInt() and 0xFFFFFF) == (argb.toInt() and 0xFFFFFF)
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(Color(swatch))
                        .border(if (active) 2.5.dp else 1.dp, if (active) c.fg else c.line2, CircleShape)
                        .clickable(role = Role.RadioButton) { MenuSounds.play(Sfx.SWAP); onChange(swatch) },
                )
            }
        }
        Text(stringResource(R.string.x_color_hue), style = XdText.tiny, color = c.fg2)
        XdSlider(h0, { v -> emitHsl(v, s0.coerceAtLeast(0.15f), l0.coerceIn(0.20f, 0.80f)) }, 0f..360f, 0, "${h0.toInt()}°", width = 220.dp)
        Text(stringResource(R.string.x_color_sat), style = XdText.tiny, color = c.fg2)
        XdSlider(s0 * 100f, { v -> emitHsl(h0, v / 100f, l0) }, 0f..100f, 0, "${(s0 * 100f).toInt()}%", width = 220.dp)
        Text(stringResource(R.string.x_color_light), style = XdText.tiny, color = c.fg2)
        XdSlider(l0 * 100f, { v -> emitHsl(h0, s0, v / 100f) }, 10f..90f, 0, "${(l0 * 100f).toInt()}%", width = 220.dp)
        Text(stringResource(R.string.x_color_hex), style = XdText.tiny, color = c.fg2)
        dev.dfd.xenolith.ui.design.XdTextInput(
            value = hexText,
            onValueChange = { raw ->
                val clean = raw.uppercase().take(7)
                hexText = clean
                val digits = clean.removePrefix("#")
                if (digits.length == 6 && digits.all { it in '0'..'9' || it in 'A'..'F' }) {
                    val parsed = digits.toLongOrNull(16) ?: return@XdTextInput
                    onChange(0xFF000000L or parsed)
                }
            },
            placeholder = "#3E8E7E",
            width = 160.dp,
        )
    }
}

/** The wallpapers: painted (thumbnails), animated (live, small), the user's picture and none. */
@Composable
fun WallpaperPicker(look: Look, edit: ((Look) -> Look) -> Unit) {
    val c = Xd.colors
    val context = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) WallpaperFiles.importCustom(context, uri)?.let { path ->
            edit { it.copy(wallpaper = WallpaperId.CUSTOM, customWallpaper = path) }
        }
    }
    val shown = look.wallpaperShown
    val palette = paletteOf(c)
    val clock = animationClock(enabled = !look.stillWallpapers)
    Text(stringResource(R.string.x_wp_animated), style = XdText.labelSm, color = c.fg2)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(WallpaperId.animatedOnes) { id ->
            WallpaperTile(wallpaperName(id), shown == id, { edit { it.copy(wallpaper = id) } }) {
                AnimatedWallpaper(id, palette, { clock.floatValue }, Modifier.fillMaxSize())
            }
        }
    }
    Text(stringResource(R.string.x_wp_painted), style = XdText.labelSm, color = c.fg2)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(WallpaperId.painted) { id ->
            WallpaperTile(wallpaperName(id), shown == id, { edit { it.copy(wallpaper = id) } }) {
                val res = remember(id) { WallpaperFiles.thumb(context, id) }
                if (res != null) Image(painterResource(res), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Box(Modifier.fillMaxSize().background(c.s3))
            }
        }
        item {
            WallpaperTile(stringResource(R.string.x_wp_custom), shown == WallpaperId.CUSTOM, { pick.launch("image/*") }) {
                Box(Modifier.fillMaxSize().background(c.s2), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(dev.dfd.xenolith.ui.design.XdIcons.plus, null, tint = c.fg2)
                }
            }
        }
        item {
            WallpaperTile(stringResource(R.string.x_wp_none), shown == WallpaperId.NONE, { edit { it.copy(wallpaper = WallpaperId.NONE) } }) {
                Box(Modifier.fillMaxSize().background(c.bg))
            }
        }
    }
    Text(stringResource(R.string.x_wp_strength), style = XdText.labelSm, color = c.fg2)
    XdSlider(look.wallpaperStrength.toFloat(), { v -> edit { it.copy(wallpaperStrength = v.toInt()) } }, 0f..100f, 0, "${look.wallpaperStrength}%", width = 200.dp)
    XRow(stringResource(R.string.x_wp_still), note = stringResource(R.string.x_wp_still_note), onClick = { edit { it.copy(stillWallpapers = !it.stillWallpapers) } }) {
        XdSwitch(look.stillWallpapers, { v -> edit { it.copy(stillWallpapers = v) } })
    }
}

@Composable
private fun WallpaperTile(name: String, selected: Boolean, onClick: () -> Unit, picture: @Composable () -> Unit) {
    val c = Xd.colors
    val shape = FacetShape(10.dp, 10.dp)
    Column(Modifier.width(132.dp).clickable(role = Role.RadioButton) { MenuSounds.play(Sfx.SWAP); onClick() },
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(shape).border(if (selected) 2.5.dp else 1.dp, if (selected) c.acc else c.line2, shape)) {
            picture()
        }
        Text(name, style = XdText.tiny, color = if (selected) c.fg else c.fg3, maxLines = 1)
    }
}

/** Music track, the switches and volumes, the intro. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundOptions(look: Look, edit: ((Look) -> Look) -> Unit) {
    val c = Xd.colors
    XRow(stringResource(R.string.x_music_on), onClick = { edit { it.copy(musicOn = !it.musicOn) } }) {
        XdSwitch(look.musicOn, { v -> edit { it.copy(musicOn = v) } })
    }
    if (look.musicOn) {
        Text(stringResource(R.string.x_track), style = XdText.labelSm, color = c.fg2)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (m in MusicId.entries) {
                dev.dfd.xenolith.ui.design.XdChip(named("x_track_", m), look.musicShown == m, { MenuSounds.play(Sfx.SWAP); edit { it.copy(music = m) } })
            }
        }
        Text(stringResource(R.string.x_music_volume), style = XdText.labelSm, color = c.fg2)
        XdSlider(look.musicVolume.toFloat(), { v -> edit { it.copy(musicVolume = v.toInt()) } }, 0f..100f, 0, "${look.musicVolume}%", width = 200.dp)
    }
    XRow(stringResource(R.string.x_sfx_on), onClick = { edit { it.copy(sfxOn = !it.sfxOn) } }) {
        XdSwitch(look.sfxOn, { v -> edit { it.copy(sfxOn = v) } })
    }
    if (look.sfxOn) {
        Text(stringResource(R.string.x_sfx_volume), style = XdText.labelSm, color = c.fg2)
        XdSlider(look.sfxVolume.toFloat(), { v -> edit { it.copy(sfxVolume = v.toInt()) } }, 0f..100f, 0, "${look.sfxVolume}%", width = 200.dp,
            onValueChangeFinished = { MenuSounds.preview(Sfx.CONFIRM, look.sfxVolume) })
    }
    XRow(stringResource(R.string.x_intro), onClick = { edit { it.copy(intro = !it.intro) } }) {
        XdSwitch(look.intro, { v -> edit { it.copy(intro = v) } })
    }
}

/** The touch controls' drawing style. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControlSkinPicker(look: Look, edit: ((Look) -> Look) -> Unit) {
    val c = Xd.colors
    Text(stringResource(R.string.x_control_skin), style = XdText.labelSm, color = c.fg2)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (s in ControlSkin.entries) {
            dev.dfd.xenolith.ui.design.XdChip(named("x_skin_", s), look.controlSkinShown == s, { MenuSounds.play(Sfx.SWAP); edit { it.copy(controlSkin = s) } })
        }
    }
}

/** Settings › Look & sound: everything the welcome chose, and the covers. */
@Composable
fun LookSettings() {
    val look = rememberLook()
    val edit = lookEditor()
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        XTitle(stringResource(R.string.x_set_theme))
        StylePicker(look, edit)
        LookOptions(look, edit)
        XTitle(stringResource(R.string.x_wallpaper))
        WallpaperPicker(look, edit)
        XTitle(stringResource(R.string.x_music))
        SoundOptions(look, edit)
        XTitle(stringResource(R.string.x_set_covers), note = stringResource(R.string.x_cover_fetch_note))
        val progress by dev.dfd.x360.meta.GameMeta.progress.collectAsStateWithLifecycle()
        var auto by remember { androidx.compose.runtime.mutableStateOf(dev.dfd.x360.home.HomePrefs.autoCovers(context)) }
        XRow(stringResource(R.string.x_cover_auto), trailing = {
            dev.dfd.xenolith.ui.design.XdSwitch(auto, { auto = it; dev.dfd.x360.home.HomePrefs.setAutoCovers(context, it) })
        })
        val p = progress
        dev.dfd.xenolith.ui.design.XdButton(
            if (p != null) stringResource(R.string.x_cover_fetching, p.done, p.total) else stringResource(R.string.x_cover_fetch),
            { dev.dfd.x360.meta.GameMeta.refetch() }, icon = dev.dfd.xenolith.ui.design.XdIcons.download, enabled = p == null)
    }
}
