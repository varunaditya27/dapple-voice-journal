package com.varunaditya27.dapple.data.transcription

import java.nio.ByteBuffer

/** Raw bindings to libdapple_whisper. Use [WhisperEngine]; this object holds no logic. */
object WhisperNative {
    init {
        System.loadLibrary("dapple_whisper")
    }

    /** Returns a context handle, or 0 when the model cannot be loaded. */
    @JvmStatic external fun nInit(modelPath: String, nativeLibDir: String): Long

    /** [samples] is a direct buffer of [sampleCount] 16 kHz mono floats. Returns UTF-8 text, or null on failure. */
    @JvmStatic external fun nTranscribe(handle: Long, samples: ByteBuffer, sampleCount: Int, threads: Int): ByteArray?

    @JvmStatic external fun nFree(handle: Long)
}
