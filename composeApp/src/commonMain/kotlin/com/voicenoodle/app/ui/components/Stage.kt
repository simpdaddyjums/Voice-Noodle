package com.voicenoodle.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.voicenoodle.app.game.GameEngine
import com.voicenoodle.app.game.Grade
import com.voicenoodle.app.music.Key
import com.voicenoodle.app.music.NoteName
import com.voicenoodle.app.music.NoteNames
import com.voicenoodle.app.music.Pitch
import com.voicenoodle.app.ui.theme.AppColors
import com.voicenoodle.app.ui.theme.Brand
import com.voicenoodle.app.ui.theme.Type
import com.voicenoodle.app.ui.theme.colors
import com.voicenoodle.app.ui.theme.noteColor
import com.voicenoodle.app.ui.theme.onNote
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Where each key sits across the width, shared by the falling notes, the noodle and the piano. */
class KeyLayout(val low: Int, val high: Int, val width: Float, val gap: Float) {
    val whites: List<Int> = (low..high).filter { Pitch.isWhiteKey(it) }
    val keyWidth: Float = (width - gap * (whites.size - 1)) / whites.size

    fun whiteLeft(i: Int): Float = i * (keyWidth + gap)

    /** The centre of any key; a black key sits over the gap between its neighbours. */
    fun center(midi: Int): Float {
        val i = whites.indexOf(midi)
        if (i >= 0) return whiteLeft(i) + keyWidth / 2
        val below = whites.indexOf(midi - 1)
        return if (below >= 0) whiteLeft(below + 1) - gap / 2 else whiteLeft(0)
    }

    /** A smooth position for a pitch between keys, so the noodle glides as the voice bends. */
    fun x(midi: Double): Float {
        val m = midi.coerceIn(low.toDouble(), high.toDouble())
        val a = floor(m).toInt(); val b = ceil(m).toInt()
        if (a == b) return center(a)
        val t = (m - a).toFloat()
        return center(a) + (center(b) - center(a)) * t
    }

    companion object {
        /** A comfortable range around [lowest]..[highest]: a white key either side and at least eight keys. */
        fun around(lowest: Int, highest: Int, width: Float, gap: Float): KeyLayout {
            var lo = lowest - 1
            var hi = highest + 1
            while (!Pitch.isWhiteKey(lo)) lo--
            while (!Pitch.isWhiteKey(hi)) hi++
            var grow = 0
            while ((lo..hi).count { Pitch.isWhiteKey(it) } < 8) {
                if (grow++ % 2 == 0) { hi++; while (!Pitch.isWhiteKey(hi)) hi++ } else { lo--; while (!Pitch.isWhiteKey(lo)) lo-- }
            }
            return KeyLayout(lo, hi, width, gap)
        }
    }
}

/** Per-frame bits of the stage that are not game state: the noodle's history, bubbles and bouncing keys. */
class StageFx {
    class Sample(val at: Double, val midi: Double?)
    /** Bubbles and words remember their note, and the stage places them over its key when drawing. */
    class Bubble(val midi: Int, val dx: Float, val vx: Float, val vy: Float, val r: Float, val color: Color, val born: Double)
    class Word(val text: String, val midi: Int, val color: Color, val born: Double)

    val trail = ArrayDeque<Sample>()
    val bubbles = ArrayList<Bubble>()
    val words = ArrayList<Word>()
    private val keyPos = FloatArray(128)
    private val keyVel = FloatArray(128)
    private var lastGraded = -1
    var now = 0.0
        private set

    fun press(midi: Int): Float = keyPos[midi.coerceIn(0, 127)]

    fun step(now: Double, dt: Double, displayMidi: Double?, sounding: Set<Int>) {
        this.now = now
        trail.addLast(Sample(now, displayMidi))
        while (trail.isNotEmpty() && now - trail.first().at > TRAIL_SECONDS) trail.removeFirst()
        bubbles.removeAll { now - it.born > 1.1 }
        words.removeAll { now - it.born > 1.2 }
        // Keys spring towards pressed when the piano plays them, with a bouncy overshoot on the way back.
        val d = dt.toFloat().coerceAtMost(0.05f)
        for (m in 0 until 128) {
            val target = if (m in sounding) 1f else 0f
            val a = 420f * (target - keyPos[m]) - 14f * keyVel[m]
            keyVel[m] += a * d
            keyPos[m] += keyVel[m] * d
        }
    }

