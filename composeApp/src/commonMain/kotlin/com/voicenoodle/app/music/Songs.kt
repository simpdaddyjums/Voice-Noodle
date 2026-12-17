package com.voicenoodle.app.music

/** One note to sing: [midi] from [beat] for [beats], counted in quarter notes from the start. */
data class SongNote(val midi: Int, val beat: Double, val beats: Double)

/** A chord the piano plays under the tune. */
data class SongChord(val name: String, val beat: Double, val beats: Double) {
    /** MIDI notes for a soft left-hand voicing, kept below middle C so it never covers the tune. */
    fun voicing(key: Key): List<Int> = Chords.voicing(name, key)
}

data class Song(
    val id: String,
    val title: String,
    /** One short line for the song list. */
    val about: String,
    val bpm: Int,
    val key: Key,
    val notes: List<SongNote>,
    val chords: List<SongChord>,
    val beatsPerBar: Int = 4,
) {
    val lengthBeats: Double get() = notes.maxOf { it.beat + it.beats }
    val lowest: Int get() = notes.minOf { it.midi }
    val highest: Int get() = notes.maxOf { it.midi }
}

/**
 * Songs are written as short strings so adding one is a few lines:
 * melody tokens are `NOTE/BEATS` ("E4/1", "G4/0.5", "R/1" for a rest), chords are `NAME/BEATS`
 * ("C/4", "G7/2"). Bar lines `|` are ignored; they are there to make the tune easy to check.
 */
object SongText {
    fun melody(text: String): List<SongNote> {
        var beat = 0.0
        val out = mutableListOf<SongNote>()
        tokens(text).forEach { (name, beats) ->
            if (!name.equals("R", ignoreCase = true)) out += SongNote(noteToMidi(name), beat, beats)
            beat += beats
        }
        return out
    }

    fun chords(text: String): List<SongChord> {
        var beat = 0.0
        val out = mutableListOf<SongChord>()
        tokens(text).forEach { (name, beats) ->
            if (!name.equals("R", ignoreCase = true)) out += SongChord(name, beat, beats)
            beat += beats
        }
        return out
    }

    private fun tokens(text: String): List<Pair<String, Double>> =
        text.split(' ', '\n', '\t').filter { it.isNotBlank() && it != "|" }.map {
            val (name, beats) = it.split('/')
            name to beats.toDouble()
        }
}

object Chords {
    private val QUALITY = mapOf(
        "" to listOf(0, 4, 7), "m" to listOf(0, 3, 7), "7" to listOf(0, 4, 7, 10),
        "m7" to listOf(0, 3, 7, 10), "maj7" to listOf(0, 4, 7, 11), "dim" to listOf(0, 3, 6),
    )

    fun voicing(name: String, @Suppress("UNUSED_PARAMETER") key: Key): List<Int> {
        val rootLen = if (name.length > 1 && (name[1] == '#' || name[1] == 'b')) 2 else 1
        val root = noteToMidi(name.substring(0, rootLen) + "3")
        val shape = QUALITY[name.substring(rootLen)] ?: QUALITY.getValue("")
        // Bass note an octave down, then the chord tones folded into G3..F#4.
        val bass = if (root >= 52) root - 12 else root
        val tones = shape.drop(1).map { iv -> var m = root + iv; while (m > 66) m -= 12; while (m < 55) m += 12; m }
        return listOf(bass) + tones.distinct().sorted()
    }
}

/** The song book: public domain tunes, all in C major for now. */
object SongBook {
    private val C = Key.C_MAJOR

    val warmUp = Song(
        id = "scale", title = "Scale warm-up", about = "Do re mi up to the high Do and back down",
        bpm = 72, key = C,
        notes = SongText.melody("C4/1 D4/1 E4/1 F4/1 | G4/1 A4/1 B4/1 C5/1 | B4/1 A4/1 G4/1 F4/1 | E4/1 D4/1 C4/2"),
        chords = SongText.chords("C/4 | G/2 C/2 | G/2 F/2 | C/2 G/1 C/1"),
    )

