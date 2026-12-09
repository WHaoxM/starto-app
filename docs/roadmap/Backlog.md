# Starto Native App — Feature Backlog & Anti-Goals

> **定位**：记录暂缓/延后但未来可能需要演进的能力清单、触发条件与已预留架构插槽。具体 MVP 范围待产品最终拍板。

---

## 1. 演进 Backlog（暂缓但预留架构插槽）

| 能力 | 暂缓原因 | 建议触发条件 | 已预留的架构插槽 |
| --- | --- | --- | --- |
| **自定义 Remote MCP（URL / JSON 接入）** | 99% 学生用户无配置门槛需求，前期 SSRF/校验 ROI 低 | 出现明显极客/进阶用户诉求 | `protocol/mcp`（`ConnectorTarget.CloudCustomRemote` + `RemoteMcpValidator`） |
| **桌面小组件（Widget）与灵动岛** | 涉及双端独立进程与共享存储适配，工程成本高 | 主 App 核心留存跑通后 | `surface/widget/` + `infra/storage/`（App Group / DataStore） |
| **社区经验蒸馏与 SkillPay 商店** | 需先积累足够种子用户与优质经验供给 | 社区内容沉淀达到冷启动阈值 | `domain/community`（`CommunityListing` = `ListingPayload × Pricing`）+ `protocol/skill` |
| **双边创作者入驻后台 & 站内轻交付室** | 早期种子学长由官方招募，无需重型双边后台 | 跑通首批真实付费单后 | `domain/community`（`CreatorApplication` + `FulfillmentState.HumanEscrow`） |
| **知识引擎升级：`llm-wiki → evolving-kb`** | 当前 Markdown Wiki 已足够清晰透明 | 单用户档案超过百篇、出现明显事实冲突 | `protocol/knowledge/adapter/evolving-kb/`（`EvolutionMeta` 扩展块） |
| **多端离线双向冲突合并** | 初期离线做到只读秒开 + 草稿队列即可 | 多设备并发编辑成为高频痛点 | `domain/memory` + `infra/storage/`（`baseVersion` 乐观锁） |
| **A2A 多 Agent 协作协议与独立交互式能力图谱** | 当前决策计算由云端底座经 `RichCard` 送达，无需独立端侧模块 | 产品形态演进出独立图谱页面或跨 Agent 联邦协作 | `protocol/a2a/`、`domain/decision/` |

---

## 2. 已确认的 Anti-Goals（明确不做）

- ❌ 聊天气泡内暴露开发者视角的「冗长思考过程（`Reasoning`）」与原始技术工具调用参数；
- ❌ 移动端下载或执行第三方含可执行 `scripts/` 的社区 Skill 包；
- ❌ 将付费用户导流至外部微信/小红书私下转账；
- ❌ 在手机本地运行重型端侧大模型（GGUF/MLX）。
