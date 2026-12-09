package com.starto.domain.agent

import com.starto.domain.identity.ActionCategory
import com.starto.domain.identity.ConsentGatePort
import com.starto.domain.identity.ConsentVerdict
import com.starto.domain.identity.PrivacyGovernance
import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.knowledge.KnowledgeMutationPort
import com.starto.protocol.mcp.*
import com.starto.protocol.skill.SkillEvolutionPort

class ApprovalCoordinator(
    private val consentGate: ConsentGatePort,
    private val toolApprovalPort: ToolApprovalPort,
    private val knowledgeMutationPort: KnowledgeMutationPort,
    private val skillEvolutionPort: SkillEvolutionPort
) {
    fun evaluateApproval(payload: ApprovalPayload, policy: PrivacyGovernance): ConsentVerdict {
        return when (payload) {
            is ApprovalPayload.McpWrite -> consentGate.evaluate(
                ActionCategory.CLOUD_MCP_WRITE,
                payload.request.riskLevel,
                payload.request.summary,
                policy
            )
            is ApprovalPayload.ArchiveChange -> consentGate.evaluate(
                ActionCategory.ARCHIVE_WRITE,
                RiskLevel.LOW,
                payload.proposal.summary,
                policy
            )
            is ApprovalPayload.SkillUpgrade -> consentGate.evaluate(
                ActionCategory.SKILL_EVOLUTION,
                RiskLevel.MEDIUM,
                payload.proposal.rationale,
                policy
            )
        }
    }

    suspend fun commitApproved(payload: ApprovalPayload, token: ApprovalToken): Result<Unit> {
        return when (payload) {
            is ApprovalPayload.McpWrite -> toolApprovalPort.submitDecision(
                ToolApprovalDecision.Approved(payload.request.approvalId, token)
            )
            is ApprovalPayload.ArchiveChange -> knowledgeMutationPort.commit(
                payload.proposal.proposalId,
                token
            ).map { Unit }
            is ApprovalPayload.SkillUpgrade -> skillEvolutionPort.approveProposal(
                payload.proposal.proposalId,
                token
            ).map { Unit }
        }
    }
}

class DeviceToolCoordinator(
    private val consentGate: ConsentGatePort,
    private val deviceToolBridge: DeviceToolBridgePort
) {
    suspend fun handleInvocation(
        invocation: DeviceToolInvocation,
        policy: PrivacyGovernance,
        userConfirmed: Boolean
    ): DeviceToolResult {
        if (invocation.requiresUserConfirm && !userConfirmed) {
            val verdict = consentGate.evaluate(
                ActionCategory.DEVICE_TOOL_WRITE,
                RiskLevel.MEDIUM,
                "执行端侧操作：${invocation.toolName}",
                policy
            )
            if (verdict !is ConsentVerdict.AutoApproved) {
                return DeviceToolResult.UserRejected(invocation.invocationId)
            }
        }
        return deviceToolBridge.dispatch(invocation)
    }
}
