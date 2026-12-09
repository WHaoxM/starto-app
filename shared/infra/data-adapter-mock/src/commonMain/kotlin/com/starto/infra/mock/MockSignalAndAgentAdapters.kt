package com.starto.infra.mock

import com.starto.domain.agent.*
import com.starto.domain.signal.*
import com.starto.protocol.card.*
import com.starto.protocol.common.HttpsUrl
import com.starto.protocol.common.WikiPath
import com.starto.protocol.knowledge.KnowledgeProposal
import com.starto.protocol.knowledge.TreeMutation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

class MockSignalAdapter : SignalFeedPort, WatchRoutinePort, ClueIntakePort {
    private val allBriefs = listOf(
        // Market stage (3 cards matching prototype)
        SignalBrief(
            id = "m1",
            track = SignalTrack.WEB,
            trustLevel = TrustLevel.VERIFIED,
            source = SignalSourceRef("我的随手收藏 · 已消化"),
            fetchedAtEpochMs = 1796800300000L,
            card = RichCard(
                badge = "收藏消化",
                title = "你这周存的 3 篇文章，都在讲同一件事：项目描述怎么写出结果",
                blocks = listOf(
                    RichBlock.Paragraph("已把零散收藏归并成两条可直接套用的改写原则，原文保留在档案里。"),
                    RichBlock.TagGroup(listOf("后端简历避坑", "STAR 写法拆解", "面试官追问清单")),
                    RichBlock.ComparisonTable(
                        listOf(
                            ComparisonRow("先写问题，再写技术", "把「做了 RAG」改成「Tree-sitter 切片 + 混合检索，Top-5 召回 62%→84%」"),
                            ComparisonRow("不编造未知数据", "无监控数据时写清真实使用场景与功能边界，比虚构高并发更稳")
                        )
                    )
                ),
                actions = listOf(
                    CardAction("套到我的简历上", ActionStyle.PRIMARY, ActionIntent.AskAgent("把这周的收藏套到我的简历上")),
                    CardAction("问问阿星", ActionStyle.SECONDARY, ActionIntent.AskAgent("帮我聊聊这 3 篇收藏里哪条最适合我现在"))
                )
            )
        ),
        SignalBrief(
            id = "m2",
            track = SignalTrack.WEB,
            trustLevel = TrustLevel.AUTHORITATIVE,
            source = SignalSourceRef("岗位雷达 · 今早 08:10", HttpsUrl("https://startoai.top/jobs/aicoding")),
            fetchedAtEpochMs = 1796800200000L,
            card = RichCard(
                badge = "岗位雷达",
                title = "你盯盘的「AI Coding 创业团队」新增 2 个 Agent/后端实习岗位",
                blocks = listOf(
                    RichBlock.Paragraph("其中一个岗位要求与你经历库中的「代码仓库问答 Agent」技术栈高度重合。"),
                    RichBlock.MetricRow(
                        listOf(
                            MetricItem("经历重合度", "高"),
                            MetricItem("匹配亮点", "2 项"),
                            MetricItem("待补短板", "1 项")
                        )
                    ),
                    RichBlock.Callout("JD 提到 Redis 基础使用，建议投递前先过一遍错题本里的缓存笔记。", CalloutTone.HIGHLIGHT)
                ),
                actions = listOf(
                    CardAction("对照我的经历看看", ActionStyle.PRIMARY, ActionIntent.AskAgent("对照我的经历看看 AI Coding 团队的后端实习")),
                    CardAction("派生定制简历", ActionStyle.SECONDARY, ActionIntent.AskAgent("按 AI Coding 团队的 JD 从主简历派生一份定制版"))
                )
            )
        ),
        SignalBrief(
            id = "m3",
            track = SignalTrack.WEB,
            trustLevel = TrustLevel.VERIFIED,
            source = SignalSourceRef("档案提示 · 版本同步"),
            fetchedAtEpochMs = 1796800100000L,
            card = RichCard(
                badge = "档案对账",
                title = "简历 v2 里有一条新经历，还没并入经历库",
                blocks = listOf(
                    RichBlock.Paragraph("合并前会先给你看差异，不会直接覆盖。"),
                    RichBlock.Callout("待确认变更：新增「计算机设计大赛（4C）省二等奖」，更新「代码仓库问答 Agent」评测数据。", CalloutTone.INFO)
                ),
                actions = listOf(
                    CardAction("查看并确认差异", ActionStyle.PRIMARY, ActionIntent.AskAgent("帮我核对简历 v2 和经历库的差异，生成合并确认卡"))
                )
            )
        ),
        // School stage (3 cards matching prototype)
        SignalBrief(
            id = "c1",
            track = SignalTrack.CAMPUS,
            trustLevel = TrustLevel.AUTHORITATIVE,
            source = SignalSourceRef("学院通知 · 今早 08:02"),
            fetchedAtEpochMs = 1796800300000L,
            card = RichCard(
                badge = "竞赛与大创",
                title = "校级大创项目 12 月 18 日截止立项申报",
                blocks = listOf(
                    RichBlock.Paragraph("你的档案里有「想做点能写进简历的项目」。这个项目允许大二学生牵头，不需要先找到导师。"),
                    RichBlock.TagGroup(listOf("大二可牵头", "不强制先找导师", "可对接课设题目")),
                    RichBlock.Callout("最省力的起步：把这学期《数据结构》或 Web 课设拆出一个可演示小题目即可申报。", CalloutTone.HIGHLIGHT)
                ),
                actions = listOf(
                    CardAction("看看适不适合我", ActionStyle.PRIMARY, ActionIntent.AskAgent("帮我看看校级大创适不适合我")),
                    CardAction("问问阿星", ActionStyle.SECONDARY, ActionIntent.AskAgent("帮我挑一个两周能跑通的大创选题"))
                )
            )
        ),
        SignalBrief(
            id = "c2",
            track = SignalTrack.CAMPUS,
            trustLevel = TrustLevel.AUTHORITATIVE,
            source = SignalSourceRef("教务课表 · 核心课程"),
            fetchedAtEpochMs = 1796800200000L,
            card = RichCard(
                badge = "核心课程",
                title = "《数据结构》是你想去的后端方向最常被问到的一门",
                blocks = listOf(
                    RichBlock.Paragraph("下周有一次随堂小测。如果想早点打基础，这门课值得多花一点时间。"),
                    RichBlock.StepList(
                        listOf(
                            StepItem(1, "链表反转 · 二叉树遍历 · 哈希表冲突处理", note = "面试与随堂测重合度最高", highlighted = true),
                            StepItem(2, "每天 25 分钟过 2 道基础题，不占晚自习大块时间")
                        )
                    )
                ),
                actions = listOf(
                    CardAction("给我轻量复习路线", ActionStyle.PRIMARY, ActionIntent.AskAgent("给我《数据结构》的轻量复习路线"))
                )
            )
        ),
        SignalBrief(
            id = "c3",
            track = SignalTrack.CAMPUS,
            trustLevel = TrustLevel.VERIFIED,
            source = SignalSourceRef("校友去向 · 公开整理"),
            fetchedAtEpochMs = 1796800100000L,
            card = RichCard(
                badge = "校友脉络",
                title = "本专业近两届，有 3 位学长去了本地互联网公司",
                blocks = listOf(
                    RichBlock.Paragraph("他们大二时都做过一件类似的小项目：在大二下学期做出 1 个能线上访问的真实小工具，并写清了遇到的问题。")
                ),
                actions = listOf(
                    CardAction("看看他们怎么起步", ActionStyle.PRIMARY, ActionIntent.AskAgent("本专业学长大二都做过什么？"))
                )
            )
        )
    )

