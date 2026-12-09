package com.starto.infra.mock

import com.starto.domain.memory.*
import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.common.WikiPath
import com.starto.protocol.knowledge.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

class MockMemoryAdapter : ArchiveWorkspacePort, ResumeBranchPort, MemoryIngestionPort {
    private val expPath = WikiPath("/wiki/experiences")
    private val resPath = WikiPath("/wiki/resume")
    private val watchPath = WikiPath("/wiki/watch")
    private val savedPath = WikiPath("/wiki/saved")
    private val mistakePath = WikiPath("/wiki/mistakes")
    private val voicePath = WikiPath("/wiki/voice")

    private val itemsState = MutableStateFlow(
        listOf(
            MemoryItem(
                id = "exp_1",
                folderPath = expPath,
                path = WikiPath("/wiki/experiences/code-qa-agent.md"),
                title = "代码仓库问答 Agent",
                preview = "基于 Tree-sitter 切片与混合检索，实现跨文件代码定位与引用溯源；50 条自建评测集下 Top-5 召回率从 62% 提升至 84%。",
                provenance = Provenance.FromResume("v1", confirmedByUser = true),
                updatedAtEpochMs = 1796800000000L
            ),
            MemoryItem(
                id = "exp_2",
                folderPath = expPath,
                path = WikiPath("/wiki/experiences/4c-award.md"),
                title = "计算机设计大赛（4C）省二等奖",
                preview = "2025 年秋季，团队赛，负责后端接口设计与核心检索算法模块。",
                provenance = Provenance.FromConversation("main_timeline", 1795300000000L),
                updatedAtEpochMs = 1795300000000L
            ),
            MemoryItem(
                id = "watch_1",
                folderPath = watchPath,
                path = WikiPath("/wiki/watch/aicoding-team.md"),
                title = "AI Coding 创业团队 · Agent / 后端实习",
                preview = "今早新增 2 个岗位，技术栈与「代码仓库问答 Agent」高度重合，JD 提到 Redis 基础使用。",
                provenance = Provenance.FromCollection(setOf(WikiPath("/raw/jd-aicoding.txt"))),
                statusTag = "关注中",
                updatedAtEpochMs = 1796800000000L
            ),
            MemoryItem(
                id = "watch_2",
                folderPath = watchPath,
                path = WikiPath("/wiki/watch/xinghe-net.md"),
                title = "星河网络 · 后端校招提前批",
                preview = "已投递简历分支 rv2，突出接口联调与 200+ 校内日活。",
                provenance = Provenance.ManualEdit,
                statusTag = "已投递",
                updatedAtEpochMs = 1796500000000L
            ),
            MemoryItem(
                id = "saved_1",
                folderPath = savedPath,
                path = WikiPath("/wiki/saved/star-results.md"),
                title = "项目描述怎么写出结果",
                preview = "3 篇收藏归并后的核心原则：先写解决了什么问题，再写用了什么技术与可验证指标，不编造高并发。",
                provenance = Provenance.FromCollection(setOf(WikiPath("/raw/clip-1.md"), WikiPath("/raw/clip-2.md"))),
                updatedAtEpochMs = 1796700000000L
            ),
            MemoryItem(
                id = "mistake_1",
                folderPath = mistakePath,
                path = WikiPath("/wiki/mistakes/process-thread.md"),
                title = "进程与线程的区别",
                preview = "上次轻量拷打缺少操作系统调度与上下文切换开销的例子，已列入复习路线。",
                provenance = Provenance.FromMockInterview("mock_1125", 1795600000000L),
                statusTag = "待巩固",
                updatedAtEpochMs = 1795600000000L
            ),
            MemoryItem(
                id = "mistake_2",
                folderPath = mistakePath,
                path = WikiPath("/wiki/mistakes/redis-cache.md"),
                title = "Redis 缓存穿透、击穿与雪崩",
                preview = "投递 AI Coding 团队前建议花 20 分钟复盘：布隆过滤器、互斥锁与随机过期时间。",
                provenance = Provenance.FromMockInterview("mock_1202", 1796200000000L),
                statusTag = "高频考点",
                updatedAtEpochMs = 1796200000000L
            ),
            MemoryItem(
                id = "voice_1",
                folderPath = voicePath,
                path = WikiPath("/wiki/voice/evening-thought.md"),
                title = "晚自习后的想法",
                preview = "想试试把《软件工程》课设拆出一个两周内能上线演示的小工具，顺手写进经历库。",
                provenance = Provenance.FromVoiceNote(WikiPath("/raw/voice-1128.m4a")),
                updatedAtEpochMs = 1795900000000L
            )
        )
    )

