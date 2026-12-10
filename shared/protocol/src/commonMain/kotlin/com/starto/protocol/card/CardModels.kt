package com.starto.protocol.card

import com.starto.protocol.common.HttpsUrl

enum class CalloutTone { INFO, WARN, HIGHLIGHT }
enum class ActionStyle { PRIMARY, SECONDARY }

sealed interface MediaRef {
    data class Bundled(val key: String) : MediaRef
    data class Remote(val url: HttpsUrl) : MediaRef
}

sealed interface ActionIntent {
    data class AskAgent(val prompt: String) : ActionIntent
    data class Navigate(val routeKey: String) : ActionIntent
    data class ReviewProposal(val proposalId: String) : ActionIntent
    data class OpenUrl(val url: HttpsUrl) : ActionIntent
}

data class CardAction(
    val label: String,
    val style: ActionStyle,
    val intent: ActionIntent
)

data class ActionEntry(
    val id: String,
    val group: String,
    val iconKey: String,
    val title: String,
    val subtitle: String? = null,
    val intent: ActionIntent
)

sealed interface TextSpan {
    data class Plain(val text: String) : TextSpan
    data class Highlight(val text: String, val intent: ActionIntent) : TextSpan
}

data class MetricItem(val label: String, val value: String)
data class StepItem(val index: Int, val text: String, val note: String? = null, val highlighted: Boolean = false)
data class LayerItem(val title: String, val subtitle: String, val statusBadge: String? = null, val active: Boolean = false)
data class ProgressItem(val label: String, val progress: Float) {
    init { require(progress in 0f..1f) { "Progress must be in 0..1: $progress" } }
}
data class ComparisonRow(val left: String, val right: String)

sealed interface RichBlock {
    data class Paragraph(val text: String) : RichBlock
    data class RichText(val spans: List<TextSpan>) : RichBlock
    data class EmbeddedCard(val card: RichCard, val iconKey: String? = null) : RichBlock
    data class MetricRow(val items: List<MetricItem>, val footnote: String? = null) : RichBlock
    data class StepList(val steps: List<StepItem>) : RichBlock
    data class LayerStack(val layers: List<LayerItem>) : RichBlock
    data class ProgressList(val items: List<ProgressItem>) : RichBlock
    data class ComparisonTable(val rows: List<ComparisonRow>) : RichBlock
    data class Quote(val text: String, val citation: String? = null) : RichBlock
    data class Callout(val text: String, val tone: CalloutTone = CalloutTone.INFO) : RichBlock
    data class TagGroup(val tags: List<String>) : RichBlock
    data class LinkPreview(
        val url: HttpsUrl,
        val title: String,
        val domain: String,
        val badge: String? = null,
        val cover: MediaRef? = null,
        val coverImageUrl: HttpsUrl? = null
    ) : RichBlock
    data class Unknown(val fallbackText: String) : RichBlock
}

data class RichCard(
    val badge: String? = null,
    val statusBadge: String? = null,
    val title: String,
    val blocks: List<RichBlock>,
    val actions: List<CardAction> = emptyList()
)

data class ArtifactRef(
    val artifactId: String,
    val title: String,
    val summary: String,
    val bodyMarkdown: String = "",
    val artifactType: String,
    val readMinutes: Int? = null
)
