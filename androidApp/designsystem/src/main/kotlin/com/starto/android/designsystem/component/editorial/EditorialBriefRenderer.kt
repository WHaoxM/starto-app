package com.starto.android.designsystem.component.editorial

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.asset.StartoVectorIcon
import com.starto.android.designsystem.asset.resolveStartoIcon
import com.starto.android.designsystem.component.StartoVeilCard
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoRadius
import com.starto.protocol.card.*

/**
 * Pure L0 renderer for RichBlock.RichText (inline warm-amber highlighted clickable phrases).
 */
@Composable
fun RichTextBlockView(
    block: RichBlock.RichText,
    onActionClick: (ActionIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStartoColors.current
    val highlightBg = if (colors.isDark) Color(0x40EBB257) else Color(0xFFF3DDA8)
    val firstIntent = block.spans.filterIsInstance<TextSpan.Highlight>().firstOrNull()?.intent

    val annotated = buildAnnotatedString {
        block.spans.forEach { span ->
            when (span) {
                is TextSpan.Plain -> append(span.text)
                is TextSpan.Highlight -> {
                    val hasStar = span.text.endsWith("✦")
                    val mainText = if (hasStar) span.text.removeSuffix("✦").trimEnd() else span.text
                    withStyle(
                        SpanStyle(background = highlightBg, fontWeight = FontWeight.SemiBold, color = colors.ink)
                    ) {
                        append(" $mainText")
                    }
                    if (hasStar) {
                        withStyle(
                            SpanStyle(background = highlightBg, fontWeight = FontWeight.Bold, color = colors.amber)
                        ) {
                            append(" ✦ ")
                        }
                    } else {
                        withStyle(SpanStyle(background = highlightBg)) { append(" ") }
                    }
                }
            }
        }
    }

    Text(
        text = annotated,
        color = colors.ink,
        fontSize = 17.5.sp,
        lineHeight = 30.sp,
        modifier = modifier.then(
            if (firstIntent != null) Modifier.clickable { onActionClick(firstIntent) } else Modifier
        )
    )
}

/**
 * Pure L0 renderer for RichBlock.EmbeddedCard inside the Today morning letter.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmbeddedCardBlockView(
    block: RichBlock.EmbeddedCard,
    onActionClick: (ActionIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStartoColors.current
    val card = block.card

    StartoVeilCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StartoVectorIcon(icon = resolveStartoIcon(block.iconKey), tint = colors.inkMuted, size = 15.dp)
                if (!card.badge.isNullOrBlank()) {
                    Text(card.badge!!, color = colors.inkMuted, fontSize = 12.sp)
                }
            }
            if (!card.statusBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(StartoRadius.Pill))
                        .background(colors.amberSoft)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(card.statusBadge!!, color = colors.amber, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = card.title,
            color = colors.ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(9.dp))

        card.blocks.forEach { inner ->
            when (inner) {
                is RichBlock.TagGroup -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        inner.tags.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(StartoRadius.Pill))
                                    .background(if (colors.isDark) Color(0x14FFFFFF) else Color(0x0D161A2B))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(tag, color = colors.inkSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
                is RichBlock.ComparisonTable -> {
                    inner.rows.forEach { row ->
                        if (row.left.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (colors.isDark) Color(0x12FFFFFF) else Color(0x0B161A2B))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("当前写法", color = colors.inkMuted, fontSize = 12.sp)
                                Text(
                                    text = row.left,
                                    color = colors.inkMuted,
                                    fontSize = 14.sp,
                                    textDecoration = TextDecoration.LineThrough,
                                    lineHeight = 21.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        if (row.right.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.sageSoft)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("建议补一句结果", color = colors.sage, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = row.right,
                                    color = colors.ink,
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp
                                )
                            }
                        }
                    }
                }
                is RichBlock.Paragraph -> {
                    Text(inner.text, color = colors.inkSecondary, fontSize = 14.sp, lineHeight = 21.sp)
                }
                else -> Unit
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (card.actions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                card.actions.forEach { act ->
                    val isPrimary = act.style == ActionStyle.PRIMARY
                    Text(
                        text = act.label,
                        color = if (isPrimary) colors.cobalt else colors.inkMuted,
                        fontSize = 14.sp,
                        fontWeight = if (isPrimary) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.clickable { onActionClick(act.intent) }
                    )
                }
            }
        }
    }
}
