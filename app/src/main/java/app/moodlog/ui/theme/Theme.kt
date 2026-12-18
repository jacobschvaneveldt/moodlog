package app.moodlog.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Minimal AMOLED palette: pure black background, near-black surfaces, soft lavender accent, white text. */
object Palette {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF111113)
    val SurfaceHigh = Color(0xFF1C1C1F)
    val Line = Color(0xFF2E2E33)
    val Text = Color(0xFFF4F3F7)
    val TextMuted = Color(0xFF9D9CA6)
    val Accent = Color(0xFFB7A6F7)
}

private val Scheme = darkColorScheme(
    primary = Palette.Accent,
    onPrimary = Palette.Background,
    primaryContainer = Palette.SurfaceHigh,
    onPrimaryContainer = Palette.Text,
    secondary = Palette.Accent,
    onSecondary = Palette.Background,
    secondaryContainer = Palette.Text,
    onSecondaryContainer = Palette.Background,
    background = Palette.Background,
    onBackground = Palette.Text,
    surface = Palette.Background,
    onSurface = Palette.Text,
    surfaceVariant = Palette.Surface,
    onSurfaceVariant = Palette.TextMuted,
    surfaceContainerLowest = Palette.Background,
    surfaceContainerLow = Palette.Surface,
    surfaceContainer = Palette.Surface,
    surfaceContainerHigh = Palette.SurfaceHigh,
    surfaceContainerHighest = Palette.SurfaceHigh,
    outline = Palette.Line,
    outlineVariant = Palette.Line,
)

private val Type = Typography().let { t ->
    t.copy(
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Normal, letterSpacing = 0.sp),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.Normal),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.Medium),
        labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
    )
}

@Composable
fun MoodLogTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = Type, content = content)
}

private val Low = Color(0xFFEF8181)
private val Mid = Color(0xFFF2D479)
private val High = Color(0xFF8FCFBE)

/** Color for a (possibly fractional) rating 1..10: soft coral to yellow to mint. */
fun moodColor(rating: Float): Color {
    val r = rating.coerceIn(1f, 10f)
    return if (r <= 5.5f) lerp(Low, Mid, (r - 1f) / 4.5f) else lerp(Mid, High, (r - 5.5f) / 4.5f)
}

fun moodColor(rating: Int): Color = moodColor(rating.toFloat())
