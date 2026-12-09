package com.starto.protocol.skill

import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.common.SemVer
import kotlinx.coroutines.flow.Flow

enum class SkillSource { SYSTEM_BUILTIN, COMMUNITY, USER_CUSTOM }

data class SkillManifest(
    val id: String,
    val name: String,
    val description: String,
    val version: SemVer,
    val source: SkillSource,
    val enabled: Boolean = true,
    val tags: Set<String> = emptySet(),
    val updatedAtEpochMs: Long
)

data class SkillDocument(
    val manifest: SkillManifest,
    val markdownBody: String,
    val references: Map<String, String> = emptyMap(),
    val estimatedTokens: Int
)

data class EvalComparison(
    val scoreBefore: Double,
    val scoreAfter: Double,
    val sampleCount: Int
)

data class SkillEvolutionProposal(
    val proposalId: String,
    val skillId: String,
    val baseVersion: SemVer,
    val targetVersion: SemVer,
    val rationale: String,
    val eval: EvalComparison? = null,
    val patchDiff: String,
    val createdAtEpochMs: Long
)

interface SkillCatalogPort {
    fun observeSkills(): Flow<List<SkillManifest>>
    suspend fun getSkillDocument(skillId: String): Result<SkillDocument>
    suspend fun setSkillEnabled(skillId: String, enabled: Boolean): Result<SkillManifest>
    suspend fun installDeclarativeSkill(document: SkillDocument): Result<SkillManifest>
}

interface SkillEvolutionPort {
    suspend fun approveProposal(proposalId: String, token: ApprovalToken): Result<SkillManifest>
    suspend fun rejectProposal(proposalId: String, reason: String): Result<Unit>
    suspend fun rollback(skillId: String, targetVersion: SemVer, token: ApprovalToken): Result<SkillManifest>
}

object DeclarativeSkillGuard {
    private val FORBIDDEN_PATTERNS = listOf("```bash", "```sh", "```python", "scripts/", "curl ", "wget ")

    fun validate(markdownBody: String, maxEstimatedTokens: Int = 4000, estimatedTokens: Int = markdownBody.length / 2): Result<Unit> {
        if (markdownBody.isBlank()) {
            return Result.failure(IllegalArgumentException("SKILL.md body must not be blank"))
        }
        if (estimatedTokens > maxEstimatedTokens) {
            return Result.failure(IllegalArgumentException("SKILL.md exceeds token ceiling: $estimatedTokens > $maxEstimatedTokens"))
        }
        val lower = markdownBody.lowercase()
        val hit = FORBIDDEN_PATTERNS.firstOrNull { lower.contains(it) }
        if (hit != null) {
            return Result.failure(IllegalArgumentException("Executable script pattern forbidden in declarative Skill: $hit"))
        }
        return Result.success(Unit)
    }
}
