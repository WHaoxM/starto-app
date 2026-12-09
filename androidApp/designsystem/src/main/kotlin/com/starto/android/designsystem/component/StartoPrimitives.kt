package com.starto.android.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.token.*

@Composable
fun StartoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reduceTransparency: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) StartoDarkColors else StartoLightColors
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            background = colors.paper,
            surface = colors.cardSurfaceFallback,
            primary = colors.cobalt,
            onBackground = colors.ink,
            onSurface = colors.ink
        )
    } else {
        lightColorScheme(
            background = colors.paper,
            surface = colors.cardSurfaceFallback,
            primary = colors.cobalt,
            onBackground = colors.ink,
            onSurface = colors.ink
        )
    }

    CompositionLocalProvider(
        LocalStartoColors provides colors,
        LocalReduceTransparency provides reduceTransparency
    ) {
        MaterialTheme(colorScheme = m3Scheme, content = content)
    }
}

/**
 * 1:1 reproduction of the prototype's 4-corner soft radial ambient glow over warm paper / deep night.
 * Automatically falls back to flat warm paper when reduceTransparency is enabled (low-end / power saver).
 */
@Composable
fun StartoAtmosphericBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalStartoColors.current
    val reduceTransparency = LocalReduceTransparency.current

    Box(modifier = modifier.fillMaxSize().background(colors.paper)) {
        if (!reduceTransparency) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val topLeftColor = if (colors.isDark) Color(0x476080E8) else Color(0x526E8EE8)
                val topRightColor = if (colors.isDark) Color(0x33E09E44) else Color(0x52F0B45C)
                val bottomLeftColor = if (colors.isDark) Color(0x2E508E70) else Color(0x3D7AB696)
                val bottomRightColor = if (colors.isDark) Color(0x336C88E6) else Color(0x47ECAE62)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(topLeftColor, Color.Transparent),
                        center = Offset(w * 0.12f, h * 0.14f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.12f, h * 0.14f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(topRightColor, Color.Transparent),
                        center = Offset(w * 0.92f, h * 0.26f),
                        radius = w * 0.82f
                    ),
                    radius = w * 0.82f,
                    center = Offset(w * 0.92f, h * 0.26f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(bottomLeftColor, Color.Transparent),
                        center = Offset(w * 0.18f, h * 0.82f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.18f, h * 0.82f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(bottomRightColor, Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.88f),
                        radius = w * 0.80f
                    ),
                    radius = w * 0.80f,
                    center = Offset(w * 0.88f, h * 0.88f)
                )
            }
        }
        content()
    }
}

@Composable
fun StartoVeilCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalStartoColors.current
    val reduceTransparency = LocalReduceTransparency.current
    val shape = RoundedCornerShape(StartoRadius.Card)

    val bgModifier = if (reduceTransparency) {
        Modifier.background(colors.cardSurfaceFallback)
    } else {
        Modifier.background(
            Brush.verticalGradient(
                colors = if (colors.isDark) {
                    listOf(Color(0x8A242A40), Color(0x66161A28))
                } else {
                    listOf(Color(0xC2FFFFFF), Color(0x94FFFEFB))
                }
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(bgModifier)
            .border(BorderStroke(0.8.dp, colors.glassRim), shape)
            .padding(18.dp),
        content = content
    )
}

@Composable
fun StartoPillButton(
    label: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalStartoColors.current
    val shape = RoundedCornerShape(StartoRadius.Pill)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (pressed && enabled) 0.975f else 1f, label = "btnScale")

    val bgBrush = when {
        !enabled -> Brush.verticalGradient(listOf(colors.paperSecondary, colors.paperSecondary))
        primary && !colors.isDark -> Brush.verticalGradient(listOf(Color(0xFF262C46), Color(0xFF15192A)))
        primary && colors.isDark -> Brush.verticalGradient(listOf(Color(0xFFF7F4EC), Color(0xFFE5E0D3)))
        !colors.isDark -> Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF6F2EA)))
        else -> Brush.verticalGradient(listOf(Color(0xFF262B3E), Color(0xFF1C2030)))
    }
    val fg = when {
        !enabled -> colors.inkMuted
        primary -> colors.paper
        else -> colors.ink
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(bgBrush)
            .border(BorderStroke(0.6.dp, if (primary) colors.glassRim else colors.line), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun StartoChoiceCard(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    accentColor: Color = LocalStartoColors.current.cobalt,
    accentSoft: Color = LocalStartoColors.current.cobaltSoft,
    badgeText: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStartoColors.current
    val shape = RoundedCornerShape(22.dp)
    val borderColor = if (selected) accentColor else colors.glassRim
    val bgColor = if (selected) accentSoft else colors.cardSurfaceFallback.copy(alpha = 0.82f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .border(BorderStroke(if (selected) 1.4.dp else 0.8.dp, borderColor), shape)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(text = badgeText, color = accentColor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = title, color = colors.ink, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
            if (!subtitle.isNullOrBlank()) {
                Text(text = subtitle, color = colors.inkSecondary, fontSize = 13.sp, lineHeight = 19.sp)
            }
        }
        if (selected) {
            Text(text = "✓", color = accentColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun StartoSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStartoColors.current
    val shape = RoundedCornerShape(StartoRadius.Pill)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.paperSecondary)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (selected) colors.ink else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) colors.paper else colors.inkSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Narrow-screen Unified Inline Diff viewer for Resume branches, Archive proposals, and Skill evolution.
 */
@Composable
fun StartoInlineDiff(
    unifiedDiff: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalStartoColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(StartoRadius.InnerCard))
            .background(colors.paperSecondary)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        unifiedDiff.lines().filter { it.isNotBlank() }.forEach { line ->
            val (bg, fg) = when {
                line.startsWith("+") -> colors.sageSoft to colors.sage
                line.startsWith("-") -> colors.danger.copy(alpha = 0.14f) to colors.danger
                else -> Color.Transparent to colors.inkSecondary
            }
            Text(
                text = line,
                color = fg,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }
    }
}
