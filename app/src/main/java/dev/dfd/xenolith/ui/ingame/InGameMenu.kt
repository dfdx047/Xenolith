@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package dev.dfd.xenolith.ui.ingame

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import dev.dfd.x360.look.LocalGlass
import dev.dfd.x360.look.band
import dev.dfd.x360.look.panel
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dev.dfd.xenolith.R
import dev.dfd.xenolith.core.SessionLogs
import dev.dfd.xenolith.ui.design.ButtonGlyph
import dev.dfd.xenolith.ui.design.CHints
import dev.dfd.xenolith.ui.design.LocalSwapConfirm
import dev.dfd.xenolith.ui.design.Xd
import dev.dfd.xenolith.ui.design.XdButton
import dev.dfd.xenolith.ui.design.XdButtonKind
import dev.dfd.xenolith.ui.design.XdHint
import dev.dfd.xenolith.ui.design.XdIconButton
import dev.dfd.xenolith.ui.design.XdIcons
import dev.dfd.xenolith.ui.design.XdStepper
import dev.dfd.xenolith.ui.design.XdSwitch
import dev.dfd.xenolith.ui.design.XdText
import dev.dfd.xenolith.ui.design.part
import dev.dfd.xenolith.ui.panel.GuestPanelOption

/**
 * Round 2: the way into the menu without a button over the game. A strip along the left edge that a
 * drag inward opens; Back (the edge gesture or the button) and the controller's Guide open it too.
 */
@Composable
fun InGameMenuEdge(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.menu_open)
    Box(
        modifier.width(22.dp).fillMaxHeight()
            .semantics { contentDescription = description; role = Role.Button }
            .pointerInput(onOpen) {
                var dragged = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onHorizontalDrag = { change, amount ->
                        dragged += amount
                        if (dragged > 48.dp.toPx()) {
                            onOpen()
                            dragged = Float.NEGATIVE_INFINITY
                        }
                        change.consume()
                    },
                    onDragEnd = { dragged = 0f },
                )
            },
    )
}

/** One figure of the menu's status line: "30 FPS", "p99 34 ms", "41 °C"… ([value] in bold). */
data class MenuStat(val value: String, val unit: String? = null, val label: String? = null)

/**
 * What a row of the menu shows. The host builds one per row from its own state (screen tests build
 * them by hand); the row's kind ([InGameAction.kind]) says which fields it reads.
 */
data class MenuValue(
    /** CYCLE and INFO: the value; TOGGLE and BUTTON: a line under the title; SLIDER: the value as read. */
    val text: String? = null,
    /** CHOICE and MULTI: the choices. */
    val options: List<String> = emptyList(),
    /** CHOICE: the chosen one; -1 when none of them is (a value set elsewhere). */
    val selected: Int = -1,
    /** MULTI: the chips that are on. */
    val checked: Set<Int> = emptySet(),
    /** TOGGLE. */
    val on: Boolean = false,
    /** SLIDER: where it sits (0..1), and the stops between the ends (0 = any value). */
    val fraction: Float = 0f,
    val steps: Int = 0,
    val enabled: Boolean = true,
    /** The value is this game's own (its config or its own preference), not the global one. */
    val own: Boolean = false,
    /** A line under the row: why it is off, what it needs, when it applies. */
    val note: String? = null,
)

/** The menu's head, the value of every row, and the session's changes. */
data class InGameMenuModel(
    val values: Map<InGameAction, MenuValue> = emptyMap(),
    val gameName: String? = null,
    val art: Any? = null,
    val paused: Boolean = false,
    val status: List<MenuStat> = emptyList(),
    /** Lines under a category's rows (frame generation notes, phone controllers, the build). */
    val notes: Map<InGamePage, List<String>> = emptyMap(),
    val logSessions: List<SessionLogs.Session> = emptyList(),
    /** Round 2: settings this session changed and kept for the game (the "Kept for…" line). */
    val savedChanges: Int = 0,
    /** Round 2: the HUD as it is set now, drawn at the top of the HUD category (the HUD itself hides under the menu). */
    val hudPreview: HudPreview? = null,
)

/** The HUD's settings for the menu's preview: what it shows, how, and its size. */
data class HudPreview(
    val detail: dev.dfd.xenolith.core.HudDetail,
    val metrics: Set<dev.dfd.xenolith.core.HudMetric>,
    val look: dev.dfd.xenolith.core.HudLook,
    val style: dev.dfd.xenolith.core.HudStyle,
    val scale: Float,
)

