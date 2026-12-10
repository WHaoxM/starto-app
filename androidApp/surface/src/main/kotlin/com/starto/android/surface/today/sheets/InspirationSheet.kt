package com.starto.android.surface.today.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.asset.StartoIcon
import com.starto.android.designsystem.asset.StartoVectorIcon
import com.starto.android.designsystem.asset.resolveStartoIcon
import com.starto.android.designsystem.component.StartoCircleIconButton
import com.starto.android.designsystem.component.StartoVeilCard
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoRadius
import com.starto.domain.agent.AgentWorkspacePort
import com.starto.protocol.card.ActionIntent

/**
 * 1:1 reproduction of prototype #inspSheet (灵感):
 * Eye icon + "灵感" + X close header, horizontal category pills, and ActionEntry list from AgentWorkspacePort.
 * Zero hardcoded inspiration items.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InspirationSheet(
    agentWorkspacePort: AgentWorkspacePort,
    onActionIntent: (ActionIntent) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalStartoColors.current
    val entries by agentWorkspacePort.observeActionEntries("inspiration").collectAsState(initial = emptyList())
    val groups = remember(entries) { entries.map { it.group }.distinct() }
    var activeGroup by remember(groups) { mutableStateOf(groups.firstOrNull().orEmpty()) }
    val visibleEntries = remember(entries, activeGroup) {
        if (activeGroup.isBlank()) entries else entries.filter { it.group == activeGroup }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.paper
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Prototype .insp-hd: eye button + centered title + X close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StartoCircleIconButton(icon = StartoIcon.EYE, contentDescription = "筛选", onClick = {
                    if (groups.isNotEmpty()) {
                        val nextIdx = (groups.indexOf(activeGroup) + 1) % groups.size
                        activeGroup = groups[nextIdx]
                    }
                })
                Text("灵感", color = colors.ink, fontSize = 17.5.sp, fontWeight = FontWeight.SemiBold)
                StartoCircleIconButton(icon = StartoIcon.CLOSE, contentDescription = "关闭", onClick = onDismiss)
            }

            // Horizontal scrollable category pills (#inspPills)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                groups.forEach { grp ->
                    val selected = grp == activeGroup
                    val shape = RoundedCornerShape(StartoRadius.Pill)
                    Box(
                        modifier = Modifier
                            .clip(shape)
                            .background(if (selected) colors.ink else colors.cardSurfaceFallback)
                            .border(BorderStroke(0.7.dp, if (selected) colors.ink else colors.glassRim), shape)
                            .clickable { activeGroup = grp }
                            .padding(horizontal = 15.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = grp,
                            color = if (selected) colors.paper else colors.inkSecondary,
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }

            if (activeGroup.isNotBlank()) {
                Text(activeGroup, color = colors.inkMuted, fontSize = 12.5.sp, modifier = Modifier.padding(start = 4.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                visibleEntries.forEach { entry ->
                    StartoVeilCard(
                        modifier = Modifier.clickable {
                            onDismiss()
                            onActionIntent(entry.intent)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.cobaltSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                StartoVectorIcon(
                                    icon = resolveStartoIcon(entry.iconKey),
                                    tint = colors.cobalt,
                                    size = 19.dp
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(entry.title, color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                if (!entry.subtitle.isNullOrBlank()) {
                                    Text(entry.subtitle!!, color = colors.inkMuted, fontSize = 12.5.sp, lineHeight = 18.sp)
                                }
                            }
                            Text("›", color = colors.inkMuted, fontSize = 18.sp)
                        }
                    }
                }
            }
        }
    }
}
