// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dfd.x360.brand.Emblem
import dev.dfd.x360.look.panel
import dev.dfd.x360.ui.FacetShape
import dev.dfd.x360.ui.XTitle
import dev.dfd.xenolith.R
import dev.dfd.xenolith.ui.design.LocalXdNavigator
import dev.dfd.xenolith.ui.design.Xd
import dev.dfd.xenolith.ui.design.XdArea
import dev.dfd.xenolith.ui.design.XdIcons
import dev.dfd.xenolith.ui.design.XdSingleScreen
import dev.dfd.xenolith.ui.design.XdText
import dev.dfd.xenolith.ui.profile.ProfileAvatar

/**
 * Xbox Live and achievements: the gamer card, gamerscore, achievements and friends. The layout
 * is in place; the data (the guest's achievement tables, a Live service) arrives in a later update.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveScreen() {
    val c = Xd.colors
    val gamertag = LocalXdNavigator.current.gamertag
    XdSingleScreen(title = stringResource(R.string.x_live_title), area = XdArea.PROFILES, headIcon = XdIcons.spark) { LiveBody() }
}

/** The Live part, also shown as a section of Profiles. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveBody() {
    val c = Xd.colors
    val gamertag = LocalXdNavigator.current.gamertag
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Gamer card
            Row(Modifier.widthIn(min = 260.dp, max = 420.dp).panel(FacetShape(16.dp, 18.dp), c.s1).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ProfileAvatar("", gamertag ?: "?", false, 64.dp)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.x_live_card).uppercase(), style = XdText.eyebrow, color = c.fg3)
                    Text(gamertag ?: "—", style = XdText.h2, color = c.fg, maxLines = 1)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Emblem(c.acc, c.acc2, size = 16.dp)
                        Text("0  ${stringResource(R.string.x_live_gamerscore)}", style = XdText.labelSm, color = c.acc)
                    }
                }
            }
            Stat(XdIcons.spark, stringResource(R.string.x_live_achievements), "0")
            Stat(XdIcons.user, stringResource(R.string.x_live_friends), "0")
        }
        XTitle(stringResource(R.string.x_live_recent))
        Box(Modifier.fillMaxWidth().panel(FacetShape(14.dp, 14.dp), c.s1).padding(20.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Emblem(c.acc, c.acc2, size = 54.dp, glow = 0.6f)
                Text(stringResource(R.string.x_live_none), style = XdText.label, color = c.fg)
                Text(stringResource(R.string.x_live_note), style = XdText.bodySm, color = c.fg3, modifier = Modifier.widthIn(max = 460.dp))
                Text(stringResource(R.string.x_soon).uppercase(), style = XdText.eyebrow.copy(fontSize = 10.sp), color = c.acc)
            }
        }
    }
}

@Composable
private fun Stat(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    val c = Xd.colors
    Column(Modifier.widthIn(min = 130.dp).panel(FacetShape(14.dp, 14.dp), c.s1).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, Modifier.size(22.dp), tint = c.acc)
        Text(value, style = XdText.h1, color = c.fg)
        Text(label, style = XdText.tiny, color = c.fg3, maxLines = 1)
    }
}
