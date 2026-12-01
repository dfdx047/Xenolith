package dev.dfd.xenolith.ui.design

import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import dev.dfd.xenolith.R
import dev.dfd.x360.look.band
import dev.dfd.x360.look.panel
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.composed

/** The app's top-level areas: the rail in touch mode, the Start menu in controller mode. */
enum class XdArea(val label: Int, val optional: Boolean = false, val hidden: Boolean = false) {
    GAMES(R.string.x_area_home),
    /** dfd.x360: Xbox Live and achievements (the groundwork; it turns on later). */
    LIVE(R.string.x_area_live, hidden = true),
    COLLECTIONS(R.string.xd_area_collections, optional = true, hidden = true),
    PROFILES(R.string.xd_area_profiles),
    CONTROLS(R.string.xd_area_controls),
    DRIVERS(R.string.xd_area_drivers),
    CONTENT(R.string.xd_area_content, optional = true),
    SETTINGS(R.string.xd_area_settings);

    val icon: ImageVector get() = when (this) {
        GAMES -> XdIcons.home
        LIVE -> XdIcons.spark
        COLLECTIONS -> XdIcons.layers
        CONTENT -> XdIcons.box
        PROFILES -> XdIcons.user
        CONTROLS -> XdIcons.gamepad
        DRIVERS -> XdIcons.chip
        SETTINGS -> XdIcons.gear
    }
}

/** Where the Start menu also leads, beyond the areas. */
enum class XdShortcut { FOLDERS, DIAGNOSTICS, ABOUT }

/** What the frame needs from navigation; the nav host provides it. */
interface XdNavigator {
    fun area(area: XdArea)
    fun shortcut(shortcut: XdShortcut)
    /** Who plays (the guide's header); null before it is known. */
    val gamertag: String? get() = null
    /** Switch between touch and controller mode from the Start menu. */
    fun toggleInputMode() {}
}

val LocalXdNavigator = staticCompositionLocalOf<XdNavigator> {
    object : XdNavigator {
        override fun area(area: XdArea) {}
        override fun shortcut(shortcut: XdShortcut) {}
    }
}

/** True when the menus swap A and B (the Nintendo layout, U04): hints show the swapped buttons. */
val LocalSwapConfirm = staticCompositionLocalOf { false }

// ---------------------------------------------------------------- B: rail, bottom bar, top bar

@Composable
fun BRail(current: XdArea?, modifier: Modifier = Modifier) {
    val c = Xd.colors
    val nav = LocalXdNavigator.current
    // dfd.x360: a band in the look (glass or solid), the emblem on top, the areas as big targets
    // (no scroll container under them, which swallowed short taps), settings at the foot.
    Row(modifier.fillMaxHeight().then(Modifier.band(c.s1.let { if (it.alpha < 1f) it else it.copy(alpha = 0.86f) }))
        .windowInsetsPadding(WindowInsets.safeDrawing.part(start = true))) {
        BoxWithConstraints(Modifier.width(78.dp).fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing.part(top = true, bottom = true))) {
            val areas = XdArea.entries.filter { !it.hidden && it != XdArea.SETTINGS }
            val itemH = ((maxHeight - 70.dp) / (areas.size + 1)).coerceIn(44.dp, 62.dp)
            Column(Modifier.fillMaxSize().padding(top = 8.dp, bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                dev.dfd.x360.brand.Emblem(c.acc, c.acc2, size = 36.dp, modifier = Modifier.padding(bottom = 8.dp))
                for (a in areas) RailItem(a, a == current, itemH) { nav.area(a) }
                Spacer(Modifier.weight(1f))
                RailItem(XdArea.SETTINGS, current == XdArea.SETTINGS, itemH) { nav.area(XdArea.SETTINGS) }
            }
        }
        VerticalDivider(thickness = 1.dp, color = c.line)
    }
}

