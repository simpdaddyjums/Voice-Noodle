package com.voicenoodle.app.music

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/** MIDI note numbers: 60 is middle C (C4), 69 is A4 at 440 Hz. Fractions are cents / 100. */
object Pitch {
    const val A4_HZ = 440.0
    const val A4_MIDI = 69

    fun hzToMidi(hz: Double): Double = A4_MIDI + 12.0 * ln(hz / A4_HZ) / ln(2.0)
    fun midiToHz(midi: Double): Double = A4_HZ * 2.0.pow((midi - A4_MIDI) / 12.0)

    fun pitchClass(midi: Int): Int = midi.mod(12)
    fun octave(midi: Int): Int = floor(midi / 12.0).toInt() - 1

    /**
     * How far [sung] is from [target] in cents, ignoring octaves: a low voice singing C3 for a C4
     * counts as 0. The answer is always between -600 and +600.
     */
    fun centsOffAnyOctave(sung: Double, target: Int): Double {
        val d = (sung - target) * 100.0
        val folded = ((d + 600.0).mod(1200.0)) - 600.0
        return folded
    }

    /** [sung] moved by whole octaves so it lands as close as possible to [near]. */
    fun foldNear(sung: Double, near: Double): Double {
        val shift = ((near - sung) / 12.0).roundToInt()
        return sung + shift * 12
    }

    /** [sung] moved by whole octaves into [low, low + 12). */
    fun foldInto(sung: Double, low: Int): Double {
        var m = sung
        while (m < low) m += 12
        while (m >= low + 12) m -= 12
        return m
    }

    fun isWhiteKey(midi: Int): Boolean = pitchClass(midi) in WHITE_CLASSES
    val WHITE_CLASSES = setOf(0, 2, 4, 5, 7, 9, 11)
}

/** How notes are named on keys, falling notes and in feedback. */
enum class NoteNames { SOLFEGE, LETTERS }

object NoteName {
    private val LETTER = arrayOf("C", "C♯", "D", "E♭", "E", "F", "F♯", "G", "A♭", "A", "B♭", "B")

    /** Movable do: named from the tonic of [key], so the same tune reads the same in any key. */
    private val SOLFEGE = arrayOf("Do", "Di", "Re", "Me", "Mi", "Fa", "Fi", "Sol", "Le", "La", "Te", "Ti")

    fun letter(midi: Int): String = LETTER[Pitch.pitchClass(midi)]
    fun solfege(midi: Int, key: Key = Key.C_MAJOR): String = SOLFEGE[(midi - key.tonic).mod(12)]

    fun of(midi: Int, style: NoteNames, key: Key = Key.C_MAJOR): String = when (style) {
        NoteNames.SOLFEGE -> solfege(midi, key)
        NoteNames.LETTERS -> letter(midi)
    }

    /** "C4", for the rare place that needs an exact octave. */
    fun withOctave(midi: Int): String = letter(midi) + Pitch.octave(midi)
}

/**
 * A key: a tonic and a scale. Everything ships in C major for now, but songs, the random round and
 * the solfege names all go through here, so adding G major or A minor is a new value, not new code.
 */
data class Key(val name: String, val tonic: Int, val scale: Scale) {
    /** The scale's notes from [low] to [high] inclusive, as MIDI numbers. */
    fun notesBetween(low: Int, high: Int): List<Int> = (low..high).filter { (it - tonic).mod(12) in scale.steps }

    companion object {
        val C_MAJOR = Key("C major", tonic = 0, scale = Scale.MAJOR)
    }
}

data class Scale(val name: String, val steps: Set<Int>) {
    companion object {
        val MAJOR = Scale("Major", setOf(0, 2, 4, 5, 7, 9, 11))
        val NATURAL_MINOR = Scale("Natural minor", setOf(0, 2, 3, 5, 7, 8, 10))
    }
}

/** Parses "C4", "F#3", "Bb4" into MIDI numbers. */
fun noteToMidi(text: String): Int {
    val t = text.trim()
    val letter = t[0].uppercaseChar()
    var i = 1
    var accidental = 0
    while (i < t.length && (t[i] == '#' || t[i] == 'b' || t[i] == '♯' || t[i] == '♭')) {
        accidental += if (t[i] == '#' || t[i] == '♯') 1 else -1
        i++
    }
    val octave = t.substring(i).toInt()
    val base = when (letter) {
        'C' -> 0; 'D' -> 2; 'E' -> 4; 'F' -> 5; 'G' -> 7; 'A' -> 9; 'B' -> 11
        else -> error("Not a note: $text")
    }
    return (octave + 1) * 12 + base + accidental
}

/** Friendly words for how far off a note is. */
object Advice {
    fun cents(c: Double): String = "${abs(c).roundToInt()} cents"
}
