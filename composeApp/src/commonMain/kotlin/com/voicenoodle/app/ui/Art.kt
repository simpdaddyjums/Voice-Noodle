package com.voicenoodle.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Two see-through colors laid over each other. */
fun lens(a: Color, b: Color) = Color(a.red * b.red, a.green * b.green, a.blue * b.blue)

private val LOGO_OVERLAP = Color(0xFF494BB9)

private inline fun DrawScope.in100(crossinline draw: DrawScope.() -> Unit) = scale(size.minDimension / 100f, size.minDimension / 100f, Offset.Zero) { draw() }

/** The mark: a pink noodle of sound coming out of a sky voice. Keep in step with tools/make_icons.py. */
@Composable
fun Logo(modifier: Modifier, tile: Color = colors.surface) = Canvas(modifier) {
    in100 {
        drawRoundRect(tile, Offset.Zero, Size(100f, 100f), CornerRadius(22.4f))
        val noodle = Path().apply { moveTo(36f, 40f); cubicTo(54f, 24f, 60f, 44f, 54f, 56f); cubicTo(47f, 70f, 62f, 82f, 81f, 66f) }
        val stroke = Stroke(14f, cap = StrokeCap.Round)
        drawCircle(Brand.Sky, 21f, Offset(36f, 40f))
        drawPath(noodle, Brand.Pink, style = stroke)
        clipPath(Path().apply { addOval(Rect(Offset(36f, 40f), 21f)) }) { drawPath(noodle, LOGO_OVERLAP, style = stroke) }
    }
}

// ---- Menu pictures: glossy toys, tilted, with an arc and a dot of shine ----

private fun DrawScope.shine(center: Offset, r: Float) {
    drawArc(Brand.White.copy(alpha = .85f), 190f, 60f, false, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r), style = Stroke(5f, cap = StrokeCap.Round))
}

/** Three falling notes. */
val NotesArt: DrawScope.() -> Unit = {
    in100 {
        rotate(10f, Offset(50f, 50f)) {
            listOf(Triple(6f, 34f, Brand.Coral), Triple(37f, 8f, Brand.Sky), Triple(68f, 46f, Brand.Mint)).forEach { (x, y, c) ->
                drawRoundRect(c, Offset(x, y), Size(26f, 52f), CornerRadius(13f))
                drawLine(Brand.White.copy(alpha = .85f), Offset(x + 8f, y + 14f), Offset(x + 8f, y + 26f), 5f, StrokeCap.Round)
            }
        }
    }
}

/** A pair of eighth notes. */
val TuneArt: DrawScope.() -> Unit = {
    in100 {
        rotate(-10f, Offset(50f, 50f)) {
            drawLine(Brand.Grape, Offset(38f, 78f), Offset(38f, 22f), 9f, StrokeCap.Round)
            drawLine(Brand.Grape, Offset(84f, 72f), Offset(84f, 16f), 9f, StrokeCap.Round)
            drawPath(Path().apply { moveTo(34f, 18f); lineTo(88f, 11f); lineTo(88f, 29f); lineTo(34f, 36f); close() }, Brand.Grape)
            drawCircle(Brand.Sunshine, 17f, Offset(25f, 78f)); drawCircle(Brand.Sunshine, 17f, Offset(71f, 72f))
            shine(Offset(25f, 78f), 10f); shine(Offset(71f, 72f), 10f)
        }
    }
}

val MicArt: DrawScope.() -> Unit = {
    in100 {
        rotate(-28f, Offset(50f, 50f)) {
            drawRoundRect(Brand.Grape, Offset(37f, 44f), Size(26f, 58f), CornerRadius(13f))
            drawCircle(Brand.Pink, 29f, Offset(50f, 32f))
            drawRoundRect(Brand.Sunshine, Offset(30f, 50f), Size(40f, 12f), CornerRadius(6f))
            shine(Offset(50f, 32f), 19f)
        }
    }
}

val CogArt: DrawScope.() -> Unit = {
    in100 {
        for (k in 0 until 8) {
            val a = (k * PI / 4 + .2).toFloat()
            drawLine(Brand.Raspberry, Offset(50f, 50f), Offset(50f + 38f * cos(a), 50f + 38f * sin(a)), 20f, StrokeCap.Round)
        }
        drawCircle(Brand.Raspberry, 33f, Offset(50f, 50f)); drawCircle(Brand.RaspberryLight, 14f, Offset(50f, 50f)); shine(Offset(50f, 50f), 24f)
    }
}
