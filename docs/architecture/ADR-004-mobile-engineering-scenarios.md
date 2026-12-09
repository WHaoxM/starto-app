# ADR-004: 原生移动端全场景底层工程问题与架构解法清单

- **状态**：Accepted（已定稿）
- **日期**：2026-12-09
- **适用范围**：`WHaoxM/starto-app` 原生移动端（Android Kotlin + Jetpack Compose / iOS SwiftUI）全量底层开发场景
- **说明**：本文档聚焦真机移动端底层开发问题与工程解法，不涉及应用商店发行与运营流程。

---

## 场景 1：冷启动、登录与会话鉴权

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| 首次冷启动 App | 主线程同步初始化 SDK/数据库导致白屏超过 1.5s 甚至 ANR | 使用系统 Splash API；首屏只做最小依赖初始化，非关键组件延迟到首帧渲染后在后台线程池初始化；优先读本地 `IdentitySnapshot` 缓存直接进主屏 | `app/` + `infra/storage/` |
| 获取短信 OTP 验证码时切去短信 App 再切回 | 倒计时计时器在后台停摆或重置；系统杀后台导致手机号输入框清空 | 倒计时基于 `SystemClock.elapsedRealtime`（单调时间戳）而非内存递减；手机号与倒计时截止时间写入 `SavedState` | `surface/onboarding/` |
| 并发请求同时遇到 AccessToken 过期（HTTP 401） | 5 个并发接口同时触发 5 次 `refreshToken`，导致前 4 次把第 5 次的 RefreshToken 顶失效，用户被误踢登出 | 在 HTTP 拦截器中加单飞锁（Mutex / Single-Flight）：仅放行 1 个刷新请求，其余 401 请求挂起等待新 Token 后自动重放；刷新彻底失败再统一广播登出事件 | `infra/network/` |
| 登录凭证与本地加密密钥存储 | 明文存 `SharedPreferences` / `UserDefaults` 在 Root/越狱设备上被直接窃取 | 强制存入 Android Keystore / iOS Keychain；本地 SQLite 使用硬件托管密钥加密 | `infra/storage/` |
| 退出登录 / 注销账号 | 内存单例、本地 `/wiki/` 缓存、图片缓存或推送设备绑定残留，导致切换账号后串数据 | 统一触发 `SessionClearCoordinator`：取消所有在途协程/网络请求、清空本地加密库、清 Keychain/Keystore、解绑推送 Token、重置导航栈到登录页 | `app/` + `infra/storage/` |

---

## 场景 2：聊天流式输出、积木渲染与挂起中断

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| AI 正在流式输出时，用户锁屏或切去微信 30 秒后切回 | iOS/Android 后台静默掐断 SSE TCP 连接且不抛错；客户端傻重试 `POST /chat` 会导致云端重复扣费与重复执行 | 拆开「发起任务 `POST /runs`（带 `idempotencyKey`）」与「订阅流 `GET /runs/{id}/events`」；切回前台时携带 `Last-Event-ID: <lastSeq>` 断点续传，客户端强制忽略 `seq <= lastSeq` 的重复帧 | `infra/network/` + `domain/agent/` |
| 云端 Agent 执行耗时 MCP 工具（如 40 秒无文字输出） | Nginx / 运营商 NAT 网关因连接空闲超时直接断流 | 约定云端每 10~15 秒发送 SSE 注释心跳 `: heartbeat\n\n` 保活；客户端配置读超时 > 2 倍心跳间隔并识别心跳不触发 UI 刷新 | `infra/network/` |
| 高频 Token 流式吐字渲染 Markdown | 每来 1 个字就全量重解析整段 Markdown，遇到未闭合的 `**加粗**` / 代码块导致界面狂闪、主线程掉帧发烫 | 客户端做 50ms 节流合帧（Batching）；已闭合段落/积木锁定缓存不重绘，仅增量解析末尾未闭合的流式缓冲区 | `surface/chat/` + `designsystem/` |
| AI 流式输出时用户手动上滑翻看历史消息 | 每吐一个字都强制 `scrollToBottom()`，把用户强行拽回底部 | 实现 Smart Auto-Scroll：检测用户手动上滑离开底部阈值后立刻锁定不自动滚动，并在右下角显示 `↓` 回到底部悬浮按钮 | `surface/chat/` |
| 聊天页弹出软键盘、切换「文字 ↔ 语音 ↔ `+` 号附件面板」 | 输入框与键盘分离、列表被键盘遮挡、切附件面板时高度剧烈闪烁 | 严格使用系统级 `WindowInsets`（Android `imePadding` / iOS `keyboardLayoutGuide`）同步动画；记录历史键盘高度使附件面板等高无缝切换；滑动列表自动收起键盘 | `surface/chat/` |
| 云端触发 `AgentInterrupt`（写入审批 / 单选澄清卡）时断网或用户狂点「确认」 | 审批状态丢失、重复提交两次 `resume` 导致重复写档案 | `pendingInterrupt` 作为 `AgentThreadState` 一等公民随 Checkpoint 恢复；确认按钮防连点 + 请求带 `interruptId` 幂等键，提交中置灰锁定 | `domain/agent/` + `infra/network/` |
| 云端下发新版 `RichBlock`（老版本 App 不认识） | 反序列化失败直接崩溃或整张卡片空白 | `infra/data-adapter/remote/` 映射层捕获未知类型并转为 `RichBlock.Unknown(fallbackText)`，UI 优雅降级为纯文本 | `infra/data-adapter/remote/` + `designsystem/component/blocks/` |

