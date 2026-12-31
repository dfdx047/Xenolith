// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.home

import android.content.Context
import androidx.core.content.edit
import dev.dfd.x360.meta.GameMeta
import dev.dfd.xenolith.data.Game
import dev.dfd.xenolith.ui.library.LibraryData
import dev.dfd.xenolith.ui.library.LibraryFilter

/** The home's orders: the usual ones plus release date and play time (from x360db and the runs). */
enum class HomeSort { RECENT, NAME, NAME_DESC, RELEASE, PLAYTIME, FORMAT }

object HomePrefs {
    private const val PREFS = "x360_home"
    private fun p(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun sort(context: Context): HomeSort =
        HomeSort.entries.firstOrNull { it.name == p(context).getString("sort", null) } ?: HomeSort.RECENT

    fun setSort(context: Context, s: HomeSort) = p(context).edit { putString("sort", s.name) }

    fun filter(context: Context): String? = p(context).getString("filter", null)
    fun setFilter(context: Context, key: String) = p(context).edit { putString("filter", key) }

    fun autoCovers(context: Context): Boolean = p(context).getBoolean("auto_covers", true)
    fun setAutoCovers(context: Context, on: Boolean) = p(context).edit { putBoolean("auto_covers", on) }
}

/** The games a tab shows, in the chosen order. */
fun LibraryData.homeList(filter: LibraryFilter, query: String, sort: HomeSort): List<Game> {
    val list = shown(filter, query)
    if (filter == LibraryFilter.Recent) return list
    return when (sort) {
        HomeSort.RECENT -> list.sortedWith(compareByDescending<Game> { played(it)?.lastPlayedAt ?: Long.MIN_VALUE }.thenBy { it.name.lowercase() })
        HomeSort.NAME -> list.sortedBy { displayName(it).lowercase() }
        HomeSort.NAME_DESC -> list.sortedByDescending { displayName(it).lowercase() }
        HomeSort.RELEASE -> list.sortedWith(compareByDescending<Game> { GameMeta.of(it)?.released ?: "" }.thenBy { it.name.lowercase() })
        HomeSort.PLAYTIME -> list.sortedWith(compareByDescending<Game> { played(it)?.playedMs ?: 0L }.thenBy { it.name.lowercase() })
        HomeSort.FORMAT -> list.sortedWith(compareBy({ it.format.name }, { it.name.lowercase() }))
    }
}

/** The game's name without the dump tags: "Halo 3 (USA, Europe) (En,Fr)" -> "Halo 3". */
private val TAGS = Regex("\\s*\\([^)]*\\)|\\s*\\[[^]]*]")
private val nameCache = java.util.concurrent.ConcurrentHashMap<String, String>()

/** The name shown for [game] (cached: it is asked for on every frame of a list). */
fun displayName(game: Game): String = nameCache.getOrPut(game.stableId + "|" + GameMeta.ready.value) { displayNameUncached(game) }

private fun displayNameUncached(game: Game): String {
    GameMeta.of(game)?.title?.takeIf { it.isNotBlank() }?.let { return it }
    val clean = game.name.replace(TAGS, "").trim()
    return clean.ifBlank { game.name }
}
