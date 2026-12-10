package com.starto.domain.agent

import com.starto.protocol.card.ArtifactRef
import com.starto.protocol.card.CardAction
import com.starto.protocol.card.RichCard
import com.starto.protocol.common.WikiPath
import com.starto.protocol.knowledge.KnowledgeProposal
import com.starto.protocol.mcp.DeviceToolInvocation
import com.starto.protocol.mcp.ToolApprovalRequest
import com.starto.protocol.skill.SkillEvolutionProposal
import kotlinx.coroutines.flow.Flow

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

sealed interface AgentInterrupt {
    val interruptId: String
    data class Clarify(override val interruptId: String, val question: ClarifyQuestion) : AgentInterrupt
    data class Approval(override val interruptId: String, val payload: ApprovalPayload) : AgentInterrupt
    data class DeviceTool(override val interruptId: String, val invocation: DeviceToolInvocation) : AgentInterrupt
}

sealed interface MessageOrigin {
    data object UserReply : MessageOrigin
    data class ProactiveRoutine(val routineId: String, val routineTitle: String) : MessageOrigin
    data class ProactiveSuggestion(val category: String) : MessageOrigin
}

sealed interface MessagePart {
    data class MarkdownText(val text: String) : MessagePart
    data class InlineCard(val richCard: RichCard) : MessagePart
    data class Artifact(val ref: ArtifactRef) : MessagePart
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
        val quickActions: List<CardAction> = emptyList()
    ) : ChatMessage
}

data class AgentThreadState(
    val threadId: String,
    val status: RunStatus,
    val messages: List<ChatMessage>,
    val pendingInterrupt: AgentInterrupt? = null
)

sealed interface StreamEvent {
    data object Loading : StreamEvent
    data class MessageAdded(val message: ChatMessage.Assistant) : StreamEvent
    data class InterruptRaised(val interrupt: AgentInterrupt) : StreamEvent
    data class Completed(val runId: String) : StreamEvent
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

interface AgentChatPort {
    fun observeThread(threadId: String): Flow<AgentThreadState>
    fun sendMessage(
        threadId: String,
        text: String,
        attachments: List<ChatAttachment> = emptyList(),
        idempotencyKey: String
    ): Flow<StreamEvent>
    fun resumeInterrupt(threadId: String, interruptId: String, payloadJson: String): Flow<StreamEvent>
}

enum class JournalKind { ACTIVITY, DIARY }

data class AgentJournalEntry(
    val id: String,
    val kind: JournalKind,
    val createdAtEpochMs: Long,
    val title: String,
    val body: String,
    val intent: com.starto.protocol.card.ActionIntent? = null
)

interface AgentWorkspacePort {
    fun observeJournal(): Flow<List<AgentJournalEntry>>
    fun observeActionEntries(surfaceKey: String): Flow<List<com.starto.protocol.card.ActionEntry>>
    suspend fun search(query: String, groupFilter: String? = null): List<com.starto.protocol.card.ActionEntry>
}

interface EvolutionFeedbackPort {
    suspend fun report(event: EvolutionEvent): Result<Unit>
}