---

## 场景 3：语音输入、拍照与多模态附件上传

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| 长按说话录语音提问/语音笔记时，突然来电话、微信语音或蓝牙耳机断开 | 录音崩溃、音频流卡死、或麦克风一直被占用导致状态栏红/绿点不消 | 监听系统音频焦点（AudioFocus / AVAudioSession Interruption）与路由变更，被抢占时立刻安全停止录音、保留已录片段并释放硬件句柄 | `infra/device-tools/` |
| 用户拒绝或「永久拒绝」相机 / 相册 / 麦克风 / 日历权限 | 反复弹窗被系统静默拦截，用户点按钮毫无反应 | 每次操作前检查权限状态；若为「永久拒绝」，展示清晰引导弹窗并提供一键跳转系统应用设置页 | `infra/device-tools/` + `surface/` |
| 拍照（双选会海报/课设图）或选原图上传 | 原图动辄 8~12MB 上传极慢且费流量；EXIF 中泄露精确 GPS 拍摄位置 | 上传前在后台线程统一压缩（长边 ≤ 1600px、JPEG 质量 80%）并强制剥离 EXIF 定位与设备元数据 | `infra/device-tools/` |
| 弱网下上传大 PDF 简历或长语音中途断网 | 上传失败后必须重选文件重传，体验极差 | 使用临时本地 Staging 目录缓存待传文件，支持分片/断点重试与发送失败气泡「一键重发」 | `infra/network/` + `infra/storage/` |
| 点「拍照」跳转系统相机期间，星途 App 后台进程被系统杀死 | 拍完照回到 App 时内存回调丢失，照片白拍 | 通过系统持久化 Activity Result / 临时文件 URI 存 `SavedState`，进程重建后自动从预设 URI 恢复附件 | `surface/chat/` + `infra/device-tools/` |

---

## 场景 4：成长档案树（`/wiki/`）与离线同步

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| 地铁/面试候场无网状态下打开「成长档案」看主简历或错题 | 白屏报错或一直转圈 | 采用 Cache-Then-Network：`/wiki/` 全量 Markdown 与目录树持久化在本地加密 SQLite，首屏 0ms 秒出，有网时后台静默增量同步 | `infra/storage/` + `infra/data-adapter/remote/` |
| 离线状态下编辑「我对你的了解」或主简历 | 退出页面修改丢失；联网后不知道怎么同步 | 离线编辑写入本地 `PendingDraft` 队列并展示「待同步」角标；监听网络恢复后按序提交至云端 | `infra/storage/` + `domain/memory/` |
| 手机和 iPad 同时编辑同一份主简历 | 后提交的一端静默覆盖先提交的内容 | 每次提交携带 `baseVersion`（乐观锁）；若云端返回 `409 Conflict`，拉取云端最新版本弹出差异对比合并视图，绝不静默覆盖 | `domain/memory/` + `infra/data-adapter/remote/` |
| 打开长篇 Markdown 简历或查看大段 Unified Diff | 在主线程解析 AST 与计算 Diff 导致页面卡顿掉帧 | AST 解析、WikiLink 提取与 Diff 高亮计算全部放入后台 Default 线程池，仅将渲染好的 Span/块列表切回主线程绘制 | `protocol/knowledge/` + `surface/archive/` |
| 误操作或恶意路径尝试写入 `/raw/` 只读区 | 破坏不可变原始资料真相源 | L0 `WikiPath` + `TreeMutation` 构造期硬校验 `require(path.isWritable)`，编译期与运行期双重拦截 | `protocol/knowledge/` |