@Composable
private fun RailItem(area: XdArea, selected: Boolean, height: Dp = 56.dp, horizontal: Boolean = false, onClick: () -> Unit) {
    val c = Xd.colors
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val mark by androidx.compose.animation.core.animateFloatAsState(if (selected) 1f else 0f,
        androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 500f), label = "mark")
    val scale by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.90f else 1f,
        androidx.compose.animation.core.spring(stiffness = 800f), label = "press")
    val tint = androidx.compose.ui.graphics.lerp(if (focused) c.fg else c.fg3, c.acc, mark)
    Box(
        Modifier.then(if (horizontal) Modifier.height(height).fillMaxWidth() else Modifier.width(78.dp).height(height))
            .clickable(source, indication = null, role = Role.Tab) {
                if (!selected) dev.dfd.x360.sound.MenuSounds.play(dev.dfd.x360.sound.Sfx.NAVIGATE)
                onClick()
            }
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        // The marker: a short accent bar on the edge that grows in when the area is chosen.
        Box(
            Modifier.align(if (horizontal) Alignment.TopCenter else Alignment.CenterStart)
                .then(if (horizontal) Modifier.width(28.dp * mark).height(3.dp) else Modifier.width(3.dp).height(26.dp * mark))
                .background(c.acc, RoundedCornerShape(2.dp))
        )
        Column(
            Modifier.graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(dev.dfd.x360.ui.FacetShape(10.dp, 8.dp))
                .background(c.acc.copy(alpha = 0.14f * mark + if (focused) 0.12f else 0f))
                .padding(horizontal = if (horizontal) 4.dp else 8.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(area.icon, null, Modifier.size(22.dp), tint = tint)
            Text(stringResource(area.label), style = XdText.railLabel, color = tint, maxLines = 1, softWrap = false,
                overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The rail laid along the bottom in portrait, without the optional areas. */
@Composable
fun BBottomBar(current: XdArea?, modifier: Modifier = Modifier) {
    val c = Xd.colors
    val nav = LocalXdNavigator.current
    // Above the navigation bar (three buttons or the gesture handle), its colour running under it.
    Column(modifier.fillMaxWidth().then(Modifier.band(c.s1.let { if (it.alpha < 1f) it else it.copy(alpha = 0.90f) }))
        .windowInsetsPadding(WindowInsets.safeDrawing.part(bottom = true, start = true, end = true))) {
        HorizontalDivider(thickness = 1.dp, color = c.line)
        Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically) {
            for (a in XdArea.entries) if (!a.optional && !a.hidden) Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                RailItem(a, a == current, 58.dp, horizontal = true) { nav.area(a) }
            }
        }
    }
}

/** The bar on top of a screen: back, a small cover or icon, title and IDs, actions. */
@Composable
fun BTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    subtitleMono: Boolean = false,
    onBack: (() -> Unit)? = null,
    lead: (@Composable () -> Unit)? = null,
    art: Any? = null,
    portrait: Boolean = false,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val c = Xd.colors
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth()) {
            if (art != null) {
                dev.dfd.x360.ui.SoftImage(art, Modifier.matchParentSize(), alpha = 0.32f, w = 64, h = 8)
            }
            Column(Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(start = 10.dp, end = 14.dp, top = 9.dp, bottom = 9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (onBack != null) XdIconButton(XdIcons.back, stringResource(R.string.xd_back), onBack)
                    if (lead != null) Box(Modifier.width(40.dp)) { lead() }
                    Column(Modifier.weight(1f)) {
                        Text(title, style = XdText.h1, color = c.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (subtitle != null) Text(
                            subtitle, style = if (subtitleMono) XdText.mono.copy(fontSize = 11.sp) else XdText.small,
                            color = c.fg3, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                    if (actions != null && !portrait) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
                }
                if (actions != null && portrait) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically, content = actions)
            }
        }
        HorizontalDivider(thickness = 1.dp, color = c.line)
    }
}

// ---------------------------------------------------------------- sections

/**
 * One section of a [XdSectionedScreen]: a line in the section list (B) or the big menu (C), and
 * the [content] shown beside it. [goTo] makes the line open another screen instead. [scroll]
 * false hands the whole space to a content that scrolls itself (a lazy list).
 */
class XdSection(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val group: String? = null,
    val badge: String? = null,
    val heading: String? = title,
    val lead: String? = null,
    val goTo: (() -> Unit)? = null,
    val play: Boolean = false,
    val scroll: Boolean = true,
    val content: (@Composable ColumnScope.() -> Unit)? = null,
)

/**
 * Round 2: in-screen jumps remember where they came from. A change of section that does not come
 * from the section list (a link such as "All settings" or "See the patches") adds a step; Back, the
 * controller's B and "‹ Back to …" over the section return to it.
 */
class XdSectionHistory internal constructor(private val stack: MutableState<List<String>>) {
    internal var onSelect: (String) -> Unit = {}
    private var last: String? = null
    private var fromList = false

    /** The section a jump came from; null when there is none to go back to. */
    val previous: String? get() = stack.value.lastOrNull()

    /** A section picked in the section list: a fresh start, nothing to go back to. */
    fun pick(id: String) {
        stack.value = emptyList()
        if (id != last) fromList = true
        onSelect(id)
    }

    fun back() {
        val target = previous ?: return
        stack.value = stack.value.dropLast(1)
        if (target != last) fromList = true
        onSelect(target)
    }

    internal fun observe(selected: String) {
        val before = last
        if (before != null && before != selected && !fromList) stack.value = (stack.value + before).takeLast(8)
        fromList = false
        last = selected
    }
}

@Composable
private fun rememberSectionHistory(selected: String, onSelect: (String) -> Unit): XdSectionHistory {
    val stack = rememberSaveable { mutableStateOf(listOf<String>()) }
    val history = remember { XdSectionHistory(stack) }
    history.onSelect = onSelect
    LaunchedEffect(selected) { history.observe(selected) }
    BackHandler(enabled = stack.value.isNotEmpty()) { history.back() }
    return history
}

/** "‹ Back to Summary" over a section reached by a link. */
@Composable
private fun BackToLink(history: XdSectionHistory, sections: List<XdSection>, modifier: Modifier = Modifier) {
    val id = history.previous ?: return
    val title = sections.firstOrNull { it.id == id }?.title ?: return
    XdLink("‹ " + stringResource(R.string.xd_back_to, title), { history.back() }, modifier.padding(bottom = 8.dp))
}

/** A button hint of the controller bar: glyphs ("A", "LB/RB", "≡"), label, and what a tap does. */
class XdHint(val buttons: String, val label: String, val onClick: (() -> Unit)? = null)

/**
 * A screen of sections, in both frames:
 * - touch (B): rail, top bar, the sections on the left (a row on top in portrait), content right;
 * - controller (C): the cover's colour behind, a big menu of the sections on the left, content
 *   right, button hints at the bottom; LB/RB move between sections, Start opens the menu.
 */
@Composable
fun XdSectionedScreen(
    title: String,
    sections: List<XdSection>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    area: XdArea? = null,
    subtitle: String? = null,
    subtitleMono: Boolean = false,
    onBack: (() -> Unit)? = null,
    lead: (@Composable () -> Unit)? = null,
    headIcon: ImageVector? = null,
    art: Any? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    hints: List<XdHint>? = null,
    overlay: (@Composable BoxScope.() -> Unit)? = null,
    /** Controller mode: pad buttons the screen handles itself (Y favourites…); true = handled. */
    onPad: ((PadButton) -> Boolean)? = null,
    /** dfd.x360: how touch mode shows the sections (the side list, cards, tabs or one page). */
    layout: XdLayout = XdLayout.SIDE,
    /** dfd.x360: shown above the cards of a [XdLayout.HUB]. */
    hubHeader: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val real = sections.filter { it.goTo == null && it.content != null }
    val hubOpen = layout == XdLayout.HUB && real.none { it.id == selected }
    val current = real.firstOrNull { it.id == selected } ?: real.firstOrNull()
    val history = rememberSectionHistory(selected, onSelect)
    val c = Xd.colors
    if (layout != XdLayout.SIDE) {
        // dfd.x360: cards, tabs or one page, the same in both frames.
        val toHub = { MenuSoundsBack(); onSelect(XD_HUB) }
        val body: @Composable (Modifier) -> Unit = { m ->
            LayoutBody(layout, sections, current, hubOpen, history, hubHeader, m)
        }
        if (Xd.controller) {
            val inPage = layout == XdLayout.HUB && !hubOpen
            BackHandler(enabled = inPage) { toHub() }
            val real2 = real
            CFrame(modifier, art, hints ?: defaultHints(sections = layout == XdLayout.TABS),
                onShoulder = if (layout == XdLayout.TABS) ({ d ->
                    val i = real2.indexOfFirst { it.id == current?.id }
                    if (real2.isNotEmpty()) history.pick(real2[(i + d + real2.size) % real2.size].id)
                }) else null,
                onPad = onPad, overlay = overlay) { _ ->
                Column(Modifier.fillMaxSize()) {
                    CHead(if (inPage) current?.title ?: title else title, if (inPage) null else subtitle, if (inPage) toHub else onBack,
                        if (inPage) null else lead, if (inPage) current?.icon else headIcon, actions = if (inPage) null else actions)
                    body(Modifier.weight(1f).fillMaxWidth())
                }
            }
            return
        }
        BoxWithConstraints(modifier.fillMaxSize().background(c.screen)) {
            val useRail = maxWidth >= 600.dp
            val splitDetail = layout == XdLayout.HUB && maxWidth >= 700.dp
            val inPage = layout == XdLayout.HUB && !hubOpen && !splitDetail
            BackHandler(enabled = inPage) { toHub() }
            val paneWidth = if (maxWidth >= 1000.dp) 300.dp else 272.dp
            val frame: @Composable (Modifier) -> Unit = { m ->
                Column(m.windowInsetsPadding(WindowInsets.safeDrawing.part(top = true, start = !useRail, end = true, bottom = useRail))) {
                    BTopBar(if (inPage) current?.title ?: title else title, subtitle = if (inPage) null else subtitle, subtitleMono = subtitleMono,
                        onBack = if (inPage) toHub else onBack, lead = if (inPage) null else lead, art = art,
                        portrait = !useRail, actions = if (inPage) null else actions)
                    if (splitDetail) {
                        HubSplitDetail(
                            sections = sections,
                            active = current ?: real.firstOrNull(),
                            history = history,
                            hubHeader = hubHeader,
                            paneWidth = paneWidth,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    } else {
                        body(Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }
            if (!useRail) Column(Modifier.fillMaxSize()) { frame(Modifier.weight(1f)); BBottomBar(area) }
            else Row(Modifier.fillMaxSize()) { BRail(area); frame(Modifier.weight(1f)) }
            overlay?.invoke(this)
        }
        return
    }
    if (Xd.controller) {
        CSectioned(title, sections, current, history, modifier, subtitle, onBack, lead, headIcon, art, actions, hints, overlay, onPad)
        return
    }
    BoxWithConstraints(modifier.fillMaxSize().background(c.screen)) {
        val useRail = maxWidth >= 600.dp
        val twoPane = maxWidth >= 700.dp
        val mainContent: @Composable (Modifier) -> Unit = { m ->
            Column(m.windowInsetsPadding(WindowInsets.safeDrawing.part(top = true, start = !useRail, end = true, bottom = useRail))) {
                BTopBar(title, subtitle = subtitle, subtitleMono = subtitleMono, onBack = onBack, lead = lead, art = art, portrait = !useRail, actions = actions)
                if (!twoPane) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (s in sections) SecNavItem(s, s.id == current?.id, history::pick, compact = true)
                    }
                    HorizontalDivider(thickness = 1.dp, color = c.line)
                    SectionSwap(current, Modifier.weight(1f)) { sec, bm -> SectionBody(sec, bm) { BackToLink(history, sections) } }
                } else {
                    Row(Modifier.weight(1f)) {
                        Column(Modifier.width(204.dp).fillMaxHeight().verticalScroll(rememberScrollState())
                            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            var lastGroup: String? = null
                            for (s in sections) {
                                if (s.group != null && s.group != lastGroup) {
                                    Text(s.group.uppercase(), style = XdText.cardHead.copy(fontSize = 10.sp), color = c.fg3,
                                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = if (lastGroup == null) 4.dp else 10.dp, bottom = 4.dp))
                                    lastGroup = s.group
                                }
                                SecNavItem(s, s.id == current?.id, history::pick, compact = false)
                            }
                        }
                        VerticalDivider(thickness = 1.dp, color = c.line)
                        SectionSwap(current, Modifier.weight(1f)) { sec, bm -> SectionBody(sec, bm) { BackToLink(history, sections) } }
                    }
                }
            }
        }
        if (!useRail) {
            Column(Modifier.fillMaxSize()) { mainContent(Modifier.weight(1f)); BBottomBar(area) }
        } else {
            Row(Modifier.fillMaxSize()) { BRail(area); mainContent(Modifier.weight(1f)) }
        }
        overlay?.invoke(this)
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SecNavItem(s: XdSection, selected: Boolean, onSelect: (String) -> Unit, compact: Boolean) {
    val c = Xd.colors
    val shape = dev.dfd.x360.ui.FacetShape(10.dp, 8.dp)
    // Round 2: a section chosen by a link scrolls the list (a row in portrait) to it.
    val inView = remember { BringIntoViewRequester() }
    LaunchedEffect(selected) { if (selected) { withFrameNanos { }; inView.bringIntoView() } }
    // dfd.x360: a taller target answered on press (the highlight moves at once, the section
    // follows), and the highlight fades in rather than jumping.
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val mark by androidx.compose.animation.core.animateFloatAsState(if (selected) 1f else 0f,
        androidx.compose.animation.core.tween(180), label = "sel")
    Row(
        Modifier.bringIntoViewRequester(inView).then(if (compact) Modifier else Modifier.fillMaxWidth()).focusRing(shape)
            .heightIn(min = if (compact) 38.dp else 42.dp)
            .graphicsLayer { val k = if (pressed) 0.97f else 1f; scaleX = k; scaleY = k }
            .clip(shape)
            .background(androidx.compose.ui.graphics.lerp(Color.Transparent, c.acc.copy(alpha = 0.16f), mark))
            .clickable(source, null, role = Role.Tab) {
                if (!selected) dev.dfd.x360.sound.MenuSounds.play(dev.dfd.x360.sound.Sfx.NAVIGATE)
                s.goTo?.invoke() ?: onSelect(s.id)
            }
            .semantics { this.selected = selected }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.width(3.dp).height(18.dp * mark).background(c.acc, RoundedCornerShape(2.dp)))
        Icon(s.icon, null, Modifier.size(18.dp), tint = androidx.compose.ui.graphics.lerp(c.fg3, c.acc, mark))
        Text(s.title, style = XdText.labelSm, color = if (selected) c.fg else c.fg2, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = if (compact) Modifier else Modifier.weight(1f))
        when {
            s.goTo != null -> Icon(XdIcons.chevR, null, Modifier.size(14.dp), tint = c.fg3)
            s.badge != null -> Text(s.badge, style = XdText.monoNum.copy(fontSize = 10.5.sp), color = c.acc)
        }
    }
}

/** dfd.x360: a section's content comes in with a short fade and rise instead of a cut. */
@Composable
private fun SectionSwap(section: XdSection?, modifier: Modifier, body: @Composable (XdSection?, Modifier) -> Unit) {
    androidx.compose.animation.AnimatedContent(section, modifier, label = "section", contentKey = { it?.id },
        transitionSpec = {
            (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 40)) +
                androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(260)) { it / 24 }) togetherWith
                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90))
        }) { s -> body(s, Modifier.fillMaxSize()) }
}

