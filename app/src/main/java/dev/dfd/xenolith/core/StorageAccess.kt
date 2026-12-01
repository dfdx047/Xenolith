package dev.dfd.xenolith.core

import java.io.File
import dev.dfd.xenolith.Application
import dev.dfd.xenolith.archive.ContentLease
import dev.dfd.xenolith.saves.SaveBackupStore

/** Put the cross-process lock on internal ext4, not on emulated/FUSE storage. */
object StorageAccess {
    fun leaseDirectory(): File = File(Application.get_internal_data_dir(), "storage-lease")
    fun saveStore(): SaveBackupStore = SaveBackupStore(ContentPaths.contentRoot(), leaseDirectory())
    fun acquire(): ContentLease = ContentLease.acquire(leaseDirectory())
}
