package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core surface & atmospheric palette
val PureBlack = Color(0xFF000000)
val NavyTop = Color(0xFF0B0B2A)
val NavyMid = Color(0xFF14103A)
val NavyBottom = Color(0xFF1B1250)

// Default Neon accents
val NeonCyan = Color(0xFF22D3EE)
val NeonViolet = Color(0xFF7C4DFF)
val NeonMagenta = Color(0xFFD946EF)

// Status indicators
val SuccessGreen = Color(0xFF22C55E)
val WarningAmber = Color(0xFFF59E0B)
val ErrorRed = Color(0xFFEF4444)

// Text hierarchy
val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xB3FFFFFF) // 70%
val TextLabel = Color(0x99FFFFFF)     // 60%
val TextHint = Color(0x73FFFFFF)      // 45%

// Glass tokens
val GlassFill = Color(0x16FFFFFF)       // ~8.6%
val GlassFillStrong = Color(0x1FFFFFFF) // ~12%
val GlassBorder = Color(0x24FFFFFF)     // ~14%
val GlassDivider = Color(0x14FFFFFF)    // ~8%

// Robot palette matching the orange & white GLB design
val RobotOrangeLight = Color(0xFFFF9F43)
val RobotOrangeMain = Color(0xFFFF7A18)
val RobotOrangeDeep = Color(0xFFD9530A)
val RobotWhite = Color(0xFFF7F8FC)
val RobotWhiteShade = Color(0xFFCFD6E6)
val RobotVisor = Color(0xFF090B14)
val RobotEyeCream = Color(0xFFEFF8FF)
val RobotEyeBlue = Color(0xFF22D3EE)

@Immutable
data class SajiPalette(
    val id: String,
    val label: String,
    val accentStart: Color,
    val accentMid: Color,
    val accentEnd: Color,
    val waveColorA: Color,
    val waveColorB: Color,
    val waveColorC: Color,
    val waveColorD: Color
) {
    fun accentBrush(): Brush = Brush.linearGradient(
        colors = listOf(accentStart, accentMid, accentEnd)
    )

    fun horizontalAccentBrush(): Brush = Brush.horizontalGradient(
        colors = listOf(accentStart, accentMid, accentEnd)
    )
}

val SajiThemes: List<SajiPalette> = listOf(
    SajiPalette(
        id = "neon",
        label = "Neon",
        accentStart = NeonCyan,
        accentMid = NeonViolet,
        accentEnd = NeonMagenta,
        waveColorA = Color(0x3D4C1D95),
        waveColorB = Color(0x476D28D9),
        waveColorC = Color(0x3D7C4DFF),
        waveColorD = Color(0x33D946EF)
    ),
    SajiPalette(
        id = "ocean",
        label = "Ocean",
        accentStart = Color(0xFF38BDF8),
        accentMid = Color(0xFF6366F1),
        accentEnd = Color(0xFF2DD4BF),
        waveColorA = Color(0x3D0C4A6E),
        waveColorB = Color(0x471D4ED8),
        waveColorC = Color(0x3D0EA5E9),
        waveColorD = Color(0x332DD4BF)
    ),
    SajiPalette(
        id = "sunset",
        label = "Sunset",
        accentStart = Color(0xFFFB923C),
        accentMid = Color(0xFFEC4899),
        accentEnd = Color(0xFF8B5CF6),
        waveColorA = Color(0x3D7C2D12),
        waveColorB = Color(0x479D174D),
        waveColorC = Color(0x3D9333EA),
        waveColorD = Color(0x33FB923C)
    ),
    SajiPalette(
        id = "emerald",
        label = "Emerald",
        accentStart = Color(0xFF34D399),
        accentMid = Color(0xFF06B6D4),
        accentEnd = Color(0xFF6366F1),
        waveColorA = Color(0x3D064E3B),
        waveColorB = Color(0x470F766E),
        waveColorC = Color(0x3D0891B2),
        waveColorD = Color(0x3334D399)
    ),
    SajiPalette(
        id = "royal",
        label = "Royal",
        accentStart = Color(0xFFFBBF24),
        accentMid = Color(0xFFF43F5E),
        accentEnd = Color(0xFF7C4DFF),
        waveColorA = Color(0x3D4C1D95),
        waveColorB = Color(0x477E22CE),
        waveColorC = Color(0x3DBE123C),
        waveColorD = Color(0x33FBBF24)
    )
)

fun paletteById(id: String): SajiPalette =
    SajiThemes.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SajiThemes.first()
