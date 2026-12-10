package com.starto.infra.mock

import com.starto.domain.agent.*
import com.starto.domain.signal.*
import com.starto.protocol.card.*
import com.starto.protocol.common.HttpsUrl
import com.starto.protocol.common.WikiPath
import com.starto.protocol.knowledge.KnowledgeProposal
import com.starto.protocol.knowledge.TreeMutation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow

class MockSignalAdapter : SignalFeedPort, WatchRoutinePort, ClueIntakePort {
    private val allBriefs = listOf(
        // Market stage (3 cards matching prototype)
        SignalBrief(
            id = "m1",
            track = SignalTrack.WEB,
            trustLevel = TrustLevel.VERIFIED,
            source = SignalSourceRef("我的随手收藏 · 已消化"),
            fetchedAtEpochMs = 1796800300000L,
            card = RichCard(
                badge = "收藏消化",
                title = "你这周存的 3 篇文章，都在讲同一件事：项目描述怎么写出结果",
                blocks = listOf(
                    RichBlock.Paragraph("已把零散收藏归并成两条可直接套用的改写原则，原文保留在档案里。"),
                    RichBlock.TagGroup(listOf("后端简历避坑", "STAR 写法拆解", "面试官追问清单")),
                    RichBlock.ComparisonTable(
                        listOf(
                            ComparisonRow("先写问题，再写技术", "把「做了 RAG」改成「Tree-sitter 切片 + 混合检索，Top-5 召回 62%→84%」"),
                            ComparisonRow("不编造未知数据", "无监控数据时写清真实使用场景与功能边界，比虚构高并发更稳")
                        )
                    )
                ),
                actions = listOf(
                    CardAction("套到我的简历上", ActionStyle.PRIMARY, ActionIntent.AskAgent("把这周的收藏套到我的简历上")),
                    CardAction("问问阿星", ActionStyle.SECONDARY, ActionIntent.AskAgent("帮我聊聊这 3 篇收藏里哪条最适合我现在"))
                )
            )
        ),
        SignalBrief(
            id = "m2",
            track = SignalTrack.WEB,
            trustLevel = TrustLevel.AUTHORITATIVE,
            source = SignalSourceRef("岗位雷达 · 今早 08:10", HttpsUrl("https://startoai.top/jobs/aicoding")),
            fetchedAtEpochMs = 1796800200000L,
            card = RichCard(
                badge = "岗位雷达",
                title = "你盯盘的「AI Coding 创业团队」新增 2 个 Agent/后端实习岗位",
                blocks = listOf(
                    RichBlock.Paragraph("其中一个岗位要求与你经历库中的「代码仓库问答 Agent」技术栈高度重合。"),
                    RichBlock.MetricRow(
                        listOf(
                            MetricItem("经历重合度", "高"),
                            MetricItem("匹配亮点", "2 项"),
                            MetricItem("待补短板", "1 项")
                        )
                    ),
                    RichBlock.Callout("JD 提到 Redis 基础使用，建议投递前先过一遍错题本里的缓存笔记。", CalloutTone.HIGHLIGHT)
                ),
                actions = listOf(
                    CardAction("对照我的经历看看", ActionStyle.PRIMARY, ActionIntent.AskAgent("对照我的经历看看 AI Coding 团队的后端实习")),
                    CardAction("派生定制简历", ActionStyle.SECONDARY, ActionIntent.AskAgent("按 AI Coding 团队的 JD 从主简历派生一份定制版"))
                )
            )
        ),
        SignalBrief(
            id = "m3",
            track = SignalTrack.WEB,
            trustLevel = TrustLevel.VERIFIED,
            source = SignalSourceRef("档案提示 · 版本同步"),
            fetchedAtEpochMs = 1796800100000L,
            card = RichCard(
                badge = "档案对账",
                title = "简历 v2 里有一条新经历，还没并入经历库",
                blocks = listOf(
                    RichBlock.Paragraph("合并前会先给你看差异，不会直接覆盖。"),
                    RichBlock.Callout("待确认变更：新增「计算机设计大赛（4C）省二等奖」，更新「代码仓库问答 Agent」评测数据。", CalloutTone.INFO)
                ),
                actions = listOf(
                    CardAction("查看并确认差异", ActionStyle.PRIMARY, ActionIntent.AskAgent("帮我核对简历 v2 和经历库的差异，生成合并确认卡"))
                )
            )
        ),
        // School stage (3 cards matching prototype)
        SignalBrief(
            id = "c1",
            track = SignalTrack.CAMPUS,
            trustLevel = TrustLevel.AUTHORITATIVE,
            source = SignalSourceRef("学院通知 · 今早 08:02"),
            fetchedAtEpochMs = 1796800300000L,
            card = RichCard(
                badge = "竞赛与大创",
                title = "校级大创项目 12 月 18 日截止立项申报",
                blocks = listOf(
                    RichBlock.Paragraph("你的档案里有「想做点能写进简历的项目」。这个项目允许大二学生牵头，不需要先找到导师。"),
                    RichBlock.TagGroup(listOf("大二可牵头", "不强制先找导师", "可对接课设题目")),
                    RichBlock.Callout("最省力的起步：把这学期《数据结构》或 Web 课设拆出一个可演示小题目即可申报。", CalloutTone.HIGHLIGHT)
                ),
                actions = listOf(
                    CardAction("看看适不适合我", ActionStyle.PRIMARY, ActionIntent.AskAgent("帮我看看校级大创适不适合我")),
                    CardAction("问问阿星", ActionStyle.SECONDARY, ActionIntent.AskAgent("帮我挑一个两周能跑通的大创选题"))
                )
            )
        ),
        SignalBrief(
            id = "c2",
            track = SignalTrack.CAMPUS,
            trustLevel = TrustLevel.AUTHORITATIVE,
            source = SignalSourceRef("教务课表 · 核心课程"),
            fetchedAtEpochMs = 1796800200000L,
            card = RichCard(
                badge = "核心课程",
                title = "《数据结构》是你想去的后端方向最常被问到的一门",
                blocks = listOf(
                    RichBlock.Paragraph("下周有一次随堂小测。如果想早点打基础，这门课值得多花一点时间。"),
                    RichBlock.StepList(
                        listOf(
                            StepItem(1, "链表反转 · 二叉树遍历 · 哈希表冲突处理", note = "面试与随堂测重合度最高", highlighted = true),
                            StepItem(2, "每天 25 分钟过 2 道基础题，不占晚自习大块时间")
                        )
                    )
                ),
                actions = listOf(
                    CardAction("给我轻量复习路线", ActionStyle.PRIMARY, ActionIntent.AskAgent("给我《数据结构》的轻量复习路线"))
                )
            )
        ),
        SignalBrief(
            id = "c3",
            track = SignalTrack.CAMPUS,
            trustLevel = TrustLevel.VERIFIED,
            source = SignalSourceRef("校友去向 · 公开整理"),
            fetchedAtEpochMs = 1796800100000L,
            card = RichCard(
                badge = "校友脉络",
                title = "本专业近两届，有 3 位学长去了本地互联网公司",
                blocks = listOf(
                    RichBlock.Paragraph("他们大二时都做过一件类似的小项目：在大二下学期做出 1 个能线上访问的真实小工具，并写清了遇到的问题。")
                ),
                actions = listOf(
                    CardAction("看看他们怎么起步", ActionStyle.PRIMARY, ActionIntent.AskAgent("本专业学长大二都做过什么？"))
                )
            )
        )
    )

