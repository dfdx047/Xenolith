package xendroid.compose.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import xendroid.compose.R
import xendroid.compose.settings.GameOverridesIndex
import xendroid.compose.settings.PinnedSettings
import xendroid.compose.settings.Setting
import xendroid.compose.settings.SettingCatalog
import xendroid.compose.settings.SettingLevelStore
import xendroid.compose.settings.SettingsSchema
import xendroid.compose.settings.SettingsViewModel
import xendroid.compose.ui.design.GameCover
import xendroid.compose.ui.design.LocalXdToast
import xendroid.compose.ui.design.NoteTone
import xendroid.compose.ui.design.Xd
import xendroid.compose.ui.design.XdArea
import xendroid.compose.ui.design.XdButton
import xendroid.compose.ui.design.XdButtonKind
import xendroid.compose.ui.design.XdButtonSize
import xendroid.compose.ui.design.XdCard
import xendroid.compose.ui.design.XdEmpty
import xendroid.compose.ui.design.XdIcons
import xendroid.compose.ui.design.XdKv
import xendroid.compose.ui.design.XdLink
import xendroid.compose.ui.design.XdListRow
import xendroid.compose.ui.design.XdNote
import xendroid.compose.ui.design.XdSearchField
import xendroid.compose.ui.design.XdSection
import xendroid.compose.ui.design.XdSectionedScreen
import xendroid.compose.ui.design.XdSheet
import xendroid.compose.ui.design.XdSingleScreen
import xendroid.compose.ui.design.XdText
import xendroid.compose.ui.design.XdToml
import xendroid.compose.ui.design.XdTwoColumns

/** Where Settings leads: the Drivers area, a game's settings, diagnostics and tests, About. */
class SettingsLinks(
    val onDrivers: (() -> Unit)? = null,
    val onGameFolders: (() -> Unit)? = null,
    /** A game's sheet at its settings, by Title ID; null when the library is not at hand. */
    val onGameSettings: ((String) -> Unit)? = null,
    val onDiagnostics: () -> Unit = {},
    val onCompare: () -> Unit = {},
    val onControllerTest: () -> Unit = {},
    val onAbout: () -> Unit = {},
    /** dfd.x360: the Controls area and the first setup again. */
    val onControls: (() -> Unit)? = null,
    val onSetup: (() -> Unit)? = null,
    /** The library's name and art of a Title ID (null: not in the library). */
    val gameName: (String) -> String? = { null },
    val gameArt: (String) -> Any? = { null },
)

private object Ids {
    const val SUMMARY = xendroid.compose.ui.design.XD_HUB
    const val UI = "app:ui"
    const val LANGUAGE = "app:lang"
    const val DATA = "app:data"
    const val UPDATES = "app:upd"
    const val COMMUNITY = "app:comm"
    const val DIAGNOSTICS = "app:diag"
    const val ABOUT = "app:about"
}