@Composable
private fun SectionBody(section: XdSection?, modifier: Modifier, heading: Boolean = true, top: @Composable () -> Unit = {}) {
    val c = Xd.colors
    if (section == null) { Box(modifier); return }
    val head: @Composable ColumnScope.() -> Unit = {
        top()
        if (heading && section.heading != null) Text(section.heading, style = XdText.h2, color = c.fg, modifier = Modifier.padding(bottom = 10.dp))
        if (section.lead != null) Text(section.lead, style = XdText.bodySm, color = c.fg3, modifier = Modifier.readable().padding(bottom = 12.dp))
    }
    if (section.scroll) {
        val scroll = rememberSaveable(section.id, saver = androidx.compose.foundation.ScrollState.Saver) { androidx.compose.foundation.ScrollState(0) }
        Column(modifier.fillMaxHeight().verticalScroll(scroll).padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 26.dp)) {
            head()
            section.content?.invoke(this)
        }
    } else {
        Column(modifier.fillMaxHeight().padding(start = 16.dp, end = 16.dp, top = 14.dp)) {
            head()
            section.content?.invoke(this)
        }
    }
}

/** A screen without sections, in both frames. */
@Composable
fun XdSingleScreen(
    title: String,
    modifier: Modifier = Modifier,
    area: XdArea? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    headIcon: ImageVector = XdIcons.gear,
    actions: (@Composable RowScope.() -> Unit)? = null,
    hints: List<XdHint>? = null,
    scroll: Boolean = true,
    overlay: (@Composable BoxScope.() -> Unit)? = null,
    /** Controller mode: pad buttons the screen handles itself; true = handled. */
    onPad: ((PadButton) -> Boolean)? = null,
    /** False for a modal flow (the folder browser): no rail or bottom bar to wander off mid-way. */
    showNav: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Xd.colors
    if (Xd.controller) {
        CFrame(modifier, art = null, hints = hints ?: defaultHints(sections = false, showMenu = showNav), onPad = onPad, overlay = overlay, allowGuide = showNav) { _ ->
            Column(Modifier.fillMaxSize()) {
                CHead(title, subtitle, onBack, lead = null, headIcon = headIcon, actions = actions)
                val body = Modifier.weight(1f).fillMaxWidth()
                if (scroll) Column(body.verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 18.dp), content = content)
                else Column(body.padding(start = 22.dp, end = 22.dp, top = 8.dp), content = content)
            }
        }
        return
    }
    BoxWithConstraints(modifier.fillMaxSize().background(c.screen)) {
        val useRail = maxWidth >= 600.dp
        val body: @Composable (Modifier) -> Unit = { m ->
            Column(m.windowInsetsPadding(WindowInsets.safeDrawing.part(top = true, start = !useRail && showNav, end = true, bottom = useRail && showNav))) {
                BTopBar(title, subtitle = subtitle, onBack = onBack, portrait = !useRail, actions = actions)
                val inner = Modifier.weight(1f).fillMaxWidth()
                if (scroll) Column(inner.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp), content = content)
                else Column(inner.padding(start = 16.dp, end = 16.dp, top = 14.dp), content = content)
            }
        }
        when {
            !showNav -> body(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.part(bottom = true, start = true)))
            !useRail -> Column(Modifier.fillMaxSize()) { body(Modifier.weight(1f)); BBottomBar(area) }
            else -> Row(Modifier.fillMaxSize()) { BRail(area); body(Modifier.weight(1f)) }
        }
        overlay?.invoke(this)
    }
}

