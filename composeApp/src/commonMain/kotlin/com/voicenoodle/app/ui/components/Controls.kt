package com.voicenoodle.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.voicenoodle.app.ui.theme.Brand
import com.voicenoodle.app.ui.theme.Type
import com.voicenoodle.app.ui.theme.colors

val Pill = RoundedCornerShape(999.dp)

/** A flat rounded card on surface: no border, no shadow. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(20.dp),
    radius: Dp = 24.dp,
    background: Color = colors.surface,
    gap: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(radius)).background(background).padding(padding),
        verticalArrangement = Arrangement.spacedBy(gap),
        content = content,
    )
}

@Composable
fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(text, style = Type.label(), color = colors.muted, modifier = modifier.padding(start = 8.dp))
}

/** The glyph colour a round button picked for its background. */
val LocalGlyph = staticCompositionLocalOf { Brand.White }

fun glyphOn(bg: Color): Color = when (bg) {
    Brand.Sunshine, Brand.Pink -> Brand.Grape
    else -> Brand.White
}

/** Round colored button holding an icon, for back, close and pause. */
@Composable
fun RoundIconButton(background: Color, description: String, size: Dp = 48.dp, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(
        Modifier.size(size).juicy(squish = 0.88f).clip(CircleShape).background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalGlyph provides glyphOn(background)) { icon() }
    }
}

/** The one grape action on a view. */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, height: Dp = 56.dp, onClick: () -> Unit) {
    PillButton(text, modifier, height, background = colors.grape, foreground = Brand.White, onClick = onClick)
}

@Composable
fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    background: Color = colors.surface,
    foreground: Color = colors.ink,
    leading: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier.height(height).juicy().clip(Pill).background(background)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) leading()
        Text(text, style = Type.strong(), color = foreground, textAlign = TextAlign.Center, maxLines = 1)
    }
}

/** A pill switch (56×32, white knob) that springs across. */
@Composable
fun PillSwitch(checked: Boolean, label: String, onToggle: () -> Unit) {
    val c = colors
    val at by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "knob")
    val track by animateColorAsState(if (checked) c.grape else c.switchOff, tween(180), label = "track")
    Box(
        Modifier.width(56.dp).height(32.dp).juicy(squish = 0.9f).clip(Pill).background(track)
            .clickable(role = Role.Switch, onClick = onToggle)
            .semantics { contentDescription = label }
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.graphicsLayer { translationX = at * 24.dp.toPx() }.size(24.dp).clip(CircleShape).background(Brand.White))
    }
}

@Composable
fun SwitchRow(title: String, checked: Boolean, helper: String? = null, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.strong())
            if (helper != null) Text(helper, style = Type.caption(), color = colors.muted)
        }
        PillSwitch(checked, title, onToggle)
    }
}

/** A track with one grape pill for the choice. */
@Composable
fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, modifier: Modifier = Modifier, onPick: (T) -> Unit) {
    val c = colors
    Row(modifier.clip(Pill).background(c.track).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { o ->
            val on = o == selected
            val fill by animateColorAsState(if (on) c.grape else c.grape.copy(alpha = 0f), tween(180), label = "segment")
            Box(
                Modifier.weight(1f).height(40.dp).juicy(squish = 0.92f).clip(Pill).background(fill)
                    .clickable(role = Role.RadioButton) { onPick(o) }.padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label(o), style = Type.label(), color = if (on) Brand.White else c.ink, maxLines = 1) }
        }
    }
}

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier, height: Dp = 10.dp, color: Color = Brand.Sunshine) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), spring(dampingRatio = 0.8f, stiffness = 200f), label = "progress")
    Box(modifier.height(height).clip(Pill).background(colors.track)) {
        Box(Modifier.fillMaxWidth(f).height(height).clip(Pill).background(color))
    }
}

@Composable
fun Tag(text: String, background: Color, foreground: Color = Brand.InkOnColor) {
    Box(Modifier.height(28.dp).clip(Pill).background(background).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
        Text(text, style = Type.label(12, 16).copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = foreground)
    }
}

