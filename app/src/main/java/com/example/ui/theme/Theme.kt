package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalSajiPalette = staticCompositionLocalOf { SajiThemes.first() }

private val SajiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun SajiVoiceTheme(
    themeId: String = "neon",
    content: @Composable () -> Unit
) {
    val palette = paletteById(themeId)
    val colorScheme = darkColorScheme(
        primary = palette.accentMid,
        onPrimary = TextPrimary,
        secondary = palette.accentStart,
        onSecondary = PureBlack,
        tertiary = palette.accentEnd,
        background = NavyTop,
        onBackground = TextPrimary,
        surface = NavyMid,
        onSurface = TextPrimary,
        surfaceVariant = GlassFillStrong,
        onSurfaceVariant = TextSecondary,
        error = ErrorRed,
        outline = GlassBorder
    )

    CompositionLocalProvider(LocalSajiPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = SajiShapes,
            content = content
        )
    }
}
