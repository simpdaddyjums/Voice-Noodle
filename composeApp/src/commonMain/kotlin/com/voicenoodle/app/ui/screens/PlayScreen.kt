package com.voicenoodle.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import com.voicenoodle.app.AppSettings
import com.voicenoodle.app.audio.AudioHub
import com.voicenoodle.app.game.Chart
import com.voicenoodle.app.game.GameEngine
import com.voicenoodle.app.game.Grade
import com.voicenoodle.app.game.RoundSummary
import com.voicenoodle.app.music.NoteName
import com.voicenoodle.app.music.NoteNames
import com.voicenoodle.app.music.Pitch
import com.voicenoodle.app.ui.components.BackIcon
import com.voicenoodle.app.ui.components.Card
import com.voicenoodle.app.ui.components.KeyLayout
import com.voicenoodle.app.ui.components.NoteDisc
import com.voicenoodle.app.ui.components.PauseIcon
import com.voicenoodle.app.ui.components.PillButton
import com.voicenoodle.app.ui.components.PitchMeter
import com.voicenoodle.app.ui.components.PrimaryButton
import com.voicenoodle.app.ui.components.ProgressBar
import com.voicenoodle.app.ui.components.RoundIconButton
import com.voicenoodle.app.ui.components.SectionHeading
import com.voicenoodle.app.ui.components.Stage
import com.voicenoodle.app.ui.components.StageFrame
import com.voicenoodle.app.ui.components.StageFx
import com.voicenoodle.app.ui.components.SwitchRow
import com.voicenoodle.app.ui.components.Tag
import com.voicenoodle.app.ui.components.TipCard
import com.voicenoodle.app.ui.components.bounceIn
import com.voicenoodle.app.ui.components.fadeIn
import com.voicenoodle.app.ui.components.popIn
import com.voicenoodle.app.ui.theme.Brand
import com.voicenoodle.app.ui.theme.Type
import com.voicenoodle.app.ui.theme.colors
import com.voicenoodle.app.ui.theme.noteColor

