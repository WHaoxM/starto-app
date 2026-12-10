package com.starto.domain.community

import com.starto.domain.identity.UserId
import com.starto.protocol.card.ArtifactRef
import com.starto.protocol.card.RichCard
import com.starto.protocol.common.HttpsUrl
import kotlinx.coroutines.flow.Flow

enum class VerificationStatus { NOT_APPLIED, UNDER_REVIEW, VERIFIED, REJECTED }

data class CreatorApplication(
    val applicationId: String,
    val applicantUserId: UserId,
    val expertiseTags: Set<String>,
    val proofSummary: String,
    val status: VerificationStatus
)

data class CreatorProfile(
    val userId: UserId,
    val displayName: String,
    val verifiedBadge: String? = null,
    val expertiseTags: Set<String>,
    val bio: String
)

enum class PaymentChannel { APPLE_IAP, WECHAT_PAY_SDK, ALIPAY_SDK }

sealed interface Pricing {
    data object Free : Pricing
    data class Paid(
        val priceCents: Int,
        val channel: PaymentChannel
    ) : Pricing {
        init { require(priceCents > 0) { "Paid priceCents must be positive" } }
    }
}

sealed interface ListingPayload {
    data class DistilledNote(
        val card: RichCard,
        val artifactRef: ArtifactRef? = null
    ) : ListingPayload

    data class DeclarativeSkill(
        val skillId: String,
        val previewCard: RichCard,
        val cloudHostedOnly: Boolean = true
    ) : ListingPayload

    data class HumanService(
        val serviceType: String,
        val deliverySpec: String
    ) : ListingPayload
}

data class CommunityListing(
    val listingId: String,
    val creator: CreatorProfile,
    val title: String,
    val subtitle: String = "",
    val tags: Set<String>,
    val payload: ListingPayload,
    val pricing: Pricing,
    val cover: com.starto.protocol.card.MediaRef? = null,
    val featured: Boolean = false,
    val publishedAtEpochMs: Long
)

data class HandoffBrief(
    val briefId: String,
    val summaryMarkdown: String,
    val confirmedByUser: Boolean = false
)

enum class EscrowPhase {
    PENDING_PAY, HANDOFF_SENT, IN_PROGRESS, DELIVERED, COMPLETED, REFUNDED
}

data class FulfillmentMessage(
    val messageId: String,
    val senderUserId: UserId,
    val text: String,
    val attachmentUrls: List<HttpsUrl> = emptyList(),
    val sentAtEpochMs: Long
)

sealed interface FulfillmentState {
    data class InstantUnlocked(val unlockedAtEpochMs: Long) : FulfillmentState

    data class HumanEscrow(
        val phase: EscrowPhase,
        val handoff: HandoffBrief,
        val messages: List<FulfillmentMessage> = emptyList(),
        val distilledProposalId: String? = null
    ) : FulfillmentState
}

data class CommunityOrder(
    val orderId: String,
    val buyerUserId: UserId,
    val listingId: String,
    val state: FulfillmentState,
    val createdAtEpochMs: Long
)

interface CommunityCatalogPort {
    fun observeListings(tag: String? = null): Flow<List<CommunityListing>>
}

interface CreatorStudioPort {
    suspend fun submitApplication(expertiseTags: Set<String>, proofSummary: String): Result<CreatorApplication>
    suspend fun publishListing(listing: CommunityListing): Result<CommunityListing>
}

interface InAppFulfillmentPort {
    suspend fun generateHandoffBrief(listingId: String): Result<HandoffBrief>
    suspend fun createOrder(listingId: String, confirmedBriefId: String?): Result<CommunityOrder>
    suspend fun confirmAcceptance(orderId: String): Result<CommunityOrder>
}
