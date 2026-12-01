package dev.dfd.xenolith.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.dfd.xenolith.ui.design.InputMode
import dev.dfd.xenolith.ui.design.InputModePref
import dev.dfd.xenolith.ui.design.InputModeStore
import dev.dfd.xenolith.ui.design.ProvideXdNavigation
import dev.dfd.xenolith.ui.design.XdArea
import dev.dfd.xenolith.ui.design.XdNavigator
import dev.dfd.xenolith.ui.design.XdShortcut
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.dfd.xenolith.AppContainer
import dev.dfd.xenolith.gamepad.GamepadController
import dev.dfd.xenolith.gamepad.GamepadEditorScreen
import dev.dfd.xenolith.settings.GameSettingsViewModel
import dev.dfd.xenolith.settings.SettingsViewModel
import dev.dfd.xenolith.ui.compress.GameCompressViewModel
import dev.dfd.xenolith.ui.content.ContentManagerViewModel
import dev.dfd.xenolith.ui.content.ContentScreen
import dev.dfd.xenolith.ui.content.InstallContentViewModel
import dev.dfd.xenolith.ui.content.InstallContentScreen
import dev.dfd.xenolith.ui.library.GameLibraryScreen
import dev.dfd.xenolith.ui.library.GameLibraryViewModel
import dev.dfd.xenolith.ui.settings.PerGameSettingsScreen
import dev.dfd.xenolith.ui.settings.SettingsScreen
import dev.dfd.xenolith.ui.about.AboutScreen
import dev.dfd.xenolith.ui.keymap.KeymapScreen
import dev.dfd.xenolith.ui.keymap.KeymapViewModel
import dev.dfd.xenolith.ui.profile.ProfileManagerViewModel
import dev.dfd.xenolith.ui.profile.ProfilesScreen
import dev.dfd.xenolith.patches.GamePatchesViewModel
import dev.dfd.xenolith.ui.patches.GamePatchesScreen
import dev.dfd.xenolith.ui.saves.SaveManagerViewModel
import dev.dfd.xenolith.ui.saves.SaveManagerScreen
import dev.dfd.xenolith.ui.diagnostics.DiagnosticsScreen

object Routes {
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
    const val KEYMAP = "keymap"
    const val ABOUT = "about"
    const val PROFILES = "profiles"
    const val GAMEPAD_EDITOR = "gamepad_editor"
    // "$PER_GAME_SETTINGS/{titleId}?name={name}&format={format}&uri={uri}"
    const val PER_GAME_SETTINGS = "per_game_settings"
    // "$GAME_PATCHES/{titleId}?name={name}"
    const val GAME_PATCHES = "game_patches"
    // "$CONTENT_MANAGER/{titleId}?name={name}"
    const val CONTENT_MANAGER = "content_manager"
    const val INSTALL_CONTENT = "install_content"
    /** Lote 5: the Content area, "$CONTENT?section={section}" (every game's content). */
    const val CONTENT = "content"
    const val SAVES = "saves"
    const val DIAGNOSTICS = "diagnostics"
    const val CONTROLLER_TEST = "controller_test"
    // "$GAME?key={key}&section={section}": the game sheet, by the game's launch path
    const val GAME = "game"
    /** Batch 1: the drivers area (installed, downloads, sources, Turnip flags). */
    const val DRIVERS = "drivers"
    /** The Controls area (lote 3): its tools are the routes above. */
    const val CONTROLS = "controls"
    /** dfd.x360: Xbox Live and achievements. */
    const val LIVE = "live"
    /** Lote 6: app updates (channel, version, the offered update and its steps). */
    const val UPDATES = "updates"
    /** Game folders screen reachable from Settings and the controller Start menu (#133). */
    const val GAME_FOLDERS = "game_folders"
}

/** The game sheet's route for [game], opened at [section] (null: the overview). */
fun gameRoute(game: dev.dfd.xenolith.data.Game, section: String? = null): String =
    "${Routes.GAME}?key=${Uri.encode(game.stableId)}" + (section?.let { "&section=${Uri.encode(it)}" } ?: "")

private fun NavBackStackEntry.backOnce(nav: NavController): () -> Unit = {
    if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) nav.popBackStack()
}