/**
 * Round 2, the in-game menu: a rail of categories (tabs along the top in portrait) and, beside it,
 * the category's options in groups. Each row shows its value and changes it in place: pills for a
 * few choices, a switch, ‹ value › for longer lists, a slider for amounts. A controller moves with
 * ↑↓, changes the row with ←→, acts with A, switches category with LB/RB and closes with B; the host
 * drives that selection ([InGameMenuState]), so the rows only draw it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InGameMenu(
    state: InGameMenuState,
    model: InGameMenuModel,
    onPage: (InGamePage) -> Unit,
    onSelect: (Int) -> Unit,
    /** A, or a tap on the row: flips a switch, takes a cycle's next value, runs a button. */
    onAction: (InGameAction) -> Unit,
    /** ←→, or a tap on ‹ ›: the previous or the next value of a cycle. */
    onAdjust: (InGameAction, Int) -> Unit,
    /** A tap on a pill or a chip: that choice (a chip flips). */
    onChoose: (InGameAction, Int) -> Unit,
    /** A slider dragged to a place (0..1). */
    onSet: (InGameAction, Float) -> Unit,
    onLogChoice: (Int) -> Unit,
    onQuitChoice: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    /** A slider let go: what it changed is kept (the volume, for the game). */
    onSetDone: (InGameAction) -> Unit = {},
) {
    val c = Xd.colors
    val controller = Xd.controller
    // The look's Glass switch: the panel lets the paused game show through its tint (no wallpaper
    // to blur here); otherwise it is the look's solid sheet.
    val glass = LocalGlass.current
    BoxWithConstraints(
        modifier.fillMaxSize()
            // Light scrim: the paused game stays readable beside the panel.
            .background(Color.Black.copy(alpha = 0.32f))
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
    ) {
        val portrait = maxHeight > maxWidth
        // Hardware navigation changes the selected row, not Compose focus: the row is scrolled
        // into view instead of leaving the highlight off-screen.
        val scrollState = remember(state.page, state.confirmingQuit, state.logPicker) { ScrollState(0) }
        val selectedRow = remember(state.page, state.confirmingQuit, state.logPicker) { BringIntoViewRequester() }
        LaunchedEffect(state.page, state.selected, state.confirmingQuit, state.logPicker) {
            // After this frame's layout: when the menu opens, the selected row is not placed yet.
            withFrameNanos { }
            selectedRow.bringIntoView()
        }
        // Xenolith: a side panel in the app's own look (its band, edge line and facet cards),
        // half the screen instead of three quarters, so the paused game stays in view.
        val panelWidth = minOf(maxWidth * 0.5f, if (controller) 470.dp else 440.dp)
        val panel = if (portrait) Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.72f)
        else Modifier.align(Alignment.CenterStart).width(panelWidth).fillMaxHeight()
        Column(
            panel.band(if (glass) c.sheet else c.solid(c.sheet))
                .drawBehind {
                    // The panel's inner edge: the same hairline the app's rail draws.
                    val w = 1.dp.toPx()
                    if (portrait) drawRect(c.line2, size = androidx.compose.ui.geometry.Size(size.width, w))
                    else drawRect(c.line2, topLeft = androidx.compose.ui.geometry.Offset(size.width - w, 0f),
                        size = androidx.compose.ui.geometry.Size(w, size.height))
                }
                .windowInsetsPadding(WindowInsets.safeDrawing.part(top = !portrait, bottom = true, start = true, end = true))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val dialog = state.confirmingQuit || state.logPicker
            Head(model, controller, onClose = { onAction(InGameAction.RESUME) }, onQuit = { onAction(InGameAction.QUIT) },
                onChanges = { onPage(InGamePage.SESSION) })
            val body = Modifier.weight(1f).fillMaxWidth()
            if (dialog) {
                Column(body.verticalScroll(scrollState), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (state.confirmingQuit) QuitConfirm(state, selectedRow, onQuitChoice)
                    else LogPicker(state, model, selectedRow, onLogChoice)
                }
            } else {
                PageTabs(state, controller, onPage)
                Rows(state, model, scrollState, selectedRow, body, onSelect, onAction, onAdjust, onChoose, onSet, onSetDone)
            }
            if (controller) {
                val swap = LocalSwapConfirm.current
                CHints(listOf(XdHint(if (swap) "B" else "A", stringResource(R.string.xd_hint_select)),
                    XdHint("LB/RB", stringResource(R.string.menu_hint_categories)),
                    XdHint(if (swap) "A" else "B", stringResource(R.string.xd_close)) { onAction(InGameAction.RESUME) }),
                    Modifier.clip(RoundedCornerShape(12.dp)), scrim = false)
            }
        }
    }
}