    private val feed = MutableStateFlow(
        SignalFeedSnapshot(
            primaryTrack = SignalTrack.WEB,
            updatedAtEpochMs = 1796800300000L,
            items = allBriefs
        )
    )

    private val routines = MutableStateFlow(
        listOf(
            WatchRoutine("r1", "每天早间岗位与学院雷达", "每天 08:00", true, "今早新增 2 个匹配岗位"),
            WatchRoutine("r2", "每周五晚盘点随手收藏", "每周五 20:00", true, "已归并 3 篇文章"),
            WatchRoutine("r3", "两周一次简历与经历库对账", "每隔 14 天", true, "发现 1 条待合并差异")
        )
    )

    override fun observeFeed(): Flow<SignalFeedSnapshot> = feed.asStateFlow()
    override suspend fun refresh(): Result<SignalFeedSnapshot> = Result.success(feed.value)

    override suspend fun submitFeedback(feedback: SignalFeedback): Result<Unit> {
        if (feedback.reason == SignalFeedbackReason.NOT_INTERESTED || feedback.reason == SignalFeedbackReason.IRRELEVANT) {
            feed.value = feed.value.copy(items = feed.value.items.filterNot { it.id == feedback.signalId })
        }
        return Result.success(Unit)
    }

    override fun observeRoutines(): Flow<List<WatchRoutine>> = routines.asStateFlow()

