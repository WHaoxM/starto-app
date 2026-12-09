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
    onBack: () -> Unit
) {
    var route by remember { mutableStateOf<SettingsRoute>(SettingsRoute.Root) }

    when (route) {
        SettingsRoute.Root -> SettingsRootView(
            identity = identity,
            authPort = authPort,
            identityProfilePort = identityProfilePort,
            quotaPort = quotaPort,
            onOpenMcpSkill = { route = SettingsRoute.McpAndSkill },
            onOpenUsage = { route = SettingsRoute.UsageDetail },
            onOpenInvite = { route = SettingsRoute.InviteFriends },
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
    onOpenMcpSkill: () -> Unit,
    onOpenUsage: () -> Unit,
    onOpenInvite: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val colors = LocalStartoColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StartoPillButton(label = "返回", primary = false, onClick = onBack)
                Text("设置", color = colors.ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
            }
        }

        // Subscription & Quota group
        item {
            StartoVeilCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(identity.quota.planName, color = colors.ink, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("有效期至 2026-12-30", color = colors.inkMuted, fontSize = 12.5.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenUsage() },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("本月用量", color = colors.inkSecondary, fontSize = 14.sp)
                    Text("剩余 ${identity.quota.remainingPercent}% ›", color = colors.cobalt, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { identity.quota.remainingPercent / 100f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                    color = colors.cobalt,
                    trackColor = colors.paperSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StartoPillButton(
                        label = "立即重置 (${identity.quota.availableResetCount}次)",
                        primary = false,
                        enabled = identity.quota.availableResetCount > 0,
                        onClick = { scope.launch { quotaPort.resetMonthlyQuota("reset_${System.currentTimeMillis()}") } },
                        modifier = Modifier.weight(1f)
                    )
                    StartoPillButton(
                        label = "邀请好友 (${identity.quota.invitedFriendCount}人)",
                        primary = false,
                        onClick = onOpenInvite,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Stage segmented switcher
        item {
            StartoVeilCard {
                StartoSegmentedControl(
                    options = listOf("校内破冰", "市场冲刺"),
                    selectedIndex = if (identity.focus.stageKey == "school") 0 else 1,
                    onSelect = { idx ->
                        val next = if (idx == 0) {
                            UserFocus("school", "校内破冰", setOf("大创"), identity.focus.attributes)
                        } else {
                            UserFocus("market", "求职冲刺", setOf("后端开发", "AI Agent"), identity.focus.attributes)
                        }
                        scope.launch { identityProfilePort.updateFocus(next) }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "同一个助手，换一批信息来源：校内期接学院与课程，冲刺期接岗位与你的收藏。",
                    color = colors.inkMuted,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            }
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
