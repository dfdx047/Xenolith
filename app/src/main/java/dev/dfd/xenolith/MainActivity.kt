package dev.dfd.xenolith

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.annotation.SuppressLint
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import dev.dfd.xenolith.ui.design.InputModePref
import dev.dfd.xenolith.ui.design.InputModeStore
import dev.dfd.xenolith.ui.design.LocalInputMode
import dev.dfd.xenolith.ui.design.LocalXdToast
import dev.dfd.xenolith.ui.design.XdToastHost
import dev.dfd.xenolith.ui.design.XdToastState
import dev.dfd.xenolith.ui.design.rememberControllerConnected
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import dev.dfd.xenolith.core.EmulatorRuntime
import dev.dfd.xenolith.core.FrontendLaunch
import dev.dfd.xenolith.ui.library.ACTION_LAUNCH_GAME
import dev.dfd.xenolith.ui.library.EXTRA_GAME_URI
import dev.dfd.xenolith.core.SessionLogs
import dev.dfd.xenolith.saves.BackupSync
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import dev.dfd.xenolith.ui.AppNavHost
import dev.dfd.xenolith.ui.theme.UiScale
import dev.dfd.xenolith.ui.theme.UiScaleStore
import dev.dfd.xenolith.ui.theme.XenolithTheme
import dev.dfd.xenolith.settings.AppLanguageStore
import dev.dfd.xenolith.settings.ConfigStore
import dev.dfd.xenolith.settings.seedTouchOverlayDefault
import dev.dfd.xenolith.updater.UpdateResult
import dev.dfd.xenolith.updater.UpdateSheet
import dev.dfd.xenolith.updater.checkForUpdates
import dev.dfd.xenolith.updater.shouldCheckForUpdates
import dev.dfd.xenolith.updater.saveLastCheck
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread


class MainActivity : ComponentActivity() {

    companion object {
        // One rotation per main-process lifetime = the app-session boundary.
        private val sessionRotated = AtomicBoolean(false)
    }

    private var updateResult by mutableStateOf<UpdateResult?>(null)
    private var backupSyncJob: Job? = null

