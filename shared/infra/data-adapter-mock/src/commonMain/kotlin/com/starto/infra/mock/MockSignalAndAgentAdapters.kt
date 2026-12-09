package com.starto.infra.mock

import com.starto.domain.agent.*
import com.starto.domain.signal.*
import com.starto.protocol.card.*
import com.starto.protocol.common.HttpsUrl
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

class MockSignalAdapter : SignalFeedPort, WatchRoutinePort, ClueIntakePort {
    private val feed = MutableStateFlow(
        SignalFeedSnapshot(
            primaryTrack = SignalTrack.WEB,
            updatedAtEpochMs = 1796800000000L,
            items = listOf(
                SignalBrief(
                    id = "sig_01",
                    track = SignalTrack.WEB,
                    trustLevel = TrustLevel.AUTHORITATIVE,
                    source = SignalSourceRef("岗位雷达 · 今早 08:10", HttpsUrl("https://startoai.top/jobs/aicoding")),
                    fetchedAtEpochMs = 1796800000000L,
                    card = RichCard(
                        badge = "岗位雷达",
                        title = "AI Coding 团队新增 2 个 Agent / 后端实习岗位",
                        blocks = listOf(
                            RichBlock.Paragraph("其中一个岗位要求与你经历库中的「代码仓库问答 Agent」技术栈高度重合。"),
                            RichBlock.ComparisonTable(
                                listOf(
                                    ComparisonRow("JD 要求：LLM 工具调用与检索", "你的档案：Tree-sitter + 混合检索（84%）"),
                                    ComparisonRow("JD 要求：Redis 缓存基础", "你的档案：错题本有缓存笔记待复习")
                                )
                            ),
                            RichBlock.Callout("建议投递前花 20 分钟过一遍错题本里的 Redis 笔记。", CalloutTone.HIGHLIGHT)
                        ),
                        actions = listOf(
                            CardAction("对照我的经历看看", ActionStyle.PRIMARY, ActionIntent.AskAgent("对照我的经历看看 AI Coding 团队的后端实习")),
                            CardAction("问问阿星", ActionStyle.SECONDARY, ActionIntent.AskAgent("帮我聊聊这个岗位值不值得投"))
                        )
                    )
                )
            )
        )
    )

    private val routines = MutableStateFlow(
        listOf(
            WatchRoutine("r1", "每天早间岗位与学院雷达", "每天 08:00", true, "今早新增 2 个匹配岗位"),
            WatchRoutine("r2", "每周五晚盘点随手收藏", "每周五 20:00", true, "已归并 3 篇文章")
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
                    id = "m_welcome",
                    createdAtEpochMs = 1796800000000L,
                    parts = listOf(
                        MessagePart.MarkdownText("小林，早上好。我已经把今早的岗位雷达与简历差异看了一遍，没有改动你档案里的任何内容。")
                    )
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

        val reply = ChatMessage.Assistant(
            id = "a_$idempotencyKey",
            createdAtEpochMs = 1796800002000L,
            parts = listOf(
                MessagePart.MarkdownText("我结合你的档案看了下：你的「代码仓库问答 Agent」很对口，建议补充评测对比并过一遍 Redis 缓存基础。"),
                MessagePart.Artifact(
                    ArtifactRef("art_01", "岗位匹配与面试准备清单", "含 6 道高频追问与简历改写建议", "decision_report", 5)
                )
            )
        )
        thread.value = thread.value.copy(status = RunStatus.IDLE, messages = thread.value.messages + reply)
        emit(StreamEvent.MessageAdded(reply))
        emit(StreamEvent.Completed("run_$idempotencyKey"))
    }

    override fun resumeInterrupt(threadId: String, interruptId: String, payloadJson: String): Flow<StreamEvent> = flow {
        thread.value = thread.value.copy(status = RunStatus.IDLE, pendingInterrupt = null)
        emit(StreamEvent.Completed("resume_$interruptId"))
    }

    override suspend fun report(event: EvolutionEvent): Result<Unit> = Result.success(Unit)
}
