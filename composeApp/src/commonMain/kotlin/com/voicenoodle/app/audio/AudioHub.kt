package com.voicenoodle.app.audio

import com.voicenoodle.app.platform.Microphone
import com.voicenoodle.app.platform.Speaker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Ties the platform's microphone and speaker to the shared pitch tracker and piano. */
class AudioHub(private val mic: Microphone, private val speaker: Speaker) {
    val piano = PianoSynth(speaker.sampleRate)
    private val tracker = PitchTracker(mic.sampleRate)

    private val _reading = MutableStateFlow(PitchReading(null, 0f))
    /** The latest sung pitch, updated about 85 times a second. */
    val reading: StateFlow<PitchReading> = _reading.asStateFlow()

    private val _micProblem = MutableStateFlow<String?>(null)
    val micProblem: StateFlow<String?> = _micProblem.asStateFlow()

    private var listeningOn: String? = null
    private var listening = false
    private var speaking = false

    fun inputs(): List<String> = mic.inputs()

    fun startSpeaker() {
        if (speaking) return
        speaking = speaker.start { out, n -> piano.render(out, n) } == null
    }

    fun startListening(input: String?) {
        if (listening && input == listeningOn) return
        if (listening) mic.stop()
        listeningOn = input
        val problem = mic.start(input) { block, n -> tracker.feed(block, n) { _reading.value = it } }
        listening = problem == null
        _micProblem.value = problem
    }

    fun setSensitivity(gate: Float) { tracker.gate = gate }

    fun stop() {
        if (listening) mic.stop()
        if (speaking) speaker.stop()
        listening = false; speaking = false
    }
}
