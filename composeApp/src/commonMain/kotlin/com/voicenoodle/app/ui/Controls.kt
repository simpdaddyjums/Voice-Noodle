package com.voicenoodle.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Parts rise 28dp and grow from 96%, 45ms apart, top to bottom. */
@Composable
fun Modifier.bounceIn(order: Int = 0): Modifier {
    val v = remember { Animatable(1f) }
    LaunchedEffect(Unit) { delay(45L * order); v.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 380f)) }
    return graphicsLayer {
        val t = v.value
        translationY = t * 28.dp.toPx(); alpha = (1f - t * 1.4f).coerceIn(0f, 1f)
        scaleX = 1f - 0.04f * t; scaleY = scaleX
    }
}

/** Anything you can press: it squishes and springs back, and wears the focus ring for keyboard users. */
@Composable
fun Modifier.press(background: Color, radius: Dp, squish: Float = 0.93f, fade: Boolean = true, role: Role = Role.Button, enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val s by animateFloatAsState(if (pressed) squish else 1f, spring(dampingRatio = 0.35f, stiffness = 600f), label = "press")
    val ring = colors.focus
    val shape = RoundedCornerShape(radius)
    return graphicsLayer { scaleX = s; scaleY = s; if (fade && pressed) alpha = 0.85f }
        .drawBehind {
            if (focused) {
                val out = 3.5.dp.toPx(); val r = minOf(radius.toPx(), size.minDimension / 2) + out
                drawRoundRect(ring, Offset(-out, -out), Size(size.width + 2 * out, size.height + 2 * out), CornerRadius(r), style = Stroke(3.dp.toPx()))
            }
        }
        .clip(shape).background(background).pointerHoverIcon(PointerIcon.Hand)
        .clickable(source, indication = null, enabled = enabled, role = role, onClick = onClick)
}

private val PILL = 999.dp

@Composable
fun Card(modifier: Modifier = Modifier, background: Color = colors.surface, padding: Dp = 20.dp, gap: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.clip(RoundedCornerShape(24.dp)).background(background).padding(padding), verticalArrangement = Arrangement.spacedBy(gap), content = content)
}

@Composable
fun RoundButton(background: Color, description: String, onClick: () -> Unit, size: Dp = 48.dp, icon: DrawScope.(Color) -> Unit) {
    val ink = if (background == colors.surface || background == colors.track) colors.ink else Brand.InkOnColor
    Box(Modifier.size(size).press(background, PILL, squish = 0.88f, onClick = onClick).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(22.dp)) { icon(ink) }
    }
}

/** The one grape button of a screen. */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, height: Dp = 56.dp, onClick: () -> Unit) =
    PillButton(text, modifier, height, colors.grape, Brand.White, onClick)

@Composable
fun PillButton(text: String, modifier: Modifier = Modifier, height: Dp = 48.dp, background: Color = colors.surface, foreground: Color = colors.ink, onClick: () -> Unit) {
    Box(modifier.height(height).press(background, PILL, onClick = onClick).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
        Text(text, style = Type.strong(), color = foreground, maxLines = 1)
    }
}

@Composable
fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, modifier: Modifier = Modifier, background: Color = colors.track, onPick: (T) -> Unit) {
    val c = colors
    Row(modifier.clip(CircleShape).background(background).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        options.forEach { o ->
            val on = o == selected
            val fill by animateColorAsState(if (on) c.grape else c.grape.copy(alpha = 0f), tween(180), label = "segment")
            Box(Modifier.weight(1f).height(40.dp).press(fill, PILL, squish = 0.95f, role = Role.RadioButton) { onPick(o) }.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                Text(label(o), style = Type.label(), color = if (on) Brand.White else c.ink, maxLines = 1)
            }
        }
    }
}

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier, track: Color = colors.track) {
    Box(modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(Brand.Sunshine))
    }
}

@Composable
fun Tag(text: String, background: Color) {
    Box(Modifier.height(28.dp).clip(CircleShape).background(background).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
        Text(text, style = Type.bold(size = 12, line = 16), color = Brand.InkOnColor, maxLines = 1)
    }
}

// ---- Icons: one ink, round ends, thick strokes ----

private fun DrawScope.ink(color: Color, width: Float = 0.12f, build: Path.(Float) -> Unit) =
    drawPath(Path().apply { build(size.width) }, color, style = Stroke(size.width * width, cap = StrokeCap.Round, join = StrokeJoin.Round))

val BackIcon: DrawScope.(Color) -> Unit = { c -> ink(c) { s -> moveTo(s * .62f, s * .25f); lineTo(s * .38f, s * .5f); lineTo(s * .62f, s * .75f) } }
val CloseIcon: DrawScope.(Color) -> Unit = { c -> ink(c) { s -> moveTo(s * .25f, s * .25f); lineTo(s * .75f, s * .75f); moveTo(s * .75f, s * .25f); lineTo(s * .25f, s * .75f) } }
val PauseIcon: DrawScope.(Color) -> Unit = { c -> ink(c, .14f) { s -> moveTo(s * .34f, s * .24f); lineTo(s * .34f, s * .76f); moveTo(s * .66f, s * .24f); lineTo(s * .66f, s * .76f) } }
val PlayIcon: DrawScope.(Color) -> Unit = { c ->
    val s = size.width
    drawPath(Path().apply { moveTo(s * .33f, s * .2f); lineTo(s * .85f, s * .5f); lineTo(s * .33f, s * .8f); close() }, c)
}