---

## 场景 5：前后台切换、系统杀进程与配置变更

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| App 退后台几分钟被系统杀进程，用户从多任务切换回来 | 内存状态全丢，跳回首页或因空指针闪退 | 严禁在全局单例/静态变量存核心状态；导航参数只传轻 ID（如 `path` / `threadId`），所有页面支持仅凭 ID 从本地加密库重建完整 UI | `app/` + `surface/` |
| 用户在聊天流式输出或编辑简历时，切换系统深浅色模式、调大系统字体或旋转屏幕 | 页面重建导致 SSE 断流重发、或未保存编辑内容清空 | SSE 流与编辑态托管在脱离视图重建生命周期的 Holder（如 `ViewModel` / 应用级 CoroutineScope），配置变更只重绘 UI，不断流不丢草稿 | `surface/` + `domain/agent/` |
| 输入框写了一半长文本，切去其他 App 复制 JD 回来 | 系统杀后台导致输入框内容清空 | 输入框文本做 300ms 防抖自动落盘本地 `DraftStore`，冷重启后自动回填 | `surface/chat/` + `infra/storage/` |
| 系统发出低内存警告（`onTrimMemory` / `didReceiveMemoryWarning`） | 图片与大列表缓存占满内存被 OS 直接强杀（OOM） | 响应低内存回调，立即清空内存级图片缓存与非活跃页面的预览缓存，保留磁盘缓存 | `app/` + `infra/` |

---

## 场景 6：原生系统级联动（MCP 端侧桥接 & OS 入口）

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| 云端 Agent 下发 `DeviceToolInvocation` 要求写入手机日历/提醒 | 用户未授系统权限或拒绝确认，云端一直死等超时 | `DeviceToolBridgePort` 路由至 `DeviceCalendarHandler`，先查系统权限与用户确认；无论成功、拒权还是异常，必须在超时窗口内回传强类型 `DeviceToolResult` 给云端继续推理 | `protocol/mcp/` + `infra/device-tools/` |
| 用户在微信/小红书/浏览器点系统「分享 → 星途」 | App 处于冷启动（未登录或未初始化）或热启动，容易丢数据或卡死在白屏 | Android `ShareActivity` / iOS Share Extension 仅做极轻解析，先将分享文本/URL 写入共享容器（App Group / 本地队列），再拉起主 App；未登录时暂存队列，登录完成后自动入库 `domain/memory` | `app/` + `infra/storage/` |
| 点击推送通知（APNs / FCM）通过 Deep Link 跳转指定晨信或审批页 | 用户未登录、或目标页面所需数据尚未拉取导致路由崩溃 | 建立统一的 `DeepLinkRouter`：未登录时先缓存目标 Deep Link，登录完成后自动补跳；所有目标页支持通过 ID 独立加载并有合法返回栈（按返回键回到主 Tab 而非直接退出 App） | `app/` + `infra/push/` |
| 桌面小组件（Widget）与灵动岛刷新 | 小组件独立进程无法直接访问主 App 内存，导致数据陈旧或空白 | 主 App 每次刷新晨信/状态时，将精简摘要写入系统共享存储（iOS App Group / Android DataStore），并主动触发 Widget 局部刷新 | `surface/widget/` + `infra/storage/` |

---