// ---------------------------------------------------------------- C: controller frame

/** The deep cover colour, the blurred art and the top/bottom shades behind controller screens. */
@Composable
fun CBackground(art: Any?, modifier: Modifier = Modifier) {
    val c = Xd.colors
    // dfd.x360: the app's wallpaper shows through the screen veil; the cover tints it.
    Box(modifier.fillMaxSize().background(c.screen)) {
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(c.dyn.copy(alpha = if (c.light) 0.30f else 0.55f), Color.Transparent), radius = 1400f)))
        if (art != null) dev.dfd.x360.ui.SoftImage(art, Modifier.fillMaxSize(), alpha = if (c.light) 0.25f else 0.40f, w = 32, h = 18)
        val shade = if (c.light) Color.White else Color.Black
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to shade.copy(alpha = 0.36f), 0.26f to Color.Transparent, 0.58f to Color.Transparent, 1f to shade.copy(alpha = 0.66f))))
    }
}

/** Default hints of a controller screen. */
@Composable
fun defaultHints(sections: Boolean, onMenu: (() -> Unit)? = null, showMenu: Boolean = true): List<XdHint> {
    val swap = LocalSwapConfirm.current
    val list = mutableListOf(
        XdHint(if (swap) "B" else "A", stringResource(R.string.xd_hint_select)),
        XdHint(if (swap) "A" else "B", stringResource(R.string.xd_hint_back)),
    )
    if (sections) list += XdHint("LB/RB", stringResource(R.string.xd_hint_sections))
    list += XdHint("LT/RT", stringResource(R.string.xd_hint_page))
    if (showMenu) list += XdHint("≡", stringResource(R.string.xd_hint_menu), onMenu)
    return list
}

/** Rows LT/RT move the focus by: about a screen of list rows. */
private const val PAGE_STEPS = 6

/** The hints bar along the bottom of controller screens. */
@Composable
fun CHints(hints: List<XdHint>, modifier: Modifier = Modifier, trailing: String? = null, scrim: Boolean = true) {
    val c = Xd.colors
    Row(
        modifier.fillMaxWidth().height(42.dp)
            // [scrim] false: inside a panel, which has its own background and padding.
            .then(if (scrim) Modifier.background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))) else Modifier)
            .horizontalScroll(rememberScrollState()).padding(horizontal = if (scrim) 20.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        for (h in hints) {
            Row(
                Modifier.clip(RoundedCornerShape(8.dp)).then(if (h.onClick != null) Modifier.clickable(onClick = h.onClick) else Modifier),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                for (b in h.buttons.split('/')) ButtonGlyph(b)
                Text(h.label, style = XdText.labelSm.copy(fontSize = 12.5.sp), color = c.fg2, maxLines = 1)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.weight(1f))
            Text(trailing, style = XdText.small, color = c.fg3, maxLines = 1)
        }
    }
}

