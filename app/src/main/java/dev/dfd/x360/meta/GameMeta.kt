// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.meta

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import dev.dfd.xenolith.data.Game
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer

/** What the open x360db database knows about a title. */
@Immutable
data class MetaEntry(
    val id: String,
    val title: String,
    val developer: String?,
    val publisher: String?,
    /** "2007-09-25" */
    val released: String?,
    val genres: List<String>,
)

/**
 * Game information and artwork from x360db (github.com/xenia-manager/x360db): the index
 * (title, developer, publisher, release date by Title ID) downloaded once and kept, and the box
 * art and background of each title fetched on demand into the app's files. A game without a
 * readable Title ID (some .zar files) is matched by its cleaned-up file name.
 */
object GameMeta {
    private const val TAG = "GameMeta"
    private const val BASE = "https://raw.githubusercontent.com/xenia-manager/x360db/main"
    private const val INDEX_MAX_AGE_MS = 30L * 24 * 3600 * 1000

    private lateinit var dir: File
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val indexLock = Mutex()
    @Volatile private var byId: Map<String, MetaEntry> = emptyMap()
    @Volatile private var byName: Map<String, MetaEntry> = emptyMap()

    private val _ready = MutableStateFlow(false)
    /** The index is loaded (games can be matched and sorted by release date). */
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _artRevision = MutableStateFlow(0)
    /** Bumped when artwork arrives, so covers drop the model they remembered. */
    val artRevision: StateFlow<Int> = _artRevision.asStateFlow()

    data class Progress(val done: Int, val total: Int, val fetched: Int)
    private val _progress = MutableStateFlow<Progress?>(null)
    val progress: StateFlow<Progress?> = _progress.asStateFlow()
    private var fetchJob: Job? = null

    fun init(context: Context) {
        if (::dir.isInitialized) return
        dir = File(context.applicationContext.filesDir, "x360db").apply { mkdirs() }
        scope.launch { loadIndex(download = false) }
    }

    /** The entry for [game]: by Title ID, else by its name. */
    fun of(game: Game): MetaEntry? {
        val id = validId(game.titleId)
        if (id != null) byId[id]?.let { return it }
        return byName[cleanName(game.name)]
    }

    /** The title's name in the database, by Title ID. */
    fun titleOf(id: String): String? = byId[id.uppercase()]?.title?.ifBlank { null }

    fun idOf(game: Game): String? = validId(game.titleId) ?: byName[cleanName(game.name)]?.id

    /** Box art already downloaded for [game], or null. */
    private val on get() = ::dir.isInitialized

    fun boxart(game: Game): File? = if (!on) null else idOf(game)?.let { art(it, "boxart") }?.takeIf { it.isFile && it.length() > 0 }

    /** The wide background picture, if downloaded. */
    fun background(game: Game): File? = if (!on) null else idOf(game)?.let { art(it, "background") }?.takeIf { it.isFile && it.length() > 0 }

    private fun art(id: String, kind: String) = File(dir, "art/${id}_$kind.jpg")
    private fun missing(id: String, kind: String) = File(dir, "art/${id}_$kind.none")

    /** Downloads [game]'s box art and background now (the selected game), when not there yet. */
    fun ensureArt(game: Game) {
        if (!on) return
        scope.launch {
            loadIndex(download = true)
            val id = idOf(game) ?: return@launch
            var got = false
            for (kind in listOf("boxart", "background")) if (fetchArt(id, kind)) got = true
            if (got) _artRevision.update { it + 1 }
        }
    }

    /** The library's games as the home last saw them (Settings fetches for these). */
    @Volatile var library: List<Game> = emptyList()

    /** Settings › Fetch covers: tries again the titles that had nothing last time. */
    fun refetch() {
        if (!on || fetchJob?.isActive == true) return
        File(dir, "art").listFiles { f -> f.name.endsWith(".none") }?.forEach { it.delete() }
        fetchAll(library)
    }

