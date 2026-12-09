# ADR-001: 原生移动端第一性原理领域与可演进协议架构

- **状态**：Accepted（已定稿）
- **日期**：2026-12-09
- **适用范围**：`WHaoxM/starto-app` 原生移动端（Android Kotlin + Jetpack Compose / iOS SwiftUI 通用）

---

## 1. 背景与核心约束

1. **避免按页面切域**：底部 Tab 与页面形态（如晨信、对话、档案）会随产品迭代频繁重组，不能作为核心业务域边界。
2. **吸收外部 AI 标准演进**：MCP、Agent Skills、A2A 以及四大 AI 公司持续发布的新协议会快速迭代，不能让具体厂商协议侵入业务层。
3. **支持知识库与 Skill 自进化**：当前个人档案底层为 **LLM Wiki**，后续将演进为**可进化知识库与可进化 Skill**（结合交互反馈与评测持续自我修订），必须在架构层预留零重构插槽。
4. **公开 Demo 与私有正式版共用 UI**：不在组件层区分公开/私有，仅在数据适配层通过构建变体切换 `mock/` 与 `remote/`。

---

## 2. 第一性原理 6 大核心域与 DAG 依赖拓扑

```mermaid
flowchart BT
    subgraph L0["L0 协议与演进内核 (protocol/) — 吸收外部标准与新范式"]
        P_MCP["MCP 协议端口\n(外部数据源/工具)"]
        P_SKILL["Evolvable Skill 端口\n(技能定义/评测/自进化)"]
        P_KB["Knowledge Engine 端口\n(LLM Wiki → 自进化知识库)"]
        P_A2A["A2A / 卡片交互协议\n(多端/多Agent协作)"]
    end

    subgraph L1["L1 基础事实域 (彼此独立，严禁循环依赖)"]
        ID["identity\n身份 · 阶段 · 权限边界"]
        MEM["memory\n活记忆与个人资产"]
        SIG["signal\n外部感知与降噪"]
    end

    subgraph L2["L2 智能编排与计算域 (消费 L1)"]
        DEC["decision\n图谱匹配与路径计算"]
        AG["agent\n运行时 · 上下文预算 · 进化闭环"]
        COA["community\n社区经验蒸馏 · SkillPay · 站内履约"]
    end

    subgraph L3["L3 呈现层 (surface/) — 随时改版不伤下层"]
        UI["Today / Chat / Archive / Hub / Widget"]
    end

    MEM --> P_KB
    MEM --> ID
    SIG --> P_MCP
    SIG --> ID

    DEC --> MEM
    DEC --> SIG
    AG --> ID
    AG --> MEM
    AG --> SIG
    AG --> DEC
    AG --> P_SKILL
    AG --> P_A2A
    COA --> ID
    COA --> MEM
    COA --> DEC

    UI --> L2
    UI --> L1
```

---

## 3. 标准目录架构

```text
starto-native/
├── protocol/                         # 【L0 协议与进化内核】零业务耦合
│   ├── mcp/                          #   MCP 协议适配（只读信息源与工具调用）
│   ├── skill/                        #   Skill 规范 + EvolvableSkill 评测/自进化接口
│   ├── knowledge/                    #   知识引擎抽象端口（read / propose / commit / rollback / evolve）
│   │   ├── llm-wiki/                 #     当前实现：Markdown LLM Wiki
│   │   └── evolving-kb/              #     未来插槽：可进化知识库引擎
│   └── a2a/                          #   A2A 与结构化交互卡片协议
│
├── domain/                           # 【L1-L2 核心领域层】纯业务逻辑与状态
│   ├── identity/                     #   [L1] 身份、成长阶段状态机、Agent 人格与权限边界
│   ├── memory/                       #   [L1] 经历库、唯一主简历+增量分支 Diff、错题复盘
│   ├── signal/                       #   [L1] 双轨信息源巡检、降噪过滤与命中归因
│   ├── decision/                     #   [L2] 能力图谱、岗位匹配、攀岩路径、发展报告
│   ├── agent/                        #   [L2] 流式引擎、上下文预算、EvolutionEvent 进化闭环
│   └── community/                    #   [L2] 社区经验蒸馏、SkillPay、双边认证内循环与站内担保履约
│
├── infra/                            # 【基础设施层】纯技术实现
│   ├── network/                      #   HTTP 客户端、SSE 流式通道、鉴权拦截
│   ├── storage/                      #   本地数据库与离线缓存
│   └── data-adapter/                 #   公开 Mock 与私有真实后端唯一分界线
│       ├── mock/                     #     离线演示实现（demoFlavor）
│       └── remote/                   #     真实云端后端实现（自研通用 Agent 底座 + 垂直运行时封装，prodFlavor）
│
├── designsystem/                     # 【全局视觉原子层】星途美学唯一真相源
│   ├── token/                        #   暖纸色、阴影、圆角、字号、磨砂与动效曲线
│   └── component/                    #   跨 2+ 场景共用的纯 UI 组件
│
├── surface/                          # 【L3 交互呈现层】按场景编排，随时可改版
│   ├── today/                        #   星途晨信（聚合 signal + agent + memory）
│   ├── chat/                         #   对话主屏（域内共用组件放 chat/components/）
│   ├── archive/                      #   成长档案与简历编辑器（域内共用放 archive/components/）
│   ├── hub/                          #   决策图谱、信息源配置、真人学长入口
│   ├── onboarding/                   #   手写 Starto 启动页、登录、起名、简历与 AI 记忆导入
│   └── widget/                       #   桌面小组件、灵动岛、定时推送入口
│
└── app/                              # 【顶层装配壳】DI、全局导航与 demo/prod Flavor 切换
```

---

## 4. 关键演进机制：单向依赖下的「可进化闭环」

- **依赖方向严格单向**：`app → surface → domain(L2 → L1) → protocol`，严禁反向依赖或同层循环依赖。
- **进化数据流闭环**：`domain/agent` 在真实交互与评测后产出 `EvolutionEvent`，异步驱动 `protocol/skill`（修订/沉淀新 Skill）与 `protocol/knowledge`（提出知识库更新草案），所有落盘变更必须经过 `domain/identity` 的权限与用户确认边界。
