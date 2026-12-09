package com.starto.domain.memory

import com.starto.domain.identity.PrivacyGovernance
import com.starto.protocol.common.WikiPath
import com.starto.protocol.knowledge.TreeMutation

data class MemoryItem(
    val id: String,
    val folderPath: WikiPath,
    val path: WikiPath,
    val title: String,
    val preview: String,
    val provenance: Provenance,
    val statusTag: String? = null,
    val updatedAtEpochMs: Long
)

object MentorRedactionPolicy {
    private val PHONE_REGEX = Regex("""(?<!\d)1[3-9]\d{9}(?!\d)""")
    private val MASKED_PHONE_REGEX = Regex("""(?:\+86\s*)?1[3-9]\d[\d*]{4}\d{4}""")

    fun redactForHandoff(
        rawSummary: String,
        privacy: PrivacyGovernance,
        schoolName: String? = null
    ): String {
        if (!privacy.mentorHandoffStripPhoneAndSchool) return rawSummary
        var result = PHONE_REGEX.replace(rawSummary, "[已脱敏手机号]")
        result = MASKED_PHONE_REGEX.replace(result, "[已脱敏手机号]")
        if (!schoolName.isNullOrBlank()) {
            val baseSchool = schoolName.substringBefore("·").trim()
            if (baseSchool.isNotBlank()) {
                result = result.replace(baseSchool, "[已脱敏院校]")
            }
            result = result.replace(schoolName, "[已脱敏院校]")
        }
        return result
    }
}

object ResumeReconcilePolicy {
    fun buildSyncMutations(
        workspace: ResumeWorkspace,
        branchId: String,
        hunkId: String
    ): Result<List<TreeMutation>> {
        val branch = workspace.branches.firstOrNull { it.branchId == branchId }
            ?: return Result.failure(NoSuchElementException("Branch not found: $branchId"))
        val hunk = branch.diffs.firstOrNull { it.id == hunkId }
            ?: return Result.failure(NoSuchElementException("Diff hunk not found: $hunkId"))
        val diff = "+ - ${hunk.title}：${hunk.summary}"
        return Result.success(listOf(TreeMutation.UpdateDocDiff(workspace.masterPath, diff)))
    }
}
