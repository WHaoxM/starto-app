package com.starto.protocol.skill

import com.starto.protocol.common.SemVer
import com.starto.protocol.knowledge.LlmWikiParser

data class ParsedSkillMarkdown(
    val name: String,
    val description: String,
    val version: SemVer,
    val tags: Set<String>,
    val body: String,
    val estimatedTokens: Int
)

object SkillMarkdownParser {
    fun parse(rawSkillMd: String): Result<ParsedSkillMarkdown> {
        val parsed = LlmWikiParser.parse(rawSkillMd)
        val name = parsed.frontmatter["name"]?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalArgumentException("SKILL.md frontmatter missing required 'name'"))
        val description = parsed.frontmatter["description"]?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalArgumentException("SKILL.md frontmatter missing required 'description'"))
        val versionStr = parsed.frontmatter["version"] ?: "1.0.0"
        val version = runCatching { SemVer(versionStr) }.getOrElse { return Result.failure(it) }
        val tags = parsed.frontmatter["tags"]
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()

        val estimatedTokens = (parsed.body.length / 2).coerceAtLeast(1)
        DeclarativeSkillGuard.validate(parsed.body, estimatedTokens = estimatedTokens)
            .onFailure { return Result.failure(it) }

        return Result.success(
            ParsedSkillMarkdown(
                name = name,
                description = description,
                version = version,
                tags = tags,
                body = parsed.body,
                estimatedTokens = estimatedTokens
            )
        )
    }
}
