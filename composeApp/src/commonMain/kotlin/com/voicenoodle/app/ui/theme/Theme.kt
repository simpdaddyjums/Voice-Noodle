package com.voicenoodle.app.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.voicenoodle.app.res.Res
import com.voicenoodle.app.res.baloo_bold
import com.voicenoodle.app.res.baloo_semibold
import com.voicenoodle.app.res.poppins_bold
import com.voicenoodle.app.res.poppins_medium
import com.voicenoodle.app.res.poppins_regular
import com.voicenoodle.app.res.poppins_semibold
import org.jetbrains.compose.resources.Font

/** The Note Noodle palette: candy pills on lavender. Candy colours are the same in both themes. */
object Brand {
    val Coral = Color(0xFFFF6B5E)
    val Sunshine = Color(0xFFFFC93C)
    val Mint = Color(0xFF4CC38A)
    val Sky = Color(0xFF4D9DF7)
    val Lilac = Color(0xFF8B7FF0)
    val Orange = Color(0xFFFF9B3D)
    val Pink = Color(0xFFF57AC0)
    val Grape = Color(0xFF5B4BDB)
    val InkOnColor = Color(0xFF1E1A3A)
    val White = Color(0xFFFFFFFF)
    val Teal = Color(0xFF1FA8A2)
    val Raspberry = Color(0xFFE8467F)
    val RaspberryLight = Color(0xFFFFD6E5)
    val GrapeLight = Color(0xFFCFC9FF)
    val BlackKey = Color(0xFF2C2180)
}

/** A colour is a note: C coral, D sunshine, E mint, F sky, G lilac, A orange, B pink. Sharps and flats are black-key purple. */
private val NOTE: Map<Int, Color> = mapOf(
    0 to Brand.Coral, 2 to Brand.Sunshine, 4 to Brand.Mint, 5 to Brand.Sky,
    7 to Brand.Lilac, 9 to Brand.Orange, 11 to Brand.Pink,
)
private val TINT: Map<Int, Color> = mapOf(
    0 to Color(0xFFFFD6D2), 2 to Color(0xFFFFF0C4), 4 to Color(0xFFCDEEDC), 5 to Color(0xFFD2E5FD),
    7 to Color(0xFFE0DCFB), 9 to Color(0xFFFFE2C6), 11 to Color(0xFFFDD9EC),
)
private val DARK_TINT: Map<Int, Color> = mapOf(
    0 to Color(0xFF7D4449), 2 to Color(0xFF7D693B), 4 to Color(0xFF35675B), 5 to Color(0xFF365886),
    7 to Color(0xFF4E4C83), 9 to Color(0xFF7D573C), 11 to Color(0xFF794A70),
)

fun noteColor(midi: Int): Color = NOTE[midi.mod(12)] ?: Brand.BlackKey

/** Text on [noteColor]: dark ink on candy, white on the purple black keys. */
fun onNote(midi: Int): Color = if (midi.mod(12) in NOTE) Brand.InkOnColor else Brand.White

/** Menu titles on a candy card take the matching deep shade. */
fun deepShade(card: Color): Color = when (card) {
    Brand.Coral -> Color(0xFF7A1626)
    Brand.Sunshine -> Color(0xFF6E3A00)
    Brand.Mint -> Color(0xFF0B4A31)
    Brand.Sky -> Color(0xFF0A3470)
    Brand.Lilac -> Color(0xFF271C78)
    Brand.Orange -> Color(0xFF6E2E00)
    Brand.Pink -> Color(0xFF6E1048)
    else -> Brand.InkOnColor
}

data class AppColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val track: Color,
    val ink: Color,
    val head: Color,
    val muted: Color,
    val line: Color,
    val keyOff: Color,
    val whiteKey: Color,
    val grape: Color,
    val focus: Color,
    val switchOff: Color,
    val scrim: Color,
    val dot: Color,
) {
    fun tint(midi: Int): Color = (if (isDark) DARK_TINT else TINT)[midi.mod(12)] ?: keyOff
}

val LightColors = AppColors(
    isDark = false,
    canvas = Color(0xFFF3F0FF), surface = Color(0xFFFFFFFF), track = Color(0xFFF3F0FF),
    ink = Color(0xFF2A2266), head = Color(0xFF4335B8), muted = Color(0xFF6A6390), line = Color(0xFFB9B3D6),
    keyOff = Color(0xFFE4E0F3), whiteKey = Color(0xFFFFFFFF), grape = Color(0xFF5B4BDB), focus = Color(0xFF5B4BDB),
    switchOff = Color(0xFFB9B3D6), scrim = Color(0x731E1A3A), dot = Color(0xFFD4CEF0),
)

