package com.starto.domain.memory

import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.common.WikiPath
import com.starto.protocol.knowledge.KnowledgeProposal
import com.starto.protocol.knowledge.KnowledgeRevision
import kotlinx.coroutines.flow.Flow

sealed interface Provenance {
    data class FromResume(val resumeVersion: String, val confirmedByUser: Boolean) : Provenance
    data class FromConversation(val sessionId: String, val timestampEpochMs: Long) : Provenance
    data class FromCollection(val rawPaths: Set<WikiPath>) : Provenance
    data class FromMockInterview(val sessionId: String, val timestampEpochMs: Long) : Provenance
    data class FromVoiceNote(val rawAudioPath: WikiPath) : Provenance
    data object ManualEdit : Provenance
}

data class ArchiveFolder(
    val path: WikiPath,
    val title: String,
    val subtitle: String = "",
    val semanticTag: String? = null,
    val createdByAgent: Boolean = false,
    val itemCount: Int = 0
)

data class UserUnderstanding(
    val path: WikiPath,
    val content: String,
    val updatedAtEpochMs: Long,
    val previousRevisionId: String? = null
)

enum class ApplicationStatus { DRAFTING, READY_TO_APPLY, APPLIED, INTERVIEWING, ARCHIVED }

data class ResumeDiffHunk(
    val id: String,
    val title: String,
    val summary: String
)

data class ResumeBranch(
    val branchId: String,
    val path: WikiPath,
    val targetCompanyAndRole: String,
    val status: ApplicationStatus,
    val diffs: List<ResumeDiffHunk>
)

data class ResumeWorkspace(
    val masterPath: WikiPath,
    val masterContent: String,
    val masterUpdatedAtEpochMs: Long,
    val branches: List<ResumeBranch>
)

interface ArchiveWorkspacePort {
    fun observeFolders(): Flow<List<ArchiveFolder>>
    fun observeFolderItems(folderPath: WikiPath): Flow<List<MemoryItem>>
    fun observeUserUnderstanding(): Flow<UserUnderstanding>
    suspend fun updateUserUnderstanding(newContent: String, token: ApprovalToken): Result<KnowledgeRevision>
    suspend fun rollbackUserUnderstanding(): Result<UserUnderstanding>
    suspend fun createFolder(path: WikiPath, title: String, token: ApprovalToken): Result<ArchiveFolder>
}

interface ResumeBranchPort {
    fun observeResumeWorkspace(): Flow<ResumeWorkspace>
    suspend fun updateMasterResume(newContent: String, token: ApprovalToken): Result<KnowledgeRevision>
    suspend fun syncBranchHunkToMaster(branchId: String, hunkId: String, token: ApprovalToken): Result<KnowledgeRevision>
}

interface MemoryIngestionPort {
    suspend fun ingestSharedText(text: String, sourceLabel: String): Result<KnowledgeProposal>
    suspend fun ingestRawDocument(fileName: String, localUri: String): Result<KnowledgeProposal>
}
