package com.voicenoodle.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.voicenoodle.app.AppSettings
import com.voicenoodle.app.Look
import com.voicenoodle.app.Speed
import com.voicenoodle.app.audio.AudioHub
import com.voicenoodle.app.game.Closeness
import com.voicenoodle.app.music.NoteNames
import com.voicenoodle.app.ui.components.Card
import com.voicenoodle.app.ui.components.Pill
import com.voicenoodle.app.ui.components.SectionHeading
import com.voicenoodle.app.ui.components.Segmented
import com.voicenoodle.app.ui.components.SwitchRow
import com.voicenoodle.app.ui.components.bounceIn
import com.voicenoodle.app.ui.components.juicy
import com.voicenoodle.app.ui.theme.Brand
import com.voicenoodle.app.ui.theme.Type
import com.voicenoodle.app.ui.theme.colors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(hub: AudioHub, settings: AppSettings, onChange: (AppSettings) -> Unit, onBack: () -> Unit) {
    val c = colors
    val inputs = remember { hub.inputs() }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ScreenHeader("Settings", Brand.Lilac, onBack)

            SectionHeading("Singing", Modifier.bounceIn(1))
            Card(Modifier.fillMaxWidth().bounceIn(2)) {
                Text("How close counts", style = Type.strong())
                Text("How many cents off a note can be and still count as in tune. A cent is a hundredth of a semitone.", style = Type.caption(), color = c.muted)
                Segmented(Closeness.entries, settings.closeness, { "${it.label} ±${it.cents.toInt()}" }) { onChange(settings.copy(closeness = it)) }
                SwitchRow("Wait for me", settings.waitForMe, "The song holds each note until you sing it in tune.") {
                    onChange(settings.copy(waitForMe = !settings.waitForMe))
                }
                Text("Speed", style = Type.strong())
                Segmented(Speed.entries, settings.speed, { it.label }) { onChange(settings.copy(speed = it)) }
            }

            SectionHeading("Piano", Modifier.bounceIn(3))
            Card(Modifier.fillMaxWidth().bounceIn(4)) {
                SwitchRow("Play the tune", settings.pianoMelody, "The piano plays each note as it lands, so you can match it.") {
                    onChange(settings.copy(pianoMelody = !settings.pianoMelody))
                }
                SwitchRow("Play chords", settings.pianoChords, "Soft chords underneath keep the key in your ear.") {
                    onChange(settings.copy(pianoChords = !settings.pianoChords))
                }
            }

            SectionHeading("Look", Modifier.bounceIn(5))
            Card(Modifier.fillMaxWidth().bounceIn(6)) {
                Text("Note names", style = Type.strong())
                Segmented(NoteNames.entries, settings.noteNames, { if (it == NoteNames.SOLFEGE) "Do Re Mi" else "C D E" }) { onChange(settings.copy(noteNames = it)) }
                Text("Colors", style = Type.strong())
                Segmented(Look.entries, settings.look, { it.label }) { onChange(settings.copy(look = it)) }
            }

            SectionHeading("Microphone", Modifier.bounceIn(7))
            Card(Modifier.fillMaxWidth().bounceIn(8)) {
                MicStatus(hub)
                if (inputs.size > 1) {
                    Text("Listen through", style = Type.strong())
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        InputPill("Computer's choice", settings.input == null) { onChange(settings.copy(input = null)) }
                        inputs.forEach { name -> InputPill(name, settings.input == name) { onChange(settings.copy(input = name)) } }
                    }
                }
            }
            Text(
                "Voice Noodle uses the Note Noodle colors: every note keeps its own color everywhere.",
                style = Type.caption(), color = c.muted, modifier = Modifier.padding(start = 8.dp, bottom = 16.dp).bounceIn(9),
            )
        }
    }
}

@Composable
private fun InputPill(text: String, on: Boolean, onClick: () -> Unit) {
    val c = colors
    Row(
        Modifier.height(40.dp).juicy(squish = 0.92f).clip(Pill).background(if (on) c.grape else c.track)
            .clickable(role = Role.RadioButton, onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { Text(text, style = Type.label(), color = if (on) Brand.White else c.ink, maxLines = 1) }
}
