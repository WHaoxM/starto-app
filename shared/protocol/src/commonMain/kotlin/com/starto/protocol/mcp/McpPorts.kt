package com.starto.protocol.mcp

import com.starto.protocol.common.HttpsUrl
import kotlinx.coroutines.flow.Flow

interface CloudMcpControlPort {
    fun observeConnectors(): Flow<List<ConnectorConfig>>
    suspend fun setConnectorEnabled(connectorId: String, enabled: Boolean): Result<ConnectorConfig>
    suspend fun submitOAuthCallback(connectorId: String, authCode: String, state: String): Result<ConnectorConfig>
    suspend fun addCustomRemoteMcp(name: String, endpoint: HttpsUrl): Result<ConnectorConfig>
}

interface ToolApprovalPort {
    suspend fun submitDecision(decision: ToolApprovalDecision): Result<Unit>
}

interface DeviceToolHandler {
    val capabilityKey: String
    val supportedTools: List<ToolDescriptor>
    suspend fun isPermissionGranted(): Boolean
    suspend fun execute(invocation: DeviceToolInvocation): DeviceToolResult
}

interface DeviceToolBridgePort {
    suspend fun listEnabledDeviceTools(): List<ToolDescriptor>
    suspend fun dispatch(invocation: DeviceToolInvocation): DeviceToolResult
}

object RemoteMcpValidator {
    private val BLOCKED_HOSTS = setOf("localhost", "127.0.0.1", "0.0.0.0", "::1")

    fun validate(url: HttpsUrl): Result<HttpsUrl> {
        val host = url.value.removePrefix("https://").substringBefore("/").substringBefore(":").lowercase()
        if (host.isBlank() || host in BLOCKED_HOSTS || host.startsWith("192.168.") || host.startsWith("10.")) {
            return Result.failure(IllegalArgumentException("Private or loopback host is forbidden: $host"))
        }
        return Result.success(url)
    }
}
