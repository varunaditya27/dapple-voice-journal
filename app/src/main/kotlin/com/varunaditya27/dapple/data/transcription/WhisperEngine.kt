package com.varunaditya27.dapple.data.transcription

import android.content.Context
import com.varunaditya27.dapple.domain.repository.ModelMissingException
import com.varunaditya27.dapple.domain.repository.TranscriptionEngine
import com.varunaditya27.dapple.domain.repository.TranscriptionOutput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * whisper.cpp behind [TranscriptionEngine]. Models are read from the app's own external folder
 * (`Android/data/<package>/files/models/ggml-<name>.bin`), which needs no storage permission.
 */
class WhisperEngine(
    private val context: Context,
    private val decoder: PcmDecoder = PcmDecoder(),
    private val threads: Int = Runtime.getRuntime().availableProcessors().coerceIn(2, 4),
) : TranscriptionEngine {

    fun modelFile(model: String): File? =
        context.getExternalFilesDir("models")?.resolve("ggml-$model.bin")?.takeIf { it.isFile && it.length() > 0 }

    override suspend fun transcribe(audio: File, model: String): TranscriptionOutput = withContext(Dispatchers.Default) {
        val modelPath = modelFile(model) ?: throw ModelMissingException(model)
        val pcm = decoder.decode(audio, expectedDurationMs = audio.length() * 8 * 1000 / 64_000)
        val handle = WhisperNative.nInit(modelPath.path, context.applicationInfo.nativeLibraryDir)
        check(handle != 0L) { "Could not load $model" }
        try {
            val bytes = WhisperNative.nTranscribe(handle, pcm.buffer, pcm.sampleCount, threads)
                ?: error("Transcription failed")
            TranscriptionOutput(TranscriptCleaner.clean(String(bytes, Charsets.UTF_8)), ENGINE, model)
        } finally {
            WhisperNative.nFree(handle)
        }
    }

    companion object {
        const val ENGINE = "whisper.cpp"
    }
}
