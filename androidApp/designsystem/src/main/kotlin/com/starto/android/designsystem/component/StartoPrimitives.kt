package com.starto.android.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

@Composable
fun StartoAtmosphericBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalStartoColors.current
    val reduceTransparency = LocalReduceTransparency.current

    val bgModifier = if (reduceTransparency) {
        Modifier.background(colors.paper)
    } else {
        Modifier.background(
            Brush.verticalGradient(
                colors = listOf(
                    colors.paper,
                    colors.paperSecondary,
                    colors.paper
                )
            )
        )
    }

    Box(modifier = modifier.fillMaxSize().then(bgModifier), content = content)
}

@Composable
fun StartoVeilCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalStartoColors.current
    val reduceTransparency = LocalReduceTransparency.current
    val shape = RoundedCornerShape(StartoRadius.Card)
    val fill = if (reduceTransparency) colors.cardSurfaceFallback else colors.cardSurface

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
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
    modifier: Modifier = Modifier
) {
    val colors = LocalStartoColors.current
    val shape = RoundedCornerShape(StartoRadius.Pill)
    val bg = if (primary) colors.ink else colors.paperSecondary
    val fg = if (primary) colors.paper else colors.ink

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(BorderStroke(0.6.dp, colors.line), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
