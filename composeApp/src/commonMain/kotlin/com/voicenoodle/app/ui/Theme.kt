package com.voicenoodle.app.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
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
import com.voicenoodle.app.Look
import com.voicenoodle.app.res.Res
import com.voicenoodle.app.res.baloo_bold
import com.voicenoodle.app.res.baloo_semibold
import com.voicenoodle.app.res.poppins_bold
import com.voicenoodle.app.res.poppins_medium
import com.voicenoodle.app.res.poppins_regular
import com.voicenoodle.app.res.poppins_semibold
import org.jetbrains.compose.resources.Font

/** The palette: candy pills on lavender. */
object Brand {
    val Sunshine = Color(0xFFFFC93C)
    val Coral = Color(0xFFFF6B5E)
    val Mint = Color(0xFF4CC38A)
    val Sky = Color(0xFF4D9DF7)
    val Lilac = Color(0xFF8B7FF0)
    val Orange = Color(0xFFFF9B3D)
    val Pink = Color(0xFFF57AC0)
    val Grape = Color(0xFF5B4BDB)
    val InkOnColor = Color(0xFF1E1A3A)
    val White = Color(0xFFFFFFFF)
    val Teal = Color(0xFF1FA8A2)
    val TealLight = Color(0xFFD6F5F2)
    val Raspberry = Color(0xFFE8467F)
    val RaspberryLight = Color(0xFFFFD6E5)
    val GrapeLight = Color(0xFFCFC9FF)
}

/** Key color per scale degree (semitones above C). 12 wraps back to C. */
val SOLID: Map<Int, Color> = mapOf(
    0 to Brand.Coral, 2 to Brand.Sunshine, 4 to Brand.Mint, 5 to Brand.Sky,
    7 to Brand.Lilac, 9 to Brand.Orange, 11 to Brand.Pink, 12 to Brand.Coral,
)
val TINT: Map<Int, Color> = mapOf(
    0 to Color(0xFFFFD6D2), 2 to Color(0xFFFFF0C4), 4 to Color(0xFFCDEEDC), 5 to Color(0xFFD2E5FD),
    7 to Color(0xFFE0DCFB), 9 to Color(0xFFFFE2C6), 11 to Color(0xFFFDD9EC), 12 to Color(0xFFFFD6D2),
)
val DARK_TINT: Map<Int, Color> = mapOf(
    0 to Color(0xFF7D4449), 2 to Color(0xFF7D693B), 4 to Color(0xFF35675B), 5 to Color(0xFF365886),
    7 to Color(0xFF4E4C83), 9 to Color(0xFF7D573C), 11 to Color(0xFF794A70), 12 to Color(0xFF7D4449),
)

/** Every black key, everywhere, is one deep purple: a darker shade of the Noodle name. */
val BLACK_KEY_PURPLE = Color(0xFF2C2180)
val ACCIDENTAL: Map<Int, Color> = listOf(1, 3, 6, 8, 10).associateWith { BLACK_KEY_PURPLE }

fun solidFor(pitchClass: Int): Color = SOLID[pitchClass.mod(12)] ?: ACCIDENTAL[pitchClass.mod(12)] ?: Brand.Coral

/** Text drawn on [solidFor]: dark ink on the bright white-key colors, white on the purple black keys. */
fun onSolid(pitchClass: Int): Color = if (pitchClass.mod(12) in ACCIDENTAL) Brand.White else Brand.InkOnColor

data class AppColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val ink: Color,
    val head: Color,
    val muted: Color,
    val track: Color,
    val line: Color,
    val keyOff: Color,
    val whiteKey: Color,
    val blackKey: Color,
    val blackPressed: Color,
    val grape: Color,
    val focus: Color,
    val switchOff: Color,
    val scrim: Color,
    val dot: Color,
) {
    fun tint(pitchClass: Int): Color = (if (isDark) DARK_TINT else TINT)[pitchClass] ?: whiteKey
}

val LightColors = AppColors(
    isDark = false,
    canvas = Color(0xFFF3F0FF), surface = Color(0xFFFFFFFF), ink = Color(0xFF2A2266), head = Color(0xFF4335B8),
    muted = Color(0xFF6A6390), track = Color(0xFFF3F0FF), line = Color(0xFFB9B3D6), keyOff = Color(0xFFE4E0F3),
    whiteKey = Color(0xFFFFFFFF), blackKey = BLACK_KEY_PURPLE, blackPressed = Color(0xFF7A6FD6),
    grape = Color(0xFF5B4BDB), focus = Color(0xFF5B4BDB), switchOff = Color(0xFFB9B3D6),
    scrim = Color(0x731E1A3A), dot = Color(0xFFD4CEF0),
)

