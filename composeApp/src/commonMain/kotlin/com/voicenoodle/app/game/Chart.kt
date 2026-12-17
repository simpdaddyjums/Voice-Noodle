package com.voicenoodle.app.game

import com.voicenoodle.app.music.Key
import com.voicenoodle.app.music.Song
import kotlin.random.Random

/** A note on the highway, in seconds of song time. */
data class ChartNote(val index: Int, val midi: Int, val start: Double, val duration: Double) {
    val end: Double get() = start + duration
}

/** A piano chord under the tune, in seconds of song time. */
data class ChartChord(val start: Double, val duration: Double, val notes: List<Int>)

/** Everything one round needs: what to sing, when, and what the piano plays. */
data class Chart(
    val title: String,
    val key: Key,
    val notes: List<ChartNote>,
    val chords: List<ChartChord>,
    /** Seconds per beat, for the piano's note lengths. */
    val beatSeconds: Double,
    val songId: String?,
) {
    val length: Double get() = notes.maxOfOrNull { it.end } ?: 0.0
    val lowest: Int get() = notes.minOfOrNull { it.midi } ?: 60
    val highest: Int get() = notes.maxOfOrNull { it.midi } ?: 72

    companion object {
        fun fromSong(song: Song, speed: Double = 1.0): Chart {
            val spb = 60.0 / (song.bpm * speed)
            return Chart(
                title = song.title,
                key = song.key,
                notes = song.notes.mapIndexed { i, n -> ChartNote(i, n.midi, n.beat * spb, n.beats * spb) },
                chords = song.chords.map { ChartChord(it.beat * spb, it.beats * spb, it.voicing(song.key)) },
                beatSeconds = spb,
                songId = song.id,
            )
        }
    }
}

/**
 * The random do re mi round. Notes start one step apart and the leaps grow as the round goes on,
 * from neighbours (do to re) up to a full octave, so the ear warms up before it has to jump.
 */
object RandomRound {
    const val NOTES = 24

    /** The biggest jump, in scale steps, allowed for note [i] of the round. */
    fun maxJump(i: Int): Int = when {
        i < 5 -> 1      // steps: do re mi
        i < 10 -> 2     // skips: do mi
        i < 15 -> 3     // a 4th: do fa
        i < 20 -> 4     // a 5th: do sol
        else -> 7       // anything up to the octave
    }

    fun chart(
        key: Key = Key.C_MAJOR,
        low: Int = 60,
        high: Int = 72,
        speed: Double = 1.0,
        random: Random = Random.Default,
    ): Chart {
        val scale = key.notesBetween(low, high)
        val noteSeconds = 1.6 / speed
        val gap = 0.6 / speed
        var at = scale.indexOf(low + key.tonic).takeIf { it >= 0 } ?: 0
        val notes = mutableListOf<ChartNote>()
        for (i in 0 until NOTES) {
            if (i > 0) {
                val reach = maxJump(i)
                // Never repeat a note, and lean towards the bigger leaps once they are allowed.
                val choices = (-reach..reach).filter { it != 0 && at + it in scale.indices }
                val wide = choices.filter { kotlin.math.abs(it) >= reach - 1 }
                val pick = if (wide.isNotEmpty() && random.nextInt(3) != 0) wide.random(random) else choices.random(random)
                at += pick
            }
            notes += ChartNote(i, scale[at], i * (noteSeconds + gap), noteSeconds)
        }
        // A soft tonic chord every four notes keeps the key in the ear.
        val chords = notes.filter { it.index % 4 == 0 }
            .map { ChartChord(it.start, (noteSeconds + gap) * 4 - gap, listOf(36 + key.tonic, 48 + key.tonic, 55 + key.tonic)) }
        return Chart("Random notes", key, notes, chords, beatSeconds = noteSeconds, songId = null)
    }
}