    private val customFolders = MutableStateFlow(
        listOf(
            ArchiveFolder(expPath, "经历库", "项目、比赛、实习 · 来源可追溯", "experience", false, 2),
            ArchiveFolder(resPath, "主简历与分支", "唯一主简历 + 按岗位增量 Diff", "resume", false, 2),
            ArchiveFolder(watchPath, "盯盘公司与岗位", "你在关注的对象", "watchlist", false, 2),
            ArchiveFolder(savedPath, "已内化收藏", "你丢进来、已被消化的内容", "collection", false, 1),
            ArchiveFolder(mistakePath, "拷打错题与路线", "答不好的题，和你的补课路线", "mistake", false, 2),
            ArchiveFolder(voicePath, "语音笔记", "说出来，我来整理", "voice_note", false, 1)
        )
    )

    private var previousUnderstandingContent: String? = null
    private val understanding = MutableStateFlow(
        UserUnderstanding(
            path = WikiPath("/wiki/about-me.md"),
            content = "你让我叫你小林，而你自己给助手取名「阿星」——这个名字我一直记着，像是你希望有人能沿着轨迹，把走过的路一点点看清。你现在在准备后端与 AI Agent 方向，倾向本地或新一线的互联网公司，同时还在权衡要不要考研、想先通过一段实习探探路。\n\n你的基础其实比自己想的扎实：做过一个「代码仓库问答 Agent」，跑通了切片与混合检索评测，也拿过计算机设计大赛（4C）省二等奖。比起一上来堆满简历，你更习惯先把两周内能跑通、能演示的小模块做扎实，再把「做了什么」改写成「解决了什么、有什么变化」。",
            updatedAtEpochMs = 1796800000000L,
            previousRevisionId = null
        )
    )

    private val resumeWorkspace = MutableStateFlow(
        ResumeWorkspace(
            masterPath = WikiPath("/wiki/resume/master.md"),
            masterContent = "# 小林 · 个人主简历（通用底稿）\n\n## 核心项目\n- **代码仓库问答 Agent**：基于 Tree-sitter 切片与混合检索，实现跨文件代码定位与引用溯源。\n- **校内课设 Web 工具**：独立完成前后端接口联调，上线首月服务 200+ 校内用户。\n\n## 竞赛荣誉\n- **计算机设计大赛（4C）省二等奖**：团队赛核心开发，负责检索与接口模块。",
            masterUpdatedAtEpochMs = 1796800000000L,
            branches = listOf(
                ResumeBranch(
                    branchId = "rv1",
                    path = WikiPath("/wiki/resume/branches/rv1.md"),
                    targetCompanyAndRole = "某 AI 工具团队 · Agent 实习",
                    status = ApplicationStatus.READY_TO_APPLY,
                    diffs = listOf(
                        ResumeDiffHunk("h1", "项目排序提前", "将「代码仓库问答 Agent」置顶至第一段，突出工具调用与上下文状态边界。"),
                        ResumeDiffHunk("h2", "评测指标补强", "补充 50 条自建评测集下 Top-5 召回率从 62% 提升至 84% 的量化结果。")
                    )
                ),
                ResumeBranch(
                    branchId = "rv2",
                    path = WikiPath("/wiki/resume/branches/rv2.md"),
                    targetCompanyAndRole = "一线大厂 · 后端开发实习",
                    status = ApplicationStatus.APPLIED,
                    diffs = listOf(
                        ResumeDiffHunk("h3", "结果表达强化", "突出 REST 接口联调、慢查询排查与上线首月 200+ 校内真实用户留存。")
                    )
                )
            )
        )
    )

    override fun observeFolders(): Flow<List<ArchiveFolder>> = customFolders.asStateFlow()

    override fun observeFolderItems(folderPath: WikiPath): Flow<List<MemoryItem>> =
        itemsState.map { list -> list.filter { it.folderPath == folderPath } }

