package com.voicenoodle.app.game

import com.voicenoodle.app.music.NoteName
import com.voicenoodle.app.music.NoteNames
import com.voicenoodle.app.music.Pitch
import kotlin.math.abs
import kotlin.math.roundToInt

/** How close counts as in tune, in cents either side. */
enum class Closeness(val cents: Double, val label: String) {
    EASY(40.0, "Easy"), NORMAL(25.0, "Normal"), TIGHT(15.0, "Tight")
}

data class PlaySettings(
    val waitForMe: Boolean = true,
    val closeness: Closeness = Closeness.NORMAL,
    val pianoMelody: Boolean = true,
    val pianoChords: Boolean = true,
    val noteNames: NoteNames = NoteNames.SOLFEGE,
)

/** Something for the piano to play, right now. */
data class PianoCue(val notes: List<Int>, val seconds: Double, val loud: Float)

enum class Grade { SPOT_ON, CLOSE, MISSED }

/** How one note went. */
class NoteResult(val note: ChartNote) {
    var inTune = 0.0
        internal set
    var voiced = 0.0
        internal set
    var caught = false
        internal set
    /** Sum and count of cents offsets while the singer was near this note, for the high/low tendency. */
    var centsSum = 0.0
        internal set
    var centsCount = 0
        internal set

    val accuracy: Double get() = (inTune / note.duration).coerceIn(0.0, 1.0)
    val averageCents: Double? get() = if (centsCount < 3) null else centsSum / centsCount
    val grade: Grade get() = when {
        accuracy >= 0.5 -> Grade.SPOT_ON
        accuracy >= 0.2 || caught -> Grade.CLOSE
        else -> Grade.MISSED
    }
}

/** What the meter says. */
data class Feedback(
    val cents: Double?,
    val inTune: Boolean,
    val text: String,
    val target: Int?,
)

/**
 * Runs one round: moves song time, holds a note at the line while "Wait for me" is on, scores
 * every note by how long it was sung in tune, and tells the piano what to play. It knows nothing
 * about screens or sound cards, so it runs the same on every platform and in tests.
 */
class GameEngine(val chart: Chart, var settings: PlaySettings, leadIn: Double = 3.0) {
    var time: Double = -leadIn
        private set
    var waiting: ChartNote? = null
        private set
    /** Seconds the singer has held the waiting note in tune. */
    var holdProgress: Double = 0.0
        private set
    var paused = false
    val results: List<NoteResult> = chart.notes.map { NoteResult(it) }
    var streak = 0
        private set
    var bestStreak = 0
        private set
    var feedback: Feedback = Feedback(null, false, "Get ready. Sing each note as it lands on the line.", null)
        private set

    private var nextMelody = 0
    private var nextChord = 0
    private var sinceGuide = 0.0
    private var lastFinished = -1

    val finished: Boolean get() = time >= chart.length + 1.0
    val progress: Float get() = (time / chart.length).coerceIn(0.0, 1.0).toFloat()

    /** The note on the line right now, if any. */
    val current: ChartNote? get() = waiting ?: chart.notes.firstOrNull { time >= it.start && time < it.end }
    /** The next note still to come. */
    val upcoming: ChartNote? get() = chart.notes.firstOrNull { it.start > time }

