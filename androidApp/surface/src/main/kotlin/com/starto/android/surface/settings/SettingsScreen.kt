package com.starto.android.surface.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.starto.android.designsystem.asset.StartoIcon
import com.starto.android.designsystem.asset.StartoVectorIcon
import com.starto.android.designsystem.component.StartoCircleIconButton
import com.starto.android.designsystem.component.StartoPillButton
import com.starto.android.designsystem.component.StartoSegmentedControl
import com.starto.android.designsystem.component.StartoVeilCard
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoRadius
import com.starto.domain.identity.*
import com.starto.protocol.common.HttpsUrl
import com.starto.protocol.mcp.CloudMcpControlPort
import com.starto.protocol.mcp.ConnectorTarget
import com.starto.protocol.skill.SkillCatalogPort
import kotlinx.coroutines.launch

sealed interface SettingsRoute {
    data object Root : SettingsRoute
    data object McpAndSkill : SettingsRoute
    data object UsageDetail : SettingsRoute
    data object InviteFriends : SettingsRoute
}

@Composable
fun SettingsScreen(
    identity: IdentitySnapshot,
    authPort: AuthPort,
    identityProfilePort: IdentityProfilePort,
    quotaPort: QuotaPort,
    cloudMcpControlPort: CloudMcpControlPort,
    skillCatalogPort: SkillCatalogPort,
    communityCatalogPort: com.starto.domain.community.CommunityCatalogPort,
    onOpenCommunity: () -> Unit,
    onBack: () -> Unit
) {
    var route by remember { mutableStateOf<SettingsRoute>(SettingsRoute.Root) }

    when (route) {
        SettingsRoute.Root -> SettingsRootView(
            identity = identity,
            authPort = authPort,
            identityProfilePort = identityProfilePort,
            quotaPort = quotaPort,
            communityCatalogPort = communityCatalogPort,
            onOpenMcpSkill = { route = SettingsRoute.McpAndSkill },
            onOpenUsage = { route = SettingsRoute.UsageDetail },
            onOpenInvite = { route = SettingsRoute.InviteFriends },
            onOpenCommunity = onOpenCommunity,
            onBack = onBack
        )
        SettingsRoute.McpAndSkill -> McpAndSkillScreen(
            cloudMcpControlPort = cloudMcpControlPort,
            skillCatalogPort = skillCatalogPort,
            onBack = { route = SettingsRoute.Root }
        )
        SettingsRoute.UsageDetail -> UsageDetailScreen(
            quota = identity.quota,
            quotaPort = quotaPort,
            onBack = { route = SettingsRoute.Root }
        )
        SettingsRoute.InviteFriends -> InviteFriendsScreen(
            nickname = identity.nickname,
            quota = identity.quota,
            onBack = { route = SettingsRoute.Root }
        )
    }
}

