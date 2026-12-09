package com.starto.android.surface.community

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.starto.android.designsystem.component.StartoPillButton
import com.starto.android.designsystem.component.StartoVeilCard
import com.starto.android.designsystem.component.blocks.RichCardView
import com.starto.android.designsystem.token.LocalStartoColors
import com.starto.android.designsystem.token.StartoRadius
import com.starto.domain.community.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
    communityCatalogPort: CommunityCatalogPort,
    inAppFulfillmentPort: InAppFulfillmentPort
) {
    val listings by communityCatalogPort.observeListings().collectAsState(initial = emptyList())
    val colors = LocalStartoColors.current
    val scope = rememberCoroutineScope()

    var selectedFilter by remember { mutableStateOf("全部") }
    var handoffListing by remember { mutableStateOf<CommunityListing?>(null) }
    var generatedBrief by remember { mutableStateOf<HandoffBrief?>(null) }
    var orderConfirmation by remember { mutableStateOf<String?>(null) }

    val filtered = remember(listings, selectedFilter) {
        when (selectedFilter) {
            "蒸馏经验" -> listings.filter { it.payload is ListingPayload.DistilledNote }
            "SkillPay" -> listings.filter { it.payload is ListingPayload.DeclarativeSkill }
            "真人学长" -> listings.filter { it.payload is ListingPayload.HumanService }
            else -> listings
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("全部", "蒸馏经验", "SkillPay", "真人学长").forEach { tab ->
                    val on = tab == selectedFilter
                    Text(
                        text = tab,
                        color = if (on) colors.paper else colors.inkSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(StartoRadius.Pill))
                            .background(if (on) colors.ink else colors.paperSecondary)
                            .clickable { selectedFilter = tab }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        orderConfirmation?.let { msg ->
            item {
                StartoVeilCard {
                    Text(msg, color = colors.sage, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        items(filtered, key = { it.listingId }) { item ->
            StartoVeilCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(item.creator.displayName, color = colors.cobalt, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        item.creator.verifiedBadge?.let {
                            Text(it, color = colors.sage, fontSize = 11.5.sp)
                        }
                    }
                    val priceLabel = when (val p = item.pricing) {
                        Pricing.Free -> "免费共享"
                        is Pricing.Paid -> "¥${p.priceCents / 100.0}"
                    }
                    Text(priceLabel, color = colors.amber, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(item.title, color = colors.ink, fontSize = 17.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
                Spacer(modifier = Modifier.height(8.dp))

                when (val payload = item.payload) {
                    is ListingPayload.DistilledNote -> {
                        RichCardView(card = payload.card, onActionClick = {})
                    }
                    is ListingPayload.DeclarativeSkill -> {
                        Text(
                            text = if (payload.cloudHostedOnly) "声明式 Skill · 站内解锁后云端托管生效（防搬运）" else "声明式 Skill",
                            color = colors.inkSecondary,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        StartoPillButton(
                            label = "站内解锁并启用 Skill",
                            primary = true,
                            onClick = {
                                scope.launch {
                                    val ord = inAppFulfillmentPort.createOrder(item.listingId, null).getOrNull()
                                    if (ord != null) orderConfirmation = "已站内解锁「${item.title}」，云端 Agent 现已生效。"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is ListingPayload.HumanService -> {
                        Text(payload.deliverySpec, color = colors.inkSecondary, fontSize = 13.5.sp, lineHeight = 20.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        StartoPillButton(
                            label = "生成脱敏交接简述并预约",
                            primary = true,
                            onClick = {
                                handoffListing = item
                                scope.launch {
                                    generatedBrief = inAppFulfillmentPort.generateHandoffBrief(item.listingId).getOrNull()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (handoffListing != null && generatedBrief != null) {
        val target = handoffListing!!
        val brief = generatedBrief!!
        ModalBottomSheet(
            onDismissRequest = { handoffListing = null },
            containerColor = colors.paper
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 10.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("确认脱敏交接简述", color = colors.ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Serif)
                Text("以下内容将通过站内担保订单发给 ${target.creator.displayName}，已自动隐藏手机号与学校：", color = colors.inkSecondary, fontSize = 13.sp)
                StartoVeilCard {
                    Text(brief.summaryMarkdown, color = colors.ink, fontSize = 14.sp, lineHeight = 22.sp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StartoPillButton(label = "取消", primary = false, onClick = { handoffListing = null }, modifier = Modifier.weight(1f))
                    StartoPillButton(
                        label = "确认并站内担保下单",
                        primary = true,
                        onClick = {
                            scope.launch {
                                inAppFulfillmentPort.createOrder(target.listingId, brief.briefId)
                                orderConfirmation = "站内担保订单已创建（${target.creator.displayName}），点评完成后可一键沉淀回成长档案。"
                                handoffListing = null
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
