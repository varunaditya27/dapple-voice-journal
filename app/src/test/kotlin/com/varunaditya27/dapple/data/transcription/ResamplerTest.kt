package com.varunaditya27.dapple.data.transcription

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ResamplerTest {
    private fun tone(freq: Double, rate: Int, seconds: Int) =
        FloatArray(rate * seconds) { sin(2 * PI * freq * it / rate).toFloat() }

    private fun resample(input: FloatArray, inRate: Int, outRate: Int, blockSize: Int = 4410): FloatArray {
        val resampler = Resampler(inRate, outRate)
        val out = ArrayList<Float>()
        var i = 0
        while (i < input.size) {
            val n = minOf(blockSize, input.size - i)
            resampler.process(input.copyOfRange(i, i + n), n) { chunk, count -> for (k in 0 until count) out += chunk[k] }
            i += n
        }
        resampler.finish { chunk, count -> for (k in 0 until count) out += chunk[k] }
        return out.toFloatArray()
    }

    private fun rms(samples: FloatArray, from: Int, to: Int): Double {
        var sum = 0.0
        for (i in from until to) sum += samples[i] * samples[i]
        return sqrt(sum / (to - from))
    }

    @Test fun outputLengthMatchesTheRateRatio() {
        val out = resample(tone(440.0, 44_100, 2), 44_100, 16_000)
        assertTrue(abs(out.size - 32_000) <= 1, "got ${out.size}")
    }

    @Test fun speechBandToneKeepsItsLevel() {
        val out = resample(tone(1_000.0, 44_100, 2), 44_100, 16_000)
        assertEquals(0.707, rms(out, 4_000, 28_000), 0.02)
    }

    @Test fun toneAboveTheNewNyquistIsRemoved() {
        val out = resample(tone(10_000.0, 44_100, 2), 44_100, 16_000)
        assertTrue(rms(out, 4_000, 28_000) < 0.05)
    }

    @Test fun resultDoesNotDependOnBlockSize() {
        val input = tone(700.0, 44_100, 1)
        val a = resample(input, 44_100, 16_000, blockSize = 4410)
        val b = resample(input, 44_100, 16_000, blockSize = 333)
        assertEquals(a.size, b.size)
        for (i in a.indices) assertEquals(a[i].toDouble(), b[i].toDouble(), 1e-5)
    }

    @Test fun equalRatesPassThrough() {
        val input = tone(300.0, 16_000, 1)
        assertEquals(input.toList(), resample(input, 16_000, 16_000).toList())
    }
}
