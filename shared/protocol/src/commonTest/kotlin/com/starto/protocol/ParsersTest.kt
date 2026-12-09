package com.starto.protocol

import com.starto.protocol.common.WikiPath
import com.starto.protocol.knowledge.LlmWikiParser
import com.starto.protocol.skill.SkillMarkdownParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ParsersTest {

    @Test
    fun llmWikiParserExtractsFrontmatterAndWikiLinks() {
        val md = """
            ---
            title: 代码仓库问答 Agent
            source: resume-v1
            ---
            基于 Tree-sitter 切片与混合检索，参考 [[experiences/2026/rag.md]] 和 [[/wiki/mistakes/redis.md|缓存笔记]]。
        """.trimIndent()

        val parsed = LlmWikiParser.parse(md)
        assertEquals("代码仓库问答 Agent", parsed.frontmatter["title"])
        assertEquals("resume-v1", parsed.frontmatter["source"])
        assertTrue(WikiPath("/wiki/experiences/2026/rag.md") in parsed.wikiLinks)
        assertTrue(WikiPath("/wiki/mistakes/redis.md") in parsed.wikiLinks)
        assertEquals("## [2026-12-09] ingest | 简历 v2", LlmWikiParser.formatLogEntry("2026-12-09", "ingest", "简历 v2"))
    }

    @Test
    fun skillMarkdownParserValidatesDeclarativeFrontmatter() {
        val valid = """
            ---
            name: STAR 改写
            description: 将经历改写为结果导向
            version: 1.2.0
            tags: 简历, 秋招
            ---
            先写解决的问题，再写量化结果。
        """.trimIndent()
        val parsed = SkillMarkdownParser.parse(valid).getOrThrow()
        assertEquals("STAR 改写", parsed.name)
        assertEquals("1.2.0", parsed.version.value)
        assertEquals(setOf("简历", "秋招"), parsed.tags)

        val unsafe = """
            ---
            name: Bad Skill
            description: Runs bash
            ---
            ```bash
            rm -rf /
            ```
        """.trimIndent()
        assertTrue(SkillMarkdownParser.parse(unsafe).isFailure)
    }
}
