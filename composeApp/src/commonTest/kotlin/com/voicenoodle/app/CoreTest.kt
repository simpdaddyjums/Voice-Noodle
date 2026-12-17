package com.voicenoodle.app

import com.voicenoodle.app.audio.PitchDetector
import com.voicenoodle.app.audio.VoiceReading
import com.voicenoodle.app.game.*
import com.voicenoodle.app.music.*
import kotlin.math.*
import kotlin.random.Random
import kotlin.test.*

/** A made-up singer: a buzzy tone with vowel-like overtones, a weak fundamental, vibrato and breath. */
fun sing(midi: (Float) -> Float, seconds: Float, rate: Int = 44100, noise: Float = 0.01f, gain: Float = 0.2f): FloatArray {
    val r = Random(7); var phase = 0.0
    return FloatArray((seconds * rate).toInt()) { i ->
        val t = i / rate.toFloat()
        phase += 440.0 * 2.0.pow((midi(t) - 69.0) / 12.0) / rate
        val hz = 440.0 * 2.0.pow((midi(t) - 69.0) / 12.0)
        var x = 0.0; var n = 0.0
        for (h in 1..10) {
            if (h * hz > 5000) break
            val f = h * hz
            val a = (if (h == 1) 0.5 else 1.0 / h) * (1 + 2.5 * exp(-((f - 600) / 200).pow(2)) + 1.5 * exp(-((f - 1100) / 250).pow(2)))
            x += a * sin(2 * PI * h * phase); n += a
        }
        (gain * x / n + noise * (r.nextFloat() - 0.5f) * 2).toFloat()
    }
}

fun readings(sound: FloatArray, rate: Int = 44100): List<VoiceReading> {
    val out = ArrayList<VoiceReading>(); val d = PitchDetector(rate) { out += it }
    sound.toList().chunked(441).forEach { d.feed(it.toFloatArray()) }
    return out
}

class CoreTest {
    @Test fun hearsEveryNoteFromLowToHighVoices() {
        var worst = 0f
        for (rate in listOf(44100, 48000)) for (m in 41..81) {
            val got = readings(sing({ m.toFloat() }, 0.6f, rate), rate).drop(3).map { it.midi }
            assertTrue(got.all { it != null }, "note $m went missing")
            got.forEach { worst = max(worst, abs(it!! - m) * 100f) }
        }
        println("worst steady error: $worst cents")
        assertTrue(worst < 6f, "off by $worst cents")
    }

    @Test fun tellsFlatFromSharp() {
        for (off in listOf(-40f, -20f, 20f, 40f)) {
            val m = readings(sing({ 64f + off / 100f }, 0.5f)).last().midi!!
            assertEquals(off, centsOff(m, 64), 5f)
        }
    }

    @Test fun staysCalmWithVibratoAndBreath() {
        val got = readings(sing({ t -> 62f + 0.4f * sin(2 * PI.toFloat() * 5.5f * t) }, 2f, noise = 0.06f)).drop(3)
        assertTrue(got.count { it.midi == null } < got.size / 20)
        assertTrue(got.mapNotNull { it.midi }.all { abs(it - 62f) < 0.7f }, "jumped octave")
        assertEquals(62f, got.mapNotNull { it.midi }.average().toFloat(), 0.06f)
    }

    @Test fun ignoresSilenceAndNoise() {
        assertTrue(readings(FloatArray(44100)).all { it.midi == null })
        val r = Random(3)
        val noisy = readings(FloatArray(44100) { (r.nextFloat() - 0.5f) * 0.3f })
        assertTrue(noisy.count { it.midi != null } <= noisy.size / 20, "heard notes in noise")
    }

    @Test fun everyOctaveCounts() {
        assertEquals(0f, centsOff(48f, 60), 0.01f); assertEquals(0f, centsOff(84f, 60), 0.01f)
        assertEquals(-30f, centsOff(47.7f, 60), 0.01f); assertEquals(-100f, centsOff(59f, 72), 0.01f)
    }

