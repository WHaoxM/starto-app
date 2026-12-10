# L1 Domain Contract: `domain/signal`

> **定位**：`WHaoxM/starto-app` L1 基础事实域 `domain/signal` 的目录架构、字段级数据模型、全景 I/O 契约与云端/本地边界（对齐原型 [xingtu_trace_prototype.html](../../prototype/xingtu_trace_prototype.html) 与 [ADR-002](../architecture/ADR-002-protocol-mcp-and-skill.md)）。
> **与 `protocol/mcp` 的清晰分界**：
> - `protocol/mcp`（L0 管道层）负责连接器开关、OAuth 授权、自定义 Remote MCP 校验与工具审批；
> - `domain/signal`（L1 感知与降噪域）**绝不重复封装 MCP 连接器**，只负责「盯盘巡检任务管理、滤出的高信噪比情报、人机协作线索投喂与负反馈调优」。
> **依赖规则**：仅可依赖 L0 `protocol/` 值对象（如 `HttpsUrl`）与 L1 `domain/identity`（`UserFocus`），严禁依赖 `domain/memory` 或任何 L2/L3 模块。

---

## 1. 不可约职责（3 大核心板块）

1. **云端定时巡检控制面（Watch Routines）**：管理后台周期任务（如早间岗位雷达、周五晚盘点收藏、两周一次简历对账）的启停、频率与手动触发。
2. **高信噪比情报流（Signal Briefs）**：消费云端降噪后的少量高价值情报，附带可信度分层与干净的来源链接（`SignalSourceRef`），按 `UserFocus` 自动排校内/全网主辅顺序。
3. **人机协作与负反馈闭环（Clue Intake & Feedback）**：支持用户主动投喂校园墙/私群线索；支持对情报卡片提交负反馈（`目标不符 / 信息有误 / 不感兴趣`）并立即乐观隐藏，反哺云端降噪权重。

---

## 2. 目录架构

```text
domain/signal/                         # 【L1 感知与降噪域】零第三方框架依赖
├── model/                             # 仅保留 3 个不可约核心模型（砍掉多余工程自嗨指标）
│   ├── WatchRoutine                   #   定时巡检/盯盘任务（频率、启用状态、上次运行摘要）
│   ├── SignalBrief                    #   单条高信噪比情报（可信度、相关性摘要、要点、来源链接、后续追问）
│   └── SignalFeedback                 #   负反馈（ADJUST / IRRELEVANT / INACCURATE / NOT_INTERESTED）
│
├── policy/                            # 纯本地展示规则（无 IO、100% 可单测）
│   └── TrackPriorityPolicy            #   按 domain/identity 的 UserFocus 决定校内脉络 vs 全网信号的主辅排序
│
└── port/                              # 向上暴露给 L2 / surface/today & hub 的端口
    ├── SignalFeedPort                 #   拉取今日情报流（本地缓存优先）、乐观隐藏与提交负反馈
    ├── WatchRoutinePort               #   管理云端定时巡检任务（启停、改频率、手动触发一次）
    └── ClueIntakePort                 #   人机协作：用户主动投喂校园墙/私群线索给云端提取
```

---

## 3. 字段级数据模型（5 问 Checklist 验收）

```kotlin
enum class SignalTrack { CAMPUS, WEB, CUSTOM }

enum class TrustLevel {
    AUTHORITATIVE,       // 权威 / 实时雷达
    VERIFIED,            // 已核实样本
    HUMAN_COOP,          // 人机协作（校园墙/私群）
    LONG_TAIL,           // 长尾一手
    UNVERIFIED_CUSTOM    // 自定义 · 未经审核
}

// 1. 定时巡检任务（云端调度，移动端控制面）
data class WatchRoutine(
    val id: String,
    val title: String,                           // 如「每天早间岗位雷达」「每周五晚盘点随手收藏」
    val cadenceLabel: String,                    // 如「每天 08:00」「每隔 14 天」
    val enabled: Boolean,
    val lastRunSummary: String? = null           // 如「今天没有变化」或「新增 2 个岗位」
)

// 2. 单条高信噪比情报（内容区直接复用 L0 protocol/card 的 RichCard）
data class SignalSourceRef(
    val label: String,                           // 如「学院通知 · 今早 08:02」
    val url: HttpsUrl? = null                    // 可选原文链接
)

data class SignalBrief(
    val id: String,
    val track: SignalTrack,
    val trustLevel: TrustLevel,
    val card: RichCard,                          // 可视化积木卡片（支持步骤/KPI/对照表/进度条等）
    val source: SignalSourceRef,
    val fetchedAtEpochMs: Long
)

data class SignalFeedSnapshot(
    val primaryTrack: SignalTrack,
    val items: List<SignalBrief>,
    val updatedAtEpochMs: Long,
    val statusNote: String? = null               // 可选轻量状态提示，UI 可随时忽略
)

// 3. 负反馈闭环
enum class SignalFeedbackReason { ADJUST, IRRELEVANT, INACCURATE, NOT_INTERESTED }

data class SignalFeedback(
    val signalId: String,
    val reason: SignalFeedbackReason,
    val submittedAtEpochMs: Long
)
```

---

## 4. 云端 vs 本地边界（`infra/` 实现约束）

- **云端做（重算与调度）**：定时巡检调度、调用外部 MCP 抓取、去重与降噪过滤、结合档案生成相关性摘要、吸收负反馈调整权重。
- **移动端本地做（轻缓存与控制面）**：
  1. `infra/storage/` 缓存最近一轮 `SignalFeedSnapshot`（打开「今日」秒开不白屏）；
  2. 提交 `SignalFeedback` 时本地乐观隐藏卡片，异步回传云端；
  3. 按 `UserFocus` 执行 `TrackPriorityPolicy` 排序；
  4. 提交巡检任务开关与校园线索投喂。


---

## 2026-12-09 增量更新

- `SignalFeedSnapshot` 新增 `digests: Map<SignalTrack, RichCard>`，各阶段晨间简报信直接复用 L0 `RichCard`（`RichBlock.RichText` + `RichBlock.EmbeddedCard`）。
- `WatchRoutine` 统一早晚报偏好（`#prefSheet`）与定时任务（`#agentScr`）：新增 `scheduleTime: DailyTime`、`prompt: String`、`suggestedTags: List<String>`，并在 `WatchRoutinePort` 新增 `updateRoutine(...)`。