    /** Called once a frame with the seconds since the last one and the sung pitch (MIDI, or null when quiet). */
    fun update(dt: Double, sung: Double?): List<PianoCue> {
        val cues = mutableListOf<PianoCue>()
        if (paused || finished) return cues
        val step = dt.coerceIn(0.0, 0.1)
        val tol = settings.closeness.cents

        waiting?.let { w ->
            val cents = sung?.let { Pitch.centsOffAnyOctave(it, w.midi) }
            if (cents != null && abs(cents) <= tol) holdProgress += step else holdProgress = (holdProgress - step * 0.5).coerceAtLeast(0.0)
            sinceGuide += step
            if (sinceGuide > 4.0 && settings.pianoMelody) {
                sinceGuide = 0.0
                cues += PianoCue(listOf(w.midi), 1.2, 0.8f)
            }
            feedback = feedbackFor(w.midi, sung, waitingFor = true)
            if (holdProgress >= CATCH_SECONDS) {
                results[w.index].caught = true
                waiting = null
                holdProgress = 0.0
            } else {
                return cues
            }
        }

        var next = time + step
        if (settings.waitForMe) {
            val stop = chart.notes.firstOrNull { it.start > time && it.start <= next && !results[it.index].caught }
            if (stop != null) {
                next = stop.start
                waiting = stop
                holdProgress = 0.0
                sinceGuide = 0.0
            }
        }

        // The piano plays whatever starts in (time, next].
        while (nextMelody < chart.notes.size && chart.notes[nextMelody].start <= next) {
            val n = chart.notes[nextMelody++]
            if (settings.pianoMelody) cues += PianoCue(listOf(n.midi), n.duration * 0.95, 0.75f)
        }
        while (nextChord < chart.chords.size && chart.chords[nextChord].start <= next) {
            val c = chart.chords[nextChord++]
            if (settings.pianoChords) cues += PianoCue(c.notes, c.duration * 0.98, 0.35f)
        }

        // Score the note on the line.
        val advanced = next - time
        val active = chart.notes.firstOrNull { next > it.start && time < it.end }
        if (active != null && advanced > 0) {
            val r = results[active.index]
            if (sung != null) {
                val cents = Pitch.centsOffAnyOctave(sung, active.midi)
                r.voiced += advanced
                if (abs(cents) <= tol) r.inTune += advanced
                if (abs(cents) <= 100) { r.centsSum += cents; r.centsCount++ }
            }
        }
        time = next

        // Streaks count each note once it is over.
        chart.notes.forEach { n ->
            if (n.index > lastFinished && time >= n.end) {
                lastFinished = n.index
                if (results[n.index].grade != Grade.MISSED) { streak++; bestStreak = maxOf(bestStreak, streak) } else streak = 0
            }
        }

        val target = (waiting ?: current ?: upcoming)?.midi
        feedback = if (target == null) Feedback(null, false, "All done. Nice singing.", null) else feedbackFor(target, sung, waitingFor = false)
        return cues
    }

    private fun feedbackFor(target: Int, sung: Double?, waitingFor: Boolean): Feedback {
        val name = NoteName.of(target, settings.noteNames, chart.key)
        if (sung == null) {
            val text = when {
                waitingFor -> "Sing $name to keep going. There's no rush."
                time < 0 -> "Get ready. The first note is $name."
                current == null -> "Next up: $name."
                else -> "Sing $name."
            }
            return Feedback(null, false, text, target)
        }
        val cents = Pitch.centsOffAnyOctave(sung, target)
        return Feedback(cents, abs(cents) <= settings.closeness.cents, Coach.say(cents, settings.closeness.cents, name), target)
    }

    fun summary(): RoundSummary = RoundSummary.from(chart, results, bestStreak, settings)

    companion object {
        /** How long a held note must be in tune before "Wait for me" lets the song go on. */
        const val CATCH_SECONDS = 0.25
    }
}

/** The words on the pitch meter: what to do, then how far. */
object Coach {
    fun say(cents: Double, tolerance: Double, name: String): String {
        val n = abs(cents).roundToInt()
        return when {
            n <= 6 -> "Right on $name. Hold it there."
            n <= tolerance -> "In tune. ${if (cents < 0) "A hair low" else "A hair high"}, and that counts."
            n > 250 -> "That's a different note. Find $name."
            cents < 0 && n > 80 -> "$n cents low. Slide up to $name."
            cents > 0 && n > 80 -> "$n cents high. Slide down to $name."
            cents < 0 -> "$n cents low. Go a little higher."
            else -> "$n cents high. Go a little lower."
        }
    }

    /** Free singing: name whatever note is closest. */
    fun nearest(sung: Double, names: NoteNames): Pair<Int, Double> {
        val m = sung.roundToInt()
        return m to (sung - m) * 100.0
    }
}
