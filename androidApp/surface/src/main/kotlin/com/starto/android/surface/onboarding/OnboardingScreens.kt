package com.starto.android.surface.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import com.starto.android.designsystem.asset.StartoLoginBrandHeader
import com.starto.android.designsystem.asset.StartoSprite
import com.starto.android.designsystem.asset.StartoWordmark
import com.starto.android.designsystem.component.StartoChoiceCard
import com.starto.android.designsystem.component.StartoPillButton
import com.starto.android.designsystem.component.StartoVeilCard
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoRadius
import com.starto.domain.identity.AgentName
import com.starto.domain.identity.AuthPort
import com.starto.domain.identity.UserFocus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    authPort: AuthPort,
    onOtpRequested: (String) -> Unit
) {
    val colors = LocalStartoColors.current
    var phone by remember { mutableStateOf("13800130021") }
    var agreed by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(78.dp))
        StartoLoginBrandHeader()

        Spacer(modifier = Modifier.weight(1f))

        // Peeking dome sprite sitting cleanly behind the opaque frosted pill input (zero bleed-through)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter
        ) {
            StartoSprite(
                size = 224.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = 2.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 116.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Opaque warm-frosted pill phone field (+86 | phone)
                val pillShape = RoundedCornerShape(StartoRadius.Pill)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = pillShape,
                            ambientColor = Color(0x18161A2B),
                            spotColor = Color(0x18161A2B)
                        )
                        .clip(pillShape)
                        .background(if (colors.isDark) Color(0xFF191D2E) else Color(0xFFFCFBF7))
                        .border(
                            BorderStroke(0.8.dp, if (colors.isDark) Color(0x26F1EEE6) else Color(0x24161A2B)),
                            pillShape
                        )
                        .padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "+86",
                        color = colors.inkSecondary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(colors.line)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    BasicTextField(
                        value = phone,
                        onValueChange = { if (it.length <= 11) phone = it.filter(Char::isDigit) },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.ink,
                            fontSize = 16.5.sp,
                            letterSpacing = 1.sp
                        ),
                        cursorBrush = SolidColor(colors.amber),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (phone.isEmpty()) {
                                Text("输入 11 位手机号", color = colors.inkMuted, fontSize = 15.5.sp)
                            }
                            inner()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                StartoPillButton(
                    label = "获取验证码",
                    primary = true,
                    enabled = phone.length == 11 && agreed,
                    onClick = {
                        scope.launch {
                            authPort.requestOtp(phone)
                            onOtpRequested(phone)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.clickable { agreed = !agreed },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (agreed) colors.ink else Color.Transparent)
                            .border(BorderStroke(1.2.dp, if (agreed) colors.ink else colors.inkMuted), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (agreed) {
                            Text("✓", color = colors.paper, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "已阅读并同意 用户协议 与 隐私政策",
                        color = colors.inkMuted,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(34.dp))
    }
}

@Composable
fun OtpScreen(
    phone: String,
    authPort: AuthPort,
    onBack: () -> Unit,
    onVerified: () -> Unit
) {
    val colors = LocalStartoColors.current
    var code by remember { mutableStateOf("") }
    var countdown by remember { mutableIntStateOf(60) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        while (countdown > 0) {
            delay(1000L)
            countdown--
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        StartoPillButton(label = "返回", primary = false, onClick = onBack)
        Spacer(modifier = Modifier.height(12.dp))
        Text("输入 4 位验证码", color = colors.ink, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
        Text("已发送至 +86 ${phone.take(3)}****${phone.takeLast(4)}", color = colors.inkSecondary, fontSize = 14.5.sp)

        OutlinedTextField(
            value = code,
            onValueChange = { if (it.length <= 4) code = it.filter(Char::isDigit) },
            placeholder = { Text("例如 2026", color = colors.inkMuted) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (countdown > 0) "${countdown}s 后可重发" else "重新发送",
                color = colors.inkMuted,
                fontSize = 13.sp
            )
            Text(
                text = "演示一键填入 2026",
                color = colors.cobalt,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable {
                    code = "2026"
                    scope.launch {
                        authPort.verifyOtp(phone, "2026")
                        onVerified()
                    }
                }
            )
        }

        Spacer(modifier = Modifier.weight(1f))
        StartoPillButton(
            label = "验证并继续",
            primary = true,
            enabled = code.length == 4,
            onClick = {
                scope.launch {
                    authPort.verifyOtp(phone, code)
                    onVerified()
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingFlowScreen(
    authPort: AuthPort,
    onFinished: () -> Unit
) {
    val colors = LocalStartoColors.current
    val scope = rememberCoroutineScope()
    val presetAgentNames = remember { listOf("阿星", "小途", "北辰", "知行", "拾光") }
    val presetDirs = remember { mutableStateListOf("后端开发", "前端开发", "AI Agent", "算法", "产品经理", "数据分析") }

    var step by remember { mutableIntStateOf(0) }
    var userName by remember { mutableStateOf("小林") }
    var agentName by remember { mutableStateOf("阿星") }
    var stageKey by remember { mutableStateOf("school") }
    var schoolAndMajor by remember { mutableStateOf("某某理工学院 · 软件工程") }
    val selectedDirs = remember { mutableStateListOf("后端开发", "AI Agent") }
    var customDirInput by remember { mutableStateOf("") }
    var topWorry by remember { mutableStateOf("想做一个能写进简历的小项目") }
    var srcOfficial by remember { mutableStateOf(true) }
    var srcAlumni by remember { mutableStateOf(true) }
    var srcClip by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Top step header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step > 0) {
                StartoPillButton(label = "上一步", primary = false, onClick = { step-- })
            } else {
                Spacer(modifier = Modifier.width(64.dp))
            }
            Text("${step + 1} / 4", color = colors.inkMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            if (step == 2) {
                Text(
                    text = "跳过",
                    color = colors.inkSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { step = 3 }
                )
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StartoSprite(size = 64.dp)

            when (step) {
                0 -> {
                    Text(
                        text = "嗨，很高兴认识你。\n在开始看你的职业路之前，\n我该怎么称呼你？",
                        color = colors.ink,
                        fontSize = 25.sp,
                        lineHeight = 35.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Serif
                    )
                    OutlinedTextField(
                        value = userName,
                        onValueChange = { userName = it },
                        placeholder = { Text("你的名字…", color = colors.inkMuted) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    )
                    StartoVeilCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("给我取个名字", color = colors.inkSecondary, fontSize = 13.5.sp)
                            Text(
                                text = "随机换一个",
                                color = colors.cobalt,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    val idx = presetAgentNames.indexOf(agentName)
                                    agentName = presetAgentNames[(idx + 1) % presetAgentNames.size]
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = agentName,
                            onValueChange = { if (it.length <= 12) agentName = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }

                1 -> {
                    Text(
                        text = "${userName.ifBlank { "小林" }}，你现在更像哪种状态？",
                        color = colors.ink,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Serif
                    )
                    Text("这决定我先帮你看哪类信息，之后随时可切。", color = colors.inkSecondary, fontSize = 14.sp)

                    StartoChoiceCard(
                        title = "校内摸路",
                        subtitle = "大一到大二，想先弄清课程、竞赛和学长学姐怎么走",
                        selected = stageKey == "school",
                        accentColor = colors.cobalt,
                        accentSoft = colors.cobaltSoft,
                        badgeText = "校",
                        onClick = { stageKey = "school" }
                    )
                    StartoChoiceCard(
                        title = "求职冲刺",
                        subtitle = "大三大四或求职中，想盯岗位、改简历、练面试",
                        selected = stageKey == "market",
                        accentColor = colors.amber,
                        accentSoft = colors.amberSoft,
                        badgeText = "职",
                        onClick = { stageKey = "market" }
                    )

                    if (stageKey == "school") {
                        OutlinedTextField(
                            value = schoolAndMajor,
                            onValueChange = { schoolAndMajor = it },
                            label = { Text("学校与专业（选填）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        )
                    } else {
                        Text("意向方向（可多选或手填）", color = colors.inkSecondary, fontSize = 13.sp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            presetDirs.forEach { dir ->
                                val on = dir in selectedDirs
                                Text(
                                    text = dir,
                                    color = if (on) colors.paper else colors.ink,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(StartoRadius.Pill))
                                        .background(if (on) colors.ink else colors.paperSecondary)
                                        .clickable { if (on) selectedDirs.remove(dir) else selectedDirs.add(dir) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = customDirInput,
                                onValueChange = { customDirInput = it },
                                placeholder = { Text("+ 手填其他方向") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            StartoPillButton(
                                label = "添加",
                                primary = false,
                                onClick = {
                                    val v = customDirInput.trim()
                                    if (v.isNotEmpty()) {
                                        if (v !in presetDirs) presetDirs.add(v)
                                        if (v !in selectedDirs) selectedDirs.add(v)
                                        customDirInput = ""
                                    }
                                }
                            )
                        }
                    }
                }

                2 -> {
                    if (stageKey == "school") {
                        Text("最近最让你头疼的是哪件？", color = colors.ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
                        listOf("不知道该先学什么", "想做一个能写进简历的小项目", "纠结考研还是先找实习").forEach { w ->
                            StartoChoiceCard(
                                title = w,
                                selected = topWorry == w,
                                onClick = { topWorry = w }
                            )
                        }
                    } else {
                        Text("想让我更快了解你吗？", color = colors.ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
                        Text("带一点已有材料来，或者点右上角先跳过。", color = colors.inkSecondary, fontSize = 14.sp)
                        StartoChoiceCard(
                            title = "上传一份简历",
                            subtitle = "拆成经历条目放进档案，之后由你随时改",
                            selected = topWorry == "resume",
                            accentColor = colors.cobalt,
                            accentSoft = colors.cobaltSoft,
                            badgeText = "简",
                            onClick = { topWorry = "resume" }
                        )
                        StartoChoiceCard(
                            title = "导入其他 AI 的记忆",
                            subtitle = "粘贴你在别处导出的文本，只保留职业相关部分",
                            selected = topWorry == "import",
                            accentColor = colors.sage,
                            accentSoft = colors.sageSoft,
                            badgeText = "导",
                            onClick = { topWorry = "import" }
                        )
                    }
                }

                3 -> {
                    Text("进入前，我先帮你盯着这几件事", color = colors.ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
                    Text("我会按你的阶段整理每天的新变化，随时可调整。", color = colors.inkSecondary, fontSize = 14.sp)
                    StartoChoiceCard(
                        title = if (stageKey == "school") "学院竞赛与大创通知" else "目标公司与岗位动态",
                        subtitle = if (stageKey == "school") "帮你盯着立项截止时间与专业课重点" else "附来源与抓取时间，帮你挑出值得投的岗位",
                        selected = srcOfficial,
                        accentColor = colors.cobalt,
                        accentSoft = colors.cobaltSoft,
                        badgeText = "源",
                        onClick = { srcOfficial = !srcOfficial }
                    )
                    StartoChoiceCard(
                        title = if (stageKey == "school") "本专业校友去向" else "你随手丢进来的收藏",
                        subtitle = if (stageKey == "school") "整理同专业学长学姐的起步路径作参考" else "把零散收藏合并成可用在简历和面试里的要点",
                        selected = srcAlumni,
                        accentColor = colors.sage,
                        accentSoft = colors.sageSoft,
                        badgeText = "脉",
                        onClick = { srcAlumni = !srcAlumni }
                    )
                    StartoChoiceCard(
                        title = if (stageKey == "school") "我的随手收藏" else "简历版本与错题跟进",
                        subtitle = if (stageKey == "school") "平时丢进来的文章和链接，帮你消化进档案" else "每次改简历留差异记录，答不好的题自动归档",
                        selected = srcClip,
                        accentColor = colors.amber,
                        accentSoft = colors.amberSoft,
                        badgeText = "档",
                        onClick = { srcClip = !srcClip }
                    )
                }
            }
        }

        if (step == 3) {
            Text(
                text = "你的档案与对话仅用于服务你，不会提供给学校、老师或招聘方，随时可关闭或删除。",
                color = colors.inkMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
            )
        }

        StartoPillButton(
            label = if (step < 3) "继续" else "开启我的今日",
            primary = true,
            onClick = {
                if (step < 3) {
                    step++
                } else {
                    val focus = UserFocus(
                        stageKey = stageKey,
                        stageLabel = if (stageKey == "school") "校内破冰" else "求职冲刺",
                        targetTags = selectedDirs.toSet(),
                        attributes = mapOf("schoolAndMajor" to schoolAndMajor, "topWorry" to topWorry)
                    )
                    scope.launch {
                        authPort.completeOnboarding(
                            nickname = userName.ifBlank { "小林" },
                            agentName = AgentName(agentName.ifBlank { "阿星" }.take(12)),
                            focus = focus
                        )
                        onFinished()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
