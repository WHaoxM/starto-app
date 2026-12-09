package com.starto.domain.identity

import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.mcp.RiskLevel

object ConsentEvaluator {
    fun evaluate(
        category: ActionCategory,
        riskLevel: RiskLevel,
        summary: String,
        policy: PrivacyGovernance,
        tokenGenerator: () -> ApprovalToken
    ): ConsentVerdict {
        val mode = policy.writeConsentRules[category] ?: ConsentMode.ALWAYS_ASK
        return when (mode) {
            ConsentMode.DENY_ALL -> ConsentVerdict.Blocked("Blocked by user privacy policy: $category")
            ConsentMode.AUTO_ALLOW_LOW_RISK -> {
                if (riskLevel == RiskLevel.LOW) {
                    ConsentVerdict.AutoApproved(tokenGenerator())
                } else {
                    ConsentVerdict.NeedsUserPrompt(summary, riskLevel)
                }
            }
            ConsentMode.ALWAYS_ASK -> ConsentVerdict.NeedsUserPrompt(summary, riskLevel)
        }
    }
}

object InviteMilestonePolicy {
    private val THRESHOLDS = listOf(2, 5, 8, 13, 19)

    fun totalUnlockedResets(invitedFriendCount: Int): Int =
        THRESHOLDS.count { invitedFriendCount >= it }

    fun nextThreshold(invitedFriendCount: Int): Int? =
        THRESHOLDS.firstOrNull { invitedFriendCount < it }
}
