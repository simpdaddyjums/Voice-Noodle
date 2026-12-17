package com.voicenoodle.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.voicenoodle.app.game.Cue
import com.voicenoodle.app.game.Session
import com.voicenoodle.app.game.Verdict
import com.voicenoodle.app.music.Key
import com.voicenoodle.app.music.centsOff
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** How long a note is in sight before it is due. */
private const val AHEAD_SECONDS = 3.4f
private val NOODLE_SPEED = 110.dp
private val KEY_GAP = 4.dp
private val FRAME = 10.dp

/**
 * What the play screen shows from one frame to the next: the song, and the noodle your voice draws.
 * Without a [session] it is free singing, with no notes to follow.
 */
class Stage(val key: Key, val session: Session?, private val closeCents: Float) {
    /** A spot on the noodle. [lane] is null where nobody sang; [inTuneLane] is the note it landed on, if any. */
    class Spot(val at: Float, val lane: Float?, val inTuneLane: Int?)
    class Cheer(val lane: Int, val verdict: Verdict, val at: Float)

    var frame by mutableStateOf(0); private set
    var clock = 0f; private set
    val noodle = ArrayDeque<Spot>()
    val cheers = ArrayDeque<Cheer>()
    private var position: Float? = null

    /** The note the voice is nearest to, or the one it should reach; and how far off it is, gently smoothed. */
    var nearLane: Int? = null; private set
    var cents: Float? = null; private set
    val inTune: Boolean get() = cents?.let { abs(it) <= closeCents } ?: false

    fun tick(dt: Float, midi: Float?): List<Cue> {
        clock += dt
        val before = session?.results?.size ?: 0
        val due = session?.advance(dt, midi) ?: emptyList()
        session?.results?.drop(before)?.forEach { cheers.addLast(Cheer(it.note.lane, it.verdict, clock)) }

        val goal = session?.let { s -> if (s.cents != null) s.active ?: s.chart.notes.getOrNull(s.results.size) else null }
        val heard = midi?.let { m ->
            if (goal != null) { nearLane = goal.lane; centsOff(m, goal.midi) }
            else { val lane = (0 until key.scale.size).minBy { abs(centsOff(m, key.laneMidi(it))) }; nearLane = lane; centsOff(m, key.laneMidi(lane)) }
        }
        if (heard == null) { cents = null; position = null; if (session?.active != null) nearLane = session.active?.lane }
        else {
            val old = cents
            cents = if (old == null || abs(old - heard) > 150f) heard else old + (heard - old) * (1f - exp(-dt * 14f))
            val to = lanePosition(key.laneMidi(nearLane!!) - key.tonic + heard / 100f)
            position = position?.let { it + (to - it) * (1f - exp(-dt * 22f)) } ?: to
        }
        noodle.addLast(Spot(clock, position, if (inTune) nearLane else null))
        while (noodle.first().at < clock - 3f) noodle.removeFirst()
        while (cheers.isNotEmpty() && cheers.first().at < clock - 0.9f) cheers.removeFirst()
        frame++
        return due
    }

    val spot: Spot? get() = noodle.lastOrNull()

    /** Turns semitones above the home note into a place across the lanes, since some steps are wider than others. */
    private fun lanePosition(semitones: Float): Float {
        val at = List(key.laneCount) { (key.laneMidi(it) - key.tonic).toFloat() }
        val i = (at.indexOfLast { it <= semitones }).coerceIn(0, at.size - 2)
        return (i + (semitones - at[i]) / (at[i + 1] - at[i])).coerceIn(-0.4f, at.size - 0.6f)
    }
}

/** The color of a lane: a color is a note. */
@Composable private fun laneTints(key: Key) = List(key.laneCount) { colors.tint(key.laneMidi(it).mod(12)) }
private fun laneColor(key: Key, lane: Int) = solidFor(key.laneMidi(lane))

