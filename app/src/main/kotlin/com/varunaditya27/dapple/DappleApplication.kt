package com.varunaditya27.dapple

import android.app.Application
import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.varunaditya27.dapple.data.SettingsStore
import com.varunaditya27.dapple.data.audio.AudioFinalizer
import com.varunaditya27.dapple.data.audio.AudioStorage
import com.varunaditya27.dapple.data.local.DappleDatabase
import com.varunaditya27.dapple.data.repository.EntryRepositoryImpl
import com.varunaditya27.dapple.data.repository.RecordingRepository
import com.varunaditya27.dapple.data.repository.SearchRepositoryImpl
import com.varunaditya27.dapple.data.transcription.TranscriptionCoordinator
import com.varunaditya27.dapple.data.transcription.TranscriptionWorker
import com.varunaditya27.dapple.data.transcription.WhisperEngine
import kotlinx.coroutines.flow.first
import com.varunaditya27.dapple.domain.repository.EntryRepository
import com.varunaditya27.dapple.domain.repository.SearchRepository
import com.varunaditya27.dapple.recording.MediaRecorderAudioRecorder
import com.varunaditya27.dapple.recording.RecordingManager

/** Manual dependency wiring: one object owns every long-lived dependency. */
class AppContainer(private val context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val settings = SettingsStore(context)
    val storage = AudioStorage(context.filesDir)
    val database: DappleDatabase by lazy { DappleDatabase.build(context) }
    val entries: EntryRepository by lazy { EntryRepositoryImpl(database, storage) }
    val search: SearchRepository by lazy { SearchRepositoryImpl(database) }
    val whisper = WhisperEngine(context)
    val transcription: TranscriptionCoordinator by lazy {
        TranscriptionCoordinator(
            scope = appScope,
            database = database,
            storage = storage,
            engine = whisper,
            model = { settings.settings.first().whisperModel },
            scheduleRetry = { TranscriptionWorker.ensureScheduled(context) },
        )
    }
    val recordings: RecordingRepository by lazy {
        RecordingRepository(database, storage, AudioFinalizer(), onCommitted = {
            transcription.kick()
            TranscriptionWorker.ensureScheduled(context)
        })
    }
    val recording: RecordingManager by lazy {
        RecordingManager(
            scope = appScope,
            newRecorder = { MediaRecorderAudioRecorder(context) },
            store = recordings,
            freeBytes = { context.filesDir.usableSpace },
            monotonicMs = SystemClock::elapsedRealtime,
        )
    }
}

class DappleApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.appScope.launch(Dispatchers.IO) {
            container.recordings.recoverDrafts()
            container.transcription.resumeAfterRestart()
        }
    }
}
