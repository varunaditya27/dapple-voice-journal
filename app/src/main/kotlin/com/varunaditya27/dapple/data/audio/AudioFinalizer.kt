package com.varunaditya27.dapple.data.audio

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import com.varunaditya27.dapple.domain.repository.NothingRecordedException
import java.io.File
import java.nio.ByteBuffer

/** Turns the streaming AAC captured by the recorder into a playable M4A without re-encoding. */
class AudioFinalizer {
    /** Returns the duration in milliseconds, measured from the written samples. */
    fun remux(input: File, output: File): Long {
        if (!input.exists() || input.length() == 0L) throw NothingRecordedException()
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(input.path)
            val track = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: throw NothingRecordedException()
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)

            val muxer = MediaMuxer(output.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var started = false
            var lastSampleUs = 0L
            var samples = 0
            try {
                val index = muxer.addTrack(format)
                muxer.start()
                started = true
                val buffer = ByteBuffer.allocate(BUFFER_BYTES)
                val info = MediaCodec.BufferInfo()
                while (true) {
                    val size = extractor.readSampleData(buffer, 0)
                    if (size < 0) break
                    val keyFrame = if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                    info.set(0, size, extractor.sampleTime, keyFrame)
                    muxer.writeSampleData(index, buffer, info)
                    lastSampleUs = extractor.sampleTime
                    samples++
                    extractor.advance()
                }
            } finally {
                if (started) runCatching { muxer.stop() }
                muxer.release()
            }
            if (samples == 0) throw NothingRecordedException()
            val frameUs = 1_000_000L * AAC_FRAME_SAMPLES / format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            return (lastSampleUs + frameUs) / 1000
        } finally {
            extractor.release()
        }
    }

    /** Container-reported duration; used to double-check a finished file and to size recovered ones. */
    fun probeDurationMs(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.path)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            retriever.release()
        }
    }

    private companion object {
        const val BUFFER_BYTES = 256 * 1024
        const val AAC_FRAME_SAMPLES = 1024
    }
}
