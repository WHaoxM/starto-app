package com.starto.android.surface.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.asset.StartoIcon
import com.starto.android.designsystem.asset.StartoStarArc
import com.starto.android.designsystem.asset.StartoVectorIcon
import com.starto.android.designsystem.component.*
import com.starto.android.designsystem.component.blocks.RichBlockView
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoRadius
import com.starto.android.designsystem.token.StartoSerifFont
import com.starto.android.surface.today.sheets.RoutinePreferenceSheet
import com.starto.domain.identity.IdentityProfilePort
import com.starto.domain.identity.UserFocus
import com.starto.domain.signal.*
import com.starto.protocol.card.ActionIntent
import com.starto.protocol.card.RichBlock
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 1:1 reproduction of prototype #tab-today:
 * Renders ONLY the calm editorial morning letter (SignalFeedSnapshot.digests[primaryTrack])
 * with zero extra card clutter and zero hardcoded business copy.
 */
@Composable
fun TodayScreen(
    nickname: String,
    focus: UserFocus,
    identityProfilePort: IdentityProfilePort,
    signalFeedPort: SignalFeedPort,
    watchRoutinePort: WatchRoutinePort,
    onOpenSettings: () -> Unit,
    onActionIntent: (ActionIntent) -> Unit
) {
    val feed by signalFeedPort.observeFeed().collectAsState(initial = null)
    val focusPresets by identityProfilePort.observeFocusPresets().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val colors = LocalStartoColors.current
    var showPrefSheet by remember { mutableStateOf(false) }
    var appendixExpanded by remember { mutableStateOf(false) }

    val isMarket = focus.stageKey != "school"
    val primaryTrack = TrackPriorityPolicy.primaryTrackFor(focus)
    val digest = feed?.digests?.get(primaryTrack)
    val appendixSignals = remember(feed?.items, primaryTrack) {
        feed?.items.orEmpty().filter { it.track == primaryTrack }
    }

    val formattedDate = remember(feed?.updatedAtEpochMs) {
        val ts = feed?.updatedAtEpochMs ?: System.currentTimeMillis()
        val sdf = SimpleDateFormat("M 月 d 日 · E", Locale.CHINA)
        sdf.format(Date(ts))
    }

    fun toggleStage() {
        if (focusPresets.isEmpty()) return
        val curIdx = focusPresets.indexOfFirst { it.stageKey == focus.stageKey }
        val nextPreset = focusPresets[(curIdx + 1) % focusPresets.size]
        scope.launch { identityProfilePort.updateFocus(nextPreset.copy(attributes = focus.attributes)) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        StartoStarArc(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 24.dp, y = 24.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Prototype Top Bar: Stage Pill (left) + Edit Brief Sliders & Settings Gear (right)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StartoStagePill(
                        label = "${focus.stageLabel}期",
                        isMarket = isMarket,
                        onClick = ::toggleStage
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StartoCircleIconButton(
                            icon = StartoIcon.SLIDERS,
                            contentDescription = "编辑早晚报",
                            onClick = { showPrefSheet = true }
                        )
                        StartoCircleIconButton(
                            icon = StartoIcon.GEAR,
                            contentDescription = "设置",
                            onClick = onOpenSettings
                        )
                    }
                }
            }

            // 2. Editorial Greeting Header (date formatted from EpochMs, serif greeting, schedule badge)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = formattedDate,
                        color = colors.inkMuted,
                        fontSize = 13.sp,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "早上好，$nickname",
                        color = colors.ink,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = StartoSerifFont,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    if (!digest?.badge.isNullOrBlank()) {
                        Text(
                            text = digest!!.badge!!,
                            color = colors.inkMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.clickable { showPrefSheet = true }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    StartoSectionDivider()
                }
            }

            // 3. Morning Letter blocks directly from L0 RichCard (RichText + EmbeddedCard + prototype .let-sign closing)
            if (digest != null) {
                itemsIndexed(digest.blocks, key = { idx, _ -> "${primaryTrack}_$idx" }) { idx, block ->
                    val isLastParagraph = idx == digest.blocks.lastIndex && block is RichBlock.Paragraph
                    if (isLastParagraph) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            HorizontalDivider(color = colors.line)
                            Text(
                                text = block.text,
                                color = colors.inkSecondary,
                                fontSize = 15.sp,
                                fontFamily = StartoSerifFont,
                                lineHeight = 26.sp
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "— Starto",
                                    color = colors.inkMuted,
                                    fontSize = 13.sp,
                                    fontStyle = FontStyle.Italic,
                                    fontFamily = StartoSerifFont
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(StartoRadius.Pill))
                                        .background(if (colors.isDark) Color(0xE622283C) else Color(0xE0FFFFFF))
                                        .clickable { onActionIntent(ActionIntent.AskAgent("结合今天的晨间简报，帮我聊聊下一步最轻一步")) }
                                        .padding(horizontal = 15.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StartoVectorIcon(icon = StartoIcon.CHAT, tint = colors.cobalt, size = 15.dp)
                                    Text("和阿星聊聊", color = colors.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    } else {
                        RichBlockView(block = block, onActionClick = onActionIntent)
                    }
                }
            }

            // 4. Prototype collapsible .let-appx appendix (bound to SignalFeedSnapshot.items)
            if (appendixSignals.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { appendixExpanded = !appendixExpanded }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "其余帮你留档的 ${appendixSignals.size} 条相关信号",
                                color = colors.inkMuted,
                                fontSize = 13.sp
                            )
                            Text(
                                text = if (appendixExpanded) "收起 ⌃" else "展开 ›",
                                color = colors.inkMuted,
                                fontSize = 12.5.sp
                            )
                        }
                        if (appendixExpanded) {
                            StartoVeilCard {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    appendixSignals.forEachIndexed { idx, sig ->
                                        if (idx > 0) HorizontalDivider(color = colors.line)
                                        val preview = sig.card.blocks
                                            .filterIsInstance<RichBlock.Paragraph>()
                                            .firstOrNull()?.text
                                            ?: sig.card.badge.orEmpty()
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onActionIntent(ActionIntent.AskAgent("展开聊聊这条信号：${sig.card.title}")) },
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(sig.card.title, color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                            Text(
                                                text = if (preview.isNotBlank()) "${sig.source.label} · $preview" else sig.source.label,
                                                color = colors.inkMuted,
                                                fontSize = 12.5.sp,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPrefSheet) {
        RoutinePreferenceSheet(
            watchRoutinePort = watchRoutinePort,
            onDismiss = { showPrefSheet = false }
        )
    }
}
