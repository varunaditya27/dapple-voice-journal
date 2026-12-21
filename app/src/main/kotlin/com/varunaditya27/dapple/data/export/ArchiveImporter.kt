package com.varunaditya27.dapple.data.export

import android.content.Context
import android.net.Uri
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.varunaditya27.dapple.data.audio.AudioStorage
import com.varunaditya27.dapple.data.local.AudioAssetEntity
import com.varunaditya27.dapple.data.local.DappleDatabase
import com.varunaditya27.dapple.data.local.EntryEntity
import com.varunaditya27.dapple.data.local.EntryEventEntity
import com.varunaditya27.dapple.data.local.SCHEMA_VERSION
import com.varunaditya27.dapple.data.local.TranscriptRevisionEntity
import com.varunaditya27.dapple.data.local.TranscriptionJobEntity
import com.varunaditya27.dapple.domain.model.IntegrityStatus
import com.varunaditya27.dapple.domain.model.TranscriptionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.exception.ZipException
import java.io.File
import java.security.MessageDigest
import java.time.LocalDate
import java.util.UUID

sealed interface ImportResult {
    data class Done(val imported: Int, val skippedExisting: Int) : ImportResult
    data object NeedsPassword : ImportResult
    data object WrongPassword : ImportResult
    data class Invalid(val reason: String) : ImportResult
}

private class InvalidArchive(message: String) : Exception(message)

/**
 * Reads a PAIF archive. Everything in it is untrusted: the manifest, every checksum and every path
 * is checked before a single byte is added to the journal, and an entry that already exists is
 * left exactly as it is.
 */
