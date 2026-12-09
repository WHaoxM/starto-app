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
    onOpenArtifact: (ArtifactRef) -> Unit
) {
    val thread by agentChatPort.observeThread("main_timeline").collectAsState(initial = null)
    var input by remember { mutableStateOf("") }
    var showPlusSheet by remember { mutableStateOf(false) }
    var expandedLongText by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val colors = LocalStartoColors.current
    val listState = rememberLazyListState()

    val messages = thread?.messages.orEmpty()
    val isAtBottom by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= (listState.layoutInfo.totalItemsCount - 2).coerceAtLeast(0)
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && isAtBottom) {
            listState.animateScrollToItem((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
        }
    }

    fun sendPrompt(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        scope.launch {
            agentChatPort.sendMessage("main_timeline", trimmed, emptyList(), "m_${System.currentTimeMillis()}").collect()
        }
    }

    Box(modifier = Modifier.fillMaxSize().padding(bottom = 82.dp)) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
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
                if (!isAtBottom && messages.isNotEmpty()) {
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

            // Bottom composer bar (+ button + text field + send)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(StartoRadius.Pill))
                    .background(colors.cardSurfaceFallback)
                    .border(BorderStroke(0.8.dp, colors.line), RoundedCornerShape(StartoRadius.Pill))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.paperSecondary)
                        .clickable { showPlusSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", color = colors.ink, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("发消息给${agentName}…", color = colors.inkMuted, fontSize = 14.5.sp) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.paper.copy(alpha = 0f),
                        unfocusedBorderColor = colors.paper.copy(alpha = 0f)
                    )
                )

                StartoPillButton(
                    label = "发送",
                    primary = true,
                    enabled = input.isNotBlank(),
                    onClick = {
                        val t = input
                        input = ""
                        sendPrompt(t)
                    }
                )
            }
        }
    }

    // Plus attachment bottom sheet (matching prototype #plusSheet)
    if (showPlusSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPlusSheet = false },
            containerColor = colors.paper
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 10.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("添加到对话", color = colors.ink, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
                val quickActions = listOf(
                    Triple("拍双选会海报 / 课设截图", "提取岗位要求或 STAR 项目亮点", "帮我把这张课程设计结构图整理成 STAR 经历描述"),
                    Triple("上传 PDF 简历", "对照经历库检查差异，不直接覆盖", "帮我核对简历 v2 和经历库的差异，生成合并确认卡"),
                    Triple("10 分钟轻量面试拷打", "只追问事实细节，不打分", "请针对我经历库里的「代码仓库问答 Agent」，用 10 分钟轻量追问帮我过一遍检索与切片细节"),
                    Triple("投喂校园墙 / 私群线索", "提取要点并脱敏归档", "我想投喂一条校园墙/私群消息，帮我提取要点并脱敏归档")
                )
                quickActions.forEach { (title, sub, prompt) ->
                    StartoChoiceCard(
                        title = title,
                        subtitle = sub,
                        selected = false,
                        onClick = {
                            showPlusSheet = false
                            sendPrompt(prompt)
                        }
                    )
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

@Composable
private fun ClarifyQuestionCard(
    question: ClarifyQuestion,
    onSubmit: (String) -> Unit
) {
    val colors = LocalStartoColors.current
    var selected by remember { mutableStateOf<String?>(null) }

    StartoVeilCard {
        Text(question.prompt, color = colors.ink, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp)
        Text(if (question.multiSelect) "多选" else "单选 · 帮我确认一下", color = colors.inkMuted, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            question.options.forEach { opt ->
                StartoChoiceCard(
                    title = opt,
                    selected = selected == opt,
                    onClick = { selected = opt }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        StartoPillButton(
            label = "提交确认",
            primary = true,
            enabled = selected != null,
            onClick = { selected?.let(onSubmit) },
            modifier = Modifier.fillMaxWidth()
        )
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

        StartoVeilCard {
            Text("核心拆解与准备清单", color = colors.cobalt, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "1. 重点突出「代码仓库问答 Agent」的 Tree-sitter 切片与 62%→84% 召回率提升。\n2. 补齐 Redis 缓存穿透/击穿/雪崩高频追问（错题本已有笔记）。\n3. 准备 1 个两周内可演示的真实部署案例，不编造高并发指标。",
                color = colors.ink,
                fontSize = 14.5.sp,
                lineHeight = 23.sp
            )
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
