package com.voicenoodle.app

import java.util.prefs.Preferences
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine
import javax.sound.sampled.TargetDataLine
import kotlin.concurrent.thread

/** Mac, Windows and Linux, through Java's own sound library. */
class DesktopPlatform : Platform {
    override val sampleRate = 44100
    @Volatile override var onMic: ((FloatArray, Int) -> Unit)? = null
    @Volatile private var mic: TargetDataLine? = null
    private val prefs = Preferences.userRoot().node("com/voicenoodle/app")

    override fun load(key: String): String? = prefs.get(key, null)
    override fun save(key: String, value: String) = prefs.put(key, value)

    override fun startSound(fill: (FloatArray) -> Unit) {
        thread(isDaemon = true, name = "piano", priority = Thread.MAX_PRIORITY) {
            // No speakers is fine: you can still sing.
            val line: SourceDataLine = runCatching {
                val format = AudioFormat(sampleRate.toFloat(), 16, 2, true, false)
                AudioSystem.getSourceDataLine(format).apply { open(format, 2048 * 4); start() }
            }.getOrNull() ?: return@thread
            val sound = FloatArray(512); val bytes = ByteArray(sound.size * 4)
            while (true) {
                fill(sound)
                for (i in sound.indices) {
                    val v = (sound[i].coerceIn(-1f, 1f) * 32767f).toInt()
                    val lo = v.toByte(); val hi = (v shr 8).toByte()
                    bytes[4 * i] = lo; bytes[4 * i + 1] = hi; bytes[4 * i + 2] = lo; bytes[4 * i + 3] = hi
                }
                line.write(bytes, 0, bytes.size)
            }
        }
    }

    override fun startMic(): Int? {
        stopMic()
        for (rate in listOf(44100, 48000)) {
            val format = AudioFormat(rate.toFloat(), 16, 1, true, false)
            val line = runCatching { AudioSystem.getTargetDataLine(format).apply { open(format, 4096); start() } }.getOrNull() ?: continue
            mic = line
            thread(isDaemon = true, name = "microphone", priority = Thread.MAX_PRIORITY) {
                val bytes = ByteArray(882); val sound = FloatArray(441)
                while (mic === line) {
                    val n = line.read(bytes, 0, bytes.size) / 2
                    if (n <= 0) break
                    for (i in 0 until n) sound[i] = ((bytes[2 * i].toInt() and 0xff) or (bytes[2 * i + 1].toInt() shl 8)) / 32768f
                    onMic?.invoke(sound, n)
                }
            }
            return rate
        }
        return null
    }

    override fun stopMic() {
        val line = mic ?: return
        mic = null
        runCatching { line.stop(); line.close() }
    }

    override val micHelp: String = System.getProperty("os.name").lowercase().let { os ->
        when {
            "mac" in os -> "Open System Settings, then Privacy & Security, then Microphone. Turn on Voice Noodle and open the app again."
            "win" in os -> "Open Settings, then Privacy & security, then Microphone. Turn on microphone access for desktop apps."
            else -> "Check that your microphone is switched on and chosen in your sound settings."
        }
    }
}
