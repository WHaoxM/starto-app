package com.starto.android.surface.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.asset.StartoStarArc
import com.starto.android.designsystem.component.StartoChoiceCard
import com.starto.android.designsystem.component.StartoVeilCard
import com.starto.android.designsystem.component.blocks.RichCardView
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoRadius
import com.starto.domain.identity.IdentityProfilePort
import com.starto.domain.identity.UserFocus
import com.starto.domain.signal.*
import com.starto.protocol.card.ActionIntent
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    focus: UserFocus,
    identityProfilePort: IdentityProfilePort,
    signalFeedPort: SignalFeedPort,
    onAskAgent: (String) -> Unit
) {
    val feed by signalFeedPort.observeFeed().collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val colors = LocalStartoColors.current
    var feedbackTarget by remember { mutableStateOf<SignalBrief?>(null) }

    val primaryTrack = TrackPriorityPolicy.primaryTrackFor(focus)
    val visibleItems = remember(feed, focus) {
        val raw = feed?.items.orEmpty()
        raw.filter { it.track == primaryTrack }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        StartoStarArc(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 26.dp, y = (-28).dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(StartoRadius.Pill))
                            .background(colors.cobaltSoft)
                            .clickable {
                                val next = if (focus.stageKey == "school") {
                                    UserFocus("market", "求职冲刺", setOf("后端开发", "AI Agent"), focus.attributes)
                                } else {
                                    UserFocus("school", "校内破冰", setOf("大创"), focus.attributes)
                                }
                                scope.launch { identityProfilePort.updateFocus(next) }
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (focus.stageKey == "school") "校内破冰期 ⇄" else "求职冲刺期 ⇄",
                            color = colors.cobalt,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "${visibleItems.size} 条与你相关",
                        color = colors.inkMuted,
                        fontSize = 12.5.sp
                    )
                }
            }

            if (visibleItems.isEmpty()) {
                item {
                    StartoVeilCard {
                        Text(
                            text = "今天没有新的变化，安静专注手头的事就好。",
                            color = colors.inkSecondary,
                            fontSize = 14.5.sp
                        )
                    }
                }
            } else {
                items(visibleItems, key = { it.id }) { brief ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RichCardView(
                            card = brief.card,
                            onActionClick = { intent ->
                                if (intent is ActionIntent.AskAgent) onAskAgent(intent.prompt)
                            }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(brief.source.label, color = colors.inkMuted, fontSize = 12.sp)
                            Text(
                                text = "··· 反馈",
                                color = colors.inkMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable { feedbackTarget = brief }
                            )
                        }
                    }
                }
            }
        }
    }

    if (feedbackTarget != null) {
        val target = feedbackTarget!!
        ModalBottomSheet(
            onDismissRequest = { feedbackTarget = null },
            containerColor = colors.paper
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 12.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("这张卡片对你有帮助吗？", color = colors.ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
                val reasons = listOf(
                    "调整这张卡片" to SignalFeedbackReason.ADJUST,
                    "与我当前目标不符" to SignalFeedbackReason.IRRELEVANT,
                    "信息有误" to SignalFeedbackReason.INACCURATE,
                    "不感兴趣（隐藏）" to SignalFeedbackReason.NOT_INTERESTED
                )
                reasons.forEach { (label, reason) ->
                    StartoChoiceCard(
                        title = label,
                        selected = false,
                        onClick = {
                            scope.launch {
                                signalFeedPort.submitFeedback(SignalFeedback(target.id, reason, System.currentTimeMillis()))
                                feedbackTarget = null
                            }
                        }
                    )
                }
            }
        }
    }
}
