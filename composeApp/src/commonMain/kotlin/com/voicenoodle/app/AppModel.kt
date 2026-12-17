package com.voicenoodle.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.voicenoodle.app.audio.Piano
import com.voicenoodle.app.audio.PitchDetector
import com.voicenoodle.app.audio.VoiceReading
import com.voicenoodle.app.audio.readWav
import com.voicenoodle.app.game.Closeness
import com.voicenoodle.app.game.Session
import com.voicenoodle.app.music.Key
import com.voicenoodle.app.res.Res
import kotlin.concurrent.Volatile

enum class Look(val label: String) { SYSTEM("Match device"), LIGHT("Light"), DARK("Dark") }
enum class PianoLevel(val label: String, val gain: Float) { FULL("Full", 1f), SOFT("Soft", 0.4f), OFF("Off", 0f) }
enum class MicState { OFF, LISTENING, MISSING, SILENT }

sealed interface Screen {
    data object Home : Screen
    data object Songs : Screen
    data object Settings : Screen
    data object FreeSinging : Screen
    /** [id] is a song's id, or [RANDOM]. */
    data class Sing(val id: String) : Screen
    data class Results(val id: String, val session: Session) : Screen
}

const val RANDOM = "random"

/** What the app remembers, and its link to the microphone and piano. */
class AppModel(val platform: Platform, start: Screen = Screen.Home) {
    var screen by mutableStateOf(start)
    val key = Key()

    var closeness by mutableStateOf(saved("closeness", Closeness.entries, Closeness.STEADY)); private set
    var pianoLevel by mutableStateOf(saved("piano", PianoLevel.entries, PianoLevel.FULL)); private set
    var look by mutableStateOf(saved("look", Look.entries, Look.SYSTEM)); private set
    var waits by mutableStateOf(platform.load("waits") == "true"); private set
    var micDelay by mutableStateOf(platform.load("micDelay")?.toIntOrNull() ?: 80); private set

    fun pick(v: Closeness) { closeness = v; platform.save("closeness", v.name) }
    fun pick(v: PianoLevel) { pianoLevel = v; platform.save("piano", v.name) }
    fun pick(v: Look) { look = v; platform.save("look", v.name) }
    fun pickWaits(v: Boolean) { waits = v; platform.save("waits", v.toString()) }
    fun pickMicDelay(v: Int) { micDelay = v.coerceIn(0, 300); platform.save("micDelay", micDelay.toString()) }

    /** The best share of notes sung, 0 to 100, or null before the first go. */
    fun best(id: String): Int? = platform.load("best.$id")?.toIntOrNull()
    fun keepBest(id: String, percent: Int) { if (percent > (best(id) ?: -1)) platform.save("best.$id", percent.toString()) }

    private fun <T : Enum<T>> saved(key: String, all: List<T>, or: T): T = platform.load(key).let { s -> all.firstOrNull { it.name == s } } ?: or

    // ---- Piano ----
    private val piano = Piano(platform.sampleRate)

    suspend fun loadPiano() {
        piano.load((36..84 step 3).map { readWav(it, Res.readBytes("files/piano/$it.wav")) })
        platform.startSound(piano::render)
    }

    fun tapKey(midi: Int) = piano.play(midi, 0.6f, 1.2f)
    fun playCue(midi: Int, seconds: Float, guide: Boolean) = piano.play(midi, (if (guide) 0.55f else 0.26f) * pianoLevel.gain, seconds)

    // ---- Microphone ----
    @Volatile var reading: VoiceReading = NOBODY; private set
    @Volatile private var heardAnything = false
    private var listeningFor = 0f
    private var micOpen: Boolean? = null

    fun openMic() {
        heardAnything = false; listeningFor = 0f
        val rate = platform.startMic()
        micOpen = rate != null
        if (rate == null) return
        val detector = PitchDetector(rate) { reading = it }
        platform.onMic = { sound, count ->
            if (!heardAnything) for (i in 0 until count) if (sound[i] != 0f) { heardAnything = true; break }
            detector.feed(sound, count)
        }
    }

    fun closeMic() { platform.onMic = null; platform.stopMic(); reading = NOBODY; micOpen = null }

    /** A blocked microphone sends perfect silence, which a real room never does. Call once a frame. */
    fun micState(dt: Float): MicState {
        listeningFor += dt
        return when {
            micOpen == null -> MicState.OFF
            micOpen == false -> MicState.MISSING
            !heardAnything && listeningFor > 2.5f -> MicState.SILENT
            else -> MicState.LISTENING
        }
    }

    private companion object { val NOBODY = VoiceReading(null, 0f, 0f) }
}
