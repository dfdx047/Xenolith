package dev.dfd.xenolith

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * One-shot startup migration from internal `xendroid*` storage names to `xenolith*` so updates
 * from v0.1-beta preserve drivers, touch layouts, preferences, and per-game data seamlessly.
 */
object XenolithDataMigration {
    private const val TAG = "XenolithMigration"
    private const val MIGRATION_PREFS = "xenolith_migrations"
    private const val DONE_KEY = "internal_rename_v1"

    const val LEGACY_DRIVER_PREFS = "xendroid_driver_manager"
    const val NEW_DRIVER_PREFS = "xenolith_driver_manager"
    const val LEGACY_DATASTORE_PREFS = "xendroid_prefs"
    const val NEW_DATASTORE_PREFS = "xenolith_prefs"
    const val LEGACY_GAMEPAD_PREFS = "xendroid_gamepad"
    const val NEW_GAMEPAD_PREFS = "xenolith_gamepad"
    const val LEGACY_DRIVER_MARKER = "xendroid-installation.json"
    const val NEW_DRIVER_MARKER = "xenolith-installation.json"

    fun run(context: Context) {
        val guard = context.getSharedPreferences(MIGRATION_PREFS, Context.MODE_PRIVATE)
        if (guard.getBoolean(DONE_KEY, false)) return

        runCatching {
            val oldDriverPrefs = context.getSharedPreferences(LEGACY_DRIVER_PREFS, Context.MODE_PRIVATE)
            if (oldDriverPrefs.all.isNotEmpty()) {
                val newDriverPrefs = context.getSharedPreferences(NEW_DRIVER_PREFS, Context.MODE_PRIVATE)
                migrateSharedPrefs(oldDriverPrefs, newDriverPrefs)
            }
            oldDriverPrefs.edit().clear().commit()
            context.deleteSharedPreferences(LEGACY_DRIVER_PREFS)
        }.onFailure { Log.w(TAG, "SharedPreferences migration warning", it) }

        val dsDir = File(context.filesDir, "datastore")
        runCatching { migrateDatastoreFile(dsDir, LEGACY_DATASTORE_PREFS, NEW_DATASTORE_PREFS) }
            .onFailure { Log.w(TAG, "Prefs DataStore migration warning", it) }
        runCatching { migrateDatastoreFile(dsDir, LEGACY_GAMEPAD_PREFS, NEW_GAMEPAD_PREFS) }
            .onFailure { Log.w(TAG, "Gamepad DataStore migration warning", it) }

        runCatching {
            val driverDir = File(File(context.applicationInfo.dataDir, "compose"), "driver")
            migrateDriverMarkers(driverDir)
        }.onFailure { Log.w(TAG, "Driver marker migration warning", it) }

        guard.edit().putBoolean(DONE_KEY, true).apply()
    }

    /** Copies missing entries from [oldPrefs] into [newPrefs] without overwriting newer values. */
    fun migrateSharedPrefs(oldPrefs: SharedPreferences, newPrefs: SharedPreferences): Int {
        val entries = oldPrefs.all
        if (entries.isEmpty()) return 0
        val editor = newPrefs.edit()
        var copied = 0
        for ((k, v) in entries) {
            if (newPrefs.contains(k)) continue
            when (v) {
                is Boolean -> { editor.putBoolean(k, v); copied++ }
                is Int -> { editor.putInt(k, v); copied++ }
                is Long -> { editor.putLong(k, v); copied++ }
                is Float -> { editor.putFloat(k, v); copied++ }
                is String -> { editor.putString(k, v); copied++ }
                is Set<*> -> {
                    @Suppress("UNCHECKED_CAST")
                    val strings = v.filterIsInstance<String>().toSet()
                    if (strings.size == v.size) {
                        editor.putStringSet(k, strings)
                        copied++
                    }
                }
            }
        }
        editor.commit()
        return copied
    }

    /** Moves `oldName.preferences_pb` -> `newName.preferences_pb` inside [datastoreDir] cleanly. */
    fun migrateDatastoreFile(datastoreDir: File, oldName: String, newName: String): Boolean {
        val oldFile = File(datastoreDir, "$oldName.preferences_pb")
        if (!oldFile.isFile) return false
        val newFile = File(datastoreDir, "$newName.preferences_pb")
        if (!newFile.exists()) {
            datastoreDir.mkdirs()
            val tmp = File(datastoreDir, ".$newName.preferences_pb.tmp")
            oldFile.copyTo(tmp, overwrite = true)
            Files.move(tmp.toPath(), newFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
        oldFile.delete()
        return true
    }

    /** Renames legacy `xendroid-installation.json` driver markers to `xenolith-installation.json`. */
    fun migrateDriverMarkers(driverRoot: File): Int {
        if (!driverRoot.isDirectory) return 0
        var migrated = 0
        for (sub in driverRoot.listFiles().orEmpty()) {
            if (!sub.isDirectory) continue
            val legacy = File(sub, LEGACY_DRIVER_MARKER)
            if (!legacy.isFile) continue
            val target = File(sub, NEW_DRIVER_MARKER)
            if (!target.exists()) {
                Files.move(legacy.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            } else {
                legacy.delete()
            }
            migrated++
        }
        return migrated
    }
}
