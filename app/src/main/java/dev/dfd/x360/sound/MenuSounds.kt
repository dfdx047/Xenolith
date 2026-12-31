// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.sound

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.SystemClock
import android.util.Log
import dev.dfd.x360.look.Look

/** Short sounds of the menus. */
enum class Sfx(val file: String) {
    /** Focus moving between rows, tabs, settings. */
    NAVIGATE("navigate"),
    /** Moving between game covers. */
    COVER("cover"),
    /** Pressing a button, opening something. */
    CONFIRM("confirm"),
    /** Going back, closing. */
    BACK("back"),
    /** A look, wallpaper or view picked. */
    SWAP("swap"),
    /** A panel or sheet opening. */
    OPEN("open"),
    /** Something refused. */
    ERROR("error"),
    /** A game starting. */
    LAUNCH("launch"),
}

/**
 * The menus' music (one track per look, `assets/sounds/music/<name>.ogg`, with an optional
 * `<name>_intro.ogg` played once first, under the intro animation) and their sound effects
 * (`assets/sounds/sfx/<name>.ogg`). Plays only while the frontend is on screen, never over a game.
 * Adapted from Fractal's menu sounds (same author).
 */
object MenuSounds {
    private const val TAG = "MenuSounds"
    private const val FADE_MS = 650L
    private const val MIN_GAP_MS = 45L

    private var assets: AssetManager? = null
    private var pool: SoundPool? = null
    private val ids = mutableMapOf<Sfx, Int>()
    private var lastAt = 0L

    private var look = Look()
    private var player: MusicTrack? = null
    private var playerFile: String? = null
    private var fade: ValueAnimator? = null
    private var active = false
    /** The next start plays the track's intro (the app was just opened). */
    private var withIntro = true

