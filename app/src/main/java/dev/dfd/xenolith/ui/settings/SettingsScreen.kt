package dev.dfd.xenolith.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.dfd.xenolith.BuildConfig
import dev.dfd.xenolith.R
import dev.dfd.xenolith.core.SessionLogs
import dev.dfd.xenolith.core.diagnosticsShareIntent
import dev.dfd.xenolith.settings.GameOverridesIndex
import dev.dfd.xenolith.settings.GlobalSettingsPage
import dev.dfd.xenolith.settings.Setting
import dev.dfd.xenolith.settings.SettingCatalog
import dev.dfd.xenolith.settings.SettingsSchema
import dev.dfd.xenolith.settings.SettingsViewModel
import dev.dfd.xenolith.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import dev.dfd.xenolith.ui.design.GameCover
import dev.dfd.xenolith.ui.design.LocalXdToast
import dev.dfd.xenolith.ui.design.NoteTone
import dev.dfd.xenolith.ui.design.Xd
import dev.dfd.xenolith.ui.design.XdArea
import dev.dfd.xenolith.ui.design.XdButton
import dev.dfd.xenolith.ui.design.XdButtonKind
import dev.dfd.xenolith.ui.design.XdButtonSize
import dev.dfd.xenolith.ui.design.XdCard
import dev.dfd.xenolith.ui.design.XdEmpty
import dev.dfd.xenolith.ui.design.XdIcons
import dev.dfd.xenolith.ui.design.XdKv
import dev.dfd.xenolith.ui.design.XdListRow
import dev.dfd.xenolith.ui.design.XdNote
import dev.dfd.xenolith.ui.design.XdSection
import dev.dfd.xenolith.ui.design.XdSectionedScreen
import dev.dfd.xenolith.ui.design.XdSheet
import dev.dfd.xenolith.ui.design.XdSingleScreen
import dev.dfd.xenolith.ui.design.XdText
import dev.dfd.xenolith.ui.design.XdToml

