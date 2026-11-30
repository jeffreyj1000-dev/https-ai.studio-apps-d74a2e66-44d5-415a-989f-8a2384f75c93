package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pilotName: String = "",
    val jetId: String = "",
    val jetCallsign: String = "",
    val mode: String = "ARCADE",
    val score: Long = 0L,
    val stageReached: Long = 1L,
    val endlessWave: Long = 1L,
    val pilotRank: String = "C",
    val maxCombo: Long = 0L,
    val enemiesDestroyed: Long = 0L,
    val medalsCollected: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PilotRunRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val jetId: String = "",
    val jetCallsign: String = "",
    val mode: String = "ARCADE",
    val score: Long = 0L,
    val combatScore: Long = 0L,
    val medalScore: Long = 0L,
    val cancelBonusScore: Long = 0L,
    val clearBonusScore: Long = 0L,
    val stageReached: Long = 1L,
    val endlessWave: Long = 1L,
    val pilotRank: String = "C",
    val maxCombo: Long = 0L,
    val enemiesDestroyed: Long = 0L,
    val medalsCollected: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TrophyLeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pilotName: String = "",
    val favoriteJetId: String = "EAGLE",
    val favoriteJetCallsign: String = "F-15J EAGLE",
    val trophyLevel: Long = 1L,
    val trophyPoints: Long = 0L,
    val unlockedCount: Long = 0L,
    val platinumCount: Long = 0L,
    val goldCount: Long = 0L,
    val silverCount: Long = 0L,
    val bronzeCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
