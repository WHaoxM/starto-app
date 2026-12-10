# ADR-005: KMP 双端物理目录架构、全模块开源复用矩阵与 Android 首发路线

- **状态**：Accepted（已定稿）
- **日期**：2026-12-09
- **关联文档**：[ADR-001](./ADR-001-native-domain-and-protocol-architecture.md)、[ADR-002](./ADR-002-protocol-mcp-and-skill.md)、[ADR-003](./ADR-003-protocol-knowledge-llm-wiki.md)、[ADR-004](./ADR-004-mobile-engineering-scenarios.md)
- **首发平台**：**Android（Kotlin + Jetpack Compose）首发**，核心逻辑沉淀在 KMP `shared/`，后续平滑扩展 iOS（SwiftUI）。

---

## 1. 最终物理目录架构（明确「共享 infra」与「双端原生 platform-infra」分界）

```text
starto-app/
├── settings.gradle.kts                # Gradle 多模块声明（编译期硬约束单向 DAG）
├── gradle/libs.versions.toml          # 统一依赖版本目录
├── docs/                              # 架构 ADR、数据契约与 Backlog
├── prototype/                         # 交互原型参考基线
│
├── shared/                            # 【KMP 双端共享层】Android + iOS 100% 复用
│   ├── protocol/                      #   [L0] mcp / skill / knowledge / card（纯 Kotlin，零外部依赖）
│   ├── domain/                        #   [L1-L2] 独立子模块，编译期杜绝循环依赖
│   │   ├── identity/                  #     [L1] 仅依赖 protocol
│   │   ├── memory/                    #     [L1] 仅依赖 protocol + identity
│   │   ├── signal/                    #     [L1] 仅依赖 protocol + identity
│   │   ├── agent/                     #     [L2] 依赖 protocol + L1
│   │   └── community/                 #     [L2] 依赖 protocol + L1
│   └── infra/                         #   [可共享基础设施：commonMain 写逻辑，引擎自动切换]
│       ├── network/                   #     Ktor（鉴权/单飞刷新/事件流；底层 Android=OkHttp, iOS=Darwin）
│       ├── storage/                   #     SQLDelight（表结构/FTS5/缓存；底层各挂原生 SQLite 驱动）
│       └── data-adapter/              #     mock/ (demoFlavor) & remote/ (prodFlavor)
│
├── androidApp/                        # 【Android 首发原生端】Kotlin + Jetpack Compose
│   ├── designsystem/                  #   暖纸美学 Token + RichBlock 10 种 Compose 积木
│   ├── surface/                       #   onboarding / today / chat / archive / hub
│   ├── platform-infra/                #   [Android 专属底层，绝不强行共享]
│   │   ├── device-tools/              #     4 个内置端侧 MCP（CalendarProvider / WorkManager / OpenDocument / Clipboard）
│   │   ├── keystore/                  #     Android Keystore 硬件加密凭证存储
│   │   ├── push-share/                #     FCM 推送 + ShareActivity 系统分享接收
│   │   └── payment/                   #     站内微信/支付宝原生支付 SDK 封装
│   └── app/                           #   Android 装配根（DI、导航、demo/prod Flavor）
│
└── iosApp/                            # 【iOS 后续原生端】Swift + SwiftUI
    ├── DesignSystem/                  #   暖纸美学 Token + RichBlock 10 种 SwiftUI 积木
    ├── Surface/                       #   onboarding / today / chat / archive / hub
    ├── PlatformInfra/                 #   [iOS 专属底层，绝不强行共享]
    │   ├── DeviceTools/               #     4 个内置端侧 MCP（EventKit / UNUserNotificationCenter / fileImporter / UIPasteboard）
    │   ├── Keychain/                  #     iOS Keychain 硬件加密凭证存储
    │   ├── PushShare/                 #     APNs 推送 + Share Extension（App Group）
    │   └── Payment/                   #     StoreKit 2（Apple IAP）+ 站内微信/支付宝 SDK
    └── App/                           #   iOS 装配根（DI、导航、demo/prod Scheme）
```

---

## 2. 全模块成熟开源复用矩阵（绝不重复造底层轮子）

**总原则**：底层技术轮子能引成熟开源库就直接引，能抄成熟工程模式就直接抄；**星途独有的暖纸美学 UI（`designsystem/` + `surface/`）与正交领域内核（`protocol/` + `domain/`）100% 独立设计**。

