package dev.dfd.xenolith.core

import java.io.File
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ShaderCachesTest {
    @get:Rule val folder = TemporaryFolder()

    private fun file(root: File, path: String, bytes: Int = 10): File =
        File(root, path).apply { parentFile.mkdirs(); writeBytes(ByteArray(bytes)) }

    @Test fun theCacheRootFollowsTheCore() {
        val storage = File("/storage/emulated/0/Android/data/x/files")
        assertEquals(File(storage, "cache"), ShaderCaches.cacheRoot(storage, null))
        assertEquals(File(storage, "cache"), ShaderCaches.cacheRoot(storage, "\"\""))
        assertEquals(File(storage, "mine"), ShaderCaches.cacheRoot(storage, "\"mine\""))
        assertEquals(File("/sdcard/xcache"), ShaderCaches.cacheRoot(storage, "/sdcard/xcache"))
    }

    @Test fun clearingRemovesOnlyThisGamesShadersAndPipelines() {
        val cache = folder.newFolder("cache")
        val mine = listOf(
            file(cache, "shaders/shareable/4D5309C9.xsh", 100),
            file(cache, "shaders/shareable/4D5309C9.fbo.vk.xpso", 20),
            file(cache, "shaders/shareable/4D5309C9.fsi.vk.xpso", 30),
            file(cache, "shaders/local/4D5309C9.vk.bin", 400),
            file(cache, "shaders/local/4D5309C9.5143-44050A00-0123.vk.bin", 50),   // another driver's, kept aside
        )
        val kept = listOf(
            file(cache, "shaders/shareable/41560817.xsh"),                       // another game
            file(cache, "shaders/shareable/4D5309C9X.xsh"),                      // not this ID
            file(cache, "shaders/local/41560817.vk.bin"),
            file(folder.root, "cache0/4D5309C9/data.bin"),                       // the guest's own cache partition
        )
        File(cache, "shaders/shareable/4D5309C9.folder").mkdirs()               // a folder is not a cache file
        val outside = file(folder.root, "elsewhere/secret.bin")
        Files.createSymbolicLink(File(cache, "shaders/local/4D5309C9.link.bin").toPath(), outside.toPath())

        assertEquals(mine.sortedBy { it.path }, ShaderCaches.files(cache, "4d5309c9"))
        val cleared = ShaderCaches.clear(cache, "4D5309C9")
        assertEquals(ShaderCaches.Cleared(files = 5, bytes = 600, failed = 0), cleared)
        assertTrue(mine.none { it.exists() })
        assertTrue(kept.all { it.exists() })
        assertTrue(outside.exists())                                             // the link was not followed
        assertEquals(emptyList<File>(), ShaderCaches.files(cache, "4D5309C9"))
        assertEquals(ShaderCaches.Cleared(0, 0, 0), ShaderCaches.clear(folder.newFolder("empty"), "4D5309C9"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun aTitleIdThatCouldEscapeIsRefused() {
        ShaderCaches.files(folder.root, "../../x")
    }

    @Test fun trimToBudgetEvictsOldestTitlesAndKeepsActiveAndPartitions() {
        val cache = folder.newFolder("cache_trim")
        val old1 = file(cache, "shaders/local/11111111.vk.bin", 400).apply { setLastModified(1_000L) }
        val old2 = file(cache, "shaders/shareable/11111111.xsh", 100).apply { setLastModified(1_000L) }
        val active = file(cache, "shaders/local/22222222.vk.bin", 400).apply { setLastModified(500L) }
        val recent = file(cache, "shaders/local/33333333.vk.bin", 300).apply { setLastModified(3_000L) }
        val guestPartition = file(cache, "cache0/11111111/data.bin", 500)

        // Total shader cache = 1200 bytes; budget = 800 bytes -> must evict 11111111 (500 bytes), keeping 22222222 (active) and 33333333 (recent).
        val trimmed = ShaderCaches.trimToBudget(cache, budgetBytes = 800L, keepTitleId = "22222222")
        assertEquals(ShaderCaches.Cleared(files = 2, bytes = 500, failed = 0), trimmed)
        assertFalse(old1.exists())
        assertFalse(old2.exists())
        assertTrue(active.exists())
        assertTrue(recent.exists())
        assertTrue(guestPartition.exists())

        // Already under budget -> no-op.
        assertEquals(ShaderCaches.Cleared(0, 0, 0), ShaderCaches.trimToBudget(cache, budgetBytes = 800L, keepTitleId = "22222222"))
    }

    @Test fun measureAllCachesSumsShadersUtilityDriveAndModules() {
        val storage = folder.newFolder("storage_measure")
        val cache = File(storage, "cache")
        file(cache, "shaders/shareable/11111111.xsh", 100)
        file(cache, "shaders/local/11111111.vk.bin", 250)
        file(cache, "11111111/\$cache$/blob.bin", 600)
        file(cache, "Headers/11111111.header", 40)
        file(cache, "modules/ABCDEF01/code.bin", 300)
        file(storage, "content/0000000000000000/11111111/save.dat", 999)
        file(cache, "unrelated.txt", 123)

        val usage = ShaderCaches.measureAllCaches(cache)
        assertEquals(350L, usage.shadersBytes)
        assertEquals(640L, usage.utilityDriveBytes)
        assertEquals(300L, usage.modulesBytes)
        assertEquals(1290L, usage.totalBytes)
    }

    @Test fun trimAllCachesToBudgetEvictsOldestUtilityDriveHeadersAndModulesKeepingActiveAndSaves() {
        val storage = folder.newFolder("storage_trim_all")
        val cache = File(storage, "cache")

        val oldUtil = file(cache, "11111111/\$cache$/data.bin", 500).apply { setLastModified(1_000L) }
        val oldHeader = file(cache, "Headers/11111111.header", 50).apply { setLastModified(1_000L) }
        val oldModule = file(cache, "modules/HASH_OLD/mod.bin", 300).apply { setLastModified(2_000L) }
        val activeUtil = file(cache, "22222222/\$cache$/data.bin", 400).apply { setLastModified(500L) }
        val activeHeader = file(cache, "Headers/22222222.header", 40).apply { setLastModified(500L) }
        val activeShader = file(cache, "shaders/local/22222222.vk.bin", 160).apply { setLastModified(500L) }
        val recentModule = file(cache, "modules/HASH_NEW/mod.bin", 200).apply { setLastModified(4_000L) }
        val saveFile = file(storage, "content/E000000000000001/11111111/00000001/save.bin", 1_000)

        // Total = 1650 bytes; budget = 900 bytes -> evicts 11111111 utility+header (550) then HASH_OLD (300), leaving 800 <= 900.
        val cleared = ShaderCaches.trimAllCachesToBudget(cache, budgetBytes = 900L, keepTitleId = "22222222")
        assertEquals(ShaderCaches.Cleared(files = 3, bytes = 850L, failed = 0), cleared)
        assertFalse(oldUtil.exists())
        assertFalse(oldHeader.exists())
        assertFalse(File(cache, "11111111").exists())
        assertFalse(oldModule.exists())
        assertFalse(File(cache, "modules/HASH_OLD").exists())

        assertTrue(activeUtil.exists())
        assertTrue(activeHeader.exists())
        assertTrue(activeShader.exists())
        assertTrue(recentModule.exists())
        assertTrue(saveFile.exists())

        // Unlimited budget (<= 0L) never evicts anything.
        assertEquals(ShaderCaches.Cleared(0, 0, 0), ShaderCaches.trimAllCachesToBudget(cache, budgetBytes = 0L))
        assertTrue(recentModule.exists())
    }

    @Test fun cacheBudgetStoreRoundTripsAllPresetsAndDefaultsOnInvalid() {
        val dir = folder.newFolder("budget_store")
        assertEquals(CacheBudgetPreset.GB_4, CacheBudgetStore.read(dir))

        for (preset in CacheBudgetPreset.entries) {
            CacheBudgetStore.write(dir, preset)
            assertEquals(preset, CacheBudgetStore.read(dir))
        }

        File(dir, "cache_budget_mib.txt").writeText("corrupted")
        assertEquals(CacheBudgetPreset.GB_4, CacheBudgetStore.read(dir))
    }
}
