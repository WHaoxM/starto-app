package com.starto.android.designsystem.component.blocks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.component.StartoPillButton
import com.starto.android.designsystem.component.StartoVeilCard
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoRadius
import com.starto.protocol.card.*

@Composable
fun RichCardView(
    card: RichCard,
    onActionClick: (ActionIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStartoColors.current

    if (card.title.isBlank() && card.badge.isNullOrBlank() && card.actions.isEmpty()) {
        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            card.blocks.forEach { block ->
                RichBlockView(block = block, onActionClick = onActionClick)
            }
        }
        return
    }

    StartoVeilCard(modifier = modifier) {
        if (!card.badge.isNullOrBlank()) {
            Text(
                text = card.badge!!,
                color = colors.cobalt,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        if (card.title.isNotBlank()) {
            Text(
                text = card.title,
                color = colors.ink,
                fontSize = 19.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = com.starto.android.designsystem.token.StartoSerifFont
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        card.blocks.forEachIndexed { index, block ->
            if (index > 0) Spacer(modifier = Modifier.height(10.dp))
            RichBlockView(block = block, onActionClick = onActionClick)
        }

        if (card.actions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                card.actions.forEach { action ->
                    StartoPillButton(
                        label = action.label,
                        primary = action.style == ActionStyle.PRIMARY,
                        onClick = { onActionClick(action.intent) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RichBlockView(
    block: RichBlock,
    onActionClick: (ActionIntent) -> Unit
) {
    val colors = LocalStartoColors.current

    when (block) {
        is RichBlock.Paragraph -> {
            Text(
                text = block.text,
                color = colors.inkSecondary,
                fontSize = 14.5.sp,
                lineHeight = 23.sp
            )
        }

        is RichBlock.MetricRow -> {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    block.items.forEach { item ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(StartoRadius.InnerCard))
                                .background(colors.paperSecondary)
                                .padding(12.dp)
                        ) {
                            Text(text = item.label, color = colors.inkMuted, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = item.value, color = colors.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                if (!block.footnote.isNullOrBlank()) {
                    Text(text = block.footnote!!, color = colors.inkMuted, fontSize = 11.5.sp)
                }
            }
        }

        is RichBlock.StepList -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                block.steps.forEach { step ->
                    val bg = if (step.highlighted) colors.cobaltSoft else colors.paperSecondary
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(StartoRadius.InnerCard))
                            .background(bg)
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(colors.cobaltSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = step.index.toString(), color = colors.cobalt, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(text = step.text, color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                        if (!step.note.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = step.note!!,
                                color = colors.amber,
                                fontSize = 12.5.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.amberSoft)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        is RichBlock.LayerStack -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                block.layers.forEach { layer ->
                    val bg = if (layer.active) colors.cobaltSoft else colors.paperSecondary
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(StartoRadius.InnerCard))
                            .background(bg)
                            .border(BorderStroke(0.6.dp, colors.line), RoundedCornerShape(StartoRadius.InnerCard))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = layer.title, color = colors.ink, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(text = layer.subtitle, color = colors.inkSecondary, fontSize = 12.5.sp)
                        }
                        if (!layer.statusBadge.isNullOrBlank()) {
                            Text(
                                text = layer.statusBadge!!,
                                color = colors.cobalt,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(StartoRadius.Pill))
                                    .background(colors.cobaltSoft)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        is RichBlock.ProgressList -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                block.items.forEach { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = item.label, color = colors.inkSecondary, fontSize = 13.sp)
                        LinearProgressIndicator(
                            progress = { item.progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                            color = colors.sage,
                            trackColor = colors.paperSecondary
                        )
                    }
                }
            }
        }

        is RichBlock.ComparisonTable -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(StartoRadius.InnerCard))
                    .background(colors.paperSecondary)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                block.rows.forEachIndexed { idx, row ->
                    if (idx > 0) HorizontalDivider(color = colors.line)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(text = row.left, color = colors.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Text(text = row.right, color = colors.inkSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        is RichBlock.Quote -> {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.width(3.dp).height(44.dp).background(colors.cobalt, RoundedCornerShape(2.dp)))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = block.text, color = colors.ink, fontSize = 14.sp, lineHeight = 22.sp)
                    if (!block.citation.isNullOrBlank()) {
                        Text(text = block.citation!!, color = colors.inkMuted, fontSize = 12.sp)
                    }
                }
            }
        }

        is RichBlock.Callout -> {
            val (bg, fg) = when (block.tone) {
                CalloutTone.INFO -> colors.paperSecondary to colors.inkSecondary
                CalloutTone.WARN -> colors.amberSoft to colors.amber
                CalloutTone.HIGHLIGHT -> colors.sageSoft to colors.sage
            }
            Text(
                text = block.text,
                color = fg,
                fontSize = 13.5.sp,
                lineHeight = 21.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(StartoRadius.InnerCard))
                    .background(bg)
                    .padding(12.dp)
            )
        }

        is RichBlock.TagGroup -> {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                block.tags.forEach { tag ->
                    Text(
                        text = tag,
                        color = colors.sage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(StartoRadius.Pill))
                            .background(colors.sageSoft)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        is RichBlock.RichText -> {
            com.starto.android.designsystem.component.editorial.RichTextBlockView(
                block = block,
                onActionClick = onActionClick
            )
        }

        is RichBlock.EmbeddedCard -> {
            com.starto.android.designsystem.component.editorial.EmbeddedCardBlockView(
                block = block,
                onActionClick = onActionClick
            )
        }

        is RichBlock.LinkPreview -> {
            val shape = RoundedCornerShape(22.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.cardSurfaceFallback)
                    .border(BorderStroke(0.8.dp, colors.line), shape)
                    .clickable { onActionClick(ActionIntent.OpenUrl(block.url)) }
            ) {
                block.cover?.let { coverMedia ->
                    Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                        com.starto.android.designsystem.asset.StartoMediaRefImage(
                            media = coverMedia,
                            contentDescription = block.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (!block.badge.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                                    .clip(RoundedCornerShape(StartoRadius.Pill))
                                    .background(androidx.compose.ui.graphics.Color(0xEBFFFFFF))
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = block.badge!!,
                                    color = androidx.compose.ui.graphics.Color(0xFF161A2B),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = block.title,
                            color = colors.ink,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Text(
                            text = block.domain,
                            color = colors.inkMuted,
                            fontSize = 13.sp,
                            textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("›", color = colors.inkMuted, fontSize = 20.sp)
                }
            }
        }

        is RichBlock.Unknown -> {
            Text(text = block.fallbackText, color = colors.inkMuted, fontSize = 13.5.sp)
        }
    }
}
