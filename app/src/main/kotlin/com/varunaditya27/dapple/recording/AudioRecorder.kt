package com.varunaditya27.dapple.recording

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/** Thin seam over [MediaRecorder] so the recording state machine can be tested without hardware. */
interface AudioRecorder {
    fun start(file: File, onError: () -> Unit)
    fun pause()
    fun resume()

    /** Peak input level since the last call, 0..1. */
    fun level(): Float
    fun stop()
    fun release()
}

class MediaRecorderAudioRecorder(private val context: Context) : AudioRecorder {
    private var recorder: MediaRecorder? = null

    override fun start(file: File, onError: () -> Unit) {
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        recorder = r
        r.setAudioSource(MediaRecorder.AudioSource.MIC)
        r.setOutputFormat(MediaRecorder.OutputFormat.AAC_ADTS)
        r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        r.setAudioChannels(1)
        r.setAudioSamplingRate(SAMPLE_RATE)
        r.setAudioEncodingBitRate(BIT_RATE)
        r.setOutputFile(file)
        r.setOnErrorListener { _, _, _ -> onError() }
        r.prepare()
        r.start()
    }

    override fun pause() = requireNotNull(recorder).pause()

    override fun resume() = requireNotNull(recorder).resume()

    override fun level(): Float = (recorder?.maxAmplitude ?: 0) / 32767f

    override fun stop() = requireNotNull(recorder).stop()

    override fun release() {
        recorder?.release()
        recorder = null
    }

    private companion object {
        const val SAMPLE_RATE = 44_100
        const val BIT_RATE = 64_000
    }
}
