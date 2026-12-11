package app.onday.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Ink = Color(0xFF1C2430)
private val Paper = Color(0xFFF6F3EE)
private val Card = Color(0xFFFFFCF8)
private val Teal = Color(0xFF0F5C5C)
private val Muted = Color(0xFF5C6570)
private val Track = Color(0xFFE7E1D8)

private val OndayColors = lightColorScheme(
    primary = Teal,
    onPrimary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = Track,
    onSurfaceVariant = Muted,
)

@Composable
fun OndayTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = OndayColors, content = content)
}
