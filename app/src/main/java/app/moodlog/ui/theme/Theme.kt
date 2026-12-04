package app.moodlog.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

private val Light = lightColorScheme(primary = Color(0xFF5B5BD6), secondary = Color(0xFF7C6FD0))
private val Dark = darkColorScheme(primary = Color(0xFFB4B4FF), secondary = Color(0xFFC9BFFF))

@Composable
fun MoodLogTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(LocalContext.current) else dynamicLightColorScheme(LocalContext.current)
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

private val Low = Color(0xFFE5484D)
private val Mid = Color(0xFFF5B83D)
private val High = Color(0xFF30A46C)

/** Color for a (possibly fractional) rating 1..10: red to amber to green. */
fun moodColor(rating: Float): Color {
    val r = rating.coerceIn(1f, 10f)
    return if (r <= 5.5f) lerp(Low, Mid, (r - 1f) / 4.5f) else lerp(Mid, High, (r - 5.5f) / 4.5f)
}

fun moodColor(rating: Int): Color = moodColor(rating.toFloat())

fun moodEmoji(rating: Int): String = when (rating) {
    1 -> "😭"; 2 -> "😢"; 3 -> "😞"; 4 -> "🙁"; 5 -> "😐"
    6 -> "🙂"; 7 -> "😊"; 8 -> "😄"; 9 -> "😁"; else -> "🤩"
}

fun moodLabel(rating: Int): String = when (rating) {
    1 -> "Awful"; 2 -> "Very bad"; 3 -> "Bad"; 4 -> "Meh"; 5 -> "Okay"
    6 -> "Fine"; 7 -> "Good"; 8 -> "Great"; 9 -> "Excellent"; else -> "Amazing"
}

val DEFAULT_TAGS = listOf(
    "Work", "Exercise", "Friends", "Family", "Sleep", "Outdoors",
    "Stress", "Hobby", "Food", "Health", "Partner", "Rest",
)
