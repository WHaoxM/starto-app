package com.starto.android.designsystem.asset

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.R
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoSerifFont

/**
 * 1:1 extracted prototype peeking Starto sprite (ic_starto_sprite.xml).
 * Zero hand-drawn Canvas approximations.
 */
@Composable
fun StartoSprite(
    modifier: Modifier = Modifier,
    size: Dp = 228.dp
) {
    Image(
        painter = painterResource(id = R.drawable.ic_starto_sprite),
        contentDescription = "星途小灵",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(width = size, height = size * (142f / 236f))
    )
}

/**
 * Brand serif wordmark 「星 途」 with amber 4-point star dot.
 */
@Composable
fun StartoWordmark(
    modifier: Modifier = Modifier,
    fontSizeSp: Float = 36f
) {
    val colors = LocalStartoColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "星 途",
            color = colors.ink,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = StartoSerifFont,
            letterSpacing = 4.sp
        )
        StartoFourPointStar(size = (fontSizeSp * 0.28f).dp, color = colors.amber, modifier = Modifier.padding(top = 3.dp))
    }
}

/**
 * 1:1 reproduction of prototype Login brand header:
 * 「星 途 ✦」 + exact extracted cursive gradient SVG 「Starto ✦」 + two amber dots + tagline.
 */
@Composable
fun StartoLoginBrandHeader(modifier: Modifier = Modifier) {
    val colors = LocalStartoColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        StartoWordmark(fontSizeSp = 38f)
        Spacer(modifier = Modifier.height(6.dp))
        Image(
            painter = painterResource(id = R.drawable.ic_starto_wordmark_en),
            contentDescription = "Starto",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(width = 166.dp, height = 44.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(96.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(4.dp)) { drawCircle(colors.amber.copy(alpha = 0.78f)) }
            Canvas(modifier = Modifier.size(4.dp)) { drawCircle(colors.amber.copy(alpha = 0.78f)) }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "你的职业路，有人陪你一起看",
            color = colors.inkSecondary.copy(alpha = 0.85f),
            fontSize = 14.sp,
            letterSpacing = 0.8.sp
        )
    }
}

/**
 * Circular starry Agent avatar using real synced assets/media/agent_avatar.jpg.
 */
@Composable
fun StartoAgentAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 38.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(BorderStroke(1.5.dp, Color(0xE6FFFFFF)), CircleShape)
    ) {
        StartoMediaImage(
            mediaKey = "agent_avatar",
            contentDescription = "阿星头像",
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun StartoFourPointStar(
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.5f, 0f)
            lineTo(w * 0.62f, h * 0.38f)
            lineTo(w, h * 0.5f)
            lineTo(w * 0.62f, h * 0.62f)
            lineTo(w * 0.5f, h)
            lineTo(w * 0.38f, h * 0.62f)
            lineTo(0f, h * 0.5f)
            lineTo(w * 0.38f, h * 0.38f)
            close()
        }
        drawPath(path, color = color)
    }
}

/**
 * 1:1 extracted prototype star-arc orbital decoration for the Today header (ic_starto_star_arc.xml).
 */
@Composable
fun StartoStarArc(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.ic_starto_star_arc),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(196.dp)
    )
}
