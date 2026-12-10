package com.starto.domain.signal

import com.starto.domain.identity.DailyTime
import com.starto.protocol.card.RichCard
import com.starto.protocol.common.HttpsUrl
import kotlinx.coroutines.flow.Flow

enum class SignalTrack { CAMPUS, WEB, CUSTOM }

enum class TrustLevel {
    AUTHORITATIVE,
    VERIFIED,
    HUMAN_COOP,
    LONG_TAIL,
    UNVERIFIED_CUSTOM
}

data class WatchRoutine(
    val id: String,
    val title: String,
    val cadenceLabel: String,
    val scheduleTime: DailyTime = DailyTime("08:00"),
    val prompt: String = "",
    val suggestedTags: List<String> = emptyList(),
    val enabled: Boolean,
    val lastRunSummary: String? = null
)

data class SignalSourceRef(
    val label: String,
    val url: HttpsUrl? = null
)

data class SignalBrief(
    val id: String,
    val track: SignalTrack,
    val trustLevel: TrustLevel,
    val card: RichCard,
    val source: SignalSourceRef,
    val fetchedAtEpochMs: Long
)

data class SignalFeedSnapshot(
    val primaryTrack: SignalTrack,
    val digests: Map<SignalTrack, RichCard> = emptyMap(),
    val items: List<SignalBrief>,
    val updatedAtEpochMs: Long,
    val statusNote: String? = null
)

enum class SignalFeedbackReason { ADJUST, IRRELEVANT, INACCURATE, NOT_INTERESTED }

data class SignalFeedback(
    val signalId: String,
    val reason: SignalFeedbackReason,
    val submittedAtEpochMs: Long
)

interface SignalFeedPort {
    fun observeFeed(): Flow<SignalFeedSnapshot>
    suspend fun refresh(): Result<SignalFeedSnapshot>
    suspend fun submitFeedback(feedback: SignalFeedback): Result<Unit>
}

interface WatchRoutinePort {
    fun observeRoutines(): Flow<List<WatchRoutine>>
    suspend fun setRoutineEnabled(routineId: String, enabled: Boolean): Result<WatchRoutine>
    suspend fun updateRoutine(routineId: String, prompt: String, scheduleTime: DailyTime, enabled: Boolean): Result<WatchRoutine>
    suspend fun triggerNow(routineId: String): Result<Unit>
}

interface ClueIntakePort {
    suspend fun submitCampusClue(rawText: String): Result<Unit>
}
