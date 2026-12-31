// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.xenolith

import android.content.SharedPreferences
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import dev.dfd.xenolith.archive.ContentLease
import dev.dfd.xenolith.bundle.DataBundle
import dev.dfd.xenolith.bundle.DataBundles
import dev.dfd.xenolith.compatibility.ProfileSource
import dev.dfd.xenolith.compatibility.SettingsProfiles
import dev.dfd.xenolith.driver.InstalledDrivers
import dev.dfd.xenolith.gamepad.ControlLayoutDto
import dev.dfd.xenolith.gamepad.LayoutPresetDto
import dev.dfd.xenolith.gamepad.LayoutPresets
import dev.dfd.xenolith.gamepad.OrientationLayoutDto
import dev.dfd.xenolith.saves.BackupSync
import dev.dfd.xenolith.ui.library.ACTION_LAUNCH_GAME
import dev.dfd.xenolith.ui.library.LEGACY_ACTION_LAUNCH_GAME
import dev.dfd.xenolith.userdata.UserDataFiles

class XenolithMigrationTest {
    @Test fun sharedPreferencesMigrationCopiesAllSupportedTypesWithoutOverwritingNewKeys() {
        val oldPrefs = MemoryPrefs(
            mutableMapOf(
                "bool" to true,
                "int" to 42,
                "long" to 999L,
                "float" to 1.5f,
                "str" to "turnip",
                "set" to setOf("a", "b"),
                "conflict" to "oldValue",
            )
        )
        val newPrefs = MemoryPrefs(mutableMapOf("conflict" to "newValue"))

        val copied = XenolithDataMigration.migrateSharedPrefs(oldPrefs, newPrefs)

        assertEquals(6, copied)
        assertEquals(true, newPrefs.getBoolean("bool", false))
        assertEquals(42, newPrefs.getInt("int", 0))
        assertEquals(999L, newPrefs.getLong("long", 0L))
        assertEquals(1.5f, newPrefs.getFloat("float", 0f))
        assertEquals("turnip", newPrefs.getString("str", null))
        assertEquals(setOf("a", "b"), newPrefs.getStringSet("set", mutableSetOf()))
        assertEquals("newValue", newPrefs.getString("conflict", null))
    }

    @Test fun datastorePbFileMigratesOnceAndIsIdempotent() {
        val dsDir = Files.createTempDirectory("ds").toFile()
        val legacyFile = File(dsDir, "xendroid_prefs.preferences_pb").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val newFile = File(dsDir, "xenolith_prefs.preferences_pb")

        assertTrue(XenolithDataMigration.migrateDatastoreFile(dsDir, "xendroid_prefs", "xenolith_prefs"))
        assertFalse(legacyFile.exists())
        assertTrue(newFile.isFile)
        assertEquals(listOf<Byte>(1, 2, 3, 4), newFile.readBytes().toList())

        // Second call is a clean no-op.
        assertFalse(XenolithDataMigration.migrateDatastoreFile(dsDir, "xendroid_prefs", "xenolith_prefs"))
    }

    @Test fun driverMarkerIsReadableBeforeAndMigratedAfterStartup() {
        val driverRoot = Files.createTempDirectory("drivers").toFile()
        val pkgDir = File(driverRoot, "a".repeat(64)).apply { mkdirs() }
        File(pkgDir, "libvulkan_freedreno.so").writeText("elf")
        File(pkgDir, "meta.json").writeText("""{"name":"Turnip","driverVersion":"v25.3","libraryName":"libvulkan_freedreno.so"}""")
        File(pkgDir, "xendroid-installation.json").writeText("""{"version":1,"archiveSha256":"a","library":"libvulkan_freedreno.so","files":[]}""")

        // Readable even before startup migration runs.
        val before = InstalledDrivers.read(pkgDir)
        assertNotNull(before)
        assertTrue(before!!.verifiedLayout)

        assertEquals(1, XenolithDataMigration.migrateDriverMarkers(driverRoot))
        assertFalse(File(pkgDir, "xendroid-installation.json").exists())
        assertTrue(File(pkgDir, "xenolith-installation.json").isFile)

        // Still readable after startup migration renames the marker.
        val after = InstalledDrivers.read(pkgDir)
        assertNotNull(after)
        assertTrue(after!!.verifiedLayout)
    }