@Composable
fun AppNavHost(container: AppContainer) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val mode = dev.dfd.xenolith.ui.design.LocalInputMode.current
    // Collections is the library's own area: the library entry stays, its filter changes.
    var collectionsArea by rememberSaveable { mutableStateOf(false) }
    // One-shot requests the library consumes: a counter kept its value, so every return to the
    // library started the filter over and (after About) reopened the setup assistant.
    var areaReset by remember { mutableStateOf(false) }
    var gamertag by remember { mutableStateOf<String?>(null) }
    // About asks for the setup assistant again: the library opens it once.
    var assistantRequested by remember { mutableStateOf(false) }
    val navigator = remember(nav, mode) {
        object : XdNavigator {
            /** A top-level area: one entry above the library, never a stack of them. */
            private fun top(route: String) {
                if (nav.currentDestination?.route == route) return
                nav.navigate(route) {
                    popUpTo(Routes.LIBRARY) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            override fun area(area: XdArea) = when (area) {
                XdArea.GAMES, XdArea.COLLECTIONS -> {
                    collectionsArea = area == XdArea.COLLECTIONS
                    areaReset = true
                    nav.popBackStack(Routes.LIBRARY, inclusive = false)
                    Unit
                }
                XdArea.CONTENT -> top(Routes.CONTENT)
                XdArea.LIVE -> top(Routes.LIVE)
                XdArea.PROFILES -> top(Routes.PROFILES)
                XdArea.CONTROLS -> top(Routes.CONTROLS)
                XdArea.DRIVERS -> top(Routes.DRIVERS)
                XdArea.SETTINGS -> top(Routes.SETTINGS)
            }
            override fun shortcut(shortcut: XdShortcut) = when (shortcut) {
                XdShortcut.FOLDERS -> top(Routes.GAME_FOLDERS)
                XdShortcut.DIAGNOSTICS -> top("${Routes.DIAGNOSTICS}?title=")
                XdShortcut.ABOUT -> top(Routes.ABOUT)
            }
            override val gamertag: String? get() = gamertag
            override fun toggleInputMode() = InputModeStore.write(context,
                if (mode == InputMode.CONTROLLER) InputModePref.TOUCH else InputModePref.CONTROLLER)
        }
    }
    ProvideXdNavigation(navigator, remember { dev.dfd.xenolith.gamepad.MenuButtonPrefs.swapConfirm(context) }) {
    // dfd.x360: short, layer-only transitions (the default is a 700 ms cross-fade of two whole
    // screens): the new screen rises in slightly scaled, the old one fades out quickly.
    NavHost(navController = nav, startDestination = Routes.LIBRARY,
        enterTransition = {
            androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(230, delayMillis = 40, easing = androidx.compose.animation.core.LinearOutSlowInEasing)) +
                androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(280, easing = androidx.compose.animation.core.FastOutSlowInEasing), initialScale = 0.965f)
        },
        exitTransition = { androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)) },
        popEnterTransition = {
            androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, delayMillis = 30)) +
                androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing), initialScale = 1.03f)
        },
        popExitTransition = {
            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)) +
                androidx.compose.animation.scaleOut(androidx.compose.animation.core.tween(180), targetScale = 0.97f)
        },
    ) {
        composable(Routes.LIBRARY) { libraryEntry ->
            val vm: GameLibraryViewModel =
                viewModel(factory = container.libraryViewModelFactory())
            val compressVm: GameCompressViewModel =
                viewModel(factory = container.gameCompressViewModelFactory())
            // Guard against duplicate navigation: the library entry drops below RESUMED after the
            // first navigate, so a racy second navigate from the same event is a no-op.
            val navigateOnce: (String) -> Unit = { route ->
                if (libraryEntry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    nav.navigate(route)
                }
            }
            val profile by vm.activeProfile.collectAsStateWithLifecycle()
            LaunchedEffect(profile) { gamertag = profile }
            // The first-run assistant creates the first profile through it.
            val profiles: ProfileManagerViewModel = viewModel(factory = container.profileManagerViewModelFactory())
            GameLibraryScreen(
                viewModel = vm,
                compressVm = compressVm,
                onOpenGame = { game, section -> navigateOnce(gameRoute(game, section)) },
                gameSettings = { titleId -> viewModel(key = "panel-settings-$titleId", factory = container.gameSettingsViewModelFactory(titleId)) },
                collectionsArea = collectionsArea,
                areaReset = areaReset,
                onAreaHandled = { areaReset = false },
                onOpenSettings = { navigateOnce(Routes.SETTINGS) },
                onOpenKeymap = { navigateOnce(Routes.KEYMAP) },
                onOpenAbout = { navigateOnce(Routes.ABOUT) },
                onOpenProfiles = { navigateOnce(Routes.PROFILES) },
                onOpenTouchControls = { navigateOnce(Routes.GAMEPAD_EDITOR) },
                onOpenPerGameSettings = { titleId, name, format, launchUri ->
                    navigateOnce(
                        "${Routes.PER_GAME_SETTINGS}/$titleId" +
                            "?name=${Uri.encode(name)}" +
                            "&format=${format.name}" +
                            "&uri=${Uri.encode(launchUri)}"
                    )
                },
                onOpenGamePatches = { titleId, name ->
                    navigateOnce("${Routes.GAME_PATCHES}/$titleId?name=${Uri.encode(name)}")
                },
                onOpenContentManager = { titleId, name ->
                    navigateOnce("${Routes.CONTENT_MANAGER}/$titleId?name=${Uri.encode(name)}")
                },
                onOpenSaves = { titleId, name ->
                    navigateOnce("${Routes.SAVES}/$titleId?name=${Uri.encode(name)}")
                },
                onOpenDiagnostics = { titleId ->
                    navigateOnce("${Routes.DIAGNOSTICS}?title=${titleId.orEmpty()}")
                },
                onOpenInstallContent = { navigateOnce("${Routes.CONTENT}?section=${dev.dfd.xenolith.ui.content.ContentSections.INSTALL}") },
                onInstallFromDisc = { path ->
                    navigateOnce("${Routes.INSTALL_CONTENT}?src=" + Uri.encode(path))
                },
                onOpenControllerTest = { navigateOnce(Routes.CONTROLLER_TEST) },
                onOpenUpdates = { navigateOnce(Routes.UPDATES) },
                onCreateProfile = { tag ->
                    val locale = java.util.Locale.getDefault().let { dev.dfd.xenolith.ui.library.FirstRun.guestLocale(it.language, it.country) }
                    profiles.create(tag, locale.languageValue?.toIntOrNull() ?: 1, locale.countryValue?.toIntOrNull() ?: 103, null, activate = true)
                },
                assistantRequested = assistantRequested,
                onAssistantHandled = { assistantRequested = false },
            )
        }
        composable(
            "${Routes.GAME}?key={key}&section={section}",
            arguments = listOf(
                navArgument("key") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("section") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) { entry ->
            val libraryEntry = remember(entry) { nav.getBackStackEntry(Routes.LIBRARY) }
            val library: GameLibraryViewModel = viewModel(libraryEntry, factory = container.libraryViewModelFactory())
            val compressVm: GameCompressViewModel = viewModel(libraryEntry, factory = container.gameCompressViewModelFactory())
            val state by library.state.collectAsStateWithLifecycle()
            val key = entry.arguments?.getString("key")?.let { Uri.decode(it) }
            val game = (state as? dev.dfd.xenolith.ui.library.LibraryUiState.Loaded)?.games?.firstOrNull { it.stableId == key }
            val back = entry.backOnce(nav)
            if (game == null) {
                // The list is still loading (process restored) or the game left it: back to the library.
                LaunchedEffect(state) { if (state !is dev.dfd.xenolith.ui.library.LibraryUiState.Loading) back() }
                return@composable
            }
            var titleId by remember(game.stableId) { mutableStateOf(game.titleId?.uppercase()?.takeIf { it.matches(Regex("[0-9A-F]{8}")) && it != "00000000" }) }
            LaunchedEffect(game.stableId) { if (titleId == null) titleId = library.resolveTitleId(game) }
            val id = titleId
            val settings: GameSettingsViewModel? = id?.let { viewModel(key = "game-settings-$it", factory = container.gameSettingsViewModelFactory(it)) }
            val patches: GamePatchesViewModel? = id?.let { viewModel(key = "game-patches-$it", factory = container.gamePatchesViewModelFactory(it)) }
            val global: SettingsViewModel = viewModel(key = "global-settings", factory = container.settingsViewModelFactory())
            val go: (String) -> Unit = { route -> if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) nav.navigate(route) }
            dev.dfd.xenolith.ui.game.GameScreen(
                game = game, library = library, compressVm = compressVm, settings = settings, global = global, patches = patches,
                initialSection = entry.arguments?.getString("section"),
                links = dev.dfd.xenolith.ui.game.GameScreenLinks(
                    onBack = back,
                    onPatches = { id?.let { go("${Routes.GAME_PATCHES}/$it?name=${Uri.encode(game.name)}") } },
                    onContent = { id?.let { go("${Routes.CONTENT_MANAGER}/$it?name=${Uri.encode(game.name)}") } },
                    onSaves = { id?.let { go("${Routes.SAVES}/$it?name=${Uri.encode(game.name)}") } },
                    onDiagnostics = { go("${Routes.DIAGNOSTICS}?title=${id.orEmpty()}") },
                    onDrivers = { go(Routes.DRIVERS) },
                    onInstallFromDisc = { path -> go("${Routes.INSTALL_CONTENT}?src=" + Uri.encode(path)) },
                ),
            )
        }
        composable(Routes.CONTROLLER_TEST) { entry ->
            val vm: SettingsViewModel = viewModel(factory = container.settingsViewModelFactory())
            val go: (String) -> Unit = { route -> if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) nav.navigate(route) }
            dev.dfd.xenolith.ui.controllertest.ControllerTestScreen(
                onBack = entry.backOnce(nav),
                global = vm,
                onKeymap = { go(Routes.KEYMAP) },
            )
        }
        composable(Routes.SETTINGS) { entry ->
            val vm: SettingsViewModel = viewModel(factory = container.settingsViewModelFactory())
            val games = libraryGames(nav, entry, container)
            val go: (String) -> Unit = { route -> if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) nav.navigate(route) }
            SettingsScreen(vm = vm, onBack = entry.backOnce(nav), links = dev.dfd.xenolith.ui.settings.SettingsLinks(
                onDrivers = { go(Routes.DRIVERS) },
                onGameFolders = { go(Routes.GAME_FOLDERS) },
                onGameSettings = { title -> games.byTitle[title]?.let { go(gameRoute(it, dev.dfd.xenolith.ui.game.GameSections.SETTINGS)) } },
                onDiagnostics = { go("${Routes.DIAGNOSTICS}?title=") },
                onControllerTest = { go(Routes.CONTROLLER_TEST) },
                onAbout = { go(Routes.ABOUT) },
                onControls = { go(Routes.CONTROLS) },
                onSetup = {
                    assistantRequested = true
                    nav.popBackStack(Routes.LIBRARY, inclusive = false)
                },
                gameName = { games.byTitle[it]?.name },
                gameArt = { title -> games.byTitle[title]?.let { games.art(it) } },
            ))
        }
        composable(Routes.LIVE) { dev.dfd.x360.live.LiveScreen() }
        composable(Routes.DRIVERS) { entry ->
            val vm: SettingsViewModel = viewModel(factory = container.settingsViewModelFactory())
            val games = libraryGames(nav, entry, container)
            val go: (String) -> Unit = { route -> if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) nav.navigate(route) }
            dev.dfd.xenolith.ui.drivers.DriversScreen(
                global = vm, onBack = entry.backOnce(nav),
                onGameSettings = { title -> games.byTitle[title]?.let { go(gameRoute(it, dev.dfd.xenolith.ui.game.GameSections.SETTINGS)) } },
                gameName = { games.byTitle[it]?.name },
                gameArt = { title -> games.byTitle[title]?.let { games.art(it) } },
            )
        }
        composable(Routes.CONTROLS) { entry ->
            val vm: SettingsViewModel = viewModel(factory = container.settingsViewModelFactory())
            val keymap: KeymapViewModel = viewModel(factory = container.keymapViewModelFactory())
            val go: (String) -> Unit = { route -> if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) nav.navigate(route) }
            dev.dfd.xenolith.ui.controls.ControlsScreen(vm, keymap, onBack = entry.backOnce(nav), links = dev.dfd.xenolith.ui.controls.ControlsLinks(
                onKeymap = { go(Routes.KEYMAP) },
                onEditor = { go(Routes.GAMEPAD_EDITOR) },
                onTest = { go(Routes.CONTROLLER_TEST) },
            ))
        }
        composable(Routes.KEYMAP) { entry ->
            val vm: KeymapViewModel =
                viewModel(factory = container.keymapViewModelFactory())
            KeymapScreen(vm = vm, onBack = entry.backOnce(nav))
        }
        composable(Routes.ABOUT) { entry ->
            val go: (String) -> Unit = { route -> if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) nav.navigate(route) }
            AboutScreen(onBack = entry.backOnce(nav), onUpdates = { go(Routes.UPDATES) }, onDiagnostics = { go("${Routes.DIAGNOSTICS}?title=") },
                onSetup = {
                    assistantRequested = true
                    nav.popBackStack(Routes.LIBRARY, inclusive = false)
                })
        }
        composable(Routes.UPDATES) { entry ->
            dev.dfd.xenolith.updater.UpdateScreen(onBack = entry.backOnce(nav))
        }
        composable(Routes.GAME_FOLDERS) { entry ->
            val libraryEntry = remember(entry) { nav.getBackStackEntry(Routes.LIBRARY) }
            val library: GameLibraryViewModel = viewModel(libraryEntry, factory = container.libraryViewModelFactory())
            dev.dfd.xenolith.ui.library.ManagedGameFoldersScreen(viewModel = library, onBack = entry.backOnce(nav))
        }
        composable(Routes.PROFILES) { entry ->
            val vm: ProfileManagerViewModel =
                viewModel(factory = container.profileManagerViewModelFactory())
            val games = libraryGames(nav, entry, container)
            val go: (String) -> Unit = { route -> if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) nav.navigate(route) }
            ProfilesScreen(vm = vm, onBack = entry.backOnce(nav), links = dev.dfd.xenolith.ui.profile.ProfilesLinks(
                onSaves = { title -> go("${Routes.SAVES}/$title?name=${Uri.encode(games.byTitle[title]?.name.orEmpty())}") },
                gameName = { games.byTitle[it]?.name },
                gameArt = { title -> games.byTitle[title]?.let { games.art(it) } },
            ))
        }
        composable(Routes.GAMEPAD_EDITOR) { entry ->
            val ctx = LocalContext.current
            val controller = remember { GamepadController(ctx.applicationContext) }
            GamepadEditorScreen(controller = controller, onDone = entry.backOnce(nav))
        }
        composable(
            route = "${Routes.PER_GAME_SETTINGS}/{titleId}?name={name}&format={format}&uri={uri}",
            arguments = listOf(
                navArgument("titleId") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("format") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("uri") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) { backStackEntry ->
            val titleId = backStackEntry.arguments?.getString("titleId") ?: return@composable
            val gameName = backStackEntry.arguments?.getString("name") ?: ""
            val vm: GameSettingsViewModel =
                viewModel(factory = container.gameSettingsViewModelFactory(titleId))
            val games = libraryGames(nav, backStackEntry, container)
            val go: (String) -> Unit = { route -> if (backStackEntry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) nav.navigate(route) }
            PerGameSettingsScreen(
                vm = vm,
                gameName = gameName,
                onBack = backStackEntry.backOnce(nav),
                titleId = titleId.uppercase(),
                art = games.byTitle[titleId.uppercase()]?.let { games.art(it) },
                onOpenDrivers = { go(Routes.DRIVERS) },
            )
        }
        composable(
            route = "${Routes.GAME_PATCHES}/{titleId}?name={name}",
            arguments = listOf(
                navArgument("titleId") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) { backStackEntry ->
            val titleId = backStackEntry.arguments?.getString("titleId") ?: return@composable
            val gameName = backStackEntry.arguments?.getString("name") ?: ""
            val vm: GamePatchesViewModel =
                viewModel(factory = container.gamePatchesViewModelFactory(titleId))
            GamePatchesScreen(vm = vm, gameName = gameName, onBack = backStackEntry.backOnce(nav))
        }
        composable(
            route = "${Routes.CONTENT_MANAGER}/{titleId}?name={name}",
            arguments = listOf(
                navArgument("titleId") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType; nullable = true; defaultValue = null },
            ),
        ) { backStackEntry ->
            val titleId = backStackEntry.arguments?.getString("titleId") ?: return@composable
            val gameName = backStackEntry.arguments?.getString("name") ?: ""
            val vm: ContentManagerViewModel =
                viewModel(factory = container.gameContentManagerViewModelFactory(titleId))
            val games = libraryGames(nav, backStackEntry, container)
            ContentScreen(vm = vm, onBack = backStackEntry.backOnce(nav), titleId = titleId.uppercase(), gameName = gameName,
                art = games.byTitle[titleId.uppercase()]?.let { games.art(it) },
                links = dev.dfd.xenolith.ui.content.ContentLinks(gameName = { games.byTitle[it]?.name }))
        }
        composable("${Routes.CONTENT}?section={section}", arguments = listOf(
            navArgument("section") { nullable = true; defaultValue = null },
        )) { entry ->
            val vm: ContentManagerViewModel = viewModel(factory = container.gameContentManagerViewModelFactory(null))
            val installer: InstallContentViewModel = viewModel(factory = container.installContentViewModelFactory())
            val games = libraryGames(nav, entry, container)
            val go: (String) -> Unit = { route -> if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) nav.navigate(route) }
            ContentScreen(vm = vm, onBack = entry.backOnce(nav), installer = installer,
                links = dev.dfd.xenolith.ui.content.ContentLinks(
                    gameName = { games.byTitle[it]?.name },
                    gameArt = { title -> games.byTitle[title]?.let { games.art(it) } },
                    onOpenGame = { title, name -> go("${Routes.CONTENT_MANAGER}/$title?name=${Uri.encode(name)}") },
                ),
                initialSection = entry.arguments?.getString("section")?.takeIf { it.isNotEmpty() })
        }
        composable(
            "${Routes.INSTALL_CONTENT}?src={src}",
            arguments = listOf(navArgument("src") { nullable = true; defaultValue = null }),
        ) { entry ->
            val vm: InstallContentViewModel =
                viewModel(factory = container.installContentViewModelFactory())
            InstallContentScreen(
                vm = vm,
                onBack = entry.backOnce(nav),
                sourcePath = entry.arguments?.getString("src")?.let { Uri.decode(it) },
            )
        }
        composable("${Routes.SAVES}/{titleId}?name={name}", arguments = listOf(
            navArgument("titleId") { type = NavType.StringType },
            navArgument("name") { nullable = true; defaultValue = null },
        )) { entry ->
            val titleId = entry.arguments?.getString("titleId") ?: return@composable
            val vm: SaveManagerViewModel = viewModel(factory = container.saveManagerViewModelFactory(titleId))
            val games = libraryGames(nav, entry, container)
            SaveManagerScreen(vm, entry.arguments?.getString("name").orEmpty(), entry.backOnce(nav),
                art = games.byTitle[titleId.uppercase()]?.let { games.art(it) })
        }
        composable("${Routes.DIAGNOSTICS}?title={title}", arguments = listOf(
            navArgument("title") { nullable = true; defaultValue = null },
        )) { entry ->
            val games = libraryGames(nav, entry, container)
            DiagnosticsScreen(entry.arguments?.getString("title")?.takeIf { it.isNotEmpty() }, entry.backOnce(nav),
                links = dev.dfd.xenolith.ui.diagnostics.DiagnosticsLinks(
                    gameName = { games.byTitle[it]?.name },
                    gameArt = { title -> games.byTitle[title]?.let { games.art(it) } },
                ))
        }
    }
    }
}

/** The library's games by Title ID (and their art), for screens that name games: Settings, Drivers. */
private class LibraryGames(val byTitle: Map<String, dev.dfd.xenolith.data.Game>, val art: (dev.dfd.xenolith.data.Game) -> Any)

@Composable
private fun libraryGames(nav: NavController, entry: NavBackStackEntry, container: AppContainer): LibraryGames {
    val libraryEntry = remember(entry) { runCatching { nav.getBackStackEntry(Routes.LIBRARY) }.getOrNull() } ?: return LibraryGames(emptyMap()) { it }
    val library: GameLibraryViewModel = viewModel(libraryEntry, factory = container.libraryViewModelFactory())
    val state by library.state.collectAsStateWithLifecycle()
    val games = (state as? dev.dfd.xenolith.ui.library.LibraryUiState.Loaded)?.games.orEmpty()
    return remember(games) {
        LibraryGames(games.filter { !it.titleId.isNullOrBlank() }.groupBy { it.titleId!!.uppercase() }.mapValues { it.value.first() }) { library.iconFileOrFallback(it) }
    }
}
