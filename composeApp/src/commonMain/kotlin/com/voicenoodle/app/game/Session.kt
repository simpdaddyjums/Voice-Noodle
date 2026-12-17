package com.voicenoodle.app.game

import com.voicenoodle.app.music.Degree
import com.voicenoodle.app.music.Key
import com.voicenoodle.app.music.Song
import com.voicenoodle.app.music.centsOff
import kotlin.math.abs
import kotlin.math.min
import kotlin.random.Random

/** A note to sing, timed in seconds. */
data class ChartNote(val index: Int, val degree: Degree, val midi: Int, val lane: Int, val start: Float, val end: Float)

/** A piano note to play when the song reaches [at]. [guide] marks the tune itself, as opposed to the left hand. */
data class Cue(val at: Float, val midi: Int, val seconds: Float, val guide: Boolean)

class Chart(val title: String, val key: Key, val beat: Float, val notes: List<ChartNote>, val cues: List<Cue>) {
    val end: Float = (notes.lastOrNull()?.end ?: 0f) + beat

    companion object {
        fun of(song: Song, key: Key): Chart {
            val beat = 60f / song.bpm
            val notes = song.notes.mapIndexed { i, n ->
                ChartNote(i, n.degree, key.midi(n.degree), key.laneOf(n.degree), n.start * beat, (n.start + n.beats) * beat)
            }
            val cues = ArrayList<Cue>()
            notes.forEach { cues += Cue(it.start, it.midi, (it.end - it.start) * 0.95f, guide = true) }
            song.chords.forEach { c ->
                fun tone(up: Int): Int { val s = c.step + up; return key.midi(Degree(s % key.scale.size, s / key.scale.size - 1)) }
                var at = 0f; var strum = 0
                while (at < c.beats - 0.01f) {
                    val len = min(song.pulse, c.beats - at) * beat
                    val t = (c.start + at) * beat
                    if (strum % 2 == 0) cues += Cue(t, tone(0), len * 1.6f, guide = false)
                    else { cues += Cue(t, tone(2), len, guide = false); cues += Cue(t, tone(4), len, guide = false) }
                    at += song.pulse; strum++
                }
            }
            return Chart(song.title, key, beat, notes, cues.sortedBy { it.at })
        }

        /** Notes picked at random. They start next door to each other, then the jumps get wider. */
        fun random(key: Key, count: Int = 24, bpm: Int = 84, random: Random = Random.Default): Chart {
            val beat = 60f / bpm
            var lane = 0
            val notes = List(count) { i ->
                if (i > 0) {
                    val reach = 1 + i * 5 / count
                    lane = (0 until key.laneCount).filter { it != lane && abs(it - lane) <= reach }.random(random)
                }
                val d = key.laneDegree(lane)
                ChartNote(i, d, key.midi(d), lane, i * 3f * beat, (i * 3f + 2f) * beat)
            }
            return Chart("Random notes", key, beat, notes, notes.map { Cue(it.start, it.midi, 2f * beat, guide = true) })
        }
    }
}

/** How close counts as in tune. 100 cents is the distance between two neighbouring piano keys. */
enum class Closeness(val label: String, val cents: Float) { RELAXED("Relaxed", 60f), STEADY("Steady", 40f), PRECISE("Precise", 25f) }

enum class Verdict { LOVELY, GOOD, NOT_QUITE }

class NoteResult(val note: ChartNote, val verdict: Verdict, /** Average distance, below zero when flat; null if nothing was heard. */ val cents: Float?)

/**
 * One run through a [chart]. Call [advance] every frame with the newest pitch. It moves the song on,
 * judges the singing and returns the piano notes that are due.
 *
 * With [waits] on, the song stands still at each note until it is sung in tune.
 * [micDelay] is how many seconds late the voice arrives.
 */
class Session(val chart: Chart, val closeness: Closeness, val waits: Boolean, private val micDelay: Float = 0f) {
    var time: Float = -4f * chart.beat; private set
    val results = ArrayList<NoteResult>()
    var inARow = 0; private set
    var bestInARow = 0; private set

    /** The note being sung now, or null between notes. */
    var active: ChartNote? = null; private set
    /** How far the voice is from [active], in cents; null when it can't be told. */
    var cents: Float? = null; private set
    val inTune: Boolean get() = cents?.let { abs(it) <= closeness.cents } ?: false
    /** Share of the active note sung so far, 0 to 1. */
    var filled = 0f; private set
    val finished: Boolean get() = time >= chart.end
    val sung: Int get() = results.count { it.verdict != Verdict.NOT_QUITE }

    private var next = 0
    private var nextCue = 0
    private var heard = 0f; private var hit = 0f; private var judged = 0f; private var sum = 0f; private var coast = 0f

    fun advance(dt: Float, midi: Float?): List<Cue> {
        if (finished) return emptyList()
        val note = chart.notes.getOrNull(next)
        val delay = if (waits) 0f else micDelay
        val at = time - delay
        active = note?.takeIf { at >= it.start }
        cents = if (note != null && midi != null && (active != null || note.start - at < chart.beat)) centsOff(midi, note.midi) else null

        var step = dt
        active?.let { n ->
            val length = n.end - n.start
            // Nobody lands a note at once, so its first moment is free.
            val grace = if (waits) 0f else min(0.15f, length * 0.25f)
            val c = cents
            if (waits) {
                coast = if (inTune) 0.12f else coast - dt
                if (coast <= 0f) step = 0f
            }
            if (at - n.start >= grace) {
                judged += dt
                // Further than a minor third away is another note, or a slide; it misses but doesn't skew the average.
                if (c != null) { if (abs(c) <= 300f) { heard += dt; sum += c * dt }; if (inTune) hit += dt }
            }
            filled = if (waits) ((time - n.start) / length).coerceIn(0f, 1f) else (hit / (length - grace)).coerceIn(0f, 1f)
        }

        time += step
        while (note != null && next < chart.notes.size && time - delay >= chart.notes[next].end) finish(chart.notes[next])

        val due = ArrayList<Cue>()
        while (nextCue < chart.cues.size && chart.cues[nextCue].at <= time) due += chart.cues[nextCue++]
        return due
    }

    private fun finish(n: ChartNote) {
        val share = if (judged > 0f) hit / judged else 0f
        val verdict = when {
            share >= 0.75f -> Verdict.LOVELY
            waits || share >= 0.45f -> Verdict.GOOD
            else -> Verdict.NOT_QUITE
        }
        results += NoteResult(n, verdict, if (heard > 0.05f) sum / heard else null)
        inARow = if (verdict == Verdict.NOT_QUITE) 0 else inARow + 1
        bestInARow = maxOf(bestInARow, inARow)
        heard = 0f; hit = 0f; judged = 0f; sum = 0f; coast = 0f; filled = 0f; active = null
        next++
    }
}
