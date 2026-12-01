package dev.dfd.x360.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import xendroid.compose.ui.design.InputMode
import xendroid.compose.ui.design.Xd
import xendroid.compose.ui.design.XdSwitch
import xendroid.compose.ui.design.XdText
import xendroid.compose.ui.design.XdTheme

@Composable
private fun AdaptiveKitPreviewContent() {
    var checked by remember { mutableStateOf(true) }
    var expanded by remember { mutableStateOf(true) }
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        XOptionRow(
            title = "Vertical sync and frame pacing",
            summary = "Sync output frames to the display refresh",
            badge = "Global",
            helpText = "Detailed explanation behind the help button for testing layout wrapping.",
        ) {
            XdSwitch(checked, { checked = it })
        }
        XCollapsibleSection(
            title = "Opções avançadas",
            expanded = expanded,
            onToggle = { expanded = !expanded },
            badge = "4",
        ) {
            Text("Preview item", style = XdText.bodySm, color = Xd.colors.fg2)
        }
    }
}

@Preview(name = "Phone 360dp", widthDp = 360)
@Preview(name = "Phone 412dp", widthDp = 412)
@Preview(name = "Small Tablet 600dp", widthDp = 600)
@Preview(name = "Tablet 840dp", widthDp = 840)
@Composable
private fun AdaptiveKitMultiWidthPreview() {
    XdTheme(mode = InputMode.TOUCH) {
        AdaptiveKitPreviewContent()
    }
}
