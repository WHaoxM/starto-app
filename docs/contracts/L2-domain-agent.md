# L2 Domain Contract: `domain/agent`

> **定位**：`WHaoxM/starto-app` L2 编排中枢 `domain/agent` 的目录架构与字段级数据契约（对齐原型 [xingtu_trace_prototype.html](../../prototype/xingtu_trace_prototype.html)、AG-UI 事件流范式与 Vercel AI SDK `UIMessage` 扩展模式）。
> **云端/端侧定位**：云端运行**自研通用 Agent 底座 + 垂直运行时封装**；移动端 `domain/agent` 保持框架无关，负责多模态流式会话、挂起中断（`AgentInterrupt`）恢复、端侧工具桥接协调与 `EvolutionEvent` 反馈闭环。
> **依赖规则**：可依赖 L0 `protocol/{card,mcp,skill,knowledge}` 与 L1 `domain/{identity,memory,signal}`，严禁反向依赖 `surface/` 或引入网络/SSE 库注解。

---

## 1. 目录架构

```text
domain/agent/                          # 【L2 编排中枢】零网络/SSE/UI 框架依赖
├── model/
│   ├── AgentThreadState               # 会话完整状态（threadId、RunStatus、messages[]、pendingInterrupt?）
│   ├── AgentInterrupt                 # 挂起中断一等公民（Clarify / Approval / DeviceTool），对接云端 pause/resume
│   ├── ChatAttachment                 # 多模态附件（Image / PdfFile / ArchiveRef / PastedText）
│   ├── ChatMessage                    # UserMessage | AssistantMessage(parts: List<MessagePart>)
│   ├── MessagePart                    # 内置 Part(Reasoning/Text/Card/ToolStatus) + 开放扩展 CustomData
│   ├── StreamEvent                    # 标准化流式事件（Thinking / TextDelta / PartAdded / InterruptRaised / Completed / Failed）
│   ├── AgentActivity                  # Agent 动态流条目（时间、摘要、可回滚 revisionId?）
│   └── EvolutionEvent                 # 上报云端的交互反馈事件（驱动 Skill / Knowledge 自进化）
│
├── coordinator/                       # 端侧编排协调器（无 IO 实现）
│   ├── ApprovalCoordinator            # 承接 AgentInterrupt.Approval → 调 domain/identity 门禁 → resume 云端
│   └── DeviceToolCoordinator          # 承接 AgentInterrupt.DeviceTool → 调 protocol/mcp 端侧桥接 → resume 云端
│
└── port/                              # 向上暴露给 surface/chat & today 的端口
    ├── AgentChatPort                  # 发消息(Flow<StreamEvent>)、resume(interruptId, payload)、拉取会话状态
    ├── AgentActivityPort              # 拉取 Agent 近期动态流
    └── EvolutionFeedbackPort          # 上报 EvolutionEvent
```

---

## 2. 字段级数据模型（5 问 Checklist 验收）

```kotlin
enum class RunStatus { IDLE, RUNNING, WAITING_HUMAN, ERROR }

sealed interface ChatAttachment {
    data class Image(val localUri: String, val caption: String? = null) : ChatAttachment
    data class PdfFile(val localUri: String, val fileName: String) : ChatAttachment
    data class ArchiveRef(val path: WikiPath, val title: String) : ChatAttachment
    data class PastedText(val text: String) : ChatAttachment
}

sealed interface ApprovalPayload {
    data class McpWrite(val request: ToolApprovalRequest) : ApprovalPayload
    data class ArchiveChange(val proposal: KnowledgeProposal) : ApprovalPayload
    data class SkillUpgrade(val proposal: SkillEvolutionProposal) : ApprovalPayload
}

data class ClarifyQuestion(
    val questionId: String,
    val prompt: String,
    val options: List<String>,
    val multiSelect: Boolean = false
)

// 挂起中断属于会话状态，而非普通聊天消息（断网重连可直接从云端 Checkpoint 恢复）
sealed interface AgentInterrupt {
    val interruptId: String
    data class Clarify(override val interruptId: String, val question: ClarifyQuestion) : AgentInterrupt
    data class Approval(override val interruptId: String, val payload: ApprovalPayload) : AgentInterrupt
    data class DeviceTool(override val interruptId: String, val invocation: DeviceToolInvocation) : AgentInterrupt
}

// 消息来源（支持主动任务推送与一键降频/静音）
sealed interface MessageOrigin {
    data object UserReply : MessageOrigin
    data class ProactiveRoutine(val routineId: String, val routineTitle: String) : MessageOrigin
    data class ProactiveSuggestion(val category: String) : MessageOrigin
}

// 重型独立产物引用（全屏沉浸阅读，并支持一键「存入成长档案」触发 KnowledgeProposal）
data class ArtifactRef(
    val artifactId: String,
    val title: String,
    val summary: String,
    val artifactType: String,                    // 如 "report" | "resume_diff" | "interview_review"（配置化，不写死枚举）
    val readMinutes: Int? = null
)

// 消息片段：按交互语义收敛为 4 类正交原语 + 开放扩展口（永不按 UI 长相膨胀）
sealed interface MessagePart {
    data class Reasoning(val text: String) : MessagePart
    data class MarkdownText(val text: String) : MessagePart
    data class InlineCard(val richCard: RichCard) : MessagePart      // 复用 L0 protocol/card（含 LinkPreview 等）
    data class Artifact(val ref: ArtifactRef) : MessagePart          // 重内容入口卡 → 全屏阅读 & 一键入档案
    data class ToolStatus(val toolName: String, val summary: String) : MessagePart
    data class CustomData(val type: String, val payloadJson: String) : MessagePart
}

sealed interface ChatMessage {
    val id: String
    val createdAtEpochMs: Long

    data class User(
        override val id: String,
        override val createdAtEpochMs: Long,
        val text: String,
        val attachments: List<ChatAttachment> = emptyList()
    ) : ChatMessage

    data class Assistant(
        override val id: String,
        override val createdAtEpochMs: Long,
        val origin: MessageOrigin = MessageOrigin.UserReply,
        val parts: List<MessagePart>,
        val quickActions: List<CardAction> = emptyList(),
        val isStreaming: Boolean = false
    ) : ChatMessage
}

data class AgentThreadState(
    val threadId: String,
    val status: RunStatus,
    val messages: List<ChatMessage>,
    val pendingInterrupt: AgentInterrupt? = null
)

sealed interface StreamEvent {
    data class Thinking(val statusText: String) : StreamEvent
    data class TextDelta(val chunk: String) : StreamEvent
    data class PartAdded(val part: MessagePart) : StreamEvent
    data class InterruptRaised(val interrupt: AgentInterrupt) : StreamEvent
    data class Completed(val messageId: String) : StreamEvent
    data class Failed(val errorCode: String, val retryable: Boolean) : StreamEvent
}

enum class FeedbackSignal { HELPFUL, UNHELPFUL, PROPOSAL_ACCEPTED, PROPOSAL_REJECTED }

data class EvolutionEvent(
    val eventId: String,
    val threadId: String,
    val relatedSkillId: String? = null,
    val signal: FeedbackSignal,
    val note: String? = null,
    val occurredAtEpochMs: Long
)
```
