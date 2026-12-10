package com.starto.android.surface.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import com.starto.android.designsystem.asset.StartoAgentAvatar
import com.starto.android.designsystem.asset.StartoIcon
import com.starto.android.designsystem.asset.StartoVectorIcon
import com.starto.android.designsystem.component.*
import com.starto.android.designsystem.component.blocks.RichCardView
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoRadius
import com.starto.domain.agent.*
import com.starto.protocol.card.ActionIntent
import com.starto.protocol.card.ArtifactRef
import com.starto.protocol.knowledge.TreeMutation
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    agentName: String,
    agentChatPort: AgentChatPort,
    agentWorkspacePort: AgentWorkspacePort,
    isImeVisible: Boolean = false,
    onOpenSettings: () -> Unit,
    onOpenAgentProfile: () -> Unit = {},
    onOpenArtifact: (ArtifactRef) -> Unit,
    onActionIntent: (ActionIntent) -> Unit = {}
) {
    val thread by agentChatPort.observeThread("main_timeline").collectAsState(initial = null)
    val plusEntries by agentWorkspacePort.observeActionEntries("chat_plus").collectAsState(initial = emptyList())
    var input by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showPlusSheet by remember { mutableStateOf(false) }
    var expandedLongText by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val colors = LocalStartoColors.current
    val listState = rememberLazyListState()

    val allMessages = thread?.messages.orEmpty()
    val messages = remember(allMessages, searchQuery) {
        if (searchQuery.isBlank()) allMessages
        else allMessages.filter { msg ->
            when (msg) {
                is ChatMessage.User -> msg.text.contains(searchQuery, ignoreCase = true)
                is ChatMessage.Assistant -> msg.parts.any {
                    it is MessagePart.MarkdownText && it.text.contains(searchQuery, ignoreCase = true)
                }
            }
        }
    }
    val isAtBottom by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= (listState.layoutInfo.totalItemsCount - 2).coerceAtLeast(0)
        }
    }

    var lastMessageCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(messages.size) {
        if (messages.size > lastMessageCount) {
            // On initial load with only 1 proactive message (+ Clarify card), keep top of first message visible
            if (lastMessageCount > 0 || messages.size > 1) {
                val targetIndex = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(messages.size - 1)
                if (lastMessageCount == 0 || isAtBottom) {
                    listState.scrollToItem(targetIndex)
                }
            }
        }
        lastMessageCount = messages.size
    }

    fun sendPrompt(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        scope.launch {
            agentChatPort.sendMessage("main_timeline", trimmed, emptyList(), "m_${System.currentTimeMillis()}").collect()
        }
    }

    Box(modifier = Modifier.fillMaxSize().padding(bottom = if (isImeVisible) 4.dp else 104.dp)) {
        // 1. Scrollable message stream spanning full height behind the floating top bar
        Box(modifier = Modifier.fillMaxSize().padding(bottom = 66.dp)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = if (showSearch) 128.dp else 76.dp,
                    bottom = 14.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    when (msg) {
                        is ChatMessage.User -> {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 285.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(colors.ink)
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(msg.text, color = colors.paper, fontSize = 15.sp, lineHeight = 22.sp)
                                }
                            }
                        }
                        is ChatMessage.Assistant -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                StartoVeilCard {
                                    msg.parts.forEachIndexed { i, part ->
                                        if (i > 0) Spacer(modifier = Modifier.height(10.dp))
                                        when (part) {
                                            is MessagePart.MarkdownText -> {
                                                val isLong = part.text.length > 220
                                                Text(
                                                    text = part.text,
                                                    color = colors.ink,
                                                    fontSize = 15.sp,
                                                    lineHeight = 23.sp,
                                                    maxLines = if (isLong) 7 else Int.MAX_VALUE,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (isLong) {
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = "查看更多",
                                                        color = colors.cobalt,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.clickable { expandedLongText = part.text }
                                                    )
                                                }
                                            }
                                            is MessagePart.InlineCard -> RichCardView(
                                                card = part.richCard,
                                                onActionClick = { intent ->
                                                    if (intent is ActionIntent.AskAgent) sendPrompt(intent.prompt)
                                                    else onActionIntent(intent)
                                                }
                                            )
                                            is MessagePart.Artifact -> {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(StartoRadius.InnerCard))
                                                        .background(colors.cobaltSoft)
                                                        .clickable { onOpenArtifact(part.ref) }
                                                        .padding(14.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text("深度报告", color = colors.cobalt, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                                        part.ref.readMinutes?.let {
                                                            Text("约 $it 分钟阅读 ›", color = colors.cobalt, fontSize = 11.5.sp)
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(part.ref.title, color = colors.ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Text(part.ref.summary, color = colors.inkSecondary, fontSize = 12.5.sp)
                                                }
                                            }
                                            else -> Unit
                                        }
                                    }
                                }

                                // Proactive routine attribution tag (matching TodayAI screenshot)
                                val origin = msg.origin
                                if (origin is MessageOrigin.ProactiveRoutine) {
                                    Text(
                                        text = "✦ 来自任务：${origin.routineTitle} ›",
                                        color = colors.inkMuted,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }

                                // Quick action pills below assistant bubble
                                if (msg.quickActions.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(start = 4.dp)
                                    ) {
                                        msg.quickActions.forEach { act ->
                                            Text(
                                                text = act.label,
                                                color = colors.ink,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(StartoRadius.Pill))
                                                    .background(colors.cardSurfaceFallback)
                                                    .border(BorderStroke(0.6.dp, colors.line), RoundedCornerShape(StartoRadius.Pill))
                                                    .clickable {
                                                        val intent = act.intent
                                                        if (intent is ActionIntent.AskAgent) sendPrompt(intent.prompt)
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Pending Interrupt (ClarifyQuestionCard or ApprovalPromptCard)
                thread?.pendingInterrupt?.let { interrupt ->
                    item(key = interrupt.interruptId) {
                        when (interrupt) {
                            is AgentInterrupt.Clarify -> ClarifyQuestionCard(
                                question = interrupt.question,
                                onSubmit = { chosen ->
                                    scope.launch {
                                        agentChatPort.resumeInterrupt("main_timeline", interrupt.interruptId, chosen).collect()
                                    }
                                }
                            )
                            is AgentInterrupt.Approval -> ApprovalPromptCard(
                                payload = interrupt.payload,
                                onApprove = {
                                    scope.launch {
                                        agentChatPort.resumeInterrupt("main_timeline", interrupt.interruptId, "已确认写入成长档案").collect()
                                    }
                                },
                                onReject = {
                                    scope.launch {
                                        agentChatPort.resumeInterrupt("main_timeline", interrupt.interruptId, "已取消本次修改").collect()
                                    }
                                }
                            )
                            is AgentInterrupt.DeviceTool -> Unit
                        }
                    }
                }

                // Minimal loading indicator (no verbose Reasoning/Thinking UI)
                if (thread?.status == RunStatus.RUNNING) {
                    item {
                        StartoVeilCard {
                            Text("${agentName}正在整理…", color = colors.inkMuted, fontSize = 14.sp)
                        }
                    }
                }
            }

            // Smart Auto-Scroll floating ↓ button
            if (!isAtBottom && messages.size > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = 12.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.cardSurfaceFallback)
                        .border(BorderStroke(0.8.dp, colors.line), CircleShape)
                        .clickable {
                            scope.launch {
                                listState.animateScrollToItem((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("↓", color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2. Prototype floating top bar with soft warm-paper top fade scrim (#tab-chat::after)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to colors.paper,
                        0.68f to colors.paper.copy(alpha = 0.88f),
                        1.0f to Color.Transparent
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StartoCircleIconButton(
                    icon = StartoIcon.GEAR,
                    contentDescription = "设置",
                    onClick = onOpenSettings
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onOpenAgentProfile() }
                ) {
                    StartoAgentAvatar(size = 38.dp)
                    Box(
                        modifier = Modifier
                            .offset(y = (-8).dp)
                            .shadow(
                                elevation = 4.dp,
                                shape = RoundedCornerShape(StartoRadius.Pill),
                                ambientColor = Color(0x1C161A2B),
                                spotColor = Color(0x1C161A2B)
                            )
                            .clip(RoundedCornerShape(StartoRadius.Pill))
                            .background(if (colors.isDark) Color(0xE6262C44) else Color(0xEBFFFFFF))
                            .border(BorderStroke(0.6.dp, colors.glassRim), RoundedCornerShape(StartoRadius.Pill))
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = agentName,
                            color = colors.ink,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                StartoCircleIconButton(
                    icon = StartoIcon.SEARCH,
                    contentDescription = "搜索对话",
                    onClick = { showSearch = !showSearch; if (!showSearch) searchQuery = "" }
                )
            }

            if (showSearch) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(StartoRadius.Pill))
                        .background(colors.cardSurfaceFallback)
                        .border(BorderStroke(0.8.dp, colors.line), RoundedCornerShape(StartoRadius.Pill))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.ink, fontSize = 14.sp),
                        cursorBrush = SolidColor(colors.amber),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) Text("搜索历史对话内容…", color = colors.inkMuted, fontSize = 14.sp)
                            inner()
                        }
                    )
                }
            }
        }

        // 3. Prototype floating frosted pill composer (+ / 发送消息，或随手丢进来... / mic or .rb.ready send)
        val composerShape = RoundedCornerShape(StartoRadius.Pill)
        val hasText = input.isNotBlank()
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .height(52.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = composerShape,
                    ambientColor = Color(0x18161A2B),
                    spotColor = Color(0x18161A2B)
                )
                .clip(composerShape)
                .background(if (colors.isDark) Color(0xCC22273B) else Color(0xEBFFFFFF))
                .border(BorderStroke(0.7.dp, colors.glassRim), composerShape)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { showPlusSheet = true },
                contentAlignment = Alignment.Center
            ) {
                StartoVectorIcon(icon = StartoIcon.PLUS, tint = colors.ink, size = 19.dp)
            }

            BasicTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                textStyle = TextStyle(color = colors.ink, fontSize = 15.sp),
                cursorBrush = SolidColor(colors.amber),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (input.isEmpty()) {
                        Text("发送消息，或随手丢进来...", color = colors.inkMuted, fontSize = 15.sp)
                    }
                    inner()
                }
            )

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (hasText) colors.ink else Color.Transparent)
                    .clickable {
                        if (hasText) {
                            val t = input
                            input = ""
                            sendPrompt(t)
                        } else {
                            showPlusSheet = true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                StartoVectorIcon(
                    icon = if (hasText) StartoIcon.SEND else StartoIcon.MIC,
                    tint = if (hasText) colors.paper else colors.ink,
                    size = if (hasText) 16.dp else 19.dp
                )
            }
        }
    }

    // 1:1 prototype #plusSheet: camera + photo hint grid + ActionEntries from AgentWorkspacePort
    if (showPlusSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPlusSheet = false },
            containerColor = colors.paper
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 8.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("添加到对话", color = colors.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("全部照片", color = colors.cobalt, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                }

                // Prototype .media-grid: left camera square + right photo hint card (from chat_plus ActionEntry)
                val cameraEntry = plusEntries.firstOrNull { it.id == "plus_camera" }
                val listEntries = plusEntries.filterNot { it.id == "plus_camera" }
                if (cameraEntry != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.cardSurfaceFallback)
                                .border(BorderStroke(0.7.dp, colors.line), RoundedCornerShape(20.dp))
                                .clickable {
                                    showPlusSheet = false
                                    if (cameraEntry.intent is ActionIntent.AskAgent) sendPrompt((cameraEntry.intent as ActionIntent.AskAgent).prompt)
                                    else onActionIntent(cameraEntry.intent)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            StartoVectorIcon(icon = StartoIcon.CAMERA, tint = colors.ink, size = 24.dp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(colors.cardSurfaceFallback)
                                .border(BorderStroke(0.7.dp, colors.line), RoundedCornerShape(20.dp))
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = cameraEntry.subtitle.orEmpty(),
                                color = colors.inkSecondary,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                listEntries.forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                showPlusSheet = false
                                if (entry.intent is ActionIntent.AskAgent) sendPrompt((entry.intent as ActionIntent.AskAgent).prompt)
                                else onActionIntent(entry.intent)
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StartoVectorIcon(
                            icon = com.starto.android.designsystem.asset.resolveStartoIcon(entry.iconKey),
                            tint = colors.ink,
                            size = 20.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(entry.title, color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            if (!entry.subtitle.isNullOrBlank()) {
                                Text(entry.subtitle!!, color = colors.inkMuted, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    // Long bubble clean reader overlay
    if (expandedLongText != null) {
        ModalBottomSheet(
            onDismissRequest = { expandedLongText = null },
            containerColor = colors.paper
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(expandedLongText!!, color = colors.ink, fontSize = 15.5.sp, lineHeight = 25.sp)
                StartoPillButton(label = "关闭阅读", primary = false, onClick = { expandedLongText = null }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/**
 * 1:1 reproduction of prototype Chat Clarify card:
 * Prompt + "单选" + soft warm-beige rounded option rows with circular radio outline on the right + compact left "提交" pill.
 */
@Composable
private fun ClarifyQuestionCard(
    question: ClarifyQuestion,
    onSubmit: (String) -> Unit
) {
    val colors = LocalStartoColors.current
    var selected by remember { mutableStateOf<String?>(null) }

    StartoVeilCard {
        Text(question.prompt, color = colors.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Medium, lineHeight = 23.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(if (question.multiSelect) "多选" else "单选", color = colors.inkMuted, fontSize = 12.5.sp)
        Spacer(modifier = Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            question.options.forEach { opt ->
                val isSelected = selected == opt
                val rowShape = RoundedCornerShape(18.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(
                            if (isSelected) colors.cobaltSoft
                            else if (colors.isDark) Color(0x14FFFFFF) else Color(0xFFF3EFE6)
                        )
                        .clickable { selected = opt }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(opt, color = colors.ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(21.dp)
                            .clip(CircleShape)
                            .border(
                                BorderStroke(if (isSelected) 6.dp else 1.4.dp, if (isSelected) colors.ink else colors.inkMuted),
                                CircleShape
                            )
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        val canSubmit = selected != null
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(StartoRadius.Pill))
                .background(if (canSubmit) colors.ink else if (colors.isDark) Color(0x22FFFFFF) else Color(0xFFE7E4DC))
                .clickable(enabled = canSubmit) { selected?.let(onSubmit) }
                .padding(horizontal = 22.dp, vertical = 9.dp)
        ) {
            Text(
                text = "提交",
                color = if (canSubmit) colors.paper else colors.inkMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ApprovalPromptCard(
    payload: ApprovalPayload,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val colors = LocalStartoColors.current
    val (badge, summary, diffText) = when (payload) {
        is ApprovalPayload.ArchiveChange -> {
            val firstDiff = payload.proposal.mutations
                .filterIsInstance<TreeMutation.UpdateDocDiff>()
                .firstOrNull()?.unifiedDiff
            Triple("档案写入确认", payload.proposal.summary, firstDiff)
        }
        is ApprovalPayload.McpWrite -> Triple("工具执行确认", payload.request.summary, null)
        is ApprovalPayload.SkillUpgrade -> Triple("Skill 进化提案", payload.proposal.rationale, payload.proposal.patchDiff)
    }

    StartoVeilCard {
        Text(badge, color = colors.amber, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        Text(summary, color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp)
        if (!diffText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            StartoInlineDiff(unifiedDiff = diffText)
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StartoPillButton(label = "暂不修改", primary = false, onClick = onReject, modifier = Modifier.weight(1f))
            StartoPillButton(label = "确认写入", primary = true, onClick = onApprove, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun ArtifactReaderOverlay(
    artifact: ArtifactRef,
    onSaveToArchive: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalStartoColors.current
    var personalNote by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.paper)
            .padding(22.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StartoPillButton(label = "关闭", primary = false, onClick = onClose)
            artifact.readMinutes?.let {
                Text("约 $it 分钟阅读", color = colors.inkMuted, fontSize = 12.5.sp)
            }
        }

        Text(artifact.title, color = colors.ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif, lineHeight = 32.sp)
        Text(artifact.summary, color = colors.inkSecondary, fontSize = 15.sp, lineHeight = 24.sp)

        if (artifact.bodyMarkdown.isNotBlank()) {
            StartoVeilCard {
                Text("正文内容", color = colors.cobalt, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = artifact.bodyMarkdown,
                    color = colors.ink,
                    fontSize = 14.5.sp,
                    lineHeight = 23.sp
                )
            }
        }

        OutlinedTextField(
            value = personalNote,
            onValueChange = { personalNote = it },
            label = { Text("随手记一句备注") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        )

        Spacer(modifier = Modifier.weight(1f))
        StartoPillButton(
            label = if (saved) "已发起归档提案 ✓" else "一键存入成长档案",
            primary = true,
            enabled = !saved,
            onClick = {
                saved = true
                onSaveToArchive()
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