/** Where Settings leads: the Drivers area, a game's settings, diagnostics and tests, About. */
class SettingsLinks(
    val onDrivers: (() -> Unit)? = null,
    val onGameFolders: (() -> Unit)? = null,
    /** A game's sheet at its settings, by Title ID; null when the library is not at hand. */
    val onGameSettings: ((String) -> Unit)? = null,
    val onDiagnostics: () -> Unit = {},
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
    const val SUMMARY = dev.dfd.xenolith.ui.design.XD_HUB
    const val UI = "app:ui"
    const val LANGUAGE = "app:lang"
    const val DATA = "app:data"
    const val UPDATES = "app:upd"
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
    var section by rememberSaveable { mutableStateOf(resolveInitialSection(initialSection)) }
    var overridingOf by remember { mutableStateOf<Setting?>(null) }
    var tomlOpen by remember { mutableStateOf(false) }

    val simplePage: @Composable (List<dev.dfd.xenolith.settings.SettingGroup>) -> Unit = { groups ->
        XdTieredSettings(editing, groups, onOpenDrivers = links.onDrivers, onShowOverriding = { overridingOf = it })
    }
    val groupMain = stringResource(R.string.x_set_group_main)
    val groupGo = stringResource(R.string.x_set_group_go)
    val groupAdv = stringResource(R.string.x_set_group_adv)
    val sections = buildList {
        add(XdSection("x360:graphics", stringResource(R.string.x_set_graphics), XdIcons.monitor, group = groupMain, lead = stringResource(R.string.x_set_graphics_note)) {
            simplePage(SettingCatalog.globalPages.getValue(GlobalSettingsPage.GRAPHICS))
        })
        add(XdSection("x360:look", stringResource(R.string.x_set_look), XdIcons.spark, lead = stringResource(R.string.x_set_look_note)) { dev.dfd.x360.ui.LookSettings() })
        add(XdSection("x360:audio", stringResource(R.string.x_set_audio), XdIcons.speaker, lead = stringResource(R.string.x_set_audio_note)) {
            simplePage(SettingCatalog.globalPages.getValue(GlobalSettingsPage.AUDIO))
        })
        add(XdSection("x360:compat", stringResource(R.string.x_set_compat), XdIcons.shield, lead = stringResource(R.string.x_set_compat_note)) {
            simplePage(SettingCatalog.globalPages.getValue(GlobalSettingsPage.COMPATIBILITY))
        })
        add(XdSection("x360:system", stringResource(R.string.x_set_system), XdIcons.globe, lead = stringResource(R.string.x_set_system_note)) {
            dev.dfd.x360.ui.XTitle(stringResource(R.string.x_set_app_language))
            AppLanguageOption()
            androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 14.dp))
            simplePage(SettingCatalog.globalPages.getValue(GlobalSettingsPage.SYSTEM))
            androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 14.dp))
            SystemLogsSection(
                editing = editing,
                onOpenDrivers = links.onDrivers,
                onShowOverriding = { overridingOf = it },
            )
        })
        add(XdSection(Ids.DATA, stringResource(R.string.xd_set_data), XdIcons.folder, lead = stringResource(R.string.x_set_data_note)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (links.onGameFolders != null && dev.dfd.xenolith.core.AllFilesAccess.isSupported) {
                    XdCard(title = stringResource(R.string.lib_menu_folders), icon = XdIcons.folder) {
                        Text(stringResource(R.string.xd_fd_settings_note), style = XdText.note, color = Xd.colors.fg3)
                        XdButton(stringResource(R.string.xd_data_open), links.onGameFolders, size = XdButtonSize.SM, icon = XdIcons.folder)
                    }
                }
                XdDataBundleCard(beforeImport = vm::flush, afterImport = { vm.onResume() })
                XdCacheBudgetCard()
                XdUserDataCard()
            }
        })
        if (links.onControls != null) add(XdSection("go:controls", stringResource(R.string.xd_area_controls), XdIcons.gamepad, group = groupGo, lead = stringResource(R.string.x_set_controls_note), goTo = links.onControls))
        if (links.onDrivers != null) add(XdSection("go:drivers", stringResource(R.string.xd_area_drivers), XdIcons.chip, lead = stringResource(R.string.x_set_drivers_note), goTo = links.onDrivers))
        if (links.onSetup != null) add(XdSection("go:setup", stringResource(R.string.x_set_setup), XdIcons.wand, lead = stringResource(R.string.x_set_setup_note), goTo = links.onSetup))
        add(XdSection(Ids.UI, stringResource(R.string.xd_set_interface), XdIcons.monitor, group = groupAdv, lead = stringResource(R.string.xd_set_interface_lead)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InputModeOption()
                MenuButtonsOption()
                UiScaleOptions()
            }
        })
        if (dev.dfd.xenolith.updater.updateRepository() != null) add(XdSection(Ids.UPDATES, stringResource(R.string.xd_set_updates), XdIcons.download, lead = stringResource(R.string.x_set_updates_note)) {
            UpdatesBody()
        })
        add(XdSection(Ids.DIAGNOSTICS, stringResource(R.string.xd_set_diagnostics), XdIcons.bug, lead = stringResource(R.string.x_set_diag_note)) {
            DiagnosticsBody(links, onToml = { tomlOpen = true })
        })
        add(XdSection(Ids.ABOUT, stringResource(R.string.xd_guide_about), XdIcons.info, lead = stringResource(R.string.x_set_about_note)) {
            XdCard {
                XdListRow("${stringResource(R.string.app_name)} ${dev.dfd.xenolith.BuildConfig.VERSION_NAME}", icon = XdIcons.info,
                    subtitle = dev.dfd.xenolith.core.EmulatorRuntime.gpuDeviceName ?: "", divider = false) {
                    XdButton(stringResource(R.string.xd_set_about_open), links.onAbout, size = XdButtonSize.SM)
                }
            }
        })
    }
    // dfd.x360: the basics first, one under the other; the rest under Advanced.
    val order = listOf("x360:graphics", "x360:look", "x360:audio", "x360:system", "x360:compat", "go:controls", "go:drivers", Ids.DATA,
        "go:setup", Ids.UI, Ids.UPDATES, Ids.DIAGNOSTICS, Ids.ABOUT)
    val basics = setOf("x360:graphics", "x360:look", "x360:audio", "x360:system", "x360:compat", "go:controls", "go:drivers", Ids.DATA)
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
        layout = dev.dfd.xenolith.ui.design.XdLayout.HUB,
    )

    overridingOf?.let { s -> OverridingSheet(s, gameValues, links) { overridingOf = null } }
    if (tomlOpen) GlobalTomlSheet(editing) { tomlOpen = false }
}

private fun resolveInitialSection(raw: String?): String = when {
    raw.isNullOrBlank() || raw == "resumo" || raw == "x360:all" -> Ids.SUMMARY
    raw == "set:IMAGE" || raw == "set:PERFORMANCE" -> "x360:graphics"
    raw == "set:AUDIO" -> "x360:audio"
    raw == "set:COMPAT" -> "x360:compat"
    raw == "set:SYSTEM" || raw == "set:DEBUG" -> "x360:system"
    else -> raw
}

