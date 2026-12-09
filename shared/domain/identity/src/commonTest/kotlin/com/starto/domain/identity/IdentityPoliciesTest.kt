package com.starto.domain.identity

import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.mcp.RiskLevel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class IdentityPoliciesTest {

    @Test
    fun consentEvaluatorDefaultsToAlwaysAskAndRespectsPolicy() {
        val defaultPolicy = PrivacyGovernance()
        val verdict = ConsentEvaluator.evaluate(
            category = ActionCategory.ARCHIVE_WRITE,
            riskLevel = RiskLevel.LOW,
            summary = "Add intern experience",
            policy = defaultPolicy,
            tokenGenerator = { ApprovalToken("tok_1") }
        )
        assertIs<ConsentVerdict.NeedsUserPrompt>(verdict)

        val autoLowPolicy = PrivacyGovernance(
            writeConsentRules = mapOf(ActionCategory.ARCHIVE_WRITE to ConsentMode.AUTO_ALLOW_LOW_RISK)
        )
        val autoVerdict = ConsentEvaluator.evaluate(
            category = ActionCategory.ARCHIVE_WRITE,
            riskLevel = RiskLevel.LOW,
            summary = "Add intern experience",
            policy = autoLowPolicy,
            tokenGenerator = { ApprovalToken("tok_auto") }
        )
        assertIs<ConsentVerdict.AutoApproved>(autoVerdict)
        assertEquals("tok_auto", autoVerdict.token.value)
    }

    @Test
    fun inviteMilestonePolicyCalculatesThresholds() {
        assertEquals(0, InviteMilestonePolicy.totalUnlockedResets(1))
        assertEquals(2, InviteMilestonePolicy.nextThreshold(1))
        assertEquals(1, InviteMilestonePolicy.totalUnlockedResets(3))
        assertEquals(5, InviteMilestonePolicy.nextThreshold(3))
        assertEquals(5, InviteMilestonePolicy.totalUnlockedResets(19))
        assertNull(InviteMilestonePolicy.nextThreshold(19))
    }
}
