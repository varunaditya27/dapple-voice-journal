package com.varunaditya27.dapple.data.export

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val PAIF_FORMAT = "paif"
const val PAIF_VERSION = 1

val paifJson = Json {
    prettyPrint = false
    encodeDefaults = true
    ignoreUnknownKeys = true
}

@Serializable
data class Manifest(
    val format: String = PAIF_FORMAT,
    val formatVersion: Int = PAIF_VERSION,
    val exportedAt: Long,
    val appVersion: String,
    val entryCount: Int,
    val files: List<FileRecord>,
)

@Serializable
data class FileRecord(val path: String, val sha256: String, val size: Long)

@Serializable
data class EntryRecord(
    val id: String,
    val title: String?,
    val titleEdited: Boolean,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long,
    val recordingStartedAt: Long,
    val recordingEndedAt: Long?,
    val timezoneId: String,
    val utcOffsetSeconds: Int,
    val localDate: String,
    val language: String,
    val deletedAt: Long?,
    val transcriptionState: String,
    val audio: AudioRecord?,
    val transcriptFile: String,
    val events: List<EventRecord>,
)

@Serializable
data class AudioRecord(
    val id: String,
    val path: String,
    val mimeType: String,
    val codec: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val sha256: String?,
)

@Serializable
data class TranscriptFile(val entryId: String, val revisions: List<RevisionRecord>)

@Serializable
data class RevisionRecord(
    val id: String,
    val revision: Int,
    val text: String,
    val isOriginal: Boolean,
    val createdAt: Long,
    val engine: String?,
    val model: String?,
)

@Serializable
data class EventRecord(val id: String, val type: String, val occurredAt: Long, val details: String?)

object PaifPaths {
    const val MANIFEST = "manifest.json"
    const val ENTRIES = "entries.jsonl"
    const val README = "README.md"
    private val allowed = Regex("^(audio|transcripts|markdown)/[A-Za-z0-9._-]+$")
    private val uuid = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

    fun audio(id: String) = "audio/$id.m4a"
    fun transcript(id: String) = "transcripts/$id.json"

    /** Archive paths are data from outside the app, so they are matched against a strict shape before use. */
    fun isSafe(path: String) = path == MANIFEST || path == ENTRIES || path == README || (allowed.matches(path) && !path.contains(".."))

    fun isValidId(id: String) = uuid.matches(id)
}
