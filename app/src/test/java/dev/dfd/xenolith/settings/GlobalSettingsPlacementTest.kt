// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.xenolith.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies the Round 2 single-placement invariant: every setting in [SettingsSchema] is mapped to
 * exactly one global settings destination page (or explicit hidden/debug placement), with zero
 * duplicates across pages and zero orphaned schema keys.
 */
class GlobalSettingsPlacementTest {

    @Test
    fun every_schema_setting_has_unique_global_placement() {
        val schemaKeys = SettingsSchema.allSettings.map { it.key }.toSet()
        for (key in schemaKeys) {
            assertNotNull("Schema key $key has no GlobalPlacement in SettingCatalog", SettingCatalog.globalPlacement(key))
        }
        val renderedPages = SettingCatalog.globalPages.keys.flatMap { page ->
            SettingCatalog.settings(page).map { s -> s.key to page }
        }
        val byKey = renderedPages.groupBy({ it.first }, { it.second })
        val duplicated = byKey.filterValues { pages -> pages.size > 1 }
        assertTrue("Settings rendered on multiple global pages: $duplicated", duplicated.isEmpty())

        assertEquals(schemaKeys.size, SettingCatalog.placedKeys.size)
        for (key in schemaKeys) {
            when (val placement = SettingCatalog.globalPlacement(key)!!) {
                is GlobalPlacement.Page -> assertEquals("Placement mismatch for $key", listOf(placement.page), byKey[key])
                GlobalPlacement.HiddenManaged -> assertTrue("$key should not appear on a public page", byKey[key] == null)
                GlobalPlacement.DebugOnly -> assertTrue("$key should not appear on a public page", byKey[key] == null)
            }
        }
        assertEquals(GlobalPlacement.Page(GlobalSettingsPage.SYSTEM), SettingCatalog.globalPlacement("Display|show_debug_overlay"))
        assertEquals(GlobalPlacement.HiddenManaged, SettingCatalog.globalPlacement("Logging|dump_session_logs"))
        assertEquals(GlobalPlacement.HiddenManaged, SettingCatalog.globalPlacement("Logging|log_sessions_keep"))
        for (desktopKey in listOf(
            "UI|headless",
            "UI|storage_selection_dialog",
            "Video|avpack",
            "Video|interlaced",
            "Video|enable_3d_mode",
            "GPU|gpu",
            "General|allow_plugins",
            "Kernel|staging_mode",
            "Vulkan|vulkan_renderdoc_capture",
        )) {
            assertEquals("Expected $desktopKey to be HiddenManaged", GlobalPlacement.HiddenManaged, SettingCatalog.globalPlacement(desktopKey))
        }
        assertEquals(GlobalPlacement.DebugOnly, SettingCatalog.globalPlacement("Logging|log_level"))
    }

    @Test
    fun all_setting_groups_are_partitioned_across_global_pages_without_overlap() {
        val allGroups = SettingCatalog.globalPages.values.flatten()
        assertEquals(
            "A SettingGroup is assigned to more than one GlobalSettingsPage",
            allGroups.size,
            allGroups.toSet().size,
        )
        assertEquals(
            SettingGroup.entries.filter { it != SettingGroup.DEBUG }.toSet(),
            allGroups.toSet(),
        )
    }
}
