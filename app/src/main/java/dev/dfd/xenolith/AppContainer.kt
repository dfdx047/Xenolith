package dev.dfd.xenolith

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dev.dfd.xenolith.core.GameMetadataSource
import dev.dfd.xenolith.data.CoverStore
import dev.dfd.xenolith.data.GameLibraryRepository
import dev.dfd.xenolith.data.GameMetadataCache
import dev.dfd.xenolith.data.IconCache
import dev.dfd.xenolith.data.PreferencesStore
import dev.dfd.xenolith.data.TitleRegistry
import dev.dfd.xenolith.settings.ConfigStore
import dev.dfd.xenolith.settings.GameSettingsRepository
import dev.dfd.xenolith.settings.GameSettingsViewModel
import dev.dfd.xenolith.settings.SettingsRepository
import dev.dfd.xenolith.settings.SettingsViewModel
import dev.dfd.xenolith.ui.library.GameLibraryViewModel
import dev.dfd.xenolith.data.KeymapStore
import dev.dfd.xenolith.ui.keymap.KeymapViewModel
import dev.dfd.xenolith.ui.compress.GameCompressViewModel
import dev.dfd.xenolith.ui.content.ContentManagerViewModel
import dev.dfd.xenolith.ui.content.InstallContentViewModel
import dev.dfd.xenolith.ui.profile.ProfileManagerViewModel
import dev.dfd.xenolith.ui.saves.SaveManagerViewModel
import dev.dfd.xenolith.patches.AssetPatchAssets
import dev.dfd.xenolith.patches.GamePatchesViewModel
import dev.dfd.xenolith.patches.PatchPaths
import dev.dfd.xenolith.patches.PatchStore

/** Manual DI (no Hilt). One instance per process, created lazily in MainActivity
 *  from applicationContext (so it survives config changes / outlives any Activity). */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val prefs = PreferencesStore(appContext)
    private val keymapStore = KeymapStore(appContext)
    private val metadataSource = GameMetadataSource()
    val iconCache = IconCache(appContext.cacheDir)
    // Per-game extraction-result cache, stored alongside game_icons/ in cacheDir so an
    // OS cache-clear wipes the metadata cache AND the icon files together (stay consistent).
    private val metadataCache = GameMetadataCache(appContext.cacheDir)
    // L05: covers by Title ID live in filesDir, so a cache clear or a moved file keeps them.
    private val covers = CoverStore(java.io.File(appContext.filesDir, "covers"))
    // L06: titles the library has seen, so a game whose file is gone is reported, not forgotten.
    private val titles = TitleRegistry(java.io.File(appContext.filesDir, "library"))
    val repository =
        GameLibraryRepository(appContext, prefs, metadataSource, iconCache, metadataCache, covers, titles)

    // ConfigStore is a stateless factory and is safe to share; the SettingsRepository
    // (which owns a single-use ConfigHandle) is built FRESH per ViewModel so one
    // settings VM closing its handle can never pull it out from under another.
    private val configStore = ConfigStore(appContext)

    /** A factory of [VM] alone, built by [make]; any other class is a programming error. */
    private inline fun <reified VM : ViewModel> factory(crossinline make: () -> VM): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass == VM::class.java) { "Unknown ViewModel ${modelClass.name}" }
                return make() as T
            }
        }

    fun libraryViewModelFactory(): ViewModelProvider.Factory =
        factory { GameLibraryViewModel(repository, iconCache, covers, appContext) }

    // C05: recommended settings per game. The app's own list ships as an asset; a vendor's or the
    // player's file goes in settings-profiles/ of the user data; what was applied is kept privately.
    private val settingsProfiles by lazy {
        dev.dfd.xenolith.compatibility.SettingsProfileStore(
            bundled = {
                runCatching {
                    appContext.assets.open(dev.dfd.xenolith.compatibility.SettingsProfileStore.ASSET)
                        .use { it.readBytes().toString(Charsets.UTF_8) }
                }.getOrNull()
            },
            localDir = java.io.File(Utils.get_storage_root_path(), dev.dfd.xenolith.compatibility.SettingsProfileStore.LOCAL_FOLDER),
            recordsDir = java.io.File(Application.get_internal_data_dir(), "settings-profiles-applied"),
        )
    }

    /** The phone as profile requirements see it: GPU and driver of the game's last run. */
    private fun deviceFacts(titleId: String): dev.dfd.xenolith.compatibility.DeviceFacts {
        val driver = runCatching { dev.dfd.xenolith.sessions.SessionRuns.store().lastRun(titleId)?.driver }.getOrNull()
        return dev.dfd.xenolith.compatibility.DeviceFacts(
            gpu = driver?.gpu?.ifBlank { null } ?: dev.dfd.xenolith.core.EmulatorRuntime.gpuDeviceName,
            driverLabel = driver?.label,
            driverLoader = driver?.loader?.ifBlank { null },
            manufacturer = android.os.Build.MANUFACTURER.orEmpty(),
            model = android.os.Build.MODEL.orEmpty(),
            androidSdk = android.os.Build.VERSION.SDK_INT,
            appVersionCode = BuildConfig.VERSION_CODE,
            soc = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                android.os.Build.SOC_MODEL.takeIf { it.isNotBlank() && it != android.os.Build.UNKNOWN }
            } else null,
        )
    }

    fun settingsViewModelFactory(): ViewModelProvider.Factory =
        factory { SettingsViewModel(SettingsRepository(configStore), dev.dfd.xenolith.settings.GameOverridesIndex(configStore)) }

    /** Per-game settings VM for one title id. Fresh repo per VM (it owns single-use
     *  ConfigHandles), shared stateless configStore — same rule as settingsViewModelFactory. */
    fun gameSettingsViewModelFactory(titleId: String): ViewModelProvider.Factory =
        factory {
            GameSettingsViewModel(GameSettingsRepository(configStore, titleId), settingsProfiles,
                facts = { deviceFacts(titleId) })
        }

    /** Per-game patches VM for one title id. Stateless asset reads + on-disk toggles; no native. */
    fun gamePatchesViewModelFactory(titleId: String): ViewModelProvider.Factory =
        factory { GamePatchesViewModel(titleId, PatchStore(AssetPatchAssets(appContext), PatchPaths.patchesDir()), appContext) }

    /** Per-game ISO->.zar compressor. The launch path is passed into compress() at call
     *  time so the VM is reusable across games. */
    fun gameCompressViewModelFactory(): ViewModelProvider.Factory =
        factory { GameCompressViewModel(appContext) }

    /** Per-game content/DLC manager (install + list + delete) for one title id. */
    /** One game's content ([titleId]), or every game's (null: the Content area). */
    fun gameContentManagerViewModelFactory(titleId: String?): ViewModelProvider.Factory =
        factory { ContentManagerViewModel(appContext, metadataSource, titleId) }

    /** Global install-only content entrypoint (no title id, any content type). */
    fun installContentViewModelFactory(): ViewModelProvider.Factory =
        factory { InstallContentViewModel(appContext, metadataSource, prefs) }

    fun profileManagerViewModelFactory(): ViewModelProvider.Factory =
        factory { ProfileManagerViewModel(appContext, configStore) }

    fun saveManagerViewModelFactory(titleId: String): ViewModelProvider.Factory =
        factory { SaveManagerViewModel(appContext, titleId) }

    fun keymapViewModelFactory(): ViewModelProvider.Factory =
        factory { KeymapViewModel(keymapStore) }
}
