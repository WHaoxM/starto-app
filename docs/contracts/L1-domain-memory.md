# L1 Domain Contract: `domain/memory`

> **定位**：`WHaoxM/starto-app` L1 基础事实域 `domain/memory` 的目录架构、字段级数据模型、全景 I/O 契约与云端/本地存储边界（对齐原型 [xingtu_trace_prototype.html](../../prototype/xingtu_trace_prototype.html) 与 [ADR-003](../architecture/ADR-003-protocol-knowledge-llm-wiki.md)）。
> **依赖规则**：仅可依赖 L0 `protocol/knowledge` 与 L1 `domain/identity`（`ConsentGatePort`），严禁依赖 `domain/signal` 或任何 L2/L3 模块；所有模型遵守 [L0-protocol-models.md](./L0-protocol-models.md) 的 5 问数据建模规范。

---

## 1. 不可约职责（5 大真实板块）

`domain/memory` 是建立在 L0 `protocol/knowledge`（`raw/` + `wiki/` 虚拟文件树）之上的**业务语义层**：

1. **「我对你的了解」叙事画像**：对应 `/wiki/about-me.md`，长文总结用户现状与风格，支持编辑、保存与一键回滚上一版。
2. **嵌套档案文件夹树**：默认 6 大语义文件夹（经历库 / 简历 / 盯盘公司与岗位 / 已内化收藏 / 拷打错题 / 语音笔记）+ 支持用户与云端 Agent 动态新建任意嵌套文件夹与文档。
3. **唯一主简历 + JD 定制分支**：1 份通用主简历（`/wiki/resume/master.md`）+ 多份按公司/岗位派生的增量 Diff 分支（`/wiki/resume/branches/<id>.md`），支持「亮点同步回主简历（可回滚）」与「简历与经历库对账」。
4. **原始素材与外部导入**：上传 PDF 简历、导入其他 AI 记忆、随手丢链接/JD、图片附件与语音转写，原文只读落入 `/raw/` 溯源，消化后的要点提议写入 `/wiki/`。
5. **变更提案与溯源回滚**：每条资产自带强类型来源溯源（`Provenance`）；所有 AI 写入须先产出 `KnowledgeProposal`，经 `domain/identity` 门禁确认后落盘并保留回滚锚点。

---

## 2. 目录架构

```text
domain/memory/                         # 【L1 基础事实域】仅依赖 protocol/knowledge + domain/identity
├── model/                             # 纯不可变业务模型（零框架/序列化依赖）
│   ├── Provenance                     #   强类型来源溯源（FromResume / FromConversation / FromCollection / FromMockInterview / FromVoiceNote / ManualEdit）
│   ├── ArchiveFolder                  #   档案文件夹（BuiltinFolderKind 6 大类 + Custom 动态文件夹）
│   ├── MemoryItem                     #   单条档案资产（关联 WikiPath、Provenance、状态标签）
│   ├── UserUnderstanding              #   「我对你的了解」叙事画像 + 回滚锚点
│   ├── ResumeWorkspace                #   MasterResume + ResumeBranch(增量 Diff 列表 + 投递状态)
│   └── MemoryImportTask               #   外部素材导入任务（PDF / 外部 AI 记忆 / 随手收藏 / 语音）
│
├── policy/                            # 纯业务规则（无 IO、100% 可单测）
│   ├── ResumeReconcilePolicy          #   对比主简历、JD 分支与经历库，生成差异对账提案
│   └── MentorRedactionPolicy          #   读取 domain/identity 脱敏规则，过滤出可安全交接给学长的档案摘要
│
└── port/                              # 向上暴露给 L2 / surface/archive 的端口
    ├── ArchiveWorkspacePort           #   浏览/新建嵌套文件夹、读写「我对你的了解」、编辑/回滚任意条目
    ├── ResumeBranchPort               #   编辑主简历、按 JD 派生分支、将分支亮点同步回主简历
    └── MemoryIngestionPort            #   上传 PDF、导入外部 AI 记忆、随手丢收藏/语音，产出待确认提案
```

