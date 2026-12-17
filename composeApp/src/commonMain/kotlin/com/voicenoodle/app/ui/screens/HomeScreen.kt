package com.voicenoodle.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.voicenoodle.app.audio.AudioHub
import com.voicenoodle.app.ui.components.Card
import com.voicenoodle.app.ui.components.MicIcon
import com.voicenoodle.app.ui.components.Pill
import com.voicenoodle.app.ui.components.Toy
import com.voicenoodle.app.ui.components.ToyPicture
import com.voicenoodle.app.ui.components.VoiceNoodleLogo
import com.voicenoodle.app.ui.components.bob
import com.voicenoodle.app.ui.components.bounceIn
import com.voicenoodle.app.ui.components.juicy
import com.voicenoodle.app.ui.theme.Brand
import com.voicenoodle.app.ui.theme.Type
import com.voicenoodle.app.ui.theme.colors
import com.voicenoodle.app.ui.theme.deepShade

@Composable
fun HomeScreen(hub: AudioHub, onRandom: () -> Unit, onSongs: () -> Unit, onFree: () -> Unit, onSettings: () -> Unit) {
    val c = colors
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight * 1.15f
        val intro: @Composable (Modifier) -> Unit = { m ->
            Column(m, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    VoiceNoodleLogo(56.dp, Modifier.bob(3.dp, 2400), tile = c.surface)
                    Text("Voice Noodle", style = Type.heading(20, 26), color = c.head)
                }
                Text("Sing the notes", style = Type.display(), color = c.head, modifier = Modifier.bounceIn(1))
                Text(
                    "Notes fall toward the piano. Sing each one as it lands, and your voice draws a noodle that bends as your pitch moves.",
                    style = Type.body(), color = c.ink, modifier = Modifier.bounceIn(2),
                )
                Text(
                    "High voice or low voice, any octave counts. Take your time: there's nothing here you can break.",
                    style = Type.bodyMedium(), color = c.muted, modifier = Modifier.bounceIn(3),
                )
                MicStatus(hub, Modifier.bounceIn(4))
            }
        }
        val menu: @Composable (Modifier) -> Unit = { m ->
            Column(m, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                MenuCard("Random notes", Brand.Coral, Toy.NOTES, Modifier.bounceIn(2), onRandom)
                MenuCard("Songs", Brand.Mint, Toy.SONG, Modifier.bounceIn(3), onSongs)
                MenuCard("Free singing", Brand.Sky, Toy.MIC, Modifier.bounceIn(4), onFree)
                MenuCard("Settings", Brand.Lilac, Toy.COG, Modifier.bounceIn(5), onSettings)
            }
        }
        if (wide) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(56.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                intro(Modifier.weight(1f).widthIn(max = 520.dp))
                menu(Modifier.weight(1f).widthIn(max = 460.dp))
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp), horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                intro(Modifier.widthIn(max = 560.dp).fillMaxWidth())
                menu(Modifier.widthIn(max = 560.dp).fillMaxWidth())
            }
        }
    }
}

/** A big candy card for a part of the app, with a glossy toy running off its edge. */
@Composable
fun MenuCard(title: String, color: Color, toy: Toy, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val h = 96.dp
    Box(
        modifier.fillMaxWidth().height(h).juicy().clip(RoundedCornerShape(32.dp)).background(color)
            .clickable(role = Role.Button, onClick = onClick).padding(start = 28.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(title, style = Type.menu(), color = deepShade(color))
        ToyPicture(toy, h * 1.2f, Modifier.align(Alignment.CenterEnd).offset(x = 10.dp))
    }
}

/** Shows whether the microphone hears anything, so problems show up before a round starts. */
@Composable
fun MicStatus(hub: AudioHub, modifier: Modifier = Modifier) {
    val c = colors
    val reading by hub.reading.collectAsState()
    val problem by hub.micProblem.collectAsState()
    if (problem != null) {
        Card(modifier, background = Brand.Coral.copy(alpha = 0.25f), padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            Text("Not quite: I can't hear you yet", style = Type.cardTitle(), color = c.head)
            Text(problem!!, style = Type.bodySmall(), color = c.ink)
        }
        return
    }
    val hearing = reading.midi != null
    Row(
        modifier.clip(Pill).background(c.surface).padding(start = 8.dp, end = 18.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(if (hearing) Brand.Mint else c.track), contentAlignment = Alignment.Center) {
            MicIcon(if (hearing) Brand.InkOnColor else c.muted, 18.dp)
        }
        // A little level bar that dances with your voice.
        Box(Modifier.size(width = 60.dp, height = 8.dp).clip(Pill).background(c.track)) {
            Box(Modifier.fillMaxWidth(reading.level.coerceIn(0.02f, 1f)).height(8.dp).clip(Pill).background(if (hearing) Brand.Mint else c.line))
        }
        Text(if (hearing) "I can hear you" else "Hum a note to check your microphone", style = Type.label(), color = c.ink)
    }
}
