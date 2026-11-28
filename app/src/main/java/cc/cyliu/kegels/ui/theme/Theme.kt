package cc.cyliu.kegels.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF171615),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFA6F686),
    onPrimaryContainer = Color(0xFF171615),
    secondary = Color(0xFF514746),
    secondaryContainer = Color(0xFFFFD8EF),
    onSecondaryContainer = Color(0xFF271620),
    tertiary = Color(0xFF285C68),
    tertiaryContainer = Color(0xFFD5F4FB),
    onTertiaryContainer = Color(0xFF152D34),
    background = Color.White,
    surface = Color.White,
    surfaceVariant = Color(0xFFEDE9E5),
    surfaceContainer = Color(0xFFF4F1EE),
    outline = Color(0xFF786F69),
    outlineVariant = Color(0xFFDED7D1),
    onSurface = Color(0xFF171615),
    onSurfaceVariant = Color(0xFF59534E)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA6F686),
    onPrimary = Color(0xFF171615),
    primaryContainer = Color(0xFF335B2A),
    onPrimaryContainer = Color(0xFFD2F8C2),
    secondary = Color(0xFFFFB9E4),
    secondaryContainer = Color(0xFF593449),
    onSecondaryContainer = Color(0xFFFFD8EF),
    tertiary = Color(0xFF84E2FA),
    tertiaryContainer = Color(0xFF214F59),
    onTertiaryContainer = Color(0xFFD5F4FB),
    background = Color(0xFF191715),
    surface = Color(0xFF191715),
    surfaceVariant = Color(0xFF3C3731),
    surfaceContainer = Color(0xFF282420),
    outline = Color(0xFFA99D93),
    outlineVariant = Color(0xFF4A423C),
    onSurface = Color(0xFFFFF8F1),
    onSurfaceVariant = Color(0xFFD4C6BB)
)

@Composable
fun Kegels_ktTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
