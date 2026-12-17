package com.voicenoodle.app.music

data class SongNote(val degree: Degree, val start: Float, val beats: Float)
data class SongChord(val step: Int, val start: Float, val beats: Float)

/**
 * A tune, written in scale steps so it can be sung in any key.
 *
 * [melody] is a list of `step:beats`, where 1 is do and 7 is ti. Leave out `:beats` for one beat,
 * add `'` for the octave above or `,` for the octave below, and write a rest as `r:beats`.
 * [chords] is the left hand, in the same form. [pulse] is how many beats pass between its strums.
 *
 * Every tune here is traditional or was published before 1900, so all are in the public domain.
 */
class Song(
    val id: String, val title: String, val origin: String, val bpm: Int,
    melody: String, chords: String, val pulse: Float = 1f,
) {
    val notes: List<SongNote>
    val chords: List<SongChord>
    val beats: Float
    val chordBeats: Float

    init {
        var at = 0f
        val ns = ArrayList<SongNote>()
        for (token in melody.words()) {
            val (name, len) = token.split()
            if (name != "r") {
                val octave = name.count { it == '\'' } - name.count { it == ',' }
                ns += SongNote(Degree(name.first().digitToInt() - 1, octave), at, len)
            }
            at += len
        }
        notes = ns; beats = at
        at = 0f
        this.chords = chords.words().map { token ->
            val (name, len) = token.split()
            SongChord(name.first().digitToInt() - 1, at, len).also { at += len }
        }
        chordBeats = at
    }

    private fun String.words() = trim().split(Regex("\\s+"))
    private fun String.split(): Pair<String, Float> =
        substringBefore(':') to (if (':' in this) substringAfter(':').toFloat() else 1f)
}

object SongBook {
    private const val TWINKLE_A = "1 1 5 5 6 6 5:2 4 4 3 3 2 2 1:2 "
    private const val TWINKLE_B = "5 5 4 4 3 3 2:2 "
    private const val TWINKLE_CA = "1:4 4:2 1:2 4:2 1:2 5:2 1:2 "
    private const val TWINKLE_CB = "1:2 4:2 1:2 5:2 "
    private const val ODE_A = "3 3 4 5 5 4 3 2 1 1 2 3 "
    private const val CLAIR_A = "1 1 1 2 3:2 2:2 1 3 2 2 1:4 "
    private const val CLAIR_CA = "1:4 1:2 5:2 1:2 5:2 1:4 "
    private const val JINGLE_A = "3 3 3:2 3 3 3:2 3 5 1:1.5 2:0.5 3:4 4 4 4:1.5 4:0.5 4 3 3 3:0.5 3:0.5 "

    /** Easiest first. To add a song, add it to this list. */
    val all: List<Song> = listOf(
        Song("scale", "Up and down the scale", "Warm-up", 80,
            "1:2 2:2 3:2 4:2 5:2 6:2 7:2 1':4 7:2 6:2 5:2 4:2 3:2 2:2 1:4",
            "1:6 4:2 1:2 4:2 5:2 1:4 5:2 4:2 1:2 4:2 1:2 5:2 1:4"),
        Song("buns", "Hot cross buns", "English street cry, 1700s", 80,
            "3 2 1:2 3 2 1:2 1:0.5 1:0.5 1:0.5 1:0.5 2:0.5 2:0.5 2:0.5 2:0.5 3 2 1:2",
            "1 5 1:2 1 5 1:2 1:2 5:2 1 5 1:2"),
        Song("mary", "Mary had a little lamb", "Lowell Mason, 1830s", 96,
            "3 2 1 2 3 3 3:2 2 2 2:2 3 5 5:2 3 2 1 2 3 3 3 3 2 2 3 2 1:4",
            "1:8 5:4 1:4 1:8 5:4 1:4"),
        Song("twinkle", "Twinkle, twinkle, little star", "French melody, 1761", 84,
            TWINKLE_A + TWINKLE_B + TWINKLE_B + TWINKLE_A,
            TWINKLE_CA + TWINKLE_CB + TWINKLE_CB + TWINKLE_CA),
        Song("clair", "Au clair de la lune", "French folk song, 1700s", 92,
            CLAIR_A + CLAIR_A + "2 2 2 2 6,:2 6,:2 2 1 7, 6, 5,:4 " + CLAIR_A,
            CLAIR_CA + CLAIR_CA + "5:4 2:4 5:4 5:4 " + CLAIR_CA),
        Song("jacques", "Frère Jacques", "French round, 1700s", 92,
            "1 2 3 1 1 2 3 1 3 4 5:2 3 4 5:2 5:0.5 6:0.5 5:0.5 4:0.5 3 1 5:0.5 6:0.5 5:0.5 4:0.5 3 1 1 5, 1:2 1 5, 1:2",
            "1:24 1 5 1:2 1 5 1:2"),
        Song("london", "London Bridge", "English nursery rhyme, 1700s", 96,
            "5:1.5 6:0.5 5 4 3 4 5:2 2 3 4:2 3 4 5:2 5:1.5 6:0.5 5 4 3 4 5:2 2:2 5:2 3 1:3",
            "1:8 5:4 1:4 1:8 5:4 1:4"),
        Song("ode", "Ode to joy", "Beethoven, 1824", 96,
            ODE_A + "3:1.5 2:0.5 2:2 " + ODE_A + "2:1.5 1:0.5 1:2 " +
                "2 2 3 1 2 3:0.5 4:0.5 3 1 2 3:0.5 4:0.5 3 2 1 2 5,:2 " + ODE_A + "2:1.5 1:0.5 1:2",
            "1:4 5:4 1:4 5:4 1:4 5:4 1:4 5:2 1:2 5:2 1:2 5:2 1:2 5:4 5:4 1:4 5:4 1:4 5:2 1:2"),
        Song("row", "Row, row, row your boat", "American round, 1852", 150,
            "1:3 1:3 1:2 2 3:3 3:2 2 3:2 4 5:6 1' 1' 1' 5 5 5 3 3 3 1 1 1 5:2 4 3:2 2 1:6",
            "1:36 5:6 1:6", pulse = 3f),
        Song("jingle", "Jingle bells", "James Pierpont, 1857", 108,
            JINGLE_A + "3 2 2 3 2:2 5:2 " + JINGLE_A + "5 5 4 2 1:4",
            "1:16 4:4 1:4 5:8 1:16 4:4 1:4 5:4 1:4"),
    )

    fun byId(id: String): Song = all.first { it.id == id }
}
