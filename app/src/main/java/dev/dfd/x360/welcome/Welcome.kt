// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.welcome

import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.x360.brand.Emblem
import dev.dfd.x360.brand.Wordmark
import dev.dfd.x360.drivers.GpuFamily
import dev.dfd.x360.look.LookStore
import dev.dfd.x360.look.panel
import dev.dfd.x360.sound.MenuSounds
import dev.dfd.x360.sound.Sfx
import dev.dfd.x360.ui.ChoiceCard
import dev.dfd.x360.ui.ControlSkinPicker
import dev.dfd.x360.ui.FacetShape
import dev.dfd.x360.ui.LookOptions
import dev.dfd.x360.ui.SoundOptions
import dev.dfd.x360.ui.StylePicker
import dev.dfd.x360.ui.WallpaperPicker
import dev.dfd.x360.ui.XPanel
import dev.dfd.x360.ui.XTitle
import dev.dfd.x360.ui.lookEditor
import dev.dfd.x360.ui.rememberLook
import dev.dfd.xenolith.R
import dev.dfd.xenolith.core.EmulatorRuntime
import dev.dfd.xenolith.settings.AppLanguage
import dev.dfd.xenolith.settings.AppLanguageStore
import dev.dfd.xenolith.ui.design.NoteTone
import dev.dfd.xenolith.ui.design.Xd
import dev.dfd.xenolith.ui.design.XdButton
import dev.dfd.xenolith.ui.design.XdButtonKind
import dev.dfd.xenolith.ui.design.XdButtonSize
import dev.dfd.xenolith.ui.design.XdIcons
import dev.dfd.xenolith.ui.design.XdNote
import dev.dfd.xenolith.ui.design.XdText
import dev.dfd.xenolith.ui.library.FirstRun
import dev.dfd.xenolith.ui.library.FirstRunStore
import dev.dfd.xenolith.ui.library.GamesStep
import dev.dfd.xenolith.ui.library.LocaleStep
import dev.dfd.xenolith.ui.library.ProfileStep
import dev.dfd.xenolith.ui.library.UseStep
import java.util.Locale

enum class WelcomeStep { HELLO, LOOK, GAMES, DRIVER, CONSOLE, PROFILE, CONTROLS, READY }

/** What the library hands the welcome flow (its folders, scan and profile actions). */
class WelcomeHooks(
    val folderReady: Boolean,
    val folders: List<String>,
    val gamesFound: Int?,
    val scanning: Boolean,
    val covers: List<Any>,
    val onChooseFolder: () -> Unit,
    val onCreateStandard: (() -> Unit)?,
    val onChangeFolder: ((String) -> Unit)?,
    val onRemoveFolder: ((String) -> Unit)?,
    val activeProfile: String?,
    val onCreateProfile: ((String) -> Unit)?,
    val onOpenProfiles: () -> Unit,
)

/**
 * The first screen of a new install: language, look, games, driver, console region, profile and
 * controls, one step at a time over the wallpaper. Everything can be changed later.
 */