    private val digests: Map<SignalTrack, RichCard> = mapOf(
        SignalTrack.CAMPUS to RichCard(
            badge = "学院竞赛与截止 · 早 08:00 · 调整",
            title = "校内破冰期",
            blocks = listOf(
                RichBlock.RichText(
                    listOf(
                        TextSpan.Plain("今早替你把学院官网和校内社区过了一遍，大部分都是常规通知，不用分心。只有一件事值得心里有个数："),
                        TextSpan.Highlight(
                            text = "下月大创和课设可以合在一起做 ✦",
                            intent = ActionIntent.AskAgent("帮我把下月大创和课程设计合并，拆成两周可演示的路线")
                        ),
                        TextSpan.Plain("，省得两边折腾。")
                    )
                ),
                RichBlock.EmbeddedCard(
                    iconKey = "cap",
                    card = RichCard(
                        badge = "校内脉络 · 学院官网",
                        statusBadge = "距立项剩 12 天",
                        title = "大创与课程设计合并路线",
                        blocks = listOf(
                            RichBlock.TagGroup(
                                listOf("① 挑 1 个两周可演示模块", "② 补 README 与演示录屏", "③ 顺势合报大创")
                            )
                        ),
                        actions = listOf(
                            CardAction("按这个拆解 ›", ActionStyle.PRIMARY, ActionIntent.AskAgent("按大创与课程设计合并路线帮我拆成每周待办")),
                            CardAction("先放着", ActionStyle.SECONDARY, ActionIntent.AskAgent("这条先放着，晚点再提醒我"))
                        )
                    )
                ),
                RichBlock.RichText(
                    listOf(
                        TextSpan.Plain("另外，我翻了往届学长的记录，发现 "),
                        TextSpan.Highlight(
                            text = "大多数人都是靠一个小工具破冰的 ✦",
                            intent = ActionIntent.AskAgent("帮我挑一个适合我当前水平的校内破冰小工具选题")
                        ),
                        TextSpan.Plain("。不着急一次规划完整个大学，慢慢来就好。")
                    )
                ),
                RichBlock.Paragraph("今天先看这些就够了，其余的我继续帮你盯着。什么时候想聊，点右下角找我。")
            )
        ),
        SignalTrack.WEB to RichCard(
            badge = "大厂实习与简历 · 早 08:00 · 调整",
            title = "市场冲刺期",
            blocks = listOf(
                RichBlock.RichText(
                    listOf(
                        TextSpan.Plain("今早替你对照看了两版简历，整体已经很扎实了，不用焦虑。如果这周有空，只改一处就最划算："),
                        TextSpan.Highlight(
                            text = "「代码仓库问答 Agent」补一句评测指标 ✦",
                            intent = ActionIntent.AskAgent("帮我给「代码仓库问答 Agent」补一句可量化的评测指标")
                        ),
                        TextSpan.Plain("，比硬塞新项目管用得多。")
                    )
                ),
                RichBlock.EmbeddedCard(
                    iconKey = "doc",
                    card = RichCard(
                        badge = "简历对比 · v1 → v2",
                        statusBadge = "缺量化结果",
                        title = "代码仓库问答 Agent · 描述对比",
                        blocks = listOf(
                            RichBlock.ComparisonTable(
                                rows = listOf(
                                    ComparisonRow(
                                        left = "负责代码仓库问答 Agent 的检索模块与工具调用联调。",
                                        right = "独立完成检索与工具调用评测集，召回准确率提升至 87%，上线首月服务 200+ 校内用户。"
                                    )
                                )
                            )
                        ),
                        actions = listOf(
                            CardAction("再看一版写法 ›", ActionStyle.PRIMARY, ActionIntent.AskAgent("帮我再写一版「代码仓库问答 Agent」的量化简历描述，偏 AI 工程方向")),
                            CardAction("先放着", ActionStyle.SECONDARY, ActionIntent.AskAgent("这条先放着，晚点再提醒我"))
                        )
                    )
                ),
                RichBlock.RichText(
                    listOf(
                        TextSpan.Plain("全网信号那边，今早扫过的 142 条动态大多是噪音，我都帮你挡在外面了，只留了 "),
                        TextSpan.Highlight(
                            text = "2 条和技术栈贴得最近的实习线索 ✦",
                            intent = ActionIntent.AskAgent("帮我看看今天筛选出的 2 条高匹配实习线索，哪个更值得投？")
                        ),
                        TextSpan.Plain("，想看时点这里我直接展开给你。")
                    )
                ),
                RichBlock.Paragraph("今天先看这些就够了，其余的我继续帮你盯着。什么时候想聊，点右下角找我。")
            )
        )
    )