## 场景 7：站内付费履约（`domain/community`）

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| 调起 Apple IAP / 微信支付 / 支付宝 SDK 后，App 在支付完成瞬间被系统杀死或断网 | 用户扣了钱，但客户端没收到回调，订单一直显示「待支付」（掉单） | 支付前先在云端创建幂等订单；App 每次回到前台及冷启动时，自动扫描本地未结清票据（StoreKit 2 `Transaction.updates` / 未决订单 ID）向云端主动查单补单 | `infra/payment/` + `domain/community/` |
| 用户连续快速点击「立即购买 / 确认验收」 | 重复拉起支付弹窗或重复触发结算 | 按钮状态机锁定 + 云端订单号幂等校验，同一 `offeringId` 在支付窗口期内复用未支付订单 | `surface/` + `infra/payment/` |
| 生成并确认「脱敏交接简述（`HandoffBrief`）」 | 脱敏规则漏掉正文里用户手写的手机号/微信号/学校名 | 本地 `MentorRedactionPolicy` 与云端双重正则/实体脱敏，并在提交前强制弹出明文预览让用户勾选确认 | `domain/memory/` + `domain/identity/` |
| 验收服务后一键将学长点评沉淀进 `domain/memory` 失败 | 网络波动导致用户点完没反应或重复写入两次 | 绑定唯一的 `distilledProposalId`，支持幂等重试并在订单详情页保留「存入成长档案」持久入口直至落盘成功 | `domain/community/` + `domain/memory/` |

---

## 场景 8：极端异常、大列表性能与线程安全

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| 单主时间线使用半年积累 5000+ 条消息与多张 `RichCard` | 一次性全量加载导致内存暴涨（OOM）、滑动严重掉帧 | 采用基于 `createdAtEpochMs + id` 的游标双向分页（Paging），只加载可视窗口前后 2 页；图片按控件像素尺寸降采样并限制内存缓存上限 | `surface/chat/` + `infra/storage/` |
| 用户快速连续切换不同档案文件夹或 Tab | 旧的慢请求晚于新请求返回，把错误文件夹的内容覆盖到当前屏幕（竞态条件） | 严格使用结构化并发（Kotlin `collectLatest` / Swift `Task.cancel()`）：每次切换自动取消上一个在途请求，杜绝脏数据串台 | `surface/` + `domain/` |
| 弱网、高延迟、完全无网（飞行模式） | 每个页面各写一套报错弹窗，体验割裂；无网时点击在线功能卡死 | 监听系统网络连通性（`ConnectivityManager` / `NWPathMonitor`），顶部提供统一轻量离线状态条；读操作静默降级本地缓存，写操作区分「可离线暂存」与「需联网提示」 | `infra/network/` + `designsystem/` |
| 数据库读写、大 JSON 解析、文件压缩误放主线程 | 界面掉帧、触控无响应（ANR / Watchdog 强杀） | 所有 `infra/` 实现强制切换至 `Dispatchers.IO` / 后台 Actor；开发期开启 StrictMode 检测主线程磁盘与网络操作 | `infra/` |
| 发生未捕获异常或记录运行日志 | 崩溃堆栈或日志中意外泄露用户手机号、Token、简历正文或聊天原文 | 在网络日志与崩溃上报层挂载统一 `PrivacySanitizer` 拦截器，强制抹除 Authorization Header、手机号与所有业务正文，仅保留错误码、脱敏事件 ID 与堆栈 | `infra/network/` + `app/` |

---

## 场景 9：首次引导（Onboarding）与外部冷启动导入

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| 用户在引导第 3 步粘贴数万字外部 AI 记忆导出文本 | `EditText` / `TextEditor` 主线程排版卡死、剪贴板超大文本导致内存峰值 OOM | 检测粘贴长度阈值（如 > 20KB）时自动转为「文件/附件卡片」形态并走后台线程分片上传，避免把十万字直接塞进输入框渲染 | `surface/onboarding/` + `infra/network/` |
| 引导中途切出 App 或被杀进程（如停在第 2/4 步） | 重新打开回到第 1 步，之前填的名字、方向和选的源全丢 | 每一步点击「继续」即增量持久化 `AuthSession.Onboarding(currentStep)` 与草稿到本地，重启后无感续接当前步骤 | `domain/identity/` + `infra/storage/` |
| 上传 PDF 简历进行冷启动拆解，云端解析耗时 15~30 秒 | 用户以为卡死反复点返回或重复上传 | 上传成功即返回 `taskId` 并允许用户先进入主屏，云端解析完成后通过主动消息/审批卡推送拆解结果，不阻塞引导主流程 | `domain/memory/` + `surface/onboarding/` |
| 用户跳过全部冷启动材料直接进主屏 | 档案、晨信、推荐全空导致首屏体验崩塌 | `domain/signal` 与 `surface/today` 针对空档案态提供基于 `UserFocus` 的默认引导卡片，确保零数据也有高价值首屏 | `surface/today/` + `domain/signal/` |

