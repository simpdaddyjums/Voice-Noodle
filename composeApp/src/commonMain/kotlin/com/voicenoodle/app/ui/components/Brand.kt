package com.voicenoodle.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import com.voicenoodle.app.ui.theme.Brand

/**
 * The Voice Noodle mark: a sky noodle (your voice) bending up through three note discs, do mi sol,
 * on a round tile. Where the noodle crosses a disc the two make a third colour, as in Note Noodle.
 */
fun DrawScope.drawVoiceNoodleLogo(box: Size, topLeft: Offset = Offset.Zero, tile: Color = Brand.White) {
    translate(topLeft.x, topLeft.y) {
        val s = box.minDimension
        drawRoundRect(tile, Offset.Zero, Size(s, s), CornerRadius(s * 0.28f))
        val discs = listOf(
            Triple(Offset(s * 0.27f, s * 0.68f), Brand.Coral, Color(0xFF8A5BC8)),
            Triple(Offset(s * 0.5f, s * 0.5f), Brand.Mint, Color(0xFF1FA8A2)),
            Triple(Offset(s * 0.73f, s * 0.32f), Brand.Lilac, Color(0xFF494BB9)),
        )
        val r = s * 0.13f
        discs.forEach { (c, col, _) -> drawCircle(col, r, c) }
        val noodle = Path().apply {
            moveTo(s * 0.14f, s * 0.8f)
            cubicTo(s * 0.3f, s * 0.86f, s * 0.3f, s * 0.5f, s * 0.48f, s * 0.54f)
            cubicTo(s * 0.66f, s * 0.58f, s * 0.6f, s * 0.24f, s * 0.86f, s * 0.2f)
        }
        val w = s * 0.1f
        drawPath(noodle, Brand.Sky, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // The lens: the noodle drawn again, clipped to each disc, in the mix of the two.
        discs.forEach { (c, _, lens) ->
            clipPath(Path().apply { addOval(Rect(c, r)) }) {
                drawPath(noodle, lens, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        // A dot of shine on each disc.
        discs.forEach { (c, _, _) -> drawCircle(Brand.White, r * 0.22f, c + Offset(-r * 0.42f, -r * 0.45f)) }
    }
}

@Composable
fun VoiceNoodleLogo(size: Dp, modifier: Modifier = Modifier, tile: Color = Brand.White) {
    Canvas(modifier.size(size)) { drawVoiceNoodleLogo(this.size, tile = tile) }
}

/** The logo as a window and dock icon. */
class LogoPainter : Painter() {
    override val intrinsicSize: Size = Size(256f, 256f)
    override fun DrawScope.onDraw() = drawVoiceNoodleLogo(size)
}

/** A glossy toy ball: candy disc, white arc of shine and a dot. */
fun DrawScope.toyBall(center: Offset, r: Float, color: Color) {
    drawCircle(color, r, center)
    drawArc(
        Brand.White.copy(alpha = 0.35f), 200f, 60f, false,
        center - Offset(r * 0.75f, r * 0.75f), Size(r * 1.5f, r * 1.5f),
        style = Stroke(r * 0.16f, cap = StrokeCap.Round),
    )
    drawCircle(Brand.White, r * 0.13f, center + Offset(-r * 0.5f, -r * 0.55f))
}

enum class Toy { NOTES, SONG, MIC, COG }

/** The menu pictures: glossy toys in two or three candy colours, tilted about 10 degrees. */
@Composable
fun ToyPicture(toy: Toy, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val s = this.size.width
        when (toy) {
            Toy.NOTES -> rotate(10f) {
                // Three bouncing note balls, rising: do re mi.
                toyBall(Offset(s * 0.22f, s * 0.72f), s * 0.17f, Brand.Sunshine)
                toyBall(Offset(s * 0.5f, s * 0.52f), s * 0.19f, Brand.Mint)
                toyBall(Offset(s * 0.8f, s * 0.3f), s * 0.21f, Brand.Sky)
            }
            Toy.SONG -> rotate(-10f) {
                toyBall(Offset(s * 0.5f, s * 0.53f), s * 0.37f, Brand.Grape)
                val note = Path().apply {
                    moveTo(s * 0.54f, s * 0.67f); lineTo(s * 0.54f, s * 0.29f)
                    cubicTo(s * 0.68f, s * 0.31f, s * 0.77f, s * 0.41f, s * 0.71f, s * 0.57f)
                    cubicTo(s * 0.68f, s * 0.51f, s * 0.63f, s * 0.5f, s * 0.54f, s * 0.5f)
                }
                drawPath(note, Brand.Sunshine, style = Stroke(s * 0.075f, join = StrokeJoin.Round))
                drawPath(note, Brand.Sunshine)
                drawOval(Brand.Sunshine, Offset(s * 0.35f, s * 0.6f), Size(s * 0.24f, s * 0.18f))
            }
            Toy.MIC -> rotate(-12f) {
                drawRoundRect(Brand.Grape, Offset(s * 0.43f, s * 0.48f), Size(s * 0.14f, s * 0.42f), CornerRadius(s * 0.07f))
                toyBall(Offset(s * 0.5f, s * 0.36f), s * 0.27f, Brand.Orange)
                drawLine(Brand.InkOnColor.copy(alpha = 0.2f), Offset(s * 0.32f, s * 0.38f), Offset(s * 0.68f, s * 0.38f), s * 0.035f, StrokeCap.Round)
                drawLine(Brand.InkOnColor.copy(alpha = 0.2f), Offset(s * 0.35f, s * 0.47f), Offset(s * 0.65f, s * 0.47f), s * 0.035f, StrokeCap.Round)
            }
            Toy.COG -> rotate(12f) {
                val c = Offset(s * 0.5f, s * 0.53f)
                for (i in 0 until 8) rotate(i * 45f, c) {
                    drawRoundRect(Brand.Raspberry, Offset(s * 0.42f, s * 0.15f), Size(s * 0.16f, s * 0.22f), CornerRadius(s * 0.06f))
                }
                toyBall(c, s * 0.28f, Brand.Raspberry)
                drawCircle(Brand.RaspberryLight, s * 0.11f, c)
            }
        }
    }
}
