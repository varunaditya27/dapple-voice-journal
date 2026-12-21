package com.varunaditya27.dapple.data.transcription

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.varunaditya27.dapple.data.AppSettings
import com.varunaditya27.dapple.data.audio.AudioStorage
import com.varunaditya27.dapple.data.local.DappleDatabase
import com.varunaditya27.dapple.data.local.EntryEventEntity
import com.varunaditya27.dapple.data.local.TranscriptRevisionEntity
import com.varunaditya27.dapple.data.local.TranscriptionJobEntity
import com.varunaditya27.dapple.domain.model.TranscriptionState
import com.varunaditya27.dapple.domain.repository.ModelMissingException
import com.varunaditya27.dapple.domain.repository.TranscriptionEngine
import com.varunaditya27.dapple.domain.repository.TranscriptionQueue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Runs transcription jobs one at a time. Job state lives in the database, so a killed process
 * resumes where it stopped. [kick] starts work right after a recording is saved; the WorkManager
 * worker calls [drain] to resume after a restart or a retry delay.
 */
class TranscriptionCoordinator(
    private val scope: CoroutineScope,
    private val database: DappleDatabase,
    private val storage: AudioStorage,
    private val engine: TranscriptionEngine,
    private val model: suspend () -> String,
    private val scheduleRetry: () -> Unit,
    private val now: () -> Long = System::currentTimeMillis,
) : TranscriptionQueue {
    private val dao = database.journalDao()
    private val serial = Mutex()

    fun kick() {
        scope.launch { drain() }
    }

    /** Processes every runnable job. Returns true when none are waiting for a delayed retry. */
    suspend fun drain(): Boolean {
        serial.withLock {
            while (true) {
                val job = dao.nextRunnableJob(now()) ?: break
                run(job)
            }
            return dao.retryPendingCount() == 0
        }
    }

    suspend fun resumeAfterRestart() {
        dao.requeueInterruptedJobs(now())
        kick()
    }

    override suspend fun retry(entryId: String) {
        dao.requeueJob(entryId, now())
        kick()
    }

    override fun observeFailedCount() = dao.observeFailedJobCount()

    override suspend fun retryAllFailed() {
        dao.retryAllFailedJobs(now())
        kick()
    }

    private suspend fun run(job: TranscriptionJobEntity) {
        val audio = dao.audio(job.entryId)
        if (audio == null) {
            fail(job, "The audio file is missing", giveUp = true)
            return
        }
        dao.upsertJob(job.copy(state = TranscriptionState.PROCESSING.name, updatedAt = now()))
        try {
            val output = engine.transcribe(storage.resolve(audio.relativePath), model())
            save(job, output.text, output.engine, output.model)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ModelMissingException) {
            fail(job, e.message.orEmpty(), giveUp = true)
        } catch (e: Throwable) {
            fail(job, e.message ?: e.javaClass.simpleName, giveUp = job.attempts + 1 >= MAX_ATTEMPTS)
        }
    }

    private suspend fun save(job: TranscriptionJobEntity, text: String, engineName: String, modelName: String) {
        val at = now()
        database.useWriterConnection {
            it.immediateTransaction {
                if (dao.latestRevisionNumber(job.entryId) == 0) {
                    dao.insertRevision(
                        TranscriptRevisionEntity(UUID.randomUUID().toString(), job.entryId, 1, text, true, at, engineName, modelName),
                    )
                }
                val entry = dao.entry(job.entryId)
                if (entry != null && entry.title == null && !entry.titleEdited) {
                    dao.setTitle(job.entryId, TitleGenerator.generate(text), edited = false, now = at)
                }
                dao.upsertJob(job.copy(state = TranscriptionState.COMPLETED.name, attempts = job.attempts + 1, lastError = null, updatedAt = at))
                dao.insertEvent(EntryEventEntity(UUID.randomUUID().toString(), job.entryId, EVENT_TRANSCRIBED, at, null))
            }
        }
    }

    private suspend fun fail(job: TranscriptionJobEntity, message: String, giveUp: Boolean) {
        val attempts = job.attempts + 1
        val state = if (giveUp) TranscriptionState.FAILED else TranscriptionState.RETRY_PENDING
        val notBefore = if (giveUp) now() else now() + BASE_RETRY_DELAY_MS * (1L shl (attempts - 1))
        dao.upsertJob(job.copy(state = state.name, attempts = attempts, lastError = message, updatedAt = notBefore))
        if (!giveUp) scheduleRetry()
    }

    companion object {
        const val EVENT_TRANSCRIBED = "TRANSCRIBED"
        private const val MAX_ATTEMPTS = 3
        private const val BASE_RETRY_DELAY_MS = 30_000L
    }
}