    private val feed = MutableStateFlow(
        SignalFeedSnapshot(
            primaryTrack = SignalTrack.WEB,
            updatedAtEpochMs = 1796800300000L,
            digests = digests,
            items = allBriefs
        )
    )

    private val routines = MutableStateFlow(
        listOf(
            WatchRoutine(
                id = "brief_am",
                title = "早间简报",
                cadenceLabel = "每天 08:00 · 推送摘要",
                scheduleTime = com.starto.domain.identity.DailyTime("08:00"),
                prompt = "优先提醒快截止的学院竞赛与大创通知，顺便结合我的方向点出本周最值得花时间的课程重点。",
                suggestedTags = listOf("学院竞赛与截止", "简历逐句微调", "AI Agent 实习线索", "随手收藏消化"),
                enabled = true,
                lastRunSummary = "今早筛选出 1 处最值得改的简历指标与 2 条匹配线索"
            ),
            WatchRoutine(
                id = "brief_pm",
                title = "晚间简报",
                cadenceLabel = "每天 21:30 · 复盘整理",
                scheduleTime = com.starto.domain.identity.DailyTime("21:30"),
                prompt = "每晚帮我把今天随手丢进来的链接和想法做个轻量归并，不需要长篇大论。",
                suggestedTags = listOf("今日收藏归并", "明日最轻一步", "面试错题回顾"),
                enabled = true,
                lastRunSummary = "昨晚归并了 3 篇收藏文章"
            ),
            WatchRoutine(
                id = "radar_daily",
                title = "目标岗位雷达扫描",
                cadenceLabel = "每个工作日 12:30 · 盯紧关注中岗位",
                scheduleTime = com.starto.domain.identity.DailyTime("12:30"),
                prompt = "盯紧 AI Coding 团队与一线大厂后端/Agent 实习岗位变化，只推高匹配。",
                enabled = true,
                lastRunSummary = "发现 2 个新增实习岗位"
            ),
            WatchRoutine(
                id = "resume_sync",
                title = "两周一次简历与经历库对账",
                cadenceLabel = "每隔 14 天 · 差异确认",
                scheduleTime = com.starto.domain.identity.DailyTime("20:00"),
                prompt = "比对主简历与经历库差异，生成确认卡，不直接覆盖。",
                enabled = true,
                lastRunSummary = "发现 1 条待合并差异"
            )
        )
    )

