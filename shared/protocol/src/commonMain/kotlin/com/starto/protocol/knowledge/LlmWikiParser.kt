package com.starto.protocol.knowledge

import com.starto.protocol.common.WikiPath

data class ParsedMarkdown(
    val frontmatter: Map<String, String>,
    val body: String,
    val wikiLinks: Set<WikiPath>
)

object LlmWikiParser {
    private val WIKILINK_REGEX = Regex("""\[\[([^\]|]+)(?:\|[^\]]+)?]]""")

    fun parse(rawMarkdown: String): ParsedMarkdown {
        val frontmatter = mutableMapOf<String, String>()
        var body = rawMarkdown

        if (rawMarkdown.startsWith("---\n") || rawMarkdown.startsWith("---\r\n")) {
            val lines = rawMarkdown.lines()
            val endIndex = lines.drop(1).indexOfFirst { it.trim() == "---" }
            if (endIndex >= 0) {
                lines.subList(1, endIndex + 1).forEach { line ->
                    val sep = line.indexOf(':')
                    if (sep > 0) {
                        val key = line.substring(0, sep).trim()
                        val value = line.substring(sep + 1).trim().trim('"', '\'')
                        if (key.isNotEmpty()) frontmatter[key] = value
                    }
                }
                body = lines.drop(endIndex + 2).joinToString("\n").trimStart()
            }
        }

        val links = WIKILINK_REGEX.findAll(body)
            .mapNotNull { match ->
                val rawTarget = match.groupValues[1].trim()
                val normalized = when {
                    rawTarget.startsWith("/wiki/") || rawTarget.startsWith("/raw/") -> rawTarget
                    else -> "/wiki/${rawTarget.removePrefix("/")}"
                }
                runCatching { WikiPath(normalized) }.getOrNull()
            }
            .toSet()

        return ParsedMarkdown(frontmatter = frontmatter, body = body, wikiLinks = links)
    }

    fun formatLogEntry(dateIso: String, action: String, title: String): String =
        "## [$dateIso] $action | $title"
}