---

## 3. 字段级数据模型（5 问 Checklist 验收）

```kotlin
sealed interface Provenance {
    data class FromResume(val resumeVersion: String, val confirmedByUser: Boolean) : Provenance
    data class FromConversation(val sessionId: String, val timestampEpochMs: Long) : Provenance
    data class FromCollection(val rawPaths: Set<WikiPath>) : Provenance
    data class FromMockInterview(val sessionId: String, val timestampEpochMs: Long) : Provenance
    data class FromVoiceNote(val rawAudioPath: WikiPath) : Provenance
    data object ManualEdit : Provenance
}

enum class BuiltinFolderKind { EXPERIENCE, RESUME, WATCHLIST, COLLECTION, MISTAKE, VOICE_NOTE }

sealed interface FolderKind {
    data class Builtin(val kind: BuiltinFolderKind) : FolderKind
    data class Custom(val createdByAgent: Boolean) : FolderKind
}

data class ArchiveFolder(
    val path: WikiPath,
    val title: String,
    val subtitle: String,
    val kind: FolderKind,
    val itemCount: Int
)

data class UserUnderstanding(
    val path: WikiPath,
    val content: String,
    val updatedAtEpochMs: Long,
    val previousRevisionId: String? = null
)

enum class ApplicationStatus { DRAFTING, READY_TO_APPLY, APPLIED, INTERVIEWING, ARCHIVED }

data class ResumeDiffHunk(
    val id: String,
    val title: String,
    val summary: String
)

data class ResumeBranch(
    val branchId: String,
    val path: WikiPath,
    val targetCompanyAndRole: String,
    val status: ApplicationStatus,
    val diffs: List<ResumeDiffHunk>
)

data class ResumeWorkspace(
    val masterPath: WikiPath,
    val masterContent: String,
    val masterUpdatedAtEpochMs: Long,
    val branches: List<ResumeBranch>
)
```

---

## 4. 全景 I/O 流转（输入源 → 过程 → 输出消费方）

| 能力链路 | 输入源（Inputs） | 处理过程（Process） | 输出源 / 消费方（Outputs） |
| --- | --- | --- | --- |
| **档案浏览与动态建目录** | `surface/archive` 操作、云端 Agent 新建文件夹/文档提案 | 经 `KnowledgeTreePort` 读本地缓存/云端树；写操作经 `domain/identity` 门禁后走 `KnowledgeMutationPort` | `surface/archive`、`domain/agent` |
| **主简历与 JD 分支同步** | 编辑主简历、对话派生 JD 分支、点击「同步回主简历」 | `ResumeReconcilePolicy` 计算增量 Diff 与经历库差异，产出待确认提案并保留回滚锚点 | `surface/archive`、`surface/today`（版本同步提示卡） |
| **素材入库与消化** | 上传 PDF、粘贴外部 AI 记忆、随手丢链接/语音 | 原文只读存入 `/raw/`，云端消化提取要点后生成 `/wiki/` 写入提案 | `domain/memory`（`saved` / `exp`）、`surface/today` |
| **脱敏上下文供给** | `domain/decision`、`domain/agent`、`domain/coaching` 读取请求 | 按需读取 `KnowledgeTreePort`；`coaching` 请求须经 `MentorRedactionPolicy` 脱敏 | `domain/decision`、`domain/coaching` |

---

## 5. 云端 vs 本地存储边界（`infra/` 实现约束）

- **唯一权威真相源**：云端后端（自研通用 Agent 底座 + 垂直运行时封装）。
- **本地全量加密缓存（`infra/storage/`，Cache-Then-Network）**：`/wiki/` 整棵成长档案树与 Markdown 正文（保证地铁/面试候场无网秒开简历与错题）；离线编辑暂存本地 `PendingDraft`，联网后同步云端。
- **纯云端（按需拉取，不长驻本地）**：`/raw/` 原始大文件（PDF 原件、语音原音频、外部 AI 记忆大导出包）、向量/图谱索引与后台 Lint 任务。
