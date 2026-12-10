# L1 Domain Contract: `domain/identity`

> **定位**：`WHaoxM/starto-app` L1 基础事实域 `domain/identity` 的目录架构、字段级数据模型与全景 I/O 契约（对齐原型 [xingtu_trace_prototype.html](../../prototype/xingtu_trace_prototype.html)）。
> **依赖规则**：仅可依赖 L0 `protocol/`（如 `ApprovalToken`、`RiskLevel`），严禁依赖 `domain/memory`、`domain/signal` 或任何 L2/L3 模块；所有模型遵守 [L0-protocol-models.md](./L0-protocol-models.md) 的 5 问数据建模规范。

---

## 1. 不可约职责（5 大真实板块）

1. **账号与认证态**：手机号 + OTP 登录、掩码手机号、昵称、头像、退出登录、注销账号，以及未登录 / 4 步引导 / 已登录状态机。
2. **成长阶段与职业坐标**：支持 **校内破冰（`SchoolIcebreaking`）⇄ 市场冲刺（`MarketSprint`）** 一键互切，分别携带各自合法上下文（学校专业与当前痛点 vs 意向方向多选与自定义）。
3. **Agent 人格与触达偏好**：Agent 起名（1~12 字，支持随机/自定义）、分析档位（日常轻量 / 深度）、每日简报时间（如 `08:00`）、微信服务号推送、App 通知与外观主题。
4. **订阅、用量与邀请重置**：订阅方案与到期日、本月剩余用量百分比与明细、邀请好友里程碑（2 / 5 / 8 / 13 / 19 人，上限 5 次重置额度）。
5. **隐私主权与全局门禁**：**「对外提供我的个人 MCP」总开关**（默认关闭）、学长交接脱敏规则（隐藏手机号与学校）、档案导出/清空、以及全局写入/进化操作审批门禁（签发 `ApprovalToken`）。

---

## 2. 目录架构

### 2.1 `domain/identity/`（纯领域层，零第三方框架依赖）

```text
domain/identity/
├── model/                             # 纯不可变数据模型与值对象
│   ├── IdentityValueObjects           #   UserId、AgentName(1..12字)、DailyTime(HH:mm)
│   ├── AuthSession                    #   sealed：LoggedOut | Onboarding(step) | Authenticated(maskedPhone)
│   ├── UserFocus                      #   通用职业焦点（stageKey、stageLabel、targetTags、attributes，去垂直化）
│   ├── AgentPreferences               #   agentName、analysisTier、dailyBriefTime、pushSwitches、theme
│   ├── SubscriptionQuota              #   planName、expiresAt、remainingPercent、resetCount、invitedCount
│   ├── PrivacyGovernance              #   exposePersonalMcp、mentorStripRules、ActionCategory、ConsentMode、ConsentVerdict
│   └── IdentitySnapshot               #   聚合根快照（供下游域统一订阅）
│
├── policy/                            # 纯业务逻辑与状态机规则（无 IO、100% 可单测）
│   ├── StageTransitionPolicy          #   校内破冰 ⇄ 市场冲刺 切换校验与默认信息源映射建议
│   ├── ConsentEvaluator               #   全局写入/进化门禁判定（自动放行 / 弹窗确认 / 拒绝）+ 签发 ApprovalToken
│   └── InviteMilestonePolicy          #   邀请 2/5/8/13/19 人档位 → 计算可用重置额度（上限 5 次）
│
└── port/                              # 抽象端口（由 infra/data-adapter 实现，由 app/ 注入）
    ├── AuthPort                       #   发验证码、OTP 登录、登出、注销账号
    ├── IdentityProfilePort            #   observeSnapshot()、切换阶段、改昵称/头像/Agent名/偏好/对外MCP开关
    ├── QuotaPort                      #   拉取本月用量明细、立即重置用量、生成邀请链接/分享卡数据
    └── ConsentGatePort                #   evaluate(action) / confirm(approvalId) / getMentorRedactionRules()
```

### 2.2 对应的 `infra/` 实现归属