/** The falling notes, with the voice as a noodle running out of the line they land on. */
@Composable
fun Highway(stage: Stage, modifier: Modifier = Modifier) {
    val c = colors
    val words = rememberTextMeasurer(64)
    val label = Type.heading(20, 24); val small = Type.bold(12, 16); val big = Type.display(96, 100)
    val tints = laneTints(stage.key)
    Canvas(modifier.clip(RoundedCornerShape(28.dp)).background(c.surface).padding(FRAME).semantics { contentDescription = "Falling notes" }) {
        stage.frame // redraw every frame
        val key = stage.key; val n = key.laneCount
        val gap = KEY_GAP.toPx(); val w = (size.width - gap * (n - 1)) / n
        val lineY = size.height - min(size.height * 0.24f, 150.dp.toPx())
        fun left(lane: Int) = lane * (w + gap)
        fun middle(lane: Float) = lane * (w + gap) + w / 2
        val session = stage.session; val active = session?.active

        for (lane in 0 until n) {
            val on = active?.lane == lane || (session == null && stage.inTune && stage.nearLane?.mod(7) == lane)
            drawRoundRect(if (on) tints[lane] else c.track, Offset(left(lane), 0f), Size(w, size.height), CornerRadius(18.dp.toPx()))
        }

        // Where notes land: one open ring per lane.
        val ring = min(w * 0.36f, 30.dp.toPx())
        drawLine(c.grape, Offset(2.dp.toPx(), lineY), Offset(size.width - 2.dp.toPx(), lineY), 4.dp.toPx(), StrokeCap.Round)
        for (lane in 0 until n) {
            val o = Offset(middle(lane.toFloat()), lineY)
            drawCircle(c.surface, ring, o); drawCircle(laneColor(key, lane), ring - 2.5.dp.toPx(), o, style = Stroke(5.dp.toPx()))
        }

        if (session != null) {
            val speed = lineY / AHEAD_SECONDS
            clipRect(bottom = lineY + ring) {
                for (note in session.chart.notes) {
                    if (note.end <= session.time || note.start > session.time + AHEAD_SECONDS) continue
                    val singing = note === active
                    val foot = min(lineY + ring, lineY - (note.start - session.time) * speed + ring)
                    val head = lineY - (note.end - session.time) * speed + ring
                    val tall = max(foot - head - 6.dp.toPx(), ring * 2f)
                    val grow = if (singing && session.inTune) 3.dp.toPx() else 0f
                    val inset = min(6.dp.toPx(), w * 0.08f) - grow
                    val top = foot - tall
                    drawRoundRect(laneColor(key, note.lane), Offset(left(note.lane) + inset, top), Size(w - 2 * inset, tall), CornerRadius(min(w / 2 - inset, ring)))
                    val text = words.measure(key.scale.syllables[note.degree.step], label)
                    drawText(text, Brand.InkOnColor, Offset(middle(note.lane.toFloat()) - text.size.width / 2, foot - ring - text.size.height / 2))
                }
            }
        }

        // The noodle. It takes the color of the note you land on, and is plain in between.
        val thick = 14.dp.toPx(); val flow = NOODLE_SPEED.toPx()
        clipRect {
            val spots = stage.noodle
            var i = spots.size - 1
            while (i > 0) {
                val from = spots[i]
                if (from.lane == null) { i--; continue }
                val path = Path().apply { moveTo(middle(from.lane), lineY + (stage.clock - from.at) * flow) }
                var j = i - 1
                while (j >= 0) {
                    val p = spots[j]; if (p.lane == null) break
                    path.lineTo(middle(p.lane), lineY + (stage.clock - p.at) * flow)
                    if (p.inTuneLane != from.inTuneLane) break
                    j--
                }
                drawPath(path, from.inTuneLane?.let { laneColor(key, it) } ?: c.line, style = Stroke(thick, cap = StrokeCap.Round, join = StrokeJoin.Round))
                i = if (j < 0 || spots[j].lane == null) j else j
            }
        }

        // The voice itself: a grape bead, with a lens where it overlaps the ring it is aiming for.
        stage.spot?.lane?.let { at ->
            val o = Offset(middle(at), lineY); val r = ring * 0.72f
            drawCircle(c.surface, r + 3.dp.toPx(), o); drawCircle(c.grape, r, o)
            val lane = stage.nearLane
            if (lane != null) {
                val goal = Offset(middle(lane.toFloat()), lineY)
                clipPath(Path().apply { addOval(Rect(o, r)) }) { drawCircle(lens(c.grape, laneColor(key, lane)), ring, goal) }
            }
        }

        stage.cheers.forEach { cheer ->
            val t = (stage.clock - cheer.at) / 0.9f
            val text = words.measure(when (cheer.verdict) { Verdict.LOVELY -> "Lovely"; Verdict.GOOD -> "Good"; Verdict.NOT_QUITE -> "Not quite" }, small)
            val pad = 10.dp.toPx(); val tall = 26.dp.toPx()
            val x = middle(cheer.lane.toFloat()).coerceIn(text.size.width / 2 + pad, size.width - text.size.width / 2 - pad)
            val y = lineY - ring - 12.dp.toPx() - tall - t * 34.dp.toPx()
            val fade = ((1f - t) * 3f).coerceIn(0f, 1f)
            val fill = when (cheer.verdict) { Verdict.LOVELY -> Brand.Mint; Verdict.GOOD -> Brand.Sunshine; Verdict.NOT_QUITE -> Brand.Coral }
            drawRoundRect(c.surface.copy(alpha = fade), Offset(x - text.size.width / 2 - pad - 3.dp.toPx(), y - 3.dp.toPx()), Size(text.size.width + 2 * pad + 6.dp.toPx(), tall + 6.dp.toPx()), CornerRadius(tall))
            drawRoundRect(fill.copy(alpha = fade), Offset(x - text.size.width / 2 - pad, y), Size(text.size.width + 2 * pad, tall), CornerRadius(tall / 2))
            drawText(text, Brand.InkOnColor.copy(alpha = fade), Offset(x - text.size.width / 2, y + (tall - text.size.height) / 2))
        }

        if (session != null && session.time < 0f) {
            val count = ceil(-session.time / session.chart.beat).toInt().coerceIn(1, 4)
            val text = words.measure("$count", big)
            drawText(text, c.head, Offset((size.width - text.size.width) / 2, lineY * 0.36f - text.size.height / 2))
        }
    }
}

