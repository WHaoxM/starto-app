# ADR-003: `protocol/knowledge` 虚拟文件树契约（LLM Wiki → 自进化知识库）

- **状态**：Accepted（已定稿）
- **日期**：2026-12-09
- **关联文档**：[ADR-001](./ADR-001-native-domain-and-protocol-architecture.md)、[ADR-002](./ADR-002-protocol-mcp-and-skill.md)
- **适用范围**：`WHaoxM/starto-app` L0 知识引擎层（`protocol/knowledge/`）及其 `infra/` 实现归属

---

## 1. 背景与核心决策

在星途（Starto）中，**LLM Wiki 不仅是 Agent 的记忆底座，它本身就是 App「成长档案（`surface/archive`）」的数据本体**。云端 Agent 在与用户对话的过程中，可以动态创建嵌套文件夹、子文件夹与 Markdown 文档（如经历库、唯一主简历 + JD 增量分支、面试错题复盘）。

参考 Karpathy 的 `LLM Wiki` 三层范式（`raw/` + `wiki/` + `schema`，配 `index.md` / `log.md` 与 `Ingest / Query / Lint` 闭环）以及开源分层 Markdown 记忆实践（`Astro-Han/karpathy-llm-wiki`、`tigerless-labs/agent-memory`、`ucsandman/markdown-agent-memory`），确立以下核心决策：

1. **虚拟文件树模型（Virtual File Tree）**：
   - `raw/`（**只读原始层**）：用户上传的原始 PDF 简历、导入的外部 AI 记忆、面试逐字稿。**Agent 只读不改**，作为绝对溯源真相。
   - `wiki/`（**Agent 与用户共维护的嵌套目录层**）：支持任意嵌套文件夹与 Markdown 文档、`YAML Frontmatter` 与 `[[WikiLink]]` 双向链接；包含 `index.md`（全局内容目录）与 `log.md`（按时间追加的成长变更轨迹）。
   - `schema`（**云端目录规范**）：由云端 Agent 运行时持有，约束目录命名与嵌套深度，防止对话产生碎片化垃圾目录。
2. **云端权威 + 移动端本地缓存与审批控制面**（延续 ADR-002 原则）：
   - **云端（自研通用 Agent 底座 + 垂直运行时封装）**：持有权威知识库、负责对话归档（Ingest）、检索编译（Query）、定期体检（Lint）并生成变更提案。
   - **移动端（`starto-app`）**：维护本地离线只读/草稿缓存（保证 `surface/archive` 秒开与无网可看）、提供目录树浏览与 Markdown 编辑、以及承接云端下发的「档案变更卡片（Diff 审批）」。
3. **零重构演进插槽（`llm-wiki/` → `evolving-kb/`）**：
   - `domain/memory` 永远只依赖 `protocol/knowledge/port/` 下的抽象端口（`KnowledgeTreePort`、`KnowledgeMutationPort`）。
   - 当前基线为 `llm-wiki/`（Markdown + Frontmatter + WikiLink + 文本 Diff）；未来升级至 `evolving-kb/`（置信度衰减、冲突检测消解、睡眠期自动整理与 Lint 报告）时，`domain/memory` 与 `surface/archive` **零代码重写**。

---

## 2. 档案虚拟文件树示例

```text
archive-vault/                         # 云端权威真相源，移动端本地缓存
├── raw/                               # 【只读】原始资料（PDF简历、外部AI记忆导入）
└── wiki/                              # 【Agent + 用户共维护】支持动态嵌套文件夹与文件
    ├── index.md                       #   全局目录摘要
    ├── log.md                         #   成长变更时间线
    ├── resume/
    │   ├── master.md                  #   唯一主简历
    │   └── branches/bytedance-be.md   #   岗位定制增量 Diff 分支
    ├── experiences/
    │   └── 2026-暑期实习/美团后端.md   #   Agent 根据对话动态创建的嵌套目录与文件
    └── interviews/
        └── 字节一面错题复盘.md
```

---

## 3. 标准目录架构

### 3.1 L0 知识引擎契约层（`protocol/knowledge/`）

