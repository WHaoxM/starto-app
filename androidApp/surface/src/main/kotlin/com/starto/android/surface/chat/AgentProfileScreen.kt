package com.starto.android.surface.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.asset.StartoAgentAvatar
import com.starto.android.designsystem.asset.StartoIcon
import com.starto.android.designsystem.component.StartoCircleIconButton
import com.starto.android.designsystem.component.StartoSegmentedControl
import com.starto.android.designsystem.component.StartoVeilCard
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoRadius
import com.starto.android.designsystem.token.StartoSerifFont
import com.starto.domain.agent.AgentWorkspacePort
import com.starto.domain.agent.JournalKind
import com.starto.domain.signal.WatchRoutinePort
import com.starto.protocol.card.ActionIntent
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 1:1 reproduction of prototype #agentScr:
 * Big Agent avatar + companion date (formatted from joinedAtEpochMs) + 3-segment switcher (动态 / 定时 / 日记).
 * Zero hardcoded items — purely driven by AgentWorkspacePort & WatchRoutinePort.
 */
@Composable
fun AgentProfileScreen(
    agentName: String,
    nickname: String,
    joinedAtEpochMs: Long,
    agentWorkspacePort: AgentWorkspacePort,
    watchRoutinePort: WatchRoutinePort,
    onActionIntent: (ActionIntent) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalStartoColors.current
    val scope = rememberCoroutineScope()
    val journal by agentWorkspacePort.observeJournal().collectAsState(initial = emptyList())
    val routines by watchRoutinePort.observeRoutines().collectAsState(initial = emptyList())
    var selectedTab by remember { mutableIntStateOf(0) }

    val companionLabel = remember(joinedAtEpochMs, nickname) {
        val sdf = SimpleDateFormat("yyyy 年 M 月 d 日", Locale.CHINA)
        "从 ${sdf.format(Date(joinedAtEpochMs))}起陪伴$nickname"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .padding(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StartoCircleIconButton(icon = StartoIcon.BACK, contentDescription = "返回", onClick = onBack)
            Spacer(modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.size(40.dp))
        }

        // Prototype .agent-hero
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StartoAgentAvatar(size = 78.dp)
            Text(agentName, color = colors.ink, fontSize = 25.sp, fontWeight = FontWeight.Bold, fontFamily = StartoSerifFont)
            Text(companionLabel, color = colors.inkMuted, fontSize = 13.sp)
        }

        // Prototype 3-segment pill: 动态 / 定时 / 日记
        StartoSegmentedControl(
            options = listOf("动态", "定时", "日记"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it }
        )

        when (selectedTab) {
            0 -> {
                val activities = journal.filter { it.kind == JournalKind.ACTIVITY }
                activities.forEach { entry ->
                    val timeStr = remember(entry.createdAtEpochMs) {
                        SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(entry.createdAtEpochMs))
                    }
                    StartoVeilCard(
                        modifier = Modifier.clickable(enabled = entry.intent != null) {
                            entry.intent?.let { onActionIntent(it) }
                        }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.title, color = colors.ink, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(timeStr, color = colors.inkMuted, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(entry.body, color = colors.inkSecondary, fontSize = 13.5.sp, lineHeight = 21.sp)
                    }
                }
            }

            1 -> {
                routines.forEach { routine ->
                    StartoVeilCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(routine.title, color = colors.ink, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                                Text(routine.cadenceLabel, color = colors.inkMuted, fontSize = 12.5.sp)
                            }
                            Switch(
                                checked = routine.enabled,
                                onCheckedChange = { enabled ->
                                    scope.launch { watchRoutinePort.setRoutineEnabled(routine.id, enabled) }
                                }
                            )
                        }
                        if (!routine.lastRunSummary.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(routine.lastRunSummary!!, color = colors.inkSecondary, fontSize = 13.sp)
                        }
                    }
                }
            }

            2 -> {
                val diaries = journal.filter { it.kind == JournalKind.DIARY }
                diaries.forEach { entry ->
                    val monthStr = remember(entry.createdAtEpochMs) {
                        SimpleDateFormat("M月", Locale.CHINA).format(Date(entry.createdAtEpochMs))
                    }
                    val dayStr = remember(entry.createdAtEpochMs) {
                        SimpleDateFormat("d", Locale.CHINA).format(Date(entry.createdAtEpochMs))
                    }
                    StartoVeilCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(StartoRadius.InnerCard))
                                    .background(colors.amberSoft)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(monthStr, color = colors.amber, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                Text(dayStr, color = colors.ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = StartoSerifFont)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(entry.title, color = colors.ink, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                                Text(entry.body, color = colors.inkSecondary, fontSize = 13.5.sp, lineHeight = 21.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
