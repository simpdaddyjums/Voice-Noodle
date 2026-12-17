package com.voicenoodle.app.audio

import com.voicenoodle.app.music.Pitch
import kotlin.math.sqrt

/**
 * YIN pitch detection (de Cheveigné and Kawahara, 2002), tuned for singing voices.
 * Pure Kotlin with no platform calls, so the microphone on every platform feeds the same code.
 */
class YinDetector(
    val sampleRate: Int,
    val frameSize: Int = 2048,
    private val threshold: Float = 0.15f,
    minHz: Double = 65.0,      // a low bass C2
    maxHz: Double = 1200.0,    // above a soprano's high notes
) {
    private val tauMin = (sampleRate / maxHz).toInt().coerceAtLeast(2)
    private val tauMax = (sampleRate / minHz).toInt().coerceAtMost(frameSize / 2)
    private val diff = FloatArray(tauMax + 1)

    private companion object { const val FALLBACK = 0.3f }

    /** Hz and a clarity from 0 to 1, or null when there is no clear pitch. */
    fun detect(frame: FloatArray): Pair<Double, Float>? {
        val w = frameSize - tauMax
        // Difference function.
        for (tau in 1..tauMax) {
            var sum = 0f
            for (j in 0 until w) {
                val d = frame[j] - frame[j + tau]
                sum += d * d
            }
            diff[tau] = sum
        }
        // Cumulative mean normalised difference.
        diff[0] = 1f
        var running = 0f
        for (tau in 1..tauMax) {
            running += diff[tau]
            diff[tau] = if (running == 0f) 1f else diff[tau] * tau / running
        }
        // First dip under the threshold, walked down to its bottom.
        var tau = tauMin
        var found = -1
        while (tau <= tauMax) {
            if (diff[tau] < threshold) {
                while (tau + 1 <= tauMax && diff[tau + 1] < diff[tau]) tau++
                found = tau
                break
            }
            tau++
        }
        if (found < 0) {
            // Breathy voices may never dip under the threshold: try again with a looser one. Taking
            // the first dip (not the deepest) keeps it from landing an octave low.
            tau = tauMin
            while (tau <= tauMax) {
                if (diff[tau] < FALLBACK) {
                    while (tau + 1 <= tauMax && diff[tau + 1] < diff[tau]) tau++
                    found = tau
                    break
                }
                tau++
            }
            if (found < 0) return null
        }
        // Parabolic interpolation for a sub-sample period.
        val better = if (found in 1 until tauMax) {
            val s0 = diff[found - 1]; val s1 = diff[found]; val s2 = diff[found + 1]
            val denom = 2 * (2 * s1 - s2 - s0)
            if (denom == 0f) found.toDouble() else found + (s2 - s0) / denom.toDouble()
        } else found.toDouble()
        return sampleRate / better to (1f - diff[found]).coerceIn(0f, 1f)
    }
}

/** One reading from the microphone. [midi] is null when the singer is quiet or unclear. */
data class PitchReading(val midi: Double?, val level: Float)

/**
 * Collects microphone blocks into overlapping frames, runs YIN on each and smooths the result.
 * The output is what the game draws and scores.
 */
class PitchTracker(sampleRate: Int, private val frameSize: Int = 2048, private val hop: Int = 512) {
    private val detector = YinDetector(sampleRate, frameSize)
    private val ring = FloatArray(frameSize)
    private val frame = FloatArray(frameSize)
    private var filled = 0
    private var sinceHop = 0
    private val recent = ArrayDeque<Double>()
    private var quietFrames = 0
    private var lastMidi: Double? = null

    /** Quietest level that still counts as singing. */
    var gate = 0.012f

    /** Feeds samples (-1..1); calls [onReading] for each new frame. */
    fun feed(samples: FloatArray, count: Int, onReading: (PitchReading) -> Unit) {
        for (i in 0 until count) {
            // Shift-free ring: write at filled index, copy out in order when a hop completes.
            ring[(filled) % frameSize] = samples[i]
            filled++
            sinceHop++
            if (filled >= frameSize && sinceHop >= hop) {
                sinceHop = 0
                val start = filled % frameSize
                for (k in 0 until frameSize) frame[k] = ring[(start + k) % frameSize]
                onReading(analyse(frame))
            }
        }
        if (filled > frameSize * 1000) filled = filled % frameSize + frameSize
    }

    private fun analyse(f: FloatArray): PitchReading {
        var sq = 0.0
        for (x in f) sq += x * x
        val rms = sqrt(sq / f.size).toFloat()
        val level = (rms * 8f).coerceIn(0f, 1f)
        if (rms < gate) return quiet(level)
        val hit = detector.detect(f) ?: return quiet(level)
        if (hit.second < 0.7f) return quiet(level)
        val midi = Pitch.hzToMidi(hit.first)
        quietFrames = 0
        // The median of the last three frames drops one-frame slips, such as a sudden octave jump.
        recent.addLast(midi)
        while (recent.size > 3) recent.removeFirst()
        val smoothed = recent.sorted()[recent.size / 2]
        lastMidi = smoothed
        return PitchReading(smoothed, level)
    }

    private fun quiet(level: Float): PitchReading {
        // Hold the last pitch through a couple of dropped frames so the noodle doesn't flicker.
        quietFrames++
        if (quietFrames <= 2 && lastMidi != null) return PitchReading(lastMidi, level)
        recent.clear()
        lastMidi = null
        return PitchReading(null, level)
    }
}
