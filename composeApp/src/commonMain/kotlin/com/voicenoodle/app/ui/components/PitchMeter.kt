package com.voicenoodle.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.voicenoodle.app.ui.theme.Brand
import com.voicenoodle.app.ui.theme.Type
import com.voicenoodle.app.ui.theme.colors
import com.voicenoodle.app.ui.theme.noteColor
import com.voicenoodle.app.ui.theme.onNote

/** The cents shown either side of the centre of the meter. */
private const val RANGE = 60.0

/**
 * The pitch meter: a track from low to high with a mint "in tune" zone in the middle and a bead
 * for your voice that springs to where you are. Any octave counts, so the bead only shows cents.
 */
@Composable
fun PitchMeter(cents: Double?, tolerance: Double, beadColor: Color, modifier: Modifier = Modifier) {
    val c = colors
    val target = ((cents ?: 0.0).coerceIn(-RANGE, RANGE) / RANGE).toFloat()
    val pos by animateFloatAsState(target, spring(dampingRatio = 0.5f, stiffness = 420f), label = "bead")
    val alpha by animateFloatAsState(if (cents == null) 0.3f else 1f, label = "beadAlpha")
    val inTune = cents != null && kotlin.math.abs(cents) <= tolerance
    val bead by animateColorAsState(if (cents == null) c.line else beadColor, label = "beadColor")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(44.dp)) {
            val h = size.height
            val trackH = 22.dp.toPx()
            val y = (h - trackH) / 2
            drawRoundRect(c.track, Offset(0f, y), Size(size.width, trackH), CornerRadius(trackH / 2))
            val zone = (tolerance / RANGE).toFloat() * size.width / 2
            drawRoundRect(
                Brand.Mint.copy(alpha = if (inTune) 0.9f else 0.45f), Offset(size.width / 2 - zone, y),
                Size(zone * 2, trackH), CornerRadius(trackH / 2),
            )
            drawLine(c.ink.copy(alpha = 0.35f), Offset(size.width / 2, y + 5.dp.toPx()), Offset(size.width / 2, y + trackH - 5.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
            val r = 16.dp.toPx() * (if (inTune) 1.1f else 1f)
            val x = size.width / 2 + pos * (size.width / 2 - r)
            drawCircle(Brand.White.copy(alpha = alpha), r + 4.dp.toPx(), Offset(x, h / 2))
            drawCircle(bead.copy(alpha = alpha), r, Offset(x, h / 2))
            drawCircle(Brand.White.copy(alpha = alpha), r * 0.25f, Offset(x - r * 0.4f, h / 2 - r * 0.4f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Low", style = Type.caption(), color = c.muted)
            Text("In tune", style = Type.caption(), color = c.muted)
            Text("High", style = Type.caption(), color = c.muted)
        }
    }
}

/** A big candy disc with a note's name, for the note to sing. It bounces each time the note changes. */
@Composable
fun NoteDisc(midi: Int?, name: String, size: androidx.compose.ui.unit.Dp = 72.dp) {
    val c = colors
    Box(
        Modifier.size(size).let { if (midi != null) it.bounceInKeyed(midi) else it }.clip(CircleShape)
            .background(if (midi != null) noteColor(midi) else c.track),
        contentAlignment = Alignment.Center,
    ) {
        Text(name, style = Type.heading((size.value * 0.36f).toInt(), (size.value * 0.42f).toInt()), color = if (midi != null) onNote(midi) else c.muted, maxLines = 1)
    }
}

@Composable
private fun Modifier.bounceInKeyed(key: Any): Modifier {
    val v = androidx.compose.runtime.remember(key) { androidx.compose.animation.core.Animatable(0.6f) }
    androidx.compose.runtime.LaunchedEffect(key) { v.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 420f)) }
    return graphicsLayer { scaleX = v.value; scaleY = v.value }
}
