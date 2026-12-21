package com.varunaditya27.dapple.data.transcription

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Streaming windowed-sinc resampler. Whisper needs 16 kHz, recordings are 44.1 kHz; plain
 * decimation would fold high frequencies back into the speech band, so frequencies above the
 * new Nyquist are filtered out first. Rates are reduced by their gcd so the filter is a small
 * fixed table of phases rather than a per-sample sine evaluation.
 */
class Resampler(inRate: Int, outRate: Int, private val halfTaps: Int = 16) {
    private val passthrough = inRate == outRate
    private val up: Int
    private val down: Int
    private val table: Array<FloatArray>

    private var pending = FloatArray(0)
    private var base = 0L
    private var totalIn = 0L
    private var outIndex = 0L

    init {
        val g = gcd(inRate, outRate)
        up = outRate / g
        down = inRate / g
        val cutoff = min(1.0, outRate.toDouble() / inRate) * 0.97
        table = Array(up) { phase ->
            val frac = phase.toDouble() / up
            val weights = DoubleArray(2 * halfTaps) { t ->
                val d = (t - halfTaps + 1) - frac
                val window = if (kotlin.math.abs(d) < halfTaps) 0.5 * (1 + cos(PI * d / halfTaps)) else 0.0
                cutoff * sinc(cutoff * d) * window
            }
            val sum = weights.sum()
            FloatArray(weights.size) { (weights[it] / sum).toFloat() }
        }
    }

    fun process(input: FloatArray, count: Int, out: (FloatArray, Int) -> Unit) {
        if (passthrough) return out(input, count)
        pending += input.copyOf(count)
        totalIn += count
        produce(flushing = false, out = out)
    }

    /** Emits the tail of the signal, treating the input as followed by silence. */
    fun finish(out: (FloatArray, Int) -> Unit) {
        if (!passthrough) produce(flushing = true, out = out)
    }

    private fun produce(flushing: Boolean, out: (FloatArray, Int) -> Unit) {
        val chunk = FloatArray(CHUNK)
        var n = 0
        val taps = 2 * halfTaps
        while (true) {
            val position = outIndex * down
            val i0 = position / up
            val weights = table[(position % up).toInt()]
            val end = base + pending.size
            if (flushing) {
                if (i0 >= totalIn) break
            } else if (i0 + halfTaps >= end) {
                break
            }
            val first = i0 - halfTaps + 1
            var acc = 0f
            for (t in 0 until taps) {
                val idx = first + t
                if (idx >= base && idx < end) acc += pending[(idx - base).toInt()] * weights[t]
            }
            chunk[n++] = acc
            outIndex++
            if (n == CHUNK) {
                out(chunk, n)
                n = 0
            }
        }
        if (n > 0) out(chunk, n)
        val keepFrom = max(base, outIndex * down / up - halfTaps + 1)
        val drop = (keepFrom - base).toInt().coerceAtMost(pending.size)
        pending = pending.copyOfRange(drop, pending.size)
        base += drop
    }

    private fun sinc(x: Double) = if (x == 0.0) 1.0 else sin(PI * x) / (PI * x)

    private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

    private companion object {
        const val CHUNK = 8192
    }
}
