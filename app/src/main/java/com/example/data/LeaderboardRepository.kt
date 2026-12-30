package com.example.data

import android.content.Context
import com.example.R
import com.example.game.model.GameMode
import com.example.game.model.HudSnapshot
import com.example.game.model.JetType
import com.example.game.model.TrophySummary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LeaderboardRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pilot must be signed in with Google before accessing Firestore.")
    }

    private fun collectionNameForMode(mode: GameMode): String =
        if (mode == GameMode.ENDLESS) ENDLESS_COLLECTION else ARCADE_COLLECTION

    fun observeLeaderboard(mode: GameMode): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val collectionName = collectionNameForMode(mode)
        emitAll(
            db.collection(collectionName)
                .whereGreaterThanOrEqualTo("score", 0L)
                .whereLessThanOrEqualTo("score", MAX_SCORE)
                .orderBy("score", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, collectionName)
                    }
                    throw error
                }
        )
    }

    fun observeTrophyLeaderboard(): Flow<List<TrophyLeaderboardEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(TROPHY_COLLECTION)
                .whereGreaterThanOrEqualTo("trophyPoints", 0L)
                .whereLessThanOrEqualTo("trophyPoints", MAX_TROPHY_POINTS)
                .orderBy("trophyPoints", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TrophyLeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, TROPHY_COLLECTION)
                    }
                    throw error
                }
        )
    }

    fun observeMyRuns(): Flow<List<PilotRunRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/runs"
        emitAll(
            db.collection("users").document(uid).collection("runs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PilotRunRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Records the finished sortie to personal history (`users/{uid}/runs`) and updates the
     * global leadership board entry (`arcade_leaderboard/{uid}` or `endless_leaderboard/{uid}`)
     * if this score matches or exceeds the pilot's previous record.
     * Returns `Result.success(true)` when a new global personal best was posted.
     */
    suspend fun submitSortieScore(
        snapshot: HudSnapshot,
        pilotDisplayName: String?,
    ): Result<Boolean> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Pilot must be signed in to post scores."))
        val uid = currentUser.uid
        if (uid.isBlank()) {
            return Result.failure(IllegalStateException("Missing authenticated pilot UID."))
        }

        val safePilotName = (pilotDisplayName ?: currentUser.displayName ?: currentUser.email?.substringBefore("@") ?: "ACE PILOT")
            .trim()
            .ifBlank { "ACE PILOT" }
            .take(30)
        val safeJetId = snapshot.jetType.id.trim().ifBlank { "EAGLE" }.take(40)
        val safeJetCallsign = snapshot.jetType.callsign.trim().ifBlank { "F-15 EAGLE" }.take(40)
        val safeMode = snapshot.mode.name
        val safeScore = snapshot.score.toLong().coerceIn(0L, MAX_SCORE)
        val safeCombatScore = snapshot.combatScore.toLong().coerceIn(0L, MAX_SCORE)
        val safeMedalScore = snapshot.medalScore.toLong().coerceIn(0L, MAX_SCORE)
        val safeCancelScore = snapshot.cancelBonusScore.toLong().coerceIn(0L, MAX_SCORE)
        val safeClearScore = snapshot.clearBonusScore.toLong().coerceIn(0L, MAX_SCORE)
        val safeStageReached = snapshot.stageNumber.toLong().coerceIn(1L, 1000L)
        val safeEndlessWave = snapshot.endlessWave.toLong().coerceIn(1L, 9999L)
        val safeRank = if (snapshot.pilotRank in VALID_RANKS) snapshot.pilotRank else "C"
        val safeMaxCombo = snapshot.maxCombo.toLong().coerceIn(0L, 99L)
        val safeEnemiesDestroyed = snapshot.enemiesDestroyed.toLong().coerceIn(0L, MAX_COUNT)
        val safeMedalsCollected = snapshot.medalsCollected.toLong().coerceIn(0L, MAX_COUNT)

        val runRef = db.collection("users").document(uid).collection("runs").document()
        var activeOp = OperationType.CREATE
        var activePath = runRef.path

        return try {
            val runPayload = mapOf(
                "userId" to uid,
                "jetId" to safeJetId,
                "jetCallsign" to safeJetCallsign,
                "mode" to safeMode,
                "score" to safeScore,
                "combatScore" to safeCombatScore,
                "medalScore" to safeMedalScore,
                "cancelBonusScore" to safeCancelScore,
                "clearBonusScore" to safeClearScore,
                "stageReached" to safeStageReached,
                "endlessWave" to safeEndlessWave,
                "pilotRank" to safeRank,
                "maxCombo" to safeMaxCombo,
                "enemiesDestroyed" to safeEnemiesDestroyed,
                "medalsCollected" to safeMedalsCollected,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            runRef.set(runPayload).await()

            val boardCollection = collectionNameForMode(snapshot.mode)
            val boardRef = db.collection(boardCollection).document(uid)
            activeOp = OperationType.GET
            activePath = boardRef.path
            val existing = boardRef.get().await()

            if (!existing.exists()) {
                activeOp = OperationType.CREATE
                val createPayload = mapOf(
                    "userId" to uid,
                    "pilotName" to safePilotName,
                    "jetId" to safeJetId,
                    "jetCallsign" to safeJetCallsign,
                    "mode" to safeMode,
                    "score" to safeScore,
                    "stageReached" to safeStageReached,
                    "endlessWave" to safeEndlessWave,
                    "pilotRank" to safeRank,
                    "maxCombo" to safeMaxCombo,
                    "enemiesDestroyed" to safeEnemiesDestroyed,
                    "medalsCollected" to safeMedalsCollected,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                boardRef.set(createPayload).await()
                Result.success(true)
            } else {
                val existingScore = existing.getLong("score") ?: 0L
                if (safeScore >= existingScore) {
                    activeOp = OperationType.UPDATE
                    val updatePayload = mapOf(
                        "pilotName" to safePilotName,
                        "jetId" to safeJetId,
                        "jetCallsign" to safeJetCallsign,
                        "score" to safeScore,
                        "stageReached" to safeStageReached,
                        "endlessWave" to safeEndlessWave,
                        "pilotRank" to safeRank,
                        "maxCombo" to safeMaxCombo,
                        "enemiesDestroyed" to safeEnemiesDestroyed,
                        "medalsCollected" to safeMedalsCollected,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    boardRef.update(updatePayload).await()
                    Result.success(true)
                } else {
                    Result.success(false)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, activeOp, activePath)
            Result.failure(e)
        }
    }

    suspend fun submitTrophyLeaderboard(
        summary: TrophySummary,
        pilotDisplayName: String?,
        favoriteJetId: String,
    ): Result<Boolean> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Pilot must be signed in to sync trophies."))
        val uid = currentUser.uid
        if (uid.isBlank()) {
            return Result.failure(IllegalStateException("Missing authenticated pilot UID."))
        }

        val safePilotName = (pilotDisplayName ?: currentUser.displayName ?: currentUser.email?.substringBefore("@") ?: "ACE PILOT")
            .trim()
            .ifBlank { "ACE PILOT" }
            .take(30)
        val jet = JetType.fromId(favoriteJetId)
        val safeJetId = jet.id.trim().ifBlank { "EAGLE" }.take(40)
        val safeJetCallsign = jet.callsign.trim().ifBlank { "F-15J EAGLE" }.take(40)
        val safePlatinum = summary.platinumCount.toLong().coerceIn(0L, 1L)
        val safeGold = summary.goldCount.toLong().coerceIn(0L, 11L)
        val safeSilver = summary.silverCount.toLong().coerceIn(0L, 25L)
        val safeBronze = summary.bronzeCount.toLong().coerceIn(0L, 63L)
        val safeUnlocked = safePlatinum + safeGold + safeSilver + safeBronze
        val safePoints = (safePlatinum * 300L + safeGold * 90L + safeSilver * 30L + safeBronze * 15L)
            .coerceIn(0L, MAX_TROPHY_POINTS)
        val safeLevel = (1L + (safePoints / 30L)).coerceIn(1L, 100L)

        val trophyRef = db.collection(TROPHY_COLLECTION).document(uid)
        var activeOp = OperationType.GET
        return try {
            val existing = trophyRef.get().await()
            if (!existing.exists()) {
                activeOp = OperationType.CREATE
                val createPayload = mapOf(
                    "userId" to uid,
                    "pilotName" to safePilotName,
                    "favoriteJetId" to safeJetId,
                    "favoriteJetCallsign" to safeJetCallsign,
                    "trophyLevel" to safeLevel,
                    "trophyPoints" to safePoints,
                    "unlockedCount" to safeUnlocked,
                    "platinumCount" to safePlatinum,
                    "goldCount" to safeGold,
                    "silverCount" to safeSilver,
                    "bronzeCount" to safeBronze,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                trophyRef.set(createPayload).await()
                Result.success(true)
            } else {
                val existingPoints = existing.getLong("trophyPoints") ?: 0L
                val existingUnlocked = existing.getLong("unlockedCount") ?: 0L
                if (safePoints >= existingPoints && safeUnlocked >= existingUnlocked) {
                    activeOp = OperationType.UPDATE
                    val updatePayload = mapOf(
                        "pilotName" to safePilotName,
                        "favoriteJetId" to safeJetId,
                        "favoriteJetCallsign" to safeJetCallsign,
                        "trophyLevel" to safeLevel,
                        "trophyPoints" to safePoints,
                        "unlockedCount" to safeUnlocked,
                        "platinumCount" to safePlatinum,
                        "goldCount" to safeGold,
                        "silverCount" to safeSilver,
                        "bronzeCount" to safeBronze,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    trophyRef.update(updatePayload).await()
                    Result.success(safePoints > existingPoints || safeUnlocked > existingUnlocked)
                } else {
                    Result.success(false)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, activeOp, trophyRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudPilotData(): Result<Unit> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Pilot must be signed in to delete cloud data."))
        val uid = currentUser.uid
        return try {
            db.collection(ARCADE_COLLECTION).document(uid).delete().await()
            db.collection(ENDLESS_COLLECTION).document(uid).delete().await()
            db.collection(TROPHY_COLLECTION).document(uid).delete().await()
            val runsSnapshot = db.collection("users").document(uid).collection("runs").get().await()
            for (doc in runsSnapshot.documents) {
                doc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    private companion object {
        const val ARCADE_COLLECTION = "arcade_leaderboard"
        const val ENDLESS_COLLECTION = "endless_leaderboard"
        const val TROPHY_COLLECTION = "trophy_leaderboard"
        const val MAX_SCORE = 999_999_999L
        const val MAX_COUNT = 999_999L
        const val MAX_TROPHY_POINTS = 2985L
        val VALID_RANKS = setOf("S+", "S", "A", "B", "C")
    }
}
