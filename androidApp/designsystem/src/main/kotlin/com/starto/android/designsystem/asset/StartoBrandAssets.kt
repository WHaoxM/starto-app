package com.starto.android.designsystem.asset

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.token.LocalStartoColors

/**
 * 1:1 Compose Canvas reproduction of the prototype's peeking Starto sprite:
 * top amber 4-point star sparkle + radial indigo dome + warm rim highlight + expressive eyes.
 */
@Composable
fun StartoSprite(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    Canvas(modifier = modifier.size(width = size, height = size * 0.78f)) {
        val w = this.size.width
        val h = this.size.height
        val sx = w / 64f
        val sy = h / 50f

        // 1. Top 4-point amber star sparkle
        val starPath = Path().apply {
            moveTo(32f * sx, 3f * sy)
            lineTo(33f * sx, 6f * sy)
            lineTo(36f * sx, 7f * sy)
            lineTo(33f * sx, 8f * sy)
            lineTo(32f * sx, 11f * sy)
            lineTo(31f * sx, 8f * sy)
            lineTo(28f * sx, 7f * sy)
            lineTo(31f * sx, 6f * sy)
            close()
        }
        drawPath(starPath, color = Color(0xFFEBA945))

        // 2. Dome body with radial indigo gradient
        val domePath = Path().apply {
            moveTo(6f * sx, 50f * sy)
            cubicTo(6f * sx, 27f * sy, 17f * sx, 15f * sy, 32f * sx, 15f * sy)
            cubicTo(47f * sx, 15f * sy, 58f * sx, 27f * sy, 58f * sx, 50f * sy)
            close()
        }
        drawPath(
            path = domePath,
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xD1485B9E),
                    Color(0xEB1A203A),
                    Color(0xF70E1120)
                ),
                center = Offset(w * 0.44f, h * 0.34f),
                radius = w * 0.72f
            )
        )

        // 3. Soft warm rim highlight
        val rimPath = Path().apply {
            moveTo(7f * sx, 49f * sy)
            cubicTo(7.5f * sx, 27.5f * sy, 18f * sx, 16f * sy, 32f * sx, 16f * sy)
            cubicTo(46f * sx, 16f * sy, 56.5f * sx, 27.5f * sy, 57f * sx, 49f * sy)
        }
        drawPath(
            path = rimPath,
            color = Color(0x8CFFF9EC),
            style = Stroke(width = 1.1f * sx, cap = StrokeCap.Round)
        )

        // 4. Eyes (warm cream sclera + deep ink pupils)
        drawOval(
            color = Color(0xFFFCFBF7),
            topLeft = Offset((25.5f - 5.2f) * sx, (34f - 6.2f) * sy),
            size = Size(10.4f * sx, 12.4f * sy)
        )
        drawOval(
            color = Color(0xFFFCFBF7),
            topLeft = Offset((38.5f - 5.2f) * sx, (34f - 6.2f) * sy),
            size = Size(10.4f * sx, 12.4f * sy)
        )
        drawCircle(
            color = Color(0xFF141826),
            radius = 2.0f * sx,
            center = Offset(25.8f * sx, 33f * sy)
        )
        drawCircle(
            color = Color(0xFF141826),
            radius = 2.0f * sx,
            center = Offset(38.8f * sx, 33f * sy)
        )
    }
}

/**
 * Brand serif wordmark 「星途」 with amber 4-point star dot.
 */
@Composable
fun StartoWordmark(
    modifier: Modifier = Modifier,
    fontSizeSp: Float = 34f
) {
    val colors = LocalStartoColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = "星途",
            color = colors.ink,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Serif,
            letterSpacing = 3.sp
        )
        StartoFourPointStar(size = (fontSizeSp * 0.34f).dp, color = colors.amber, modifier = Modifier.padding(top = 4.dp))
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
 * Product-derived subtle star-arc orbital decoration for the Today header (prototype .arc-deco).
 */
@Composable
fun StartoStarArc(modifier: Modifier = Modifier) {
    val colors = LocalStartoColors.current
    Canvas(modifier = modifier.size(180.dp)) {
        val w = size.width
        val h = size.height
        drawArc(
            color = colors.cobalt.copy(alpha = 0.16f),
            startAngle = 110f,
            sweepAngle = 170f,
            useCenter = false,
            topLeft = Offset(w * 0.12f, -h * 0.15f),
            size = Size(w * 0.95f, h * 0.95f),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = colors.amber.copy(alpha = 0.22f),
            startAngle = 125f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(w * 0.26f, -h * 0.02f),
            size = Size(w * 0.72f, h * 0.72f),
            style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(
            color = colors.amber.copy(alpha = 0.65f),
            radius = 3.2.dp.toPx(),
            center = Offset(w * 0.30f, h * 0.42f)
        )
    }
}