| 能力模块 | 复用的成熟开源项目 / 库 | 落点目录 | 适配与裁剪说明 |
| --- | --- | --- | --- |
| **多模块工程骨架与 Flavor** | `android/nowinandroid` + `jimmyplazas/Nexo` | 根目录 `build-logic/`、`settings.gradle.kts` | 复用 Gradle Version Catalog、Convention Plugins 与 `demo`/`prod` 变体隔离 |
| **跨端依赖注入（DI）** | `InsertKoinIO/koin`（KMP 原生） | `shared/` + `androidApp/app/` | 轻量无反射，Android & iOS 共享同一套依赖装配图 |
| **网络、鉴权与事件通道** | `ktorio/ktor` + `kotlinx.serialization` | `shared/infra/network/` | `commonMain` 统一写单飞 Token 刷新与整气泡事件通道，引擎自动切换 OkHttp / Darwin |
| **本地加密库与全文搜索** | `cashapp/sqldelight` + `sqlcipher`（FTS5） | `shared/infra/storage/` | 存 `/wiki/` 本地缓存、近期消息、草稿队列与 10ms 本地全文检索 |
| **静态 Markdown 与档案编辑** | `mikepenz/multiplatform-markdown-renderer`（或 `rikkahub/markdown`）+ 参考 `YangDai2003/OpenNote-Compose` | `androidApp/designsystem/` + `surface/archive/` | 整气泡静态渲染（**不引逐字流式 Markdown 库**），套星途暖纸 Token；参考 OpenNote 实现文件夹树与编辑器 |
| **Diff 计算与行内对比** | `java-diff-utils/java-diff-utils` | `shared/protocol/knowledge/` + `designsystem/` | 计算主简历分支 Diff 与 Skill 进化提案 Diff，窄屏行内红绿高亮 |
| **图片加载、压缩与去 EXIF** | `coil-kt/coil`（Coil 3 KMP）+ `androidx.exifinterface` | `androidApp/platform-infra/` + `surface/` | 列表降采样防 OOM；上传前后台压缩并强制剥离 GPS EXIF 隐私 |
| **聊天大列表、吸底与分页** | `AndroidX Paging 3` + 参考 `JuneLeGency/ai-elements-kotlin` | `androidApp/surface/chat/` | 复用 Smart Auto-Scroll（`↓` 回底）与审批交互态；**砍掉** `Reasoning` 思考折叠 |
| **OAuth 授权回跳与安全凭证** | `openid/AppAuth-Android`（PKCE + CustomTabs）+ Android Keystore | `androidApp/platform-infra/keystore/` | 承接云端 MCP OAuth 授权回跳；防 CSRF 与冷启动回调恢复 |
| **4 个内置端侧 MCP** | 参考 `ExTV/rikkahub-agent`（`CalendarProvider` 等）+ `WorkManager` + `ActivityResultContracts` | `androidApp/platform-infra/device-tools/` | **只抄**日历/提醒/文件/剪贴板与国产 ROM 适配，**砍掉** Termux 与直连大模型代码 |
| **站内支付与防掉单闭环** | Android：微信/支付宝官方 SDK（参考 `mayubao/Android-Pay` 统一门面封装）；iOS：StoreKit 2 / `RevenueCat/purchases-ios` | `androidApp/platform-infra/payment/` | 统一收口在 `PaymentGateway` 接口后，冷启动/回前台自动查单补单 |
| **崩溃监控与脱敏可观测** | `getsentry/sentry-kotlin-multiplatform` | `androidApp/app/` + `shared/infra/network/` | 挂载 `PrivacySanitizer` 拦截器，严禁上报手机号、Token、简历与聊天原文 |

---

## 3. Android 首发三阶段落地顺序

1. **Phase 1（先建内核与轮子）**：搭好 Gradle KMP 根骨架，先完成 `shared/protocol`（L0）和 `shared/domain/*`（L1–L2）纯 Kotlin 代码并跑通 `./gradlew test`。
2. **Phase 2（独立打磨星途 UI）**：在 `shared/infra/data-adapter/mock/` 灌入原型假数据 → 在 `androidApp/` 独立实现暖纸 `designsystem/`、`RichBlock` 10 种积木与全部 `surface/` 页面，用 `demoFlavor` 在真机上打磨至 WhatsApp 级流畅手感。
3. **Phase 3（接云端底座与真底层）**：补齐 `shared/infra/data-adapter/remote/`（对接云端自研 Agent 底座）与 `androidApp/platform-infra/`（4 个内置端侧 MCP、ShareActivity、支付 SDK），切 `prodFlavor` 上线。


---

## 2026-12-09 跨端公共资产层补充（`assets/`）

为保证 Android（`androidApp/`）与未来 iOS（`iosApp/`）共用同一份图标、图片、字体与设计 Token（Single Source of Truth），仓库根目录新增：
- `assets/icons/`：58 个从原型无损抽出的双色 SVG 矢量图标；
- `assets/media/`：5 张原型解码原图（`agent_avatar.jpg`、`mentor_banner.jpg`、`cover_blog.jpg`、`cover_course.jpg`、`task_cover.jpg`）；
- `assets/fonts/`：裁剪后的思源宋体子集（`noto_serif_sc_bold.otf`，4,064 字，2.04 MB）；
- `assets/tokens/design-tokens.json`：浅色暖纸 / 深空暗夜双套 Token 定义；
- `scripts/sync_assets.py`：一键将 `assets/` 同步为 `androidApp/designsystem/src/main/res/{drawable,font}/`（严禁在端侧手绘近似图标）。