    val songs: List<Song> = listOf(
        Song(
            id = "twinkle", title = "Twinkle Twinkle", about = "Little steps and one big leap",
            bpm = 96, key = C,
            notes = SongText.melody(
                """
                C4/1 C4/1 G4/1 G4/1 | A4/1 A4/1 G4/2 | F4/1 F4/1 E4/1 E4/1 | D4/1 D4/1 C4/2 |
                G4/1 G4/1 F4/1 F4/1 | E4/1 E4/1 D4/2 | G4/1 G4/1 F4/1 F4/1 | E4/1 E4/1 D4/2 |
                C4/1 C4/1 G4/1 G4/1 | A4/1 A4/1 G4/2 | F4/1 F4/1 E4/1 E4/1 | D4/1 D4/1 C4/2
                """,
            ),
            chords = SongText.chords(
                """
                C/4 | F/2 C/2 | F/2 C/2 | G/2 C/2 |
                C/2 F/2 | C/2 G/2 | C/2 F/2 | C/2 G/2 |
                C/4 | F/2 C/2 | F/2 C/2 | G/2 C/2
                """,
            ),
        ),
        Song(
            id = "mary", title = "Mary Had a Little Lamb", about = "Three notes, nice and close",
            bpm = 104, key = C,
            notes = SongText.melody(
                """
                E4/1 D4/1 C4/1 D4/1 | E4/1 E4/1 E4/2 | D4/1 D4/1 D4/2 | E4/1 G4/1 G4/2 |
                E4/1 D4/1 C4/1 D4/1 | E4/1 E4/1 E4/1 E4/1 | D4/1 D4/1 E4/1 D4/1 | C4/4
                """,
            ),
            chords = SongText.chords("C/4 | C/4 | G/4 | C/4 | C/4 | C/4 | G/4 | C/4"),
        ),
        Song(
            id = "hotcross", title = "Hot Cross Buns", about = "Mi re do, the shortest song there is",
            bpm = 100, key = C,
            notes = SongText.melody(
                """
                E4/1 D4/1 C4/2 | E4/1 D4/1 C4/2 |
                C4/0.5 C4/0.5 C4/0.5 C4/0.5 D4/0.5 D4/0.5 D4/0.5 D4/0.5 | E4/1 D4/1 C4/2
                """,
            ),
            chords = SongText.chords("C/2 G/1 C/1 | C/2 G/1 C/1 | C/2 G/2 | C/1 G/1 C/2"),
        ),
        Song(
            id = "ode", title = "Ode to Joy", about = "Beethoven's tune, almost all steps",
            bpm = 100, key = C,
            notes = SongText.melody(
                """
                E4/1 E4/1 F4/1 G4/1 | G4/1 F4/1 E4/1 D4/1 | C4/1 C4/1 D4/1 E4/1 | E4/1.5 D4/0.5 D4/2 |
                E4/1 E4/1 F4/1 G4/1 | G4/1 F4/1 E4/1 D4/1 | C4/1 C4/1 D4/1 E4/1 | D4/1.5 C4/0.5 C4/2
                """,
            ),
            chords = SongText.chords("C/4 | G/4 | C/4 | C/2 G/2 | C/4 | G/4 | C/4 | G/2 C/2"),
        ),
        Song(
            id = "frere", title = "Frère Jacques", about = "Dips down low at the end",
            bpm = 100, key = C,
            notes = SongText.melody(
                """
                C4/1 D4/1 E4/1 C4/1 | C4/1 D4/1 E4/1 C4/1 | E4/1 F4/1 G4/2 | E4/1 F4/1 G4/2 |
                G4/0.5 A4/0.5 G4/0.5 F4/0.5 E4/1 C4/1 | G4/0.5 A4/0.5 G4/0.5 F4/0.5 E4/1 C4/1 |
                C4/1 G3/1 C4/2 | C4/1 G3/1 C4/2
                """,
            ),
            chords = SongText.chords("C/4 | C/4 | C/4 | C/4 | C/4 | C/4 | C/1 G/1 C/2 | C/1 G/1 C/2"),
        ),
        Song(
            id = "row", title = "Row Your Boat", about = "Gently up, then merrily down",
            bpm = 96, key = C, beatsPerBar = 3,
            notes = SongText.melody(
                """
                C4/1.5 C4/1.5 | C4/1 D4/0.5 E4/1.5 | E4/1 D4/0.5 E4/1 F4/0.5 | G4/3 |
                C5/0.5 C5/0.5 C5/0.5 G4/0.5 G4/0.5 G4/0.5 | E4/0.5 E4/0.5 E4/0.5 C4/0.5 C4/0.5 C4/0.5 |
                G4/1 F4/0.5 E4/1 D4/0.5 | C4/3
                """,
            ),
            chords = SongText.chords("C/3 | C/3 | C/3 | C/3 | C/3 | C/3 | G/3 | C/3"),
        ),
        Song(
            id = "london", title = "London Bridge", about = "Bouncy and bright",
            bpm = 104, key = C,
            notes = SongText.melody(
                """
                G4/1.5 A4/0.5 G4/1 F4/1 | E4/1 F4/1 G4/2 | D4/1 E4/1 F4/2 | E4/1 F4/1 G4/2 |
                G4/1.5 A4/0.5 G4/1 F4/1 | E4/1 F4/1 G4/2 | D4/2 G4/2 | E4/1 C4/3
                """,
            ),
            chords = SongText.chords("C/4 | C/4 | G/4 | C/4 | C/4 | C/4 | G/4 | C/4"),
        ),
        Song(
            id = "macdonald", title = "Old MacDonald", about = "Do do do sol, then E-I-E-I-O",
            bpm = 112, key = C,
            notes = SongText.melody(
                """
                C4/1 C4/1 C4/1 G3/1 | A3/1 A3/1 G3/2 | E4/1 E4/1 D4/1 D4/1 | C4/3 G3/1 |
                C4/1 C4/1 C4/1 G3/1 | A3/1 A3/1 G3/2 | E4/1 E4/1 D4/1 D4/1 | C4/4
                """,
            ),
            chords = SongText.chords("C/4 | F/2 C/2 | G/4 | C/4 | C/4 | F/2 C/2 | G/4 | C/4"),
        ),
        Song(
            id = "jingle", title = "Jingle Bells", about = "Lots of Mi, then a quick run",
            bpm = 116, key = C,
            notes = SongText.melody(
                """
                E4/1 E4/1 E4/2 | E4/1 E4/1 E4/2 | E4/1 G4/1 C4/1.5 D4/0.5 | E4/4 |
                F4/1 F4/1 F4/1.5 F4/0.5 | F4/1 E4/1 E4/1 E4/0.5 E4/0.5 | E4/1 D4/1 D4/1 E4/1 | D4/2 G4/2 |
                E4/1 E4/1 E4/2 | E4/1 E4/1 E4/2 | E4/1 G4/1 C4/1.5 D4/0.5 | E4/4 |
                F4/1 F4/1 F4/1.5 F4/0.5 | F4/1 E4/1 E4/1 E4/0.5 E4/0.5 | G4/1 G4/1 F4/1 D4/1 | C4/4
                """,
            ),
            chords = SongText.chords(
                """
                C/4 | C/4 | C/4 | C/4 | F/4 | C/4 | D7/4 | G/4 |
                C/4 | C/4 | C/4 | C/4 | F/4 | C/4 | G7/4 | C/4
                """,
            ),
        ),
    )

    /** The warm-up first, then the songs. */
    val all: List<Song> = listOf(warmUp) + songs

    fun byId(id: String): Song? = all.firstOrNull { it.id == id }
}
