// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.look

import androidx.compose.ui.graphics.toArgb
import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The three looks of the app. Glass and AMOLED are switches that work on top of any of them. */
enum class LookStyle {
    /** The base look: the Xbox 360 dashboard's spirit, Renaissance geometry. */
    NEXUS,
    /** Material You: colours taken from the phone's (or the app's) wallpaper. */
    DYNAMIC,
    /** One solid colour of the Xbox family, flat surfaces. */
    SOLID,
}

enum class Brightness { SYSTEM, DARK, LIGHT }

/** The solid look's colours: one per classic Xbox 360 era flavour, plus user-picked custom. */
enum class SolidTone(val argb: Long) {
    GREEN(0xFF107C10), JADE(0xFF0E8A6E), COBALT(0xFF1F5FBF), CRIMSON(0xFFB0202E),
    EMBER(0xFFD9620F), GOLD(0xFFC79A1E), VIOLET(0xFF6B3FB8), SLATE(0xFF4A5560),
    CUSTOM(0xFF2E6F64),
}

/** Where the dynamic look takes its colours from. */
enum class DynamicSource { SYSTEM, WALLPAPER, CUSTOM }

/** How the library shows the games. */
enum class LibraryView { SHOWCASE, LIST, GRID }

/** Wallpapers: five painted, five animated, the user's own picture, or none. */
enum class WallpaperId(val animated: Boolean, val key: String) {
    ATRIUM(false, "atrium"), VITRUVIAN(false, "vitruvian"), MONOLITH(false, "monolith"),
    DUOMO(false, "duomo"), LATTICE(false, "lattice"),
    RIBBONS(true, "ribbons"), ASTROLABE(true, "astrolabe"), CORRIDOR(true, "corridor"),
    MONOLITHS(true, "monoliths"), TESSERA(true, "tessera"),
    CUSTOM(false, "custom"), NONE(false, "none");

    companion object {
        val painted = entries.filter { !it.animated && it != CUSTOM && it != NONE }
        val animatedOnes = entries.filter { it.animated }
    }
}

/** Menu music: each look has its own track; the extra ones can be picked for any look. */
enum class MusicId(val file: String) {
    NEXUS("nexus"), DYNAMIC("dynamic"), SOLID("solid"), CATHEDRAL("cathedral"), MONOLITH("monolith"),
}

/** The touch controls' drawing style; each look starts with its own. */
enum class ControlSkin { NEXUS, MATERIAL, SOLID, GLASS, OUTLINE }

/** Everything the user chose about how the app looks and sounds. */
data class Look(
    val style: LookStyle = LookStyle.NEXUS,
    val brightness: Brightness = Brightness.DARK,
    val glass: Boolean = false,
    val amoled: Boolean = false,
    val solidTone: SolidTone = SolidTone.GREEN,
    val dynamicSource: DynamicSource = DynamicSource.SYSTEM,
    val customAccentArgb: Long = 0xFF3E8E7E,
    val customSolidArgb: Long = 0xFF2E6F64,
    /** Null: the look's own wallpaper. */
    val wallpaper: WallpaperId? = null,
    val customWallpaper: String? = null,
    /** 0..100: how much of the wallpaper shows behind screens other than the library. */
    val wallpaperStrength: Int = 70,
    /** Animated wallpapers stand still (battery). */
    val stillWallpapers: Boolean = false,
    val music: MusicId? = null,
    val musicOn: Boolean = true,
    val musicVolume: Int = 50,
    val sfxOn: Boolean = true,
    val sfxVolume: Int = 55,
    val intro: Boolean = true,
    val view: LibraryView = LibraryView.SHOWCASE,
    val controlSkin: ControlSkin? = null,
    /** The welcome flow was finished (or skipped). */
    val welcomed: Boolean = false,
) {
    val wallpaperShown: WallpaperId get() = wallpaper ?: defaultWallpaper(style)
    val musicShown: MusicId get() = music ?: defaultMusic(style)
    val controlSkinShown: ControlSkin get() = controlSkin ?: when {
        glass -> ControlSkin.GLASS
        else -> when (style) {
            LookStyle.NEXUS -> ControlSkin.NEXUS
            LookStyle.DYNAMIC -> ControlSkin.MATERIAL
            LookStyle.SOLID -> ControlSkin.SOLID
        }
    }

    fun dark(systemDark: Boolean): Boolean = when (brightness) {
        Brightness.SYSTEM -> systemDark
        Brightness.DARK -> true
        Brightness.LIGHT -> false
    }

    companion object {
        fun defaultWallpaper(style: LookStyle) = when (style) {
            LookStyle.NEXUS -> WallpaperId.RIBBONS
            LookStyle.DYNAMIC -> WallpaperId.ASTROLABE
            LookStyle.SOLID -> WallpaperId.LATTICE
        }

        fun defaultMusic(style: LookStyle) = when (style) {
            LookStyle.NEXUS -> MusicId.NEXUS
            LookStyle.DYNAMIC -> MusicId.DYNAMIC
            LookStyle.SOLID -> MusicId.SOLID
        }
    }
}

