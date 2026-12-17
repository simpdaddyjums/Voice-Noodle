package com.voicenoodle.app.audio

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.pow
import kotlinx.coroutines.channels.Channel

/** One recorded piano note. */
class PianoSample(val midi: Int, val sampleRate: Int, val data: FloatArray)

/** Reads a 16-bit mono WAV file. */
fun readWav(midi: Int, bytes: ByteArray): PianoSample {
    fun u8(i: Int) = bytes[i].toInt() and 0xff
    fun int(i: Int) = u8(i) or (u8(i + 1) shl 8) or (u8(i + 2) shl 16) or (u8(i + 3) shl 24)
    var at = 12; var rate = 44100
    while (at + 8 <= bytes.size) {
        val id = bytes.decodeToString(at, at + 4); val size = int(at + 4)
        if (id == "fmt ") rate = int(at + 12)
        if (id == "data") {
            val n = min(size, bytes.size - at - 8) / 2
            return PianoSample(midi, rate, FloatArray(n) { i -> ((u8(at + 8 + 2 * i) or (bytes[at + 9 + 2 * i].toInt() shl 8)) / 32768f) })
        }
        at += 8 + size + (size and 1)
    }
    error("No sound in the file for note $midi")
}

/** Mixes piano notes into the speakers. [play] is safe from any thread; [render] belongs to the sound thread. */
class Piano(private val sampleRate: Int) {
    private class Voice(val sample: PianoSample, val speed: Double, val gain: Float, val hold: Int) { var at = 0.0; var age = 0 }
    private class Ask(val midi: Int, val gain: Float, val seconds: Float)

    private val asks = Channel<Ask>(Channel.UNLIMITED)
    private val voices = ArrayList<Voice>()
    private val release = sampleRate / 4
    private var samples: List<PianoSample> = emptyList()

    fun load(all: List<PianoSample>) { samples = all }
    fun play(midi: Int, gain: Float, seconds: Float) { if (gain > 0f) asks.trySend(Ask(midi, gain, seconds)) }

    fun render(out: FloatArray) {
        out.fill(0f)
        while (true) {
            val a = asks.tryReceive().getOrNull() ?: break
            val s = samples.minByOrNull { abs(it.midi - a.midi) } ?: continue
            if (voices.size >= 24) voices.removeAt(0)
            voices += Voice(s, 2.0.pow((a.midi - s.midi) / 12.0) * s.sampleRate / sampleRate, a.gain, (a.seconds * sampleRate).toInt())
        }
        val each = voices.iterator()
        while (each.hasNext()) {
            val v = each.next(); val d = v.sample.data
            for (i in out.indices) {
                val k = v.at.toInt()
                val fade = if (v.age <= v.hold) 1f else 1f - (v.age - v.hold) / release.toFloat()
                if (k + 1 >= d.size || fade <= 0f) { each.remove(); break }
                val f = (v.at - k).toFloat()
                out[i] += (d[k] * (1f - f) + d[k + 1] * f) * v.gain * fade
                v.at += v.speed; v.age++
            }
        }
        // A soft ceiling, so chords round off instead of crackling.
        for (i in out.indices) { val x = out[i]; out[i] = x / (1f + 0.25f * abs(x)) }
    }
}
