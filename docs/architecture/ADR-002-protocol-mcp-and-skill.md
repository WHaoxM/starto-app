# ADR-002: `protocol/mcp` 与 `protocol/skill` 移动端控制面与端侧桥接契约

- **状态**：Accepted（已定稿）
- **日期**：2026-12-09
- **关联文档**：[ADR-001](./ADR-001-native-domain-and-protocol-architecture.md)
- **适用范围**：`WHaoxM/starto-app` L0 协议层（`protocol/mcp/`、`protocol/skill/`）及其 `infra/` 实现归属

---

## 1. 背景与核心决策

星途（Starto）的**自研通用 Agent 底座 + 垂直运行时封装**部署在**云端服务器**，而非手机本地。因此，原生移动端在 `protocol/mcp` 与 `protocol/skill` 上的定位不是重型本地执行引擎，而是：

> **云端重执行 + 移动端轻控制面（Control Plane）+ 人类审批门禁（Consent Gate）+ 端侧原生能力桥接（Device Tool Bridge）**

基于此定位与移动应用商店（iOS / Android）安全合规要求，确立以下 4 条硬性边界：

1. **MCP 分层**：明确区分「云端账号类 MCP（Cloud MCP）」与「手机本地系统能力（On-Device Native Capability）」。
   - **Cloud MCP**（如飞书日历、校招官网、Notion）：运行在云端，移动端仅负责信息源开关、OAuth 授权引导（Token 交由云端托管）与危险操作审批。
   - **On-Device Native Capability**（如手机原生系统日历 EventKit / CalendarProvider、本地 PDF 简历、系统提醒/灵动岛）：按统一 MCP Tool Schema 封装为端侧桥接能力，由云端下发调用指令、移动端在本地执行并回传结果，无需在手机端运行独立 MCP Server 进程。
2. **自定义 MCP 策略**：
   - MVP 阶段向普通学生隐藏底层协议，以云端托管「信息源市场」形态提供一键开关；
   - V2 阶段可在高级/实验室入口开放自定义 **Remote MCP（仅 HTTPS Streamable HTTP）**，由云端代理执行且**强制默认只读**，写入类工具必须每次触发移动端弹窗审批。
3. **社区 / 自定义 Skill 策略**：
   - 兼容 `agentskills.io` 开放标准（`SKILL.md` YAML Frontmatter + Markdown 指令）；
   - **仅支持纯声明式 Skill**（求职方法论 / SOP / 模版），云端加载生效，零本地代码执行风险；
   - **严禁**移动端下载或执行含可执行 `scripts/` 的第三方社区 Skill 包。
4. **L0 零依赖与单向 DAG**：`protocol/` 只包含纯数据模型、抽象端口（`port/`）、端侧执行 SPI（`spi/`）与无网络依赖的纯本地校验/解析器；所有网络调用、离线 Mock、系统原生 API 全部下沉至 `infra/` 实现，由 `app/` 注入。

---

## 2. 标准目录架构

### 2.1 L0 协议契约层（`protocol/`）

