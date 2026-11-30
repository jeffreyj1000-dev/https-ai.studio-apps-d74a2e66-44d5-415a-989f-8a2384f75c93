package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArcadeMusicEngine
import com.example.audio.ArcadeSoundEngine
import com.example.audio.MusicStyle
import com.example.data.ArcadePreferences
import com.example.data.ArcadeStats
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardRepository
import com.example.data.PilotRunRecord
import com.example.data.SavedMissionCheckpoint
import com.example.data.TrophyLeaderboardEntry
import com.example.data.UiState
import com.example.game.engine.GameEngine
import com.example.game.input.HardwareInputController
import com.example.game.model.AchievementEvaluator
import com.example.game.model.AchievementId
import com.example.game.model.CampaignPack
import com.example.game.model.GameMode
import com.example.game.model.GameRoute
import com.example.game.model.HudSnapshot
import com.example.game.model.JetType
import com.example.game.model.TrophySummary
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SkyStrikerViewModel(
    private val preferences: ArcadePreferences,
    private val leaderboardRepository: LeaderboardRepository,
    val currentUserId: String,
    val pilotDisplayName: String,
) : ViewModel() {

    val soundEngine = ArcadeSoundEngine()
    val musicEngine = ArcadeMusicEngine()

    val stats: StateFlow<ArcadeStats> = preferences.statsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ArcadeStats(),
    )

    private val _route = MutableStateFlow(GameRoute.SPLASH)
    val route: StateFlow<GameRoute> = _route.asStateFlow()

    private val _selectedStage = MutableStateFlow(1)
    val selectedStage: StateFlow<Int> = _selectedStage.asStateFlow()

    private val _selectedMode = MutableStateFlow(GameMode.ARCADE)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _lastScoreSyncMessage = MutableStateFlow<String?>(null)
    val lastScoreSyncMessage: StateFlow<String?> = _lastScoreSyncMessage.asStateFlow()

    private val _latestAchievementToast = MutableStateFlow<AchievementId?>(null)
    val latestAchievementToast: StateFlow<AchievementId?> = _latestAchievementToast.asStateFlow()

    private val pendingToastQueue = ArrayDeque<AchievementId>()

    fun dismissAchievementToast() {
        _latestAchievementToast.value = null
        val next = pendingToastQueue.removeFirstOrNull()
        if (next != null) {
            _latestAchievementToast.value = next
            soundEngine.playWarning()
        }
    }

    private val _dataActionMessage = MutableStateFlow<String?>(null)
    val dataActionMessage: StateFlow<String?> = _dataActionMessage.asStateFlow()

    fun dismissDataActionMessage() {
        _dataActionMessage.value = null
    }

    val arcadeLeaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        observeAsUiState(
            flow = leaderboardRepository.observeLeaderboard(GameMode.ARCADE),
            fallbackError = "Failed to load Campaign leaderboard",
        )

    val endlessLeaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        observeAsUiState(
            flow = leaderboardRepository.observeLeaderboard(GameMode.ENDLESS),
            fallbackError = "Failed to load Endless leaderboard",
        )

    val trophyLeaderboardState: StateFlow<UiState<List<TrophyLeaderboardEntry>>> =
        observeAsUiState(
            flow = leaderboardRepository.observeTrophyLeaderboard(),
            fallbackError = "Failed to load Trophy leaderboard",
        )

    val myRunsState: StateFlow<UiState<List<PilotRunRecord>>> =
        observeAsUiState(
            flow = leaderboardRepository.observeMyRuns(),
            fallbackError = "Failed to load pilot sortie history",
        )

    val engine: GameEngine = GameEngine(
        soundEngine = soundEngine,
        onScoreOrProgress = { finalScore, stageCleared ->
            viewModelScope.launch {
                preferences.recordScoreAndProgress(finalScore, stageCleared)
            }
        },
        onEndlessProgress = { finalScore, waveReached ->
            viewModelScope.launch {
                preferences.recordEndlessRun(finalScore, waveReached)
            }
        },
        onRunFinished = { finalSnapshot ->
            submitRunToLeaderboard(finalSnapshot)
        },
        onCampaignStageCleared = { campaign, stageCleared ->
            viewModelScope.launch {
                preferences.recordCampaignClear(campaign, stageCleared)
            }
        },
        onCombatTelemetryDelta = { enemiesDelta, bombsDelta, medalsDelta, bossesDelta, specialsDelta, scoreDelta, peakCombo, noMissClear, jetId, incrementSortie ->
            viewModelScope.launch {
                preferences.recordCombatStats(
                    enemies = enemiesDelta,
                    bombs = bombsDelta,
                    medals = medalsDelta,
                    bosses = bossesDelta,
                    specials = specialsDelta,
                    scoreDelta = scoreDelta,
                    peakCombo = peakCombo,
                    noMissClear = noMissClear,
                    jetId = jetId,
                    incrementSortie = incrementSortie,
                )
            }
        },
    )

    val hardwareInput = HardwareInputController(engine)

    private var hasSeededInitialTrophies = false
    private val alreadyUnlockedIds = mutableSetOf<String>()
    private var lastSyncedTrophyCount = -1
    private var lastSyncedTrophyPoints = -1

    init {
        musicEngine.start()
        viewModelScope.launch {
            stats.collect { s ->
                soundEngine.isMuted = s.isMuted
                musicEngine.isMuted = s.isMuted
                musicEngine.style = MusicStyle.fromId(s.musicStyleId)
                engine.setTouchControlsEnabled(s.useTouchControls)

                val statuses = AchievementEvaluator.evaluateAll(s)
                val summary = AchievementEvaluator.summarize(statuses)
                if (!hasSeededInitialTrophies) {
                    hasSeededInitialTrophies = true
                    statuses.filter { it.isUnlocked }.forEach { alreadyUnlockedIds.add(it.achievement.id) }
                } else {
                    enqueueUnlockedTrophies(statuses)
                }

                if (summary.unlockedCount > 0 &&
                    (summary.unlockedCount != lastSyncedTrophyCount || summary.totalTrophyPoints != lastSyncedTrophyPoints)
                ) {
                    lastSyncedTrophyCount = summary.unlockedCount
                    lastSyncedTrophyPoints = summary.totalTrophyPoints
                    syncTrophyLeaderboard(summary, s.selectedJetId)
                }
            }
        }
    }

    private fun enqueueUnlockedTrophies(statuses: List<com.example.game.model.AchievementStatus>) {
        var added = false
        for (status in statuses) {
            if (status.isUnlocked && alreadyUnlockedIds.add(status.achievement.id)) {
                pendingToastQueue.addLast(status.achievement)
                added = true
            }
        }
        if (added && _latestAchievementToast.value == null) {
            val next = pendingToastQueue.removeFirstOrNull()
            if (next != null) {
                _latestAchievementToast.value = next
                soundEngine.playWarning()
            }
        }
    }

    fun checkLiveTrophyUnlocks(liveHud: HudSnapshot) {
        if (!hasSeededInitialTrophies) return
        val statuses = AchievementEvaluator.evaluateAll(stats.value, liveHud)
        enqueueUnlockedTrophies(statuses)
    }

    private fun syncTrophyLeaderboard(summary: TrophySummary, favoriteJetId: String) {
        viewModelScope.launch {
            leaderboardRepository.submitTrophyLeaderboard(
                summary = summary,
                pilotDisplayName = pilotDisplayName,
                favoriteJetId = favoriteJetId,
            )
        }
    }

    private fun <T> observeAsUiState(
        flow: Flow<T>,
        fallbackError: String,
    ): StateFlow<UiState<T>> {
        return flow
            .map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )
    }

    private fun submitRunToLeaderboard(snapshot: HudSnapshot) {
        _lastScoreSyncMessage.value = "SYNCING SCORE..."
        viewModelScope.launch {
            val result = leaderboardRepository.submitSortieScore(
                snapshot = snapshot,
                pilotDisplayName = pilotDisplayName,
            )
            _lastScoreSyncMessage.value = result.fold(
                onSuccess = { isNewRecord ->
                    if (isNewRecord) "NEW GLOBAL RECORD POSTED!" else "SORTIE LOGGED TO PILOT HISTORY"
                },
                onFailure = { "CLOUD SYNC DELAYED (SAVED LOCALLY)" },
            )
        }
    }

    fun openHangar() {
        musicEngine.isBossActive = false
        _route.value = GameRoute.HANGAR
    }

    fun openLeaderboard() {
        musicEngine.isBossActive = false
        _route.value = GameRoute.LEADERBOARD
    }

    fun openAchievements() {
        musicEngine.isBossActive = false
        _route.value = GameRoute.ACHIEVEMENTS
    }

    fun openDataManagement() {
        musicEngine.isBossActive = false
        _route.value = GameRoute.DATA_MANAGEMENT
    }

    fun enterTitle() {
        _route.value = GameRoute.TITLE
    }

    fun backToTitle() {
        musicEngine.isBossActive = false
        _route.value = GameRoute.TITLE
    }

    fun saveCurrentMission() {
        val snap = engine.snapshot()
        val checkpoint = SavedMissionCheckpoint(
            mode = snap.mode.name,
            campaignId = snap.campaign.id,
            stageNumber = snap.stageNumber,
            endlessWave = snap.endlessWave,
            score = snap.score,
            lives = snap.lives,
            bombs = snap.bombs,
            powerLevel = snap.powerLevel,
            jetId = snap.jetType.id,
            savedAtTimestamp = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            preferences.saveMissionCheckpoint(checkpoint)
            _dataActionMessage.value = "MISSION CHECKPOINT SAVED"
        }
    }

    fun resumeSavedMission() {
        val checkpoint = stats.value.savedMission ?: return
        val jet = JetType.fromId(checkpoint.jetId)
        val campaign = CampaignPack.fromId(checkpoint.campaignId)
        val mode = try {
            GameMode.valueOf(checkpoint.mode)
        } catch (_: Exception) {
            GameMode.ARCADE
        }
        _selectedMode.value = mode
        if (mode == GameMode.ARCADE) {
            _selectedStage.value = checkpoint.stageNumber
        }
        _lastScoreSyncMessage.value = null
        musicEngine.currentStage = campaign.themeForStage(checkpoint.stageNumber).stageNumber
        musicEngine.isBossActive = false
        hardwareInput.reset()
        engine.setMovementSensitivity(stats.value.movementSensitivity)
        engine.setTouchControlsEnabled(stats.value.useTouchControls)
        engine.restoreSavedGame(
            selectedJet = jet,
            stage = checkpoint.stageNumber,
            endlessWave = checkpoint.endlessWave,
            initialScore = checkpoint.score,
            initialLives = checkpoint.lives,
            initialBombs = checkpoint.bombs,
            initialPower = checkpoint.powerLevel,
            currentTopScore = stats.value.topScore,
            mode = mode,
            campaign = campaign,
        )
        _route.value = GameRoute.PLAYING
    }

    fun deleteSavedMission() {
        viewModelScope.launch {
            preferences.clearSavedMission()
            _dataActionMessage.value = "MISSION CHECKPOINT DELETED"
        }
    }

    fun saveAllDataManual() {
        viewModelScope.launch {
            preferences.touchManualSave()
            _dataActionMessage.value = "PILOT DATA SAVED TO LOCAL STORAGE"
        }
    }

    fun resetLocalProgressData() {
        viewModelScope.launch {
            alreadyUnlockedIds.clear()
            pendingToastQueue.clear()
            _latestAchievementToast.value = null
            lastSyncedTrophyCount = -1
            lastSyncedTrophyPoints = -1
            preferences.resetAllLocalData()
            _selectedStage.value = 1
            _dataActionMessage.value = "LOCAL SORTIE STATS & CHECKPOINTS RESET"
        }
    }

    fun deleteCloudLeaderboardData() {
        _dataActionMessage.value = "DELETING CLOUD PILOT DATA..."
        viewModelScope.launch {
            val result = leaderboardRepository.deleteCloudPilotData()
            _dataActionMessage.value = result.fold(
                onSuccess = { "CLOUD PILOT RECORDS DELETED" },
                onFailure = { err -> "CLOUD PURGE FAILED: ${err.message ?: "UNKNOWN ERROR"}" },
            )
        }
    }

    fun factoryResetAllData() {
        _dataActionMessage.value = "PERFORMING FACTORY RESET..."
        viewModelScope.launch {
            alreadyUnlockedIds.clear()
            pendingToastQueue.clear()
            _latestAchievementToast.value = null
            lastSyncedTrophyCount = -1
            lastSyncedTrophyPoints = -1
            preferences.resetAllLocalData()
            _selectedStage.value = 1
            val result = leaderboardRepository.deleteCloudPilotData()
            _dataActionMessage.value = result.fold(
                onSuccess = { "ALL LOCAL & CLOUD DATA PURGED" },
                onFailure = { "LOCAL DATA RESET (CLOUD PURGE FAILED)" },
            )
        }
    }

    fun selectJet(jet: JetType) {
        viewModelScope.launch {
            preferences.setSelectedJet(jet.id)
        }
    }

    fun selectStage(stageNumber: Int) {
        if (stageNumber in 1..CampaignPack.STAGES_PER_CAMPAIGN) {
            _selectedStage.value = stageNumber
        }
    }

    fun selectCampaign(campaign: CampaignPack) {
        viewModelScope.launch {
            preferences.setSelectedCampaign(campaign.id)
        }
    }

    fun selectMode(mode: GameMode) {
        _selectedMode.value = mode
    }

    fun toggleMute() {
        val nextMuted = !stats.value.isMuted
        soundEngine.isMuted = nextMuted
        musicEngine.isMuted = nextMuted
        viewModelScope.launch {
            preferences.setMuted(nextMuted)
        }
    }

    fun cycleMusicStyle() {
        val current = MusicStyle.fromId(stats.value.musicStyleId)
        val next = MusicStyle.next(current)
        musicEngine.style = next
        viewModelScope.launch {
            preferences.setMusicStyle(next.id)
        }
    }

    fun selectMusicStyle(style: MusicStyle) {
        musicEngine.style = style
        viewModelScope.launch {
            preferences.setMusicStyle(style.id)
        }
    }

    fun toggleTargetFps() {
        val nextFps = when (stats.value.targetFps) {
            30 -> 60
            60 -> 120
            else -> 30
        }
        viewModelScope.launch {
            preferences.setTargetFps(nextFps)
        }
    }

    fun setMovementSensitivity(sensitivity: Float) {
        viewModelScope.launch {
            preferences.setMovementSensitivity(sensitivity)
            engine.setMovementSensitivity(sensitivity)
        }
    }

    fun setUseTouchControls(enabled: Boolean) {
        engine.setTouchControlsEnabled(enabled)
        viewModelScope.launch {
            preferences.setUseTouchControls(enabled)
        }
    }

    fun toggleUseTouchControls() {
        setUseTouchControls(!stats.value.useTouchControls)
    }

    fun setMouseHoverSteer(enabled: Boolean) {
        if (!enabled) {
            engine.setMouseTargetWorld(null, null)
        }
        viewModelScope.launch {
            preferences.setMouseHoverSteer(enabled)
        }
    }

    fun setShowTrophyHud(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setShowTrophyHud(enabled)
        }
    }

    fun setTrackedTrophyId(trophyId: String) {
        viewModelScope.launch {
            preferences.setTrackedTrophyId(trophyId)
        }
    }

    fun startMission(stageOverride: Int? = null, modeOverride: GameMode? = null) {
        val currentStats = stats.value
        val jet = JetType.fromId(currentStats.selectedJetId)
        val campaign = CampaignPack.fromId(currentStats.selectedCampaignId)
        val mode = modeOverride ?: _selectedMode.value
        _selectedMode.value = mode
        val stage = if (mode == GameMode.ENDLESS) {
            1
        } else {
            (stageOverride ?: _selectedStage.value).coerceIn(1, CampaignPack.STAGES_PER_CAMPAIGN)
        }
        if (mode == GameMode.ARCADE) {
            _selectedStage.value = stage
        }
        _lastScoreSyncMessage.value = null
        musicEngine.currentStage = campaign.themeForStage(stage).stageNumber
        musicEngine.isBossActive = false
        hardwareInput.reset()
        engine.setMovementSensitivity(currentStats.movementSensitivity)
        engine.setTouchControlsEnabled(currentStats.useTouchControls)
        engine.startNewGame(
            selectedJet = jet,
            startStage = stage,
            currentTopScore = currentStats.topScore,
            preservePlayerProgression = false,
            mode = mode,
            campaign = campaign,
        )
        _route.value = GameRoute.PLAYING
    }

    fun syncMusicForHud(stageNumber: Int, isBossBattle: Boolean) {
        val campaign = CampaignPack.fromId(stats.value.selectedCampaignId)
        musicEngine.currentStage = campaign.themeForStage(stageNumber).stageNumber
        musicEngine.isBossActive = isBossBattle
    }

    fun setAppForeground(foreground: Boolean) {
        musicEngine.isAppForeground = foreground
    }

    fun pauseIfPlaying() {
        if (_route.value == GameRoute.PLAYING) {
            hardwareInput.reset()
            engine.pauseGame()
        }
    }

    fun returnToHangarFromGame() {
        musicEngine.isBossActive = false
        hardwareInput.reset()
        _route.value = GameRoute.HANGAR
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
        musicEngine.release()
    }

    private companion object {
        const val TAG = "SkyStrikerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
