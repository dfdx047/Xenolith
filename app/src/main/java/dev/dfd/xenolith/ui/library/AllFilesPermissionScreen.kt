// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.xenolith.ui.library

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.dfd.xenolith.R
import dev.dfd.xenolith.core.AllFilesAccess
import dev.dfd.xenolith.ui.design.NoteTone
import dev.dfd.xenolith.ui.design.Xd
import dev.dfd.xenolith.ui.design.XdButton
import dev.dfd.xenolith.ui.design.XdButtonKind
import dev.dfd.xenolith.ui.design.XdButtonSize
import dev.dfd.xenolith.ui.design.XdCard
import dev.dfd.xenolith.ui.design.XdIcons
import dev.dfd.xenolith.ui.design.XdNote
import dev.dfd.xenolith.ui.design.XdSingleScreen
import dev.dfd.xenolith.ui.design.XdText

/** Deferred storage action to execute automatically once All Files Access is granted. */
enum class PendingStorageAction {
    BROWSE_ADD,
    CREATE_STANDARD,
    CHANGE_FOLDER,
}

@Stable
class StorageGateController(
    private val getPending: () -> PendingStorageAction?,
    private val setPending: (PendingStorageAction?) -> Unit,
    private val getPath: () -> String?,
    private val setPath: (String?) -> Unit,
    private val getAwaiting: () -> Boolean,
    private val setAwaiting: (Boolean) -> Unit,
    private val getDenied: () -> Boolean,
    private val setDenied: (Boolean) -> Unit,
    private val execute: (PendingStorageAction, String?) -> Unit,
) {
    val isVisible: Boolean get() = getPending() != null
    val isDenied: Boolean get() = getDenied()

    fun request(action: PendingStorageAction, changePath: String? = null) {
        if (AllFilesAccess.isGranted()) {
            execute(action, changePath)
            return
        }
        setPending(action)
        setPath(changePath)
        setDenied(false)
        setAwaiting(false)
    }

    fun openSettings(context: Context) {
        setAwaiting(true)
        AllFilesAccess.requestAccess(context)
    }

    fun cancel() {
        setPending(null)
        setPath(null)
        setDenied(false)
        setAwaiting(false)
    }

    fun onStart() {
        val action = getPending() ?: return
        if (AllFilesAccess.isGranted()) {
            val path = getPath()
            cancel()
            execute(action, path)
        } else if (getAwaiting()) {
            setAwaiting(false)
            setDenied(true)
        }
    }
}

@Composable
fun rememberStoragePermissionGate(
    onExecute: (PendingStorageAction, String?) -> Unit,
): StorageGateController {
    val latestExecute by rememberUpdatedState(onExecute)
    var pendingRaw by rememberSaveable { mutableStateOf<String?>(null) }
    var path by rememberSaveable { mutableStateOf<String?>(null) }
    var awaiting by rememberSaveable { mutableStateOf(false) }
    var denied by rememberSaveable { mutableStateOf(false) }

    val controller = remember {
        StorageGateController(
            getPending = { pendingRaw?.let { runCatching { PendingStorageAction.valueOf(it) }.getOrNull() } },
            setPending = { pendingRaw = it?.name },
            getPath = { path },
            setPath = { path = it },
            getAwaiting = { awaiting },
            setAwaiting = { awaiting = it },
            getDenied = { denied },
            setDenied = { denied = it },
            execute = { a, p -> latestExecute(a, p) },
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) controller.onStart()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return controller
}

/**
 * Xenolith-styled rationale and retry flow shown before launching Android's "All files access"
 * settings page so users understand why real POSIX paths are required and land directly in the
 * folder picker once granted.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AllFilesPermissionScreen(
    denied: Boolean,
    onOpenSettings: () -> Unit,
    onCancel: () -> Unit,
) {
    BackHandler(onBack = onCancel)
    val c = Xd.colors
    XdSingleScreen(
        title = stringResource(R.string.x_perm_all_files_title),
        subtitle = stringResource(R.string.x_perm_all_files_sub),
        onBack = onCancel,
        headIcon = XdIcons.folder,
        showNav = false,
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.fillMaxWidth().widthIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (denied) {
                    XdNote(
                        text = stringResource(R.string.x_perm_denied_note),
                        tone = NoteTone.WARN,
                    )
                }
                XdCard(
                    title = stringResource(if (denied) R.string.x_perm_denied_card_title else R.string.x_perm_rationale_title),
                    icon = XdIcons.folder,
                ) {
                    Text(
                        stringResource(R.string.x_perm_rationale_body),
                        style = XdText.bodySm,
                        color = c.fg2,
                    )
                    Text(
                        stringResource(R.string.x_perm_settings_hint),
                        style = XdText.note,
                        color = c.fg3,
                    )
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    XdButton(
                        text = stringResource(if (denied) R.string.x_perm_retry_btn else R.string.x_perm_open_settings),
                        onClick = onOpenSettings,
                        kind = XdButtonKind.PRIMARY,
                        size = XdButtonSize.LG,
                        icon = XdIcons.folder,
                    )
                    XdButton(
                        text = stringResource(if (denied) R.string.common_back else R.string.x_perm_not_now),
                        onClick = onCancel,
                        kind = XdButtonKind.GHOST,
                        size = XdButtonSize.LG,
                    )
                }
            }
        }
    }
}