val DarkColors = AppColors(
    isDark = true,
    canvas = Color(0xFF1B1D2A), surface = Color(0xFF262A3B), ink = Color(0xFFECEEFA), head = Color(0xFFC4BDFF),
    muted = Color(0xFFA9ADC6), track = Color(0xFF313650), line = Color(0xFF4F5677), keyOff = Color(0xFF3A3F58),
    whiteKey = Color(0xFFE9EAF4), blackKey = BLACK_KEY_PURPLE, blackPressed = Color(0xFF7A6FD6),
    grape = Color(0xFF6C5CF0), focus = Color(0xFFA59BFF), switchOff = Color(0xFF4F5677),
    scrim = Color(0x99080910), dot = Color(0xFF4F5677),
)

val LocalColors = staticCompositionLocalOf { LightColors }
val LocalFont = staticCompositionLocalOf<FontFamily> { FontFamily.SansSerif }

val colors: AppColors @Composable get() = LocalColors.current

/** The headline face, provided by [AppTheme] alongside [LocalFont]. */
val LocalHeadFont = staticCompositionLocalOf<FontFamily> { FontFamily.SansSerif }

/** Poppins: the plain, easy-reading face for body text, labels and anything small. */
@Composable
fun poppins(): FontFamily = FontFamily(
    Font(Res.font.poppins_regular, FontWeight.Normal),
    Font(Res.font.poppins_medium, FontWeight.Medium),
    Font(Res.font.poppins_semibold, FontWeight.SemiBold),
    Font(Res.font.poppins_bold, FontWeight.Bold),
)

/** Baloo 2: the soft, round face for titles, headings and the Home menu. */
@Composable
fun baloo(): FontFamily = FontFamily(
    Font(Res.font.baloo_semibold, FontWeight.SemiBold),
    Font(Res.font.baloo_bold, FontWeight.Bold),
)

/** A deep shade of a palette card colour, for readable text that still matches the card. */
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

@Composable
fun resolveDark(look: Look): Boolean = when (look) {
    Look.LIGHT -> false
    Look.DARK -> true
    Look.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun AppTheme(dark: Boolean, content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    val font = poppins()
    val head = baloo()
    val scheme = if (dark) {
        darkColorScheme(primary = c.grape, onPrimary = Brand.White, surface = c.surface, background = c.canvas, onSurface = c.ink, onBackground = c.ink)
    } else {
        lightColorScheme(primary = c.grape, onPrimary = Brand.White, surface = c.surface, background = c.canvas, onSurface = c.ink, onBackground = c.ink)
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalColors provides c,
            LocalFont provides font,
            LocalHeadFont provides head,
            // Material 3 only sets this inside a Surface; without it any Text that gets a style
            // but no color falls back to pure black, unreadable in dark mode.
            LocalContentColor provides c.ink,
            LocalIndication provides ripple(),
            LocalTextSelectionColors provides TextSelectionColors(c.grape, c.grape.copy(alpha = 0.3f)),
        ) {
            androidx.compose.material3.ProvideTextStyle(
                TextStyle(fontFamily = font, color = c.ink, fontSize = 16.sp, lineHeight = 24.sp),
                content,
            )
        }
    }
}

/** The type scale. */
object Type {
    @Composable fun display(size: Int = 48, line: Int = 52) = TextStyle(fontFamily = LocalHeadFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
    @Composable fun title(size: Int = 32, line: Int = 38) = TextStyle(fontFamily = LocalHeadFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
    @Composable fun heading(size: Int = 22, line: Int = 28) = TextStyle(fontFamily = LocalHeadFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Bold)
    @Composable fun cardTitle() = TextStyle(fontFamily = LocalHeadFont.current, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold)
    @Composable fun body(size: Int = 16, line: Int = 24) = TextStyle(fontFamily = LocalFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Normal)
    @Composable fun label(size: Int = 14, line: Int = 20) = TextStyle(fontFamily = LocalFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.SemiBold)
    @Composable fun strong(size: Int = 16, line: Int = 24) = TextStyle(fontFamily = LocalFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.SemiBold)
    @Composable fun bold(size: Int = 14, line: Int = 20) = TextStyle(fontFamily = LocalFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Bold)
    /** The Home menu cards, a touch larger than headings. */
    @Composable fun menu(size: Int = 22) = TextStyle(fontFamily = LocalHeadFont.current, fontSize = (size * 1.3f).sp, lineHeight = (size * 1.3f + 6).sp, fontWeight = FontWeight.SemiBold)
    @Composable fun caption(size: Int = 12, line: Int = 16) = TextStyle(fontFamily = LocalFont.current, fontSize = size.sp, lineHeight = line.sp, fontWeight = FontWeight.Medium)
}