    /** Celebrates notes as they finish: bubbles and a word for a good one. */
    fun celebrate(engine: GameEngine) {
        engine.results.forEach { r ->
            if (r.note.index > lastGraded && engine.time >= r.note.end) {
                lastGraded = r.note.index
                val x = r.note.midi
                val color = noteColor(r.note.midi)
                when (r.grade) {
                    Grade.SPOT_ON -> {
                        repeat(10) {
                            bubbles += Bubble(
                                x, Random.nextFloat() * 30f - 15f,
                                Random.nextFloat() * 140f - 70f, -(160f + Random.nextFloat() * 220f),
                                6f + Random.nextFloat() * 10f, if (it % 3 == 0) Brand.White else color, now,
                            )
                        }
                        words += Word("Spot on", x, color, now)
                    }
                    Grade.CLOSE -> words += Word("Close", x, color, now)
                    Grade.MISSED -> Unit
                }
            }
        }
    }

    companion object { const val TRAIL_SECONDS = 2.4 }
}

/** What the stage needs to draw one frame. */
class StageFrame(
    val engine: GameEngine?,
    val key: Key,
    val names: NoteNames,
    val low: Int,
    val high: Int,
    /** The singer's pitch moved into the shown octave, or null when quiet. */
    val voice: Double?,
    val voiceInTune: Boolean,
    val sounding: Set<Int>,
    /** Keys that belong to this round get their full colour; the rest go quiet. */
    val usedKeys: Set<Int>?,
    /** Moves a chart note into the shown octave range (identity for songs). */
    val fold: (Int) -> Int = { it },
)

private const val LOOKAHEAD = 3.2

/**
 * The highway and the toy piano under it. Notes fall towards the line above the keys; your voice
 * is the noodle, rising from the line where you are singing.
 */
@Composable
fun Stage(frame: () -> StageFrame, fx: StageFx, tick: Long, modifier: Modifier = Modifier) {
    val c = colors
    val measurer = rememberTextMeasurer()
    val labelStyle = Type.heading(20, 22)
    val smallLabel = Type.heading(15, 18)
    val wordStyle = Type.heading(20, 24)
    Canvas(modifier) {
        @Suppress("UNUSED_EXPRESSION") tick // redraw every frame
        val f = frame()
        val framePad = 10.dp.toPx()
        val pianoH = (size.width * 0.24f).coerceIn(150.dp.toPx(), 210.dp.toPx())
        val pianoTop = size.height - pianoH
        val layout = KeyLayout(f.low, f.high, size.width - framePad * 2, 4.dp.toPx())
        val hitY = pianoTop - 26.dp.toPx()
        val pps = (hitY - 8.dp.toPx()) / LOOKAHEAD.toFloat()

        // Lanes: a soft well over each white key.
        layout.whites.forEachIndexed { i, m ->
            val used = f.usedKeys == null || m in f.usedKeys
            drawRoundRect(
                if (used) c.surface.copy(alpha = if (c.isDark) 0.45f else 0.7f) else c.surface.copy(alpha = 0.25f),
                Offset(framePad + layout.whiteLeft(i), 0f), Size(layout.keyWidth, hitY + 10.dp.toPx()),
                CornerRadius(layout.keyWidth / 2),
            )
        }

        val engine = f.engine
        val now = fx.now
        if (engine != null) drawNotes(engine, f, layout, framePad, hitY, pps, now, c, measurer, smallLabel)

        // The line the notes land on.
        val glow = f.voiceInTune && f.voice != null
        drawLine(
            if (glow) Brand.Mint else c.line, Offset(framePad, hitY), Offset(size.width - framePad, hitY),
            (if (glow) 8.dp else 6.dp).toPx(), StrokeCap.Round,
        )

        drawNoodle(fx, layout, framePad, hitY, now, c)
        drawBubbles(fx, f, layout, now, framePad, hitY, measurer, wordStyle)
        drawPiano(f, fx, layout, framePad, pianoTop, pianoH, c, measurer, labelStyle)
    }
}

