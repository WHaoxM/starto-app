package com.starto.protocol

import com.starto.protocol.common.HttpsUrl
import com.starto.protocol.common.KnowledgeZone
import com.starto.protocol.common.SemVer
import com.starto.protocol.common.WikiPath
import com.starto.protocol.knowledge.TreeMutation
import com.starto.protocol.mcp.RemoteMcpValidator
import com.starto.protocol.skill.DeclarativeSkillGuard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProtocolGuardrailsTest {

    @Test
    fun wikiPathEnforcesZonesAndBlocksTraversal() {
        val raw = WikiPath("/raw/resume.pdf")
        assertEquals(KnowledgeZone.RAW, raw.zone)
        assertFalse(raw.isWritable)

        val wiki = WikiPath("/wiki/resume/master.md")
        assertEquals(KnowledgeZone.WIKI, wiki.zone)
        assertTrue(wiki.isWritable)

        assertFailsWith<IllegalArgumentException> { WikiPath("/etc/passwd") }
        assertFailsWith<IllegalArgumentException> { WikiPath("/wiki/../raw/resume.pdf") }
    }

    @Test
    fun treeMutationForbidsWritingToRawZone() {
        val rawPath = WikiPath("/raw/original.pdf")
        assertFailsWith<IllegalArgumentException> {
            TreeMutation.CreateDoc(rawPath, "hack")
        }
        val wikiPath = WikiPath("/wiki/experiences/2026/intern.md")
        val mutation = TreeMutation.CreateDoc(wikiPath, "# Intern")
        assertEquals(wikiPath, mutation.path)
    }

    @Test
    fun remoteMcpValidatorBlocksLocalhostAndPrivateIps() {
        assertTrue(RemoteMcpValidator.validate(HttpsUrl("https://mcp.startoai.top/v1")).isSuccess)
        assertTrue(RemoteMcpValidator.validate(HttpsUrl("https://localhost:8443")).isFailure)
        assertTrue(RemoteMcpValidator.validate(HttpsUrl("https://192.168.1.10/mcp")).isFailure)
        assertFailsWith<IllegalArgumentException> { HttpsUrl("http://insecure.example.com") }
    }

    @Test
    fun declarativeSkillGuardBlocksExecutableScripts() {
        assertTrue(DeclarativeSkillGuard.validate("# STAR Resume Guide\nWrite impact first.").isSuccess)
        assertTrue(DeclarativeSkillGuard.validate("Run ```bash\nrm -rf /\n```").isFailure)
        assertTrue(DeclarativeSkillGuard.validate("See scripts/run.py for details").isFailure)
    }

    @Test
    fun semVerRejectsMalformedVersion() {
        assertEquals("1.2.3", SemVer("1.2.3").value)
        assertFailsWith<IllegalArgumentException> { SemVer("v1.2") }
    }
}
