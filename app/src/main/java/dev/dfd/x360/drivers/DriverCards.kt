package dev.dfd.x360.drivers

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.dfd.x360.look.panel
import dev.dfd.x360.ui.FacetShape
import xendroid.compose.R
import xendroid.compose.ui.design.Xd
import xendroid.compose.ui.design.XdButton
import xendroid.compose.ui.design.XdButtonKind
import xendroid.compose.ui.design.XdButtonSize
import xendroid.compose.ui.design.XdIcons
import xendroid.compose.ui.design.XdText

/** The top of the Drivers area: your GPU, what to use on it, and the way to get more. */
@Composable
fun DriverRecommendation(gpu: String?, onGet: () -> Unit) {
    val c = Xd.colors
    val family = GpuFamily.of(gpu)
    Row(Modifier.fillMaxWidth().panel(FacetShape(14.dp, 16.dp), c.s1).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(XdIcons.chip, null, Modifier.size(34.dp), tint = c.acc)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(R.string.x_drv_gpu).uppercase(), style = XdText.eyebrow, color = c.fg3)
            Text(gpu ?: "—", style = XdText.h2, color = c.fg, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(stringResource(family.recommendation), style = XdText.bodySm, color = c.fg2)
        }
        if (family != GpuFamily.OTHER) XdButton(stringResource(R.string.x_drv_get), onGet, kind = XdButtonKind.PRIMARY, size = XdButtonSize.SM,
            icon = XdIcons.download)
    }
}

/** Who makes the drivers offered here, for this GPU, credited by name. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DriverCredits(gpu: String?) {
    val c = Xd.colors
    val list = DriverCatalog.forGpu(gpu)
    if (list.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.x_drv_sources).uppercase(), style = XdText.eyebrow, color = c.fg3)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (s in list) Column(Modifier.widthIn(min = 180.dp, max = 300.dp).panel(FacetShape(10.dp, 10.dp), c.s1).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(s.owner, style = XdText.labelSm, color = c.fg, maxLines = 1)
                    if (s.experimental) Text(stringResource(R.string.x_drv_experimental), style = XdText.tiny, color = c.acc)
                }
                Text(DriverCatalog.describe(s, androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language), style = XdText.tiny, color = c.fg3, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