/** The game, its state and the live figures in one line, the kept changes, and leave / close. */
@Composable
private fun Head(model: InGameMenuModel, controller: Boolean, onClose: () -> Unit, onQuit: () -> Unit, onChanges: () -> Unit) {
    val c = Xd.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (model.art != null) AsyncImage(model.art, null, Modifier.size(36.dp, 46.dp).clip(dev.dfd.x360.ui.FacetShape(5.dp, 6.dp)), contentScale = ContentScale.Crop)
        Column(Modifier.weight(1f)) {
            Text(model.gameName ?: stringResource(R.string.app_name), style = XdText.h2, color = c.fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val state = stringResource(if (model.paused) R.string.xd_menu_paused else R.string.xd_menu_running).substringBefore(" ·")
            Text(buildAnnotatedString {
                append(state)
                for (s in model.status.take(3)) {
                    append("  ·  ")
                    // What the figure is, where the unit alone does not say ("p99 34 ms", "battery 82%").
                    s.label?.let { append(it); append(' ') }
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = c.fg2)) { append(s.value) }
                    s.unit?.let { append(' '); append(it) }
                }
            }, style = XdText.small, color = c.fg3, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (model.savedChanges > 0) {
            Row(
                Modifier.height(28.dp).clip(RoundedCornerShape(50)).background(c.acc.copy(alpha = 0.12f)).clickable(onClick = onChanges)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(XdIcons.save, null, Modifier.size(13.dp), tint = c.acc)
                Text(model.savedChanges.toString(), style = XdText.labelSm, color = c.fg2, maxLines = 1)
            }
        }
        if (!controller) {
            XdIconButton(XdIcons.exit, stringResource(R.string.menu_exit_game), onQuit)
            XdIconButton(XdIcons.x, stringResource(R.string.menu_continue), onClose)
        }
    }
}

/** The categories as a row of icons; the open one also shows its name. LB and RB at the ends with a pad. */
@Composable
private fun PageTabs(state: InGameMenuState, controller: Boolean, onPage: (InGamePage) -> Unit) {
    val c = Xd.colors
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (controller) ButtonGlyph("LB")
        for (page in InGamePage.entries) {
            val selected = page == state.page
            val label = page.label()
            Row(
                Modifier.weight(if (selected) 2.2f else 1f).fillMaxHeight()
                    // Only the open category is a panel: under Glass every panel gets a rim.
                    .then(if (selected) Modifier.panel(dev.dfd.x360.ui.FacetShape(10.dp, 8.dp), c.acc.copy(alpha = 0.18f))
                        else Modifier.clip(RoundedCornerShape(10.dp)))
                    .clickable(role = Role.Tab) { onPage(page) }
                    .semantics { this.selected = selected; contentDescription = label },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
            ) {
                Icon(page.icon(), null, Modifier.size(20.dp), tint = if (selected) c.acc else c.fg3)
                if (selected) Text(label, style = XdText.labelSm, color = c.acc, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp))
            }
        }
        if (controller) ButtonGlyph("RB")
    }
}