@Composable
fun PlayScreen(
    chart: Chart,
    hub: AudioHub,
    settings: AppSettings,
    onSettings: (AppSettings) -> Unit,
    onBack: () -> Unit,
    onFinished: (RoundSummary) -> Unit,
) {
    val c = colors
    val engine = remember(chart) { GameEngine(chart, settings.play()) }
    val fx = remember(chart) { StageFx() }
    var tick by remember { mutableLongStateOf(0L) }
    var feedback by remember { mutableStateOf(engine.feedback) }
    var paused by remember { mutableStateOf(false) }
    val range = remember(chart) { KeyLayout.around(chart.lowest, chart.highest, 1f, 0f) }
    val used = remember(chart) { chart.notes.map { it.midi }.toSet() }
    val finishedNow by rememberUpdatedState(onFinished)
    val sectionColor = if (chart.songId == null) Brand.Coral else Brand.Mint
    engine.settings = settings.play()

    // The game loop: one step per screen frame.
    LaunchedEffect(engine) {
        var last = -1L
        var clock = 0.0
        var done = false
        while (true) {
            withFrameNanos { now ->
                val dt = if (last < 0) 0.0 else (now - last) / 1e9
                last = now
                clock += dt
                val sung = hub.reading.value.midi
                engine.paused = paused
                engine.update(dt, sung).forEach { cue -> cue.notes.forEach { hub.piano.play(it, cue.seconds, cue.loud) } }
                val target = (engine.waiting ?: engine.current ?: engine.upcoming)?.midi
                // The noodle picks its octave when you start singing and then stays put, so it
                // glides smoothly instead of jumping when the next note comes along.
                val before = fx.trail.lastOrNull()?.midi
                val shown = sung?.let {
                    val nearTarget = target?.let { t -> Pitch.foldNear(it, t.toDouble()) }
                    when {
                        // Close to the note to sing, in any octave: show it on that note's lane.
                        nearTarget != null && kotlin.math.abs(nearTarget - target) <= 1.0 -> nearTarget
                        before != null -> Pitch.foldNear(it, before)
                        nearTarget != null -> nearTarget
                        else -> Pitch.foldInto(it, range.low)
                    }
                }
                fx.step(clock, dt, shown, hub.piano.sounding)
                fx.celebrate(engine)
                feedback = engine.feedback
                tick++
                if (engine.finished && !done) {
                    done = true
                    finishedNow(engine.summary())
                }
            }
        }
    }
    LaunchedEffect(paused) { if (paused) hub.piano.stopAll() }

    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Box(
        Modifier.fillMaxSize().focusRequester(focus).focusable().onKeyEvent {
            if (it.type != KeyEventType.KeyDown) return@onKeyEvent false
            when (it.key) {
                Key.Spacebar, Key.Escape, Key.P -> { paused = !paused; true }
                else -> false
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(24.dp)) {
            val wide = maxWidth > 900.dp
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Top bar: back, title, how far through, pause.
                Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    RoundIconButton(sectionColor, "Back", onClick = onBack) { BackIcon() }
                    Text(chart.title, style = Type.titleCompact(), color = c.head, maxLines = 1)
                    ProgressBar(engine.progress.also { tick }, Modifier.weight(1f))
                    RoundIconButton(c.surface, "Pause", onClick = { paused = true }) { PauseIcon(c.ink) }
                }
                if (!wide) {
                    // Narrow windows: the note and meter sit in one row above the highway.
                    val target = feedback.target
                    Card(Modifier.fillMaxWidth().bounceIn(1), padding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            NoteDisc(target, target?.let { NoteName.of(it, settings.noteNames, chart.key) } ?: "…", 56.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                PitchMeter(feedback.cents, settings.closeness.cents, target?.let { noteColor(it) } ?: c.line)
                                Text(feedback.text, style = Type.strong(15, 22), maxLines = 1)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Stage(
                        frame = {
                            StageFrame(
                                engine = engine, key = chart.key, names = settings.noteNames,
                                low = range.low, high = range.high,
                                voice = fx.trail.lastOrNull()?.midi, voiceInTune = feedback.inTune,
                                sounding = hub.piano.sounding, usedKeys = used,
                            )
                        },
                        fx = fx, tick = tick,
                        modifier = Modifier.weight(1f).fillMaxHeight().bounceIn(1),
                    )
                    if (wide) SidePanel(engine, feedback, settings, onSettings, Modifier.width(340.dp).fillMaxHeight())
                }
            }
        }

        if (paused) PauseSheet(onResume = { paused = false }, onLeave = onBack)
    }
}

@Composable
private fun SidePanel(engine: GameEngine, feedback: com.voicenoodle.app.game.Feedback, settings: AppSettings, onSettings: (AppSettings) -> Unit, modifier: Modifier) {
    val c = colors
    val target = feedback.target
    val name = target?.let { NoteName.of(it, settings.noteNames, engine.chart.key) } ?: "…"
    val other = target?.let { if (settings.noteNames == NoteNames.SOLFEGE) NoteName.letter(it) else NoteName.solfege(it, engine.chart.key) }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(Modifier.fillMaxWidth().bounceIn(2), gap = 12.dp) {
            SectionHeading(if (engine.waiting != null) "Waiting for you" else if (engine.current != null) "Sing now" else "Next up", Modifier.padding(start = 0.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                NoteDisc(target, name)
                Column {
                    Text(name, style = Type.title(), color = c.head)
                    if (other != null) Text("Also called $other", style = Type.caption(), color = c.muted)
                }
            }
            PitchMeter(feedback.cents, settings.closeness.cents, target?.let { noteColor(it) } ?: c.line)
            Text(feedback.text, style = Type.strong(), color = c.ink, minLines = 2)
        }
        Card(Modifier.fillMaxWidth().bounceIn(3), gap = 10.dp) {
            val doneNotes = engine.results.count { engine.time >= it.note.end }
            val good = engine.results.count { engine.time >= it.note.end && it.grade == Grade.SPOT_ON }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tag("$doneNotes/${engine.results.size} notes", c.track, c.ink)
                Tag("$good spot on", Brand.Mint)
                if (engine.streak >= 2) Tag("Streak ${engine.streak}", Brand.Sunshine)
            }
        }
        Card(Modifier.fillMaxWidth().bounceIn(4), gap = 8.dp) {
            SwitchRow("Wait for me", settings.waitForMe, "The song holds each note until you sing it in tune.") {
                onSettings(settings.copy(waitForMe = !settings.waitForMe))
            }
            SwitchRow("Piano plays the tune", settings.pianoMelody) { onSettings(settings.copy(pianoMelody = !settings.pianoMelody)) }
        }
        TipCard(
            if (engine.chart.songId == null) "Notes start close together, then jump further apart. Any octave counts."
            else "Any octave counts. Sing where it feels comfy, and press space to pause.",
            Modifier.bounceIn(5),
        )
    }
}

@Composable
private fun PauseSheet(onResume: () -> Unit, onLeave: () -> Unit) {
    val c = colors
    Box(
        Modifier.fillMaxSize().fadeIn().background(c.scrim)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onResume),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 420.dp).popIn().clip(RoundedCornerShape(28.dp)).background(c.surface)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Taking a breather", style = Type.heading(), color = c.head)
            Text("Your place is saved. Have a sip of water.", style = Type.body(), color = c.ink)
            Text("Press space to keep going.", style = Type.bodyMedium(), color = c.muted)
            PrimaryButton("Keep going", Modifier.fillMaxWidth(), onClick = onResume)
            PillButton("Leave this round", Modifier.fillMaxWidth(), background = c.track, onClick = onLeave)
        }
    }
}