```text
protocol/                              # 【L0 协议契约层】纯模型 + 纯端口 + 纯校验，零平台/网络/业务依赖
├── mcp/
│   ├── model/                         # 统一数据模型（云端与端侧共享同一套 Tool 语义）
│   │   ├── McpSourceType              #   枚举：CLOUD_MANAGED | CLOUD_CUSTOM_REMOTE | ON_DEVICE_NATIVE
│   │   ├── ConnectorConfig            #   连接器配置（id、sourceType、url?、readOnly、enabled、authState）
│   │   ├── ToolDescriptor             #   标准化工具描述（name、schema、readOnlyHint、sourceType）
│   │   ├── ToolApproval               #   云端危险工具审批请求 & 用户决策（Approve / Deny）
│   │   └── DeviceToolInvocation       #   云端下发的端侧工具调用请求 & 执行结果回传
│   ├── port/                          # 向上暴露给 domain/ 的抽象端口
│   │   ├── CloudMcpControlPort        #   [云端 MCP] 列表拉取、开关、OAuth 授权回调、自定义 Remote MCP 提交
│   │   ├── ToolApprovalPort           #   [安全门禁] 接收云端审批请求、回传审批令牌（对接 domain/identity）
│   │   └── DeviceToolBridgePort       #   [端侧能力] 上报已授权端侧工具清单、分发 DeviceToolInvocation 并回传结果
│   ├── spi/                           # 向下索取的端侧执行器接口（由 infra/device-tools/ 实现）
│   │   └── DeviceToolHandler          #   单个端侧能力的标准执行接口（checkPermission / execute）
│   └── validator/
│       └── RemoteMcpValidator         #   自定义 Remote MCP 校验（仅 HTTPS、防内网 SSRF、强制默认只读）
│
└── skill/
    ├── model/                         # 兼容 agentskills.io 开放标准（限定纯声明式）
    │   ├── SkillManifest              #   轻量元数据（id、name、description、version、source、enabled）
    │   ├── SkillDocument              #   纯声明式 SKILL.md（YAML Frontmatter + Markdown 指令正文）
    │   └── SkillEvolutionProposal     #   云端下发的进化提案（evalScore、回归对比、patchDiff、targetVersion）
    ├── port/                          # 向上暴露给 domain/ 的抽象端口
    │   ├── SkillCatalogPort           #   浏览/安装/启停/编辑声明式 Skill
    │   └── SkillEvolutionPort         #   审阅/批准/拒绝/回滚云端进化提案（经 domain/identity 门禁）
    └── parser/
        ├── SkillMarkdownParser        #   本地解析与校验 SKILL.md（Frontmatter 必填项、Token 上限）
        └── DeclarativeSkillGuard      #   安全门禁：拦截含可执行 scripts/ 的社区包与危险注入指令
```

### 2.2 对应的基础设施实现层（`infra/`）

```text
infra/
├── data-adapter/
│   ├── mock/                          # [demoFlavor] 离线演示实现
│   │   ├── MockCloudMcpControl        #   模拟托管信息源开关与审批
│   │   └── MockSkillCatalog           #   模拟社区 Skill 与进化 Diff 提案
│   └── remote/                        # [prodFlavor] 真实后端实现（对接云端自研通用 Agent 底座）
│       ├── RemoteCloudMcpControl      #   调云端 API 管理 MCP 开关、OAuth 换 Token、提交自定义 Remote MCP
│       ├── RemoteToolApproval         #   通过 SSE 接收审批请求、POST 回传用户决策
│       └── RemoteSkillService         #   调云端 API 同步 Skill 目录与提交进化提案决策
│
└── device-tools/                      # [端侧原生能力实现] 实现 protocol/mcp/spi/DeviceToolHandler
    ├── DeviceCalendarHandler          #   调用 iOS EventKit / Android CalendarProvider 读写手机日历
    ├── DeviceFilePickerHandler        #   调用系统文件选择器读取本地 PDF 简历
    └── DeviceReminderHandler          #   调用系统本地通知 / 灵动岛提醒
```

---

## 3. 核心端口的输入 → 过程 → 输出（I/O 契约）

### 3.1 `protocol/mcp`

