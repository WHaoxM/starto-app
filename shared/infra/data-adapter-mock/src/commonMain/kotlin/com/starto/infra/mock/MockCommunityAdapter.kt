package com.starto.infra.mock

import com.starto.domain.community.*
import com.starto.domain.identity.UserId
import com.starto.protocol.card.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class MockCommunityAdapter : CommunityCatalogPort, CreatorStudioPort, InAppFulfillmentPort {
    private val mentorLin = CreatorProfile(
        userId = UserId("u_mentor_lin"),
        displayName = "林学长 · 字节后端",
        verifiedBadge = "已核实 · 在职后端",
        expertiseTags = setOf("后端开发", "AI Agent", "秋招简历"),
        bio = "2 年一线大厂后端经验，擅长帮大二大三把课设打磨成可投实习的实战项目。"
    )

    private val listings = MutableStateFlow(
        listOf(
            // 1. 免费社区蒸馏经验
            CommunityListing(
                listingId = "lst_exp_01",
                creator = mentorLin,
                title = "双非大二如何用 1 个真实小项目拿到暑期后端实习",
                tags = setOf("校内破冰", "后端开发"),
                payload = ListingPayload.DistilledNote(
                    card = RichCard(
                        badge = "蒸馏经验",
                        title = "3 步把课设改造成可投实习的项目",
                        blocks = listOf(
                            RichBlock.StepList(
                                listOf(
                                    StepItem(1, "先部署一个公网可访问的 Demo"),
                                    StepItem(2, "补齐 50 条自建评测集与压测数据", highlighted = true),
                                    StepItem(3, "把「做了什么」改成「解决了什么问题」")
                                )
                            )
                        )
                    )
                ),
                pricing = Pricing.Free,
                publishedAtEpochMs = 1796800000000L
            ),
            // 2. 创作者付费声明式 Skill（SkillPay 云端托管防搬运）
            CommunityListing(
                listingId = "lst_skill_01",
                creator = mentorLin,
                title = "大厂后端二面系统设计追问 Skill",
                tags = setOf("面试", "SkillPay"),
                payload = ListingPayload.DeclarativeSkill(
                    skillId = "skill_backend_sysdesign",
                    previewCard = RichCard(
                        badge = "SkillPay · 云端托管",
                        title = "覆盖缓存击穿、消息幂等与分库分表 18 套追问剧本",
                        blocks = listOf(RichBlock.TagGroup(listOf("Redis", "Kafka", "MySQL", "分布式锁")))
                    ),
                    cloudHostedOnly = true
                ),
                pricing = Pricing.Paid(priceCents = 1990, channel = PaymentChannel.APPLE_IAP),
                publishedAtEpochMs = 1796800000000L
            ),
            // 3. 站内担保真人 1v1 服务（7~14 天实战项目包 — 同时投影到设置页推荐横幅）
            CommunityListing(
                listingId = "lst_srv_01",
                creator = mentorLin,
                title = "7~14 天实战项目包，\n配一位真人学长",
                subtitle = "可选 · 单独购买 · 不含在订阅内",
                tags = setOf("实战项目", "真人学长"),
                payload = ListingPayload.HumanService(
                    serviceType = "sprint_project",
                    deliverySpec = "1 个 7~14 天可跑通的小型真实课题 + 同方向学长 2 次异步点评（交接简述脱敏不含手机号与学校）"
                ),
                pricing = Pricing.Paid(priceCents = 29900, channel = PaymentChannel.WECHAT_PAY_SDK),
                cover = MediaRef.Bundled("mentor_banner"),
                featured = true,
                publishedAtEpochMs = 1796800000000L
            )
        )
    )

    override fun observeListings(tag: String?): Flow<List<CommunityListing>> =
        listings.map { list -> if (tag == null) list else list.filter { tag in it.tags } }

    override suspend fun submitApplication(expertiseTags: Set<String>, proofSummary: String): Result<CreatorApplication> =
        Result.success(
            CreatorApplication("app_01", UserId("u_demo_01"), expertiseTags, proofSummary, VerificationStatus.UNDER_REVIEW)
        )

    override suspend fun publishListing(listing: CommunityListing): Result<CommunityListing> {
        listings.value = listings.value + listing
        return Result.success(listing)
    }

    override suspend fun generateHandoffBrief(listingId: String): Result<HandoffBrief> =
        Result.success(
            HandoffBrief(
                briefId = "brief_$listingId",
                summaryMarkdown = "目标方向：后端开发 / AI Agent；已有项目：代码仓库问答 Agent（Top-5 召回 84%）；已自动隐藏手机号与学校信息。",
                confirmedByUser = false
            )
        )

    override suspend fun createOrder(listingId: String, confirmedBriefId: String?): Result<CommunityOrder> {
        val listing = listings.value.firstOrNull { it.listingId == listingId }
            ?: return Result.failure(NoSuchElementException("Listing not found: $listingId"))
        val state: FulfillmentState = when (listing.payload) {
            is ListingPayload.HumanService -> FulfillmentState.HumanEscrow(
                phase = EscrowPhase.HANDOFF_SENT,
                handoff = HandoffBrief(confirmedBriefId ?: "brief_default", "已脱敏交接简述", confirmedByUser = true)
            )
            else -> FulfillmentState.InstantUnlocked(1796800000000L)
        }
        return Result.success(CommunityOrder("ord_$listingId", UserId("u_demo_01"), listingId, state, 1796800000000L))
    }

    override suspend fun confirmAcceptance(orderId: String): Result<CommunityOrder> =
        Result.success(
            CommunityOrder(
                orderId = orderId,
                buyerUserId = UserId("u_demo_01"),
                listingId = "lst_srv_01",
                state = FulfillmentState.HumanEscrow(
                    phase = EscrowPhase.COMPLETED,
                    handoff = HandoffBrief("brief_lst_srv_01", "已脱敏交接简述", confirmedByUser = true),
                    distilledProposalId = "prop_mentor_feedback_01"
                ),
                createdAtEpochMs = 1796800000000L
            )
        )
}
