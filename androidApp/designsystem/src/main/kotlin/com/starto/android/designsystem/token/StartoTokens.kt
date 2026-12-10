package com.starto.android.designsystem.token

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class StartoColors(
    val paper: Color,
    val paperSecondary: Color,
    val cardSurface: Color,
    val cardSurfaceFallback: Color,
    val glassRim: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val line: Color,
    val cobalt: Color,
    val cobaltSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val sage: Color,
    val sageSoft: Color,
    val danger: Color,
    val isDark: Boolean
)

val StartoLightColors = StartoColors(
    paper = Color(0xFFF6F2EA),
    paperSecondary = Color(0xFFEFE9DD),
    cardSurface = Color(0x9EFFFFFF),
    cardSurfaceFallback = Color(0xFFFCFBF7),
    glassRim = Color(0x6BFFFFFF),
    ink = Color(0xFF161A2B),
    inkSecondary = Color(0xFF474D61),
    inkMuted = Color(0xFF878A98),
    line = Color(0x12161A2B),
    cobalt = Color(0xFF2E49A6),
    cobaltSoft = Color(0x1A2E49A6),
    amber = Color(0xFFC97D16),
    amberSoft = Color(0x1FC97D16),
    sage = Color(0xFF169873),
    sageSoft = Color(0x1A169873),
    danger = Color(0xFFB5453A),
    isDark = false
)

val StartoDarkColors = StartoColors(
    paper = Color(0xFF10121C),
    paperSecondary = Color(0xFF191C29),
    cardSurface = Color(0x7A242A40),
    cardSurfaceFallback = Color(0xFF1C2030),
    glassRim = Color(0x12FFFFFF),
    ink = Color(0xFFF1EEE6),
    inkSecondary = Color(0xFFB8BAC9),
    inkMuted = Color(0xFF7D8194),
    line = Color(0x14F1EEE6),
    cobalt = Color(0xFF93AAFA),
    cobaltSoft = Color(0x2493AAFA),
    amber = Color(0xFFEBB257),
    amberSoft = Color(0x26EBB257),
    sage = Color(0xFF6FD3B2),
    sageSoft = Color(0x246FD3B2),
    danger = Color(0xFFE58A80),
    isDark = true
)

object StartoRadius {
    val Card = 26.dp
    val InnerCard = 16.dp
    val Pill = 999.dp
}

/**
 * Bundled Noto Serif SC editorial font (extracted from assets/fonts/noto_serif_sc_bold.otf).
 */
val StartoSerifFont = androidx.compose.ui.text.font.FontFamily(
    androidx.compose.ui.text.font.Font(
        resId = com.starto.android.designsystem.R.font.noto_serif_sc_bold,
        weight = androidx.compose.ui.text.font.FontWeight.Normal
    ),
    androidx.compose.ui.text.font.Font(
        resId = com.starto.android.designsystem.R.font.noto_serif_sc_bold,
        weight = androidx.compose.ui.text.font.FontWeight.Medium
    ),
    androidx.compose.ui.text.font.Font(
        resId = com.starto.android.designsystem.R.font.noto_serif_sc_bold,
        weight = androidx.compose.ui.text.font.FontWeight.SemiBold
    ),
    androidx.compose.ui.text.font.Font(
        resId = com.starto.android.designsystem.R.font.noto_serif_sc_bold,
        weight = androidx.compose.ui.text.font.FontWeight.Bold
    )
)

val LocalStartoColors = staticCompositionLocalOf { StartoLightColors }
val LocalReduceTransparency = staticCompositionLocalOf { false }
