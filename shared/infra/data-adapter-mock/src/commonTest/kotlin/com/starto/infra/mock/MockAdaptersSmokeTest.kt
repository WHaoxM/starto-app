package com.starto.infra.mock

import com.starto.domain.agent.StreamEvent
import com.starto.domain.identity.UserFocus
import com.starto.domain.signal.SignalFeedback
import com.starto.domain.signal.SignalFeedbackReason
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MockAdaptersSmokeTest {

    @Test
    fun mockAdaptersSupportEndToEndDemoFlow() = runTest {
        val identity = MockIdentityAdapter()
        val memory = MockMemoryAdapter()
        val signal = MockSignalAdapter()
        val agent = MockAgentAdapter()

        // 1. Identity focus switch
        identity.updateFocus(UserFocus("school", "校内破冰", setOf("大创")))
        assertEquals("school", identity.observeSnapshot().first().focus.stageKey)

        // 2. Archive folders, items & master resume
        assertEquals(6, memory.observeFolders().first().size)
        assertTrue(memory.observeResumeWorkspace().first().masterContent.contains("个人主简历"))

        // 3. Signal briefs (3 school + 3 market) & optimistic hide
        assertEquals(6, signal.observeFeed().first().items.size)
        signal.submitFeedback(SignalFeedback("m2", SignalFeedbackReason.NOT_INTERESTED, 1L))
        assertEquals(5, signal.observeFeed().first().items.size)

        // 3b. Quota reset
        val resetQuota = identity.resetMonthlyQuota("req_1").getOrThrow()
        assertEquals(100, resetQuota.remainingPercent)
        assertEquals(1, resetQuota.availableResetCount)

        // 4. WhatsApp-style whole-bubble chat delivery (Loading -> MessageAdded -> Completed)
        val events = agent.sendMessage("main_timeline", "帮我看看这个岗位", emptyList(), "k1").toList()
        assertIs<StreamEvent.Loading>(events[0])
        assertIs<StreamEvent.MessageAdded>(events[1])
        assertIs<StreamEvent.Completed>(events[2])

        // 5. MCP (including 4 built-in on-device MCPs) & declarative Skills
        val mcpSkill = MockMcpAndSkillAdapter()
        assertEquals(7, mcpSkill.observeConnectors().first().size)
        assertEquals(2, mcpSkill.observeSkills().first().size)

        // 6. Community (distilled note + SkillPay + in-app escrow human service)
        val community = MockCommunityAdapter()
        assertEquals(3, community.observeListings().first().size)
        val brief = community.generateHandoffBrief("lst_srv_01").getOrThrow()
        assertTrue(brief.summaryMarkdown.contains("已自动隐藏手机号与学校信息"))
        val order = community.createOrder("lst_srv_01", brief.briefId).getOrThrow()
        assertEquals("ord_lst_srv_01", order.orderId)
    }
}
