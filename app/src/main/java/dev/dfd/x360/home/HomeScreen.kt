// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.home

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dev.dfd.x360.look.LookStore
import dev.dfd.x360.look.LibraryView
import dev.dfd.x360.look.panel
import dev.dfd.x360.meta.GameMeta
import dev.dfd.x360.meta.year
import dev.dfd.x360.sound.MenuSounds
import dev.dfd.x360.sound.Sfx
import dev.dfd.x360.ui.FacetShape
import dev.dfd.x360.ui.rememberLook
import dev.dfd.xenolith.R
import dev.dfd.xenolith.data.Game
import dev.dfd.xenolith.ui.design.BBottomBar
import dev.dfd.xenolith.ui.design.BRail
import dev.dfd.xenolith.ui.design.Xd
import dev.dfd.xenolith.ui.design.XdArea
import dev.dfd.xenolith.ui.design.XdButton
import dev.dfd.xenolith.ui.design.XdButtonKind
import dev.dfd.xenolith.ui.design.XdButtonSize
import dev.dfd.xenolith.ui.design.XdIconButton
import dev.dfd.xenolith.ui.design.XdIcons
import dev.dfd.xenolith.ui.design.part
import dev.dfd.xenolith.ui.design.XdMenuItem
import dev.dfd.xenolith.ui.design.XdSheet
import dev.dfd.xenolith.ui.design.XdText
import dev.dfd.xenolith.ui.design.XdTextInput
import dev.dfd.xenolith.ui.design.XdShortcut
import dev.dfd.xenolith.ui.design.LocalXdNavigator
import dev.dfd.xenolith.ui.library.GameLibraryViewModel
import dev.dfd.xenolith.ui.library.LibraryData
import dev.dfd.xenolith.ui.library.LibraryFilter
import dev.dfd.xenolith.ui.library.formatLabel
import dev.dfd.xenolith.ui.profile.ProfileAvatar

/** What the library hands the home: its data, artwork, details of the chosen game and actions. */
class HomeHooks(
    val data: LibraryData,
    val libraryArt: (Game) -> Pair<Any, Boolean>,
    val details: GameLibraryViewModel.GameDetails?,
    val loadDetails: (Game) -> Unit,
    val gamertag: String?,
    val onPlay: (Game) -> Unit,
    val onOpen: (Game) -> Unit,
    val onFavorite: (Game) -> Unit,
    val onMenu: () -> Unit,
    val onRefresh: () -> Unit,
    val preparing: Boolean,
    val notices: @Composable () -> Unit,
)