---

## 场景 10：全局搜索与本地全文检索（`searchScr`）

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| 用户在搜索框快速连续输入中文关键词 | 每敲一个字发一次数据库/网络查询，导致结果乱序闪屏、浪费流量与电量 | 输入流加 250ms 防抖（`debounce`）+ `flatMapLatest` 自动取消旧查询；结果按最新一次输入严格对齐 | `surface/chat/` + `infra/storage/` |
| 离线状态下搜索 `/wiki/` 档案与历史聊天记录 | 纯依赖云端搜索在地铁/弱网下完全不可用 | 本地加密 SQLite 开启 FTS5（含中文分词/Trigram 索引），优先 10ms 内返回本地命中结果，联网后再补充云端远期历史 | `infra/storage/` |
| 点击搜索结果（可能是某条历史消息、某份档案或某张卡片） | 跨 Tab 跳转后找不到对应位置，只能停在列表顶部 | 路由携带 `anchorId`（消息 ID 或 `WikiPath` + 段落锚点），目标列表支持定位滚动并短暂高亮目标条目 | `app/` + `surface/` |

---

## 场景 11：定时巡检任务（`WatchRoutine`）与主动推送触达

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| 用户跨时区出差/留学（或手机时区/夏令时变更） | 设定「每天 08:00 简报」变成半夜 3 点推送 | 客户端在每次启动与时区广播（`ACTION_TIMEZONE_CHANGED`）时同步 IANA 时区 ID（如 `Asia/Shanghai`）给云端，绝不传死偏移量 | `domain/identity/` + `infra/data-adapter/remote/` |
| 用户在 App 内开了「App 通知」，但在手机系统设置里关了通知权限 | 用户收不到任何提醒，误以为星途坏了 | 进入设置页或开关通知时实时检测系统通知总开关（`areNotificationsEnabled` / `UNNotificationSettings`），若系统级关闭则展示明确提示与一键跳系统设置 | `infra/push/` + `surface/settings/` |
| 后台定时任务主动往主聊天流发了多条消息 | 用户切进聊天 Tab 时直接滚到最底，错过了刚才主动推送的第一条消息 | 记录聊天流最后已读游标 `lastReadMessageId`，有新主动消息时在顶部/右侧展示「N 条新动态」锚点，点击精准定位第一条未读 | `surface/chat/` + `infra/storage/` |

---

## 场景 12：长文 `Artifact` 沉浸阅读器、标注与导出分享

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| 阅读万字深度报告，右下角显示实时目录进度（如 `目录 42%`）并支持点击目录跳章节 | 滚动回调高频触发重组（Recomposition）导致滑动掉帧；动态高度 `RichBlock` 导致跳转位置偏移 | 使用惰性列表状态派生（`derivedStateOf`）低频计算进度；为每个章节标题绑定稳定 `sectionKey`，跳转走 `animateScrollToItem(index)` | `surface/chat/` + `designsystem/` |
| 用户点击「导出长图 / 分享卡片」或「导出 PDF」 | 把超长页面直接转成整张 Bitmap 导致瞬间 OOM 闪退；Android 10+ 存相册权限报错 | 导出长图采用分段绘制并限制最大宽度/像素上限，或直接调用系统原生 PDF 矢量绘制（`PdfDocument` / `UIGraphicsPDFRenderer`）；存相册使用系统 `MediaStore` / `PHPhotoLibrary` 无需旧版存储权限 | `infra/device-tools/` + `surface/` |
| 用户在长文报告里写「备注」后直接杀掉 App | 备注未同步云端即丢失 | 备注采用本地乐观持久化 + 后台同步队列，确保离线与强杀不丢标注 | `infra/storage/` |

---

## 场景 13：技能管理（`protocol/skill`）与自进化提案审阅

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| 用户在手机上导入或编辑社区声明式 `SKILL.md` | 误导入含恶意脚本/超长 Token/格式损坏的包导致解析崩溃或污染云端上下文 | 本地先过 `SkillMarkdownParser`（校验 YAML Frontmatter 与 Token 上限）和 `DeclarativeSkillGuard`（硬拦截可执行脚本与注入模式），不合法直接标红提示 | `protocol/skill/` |
| 手机窄屏展示云端下发的 `SkillEvolutionProposal`（Unified Diff） | 左右双栏 Diff 在 375px 窄屏上根本看不清 | 移动端专用行内增删视图（Unified Inline Diff，红底删/绿底增 + 自动折行），大段未改动上下文默认折叠可展开 | `designsystem/component/` |
| 用户点击「回滚到上一版 Skill」 | 正在进行的对话仍在使用旧缓存的 Skill 元数据 | 回滚成功后广播 `SkillCatalogUpdated` 事件，立刻刷新本地目录缓存并在下一轮对话携带新版本号 | `protocol/skill/` + `domain/agent/` |