```text
protocol/
└── knowledge/                         # 【L0 知识引擎契约层】零业务/网络/存储依赖
    ├── model/
    │   ├── KnowledgeEntry             # 树节点（path、parentPath、kind: FOLDER|DOCUMENT、title、zone: RAW|WIKI、version、confidence?）
    │   ├── KnowledgeDocument          # 文档详情（entry + markdownBody + frontmatter + wikiLinks[]）
    │   ├── TreeMutation               # 原子树变更（CreateFolder / CreateDoc / UpdateDocDiff / MoveNode / DeleteNode）
    │   ├── KnowledgeProposal          # 云端 Agent 提出的一组变更提案（mutations[]、rationale、conflictHints?、sourceEventId）
    │   └── KnowledgeRevision          # 历史版本快照（支持整棵树或单文件回滚）
    ├── port/
    │   ├── KnowledgeTreePort          # 浏览与检索：listChildren(path) / getTree() / readDoc(path) / query(keyword)
    │   └── KnowledgeMutationPort      # 写入与进化：propose(mutations) / commit(proposalId) / reject(proposalId) / rollback(revisionId)
    └── adapter/
        ├── llm-wiki/                  # [当前基线] 解析 Frontmatter、[[WikiLink]]、index.md/log.md 与 Markdown Diff
        └── evolving-kb/               # [未来插槽] 扩展置信度衰减、冲突消解提示与 Lint 体检报告映射
```

### 3.2 对应的基础设施实现层（`infra/`）

- `infra/data-adapter/mock/`（`demoFlavor`）：提供内存预置的档案文件树与模拟 `KnowledgeProposal`，支持离线演示。
- `infra/data-adapter/remote/`（`prodFlavor`）：对接云端自研通用 Agent 底座知识库 API，同步目录树、提交用户编辑与审批决策。
- `infra/storage/`：本地加密数据库 / 文件缓存，实现无网秒开与离线草稿暂存。

---

## 4. 核心端口的输入 → 过程 → 输出（I/O 契约）

| 链路 | 输入（Input） | 过程（Process） | 输出（Output） |
| --- | --- | --- | --- |
| **浏览与检索**<br>（`KnowledgeTreePort`） | `path`（目录/文档路径）或 `keyword` / `tags` | 1. 优先读取本地缓存以保证首屏秒开，后台与云端对齐版本<br>2. 经 `adapter/llm-wiki` 解析 Frontmatter 与 `[[WikiLink]]` | `KnowledgeEntry[]`（目录树节点）或 `KnowledgeDocument`（文档详情） |
| **对话驱动变更提案**<br>（`KnowledgeMutationPort.propose`） | 用户手动编辑或云端 Agent 下发的 `TreeMutation[]`（如新建嵌套文件夹 + 写复盘文档） | 1. 校验目标路径严禁写入 `raw/` 只读区<br>2. 生成带路径树预览与 Markdown Diff 的 `KnowledgeProposal`（**不直接落盘**） | `KnowledgeProposal`（上抛给 `domain/agent` + `domain/identity` 弹窗确认） |
| **确认落盘 / 回滚**<br>（`KnowledgeMutationPort.commit / rollback`） | 经 `domain/identity` 审批通过的 `proposalId`（或目标 `revisionId`） | 1. 同步至云端执行原子落盘并更新 `index.md` / `log.md`<br>2. 刷新移动端本地缓存并通知 `surface/archive` 更新目录树 | 最新 `KnowledgeRevision` 与受影响的 `KnowledgeEntry[]` |

---

## 5. 严格单向依赖拓扑

```mermaid
flowchart BT
    subgraph L0["L0: protocol/knowledge/ (零外部依赖)"]
        KB_P["protocol/knowledge/{model, port, adapter}"]
    end

    subgraph L1L2["L1-L2: domain/ (仅消费 port & model)"]
        MEM["domain/memory"]
        AG["domain/agent"]
        ID["domain/identity"]
    end

    subgraph INFRA["infra/ (实现 port，由 app/ 注入)"]
        MOCK["infra/data-adapter/mock"]
        REMOTE["infra/data-adapter/remote"]
        STORE["infra/storage (本地缓存)"]
    end

    MEM --> KB_P
    MEM --> ID
    AG --> MEM
    AG --> ID
    MOCK -.实现.-> KB_P
    REMOTE -.实现.-> KB_P
    REMOTE --> STORE
```
