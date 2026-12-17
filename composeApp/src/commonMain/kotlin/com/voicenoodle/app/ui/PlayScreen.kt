package com.voicenoodle.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.voicenoodle.app.*
import com.voicenoodle.app.game.Chart
import com.voicenoodle.app.game.Session
import com.voicenoodle.app.music.SongBook
import kotlin.math.abs

/** Singing along: a song, random notes, or (with no [id]) just your voice. */
@Composable
fun PlayScreen(model: AppModel, id: String?, voice: ((Session?) -> Float?)? = null) {
    val stage = remember(id) {
        val chart = when (id) { null -> null; RANDOM -> Chart.random(model.key); else -> Chart.of(SongBook.byId(id), model.key) }
        Stage(model.key, chart?.let { Session(it, model.closeness, model.waits, model.micDelay / 1000f) }, model.closeness.cents)
    }
    var paused by remember { mutableStateOf(false) }
    var mic by remember { mutableStateOf(MicState.OFF) }
    val leave = { model.screen = if (id == null || id == RANDOM) Screen.Home else Screen.Songs }

    DisposableEffect(id) { model.openMic(); onDispose { model.closeMic() } }
    LaunchedEffect(stage) {
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            // After a hitch, carry on from here rather than leap ahead.
            val dt = ((now - last) / 1e9f).coerceIn(0f, 0.1f); last = now
            mic = model.micState(dt)
            if (!paused) stage.tick(dt, if (voice != null) voice(stage.session) else model.reading.midi).forEach { model.playCue(it.midi, it.seconds, it.guide) }
            val s = stage.session
            if (s != null && s.finished && model.screen is Screen.Sing) {
                model.keepBest(id!!, s.sung * 100 / s.chart.notes.size)
                model.screen = Screen.Results(id, s)
            }
        }
    }

    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BoxWithConstraints(
        Modifier.fillMaxSize().background(colors.canvas).focusRequester(focus).focusable().onKeyEvent {
            if (it.type != KeyEventType.KeyDown) return@onKeyEvent false
            when (it.key) { Key.Spacebar -> { paused = !paused; true }; Key.Escape -> { leave(); true }; else -> false }
        }.padding(20.dp),
    ) {
        val wide = maxWidth > maxHeight * 1.15f
        val keys = (maxHeight * 0.13f).coerceIn(56.dp, 96.dp)
        val title = stage.session?.chart?.title ?: "Free singing"
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RoundButton(Brand.Coral, "Stop and go back", leave, icon = CloseIcon)
                Column(Modifier.weight(1f)) {
                    Text(title, style = Type.title(28, 34), color = colors.head, maxLines = 1)
                    Text("${model.key.name} · ${if (stage.session == null) "sing anything" else if (stage.session.waits) "waits for you" else "keeps time"}", style = Type.caption(), color = colors.muted, maxLines = 1)
                }
                if (stage.session != null) RoundButton(colors.surface, if (paused) "Keep going" else "Pause", { paused = !paused }, icon = if (paused) PlayIcon else PauseIcon)
            }
            if (wide) Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                Lanes(model, stage, keys, Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.width(300.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    VoiceCard(model, stage, mic, paused)
                    ScoreCard(stage)
                }
            } else {
                VoiceCard(model, stage, mic, paused)
                Lanes(model, stage, keys, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Lanes(model: AppModel, stage: Stage, keys: Dp, modifier: Modifier) {
    stage.frame
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Highway(stage, Modifier.weight(1f).fillMaxWidth())
        ToyKeys(model.key, keys, lit = if (stage.inTune) stage.nearLane else null) { model.tapKey(it) }
    }
}

/** The live part: which note, and how far off. */
@Composable
private fun VoiceCard(model: AppModel, stage: Stage, mic: MicState, paused: Boolean) {
    stage.frame
    val c = colors; val key = model.key
    val cents = stage.cents; val s = stage.session
    val lane = s?.active?.lane ?: stage.nearLane.takeIf { cents != null } ?: s?.chart?.notes?.getOrNull(s.results.size)?.lane
    val word = lane?.let { key.laneSyllable(it) }
    Card {
        if (mic == MicState.MISSING || mic == MicState.SILENT) {
            Tag("Not listening yet", Brand.Sunshine)
            Text(if (mic == MicState.MISSING) "I can't find a microphone" else "I can't hear anything", style = Type.heading(), color = c.head)
            Text(if (mic == MicState.MISSING) "Plug one in, then go back and start again." else model.platform.micHelp, style = Type.body(15, 22), color = c.muted)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(if (lane != null) solidFor(key.laneMidi(lane)) else c.track), contentAlignment = Alignment.Center) {
                    Text(word ?: "?", style = Type.heading(), color = if (lane != null) Brand.InkOnColor else c.muted)
                }
                Column {
                    Text(
                        when { paused -> "Paused"; cents == null -> if (word != null) "Sing $word" else "Sing something"; abs(cents) > 150f -> if (cents < 0) "Reach up" else "Come down"; else -> centsWords(cents) },
                        style = Type.heading(), color = c.head, maxLines = 1,
                    )
                    Text(
                        when {
                            paused -> "Press space to keep going."
                            cents == null -> if (s?.waits == true && s.active != null) "Take your time." else "Any octave is fine."
                            stage.inTune -> "Hold it there."
                            abs(cents) > 150f -> "$word is ${if (cents < 0) "higher" else "lower"}."
                            else -> "Go a little ${if (cents < 0) "higher" else "lower"}."
                        },
                        style = Type.body(14, 20), color = c.muted, maxLines = 1,
                    )
                }
            }
            CentsMeter(cents, model.closeness.cents)
            Text("100 cents is one piano key to the next.", style = Type.caption(), color = c.muted)
        }
    }
}

@Composable
private fun ScoreCard(stage: Stage) {
    stage.frame
    val s = stage.session ?: return
    Card {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Stat("Notes sung", "${s.sung}/${s.results.size}", Modifier.weight(1f))
            Stat("In a row", "${s.inARow}", Modifier.weight(1f))
        }
        ProgressBar(s.results.size / s.chart.notes.size.toFloat())
    }
}

@Composable
fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = Type.title(), color = colors.head, maxLines = 1)
        Text(label, style = Type.caption(), color = colors.muted, maxLines = 1)
    }
}
