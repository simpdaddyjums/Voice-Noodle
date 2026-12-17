@file:OptIn(ExperimentalAtomicApi::class)

package com.voicenoodle.app.audio

import com.voicenoodle.app.music.Pitch
import kotlin.concurrent.Volatile
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * A small toy-piano synth: a few decaying harmonics per note with a soft hammer at the start.
 * It renders plain float samples, so each platform only has to hand blocks to its speaker.
 *
 * [play] may be called from any thread; it queues the note, and the audio thread picks it up on
 * its next block. Only the audio thread touches the voices, so nothing needs a lock.
 */
class PianoSynth(private val sampleRate: Int) {
    private class Note(val midi: Int, val seconds: Double, val loud: Float)

    private inner class Voice(val midi: Int, val loud: Float, val holdSamples: Int) {
        val step = DoubleArray(HARMONICS.size) { h -> Pitch.midiToHz(midi.toDouble()) * (h + 1) / sampleRate }
        val phase = DoubleArray(HARMONICS.size)
        val amp = DoubleArray(HARMONICS.size) { h -> HARMONICS[h].toDouble() }
        var age = 0
        var release = -1
    }

    private val pending = AtomicReference<List<Note>>(emptyList())
    private val stopRequested = AtomicReference(false)
    private val voices = ArrayList<Voice>()
    private val table = FloatArray(TABLE) { sin(2 * PI * it / TABLE).toFloat() }
    // Higher harmonics fade faster, which is most of what makes a piano sound like one.
    private val decay = DoubleArray(HARMONICS.size) { h -> exp(-(1.1 + h * 0.9) / sampleRate) }

    /** Notes sounding now, for lighting the keys. */
    @Volatile
    var sounding: Set<Int> = emptySet()
        private set

    @Volatile
    var volume = 0.8f

    fun play(midi: Int, seconds: Double, loud: Float) {
        val n = Note(midi, seconds, loud)
        while (true) {
            val old = pending.load()
            if (pending.compareAndSet(old, old + n)) break
        }
    }

    fun stopAll() = stopRequested.store(true)

    /** Mixes [count] samples into [out] (overwrites). Call from the audio thread only. */
    fun render(out: FloatArray, count: Int) {
        if (stopRequested.exchange(false)) voices.forEach { if (it.release < 0) it.release = 0 }
        pending.exchange(emptyList()).forEach { n ->
            // Re-striking a key replaces the old voice instead of stacking.
            voices.removeAll { it.midi == n.midi }
            voices += Voice(n.midi, n.loud, (n.seconds * sampleRate).toInt())
            if (voices.size > MAX_VOICES) voices.removeAt(0)
        }

        for (i in 0 until count) out[i] = 0f
        val gain = volume * 0.22f
        val it = voices.iterator()
        while (it.hasNext()) {
            val v = it.next()
            var done = false
            for (i in 0 until count) {
                if (v.release < 0 && v.age >= v.holdSamples) v.release = 0
                var env = if (v.age < ATTACK) v.age.toFloat() / ATTACK else 1f
                if (v.release >= 0) {
                    val r = 1f - v.release.toFloat() / RELEASE
                    v.release++
                    if (r <= 0f) { done = true; break }
                    env *= r
                }
                var s = 0.0
                for (h in HARMONICS.indices) {
                    val p = v.phase[h]
                    s += v.amp[h] * table[(p * TABLE).toInt() and (TABLE - 1)]
                    var np = p + v.step[h]
                    if (np >= 1.0) np -= 1.0
                    v.phase[h] = np
                    v.amp[h] *= decay[h]
                }
                out[i] += (s * env * v.loud * gain).toFloat()
                v.age++
            }
            if (done) it.remove()
        }
        sounding = voices.filter { it.release < 0 }.map { it.midi }.toSet()
        for (i in 0 until count) out[i] = softClip(out[i])
    }

    private fun softClip(x: Float): Float = when {
        x > 1f -> 1f
        x < -1f -> -1f
        else -> x * (1.5f - 0.5f * x * x)
    }

    private companion object {
        val HARMONICS = floatArrayOf(1f, 0.45f, 0.22f, 0.12f, 0.06f, 0.03f)
        const val TABLE = 4096
        const val ATTACK = 220
        const val RELEASE = 5000
        const val MAX_VOICES = 24
    }
}
