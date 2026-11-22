package xendroid.compose.ui.library

/** The controller tabs: recents, favourites, everything, then each collection. */
fun controllerTabs(data: LibraryData): List<LibraryFilter> =
    listOf(LibraryFilter.Recent, LibraryFilter.Favorites, LibraryFilter.All) + data.collections.map { LibraryFilter.Collection(it.name) }
