# L0 Protocol Data Contracts (`protocol/`)

> **定位**：本文档是 `WHaoxM/starto-app` L0 协议层（`protocol/mcp`、`protocol/skill`、`protocol/knowledge`）的**字段级数据模型权威契约**。
> **关联架构决策**：[ADR-002](../architecture/ADR-002-protocol-mcp-and-skill.md)、[ADR-003](../architecture/ADR-003-protocol-knowledge-llm-wiki.md)

---

## 0. 数据建模硬性规范（5 问 Checklist）

本仓库所有 `protocol/` 与 `domain/` 模型必须遵守以下规范（参考 `android/nowinandroid`、Official MCP SDK、DDD）：

1. **让非法状态无法被表达**：互斥状态或条件必填字段一律使用 `sealed interface`（Kotlin）/ `enum` with associated values（Swift），禁止用多个可空字段拼装。
2. **零注释依赖**：不允许出现「仅当 `type == X` 时该字段有效」的设计。
3. **值对象代替裸 `String`**：路径、HTTPS URL、版本号、审批令牌使用零开销值对象（`@JvmInline value class` / `struct`），把校验锁死在构造入口。
4. **零框架污染**：L0 与 `domain/` 模型**零第三方依赖**，全部不可变（`val`）；JSON 序列化 DTO 与数据库 Entity 一律下沉至 `infra/`。
5. **扩展优于推翻**：面向未来演进（如 `llm-wiki → evolving-kb`）通过独立可选扩展块（如 `EvolutionMeta?`）接入，不破坏既有字段。

---

## 1. 共享值对象（Value Objects）

```kotlin
@JvmInline value class HttpsUrl(val value: String) {
    init { require(value.startsWith("https://")) { "Remote MCP must use HTTPS" } }
}

@JvmInline value class ApprovalToken(val value: String) {
    init { require(value.isNotBlank()) }
}

@JvmInline value class SemVer(val value: String) {
    init { require(Regex("""^\d+\.\d+\.\d+$""").matches(value)) }
}

@JvmInline value class WikiPath(val value: String) {
    init {
        require(value.startsWith("/raw/") || value.startsWith("/wiki/"))
        require(!value.contains("..")) { "Path traversal forbidden" }
    }
    val zone: KnowledgeZone get() = if (value.startsWith("/raw/")) KnowledgeZone.RAW else KnowledgeZone.WIKI
    val isWritable: Boolean get() = zone == KnowledgeZone.WIKI
}
```

---

## 2. `protocol/mcp/model`

```kotlin
enum class AuthState { NOT_REQUIRED, UNAUTHORIZED, AUTHORIZED, EXPIRED }
enum class RiskLevel { LOW, MEDIUM, HIGH }

sealed interface ConnectorTarget {
    data class CloudManaged(val providerKey: String, val authState: AuthState) : ConnectorTarget
    data class CloudCustomRemote(val endpoint: HttpsUrl, val authState: AuthState) : ConnectorTarget
    data class OnDeviceNative(val capabilityKey: String, val osPermissionGranted: Boolean) : ConnectorTarget
}

data class ToolDescriptor(
    val name: String,
    val description: String,
    val inputSchemaJson: String,
    val readOnlyHint: Boolean = true
)

data class ConnectorConfig(
    val id: String,
    val name: String,
    val target: ConnectorTarget,
    val readOnly: Boolean = true,
    val enabled: Boolean = false,
    val tools: List<ToolDescriptor> = emptyList()
)

data class ToolApprovalRequest(
    val approvalId: String,
    val sessionId: String,
    val connectorId: String,
    val toolName: String,
    val summary: String,
    val argumentsJson: String,
    val riskLevel: RiskLevel,
    val expiresAtEpochMs: Long
)

sealed interface ToolApprovalDecision {
    val approvalId: String
    data class Approved(override val approvalId: String, val token: ApprovalToken) : ToolApprovalDecision
    data class Denied(override val approvalId: String, val reason: String) : ToolApprovalDecision
}

data class DeviceToolInvocation(
    val invocationId: String,
    val toolName: String,
    val argumentsJson: String,
    val requiresUserConfirm: Boolean
)

sealed interface DeviceToolResult {
    val invocationId: String
    data class Success(override val invocationId: String, val payloadJson: String) : DeviceToolResult
    data class PermissionDenied(override val invocationId: String, val missingPermission: String) : DeviceToolResult
    data class UserRejected(override val invocationId: String) : DeviceToolResult
    data class Failure(override val invocationId: String, val errorCode: String, val message: String) : DeviceToolResult
}
```