/** A controller button as on the pad: A green, B red, X blue, Y yellow; shoulders and menus grey. */
@Composable
fun ButtonGlyph(button: String, size: Dp = 22.dp) {
    val (bg, fg) = when (button) {
        "A" -> Color(0xFF3F9E1B) to Color.White
        "B" -> Color(0xFFD8352A) to Color.White
        "X" -> Color(0xFF1D7FD1) to Color.White
        "Y" -> Color(0xFFE0B015) to Color(0xFF1D1600)
        else -> Color.White.copy(alpha = 0.2f) to Color.White
    }
    val round = button.length == 1 && button[0].isLetter()
    Box(
        Modifier.heightIn(min = size).widthIn(min = size).clip(if (round) CircleShape else RoundedCornerShape(6.dp)).background(bg)
            .padding(horizontal = if (round) 0.dp else 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(button, style = XdText.tiny.copy(fontWeight = FontWeight.ExtraBold, fontSize = if (round) 11.sp else 10.sp), color = fg, maxLines = 1)
    }
}

/** Head of a controller screen: back, a cover or icon, title and subtitle, actions. */
@Composable
fun CHead(
    title: String,
    subtitle: String?,
    onBack: (() -> Unit)?,
    lead: (@Composable () -> Unit)?,
    headIcon: ImageVector?,
    modifier: Modifier = Modifier,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val c = Xd.colors
    Row(modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        if (onBack != null) XdIconButton(XdIcons.back, stringResource(R.string.xd_back), onBack)
        when {
            lead != null -> Box(Modifier.width(44.dp)) { lead() }
            headIcon != null -> Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.s2), contentAlignment = Alignment.Center) {
                Icon(headIcon, null, Modifier.size(22.dp), tint = c.acc)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = XdText.h1.copy(fontSize = 19.sp), color = c.fg, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = XdText.small, color = c.fg3, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (actions != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/**
 * The controller frame: background, [content], hints, the Start menu (guide) and the pad keys:
 * Start toggles the guide, LB/RB call [onShoulder] (-1/+1).
 */
@Composable
fun CFrame(
    modifier: Modifier = Modifier,
    art: Any?,
    hints: List<XdHint>,
    onShoulder: ((Int) -> Unit)? = null,
    onPad: ((PadButton) -> Boolean)? = null,
    overlay: (@Composable BoxScope.() -> Unit)? = null,
    allowGuide: Boolean = true,
    content: @Composable BoxScope.(openGuide: () -> Unit) -> Unit,
) {
    var guide by remember { mutableStateOf(false) }
    val openGuide = { if (allowGuide) guide = true }
    val withMenu = if (allowGuide) {
        hints.map { if (it.buttons == "≡" && it.onClick == null) XdHint(it.buttons, it.label, openGuide) else it }
    } else {
        hints.filterNot { it.buttons == "≡" && it.onClick == null }
    }
    val focus = LocalFocusManager.current
    BoxWithConstraints(
        modifier.fillMaxSize()
            .onPreviewKeyEvent { e ->
                when (val b = padButtonOf(e)) {
                    null -> false
                    else -> when {
                        onPad?.invoke(b) == true -> true
                        b == PadButton.START && allowGuide -> { guide = !guide; true }
                        b == PadButton.LB && onShoulder != null -> { onShoulder(-1); true }
                        b == PadButton.RB && onShoulder != null -> { onShoulder(1); true }
                        // Round 2: LT/RT go a page up or down, several rows at once (the list follows).
                        b == PadButton.LT -> { repeat(PAGE_STEPS) { focus.moveFocus(FocusDirection.Up) }; true }
                        b == PadButton.RT -> { repeat(PAGE_STEPS) { focus.moveFocus(FocusDirection.Down) }; true }
                        else -> false
                    }
                }
            },
    ) {
        CBackground(art)
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.part(top = true, end = true, start = true))) {
            Box(Modifier.weight(1f).fillMaxWidth()) { content(openGuide) }
            CHints(withMenu)
        }
        overlay?.invoke(this)
    }
    if (guide && allowGuide) CGuide(onDismiss = { guide = false })
}

@Composable
private fun CSectioned(
    title: String,
    sections: List<XdSection>,
    current: XdSection?,
    history: XdSectionHistory,
    modifier: Modifier,
    subtitle: String?,
    onBack: (() -> Unit)?,
    lead: (@Composable () -> Unit)?,
    headIcon: ImageVector?,
    art: Any?,
    actions: (@Composable RowScope.() -> Unit)?,
    hints: List<XdHint>?,
    overlay: (@Composable BoxScope.() -> Unit)?,
    onPad: ((PadButton) -> Boolean)?,
) {
    val c = Xd.colors
    val onSelect: (String) -> Unit = history::pick
    val real = sections.filter { it.goTo == null && it.content != null }
    val shoulder: (Int) -> Unit = { d ->
        val i = real.indexOfFirst { it.id == current?.id }
        if (real.isNotEmpty()) onSelect(real[(i + d + real.size) % real.size].id)
    }
    val requesters = remember(sections.map { it.id }) { sections.associate { it.id to FocusRequester() } }
    CFrame(modifier, art, hints ?: defaultHints(sections = true), onShoulder = { d ->
        shoulder(d)
    }, onPad = onPad, overlay = overlay) { _ ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val portrait = maxHeight > maxWidth
            val menuItem: @Composable (XdSection) -> Unit = { s -> CMenuItem(s, s.id == current?.id, onSelect, requesters.getValue(s.id), portrait) }
            if (portrait) {
                Column(Modifier.fillMaxSize()) {
                    CHead(title, subtitle, onBack, lead, headIcon, actions = actions)
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)) { for (s in sections) menuItem(s) }
                    SectionSwap(current, Modifier.weight(1f)) { sec, m -> CPanel(sec, m, portrait = true) { BackToLink(history, sections) } }
                }
            } else {
                Row(Modifier.fillMaxSize()) {
                    Column(Modifier.width(276.dp).fillMaxHeight()) {
                        CHead(title, subtitle, onBack, lead, headIcon)
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 10.dp, top = 2.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            var lastGroup: String? = null
                            for (s in sections) {
                                if (s.group != null && s.group != lastGroup) {
                                    Text(s.group.uppercase(), style = XdText.cardHead.copy(fontSize = 10.sp), color = c.fg3,
                                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 2.dp))
                                    lastGroup = s.group
                                }
                                menuItem(s)
                            }
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        if (actions != null) Row(Modifier.fillMaxWidth().padding(top = 12.dp, end = 22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically, content = actions)
                        SectionSwap(current, Modifier.weight(1f)) { sec, m -> CPanel(sec, m, portrait = false) { BackToLink(history, sections) } }
                    }
                }
            }
        }
    }
    // The section's menu line takes the focus, so the pad works at once (A, LB/RB, Start).
    LaunchedEffect(current?.id) { current?.id?.let { runCatching { requesters[it]?.requestFocus() } } }
}

