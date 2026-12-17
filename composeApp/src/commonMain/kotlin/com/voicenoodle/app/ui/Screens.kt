package com.voicenoodle.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.voicenoodle.app.*
import com.voicenoodle.app.game.Closeness
import com.voicenoodle.app.game.Session
import com.voicenoodle.app.music.Song
import com.voicenoodle.app.music.SongBook
import kotlin.math.abs
import kotlin.math.roundToInt

/** The whole app. [voice] stands in for the microphone in tests. */
@Composable
fun App(model: AppModel, voice: ((Session?) -> Float?)? = null) {
    LaunchedEffect(Unit) { model.loadPiano() }
    AppTheme(resolveDark(model.look)) {
        Box(Modifier.fillMaxSize().background(colors.canvas)) {
            val screen = model.screen
            key(screen) {
                when (screen) {
                    Screen.Home -> HomeScreen(model)
                    Screen.Songs -> SongsScreen(model)
                    Screen.Settings -> SettingsScreen(model)
                    Screen.FreeSinging -> PlayScreen(model, null, voice)
                    is Screen.Sing -> PlayScreen(model, screen.id, voice)
                    is Screen.Results -> ResultsScreen(model, screen.id, screen.session)
                }
            }
        }
    }
}

// ---- Home ----

@Composable
private fun HomeScreen(model: AppModel) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight * 1.15f
        val column = Modifier.widthIn(max = 560.dp)
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(if (wide) 32.dp else 24.dp), contentAlignment = Alignment.Center) {
            if (wide) Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                Hero(model, column.weight(1f)); Menu(model, column.weight(1f))
            } else Column(column, verticalArrangement = Arrangement.spacedBy(24.dp)) { Hero(model, Modifier); Menu(model, Modifier) }
        }
    }
}

@Composable
private fun Hero(model: AppModel, modifier: Modifier) {
    val c = colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(Modifier.bounceIn(0), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Logo(Modifier.size(52.dp)); Text("Voice Noodle", style = Type.heading(20, 26), color = c.head)
        }
        Column(Modifier.bounceIn(1).fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(c.surface).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Canvas(Modifier.fillMaxWidth().height(72.dp)) {
                fun dot(x: Float, y: Float, r: Float, color: Color) = drawCircle(color, r.dp.toPx(), Offset(size.width * x, size.height * y))
                dot(.13f, .5f, 30f, Brand.Sunshine); dot(.235f, .22f, 15f, Brand.Sky); dot(.38f, .68f, 8f, Brand.Coral)
                dot(.5f, .25f, 6f, Brand.Mint); dot(.72f, .72f, 15f, Brand.Coral); dot(.84f, .42f, 26f, Brand.Lilac)
            }
            ToyKeys(model.key, 88.dp) { model.tapKey(it) }
        }
        Column(Modifier.bounceIn(2), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Sing the notes", style = Type.display(), color = c.head)
            Text("Notes fall, you sing them, and your voice draws a noodle that shows how close you are.", style = Type.body(), color = c.ink)
            Text("Headphones help: without them, the microphone hears the piano too.", style = Type.body(15, 22), color = c.muted)
        }
    }
}

@Composable
private fun Menu(model: AppModel, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        MenuCard("Random notes", Brand.Coral, 1, NotesArt) { model.screen = Screen.Sing(RANDOM) }
        MenuCard("Songs", Brand.Mint, 2, TuneArt) { model.screen = Screen.Songs }
        MenuCard("Free singing", Brand.Sky, 3, MicArt) { model.screen = Screen.FreeSinging }
        MenuCard("Settings", Brand.Lilac, 4, CogArt) { model.screen = Screen.Settings }
    }
}

@Composable
private fun MenuCard(title: String, color: Color, order: Int, art: DrawScope.() -> Unit, onClick: () -> Unit) {
    Box(Modifier.bounceIn(order).fillMaxWidth().height(112.dp).press(color, 28.dp, onClick = onClick)) {
        Text(title, Modifier.align(Alignment.CenterStart).padding(start = 24.dp), style = Type.menu(), color = deepShade(color), maxLines = 1)
        Canvas(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).offset(y = 8.dp).requiredSize(104.dp)) { art() }
    }
}

// ---- Songs ----

@Composable
private fun Header(title: String, color: Color, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.bounceIn(0).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RoundButton(color, "Back", onBack, icon = BackIcon)
        Text(title, Modifier.weight(1f), style = Type.title(28, 34), color = colors.head, maxLines = 1)
        trailing()
    }
}

