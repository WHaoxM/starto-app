package com.starto.domain.signal

import com.starto.domain.identity.UserFocus
import com.starto.protocol.card.RichCard
import kotlin.test.Test
import kotlin.test.assertEquals

class SignalPoliciesTest {

    @Test
    fun trackPriorityPolicySortsCampusFirstInSchoolStage() {
        val webBrief = SignalBrief("w1", SignalTrack.WEB, TrustLevel.AUTHORITATIVE, RichCard(title = "Web", blocks = emptyList()), SignalSourceRef("Web"), 200L)
        val campusBrief = SignalBrief("c1", SignalTrack.CAMPUS, TrustLevel.AUTHORITATIVE, RichCard(title = "Campus", blocks = emptyList()), SignalSourceRef("Campus"), 100L)

        val schoolSorted = TrackPriorityPolicy.sortBriefs(listOf(webBrief, campusBrief), UserFocus("school", "校内破冰"))
        assertEquals("c1", schoolSorted.first().id)

        val marketSorted = TrackPriorityPolicy.sortBriefs(listOf(campusBrief, webBrief), UserFocus("market", "求职冲刺"))
        assertEquals("w1", marketSorted.first().id)
    }
}
