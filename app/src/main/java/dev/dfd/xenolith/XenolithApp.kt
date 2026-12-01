package dev.dfd.xenolith

/**
 * Application entry point for `:app`. Runs one-shot legacy storage migrations before any
 * DataStore, driver list, or emulator subsystem initializes.
 */
class XenolithApp : Application() {
    override fun onCreate() {
        XenolithDataMigration.run(this)
        super.onCreate()
    }
}