/** The toy piano under the falling notes. Each key lines up with its lane and plays its note. */
@Composable
fun ToyKeys(key: Key, height: Dp, modifier: Modifier = Modifier, lit: Int? = null, onKey: (Int) -> Unit) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.grape).padding(FRAME).height(height), horizontalArrangement = Arrangement.spacedBy(KEY_GAP)) {
        repeat(key.laneCount) { lane ->
            val down by animateFloatAsState(if (lit == lane) 0.94f else 1f, spring(dampingRatio = 0.35f, stiffness = 600f), label = "key")
            Column(
                Modifier.weight(1f).fillMaxHeight().graphicsLayer { scaleX = down; scaleY = down }
                    .press(laneColor(key, lane), 18.dp, squish = 0.96f, fade = false) { onKey(key.laneMidi(lane)) }
                    .semantics { contentDescription = "${key.laneSyllable(lane)}, ${key.laneLetter(lane)}" },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(key.laneSyllable(lane), style = Type.heading(20, 24), color = Brand.InkOnColor, maxLines = 1)
                if (height >= 64.dp) Text(key.laneLetter(lane), style = Type.caption(), color = Brand.InkOnColor, maxLines = 1)
            }
        }
    }
}

/** How far off you are: low on the left, high on the right, with the in-tune zone in the middle. */
@Composable
fun CentsMeter(cents: Float?, closeCents: Float, modifier: Modifier = Modifier) {
    val c = colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(36.dp).semantics { contentDescription = "Pitch meter" }) {
            val bar = 16.dp.toPx(); val y = size.height / 2; val edge = size.height / 2
            fun x(v: Float) = edge + (size.width - 2 * edge) * ((v.coerceIn(-100f, 100f) + 100f) / 200f)
            drawRoundRect(c.track, Offset(0f, y - bar / 2), Size(size.width, bar), CornerRadius(bar / 2))
            drawRoundRect(Brand.Mint, Offset(x(-closeCents), y - bar / 2), Size(x(closeCents) - x(-closeCents), bar), CornerRadius(bar / 2))
            drawLine(Brand.InkOnColor, Offset(x(0f), y - bar / 4), Offset(x(0f), y + bar / 4), 3.dp.toPx(), StrokeCap.Round)
            if (cents != null) {
                val o = Offset(x(cents), y); val r = 14.dp.toPx()
                drawCircle(c.surface, r + 3.dp.toPx(), o); drawCircle(c.grape, r, o)
                clipPath(Path().apply { addOval(Rect(o, r)) }) {
                    drawRect(lens(c.grape, Brand.Mint), Offset(x(-closeCents), 0f), Size(x(closeCents) - x(-closeCents), size.height))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Low", style = Type.caption(), color = c.muted); Text("In tune", style = Type.caption(), color = c.muted); Text("High", style = Type.caption(), color = c.muted)
        }
    }
}

/** "20 cents low", rounded so it doesn't flicker. */
fun centsWords(cents: Float): String {
    val r = (abs(cents) / 5f).roundToInt() * 5
    return if (r == 0) "Spot on" else "$r cents ${if (cents < 0) "low" else "high"}"
}