/** A scrolling page, [max] wide at most, centered. */
@Composable
private fun Page(max: Dp, content: @Composable ColumnScope.(wide: Boolean) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 720.dp
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = max).fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) { content(wide) }
        }
    }
}

@Composable
private fun TimeSwitch(model: AppModel, modifier: Modifier, background: Color) =
    Segmented(listOf(false, true), model.waits, { if (it) "Wait for me" else "Keep time" }, modifier, background) { model.pickWaits(it) }

@Composable
private fun SongsScreen(model: AppModel) = Page(1000.dp) { wide ->
    Header("Songs", Brand.Mint, { model.screen = Screen.Home }) { if (wide) TimeSwitch(model, Modifier.width(280.dp), colors.surface) }
    if (!wide) TimeSwitch(model, Modifier.fillMaxWidth(), colors.surface)
    Text(
        if (model.waits) "Each note waits until you sing it in tune. There's no rush." else "The song keeps its own time, and you sing along.",
        Modifier.bounceIn(1), style = Type.body(), color = colors.ink,
    )
    SongBook.all.chunked(if (wide) 2 else 1).forEachIndexed { i, row ->
        Row(Modifier.bounceIn(i + 2), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            row.forEach { SongRow(model, it, Modifier.weight(1f)) }
            if (wide && row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun SongRow(model: AppModel, song: Song, modifier: Modifier) {
    val best = remember(song) { model.best(song.id) }
    Row(
        modifier.press(colors.surface, 24.dp, squish = 0.97f) { model.screen = Screen.Sing(song.id) }.padding(20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(song.title, style = Type.cardTitle(), color = colors.head, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${song.origin} · ${if (best != null) "Best $best%" else "${song.notes.size} notes"}", style = Type.caption(), color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.size(44.dp).clip(CircleShape).background(Brand.Lilac), contentAlignment = Alignment.Center) { Canvas(Modifier.size(20.dp)) { PlayIcon(Brand.InkOnColor) } }
    }
}

// ---- Results ----

@Composable
private fun ResultsScreen(model: AppModel, id: String, session: Session) = Page(1000.dp) { wide ->
    val total = session.results.size
    val share = session.sung / total.toFloat()
    val heard = session.results.mapNotNull { it.cents }
    Header(session.chart.title, Brand.Coral, { model.screen = if (id == RANDOM) Screen.Home else Screen.Songs })
    val summary: @Composable (Modifier) -> Unit = { m ->
        Column(m, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(Modifier.bounceIn(1), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(when { share >= .9f -> "Beautifully sung"; share >= .6f -> "Nicely sung"; else -> "Good start" }, style = Type.display(44, 48), color = colors.head)
                Text(
                    if (heard.isEmpty()) "I didn't hear any singing that time. Check your microphone, then have another go."
                    else if (session.waits) "You found all $total notes, in your own time."
                    else "You sang ${session.sung} of $total notes.",
                    style = Type.body(), color = colors.ink,
                )
            }
            Card(Modifier.bounceIn(2).fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Stat("Notes sung", "${session.sung}/$total", Modifier.weight(1f))
                    Stat("Best run", "${session.bestInARow}", Modifier.weight(1f))
                    Stat("Cents off", if (heard.isEmpty()) "–" else "${heard.map { abs(it) }.average().roundToInt()}", Modifier.weight(1f))
                }
                ProgressBar(share)
            }
            Row(Modifier.bounceIn(3), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton("Sing it again", Modifier.weight(1f)) { model.screen = Screen.Sing(id) }
                PillButton(if (id == RANDOM) "Home" else "Songs", Modifier.weight(1f), height = 56.dp) { model.screen = if (id == RANDOM) Screen.Home else Screen.Songs }
            }
        }
    }
    if (wide) Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) { summary(Modifier.weight(1f)); NoteByNote(model, session, Modifier.weight(1f).bounceIn(2)) }
    else { summary(Modifier); NoteByNote(model, session, Modifier.bounceIn(4)) }
}

/** Where each note of the scale tends to sit: the part that tells you what to work on. */
@Composable
private fun NoteByNote(model: AppModel, session: Session, modifier: Modifier) {
    val c = colors; val key = model.key
    val steps = session.results.groupBy { it.note.degree.step }.toList().sortedBy { it.first }
        .map { (step, notes) -> step to notes.mapNotNull { it.cents }.takeIf { it.isNotEmpty() }?.average()?.toFloat() }
    Card(modifier.fillMaxWidth(), gap = 12.dp) {
        Text("Note by note", style = Type.cardTitle(), color = c.head)
        steps.forEach { (step, cents) ->
            val color = solidFor(key.laneMidi(step))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                    Text(key.scale.syllables[step], style = Type.cardTitle(), color = Brand.InkOnColor)
                }
                Canvas(Modifier.weight(1f).height(20.dp)) {
                    val y = size.height / 2; val bar = 10.dp.toPx(); val r = 8.dp.toPx()
                    drawRoundRect(c.track, Offset(0f, y - bar / 2), Size(size.width, bar), CornerRadius(bar / 2))
                    drawLine(c.line, Offset(size.width / 2, 2f), Offset(size.width / 2, size.height - 2f), 2.dp.toPx(), StrokeCap.Round)
                    if (cents != null) {
                        val o = Offset(r + (size.width - 2 * r) * ((cents.coerceIn(-100f, 100f) + 100f) / 200f), y)
                        drawLine(color, Offset(size.width / 2, y), o, bar, StrokeCap.Round); drawCircle(color, r, o)
                    }
                }
                Text(cents?.let(::centsWords) ?: "Not heard", Modifier.width(108.dp), style = Type.label(), color = c.ink, textAlign = TextAlign.End, maxLines = 1)
            }
        }
        val furthest = steps.filter { it.second != null }.maxByOrNull { abs(it.second!!) }
        if (furthest != null) Text(
            if (abs(furthest.second!!) < 15f) "Every note sits close to home. Lovely singing."
            else "${key.scale.syllables[furthest.first]} tends to sit ${if (furthest.second!! < 0) "low" else "high"}. Play it on the keys, hum it, then sing it.",
            style = Type.body(14, 20), color = c.muted,
        )
    }
}

// ---- Settings ----

@Composable
private fun SettingsScreen(model: AppModel) = Page(560.dp) {
    val c = colors
    Header("Settings", Brand.Lilac, { model.screen = Screen.Home })
    Card(Modifier.bounceIn(1).fillMaxWidth(), gap = 20.dp) {
        Choice("How close counts", "Relaxed forgives ${Closeness.RELAXED.cents.toInt()} cents either way, Steady ${Closeness.STEADY.cents.toInt()} and Precise ${Closeness.PRECISE.cents.toInt()}.") {
            Segmented(Closeness.entries, model.closeness, { it.label }, Modifier.fillMaxWidth()) { model.pick(it) }
        }
        Choice("When a note arrives", "Wait for me holds each note until you sing it in tune.") { TimeSwitch(model, Modifier.fillMaxWidth(), c.track) }
        Choice("Piano", "Turn it down if the microphone keeps hearing it.") {
            Segmented(PianoLevel.entries, model.pianoLevel, { it.label }, Modifier.fillMaxWidth()) { model.pick(it) }
        }
    }
    Card(Modifier.bounceIn(2).fillMaxWidth(), gap = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Microphone delay", style = Type.strong(), color = c.ink)
                Text("If you sing on time but notes are missed, raise it. Bluetooth often needs 200 or more.", style = Type.caption(), color = c.muted)
            }
            RoundButton(c.track, "Less delay", { model.pickMicDelay(model.micDelay - 20) }, 44.dp) { drawLine(it, Offset(size.width * .25f, size.height / 2), Offset(size.width * .75f, size.height / 2), size.width * .12f, StrokeCap.Round) }
            Text("${model.micDelay} ms", Modifier.width(64.dp), style = Type.label(), color = c.ink, textAlign = TextAlign.Center)
            RoundButton(c.track, "More delay", { model.pickMicDelay(model.micDelay + 20) }, 44.dp) {
                drawLine(it, Offset(size.width * .25f, size.height / 2), Offset(size.width * .75f, size.height / 2), size.width * .12f, StrokeCap.Round)
                drawLine(it, Offset(size.width / 2, size.height * .25f), Offset(size.width / 2, size.height * .75f), size.width * .12f, StrokeCap.Round)
            }
        }
        Choice("Look", null) { Segmented(Look.entries, model.look, { it.label }, Modifier.fillMaxWidth()) { model.pick(it) } }
    }
    Text(
        "Your voice stays on this device. Nothing is recorded or sent.\nPiano: Salamander Grand by Alexander Holm, CC BY 3.0, trimmed and converted. Fonts: Baloo 2 and Poppins, OFL.",
        Modifier.bounceIn(3).padding(horizontal = 8.dp), style = Type.caption(), color = c.muted,
    )
}

@Composable
private fun Choice(title: String, helper: String?, control: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(title, style = Type.strong(), color = colors.ink)
            if (helper != null) Text(helper, style = Type.caption(), color = colors.muted)
        }
        control()
    }
}