/** The category's rows in their groups, then its notes. */
@Composable
private fun Rows(
    state: InGameMenuState,
    model: InGameMenuModel,
    scrollState: ScrollState,
    selectedRow: BringIntoViewRequester,
    modifier: Modifier,
    onSelect: (Int) -> Unit,
    onAction: (InGameAction) -> Unit,
    onAdjust: (InGameAction, Int) -> Unit,
    onChoose: (InGameAction, Int) -> Unit,
    onSet: (InGameAction, Float) -> Unit,
    onSetDone: (InGameAction) -> Unit,
) {
    Column(modifier.verticalScroll(scrollState), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // The HUD hides under the menu: its preview shows what each chip and choice below does.
        if (state.page == InGamePage.HUD) model.hudPreview?.let { HudPreviewBox(it) }
        var group: MenuGroup? = null
        val actions = state.actions()
        // The common rows read as one short list; headings only once "More options" is open.
        val moreAt = actions.indexOf(InGameAction.MORE_OPTIONS).let { if (it < 0) actions.size else it }
        actions.forEachIndexed { index, action ->
            val here = if (action == InGameAction.MORE_OPTIONS) null else groupOf(state.page, action)
            if (here != null && here !== group) {
                group = here
                if (index > moreAt) here.title?.let { GroupHead(stringResource(it), first = false) }
            }
            val selected = index == state.selected
            val value = model.values[action] ?: MenuValue()
            val rowModifier = if (selected) Modifier.bringIntoViewRequester(selectedRow) else Modifier
            if (action == InGameAction.MORE_OPTIONS) {
                GuestPanelOption(
                    label = if (state.page in state.advanced) stringResource(R.string.menu_fewer_options)
                    else stringResource(R.string.menu_more_options, state.advancedCount()),
                    selected = selected, subtle = true, modifier = rowModifier.padding(top = 4.dp),
                    onClick = { onSelect(index); onAction(action) },
                )
            } else {
                MenuRow(action, value, selected, if (selected) state.chip else -1, rowModifier,
                    onClick = { onSelect(index); onAction(action) },
                    onAdjust = { delta -> onSelect(index); onAdjust(action, delta) },
                    onChoose = { option -> onSelect(index); onChoose(action, option) },
                    onSet = { fraction -> onSelect(index); onSet(action, fraction) },
                    onSetDone = { onSetDone(action) })
            }
        }
        if (state.page in state.advanced) model.notes[state.page].orEmpty().forEach { MenuNote(it, Modifier.padding(top = 4.dp)) }
        Spacer(Modifier.height(2.dp))
    }
}

/** Round 2: the HUD as set now, over a dark stand-in for the game, with steady sample figures. */
@Composable
private fun HudPreviewBox(preview: HudPreview) {
    val shape = RoundedCornerShape(12.dp)
    val sample = remember {
        dev.dfd.xenolith.HudSample(fps = 60.0, frameMs = 16.7, submissionsPerSecond = 60.0, cpu = 42f, gpu = 76, ramUsed = 6_600_000_000L,
            ramTotal = 11_500_000_000L, batteryCelsius = 38.5f, socCelsius = 64f,
            power = dev.dfd.xenolith.PowerReading(watts = 5.8, percent = 81, pluggedIn = false, minutesLeft = 142, minutesToFull = null),
            gpuMemory = 1_300_000_000L)
    }
    val graph = remember { List(60) { i -> 57f + 3f * kotlin.math.sin(i / 3f) - if (i in 40..42) 18f else 0f } }
    val scale = preview.scale.coerceIn(0.6f, 1.1f)
    Box(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).clip(shape)
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF1C2A33), Color(0xFF3B3022))))
            .padding(6.dp),
    ) {
        if (preview.style.layout == dev.dfd.xenolith.core.HudLayout.HORIZONTAL) {
            dev.dfd.xenolith.HudBar(sample, preview.detail, preview.metrics, preview.look, preview.style, scale,
                graph = if (preview.style.graph) graph else null,
                modifier = Modifier.align(if (preview.style.edge == dev.dfd.xenolith.core.HudEdge.TOP) Alignment.TopCenter else Alignment.BottomCenter))
        } else {
            dev.dfd.xenolith.HudView(sample, preview.detail, preview.metrics, preview.look, scale,
                style = preview.style, graph = if (preview.style.graph) graph else null)
        }
    }
}

@Composable
private fun GroupHead(text: String, first: Boolean) {
    Text(text.uppercase(), style = XdText.cardHead.copy(fontSize = 10.5.sp), color = Xd.colors.fg3,
        modifier = Modifier.padding(start = 4.dp, top = if (first) 0.dp else 10.dp, bottom = 2.dp))
}

