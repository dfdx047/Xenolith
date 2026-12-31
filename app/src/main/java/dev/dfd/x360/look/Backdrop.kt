// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.look

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** What glass panels need to look through: the wallpaper, blurred, as it is laid on the window. */
@Immutable
class BackdropImage(val blurred: ImageBitmap, val width: Int, val height: Int)

/** The blurred wallpaper (null for animated ones and when there is none). */
val LocalBackdrop = staticCompositionLocalOf<BackdropImage?> { null }

/** The wallpaper's main colour, for the dynamic look when it follows the app's wallpaper. */
val LocalWallpaperSeed = staticCompositionLocalOf<Color?> { null }

/** Animated wallpapers are capped at this frame rate (battery; they sit behind menus). */
private const val ANIMATION_FPS = 30
private const val FRAME_NANOS = 1_000_000_000L / ANIMATION_FPS

/**
 * The app's wallpaper, full window, under every screen. Static ones are painted images (landscape
 * and portrait versions), animated ones are drawn live in the look's colours.
 */
@Composable
fun Backdrop(look: Look, palette: WallpaperPalette, modifier: Modifier = Modifier) {
    val id = look.wallpaperShown
    BoxWithConstraints(modifier.fillMaxSize().background(palette.base)) {
        val portrait = maxHeight > maxWidth
        when {
            id == WallpaperId.NONE -> Unit
            id.animated -> {
                val time = animationClock(enabled = !look.stillWallpapers)
                AnimatedWallpaper(id, palette, { time.floatValue }, Modifier.fillMaxSize())
            }
            else -> {
                val image = rememberWallpaperImage(id, look.customWallpaper, portrait)
                image?.let { Image(it.full, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            }
        }
    }
}

/** Provides the blurred wallpaper and its colour to the content (glass panels, dynamic look). */
@Composable
fun ProvideBackdrop(look: Look, portrait: Boolean, content: @Composable () -> Unit) {
    val id = look.wallpaperShown
    val image = if (!id.animated && id != WallpaperId.NONE) rememberWallpaperImage(id, look.customWallpaper, portrait) else null
    val seed = image?.seed ?: animatedSeed(id)
    val context = androidx.compose.ui.platform.LocalContext.current
    // Only once the image is in (null while it decodes would erase the last good seed).
    if (image != null || id.animated || id == WallpaperId.NONE) {
        androidx.compose.runtime.SideEffect { LookStore.saveSeed(context, seed) }
    }
    CompositionLocalProvider(
        LocalBackdrop provides image?.let { BackdropImage(it.blurred, it.full.width, it.full.height) },
        LocalWallpaperSeed provides seed,
        content = content,
    )
}

private fun animatedSeed(id: WallpaperId): Color? = when (id) {
    WallpaperId.RIBBONS -> Color(0xFF5DBB3A)
    WallpaperId.ASTROLABE -> Color(0xFFC9A34E)
    WallpaperId.CORRIDOR -> Color(0xFF3A8FB7)
    WallpaperId.MONOLITHS -> Color(0xFF8A5CC4)
    WallpaperId.TESSERA -> Color(0xFF2FA58C)
    else -> null
}

/** A painted wallpaper: the image, a small blurred copy for glass, its main colour. */
class WallpaperImage(val full: ImageBitmap, val blurred: ImageBitmap, val seed: Color)

private val imageCache = object : android.util.LruCache<String, WallpaperImage>(2) {}

@Composable
private fun rememberWallpaperImage(id: WallpaperId, customPath: String?, portrait: Boolean): WallpaperImage? {
    val context = LocalContext.current
    val density = LocalDensity.current
    val key = "${id.key}|${customPath.orEmpty()}|$portrait"
    val state by produceState(imageCache.get(key), key) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching { loadWallpaper(context, id, customPath, portrait) }.getOrNull()?.also { imageCache.put(key, it) }
        }
    }
    @Suppress("UNUSED_EXPRESSION") density
    return state
}

private fun loadWallpaper(context: Context, id: WallpaperId, customPath: String?, portrait: Boolean): WallpaperImage? {
    val metrics = context.resources.displayMetrics
    val longSide = max(metrics.widthPixels, metrics.heightPixels)
    val bitmap: Bitmap = if (id == WallpaperId.CUSTOM) {
        val file = customPath?.let(::File)?.takeIf { it.isFile } ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        val sample = sampleSize(max(bounds.outWidth, bounds.outHeight), longSide)
        BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
    } else {
        val res = WallpaperFiles.resource(context, id, portrait) ?: return null
        BitmapFactory.decodeResource(context.resources, res, BitmapFactory.Options().apply { inScaled = false }) ?: return null
    }
    val small = Bitmap.createScaledBitmap(bitmap, max(8, bitmap.width / 10), max(8, bitmap.height / 10), true)
    val blurred = Blur.box(small, radius = 4, passes = 3)
    if (small != blurred) small.recycle()
    return WallpaperImage(bitmap.asImageBitmap(), blurred.asImageBitmap(), Blur.seedOf(blurred))
}

