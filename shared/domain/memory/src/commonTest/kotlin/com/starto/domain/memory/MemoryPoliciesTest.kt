package com.starto.domain.memory

import com.starto.domain.identity.PrivacyGovernance
import com.starto.protocol.common.WikiPath
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MemoryPoliciesTest {

    @Test
    fun mentorRedactionPolicyStripsPhoneAndSchool() {
        val raw = "我是某某理工学院 · 软件工程的大三学生，手机号 13812340021，做过后端项目。"
        val redacted = MentorRedactionPolicy.redactForHandoff(
            rawSummary = raw,
            privacy = PrivacyGovernance(mentorHandoffStripPhoneAndSchool = true),
            schoolName = "某某理工学院 · 软件工程"
        )
        assertFalse(redacted.contains("13812340021"))
        assertFalse(redacted.contains("某某理工学院"))
        assertTrue(redacted.contains("[已脱敏手机号]"))
        assertTrue(redacted.contains("[已脱敏院校]"))
    }

    @Test
    fun resumeReconcilePolicyBuildsDiffMutation() {
        val ws = ResumeWorkspace(
            masterPath = WikiPath("/wiki/resume/master.md"),
            masterContent = "# Master",
            masterUpdatedAtEpochMs = 1L,
            branches = listOf(
                ResumeBranch(
                    branchId = "rv1",
                    path = WikiPath("/wiki/resume/branches/rv1.md"),
                    targetCompanyAndRole = "AI Team",
                    status = ApplicationStatus.READY_TO_APPLY,
                    diffs = listOf(ResumeDiffHunk("h1", "强化量化", "召回率 62%→84%"))
                )
            )
        )
        val mutations = ResumeReconcilePolicy.buildSyncMutations(ws, "rv1", "h1").getOrThrow()
        assertTrue(mutations.size == 1)
    }
}