    override suspend fun setRoutineEnabled(routineId: String, enabled: Boolean): Result<WatchRoutine> {
        routines.value = routines.value.map { if (it.id == routineId) it.copy(enabled = enabled) else it }
        return Result.success(routines.value.first { it.id == routineId })
    }

    override suspend fun triggerNow(routineId: String): Result<Unit> = Result.success(Unit)
    override suspend fun submitCampusClue(rawText: String): Result<Unit> = Result.success(Unit)
}

class MockAgentAdapter : AgentChatPort, EvolutionFeedbackPort {
    private val thread = MutableStateFlow(
        AgentThreadState(
            threadId = "main_timeline",
            status = RunStatus.IDLE,
            messages = listOf(
                ChatMessage.Assistant(
                    id = "m_proactive_podcast",
                    createdAtEpochMs = 1796795000000L,
                    origin = MessageOrigin.ProactiveRoutine("r1", "每日播客与技术推荐"),
                    parts = listOf(
                        MessagePart.MarkdownText("今天有一期 41 分钟的《AI Agent 工程实战》，拆了 memory、skill、tools 三层边界，里面讲到权限隔离与灰度回滚，改简历时的工程表述可以直接对照着看。"),
                        MessagePart.InlineCard(
                            RichCard(
                                title = "AI Agent 工程实战：瓶颈不在模型，而在工程边界",
                                blocks = listOf(
                                    RichBlock.LinkPreview(
                                        url = HttpsUrl("https://www.xiaoyuzhoufm.com/episode/demo"),
                                        title = "AI Agent 工程实战：memory / skill / tools 三层拆解",
                                        domain = "www.xiaoyuzhoufm.com"
                                    )
                                )
                            )
                        )
                    ),
                    quickActions = listOf(
                        CardAction("结合我的项目聊聊", ActionStyle.SECONDARY, ActionIntent.AskAgent("结合我的代码仓库问答 Agent 聊聊权限隔离怎么写进简历"))
                    )
                ),
                ChatMessage.Assistant(
                    id = "m_welcome",
                    createdAtEpochMs = 1796800000000L,
                    parts = listOf(
                        MessagePart.MarkdownText("小林，早上好。我已经把今早的岗位雷达与简历 v2 差异看了一遍，没有改动你档案里的任何内容。")
                    )
                )
            ),
            pendingInterrupt = AgentInterrupt.Clarify(
                interruptId = "int_clarify_01",
                question = ClarifyQuestion(
                    questionId = "q1",
                    prompt = "你的「目标岗位（后端/Agent）」和「经历库」两组记录是否都还成立？",
                    options = listOf("都还成立，按这个来", "我想补充一条新项目经历", "我想调整意向方向"),
                    multiSelect = false
                )
            )
        )
    )

    override fun observeThread(threadId: String): Flow<AgentThreadState> = thread.asStateFlow()

