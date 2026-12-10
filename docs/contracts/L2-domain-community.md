# L2 Domain Contract: `domain/community`（社区、经验蒸馏、SkillPay 与站内履约闭环）

> **定位**：`WHaoxM/starto-app` L2 社区与价值网络域（原 `domain/coaching` 演进升维）的目录架构与字段级数据契约。
> **核心闭环原则**：
> 1. **正交通用内核**：通过 `ListingPayload`（蒸馏经验 / 声明式 Skill / 真人服务）× `Pricing`（免费 / 付费）正交组合，避免过早垂直化；
> 2. **100% 站内私域闭环**：数字资产即时解锁（付费 Skill 支持云端托管防搬运）；真人 1v1 服务走站内担保支付 + 脱敏交接简述 + 轻交付室 + 验收后一键沉淀进 `domain/memory`，严禁导流外站；
> 3. **双边认证内循环**：任何 `UserId` 均可凭真实成长档案与核验背书申请成为认证创作者/服务者，自主选择免费分享或付费上架。
> **依赖规则**：可依赖 L0 `protocol/{card,skill,knowledge}` 与 L1 `domain/{identity,memory}`，严禁反向依赖 `surface/` 或引入支付/网络 SDK 注解。

---

## 1. 目录架构

```text
domain/community/                      # 【L2 社区、经验蒸馏与站内价值闭环】零支付/网络 SDK 依赖
├── model/
│   ├── CreatorProfile                 # 创作者/服务者资料 + CreatorApplication（任何 UserId 可申请内循环）
│   ├── CommunityListing               # 统一上架物 = ListingPayload(经验|Skill|真人服务) × Pricing(免费|付费)
│   └── CommunityOrder                 # 站内交易与履约（InstantUnlocked | HumanEscrow + 脱敏交接 + 轻交付室）
│
└── port/
    ├── CommunityCatalogPort           # 浏览/检索社区上架物、一键免费吸收/安装 Skill
    ├── CreatorStudioPort              # 申请认证、把个人经验蒸馏为 Skill/帖子并自主选择免费或付费上架
    └── InAppFulfillmentPort           # 站内下单支付、确认脱敏交接简述、轻交付室互动、验收结算与反哺档案
```

---

## 2. 字段级数据模型（5 问 Checklist + 正交通用内核）

```kotlin
// 1. 双边内循环：任何用户可申请成为认证创作者/服务者
enum class VerificationStatus { NOT_APPLIED, UNDER_REVIEW, VERIFIED, REJECTED }

data class CreatorApplication(
    val applicationId: String,
    val applicantUserId: UserId,
    val expertiseTags: Set<String>,
    val proofSummary: String,
    val status: VerificationStatus
)

data class CreatorProfile(
    val userId: UserId,
    val displayName: String,
    val verifiedBadge: String? = null,           // 认证后展示，如「已核实 · 在职后端」
    val expertiseTags: Set<String>,
    val bio: String
)

// 2. 正交维度 A：定价与站内支付通道（100% 站内闭环，不跳外站）
enum class PaymentChannel { APPLE_IAP, WECHAT_PAY_SDK, ALIPAY_SDK }

sealed interface Pricing {
    data object Free : Pricing
    data class Paid(
        val priceCents: Int,
        val channel: PaymentChannel              // 数字内容(经验/Skill)走 APPLE_IAP；真人 1v1 走站内微信/支付宝
    ) : Pricing {
        init { require(priceCents > 0) }
    }
}

// 3. 正交维度 B：上架物交付形态（同一套壳承接 3 种业务，永不垂直硬编码）
sealed interface ListingPayload {
    data class DistilledNote(
        val card: RichCard,                      // 复用 L0 protocol/card
        val artifactRef: ArtifactRef? = null     // 深度全文
    ) : ListingPayload

    data class DeclarativeSkill(
        val skillId: String,                     // 绑定 L0 protocol/skill
        val previewCard: RichCard,               // 免费预览效果卡片
        val cloudHostedOnly: Boolean = true      // 付费 Skill 默认云端托管解锁，防明文搬运盗版
    ) : ListingPayload

    data class HumanService(
        val serviceType: String,                 // 配置化，如 "sprint_project" | "async_review" | "mock_interview"
        val deliverySpec: String                 // 交付说明（如「7~14 天课题 + 2 次异步点评」）
    ) : ListingPayload
}

data class CommunityListing(
    val listingId: String,
    val creator: CreatorProfile,
    val title: String,
    val tags: Set<String>,
    val payload: ListingPayload,
    val pricing: Pricing,
    val publishedAtEpochMs: Long
)

// 4. 站内履约状态机（区分「数字资产即时解锁」与「真人服务担保履约」）
data class HandoffBrief(
    val briefId: String,
    val summaryMarkdown: String,                 // 经 domain/identity 脱敏规则生成（不含手机号与学校）
    val confirmedByUser: Boolean = false
)

enum class EscrowPhase {
    PENDING_PAY, HANDOFF_SENT, IN_PROGRESS, DELIVERED, COMPLETED, REFUNDED
}

data class FulfillmentMessage(
    val messageId: String,
    val senderUserId: UserId,
    val text: String,
    val attachmentUrls: List<HttpsUrl> = emptyList(),
    val sentAtEpochMs: Long
)

sealed interface FulfillmentState {
    data class InstantUnlocked(val unlockedAtEpochMs: Long) : FulfillmentState

    data class HumanEscrow(
        val phase: EscrowPhase,
        val handoff: HandoffBrief,
        val messages: List<FulfillmentMessage> = emptyList(),
        val distilledProposalId: String? = null  // 验收后生成的 KnowledgeProposal，一键沉淀回 domain/memory
    ) : FulfillmentState
}

data class CommunityOrder(
    val orderId: String,
    val buyerUserId: UserId,
    val listingId: String,
    val state: FulfillmentState,
    val createdAtEpochMs: Long
)
```


---

## 2026-12-09 增量更新

- `CommunityListing` 新增 `subtitle: String`、`cover: MediaRef?`、`featured: Boolean`；设置页推荐横幅直接投影 `featured == true` 的商品条目，无需额外补丁类。