    override fun observeUserUnderstanding(): Flow<UserUnderstanding> = understanding.asStateFlow()
    override fun observeResumeWorkspace(): Flow<ResumeWorkspace> = resumeWorkspace.asStateFlow()

    override suspend fun updateUserUnderstanding(newContent: String, token: ApprovalToken): Result<KnowledgeRevision> {
        previousUnderstandingContent = understanding.value.content
        understanding.value = understanding.value.copy(
            content = newContent,
            previousRevisionId = "rev_prev_${understanding.value.updatedAtEpochMs}",
            updatedAtEpochMs = understanding.value.updatedAtEpochMs + 1000
        )
        return Result.success(
            KnowledgeRevision("rev_new", "更新「我对你的了解」", setOf(understanding.value.path), understanding.value.updatedAtEpochMs)
        )
    }

    override suspend fun rollbackUserUnderstanding(): Result<UserUnderstanding> {
        val prev = previousUnderstandingContent
            ?: return Result.failure(IllegalStateException("没有可回滚的历史版本"))
        previousUnderstandingContent = null
        understanding.value = understanding.value.copy(
            content = prev,
            previousRevisionId = null,
            updatedAtEpochMs = understanding.value.updatedAtEpochMs + 1000
        )
        return Result.success(understanding.value)
    }

    override suspend fun createFolder(path: WikiPath, title: String, token: ApprovalToken): Result<ArchiveFolder> {
        val created = ArchiveFolder(path = path, title = title, subtitle = "你创建的文件夹", createdByAgent = false, itemCount = 0)
        customFolders.value = customFolders.value + created
        return Result.success(created)
    }

    override suspend fun updateMasterResume(newContent: String, token: ApprovalToken): Result<KnowledgeRevision> {
        val ws = resumeWorkspace.value
        resumeWorkspace.value = ws.copy(masterContent = newContent, masterUpdatedAtEpochMs = ws.masterUpdatedAtEpochMs + 1000)
        return Result.success(KnowledgeRevision("rev_master", "更新个人主简历", setOf(ws.masterPath), ws.masterUpdatedAtEpochMs + 1000))
    }

    override suspend fun syncBranchHunkToMaster(branchId: String, hunkId: String, token: ApprovalToken): Result<KnowledgeRevision> {
        val ws = resumeWorkspace.value
        val hunk = ws.branches.firstOrNull { it.branchId == branchId }?.diffs?.firstOrNull { it.id == hunkId }
            ?: return Result.failure(NoSuchElementException("Hunk not found"))
        resumeWorkspace.value = ws.copy(
            masterContent = ws.masterContent + "\n- **${hunk.title}**：${hunk.summary}",
            masterUpdatedAtEpochMs = ws.masterUpdatedAtEpochMs + 1000
        )
        return Result.success(KnowledgeRevision("rev_sync_$hunkId", "同步亮点回主简历", setOf(ws.masterPath), ws.masterUpdatedAtEpochMs + 1000))
    }

    override suspend fun ingestSharedText(text: String, sourceLabel: String): Result<KnowledgeProposal> {
        val target = WikiPath("/wiki/saved/shared-${itemsState.value.size + 1}.md")
        val newItem = MemoryItem(
            id = "saved_${itemsState.value.size + 1}",
            folderPath = savedPath,
            path = target,
            title = "随手收藏：$sourceLabel",
            preview = text.take(120),
            provenance = Provenance.FromCollection(setOf(WikiPath("/raw/shared.txt"))),
            statusTag = "刚归档",
            updatedAtEpochMs = 1796800000000L
        )
        itemsState.value = listOf(newItem) + itemsState.value
        customFolders.value = customFolders.value.map {
            if (it.path == savedPath) it.copy(itemCount = it.itemCount + 1) else it
        }
        return Result.success(
            KnowledgeProposal(
                proposalId = "prop_share_${itemsState.value.size}",
                sourceEventId = null,
                summary = "将来自「$sourceLabel」的内容归档至已内化收藏",
                mutations = listOf(TreeMutation.CreateDoc(target, text)),
                createdAtEpochMs = 1796800000000L
            )
        )
    }

    override suspend fun ingestRawDocument(fileName: String, localUri: String): Result<KnowledgeProposal> =
        ingestSharedText("已解析文件「$fileName」，提取 2 条可合并经历待确认。", "本地文件")
}