/**
 * The look, kept in the app's preferences and followed as a flow. Both processes read it: the
 * frontend draws with it, the game process uses the touch control skin.
 */
object LookStore {
    private const val PREFS = "x360_look"
    private val state = MutableStateFlow(Look())
    @Volatile private var loaded = false

    val look: StateFlow<Look> = state.asStateFlow()

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun init(context: Context) {
        if (loaded) return
        state.value = read(prefs(context))
        loaded = true
    }

    fun current(context: Context): Look { init(context); return state.value }

    /**
     * Reads the look again from its file. Preferences do not notify across processes, so the game's
     * process (which keeps running while the frontend changes the look) calls this when it draws
     * its own screens; the multi-process mode only makes the read notice a file changed elsewhere.
     */
    fun reload(context: Context) {
        @Suppress("DEPRECATION")
        val fresh = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_MULTI_PROCESS)
        state.value = read(fresh)
        loaded = true
    }

    /** The wallpaper's colour the dynamic look is built from, as the frontend last drew it: the game
     *  process draws no wallpaper, so it reads this to build the same colours (null: none yet). */
    fun savedSeed(context: Context): androidx.compose.ui.graphics.Color? =
        prefs(context).takeIf { it.contains(SEED) }?.getInt(SEED, 0)?.let { androidx.compose.ui.graphics.Color(it) }

    fun saveSeed(context: Context, seed: androidx.compose.ui.graphics.Color?) {
        val p = prefs(context)
        val argb = seed?.toArgb()
        if (argb == null) { if (p.contains(SEED)) p.edit().remove(SEED).apply(); return }
        if (!p.contains(SEED) || p.getInt(SEED, 0) != argb) p.edit().putInt(SEED, argb).apply()
    }

    private const val SEED = "wallpaper_seed"

    fun update(context: Context, change: (Look) -> Look) {
        init(context)
        val next = change(state.value)
        if (next == state.value) return
        state.value = next
        write(prefs(context), next)
    }

    private inline fun <reified E : Enum<E>> SharedPreferences.enum(key: String, def: E): E =
        getString(key, null)?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: def

    private inline fun <reified E : Enum<E>> SharedPreferences.enumOrNull(key: String): E? =
        getString(key, null)?.let { v -> enumValues<E>().firstOrNull { it.name == v } }

    private fun read(p: SharedPreferences) = Look(
        style = p.enum("style", LookStyle.NEXUS),
        brightness = p.enum("brightness", Brightness.DARK),
        glass = p.getBoolean("glass", false),
        amoled = p.getBoolean("amoled", false),
        solidTone = p.enum("solid_tone", SolidTone.GREEN),
        dynamicSource = p.enum("dynamic_source", DynamicSource.SYSTEM),
        customAccentArgb = p.getLong("custom_accent_argb", 0xFF3E8E7E),
        customSolidArgb = p.getLong("custom_solid_argb", 0xFF2E6F64),
        wallpaper = p.enumOrNull<WallpaperId>("wallpaper"),
        customWallpaper = p.getString("custom_wallpaper", null),
        wallpaperStrength = p.getInt("wallpaper_strength", 70).coerceIn(0, 100),
        stillWallpapers = p.getBoolean("still_wallpapers", false),
        music = p.enumOrNull<MusicId>("music"),
        musicOn = p.getBoolean("music_on", true),
        musicVolume = p.getInt("music_volume", 50).coerceIn(0, 100),
        sfxOn = p.getBoolean("sfx_on", true),
        sfxVolume = p.getInt("sfx_volume", 55).coerceIn(0, 100),
        intro = p.getBoolean("intro", true),
        view = p.enum("view", LibraryView.SHOWCASE),
        controlSkin = p.enumOrNull<ControlSkin>("control_skin"),
        welcomed = p.getBoolean("welcomed", false),
    )

    private fun write(p: SharedPreferences, l: Look) = p.edit {
        putString("style", l.style.name)
        putString("brightness", l.brightness.name)
        putBoolean("glass", l.glass)
        putBoolean("amoled", l.amoled)
        putString("solid_tone", l.solidTone.name)
        putString("dynamic_source", l.dynamicSource.name)
        putLong("custom_accent_argb", l.customAccentArgb)
        putLong("custom_solid_argb", l.customSolidArgb)
        putString("wallpaper", l.wallpaper?.name)
        putString("custom_wallpaper", l.customWallpaper)
        putInt("wallpaper_strength", l.wallpaperStrength)
        putBoolean("still_wallpapers", l.stillWallpapers)
        putString("music", l.music?.name)
        putBoolean("music_on", l.musicOn)
        putInt("music_volume", l.musicVolume)
        putBoolean("sfx_on", l.sfxOn)
        putInt("sfx_volume", l.sfxVolume)
        putBoolean("intro", l.intro)
        putString("view", l.view.name)
        putString("control_skin", l.controlSkin?.name)
        putBoolean("welcomed", l.welcomed)
    }
}