@Composable
private fun GameThumb(art: Any?, name: String) {
    Box(Modifier.width(30.dp)) { GameCover(art ?: dev.dfd.xenolith.core.R.drawable.app_icon, name, smart = true, radius = 4.dp) }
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
    val update = dev.dfd.xenolith.updater.rememberUpdateState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        XdUpdateChannelOption()
        XdCard(title = stringResource(R.string.xd_set_version), icon = XdIcons.download) {
            val last = dev.dfd.xenolith.updater.lastUpdateCheck(context)
            XdKv(listOf(
                stringResource(R.string.xd_set_version_installed) to dev.dfd.xenolith.BuildConfig.VERSION_NAME,
                stringResource(R.string.xd_set_version_checked) to (last?.let {
                    android.text.format.DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS).toString()
                } ?: stringResource(R.string.xd_lib_never)),
            ))
            XdButton(stringResource(if (update.checking) R.string.xd_up_checking else R.string.lib_menu_updates), { update.check(context, scope) },
                size = XdButtonSize.SM, icon = XdIcons.refresh, enabled = !update.checking && update.stage == null)
        }
        dev.dfd.xenolith.updater.UpdatePanel(update)
    }
}

@Composable
private fun SystemLogsSection(
    editing: GlobalSettingsEditing,
    onOpenDrivers: (() -> Unit)?,
    onShowOverriding: (Setting) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = Xd.colors.controller
    val showDescription = !dev.dfd.x360.ui.LocalHelpBehindButton.current
    var exporting by remember { mutableStateOf(false) }
    val overlaySetting = remember { SettingsSchema.byKey["Display|show_debug_overlay"] }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        dev.dfd.x360.ui.XTitle(stringResource(R.string.x_set_logs_head))
        XdCard(tight = true) {
            XdListRow(
                title = stringResource(R.string.x_set_export_logs_one_tap),
                icon = XdIcons.download,
                subtitle = stringResource(R.string.x_set_export_logs_note),
                divider = false,
            ) {
                XdButton(
                    text = stringResource(if (exporting) R.string.x_set_export_logs_busy else R.string.x_set_export_logs_one_tap),
                    onClick = {
                        exporting = true
                        scope.launch {
                            val zip = withContext(Dispatchers.IO) {
                                runCatching { SessionLogs.exportRedactedForSharing(context, null) }.getOrNull()
                            }
                            if (zip != null) {
                                val opened = runCatching {
                                    context.startActivity(diagnosticsShareIntent(context, zip))
                                }.isSuccess
                                if (!opened) context.toast(context.getString(R.string.set_logs_exported, zip.name), long = true)
                            } else {
                                context.toast(context.getString(R.string.set_logs_none), long = true)
                            }
                            exporting = false
                        }
                    },
                    size = XdButtonSize.SM,
                    icon = XdIcons.download,
                    enabled = !exporting,
                )
            }
        }
        if (overlaySetting != null) {
            if (controller) {
                XdControllerSettingRow(overlaySetting, editing, onOpenDrivers = onOpenDrivers)
            } else {
                XdSettingRow(
                    s = overlaySetting,
                    editing = editing,
                    showDescription = showDescription,
                    onOpenDrivers = onOpenDrivers,
                    onShowOverriding = onShowOverriding,
                )
            }
        }

        if (BuildConfig.DEBUG) {
            val devSettings = remember { SettingCatalog.debugDeveloperSettings() }
            if (devSettings.isNotEmpty()) {
                var devOpen by rememberSaveable { mutableStateOf(false) }
                dev.dfd.x360.ui.XCollapsibleSection(
                    title = stringResource(R.string.x_set_developer),
                    expanded = devOpen,
                    onToggle = { devOpen = !devOpen },
                    badge = devSettings.size.toString(),
                    subtitle = stringResource(R.string.x_set_developer_note),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (s in devSettings) {
                            if (controller) {
                                XdControllerSettingRow(s, editing, onOpenDrivers = onOpenDrivers)
                            } else {
                                XdSettingRow(
                                    s = s,
                                    editing = editing,
                                    showDescription = showDescription,
                                    onOpenDrivers = onOpenDrivers,
                                    onShowOverriding = onShowOverriding,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsBody(links: SettingsLinks, onToml: () -> Unit) {
    XdCard {
        XdListRow(stringResource(R.string.xd_guide_diagnostics), icon = XdIcons.bug, subtitle = stringResource(R.string.xd_set_diag_sub)) {
            XdButton(stringResource(R.string.xd_data_open), links.onDiagnostics, size = XdButtonSize.SM)
        }
        XdListRow(stringResource(R.string.xd_set_pad_test), icon = XdIcons.gamepad, subtitle = stringResource(R.string.xd_set_pad_test_sub)) {
            XdButton(stringResource(R.string.xd_data_open), links.onControllerTest, size = XdButtonSize.SM, kind = XdButtonKind.GHOST)
        }
        XdListRow(stringResource(R.string.xd_toml_global_title), icon = XdIcons.code, subtitle = stringResource(R.string.xd_toml_global_sub), divider = false) {
            XdButton(stringResource(R.string.xd_set_toml_global), onToml, size = XdButtonSize.SM, kind = XdButtonKind.GHOST)
        }
    }
}
