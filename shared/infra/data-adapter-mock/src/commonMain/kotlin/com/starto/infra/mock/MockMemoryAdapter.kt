package com.starto.infra.mock

import com.starto.domain.memory.*
import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.common.WikiPath
import com.starto.protocol.knowledge.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MockMemoryAdapter : ArchiveWorkspacePort, ResumeBranchPort, MemoryIngestionPort {
    private val folders = MutableStateFlow(
        listOf(
            ArchiveFolder(WikiPath("/wiki/experiences"), "经历库", "项目、比赛、实习 · 来源可追溯", "experience", false, 2),
            ArchiveFolder(WikiPath("/wiki/resume"), "个人主简历与分支", "唯一主简历 + 按岗位增量 Diff", "resume", false, 2),
            ArchiveFolder(WikiPath("/wiki/watch"), "盯盘公司与岗位", "你在关注的对象", "watchlist", false, 2),
            ArchiveFolder(WikiPath("/wiki/saved"), "已内化收藏", "你丢进来、已被消化的内容", "collection", false, 1),
            ArchiveFolder(WikiPath("/wiki/mistakes"), "拷打错题与路线", "答不好的题，和你的补课路线", "mistake", false, 1),
            ArchiveFolder(WikiPath("/wiki/voice"), "语音笔记", "说出来，我来整理", "voice_note", false, 1)
        )
    )

    private val understanding = MutableStateFlow(
        UserUnderstanding(
            path = WikiPath("/wiki/about-me.md"),
            content = "你让我叫你小林，给助手取名「阿星」。你现在准备后端与 AI Agent 方向，做过「代码仓库问答 Agent」并拿过 4C 省二等奖。",
            updatedAtEpochMs = 1796800000000L
        )
    )

    private val resumeWorkspace = MutableStateFlow(
        ResumeWorkspace(
            masterPath = WikiPath("/wiki/resume/master.md"),
            masterContent = "# 小林 · 个人主简历\n\n- 代码仓库问答 Agent：基于 Tree-sitter 切片与混合检索，Top-5 召回率 62%→84%\n- 计算机设计大赛（4C）省二等奖",
            masterUpdatedAtEpochMs = 1796800000000L,
            branches = listOf(
                ResumeBranch(
                    branchId = "rv1",
                    path = WikiPath("/wiki/resume/branches/rv1.md"),
                    targetCompanyAndRole = "某 AI Coding 团队 · Agent/后端实习",
                    status = ApplicationStatus.READY_TO_APPLY,
                    diffs = listOf(
                        ResumeDiffHunk("h1", "项目排序提前", "将「代码仓库问答 Agent」置顶并突出工具调用边界")
                    )
                )
            )
        )
    )

    override fun observeFolders(): Flow<List<ArchiveFolder>> = folders.asStateFlow()
    override fun observeUserUnderstanding(): Flow<UserUnderstanding> = understanding.asStateFlow()
    override fun observeResumeWorkspace(): Flow<ResumeWorkspace> = resumeWorkspace.asStateFlow()

    override suspend fun updateUserUnderstanding(newContent: String, token: ApprovalToken): Result<KnowledgeRevision> {
        understanding.value = understanding.value.copy(
            content = newContent,
            previousRevisionId = "rev_prev",
            updatedAtEpochMs = understanding.value.updatedAtEpochMs + 1000
        )
        return Result.success(
            KnowledgeRevision("rev_new", "更新「我对你的了解」", setOf(understanding.value.path), understanding.value.updatedAtEpochMs)
        )
    }

    override suspend fun createFolder(path: WikiPath, title: String, token: ApprovalToken): Result<ArchiveFolder> {
        val created = ArchiveFolder(path = path, title = title, subtitle = "新建文件夹")
        folders.value = folders.value + created
        return Result.success(created)
    }

    override suspend fun syncBranchHunkToMaster(branchId: String, hunkId: String, token: ApprovalToken): Result<KnowledgeRevision> {
        val ws = resumeWorkspace.value
        val hunk = ws.branches.firstOrNull { it.branchId == branchId }?.diffs?.firstOrNull { it.id == hunkId }
            ?: return Result.failure(NoSuchElementException("Hunk not found"))
        resumeWorkspace.value = ws.copy(masterContent = ws.masterContent + "\n- ${hunk.summary}")
        return Result.success(KnowledgeRevision("rev_sync_$hunkId", "同步亮点回主简历", setOf(ws.masterPath), ws.masterUpdatedAtEpochMs + 1000))
    }

    override suspend fun ingestSharedText(text: String, sourceLabel: String): Result<KnowledgeProposal> {
        val target = WikiPath("/wiki/saved/shared-note.md")
        return Result.success(
            KnowledgeProposal(
                proposalId = "prop_share_01",
                sourceEventId = null,
                summary = "将来自「$sourceLabel」的收藏归档至已内化收藏",
                mutations = listOf(TreeMutation.CreateDoc(target, text)),
                createdAtEpochMs = 1796800000000L
            )
        )
    }

    override suspend fun ingestRawDocument(fileName: String, localUri: String): Result<KnowledgeProposal> =
        ingestSharedText("已解析文件：$fileName", "本地上传")
}
