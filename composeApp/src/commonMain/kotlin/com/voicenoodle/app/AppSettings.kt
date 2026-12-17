package com.voicenoodle.app

import com.voicenoodle.app.game.Closeness
import com.voicenoodle.app.game.PlaySettings
import com.voicenoodle.app.music.NoteNames
import com.voicenoodle.app.platform.Storage

enum class Look(val label: String) { SYSTEM("Match my computer"), LIGHT("Light"), DARK("Dark") }

enum class Speed(val factor: Double, val label: String) { SLOW(0.75, "Slow"), NORMAL(1.0, "Normal"), BRISK(1.2, "Brisk") }

data class AppSettings(
    val look: Look = Look.SYSTEM,
    val noteNames: NoteNames = NoteNames.SOLFEGE,
    val closeness: Closeness = Closeness.NORMAL,
    val waitForMe: Boolean = true,
    val pianoMelody: Boolean = true,
    val pianoChords: Boolean = true,
    val speed: Speed = Speed.NORMAL,
    val input: String? = null,
) {
    fun play() = PlaySettings(waitForMe, closeness, pianoMelody, pianoChords, noteNames)

    fun save(s: Storage) {
        s.put("look", look.name); s.put("noteNames", noteNames.name); s.put("closeness", closeness.name)
        s.put("waitForMe", waitForMe.toString()); s.put("pianoMelody", pianoMelody.toString())
        s.put("pianoChords", pianoChords.toString()); s.put("speed", speed.name); s.put("input", input ?: "")
    }

    companion object {
        fun load(s: Storage): AppSettings {
            val d = AppSettings()
            fun <E : Enum<E>> e(key: String, values: Array<E>, fallback: E) = s.get(key)?.let { v -> values.firstOrNull { it.name == v } } ?: fallback
            fun b(key: String, fallback: Boolean) = s.get(key)?.toBooleanStrictOrNull() ?: fallback
            return AppSettings(
                look = e("look", Look.entries.toTypedArray(), d.look),
                noteNames = e("noteNames", NoteNames.entries.toTypedArray(), d.noteNames),
                closeness = e("closeness", Closeness.entries.toTypedArray(), d.closeness),
                waitForMe = b("waitForMe", d.waitForMe),
                pianoMelody = b("pianoMelody", d.pianoMelody),
                pianoChords = b("pianoChords", d.pianoChords),
                speed = e("speed", Speed.entries.toTypedArray(), d.speed),
                input = s.get("input")?.takeIf { it.isNotBlank() },
            )
        }
    }
}