@Composable
fun WelcomeFlow(hooks: WelcomeHooks, step: WelcomeStep, onStep: (WelcomeStep) -> Unit, onFinish: () -> Unit) {
    val c = Xd.colors
    val context = LocalContext.current
    val steps = WelcomeStep.entries
    val finish = {
        LookStore.update(context) { it.copy(welcomed = true) }
        FirstRunStore.markDone(context)
        MenuSounds.play(Sfx.LAUNCH)
        onFinish()
    }
    val next = { MenuSounds.play(Sfx.CONFIRM); if (step == steps.last()) finish() else onStep(steps[step.ordinal + 1]) }
    val back = { MenuSounds.play(Sfx.BACK); if (step != steps.first()) onStep(steps[step.ordinal - 1]) }
    BackHandler(enabled = step != steps.first(), onBack = back)
    val primary = remember { FocusRequester() }
    LaunchedEffect(step, c.controller) { if (c.controller) { withFrameNanos { }; runCatching { primary.requestFocus() } } }

    BoxWithConstraints(Modifier.fillMaxSize().background(c.screen).windowInsetsPadding(WindowInsets.safeDrawing)) {
        val wide = maxWidth > maxHeight && maxWidth >= 600.dp
        val body: @Composable (Modifier) -> Unit = { m ->
            AnimatedContent(step, m, label = "step", transitionSpec = {
                val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                (slideInHorizontally(tween(320)) { it / 6 * dir } + fadeIn(tween(320))) togetherWith
                    (slideOutHorizontally(tween(260)) { -it / 6 * dir } + fadeOut(tween(200)))
            }) { s ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    StepContent(s, hooks)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        val buttons: @Composable () -> Unit = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step != steps.first()) XdButton(stringResource(R.string.x_back), back, kind = XdButtonKind.GHOST, icon = XdIcons.chevL)
                Spacer(Modifier.weight(1f))
                if (step != steps.last() && step != steps.first()) XdButton(stringResource(R.string.x_skip), { onStep(WelcomeStep.READY) }, kind = XdButtonKind.GHOST)
                XdButton(stringResource(if (step == steps.last()) R.string.x_start else R.string.x_next), next, kind = XdButtonKind.PRIMARY,
                    size = XdButtonSize.LG, modifier = Modifier.focusRequester(primary))
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                // Left: the mark and the steps as a constellation.
                Column(Modifier.widthIn(max = 280.dp).weight(0.34f).fillMaxHeight().padding(top = 8.dp, start = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Emblem(c.acc, c.acc2, size = 44.dp)
                        Wordmark(c.fg, size = 17.sp, spacing = 0.14f)
                    }
                    StepTrail(step, onStep, Modifier.weight(1f))
                }
                Column(Modifier.weight(0.66f).fillMaxHeight().panel(FacetShape(22.dp, 26.dp), c.s1.copy(alpha = if (c.s1.alpha < 1f) c.s1.alpha else 0.78f))
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    body(Modifier.weight(1f))
                    buttons()
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Emblem(c.acc, c.acc2, size = 34.dp)
                    Column(Modifier.weight(1f)) {
                        Wordmark(c.fg, size = 14.sp, spacing = 0.10f)
                        Text(stringResource(R.string.x_step_of, step.ordinal + 1, steps.size), style = XdText.tiny, color = c.fg3)
                    }
                }
                StepDots(step)
                Column(Modifier.weight(1f).fillMaxWidth().panel(FacetShape(18.dp, 20.dp), c.s1.copy(alpha = if (c.s1.alpha < 1f) c.s1.alpha else 0.80f))
                    .padding(14.dp)) { body(Modifier.weight(1f)) }
                buttons()
            }
        }
    }
}

@Composable
private fun stepName(s: WelcomeStep) = stringResource(when (s) {
    WelcomeStep.HELLO -> R.string.x_w_hello
    WelcomeStep.LOOK -> R.string.x_w_look
    WelcomeStep.GAMES -> R.string.x_w_games
    WelcomeStep.DRIVER -> R.string.x_w_driver
    WelcomeStep.CONSOLE -> R.string.x_w_console
    WelcomeStep.PROFILE -> R.string.x_w_profile
    WelcomeStep.CONTROLS -> R.string.x_w_controls
    WelcomeStep.READY -> R.string.x_w_ready
})

/** The steps down the left side, joined by a measured line; the current one lit. */
@Composable
private fun StepTrail(current: WelcomeStep, onStep: (WelcomeStep) -> Unit, modifier: Modifier) {
    val c = Xd.colors
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (s in WelcomeStep.entries) {
            val done = s.ordinal < current.ordinal
            val now = s == current
            Row(Modifier.fillMaxWidth().panel(FacetShape(10.dp, 8.dp), if (now) c.acc.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent, edge = false)
                .then(if (done) Modifier.clickable { onStep(s) } else Modifier).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Canvas(Modifier.size(12.dp)) {
                    val d = size.width / 2
                    val p = Path().apply { moveTo(d, 0f); lineTo(size.width, d); lineTo(d, size.height); lineTo(0f, d); close() }
                    if (now || done) drawPath(p, if (now) c.acc else c.acc.copy(alpha = 0.55f))
                    else drawPath(p, c.fg3, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
                }
                Text(stepName(s), style = if (now) XdText.label else XdText.labelSm, color = if (now) c.fg else if (done) c.fg2 else c.fg3)
            }
        }
    }
}

@Composable
private fun StepDots(current: WelcomeStep) {
    val c = Xd.colors
    Canvas(Modifier.fillMaxWidth().height(10.dp)) {
        val n = WelcomeStep.entries.size
        val gap = size.width / n
        for (i in 0 until n) {
            val x = gap * i + gap / 2
            val y = size.height / 2
            if (i < n - 1) drawLine(c.line2, Offset(x, y), Offset(x + gap, y), 1.5f)
            val d = if (i == current.ordinal) 5.dp.toPx() else 3.5.dp.toPx()
            val p = Path().apply { moveTo(x, y - d); lineTo(x + d, y); lineTo(x, y + d); lineTo(x - d, y); close() }
            drawPath(p, if (i <= current.ordinal) c.acc else c.fg3)
        }
    }
}