/** A sunshine tip card: a kind word on what to try. */
@Composable
fun TipCard(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(20.dp)).background(Brand.Sunshine).padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(Brand.White), contentAlignment = Alignment.Center) {
            Text("!", style = Type.heading(18, 20), color = Brand.Grape)
        }
        Text(text, style = Type.body(15, 22), color = Brand.InkOnColor)
    }
}

// Icons: single ink, round ends, thick strokes.

@Composable
fun BackIcon(color: Color = LocalGlyph.current, size: Dp = 22.dp) = Canvas(Modifier.size(size)) {
    val s = this.size.width
    val p = Path().apply { moveTo(s * 0.62f, s * 0.25f); lineTo(s * 0.38f, s * 0.5f); lineTo(s * 0.62f, s * 0.75f) }
    drawPath(p, color, style = Stroke(width = s * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
fun ForwardIcon(color: Color, size: Dp = 18.dp) = Canvas(Modifier.size(size)) {
    val s = this.size.width
    val p = Path().apply { moveTo(s * 0.38f, s * 0.25f); lineTo(s * 0.62f, s * 0.5f); lineTo(s * 0.38f, s * 0.75f) }
    drawPath(p, color, style = Stroke(width = s * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
fun PauseIcon(color: Color = LocalGlyph.current, size: Dp = 20.dp) = Canvas(Modifier.size(size)) {
    val s = this.size.width
    drawLine(color, Offset(s * 0.34f, s * 0.24f), Offset(s * 0.34f, s * 0.76f), s * 0.16f, StrokeCap.Round)
    drawLine(color, Offset(s * 0.66f, s * 0.24f), Offset(s * 0.66f, s * 0.76f), s * 0.16f, StrokeCap.Round)
}

@Composable
fun PlayIcon(color: Color = LocalGlyph.current, size: Dp = 22.dp) = Canvas(Modifier.size(size)) {
    val s = this.size.width
    val p = Path().apply { moveTo(s * 0.33f, s * 0.2f); lineTo(s * 0.82f, s * 0.5f); lineTo(s * 0.33f, s * 0.8f); close() }
    drawPath(p, color, style = Stroke(s * 0.08f, join = StrokeJoin.Round))
    drawPath(p, color)
}

@Composable
fun CheckIcon(color: Color, size: Dp = 18.dp) = Canvas(Modifier.size(size)) {
    val s = this.size.width
    val p = Path().apply { moveTo(s * 0.2f, s * 0.52f); lineTo(s * 0.4f, s * 0.72f); lineTo(s * 0.8f, s * 0.3f) }
    drawPath(p, color, style = Stroke(width = s * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

@Composable
fun StarIcon(filled: Boolean, size: Dp = 40.dp) = Canvas(Modifier.size(size)) {
    val s = this.size.width
    val p = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) s * 0.48f else s * 0.22f
        val a = -kotlin.math.PI / 2 + i * kotlin.math.PI / 5
        val x = s / 2 + (r * kotlin.math.cos(a)).toFloat()
        val y = s * 0.53f + (r * kotlin.math.sin(a)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    val c = if (filled) Brand.Sunshine else Color(0x335B4BDB)
    drawPath(p, c, style = Stroke(s * 0.12f, join = StrokeJoin.Round))
    drawPath(p, c)
    if (filled) drawCircle(Brand.White.copy(alpha = 0.7f), s * 0.05f, Offset(s * 0.4f, s * 0.38f))
}

@Composable
fun MicIcon(color: Color, size: Dp = 22.dp) = Canvas(Modifier.size(size)) {
    val s = this.size.width
    val w = s * 0.11f
    drawRoundRect(color, Offset(s * 0.36f, s * 0.1f), Size(s * 0.28f, s * 0.48f), androidx.compose.ui.geometry.CornerRadius(s * 0.14f))
    drawArc(color, 0f, 180f, false, Offset(s * 0.22f, s * 0.26f), Size(s * 0.56f, s * 0.48f), style = Stroke(w, cap = StrokeCap.Round))
    drawLine(color, Offset(s * 0.5f, s * 0.74f), Offset(s * 0.5f, s * 0.88f), w, StrokeCap.Round)
}
