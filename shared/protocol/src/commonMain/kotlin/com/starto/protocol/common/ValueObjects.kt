package com.starto.protocol.common

import kotlin.jvm.JvmInline

enum class KnowledgeZone { RAW, WIKI }

@JvmInline
value class HttpsUrl(val value: String) {
    init {
        require(value.startsWith("https://") && value.length > "https://".length) {
            "URL must use HTTPS: $value"
        }
    }
}

@JvmInline
value class ApprovalToken(val value: String) {
    init {
        require(value.isNotBlank()) { "ApprovalToken must not be blank" }
    }
}

@JvmInline
value class SemVer(val value: String) {
    init {
        require(SEMVER_REGEX.matches(value)) { "Invalid SemVer: $value" }
    }

    companion object {
        private val SEMVER_REGEX = Regex("""^\d+\.\d+\.\d+$""")
    }
}

@JvmInline
value class WikiPath(val value: String) {
    init {
        require(value.startsWith("/raw/") || value.startsWith("/wiki/")) {
            "WikiPath must start with /raw/ or /wiki/: $value"
        }
        require(!value.contains("..")) { "Path traversal is forbidden: $value" }
    }

    val zone: KnowledgeZone
        get() = if (value.startsWith("/raw/")) KnowledgeZone.RAW else KnowledgeZone.WIKI

    val isWritable: Boolean
        get() = zone == KnowledgeZone.WIKI
}