private fun DrawScope.drawNotes(
    engine: GameEngine, f: StageFrame, layout: KeyLayout, pad: Float, hitY: Float, pps: Float,
    now: Double, c: AppColors, measurer: TextMeasurer, label: TextStyle,
) {
    val t = engine.time
    val w = layout.keyWidth * 0.8f
    clipRect(0f, 0f, size.width, hitY + 2.dp.toPx()) {
        engine.chart.notes.forEach { n ->
            if (n.start - t > LOOKAHEAD + 0.5 || n.end < t - 0.05) return@forEach
            val waiting = engine.waiting == n
            val bottom = hitY - ((n.start - t) * pps).toFloat()
            val top = bottom - (n.duration * pps).toFloat().coerceAtLeast(w)
            // A note being sung is eaten by the line, so only the part still to sing shows.
            val visBottom = minOf(bottom, hitY)
            if (visBottom - top < 2f) return@forEach
            val cx = pad + layout.center(f.fold(n.midi))
            val color = noteColor(n.midi)
            // Waiting notes breathe; landing notes squash a touch as they hit the line.
            val breathe = if (waiting) 1f + 0.06f * sin(now * 2 * PI * 1.4).toFloat() else 1f
            val land = ((bottom - hitY) / 30f).coerceIn(0f, 1f)
            val sx = breathe * (1f + 0.08f * land)
            withTransform({ scale(sx, 1f, Offset(cx, visBottom)) }) {
                val rr = RoundRect(cx - w / 2, top, cx + w / 2, visBottom, CornerRadius(w / 2))
                drawPath(Path().apply { addRoundRect(rr) }, color)
                if (waiting) {
                    // The hold fills the note from the bottom in white as the singer holds it in tune.
                    val p = (engine.holdProgress / GameEngine.CATCH_SECONDS).toFloat().coerceIn(0f, 1f)
                    if (p > 0f) clipRect(cx - w, visBottom - (visBottom - top) * p, cx + w, visBottom) {
                        drawPath(Path().apply { addRoundRect(rr) }, Brand.White.copy(alpha = 0.45f))
                    }
                }
                // Shine: a short white arc near the top, and a dot.
                drawLine(Brand.White.copy(alpha = 0.4f), Offset(cx - w * 0.22f, top + w * 0.3f), Offset(cx - w * 0.22f, top + w * 0.3f + minOf(w * 0.5f, (visBottom - top) * 0.3f)), w * 0.09f, StrokeCap.Round)
            }
            val name = NoteName.of(n.midi, f.names, f.key)
            val m = measurer.measure(name, label.copy(color = onNote(n.midi)))
            if (visBottom - top > m.size.height + 6f) {
                drawText(m, topLeft = Offset(cx - m.size.width / 2f, visBottom - m.size.height - 6.dp.toPx()))
            }
        }
    }
}

private fun DrawScope.drawNoodle(fx: StageFx, layout: KeyLayout, pad: Float, hitY: Float, now: Double, c: AppColors) {
    val rise = 70.dp.toPx() // the noodle drifts up this far a second
    val stroke = 9.dp.toPx()
    val noodleColor = if (c.isDark) c.head else Brand.Grape
    var path: Path? = null
    var prevM = 0.0
    val segments = ArrayList<Path>()
    fx.trail.forEach { s ->
        val m = s.midi
        if (m == null) { path?.let { segments += it }; path = null; return@forEach }
        val age = (now - s.at).toFloat()
        // A little wobble along its length keeps it noodly.
        val x = pad + layout.x(m) + sin(age * 9f + s.at.toFloat() * 3f) * 2.dp.toPx() * age.coerceAtMost(1f)
        val y = hitY - age * rise
        val p = path
        // A leap of more than a semitone and a half is a new phrase (or a stray reading): start a new noodle.
        if (p == null || abs(m - prevM) > 1.5) {
            p?.let { segments += it }
            path = Path().apply { moveTo(x, y) }
        } else {
            p.lineTo(x, y)
        }
        prevM = m
    }
    path?.let { segments += it }
    segments.forEach { drawPath(it, noodleColor.copy(alpha = 0.85f), style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)) }

    // The head: a bright bead where you are singing right now.
    fx.trail.lastOrNull()?.midi?.let { m ->
        val x = pad + layout.x(m)
        val r = 13.dp.toPx() + 2.dp.toPx() * sin(now * 10).toFloat()
        drawCircle(Brand.White, r + 4.dp.toPx(), Offset(x, hitY))
        drawCircle(noteColor(m.roundToInt()), r, Offset(x, hitY))
        drawCircle(Brand.White, r * 0.25f, Offset(x - r * 0.4f, hitY - r * 0.4f))
    }
}