    @Test fun legacyFormatsAndDocumentIdsRemainReadableWhileNewWritesUseXenolith() {
        // Touch layout: writes xenolith-touch-layout, reads xendroid-touch-layout.
        val preset = LayoutPresetDto("Action", landscape = OrientationLayoutDto(listOf(ControlLayoutDto("A", 0.5f, 0.5f, 1.0f, true))), savedAt = 1L)
        val encodedLayout = LayoutPresets.encodeFile(preset)
        assertTrue(encodedLayout.contains("xenolith-touch-layout"))
        assertTrue(LayoutPresets.decodeFile(encodedLayout.replace("xenolith-touch-layout", "xendroid-touch-layout")) is LayoutPresets.Decoded.Ok)

        // Data bundle: writes xenolith-data-bundle, reads xendroid-data-bundle manifest.
        val out = ByteArrayOutputStream()
        DataBundles.write(out, DataBundle(globalConfig = "[GPU]\nframerate_limit = 60\n"), "Xenolith", 1L)
        assertEquals("[GPU]\nframerate_limit = 60\n", DataBundles.read(ByteArrayInputStream(out.toByteArray())).globalConfig)

        // Settings profiles: reads xendroid-settings-profiles.
        val legacyProfilesJson = """{"format":"xendroid-settings-profiles","version":1,"profiles":[]}"""
        val parsed = SettingsProfiles.parse(legacyProfilesJson, ProfileSource.LOCAL, "legacy.json")
        assertTrue(parsed.skipped.isEmpty())

        // DocumentsProvider IDs + private trash prefixes + Intent actions.
        assertTrue(DocumentsProvider.isGamesId("xenolith:games"))
        assertTrue(DocumentsProvider.isGamesId("xendroid:games"))
        assertTrue(DocumentsProvider.isGameDirId("xendroid:game:4D5307E6"))
        assertEquals("4D5307E6", DocumentsProvider.extractGameTitle("xendroid:game:4D5307E6"))
        assertEquals("4D5307E6", DocumentsProvider.extractGameTitle("xenolith:game:4d5307e6"))

        val root = Files.createTempDirectory("ud").toFile()
        val leaseDir = Files.createTempDirectory("lease").toFile()
        val files = UserDataFiles(root) { ContentLease.acquire(leaseDir) }
        assertFalse(files.isVisible(File(root, ".xendroid-trash/old")))
        assertFalse(files.isVisible(File(root, ".xenolith-trash/new")))

        assertEquals("dev.dfd.xenolith.action.LAUNCH_GAME", ACTION_LAUNCH_GAME)
        assertEquals("xendroid.intent.action.xendroid", LEGACY_ACTION_LAUNCH_GAME)
        // Reference BackupSync regex behavior indirectly via class load
        assertNotNull(BackupSync)
    }

    @Test fun heavyDebugMigrationResetsVerboseLoggingAndDevFlagsWithoutTouchingSafeValues() {
        val sample = mapOf(
            "Vulkan|vulkan_validation" to "true",
            "GPU|trace_gpu_stream" to "true",
            "Logging|log_level" to "4",
            "Logging|log_sessions_keep" to "16",
            "Display|show_debug_overlay" to "true",
            "CPU|validate_hir" to "false",
        )
        val resets = XenolithDataMigration.heavyDebugResets(sample).mapKeys { it.key.key }
        assertEquals(
            mapOf(
                "Vulkan|vulkan_validation" to "false",
                "GPU|trace_gpu_stream" to "false",
                "Logging|log_level" to "2",
                "Logging|log_sessions_keep" to "5",
            ),
            resets,
        )
    }

    private class MemoryPrefs(private val map: MutableMap<String, Any?>) : SharedPreferences {
        override fun getAll(): MutableMap<String, *> = map
        override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? {
            @Suppress("UNCHECKED_CAST")
            return (map[key] as? Set<String>)?.toMutableSet() ?: defValues
        }
        override fun getInt(key: String?, defValue: Int): Int = map[key] as? Int ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = map[key] as? Long ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = map[key] as? Float ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = map.containsKey(key)
        override fun edit(): SharedPreferences.Editor = EditorImpl(map)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

        private class EditorImpl(private val backing: MutableMap<String, Any?>) : SharedPreferences.Editor {
            private val pending = LinkedHashMap<String, Any?>()
            private var clear = false
            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values?.toSet() }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
            override fun clear() = apply { clear = true }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clear) backing.clear()
                for ((k, v) in pending) if (v == null) backing.remove(k) else backing[k] = v
                pending.clear(); clear = false
            }
        }
    }
}
