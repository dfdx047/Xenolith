// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.xenolith.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.dfd.x360.look.Brightness
import dev.dfd.x360.look.Look
import dev.dfd.x360.look.LookStore
import dev.dfd.x360.look.LookStyle
import dev.dfd.x360.look.LibraryView
import dev.dfd.x360.welcome.WelcomeFlow
import dev.dfd.x360.welcome.WelcomeHooks
import dev.dfd.x360.welcome.WelcomeStep
import org.junit.Rule
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import dev.dfd.xenolith.AppContainer
import dev.dfd.xenolith.settings.GameSettingsViewModel
import dev.dfd.xenolith.settings.SettingsViewModel
import dev.dfd.xenolith.shots.Fixture
import dev.dfd.xenolith.shots.ShotApp
import dev.dfd.xenolith.shots.shot
import dev.dfd.xenolith.ui.compress.GameCompressViewModel
import dev.dfd.xenolith.ui.design.InputMode
import dev.dfd.xenolith.ui.design.LocalInputMode
import dev.dfd.xenolith.ui.design.LocalXdToast
import dev.dfd.xenolith.ui.design.XdToastState
import dev.dfd.xenolith.ui.drivers.DriversScreen
import dev.dfd.xenolith.ui.library.GameLibraryScreen
import dev.dfd.xenolith.ui.settings.SettingsLinks
import dev.dfd.xenolith.ui.settings.SettingsScreen
import dev.dfd.xenolith.ui.theme.XenolithTheme

/** The new interface (dfd.x360): home, welcome, look settings, drivers, Live, in both orientations. */
object X360Size {
    const val LAND = "pt-w853dp-h480dp-land-night-xhdpi"      // Retroid Pocket 5
    const val PORT = "pt-w480dp-h853dp-port-night-xhdpi"
    const val SMALL = "pt-w360dp-h740dp-port-night-xhdpi"     // a small phone
    const val WIDE = "pt-w914dp-h411dp-land-night-hdpi"       // a 20:9 phone
    const val EN_LAND = "en-w853dp-h480dp-land-night-xhdpi"
    const val ES_SMALL = "es-w360dp-h740dp-port-night-xhdpi"
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = ShotApp::class)
class X360Shots {
    @get:Rule val compose = createComposeRule()

    private fun look(change: (Look) -> Look = { it }) {
        LookStore.update(Fixture.context) { change(Look(welcomed = true, intro = false, stillWallpapers = true)) }
    }