@Composable
private fun CMenuItem(s: XdSection, selected: Boolean, onSelect: (String) -> Unit, requester: FocusRequester, portrait: Boolean) {
    val c = Xd.colors
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .then(if (portrait) Modifier else Modifier.fillMaxWidth())
            .focusRequester(requester)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused && s.goTo == null && !selected) onSelect(s.id)
            }
            .scale(animateFloatAsState(if (focused) 1.02f else 1f, label = "s").value)
            .heightIn(min = if (portrait) 38.dp else 42.dp)
            .clip(shape)
            .background(androidx.compose.animation.animateColorAsState(when { focused -> c.acc; selected -> c.fg.copy(alpha = 0.11f); else -> Color.Transparent },
                androidx.compose.animation.core.tween(150), label = "bg").value)
            .clickable(role = Role.Tab) { s.goTo?.invoke() ?: onSelect(s.id) }
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val fg = when { focused -> c.onAcc; selected -> c.fg; else -> c.fg2 }
        Icon(s.icon, null, Modifier.size(19.dp), tint = when { focused -> c.onAcc; selected || s.play -> c.acc; else -> c.fg3 })
        Text(s.title, style = XdText.label.copy(fontSize = if (portrait) 13.5.sp else 14.5.sp), color = fg, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = if (portrait) Modifier else Modifier.weight(1f))
        when {
            s.goTo != null -> Icon(XdIcons.chevR, null, Modifier.size(14.dp), tint = if (focused) c.onAcc else c.fg3)
            s.badge != null -> Text(s.badge, style = XdText.monoNum, color = if (focused) c.onAcc else c.acc)
        }
    }
}

@Composable
private fun CPanel(section: XdSection?, modifier: Modifier, portrait: Boolean, top: @Composable () -> Unit = {}) {
    val c = Xd.colors
    if (section == null) { Box(modifier); return }
    val pad = if (portrait) Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 18.dp)
    else Modifier.padding(start = 10.dp, end = 22.dp, top = 16.dp, bottom = 18.dp)
    val head: @Composable ColumnScope.() -> Unit = {
        top()
        if (section.heading != null) Text(section.heading, style = XdText.h2c, color = c.fg, modifier = Modifier.padding(bottom = 12.dp))
        if (section.lead != null) Text(section.lead, style = XdText.bodySm, color = c.fg3, modifier = Modifier.readable().padding(bottom = 12.dp))
    }
    if (section.scroll) {
        val scroll = rememberSaveable(section.id, saver = androidx.compose.foundation.ScrollState.Saver) { androidx.compose.foundation.ScrollState(0) }
        Column(modifier.fillMaxSize().verticalScroll(scroll).then(pad)) { head(); section.content?.invoke(this) }
    } else Column(modifier.fillMaxSize().then(pad)) { head(); section.content?.invoke(this) }
}

/** The Start menu of controller mode: who plays, the areas, and switching to touch mode. */
@Composable
fun CGuide(onDismiss: () -> Unit) {
    val nav = LocalXdNavigator.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        XdDialogEdgeToEdge()
        val c = Xd.colors
        val first = remember { FocusRequester() }
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.58f))
                .tapOnly(onDismiss)
                .onPreviewKeyEvent { e -> if (padButtonOf(e) == PadButton.START) { onDismiss(); true } else false },
        ) {
            Column(
                Modifier.fillMaxHeight().widthIn(max = 320.dp).fillMaxWidth(0.86f)
                    .background(c.s1)
                    .tapOnly {}
                    .windowInsetsPadding(WindowInsets.safeDrawing.part(top = true, start = true, bottom = true))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(c.s3), contentAlignment = Alignment.Center) {
                        Icon(XdIcons.user, null, Modifier.size(22.dp), tint = c.fg2)
                    }
                    Column {
                        Text(nav.gamertag ?: stringResource(R.string.xd_guide_no_profile), style = XdText.h1.copy(fontSize = 19.sp), color = c.fg)
                        Text(stringResource(R.string.xd_guide_active), style = XdText.small, color = c.fg3)
                    }
                }
                val items = buildList {
                    add(Triple(XdIcons.grid, R.string.xd_guide_library) { nav.area(XdArea.GAMES) })
                    if (dev.dfd.xenolith.core.AllFilesAccess.isSupported) {
                        add(Triple(XdIcons.folder, R.string.lib_menu_folders) { nav.shortcut(XdShortcut.FOLDERS) })
                    }
                    add(Triple(XdIcons.box, R.string.xd_area_content) { nav.area(XdArea.CONTENT) })
                    add(Triple(XdIcons.user, R.string.xd_area_profiles) { nav.area(XdArea.PROFILES) })
                    add(Triple(XdIcons.gamepad, R.string.xd_area_controls) { nav.area(XdArea.CONTROLS) })
                    add(Triple(XdIcons.chip, R.string.xd_area_drivers) { nav.area(XdArea.DRIVERS) })
                    add(Triple(XdIcons.gear, R.string.xd_guide_settings) { nav.area(XdArea.SETTINGS) })
                    add(Triple(XdIcons.bug, R.string.xd_guide_diagnostics) { nav.shortcut(XdShortcut.DIAGNOSTICS) })
                    add(Triple(XdIcons.info, R.string.xd_guide_about) { nav.shortcut(XdShortcut.ABOUT) })
                }
                items.forEachIndexed { i, (icon, label, go) ->
                    GuideItem(icon, stringResource(label), if (i == 0) Modifier.focusRequester(first) else Modifier) { onDismiss(); go() }
                }
                Spacer(Modifier.height(12.dp))
                GuideItem(XdIcons.hand, stringResource(R.string.xd_guide_use_touch)) { onDismiss(); nav.toggleInputMode() }
            }
        }
        LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    }
}

@Composable
private fun GuideItem(icon: ImageVector, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Xd.colors
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.scale(if (focused) 1.02f else 1f).heightIn(min = 42.dp).clip(shape)
            .background(if (focused) c.acc else Color.Transparent).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, null, Modifier.size(19.dp), tint = if (focused) c.onAcc else c.fg3)
        Text(text, style = XdText.label.copy(fontSize = 14.5.sp), color = if (focused) c.onAcc else c.fg2)
    }
}

/** Insets helper: only the given sides of these insets. */
fun WindowInsets.part(top: Boolean = false, bottom: Boolean = false, start: Boolean = false, end: Boolean = false): WindowInsets {
    var acc: WindowInsetsSides? = null
    fun add(s: WindowInsetsSides) { acc = acc?.plus(s) ?: s }
    if (top) add(WindowInsetsSides.Top)
    if (bottom) add(WindowInsetsSides.Bottom)
    if (start) add(WindowInsetsSides.Start)
    if (end) add(WindowInsetsSides.End)
    return acc?.let { this.only(it) } ?: WindowInsets(0, 0, 0, 0)
}