---

## 场景 14：自定义 Remote MCP 接入与 OAuth 授权回跳

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| 启用飞书/Notion/GitHub 等云端 MCP，拉起系统浏览器完成 OAuth 授权 | 切回 App 时回调 Custom Scheme / Universal Link 被系统拦截或丢失 `state`，导致授权死循环 | 使用系统标准 `Chrome Custom Tabs` / `ASWebAuthenticationSession` + PKCE 流程；校验 `state` 防 CSRF；App 冷启动也能通过 `DeepLinkRouter` 接住 OAuth 回调并立刻把 `authCode` 交给云端换 Token | `infra/network/` + `app/` |
| 进阶用户在「自定义 Remote MCP」填入内网地址（如 `http://127.0.0.1` / `192.168.x.x`）或非法 JSON | 触发云端 SSRF 风险或前端 JSON 解析崩溃 | 移动端 `RemoteMcpValidator` 强校验 `HttpsUrl`、拦截内网/回环网段、安全 `try/catch` 解析 JSON 并强制勾选风险确认与默认只读 | `protocol/mcp/validator/` |

---

## 场景 15：用量配额（`usageScr`）与邀请好友（`inviteScr`）

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| AI 正在流式回复中途触发本月用量耗尽（HTTP 402 / `quota_exceeded`） | 气泡截断在半句话、用户不知道发生了什么 | `StreamEvent.Failed(errorCode = "QUOTA_EXCEEDED")` 触发专属内联引导条（保留已输出文字 + 展示「立即重置额度 / 升级档位」入口），绝不清空已生成的半段内容 | `domain/agent/` + `domain/identity/` |
| 邀请好友功能识别剪贴板里的邀请链接 | iOS 16+ / Android 12+ 每次打开 App 自动读剪贴板会弹出系统「星途粘贴自 XX」隐私警告，极其引起反感 | **严禁冷启动静默读剪贴板**；仅通过 Universal Link / App Link 传参，或在用户明确点击「粘贴邀请码」按钮时才读取剪贴板 | `app/` + `infra/device-tools/` |
| 用户点击「立即重置用量」 | 弱网下连点两次扣掉 2 次重置机会 | 携带唯一 `resetRequestId` 幂等键 + 按钮请求期间锁定，成功后立即刷新本地 `SubscriptionQuota` 缓存 | `domain/identity/` + `infra/data-adapter/remote/` |

---

## 场景 16：设备硬件差异、系统时钟异常与渲染降级

| 触发场景 | 底层风险 | 工程解法 | 归属层级 |
| --- | --- | --- | --- |
| 用户手机本地系统时间被手动调快/调慢（如调错一天） | 消息时间线排序错乱、Token 过期判断误判、审批倒计时立刻失效 | 所有排序、过期判断与倒计时统一以**服务端下发时间戳 + 本地单调时钟偏移量（`elapsedRealtime`）**为准，绝不信任 `System.currentTimeMillis()` | `infra/network/` + `domain/` |
| 低端安卓机 / 开启省电模式渲染大量高斯模糊磨砂卡片（`--veil`） | GPU 过度绘制导致滑动帧率跌到 20fps、机身发烫 | 在 `designsystem/` 根据设备性能分级与系统「减弱动态效果/省电模式」标志，自动将实时高斯模糊降级为高质感半透明暖纸纯色背景 | `designsystem/` |
| 系统字体放大至 150%~200% 或折叠屏/平板展开分屏 | 3 列 `MetricRow`、底部 4 Tab 文字重叠截断；折叠屏展开后页面拉成一条超宽长条 | 关键多列积木在大字体下自动折行切换为纵向堆叠；宽屏/折叠屏限制内容最大宽度（如 `maxWidth = 680dp`）居中排版或启用双栏视图 | `designsystem/` + `surface/` |

