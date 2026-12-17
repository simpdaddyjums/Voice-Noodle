package com.voicenoodle.app.music

/** A scale: its name, how far each step sits above the home note, and the word you sing for it. */
data class Scale(val name: String, val semitones: List<Int>, val syllables: List<String>) {
    init { require(semitones.size == syllables.size) { "$name: every step needs a syllable" } }
    val size: Int get() = semitones.size
}

object Scales {
    val MAJOR = Scale("major", listOf(0, 2, 4, 5, 7, 9, 11), listOf("do", "re", "mi", "fa", "sol", "la", "ti"))

    // To add a scale, add it here. For example, natural minor sung from la:
    // val MINOR = Scale("minor", listOf(0, 2, 3, 5, 7, 8, 10), listOf("la", "ti", "do", "re", "mi", "fa", "sol"))
}

/** A step of the scale. [step] counts from 0 (do); [octave] 0 is the home octave. */
data class Degree(val step: Int, val octave: Int = 0)

/** A scale placed on a home note. [tonic] is a MIDI note number: 60 is middle C. */
data class Key(val tonic: Int = 60, val scale: Scale = Scales.MAJOR) {
    val name: String get() = "${NOTE_NAMES[tonic.mod(12)]} ${scale.name}"

    fun midi(d: Degree): Int = tonic + scale.semitones[d.step] + 12 * d.octave

    /** One lane per step, plus the high home note at the right. */
    val laneCount: Int get() = scale.size + 1
    fun laneMidi(lane: Int): Int = midi(laneDegree(lane))
    fun laneDegree(lane: Int): Degree = if (lane == scale.size) Degree(0, 1) else Degree(lane)
    fun laneSyllable(lane: Int): String = scale.syllables[lane % scale.size]
    fun laneLetter(lane: Int): String = NOTE_NAMES[laneMidi(lane).mod(12)]

    /** Where a step falls. Any octave of a note shares its lane, except the high home note. */
    fun laneOf(d: Degree): Int = if (d.step == 0 && d.octave >= 1) scale.size else d.step
}

val NOTE_NAMES = listOf("C", "C♯", "D", "E♭", "E", "F", "F♯", "G", "A♭", "A", "B♭", "B")

/** How far [midi] is from [target] in cents, whatever octave it was sung in: always -600 to 600. */
fun centsOff(midi: Float, target: Int): Float {
    val d = (midi - target).mod(12f)
    return (if (d > 6f) d - 12f else d) * 100f
}
