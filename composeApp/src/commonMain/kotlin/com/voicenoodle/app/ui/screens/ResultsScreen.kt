package com.voicenoodle.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.voicenoodle.app.game.Leaning
import com.voicenoodle.app.game.NoteTendency
import com.voicenoodle.app.game.RoundSummary
import com.voicenoodle.app.game.describeLean
import com.voicenoodle.app.music.NoteName
import com.voicenoodle.app.ui.components.Card
import com.voicenoodle.app.ui.components.NoteDisc
import com.voicenoodle.app.ui.components.PillButton
import com.voicenoodle.app.ui.components.PrimaryButton
import com.voicenoodle.app.ui.components.SectionHeading
import com.voicenoodle.app.ui.components.StarIcon
import com.voicenoodle.app.ui.components.Tag
import com.voicenoodle.app.ui.components.TipCard
import com.voicenoodle.app.ui.components.bounceIn
import com.voicenoodle.app.ui.theme.Brand
import com.voicenoodle.app.ui.theme.Type
import com.voicenoodle.app.ui.theme.colors
import com.voicenoodle.app.ui.theme.noteColor

@Composable
fun ResultsScreen(summary: RoundSummary, onAgain: () -> Unit, onDone: () -> Unit) {
    val c = colors
    BoxWithConstraints(Modifier.fillMaxSize().padding(32.dp)) {
        val wide = maxWidth > maxHeight * 1.15f
        val left: @Composable (Modifier) -> Unit = { m ->
            Column(m, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Text("${summary.title} done", style = Type.label(), color = c.muted, modifier = Modifier.bounceIn(0))
                Text(summary.headline, style = Type.display(), color = c.head, modifier = Modifier.bounceIn(1))
                Row(Modifier.bounceIn(2), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(3) { i -> PopStar(i < summary.stars, i) }
                }
                Row(Modifier.bounceIn(3), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tag("Score ${summary.score}", Brand.Sunshine)
                    Tag("${summary.spotOn}/${summary.notes} spot on", Brand.Mint)
                    if (summary.bestStreak >= 3) Tag("Best streak ${summary.bestStreak}", Brand.Sky)
                }
                TipCard(summary.tip(), Modifier.bounceIn(4))
                Row(Modifier.bounceIn(5), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryButton("Sing again", Modifier.width(200.dp), onClick = onAgain)
                    PillButton(if (summary.songId == null) "Home" else "Pick another song", height = 56.dp, onClick = onDone)
                }
            }
        }
        val right: @Composable (Modifier) -> Unit = { m ->
            Card(m.bounceIn(3), gap = 14.dp) {
                SectionHeading("Your notes", Modifier.padding(start = 0.dp))
                Text("Where each note landed, on average. Left of the line is low, right is high.", style = Type.bodySmall(), color = c.muted)
                summary.tendencies.forEachIndexed { i, t -> TendencyRow(t, summary, Modifier.bounceIn(4 + i)) }
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                left(Modifier.weight(1f).widthIn(max = 520.dp))
                right(Modifier.weight(1f).widthIn(max = 480.dp))
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(28.dp)) {
                left(Modifier.fillMaxWidth())
                right(Modifier.fillMaxWidth())
            }
        }
    }
}

/** Stars pop in one after another, bouncing past full size. */
@Composable
private fun PopStar(filled: Boolean, order: Int) {
    val v = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(350L + order * 220L)
        v.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 300f))
    }
    Box(Modifier.graphicsLayer { scaleX = v.value; scaleY = v.value; rotationZ = (1f - v.value) * -40f }) {
        StarIcon(filled, 56.dp)
    }
}

@Composable
private fun TendencyRow(t: NoteTendency, summary: RoundSummary, modifier: Modifier) {
    val c = colors
    val name = NoteName.of(t.midi, summary.settings.noteNames)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        NoteDisc(t.midi, name, 44.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(describeLean(t), style = Type.label(), color = c.ink)
                Text("${t.spotOn}/${t.sung} spot on", style = Type.caption(), color = c.muted)
            }
            // A centre line with a bar growing left (low) or right (high), up to 50 cents.
            val cents = (t.averageCents ?: 0.0).coerceIn(-50.0, 50.0)
            val grow = remember(t) { Animatable(0f) }
            LaunchedEffect(t) { kotlinx.coroutines.delay(500); grow.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 120f)) }
            Canvas(Modifier.fillMaxWidth().height(16.dp)) {
                val h = size.height
                drawRoundRect(c.track, Offset.Zero, Size(size.width, h), CornerRadius(h / 2))
                val mid = size.width / 2
                val len = (cents / 50.0).toFloat() * (size.width / 2 - h / 2) * grow.value
                if (t.averageCents != null) {
                    val color = if (t.leaning == Leaning.CENTRED) Brand.Mint else noteColor(t.midi)
                    val from = minOf(mid, mid + len); val to = maxOf(mid, mid + len)
                    drawRoundRect(color, Offset(from - h / 2, 0f), Size(to - from + h, h), CornerRadius(h / 2))
                }
                drawLine(c.ink.copy(alpha = 0.5f), Offset(mid, 2f), Offset(mid, h - 2f), 3.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}
