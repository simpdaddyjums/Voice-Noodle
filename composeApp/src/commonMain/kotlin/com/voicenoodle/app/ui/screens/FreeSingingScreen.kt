package com.voicenoodle.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.voicenoodle.app.AppSettings
import com.voicenoodle.app.audio.AudioHub
import com.voicenoodle.app.music.Key
import com.voicenoodle.app.music.NoteName
import com.voicenoodle.app.music.NoteNames
import com.voicenoodle.app.music.Pitch
import com.voicenoodle.app.ui.components.Card
import com.voicenoodle.app.ui.components.NoteDisc
import com.voicenoodle.app.ui.components.PitchMeter
import com.voicenoodle.app.ui.components.SectionHeading
import com.voicenoodle.app.ui.components.Stage
import com.voicenoodle.app.ui.components.StageFrame
import com.voicenoodle.app.ui.components.StageFx
import com.voicenoodle.app.ui.components.TipCard
import com.voicenoodle.app.ui.components.bounceIn
import com.voicenoodle.app.ui.theme.Brand
import com.voicenoodle.app.ui.theme.Type
import com.voicenoodle.app.ui.theme.colors
import com.voicenoodle.app.ui.theme.noteColor
import kotlin.math.abs
import kotlin.math.roundToInt

/** No falling notes: just your voice, the noodle and the meter against whichever note is closest. */
@Composable
fun FreeSingingScreen(hub: AudioHub, settings: AppSettings, onBack: () -> Unit) {
    val c = colors
    val fx = remember { StageFx() }
    var tick by remember { mutableLongStateOf(0L) }
    var nearest by remember { mutableStateOf<Int?>(null) }
    var cents by remember { mutableStateOf<Double?>(null) }
    val low = 60
    val high = 72

    LaunchedEffect(Unit) {
        var last = -1L
        var clock = 0.0
        while (true) withFrameNanos { now ->
            val dt = if (last < 0) 0.0 else (now - last) / 1e9
            last = now; clock += dt
            val sung = hub.reading.value.midi
            val before = fx.trail.lastOrNull()?.midi
            val shown = sung?.let { 
                val near = before?.let { b -> Pitch.foldNear(it, b) }
                if (near != null && near >= low - 0.5 && near <= high + 0.5) near else Pitch.foldInto(it, low)
            }
            fx.step(clock, dt, shown, emptySet())
            if (shown != null) {
                val n = shown.roundToInt()
                nearest = n; cents = (shown - n) * 100.0
            } else cents = null
            tick++
        }
    }

    val name = nearest?.let { NoteName.of(it, settings.noteNames) } ?: "…"
    val inTune = cents?.let { abs(it) <= settings.closeness.cents } == true
    val line = when {
        cents == null -> "Sing or hum any note. I'll show you which one it is."
        inTune -> "That's $name, right in tune."
        cents!! < 0 -> "$name, ${abs(cents!!).roundToInt()} cents low."
        else -> "$name, ${abs(cents!!).roundToInt()} cents high."
    }

    BoxWithConstraints(Modifier.fillMaxSize().padding(24.dp)) {
        val wide = maxWidth > 900.dp
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ScreenHeader("Free singing", Brand.Sky, onBack)
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Stage(
                    frame = {
                        StageFrame(
                            engine = null, key = Key.C_MAJOR, names = settings.noteNames, low = low, high = high,
                            voice = fx.trail.lastOrNull()?.midi, voiceInTune = inTune, sounding = emptySet(), usedKeys = null,
                        )
                    },
                    fx = fx, tick = tick, modifier = Modifier.weight(1f).fillMaxHeight().bounceIn(1),
                )
                Column(
                    Modifier.then(if (wide) Modifier.width(340.dp) else Modifier.width(260.dp)),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Card(Modifier.fillMaxWidth().bounceIn(2), gap = 12.dp) {
                        SectionHeading("You're singing", Modifier.padding(start = 0.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            NoteDisc(if (cents != null) nearest else null, name)
                            Column {
                                Text(name, style = Type.title(), color = c.head)
                                nearest?.let {
                                    val other = if (settings.noteNames == NoteNames.SOLFEGE) NoteName.letter(it) else NoteName.solfege(it)
                                    Text("Also called $other", style = Type.caption(), color = c.muted)
                                }
                            }
                        }
                        PitchMeter(cents, settings.closeness.cents, nearest?.let { noteColor(it) } ?: c.line)
                        Text(line, style = Type.strong(), minLines = 2)
                    }
                    TipCard("Try a slow slide from low to high, and watch the noodle follow you up the keys.", Modifier.bounceIn(3))
                }
            }
        }
    }
}
