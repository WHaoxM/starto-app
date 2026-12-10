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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.asset.StartoIcon
import com.starto.android.designsystem.asset.StartoVectorIcon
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
                    listOf(Color(0xA6242A40), Color(0x88161A28))
                } else {
                    listOf(Color(0xE8FFFFFF), Color(0xCCFFFEFB))
                }
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (colors.isDark) 10.dp else 6.dp,
                shape = shape,
                ambientColor = Color(0x1A2E49A6),
                spotColor = Color(0x16161A2B)
            )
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
            .background(if (colors.isDark) Color(0x14FFFFFF) else Color(0x0F161A2B))
            .border(BorderStroke(0.5.dp, colors.line), shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (selected) {
                            Modifier.shadow(
                                elevation = 3.dp,
                                shape = shape,
                                ambientColor = Color(0x1A161A2B),
                                spotColor = Color(0x1A161A2B)
                            )
                        } else Modifier
                    )
                    .clip(shape)
                    .background(
                        if (selected) {
                            if (colors.isDark) Color(0xF0343C58) else Color(0xFFFFFFFF)
                        } else Color.Transparent
                    )
                    .clickable { onSelect(idx) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) colors.ink else colors.inkSecondary,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

/**
 * 1:1 reproduction of prototype .iconbtn: 40dp elevated circular frosted button with crisp stroke icon.
 */
@Composable
fun StartoCircleIconButton(
    icon: StartoIcon,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStartoColors.current
    val bgBrush = if (colors.isDark) {
        Brush.verticalGradient(listOf(Color(0xFF282E42), Color(0xFF1D2132)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF7F4EE)))
    }
    Box(
        modifier = modifier
            .size(40.dp)
            .semantics { this.contentDescription = contentDescription }
            .shadow(
                elevation = 5.dp,
                shape = CircleShape,
                ambientColor = Color(0x1C161A2B),
                spotColor = Color(0x1C161A2B)
            )
            .clip(CircleShape)
            .background(bgBrush)
            .border(BorderStroke(0.6.dp, if (colors.isDark) Color(0x1AF1EEE6) else Color(0x18161A2B)), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        StartoVectorIcon(icon = icon, tint = colors.ink, size = 19.dp)
    }
}

/**
 * 1:1 reproduction of prototype .stage pill: tinted translucent badge with colored dot.
 */
@Composable
fun StartoStagePill(
    label: String,
    isMarket: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStartoColors.current
    val accent = if (isMarket) colors.cobalt else colors.amber
    val bg = if (isMarket) colors.cobaltSoft else colors.amberSoft
    val shape = RoundedCornerShape(StartoRadius.Pill)

    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(BorderStroke(0.8.dp, colors.glassRim), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Text(
            text = label,
            color = accent,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Delicate horizontal divider with tiny amber dots at both ends (prototype Today header rule).
 */
@Composable
fun StartoSectionDivider(modifier: Modifier = Modifier) {
    val colors = LocalStartoColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(colors.amber.copy(alpha = 0.72f)))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(0.8.dp)
                .padding(horizontal = 6.dp)
                .background(colors.line)
        )
        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(colors.amber.copy(alpha = 0.72f)))
    }
}

/**
 * 1:1 reproduction of prototype .dockwrap:
 * Left floating frosted 3-tab capsule (今日 / 对话 / 档案) with recessed active pill
 * + Right floating 60dp warm-tinted circular glass star button (灵感)
 * + Bottom subtle AI disclaimer footnote.
 */
@Composable
fun StartoFloatingDock(
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    onOpenInspiration: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStartoColors.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val pillShape = RoundedCornerShape(StartoRadius.Pill)
    val tabs = listOf(
        Triple("今日", StartoIcon.SUN, 0),
        Triple("对话", StartoIcon.CHAT, 1),
        Triple("档案", StartoIcon.ARCHIVE, 2)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        colors.paper.copy(alpha = 0.84f),
                        colors.paper.copy(alpha = 0.97f)
                    )
                )
            )
            .padding(top = 24.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left floating 3-tab frosted pill (adaptive width for 360dp small screens & large fontScale)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 264.dp)
                    .height(62.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = pillShape,
                        ambientColor = Color(0x222E49A6),
                        spotColor = Color(0x1E161A2B)
                    )
                    .clip(pillShape)
                    .background(if (colors.isDark) Color(0xCC1C2132) else Color(0xE8FFFFFF))
                    .border(
                        BorderStroke(0.7.dp, if (colors.isDark) Color(0x1FFFFFFF) else Color(0xCCFFFFFF)),
                        pillShape
                    )
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { (label, icon, idx) ->
                    val selected = idx == selectedIndex
                    val activeBg = if (colors.isDark) {
                        Brush.verticalGradient(listOf(Color(0x2EFFFFFF), Color(0x1CFFFFFF)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xD6E0E5F0), Color(0xC2D4DAE8)))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .then(if (selected) Modifier.background(activeBg) else Modifier)
                            .clickable {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onSelectTab(idx)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        StartoVectorIcon(
                            icon = icon,
                            tint = if (selected) colors.ink else colors.inkMuted,
                            size = 18.dp,
                            strokeWidth = if (selected) 1.8.dp else 1.5.dp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            color = if (selected) colors.ink else colors.inkMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }

            // Right floating circular amber-tinted glass Inspiration button (.insp)
            val inspBrush = if (colors.isDark) {
                Brush.verticalGradient(listOf(Color(0xCC3A3022), Color(0xB8241E18)))
            } else {
                Brush.verticalGradient(listOf(Color(0xEBFFFBF2), Color(0xD9FAECDB)))
            }
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .semantics { contentDescription = "灵感" }
                    .shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        ambientColor = Color(0x33C97D16),
                        spotColor = Color(0x26161A2B)
                    )
                    .clip(CircleShape)
                    .background(inspBrush)
                    .border(
                        BorderStroke(0.8.dp, if (colors.isDark) Color(0x40EBB257) else Color(0xCCFFFFFF)),
                        CircleShape
                    )
                    .clickable {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                        onOpenInspiration()
                    },
                contentAlignment = Alignment.Center
            ) {
                StartoVectorIcon(icon = StartoIcon.SPARK, tint = colors.amber, size = 23.dp)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "内容由 AI 生成，请注意核实",
            color = colors.inkMuted.copy(alpha = 0.72f),
            fontSize = 10.5.sp,
            letterSpacing = 0.3.sp
        )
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