    /** Fetches the box art of every game in [games] (the "Fetch covers" action and the auto fetch). */
    fun fetchAll(games: List<Game>) {
        if (!on || fetchJob?.isActive == true) return
        fetchJob = scope.launch {
            loadIndex(download = true)
            val ids = games.mapNotNull { idOf(it) }.distinct()
            var fetched = 0
            _progress.value = Progress(0, ids.size, 0)
            ids.forEachIndexed { i, id ->
                if (fetchArt(id, "boxart")) {
                    fetched++
                    if (fetched % 6 == 0) _artRevision.update { it + 1 }
                }
                _progress.value = Progress(i + 1, ids.size, fetched)
            }
            _artRevision.update { it + 1 }
            _progress.value = null
        }
    }

    /** True when it downloaded something new. A title without that picture is remembered. */
    private fun fetchArt(id: String, kind: String): Boolean {
        val target = art(id, kind)
        if (target.isFile && target.length() > 0) return false
        if (missing(id, kind).exists()) return false
        target.parentFile?.mkdirs()
        val bytes = runCatching { get("$BASE/titles/$id/artwork/$kind.jpg") }.getOrNull()
        if (bytes == null) {
            runCatching { missing(id, kind).writeText("") }
            return false
        }
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeBytes(bytes)
        return tmp.renameTo(target)
    }

    private suspend fun loadIndex(download: Boolean) = indexLock.withLock {
        val file = File(dir, "games.json")
        val stale = !file.isFile || System.currentTimeMillis() - file.lastModified() > INDEX_MAX_AGE_MS
        if (byId.isNotEmpty() && !(download && stale)) return@withLock
        if (download && stale) {
            runCatching { get("$BASE/games.json") }.onSuccess { bytes ->
                val tmp = File(dir, "games.json.tmp")
                tmp.writeBytes(bytes)
                tmp.renameTo(file)
            }.onFailure { Log.w(TAG, "index download failed", it) }
        }
        if (!file.isFile) return@withLock
        runCatching { parse(file.readText()) }.onSuccess { entries ->
            byId = entries.associateBy { it.id }
            byName = entries.groupBy { cleanName(it.title) }.mapValues { (_, v) -> v.first() }
            _ready.value = true
        }.onFailure { Log.w(TAG, "index unreadable", it) }
    }

    private fun parse(text: String): List<MetaEntry> {
        val array = Json.parseToJsonElement(text) as JsonArray
        return array.mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            val id = o.str("id")?.uppercase() ?: return@mapNotNull null
            MetaEntry(id, o.str("title")?.trim().orEmpty(), o.str("developer"), o.str("publisher"), o.str("release_date"),
                (o["genre"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.content }.orEmpty())
        }
    }

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content?.ifBlank { null }

    private fun get(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 20_000
        c.setRequestProperty("User-Agent", "Xenolith/${dev.dfd.xenolith.BuildConfig.VERSION_NAME}")
        try {
            if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
            return c.inputStream.use { it.readBytes() }
        } finally {
            c.disconnect()
        }
    }

    private fun validId(id: String?): String? = id?.uppercase()?.takeIf { it.matches(Regex("[0-9A-F]{8}")) && it != "00000000" }

    /** "Halo 3 (USA, Europe) (En,Fr)" and "Halo® 3" both become "halo3". */
    private val TAGS = Regex("\\([^)]*\\)|\\[[^]]*]")
    private val MARKS = Regex("\\p{M}+")
    private val ARTICLE = Regex("^(.*?), (the|a|an)\\b(.*)$")
    private val NON_ALNUM = Regex("[^a-z0-9]")
    private val cleanCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun cleanName(name: String): String = cleanCache.getOrPut(name) {
        val noTags = name.replace(TAGS, " ")
        val ascii = Normalizer.normalize(noTags, Normalizer.Form.NFD).replace(MARKS, "")
        var s = ascii.lowercase().replace("&", "and")
        // "Adventures of Tintin, The - The Game" -> "the adventures of tintin the game"
        ARTICLE.find(s)?.let { m -> s = "${m.groupValues[2]} ${m.groupValues[1]}${m.groupValues[3]}" }
        s.replace(NON_ALNUM, "")
    }
}

/** Year of a release date ("2007-09-25" -> "2007"). */
fun MetaEntry.year(): String? = released?.take(4)?.takeIf { it.length == 4 }

@Suppress("unused")
private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }
