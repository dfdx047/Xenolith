package dev.dfd.xenolith.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import dev.dfd.xenolith.settings.SettingGroup
import dev.dfd.xenolith.settings.SettingLevel
import dev.dfd.xenolith.shots.Phone
import dev.dfd.xenolith.shots.app
import dev.dfd.xenolith.shots.shot
import dev.dfd.xenolith.ui.design.InputMode
import dev.dfd.xenolith.ui.design.XdArea
import dev.dfd.xenolith.ui.design.XdIcons
import dev.dfd.xenolith.ui.design.XdSection
import dev.dfd.xenolith.ui.design.XdSectionedScreen
import dev.dfd.xenolith.ui.settings.MapSettingsEditing
import dev.dfd.xenolith.ui.settings.SettingsPanelState
import dev.dfd.xenolith.ui.settings.XdSettingsPanel
import dev.dfd.xenolith.ui.settings.groupIcon
import dev.dfd.xenolith.ui.settings.groupTitle

/** The settings rows and panel of the redesign, in both modes, with values in memory. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsPanelShots {
    @get:Rule val compose = createComposeRule()

    private fun panel(mode: InputMode, name: String) {
        val editing = MapSettingsEditing(forGame = true,
            global = mutableMapOf("Display|postprocess_scaling_and_sharpening" to "fsr"),
            own = mutableMapOf("GPU|framerate_limit" to "30", "GPU|anisotropic_override" to "5"))
        compose.app(mode) {
            var tick by remember { mutableIntStateOf(0) }
            val state = remember { SettingsPanelState(SettingLevel.ADVANCED) }
            val sections = SettingGroup.entries.map { g ->
                XdSection("set:$g", groupTitle(g), groupIcon(g), group = "Ajustes deste jogo") {
                    tick.let {}
                    XdSettingsPanel(editing, state, group = g, gameName = "Halo 3")
                }
            }
            XdSectionedScreen("Halo 3", sections, "set:IMAGE", {}, area = XdArea.GAMES, subtitle = "4D5307E6 · Media 7A1C3E52",
                subtitleMono = true, onBack = {}, headIcon = XdIcons.gear)
        }
        compose.shot(name)
    }

    @Config(qualifiers = Phone.LAND) @Test fun touch() = panel(InputMode.TOUCH, "dev/settings-panel-b")
    @Config(qualifiers = Phone.LAND) @Test fun controller() = panel(InputMode.CONTROLLER, "dev/settings-panel-c")
    @Config(qualifiers = Phone.PORT) @Test fun touchPortrait() = panel(InputMode.TOUCH, "dev/settings-panel-b-port")
}
