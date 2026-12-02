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
        val renderedPages = SettingCatalog.globalPages.entries.flatMap { (page, groups) ->
            groups.flatMap { group ->
                SettingCatalog.settings(group).map { s -> s.key to page }
            }
        }
        val byKey = renderedPages.groupBy({ it.first }, { it.second })
        val duplicated = byKey.filterValues { pages -> pages.size > 1 }
        assertTrue("Settings rendered on multiple global pages: $duplicated", duplicated.isEmpty())

        // Hidden/Debug placements will be checked separately once introduced; for now every schema
        // key must resolve to a valid placement without duplicates.
        assertEquals(schemaKeys.size, SettingCatalog.placedKeys.size)
        for (key in schemaKeys) {
            val placement = SettingCatalog.globalPlacement(key)!!
            if (placement is GlobalPlacement.Page) {
                assertEquals(
                    "Placement mismatch for $key",
                    listOf(placement.page),
                    byKey[key],
                )
            }
        }
    }

    @Test
    fun all_setting_groups_are_partitioned_across_global_pages_without_overlap() {
        val allGroups = SettingCatalog.globalPages.values.flatten()
        assertEquals(
            "A SettingGroup is assigned to more than one GlobalSettingsPage",
            allGroups.size,
            allGroups.toSet().size,
        )
        assertEquals(SettingGroup.entries.toSet(), allGroups.toSet())
    }
}