@Composable
private fun ColumnScope.StepContent(s: WelcomeStep, hooks: WelcomeHooks) {
    val look = rememberLook()
    val edit = lookEditor()
    when (s) {
        WelcomeStep.HELLO -> HelloStep()
        WelcomeStep.LOOK -> {
            XTitle(stringResource(R.string.x_w_look), note = stringResource(R.string.x_w_look_note))
            StylePicker(look, edit)
            LookOptions(look, edit)
            XTitle(stringResource(R.string.x_wallpaper))
            WallpaperPicker(look, edit)
            XTitle(stringResource(R.string.x_music))
            SoundOptions(look, edit)
        }
        WelcomeStep.GAMES -> GamesStep(hooks.folderReady, hooks.folders, hooks.gamesFound, hooks.scanning, hooks.covers,
            hooks.onChooseFolder, hooks.onCreateStandard, hooks.onChangeFolder, hooks.onRemoveFolder)
        WelcomeStep.DRIVER -> DriverStep()
        WelcomeStep.CONSOLE -> LocaleStep()
        WelcomeStep.PROFILE -> ProfileStep(hooks.activeProfile, hooks.onCreateProfile, hooks.onOpenProfiles)
        WelcomeStep.CONTROLS -> {
            UseStep()
            XPanel(Modifier.fillMaxWidth()) { ControlSkinPicker(look, edit) }
        }
        WelcomeStep.READY -> ReadyStep()
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun HelloStep() {
    val c = Xd.colors
    val context = LocalContext.current
    val activity = context as? Activity
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Emblem(c.acc, c.acc2, size = 92.dp)
        Text(stringResource(R.string.x_w_hello), style = XdText.hero, color = c.fg, textAlign = TextAlign.Center)
        Text(stringResource(R.string.x_w_hello_note), style = XdText.body, color = c.fg2, textAlign = TextAlign.Center)
    }
    XTitle(stringResource(R.string.x_w_language))
    var current by remember { mutableStateOf(AppLanguageStore.current(context)) }
    val phone = remember { Locale.getDefault().getDisplayLanguage(Locale.getDefault()).replaceFirstChar { it.titlecase() } }
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (lang in AppLanguage.entries) {
            val name = lang.autonym ?: stringResource(R.string.x_w_language_auto, phone)
            ChoiceCard(name, current == lang, {
                current = lang
                activity?.let { AppLanguageStore.set(it, lang) }
            }, Modifier.widthIn(min = 140.dp), icon = XdIcons.globe)
        }
    }
    XTitle(stringResource(R.string.x_w_device))
    val checks = remember { FirstRun.deviceChecks(EmulatorRuntime.gpuDeviceName, Build.SUPPORTED_ABIS.toList(), Build.VERSION.SDK_INT) }
    XPanel(Modifier.fillMaxWidth()) {
        for (check in checks) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(if (check.status == FirstRun.Status.OK) XdIcons.check else XdIcons.warn, null, Modifier.size(18.dp),
                    tint = when (check.status) { FirstRun.Status.OK -> c.ok; FirstRun.Status.WARNING -> c.warn; FirstRun.Status.BLOCKED -> c.nothing })
                Text(check.title, style = XdText.label, color = c.fg)
                Text(check.arg ?: check.detail, style = XdText.bodySm, color = c.fg2, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DriverStep() {
    val c = Xd.colors
    val gpu = remember { EmulatorRuntime.gpuDeviceName }
    val family = remember(gpu) { GpuFamily.of(gpu) }
    XTitle(stringResource(R.string.x_w_driver), note = stringResource(R.string.x_w_driver_note))
    XPanel(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(XdIcons.chip, null, Modifier.size(26.dp), tint = c.acc)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.x_drv_gpu), style = XdText.tiny, color = c.fg3)
                Text(gpu ?: "—", style = XdText.h2, color = c.fg)
            }
        }
        XdNote(stringResource(family.recommendation), tone = NoteTone.INFO, icon = XdIcons.star)
    }
    XPanel(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.x_drv_recommended), style = XdText.cardHead, color = c.fg3)
        Text(stringResource(R.string.x_drv_system), style = XdText.label, color = c.fg)
        Text(stringResource(R.string.x_drv_system_note), style = XdText.note, color = c.fg3)
        family.customFamily?.let { Text(stringResource(it) + " · " + stringResource(R.string.x_drv_experimental), style = XdText.note, color = c.fg2) }
    }
}

@Composable
private fun ReadyStep() {
    val c = Xd.colors
    Column(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Emblem(c.acc, c.acc2, size = 110.dp)
        Text(stringResource(R.string.x_w_ready), style = XdText.hero, color = c.fg, textAlign = TextAlign.Center)
        Text(stringResource(R.string.x_w_ready_note), style = XdText.body, color = c.fg2, textAlign = TextAlign.Center)
    }
}