    fun init(context: Context) {
        if (assets != null) return
        val a = context.applicationContext.assets
        assets = a
        val attributes = AudioAttributes.Builder()
            // The media stream, as the music: the "system sounds" one is muted by Do Not Disturb
            // and by many handhelds' own profiles, and the effects never sounded there.
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val sp = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attributes).build()
        for (s in Sfx.entries) {
            val file = "sounds/sfx/${s.file}.ogg"
            if (!exists(file)) continue
            runCatching { a.openFd(file).use { ids[s] = sp.load(it, 1) } }.onFailure { Log.w(TAG, "can't load $file", it) }
        }
        pool = sp
    }

    /** Follows the user's choices (track, volumes, switches). */
    fun apply(next: Look) {
        val musicChanged = next.musicShown != look.musicShown || next.musicOn != look.musicOn
        val volumeChanged = next.musicVolume != look.musicVolume
        look = next
        if (musicChanged) updateMusic() else if (volumeChanged && fade?.isRunning != true) player?.setVolume(volume())
    }

    fun play(sfx: Sfx) {
        if (!active || !look.sfxOn || look.sfxVolume <= 0) return
        val id = ids[sfx] ?: return
        val now = SystemClock.uptimeMillis()
        if (sfx != Sfx.LAUNCH && now - lastAt < MIN_GAP_MS) return
        lastAt = now
        val v = sfxGain(look.sfxVolume)
        // SoundPool.play blocks for 20-25 ms on some devices (the RP5): never on the UI thread.
        val sp = pool ?: return
        sfxHandler.post { sp.play(id, v, v, 1, 0, 1f) }
    }

    private val sfxHandler by lazy {
        android.os.Handler(android.os.HandlerThread("menu-sfx", android.os.Process.THREAD_PRIORITY_AUDIO).apply { start() }.looper)
    }

    /** The ear hears loudness in decibels: the sliders map to a dB range, not to amplitude. */
    private fun gain(percent: Int, floorDb: Float, topDb: Float): Float {
        if (percent <= 0) return 0f
        val db = floorDb + (topDb - floorDb) * (percent / 100f)
        return Math.pow(10.0, db / 20.0).toFloat()
    }

    /** Music sits low under the menus: 100% is -12 dB, 1% about -46 dB. */
    private fun musicGain(percent: Int) = gain(percent, -46f, -12f)
    private fun sfxGain(percent: Int) = gain(percent, -34f, -3f)

    /** Plays [sfx] for a controller key unless the screen already played its own for it. */
    fun afterKey(sfx: Sfx, before: Long) {
        if (lastAt > before) return
        play(sfx)
    }

    /** When the last sound played (for [afterKey]). */
    val lastPlayed: Long get() = lastAt

    /** For the volume slider: plays at once at [percent]. */
    fun preview(sfx: Sfx, percent: Int) {
        val id = ids[sfx] ?: return
        val v = sfxGain(percent)
        val sp = pool ?: return
        if (v > 0f) sfxHandler.post { sp.play(id, v, v, 1, 0, 1f) }
    }

    /** The frontend came on screen. */
    fun onStarted() {
        active = true
        updateMusic()
    }

    /** The frontend left the screen (a game started, the app went to the background). */
    fun onStopped() {
        active = false
        withIntro = false
        // At once: in the background animators no longer tick, so a fade never reached its end
        // and the music went on playing outside the app.
        fade?.cancel()
        fade = null
        player?.let { runCatching { it.setVolume(0f); it.pause() } }
    }

    private fun volume() = musicGain(look.musicVolume)

    private fun updateMusic() {
        val file = "sounds/music/${look.musicShown.file}.ogg".takeIf(::exists)
        if (!active || !look.musicOn || file == null) {
            val current = player ?: return
            fadeTo(0f) { current.pause() }
            return
        }
        if (file != playerFile) {
            release()
            val intro = if (withIntro && look.intro) file.replace(".ogg", "_intro.ogg").takeIf(::exists) else null
            val a = assets ?: return
            player = runCatching { MusicTrack(a, intro, file) }.onFailure { Log.w(TAG, "can't play $file", it) }.getOrNull()
            playerFile = if (player != null) file else null
        }
        withIntro = false
        val current = player ?: return
        if (!current.isPlaying) current.start()
        fadeTo(volume())
    }

    private fun fadeTo(target: Float, then: () -> Unit = {}) {
        val current = player ?: return
        fade?.cancel()
        val from = fade?.animatedValue as? Float ?: if (current.isPlaying) volume() else 0f
        fade = ValueAnimator.ofFloat(from, target).apply {
            duration = FADE_MS
            addUpdateListener { runCatching { current.setVolume(it.animatedValue as Float) } }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: android.animation.Animator) { cancelled = true }
                override fun onAnimationEnd(animation: android.animation.Animator) { if (!cancelled) runCatching { then() } }
            })
            start()
        }
    }

    private fun release() {
        fade?.cancel()
        fade = null
        player?.release()
        player = null
        playerFile = null
    }

    private fun exists(path: String): Boolean = runCatching { assets?.openFd(path)?.close() != null }.getOrDefault(false)
}

/** [intro] once, then [loop] over and over without a gap (a chained next player). */
private class MusicTrack(private val assets: AssetManager, intro: String?, private val loop: String) {
    private var current: MediaPlayer = create(intro ?: loop)
    private var next: MediaPlayer? = null
    private var volume = 0f

    init { queueNext() }

    val isPlaying get() = current.isPlaying
    fun start() = current.start()
    fun pause() { if (current.isPlaying) current.pause() }
    fun setVolume(v: Float) { volume = v; current.setVolume(v, v); next?.setVolume(v, v) }
    fun release() { current.release(); next?.release(); next = null }

    private fun create(file: String): MediaPlayer = assets.openFd(file).use { fd ->
        MediaPlayer().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            setVolume(volume, volume)
            prepare()
        }
    }

    private fun queueNext() {
        val following = runCatching { create(loop) }.getOrElse { current.isLooping = true; return }
        current.setNextMediaPlayer(following)
        next = following
        current.setOnCompletionListener { done ->
            done.release()
            current = following
            next = null
            queueNext()
        }
    }
}