    override fun observeFeed(): Flow<SignalFeedSnapshot> = feed.asStateFlow()
    override suspend fun refresh(): Result<SignalFeedSnapshot> = Result.success(feed.value)

    override suspend fun submitFeedback(feedback: SignalFeedback): Result<Unit> {
        if (feedback.reason == SignalFeedbackReason.NOT_INTERESTED || feedback.reason == SignalFeedbackReason.IRRELEVANT) {
            feed.value = feed.value.copy(items = feed.value.items.filterNot { it.id == feedback.signalId })
        }
        return Result.success(Unit)
    }

    override fun observeRoutines(): Flow<List<WatchRoutine>> = routines.asStateFlow()

    override suspend fun setRoutineEnabled(routineId: String, enabled: Boolean): Result<WatchRoutine> {
        routines.value = routines.value.map { if (it.id == routineId) it.copy(enabled = enabled) else it }
        return Result.success(routines.value.first { it.id == routineId })
    }

    override suspend fun updateRoutine(
        routineId: String,
        prompt: String,
        scheduleTime: com.starto.domain.identity.DailyTime,
        enabled: Boolean
    ): Result<WatchRoutine> {
        routines.value = routines.value.map {
            if (it.id == routineId) it.copy(
                prompt = prompt,
                scheduleTime = scheduleTime,
                cadenceLabel = "每天 ${scheduleTime.hhmm}",
                enabled = enabled
            ) else it
        }
        return Result.success(routines.value.first { it.id == routineId })
    }

    override suspend fun triggerNow(routineId: String): Result<Unit> = Result.success(Unit)
    override suspend fun submitCampusClue(rawText: String): Result<Unit> = Result.success(Unit)
}

class MockAgentAdapter : AgentChatPort, AgentWorkspacePort, EvolutionFeedbackPort {
    private val journal = MutableStateFlow(
        listOf(
            AgentJournalEntry(
                id = "act_1",
                kind = JournalKind.ACTIVITY,
                createdAtEpochMs = 1796800200000L,
                title = "完成早间岗位与学院雷达扫描",
                body = "共过滤 142 条公开动态，只保留了 2 条与「代码仓库问答 Agent」技术栈贴近的线索。",
                intent = ActionIntent.AskAgent("展开看看今早留下的 2 条实习线索")
            ),
            AgentJournalEntry(
                id = "act_2",
                kind = JournalKind.ACTIVITY,
                createdAtEpochMs = 1796795000000L,
                title = "推送精选技术文章",
                body = "从岗位雷达挑了一篇 Anthropic《Building Effective AI Agents》，附在对话流里供你抽空看。",
                intent = ActionIntent.AskAgent("结合我的项目聊聊 Building Effective AI Agents")
            ),
            AgentJournalEntry(
                id = "diary_1",
                kind = JournalKind.DIARY,
                createdAtEpochMs = 1796000000000L,
                title = "决定先把课设做成能演示的小工具",
                body = "今天聊到大二时间紧的问题，其实比起一次堆满简历，先把两周内能跑通的一个模块亮出来更踏实。"
            ),
            AgentJournalEntry(
                id = "diary_2",
                kind = JournalKind.DIARY,
                createdAtEpochMs = 1795827200000L,
                title = "发现简历 v2 里新增了一项省二等奖",
                body = "已经记在待确认清单里了，等你点头再合并进经历库，绝不擅自改动你的原档。"
            )
        )
    )

