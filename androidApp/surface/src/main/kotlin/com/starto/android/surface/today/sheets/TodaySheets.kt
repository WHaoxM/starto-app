package com.starto.android.surface.today.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.asset.StartoIcon
import com.starto.android.designsystem.component.*
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoRadius
import com.starto.domain.signal.WatchRoutine
import com.starto.domain.signal.WatchRoutinePort
import kotlinx.coroutines.launch

/**
 * 1:1 reproduction of prototype #prefSheet (编辑早晚报), bound directly to WatchRoutinePort.
 * Zero hardcoded prompt/chip data — everything comes from WatchRoutine entities.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoutinePreferenceSheet(
    watchRoutinePort: WatchRoutinePort,
    onDismiss: () -> Unit
) {
    val colors = LocalStartoColors.current
    val scope = rememberCoroutineScope()
    val allRoutines by watchRoutinePort.observeRoutines().collectAsState(initial = emptyList())
    val briefRoutines = remember(allRoutines) {
        allRoutines.filter { it.id == "brief_am" || it.id == "brief_pm" }.ifEmpty { allRoutines.take(2) }
    }

    var selectedIdx by remember { mutableIntStateOf(0) }
    val current = briefRoutines.getOrNull(selectedIdx)

    var promptText by remember(current?.id) { mutableStateOf(current?.prompt.orEmpty()) }
    var pushEnabled by remember(current?.id) { mutableStateOf(current?.enabled ?: true) }
    val hasChanges = current != null && (promptText != current.prompt || pushEnabled != current.enabled)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.paper
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.size(36.dp))
                Text("编辑早晚报", color = colors.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                StartoCircleIconButton(icon = StartoIcon.CLOSE, contentDescription = "关闭", onClick = onDismiss)
            }

            if (briefRoutines.size >= 2) {
                StartoSegmentedControl(
                    options = briefRoutines.map { it.title },
                    selectedIndex = selectedIdx,
                    onSelect = { selectedIdx = it }
                )
            }

            if (current != null) {
                Text("内容偏好", color = colors.ink, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)

                // Frosted 2000-char natural language preference box (.pref-box)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 128.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (colors.isDark) Color(0x88242A40) else Color(0xD9FFFFFF))
                        .border(BorderStroke(0.7.dp, colors.glassRim), RoundedCornerShape(24.dp))
                        .padding(16.dp)
                ) {
                    BasicTextField(
                        value = promptText,
                        onValueChange = { if (it.length <= 2000) promptText = it },
                        textStyle = TextStyle(color = colors.ink, fontSize = 15.sp, lineHeight = 24.sp),
                        cursorBrush = SolidColor(colors.amber),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 22.dp),
                        decorationBox = { inner ->
                            if (promptText.isEmpty()) {
                                Text("用自然语言告诉我，希望简报重点帮你看什么…", color = colors.inkMuted, fontSize = 14.5.sp)
                            }
                            inner()
                        }
                    )
                    Text(
                        text = "${promptText.length} / 2000",
                        color = colors.inkMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )
                }

                if (current.suggestedTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        current.suggestedTags.forEach { tag ->
                            val included = promptText.contains(tag)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(StartoRadius.Pill))
                                    .background(if (included) colors.cobaltSoft else colors.paperSecondary)
                                    .clickable {
                                        if (!included) {
                                            promptText = if (promptText.isBlank()) tag else "$promptText；关注 $tag"
                                        }
                                    }
                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = if (included) "✓ $tag" else "+ $tag",
                                    color = if (included) colors.cobalt else colors.inkSecondary,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }

                Text("通知", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                StartoVeilCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("开启推送", color = colors.ink, fontSize = 15.sp)
                        Switch(checked = pushEnabled, onCheckedChange = { pushEnabled = it })
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.line)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("推送时间", color = colors.ink, fontSize = 15.sp)
                        Text("每天 ${current.scheduleTime.hhmm}  ›", color = colors.inkMuted, fontSize = 14.sp)
                    }
                }

                Text(
                    text = "保存后，从下一次${current.title}起生效",
                    color = colors.inkMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                StartoPillButton(
                    label = "保存更改",
                    primary = true,
                    enabled = hasChanges,
                    onClick = {
                        scope.launch {
                            watchRoutinePort.updateRoutine(
                                routineId = current.id,
                                prompt = promptText,
                                scheduleTime = current.scheduleTime,
                                enabled = pushEnabled
                            )
                            onDismiss()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                )
            }
        }
    }
}