/** A row of the menu: the frame (the controller's highlight), the title, and its control by kind. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MenuRow(
    action: InGameAction,
    value: MenuValue,
    selected: Boolean,
    /** The chip under the controller's cursor (MULTI); -1 when the row is not selected. */
    chip: Int,
    modifier: Modifier,
    onClick: () -> Unit,
    onAdjust: (Int) -> Unit,
    onChoose: (Int) -> Unit,
    onSet: (Float) -> Unit,
    onSetDone: () -> Unit,
) {
    val c = Xd.colors
    val shape = dev.dfd.x360.ui.FacetShape(12.dp, 10.dp)
    val kind = action.kind
    // Pills, chips and the slider take their own taps; the other rows act on a tap anywhere.
    val tappable = kind == RowKind.TOGGLE || kind == RowKind.CYCLE || kind == RowKind.BUTTON
    Column(
        modifier.fillMaxWidth().heightIn(min = 48.dp)
            // U02: the controller's highlight is the screen reader's "selected", for the row and its title.
            .semantics(mergeDescendants = true) { this.selected = selected }
            .panel(shape, when {
                !selected -> c.s1
                // Glass: the highlight stays see-through like the rows around it.
                LocalGlass.current -> c.acc.copy(alpha = 0.24f)
                else -> c.acc.copy(alpha = 0.18f).compositeOver(c.solid(c.s1))
            })
            .then(if (selected) Modifier.border(1.5.dp, c.acc.copy(alpha = 0.9f), shape) else Modifier)
            .then(if (tappable) Modifier.clickable(enabled = value.enabled, role = Role.Button, onClick = onClick) else Modifier)
            .alpha(if (value.enabled) 1f else 0.45f)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val title = action.title()
        val danger = action == InGameAction.QUIT
        when (kind) {
            RowKind.MULTI -> {
                TitleLine(title, value, danger)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    value.options.forEachIndexed { i, option ->
                        OptionPill(option, i in value.checked, check = true, cursor = i == chip, enabled = value.enabled) { onChoose(i) }
                    }
                }
            }
            RowKind.SLIDER -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { TitleLine(title, value.copy(text = null), danger) }
                    value.text?.let { Text(it, style = XdText.mono.copy(fontSize = 12.5.sp), color = c.fg) }
                }
                Slider(value = value.fraction, onValueChange = onSet, onValueChangeFinished = onSetDone, steps = value.steps, enabled = value.enabled,
                    modifier = Modifier.fillMaxWidth().height(26.dp),
                    colors = SliderDefaults.colors(thumbColor = c.acc, activeTrackColor = c.acc, inactiveTrackColor = c.solid(c.s4),
                        activeTickColor = c.onAcc.copy(alpha = 0.4f), inactiveTickColor = c.fg3.copy(alpha = 0.4f)))
            }
            else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    TitleLine(title, value, danger, under = kind == RowKind.BUTTON)
                    if (kind == RowKind.INFO) value.text?.let { Text(it, style = XdText.small, color = c.fg2, maxLines = 3, overflow = TextOverflow.Ellipsis) }
                }
                when (kind) {
                    RowKind.TOGGLE -> XdSwitch(value.on, { onClick() }, enabled = value.enabled)
                    // A few choices read as one value with ‹ › too: one line per row, the pills took two.
                    RowKind.CHOICE -> {
                        val shown = value.options.getOrNull(value.selected) ?: value.text.orEmpty()
                        XdStepper(shown, { onChoose((value.selected - 1).coerceAtLeast(0)) },
                            { onChoose((value.selected + 1).coerceAtMost(value.options.size - 1)) }, enabled = value.enabled,
                            canPrevious = value.selected > 0, canNext = value.selected < value.options.size - 1, minLabelWidth = 76.dp)
                    }
                    RowKind.CYCLE -> XdStepper(value.text.orEmpty(), { onAdjust(-1) }, { onAdjust(1) }, enabled = value.enabled, minLabelWidth = 76.dp)
                    RowKind.BUTTON -> if (!danger) Icon(XdIcons.chevR, null, Modifier.size(15.dp), tint = c.fg3)
                    else -> {}
                }
            }
        }
        value.note?.let { Text(it, style = XdText.note, color = c.fg3) }
    }
}

/** The title, "this game" when the value is the game's own, and (switches, buttons) the line under it. */
@Composable
private fun TitleLine(title: String, value: MenuValue, danger: Boolean, under: Boolean = false) {
    val c = Xd.colors
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = XdText.label, color = if (danger) c.dangerText else c.fg, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false))
            if (value.own) Text(stringResource(R.string.menu_tag_game), style = XdText.tiny.copy(fontWeight = FontWeight.Bold), color = c.acc,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(c.acc.copy(alpha = 0.14f)).padding(horizontal = 6.dp, vertical = 2.dp))
        }
        if (under) value.text?.let { Text(it, style = XdText.small, color = c.fg3, maxLines = 2, overflow = TextOverflow.Ellipsis) }
    }
}

