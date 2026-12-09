# Starto · 星途 Native App (`starto-app`)

**AI 时代的个人职业规划与成长 Agent — 原生移动端主仓（私有）**

## 仓库定位

- 本仓库（`WHaoxM/starto-app`）为**私有仓库**，用于沉淀星途原生移动端的架构规范、领域核心、可插拔协议层与客户端源码。
- 公开官网与零门槛浏览器 Demo 位于公开仓 [`WHaoxM/starto-site`](https://github.com/WHaoxM/starto-site)（线上地址：[startoai.top](https://startoai.top)）。

## 核心文档

- [AGENTS.md](./AGENTS.md) — AI Agent 与开发者的架构红线（第一性原理域、DAG 依赖规则、协议隔离与进化闭环）
- [ADR-001: 原生移动端第一性原理领域与可演进协议架构](./docs/architecture/ADR-001-native-domain-and-protocol-architecture.md) — 完整目录结构、依赖拓扑图与从 LLM Wiki 到可进化知识库/Skill 的演进设计
- [ADR-002: `protocol/mcp` 与 `protocol/skill` 移动端控制面与端侧桥接契约](./docs/architecture/ADR-002-protocol-mcp-and-skill.md) — 云端重执行 + 移动端轻控制面边界、声明式 Skill 规范、端侧原生能力桥接与 I/O 契约
- [ADR-003: `protocol/knowledge` 虚拟文件树契约（LLM Wiki → 自进化知识库）](./docs/architecture/ADR-003-protocol-knowledge-llm-wiki.md) — `raw/` 只读层 + `wiki/` 动态嵌套目录树、云端权威与移动端本地缓存/Diff 审批契约
- [ADR-004: 原生移动端全场景底层工程问题与架构解法清单](./docs/architecture/ADR-004-mobile-engineering-scenarios.md) — 覆盖 16 大全量真实场景、60+ 项真机底层风险、工程解法与模块归属
- [ADR-005: KMP 双端物理目录架构、全模块开源复用矩阵与 Android 首发路线](./docs/architecture/ADR-005-kmp-layout-and-open-source-reuse.md) — `shared/` 与双端 `platform-infra/` 切分、12 大模块开源复用矩阵与三阶段落地顺序
- [L0 协议层数据契约（`docs/contracts/L0-protocol-models.md`）](./docs/contracts/L0-protocol-models.md) — `protocol/{mcp,skill,knowledge}` 字段级数据模型、值对象与 5 问数据建模规范
- [L1 身份域契约（`docs/contracts/L1-domain-identity.md`）](./docs/contracts/L1-domain-identity.md) — `domain/identity` 目录架构、阶段状态机、用量配额、隐私主权与原型 I/O 流转
- [L1 记忆域契约（`docs/contracts/L1-domain-memory.md`）](./docs/contracts/L1-domain-memory.md) — `domain/memory` 目录架构、嵌套档案树、唯一主简历 + JD 分支 Diff 与云端/本地存储边界
- [L1 信号域契约（`docs/contracts/L1-domain-signal.md`）](./docs/contracts/L1-domain-signal.md) — `domain/signal` 定时巡检控制面、高信噪比情报流、线索投喂与负反馈闭环
- [L2 Agent 域契约（`docs/contracts/L2-domain-agent.md`）](./docs/contracts/L2-domain-agent.md) — `domain/agent` 流式会话、挂起中断（`AgentInterrupt`）、可扩展消息片段与 `EvolutionEvent` 闭环
- [L2 社区与价值网络域契约（`docs/contracts/L2-domain-community.md`）](./docs/contracts/L2-domain-community.md) — `domain/community` 经验蒸馏、SkillPay、双边认证内循环与站内担保履约闭环
- [演进 Backlog 与 Anti-Goals（`docs/roadmap/Backlog.md`）](./docs/roadmap/Backlog.md) — 暂缓能力清单、触发条件、预留架构插槽与明确不做清单