/**
 * Settings (docs/ui-redesign/bc, batch 1): everything that holds for every game. A summary of
 * what is away from the defaults and of the games with values of their own; the same groups of
 * settings as the game sheet, now global (each says how many games use another value); and the
 * app's own options (interface, language, data and backup, updates, community, diagnostics).
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: SettingsViewModel, onBack: () -> Unit, links: SettingsLinks = SettingsLinks(), initialSection: String? = null) {
    val context = LocalContext.current
    val values by vm.values.collectAsStateWithLifecycle()
    val ready by vm.ready.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val gameValues by vm.gameValues.collectAsStateWithLifecycle()

    // Durable flush on pause; re-open on resume (the games' own values may have changed too).
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_PAUSE -> vm.flush()
                Lifecycle.Event.ON_RESUME -> vm.onResume()
                else -> {}
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); vm.flush() }
    }

    if (!ready) {
        XdSingleScreen(stringResource(R.string.xd_set_title), area = XdArea.SETTINGS, onBack = onBack, headIcon = XdIcons.gear) {
            if (error != null) {
                XdNote(stringResource(R.string.set_config_failed), tone = NoteTone.ERROR)
                XdButton(stringResource(R.string.common_retry), vm::onResume, kind = XdButtonKind.PRIMARY)
            } else XdEmpty(stringResource(R.string.xd_game_loading))
        }
        return
    }
    error?.let {
        XdSheet(onDismiss = vm::clearError, title = null, actions = {
            XdButton(stringResource(R.string.common_close), vm::clearError, kind = XdButtonKind.GHOST)
            XdButton(stringResource(R.string.set_retry_save), { vm.clearError(); vm.flush() }, kind = XdButtonKind.PRIMARY)
        }) { XdNote(stringResource(R.string.set_config_failed), tone = NoteTone.ERROR) }
    }

    val overriding = remember(gameValues) { GameOverridesIndex.byKey(gameValues) }
    val editing = remember(vm, values, overriding) { GlobalSettingsEditing(vm, values, overriding) }
    val panel = remember { SettingsPanelState(SettingLevelStore.read(context)) }
    var pinned by remember { mutableStateOf(PinnedSettings.read(context)) }
    val onPinned: (List<String>) -> Unit = { pinned = it; PinnedSettings.write(context, it) }
    var section by rememberSaveable { mutableStateOf(initialSection?.takeIf { it != "resumo" } ?: Ids.SUMMARY) }
    var overridingOf by remember { mutableStateOf<Setting?>(null) }
    var tomlOpen by remember { mutableStateOf(false) }

    val groupGeneral = stringResource(R.string.xd_set_group_general)
    val groupEmulation = stringResource(R.string.xd_set_group_emulation)
    val groupApp = stringResource(R.string.xd_set_group_app)
    val jump: (xendroid.compose.settings.SettingGroup) -> Unit = { section = "set:${it.name}" }
    val panelFor: @Composable (xendroid.compose.settings.SettingGroup?) -> Unit = { group ->
        XdSettingsPanel(editing, panel, pinned, onPinned, group = group, onToml = { tomlOpen = true },
            onOpenDrivers = links.onDrivers, onShowOverriding = { overridingOf = it }, onJump = jump)
    }
    // dfd.x360: few sections with plain names (the core's hundreds of options under Advanced).
    var allGroup by rememberSaveable { mutableStateOf<String?>(initialSection?.takeIf { it.startsWith("set:") }?.removePrefix("set:")) }
    LaunchedEffect(section) { if (section.startsWith("set:")) { allGroup = section.removePrefix("set:"); section = "x360:all" } }
    val simple = remember { SettingsPanelState(xendroid.compose.settings.SettingLevel.ESSENTIAL) }
    val simplePage: @Composable (List<xendroid.compose.settings.SettingGroup>) -> Unit = { groups ->
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            for (g in groups) {
                if (groups.size > 1) dev.dfd.x360.ui.XTitle(groupTitle(g))
                XdSettingsPanel(editing, simple, pinned, onPinned, group = g, header = false, onOpenDrivers = links.onDrivers,
                    onShowOverriding = { overridingOf = it }, onJump = jump)
            }
            dev.dfd.x360.ui.XRow(stringResource(R.string.x_set_more), note = stringResource(R.string.x_set_more_note), trailing = {
                xendroid.compose.ui.design.XdSwitch(simple.level != xendroid.compose.settings.SettingLevel.ESSENTIAL, { on: Boolean ->
                    simple.level = if (on) xendroid.compose.settings.SettingLevel.ADVANCED else xendroid.compose.settings.SettingLevel.ESSENTIAL
                })
            })
        }
    }
    val groupMain = stringResource(R.string.x_set_group_main)
    val groupGo = stringResource(R.string.x_set_group_go)
    val groupAdv = stringResource(R.string.x_set_group_adv)
    val sections = buildList {
        add(XdSection("x360:look", stringResource(R.string.x_set_look), XdIcons.spark, group = groupMain, lead = stringResource(R.string.x_set_look_note)) { dev.dfd.x360.ui.LookSettings() })
        add(XdSection("x360:graphics", stringResource(R.string.x_set_graphics), XdIcons.monitor, lead = stringResource(R.string.x_set_graphics_note)) {
            simplePage(listOf(xendroid.compose.settings.SettingGroup.IMAGE, xendroid.compose.settings.SettingGroup.PERFORMANCE))
        })
        add(XdSection("x360:system", stringResource(R.string.x_set_system), XdIcons.globe, lead = stringResource(R.string.x_set_system_note)) {
            dev.dfd.x360.ui.XTitle(stringResource(R.string.x_set_app_language))
            AppLanguageOption()
            androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 14.dp))
            simplePage(listOf(xendroid.compose.settings.SettingGroup.SYSTEM, xendroid.compose.settings.SettingGroup.AUDIO))
        })
        add(XdSection(Ids.DATA, stringResource(R.string.xd_set_data), XdIcons.folder, lead = stringResource(R.string.x_set_data_note)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (links.onGameFolders != null && xendroid.compose.core.AllFilesAccess.isSupported) {
                    XdCard(title = stringResource(R.string.lib_menu_folders), icon = XdIcons.folder) {
                        Text(stringResource(R.string.xd_fd_settings_note), style = XdText.note, color = Xd.colors.fg3)
                        XdButton(stringResource(R.string.xd_data_open), links.onGameFolders, size = XdButtonSize.SM, icon = XdIcons.folder)
                    }
                }
                XdDataBundleCard(beforeImport = vm::flush, afterImport = { vm.onResume() })
                XdUserDataCard()
            }
        })
        if (links.onControls != null) add(XdSection("go:controls", stringResource(R.string.xd_area_controls), XdIcons.gamepad, group = groupGo, lead = stringResource(R.string.x_set_controls_note), goTo = links.onControls))
        if (links.onDrivers != null) add(XdSection("go:drivers", stringResource(R.string.xd_area_drivers), XdIcons.chip, lead = stringResource(R.string.x_set_drivers_note), goTo = links.onDrivers))
        if (links.onSetup != null) add(XdSection("go:setup", stringResource(R.string.x_set_setup), XdIcons.wand, lead = stringResource(R.string.x_set_setup_note), goTo = links.onSetup))
        add(XdSection("x360:all", stringResource(R.string.x_set_all), XdIcons.sliders, group = groupAdv, lead = stringResource(R.string.x_set_all_note)) {
            // Every group as a chip, then that group's full panel (search, levels, filters).
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 10.dp)) {
                xendroid.compose.ui.design.XdChip(stringResource(R.string.xd_set_filter_all), allGroup == null, { allGroup = null })
                for (g in SettingCatalog.groups) {
                    val changed = SettingCatalog.settings(g).count { editing.changed(it) }
                    xendroid.compose.ui.design.XdChip(groupTitle(g), allGroup == g.name, { allGroup = g.name }, count = changed.takeIf { it > 0 })
                }
            }
            val g = SettingCatalog.groups.firstOrNull { it.name == allGroup }
            androidx.compose.runtime.CompositionLocalProvider(dev.dfd.x360.ui.LocalHelpBehindButton provides false) {
            if (g == null) {
                XdSearchField(panel.query, { panel.query = it }, stringResource(R.string.xd_set_search_everywhere),
                    Modifier.fillMaxWidth().widthIn(max = 560.dp).padding(bottom = 4.dp))
                if (panel.query.isBlank()) Summary(vm, editing, gameValues, links, onToml = { tomlOpen = true }, onSection = { section = it }, panelLevel = panel)
                else XdSettingsPanel(editing, panel, pinned, onPinned, onOpenDrivers = links.onDrivers, onShowOverriding = { overridingOf = it },
                    onJump = jump, header = false)
            } else panelFor(g)
            }
        })
        add(XdSection(Ids.UI, stringResource(R.string.xd_set_interface), XdIcons.monitor, lead = stringResource(R.string.xd_set_interface_lead)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InputModeOption()
                SettingLevelOption(panel.level) { panel.level = it }
                MenuButtonsOption()
                SessionAdviceOption()
                UiScaleOptions()
            }
        })
        if (xendroid.compose.updater.updateRepository() != null) add(XdSection(Ids.UPDATES, stringResource(R.string.xd_set_updates), XdIcons.download, lead = stringResource(R.string.x_set_updates_note)) {
            UpdatesBody()
        })
        add(XdSection(Ids.DIAGNOSTICS, stringResource(R.string.xd_set_diagnostics), XdIcons.bug, lead = stringResource(R.string.x_set_diag_note)) {
            DiagnosticsBody(links, onLogLevel = { allGroup = xendroid.compose.settings.SettingGroup.DEBUG.name; section = "x360:all" })
        })
        add(XdSection(Ids.COMMUNITY, stringResource(R.string.xd_set_community), XdIcons.share, lead = stringResource(R.string.x_set_community_note)) { CommunityBody() })
        add(XdSection(Ids.ABOUT, stringResource(R.string.xd_guide_about), XdIcons.info, lead = stringResource(R.string.x_set_about_note)) {
            XdCard {
                XdListRow("${stringResource(R.string.app_name)} ${xendroid.compose.BuildConfig.VERSION_NAME}", icon = XdIcons.info,
                    subtitle = xendroid.compose.core.EmulatorRuntime.gpuDeviceName ?: "", divider = false) {
                    XdButton(stringResource(R.string.xd_set_about_open), links.onAbout, size = XdButtonSize.SM)
                }
            }
        })
    }
    @Suppress("UNUSED_VARIABLE") val unusedGroups = listOf(groupGeneral, groupEmulation, groupApp, groupGo)
    // dfd.x360: the basics first, one under the other; the rest under Advanced.
    val order = listOf("x360:graphics", "x360:look", "x360:system", "go:controls", "go:drivers", Ids.DATA,
        "go:setup", "x360:all", Ids.UI, Ids.UPDATES, Ids.DIAGNOSTICS, Ids.COMMUNITY, Ids.ABOUT)
    val basics = setOf("x360:graphics", "x360:look", "x360:system", "go:controls", "go:drivers", Ids.DATA)
    val cards = sections.sortedBy { order.indexOf(it.id).let { i -> if (i < 0) 99 else i } }.map { sec ->
        XdSection(sec.id, sec.title, sec.icon, group = if (sec.id in basics) groupMain else groupAdv, badge = sec.badge, heading = sec.heading,
            lead = sec.lead, goTo = sec.goTo, play = sec.play, scroll = sec.scroll, content = sec.content)
    }

    XdSectionedScreen(
        title = stringResource(R.string.xd_set_title),
        sections = cards,
        selected = section,
        onSelect = { section = it },
        area = XdArea.SETTINGS,
        subtitle = stringResource(R.string.xd_set_subtitle),
        onBack = onBack,
        headIcon = XdIcons.gear,
        layout = xendroid.compose.ui.design.XdLayout.HUB,
    )

    overridingOf?.let { s -> OverridingSheet(s, gameValues, links) { overridingOf = null } }
    if (tomlOpen) GlobalTomlSheet(editing) { tomlOpen = false }
}

/** "Resumo": what is away from the defaults, the games with their own values, interface and driver. */
@Composable
private fun Summary(
    vm: SettingsViewModel,
    editing: SettingsEditing,
    gameValues: Map<String, Map<String, String>>,
    links: SettingsLinks,
    onToml: () -> Unit,
    onSection: (String) -> Unit,
    panelLevel: SettingsPanelState,
) {
    val c = Xd.colors
    val context = LocalContext.current
    val changed = SettingsSchema.allSettings.filter { it !is Setting.Action || it.name == "vulkan_lib_path" }.filter { editing.changed(it) }
    var lastDriver by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        lastDriver = withContext(Dispatchers.IO) {
            runCatching { xendroid.compose.sessions.SessionRuns.store().runs().firstOrNull { it.driver != null }?.driver?.label }.getOrNull()
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth > 620.dp
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            XdCard(title = stringResource(R.string.xd_set_summary_changed), icon = XdIcons.sliders, trailing = changed.size.toString()) {
                if (changed.isEmpty()) Text(stringResource(R.string.xd_set_summary_all_default), style = XdText.note, color = c.fg3)
                changed.forEachIndexed { i, s ->
                    XdListRow(settingTitle(s), icon = XdIcons.globe, divider = i < changed.lastIndex,
                        subtitle = stringResource(R.string.xd_set_summary_value, valueLabel(s, editing.raw(s)), valueLabel(s, editing.defaultRaw(s)))) {
                        XdButton(stringResource(R.string.xd_set_summary_default), { editing.reset(s) }, size = XdButtonSize.SM,
                            kind = XdButtonKind.GHOST, icon = XdIcons.reset)
                    }
                }
                XdButton(stringResource(R.string.xd_set_toml_global), onToml, size = XdButtonSize.SM, icon = XdIcons.code)
            }
            XdCard(title = stringResource(R.string.xd_set_summary_games), icon = XdIcons.gamepad, trailing = gameValues.size.toString()) {
                if (gameValues.isEmpty()) Text(stringResource(R.string.xd_set_summary_no_games), style = XdText.note, color = c.fg3)
                gameValues.entries.forEachIndexed { i, (title, own) ->
                    val names = own.keys.mapNotNull { SettingsSchema.byKey[it] }.map { settingTitle(it) }
                    XdListRow(links.gameName(title) ?: title, divider = i < gameValues.size - 1,
                        lead = { GameThumb(links.gameArt(title), links.gameName(title) ?: title) },
                        subtitle = names.take(4).joinToString(" · ") + if (names.size > 4) " · +${names.size - 4}" else "") {
                        if (links.onGameSettings != null && links.gameName(title) != null) {
                            XdButton(stringResource(R.string.xd_data_open), { links.onGameSettings.invoke(title) }, size = XdButtonSize.SM, kind = XdButtonKind.GHOST)
                        }
                    }
                }
            }
            XdTwoColumns(wide,
                left = {
                    XdCard(title = stringResource(R.string.xd_set_interface), icon = XdIcons.monitor) {
                        InputModeOption()
                        SettingLevelOption(panelLevel.level) { panelLevel.level = it }
                    }
                },
                right = {
                    XdCard(title = stringResource(R.string.xd_set_driver), icon = XdIcons.chip) {
                        val s = SettingsSchema.byKey["Vulkan|vulkan_lib_path"]
                        XdKv(listOfNotNull(
                            s?.let { stringResource(R.string.xd_set_driver_all) to driverName(context, editing.raw(it)) },
                            stringResource(R.string.xd_set_driver_last) to (lastDriver ?: "—"),
                        ))
                        if (links.onDrivers != null) XdButton(stringResource(R.string.xd_drv_manage), links.onDrivers, size = XdButtonSize.SM, icon = XdIcons.chip)
                    }
                },
            )
        }
    }
}

