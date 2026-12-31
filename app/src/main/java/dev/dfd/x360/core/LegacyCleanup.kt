// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.core

import android.content.Context
import android.os.Build
import java.io.File

/**
 * One-shot startup cleanup for data left behind by removed Xendroid+ features
 * (phone controller companion, community configs, session advice, user compatibility ratings,
 * remote compatibility catalog, glitch reports). Never touches saves, profiles, drivers,
 * touch layouts, or core emulator settings.
 */
object LegacyCleanup {
    private const val PREFS = "xenolith_migrations"
    private const val KEY_V1 = "removed_features_cleaned_v1"

    fun runOnce(context: Context, internalDataDir: String?) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_V1, false)) return

        listOf("phone_controller", "session_advice").forEach { name ->
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    app.deleteSharedPreferences(name)
                } else {
                    app.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().apply()
                }
            }
        }

        // Remove obsolete pinned_settings key from ui_look without touching other keys.
        runCatching {
            app.getSharedPreferences("ui_look", Context.MODE_PRIVATE).edit().remove("pinned_settings").apply()
        }

        internalDataDir?.takeIf { it.isNotBlank() }?.let { root ->
            listOf("community", "compatibility", "compat-catalog").forEach { dir ->
                runCatching { File(root, dir).deleteRecursively() }
            }
        }
        runCatching { File(app.filesDir, "glitch_reports").deleteRecursively() }

        prefs.edit().putBoolean(KEY_V1, true).apply()
    }
}
