package pk.edu.ghsc.erp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Indigo900 = Color(0xFF1E1B4B)
val Indigo700 = Color(0xFF3730A3)
val Indigo600 = Color(0xFF4F46E5)
val Indigo100 = Color(0xFFE0E7FF)
val Slate900 = Color(0xFF0F172A)
val Slate700 = Color(0xFF334155)
val Slate500 = Color(0xFF64748B)
val Slate200 = Color(0xFFE2E8F0)
val Slate100 = Color(0xFFF1F5F9)
val Slate50 = Color(0xFFF8FAFC)

private val LightScheme = lightColorScheme(
    primary = Indigo700,
    onPrimary = Color.White,
    primaryContainer = Indigo100,
    onPrimaryContainer = Indigo900,
    secondary = Color(0xFF475569),
    onSecondary = Color.White,
    secondaryContainer = Slate200,
    onSecondaryContainer = Slate900,
    tertiary = Color(0xFF0F766E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF042F2E),
    background = Slate50,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Slate200,
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Indigo900,
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Indigo100,
    secondary = Color(0xFFCBD5E1),
    onSecondary = Slate900,
    secondaryContainer = Color(0xFF334155),
    onSecondaryContainer = Slate100,
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF115E59),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF0B1120),
    onBackground = Slate100,
    surface = Color(0xFF111827),
    onSurface = Slate100,
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF334155),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF881337),
    onErrorContainer = Color(0xFFFFE4E6)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/** Semantic status tones: Emerald = Present/Issued, Amber = Pending/Due soon, Rose = Absent/High priority. */
enum class Tone { Emerald, Amber, Rose, Indigo, Slate, Sky }

data class ToneColors(val fg: Color, val bg: Color)

val LocalDarkTheme = compositionLocalOf { false }

@Composable
@ReadOnlyComposable
fun toneColors(tone: Tone): ToneColors {
    val dark = LocalDarkTheme.current
    return if (dark) when (tone) {
        Tone.Emerald -> ToneColors(Color(0xFF6EE7B7), Color(0xFF064E3B))
        Tone.Amber -> ToneColors(Color(0xFFFCD34D), Color(0xFF78350F))
        Tone.Rose -> ToneColors(Color(0xFFFDA4AF), Color(0xFF881337))
        Tone.Indigo -> ToneColors(Color(0xFFC7D2FE), Color(0xFF312E81))
        Tone.Slate -> ToneColors(Color(0xFFCBD5E1), Color(0xFF334155))
        Tone.Sky -> ToneColors(Color(0xFF7DD3FC), Color(0xFF0C4A6E))
    } else when (tone) {
        Tone.Emerald -> ToneColors(Color(0xFF047857), Color(0xFFD1FAE5))
        Tone.Amber -> ToneColors(Color(0xFFB45309), Color(0xFFFEF3C7))
        Tone.Rose -> ToneColors(Color(0xFFBE123C), Color(0xFFFFE4E6))
        Tone.Indigo -> ToneColors(Color(0xFF3730A3), Color(0xFFE0E7FF))
        Tone.Slate -> ToneColors(Color(0xFF475569), Color(0xFFE2E8F0))
        Tone.Sky -> ToneColors(Color(0xFF0369A1), Color(0xFFE0F2FE))
    }
}

@Composable
fun GhscTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDarkTheme provides dark) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            shapes = AppShapes,
            content = content
        )
    }
}