@Composable
private fun GameThumb(art: Any?, name: String) {
    Box(Modifier.width(30.dp)) { GameCover(art ?: xendroid.compose.core.R.drawable.app_icon, name, smart = true, radius = 4.dp) }
}

/** The games with their own value of [s]: the global value does not hold for them. */
@Composable
private fun OverridingSheet(s: Setting, gameValues: Map<String, Map<String, String>>, links: SettingsLinks, onDismiss: () -> Unit) {
    val games = gameValues.filterValues { s.key in it }
    XdSheet(onDismiss = onDismiss, title = settingTitle(s), subtitle = stringResource(R.string.xd_set_overriding_sub),
        actions = { XdButton(stringResource(R.string.xd_done), onDismiss, kind = XdButtonKind.PRIMARY) }) {
        Column {
            games.entries.forEachIndexed { i, (title, own) ->
                XdListRow(links.gameName(title) ?: title, divider = i < games.size - 1,
                    lead = { GameThumb(links.gameArt(title), links.gameName(title) ?: title) },
                    subtitle = stringResource(R.string.xd_set_overriding_uses, valueLabel(s, own.getValue(s.key)))) {
                    if (links.onGameSettings != null && links.gameName(title) != null) {
                        XdButton(stringResource(R.string.xd_set_overriding_open), { onDismiss(); links.onGameSettings.invoke(title) },
                            size = XdButtonSize.SM, kind = XdButtonKind.GHOST)
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalTomlSheet(editing: SettingsEditing, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val toast = LocalXdToast.current
    val text = tomlPreview(editing, listOf(stringResource(R.string.xd_toml_global_header)), stringResource(R.string.xd_toml_none))
    XdSheet(onDismiss = onDismiss, title = stringResource(R.string.xd_toml_global_title), subtitle = stringResource(R.string.xd_toml_global_sub),
        wide = true, actions = {
            XdButton(stringResource(R.string.xd_copy), {
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.setPrimaryClip(ClipData.newPlainText("TOML", text))
                toast.show(context.getString(R.string.xd_copied))
            }, icon = XdIcons.copy)
            XdButton(stringResource(R.string.xd_done), onDismiss, kind = XdButtonKind.PRIMARY)
        }) { XdToml(text) }
}

@Composable
private fun UpdatesBody() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Lote 6: what the check finds shows here, with its steps (no dialog).
    val update = xendroid.compose.updater.rememberUpdateState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        XdUpdateChannelOption()
        XdCard(title = stringResource(R.string.xd_set_version), icon = XdIcons.download) {
            val last = xendroid.compose.updater.lastUpdateCheck(context)
            XdKv(listOf(
                stringResource(R.string.xd_set_version_installed) to xendroid.compose.BuildConfig.VERSION_NAME,
                stringResource(R.string.xd_set_version_checked) to (last?.let {
                    android.text.format.DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS).toString()
                } ?: stringResource(R.string.xd_lib_never)),
            ))
            XdButton(stringResource(if (update.checking) R.string.xd_up_checking else R.string.lib_menu_updates), { update.check(context, scope) },
                size = XdButtonSize.SM, icon = XdIcons.refresh, enabled = !update.checking && update.stage == null)
        }
        xendroid.compose.updater.UpdatePanel(update)
    }
}

@Composable
private fun CommunityBody() {
    val c = Xd.colors
    val on = xendroid.compose.community.CommunityConfigs.baseUrl(xendroid.compose.BuildConfig.COMMUNITY_URL) != null
    XdCard(title = stringResource(R.string.xd_set_community_title), icon = XdIcons.share) {
        Text(stringResource(if (on) R.string.xd_set_community_on else R.string.xd_set_community_off), style = XdText.bodySm, color = c.fg)
        Text(stringResource(R.string.xd_set_community_how), style = XdText.note, color = c.fg3)
        Text(stringResource(R.string.xd_set_community_privacy), style = XdText.note, color = c.fg3)
    }
}

@Composable
private fun DiagnosticsBody(links: SettingsLinks, onLogLevel: () -> Unit) {
    XdCard {
        XdListRow(stringResource(R.string.xd_guide_diagnostics), icon = XdIcons.bug, subtitle = stringResource(R.string.xd_set_diag_sub)) {
            XdButton(stringResource(R.string.xd_data_open), links.onDiagnostics, size = XdButtonSize.SM)
        }
        XdListRow(stringResource(R.string.xd_guide_compare), icon = XdIcons.ab, subtitle = stringResource(R.string.xd_set_compare_sub)) {
            XdButton(stringResource(R.string.xd_data_open), links.onCompare, size = XdButtonSize.SM, kind = XdButtonKind.GHOST)
        }
        XdListRow(stringResource(R.string.xd_set_pad_test), icon = XdIcons.gamepad, subtitle = stringResource(R.string.xd_set_pad_test_sub)) {
            XdButton(stringResource(R.string.xd_data_open), links.onControllerTest, size = XdButtonSize.SM, kind = XdButtonKind.GHOST)
        }
        XdListRow(stringResource(R.string.set_export_logs), icon = XdIcons.download, subtitle = stringResource(R.string.set_logs_note)) {
            ExportLogsButton()
        }
        XdListRow(stringResource(R.string.xd_set_log_level), icon = XdIcons.sliders, subtitle = stringResource(R.string.xd_set_log_level_sub), divider = false) {
            XdButton(stringResource(R.string.xd_data_open), onLogLevel, size = XdButtonSize.SM, kind = XdButtonKind.GHOST)
        }
    }
}