/** A choice of a CHOICE row (a pill) or of a MULTI row (a chip with a check). */
@Composable
private fun OptionPill(text: String, on: Boolean, check: Boolean, cursor: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val c = Xd.colors
    val shape = RoundedCornerShape(50)
    Row(
        Modifier.height(32.dp).clip(shape)
            .background(if (on) c.acc.copy(alpha = 0.22f).compositeOver(c.solid(c.s2)) else c.s2)
            .then(if (on || cursor) Modifier.border(if (cursor) 2.dp else 1.dp, if (cursor) c.fg else c.acc.copy(alpha = 0.6f), shape) else Modifier)
            .clickable(enabled = enabled, role = if (check) Role.Checkbox else Role.RadioButton, onClick = onClick)
            .semantics { selected = on }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (check && on) Icon(XdIcons.check, null, Modifier.size(14.dp), tint = c.acc)
        Text(text, style = XdText.chip, color = if (on) c.fg else c.fg2, maxLines = 1)
    }
}

@Composable
private fun QuitConfirm(state: InGameMenuState, selectedRow: BringIntoViewRequester, onQuitChoice: (Boolean) -> Unit) {
    val c = Xd.colors
    Text(stringResource(R.string.menu_exit_question), style = XdText.h2, color = c.fg, modifier = Modifier.padding(top = 8.dp))
    Text(stringResource(R.string.menu_exit_warning), style = XdText.bodySm, color = c.fg2)
    GuestPanelOption(
        label = stringResource(R.string.menu_cancel), selected = state.selected == 0, onClick = { onQuitChoice(false) },
        modifier = Modifier.padding(top = 6.dp).then(if (state.selected == 0) Modifier.bringIntoViewRequester(selectedRow) else Modifier),
    )
    GuestPanelOption(
        label = stringResource(R.string.menu_exit_game), selected = state.selected == 1, onClick = { onQuitChoice(true) }, danger = true,
        modifier = if (state.selected == 1) Modifier.bringIntoViewRequester(selectedRow) else Modifier,
    )
}

@Composable
private fun LogPicker(state: InGameMenuState, model: InGameMenuModel, selectedRow: BringIntoViewRequester, onLogChoice: (Int) -> Unit) {
    val c = Xd.colors
    Text(stringResource(R.string.menu_logs_title), style = XdText.h2, color = c.fg)
    Text(stringResource(R.string.xd_menu_logs_note), style = XdText.note, color = c.fg3)
    val labels = listOf(stringResource(R.string.menu_logs_all)) +
        model.logSessions.map { stringResource(R.string.menu_logs_session, it.label, (it.bytes / 1024).toInt()) } +
        stringResource(R.string.menu_back)
    labels.forEachIndexed { index, label ->
        GuestPanelOption(label, selected = state.selected == index,
            modifier = if (state.selected == index) Modifier.bringIntoViewRequester(selectedRow) else Modifier,
            onClick = { onLogChoice(index) })
    }
}

@Composable
private fun MenuNote(text: String, modifier: Modifier = Modifier) {
    Text(text, style = XdText.note, color = Xd.colors.fg3, modifier = modifier)
}

private fun InGamePage.icon(): ImageVector = when (this) {
    InGamePage.GRAPHICS -> XdIcons.image
    InGamePage.SYSTEM -> XdIcons.bolt
    InGamePage.HUD -> XdIcons.hud
    InGamePage.CONTROLS -> XdIcons.gamepad
    InGamePage.SESSION -> XdIcons.play
}

@Composable
private fun InGamePage.label(): String = stringResource(
    when (this) {
        InGamePage.GRAPHICS -> R.string.menu_tab_graphics
        InGamePage.SYSTEM -> R.string.menu_tab_system
        InGamePage.HUD -> R.string.menu_tab_hud
        InGamePage.CONTROLS -> R.string.menu_tab_controls
        InGamePage.SESSION -> R.string.menu_tab_session
    },
)