    @Test fun songsAreWellFormed() {
        assertEquals(SongBook.all.size, SongBook.all.map { it.id }.toSet().size)
        for (s in SongBook.all) {
            assertEquals(s.beats, s.chordBeats, "${s.title}: hands don't line up")
            val c = Chart.of(s, Key())
            assertTrue(c.notes.all { it.midi.mod(12) in Scales.MAJOR.semitones }, s.title)
            assertTrue(c.notes.all { it.lane in 0 until 8 })
        }
    }

    @Test fun randomNotesStartCloseAndNeverRepeat() {
        repeat(50) { seed ->
            val n = Chart.random(Key(), random = Random(seed)).notes
            assertTrue(n.zipWithNext().all { (a, b) -> a.lane != b.lane })
            assertTrue(n.take(4).zipWithNext().all { (a, b) -> abs(a.lane - b.lane) == 1 })
        }
    }

    private fun play(s: Session, voice: (Session) -> Float?): Session {
        var frames = 0
        while (!s.finished && frames++ < 60 * 600) s.advance(1 / 60f, voice(s))
        return s
    }

    @Test fun aGoodSingerGetsEveryNote() {
        for (song in SongBook.all) {
            val s = play(Session(Chart.of(song, Key()), Closeness.PRECISE, false)) { it.chart.notes.lastOrNull { n -> n.start <= it.time }?.let { n -> n.midi - 12.1f } }
            assertEquals(song.notes.size, s.sung, song.title); assertEquals(-10f, s.results.first().cents!!, 1f)
        }
    }

    @Test fun flatSingingIsCaughtAndSilenceIsNotQuite() {
        val c = Chart.of(SongBook.byId("twinkle"), Key())
        val flat = play(Session(c, Closeness.STEADY, false)) { it.active?.let { n -> n.midi - 0.7f } }
        assertEquals(0, flat.sung); assertEquals(-70f, flat.results[0].cents!!, 1f)
        val quiet = play(Session(c, Closeness.RELAXED, false)) { null }
        assertEquals(0, quiet.sung); assertNull(quiet.results[0].cents); assertEquals(c.notes.size, quiet.results.size)
    }

    @Test fun lateMicIsForgivenWhenSet() {
        val c = Chart.of(SongBook.byId("mary"), Key()); val late = 0.2f
        fun voice(s: Session) = c.notes.lastOrNull { it.start <= s.time - late }?.midi?.toFloat()
        val set = play(Session(c, Closeness.STEADY, false, micDelay = late), ::voice)
        assertTrue(set.results.all { it.verdict == Verdict.LOVELY })
    }

    @Test fun waitingHoldsTheSongUntilYouSing() {
        val c = Chart.of(SongBook.byId("buns"), Key())
        val s = Session(c, Closeness.STEADY, true)
        repeat(60 * 20) { s.advance(1 / 60f, null) }
        assertTrue(s.time in 0f..0.05f, "time ran on to ${s.time}"); assertEquals(0, s.results.size)
        play(s) { it.chart.notes.lastOrNull { n -> n.start <= it.time + 0.02f }?.midi?.toFloat() }
        assertTrue(s.finished); assertEquals(c.notes.size, s.sung)
    }

    @Test fun wholeChainFromSoundToScore() {
        val c = Chart.of(SongBook.byId("twinkle"), Key()); val s = Session(c, Closeness.STEADY, false, 0.04f)
        val lead = -s.time
        val sound = sing({ t -> (c.notes.lastOrNull { it.start <= t - lead } ?: c.notes[0]).midi - 12f + 0.1f }, c.end + lead)
        var latest: Float? = null; val d = PitchDetector(44100) { latest = it.midi }
        var i = 0
        while (!s.finished && i + 735 <= sound.size) { d.feed(sound.copyOfRange(i, i + 735)); s.advance(735 / 44100f, latest); i += 735 }
        println("whole chain: ${s.sung} of ${c.notes.size}, first note ${s.results[0].cents} cents")
        assertEquals(c.notes.size, s.sung); assertEquals(10f, s.results[2].cents!!, 6f)
    }
}
