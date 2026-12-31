// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.drivers

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.x360.look.panel
import dev.dfd.x360.sound.MenuSounds
import dev.dfd.x360.sound.Sfx
import dev.dfd.x360.ui.FacetShape
import dev.dfd.x360.ui.HomeCard
import dev.dfd.x360.ui.HomeCards
import dev.dfd.xenolith.R
import dev.dfd.xenolith.driver.DriverInfo
import dev.dfd.xenolith.driver.DriverRepository
import dev.dfd.xenolith.ui.design.Xd
import dev.dfd.xenolith.ui.design.XdBar
import dev.dfd.xenolith.ui.design.XdButton
import dev.dfd.xenolith.ui.design.XdButtonKind
import dev.dfd.xenolith.ui.design.XdButtonSize
import dev.dfd.xenolith.ui.design.XdIcons
import dev.dfd.xenolith.ui.design.XdText

/** At most this many drivers of a developer are listed (their newest). */
private const val PER_DEVELOPER = 20

/** A developer's drivers as loaded: null while loading, the error when the source could not be read. */
private class DevState(val drivers: List<DriverInfo>?, val error: String? = null)

/**
 * Drivers › Download: the developers who publish drivers for this GPU, each a card with how many
 * drivers it has; one with nothing for this GPU is left out. A card opens that developer's list
 * (newest first, up to 20), each with Install, Use or In use.
 *
 * [sources] are "owner/repo" (the curated ones for the GPU first, then any the user added);
 * [installedPath], [download] and [downloading]/[progress] come from the Drivers screen's state.
 */
@Composable
fun DriverDownloads(
    gpu: String?,
    sources: List<String>,
    current: String,
    installedPath: (DriverInfo) -> String?,
    downloading: String?,
    progress: Int,
    download: (DriverInfo) -> Unit,
) {
    val c = Xd.colors
    val states = remember { mutableStateMapOf<String, DevState>() }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val curated = remember(gpu) { DriverCatalog.forGpu(gpu) }
    val keys = remember(curated, sources) {
        (curated.map { it.key } + sources.filter { s -> curated.none { it.key.equals(s, ignoreCase = true) } }).distinctBy { it.lowercase() }
    }
    // One developer at a time, so GitHub's rate limit is not spent all at once.
    LaunchedEffect(keys) {
        for (key in keys) {
            if (states[key]?.drivers != null) continue
            states[key] = DevState(null)
            val listing = runCatching { DriverRepository.loadDrivers(listOf(key)) }
            states[key] = listing.fold(
                { l -> DevState(l.drivers.sortedByDescending { it.publishedAt }.take(PER_DEVELOPER), l.failures.firstOrNull()?.second) },
                { e -> DevState(emptyList(), e.message) })
        }
    }
    AnimatedContent(open, label = "dev", transitionSpec = {
        (fadeIn(tween(200)) + slideInHorizontally(tween(240)) { if (targetState != null) it / 10 else -it / 10 }) togetherWith fadeOut(tween(90))
    }) { dev ->
        if (dev == null) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val cards = keys.mapNotNull { key ->
                val st = states[key]
                val n = st?.drivers?.size
                if (n == 0) return@mapNotNull null               // nothing for this GPU: not listed
                val cat = DriverCatalog.byKey(key)
                val owner = cat?.owner ?: key.substringBefore('/')
                val note = listOfNotNull(
                    n?.let { stringResource(R.string.x_drv_count, it) } ?: stringResource(R.string.x_drv_loading),
                    cat?.let { DriverCatalog.describe(it, androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language) } ?: stringResource(R.string.x_drv_your_source),
                    if (cat?.experimental == true) stringResource(R.string.x_drv_experimental) else null,
                ).joinToString(" · ")
                HomeCard(key, XdIcons.chip, owner, note)
            }
            HomeCards(cards) { key -> MenuSounds.play(Sfx.OPEN); open = key }
            if (keys.all { states[it]?.drivers?.isEmpty() == true }) Text(stringResource(R.string.x_drv_none_dev), style = XdText.bodySm, color = c.fg3)
        } else Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            val cat = DriverCatalog.byKey(dev)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                XdButton(stringResource(R.string.x_drv_all_devs), { MenuSounds.play(Sfx.BACK); open = null }, kind = XdButtonKind.GHOST,
                    size = XdButtonSize.SM, icon = XdIcons.back)
                Text(cat?.owner ?: dev.substringBefore('/'), style = XdText.h2, color = c.fg, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
            Text(listOfNotNull(cat?.let { DriverCatalog.describe(it, androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language) }, dev).joinToString(" · "),
                style = XdText.tiny, color = c.fg3, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val st = states[dev]
            when {
                st?.drivers == null -> XdBar(0.3f)
                st.drivers.isEmpty() -> Text(st.error ?: stringResource(R.string.x_drv_none_dev), style = XdText.bodySm, color = c.fg3)
                else -> st.drivers.forEachIndexed { i, d ->
                    val installed = installedPath(d)
                    val inUse = installed != null && installed == current
                    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val stacked = maxWidth < 380.dp || fontScale > 1.15f
                        Column(
                            Modifier.fillMaxWidth().panel(FacetShape(10.dp, 10.dp), if (inUse) c.acc.copy(alpha = 0.14f) else c.s1)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(d.version, style = XdText.labelSm.copy(fontSize = 13.sp, lineHeight = 16.sp), color = c.fg, maxLines = 2,
                                        overflow = TextOverflow.Ellipsis)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (i == 0) Text(stringResource(R.string.x_drv_newest), style = XdText.tiny.copy(fontSize = 10.5.sp), color = c.acc, maxLines = 1)
                                        Text(listOfNotNull(d.publishedAt.take(10).ifEmpty { null }, d.name).joinToString(" · "),
                                            style = XdText.tiny.copy(fontSize = 10.5.sp), color = c.fg3, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false))
                                    }
                                }
                                if (!stacked) DriverActionControl(d, installed, inUse, downloading, progress, download)
                            }
                            if (stacked) Box(Modifier.fillMaxWidth()) {
                                DriverActionControl(d, installed, inUse, downloading, progress, download)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverActionControl(
    d: DriverInfo,
    installed: String?,
    inUse: Boolean,
    downloading: String?,
    progress: Int,
    download: (DriverInfo) -> Unit,
) {
    val c = Xd.colors
    when {
        downloading == d.url -> Column(Modifier.width(76.dp)) {
            XdBar(progress / 100f)
            Text("$progress%", style = XdText.tiny, color = c.fg3)
        }
        inUse -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(XdIcons.check, null, Modifier.size(15.dp), tint = c.acc)
            Text(stringResource(R.string.x_drv_in_use), style = XdText.tiny, color = c.acc, maxLines = 1)
        }
        else -> XdButton(
            stringResource(if (installed != null) R.string.x_drv_use else R.string.x_drv_install),
            { download(d) },
            size = XdButtonSize.SM,
            kind = if (installed != null) XdButtonKind.SECONDARY else XdButtonKind.PRIMARY,
            icon = if (installed != null) null else XdIcons.download,
            enabled = downloading == null,
        )
    }
}
