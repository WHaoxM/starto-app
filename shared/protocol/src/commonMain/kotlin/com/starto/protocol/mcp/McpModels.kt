package com.starto.protocol.mcp

import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.common.HttpsUrl

enum class AuthState { NOT_REQUIRED, UNAUTHORIZED, AUTHORIZED, EXPIRED }
enum class RiskLevel { LOW, MEDIUM, HIGH }

sealed interface ConnectorTarget {
    data class CloudManaged(val providerKey: String, val authState: AuthState) : ConnectorTarget
    data class CloudCustomRemote(val endpoint: HttpsUrl, val authState: AuthState) : ConnectorTarget
    data class OnDeviceNative(val capabilityKey: String, val osPermissionGranted: Boolean) : ConnectorTarget
}

data class ToolDescriptor(
    val name: String,
    val description: String,
    val inputSchemaJson: String,
    val readOnlyHint: Boolean = true
)

data class ConnectorConfig(
    val id: String,
    val name: String,
    val target: ConnectorTarget,
    val readOnly: Boolean = true,
    val enabled: Boolean = false,
    val tools: List<ToolDescriptor> = emptyList()
)

data class ToolApprovalRequest(
    val approvalId: String,
    val sessionId: String,
    val connectorId: String,
    val toolName: String,
    val summary: String,
    val argumentsJson: String,
    val riskLevel: RiskLevel,
    val expiresAtEpochMs: Long
)

sealed interface ToolApprovalDecision {
    val approvalId: String
    data class Approved(override val approvalId: String, val token: ApprovalToken) : ToolApprovalDecision
    data class Denied(override val approvalId: String, val reason: String) : ToolApprovalDecision
}

data class DeviceToolInvocation(
    val invocationId: String,
    val toolName: String,
    val argumentsJson: String,
    val requiresUserConfirm: Boolean
)

sealed interface DeviceToolResult {
    val invocationId: String
    data class Success(override val invocationId: String, val payloadJson: String) : DeviceToolResult
    data class PermissionDenied(override val invocationId: String, val missingPermission: String) : DeviceToolResult
    data class UserRejected(override val invocationId: String) : DeviceToolResult
    data class Failure(override val invocationId: String, val errorCode: String, val message: String) : DeviceToolResult
}