---

## 3. `protocol/skill/model`

```kotlin
enum class SkillSource { SYSTEM_BUILTIN, COMMUNITY, USER_CUSTOM }

data class SkillManifest(
    val id: String,
    val name: String,
    val description: String,
    val version: SemVer,
    val source: SkillSource,
    val enabled: Boolean = true,
    val tags: Set<String> = emptySet(),
    val updatedAtEpochMs: Long
)

data class SkillDocument(
    val manifest: SkillManifest,
    val markdownBody: String,                         // 仅允许纯声明式 SOP
    val references: Map<String, String> = emptyMap(), // 可选静态参考模版
    val estimatedTokens: Int
)

data class EvalComparison(
    val scoreBefore: Double,
    val scoreAfter: Double,
    val sampleCount: Int
)

data class SkillEvolutionProposal(
    val proposalId: String,
    val skillId: String,
    val baseVersion: SemVer,
    val targetVersion: SemVer,
    val rationale: String,
    val eval: EvalComparison? = null,
    val patchDiff: String,
    val createdAtEpochMs: Long
)
```

---

## 4. `protocol/knowledge/model`

```kotlin
enum class KnowledgeZone { RAW, WIKI }

data class EvolutionMeta(
    val confidence: Float,                            // 0.0 ~ 1.0 置信度（预留给 evolving-kb）
    val freshnessScore: Float,                        // 时效衰减分
    val conflictCount: Int = 0
)

sealed interface KnowledgeEntry {
    val path: WikiPath
    val name: String
    val version: Long
    val updatedAtEpochMs: Long

    data class Folder(
        override val path: WikiPath,
        override val name: String,
        override val version: Long,
        override val updatedAtEpochMs: Long,
        val childrenCount: Int
    ) : KnowledgeEntry

    data class Document(
        override val path: WikiPath,
        override val name: String,
        override val version: Long,
        override val updatedAtEpochMs: Long,
        val evolutionMeta: EvolutionMeta? = null
    ) : KnowledgeEntry
}

data class KnowledgeDocument(
    val entry: KnowledgeEntry.Document,
    val markdownBody: String,
    val frontmatter: Map<String, String> = emptyMap(),
    val wikiLinks: Set<WikiPath> = emptySet()
)

sealed interface TreeMutation {
    data class CreateFolder(val path: WikiPath) : TreeMutation {
        init { require(path.isWritable) { "Cannot mutate /raw/ zone" } }
    }
    data class CreateDoc(val path: WikiPath, val markdownBody: String, val frontmatter: Map<String, String>) : TreeMutation {
        init { require(path.isWritable) { "Cannot mutate /raw/ zone" } }
    }
    data class UpdateDocDiff(val path: WikiPath, val unifiedDiff: String) : TreeMutation {
        init { require(path.isWritable) { "Cannot mutate /raw/ zone" } }
    }
    data class MoveNode(val from: WikiPath, val to: WikiPath) : TreeMutation {
        init { require(from.isWritable && to.isWritable) }
    }
    data class DeleteNode(val path: WikiPath) : TreeMutation {
        init { require(path.isWritable) }
    }
}

data class KnowledgeProposal(
    val proposalId: String,
    val sourceEventId: String?,
    val summary: String,
    val mutations: List<TreeMutation>,
    val conflictHints: List<String> = emptyList(),
    val createdAtEpochMs: Long
) {
    init { require(mutations.isNotEmpty()) { "Proposal must contain at least one mutation" } }
}

data class KnowledgeRevision(
    val revisionId: String,
    val summary: String,
    val affectedPaths: Set<WikiPath>,
    val committedAtEpochMs: Long
)
```