    /** The app as MainActivity frames it: the look's wallpaper behind every screen. */
    private fun app(mode: InputMode = InputMode.TOUCH, content: @Composable () -> Unit) {
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(mode == InputMode.TOUCH)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalInputMode provides mode, LocalXdToast provides XdToastState()) {
                XenolithTheme(mode = mode, backdrop = true) { content() }
            }
        }
        repeat(6) { compose.mainClock.advanceTimeBy(500); Thread.sleep(60) }
    }

    private fun settle() { repeat(4) { compose.mainClock.advanceTimeBy(400); Thread.sleep(60) } }

    private fun home(mode: InputMode = InputMode.TOUCH) {
        val container = AppContainer(Fixture.context)
        val vm = Fixture.library(container)
        val compress = container.gameCompressViewModelFactory().create(GameCompressViewModel::class.java)
        app(mode) {
            GameLibraryScreen(vm, {}, {}, {}, {}, {}, { _, _, _, _ -> }, { _, _ -> }, { _, _ -> }, { _, _ -> }, {}, {}, {}, compress,
                gameSettings = { id -> remember(id) { container.gameSettingsViewModelFactory(id).create(GameSettingsViewModel::class.java) } })
        }
        Fixture.settle()
        settle()
    }

    @Config(qualifiers = X360Size.LAND) @Test fun homeLand() { look(); home(); compose.shot("x360/home-paisagem") }
    @Config(qualifiers = X360Size.PORT) @Test fun homePort() { look(); home(); compose.shot("x360/home-retrato") }
    @Config(qualifiers = X360Size.SMALL) @Test fun homeSmall() { look(); home(); compose.shot("x360/home-pequeno") }
    @Config(qualifiers = X360Size.WIDE) @Test fun homeWide() { look(); home(); compose.shot("x360/home-20x9") }
    @Config(qualifiers = X360Size.LAND) @Test fun homeController() { look(); home(InputMode.CONTROLLER); compose.shot("x360/home-controle") }
    @Config(qualifiers = X360Size.LAND) @Test fun homeList() { look { it.copy(view = LibraryView.LIST) }; home(); compose.shot("x360/home-lista") }
    @Config(qualifiers = X360Size.LAND) @Test fun homeGrid() { look { it.copy(view = LibraryView.GRID) }; home(); compose.shot("x360/home-grade") }
    @Config(qualifiers = X360Size.PORT) @Test fun homeGridPort() { look { it.copy(view = LibraryView.GRID) }; home(); compose.shot("x360/home-grade-retrato") }
    @Config(qualifiers = X360Size.LAND) @Test fun homeDynamicLight() {
        look { it.copy(style = LookStyle.DYNAMIC, brightness = Brightness.LIGHT) }; home(); compose.shot("x360/home-dinamico-claro")
    }
    @Config(qualifiers = X360Size.LAND) @Test fun homeSolidGlass() {
        look { it.copy(style = LookStyle.SOLID, glass = true) }; home(); compose.shot("x360/home-solido-glass")
    }
    @Config(qualifiers = X360Size.LAND) @Test fun homeAmoled() { look { it.copy(amoled = true) }; home(); compose.shot("x360/home-amoled") }
    @Config(qualifiers = X360Size.EN_LAND) @Test fun homeEnglish() { look(); home(); compose.shot("x360/home-ingles") }

    private fun welcome(step: WelcomeStep) {
        LookStore.update(Fixture.context) { Look(welcomed = false, intro = false, stillWallpapers = true) }
        app { WelcomeFlow(hooks = WelcomeHooks(false, emptyList(), null, false, emptyList(), {}, null, null, null, "ChefeMaster117", null, {}), step = step, onStep = {}, onFinish = {}) }
        settle()
    }

    @Config(qualifiers = X360Size.LAND) @Test fun welcomeHello() { welcome(WelcomeStep.HELLO); compose.shot("x360/boas-vindas-paisagem") }
    @Config(qualifiers = X360Size.PORT) @Test fun welcomeHelloPort() { welcome(WelcomeStep.HELLO); compose.shot("x360/boas-vindas-retrato") }
    @Config(qualifiers = X360Size.LAND) @Test fun welcomeLook() { welcome(WelcomeStep.LOOK); compose.shot("x360/boas-vindas-visual") }
    @Config(qualifiers = X360Size.SMALL) @Test fun welcomeLookSmall() { welcome(WelcomeStep.LOOK); compose.shot("x360/boas-vindas-visual-pequeno") }
    @Config(qualifiers = X360Size.LAND) @Test fun welcomeDriver() { welcome(WelcomeStep.DRIVER); compose.shot("x360/boas-vindas-driver") }
    @Config(qualifiers = X360Size.ES_SMALL) @Test fun welcomeSpanish() { welcome(WelcomeStep.HELLO); compose.shot("x360/boas-vindas-espanhol") }

    private fun settings(section: String, mode: InputMode = InputMode.TOUCH) {
        look()
        val container = AppContainer(Fixture.context)
        val vm = container.settingsViewModelFactory().create(SettingsViewModel::class.java)
        Fixture.settle()
        app(mode) { SettingsScreen(vm, onBack = {}, links = SettingsLinks(onDrivers = {}, onGameSettings = {}, gameName = { null }), initialSection = section) }
        settle()
    }

    @Config(qualifiers = X360Size.LAND) @Test fun settingsHome() { settings("hub"); compose.shot("x360/ajustes-inicio") }
    @Config(qualifiers = X360Size.SMALL) @Test fun settingsHomeSmall() { settings("hub"); compose.shot("x360/ajustes-inicio-pequeno") }
    @Config(qualifiers = X360Size.LAND) @Test fun settingsGraphics() { settings("x360:graphics"); compose.shot("x360/ajustes-graficos") }
    @Config(qualifiers = X360Size.LAND) @Test fun settingsSystem() { settings("x360:system"); compose.shot("x360/ajustes-sistema") }
    @Config(qualifiers = X360Size.LAND) @Test fun settingsCompat() { settings("x360:compat"); compose.shot("x360/ajustes-compatibilidade") }
    private fun game(section: String? = null, mode: InputMode = InputMode.TOUCH) {
        look()
        val titleId = "4D5307E6"
        val container = AppContainer(Fixture.context)
        dev.dfd.xenolith.settings.ConfigStore(Fixture.context).editGameConfig(titleId) { h -> h.putInt("GPU", "framerate_limit", 30) }
        val vm = Fixture.library(container)
        val game = Fixture.game(vm, titleId)
        val settings = container.gameSettingsViewModelFactory(titleId).create(GameSettingsViewModel::class.java)
        val global = container.settingsViewModelFactory().create(SettingsViewModel::class.java)
        val patches = container.gamePatchesViewModelFactory(titleId).create(dev.dfd.xenolith.patches.GamePatchesViewModel::class.java)
        val compress = container.gameCompressViewModelFactory().create(GameCompressViewModel::class.java)
        vm.loadDetails(game)
        Fixture.settle()
        app(mode) { dev.dfd.xenolith.ui.game.GameScreen(game, vm, compress, settings, global, patches, dev.dfd.xenolith.ui.game.GameScreenLinks(onBack = {}), initialSection = section) }
        Fixture.settle(20)
        settle()
    }
    @Config(qualifiers = X360Size.LAND) @Test fun gameHome() { game(); compose.shot("x360/jogo") }
    @Config(qualifiers = X360Size.PORT) @Test fun gameHomePort() { game(); compose.shot("x360/jogo-retrato") }
    @Config(qualifiers = X360Size.LAND) @Test fun gameGraphics() { game("x360:graphics"); compose.shot("x360/jogo-graficos") }
    @Config(qualifiers = X360Size.LAND) @Test fun controls() {
        look()
        val container = AppContainer(Fixture.context)
        val vm = container.settingsViewModelFactory().create(SettingsViewModel::class.java)
        val keymap = container.keymapViewModelFactory().create(dev.dfd.xenolith.ui.keymap.KeymapViewModel::class.java)
        Fixture.settle(30)
        app { dev.dfd.xenolith.ui.controls.ControlsScreen(vm, keymap, onBack = {}, links = dev.dfd.xenolith.ui.controls.ControlsLinks()) }
        settle()
        compose.shot("x360/controles")
    }
    @Config(qualifiers = X360Size.LAND) @Test fun profiles() {
        look()
        val container = AppContainer(Fixture.context)
        val vm = container.profileManagerViewModelFactory().create(dev.dfd.xenolith.ui.profile.ProfileManagerViewModel::class.java)
        Fixture.settle(20)
        app { dev.dfd.xenolith.ui.profile.ProfilesScreen(vm, onBack = {}) }
        settle()
        compose.shot("x360/perfis")
    }
    @Config(qualifiers = X360Size.LAND) @Test fun settingsLook() { settings("x360:look"); compose.shot("x360/ajustes-visual") }
    @Config(qualifiers = X360Size.PORT) @Test fun settingsLookPort() { settings("x360:look"); compose.shot("x360/ajustes-visual-retrato") }
    @Config(qualifiers = X360Size.LAND) @Test fun settingsController() { settings("x360:look", InputMode.CONTROLLER); compose.shot("x360/ajustes-controle") }
    @Config(qualifiers = X360Size.LAND) @Test fun settingsHubController() { settings("hub", InputMode.CONTROLLER); settle(); compose.shot("x360/ajustes-inicio-controle") }
    @Config(qualifiers = X360Size.LAND) @Test fun gameController() { game(mode = InputMode.CONTROLLER); settle(); compose.shot("x360/jogo-controle") }

    @Config(qualifiers = X360Size.LAND) @Test fun drivers() {
        look()
        val vm = AppContainer(Fixture.context).settingsViewModelFactory().create(SettingsViewModel::class.java)
        Fixture.settle()
        app { DriversScreen(vm, onBack = {}, onGameSettings = {}, gameName = { null }) }
        settle()
        compose.shot("x360/drivers")
    }

    @Config(qualifiers = X360Size.LAND) @Test fun driversGet() {
        look()
        dev.dfd.xenolith.driver.DriverRepository.fetchForTests = { url ->
            if ("MrPurple" in url || "K11MCH1" in url) """[{"tag_name":"v25.3","name":"Turnip 25.3","published_at":"2026-11-02T10:00:00Z","assets":[
                {"name":"turnip_v25.3_a6xx_a7xx.zip","browser_download_url":"https://example.invalid/a.zip"}]},
                {"tag_name":"v25.2","name":"Turnip 25.2","published_at":"2026-10-01T10:00:00Z","assets":[
                {"name":"turnip_v25.2_a6xx_a7xx.zip","browser_download_url":"https://example.invalid/b.zip"}]}]""" else "[]"
        }
        val vm = AppContainer(Fixture.context).settingsViewModelFactory().create(SettingsViewModel::class.java)
        Fixture.settle()
        app { DriversScreen(vm, onBack = {}, onGameSettings = {}, gameName = { null }, initialSection = "drv:avail") }
        repeat(10) { compose.mainClock.advanceTimeBy(400); Thread.sleep(150) }
        compose.shot("x360/drivers-baixar")
        dev.dfd.xenolith.driver.DriverRepository.fetchForTests = null
    }

    @Config(qualifiers = X360Size.LAND) @Test fun live() { look(); app { dev.dfd.x360.live.LiveScreen() }; compose.shot("x360/live") }
    @Config(qualifiers = X360Size.SMALL) @Test fun liveSmall() { look(); app { dev.dfd.x360.live.LiveScreen() }; compose.shot("x360/live-pequeno") }

    @Config(qualifiers = X360Size.LAND) @Test fun gamerCard() {
        look()
        app {
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.androidxPadding()) {
                dev.dfd.x360.profile.GamerCard("E0300000AAAA0001", "ChefeMaster117", false, "Ativo · P1")
            }
        }
        compose.shot("x360/cartao-jogador")
    }

    @Config(qualifiers = X360Size.LAND) @Test fun macros() {
        look()
        dev.dfd.x360.controls.MacroStore.save(Fixture.context, listOf(
            dev.dfd.x360.controls.Macro(1, "HDK", dev.dfd.x360.controls.MacroMode.ONCE,
                listOf(dev.dfd.x360.controls.MacroStep(listOf(dev.dfd.xenolith.gamepad.Kc.DPAD_DOWN), 60),
                    dev.dfd.x360.controls.MacroStep(listOf(dev.dfd.xenolith.gamepad.Kc.DPAD_RIGHT), 60),
                    dev.dfd.x360.controls.MacroStep(listOf(dev.dfd.xenolith.gamepad.Kc.X), 80))),
            dev.dfd.x360.controls.Macro(2, "TRB", dev.dfd.x360.controls.MacroMode.TURBO,
                listOf(dev.dfd.x360.controls.MacroStep(listOf(dev.dfd.xenolith.gamepad.Kc.A), 66)), x = 0.8f, y = 0.3f),
        ))
        app {
            androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.androidxPadding()) {
                dev.dfd.x360.controls.MacrosSection()
                dev.dfd.x360.controls.SkinPreview(dev.dfd.x360.ui.rememberLook())
            }
        }
        compose.shot("x360/macros")
    }

    private fun androidx.compose.ui.Modifier.androidxPadding() = this.fillMaxSize().padding(24.dp)
}