private fun sampleSize(size: Int, target: Int): Int {
    var s = 1
    while (size / (s * 2) >= target) s *= 2
    return s
}

/** Where the painted wallpapers live: drawable-nodpi/wp_<key>_land|port|thumb.webp. */
object WallpaperFiles {
    fun resource(context: Context, id: WallpaperId, portrait: Boolean): Int? {
        val name = "wp_${id.key}_${if (portrait) "port" else "land"}"
        return context.resources.getIdentifier(name, "drawable", context.packageName).takeIf { it != 0 }
            ?: context.resources.getIdentifier("wp_${id.key}_land", "drawable", context.packageName).takeIf { it != 0 }
    }

    fun thumb(context: Context, id: WallpaperId): Int? =
        context.resources.getIdentifier("wp_${id.key}_thumb", "drawable", context.packageName).takeIf { it != 0 }
            ?: resource(context, id, false)

    /** Copies a picked picture into the app's files; the old custom one is replaced. */
    fun importCustom(context: Context, uri: android.net.Uri): String? = runCatching {
        val dir = File(context.filesDir, "wallpaper").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val out = File(dir, "custom_${System.currentTimeMillis()}.img")
        context.contentResolver.openInputStream(uri)?.use { input -> out.outputStream().use { input.copyTo(it) } } ?: return null
        imageCache.evictAll()
        out.absolutePath
    }.getOrNull()
}

/** Seconds since start, advanced at most [ANIMATION_FPS] times per second while resumed. */
@Composable
fun animationClock(enabled: Boolean): MutableFloatState {
    val time = remember { mutableFloatStateOf(0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val state by lifecycle.currentStateFlow.collectAsState()
    val running = enabled && state.isAtLeast(Lifecycle.State.RESUMED)
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val elapsed = now - last
                if (elapsed >= FRAME_NANOS - 2_000_000L) {
                    time.floatValue += min(elapsed, FRAME_NANOS * 4) / 1e9f
                    last = now
                }
            }
        }
    }
    return time
}

/** A fast box blur for the small glass copy of the wallpaper. */
internal object Blur {
    fun box(src: Bitmap, radius: Int, passes: Int): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)
        repeat(passes) {
            pass(px, tmp, w, h, radius, horizontal = true)
            pass(tmp, px, w, h, radius, horizontal = false)
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun pass(input: IntArray, output: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean) {
        val lines = if (horizontal) h else w
        val len = if (horizontal) w else h
        val span = 2 * r + 1
        for (line in 0 until lines) {
            var sr = 0; var sg = 0; var sb = 0
            fun at(i: Int): Int {
                val k = i.coerceIn(0, len - 1)
                return if (horizontal) input[line * w + k] else input[k * w + line]
            }
            for (i in -r..r) { val p = at(i); sr += (p shr 16) and 0xFF; sg += (p shr 8) and 0xFF; sb += p and 0xFF }
            for (i in 0 until len) {
                val o = if (horizontal) line * w + i else i * w + line
                output[o] = (0xFF shl 24) or ((sr / span) shl 16) or ((sg / span) shl 8) or (sb / span)
                val add = at(i + r + 1); val drop = at(i - r)
                sr += ((add shr 16) and 0xFF) - ((drop shr 16) and 0xFF)
                sg += ((add shr 8) and 0xFF) - ((drop shr 8) and 0xFF)
                sb += (add and 0xFF) - (drop and 0xFF)
            }
        }
    }

    /** The most colourful bright-enough tone of a small image (weighted by saturation). */
    fun seedOf(b: Bitmap): Color {
        val hsv = FloatArray(3)
        var best = 0f
        var bestColor = 0xFF4C7CF0.toInt()
        val stepX = max(1, b.width / 24)
        val stepY = max(1, b.height / 24)
        var y = 0
        while (y < b.height) {
            var x = 0
            while (x < b.width) {
                val p = b.getPixel(x, y)
                android.graphics.Color.colorToHSV(p, hsv)
                val score = hsv[1] * (0.35f + hsv[2])
                if (hsv[2] > 0.18f && score > best) { best = score; bestColor = p }
                x += stepX
            }
            y += stepY
        }
        return Color(bestColor)
    }
}

/** The colours an animated wallpaper is drawn in, taken from the look. */
@Immutable
data class WallpaperPalette(val base: Color, val deep: Color, val accent: Color, val accent2: Color, val ink: Color, val light: Boolean)

fun Float.toPx(): Int = roundToInt()
