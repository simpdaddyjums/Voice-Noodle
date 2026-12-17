package com.voicenoodle.app

import com.voicenoodle.app.platform.Microphone
import com.voicenoodle.app.platform.PlatformServices
import com.voicenoodle.app.platform.Speaker
import com.voicenoodle.app.platform.Storage
import java.util.prefs.Preferences
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine
import javax.sound.sampled.TargetDataLine

private const val RATE = 44100

/** 16-bit mono little-endian: the format every Mac and Windows sound card offers. */
private val FORMAT = AudioFormat(RATE.toFloat(), 16, 1, true, false)

class DesktopMicrophone : Microphone {
    override val sampleRate = RATE
    @Volatile private var line: TargetDataLine? = null
    @Volatile private var running = false
    private var thread: Thread? = null

    override fun inputs(): List<String> {
        val info = DataLine.Info(TargetDataLine::class.java, FORMAT)
        return AudioSystem.getMixerInfo()
            .filter { runCatching { AudioSystem.getMixer(it).isLineSupported(info) }.getOrDefault(false) }
            .map { it.name }
            .distinct()
    }

    override fun start(input: String?, onSamples: (FloatArray, Int) -> Unit): String? {
        stop()
        val info = DataLine.Info(TargetDataLine::class.java, FORMAT)
        val l = try {
            val mixer = input?.let { name -> AudioSystem.getMixerInfo().firstOrNull { it.name == name } }
            val raw = if (mixer != null) AudioSystem.getMixer(mixer).getLine(info) else AudioSystem.getLine(info)
            (raw as TargetDataLine).also { it.open(FORMAT, 4096) }
        } catch (e: Exception) {
            return "I can't open your microphone. Check that one is plugged in, and that Voice Noodle may use it in your computer's privacy settings."
        }
        l.start()
        line = l
        running = true
        thread = Thread({
            val bytes = ByteArray(1024)
            val floats = FloatArray(512)
            while (running) {
                val n = l.read(bytes, 0, bytes.size)
                if (n <= 0) continue
                val count = n / 2
                for (i in 0 until count) {
                    val lo = bytes[2 * i].toInt() and 0xff
                    val hi = bytes[2 * i + 1].toInt()
                    floats[i] = ((hi shl 8) or lo) / 32768f
                }
                onSamples(floats, count)
            }
        }, "voice-noodle-mic").apply { isDaemon = true; start() }
        return null
    }

    override fun stop() {
        running = false
        thread?.join(200)
        thread = null
        line?.let { runCatching { it.stop(); it.close() } }
        line = null
    }
}

class DesktopSpeaker : Speaker {
    override val sampleRate = RATE
    @Volatile private var running = false
    private var thread: Thread? = null
    private var line: SourceDataLine? = null

    override fun start(render: (FloatArray, Int) -> Unit): String? {
        val l = try {
            AudioSystem.getSourceDataLine(FORMAT).also { it.open(FORMAT, 4096) }
        } catch (e: Exception) {
            return "I can't play sound right now. Check your speakers or headphones."
        }
        l.start()
        line = l
        running = true
        thread = Thread({
            // Small blocks keep the piano in step with the falling notes (about 12 ms each).
            val block = 512
            val floats = FloatArray(block)
            val bytes = ByteArray(block * 2)
            while (running) {
                render(floats, block)
                for (i in 0 until block) {
                    val s = (floats[i] * 32767f).toInt().coerceIn(-32768, 32767)
                    bytes[2 * i] = s.toByte()
                    bytes[2 * i + 1] = (s shr 8).toByte()
                }
                l.write(bytes, 0, bytes.size)
            }
        }, "voice-noodle-piano").apply { isDaemon = true; priority = Thread.MAX_PRIORITY; start() }
        return null
    }

    override fun stop() {
        running = false
        thread?.join(200)
        line?.let { runCatching { it.drain(); it.close() } }
        line = null
    }
}

class DesktopStorage : Storage {
    private val prefs = Preferences.userRoot().node("com/voicenoodle/app")
    override fun get(key: String): String? = prefs.get(key, null)
    override fun put(key: String, value: String) { prefs.put(key, value) }
}

fun desktopServices() = PlatformServices(DesktopMicrophone(), DesktopSpeaker(), DesktopStorage())
