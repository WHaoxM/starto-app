# L2 Domain Contract: `domain/coaching`（人类网络、经验蒸馏与双边付费内循环）

> **定位**：`WHaoxM/starto-app` L2 人类协作与价值履约域的目录架构与字段级数据契约（对齐原型 [xingtu_trace_prototype.html](../../prototype/xingtu_trace_prototype.html) 的「实战项目包 & 真人学长」并面向未来「社区经验蒸馏 + 站内双边付费内循环」演进）。
> **核心闭环原则**：
> 1. **100% 站内私域闭环**：选人/选服务 → 确认脱敏交接简述 → 站内担保支付 → 站内轻交付室 → 验收结算 → 一键沉淀进 `domain/memory`，严禁导流至外部微信/小红书私下交易；
> 2. **双边角色内循环**：任何 `UserId` 均可凭真实成长档案与 Offer/经历核验申请成为认证服务者/经验创作者（前期官方招募，后期用户自然转化内循环）；
> 3. **正交通用内核**：不写死「7~14 天项目包」或「在职学长」封闭枚举，所有服务形态与经验资产均由数据配置驱动。
> **依赖规则**：可依赖 L0 `protocol/{card,knowledge}` 与 L1 `domain/{identity,memory}`，严禁反向依赖 `surface/` 或引入支付/网络 SDK 注解。

---

## 1. 目录架构

```text
domain/coaching/                       # 【L2 人类网络与价值履约域】零第三方 SDK 依赖
├── model/                             # 4 个正交通用原语
│   ├── DistilledEntry                 #   社区蒸馏经验资产（复用 RichCard，支持一键安装 Skill 或导入档案）
│   ├── ProviderProfile                #   认证服务者/创作者资料 + ProviderApplication（任何人可申请内循环）
│   ├── ServiceOffering                #   通用付费服务商品（配置化，绑定合规 PaymentChannel）
│   └── ServiceOrder                   #   站内担保履约订单 + HandoffBrief(脱敏交接) + FulfillmentMessage(轻交付室)
│
└── port/                              # 向上暴露给 surface/hub & settings 的端口
    ├── CommunityDistillPort           #   浏览/检索社区蒸馏经验、一键吸收进档案或安装 Skill
    ├── ProviderEnrollmentPort         #   提交/查询服务者认证申请、发布与管理个人服务商品
    └── ServiceFulfillmentPort         #   生成脱敏交接简述、发起站内担保下单、轻交付室互动、验收结算与沉淀入档案
```

---

## 2. 字段级数据模型（5 问 Checklist + 去垂直化验收）

```kotlin
// 1. 社区蒸馏经验资产（不写死「面经/专栏/项目拆解」枚举）
data class DistilledEntry(
    val entryId: String,
    val authorUserId: UserId,
    val category: String,                        // 数据驱动，如 "interview_exp" | "career_path" | "project_playbook"
    val card: RichCard,                          // 复用 L0 protocol/card 展示蒸馏要点
    val installableSkillId: String? = null,      // 可选：附带可一键安装的声明式 Skill
    val priceCents: Int = 0,                     // 0 表示免费社区经验，>0 为付费精选资产
    val publishedAtEpochMs: Long
)

// 2. 双边角色内循环：任何人可申请成为认证服务者
enum class VerificationStatus { NOT_APPLIED, UNDER_REVIEW, VERIFIED, REJECTED }

data class ProviderApplication(
    val applicationId: String,
    val applicantUserId: UserId,
    val expertiseTags: Set<String>,              // 如「后端开发」「AI Agent」「港校申博」
    val proofSummary: String,                    // 核验材料摘要（Offer/在职/项目证明，原件走云端隐私审核）
    val status: VerificationStatus
)

data class ProviderProfile(
    val userId: UserId,
    val displayName: String,                     // 如「林学长 · 字节后端」
    val verifiedBadge: String,                   // 如「已核实 · 在职后端」
    val expertiseTags: Set<String>,
    val bio: String,
    val completedOrderCount: Int = 0
)

// 3. 通用付费服务商品（100% 站内支付，按 iOS/Android 合规自动路由支付通道）
enum class PaymentChannel { APPLE_IAP, WECHAT_PAY_SDK, ALIPAY_SDK }

data class ServiceOffering(
    val offeringId: String,
    val providerUserId: UserId,
    val serviceType: String,                     // 配置化，如 "sprint_project" | "async_review" | "mock_interview"
    val title: String,
    val description: String,
    val priceCents: Int,
    val paymentChannel: PaymentChannel           // 纯数字内容走 APPLE_IAP；真人 1v1 服务合规走站内微信/支付宝 SDK
)

// 4. 脱敏交接简述 + 站内担保履约状态机 + 轻交付室
data class HandoffBrief(
    val briefId: String,
    val summaryMarkdown: String,                 // 由 domain/memory + domain/identity 脱敏规则生成（不含手机号与学校）
    val confirmedByUser: Boolean = false
)

enum class OrderStatus {
    PENDING_PAYMENT,         // 待站内支付
    HANDOFF_CONFIRMED,       // 已支付，脱敏交接简述已发给服务方
    IN_PROGRESS,             // 服务进行中（站内轻交付室开启）
    DELIVERED,               // 服务方已提交交付物，待用户验收
    COMPLETED,               // 已验收结算（资金打给服务方，可一键沉淀入档案）
    REFUNDED                 // 已退款
}

data class FulfillmentMessage(
    val messageId: String,
    val senderUserId: UserId,
    val text: String,
    val attachmentUrls: List<HttpsUrl> = emptyList(),
    val sentAtEpochMs: Long
)

data class ServiceOrder(
    val orderId: String,
    val buyerUserId: UserId,
    val providerUserId: UserId,
    val offeringId: String,
    val status: OrderStatus,
    val handoff: HandoffBrief,
    val messages: List<FulfillmentMessage> = emptyList(),
    val distilledProposalId: String? = null,     // 验收后生成的 KnowledgeProposal ID，支持一键存入 domain/memory
    val createdAtEpochMs: Long
)
```
