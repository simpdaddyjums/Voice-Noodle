package com.voicenoodle.app.audio

import kotlin.math.ln
import kotlin.math.sqrt

/** One look at the voice. [midi] is a fractional MIDI note (60.5 is halfway from C to C♯), or null when nobody is singing. */
data class VoiceReading(val midi: Float?, val level: Float, val clarity: Float)

/**
 * Finds the pitch of one voice, with the McLeod method: it slides the sound over itself and looks
 * for the shift at which it lines up best. That shift is one wave of the note.
 *
 * Feed it microphone samples of any length with [feed]; it calls back about 50 times a second.
 */
class PitchDetector(private val sampleRate: Int, private val onReading: (VoiceReading) -> Unit) {
    // A voice needs nothing above 4 kHz here, so half the rate does the same job for a quarter of the work.
    private val rate = sampleRate / 2f
    private val window = 1024
    private val hop = (rate / 50f).toInt()
    private val minLag = (rate / HIGHEST_HZ).toInt()
    private val maxLag = (rate / LOWEST_HZ).toInt()

    private val fir = FloatArray(5)
    private var odd = false
    private val buffer = FloatArray(window)
    private var filled = 0
    private var sinceLast = 0
    private val ordered = FloatArray(window)
    private var write = 0
    private val nsdf = FloatArray(maxLag + 2)
    private val recent = ArrayDeque<Float>()
    private var silentFor = 0

    fun feed(samples: FloatArray, count: Int = samples.size) {
        for (i in 0 until count) {
            fir[0] = fir[1]; fir[1] = fir[2]; fir[2] = fir[3]; fir[3] = fir[4]; fir[4] = samples[i]
            odd = !odd
            if (odd) continue
            buffer[write] = (fir[0] + 4f * fir[1] + 6f * fir[2] + 4f * fir[3] + fir[4]) / 16f
            write = (write + 1) % window
            if (filled < window) filled++
            if (++sinceLast >= hop && filled == window) { sinceLast = 0; look() }
        }
    }

    private fun look() {
        var mean = 0f
        for (i in 0 until window) { ordered[i] = buffer[(write + i) % window]; mean += ordered[i] }
        mean /= window
        var energy = 0f
        for (i in 0 until window) { ordered[i] -= mean; energy += ordered[i] * ordered[i] }
        val level = sqrt(energy / window)
        if (level < QUIET) return silence(level, 0f)

        // m(lag) = how much energy the two overlapping pieces hold; nsdf is 1 when they match exactly.
        var m = 2f * energy
        for (lag in 0..maxLag + 1) {
            if (lag > 0) m -= ordered[lag - 1] * ordered[lag - 1] + ordered[window - lag] * ordered[window - lag]
            var r = 0f
            for (j in 0 until window - lag) r += ordered[j] * ordered[j + lag]
            nsdf[lag] = if (m > 1e-9f) 2f * r / m else 0f
        }

        // The tallest point of each hump after the first dip; then the first one nearly as tall as the best.
        var lag = 1
        while (lag <= maxLag && nsdf[lag] > 0f) lag++
        var best = 0f
        val peaks = ArrayList<Int>()
        while (lag <= maxLag) {
            while (lag <= maxLag && nsdf[lag] <= 0f) lag++
            var top = -1
            while (lag <= maxLag && nsdf[lag] > 0f) {
                if (lag >= minLag && nsdf[lag] >= nsdf[lag - 1] && nsdf[lag] > nsdf[lag + 1] && (top < 0 || nsdf[lag] > nsdf[top])) top = lag
                lag++
            }
            if (top > 0) { peaks += top; if (nsdf[top] > best) best = nsdf[top] }
        }
        val pick = peaks.firstOrNull { nsdf[it] >= best * 0.9f }
        if (pick == null || nsdf[pick] < CLEAR) return silence(level, best)

        val a = nsdf[pick - 1]; val b = nsdf[pick]; val c = nsdf[pick + 1]
        val bend = a - 2f * b + c
        val exact = pick + if (bend < 0f) 0.5f * (a - c) / bend else 0f
        val midi = 69f + 12f * ln(rate / exact / 440f) / LN2

        silentFor = 0
        recent.addLast(midi); if (recent.size > 3) recent.removeFirst()
        onReading(VoiceReading(recent.sorted()[recent.size / 2], level, b))
    }

    private fun silence(level: Float, clarity: Float) {
        if (++silentFor >= 2) recent.clear()
        onReading(VoiceReading(null, level, clarity))
    }

    private companion object {
        const val LOWEST_HZ = 70f
        const val HIGHEST_HZ = 1100f
        const val QUIET = 0.004f
        const val CLEAR = 0.8f
        val LN2 = ln(2f)
    }
}