---

## 5. `protocol/card/model`（生成式 UI 卡片积木协议）

> 供 `domain/signal`（晨信简报）、`domain/agent`（对话结构化卡片）与 `domain/decision`（发展报告/路径简报）统一复用；移动端在 `designsystem/component/blocks/` 实现对应原生积木组件。

```kotlin
enum class CalloutTone { INFO, WARN, HIGHLIGHT }
enum class ActionStyle { PRIMARY, SECONDARY }

sealed interface ActionIntent {
    data class AskAgent(val prompt: String) : ActionIntent
    data class Navigate(val routeKey: String) : ActionIntent
    data class ReviewProposal(val proposalId: String) : ActionIntent
}

data class CardAction(
    val label: String,
    val style: ActionStyle,
    val intent: ActionIntent
)

data class MetricItem(val label: String, val value: String)
data class StepItem(val index: Int, val text: String, val note: String? = null, val highlighted: Boolean = false)
data class LayerItem(val title: String, val subtitle: String, val statusBadge: String? = null, val active: Boolean = false)
data class ProgressItem(val label: String, val progress: Float) {
    init { require(progress in 0f..1f) }
}
data class ComparisonRow(val left: String, val right: String)

sealed interface RichBlock {
    data class Paragraph(val text: String) : RichBlock
    data class MetricRow(val items: List<MetricItem>, val footnote: String? = null) : RichBlock
    data class StepList(val steps: List<StepItem>) : RichBlock
    data class LayerStack(val layers: List<LayerItem>) : RichBlock
    data class ProgressList(val items: List<ProgressItem>) : RichBlock
    data class ComparisonTable(val rows: List<ComparisonRow>) : RichBlock
    data class Quote(val text: String, val citation: String? = null) : RichBlock
    data class Callout(val text: String, val tone: CalloutTone = CalloutTone.INFO) : RichBlock
    data class TagGroup(val tags: List<String>) : RichBlock
    data class LinkPreview(val url: HttpsUrl, val title: String, val domain: String, val coverImageUrl: HttpsUrl? = null) : RichBlock
    data class Unknown(val fallbackText: String) : RichBlock   // 老版本 App 前向兼容降级兜底
}

data class RichCard(
    val badge: String? = null,
    val title: String,
    val blocks: List<RichBlock>,
    val actions: List<CardAction> = emptyList()
)

// 重型独立产物引用（全屏沉浸阅读，并支持一键「存入成长档案」触发 KnowledgeProposal；供 agent / community / signal 复用）
data class ArtifactRef(
    val artifactId: String,
    val title: String,
    val summary: String,
    val artifactType: String,                    // 数据驱动，如 "report" | "resume_diff" | "interview_review"
    val readMinutes: Int? = null
)
```


---

## 2026-12-09 正交原语增量更新（零补丁原则）

- **`MediaRef`**：统一跨端媒体引用（`Bundled(key: String)` | `Remote(url: HttpsUrl)`），替代零散图片字段。
- **`ActionEntry`**：统一可执行动作条目（`id`, `group`, `iconKey`, `title`, `subtitle?`, `intent: ActionIntent`），全 App 复用（灵感抽屉、对话 `+` 菜单、档案弹出菜单、全局搜索）。
- **`ActionIntent.OpenUrl(url: HttpsUrl)`**：支持系统浏览器外链跳转。
- **`TextSpan` + `RichBlock.RichText` + `RichBlock.EmbeddedCard`**：支持行内高亮可点击文本与内嵌卡片，Today 晨信直接复用 `RichCard` 渲染，零一次性补丁类。
- **`RichBlock.LinkPreview`**：新增 `badge: String?` 与 `cover: MediaRef?`。
- **`ArtifactRef`**：新增 `bodyMarkdown: String = ""`，杜绝阅读器 UI 硬编码报告正文。
