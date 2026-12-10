package com.starto.domain.identity

import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.mcp.RiskLevel
import kotlinx.coroutines.flow.Flow
import kotlin.jvm.JvmInline

@JvmInline
value class UserId(val value: String) {
    init { require(value.isNotBlank()) { "UserId must not be blank" } }
}

@JvmInline
value class AgentName(val value: String) {
    init { require(value.length in 1..12) { "AgentName must be 1..12 chars" } }
}

@JvmInline
value class DailyTime(val hhmm: String) {
    init { require(TIME_REGEX.matches(hhmm)) { "DailyTime must be HH:mm: $hhmm" } }

    companion object {
        private val TIME_REGEX = Regex("""^\d{2}:\d{2}$""")
    }
}

sealed interface AuthSession {
    data object LoggedOut : AuthSession
    data class Onboarding(val userId: UserId, val currentStep: Int) : AuthSession
    data class Authenticated(val userId: UserId, val maskedPhone: String) : AuthSession
}

data class UserFocus(
    val stageKey: String,
    val stageLabel: String,
    val targetTags: Set<String> = emptySet(),
    val attributes: Map<String, String> = emptyMap()
)

enum class AnalysisTier { LIGHTWEIGHT, DEEP }
enum class ThemeMode { LIGHT, DARK, SYSTEM }

data class AgentPreferences(
    val agentName: AgentName,
    val analysisTier: AnalysisTier = AnalysisTier.LIGHTWEIGHT,
    val dailyBriefTime: DailyTime = DailyTime("08:00"),
    val wechatPushEnabled: Boolean = true,
    val appNotificationEnabled: Boolean = true,
    val theme: ThemeMode = ThemeMode.LIGHT
)

data class SubscriptionQuota(
    val planName: String,
    val expiresAtEpochMs: Long,
    val remainingPercent: Int,
    val availableResetCount: Int,
    val invitedFriendCount: Int
)

enum class ActionCategory {
    ARCHIVE_WRITE,
    SKILL_EVOLUTION,
    CLOUD_MCP_WRITE,
    DEVICE_TOOL_WRITE
}

enum class ConsentMode { ALWAYS_ASK, AUTO_ALLOW_LOW_RISK, DENY_ALL }

sealed interface ConsentVerdict {
    data class AutoApproved(val token: ApprovalToken) : ConsentVerdict
    data class NeedsUserPrompt(val summary: String, val riskLevel: RiskLevel) : ConsentVerdict
    data class Blocked(val reason: String) : ConsentVerdict
}

data class PrivacyGovernance(
    val exposePersonalMcp: Boolean = false,
    val mentorHandoffStripPhoneAndSchool: Boolean = true,
    val writeConsentRules: Map<ActionCategory, ConsentMode> = emptyMap()
)

data class IdentitySnapshot(
    val session: AuthSession,
    val nickname: String,
    val avatarKey: String,
    val joinedAtEpochMs: Long = 1795132800000L,
    val focus: UserFocus,
    val preferences: AgentPreferences,
    val quota: SubscriptionQuota,
    val privacy: PrivacyGovernance
)

data class UsageBreakdownItem(
    val category: String,
    val description: String,
    val usedPercent: Int
)

interface AuthPort {
    suspend fun requestOtp(phone: String): Result<Unit>
    suspend fun verifyOtp(phone: String, code: String): Result<AuthSession>
    suspend fun completeOnboarding(nickname: String, agentName: AgentName, focus: UserFocus): Result<IdentitySnapshot>
    suspend fun logout(): Result<Unit>
    suspend fun deleteAccount(): Result<Unit>
}

interface IdentityProfilePort {
    fun observeSnapshot(): Flow<IdentitySnapshot>
    fun observeFocusPresets(): Flow<List<UserFocus>>
    suspend fun updateFocus(focus: UserFocus): Result<IdentitySnapshot>
    suspend fun updatePreferences(preferences: AgentPreferences): Result<IdentitySnapshot>
    suspend fun setExposePersonalMcp(enabled: Boolean): Result<IdentitySnapshot>
}

interface QuotaPort {
    fun observeUsageBreakdown(): Flow<List<UsageBreakdownItem>>
    suspend fun resetMonthlyQuota(requestId: String): Result<SubscriptionQuota>
}

interface ConsentGatePort {
    fun evaluate(category: ActionCategory, riskLevel: RiskLevel, summary: String, policy: PrivacyGovernance): ConsentVerdict
    suspend fun confirmByUser(approvalId: String): Result<ApprovalToken>
}
