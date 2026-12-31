// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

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
