package com.voicenoodle.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.voicenoodle.app.music.Song
import com.voicenoodle.app.music.SongBook
import com.voicenoodle.app.ui.components.ForwardIcon
import com.voicenoodle.app.ui.components.Tag
import com.voicenoodle.app.ui.components.bounceIn
import com.voicenoodle.app.ui.components.juicy
import com.voicenoodle.app.ui.theme.Brand
import com.voicenoodle.app.ui.theme.Type
import com.voicenoodle.app.ui.theme.colors
import com.voicenoodle.app.ui.theme.noteColor

@Composable
fun SongsScreen(onBack: () -> Unit, onPick: (Song) -> Unit) {
    val c = colors
    Column(Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        ScreenHeader("Songs", Brand.Mint, onBack)
        Text(
            "Pick a tune. The piano plays along, and every song is in C major, so Do is always C.",
            style = Type.body(), color = c.muted, modifier = Modifier.bounceIn(1),
        )
        LazyVerticalGrid(
            GridCells.Adaptive(300.dp), Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            itemsIndexed(SongBook.all) { i, song -> SongCard(song, Modifier.bounceIn(2 + i)) { onPick(song) } }
        }
    }
}

@Composable
private fun SongCard(song: Song, modifier: Modifier, onClick: () -> Unit) {
    val c = colors
    Column(
        modifier.fillMaxWidth().juicy().clip(RoundedCornerShape(24.dp)).background(c.surface)
            .clickable(role = Role.Button, onClick = onClick).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MelodyDots(song, Modifier.fillMaxWidth().height(44.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(song.title, style = Type.cardTitle(), color = c.head)
                Text(song.about, style = Type.bodySmall(), color = c.muted)
            }
            Box(Modifier.size(40.dp).clip(CircleShape).background(c.grape), contentAlignment = Alignment.Center) {
                ForwardIcon(Brand.White)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (song.id == SongBook.warmUp.id) Tag("Warm-up", Brand.Sunshine)
            Tag("${song.notes.size} notes", c.track, c.ink)
        }
    }
}

/** The first bars of the tune as coloured dots, high notes higher: a picture of its shape. */
@Composable
private fun MelodyDots(song: Song, modifier: Modifier) {
    val notes = song.notes.take(16)
    val lo = notes.minOf { it.midi }
    val hi = maxOf(notes.maxOf { it.midi }, lo + 7)
    Canvas(modifier) {
        val step = size.width / notes.size
        val r = minOf(step * 0.38f, 9.dp.toPx())
        notes.forEachIndexed { i, n ->
            val y = size.height - r - (n.midi - lo).toFloat() / (hi - lo) * (size.height - 2 * r)
            drawCircle(noteColor(n.midi), r, Offset(step * i + step / 2, y))
        }
    }
}
