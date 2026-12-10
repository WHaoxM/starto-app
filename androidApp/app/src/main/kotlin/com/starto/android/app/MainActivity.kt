package com.starto.android.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.starto.android.designsystem.asset.StartoIcon
import com.starto.android.designsystem.component.*
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.surface.archive.ArchiveScreen
import com.starto.android.surface.chat.AgentProfileScreen
import com.starto.android.surface.chat.ArtifactReaderOverlay
import com.starto.android.surface.chat.ChatScreen
import com.starto.android.surface.community.CommunityScreen
import com.starto.android.surface.onboarding.LoginScreen
import com.starto.android.surface.onboarding.OnboardingFlowScreen
import com.starto.android.surface.onboarding.OtpScreen
import com.starto.android.surface.settings.SettingsScreen
import com.starto.android.surface.today.TodayScreen
import com.starto.android.surface.today.sheets.InspirationSheet
import com.starto.domain.identity.AuthSession
import com.starto.domain.identity.ThemeMode
import com.starto.protocol.card.ArtifactRef
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

enum class StartoTab {
    TODAY,
    CHAT,
    ARCHIVE
}

class MainActivity : ComponentActivity() {
    private val sharedIncomingText = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingShareIntent(intent)
        val app = application as StartoApplication
        setContent {
            StartoAppRoot(
                app = app,
                incomingSharedText = sharedIncomingText.value,
                onConsumeSharedText = { sharedIncomingText.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }?.let {
                sharedIncomingText.value = it
            }
        }
    }
}