| 链路 | 输入（Input） | 过程（Process） | 输出（Output） |
| --- | --- | --- | --- |
| **云端 MCP 配置与启用**<br>（`CloudMcpControlPort`） | `ConnectorConfig` 或 OAuth `authCode` | 1. 若为自定义 Remote MCP，先经 `RemoteMcpValidator` 校验 HTTPS 与只读策略<br>2. 通过 `infra/data-adapter` 提交给云端托管与换取 Token | 更新后的 `ConnectorConfig`（含最新 `authState` 与 `ToolDescriptor[]`） |
| **云端危险操作审批**<br>（`ToolApprovalPort`） | 云端下发的 `ToolApprovalRequest`（含 `toolName`、参数摘要、风险等级） | 1. 上抛给 `domain/agent` + `domain/identity` 弹出用户确认卡片<br>2. 收集用户决策并回传云端 | `ToolApprovalDecision`（`Approved(token)` / `Denied(reason)`） |
| **端侧原生能力调用**<br>（`DeviceToolBridgePort`） | 云端下发的 `DeviceToolInvocation`（如 `device.calendar.create_event`） | 1. 按 `toolName` 路由至对应 `DeviceToolHandler`<br>2. 检查系统权限（写入类需经 `domain/identity` 用户确认）<br>3. 执行原生 API 并封装结构化结果回传云端 | `DeviceToolResult`（`Success(payload)` / `PermissionDenied` / `Error(code)`） |

### 3.2 `protocol/skill`

| 链路 | 输入（Input） | 过程（Process） | 输出（Output） |
| --- | --- | --- | --- |
| **声明式 Skill 安装与编辑**<br>（`SkillCatalogPort`） | 社区/用户编写的 `SKILL.md` 文本或 `skillId` | 1. `SkillMarkdownParser` 解析 Frontmatter 与 Token 上限<br>2. `DeclarativeSkillGuard` 拦截可执行脚本与注入风险<br>3. 同步至云端生效（`demoFlavor` 下写入本地 Mock） | `SkillManifest` + `SkillDocument` |
| **自进化提案审阅与落盘**<br>（`SkillEvolutionPort`） | 云端基于交互评测生成的 `SkillEvolutionProposal`（含 `evalScore` 与 `patchDiff`） | 1. 经 `domain/identity` 呈现 Diff 与评分对比供用户确认<br>2. 根据用户选择调用 `approve()` / `reject()` / `rollback()` | 生效后的目标 `SkillManifest`（含新版本号与回滚锚点） |

### 3.3 客户端内置端侧 MCP 清单（`ON_DEVICE_NATIVE`，用户自主启停）

| 内置端侧 MCP | 暴露给云端的标准 Tools | 默认状态与权限边界 |
| --- | --- | --- |
| **`device.calendar`**（手机系统日历） | `list_events(start, end)`（只读）、`create_event(title, time, note)`（写入需确认） | 默认关闭；开启时申请 OS 日历权限 |
| **`device.reminders`**（手机本地提醒） | `list_upcoming()`（只读）、`schedule_reminder(title, triggerAt)`（写入需确认） | 默认关闭；开启时申请 OS 通知权限 |
| **`device.files`**（本地文件选择） | `pick_document(mimeTypes)`（只读，拉起系统选择器，严禁扫描全盘） | 默认开启（基于 SAF / DocumentPicker） |
| **`device.clipboard`**（剪贴板快读） | `read_text()`（只读，仅在用户明确指示时触发） | 默认关闭（避免系统粘贴隐私弹窗干扰） |

- **明确不做**：通讯录、相册全盘扫描、精确定位。

---

## 4. 严格单向依赖拓扑

```mermaid
flowchart BT
    subgraph L0["L0: protocol/ (零外部依赖)"]
        MCP_P["protocol/mcp/{model, port, spi, validator}"]
        SKL_P["protocol/skill/{model, port, parser}"]
    end

    subgraph L1L2["L1-L2: domain/ (仅消费 port & model)"]
        SIG["domain/signal"]
        AG["domain/agent"]
        ID["domain/identity"]
    end

    subgraph INFRA["infra/ (实现 port & spi，由 app/ 注入)"]
        MOCK["infra/data-adapter/mock"]
        REMOTE["infra/data-adapter/remote"]
        DEV["infra/device-tools"]
    end

    SIG --> MCP_P
    AG --> MCP_P
    AG --> SKL_P
    AG --> ID
    MOCK -.实现.-> MCP_P
    MOCK -.实现.-> SKL_P
    REMOTE -.实现.-> MCP_P
    REMOTE -.实现.-> SKL_P
    DEV -.实现 spi.-> MCP_P
```
