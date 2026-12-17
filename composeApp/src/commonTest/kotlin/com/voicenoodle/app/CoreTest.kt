package com.voicenoodle.app

import com.voicenoodle.app.audio.PitchTracker
import com.voicenoodle.app.audio.YinDetector
import com.voicenoodle.app.game.Chart
import com.voicenoodle.app.game.GameEngine
import com.voicenoodle.app.game.Grade
import com.voicenoodle.app.game.Leaning
import com.voicenoodle.app.game.PlaySettings
import com.voicenoodle.app.game.RandomRound
import com.voicenoodle.app.music.Pitch
import com.voicenoodle.app.music.SongBook
import com.voicenoodle.app.music.noteToMidi
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PitchTest {
    private val rate = 44100

    /** A voice-like tone: a fundamental with a few weaker overtones. */
    private fun tone(hz: Double, n: Int = 2048, overtones: Boolean = true) = FloatArray(n) { i ->
        val t = i.toDouble() / rate
        var s = sin(2 * PI * hz * t)
        if (overtones) s += 0.5 * sin(2 * PI * 2 * hz * t) + 0.25 * sin(2 * PI * 3 * hz * t)
        (s * 0.3).toFloat()
    }

    @Test fun findsPitchesAcrossVoices() {
        val yin = YinDetector(rate)
        for (hz in listOf(98.0, 130.81, 220.0, 261.63, 440.0, 659.25, 880.0)) {
            val got = assertNotNull(yin.detect(tone(hz))).first
            val cents = 1200 * kotlin.math.ln(got / hz) / kotlin.math.ln(2.0)
            assertTrue(abs(cents) < 5, "$hz Hz read as $got Hz ($cents cents)")
        }
    }

    @Test fun silenceHasNoPitch() {
        assertNull(YinDetector(rate).detect(FloatArray(2048)))
    }

    @Test fun trackerReportsMidi() {
        val tracker = PitchTracker(rate)
        var last: Double? = null
        val block = tone(261.63, 8192)
        tracker.feed(block, block.size) { last = it.midi }
        assertTrue(abs(assertNotNull(last) - 60.0) < 0.1)
    }

    @Test fun anyOctaveCounts() {
        assertEquals(0.0, Pitch.centsOffAnyOctave(48.0, 60), 1e-9)
        assertEquals(0.0, Pitch.centsOffAnyOctave(72.0, 60), 1e-9)
        assertEquals(-20.0, Pitch.centsOffAnyOctave(47.8, 60), 1e-9)
        assertEquals(30.0, Pitch.centsOffAnyOctave(72.3, 60), 1e-9)
        assertEquals(61.7, Pitch.foldNear(49.7, 60.0), 1e-9)
    }

    @Test fun parsesNotes() {
        assertEquals(60, noteToMidi("C4"))
        assertEquals(69, noteToMidi("A4"))
        assertEquals(55, noteToMidi("G3"))
        assertEquals(66, noteToMidi("F#4"))
    }
}

class SongTest {
    @Test fun nineSongsAndAWarmUp() {
        assertEquals(9, SongBook.songs.size)
        assertEquals(10, SongBook.all.size)
        assertEquals(SongBook.all.size, SongBook.all.map { it.id }.toSet().size)
    }

    @Test fun everySongIsInCMajorAndFillsWholeBars() {
        SongBook.all.forEach { song ->
            song.notes.forEach { assertTrue(Pitch.isWhiteKey(it.midi), "${song.title} has a note off the C major scale") }
            val bars = song.lengthBeats / song.beatsPerBar
            assertEquals(bars, kotlin.math.round(bars), 1e-9, "${song.title} is ${song.lengthBeats} beats")
            val chordBeats = song.chords.sumOf { it.beats }
            assertEquals(song.lengthBeats, chordBeats, 1e-9, "${song.title} chords don't cover the tune")
        }
    }

    @Test fun randomRoundStartsCloseThenWidens() {
        val chart = RandomRound.chart(random = Random(7))
        assertEquals(RandomRound.NOTES, chart.notes.size)
        val steps = chart.notes.zipWithNext { a, b -> abs(a.midi - b.midi) }
        assertTrue(steps.take(4).all { it in 1..2 }, "first notes should be neighbours: $steps")
        assertTrue(steps.drop(19).any { it >= 5 }, "late notes should leap: $steps")
        assertTrue(chart.notes.all { it.midi in 60..72 })
    }
}

class EngineTest {
    private val chart = Chart.fromSong(SongBook.byId("hotcross")!!)

    private fun run(engine: GameEngine, seconds: Double, sing: (GameEngine) -> Double?) {
        var t = 0.0
        while (t < seconds && !engine.finished) {
            engine.update(1.0 / 60, sing(engine))
            t += 1.0 / 60
        }
    }

    @Test fun perfectSingingScoresHigh() {
        val e = GameEngine(chart, PlaySettings(waitForMe = false))
        run(e, 60.0) { it.current?.midi?.toDouble() }
        assertTrue(e.finished)
        val s = e.summary()
        assertEquals(3, s.stars)
        assertTrue(s.results().all { it == Grade.SPOT_ON })
    }

    @Test fun waitForMeHoldsTheSong() {
        val e = GameEngine(chart, PlaySettings(waitForMe = true))
        run(e, 10.0) { null }
        assertEquals(chart.notes.first(), e.waiting)
        assertEquals(chart.notes.first().start, e.time, 1e-9)
        // Sing it an octave down and it lets go.
        run(e, 0.5) { (it.waiting?.midi ?: 60) - 12.0 }
        assertTrue(e.time > chart.notes.first().start)
    }

    @Test fun waitForMeStillScoresGoodSinging() {
        val e = GameEngine(chart, PlaySettings(waitForMe = true))
        run(e, 60.0) { g -> (g.waiting ?: g.current ?: g.upcoming)?.midi?.toDouble() }
        assertTrue(e.finished)
        assertEquals(chart.notes.size, e.summary().spotOn)
    }

    @Test fun findsTheLowNotes() {
        val e = GameEngine(chart, PlaySettings(waitForMe = false))
        // Sings every E 25 cents flat, every other note in tune.
        run(e, 60.0) { g -> g.current?.let { if (it.midi % 12 == 4) it.midi - 0.25 else it.midi.toDouble() } }
        val mi = e.summary().tendencies.first { it.pitchClass == 4 }
        assertEquals(Leaning.LOW, mi.leaning)
        assertTrue(abs(mi.averageCents!! + 25) < 2)
        assertTrue(e.summary().tip().contains("Mi"))
    }

    private fun com.voicenoodle.app.game.RoundSummary.results() =
        List(spotOn) { Grade.SPOT_ON } + List(close) { Grade.CLOSE } + List(missed) { Grade.MISSED }
}