@Composable
fun StartoAppRoot(
    app: StartoApplication,
    incomingSharedText: String? = null,
    onConsumeSharedText: () -> Unit = {}
) {
    val identity by app.identityAdapter.observeSnapshot().collectAsState(initial = null)
    val darkTheme = identity?.preferences?.theme == ThemeMode.DARK

    // System Power-Save automatic transparency degradation
    val context = LocalContext.current
    val powerSaveMode = remember(context) {
        runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isPowerSaveMode == true
        }.getOrDefault(false)
    }

    // Dynamic status bar & navigation bar icon light/dark contrast sync
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
    }

    // Configuration-change resilient navigation state via rememberSaveable
    var pendingOtpPhone by rememberSaveable { mutableStateOf<String?>(null) }
    var currentTabOrdinal by rememberSaveable { mutableIntStateOf(StartoTab.TODAY.ordinal) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showCommunity by rememberSaveable { mutableStateOf(false) }
    var showAgentProfile by rememberSaveable { mutableStateOf(false) }
    var showInspirationSheet by remember { mutableStateOf(false) }
    var activeArtifact by remember { mutableStateOf<ArtifactRef?>(null) }

    val currentTab = StartoTab.entries[currentTabOrdinal]
    val scope = rememberCoroutineScope()

    // Detect soft keyboard (IME) visibility to auto-hide floating Dock
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    fun askAgentInChat(prompt: String) {
        showSettings = false
        showCommunity = false
        showAgentProfile = false
        showInspirationSheet = false
        activeArtifact = null
        currentTabOrdinal = StartoTab.CHAT.ordinal
        scope.launch {
            app.agentAdapter.sendMessage("main_timeline", prompt, emptyList(), "k_${System.currentTimeMillis()}").collect()
        }
    }

    fun dispatchActionIntent(intent: com.starto.protocol.card.ActionIntent) {
        when (intent) {
            is com.starto.protocol.card.ActionIntent.AskAgent -> askAgentInChat(intent.prompt)
            is com.starto.protocol.card.ActionIntent.Navigate -> when (intent.routeKey) {
                "community" -> { showSettings = false; showCommunity = true }
                "settings" -> { showCommunity = false; showSettings = true }
                "inspiration" -> { showInspirationSheet = true }
                "archive" -> { showSettings = false; showCommunity = false; currentTabOrdinal = StartoTab.ARCHIVE.ordinal }
                else -> Unit
            }
            is com.starto.protocol.card.ActionIntent.OpenUrl -> {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(intent.url.value)))
                }
            }
            is com.starto.protocol.card.ActionIntent.ReviewProposal -> {
                currentTabOrdinal = StartoTab.CHAT.ordinal
            }
        }
    }

    // Handle external Share Sheet text/links into Chat automatically
    LaunchedEffect(incomingSharedText) {
        if (!incomingSharedText.isNullOrBlank()) {
            askAgentInChat("我从外部应用分享了一段内容，请帮我提炼要点并判断要不要归档：\n$incomingSharedText")
            onConsumeSharedText()
        }
    }

    // Full Android system Back & Predictive Back navigation hierarchy
    val hasInternalBackTarget = showInspirationSheet ||
        activeArtifact != null ||
        showAgentProfile ||
        showCommunity ||
        showSettings ||
        pendingOtpPhone != null ||
        currentTab != StartoTab.TODAY

    BackHandler(enabled = hasInternalBackTarget) {
        when {
            showInspirationSheet -> showInspirationSheet = false
            activeArtifact != null -> activeArtifact = null
            showAgentProfile -> showAgentProfile = false
            showCommunity -> showCommunity = false
            showSettings -> showSettings = false
            pendingOtpPhone != null -> pendingOtpPhone = null
            currentTab != StartoTab.TODAY -> currentTabOrdinal = StartoTab.TODAY.ordinal
        }
    }

    StartoTheme(darkTheme = darkTheme, reduceTransparency = powerSaveMode) {
        StartoAtmosphericBackdrop {
            // Edge-to-edge safe area + cutout + IME + wide-screen/foldable centered max-width constraint
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.fillMaxSize().widthIn(max = 520.dp)) {
                    val snap = identity ?: return@Box
                    val colors = LocalStartoColors.current

                    when (snap.session) {
                        is AuthSession.LoggedOut -> {
                            if (pendingOtpPhone == null) {
                                LoginScreen(
                                    authPort = app.identityAdapter,
                                    onOtpRequested = { phone -> pendingOtpPhone = phone }
                                )
                            } else {
                                OtpScreen(
                                    phone = pendingOtpPhone!!,
                                    authPort = app.identityAdapter,
                                    onBack = { pendingOtpPhone = null },
                                    onVerified = { pendingOtpPhone = null }
                                )
                            }
                        }

                        is AuthSession.Onboarding -> {
                            OnboardingFlowScreen(
                                authPort = app.identityAdapter,
                                onFinished = { currentTabOrdinal = StartoTab.TODAY.ordinal }
                            )
                        }

                        is AuthSession.Authenticated -> {
                            when {
                                activeArtifact != null -> {
                                    val art = activeArtifact!!
                                    ArtifactReaderOverlay(
                                        artifact = art,
                                        onSaveToArchive = {
                                            scope.launch {
                                                app.memoryAdapter.ingestSharedText("${art.title}\n\n${art.summary}", "深度报告")
                                            }
                                        },
                                        onClose = { activeArtifact = null }
                                    )
                                }

                                showAgentProfile -> {
                                    AgentProfileScreen(
                                        agentName = snap.preferences.agentName.value,
                                        nickname = snap.nickname,
                                        joinedAtEpochMs = snap.joinedAtEpochMs,
                                        agentWorkspacePort = app.agentAdapter,
                                        watchRoutinePort = app.signalAdapter,
                                        onActionIntent = ::dispatchActionIntent,
                                        onBack = { showAgentProfile = false }
                                    )
                                }

                                showCommunity -> {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StartoCircleIconButton(
                                                icon = StartoIcon.BACK,
                                                contentDescription = "返回",
                                                onClick = { showCommunity = false }
                                            )
                                            Text("真人实战与社区经验", color = colors.ink, fontSize = 17.5.sp, fontWeight = FontWeight.SemiBold)
                                            Spacer(modifier = Modifier.size(40.dp))
                                        }
                                        Box(modifier = Modifier.weight(1f)) {
                                            CommunityScreen(
                                                communityCatalogPort = app.communityAdapter,
                                                inAppFulfillmentPort = app.communityAdapter
                                            )
                                        }
                                    }
                                }

                                showSettings -> {
                                    SettingsScreen(
                                        identity = snap,
                                        authPort = app.identityAdapter,
                                        identityProfilePort = app.identityAdapter,
                                        quotaPort = app.identityAdapter,
                                        cloudMcpControlPort = app.mcpSkillAdapter,
                                        skillCatalogPort = app.mcpSkillAdapter,
                                        communityCatalogPort = app.communityAdapter,
                                        onOpenCommunity = {
                                            showSettings = false
                                            showCommunity = true
                                        },
                                        onBack = { showSettings = false }
                                    )
                                }

                                else -> {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        when (currentTab) {
                                            StartoTab.TODAY -> TodayScreen(
                                                nickname = snap.nickname,
                                                focus = snap.focus,
                                                identityProfilePort = app.identityAdapter,
                                                signalFeedPort = app.signalAdapter,
                                                watchRoutinePort = app.signalAdapter,
                                                onOpenSettings = { showSettings = true },
                                                onActionIntent = ::dispatchActionIntent
                                            )
                                            StartoTab.CHAT -> ChatScreen(
                                                agentName = snap.preferences.agentName.value,
                                                agentChatPort = app.agentAdapter,
                                                agentWorkspacePort = app.agentAdapter,
                                                isImeVisible = isImeVisible,
                                                onOpenSettings = { showSettings = true },
                                                onOpenAgentProfile = { showAgentProfile = true },
                                                onOpenArtifact = { activeArtifact = it },
                                                onActionIntent = ::dispatchActionIntent
                                            )
                                            StartoTab.ARCHIVE -> ArchiveScreen(
                                                nickname = snap.nickname,
                                                archiveWorkspacePort = app.memoryAdapter,
                                                resumeBranchPort = app.memoryAdapter,
                                                agentWorkspacePort = app.agentAdapter,
                                                onActionIntent = ::dispatchActionIntent,
                                                onAskAgent = ::askAgentInChat
                                            )
                                        }

                                        if (!isImeVisible) {
                                            StartoFloatingDock(
                                                selectedIndex = currentTab.ordinal,
                                                onSelectTab = { idx -> currentTabOrdinal = idx },
                                                onOpenInspiration = { showInspirationSheet = true },
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(bottom = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showInspirationSheet) {
                        InspirationSheet(
                            agentWorkspacePort = app.agentAdapter,
                            onActionIntent = ::dispatchActionIntent,
                            onDismiss = { showInspirationSheet = false }
                        )
                    }
                }
            }
        }
    }
}
