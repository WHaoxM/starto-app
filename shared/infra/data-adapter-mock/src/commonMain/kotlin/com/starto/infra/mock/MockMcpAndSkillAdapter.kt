package com.starto.infra.mock

import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.common.HttpsUrl
import com.starto.protocol.common.SemVer
import com.starto.protocol.mcp.*
import com.starto.protocol.skill.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MockMcpAndSkillAdapter : CloudMcpControlPort, ToolApprovalPort, SkillCatalogPort, SkillEvolutionPort {
    private val connectors = MutableStateFlow(
        listOf(
            // 云端托管 MCP
            ConnectorConfig(
                id = "mcp_school_notice",
                name = "学院公告与竞赛",
                target = ConnectorTarget.CloudManaged("campus_official", AuthState.NOT_REQUIRED),
                readOnly = true,
                enabled = true
            ),
            ConnectorConfig(
                id = "mcp_job_radar",
                name = "岗位与内推雷达",
                target = ConnectorTarget.CloudManaged("web_job_radar", AuthState.NOT_REQUIRED),
                readOnly = true,
                enabled = true
            ),
            ConnectorConfig(
                id = "mcp_github",
                name = "GitHub 仓库（只读）",
                target = ConnectorTarget.CloudManaged("github_ro", AuthState.UNAUTHORIZED),
                readOnly = true,
                enabled = false
            ),
            // 4 个客户端内置端侧 MCP（用户自主启停）
            ConnectorConfig(
                id = "device.calendar",
                name = "手机系统日历",
                target = ConnectorTarget.OnDeviceNative("device.calendar", osPermissionGranted = false),
                readOnly = false,
                enabled = false,
                tools = listOf(
                    ToolDescriptor("calendar.list_events", "读取日程", "{}", readOnlyHint = true),
                    ToolDescriptor("calendar.create_event", "写入日程（需确认）", "{}", readOnlyHint = false)
                )
            ),
            ConnectorConfig(
                id = "device.reminders",
                name = "手机本地提醒",
                target = ConnectorTarget.OnDeviceNative("device.reminders", osPermissionGranted = false),
                readOnly = false,
                enabled = false,
                tools = listOf(
                    ToolDescriptor("reminders.schedule", "设置本地提醒（需确认）", "{}", readOnlyHint = false)
                )
            ),
            ConnectorConfig(
                id = "device.files",
                name = "本地文件选择",
                target = ConnectorTarget.OnDeviceNative("device.files", osPermissionGranted = true),
                readOnly = true,
                enabled = true,
                tools = listOf(
                    ToolDescriptor("files.pick_document", "唤起系统文件选择器", "{}", readOnlyHint = true)
                )
            ),
            ConnectorConfig(
                id = "device.clipboard",
                name = "剪贴板快读",
                target = ConnectorTarget.OnDeviceNative("device.clipboard", osPermissionGranted = false),
                readOnly = true,
                enabled = false,
                tools = listOf(
                    ToolDescriptor("clipboard.read_text", "读取剪贴板文本", "{}", readOnlyHint = true)
                )
            )
        )
    )

    private val skills = MutableStateFlow(
        listOf(
            SkillManifest(
                id = "skill_star_resume",
                name = "STAR 简历量化改写",
                description = "将项目经历改写为「问题 → 动作 → 量化结果」结构",
                version = SemVer("1.2.0"),
                source = SkillSource.SYSTEM_BUILTIN,
                enabled = true,
                tags = setOf("简历", "秋招"),
                updatedAtEpochMs = 1796800000000L
            ),
            SkillManifest(
                id = "skill_mock_interview",
                name = "10 分钟轻量面试拷打",
                description = "围绕经历库做事实追问与错题沉淀，不打分",
                version = SemVer("1.0.0"),
                source = SkillSource.COMMUNITY,
                enabled = true,
                tags = setOf("面试", "复盘"),
                updatedAtEpochMs = 1796800000000L
            )
        )
    )

    override fun observeConnectors(): Flow<List<ConnectorConfig>> = connectors.asStateFlow()

    override suspend fun setConnectorEnabled(connectorId: String, enabled: Boolean): Result<ConnectorConfig> {
        connectors.value = connectors.value.map { if (it.id == connectorId) it.copy(enabled = enabled) else it }
        return Result.success(connectors.value.first { it.id == connectorId })
    }

    override suspend fun submitOAuthCallback(connectorId: String, authCode: String, state: String): Result<ConnectorConfig> =
        setConnectorEnabled(connectorId, true)

    override suspend fun addCustomRemoteMcp(name: String, endpoint: HttpsUrl): Result<ConnectorConfig> {
        RemoteMcpValidator.validate(endpoint).onFailure { return Result.failure(it) }
        val created = ConnectorConfig(
            id = "custom_${connectors.value.size + 1}",
            name = name,
            target = ConnectorTarget.CloudCustomRemote(endpoint, AuthState.NOT_REQUIRED),
            readOnly = true,
            enabled = true
        )
        connectors.value = connectors.value + created
        return Result.success(created)
    }

    override suspend fun submitDecision(decision: ToolApprovalDecision): Result<Unit> = Result.success(Unit)

    override fun observeSkills(): Flow<List<SkillManifest>> = skills.asStateFlow()

    override suspend fun getSkillDocument(skillId: String): Result<SkillDocument> {
        val manifest = skills.value.firstOrNull { it.id == skillId }
            ?: return Result.failure(NoSuchElementException("Skill not found: $skillId"))
        return Result.success(
            SkillDocument(
                manifest = manifest,
                markdownBody = "# ${manifest.name}\n\n1. 先定位核心问题与业务背景\n2. 突出个人独立负责模块与可验证结果",
                estimatedTokens = 120
            )
        )
    }

    override suspend fun setSkillEnabled(skillId: String, enabled: Boolean): Result<SkillManifest> {
        skills.value = skills.value.map { if (it.id == skillId) it.copy(enabled = enabled) else it }
        return Result.success(skills.value.first { it.id == skillId })
    }

    override suspend fun installDeclarativeSkill(document: SkillDocument): Result<SkillManifest> {
        DeclarativeSkillGuard.validate(document.markdownBody).onFailure { return Result.failure(it) }
        skills.value = skills.value + document.manifest
        return Result.success(document.manifest)
    }

    override suspend fun approveProposal(proposalId: String, token: ApprovalToken): Result<SkillManifest> =
        Result.success(skills.value.first())

    override suspend fun rejectProposal(proposalId: String, reason: String): Result<Unit> = Result.success(Unit)

    override suspend fun rollback(skillId: String, targetVersion: SemVer, token: ApprovalToken): Result<SkillManifest> {
        skills.value = skills.value.map { if (it.id == skillId) it.copy(version = targetVersion) else it }
        return Result.success(skills.value.first { it.id == skillId })
    }
}
