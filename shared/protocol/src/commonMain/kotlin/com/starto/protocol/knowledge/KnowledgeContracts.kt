package com.starto.protocol.knowledge

import com.starto.protocol.common.ApprovalToken
import com.starto.protocol.common.WikiPath
import kotlinx.coroutines.flow.Flow

data class EvolutionMeta(
    val confidence: Float,
    val freshnessScore: Float,
    val conflictCount: Int = 0
)

sealed interface KnowledgeEntry {
    val path: WikiPath
    val name: String
    val version: Long
    val updatedAtEpochMs: Long

    data class Folder(
        override val path: WikiPath,
        override val name: String,
        override val version: Long,
        override val updatedAtEpochMs: Long,
        val childrenCount: Int
    ) : KnowledgeEntry

    data class Document(
        override val path: WikiPath,
        override val name: String,
        override val version: Long,
        override val updatedAtEpochMs: Long,
        val evolutionMeta: EvolutionMeta? = null
    ) : KnowledgeEntry
}

data class KnowledgeDocument(
    val entry: KnowledgeEntry.Document,
    val markdownBody: String,
    val frontmatter: Map<String, String> = emptyMap(),
    val wikiLinks: Set<WikiPath> = emptySet()
)

sealed interface TreeMutation {
    data class CreateFolder(val path: WikiPath) : TreeMutation {
        init { require(path.isWritable) { "Cannot mutate /raw/ zone: ${path.value}" } }
    }
    data class CreateDoc(val path: WikiPath, val markdownBody: String, val frontmatter: Map<String, String> = emptyMap()) : TreeMutation {
        init { require(path.isWritable) { "Cannot mutate /raw/ zone: ${path.value}" } }
    }
    data class UpdateDocDiff(val path: WikiPath, val unifiedDiff: String) : TreeMutation {
        init { require(path.isWritable) { "Cannot mutate /raw/ zone: ${path.value}" } }
    }
    data class MoveNode(val from: WikiPath, val to: WikiPath) : TreeMutation {
        init { require(from.isWritable && to.isWritable) { "Cannot mutate /raw/ zone" } }
    }
    data class DeleteNode(val path: WikiPath) : TreeMutation {
        init { require(path.isWritable) { "Cannot mutate /raw/ zone: ${path.value}" } }
    }
}

data class KnowledgeProposal(
    val proposalId: String,
    val sourceEventId: String?,
    val summary: String,
    val mutations: List<TreeMutation>,
    val conflictHints: List<String> = emptyList(),
    val createdAtEpochMs: Long
) {
    init {
        require(mutations.isNotEmpty()) { "Proposal must contain at least one mutation" }
    }
}

data class KnowledgeRevision(
    val revisionId: String,
    val summary: String,
    val affectedPaths: Set<WikiPath>,
    val committedAtEpochMs: Long
)

interface KnowledgeTreePort {
    fun observeChildren(parentPath: WikiPath): Flow<List<KnowledgeEntry>>
    suspend fun readDocument(path: WikiPath): Result<KnowledgeDocument>
    suspend fun query(keyword: String, limit: Int = 20): Result<List<KnowledgeEntry.Document>>
}

interface KnowledgeMutationPort {
    suspend fun propose(mutations: List<TreeMutation>, summary: String, sourceEventId: String? = null): Result<KnowledgeProposal>
    suspend fun commit(proposalId: String, token: ApprovalToken): Result<KnowledgeRevision>
    suspend fun reject(proposalId: String): Result<Unit>
    suspend fun rollback(revisionId: String, token: ApprovalToken): Result<KnowledgeRevision>
}
