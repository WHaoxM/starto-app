package com.starto.android.app

import android.app.Application
import com.starto.infra.mock.*

/**
 * Application-scoped dependency container so state survives Activity recreation,
 * rotation, fold/unfold, and system dark/light configuration changes.
 */
class StartoApplication : Application() {
    val identityAdapter: MockIdentityAdapter by lazy { MockIdentityAdapter(startInLoginFlow = false) }
    val memoryAdapter: MockMemoryAdapter by lazy { MockMemoryAdapter() }
    val signalAdapter: MockSignalAdapter by lazy { MockSignalAdapter() }
    val agentAdapter: MockAgentAdapter by lazy { MockAgentAdapter() }
    val mcpSkillAdapter: MockMcpAndSkillAdapter by lazy { MockMcpAndSkillAdapter() }
    val communityAdapter: MockCommunityAdapter by lazy { MockCommunityAdapter() }
}