val DarkColors = AppColors(
    isDark = true,
    canvas = Color(0xFF1B1D2A), surface = Color(0xFF262A3B), track = Color(0xFF313650),
    ink = Color(0xFFECEEFA), head = Color(0xFFC4BDFF), muted = Color(0xFFA9ADC6), line = Color(0xFF4F5677),
    keyOff = Color(0xFF3A3F58), whiteKey = Color(0xFFE9EAF4), grape = Color(0xFF6C5CF0), focus = Color(0xFFA59BFF),
    switchOff = Color(0xFF4F5677), scrim = Color(0x99080910), dot = Color(0xFF4F5677),
)

val LocalColors = staticCompositionLocalOf { LightColors }
val LocalBodyFont = staticCompositionLocalOf<FontFamily> { FontFamily.SansSerif }
val LocalHeadFont = staticCompositionLocalOf<FontFamily> { FontFamily.SansSerif }

val colors: AppColors @Composable get() = LocalColors.current

@Composable
private fun poppins(): FontFamily = FontFamily(
    Font(Res.font.poppins_regular, FontWeight.Normal),
    Font(Res.font.poppins_medium, FontWeight.Medium),
    Font(Res.font.poppins_semibold, FontWeight.SemiBold),
    Font(Res.font.poppins_bold, FontWeight.Bold),
)

@Composable
private fun baloo(): FontFamily = FontFamily(
    Font(Res.font.baloo_semibold, FontWeight.SemiBold),
    Font(Res.font.baloo_bold, FontWeight.Bold),
)

@Composable
fun AppTheme(dark: Boolean, content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    val body = poppins()
    val head = baloo()
    val scheme = if (dark) {
        darkColorScheme(primary = c.grape, onPrimary = Brand.White, surface = c.surface, background = c.canvas, onSurface = c.ink, onBackground = c.ink)
    } else {
        lightColorScheme(primary = c.grape, onPrimary = Brand.White, surface = c.surface, background = c.canvas, onSurface = c.ink, onBackground = c.ink)
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalColors provides c,
            LocalBodyFont provides body,
            LocalHeadFont provides head,
            LocalContentColor provides c.ink,
            LocalIndication provides ripple(),
            LocalTextSelectionColors provides TextSelectionColors(c.grape, c.grape.copy(alpha = 0.3f)),
        ) {
            androidx.compose.material3.ProvideTextStyle(
                TextStyle(fontFamily = body, color = c.ink, fontSize = 16.sp, lineHeight = 24.sp),
                content,
            )
        }
    }
}

/** The Note Noodle type scale. Baloo 2 for titles and key labels, Poppins for everything else. */
object Type {
    @Composable fun display(size: Int = 48, line: Int = 52) = TextStyle(fontFamily = LocalHeadFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
    @Composable fun title(size: Int = 32, line: Int = 38) = TextStyle(fontFamily = LocalHeadFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
    @Composable fun titleCompact() = title(28, 34)
    @Composable fun menu() = TextStyle(fontFamily = LocalHeadFont.current, fontSize = 28.6.sp, lineHeight = 34.6.sp, fontWeight = FontWeight.SemiBold)
    @Composable fun heading(size: Int = 22, line: Int = 28) = TextStyle(fontFamily = LocalHeadFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Bold)
    @Composable fun cardTitle() = TextStyle(fontFamily = LocalHeadFont.current, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold)
    @Composable fun body(size: Int = 16, line: Int = 24) = TextStyle(fontFamily = LocalBodyFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Normal)
    @Composable fun bodyMedium() = body(15, 22)
    @Composable fun bodySmall() = body(14, 20)
    @Composable fun strong(size: Int = 16, line: Int = 24) = TextStyle(fontFamily = LocalBodyFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.SemiBold)
    @Composable fun label(size: Int = 14, line: Int = 20) = TextStyle(fontFamily = LocalBodyFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.SemiBold)
    @Composable fun caption(size: Int = 12, line: Int = 16) = TextStyle(fontFamily = LocalBodyFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Medium)
}
