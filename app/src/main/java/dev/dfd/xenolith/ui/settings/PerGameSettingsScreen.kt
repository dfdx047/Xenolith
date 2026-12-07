package dev.dfd.xenolith.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.dfd.x360.ui.XBadge
import dev.dfd.x360.ui.XCard
import dev.dfd.x360.ui.XEmpty
import dev.dfd.x360.ui.XPanel
import dev.dfd.x360.ui.XTone
import dev.dfd.xenolith.R
import dev.dfd.xenolith.settings.GameSettingsViewModel
import dev.dfd.xenolith.settings.SettingCatalog
import dev.dfd.xenolith.settings.SettingGroup
import dev.dfd.xenolith.ui.design.GameCover
import dev.dfd.xenolith.ui.design.LocalXdToast
import dev.dfd.xenolith.ui.design.NoteTone
import dev.dfd.xenolith.ui.design.XD_HUB
import dev.dfd.xenolith.ui.design.Xd
import dev.dfd.xenolith.ui.design.XdArea
import dev.dfd.xenolith.ui.design.XdButton
import dev.dfd.xenolith.ui.design.XdButtonKind
import dev.dfd.xenolith.ui.design.XdButtonSize
import dev.dfd.xenolith.ui.design.XdIcons
import dev.dfd.xenolith.ui.design.XdLayout
import dev.dfd.xenolith.ui.design.XdNote
import dev.dfd.xenolith.ui.design.XdSection
import dev.dfd.xenolith.ui.design.XdSectionedScreen
import dev.dfd.xenolith.ui.design.XdSheet
import dev.dfd.xenolith.ui.design.XdSingleScreen
import dev.dfd.xenolith.ui.design.XdText

