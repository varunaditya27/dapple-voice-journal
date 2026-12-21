package com.varunaditya27.dapple.data.transcription

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** 16 kHz mono float samples in native memory, which keeps long recordings off the Java heap. */
class Pcm16k(val buffer: ByteBuffer, val sampleCount: Int)

class PcmDecoder {
    /** Decodes [file] to 16 kHz mono. [expectedDurationMs] only sizes the first allocation. */
    fun decode(file: File, expectedDurationMs: Long): Pcm16k {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(file.path)
            val track = (0 until extractor.trackCount).first {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            }
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
            codec.configure(format, null, null, 0)
            codec.start()

            val sink = Sink(((expectedDurationMs / 1000) + 2).toInt() * TARGET_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var resampler = Resampler(format.getInteger(MediaFormat.KEY_SAMPLE_RATE), TARGET_RATE)
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!inputDone) {
                    val index = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (index >= 0) {
                        val size = extractor.readSampleData(codec.getInputBuffer(index)!!, 0)
                        if (size < 0) {
                            codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val out = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                when {
                    out >= 0 -> {
                        val buffer = codec.getOutputBuffer(out)!!
                        buffer.position(info.offset).limit(info.offset + info.size)
                        val shorts = buffer.order(ByteOrder.nativeOrder()).asShortBuffer()
                        val frames = shorts.remaining() / channels
                        val mono = FloatArray(frames)
                        for (f in 0 until frames) {
                            var sum = 0f
                            for (c in 0 until channels) sum += shorts.get()
                            mono[f] = sum / channels / 32768f
                        }
                        resampler.process(mono, frames, sink::append)
                        codec.releaseOutputBuffer(out, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                    }
                    out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val changed = codec.outputFormat
                        channels = changed.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        resampler = Resampler(changed.getInteger(MediaFormat.KEY_SAMPLE_RATE), TARGET_RATE)
                    }
                }
            }
            resampler.finish(sink::append)
            return Pcm16k(sink.buffer, sink.count)
        } finally {
            codec?.runCatching { stop() }
            codec?.release()
            extractor.release()
        }
    }

    private class Sink(initialSamples: Int) {
        var buffer: ByteBuffer = allocate(initialSamples.coerceAtLeast(TARGET_RATE))
        var count = 0

        fun append(samples: FloatArray, n: Int) {
            if ((count + n) * 4 > buffer.capacity()) {
                val bigger = allocate((buffer.capacity() / 4) * 2 + n)
                buffer.position(0).limit(count * 4)
                bigger.put(buffer)
                buffer = bigger
            }
            buffer.position(count * 4)
            buffer.asFloatBuffer().put(samples, 0, n)
            count += n
        }

        private fun allocate(samples: Int): ByteBuffer = ByteBuffer.allocateDirect(samples * 4).order(ByteOrder.nativeOrder())
    }

    private companion object {
        const val TARGET_RATE = 16_000
        const val TIMEOUT_US = 10_000L
    }
}