/** Provides [navigator] and the A/B swap to the frames below. */
@Composable
fun ProvideXdNavigation(navigator: XdNavigator, swapConfirm: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalXdNavigator provides navigator, LocalSwapConfirm provides swapConfirm, content = content)
}


// ---------------------------------------------------------------- dfd.x360: simpler layouts

/** How a sectioned screen shows its sections in touch mode. */
enum class XdLayout {
    /** The list of sections on the left, the chosen one on the right. */
    SIDE,
    /** A page of cards, one under the other; a card opens its section full width ([XD_HUB] = the cards). */
    HUB,
    /** A row of tabs on top. */
    TABS,
    /** Every section on one page, one after the other. */
    STACK,
}

/** The "section" id of a [XdLayout.HUB] screen's page of cards. */
const val XD_HUB = "hub"


private fun MenuSoundsBack() = dev.dfd.x360.sound.MenuSounds.play(dev.dfd.x360.sound.Sfx.BACK)

/** The body of a sectioned screen in the simpler layouts (both frames). */
@Composable
private fun LayoutBody(
    layout: XdLayout,
    sections: List<XdSection>,
    current: XdSection?,
    hubOpen: Boolean,
    history: XdSectionHistory,
    hubHeader: (@Composable ColumnScope.() -> Unit)?,
    modifier: Modifier,
) {
    val c = Xd.colors
    var lastOpened by rememberSaveable { mutableStateOf<String?>(null) }
    when (layout) {
        XdLayout.TABS -> Column(modifier) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (s in sections) SecNavItem(s, s.id == current?.id, history::pick, compact = true)
            }
            HorizontalDivider(thickness = 1.dp, color = c.line)
            SectionSwap(current, Modifier.weight(1f)) { sec, m -> SectionBody(sec, m, heading = false) }
        }
        XdLayout.HUB -> androidx.compose.animation.AnimatedContent(hubOpen, modifier, label = "hub",
            transitionSpec = {
                (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) +
                    androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(260)) { if (targetState) -it / 12 else it / 12 }) togetherWith
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90))
            }) { hub ->
            if (hub) HubCards(sections, { id -> lastOpened = id; history.pick(id) }, Modifier.fillMaxSize(), hubHeader, lastOpened)
            else SectionSwap(current, Modifier.fillMaxSize()) { sec, m -> SectionBody(sec, m, heading = false) { BackToLink(history, sections) } }
        }
        else -> StackBody(sections, modifier)
    }
}

@Composable
private fun HubSplitDetail(
    sections: List<XdSection>,
    active: XdSection?,
    history: XdSectionHistory,
    hubHeader: (@Composable ColumnScope.() -> Unit)?,
    paneWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val c = Xd.colors
    val requesters = remember(sections.map { it.id }) { sections.associate { it.id to FocusRequester() } }
    Row(modifier) {
        Column(
            Modifier.width(paneWidth).fillMaxHeight().verticalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            hubHeader?.let { h -> Column(Modifier.padding(bottom = 8.dp)) { h() } }
            var lastGroup: String? = null
            for ((order, s) in sections.withIndex()) {
                if (s.group != null && s.group != lastGroup) {
                    Text(s.group.uppercase(), style = XdText.cardHead.copy(fontSize = 10.5.sp), color = c.fg3,
                        modifier = Modifier.padding(start = 4.dp, top = if (lastGroup == null) 0.dp else 10.dp, bottom = 2.dp))
                    lastGroup = s.group
                }
                HubCard(
                    s,
                    selected = s.id == active?.id,
                    expanded = false,
                    requester = requesters.getValue(s.id),
                    onFocus = {},
                    onHold = {},
                    onClick = { dev.dfd.x360.sound.MenuSounds.play(dev.dfd.x360.sound.Sfx.OPEN); s.goTo?.invoke() ?: history.pick(s.id) },
                    modifier = remember(order) { Modifier.riseIn(order) },
                )
            }
        }
        VerticalDivider(thickness = 1.dp, color = c.line)
        SectionSwap(active, Modifier.weight(1f).fillMaxHeight()) { sec, m ->
            SectionBody(sec, m, heading = true) { BackToLink(history, sections) }
        }
    }
}