/**
 * Xenolith per-game override editor: sparse overrides over global defaults, presented in
 * the same panel/card language as the rest of Xenolith with cover art, "Global" vs "Custom"
 * badges, per-option reset, and "Restore all" with undo.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerGameSettingsScreen(
    vm: GameSettingsViewModel,
    gameName: String,
    onBack: () -> Unit,
    titleId: String = "",
    art: Any? = null,
    onOpenDrivers: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val toast = LocalXdToast.current
    val c = Xd.colors
    val overrides by vm.overrides.collectAsStateWithLifecycle()
    val revision by vm.inheritedRevision.collectAsStateWithLifecycle()
    val ready by vm.ready.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val profiles by vm.profilesState.collectAsStateWithLifecycle()
    val preview by vm.profilePreview.collectAsStateWithLifecycle()
    val profileMessage by vm.profileMessage.collectAsStateWithLifecycle()

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_PAUSE -> vm.flush()
                Lifecycle.Event.ON_RESUME -> vm.onResume()
                else -> {}
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs); vm.flush() }
    }

    val title = gameName.ifBlank { stringResource(R.string.lib_per_game_settings) }

    if (!ready) {
        XdSingleScreen(
            title = title,
            subtitle = titleId.takeIf { it.isNotBlank() },
            onBack = onBack,
            headIcon = XdIcons.sliders,
        ) {
            XPanel(Modifier.fillMaxWidth()) {
                XEmpty(error?.let { stringResource(R.string.set_game_config_failed) } ?: stringResource(R.string.xd_game_loading)) {
                    if (error != null) {
                        XdButton(stringResource(R.string.set_retry_save), { vm.onResume() }, kind = XdButtonKind.PRIMARY, size = XdButtonSize.SM)
                    }
                }
            }
        }
        return
    }

    if (error != null) {
        XdSheet(
            onDismiss = vm::clearError,
            title = stringResource(R.string.common_failed),
            actions = {
                XdButton(stringResource(R.string.common_close), vm::clearError, kind = XdButtonKind.GHOST)
                XdButton(stringResource(R.string.set_retry_save), { vm.clearError(); vm.flush() }, kind = XdButtonKind.PRIMARY)
            },
        ) {
            XdNote(stringResource(R.string.set_game_config_failed), tone = NoteTone.ERROR)
        }
    }
    preview?.let { ProfilePreviewDialog(it, onConfirm = vm::confirmPreview, onDismiss = vm::dismissPreview) }
    profileMessage?.let { message ->
        XdSheet(
            onDismiss = vm::clearProfileMessage,
            title = null,
            actions = { XdButton(stringResource(R.string.common_ok), vm::clearProfileMessage, kind = XdButtonKind.PRIMARY) },
        ) {
            Text(profileMessageText(message), style = XdText.body, color = c.fg2)
        }
    }

    val editing = remember(vm, overrides, revision) { GameSettingsEditing(vm, overrides) }
    val resetAll: () -> Unit = {
        val before = vm.resetAll()
        toast.show(context.getString(R.string.xd_set_reset_all_done, title), context.getString(R.string.xd_undo)) { vm.restore(before) }
    }
    var selected by rememberSaveable { mutableStateOf(XD_HUB) }
    val groupSettings = stringResource(R.string.x_game_group_settings)

    val sectionList = buildList {
        val pages = buildList {
            add(Triple("pg:GRAPHICS", R.string.x_set_graphics to XdIcons.monitor, SettingCatalog.globalPages.getValue(dev.dfd.xenolith.settings.GlobalSettingsPage.GRAPHICS)))
            add(Triple("pg:AUDIO", R.string.x_set_audio to XdIcons.speaker, SettingCatalog.globalPages.getValue(dev.dfd.xenolith.settings.GlobalSettingsPage.AUDIO)))
            add(Triple("pg:CONTROLS", R.string.xd_area_controls to XdIcons.gamepad, SettingCatalog.globalPages.getValue(dev.dfd.xenolith.settings.GlobalSettingsPage.CONTROLS)))
            add(Triple("pg:COMPAT", R.string.x_set_compat to XdIcons.shield, SettingCatalog.globalPages.getValue(dev.dfd.xenolith.settings.GlobalSettingsPage.COMPATIBILITY)))
            add(Triple("pg:DRIVERS", R.string.xd_area_drivers to XdIcons.chip, SettingCatalog.globalPages.getValue(dev.dfd.xenolith.settings.GlobalSettingsPage.DRIVERS)))
            add(Triple("pg:SYSTEM", R.string.x_set_system to XdIcons.globe, SettingCatalog.globalPages.getValue(dev.dfd.xenolith.settings.GlobalSettingsPage.SYSTEM)))
            if (dev.dfd.xenolith.BuildConfig.DEBUG) {
                add(Triple("pg:DEBUG", R.string.xd_group_debug to XdIcons.flask, listOf(SettingGroup.DEBUG)))
            }
        }
        for ((id, titleIcon, groups) in pages) {
            val (titleRes, icon) = titleIcon
            val groupKeys = groups.flatMap { SettingCatalog.settings(it) }
                .filter { it.key !in SettingCatalog.hiddenManagedKeys && (dev.dfd.xenolith.BuildConfig.DEBUG || it.key !in SettingCatalog.debugOnlyKeys) }
                .map { it.key }
                .toHashSet()
            val ownCount = overrides.keys.count { it in groupKeys }
            add(
                XdSection(
                    id = id,
                    title = stringResource(titleRes),
                    icon = icon,
                    group = groupSettings,
                    lead = pluralStringResource(R.plurals.set_count, groupKeys.size, groupKeys.size),
                    badge = ownCount.takeIf { it > 0 }?.toString(),
                ) {
                    XdTieredSettings(editing, groups, onOpenDrivers = onOpenDrivers)
                },
            )
        }
    }

    XdSectionedScreen(
        title = title,
        sections = sectionList,
        selected = selected,
        onSelect = { selected = it },
        area = XdArea.GAMES,
        subtitle = listOfNotNull(titleId.takeIf { it.isNotBlank() }, stringResource(R.string.lib_per_game_settings)).joinToString(" · "),
        subtitleMono = titleId.isNotBlank(),
        onBack = { vm.flush(); onBack() },
        headIcon = XdIcons.sliders,
        layout = XdLayout.HUB,
        hubHeader = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                XPanel(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.width(58.dp)) {
                            GameCover(art ?: dev.dfd.xenolith.core.R.drawable.app_icon, title, smart = art == null, radius = 8.dp)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(title, style = XdText.h2, color = c.fg, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (titleId.isNotBlank()) XBadge(titleId.uppercase(), tone = XTone.NEUTRAL)
                                XBadge(
                                    if (overrides.isNotEmpty()) pluralStringResource(R.plurals.xd_set_changed_count, overrides.size, overrides.size)
                                    else stringResource(R.string.x_badge_global),
                                    tone = if (overrides.isNotEmpty()) XTone.ACCENT else XTone.NEUTRAL,
                                )
                            }
                            Text(stringResource(R.string.set_game_note), style = XdText.note, color = c.fg3)
                        }
                    }
                    if (overrides.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            XdButton(
                                stringResource(R.string.x_game_reset_all),
                                resetAll,
                                size = XdButtonSize.SM,
                                kind = XdButtonKind.GHOST,
                                icon = XdIcons.reset,
                            )
                        }
                    }
                }
                if (!profiles.isEmpty) {
                    XCard(Modifier.fillMaxWidth()) {
                        RecommendedProfilesCard(profiles, vm::previewProfile, vm::previewRestore)
                    }
                }
            }
        },
    )
}

/** U02: what a recommended-settings action did, in the shown language. */
@Composable
internal fun profileMessageText(message: GameSettingsViewModel.ProfileMessage): String = when (message) {
    GameSettingsViewModel.ProfileMessage.RestoreFirst -> stringResource(R.string.prof_msg_restore_first)
    is GameSettingsViewModel.ProfileMessage.Applied ->
        pluralStringResource(R.plurals.prof_msg_applied, message.count, message.name, message.count)
    is GameSettingsViewModel.ProfileMessage.Restored -> stringResource(
        if (message.changedSince) R.string.prof_msg_restored_kept else R.string.prof_msg_restored, message.name)
    GameSettingsViewModel.ProfileMessage.Stale -> stringResource(R.string.prof_msg_stale)
}
