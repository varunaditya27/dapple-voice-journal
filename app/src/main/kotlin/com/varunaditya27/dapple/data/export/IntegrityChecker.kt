package com.varunaditya27.dapple.data.export

import com.varunaditya27.dapple.data.audio.AudioStorage
import com.varunaditya27.dapple.data.local.DappleDatabase
import com.varunaditya27.dapple.domain.model.IntegrityStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class IntegrityReport(
    val checked: Int,
    val missingAudio: List<String>,
    val checksumMismatch: List<String>,
    val entriesWithoutAudio: List<String>,
    val orphanFiles: List<String>,
) {
    val healthy: Boolean get() = missingAudio.isEmpty() && checksumMismatch.isEmpty() && entriesWithoutAudio.isEmpty() && orphanFiles.isEmpty()
}

/** Reports problems and records each audio file's state; it never deletes or repairs anything. */
class IntegrityChecker(private val database: DappleDatabase, private val storage: AudioStorage) {
    private val dao = database.journalDao()

    suspend fun run(): IntegrityReport = withContext(Dispatchers.IO) {
        val assets = dao.allAudio()
        val missing = mutableListOf<String>()
        val mismatch = mutableListOf<String>()
        for (asset in assets) {
            val file = storage.resolve(asset.relativePath)
            val status = when {
                !file.exists() -> IntegrityStatus.MISSING.also { missing += asset.entryId }
                asset.sha256 != null && AudioStorage.sha256(file) != asset.sha256 -> IntegrityStatus.CHECKSUM_MISMATCH.also { mismatch += asset.entryId }
                else -> IntegrityStatus.OK
            }
            if (status.name != asset.integrity) dao.setIntegrity(asset.id, status.name)
        }
        val withAudio = assets.map { it.entryId }.toSet()
        val referenced = assets.map { storage.resolve(it.relativePath).canonicalPath }.toSet()
        val orphans = storage.audioFiles().filter { it.canonicalPath !in referenced }.map { storage.relativeOf(it) }
        IntegrityReport(assets.size, missing, mismatch, dao.allEntryIds().filter { it !in withAudio }, orphans)
    }
}