/**
 * The library's home: the tabs and tools on top, then the games as a showcase (the cover in
 * front, the next ones behind), a list or a grid, and what is known about the chosen one.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(h: HomeHooks) {
    val c = Xd.colors
    val context = LocalContext.current
    val look = rememberLook()
    val nav = LocalXdNavigator.current
    var filterKey by rememberSaveable { mutableStateOf(HomePrefs.filter(context) ?: if (h.data.activity.isEmpty()) "all" else "recent") }
    val filter = LibraryFilter.parse(filterKey)
    var sort by rememberSaveable { mutableStateOf(HomePrefs.sort(context)) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    var lookOpen by remember { mutableStateOf(false) }
    val metaReady by GameMeta.ready.collectAsState()
    val artRev by GameMeta.artRevision.collectAsState()
    val games = remember(h.data, filterKey, sort, query, metaReady) { h.data.homeList(filter, query, sort) }
    val index = games.indexOfFirst { it.stableId == selectedKey }.let { if (it < 0) 0 else it }
    val selected = games.getOrNull(index)
    val coverCache = remember(h.data.games, artRev) { HashMap<String, CoverModel>() }
    val cover: (Game) -> CoverModel = { g -> coverCache.getOrPut(g.stableId) { h.libraryArt(g).let { (m, custom) -> coverModelOf(g, m, custom) } } }
    LaunchedEffect(selected?.identityKey) {
        selected?.let { h.loadDetails(it); GameMeta.ensureArt(it) }
    }
    // Box art for the whole library, once the index is there (the setting can turn it off).
    LaunchedEffect(h.data.games.size, metaReady) {
        GameMeta.library = h.data.games
        if (HomePrefs.autoCovers(context)) GameMeta.fetchAll(h.data.games)
    }
    val tabs = buildList {
        add("recent" to stringResource(R.string.x_filter_recent))
        add("all" to stringResource(R.string.x_filter_all))
        add("fav" to stringResource(R.string.x_filter_fav))
        h.data.collections.forEach { add("col:${it.name}" to it.name) }
    }
    val setTab: (String) -> Unit = { k -> MenuSounds.play(Sfx.NAVIGATE); filterKey = k; selectedKey = null; HomePrefs.setFilter(context, k) }
    val shift: (Int) -> Unit = { by ->
        val i = tabs.indexOfFirst { it.first == filterKey }.coerceAtLeast(0)
        setTab(tabs[(i + by + tabs.size) % tabs.size].first)
    }
    val padKeys: (Key) -> Boolean = { k ->
        when (k) {
            Key.ButtonL1 -> { shift(-1); true }
            Key.ButtonR1 -> { shift(1); true }
            Key.ButtonX -> { selected?.let { h.onFavorite(it) }; true }
            Key.ButtonSelect -> { searchOpen = true; true }
            Key.ButtonStart, Key.Menu -> { h.onMenu(); true }
            else -> false
        }
    }
    val showcaseFocus = remember { FocusRequester() }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val portrait = maxHeight > maxWidth
        val useRail = maxWidth >= 600.dp
        val compact = maxWidth < 600.dp
        // The chosen game's wide picture, faint, behind everything.
        val bg = remember(selected?.stableId, artRev) { selected?.let { GameMeta.background(it) } }
        AnimatedContent(bg, Modifier.fillMaxSize(), label = "hero", transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(600)) }) { file ->
            if (file != null) Box(Modifier.fillMaxSize()) {
                val bgReq = remember(file) { coil.request.ImageRequest.Builder(context).data(file).size(1600, 1080).crossfade(false).build() }
                AsyncImage(bgReq, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = if (c.light) 0.22f else 0.30f)
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(c.screen, c.screen.copy(alpha = 0.2f), c.screen))))
            }
        }
        Box(Modifier.fillMaxSize().background(c.screen.copy(alpha = c.screen.alpha * 0.55f)))
        val body: @Composable (Modifier) -> Unit = { m ->
            Column(m.windowInsetsPadding(WindowInsets.safeDrawing.part(top = true, start = !useRail, end = true, bottom = useRail))) {
                TopBar(tabs, filterKey, setTab, h.gamertag, games.size,
                    onSearch = { searchOpen = true }, onSort = { sortOpen = true }, onLook = { lookOpen = true },
                    view = look.view, onView = { v -> MenuSounds.play(Sfx.SWAP); LookStore.update(context) { it.copy(view = v) } },
                    onProfile = { nav.area(XdArea.PROFILES) }, compact = compact)
                h.notices()
                if (games.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.x_live_none).let { if (filter == LibraryFilter.Favorites) stringResource(R.string.x_filter_fav) else stringResource(R.string.x_filter_all) } + " · 0",
                            style = XdText.body, color = c.fg3)
                    }
                    return@Column
                }
                when (look.view) {
                    LibraryView.SHOWCASE -> ShowcaseBody(games, index, { selectedKey = games[it].stableId }, cover, selected, h, portrait,
                        showcaseFocus, padKeys, Modifier.weight(1f))
                    LibraryView.LIST -> ListBody(games, index, { selectedKey = games[it].stableId }, cover, selected, h, portrait, padKeys, Modifier.weight(1f))
                    LibraryView.GRID -> GridBody(games, index, { selectedKey = games[it].stableId }, cover, selected, h, portrait, padKeys, Modifier.weight(1f))
                }
            }
        }
        if (!useRail) Column(Modifier.fillMaxSize()) { body(Modifier.weight(1f)); BBottomBar(XdArea.GAMES) }
        else Row(Modifier.fillMaxSize()) { BRail(XdArea.GAMES); body(Modifier.weight(1f)) }
    }
    LaunchedEffect(look.view) { if (c.controller && look.view == LibraryView.SHOWCASE) runCatching { showcaseFocus.requestFocus() } }

    if (searchOpen) SearchSheet(query, { query = it }, games.take(30), cover, onPick = { g -> selectedKey = g.stableId; searchOpen = false }) { searchOpen = false }
    // The look, a tap away from the home: theme, light or dark, Glass, AMOLED.
    if (lookOpen) XdSheet(onDismiss = { lookOpen = false }, title = stringResource(R.string.x_home_look), wide = true, actions = {
        XdButton(stringResource(R.string.x_home_look_more), { lookOpen = false; nav.area(XdArea.SETTINGS) }, kind = XdButtonKind.GHOST, icon = XdIcons.gear)
    }) {
        val edit = dev.dfd.x360.ui.lookEditor()
        dev.dfd.x360.ui.StylePicker(look, edit)
        dev.dfd.x360.ui.LookOptions(look, edit)
    }
    if (sortOpen) XdSheet(onDismiss = { sortOpen = false }, title = stringResource(R.string.x_sort)) {
        Column {
            for (s in HomeSort.entries) {
                val label = stringResource(when (s) {
                    HomeSort.RECENT -> R.string.x_sort_recent; HomeSort.NAME -> R.string.x_sort_name; HomeSort.NAME_DESC -> R.string.x_sort_name_desc
                    HomeSort.RELEASE -> R.string.x_sort_release; HomeSort.PLAYTIME -> R.string.x_sort_playtime; HomeSort.FORMAT -> R.string.x_sort_added
                })
                XdMenuItem(label, { sort = s; HomePrefs.setSort(context, s); MenuSounds.play(Sfx.SWAP); sortOpen = false },
                    icon = if (s == sort) XdIcons.check else XdIcons.sliders)
            }
        }
    }
    @Suppress("UNUSED_EXPRESSION") XdShortcut.ABOUT
}

// ------------------------------------------------------------------ top bar

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopBar(
    tabs: List<Pair<String, String>>, current: String, onTab: (String) -> Unit, gamertag: String?, count: Int,
    onSearch: () -> Unit, onSort: () -> Unit, onLook: () -> Unit, view: LibraryView, onView: (LibraryView) -> Unit, onProfile: () -> Unit, compact: Boolean,
) {
    val c = Xd.colors
    Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 6.dp)) {
        val tools: @Composable () -> Unit = {
            ToolButton(XdIcons.search, stringResource(R.string.x_home_search), onSearch)
            ToolButton(XdIcons.sliders, stringResource(R.string.x_sort), onSort)
            ToolButton(XdIcons.spark, stringResource(R.string.x_home_look), onLook)
            ToolButton(when (view) { LibraryView.SHOWCASE -> XdIcons.layers; LibraryView.LIST -> XdIcons.menu; LibraryView.GRID -> XdIcons.grid },
                stringResource(R.string.x_home_view)) {
                onView(LibraryView.entries[(view.ordinal + 1) % LibraryView.entries.size])
            }
            ProfileChip(gamertag, compact, onProfile)
        }
        if (compact) {
            // Narrow: the count and tools on one line, the tabs under them, wrapping instead of cut.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.x_count_games, count), style = XdText.tiny, color = c.fg3, modifier = Modifier.weight(1f))
                tools()
            }
            FlowRow(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                for ((key, label) in tabs) Pivot(label, key == current) { onTab(key) }
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // The tabs, like the dashboard's pivots: the current one large and bright.
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    for ((key, label) in tabs) Pivot(label, key == current) { onTab(key) }
                }
                tools()
            }
            Text(stringResource(R.string.x_count_games, count), style = XdText.tiny, color = c.fg3, modifier = Modifier.padding(top = 1.dp, bottom = 4.dp))
        }
    }
}

@Composable
private fun Pivot(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = Xd.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Column(Modifier.clickable(interaction, null, role = Role.Tab, onClick = onClick).padding(vertical = 4.dp)) {
        Text(label.lowercase(), maxLines = 1, softWrap = false,
            style = if (selected) XdText.h2.copy(fontSize = 22.sp) else XdText.label.copy(fontSize = 15.sp),
            color = if (selected) c.fg else if (focused) c.fg2 else c.fg3)
        Box(Modifier.padding(top = 3.dp).height(2.5.dp).width(if (selected || focused) 26.dp else 0.dp).background(if (selected) c.acc else c.fg2))
    }
}

@Composable
private fun ToolButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = Xd.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(Modifier.size(40.dp).clip(CircleShape).background(if (focused) c.acc.copy(alpha = 0.22f) else Color.Transparent)
        .clickable(interaction, null, role = Role.Button) { MenuSounds.play(Sfx.OPEN); onClick() }, contentAlignment = Alignment.Center) {
        Icon(icon, label, Modifier.size(21.dp), tint = if (focused) c.acc else c.fg2)
    }
}

@Composable
private fun ProfileChip(gamertag: String?, compact: Boolean, onClick: () -> Unit) {
    val c = Xd.colors
    Row(Modifier.padding(start = 4.dp).panel(FacetShape(16.dp, 10.dp), c.s2).clickable { MenuSounds.play(Sfx.OPEN); onClick() }
        .padding(start = 4.dp, end = if (compact) 4.dp else 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ProfileAvatar("", gamertag ?: "?", false, 30.dp)
        if (!compact && gamertag != null) Text(gamertag, style = XdText.labelSm, color = c.fg, maxLines = 1)
    }
}

// ------------------------------------------------------------------ showcase body

@Composable
private fun ShowcaseBody(
    games: List<Game>, index: Int, onIndex: (Int) -> Unit, cover: (Game) -> CoverModel, selected: Game?, h: HomeHooks,
    portrait: Boolean, focus: FocusRequester, padKeys: (Key) -> Boolean, modifier: Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val availW = maxWidth
        val availH = maxHeight
        val isTablet = availW >= 640.dp && availH >= 520.dp
        val sideBySide = availW > availH
        when {
            isTablet && sideBySide -> {
                val stageH = minOf(availH - 24.dp, 540.dp)
                val frontH = (stageH * 0.88f).coerceIn(280.dp, 460.dp)
                val frontW = frontH * 0.75f
                val backH = (frontH * 0.46f).coerceIn(135.dp, 210.dp)
                Box(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.fillMaxWidth().height(stageH)) {
                        Showcase(
                            games, index, onIndex, cover, frontH, backH, backH + 10.dp,
                            Modifier.fillMaxSize(), focus, h.onPlay, h.onOpen, padKeys,
                        )
                        selected?.let {
                            GameInfo(
                                it, h, portrait = false,
                                Modifier.align(Alignment.TopStart)
                                    .padding(start = frontW + 24.dp, top = backH + 22.dp, end = 8.dp)
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth()
                                    .wrapContentHeight()
                                    .heightIn(max = (stageH - backH - 26.dp).coerceAtLeast(180.dp)),
                            )
                        }
                    }
                }
            }
            isTablet -> {
                val maxByH = (availH * 0.42f).coerceIn(300.dp, 460.dp)
                val maxByW = ((availW - 48.dp) * 0.48f) / 0.75f
                val frontH = minOf(maxByH, maxByW).coerceAtLeast(240.dp)
                Box(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Showcase(
                            games, index, onIndex, cover, frontH, frontH * 0.60f, frontH + 6.dp,
                            Modifier.fillMaxWidth().height(frontH + 20.dp), focus, h.onPlay, h.onOpen, padKeys,
                        )
                        selected?.let {
                            GameInfo(
                                it, h, portrait = false,
                                Modifier.widthIn(max = 760.dp)
                                    .fillMaxWidth()
                                    .wrapContentHeight()
                                    .heightIn(max = (availH - frontH - 64.dp).coerceAtLeast(180.dp)),
                            )
                        }
                    }
                }
            }
            !sideBySide -> {
                Column(Modifier.fillMaxSize().padding(start = 14.dp, end = 14.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val maxByH = (availH * 0.36f).coerceIn(130.dp, 320.dp)
                    val maxByW = ((availW - 28.dp) * 0.58f) / 0.75f
                    val frontH = minOf(maxByH, maxByW).coerceAtLeast(130.dp)
                    Showcase(
                        games, index, onIndex, cover, frontH, frontH * 0.62f, frontH + 6.dp,
                        Modifier.fillMaxWidth().height(frontH + 14.dp).padding(top = 6.dp), focus, h.onPlay, h.onOpen, padKeys,
                    )
                    selected?.let {
                        GameInfo(
                            it, h, portrait = portrait,
                            Modifier.fillMaxWidth().wrapContentHeight().heightIn(max = (availH - frontH - 36.dp).coerceAtLeast(172.dp)),
                        )
                    }
                }
            }
            else -> {
                val frontH = (availH - 18.dp).coerceIn(160.dp, 420.dp)
                val frontW = frontH * 0.75f
                val infoTop = availH * 0.40f
                Box(Modifier.fillMaxSize().padding(start = 18.dp, top = 6.dp)) {
                    Showcase(
                        games, index, onIndex, cover, frontH, (infoTop - 16.dp).coerceAtMost(frontH * 0.60f), infoTop - 8.dp,
                        Modifier.fillMaxSize(), focus, h.onPlay, h.onOpen, padKeys,
                    )
                    selected?.let {
                        GameInfo(
                            it, h, portrait = false,
                            Modifier.align(Alignment.BottomEnd)
                                .padding(start = frontW + 16.dp, end = 12.dp, bottom = 10.dp)
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .heightIn(max = (availH - infoTop - 8.dp).coerceAtLeast(172.dp)),
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ the chosen game's information

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameInfo(game: Game, h: HomeHooks, portrait: Boolean, modifier: Modifier) {
    val c = Xd.colors
    val meta = GameMeta.of(game)
    val played = h.data.played(game)
    val details = h.details?.takeIf { it.identityKey == game.identityKey }
    val fav = h.data.favorite(game)
    // dfd.x360 perf: the panel and its buttons stay; only the game's text slides in, so a move
    // in the showcase composes a few lines of text instead of a whole new panel.
    Column(modifier.panel(FacetShape(16.dp, 18.dp), c.s1.copy(alpha = if (c.s1.alpha < 1f) c.s1.alpha else 0.88f), clipContent = false)
        .padding(horizontal = 14.dp, vertical = if (portrait) 12.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (portrait) 8.dp else 6.dp)) {
      // Top row: game title on the left, Play button on the opposite side (always visible, never clipped).
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Box(Modifier.weight(1f)) {
              AnimatedContent(game.identityKey, label = "infoTitle", transitionSpec = {
                  (fadeIn(tween(180, delayMillis = 30)) + androidx.compose.animation.slideInVertically(tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 6 }) togetherWith
                      fadeOut(tween(80))
              }) { _ ->
                  Text(displayName(game),
                      style = if (portrait) XdText.h2.copy(fontSize = 19.sp, lineHeight = 23.sp) else XdText.h1.copy(fontSize = 22.sp, lineHeight = 25.sp),
                      color = c.fg, maxLines = 2, overflow = TextOverflow.Ellipsis)
              }
          }
          XdButton(stringResource(R.string.x_home_play), { MenuSounds.play(Sfx.LAUNCH); h.onPlay(game) }, kind = XdButtonKind.PRIMARY,
              size = XdButtonSize.MD, icon = XdIcons.play, enabled = !h.preparing)
      }
      Box(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState())) {
      AnimatedContent(game.identityKey, label = "info", transitionSpec = {
          (fadeIn(tween(200, delayMillis = 40)) + androidx.compose.animation.slideInVertically(tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 6 }) togetherWith
              fadeOut(tween(90))
      }) { _ ->
        Column(verticalArrangement = Arrangement.spacedBy(if (portrait) 8.dp else 5.dp)) {
            val by = listOfNotNull(meta?.developer, meta?.year()).joinToString(" · ")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (by.isNotEmpty()) Text(by, style = XdText.bodySm.copy(fontSize = 12.5.sp), color = c.fg2, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 3.dp).align(Alignment.CenterVertically))
                Tag(formatLabel(game.format))
                if (game.isMultiDisc) Tag("${game.discNumber}/${game.discCount}")
                meta?.genres?.firstOrNull()?.let { Tag(it) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val version = details?.updateVersions?.values?.maxOrNull() ?: details?.updates?.lastOrNull()
                Meta(stringResource(R.string.x_meta_version), version ?: stringResource(R.string.x_meta_base))
                Meta(stringResource(R.string.x_meta_dlc), details?.dlcCount?.takeIf { it > 0 }?.toString() ?: stringResource(R.string.x_meta_no_dlc))
                Meta(stringResource(R.string.x_meta_driver), details?.lastRun?.driver?.driverName?.ifBlank { null }
                    ?: stringResource(R.string.x_meta_system_driver))
                Meta(stringResource(R.string.x_meta_time), played?.let { dev.dfd.xenolith.sessions.formatPlayTime(it.playedMs) } ?: stringResource(R.string.x_meta_never))
                played?.let {
                    Meta("", stringResource(R.string.x_meta_last, DateUtils.getRelativeTimeSpanString(it.lastPlayedAt, System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString().replaceFirstChar { it.lowercase() }))
                }
            }
        }
      }
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          XdButton(stringResource(R.string.x_home_details), { MenuSounds.play(Sfx.OPEN); h.onOpen(game) }, kind = XdButtonKind.SECONDARY,
              size = XdButtonSize.SM, icon = XdIcons.info)
          if (portrait) {
              Spacer(Modifier.weight(1f))
              XdIconButton(if (fav) XdIcons.starFilled else XdIcons.star,
                  stringResource(if (fav) R.string.x_home_unfavorite else R.string.x_home_favorite),
                  { MenuSounds.play(Sfx.SWAP); h.onFavorite(game) })
          } else {
              XdButton(if (fav) stringResource(R.string.x_home_unfavorite) else stringResource(R.string.x_home_favorite),
                  { MenuSounds.play(Sfx.SWAP); h.onFavorite(game) }, kind = XdButtonKind.GHOST, size = XdButtonSize.SM,
                  icon = if (fav) XdIcons.starFilled else XdIcons.star)
          }
      }
    }
}

@Composable
private fun Tag(text: String, color: Color = Xd.colors.fg2) {
    val c = Xd.colors
    Text(text, style = XdText.chip.copy(fontSize = 10.5.sp), color = color, maxLines = 1,
        modifier = Modifier.border(1.dp, color.copy(alpha = 0.45f), FacetShape(6.dp, 5.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
    @Suppress("UNUSED_EXPRESSION") c
}

@Composable
private fun Meta(label: String, value: String) {
    val c = Xd.colors
    Column {
        if (label.isNotEmpty()) Text(label.uppercase(), style = XdText.eyebrow.copy(fontSize = 9.sp), color = c.fg3, maxLines = 1)
        Text(value, style = XdText.labelSm.copy(fontSize = 12.5.sp), color = c.fg, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 220.dp))
    }
}

// ------------------------------------------------------------------ list and grid

@Composable
private fun ListBody(
    games: List<Game>, index: Int, onIndex: (Int) -> Unit, cover: (Game) -> CoverModel, selected: Game?, h: HomeHooks,
    portrait: Boolean, padKeys: (Key) -> Boolean, modifier: Modifier,
) {
    val c = Xd.colors
    val state = rememberLazyListState()
    LaunchedEffect(index) { if (index !in state.layoutInfo.visibleItemsInfo.map { it.index }) state.animateScrollToItem(index) }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val twoPane = maxWidth >= 700.dp || !portrait
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.weight(1f).fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LazyColumn(Modifier.weight(1f).fillMaxHeight().onPreviewKeyEvent { e -> e.type == KeyEventType.KeyDown && padKeys(e.key) }, state,
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    itemsIndexed(games, key = { _, g -> g.stableId }) { i, g ->
                        val interaction = remember { MutableInteractionSource() }
                        val focused by interaction.collectIsFocusedAsState()
                        LaunchedEffect(focused) { if (focused && i != index) { MenuSounds.play(Sfx.NAVIGATE); onIndex(i) } }
                        val sel = i == index
                        Row(Modifier.fillMaxWidth().panel(FacetShape(10.dp, 10.dp), if (sel) c.acc.copy(alpha = 0.14f) else c.s1, edge = false)
                            .then(if (focused) Modifier.border(2.dp, c.acc, FacetShape(10.dp, 10.dp)) else Modifier)
                            .clickable(interaction, null) { if (sel) h.onOpen(g) else { MenuSounds.play(Sfx.NAVIGATE); onIndex(i) } }
                            .onPreviewKeyEvent { e -> if (e.type == KeyEventType.KeyDown && (e.key == Key.ButtonA || e.key == Key.Enter || e.key == Key.DirectionCenter)) { h.onPlay(g); true } else false }
                            .padding(6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GameCoverArt(g, cover(g), FacetShape(6.dp, 6.dp), Modifier.width(42.dp).aspectRatio(0.75f), title = false)
                            Column(Modifier.weight(1f)) {
                                Text(displayName(g), style = XdText.label, color = c.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val meta = GameMeta.of(g)
                                val line = listOfNotNull(meta?.developer, meta?.year(), h.data.played(g)?.let { dev.dfd.xenolith.sessions.formatPlayTime(it.playedMs) })
                                if (line.isNotEmpty()) Text(line.joinToString(" · "), style = XdText.note, color = c.fg3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (h.data.favorite(g)) Icon(XdIcons.starFilled, null, Modifier.size(16.dp), tint = c.acc)
                        }
                    }
                }
                if (twoPane && selected != null) GameInfo(selected, h, portrait = false, Modifier.weight(1.1f).padding(bottom = 10.dp))
            }
            if (!twoPane && selected != null) {
                Row(Modifier.fillMaxWidth().panel(FacetShape(0.dp, 0.dp), c.s1, edge = false).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(displayName(selected), style = XdText.label, color = c.fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    XdButton(stringResource(R.string.x_home_details), { h.onOpen(selected) }, kind = XdButtonKind.GHOST, size = XdButtonSize.SM)
                    XdButton(stringResource(R.string.x_home_play), { MenuSounds.play(Sfx.LAUNCH); h.onPlay(selected) }, kind = XdButtonKind.PRIMARY,
                        size = XdButtonSize.SM, icon = XdIcons.play, enabled = !h.preparing)
                }
            }
        }
    }
}

@Composable
private fun GridBody(
    games: List<Game>, index: Int, onIndex: (Int) -> Unit, cover: (Game) -> CoverModel, selected: Game?, h: HomeHooks,
    portrait: Boolean, padKeys: (Key) -> Boolean, modifier: Modifier,
) {
    val c = Xd.colors
    val state = rememberLazyGridState()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val minCell = when {
            maxWidth >= 1100.dp -> 152.dp
            maxWidth >= 840.dp -> 140.dp
            maxWidth >= 600.dp -> 124.dp
            else -> 104.dp
        }
        Column(Modifier.fillMaxSize()) {
            LazyVerticalGrid(GridCells.Adaptive(minCell), Modifier.weight(1f).padding(horizontal = 10.dp)
                .onPreviewKeyEvent { e -> e.type == KeyEventType.KeyDown && padKeys(e.key) }, state,
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(games, key = { _, g -> g.stableId }) { i, g ->
                    val interaction = remember { MutableInteractionSource() }
                    val focused by interaction.collectIsFocusedAsState()
                    LaunchedEffect(focused) { if (focused && i != index) { MenuSounds.play(Sfx.COVER); onIndex(i) } }
                    val sel = i == index
                    val shape = FacetShape(10.dp, 12.dp)
                    Column(Modifier.clickable(interaction, null) { if (sel) h.onOpen(g) else { MenuSounds.play(Sfx.COVER); onIndex(i) } }
                        .onPreviewKeyEvent { e -> if (e.type == KeyEventType.KeyDown && (e.key == Key.ButtonA || e.key == Key.Enter || e.key == Key.DirectionCenter)) { h.onPlay(g); true } else false },
                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        GameCoverArt(g, cover(g), shape, Modifier.fillMaxWidth().aspectRatio(0.75f)
                            .then(if (sel || focused) Modifier.border(2.5.dp, c.acc, shape) else Modifier), title = false)
                        Text(displayName(g), style = XdText.tiny, color = if (sel) c.fg else c.fg2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            selected?.let { g ->
                // The chosen game in one line, with Play.
                Row(Modifier.fillMaxWidth().panel(FacetShape(0.dp, 0.dp), c.s1, edge = false).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(displayName(g), style = XdText.label, color = c.fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    XdButton(stringResource(R.string.x_home_details), { h.onOpen(g) }, kind = XdButtonKind.GHOST, size = XdButtonSize.SM)
                    XdButton(stringResource(R.string.x_home_play), { MenuSounds.play(Sfx.LAUNCH); h.onPlay(g) }, kind = XdButtonKind.PRIMARY,
                        size = XdButtonSize.SM, icon = XdIcons.play, enabled = !h.preparing)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ search

/** Search in a sheet: the field takes the keyboard here only, so a controller never gets stuck in it. */
@Composable
private fun SearchSheet(query: String, onQuery: (String) -> Unit, results: List<Game>, cover: (Game) -> CoverModel,
                        onPick: (Game) -> Unit, onDismiss: () -> Unit) {
    val c = Xd.colors
    XdSheet(onDismiss = onDismiss, title = stringResource(R.string.x_home_search), wide = true) {
        XdTextInput(query, onQuery, modifier = Modifier.fillMaxWidth(), placeholder = stringResource(R.string.x_home_search_hint), mono = false, width = 520.dp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (g in results.take(12)) {
                Row(Modifier.fillMaxWidth().clip(FacetShape(8.dp, 8.dp)).clickable { MenuSounds.play(Sfx.CONFIRM); onPick(g) }.padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameCoverArt(g, cover(g), FacetShape(5.dp, 5.dp), Modifier.width(34.dp).aspectRatio(0.75f), title = false)
                    Text(displayName(g), style = XdText.label, color = c.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
