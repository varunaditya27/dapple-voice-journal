package com.varunaditya27.dapple.data.export

import android.content.Context
import android.net.Uri
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.data.audio.AudioStorage
import com.varunaditya27.dapple.data.local.DappleDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import java.io.File
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

class ExportException(message: String) : Exception(message)

class ArchiveExporter(
    private val context: Context,
    private val database: DappleDatabase,
    private val storage: AudioStorage,
    private val appVersion: String,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val dao = database.journalDao()

    fun suggestedName(): String =
        "dapple-archive-" + DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(Instant.ofEpochMilli(now()).atZone(ZoneId.systemDefault())) + ".zip"

    /** Writes a verified archive to [destination]. [password] null means an unencrypted zip. */
    suspend fun export(destination: Uri, password: CharArray?): Int = withContext(Dispatchers.IO) {
        val work = File(context.cacheDir, "export-${now()}").also { it.mkdirs() }
        try {
            val zipFile = File(work, "archive.zip")
            val count = build(zipFile, File(work, "staging").also { it.mkdirs() }, password)
            verify(zipFile, password)
            context.contentResolver.openOutputStream(destination, "wt")?.use { out -> zipFile.inputStream().use { it.copyTo(out) } }
                ?: throw ExportException("Could not open the destination")
            val written = context.contentResolver.openInputStream(destination)?.use { it.readBytes().size.toLong() }
            if (written != zipFile.length()) throw ExportException("The saved file does not match the archive")
            count
        } finally {
            work.deleteRecursively()
        }
    }

    internal suspend fun build(zipFile: File, staging: File, password: CharArray?): Int {
        val entries = dao.allEntries()
        val records = mutableListOf<FileRecord>()
        val zip = if (password != null) ZipFile(zipFile, password) else ZipFile(zipFile)
        val entryLines = StringBuilder()

        fun params(name: String, compress: Boolean) = ZipParameters().apply {
            fileNameInZip = name
            compressionMethod = if (compress) CompressionMethod.DEFLATE else CompressionMethod.STORE
            if (password != null) {
                isEncryptFiles = true
                encryptionMethod = EncryptionMethod.AES
                aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
            }
        }

        fun addText(path: String, text: String) {
            val file = File(staging, path.replace('/', '_'))
            file.writeText(text)
            records += FileRecord(path, AudioStorage.sha256(file), file.length())
            zip.addFile(file, params(path, compress = true))
        }

        for (entry in entries) {
            val audio = dao.audio(entry.id)
            val revisions = dao.revisions(entry.id)
            val audioRecord = audio?.let { asset ->
                val source = storage.resolve(asset.relativePath)
                if (!source.exists()) throw ExportException("The audio file for ${entry.id} is missing. Run the archive check first.")
                val path = PaifPaths.audio(entry.id)
                val sha = AudioStorage.sha256(source)
                if (asset.sha256 != null && asset.sha256 != sha) throw ExportException("The audio file for ${entry.id} does not match its checksum.")
                records += FileRecord(path, sha, source.length())
                zip.addFile(source, params(path, compress = false))
                AudioRecord(asset.id, path, asset.mimeType, asset.codec, asset.durationMs, source.length(), sha)
            }
            val transcript = TranscriptFile(
                entry.id,
                revisions.map { RevisionRecord(it.id, it.revisionNumber, it.text, it.isOriginal, it.createdAt, it.engine, it.model) },
            )
            addText(PaifPaths.transcript(entry.id), paifJson.encodeToString(transcript))
            addText("markdown/${entry.localDate}_${entry.id}.md", markdown(entry.title, entry.recordingStartedAt, entry.timezoneId, entry.id, audio?.durationMs, transcript))

            val record = EntryRecord(
                id = entry.id, title = entry.title, titleEdited = entry.titleEdited, status = entry.status,
                createdAt = entry.createdAt, updatedAt = entry.updatedAt,
                recordingStartedAt = entry.recordingStartedAt, recordingEndedAt = entry.recordingEndedAt,
                timezoneId = entry.timezoneId, utcOffsetSeconds = entry.utcOffsetSeconds, localDate = entry.localDate,
                language = entry.language, deletedAt = entry.deletedAt,
                transcriptionState = dao.job(entry.id)?.state ?: "PENDING",
                audio = audioRecord, transcriptFile = PaifPaths.transcript(entry.id),
                events = dao.events(entry.id).map { EventRecord(it.id, it.type, it.occurredAt, it.details) },
            )
            entryLines.append(paifJson.encodeToString(record)).append('\n')
        }
        addText(PaifPaths.ENTRIES, entryLines.toString())
        addText(PaifPaths.README, context.resources.openRawResource(R.raw.paif_readme).bufferedReader().use { it.readText() })

        val manifest = Manifest(exportedAt = now(), appVersion = appVersion, entryCount = entries.size, files = records.sortedBy { it.path })
        val manifestFile = File(staging, PaifPaths.MANIFEST).also { it.writeText(paifJson.encodeToString(manifest)) }
        zip.addFile(manifestFile, params(PaifPaths.MANIFEST, compress = true))
        return entries.size
    }

    /** Re-reads the finished zip and checks every file against the manifest. */
    internal fun verify(zipFile: File, password: CharArray?) {
        val zip = if (password != null) ZipFile(zipFile, password) else ZipFile(zipFile)
        val manifest = paifJson.decodeFromString<Manifest>(
            zip.getInputStream(zip.getFileHeader(PaifPaths.MANIFEST) ?: throw ExportException("The archive has no manifest")).use { it.readBytes().decodeToString() },
        )
        for (record in manifest.files) {
            val header = zip.getFileHeader(record.path) ?: throw ExportException("${record.path} is missing from the archive")
            val digest = MessageDigest.getInstance("SHA-256")
            var size = 0L
            zip.getInputStream(header).use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    digest.update(buffer, 0, read)
                    size += read
                }
            }
            if (size != record.size || digest.digest().joinToString("") { "%02x".format(it) } != record.sha256) {
                throw ExportException("${record.path} did not verify")
            }
        }
    }

    private fun markdown(title: String?, startedAt: Long, zone: String, id: String, durationMs: Long?, transcript: TranscriptFile): String {
        val zoneId = runCatching { ZoneId.of(zone) }.getOrDefault(ZoneOffset.UTC)
        val whenText = DateTimeFormatter.ofPattern("EEE, d MMM yyyy, HH:mm").format(Instant.ofEpochMilli(startedAt).atZone(zoneId))
        val current = transcript.revisions.maxByOrNull { it.revision }
        val original = transcript.revisions.firstOrNull { it.isOriginal }
        return buildString {
            appendLine("# ${title ?: "Recording, $whenText"}")
            appendLine()
            appendLine("Recorded: $whenText ($zone)")
            if (durationMs != null) appendLine("Duration: ${durationMs / 1000} s")
            appendLine("ID: $id")
            appendLine()
            appendLine("## Transcript")
            appendLine()
            appendLine(current?.text?.ifBlank { "(no speech found)" } ?: "(not transcribed)")
            if (original != null && current != null && original.revision != current.revision) {
                appendLine()
                appendLine("## Original transcript")
                appendLine()
                appendLine(original.text)
            }
        }
    }
}