- `infra/data-adapter/mock/`（`demoFlavor`）：`MockAuthAdapter`（OTP `2026`）、`MockIdentityProfileAdapter`（小林/阿星、阶段互切）、`MockQuotaAdapter`（Pro 冲刺版 72% 剩余用量、已邀 3 人）。
- `infra/data-adapter/remote/`（`prodFlavor`）：`RemoteAuthAdapter`、`RemoteIdentityProfileAdapter`（配合 `infra/storage/` 本地缓存）、`RemoteQuotaAdapter`。

---

## 3. 字段级数据模型（5 问 Checklist 验收）

```kotlin
@JvmInline value class UserId(val value: String) { init { require(value.isNotBlank()) } }
@JvmInline value class AgentName(val value: String) { init { require(value.length in 1..12) } }
@JvmInline value class DailyTime(val hhmm: String) { init { require(Regex("""^\d{2}:\d{2}$""").matches(hhmm)) } }

sealed interface AuthSession {
    data object LoggedOut : AuthSession
    data class Onboarding(val userId: UserId, val currentStep: Int) : AuthSession
    data class Authenticated(val userId: UserId, val maskedPhone: String) : AuthSession
}

// 通用职业焦点（去垂直化：校内破冰 / 市场冲刺 / 考研 / 申博 / 转行均为数据配置，不再写死成封闭枚举）
data class UserFocus(
    val stageKey: String,                        // 如 "school" | "market" | "grad_exam"（由云端/产品配置驱动）
    val stageLabel: String,                      // 展示名，如「校内破冰」「求职冲刺」
    val targetTags: Set<String> = emptySet(),    // 意向方向/目标标签（支持多选与自定义）
    val attributes: Map<String, String> = emptyMap() // 可扩展上下文（如 schoolAndMajor、topWorry）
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
    val writeConsentRules: Map<ActionCategory, ConsentMode>
)

data class IdentitySnapshot(
    val session: AuthSession,
    val nickname: String,
    val avatarKey: String,
    val focus: UserFocus,
    val preferences: AgentPreferences,
    val quota: SubscriptionQuota,
    val privacy: PrivacyGovernance
)
```

---

## 4. 全景 I/O 流转（输入源 → 过程 → 输出消费方）

| 能力链路 | 输入源（Inputs） | 处理过程（Process） | 输出源 / 消费方（Outputs） |
| --- | --- | --- | --- |
| **认证与引导初始化** | `login` / `otp` / `onb` 4 步引导 | 校验 OTP、初始化默认 `AgentPreferences` 与保守 `PrivacyGovernance`，推进 `AuthSession` 状态机 | `app/`（全局路由）、`surface/today` & `chat` |
| **阶段一键互切** | `settings` / `today` 切换按钮、或 `domain/agent` 里程碑提议 | `StageTransitionPolicy` 校验并更新 `UserFocus`，广播 `IdentitySnapshot` | `domain/signal`（切信息源组）、`domain/agent`（切上下文） |
| **用量与邀请重置** | `usageScr` / `inviteScr`、云端计费回执 | `InviteMilestonePolicy` 计算 2/5/8/13/19 人档位重置额度，执行重置 | `domain/agent`（控制分析档位与上下文预算）、`surface/settings` |
| **写入/进化审批门禁** | `domain/agent`、`domain/memory` 发起的写操作请求 | `ConsentEvaluator` 判定放行/弹窗/拦截；用户确认后签发 `ApprovalToken` | `protocol/{mcp,skill,knowledge}`（凭令牌落盘）、`surface/chat`（渲染审批卡） |
| **隐私与脱敏交接** | `privacySheet` 配置、`domain/community` 交接请求 | 输出脱敏规则集（隐藏手机号与学校）与个人 MCP 暴露状态 | `domain/community`（安全生成脱敏交接简述）、云端个人 MCP 开关 |


---

## 2026-12-09 增量更新

- `IdentitySnapshot` 新增 `joinedAtEpochMs: Long`（UI 按时间戳格式化陪伴起始日，Domain 不存格式化字符串）。
- `IdentityProfilePort` 新增 `observeFocusPresets(): Flow<List<UserFocus>>`，所有阶段预设由数据适配器下发，禁止 `surface/` 硬编码具体阶段或标签。
