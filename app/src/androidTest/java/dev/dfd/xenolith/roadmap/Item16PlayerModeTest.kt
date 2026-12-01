package dev.dfd.xenolith.roadmap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import dev.dfd.xenolith.R
import dev.dfd.xenolith.core.EmulatorRuntime
import dev.dfd.xenolith.core.PresentationState
import dev.dfd.xenolith.settings.ConfigStore
import dev.dfd.xenolith.settings.FpsConfigSnapshot
import dev.dfd.xenolith.settings.GameSettingsRepository
import dev.dfd.xenolith.settings.GameSettingsViewModel
import dev.dfd.xenolith.settings.Setting
import dev.dfd.xenolith.settings.SettingsRepository
import dev.dfd.xenolith.settings.SettingsSchema
import dev.dfd.xenolith.settings.SettingsViewModel
import dev.dfd.xenolith.settings.UiMode
import dev.dfd.xenolith.settings.UiModeStore
import dev.dfd.xenolith.ui.ingame.InGameMenu
import dev.dfd.xenolith.ui.ingame.InGameMenuState
import dev.dfd.xenolith.ui.ingame.InGamePage
import dev.dfd.xenolith.ui.ingame.InGameMenuModel
import dev.dfd.xenolith.ui.settings.PerGameSettingsScreen
import dev.dfd.xenolith.ui.settings.SettingsScreen
import dev.dfd.xenolith.ui.theme.XenolithTheme

/**
 * Roadmap item 16 (L02, Player mode): Settings → "Switch to Player" leaves one section of the 19
 * settings a player changes; a value changed there is the same one Developer shows, and an
 * advanced setting changed before keeps its value. The in-game menu in Player has no Win-FG,
 * LSFG, ADPF hints, host submissions, background pause or sustained performance (Developer has
 * them); a game's own settings follow the mode.
 *
 * Left for the phone: the in-game menu inside a running game (group C).
 */
@RunWith(AndroidJUnit4::class)
class Item16PlayerModeTest {
    @get:Rule val compose = createComposeRule()

    private val context = Device.context
    private val fps = SettingsSchema.byKey.getValue("GPU|framerate_limit") as Setting.ListChoice
    private val validation = SettingsSchema.byKey.getValue("Vulkan|vulkan_validation") as Setting.Bool
    private lateinit var global: File
    private var saved: ByteArray? = null

    @Before fun setUp() {
        Device.requireTestPackage()
        EmulatorRuntime.ensureLoaded()
        val store = ConfigStore(context)
        global = store.globalConfigFile()
        saved = global.takeIf { it.isFile }?.readBytes()
        store.editLiveConfig { it.putSetting(fps, "60"); it.putSetting(validation, "true") }
        UiModeStore.write(context, UiMode.DEVELOPER)
    }

    @After fun tearDown() {
        saved?.let { global.writeBytes(it) }
        UiModeStore.write(context, UiMode.DEVELOPER)
    }

    private fun live(s: Setting): String? = ConfigStore(context).openLiveSnapshot().let { h ->
        try { h.getString(s.section, s.name) } finally { h.closeDiscard() }
    }