    private val inspirationEntries = MutableStateFlow(
        listOf(
            ActionEntry("insp_1", "为你推荐", "route", "每天该做什么，帮你理清楚", "先做什么、提前准备什么，结合你的课程和投递节奏。", ActionIntent.AskAgent("结合我的课程和投递节奏，帮我理清这周每天最轻一步")),
            ActionEntry("insp_2", "为你推荐", "doc", "帮我看看简历哪里最吃亏", "对比你现有的版本，找出缺失结果描述的段落。", ActionIntent.AskAgent("帮我看看主简历里最吃亏的两处项目描述怎么改")),
            ActionEntry("insp_3", "为你推荐", "people", "学长学姐都是怎么走的", "翻翻同专业前辈的大二大三真实破冰路径。", ActionIntent.AskAgent("同专业学长学姐大二都是怎么靠小项目破冰的？")),
            ActionEntry("insp_4", "简历打磨", "brief", "把课设改写成 STAR 经历", "把平时交作业的课设，整理成面试官爱听的问题-方案-结果。", ActionIntent.AskAgent("帮我把我的课程设计改写成 STAR 简历经历")),
            ActionEntry("insp_5", "简历打磨", "target", "按目标岗位派生定制分支", "基于唯一主简历生成差异预览，绝不覆盖原档。", ActionIntent.AskAgent("帮我按后端 AI Agent 实习 JD 派生一版简历分支")),
            ActionEntry("insp_6", "面试拷打", "speak", "10 分钟轻量项目追问", "只围绕你经历库里的真实细节追问，不打分、不制造焦虑。", ActionIntent.AskAgent("请针对我经历库里的「代码仓库问答 Agent」，开始 10 分钟轻量追问")),
            ActionEntry("insp_7", "真人陪跑", "spark", "看看真人实战项目包与学长陪跑", "可选站内担保服务，交接简述自动脱敏不含姓名与学校。", ActionIntent.Navigate("community"))
        )
    )

    private val chatPlusEntries = MutableStateFlow(
        listOf(
            ActionEntry("plus_camera", "媒体", "camera", "拍照识别", "拍课堂 PPT、招聘海报或聊天截图，丢进来就能直接整理。", ActionIntent.AskAgent("帮我把刚拍的课堂 PPT / 双选会海报整理成要点并归档")),
            ActionEntry("plus_file", "基础", "doc", "上传文件", "PDF / Word 简历、培养方案、成绩单", ActionIntent.AskAgent("帮我核对刚上传的简历 v2 和经历库的差异，生成合并确认卡")),
            ActionEntry("plus_voice", "基础", "mic", "录制语音笔记", "随口说一段想法，自动转写并放进档案", ActionIntent.AskAgent("帮我把刚录的一段语音想法整理成结构化笔记")),
            ActionEntry("plus_insp", "基础", "spark", "获取灵感", null, ActionIntent.Navigate("inspiration")),
            ActionEntry("plus_resume", "快捷任务", "brief", "诊断简历与经历", "对比新版简历差异，或把课设改写成 STAR 描述", ActionIntent.AskAgent("帮我诊断主简历和经历库的差异")),
            ActionEntry("plus_paste", "快捷任务", "link", "丢入岗位 / 随手收藏", "贴一条招聘 JD 或文章链接，稍后自动消化", ActionIntent.AskAgent("我想投喂一条招聘 JD，帮我看看匹配度")),
            ActionEntry("plus_mock", "快捷任务", "target", "发起 10 分钟轻量拷打", "围绕一段经历或目标岗位练追问（只给事实反馈，不打分）", ActionIntent.AskAgent("请针对我经历库里的「代码仓库问答 Agent」，用 10 分钟轻量追问帮我过一遍细节"))
        )
    )