class ArchiveImporter(
    private val context: Context,
    private val database: DappleDatabase,
    private val storage: AudioStorage,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val dao = database.journalDao()

    suspend fun import(source: Uri, password: CharArray?): ImportResult = withContext(Dispatchers.IO) {
        val work = File(context.cacheDir, "import-${now()}").also { it.mkdirs() }
        try {
            val copy = File(work, "archive.zip")
            context.contentResolver.openInputStream(source)?.use { input -> copy.outputStream().use { input.copyTo(it) } }
                ?: return@withContext ImportResult.Invalid("The file could not be opened")
            import(copy, work, password)
        } finally {
            work.deleteRecursively()
        }
    }

    internal suspend fun import(archive: File, work: File, password: CharArray?): ImportResult {
        val zip = try {
            ZipFile(archive).also {
                if (!it.isValidZipFile) return ImportResult.Invalid("This is not a Dapple archive")
                if (it.isEncrypted) {
                    if (password == null) return ImportResult.NeedsPassword
                    it.setPassword(password)
                }
            }
        } catch (e: ZipException) {
            return ImportResult.Invalid("This is not a Dapple archive")
        }
        return try {
            val manifest = readManifest(zip)
            verifyFiles(zip, manifest)
            val entries = readEntries(zip, manifest)
            var imported = 0
            var skipped = 0
            for (record in entries) {
                if (dao.entry(record.id) != null) {
                    skipped++
                    continue
                }
                insert(zip, record, work)
                imported++
            }
            ImportResult.Done(imported, skipped)
        } catch (e: InvalidArchive) {
            ImportResult.Invalid(e.message.orEmpty())
        } catch (e: ZipException) {
            if (e.type == ZipException.Type.WRONG_PASSWORD) ImportResult.WrongPassword else ImportResult.Invalid("The archive is damaged")
        } catch (e: kotlinx.serialization.SerializationException) {
            ImportResult.Invalid("The archive is not in the expected format")
        }
    }

    private fun readManifest(zip: ZipFile): Manifest {
        val header = zip.getFileHeader(PaifPaths.MANIFEST) ?: throw InvalidArchive("The archive has no manifest")
        val manifest = paifJson.decodeFromString<Manifest>(zip.getInputStream(header).use { it.readBytes().decodeToString() })
        if (manifest.format != PAIF_FORMAT) throw InvalidArchive("This is not a Dapple archive")
        if (manifest.formatVersion > PAIF_VERSION) throw InvalidArchive("This archive was made by a newer version of Dapple")
        if (manifest.files.map { it.path }.toSet().size != manifest.files.size) throw InvalidArchive("The manifest lists a file twice")
        manifest.files.forEach { if (!PaifPaths.isSafe(it.path)) throw InvalidArchive("The archive contains an unsafe path") }
        return manifest
    }

    private fun verifyFiles(zip: ZipFile, manifest: Manifest) {
        for (record in manifest.files) {
            val header = zip.getFileHeader(record.path) ?: throw InvalidArchive("${record.path} is missing")
            if (sha256(zip, header) != record.sha256) throw InvalidArchive("${record.path} does not match its checksum")
        }
    }

    private fun readEntries(zip: ZipFile, manifest: Manifest): List<EntryRecord> {
        val listed = manifest.files.associateBy { it.path }
        val header = zip.getFileHeader(PaifPaths.ENTRIES) ?: throw InvalidArchive("The archive has no entries file")
        val records = zip.getInputStream(header).use { it.readBytes().decodeToString() }
            .lineSequence().filter { it.isNotBlank() }.map { paifJson.decodeFromString<EntryRecord>(it) }.toList()
        for (record in records) {
            if (!PaifPaths.isValidId(record.id)) throw InvalidArchive("An entry has an invalid id")
            runCatching { LocalDate.parse(record.localDate) }.getOrElse { throw InvalidArchive("An entry has an invalid date") }
            if (record.transcriptFile != PaifPaths.transcript(record.id) || record.transcriptFile !in listed) {
                throw InvalidArchive("An entry's transcript is missing")
            }
            record.audio?.let { audio ->
                if (audio.path != PaifPaths.audio(record.id) || listed[audio.path]?.sha256 != audio.sha256) {
                    throw InvalidArchive("An entry's audio does not match the manifest")
                }
            }
        }
        if (records.map { it.id }.toSet().size != records.size) throw InvalidArchive("The archive lists an entry twice")
        return records
    }

    private suspend fun insert(zip: ZipFile, record: EntryRecord, work: File) {
        val transcript = paifJson.decodeFromString<TranscriptFile>(
            zip.getInputStream(zip.getFileHeader(record.transcriptFile)).use { it.readBytes().decodeToString() },
        )
        if (transcript.entryId != record.id) throw InvalidArchive("A transcript belongs to a different entry")

        var committed: String? = null
        record.audio?.let { audio ->
            val temp = File(work, "${record.id}.m4a")
            zip.getInputStream(zip.getFileHeader(audio.path)).use { input -> temp.outputStream().use { input.copyTo(it) } }
            val relative = storage.relativePath(record.id, LocalDate.parse(record.localDate))
            storage.commit(temp, relative)
            committed = relative
        }
        try {
            val at = now()
            database.useWriterConnection {
                it.immediateTransaction {
                    dao.insertEntry(
                        EntryEntity(
                            record.id, record.title, record.titleEdited, record.status, record.createdAt, record.updatedAt,
                            record.recordingStartedAt, record.recordingEndedAt, record.timezoneId, record.utcOffsetSeconds,
                            record.localDate, record.language, record.deletedAt, SCHEMA_VERSION,
                        ),
                    )
                    record.audio?.let { a ->
                        dao.insertAudio(
                            AudioAssetEntity(a.id, record.id, committed!!, a.mimeType, a.codec, a.durationMs, a.sizeBytes, a.sha256, IntegrityStatus.OK.name),
                        )
                    }
                    transcript.revisions.sortedBy { r -> r.revision }.forEach { r ->
                        dao.insertRevision(TranscriptRevisionEntity(r.id, record.id, r.revision, r.text, r.isOriginal, r.createdAt, r.engine, r.model))
                    }
                    record.events.forEach { e -> dao.insertEvent(EntryEventEntity(e.id, record.id, e.type, e.occurredAt, e.details)) }
                    dao.insertEvent(EntryEventEntity(UUID.randomUUID().toString(), record.id, EVENT_IMPORTED, at, null))
                    val state = if (transcript.revisions.isEmpty()) TranscriptionState.PENDING else TranscriptionState.COMPLETED
                    dao.upsertJob(TranscriptionJobEntity(record.id, state.name, 0, null, at))
                }
            }
            Unit
        } catch (e: Exception) {
            committed?.let(storage::delete)
            throw if (e is InvalidArchive) e else InvalidArchive("An entry could not be added: ${e.message}")
        }
    }

    private fun sha256(zip: ZipFile, header: net.lingala.zip4j.model.FileHeader): String {
        val digest = MessageDigest.getInstance("SHA-256")
        zip.getInputStream(header).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val EVENT_IMPORTED = "IMPORTED"
    }
}
