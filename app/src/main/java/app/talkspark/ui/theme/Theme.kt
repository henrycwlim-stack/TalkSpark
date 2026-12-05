package app.talkspark.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Spark = Color(0xFFFF7A59)
val Caution = Color(0xFFE0A100)
val Safe = Color(0xFF1E9E7A)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B4BDB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6E0FF),
    onPrimaryContainer = Color(0xFF1C0F6B),
    secondary = Spark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE2D9),
    onSecondaryContainer = Color(0xFF3D1306),
    tertiary = Safe,
    background = Color(0xFFFBF9FF),
    surface = Color(0xFFFBF9FF),
    surfaceVariant = Color(0xFFEDE9F7),
    onSurfaceVariant = Color(0xFF4A4658)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC6BDFF),
    onPrimary = Color(0xFF2A1C8F),
    primaryContainer = Color(0xFF4335B8),
    onPrimaryContainer = Color(0xFFE6E0FF),
    secondary = Color(0xFFFFB59E),
    onSecondary = Color(0xFF5C1A05),
    secondaryContainer = Color(0xFF7A2E16),
    onSecondaryContainer = Color(0xFFFFE2D9),
    tertiary = Color(0xFF5ADBB5),
    background = Color(0xFF131218),
    surface = Color(0xFF131218),
    surfaceVariant = Color(0xFF2A2735),
    onSurfaceVariant = Color(0xFFCAC4D8)
)

@Composable
fun TalkSparkTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}