    private val archiveMenuEntries = MutableStateFlow(
        listOf(
            ActionEntry("mem_file", "archive", "upload", "添加与你有关的文件", null, ActionIntent.AskAgent("我想上传一份与我有关的简历或项目材料，帮我解析并归档")),
            ActionEntry("mem_mcp", "archive", "link", "设置连接应用", null, ActionIntent.Navigate("settings")),
            ActionEntry("mem_chat", "archive", "chat", "和阿星聊聊", null, ActionIntent.AskAgent("结合我目前的成长档案，聊聊这周最值得优先推进的事")),
            ActionEntry("mem_folder", "archive", "folder", "新建文件夹", null, ActionIntent.Navigate("new_folder"))
        )
    )

    private val searchableEntries = listOf(
        ActionEntry("s1", "消息", "chat", "课设怎么写成能投实习的项目", "对话记录 · 把两周内可演示的核心模块单独拎出来写。", ActionIntent.AskAgent("继续聊聊我怎么把课设写成实习项目")),
        ActionEntry("s2", "文件", "doc", "后端实习简历 v2.pdf", "成长档案 · 主简历与分支（含 2 处待同步量化指标）", ActionIntent.Navigate("archive")),
        ActionEntry("s3", "链接", "link", "Building Effective AI Agents", "anthropic.com · 来自每日内容推荐", ActionIntent.OpenUrl(HttpsUrl("https://www.anthropic.com/research/building-effective-agents"))),
        ActionEntry("s4", "图片", "camera", "双选会岗位海报快照", "已提取后端/Agent 实习技术栈要求并归档", ActionIntent.AskAgent("回顾一下上次拍的双选会海报里哪个岗位最贴合我"))
    )

    // 1:1 prototype Chat initial state: Anthropic blog cover card + proactive routine attribution + 2-option radio Clarify card
    private val thread = MutableStateFlow(
        AgentThreadState(
            threadId = "main_timeline",
            status = RunStatus.IDLE,
            messages = listOf(
                ChatMessage.Assistant(
                    id = "m_proactive_blog",
                    createdAtEpochMs = 1796795000000L,
                    origin = MessageOrigin.ProactiveRoutine("r1", "每日内容推荐"),
                    parts = listOf(
                        MessagePart.MarkdownText("我在岗位雷达里挑了一篇适合今天读的内容，和你当前的目标方向贴得比较近。"),
                        MessagePart.InlineCard(
                            RichCard(
                                title = "",
                                blocks = listOf(
                                    RichBlock.LinkPreview(
                                        url = HttpsUrl("https://www.anthropic.com/research/building-effective-agents"),
                                        title = "Building Effective AI Agents (Anthropic)",
                                        domain = "anthropic.com",
                                        badge = "Anthropic · 精选博客",
                                        cover = MediaRef.Bundled("cover_blog")
                                    )
                                )
                            )
                        )
                    )
                )
            ),
            pendingInterrupt = AgentInterrupt.Clarify(
                interruptId = "int_clarify_01",
                question = ClarifyQuestion(
                    questionId = "q1",
                    prompt = "你的“目标岗位”和“经历库”两组记录是否都还成立？",
                    options = listOf("全部还成立", "有要改或作废的"),
                    multiSelect = false
                )
            )
        )
    )

    override fun observeJournal(): Flow<List<AgentJournalEntry>> = journal.asStateFlow()

    override fun observeActionEntries(surfaceKey: String): Flow<List<ActionEntry>> = when (surfaceKey) {
        "inspiration" -> inspirationEntries.asStateFlow()
        "chat_plus" -> chatPlusEntries.asStateFlow()
        "archive_menu" -> archiveMenuEntries.asStateFlow()
        else -> MutableStateFlow(emptyList())
    }

    override suspend fun search(query: String, groupFilter: String?): List<ActionEntry> {
        val q = query.trim()
        return searchableEntries.filter { item ->
            val groupOk = groupFilter.isNullOrBlank() || item.group == groupFilter
            val queryOk = q.isEmpty() || item.title.contains(q, ignoreCase = true) || (item.subtitle?.contains(q, ignoreCase = true) == true)
            groupOk && queryOk
        }
    }

    override fun observeThread(threadId: String): Flow<AgentThreadState> = thread.asStateFlow()