/** The row's name; its value comes from the host ([MenuValue]). */
@Composable
internal fun InGameAction.title(): String = stringResource(
    when (this) {
        InGameAction.DISPLAY_MODE -> R.string.menu_t_display
        InGameAction.SCALING_EFFECT -> R.string.menu_t_scaling
        InGameAction.ANTIALIASING -> R.string.menu_t_aa
        InGameAction.SHARPNESS -> R.string.menu_t_sharpness
        InGameAction.DITHER -> R.string.menu_t_dither
        InGameAction.COLOR_FILTER -> R.string.menu_t_color_filter
        InGameAction.EXTERNAL_DISPLAY -> R.string.menu_t_tv
        InGameAction.TV_MARGIN -> R.string.menu_tv_margin_title
        InGameAction.DRIVER_INFO -> R.string.menu_group_driver
        InGameAction.ZEROFG -> R.string.menu_t_zerofg
        InGameAction.WINFG -> R.string.menu_t_winfg
        InGameAction.WINFG_PRESET -> R.string.menu_t_winfg_preset
        InGameAction.LSFG -> R.string.menu_t_lsfg
        InGameAction.LSFG_MULTIPLIER -> R.string.menu_t_lsfg_multiplier
        InGameAction.LSFG_TARGET -> R.string.menu_t_lsfg_target
        InGameAction.IMPORT_LSFG_DLL -> R.string.menu_import_lsfg
        InGameAction.CLEAR_LSFG_CACHE -> R.string.menu_clear_lsfg
        InGameAction.FPS_LIMIT -> R.string.menu_t_fps
        InGameAction.SMART_30FPS_LOCK -> R.string.menu_t_smart_30fps
        InGameAction.REFRESH_RATE -> R.string.menu_refresh_rate
        InGameAction.SUSTAINED_PERFORMANCE -> R.string.menu_t_sustained
        InGameAction.PERFORMANCE_HINTS -> R.string.menu_hints
        InGameAction.SMOOTH_SHADERS -> R.string.menu_t_smooth_shaders
        InGameAction.MSAA_4X_AS_2X -> R.string.menu_t_msaa_2x
        InGameAction.CUTOUT_TRANSPARENCY -> R.string.menu_t_cutout
        InGameAction.SHADING_RATE -> R.string.menu_t_shading_rate
        InGameAction.PERFORMANCE_HUD -> R.string.menu_t_hud
        InGameAction.HUD_LAYOUT -> R.string.menu_t_hud_layout
        InGameAction.HUD_STYLE -> R.string.menu_t_hud_detail
        InGameAction.HUD_METRICS -> R.string.menu_t_hud_metrics
        InGameAction.HUD_POSITION -> R.string.menu_t_hud_position
        InGameAction.HUD_LOOK -> R.string.menu_t_hud_look
        InGameAction.HUD_SIZE -> R.string.menu_t_hud_size
        InGameAction.HUD_OPACITY -> R.string.menu_t_hud_opacity
        InGameAction.HUD_COLORS -> R.string.menu_t_hud_colors
        InGameAction.TOUCH_CONTROLS -> R.string.menu_t_touch
        InGameAction.CONTROL_STYLE -> R.string.menu_t_control_style
        InGameAction.ADAPTIVE_STICKS -> R.string.menu_t_adaptive
        InGameAction.TOUCH_CAMERA -> R.string.menu_t_touch_camera
        InGameAction.EDIT_TOUCH_LAYOUT -> R.string.menu_t_edit_layout
        InGameAction.CONTROLLER_RUMBLE -> R.string.menu_rumble
        InGameAction.KEY_MAPPING -> R.string.lib_menu_keymap
        InGameAction.UNBUFFERED_INPUT -> R.string.menu_unbuffered_title
        InGameAction.GYRO_CAMERA -> R.string.menu_gyro_camera
        InGameAction.GYRO_AIM -> R.string.menu_gyro_aim_title
        InGameAction.GYRO_SENSITIVITY -> R.string.menu_t_gyro_sensitivity
        InGameAction.GYRO_CALIBRATE -> R.string.menu_t_gyro_calibrate
        InGameAction.VOLUME -> R.string.menu_t_volume
        InGameAction.MUTE -> R.string.menu_t_mute
        InGameAction.AUTO_SAVE -> R.string.menu_t_autosave
        InGameAction.UNDO_SESSION -> R.string.menu_t_undo
        InGameAction.MAKE_GLOBAL -> R.string.menu_t_global
        InGameAction.MARK_SCENE -> R.string.menu_t_mark
        InGameAction.SHARE_LOGS -> R.string.menu_share_logs
        InGameAction.SCREENSHOT -> R.string.menu_t_screenshot
        InGameAction.CAPTURE_FRAME -> R.string.menu_t_capture_frame
        InGameAction.RESUME -> R.string.menu_continue
        InGameAction.QUIT -> R.string.menu_exit_game
        InGameAction.MORE_OPTIONS -> R.string.menu_fewer_options
    },
)