    private fun waitForText(text: String) = compose.waitUntil(20_000) {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    @Test fun playerShowsTheEssentialsAndEveryValueIsKept() {
        val vm = SettingsViewModel(SettingsRepository(ConfigStore(context)))
        compose.setContent { XenolithTheme { SettingsScreen(vm, onBack = {}) } }
        val toPlayer = Device.string(R.string.set_to_player)
        waitForText(toPlayer)
        compose.onNodeWithText(toPlayer).performClick()
        assertEquals(UiMode.PLAYER, UiModeStore.read(context))

        val essentials = Device.string(R.string.set_cat_essentials)
        compose.onNodeWithText(essentials).assertIsDisplayed()
        compose.onNodeWithText(Device.plural(R.plurals.set_count, 23, 23), substring = true).assertIsDisplayed()
        compose.onAllNodesWithText("GPU").assertCountEquals(0)
        compose.onAllNodesWithText("Vulkan").assertCountEquals(0)

        // The frame limit, changed in Essentials.
        compose.onNodeWithText(essentials).performClick()
        compose.onNodeWithText(Device.string(R.string.set_framerate_limit)).performClick()
        val label30 = fps.options.first { it.value == "30" }.label
        compose.onNode(hasScrollAction() and hasAnyAncestor(isDialog())).performScrollToNode(hasText(label30))
        compose.onNodeWithText(label30).performClick()
        compose.waitUntil(10_000) { vm.currentListValue(fps) == "30" }
        compose.onNodeWithContentDescription(Device.string(R.string.set_back_sections)).performClick()

        // Developer again: the same value under GPU; the advanced setting kept its own.
        val toDeveloper = Device.string(R.string.set_to_developer)
        waitForText(toDeveloper)
        compose.onNodeWithText(toDeveloper).performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("GPU"))
        compose.onNodeWithText("GPU").performClick()
        compose.onNode(hasText(Device.string(R.string.set_framerate_limit)) and hasText(label30)).assertExists()
        vm.flush()
        assertEquals("30", live(fps))
        assertEquals("true", live(validation))
    }

    @Test fun aGamesSettingsFollowTheMode() {
        UiModeStore.write(context, UiMode.PLAYER)
        val vm = GameSettingsViewModel(GameSettingsRepository(ConfigStore(context), "4D5309C9"))
        compose.setContent { XenolithTheme { PerGameSettingsScreen(vm, gameName = "Roadmap", onBack = {}) } }
        waitForText(Device.string(R.string.set_cat_essentials))
        compose.onAllNodesWithText("GPU").assertCountEquals(0)
        compose.onAllNodesWithText("Vulkan").assertCountEquals(0)
    }

    @Test fun theInGameMenuInPlayerHasNoEngineOptions() {
        var state by mutableStateOf(InGameMenuState(open = true, developer = false, advanced = InGamePage.entries.toSet()))
        compose.setContent { XenolithTheme { Menu(state) } }
        val developerOnly = mapOf(
            InGamePage.GRAPHICS to listOf(R.string.menu_t_winfg, R.string.menu_t_lsfg, R.string.menu_t_lsfg_multiplier,
                R.string.menu_import_lsfg, R.string.menu_clear_lsfg),
            InGamePage.SYSTEM to listOf(R.string.menu_t_sustained, R.string.menu_hints, R.string.menu_background),
            InGamePage.CONTROLS to listOf(R.string.menu_unbuffered_title),
        ).mapValues { (_, ids) -> ids.map { Device.string(it) } }
        for (developer in listOf(false, true)) {
            for ((page, labels) in developerOnly) {
                state = state.copy(page = page, developer = developer)
                compose.waitForIdle()
                labels.forEach { label ->
                    compose.onAllNodesWithText(label).assertCountEquals(if (developer) 1 else 0)
                }
            }
        }
        // Player: Image keeps "More options" (dither, colour filter, stretch); Performance has none.
        state = InGameMenuState(open = true, developer = false, page = InGamePage.GRAPHICS)
        compose.onNodeWithText(Device.string(R.string.menu_more_options, 3)).assertExists()
        state = InGameMenuState(open = true, developer = false, page = InGamePage.SYSTEM, advanced = setOf(InGamePage.SYSTEM))
        compose.waitForIdle()
        compose.onAllNodesWithText(Device.string(R.string.menu_fewer_options)).assertCountEquals(0)
    }
}

/** The in-game menu as the game process shows it, with a game's ordinary state. */
@Composable
internal fun Menu(state: InGameMenuState, sessionInfo: String = "") = InGameMenu(
    state = state, model = InGameMenuModel(notes = mapOf(InGamePage.SESSION to listOf(sessionInfo))),
    onPage = {}, onSelect = {}, onAction = {}, onAdjust = { _, _ -> }, onChoose = { _, _ -> }, onSet = { _, _ -> },
    onLogChoice = {}, onQuitChoice = {},
)
