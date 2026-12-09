package com.starto.domain.signal

import com.starto.domain.identity.UserFocus

object TrackPriorityPolicy {
    fun primaryTrackFor(focus: UserFocus): SignalTrack =
        if (focus.stageKey == "school") SignalTrack.CAMPUS else SignalTrack.WEB

    fun sortBriefs(briefs: List<SignalBrief>, focus: UserFocus): List<SignalBrief> {
        val primary = primaryTrackFor(focus)
        return briefs.sortedWith(
            compareByDescending<SignalBrief> { it.track == primary }
                .thenByDescending { it.fetchedAtEpochMs }
        )
    }
}
