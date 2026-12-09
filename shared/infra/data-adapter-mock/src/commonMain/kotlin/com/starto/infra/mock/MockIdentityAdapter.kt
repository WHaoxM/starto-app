package com.starto.infra.mock

import com.starto.domain.identity.*
import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.mcp.RiskLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MockIdentityAdapter : AuthPort, IdentityProfilePort, ConsentGatePort {
    private val state = MutableStateFlow(
        IdentitySnapshot(
            session = AuthSession.Authenticated(UserId("u_demo_01"), "+86 138****0021"),
            nickname = "小林",
            avatarKey = "sprite_default",
            focus = UserFocus(
                stageKey = "market",
                stageLabel = "求职冲刺",
                targetTags = setOf("后端开发", "AI Agent"),
                attributes = mapOf("schoolAndMajor" to "某某理工学院 · 软件工程")
            ),
            preferences = AgentPreferences(agentName = AgentName("阿星")),
            quota = SubscriptionQuota(
                planName = "Pro 冲刺版",
                expiresAtEpochMs = 1798675200000L,
                remainingPercent = 72,
                availableResetCount = 2,
                invitedFriendCount = 3
            ),
            privacy = PrivacyGovernance(exposePersonalMcp = false)
        )
    )

    override suspend fun requestOtp(phone: String): Result<Unit> = Result.success(Unit)

    override suspend fun verifyOtp(phone: String, code: String): Result<AuthSession> {
        val session = AuthSession.Authenticated(UserId("u_demo_01"), "+86 138****0021")
        state.value = state.value.copy(session = session)
        return Result.success(session)
    }

    override suspend fun logout(): Result<Unit> {
        state.value = state.value.copy(session = AuthSession.LoggedOut)
        return Result.success(Unit)
    }

    override suspend fun deleteAccount(): Result<Unit> = logout()

    override fun observeSnapshot(): Flow<IdentitySnapshot> = state.asStateFlow()

    override suspend fun updateFocus(focus: UserFocus): Result<IdentitySnapshot> {
        state.value = state.value.copy(focus = focus)
        return Result.success(state.value)
    }

    override suspend fun updatePreferences(preferences: AgentPreferences): Result<IdentitySnapshot> {
        state.value = state.value.copy(preferences = preferences)
        return Result.success(state.value)
    }

    override suspend fun setExposePersonalMcp(enabled: Boolean): Result<IdentitySnapshot> {
        state.value = state.value.copy(privacy = state.value.privacy.copy(exposePersonalMcp = enabled))
        return Result.success(state.value)
    }

    override fun evaluate(
        category: ActionCategory,
        riskLevel: RiskLevel,
        summary: String,
        policy: PrivacyGovernance
    ): ConsentVerdict = ConsentEvaluator.evaluate(
        category = category,
        riskLevel = riskLevel,
        summary = summary,
        policy = policy,
        tokenGenerator = { ApprovalToken("mock_tok_${category.name}") }
    )

    override suspend fun confirmByUser(approvalId: String): Result<ApprovalToken> =
        Result.success(ApprovalToken("mock_user_confirmed_$approvalId"))
}