private fun DrawScope.drawBubbles(fx: StageFx, f: StageFrame, layout: KeyLayout, now: Double, pad: Float, hitY: Float, measurer: TextMeasurer, style: TextStyle) {
    fx.bubbles.forEach { b ->
        val t = (now - b.born).toFloat()
        val x = pad + layout.center(f.fold(b.midi)) + b.dx + b.vx * t
        val y = hitY + b.vy * t + 180f * t * t
        val a = (1f - t / 1.1f).coerceIn(0f, 1f)
        drawCircle(b.color.copy(alpha = a), b.r * (1f + t * 0.5f), Offset(x, y))
    }
    fx.words.forEach { w ->
        val t = (now - w.born).toFloat()
        // Pops up past full size, then floats away.
        val pop = if (t < 0.25f) 0.6f + 1.8f * t else 1f + 0.05f * sin(t * 12f)
        val a = (1f - ((t - 0.7f) / 0.5f)).coerceIn(0f, 1f)
        val m = measurer.measure(w.text, style.copy(color = Brand.InkOnColor))
        val cx = pad + layout.center(f.fold(w.midi))
        val cy = hitY - 70.dp.toPx() - t * 40.dp.toPx()
        withTransform({ scale(pop, pop, Offset(cx, cy)) }) {
            val padX = 14.dp.toPx(); val padY = 6.dp.toPx()
            drawRoundRect(
                w.color.copy(alpha = a), Offset(cx - m.size.width / 2f - padX, cy - m.size.height / 2f - padY),
                Size(m.size.width + padX * 2, m.size.height + padY * 2), CornerRadius(999f),
            )
            drawText(m, topLeft = Offset(cx - m.size.width / 2f, cy - m.size.height / 2f), alpha = a)
        }
    }
}

private fun DrawScope.drawPiano(
    f: StageFrame, fx: StageFx, layout: KeyLayout, pad: Float, top: Float, h: Float,
    c: AppColors, measurer: TextMeasurer, label: TextStyle,
) {
    val frameR = 28.dp.toPx()
    drawRoundRect(c.grape, Offset(0f, top), Size(size.width, h), CornerRadius(frameR))
    val keyTop = top + pad
    val keyH = h - pad * 2
    val outer = frameR - pad
    val inner = 8.dp.toPx()
    val target = f.engine?.let { it.waiting ?: it.current }?.let { f.fold(it.midi) }
    val singing = f.voice?.roundToInt()
    layout.whites.forEachIndexed { i, m ->
        val used = f.usedKeys == null || m in f.usedKeys
        val press = fx.press(m)
        val x = pad + layout.whiteLeft(i)
        val color = if (used) noteColor(m) else c.keyOff
        val sq = 1f - 0.04f * press
        withTransform({ scale(sq, sq, Offset(x + layout.keyWidth / 2, keyTop + keyH)) }) {
            val rr = RoundRect(
                x, keyTop, x + layout.keyWidth, keyTop + keyH,
                topLeftCornerRadius = CornerRadius(if (i == 0) outer else inner), topRightCornerRadius = CornerRadius(if (i == layout.whites.lastIndex) outer else inner),
                bottomRightCornerRadius = CornerRadius(outer), bottomLeftCornerRadius = CornerRadius(outer),
            )
            drawPath(Path().apply { addRoundRect(rr) }, color)
            // A sounding key swells and brightens.
            if (press > 0.02f) drawPath(Path().apply { addRoundRect(rr) }, Brand.White.copy(alpha = 0.3f * press.coerceIn(0f, 1f)))
            val name = NoteName.of(m, f.names, f.key)
            val t = measurer.measure(name, label.copy(color = if (used) Brand.InkOnColor else c.muted))
            drawText(t, topLeft = Offset(x + (layout.keyWidth - t.size.width) / 2f, keyTop + keyH - t.size.height - 12.dp.toPx()))
            // A white bead marks the note to sing; a ring marks the key your voice is on.
            val dotY = keyTop + keyH * 0.72f
            if (m == target) drawCircle(Brand.White, 7.dp.toPx(), Offset(x + layout.keyWidth / 2, dotY))
            if (m == singing) drawCircle(Brand.InkOnColor, 10.dp.toPx(), Offset(x + layout.keyWidth / 2, dotY), style = Stroke(3.dp.toPx()))
        }
    }
    // Black keys float above the gaps.
    val bw = layout.keyWidth * 0.62f
    val bh = keyH * 0.58f
    layout.whites.dropLast(1).forEach { m ->
        if (!Pitch.isWhiteKey(m + 1)) {
            val cx = pad + layout.center(m + 1)
            val press = fx.press(m + 1)
            val rr = RoundRect(
                cx - bw / 2, keyTop, cx + bw / 2, keyTop + bh * (1f - 0.04f * press),
                topLeftCornerRadius = CornerRadius(4.dp.toPx()), topRightCornerRadius = CornerRadius(4.dp.toPx()),
                bottomRightCornerRadius = CornerRadius(12.dp.toPx()), bottomLeftCornerRadius = CornerRadius(12.dp.toPx()),
            )
            drawPath(Path().apply { addRoundRect(rr) }, Brand.BlackKey)
            if (press > 0.02f) drawPath(Path().apply { addRoundRect(rr) }, Brand.Lilac.copy(alpha = 0.6f * press.coerceIn(0f, 1f)))
        }
    }
}
