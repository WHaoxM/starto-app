package com.starto.android.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.component.StartoAtmosphericBackdrop
import com.starto.android.designsystem.component.StartoPillButton
import com.starto.android.designsystem.component.StartoTheme
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoRadius
import com.starto.android.surface.archive.ArchiveScreen
import com.starto.android.surface.chat.ArtifactReaderOverlay
import com.starto.android.surface.chat.ChatScreen
import com.starto.android.surface.community.CommunityScreen
import com.starto.android.surface.onboarding.LoginScreen
import com.starto.android.surface.onboarding.OnboardingFlowScreen
import com.starto.android.surface.onboarding.OtpScreen
import com.starto.android.surface.settings.SettingsScreen
import com.starto.android.surface.today.TodayScreen
import com.starto.domain.identity.AuthSession
import com.starto.domain.identity.ThemeMode
import com.starto.infra.mock.*
import com.starto.protocol.card.ArtifactRef
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

enum class StartoTab(val label: String) {
    CHAT("聊天"),
    TODAY("Today"),
    ARCHIVE("记忆"),
    COMMUNITY("社区")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StartoAppRoot()
        }
    }
}

@Composable
fun StartoAppRoot() {
    // Composition root: binds demoFlavor Mock adapters to surface/ screens
    val identityAdapter = remember { MockIdentityAdapter(startInLoginFlow = false) }
    val memoryAdapter = remember { MockMemoryAdapter() }
    val signalAdapter = remember { MockSignalAdapter() }
    val agentAdapter = remember { MockAgentAdapter() }
    val mcpSkillAdapter = remember { MockMcpAndSkillAdapter() }
    val communityAdapter = remember { MockCommunityAdapter() }

    val identity by identityAdapter.observeSnapshot().collectAsState(initial = null)
    val darkTheme = identity?.preferences?.theme == ThemeMode.DARK

    var pendingOtpPhone by remember { mutableStateOf<String?>(null) }
    var currentTab by remember { mutableStateOf(StartoTab.TODAY) }
    var showSettings by remember { mutableStateOf(false) }
    var activeArtifact by remember { mutableStateOf<ArtifactRef?>(null) }
    val scope = rememberCoroutineScope()

    fun askAgentInChat(prompt: String) {
        showSettings = false
        activeArtifact = null
        currentTab = StartoTab.CHAT
        scope.launch {
            agentAdapter.sendMessage("main_timeline", prompt, emptyList(), "k_${System.currentTimeMillis()}").collect()
        }
    }

    StartoTheme(darkTheme = darkTheme) {
        StartoAtmosphericBackdrop {
            Box(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                val snap = identity
                if (snap == null) return@Box

                when (snap.session) {
                    is AuthSession.LoggedOut -> {
                        if (pendingOtpPhone == null) {
                            LoginScreen(
                                authPort = identityAdapter,
                                onOtpRequested = { phone -> pendingOtpPhone = phone }
                            )
                        } else {
                            OtpScreen(
                                phone = pendingOtpPhone!!,
                                authPort = identityAdapter,
                                onBack = { pendingOtpPhone = null },
                                onVerified = { pendingOtpPhone = null }
                            )
                        }
                    }

                    is AuthSession.Onboarding -> {
                        OnboardingFlowScreen(
                            authPort = identityAdapter,
                            onFinished = { currentTab = StartoTab.TODAY }
                        )
                    }

                    is AuthSession.Authenticated -> {
                        if (activeArtifact != null) {
                            val art = activeArtifact!!
                            ArtifactReaderOverlay(
                                artifact = art,
                                onSaveToArchive = {
                                    scope.launch {
                                        memoryAdapter.ingestSharedText("${art.title}\n\n${art.summary}", "深度报告")
                                    }
                                },
                                onClose = { activeArtifact = null }
                            )
                        } else if (showSettings) {
                            SettingsScreen(
                                identity = snap,
                                authPort = identityAdapter,
                                identityProfilePort = identityAdapter,
                                quotaPort = identityAdapter,
                                cloudMcpControlPort = mcpSkillAdapter,
                                skillCatalogPort = mcpSkillAdapter,
                                onBack = { showSettings = false }
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when (currentTab) {
                                            StartoTab.TODAY -> "Today"
                                            StartoTab.CHAT -> snap.preferences.agentName.value
                                            StartoTab.ARCHIVE -> "成长档案"
                                            StartoTab.COMMUNITY -> "社区与经验"
                                        },
                                        color = LocalStartoColors.current.ink,
                                        fontSize = 27.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Serif
                                    )
                                    StartoPillButton(
                                        label = "设置",
                                        primary = false,
                                        onClick = { showSettings = true }
                                    )
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    when (currentTab) {
                                        StartoTab.TODAY -> TodayScreen(
                                            focus = snap.focus,
                                            identityProfilePort = identityAdapter,
                                            signalFeedPort = signalAdapter,
                                            onAskAgent = ::askAgentInChat
                                        )
                                        StartoTab.CHAT -> ChatScreen(
                                            agentName = snap.preferences.agentName.value,
                                            agentChatPort = agentAdapter,
                                            onOpenArtifact = { activeArtifact = it }
                                        )
                                        StartoTab.ARCHIVE -> ArchiveScreen(
                                            nickname = snap.nickname,
                                            archiveWorkspacePort = memoryAdapter,
                                            resumeBranchPort = memoryAdapter,
                                            onAskAgent = ::askAgentInChat
                                        )
                                        StartoTab.COMMUNITY -> CommunityScreen(
                                            communityCatalogPort = communityAdapter,
                                            inAppFulfillmentPort = communityAdapter
                                        )
                                    }
                                }
                            }

                            FloatingBottomBar(
                                currentTab = currentTab,
                                onSelect = { currentTab = it },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 22.dp, vertical = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingBottomBar(
    currentTab: StartoTab,
    onSelect: (StartoTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStartoColors.current
    val shape = RoundedCornerShape(StartoRadius.Pill)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.cardSurfaceFallback.copy(alpha = 0.94f))
            .border(BorderStroke(0.8.dp, colors.glassRim), shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        StartoTab.entries.forEach { tab ->
            val selected = tab == currentTab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (selected) colors.ink else colors.paper.copy(alpha = 0f))
                    .clickable { onSelect(tab) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tab.label,
                    color = if (selected) colors.paper else colors.inkSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}
