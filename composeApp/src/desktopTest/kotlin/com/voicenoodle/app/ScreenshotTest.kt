package com.voicenoodle.app

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.voicenoodle.app.game.Session
import com.voicenoodle.app.ui.App
import java.io.File
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertIs
import org.jetbrains.skia.EncodedImageFormat

private class PretendPlatform(look: Look, more: Map<String, String> = emptyMap()) : Platform {
    private val kept = HashMap(mapOf("look" to look.name) + more)
    override val sampleRate = 44100
    override fun startSound(fill: (FloatArray) -> Unit) {}
    override fun startMic(): Int? = 44100
    override var onMic: ((FloatArray, Int) -> Unit)? = null
    override fun stopMic() {}
    override fun load(key: String) = kept[key]
    override fun save(key: String, value: String) { kept[key] = value }
    override val micHelp = "Open System Settings."
}

/** Draws each screen with a pretend singer and saves the pictures, so a change in looks is easy to see. */
class ScreenshotTest {
    private val out = File("build/screenshots").apply { mkdirs() }

    /** A human sort of singer: slides into notes, wobbles a little, and sits low on la. */
    private fun singer(): (Session?) -> Float? {
        var at: Float? = null; var frame = 0
        return { s ->
            frame++
            val note = s?.chart?.notes?.lastOrNull { it.start <= s.time }
            val goal = if (s == null) 64f + 3f * sin(frame / 70f) else note?.let { it.midi - 12f + if (it.lane == 5) -0.35f else 0.06f }
            at = goal?.let { g -> (at ?: (g - 1f)).let { it + (g - it) * 0.22f } + 0.05f * sin(frame / 2f) }
            at
        }
    }

    private fun shoot(name: String, model: AppModel, seconds: Float, w: Int = 1120, h: Int = 780) {
        val voice = singer()
        val scene = ImageComposeScene(w * 2, h * 2, Density(2f)) { App(model, voice) }
        try {
            var t = 0L
            repeat(30) { scene.render(t).close(); Thread.sleep(20) } // let the fonts load
            repeat((seconds * 60).toInt()) { t += 16_666_667; scene.render(t).close(); if (it < 60) Thread.sleep(10) }
            File(out, "$name.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        } finally { scene.close() }
    }

    private fun model(screen: Screen, look: Look = Look.LIGHT, more: Map<String, String> = emptyMap()) = AppModel(PretendPlatform(look, more), screen)

    @Test fun home() { shoot("home", model(Screen.Home), 2f); shoot("home-phone", model(Screen.Home), 2f, 400, 860) }
    @Test fun songs() = shoot("songs", model(Screen.Songs, more = mapOf("best.buns" to "94")), 2f)
    @Test fun settings() = shoot("settings", model(Screen.Settings), 2f)
    @Test fun singing() {
        shoot("sing", model(Screen.Sing("twinkle")), 8.6f)
        shoot("sing-dark", model(Screen.Sing("ode"), Look.DARK), 9.4f)
        shoot("sing-count", model(Screen.Sing("jacques")), 1.2f)
        shoot("sing-phone", model(Screen.Sing("twinkle")), 8.6f, 400, 860)
        shoot("random", model(Screen.Sing(RANDOM)), 7f)
        shoot("free", model(Screen.FreeSinging), 4f)
    }
    @Test fun aWholeSongEndsInResults() {
        val m = model(Screen.Sing("twinkle"))
        shoot("results", m, 42f)
        assertIs<Screen.Results>(m.screen)
    }
}