/**
 * The cards of a hub, one under the other (the basics first). The card the controller is on, or
 * the one held down by a finger, explains itself: in a panel beside the cards on a wide screen,
 * under the card on a narrow one. A press opens it.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HubCards(sections: List<XdSection>, onPick: (String) -> Unit, modifier: Modifier,
                     header: (@Composable ColumnScope.() -> Unit)?, focusId: String?) {
    val c = Xd.colors
    val controller = Xd.controller
    val first = sections.firstOrNull()?.id
    var info by remember { mutableStateOf(if (controller) focusId ?: first else null) }
    val requesters = remember(sections.map { it.id }) { sections.associate { it.id to FocusRequester() } }
    if (controller) LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { requesters[focusId ?: first]?.requestFocus() }
    }
    val open: (XdSection) -> Unit = { s -> dev.dfd.x360.sound.MenuSounds.play(dev.dfd.x360.sound.Sfx.OPEN); s.goTo?.invoke() ?: onPick(s.id) }
    BoxWithConstraints(modifier) {
        val wide = maxWidth >= 700.dp
        val cards: @Composable ColumnScope.() -> Unit = {
            var lastGroup: String? = null
            for ((order, s) in sections.withIndex()) {
                if (s.group != null && s.group != lastGroup) {
                    Text(s.group.uppercase(), style = XdText.cardHead.copy(fontSize = 10.5.sp), color = c.fg3,
                        modifier = Modifier.padding(start = 4.dp, top = if (lastGroup == null) 0.dp else 12.dp, bottom = 2.dp))
                    lastGroup = s.group
                }
                HubCard(s, selected = info == s.id, expanded = (!wide || header != null) && info == s.id, requester = requesters.getValue(s.id),
                    onFocus = { info = s.id }, onHold = { info = if (info == s.id && !controller) null else s.id }, onClick = { open(s) },
                    // Remembered: a new composed modifier each time would keep every card from skipping.
                    modifier = remember(order) { Modifier.riseIn(order) })
            }
        }
        val pad = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 26.dp)
        when {
            !wide -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).then(pad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                header?.let { h -> Column(Modifier.padding(bottom = 10.dp)) { h() } }
                cards()
            }
            header == null -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(Modifier.weight(0.56f).fillMaxHeight().verticalScroll(rememberScrollState()).then(pad), verticalArrangement = Arrangement.spacedBy(8.dp)) { cards() }
                HubInfo(sections.firstOrNull { it.id == info }, Modifier.weight(0.44f).padding(top = 12.dp, end = 16.dp, bottom = 16.dp))
            }
            else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).then(pad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.padding(bottom = 10.dp)) { header() }
                cards()
            }
        }
    }
}

/** What the chosen card holds, beside the cards. */
@Composable
private fun HubInfo(s: XdSection?, modifier: Modifier) {
    val c = Xd.colors
    androidx.compose.animation.AnimatedContent(s, modifier, label = "info", contentKey = { it?.id },
        transitionSpec = {
            (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)) +
                androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(220)) { it / 16 }) togetherWith
                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(80))
        }) { sec ->
        val shape = dev.dfd.x360.ui.FacetShape(16.dp, 18.dp)
        Column(Modifier.fillMaxWidth().panel(shape, c.s1).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (sec == null) {
                dev.dfd.x360.brand.Emblem(c.acc, c.acc2, size = 46.dp, glow = 0.4f)
                Text(stringResource(R.string.x_hub_hold), style = XdText.bodySm, color = c.fg3)
            } else {
                Box(Modifier.size(54.dp).background(c.acc.copy(alpha = 0.16f), dev.dfd.x360.ui.FacetShape(12.dp, 12.dp)), contentAlignment = Alignment.Center) {
                    Icon(sec.icon, null, Modifier.size(28.dp), tint = c.acc)
                }
                Text(sec.title, style = XdText.h2, color = c.fg)
                sec.lead?.let { Text(it, style = XdText.bodySm, color = c.fg2) }
                Text(stringResource(if (Xd.controller) R.string.x_hub_open_pad else R.string.x_hub_open_touch), style = XdText.small, color = c.acc,
                    modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HubCard(s: XdSection, selected: Boolean, expanded: Boolean, requester: FocusRequester,
                    onFocus: () -> Unit, onHold: () -> Unit, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Xd.colors
    val shape = dev.dfd.x360.ui.FacetShape(14.dp, 14.dp)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val mark by androidx.compose.animation.core.animateFloatAsState(if (selected) 1f else 0f, androidx.compose.animation.core.tween(160), label = "m")
    Row(
        modifier.fillMaxWidth().focusRequester(requester)
            .onFocusChanged { if (it.isFocused) { onFocus(); dev.dfd.x360.sound.MenuSounds.play(dev.dfd.x360.sound.Sfx.NAVIGATE) } }
            .focusRing(shape)
            .graphicsLayer { val k = if (pressed) 0.985f else 1f; scaleX = k; scaleY = k }
            .panel(shape, androidx.compose.ui.graphics.lerp(c.s1, c.acc.copy(alpha = 0.18f).compositeOver(c.solid(c.s1)), mark))
            .border(1.5.dp, c.acc.copy(alpha = 0.9f * mark), shape)
            .combinedClickable(source, null, role = Role.Button, onClick = onClick,
                onLongClick = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onHold() })
            .heightIn(min = 66.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(46.dp).background(c.acc.copy(alpha = 0.14f + 0.1f * mark), dev.dfd.x360.ui.FacetShape(10.dp, 10.dp)),
            contentAlignment = Alignment.Center) {
            Icon(s.icon, null, Modifier.size(24.dp), tint = c.acc)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(s.title, style = XdText.label, color = c.fg, maxLines = 2, overflow = TextOverflow.Ellipsis)
            androidx.compose.animation.AnimatedVisibility(expanded && s.lead != null) {
                Text(s.lead.orEmpty(), style = XdText.small, color = c.fg3)
            }
        }
        if (s.badge != null) Text(s.badge, style = XdText.monoNum.copy(fontSize = 11.sp), color = c.acc)
        Icon(XdIcons.chevR, null, Modifier.size(16.dp), tint = c.fg3)
    }
}

@Composable
private fun HubRow(s: XdSection, onClick: () -> Unit) {
    val c = Xd.colors
    val shape = dev.dfd.x360.ui.FacetShape(14.dp, 14.dp)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Row(
        Modifier.fillMaxWidth().focusRing(shape)
            .panel(shape, c.s1)
            .graphicsLayer { val k = if (pressed) 0.985f else 1f; scaleX = k; scaleY = k }
            .clickable(source, null, role = Role.Button) { dev.dfd.x360.sound.MenuSounds.play(dev.dfd.x360.sound.Sfx.OPEN); onClick() }
            .heightIn(min = 64.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(42.dp).background(c.acc.copy(alpha = 0.14f), dev.dfd.x360.ui.FacetShape(10.dp, 10.dp)), contentAlignment = Alignment.Center) {
            Icon(s.icon, null, Modifier.size(22.dp), tint = c.acc)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(s.title, style = XdText.label, color = c.fg, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (s.lead != null) Text(s.lead, style = XdText.small, color = c.fg3, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (s.badge != null) Text(s.badge, style = XdText.monoNum.copy(fontSize = 11.sp), color = c.acc)
        Icon(XdIcons.chevR, null, Modifier.size(16.dp), tint = c.fg3)
    }
}

/**
 * Every section on one page: its title, a line on what it is for, then its content. Lazy, so
 * opening the page composes only what is on screen (a long page took 80 ms in one frame).
 */
@Composable
private fun StackBody(sections: List<XdSection>, modifier: Modifier) {
    val c = Xd.colors
    val links = sections.filter { it.goTo != null }
    val bodies = sections.filter { it.goTo == null && it.content != null }
    androidx.compose.foundation.lazy.LazyColumn(modifier,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (s in bodies) {
            item(key = "h:" + s.id) {
                Column(Modifier.padding(top = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(s.icon, null, Modifier.size(20.dp), tint = c.acc)
                        Text(s.heading ?: s.title, style = XdText.h2, color = c.fg)
                    }
                    if (s.lead != null) Text(s.lead, style = XdText.small, color = c.fg3, modifier = Modifier.readable().padding(top = 4.dp))
                }
            }
            item(key = "b:" + s.id) { Column { s.content?.invoke(this) } }
        }
        if (links.isNotEmpty()) item(key = "links") {
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (s in links) HubRow(s) { s.goTo?.invoke() }
            }
        }
    }
}

/**
 * The [order]-th item of a list rising into place when it first appears: a short fade and lift,
 * each item a beat after the one above. Only the layer moves (nothing is laid out again).
 */
fun Modifier.riseIn(order: Int): Modifier = composed {
    val progress = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, androidx.compose.animation.core.tween(320, delayMillis = (order.coerceAtMost(10) * 35),
            easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }
    graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * 22.dp.toPx()
    }
}
