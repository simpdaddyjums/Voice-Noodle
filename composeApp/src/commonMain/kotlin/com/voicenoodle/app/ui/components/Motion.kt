package com.voicenoodle.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Gap between one piece landing and the next, so a screen settles top to bottom. */
const val BOUNCE_STAGGER_MS = 45L

/** Arriving: rises 28 and grows from 96%, springing in with a little weight (0.58, 380). */
@Composable
fun Modifier.bounceIn(order: Int = 0, distance: Dp = 28.dp): Modifier {
    val v = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        delay(BOUNCE_STAGGER_MS * order)
        v.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 380f))
    }
    return graphicsLayer {
        val t = v.value
        translationY = t * distance.toPx()
        alpha = (1f - t * 1.4f).coerceIn(0f, 1f)
        val s = 1f - 0.04f * t
        scaleX = s; scaleY = s
    }
}

/** A pop-up: grows from 72% and rises 60 with a wobble (0.45, 320). */
@Composable
fun Modifier.popIn(): Modifier {
    val v = remember { Animatable(1f) }
    LaunchedEffect(Unit) { v.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 320f)) }
    return graphicsLayer {
        val t = v.value
        val s = 1f - 0.28f * t
        scaleX = s; scaleY = s
        translationY = t * 60.dp.toPx()
        alpha = (1f - t * 2f).coerceIn(0f, 1f)
    }
}

@Composable
fun Modifier.fadeIn(): Modifier {
    val v = remember { Animatable(0f) }
    LaunchedEffect(Unit) { v.animateTo(1f, tween(220)) }
    return graphicsLayer { alpha = v.value }
}

/**
 * Press: squishes to [squish] and fades to 85%, then pops back past full size (damping 0.35).
 * Piano keys pass fade = false and squish 0.96.
 */
@Composable
fun Modifier.juicy(squish: Float = 0.93f, fade: Boolean = true): Modifier {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) squish else 1f,
        animationSpec = if (pressed) spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessHigh)
        else spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow),
        label = "squish",
    )
    val dim by animateFloatAsState(if (pressed && fade) 0.85f else 1f, label = "dim")
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale; alpha = dim }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressed = true
                try {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        if (e.changes.all { !it.pressed }) break
                    }
                } finally {
                    pressed = false
                }
            }
        }
}

/** A gentle, endless bob, for things that should feel alive while they wait. */
@Composable
fun Modifier.bob(amount: Dp = 4.dp, periodMs: Int = 1600): Modifier {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "bob")
    val v by t.animateFloat(
        -1f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(
            tween(periodMs / 2, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "bobValue",
    )
    return graphicsLayer { translationY = v * amount.toPx() }
}