    override fun sendMessage(
        threadId: String,
        text: String,
        attachments: List<ChatAttachment>,
        idempotencyKey: String
    ): Flow<StreamEvent> = flow {
        val userMsg = ChatMessage.User("u_$idempotencyKey", 1796800001000L, text, attachments)
        thread.value = thread.value.copy(status = RunStatus.RUNNING, messages = thread.value.messages + userMsg)
        emit(StreamEvent.Loading)

        val wantsApproval = text.contains("差异") || text.contains("合并") || text.contains("存入") || text.contains("简历")
        val reply = ChatMessage.Assistant(
            id = "a_$idempotencyKey",
            createdAtEpochMs = 1796800002000L,
            parts = listOf(
                MessagePart.MarkdownText(
                    when {
                        text.contains("拷打") -> "好，我们用 10 分钟只追问事实、不打分。第一问：你的「代码仓库问答 Agent」里，Tree-sitter 切片遇到超长函数怎么截断？BM25 和向量检索的权重你是怎么定出来的？"
                        text.contains("大创") -> "校级大创很适合你现在补齐「完整小项目」空白。最划算的做法是把现有课设抽一个两周能上线演示的核心模块申报，不需要从零重做。"
                        else -> "我结合你的档案看了下：你的「代码仓库问答 Agent」非常对口，但描述里还可以再突出评测对比。建议把「做了什么」改成「解决了什么、有什么可验证变化」，我帮你整理了一份完整准备清单。"
                    }
                ),
                MessagePart.Artifact(
                    ArtifactRef(
                        artifactId = "art_$idempotencyKey",
                        title = "岗位匹配与面试准备清单",
                        summary = "含 6 道高频追问预测、Redis 缓存考点速览与简历逐句改写建议",
                        artifactType = "decision_report",
                        readMinutes = 5
                    )
                )
            )
        )

        val nextInterrupt = if (wantsApproval) {
            AgentInterrupt.Approval(
                interruptId = "int_approve_$idempotencyKey",
                payload = ApprovalPayload.ArchiveChange(
                    KnowledgeProposal(
                        proposalId = "prop_$idempotencyKey",
                        sourceEventId = idempotencyKey,
                        summary = "将「代码仓库问答 Agent」评测数据（Top-5 召回率 62%→84%）同步写入经历库",
                        mutations = listOf(
                            TreeMutation.UpdateDocDiff(
                                path = WikiPath("/wiki/experiences/code-qa-agent.md"),
                                unifiedDiff = "- 基于 Tree-sitter 切片与混合检索，实现跨文件代码定位。\n+ 基于 Tree-sitter 切片与混合检索，50 条评测集 Top-5 召回率从 62% 提升至 84%。"
                            )
                        ),
                        createdAtEpochMs = 1796800002000L
                    )
                )
            )
        } else null

        thread.value = thread.value.copy(
            status = if (nextInterrupt != null) RunStatus.WAITING_HUMAN else RunStatus.IDLE,
            messages = thread.value.messages + reply,
            pendingInterrupt = nextInterrupt
        )
        emit(StreamEvent.MessageAdded(reply))
        if (nextInterrupt != null) {
            emit(StreamEvent.InterruptRaised(nextInterrupt))
        }
        emit(StreamEvent.Completed("run_$idempotencyKey"))
    }

    override fun resumeInterrupt(threadId: String, interruptId: String, payloadJson: String): Flow<StreamEvent> = flow {
        val confirmReply = ChatMessage.Assistant(
            id = "a_resume_$interruptId",
            createdAtEpochMs = 1796800005000L,
            parts = listOf(
                MessagePart.MarkdownText("收到，已按你的选择处理完成（$payloadJson）。随时可以继续编辑或回滚。")
            )
        )
        thread.value = thread.value.copy(
            status = RunStatus.IDLE,
            pendingInterrupt = null,
            messages = thread.value.messages + confirmReply
        )
        emit(StreamEvent.MessageAdded(confirmReply))
        emit(StreamEvent.Completed("resume_$interruptId"))
    }

    override suspend fun report(event: EvolutionEvent): Result<Unit> = Result.success(Unit)
}