    // 15l: the UI scale chosen in Settings, followed as it changes (the listener is held here
    // because SharedPreferences keeps only a weak reference to it).
    private var uiScale by mutableStateOf(UiScale.DEFAULT)
    // Redesign: touch (B) or controller (C) mode, kept in the same preferences file as the scale.
    private var inputPref by mutableStateOf(InputModePref.AUTO)
    private val uiScaleListener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, _ ->
        uiScale = UiScaleStore.read(prefs)
        inputPref = InputModeStore.read(prefs)
    }

    // The app's toasts, held here so the exit guard can show one too.
    private val toast = XdToastState()
    private val exitGuard = ExitGuard(toast, { getString(R.string.xd_exit_again, it) }) { onBackPressedDispatcher.onBackPressed() }

    /** 15l: before Android 13 the language chosen in the app is applied here. */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        AppLanguageStore.overrideFor(newBase)?.let { applyOverrideConfiguration(it) }
    }

    /** dfd.x360: the look, the menu sounds and the curated driver sources. */
    private fun dfdSetup() {
        dev.dfd.x360.core.LegacyCleanup.runOnce(this, runCatching { Application.get_internal_data_dir()?.absolutePath }.getOrNull())
        dev.dfd.x360.look.LookStore.init(this)
        dev.dfd.x360.sound.MenuSounds.init(this)
        dev.dfd.x360.meta.GameMeta.init(this)
        dev.dfd.x360.sound.MenuSounds.apply(dev.dfd.x360.look.LookStore.look.value)
        lifecycleScope.launch { dev.dfd.x360.look.LookStore.look.collect { dev.dfd.x360.sound.MenuSounds.apply(it) } }
        dev.dfd.xenolith.driver.DriverSources.curated = {
            dev.dfd.x360.drivers.DriverCatalog.forGpu(dev.dfd.xenolith.core.EmulatorRuntime.gpuDeviceName).map { it.key }
        }
        dev.dfd.xenolith.driver.DriverSources.keepsAsset = { source, asset ->
            dev.dfd.x360.drivers.DriverCatalog.keeps(source, asset, dev.dfd.xenolith.core.EmulatorRuntime.gpuDeviceName)
        }
    }

    override fun onStop() {
        dev.dfd.x360.sound.MenuSounds.onStopped()
        super.onStop()
    }

    override fun onDestroy() {
        UiScaleStore.prefs(this).unregisterOnSharedPreferenceChangeListener(uiScaleListener)
        super.onDestroy()
    }
    override fun onStart() {
        super.onStart()
        dev.dfd.x360.sound.MenuSounds.onStarted()
        if (backupSyncJob?.isActive != true) backupSyncJob = lifecycleScope.launch {
            BackupSync.publishAutomatic(applicationContext)
        }
        // A game process that died while this one lived (killed, crashed) left its run open:
        // close it whenever the library comes back, not only when the app process starts.
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                dev.dfd.xenolith.sessions.SessionRuns.store()
                    .reconcile(dev.dfd.xenolith.sessions.SessionRuns.fates(applicationContext))
            }.onFailure { Log.w("MainActivity", "Closing the runs of ended game processes failed", it) }
        }
    }

    /** Compose's standard click/back keys for controller-driven frontend screens.
     * The emulator Activity keeps its separate guest/menu input routing. */
    // This is the public Activity/Window callback. AndroidX annotates its internal
    // implementation class RestrictTo, but overriding the platform callback is valid.
    @SuppressLint("RestrictedApi")
    private val DPAD_KEYS = setOf(KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT)

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // #76: who has played, before any screen takes the event (the controller test does).
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 &&
            event.keyCode != KeyEvent.KEYCODE_BACK) noteControllerUse(event)
        // U05: the controller test sees controllers raw and alone.
        if (dev.dfd.xenolith.gamepad.GamepadCapture.listener?.invoke(event) == true) return true
        // U04: A clicks and B goes back, or the other way round when the user swapped them.
        val code = dev.dfd.xenolith.gamepad.MenuButtons.frontendKey(event.keyCode,
            dev.dfd.xenolith.gamepad.MenuButtonPrefs.swapConfirm(this))
        val translated = if (code == null) event else KeyEvent(
            event.downTime, event.eventTime, event.action, code, event.repeatCount,
            event.metaState, event.deviceId, event.scanCode, event.flags, event.source,
        )
        // A controller's Back: its B (A when swapped) turned into one, or a pad's own Back key.
        val padBack = translated.keyCode == KeyEvent.KEYCODE_BACK &&
            (code != null || event.isFromSource(android.view.InputDevice.SOURCE_GAMEPAD))
        // dfd.x360: the menu sounds for a controller (a screen's own sound wins).
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 || event.action == KeyEvent.ACTION_DOWN &&
            translated.keyCode in DPAD_KEYS) {
            val before = dev.dfd.x360.sound.MenuSounds.lastPlayed
            val handled = if (!padBack) super.dispatchKeyEvent(translated) else null
            val sfx = when (translated.keyCode) {
                in DPAD_KEYS -> dev.dfd.x360.sound.Sfx.NAVIGATE
                KeyEvent.KEYCODE_BACK -> dev.dfd.x360.sound.Sfx.BACK
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_BUTTON_A -> dev.dfd.x360.sound.Sfx.CONFIRM
                else -> null
            }
            if (sfx == dev.dfd.x360.sound.Sfx.BACK) dev.dfd.x360.sound.MenuSounds.play(sfx)
            else if (sfx != null && handled == true) dev.dfd.x360.sound.MenuSounds.afterKey(sfx, before)
            if (handled != null) return handled
        }
        if (!padBack) return super.dispatchKeyEvent(translated)
        exitGuard.arm(if (event.keyCode == KeyEvent.KEYCODE_BUTTON_A) "A" else "B")
        try {
            return super.dispatchKeyEvent(translated)
        } finally {
            exitGuard.disarm()
        }
    }

    override fun dispatchGenericMotionEvent(event: android.view.MotionEvent): Boolean {
        if (event.source and android.view.InputDevice.SOURCE_JOYSTICK == android.view.InputDevice.SOURCE_JOYSTICK) {
            val axes = dev.dfd.xenolith.gamepad.AnalogTriggers.readPadAxes(event)
            val plays = dev.dfd.xenolith.gamepad.PadPlay.plays(
                axes.lx, axes.ly, axes.rx, axes.ry, axes.lt, axes.rt, axes.hatX, axes.hatY)
            if (plays) noteControllerUse(event)
        }
        if (dev.dfd.xenolith.gamepad.GamepadCapture.listener?.invoke(event) == true) return true
        return super.dispatchGenericMotionEvent(event)
    }

    /** #76: a controller that plays, in [dev.dfd.xenolith.gamepad.ControllerUse]'s order. */
    private fun noteControllerUse(event: android.view.InputEvent) {
        val device = event.device ?: return
        if (dev.dfd.xenolith.ui.design.Gamepads.isController(device)) {
            dev.dfd.xenolith.gamepad.ControllerUse.note(device.descriptor)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        relaunchIfAsked(intent)
    }

    /** 15e: "Try again" from the game process: the same game, discs and loading picture, in a new
     *  :emu once the old one is gone. Only this app's own game process asks. */
    private fun relaunchIfAsked(request: Intent?) {
        if (request?.action != EmulatorHostActivity.ACTION_RELAUNCH_GAME || referrer?.host != packageName) return
        val game = request.getStringExtra(EXTRA_GAME_URI)?.takeIf { it.isNotBlank() } ?: return
        val launch = Intent(ACTION_LAUNCH_GAME).apply {
            setPackage(packageName)
            EmulatorHostActivity.RELAUNCH_EXTRAS.forEach { key ->
                request.getStringExtra(key)?.let { putExtra(key, it) }
                request.getStringArrayExtra(key)?.let { putExtra(key, it) }
            }
            if (game.startsWith("content://")) {
                clipData = android.content.ClipData.newRawUri("game", android.net.Uri.parse(game))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        lifecycleScope.launch {
            dev.dfd.xenolith.core.GameRelaunch.awaitEmuGone(applicationContext)
            runCatching { startActivity(launch) }.onFailure { Log.w("MainActivity", "Starting the game again failed", it) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // First, under every Back the screens add; without an owner, so it is never re-added
        // above them when the activity starts again.
        onBackPressedDispatcher.addCallback(exitGuard)

        // Same intent shape as the in-app launch, which routes through the
        // manifest filter into the host's own task. Finishing here instead
        // collapses that task and the emulator is paused before it draws.
        // Resolved for the :emu process: a real path, or the URI itself (with the read
        // grant) - never this process's /proc/self/fd/<n>, which :emu cannot use.
        // 15e: a "Try again" from the game process carries the game too, but waits for the old
        // :emu to end (relaunchIfAsked below), so it is not a hand-off.
        val relaunch = intent?.action == EmulatorHostActivity.ACTION_RELAUNCH_GAME
        val frontendGame = if (relaunch) null else FrontendLaunch.resolveForHandOff(this, intent)
        if (frontendGame != null) {
            startActivity(
                Intent(ACTION_LAUNCH_GAME).apply {
                    setPackage(packageName)
                    putExtra(EXTRA_GAME_URI, frontendGame)
                    if (frontendGame.startsWith("content://")) {
                        clipData = android.content.ClipData.newRawUri("game", android.net.Uri.parse(frontendGame))
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }
            )
        }

        if (!sessionRotated.getAndSet(true)) {
            val appContext = applicationContext

            thread(name = "SessionLogs") {
                runCatching { SessionLogs.startAppSession(appContext) }
                // Close game runs whose :emu process died without finishing them.
                runCatching {
                    dev.dfd.xenolith.sessions.SessionRuns.store()
                        .reconcile(dev.dfd.xenolith.sessions.SessionRuns.fates(appContext))
                }

                // Pre-warm so settings doesn't pay the delay-load System.loadLibrary.
                runCatching { EmulatorRuntime.ensureLoaded() }
                // Needs the native config, so it follows ensureLoaded on this same thread.
                runCatching { seedTouchOverlayDefault(appContext, ConfigStore(appContext)) }
                runCatching { XenolithDataMigration.resetHeavyDebugConfigs(appContext) }
            }
        }

        if (savedInstanceState == null) relaunchIfAsked(intent)

        AppLanguageStore.moveToSystem(this)
        uiScale = UiScaleStore.read(this)
        inputPref = InputModeStore.read(this)
        UiScaleStore.prefs(this).registerOnSharedPreferenceChangeListener(uiScaleListener)

        val container = AppContainer(applicationContext)
        dfdSetup()

        enableEdgeToEdge()

       setContent {
            // Controller mode follows a controller connecting and disconnecting (Automatic).
            val mode = inputPref.resolve(rememberControllerConnected())
            CompositionLocalProvider(LocalInputMode provides mode, LocalXdToast provides toast) {
            XenolithTheme(scale = uiScale, mode = mode, backdrop = true) {
                val barView = LocalView.current
                val isLightTheme = dev.dfd.xenolith.ui.design.Xd.colors.light
                SideEffect {
                    if (!barView.isInEditMode) {
                        WindowCompat.getInsetsController(window, barView).apply {
                            isAppearanceLightStatusBars = isLightTheme
                            isAppearanceLightNavigationBars = isLightTheme
                        }
                    }
                }

                // dfd.x360: the look's opening animation over the app as it loads, once per start.
                var introOn by androidx.compose.runtime.saveable.rememberSaveable {
                    androidx.compose.runtime.mutableStateOf(savedInstanceState == null && frontendGame == null &&
                        dev.dfd.x360.look.LookStore.current(this@MainActivity).intro)
                }
                Box(Modifier.fillMaxSize()) {
                    AppNavHost(container)
                    XdToastHost(toast, Modifier.align(Alignment.BottomCenter))
                    if (introOn) dev.dfd.x360.brand.Intro(dev.dfd.x360.look.LocalLook.current.style,
                        dev.dfd.xenolith.ui.design.Xd.colors) { introOn = false }
                }

                LaunchedEffect(Unit) {
                    if (frontendGame != null) return@LaunchedEffect
                    // A debug build's -debug versionName never matches a release tag, so the
                    // check always reports an update - to an APK whose .debug-suffixed package
                    // could not replace this install anyway.
                    if (BuildConfig.DEBUG) return@LaunchedEffect
                    if (!shouldCheckForUpdates(applicationContext)) {
                        Log.d("Updater", "Skipping update check (less than 5 minutes)")
                        return@LaunchedEffect
                    }

                    try {
                        val result = checkForUpdates(applicationContext)

                        // An automatic check only interrupts the user for a real update;
                        // "you are up to date" belongs to an explicit check.
                        updateResult = result.takeIf { it is UpdateResult.Available }

                        // Export check result only if github replied with a valid response
                        saveLastCheck(applicationContext)
                    } catch (e: Exception) {
                        Log.e(
                            "Updater",
                            "Failed to check updates",
                            e
                        )
                    }
                }

                // Lote 6: the offered update as a sheet with its steps (download, check, install).
                (updateResult as? UpdateResult.Available)?.let { result ->
                    UpdateSheet(release = result.release, onDismiss = { updateResult = null })
                }
            }
            }
        }
    }
}