    override fun sendMessage(
        threadId: String,
        text: String,
        attachments: List<ChatAttachment>,
        idempotencyKey: String
    ): Flow<StreamEvent> = flow {
        val userMsg = ChatMessage.User("u_$idempotencyKey", 1796800001000L, text, attachments)
        thread.value = thread.value.copy(status = RunStatus.RUNNING, messages = thread.value.messages + userMsg)
        emit(StreamEvent.Loading)

        val wantsApproval = text.contains("差异") || text.contains("合并") || text.contains("存入") || text.contains("简历")
        val reply = ChatMessage.Assistant(
            id = "a_$idempotencyKey",
            createdAtEpochMs = 1796800002000L,
            parts = listOf(
                MessagePart.MarkdownText(
                    when {
                        text.contains("拷打") -> "好，我们用 10 分钟只追问事实、不打分。第一问：你的「代码仓库问答 Agent」里，Tree-sitter 切片遇到超长函数怎么截断？BM25 和向量检索的权重你是怎么定出来的？"
                        text.contains("大创") -> "校级大创很适合你现在补齐「完整小项目」空白。最划算的做法是把现有课设抽一个两周能上线演示的核心模块申报，不需要从零重做。"
                        else -> "我结合你的档案看了下：你的「代码仓库问答 Agent」非常对口，但描述里还可以再突出评测对比。建议把「做了什么」改成「解决了什么、有什么可验证变化」，我帮你整理了一份完整准备清单。"
                    }
                ),
                MessagePart.Artifact(
                    ArtifactRef(
                        artifactId = "art_$idempotencyKey",
                        title = "岗位匹配与面试准备清单",
                        summary = "含 6 道高频追问预测、Redis 缓存考点速览与简历逐句改写建议",
                        bodyMarkdown = "1. 重点突出「代码仓库问答 Agent」的 Tree-sitter 切片与 62%→84% 召回率提升。\n2. 补齐 Redis 缓存穿透/击穿/雪崩高频追问（错题本已有笔记）。\n3. 准备 1 个两周内可演示的真实部署案例，不编造高并发指标。",
                        artifactType = "decision_report",
                        readMinutes = 5
                    )
                )
            )
        )

        val nextInterrupt = if (wantsApproval) {
            AgentInterrupt.Approval(
                interruptId = "int_approve_$idempotencyKey",
                payload = ApprovalPayload.ArchiveChange(
                    KnowledgeProposal(
                        proposalId = "prop_$idempotencyKey",
                        sourceEventId = idempotencyKey,
                        summary = "将「代码仓库问答 Agent」评测数据（Top-5 召回率 62%→84%）同步写入经历库",
                        mutations = listOf(
                            TreeMutation.UpdateDocDiff(
                                path = WikiPath("/wiki/experiences/code-qa-agent.md"),
                                unifiedDiff = "- 基于 Tree-sitter 切片与混合检索，实现跨文件代码定位。\n+ 基于 Tree-sitter 切片与混合检索，50 条评测集 Top-5 召回率从 62% 提升至 84%。"
                            )
                        ),
                        createdAtEpochMs = 1796800002000L
                    )
                )
            )
        } else null

        thread.value = thread.value.copy(
            status = if (nextInterrupt != null) RunStatus.WAITING_HUMAN else RunStatus.IDLE,
            messages = thread.value.messages + reply,
            pendingInterrupt = nextInterrupt
        )
        emit(StreamEvent.MessageAdded(reply))
        if (nextInterrupt != null) {
            emit(StreamEvent.InterruptRaised(nextInterrupt))
        }
        emit(StreamEvent.Completed("run_$idempotencyKey"))
    }

    override fun resumeInterrupt(threadId: String, interruptId: String, payloadJson: String): Flow<StreamEvent> = flow {
        val confirmReply = ChatMessage.Assistant(
            id = "a_resume_$interruptId",
            createdAtEpochMs = 1796800005000L,
            parts = listOf(
                MessagePart.MarkdownText("收到，已按你的选择处理完成（$payloadJson）。随时可以继续编辑或回滚。")
            )
        )
        thread.value = thread.value.copy(
            status = RunStatus.IDLE,
            pendingInterrupt = null,
            messages = thread.value.messages + confirmReply
        )
        emit(StreamEvent.MessageAdded(confirmReply))
        emit(StreamEvent.Completed("resume_$interruptId"))
    }

    override suspend fun report(event: EvolutionEvent): Result<Unit> = Result.success(Unit)
}
