package com.voicenoodle.app.game

import com.voicenoodle.app.music.NoteName
import com.voicenoodle.app.music.Pitch
import kotlin.math.abs
import kotlin.math.roundToInt

/** How the singer did on one note of the scale, over a whole round. */
data class NoteTendency(
    val pitchClass: Int,
    /** A MIDI number with this pitch class, for naming and colouring. */
    val midi: Int,
    val sung: Int,
    val spotOn: Int,
    /** Average cents off when near the note; negative is low. Null when there was too little to tell. */
    val averageCents: Double?,
) {
    val leaning: Leaning get() = when {
        averageCents == null -> Leaning.UNKNOWN
        averageCents <= -LEAN_CENTS -> Leaning.LOW
        averageCents >= LEAN_CENTS -> Leaning.HIGH
        else -> Leaning.CENTRED
    }

    companion object { const val LEAN_CENTS = 10.0 }
}

enum class Leaning { LOW, HIGH, CENTRED, UNKNOWN }

data class RoundSummary(
    val title: String,
    val songId: String?,
    val notes: Int,
    val spotOn: Int,
    val close: Int,
    val missed: Int,
    val bestStreak: Int,
    /** 0 to 100. */
    val score: Int,
    val stars: Int,
    val tendencies: List<NoteTendency>,
    val settings: PlaySettings,
) {
    val headline: String get() = when (stars) {
        3 -> "Beautiful singing"
        2 -> "Lovely work"
        1 -> "Good start"
        else -> "Nice try"
    }

    /** One or two kind sentences about which notes drift, and which way to nudge them. */
    fun tip(): String {
        val names = settings.noteNames
        fun list(t: List<NoteTendency>) = t.joinToString(" and ") { NoteName.of(it.midi, names) }
        val low = tendencies.filter { it.leaning == Leaning.LOW }.sortedBy { it.averageCents }.take(2)
        val high = tendencies.filter { it.leaning == Leaning.HIGH }.sortedByDescending { it.averageCents }.take(2)
        return when {
            low.isEmpty() && high.isEmpty() && tendencies.any { it.averageCents != null } ->
                "Your notes sit right in the middle. Try Tight in Settings for a bigger challenge."
            low.isEmpty() && high.isEmpty() ->
                "Sing a little louder next time so I can hear each note clearly."
            high.isEmpty() -> "You tend to sing ${list(low)} a little low. Think of lifting ${if (low.size > 1) "them" else "it"} up a touch."
            low.isEmpty() -> "You tend to sing ${list(high)} a little high. Let ${if (high.size > 1) "them" else "it"} relax down a touch."
            else -> "${list(low)} ${if (low.size > 1) "lean" else "leans"} low and ${list(high)} ${if (high.size > 1) "lean" else "leans"} high. Listen to the piano and match it."
        }
    }

    companion object {
        fun from(chart: Chart, results: List<NoteResult>, bestStreak: Int, settings: PlaySettings): RoundSummary {
            val spotOn = results.count { it.grade == Grade.SPOT_ON }
            val close = results.count { it.grade == Grade.CLOSE }
            val missed = results.size - spotOn - close
            // A note sung in tune for 70% of its length earns full marks: nobody lands instantly.
            val score = if (results.isEmpty()) 0 else
                (results.sumOf { (it.accuracy / 0.7).coerceAtMost(1.0) } / results.size * 100).roundToInt()
            val stars = when {
                score >= 85 -> 3
                score >= 60 -> 2
                score >= 30 -> 1
                else -> 0
            }
            val tendencies = results.groupBy { Pitch.pitchClass(it.note.midi) }.map { (pc, rs) ->
                val sum = rs.sumOf { it.centsSum }
                val count = rs.sumOf { it.centsCount }
                NoteTendency(
                    pitchClass = pc,
                    midi = 60 + pc,
                    sung = rs.size,
                    spotOn = rs.count { it.grade == Grade.SPOT_ON },
                    averageCents = if (count < 6) null else sum / count,
                )
            }.sortedBy { (it.pitchClass - chart.key.tonic).mod(12) }
            return RoundSummary(chart.title, chart.songId, results.size, spotOn, close, missed, bestStreak, score, stars, tendencies, settings)
        }
    }
}

/** "12 cents high", "Right in the middle", for the results rows. */
fun describeLean(t: NoteTendency): String {
    val c = t.averageCents ?: return "Not enough to tell"
    val n = abs(c).roundToInt()
    return when (t.leaning) {
        Leaning.LOW -> "$n cents low"
        Leaning.HIGH -> "$n cents high"
        else -> "Right in the middle"
    }
}
