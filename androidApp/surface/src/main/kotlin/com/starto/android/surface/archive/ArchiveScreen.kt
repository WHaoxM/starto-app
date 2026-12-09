package com.starto.android.surface.archive

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.component.StartoInlineDiff
import com.starto.android.designsystem.component.StartoPillButton
import com.starto.android.designsystem.component.StartoVeilCard
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoRadius
import com.starto.domain.memory.*
import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.common.WikiPath
import kotlinx.coroutines.launch

sealed interface ArchiveRoute {
    data object Root : ArchiveRoute
    data object UserUnderstandingDetail : ArchiveRoute
    data object ResumeWorkspaceDetail : ArchiveRoute
    data class FolderDetail(val folder: ArchiveFolder) : ArchiveRoute
}

@Composable
fun ArchiveScreen(
    nickname: String,
    archiveWorkspacePort: ArchiveWorkspacePort,
    resumeBranchPort: ResumeBranchPort,
    onAskAgent: (String) -> Unit
) {
    var route by remember { mutableStateOf<ArchiveRoute>(ArchiveRoute.Root) }

    when (val current = route) {
        ArchiveRoute.Root -> ArchiveRootView(
            nickname = nickname,
            archiveWorkspacePort = archiveWorkspacePort,
            onOpenUnderstanding = { route = ArchiveRoute.UserUnderstandingDetail },
            onOpenFolder = { folder ->
                route = if (folder.semanticTag == "resume") {
                    ArchiveRoute.ResumeWorkspaceDetail
                } else {
                    ArchiveRoute.FolderDetail(folder)
                }
            }
        )
        ArchiveRoute.UserUnderstandingDetail -> UserUnderstandingScreen(
            nickname = nickname,
            archiveWorkspacePort = archiveWorkspacePort,
            onBack = { route = ArchiveRoute.Root }
        )
        ArchiveRoute.ResumeWorkspaceDetail -> ResumeWorkspaceScreen(
            nickname = nickname,
            resumeBranchPort = resumeBranchPort,
            onAskAgent = onAskAgent,
            onBack = { route = ArchiveRoute.Root }
        )
        is ArchiveRoute.FolderDetail -> FolderDetailScreen(
            folder = current.folder,
            archiveWorkspacePort = archiveWorkspacePort,
            onAskAgent = onAskAgent,
            onBack = { route = ArchiveRoute.Root }
        )
    }
}

