# Starto Native App — MVP Scope & Post-MVP Backlog

> **原则**：MVP 阶段只做最核心的 5 根承重柱，快速跑通真实用户留存与闭环；被舍弃/延后的能力全部沉淀至 Backlog，并已在 L0–L2 契约中预留好零重构扩展插槽。

---

## 1. MVP Scope（v1.0 必须死守的 5 根承重柱）

| 承重柱 | 核心体验 | 对应核心契约 |
| --- | --- | --- |
| **1. 30 秒极简冷启动** | 登录 / OTP、起名、`UserFocus`、可选上传简历或跳过，快速进主屏 | `domain/identity` |
| **2. 今日晨信（`today`）** | 每天 2~3 张高信噪比可视化简报（`RichCard` 积木），点击直接进聊天追问 | `domain/signal` + `protocol/card` |
| **3. 伴随式主聊天流（`chat`）** | 极简加载态（不暴露思考过程）、SSE 断点续传、智能吸底、`RichCard`、长文 `Artifact` 全屏阅读、写入档案前确认卡 | `domain/agent` + `protocol/card` |
| **4. 透明可编辑成长档案（`archive`）** | 「我对你的了解」、嵌套 `/wiki/` 文件夹、唯一主简历 + JD 分支 Diff（支持回滚、无网秒开只读） | `domain/memory` + `protocol/knowledge` |
| **5. 系统分享一键丢收藏** | 微信/小红书/牛客/浏览器点系统「分享 → 星途」，一步丢进随手收藏 | `app/` + `domain/memory` |

*(注：MVP 阶段信息源采用**官方托管一键开关**；真人学长服务采用**轻量预约 + 脱敏交接简述**验证付费意愿；`demoFlavor` 与 `prodFlavor` 双变体同步就位。)*

---

## 2. Post-MVP Backlog（按演进阶段与触发条件）

| 优先级 | Backlog 能力 | 为什么延后？ | 触发开启条件 | 已预留的架构插槽 |
| --- | --- | --- | --- | --- |
| **P1 (V1.5)** | **自定义 Remote MCP（URL / JSON 接入）** | 99% 学生用户无配置门槛需求，前期 SSRF/校验 ROI 低 | 出现明显极客/进阶用户诉求 | `protocol/mcp`（`ConnectorTarget.CloudCustomRemote` + `RemoteMcpValidator`） |
| **P1 (V1.5)** | **桌面小组件（Widget）与灵动岛** | 涉及双端独立进程与共享存储适配，不决定早期留存 | 主 App 次月留存跑通后 | `surface/widget/` + `infra/storage/`（App Group / DataStore） |
| **P1 (V1.5)** | **社区经验蒸馏与 SkillPay 商店** | 需先积累足够种子用户与优质经验供给 | 社区内容沉淀达到冷启动阈值 | `domain/community`（`CommunityListing` = `ListingPayload × Pricing`）+ `protocol/skill` |
| **P2 (V2.0)** | **双边创作者入驻后台 & 站内轻交付室** | 早期种子学长由官方招募，无需重型双边后台 | 跑通首批 50~100 单真实付费后 | `domain/community`（`CreatorApplication` + `FulfillmentState.HumanEscrow`） |
| **P2 (V2.0)** | **知识引擎升级：`llm-wiki → evolving-kb`** | MVP 阶段 Markdown Wiki 已足够清晰透明 | 单用户档案超过百篇、出现明显事实冲突 | `protocol/knowledge/adapter/evolving-kb/`（`EvolutionMeta` 扩展块） |
| **P2 (V2.0)** | **多端离线双向冲突合并** | MVP 离线只做只读秒开 + 草稿队列即可 | 多设备并发编辑成为高频痛点 | `domain/memory` + `infra/storage/`（`baseVersion` 乐观锁） |
| **P3 (未来)** | **A2A 多 Agent 协作协议与独立交互式能力图谱** | 当前决策计算由云端底座经 `RichCard` 送达，无需独立端侧模块 | 产品形态演进出独立图谱页面或跨 Agent 联邦协作 | `protocol/a2a/`、`domain/decision/` |

---

## 3. 明确永久不做（Anti-Goals）

- ❌ 聊天气泡内暴露开发者视角的「冗长思考过程（`Reasoning`）」与原始技术工具调用参数；
- ❌ 移动端下载或执行第三方含可执行 `scripts/` 的社区 Skill 包；
- ❌ 将付费用户导流至外部微信/小红书私下转账；
- ❌ 在手机本地运行重型端侧大模型（GGUF/MLX）。