@Composable
private fun SettingsRootView(
    identity: IdentitySnapshot,
    authPort: AuthPort,
    identityProfilePort: IdentityProfilePort,
    quotaPort: QuotaPort,
    communityCatalogPort: com.starto.domain.community.CommunityCatalogPort,
    onOpenMcpSkill: () -> Unit,
    onOpenUsage: () -> Unit,
    onOpenInvite: () -> Unit,
    onOpenCommunity: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val colors = LocalStartoColors.current
    val listings by communityCatalogPort.observeListings(null).collectAsState(initial = emptyList())
    val focusPresets by identityProfilePort.observeFocusPresets().collectAsState(initial = emptyList())
    val featuredBanner = remember(listings) { listings.firstOrNull { it.featured } }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 66.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

        // Section: 账号
        item {
            Text("账号", color = colors.inkMuted, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
        }

        item {
            val maskedPhone = (identity.session as? AuthSession.Authenticated)?.maskedPhone.orEmpty()
            StartoVeilCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StartoVectorIcon(icon = StartoIcon.USER, tint = colors.inkMuted, size = 19.dp)
                        Text(identity.nickname, color = colors.ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }
                    Text("$maskedPhone  ›", color = colors.inkMuted, fontSize = 14.5.sp)
                }
            }
        }

        // Prototype cobalt-tinted Invite Friends banner card
        item {
            val shape = RoundedCornerShape(StartoRadius.Card)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(
                        Brush.horizontalGradient(
                            if (colors.isDark) listOf(Color(0x552E49A6), Color(0x44242A40))
                            else listOf(Color(0xD6EBF1FF), Color(0xE8FFFFFF))
                        )
                    )
                    .border(BorderStroke(0.8.dp, colors.glassRim), shape)
                    .clickable { onOpenInvite() }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StartoVectorIcon(icon = StartoIcon.GIFT, tint = colors.cobalt, size = 21.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("邀请好友", color = colors.ink, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("邀请伙伴，获取重置额度", color = colors.cobalt, fontSize = 12.5.sp)
                    }
                }
                StartoPillButton(
                    label = "去邀请",
                    primary = true,
                    onClick = onOpenInvite
                )
            }
        }

        // Section: 订阅与阶段
        item {
            Text("订阅与阶段", color = colors.inkMuted, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp, top = 4.dp))
        }

        item {
            val expiryLabel = remember(identity.quota.expiresAtEpochMs) {
                val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                "有效期至 ${sdf.format(java.util.Date(identity.quota.expiresAtEpochMs))}"
            }
            val tierLabel = if (identity.preferences.analysisTier == AnalysisTier.DEEP) "深度分析" else "日常轻量"
            StartoVeilCard {
                // Row 1: Pro plan
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StartoVectorIcon(icon = StartoIcon.LOCK, tint = colors.inkMuted, size = 18.dp)
                        Text(identity.quota.planName, color = colors.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Text(expiryLabel, color = colors.inkMuted, fontSize = 13.5.sp)
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.line)

                // Row 2: Analysis tier
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StartoVectorIcon(icon = StartoIcon.CPU, tint = colors.ink, size = 18.dp)
                        Text("分析档位", color = colors.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Text("$tierLabel  ›", color = colors.inkMuted, fontSize = 14.sp)
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.line)

                // Row 3: Monthly usage with mini pill bar
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenUsage() }.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StartoVectorIcon(icon = StartoIcon.CHART, tint = colors.ink, size = 18.dp)
                        Text("本月用量", color = colors.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("剩余 ${identity.quota.remainingPercent}%", color = colors.inkMuted, fontSize = 13.5.sp)
                        LinearProgressIndicator(
                            progress = { identity.quota.remainingPercent / 100f },
                            modifier = Modifier.width(46.dp).height(5.dp).clip(RoundedCornerShape(999.dp)),
                            color = colors.ink,
                            trackColor = colors.line
                        )
                        Text("›", color = colors.inkMuted, fontSize = 16.sp)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = colors.line)

                // Row 4: Reset quota
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StartoVectorIcon(icon = StartoIcon.REFRESH, tint = colors.ink, size = 18.dp)
                        Text("重置用量", color = colors.ink, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("可用 ${identity.quota.availableResetCount} 次", color = colors.inkMuted, fontSize = 13.5.sp)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(StartoRadius.Pill))
                                .background(if (colors.isDark) Color(0x1FFFFFFF) else Color(0x10161A2B))
                                .clickable(enabled = identity.quota.availableResetCount > 0) {
                                    scope.launch { quotaPort.resetMonthlyQuota("reset_${System.currentTimeMillis()}") }
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text("立即重置", color = colors.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        // Stage segmented switcher card driven purely by focusPresets
        if (focusPresets.isNotEmpty()) {
            item {
                StartoVeilCard {
                    val selectedIdx = focusPresets.indexOfFirst { it.stageKey == identity.focus.stageKey }.coerceAtLeast(0)
                    StartoSegmentedControl(
                        options = focusPresets.map { it.stageLabel },
                        selectedIndex = selectedIdx,
                        onSelect = { idx ->
                            val nextPreset = focusPresets[idx]
                            scope.launch {
                                identityProfilePort.updateFocus(nextPreset.copy(attributes = identity.focus.attributes))
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "同一个助手，换一批信息来源：校内期接学院与课程，冲刺期接岗位与你的收藏。",
                        color = colors.inkMuted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        }

        // Featured Community/Mentor Hero Banner projected from CommunityListing.featured (zero hardcoded copy)
        featuredBanner?.let { banner ->
            item {
                val bannerShape = RoundedCornerShape(StartoRadius.Card)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .clip(bannerShape)
                        .clickable { onOpenCommunity() }
                ) {
                    banner.cover?.let { media ->
                        com.starto.android.designsystem.asset.StartoMediaRefImage(
                            media = media,
                            contentDescription = banner.title,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xB8141826), Color(0x66141826), Color(0x33141826))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = banner.title,
                            color = Color(0xFFFAF7F0),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.starto.android.designsystem.token.StartoSerifFont,
                            lineHeight = 28.sp
                        )
                        if (banner.subtitle.isNotBlank()) {
                            Text(
                                text = "${banner.subtitle}  ›",
                                color = Color(0xDEFAF7F0),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            Text("连接器与外观", color = colors.inkMuted, fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp, top = 4.dp))
        }

        // Connectors & Personal MCP
        item {
            StartoVeilCard {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenMcpSkill() }.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("连接应用（MCP）与技能（Skill）", color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("云端信息源 · 4 个内置端侧 MCP · 自定义 Remote MCP", color = colors.inkMuted, fontSize = 12.sp)
                    }
                    Text("›", color = colors.inkMuted, fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("对外提供我的个人 MCP", color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text("让你自己的其他 AI 工具只读访问档案，默认关闭", color = colors.inkMuted, fontSize = 12.sp)
                    }
                    Switch(
                        checked = identity.privacy.exposePersonalMcp,
                        onCheckedChange = { enabled -> scope.launch { identityProfilePort.setExposePersonalMcp(enabled) } }
                    )
                }
            }
        }

        // General preferences
        item {
            StartoVeilCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("外观主题", color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    StartoPillButton(
                        label = if (identity.preferences.theme == ThemeMode.DARK) "深空暗夜 ⇄" else "浅色暖纸 ⇄",
                        primary = false,
                        onClick = {
                            val nextTheme = if (identity.preferences.theme == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                            scope.launch { identityProfilePort.updatePreferences(identity.preferences.copy(theme = nextTheme)) }
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("每日简报时间", color = colors.inkSecondary, fontSize = 14.sp)
                    Text("每天 ${identity.preferences.dailyBriefTime.hhmm}", color = colors.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        item {
            StartoPillButton(
                label = "退出登录（重新体验登录与 4 步引导）",
                primary = false,
                onClick = { scope.launch { authPort.logout() } },
                modifier = Modifier.fillMaxWidth()
            )
        }
        }

        // Prototype floating Settings Top Bar with soft warm-paper top fade scrim (#settings::after)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to colors.paper,
                        0.72f to colors.paper.copy(alpha = 0.88f),
                        1.0f to Color.Transparent
                    )
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StartoCircleIconButton(icon = StartoIcon.BACK, contentDescription = "返回", onClick = onBack)
            Text("设置", color = colors.ink, fontSize = 17.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.size(40.dp))
        }
    }
}

@Composable
private fun McpAndSkillScreen(
    cloudMcpControlPort: CloudMcpControlPort,
    skillCatalogPort: SkillCatalogPort,
    onBack: () -> Unit
) {
    val connectors by cloudMcpControlPort.observeConnectors().collectAsState(initial = emptyList())
    val skills by skillCatalogPort.observeSkills().collectAsState(initial = emptyList())
    val colors = LocalStartoColors.current
    val scope = rememberCoroutineScope()

    var tabIndex by remember { mutableIntStateOf(0) }
    var customName by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("") }
    var customError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StartoPillButton(label = "返回", primary = false, onClick = onBack)
                Text("MCP 与技能", color = colors.ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
            }
        }
        item {
            StartoSegmentedControl(
                options = listOf("连接器 (MCP)", "声明式技能 (Skill)"),
                selectedIndex = tabIndex,
                onSelect = { tabIndex = it }
            )
        }

        if (tabIndex == 0) {
            items(connectors, key = { it.id }) { conn ->
                val tag = when (conn.target) {
                    is ConnectorTarget.OnDeviceNative -> "端侧内置 MCP"
                    is ConnectorTarget.CloudCustomRemote -> "自定义 Remote MCP"
                    is ConnectorTarget.CloudManaged -> "云端托管"
                }
                StartoVeilCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conn.name, color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text("$tag · ${conn.id}", color = colors.inkMuted, fontSize = 12.sp)
                        }
                        Switch(
                            checked = conn.enabled,
                            onCheckedChange = { enabled -> scope.launch { cloudMcpControlPort.setConnectorEnabled(conn.id, enabled) } }
                        )
                    }
                }
            }
            item {
                StartoVeilCard {
                    Text("添加自定义 Remote MCP（HTTPS · 默认只读）", color = colors.ink, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        placeholder = { Text("名称，例如：我的 Notion MCP") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = customUrl,
                        onValueChange = { customUrl = it; customError = null },
                        placeholder = { Text("https://example.com/mcp") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    customError?.let {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(it, color = colors.danger, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    StartoPillButton(
                        label = "校验并接入",
                        primary = true,
                        onClick = {
                            val parsed = runCatching { HttpsUrl(customUrl.trim()) }
                            if (parsed.isFailure) {
                                customError = "必须使用合法的 https:// 链接"
                            } else {
                                scope.launch {
                                    val res = cloudMcpControlPort.addCustomRemoteMcp(
                                        customName.ifBlank { "自定义源" },
                                        parsed.getOrThrow()
                                    )
                                    if (res.isFailure) {
                                        customError = res.exceptionOrNull()?.message
                                    } else {
                                        customName = ""
                                        customUrl = ""
                                        customError = null
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            items(skills, key = { it.id }) { skill ->
                StartoVeilCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${skill.name} (v${skill.version.value})", color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(skill.description, color = colors.inkSecondary, fontSize = 12.5.sp)
                        }
                        Switch(
                            checked = skill.enabled,
                            onCheckedChange = { enabled -> scope.launch { skillCatalogPort.setSkillEnabled(skill.id, enabled) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageDetailScreen(
    quota: SubscriptionQuota,
    quotaPort: QuotaPort,
    onBack: () -> Unit
) {
    val breakdown by quotaPort.observeUsageBreakdown().collectAsState(initial = emptyList())
    val colors = LocalStartoColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StartoPillButton(label = "返回", primary = false, onClick = onBack)
                Text("本月用量明细", color = colors.ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
            }
        }
        item {
            StartoVeilCard {
                Text("剩余用量（按月刷新）", color = colors.inkMuted, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("${quota.remainingPercent}%", color = colors.ink, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { quota.remainingPercent / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                    color = colors.cobalt,
                    trackColor = colors.paperSecondary
                )
            }
        }
        items(breakdown) { item ->
            StartoVeilCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.category, color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(item.description, color = colors.inkMuted, fontSize = 12.5.sp)
                    }
                    Text("已用 ${item.usedPercent}%", color = colors.cobalt, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun InviteFriendsScreen(
    nickname: String,
    quota: SubscriptionQuota,
    onBack: () -> Unit
) {
    val colors = LocalStartoColors.current
    val nextMilestone = InviteMilestonePolicy.nextThreshold(quota.invitedFriendCount)
    val thresholds = listOf(2, 5, 8, 13, 19)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StartoPillButton(label = "返回", primary = false, onClick = onBack)
                Text("邀请好友", color = colors.ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
            }
        }
        item {
            StartoVeilCard {
                Text("$nickname 邀请好友一起使用 星途", color = colors.ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
                Spacer(modifier = Modifier.height(8.dp))
                Text("已成功邀请 ${quota.invitedFriendCount} 位好友", color = colors.cobalt, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                if (nextMilestone != null) {
                    Text("再邀 ${nextMilestone - quota.invitedFriendCount} 人，再得 1 次重置额度", color = colors.inkMuted, fontSize = 13.sp)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    thresholds.forEachIndexed { i, t ->
                        val reached = quota.invitedFriendCount >= t
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${i + 1}次",
                                color = if (reached) colors.cobalt else colors.inkMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text("邀${t}位", color = colors.inkMuted, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }
    }
}