@Composable
private fun ArchiveRootView(
    nickname: String,
    archiveWorkspacePort: ArchiveWorkspacePort,
    onOpenUnderstanding: () -> Unit,
    onOpenFolder: (ArchiveFolder) -> Unit
) {
    val understanding by archiveWorkspacePort.observeUserUnderstanding().collectAsState(initial = null)
    val folders by archiveWorkspacePort.observeFolders().collectAsState(initial = emptyList())
    val colors = LocalStartoColors.current
    val scope = rememberCoroutineScope()
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        understanding?.let { u ->
            item {
                StartoVeilCard(modifier = Modifier.clickable { onOpenUnderstanding() }) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("♛ 我对${nickname}的了解", color = colors.amber, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        Text("查看 / 编辑 ›", color = colors.inkMuted, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = u.content,
                        color = colors.ink,
                        fontSize = 14.5.sp,
                        lineHeight = 22.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${folders.size} 个档案文件夹（/wiki/）", color = colors.inkMuted, fontSize = 12.5.sp)
                Text(
                    text = "+ 新建文件夹",
                    color = colors.cobalt,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { showNewFolderDialog = true }
                )
            }
        }

        items(folders.chunked(2)) { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { folder ->
                    StartoVeilCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenFolder(folder) }
                    ) {
                        Text(folder.title, color = colors.ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(folder.subtitle, color = colors.inkSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("${folder.itemCount} 条 ›", color = colors.cobalt, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = colors.paper,
            title = { Text("新建档案文件夹", color = colors.ink, fontFamily = FontFamily.Serif) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    placeholder = { Text("例如：2026-秋招复盘") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = newFolderName.trim()
                    if (name.isNotEmpty()) {
                        scope.launch {
                            archiveWorkspacePort.createFolder(
                                path = WikiPath("/wiki/custom-${System.currentTimeMillis()}"),
                                title = name,
                                token = ApprovalToken("user_manual_folder")
                            )
                        }
                        newFolderName = ""
                        showNewFolderDialog = false
                    }
                }) { Text("创建", color = colors.cobalt) }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("取消", color = colors.inkMuted) }
            }
        )
    }
}

@Composable
private fun UserUnderstandingScreen(
    nickname: String,
    archiveWorkspacePort: ArchiveWorkspacePort,
    onBack: () -> Unit
) {
    val understanding by archiveWorkspacePort.observeUserUnderstanding().collectAsState(initial = null)
    val colors = LocalStartoColors.current
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(false) }
    var draft by remember(understanding) { mutableStateOf(understanding?.content.orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .padding(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StartoPillButton(label = "返回", primary = false, onClick = onBack)
            StartoPillButton(
                label = if (editing) "保存" else "编辑",
                primary = editing,
                onClick = {
                    if (editing) {
                        scope.launch {
                            archiveWorkspacePort.updateUserUnderstanding(draft, ApprovalToken("user_edit_about"))
                            editing = false
                        }
                    } else {
                        editing = true
                    }
                }
            )
        }

        StartoVeilCard {
            Text("♛ 我对${nickname}的了解", color = colors.amber, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(10.dp))
            if (editing) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp),
                    shape = RoundedCornerShape(16.dp)
                )
            } else {
                Text(
                    text = understanding?.content.orEmpty(),
                    color = colors.ink,
                    fontSize = 15.sp,
                    lineHeight = 24.sp
                )
            }
            if (understanding?.previousRevisionId != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "↺ 回滚到上一版",
                    color = colors.cobalt,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        scope.launch {
                            archiveWorkspacePort.rollbackUserUnderstanding()
                            editing = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun FolderDetailScreen(
    folder: ArchiveFolder,
    archiveWorkspacePort: ArchiveWorkspacePort,
    onAskAgent: (String) -> Unit,
    onBack: () -> Unit
) {
    val items by archiveWorkspacePort.observeFolderItems(folder.path).collectAsState(initial = emptyList())
    val colors = LocalStartoColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StartoPillButton(label = "返回", primary = false, onClick = onBack)
                Column {
                    Text(folder.title, color = colors.ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
                    Text(folder.path.value, color = colors.inkMuted, fontSize = 12.sp)
                }
            }
        }

        if (items.isEmpty()) {
            item {
                StartoVeilCard {
                    Text("该文件夹暂无条目，在对话中随时可让阿星帮你归档到这里。", color = colors.inkSecondary, fontSize = 14.sp)
                }
            }
        } else {
            items(items, key = { it.id }) { item ->
                StartoVeilCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.title, color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        item.statusTag?.let { tag ->
                            Text(
                                text = tag,
                                color = colors.sage,
                                fontSize = 11.5.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(StartoRadius.Pill))
                                    .background(colors.sageSoft)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(item.preview, color = colors.inkSecondary, fontSize = 14.sp, lineHeight = 21.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        val provText = when (val p = item.provenance) {
                            is Provenance.FromResume -> "来源：简历 ${p.resumeVersion}"
                            is Provenance.FromConversation -> "来源：对话沉淀"
                            is Provenance.FromCollection -> "来源：随手收藏（原文保留）"
                            is Provenance.FromMockInterview -> "来源：轻量面试拷打"
                            is Provenance.FromVoiceNote -> "来源：语音转写"
                            Provenance.ManualEdit -> "来源：手动编辑"
                        }
                        Text(provText, color = colors.inkMuted, fontSize = 12.sp)
                        Text(
                            text = "带入对话 ›",
                            color = colors.cobalt,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable { onAskAgent("带入档案「${item.title}」，帮我进一步打磨或复盘") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResumeWorkspaceScreen(
    nickname: String,
    resumeBranchPort: ResumeBranchPort,
    onAskAgent: (String) -> Unit,
    onBack: () -> Unit
) {
    val workspace by resumeBranchPort.observeResumeWorkspace().collectAsState(initial = null)
    val colors = LocalStartoColors.current
    val scope = rememberCoroutineScope()
    var editingMaster by remember { mutableStateOf(false) }
    var masterDraft by remember(workspace) { mutableStateOf(workspace?.masterContent.orEmpty()) }
    var syncedMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StartoPillButton(label = "返回", primary = false, onClick = onBack)
                Text("唯一主简历与分支", color = colors.ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
            }
        }

        workspace?.let { ws ->
            item {
                StartoVeilCard {
                    Text("通用底稿 · ${ws.masterPath.value}", color = colors.cobalt, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${nickname} · 个人主简历", color = colors.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (editingMaster) {
                        OutlinedTextField(
                            value = masterDraft,
                            onValueChange = { masterDraft = it },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
                            shape = RoundedCornerShape(14.dp)
                        )
                    } else {
                        Text(ws.masterContent, color = colors.inkSecondary, fontSize = 13.5.sp, lineHeight = 21.sp)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StartoPillButton(
                            label = if (editingMaster) "保存主简历" else "直接编辑",
                            primary = editingMaster,
                            onClick = {
                                if (editingMaster) {
                                    scope.launch {
                                        resumeBranchPort.updateMasterResume(masterDraft, ApprovalToken("user_edit_master"))
                                        editingMaster = false
                                    }
                                } else {
                                    editingMaster = true
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StartoPillButton(
                            label = "+ 按岗位定制",
                            primary = false,
                            onClick = { onAskAgent("我想按一家目标公司的岗位 JD，从我的主简历派生一份定制版，先把 JD 贴给你") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            syncedMessage?.let { msg ->
                item {
                    Text(msg, color = colors.sage, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 6.dp))
                }
            }

            item {
                Text("按公司 / 岗位派生 · 仅存相对主简历的增量 Diff", color = colors.inkMuted, fontSize = 12.5.sp, modifier = Modifier.padding(horizontal = 4.dp))
            }

            items(ws.branches, key = { it.branchId }) { branch ->
                StartoVeilCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(branch.targetCompanyAndRole, color = colors.ink, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(
                            text = if (branch.status == ApplicationStatus.APPLIED) "已投递" else "准备投递",
                            color = if (branch.status == ApplicationStatus.APPLIED) colors.sage else colors.cobalt,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    branch.diffs.forEach { hunk ->
                        StartoInlineDiff(unifiedDiff = "+ [${hunk.title}] ${hunk.summary}")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "↑ 将此亮点同步回主简历",
                            color = colors.cobalt,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable {
                                scope.launch {
                                    resumeBranchPort.syncBranchHunkToMaster(branch.branchId, hunk.id, ApprovalToken("sync_${hunk.id}"))
                                    syncedMessage = "已将「${hunk.title}」同步回主简历（可回滚）"
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}
