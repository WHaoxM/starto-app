package com.starto.infra.mock

import com.starto.domain.identity.*
import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.mcp.RiskLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MockIdentityAdapter(
    startInLoginFlow: Boolean = false
) : AuthPort, IdentityProfilePort, QuotaPort, ConsentGatePort {

    private val state = MutableStateFlow(
        IdentitySnapshot(
            session = if (startInLoginFlow) {
                AuthSession.LoggedOut
            } else {
                AuthSession.Authenticated(UserId("u_demo_01"), "+86 138****0021")
            },
            nickname = "小林",
            avatarKey = "sprite_default",
            focus = UserFocus(
                stageKey = "market",
                stageLabel = "市场冲刺",
                targetTags = setOf("后端开发", "AI Agent"),
                attributes = mapOf(
                    "schoolAndMajor" to "某某理工学院 · 软件工程",
                    "topWorry" to "想做一个能写进简历的小项目"
                )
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

    private val usageBreakdown = MutableStateFlow(
        listOf(
            UsageBreakdownItem("深度对话与分析", "JD 匹配评估、面试拷打与路径复盘", 16),
            UsageBreakdownItem("每日信息源巡检", "早间岗位雷达与学院公告降噪整理", 7),
            UsageBreakdownItem("简历与档案整理", "唯一主简历派生分支与收藏消化", 5)
        )
    )

    override suspend fun requestOtp(phone: String): Result<Unit> = Result.success(Unit)

    override suspend fun verifyOtp(phone: String, code: String): Result<AuthSession> {
        val next = AuthSession.Onboarding(UserId("u_demo_01"), currentStep = 0)
        state.value = state.value.copy(session = next)
        return Result.success(next)
    }

    override suspend fun completeOnboarding(
        nickname: String,
        agentName: AgentName,
        focus: UserFocus
    ): Result<IdentitySnapshot> {
        state.value = state.value.copy(
            session = AuthSession.Authenticated(UserId("u_demo_01"), "+86 138****0021"),
            nickname = nickname.ifBlank { "小林" },
            focus = focus,
            preferences = state.value.preferences.copy(agentName = agentName)
        )
        return Result.success(state.value)
    }

    override suspend fun logout(): Result<Unit> {
        state.value = state.value.copy(session = AuthSession.LoggedOut)
        return Result.success(Unit)
    }

    override suspend fun deleteAccount(): Result<Unit> = logout()

    private val focusPresets = MutableStateFlow(
        listOf(
            UserFocus(
                stageKey = "school",
                stageLabel = "校内破冰",
                targetTags = setOf("大创", "学科竞赛"),
                attributes = mapOf(
                    "description" to "大一到大二，想先弄清课程、竞赛和学长学姐怎么走",
                    "defaultSource" to "学院竞赛与大创通知"
                )
            ),
            UserFocus(
                stageKey = "market",
                stageLabel = "市场冲刺",
                targetTags = setOf("后端开发", "AI Agent"),
                attributes = mapOf(
                    "description" to "大三大四或求职中，想盯岗位、改简历、练面试",
                    "defaultSource" to "目标公司与岗位动态"
                )
            )
        )
    )

    override fun observeSnapshot(): Flow<IdentitySnapshot> = state.asStateFlow()
    override fun observeFocusPresets(): Flow<List<UserFocus>> = focusPresets.asStateFlow()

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

    override fun observeUsageBreakdown(): Flow<List<UsageBreakdownItem>> = usageBreakdown.asStateFlow()

    override suspend fun resetMonthlyQuota(requestId: String): Result<SubscriptionQuota> {
        val current = state.value.quota
        if (current.availableResetCount <= 0) {
            return Result.failure(IllegalStateException("暂无可用重置额度"))
        }
        val updated = current.copy(
            remainingPercent = 100,
            availableResetCount = current.availableResetCount - 1
        )
        state.value = state.value.copy(quota = updated)
        usageBreakdown.value = usageBreakdown.value.map { it.copy(usedPercent = 0) }
        return Result.success(updated)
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
