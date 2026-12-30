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
import com.example.game.model.GraphicsQuality
import com.example.game.model.HudSnapshot
import com.example.game.model.JetType
import com.example.game.model.TrainingDrill
import com.example.game.model.TrophySummary
import com.example.game.sprites.SpriteAtlas
import com.example.game.sprites.TerrainDetailAtlas
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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
    private val isPcEnvironment: Boolean = false,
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

    private val _selectedTrainingDrill = MutableStateFlow(TrainingDrill.WAVE_PACING)
    val selectedTrainingDrill: StateFlow<TrainingDrill> = _selectedTrainingDrill.asStateFlow()

    private val _selectedLeaderboardTab = MutableStateFlow(0)
    val selectedLeaderboardTab: StateFlow<Int> = _selectedLeaderboardTab.asStateFlow()

    private val _lastScoreSyncMessage = MutableStateFlow<String?>(null)
    val lastScoreSyncMessage: StateFlow<String?> = _lastScoreSyncMessage.asStateFlow()

    private val _isGameplayActive = MutableStateFlow(false)
    val isGameplayActive: StateFlow<Boolean> = _isGameplayActive.asStateFlow()

    private val _latestAchievementToast = MutableStateFlow<AchievementId?>(null)
    val latestAchievementToast: StateFlow<AchievementId?> = _latestAchievementToast.asStateFlow()

    private val pendingToastQueue = ArrayDeque<AchievementId>()

    private fun canShowTrophyNotificationNow(): Boolean =
        _route.value != GameRoute.PLAYING || !_isGameplayActive.value

    fun setGameplayActive(active: Boolean) {
        _isGameplayActive.value = active
        if (active) {
            _latestAchievementToast.value = null
        } else {
            flushPendingTrophyToastIfAllowed()
        }
    }

    private fun flushPendingTrophyToastIfAllowed() {
        if (!canShowTrophyNotificationNow()) return
        if (_latestAchievementToast.value == null) {
            val next = pendingToastQueue.removeFirstOrNull()
            if (next != null) {
                _latestAchievementToast.value = next
                soundEngine.playWarning()
                viewModelScope.launch {
                    preferences.markTrophiesNotified(listOf(next.id))
                }
            }
        }
    }

    fun dismissAchievementToast() {
        _latestAchievementToast.value = null
        flushPendingTrophyToastIfAllowed()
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
        onSpecialTelemetryDelta = { rareDelta, secretDelta, turretsDelta, maxPowerDelta ->
            viewModelScope.launch {
                preferences.recordSpecialCombatStats(
                    rareDefeated = rareDelta,
                    secretDefeated = secretDelta,
                    turretsDestroyed = turretsDelta,
                    maxPowerReached = maxPowerDelta,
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
        viewModelScope.launch(Dispatchers.Default) {
            TerrainDetailAtlas.preloadAll()
            SpriteAtlas.preloadAll()
        }
        viewModelScope.launch {
            stats.collect { s ->
                soundEngine.isMuted = s.isMuted
                musicEngine.isMuted = s.isMuted
                val sfxSettings = s.toSoundSettings()
                soundEngine.soundSettings = sfxSettings
                musicEngine.soundSettings = sfxSettings
                musicEngine.style = MusicStyle.fromId(s.musicStyleId)
                engine.setTouchControlsEnabled(s.useTouchControls)
                engine.setAutoFireEnabled(s.autoFireEnabled)
                engine.setMovementSensitivity(s.movementSensitivity)
                engine.setGraphicsSettings(s.toGraphicsSettings())

                if (isPcEnvironment && !s.pcDefaultsApplied) {
                    preferences.applyPcDefaultsOnce()
                }

                val activeCamp = CampaignPack.fromId(s.selectedCampaignId)
                val maxUnlocked = s.maxUnlockedStageForCampaign(activeCamp)
                if (_selectedStage.value > maxUnlocked) {
                    _selectedStage.value = maxUnlocked
                }

                val statuses = AchievementEvaluator.evaluateAll(s)
                val summary = AchievementEvaluator.summarize(statuses)
                alreadyUnlockedIds.addAll(s.notifiedTrophyIds)
                if (!hasSeededInitialTrophies) {
                    hasSeededInitialTrophies = true
                    val preexistingIds = statuses.filter { it.isUnlocked }.map { it.achievement.id }
                    if (preexistingIds.isNotEmpty()) {
                        alreadyUnlockedIds.addAll(preexistingIds)
                        val missingPersisted = preexistingIds.filterNot { it in s.notifiedTrophyIds }
                        if (missingPersisted.isNotEmpty()) {
                            preferences.markTrophiesNotified(missingPersisted)
                        }
                    }
                } else {
                    enqueueUnlockedTrophies(statuses, s.notifiedTrophyIds)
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

    private fun enqueueUnlockedTrophies(
        statuses: List<com.example.game.model.AchievementStatus>,
        persistedNotifiedIds: Set<String> = stats.value.notifiedTrophyIds,
    ) {
        var added = false
        for (status in statuses) {
            val id = status.achievement.id
            if (status.isUnlocked && !persistedNotifiedIds.contains(id) && alreadyUnlockedIds.add(id)) {
                pendingToastQueue.addLast(status.achievement)
                added = true
            }
        }
        if (added) {
            flushPendingTrophyToastIfAllowed()
        }
    }

    fun checkLiveTrophyUnlocks(liveHud: HudSnapshot) {
        // Trophy notifications are disabled during active gameplay.
        if (!hasSeededInitialTrophies || !canShowTrophyNotificationNow()) return
        val currentStats = stats.value
        val statuses = AchievementEvaluator.evaluateAll(currentStats, liveHud)
        enqueueUnlockedTrophies(statuses, currentStats.notifiedTrophyIds)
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
        if (snapshot.mode == GameMode.TRAINING) {
            _lastScoreSyncMessage.value = "TRAINING RUN — LEADERBOARD SYNC DISABLED"
            return
        }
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
        setGameplayActive(false)
    }

    fun openLeaderboard() {
        musicEngine.isBossActive = false
        _route.value = GameRoute.LEADERBOARD
        setGameplayActive(false)
    }

    fun openAchievements() {
        musicEngine.isBossActive = false
        _route.value = GameRoute.ACHIEVEMENTS
        setGameplayActive(false)
    }

    fun openDataManagement() {
        musicEngine.isBossActive = false
        _route.value = GameRoute.DATA_MANAGEMENT
        setGameplayActive(false)
    }

    fun enterTitle() {
        _route.value = GameRoute.TITLE
        setGameplayActive(false)
    }

    fun backToTitle() {
        musicEngine.isBossActive = false
        _route.value = GameRoute.TITLE
        setGameplayActive(false)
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
        setGameplayActive(true)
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
        val currentStats = stats.value
        val camp = CampaignPack.fromId(currentStats.selectedCampaignId)
        val maxUnlocked = currentStats.maxUnlockedStageForCampaign(camp)
        if (stageNumber in 1..maxUnlocked) {
            _selectedStage.value = stageNumber
        }
    }

    fun stepStage(delta: Int) {
        val currentStats = stats.value
        val camp = CampaignPack.fromId(currentStats.selectedCampaignId)
        val maxUnlocked = currentStats.maxUnlockedStageForCampaign(camp)
        val clampedCur = _selectedStage.value.coerceIn(1, maxUnlocked)
        val next = ((clampedCur - 1 + delta).mod(maxUnlocked)) + 1
        _selectedStage.value = next
    }

    fun selectCampaign(campaign: CampaignPack) {
        _selectedStage.value = stats.value.maxUnlockedStageForCampaign(campaign)
        viewModelScope.launch {
            preferences.setSelectedCampaign(campaign.id)
        }
    }

    fun selectCampaignByNumber(number: Int) {
        val pack = CampaignPack.entries.firstOrNull { it.number == number } ?: return
        selectCampaign(pack)
    }

    fun stepSelectedJet(delta: Int) {
        val jets = JetType.entries
        val currentIdx = jets.indexOfFirst { it.id == stats.value.selectedJetId }.coerceAtLeast(0)
        val nextIdx = (currentIdx + delta).mod(jets.size)
        selectJet(jets[nextIdx])
    }

    fun selectLeaderboardTab(tabIndex: Int) {
        _selectedLeaderboardTab.value = tabIndex.coerceIn(0, 3)
    }

    fun selectMode(mode: GameMode) {
        _selectedMode.value = mode
    }

    fun selectTrainingDrill(drill: TrainingDrill) {
        _selectedTrainingDrill.value = drill
    }

    fun triggerPracticeBossNow() {
        engine.triggerPracticeBossNow()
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

    fun remixMusicTrack(): String {
        if (stats.value.musicStyleId == MusicStyle.OFF.id) {
            selectMusicStyle(MusicStyle.MIX)
        } else {
            musicEngine.triggerRandomRemix()
        }
        return musicEngine.remixLabel
    }

    fun currentMusicRemixLabel(): String = musicEngine.remixLabel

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

    fun toggleMouseHoverSteer() {
        setMouseHoverSteer(!stats.value.mouseHoverSteer)
    }

    fun setAutoFireEnabled(enabled: Boolean) {
        engine.setAutoFireEnabled(enabled)
        viewModelScope.launch {
            preferences.setAutoFireEnabled(enabled)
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

    fun setLanguage(language: String) {
        viewModelScope.launch {
            preferences.setLanguage(language)
        }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        viewModelScope.launch {
            preferences.applyGraphicsPreset(quality)
        }
    }

    fun setGraphicsShadows(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setGraphicsShadows(enabled)
        }
    }

    fun setGraphicsWaterReflections(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setGraphicsWaterReflections(enabled)
        }
    }

    fun setGraphicsGlowEffects(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setGraphicsGlowEffects(enabled)
        }
    }

    fun setGraphicsWeatherDensity(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setGraphicsWeatherDensity(enabled)
        }
    }

    fun setGraphicsParticleDensity(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setGraphicsParticleDensity(enabled)
        }
    }

    fun setGraphicsScreenDistortion(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setGraphicsScreenDistortion(enabled)
        }
    }

    fun setGraphicsBloomLighting(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setGraphicsBloomLighting(enabled)
        }
    }

    fun setSoundSpatialAudio(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setSoundSpatialAudio(enabled)
        }
    }

    fun setSoundSynthReverb(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setSoundSynthReverb(enabled)
        }
    }

    fun setSoundBassBoost(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setSoundBassBoost(enabled)
        }
    }

    fun startMission(
        stageOverride: Int? = null,
        modeOverride: GameMode? = null,
        trainingDrillOverride: TrainingDrill? = null,
    ) {
        val currentStats = stats.value
        val jet = JetType.fromId(currentStats.selectedJetId)
        val campaign = CampaignPack.fromId(currentStats.selectedCampaignId)
        val mode = modeOverride ?: _selectedMode.value
        val drill = trainingDrillOverride ?: _selectedTrainingDrill.value
        _selectedMode.value = mode
        _selectedTrainingDrill.value = drill
        val maxUnlocked = currentStats.maxUnlockedStageForCampaign(campaign)
        val stage = if (mode == GameMode.ENDLESS) {
            1
        } else {
            (stageOverride ?: _selectedStage.value).coerceIn(1, maxUnlocked)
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
            trainingDrill = drill,
        )
        setGameplayActive(true)
        _route.value = GameRoute.PLAYING
    }

    fun startTrainingMission(drill: TrainingDrill = _selectedTrainingDrill.value) {
        startMission(
            modeOverride = GameMode.TRAINING,
            trainingDrillOverride = drill,
        )
    }

    fun syncMusicForHud(
        stageNumber: Int,
        isBossBattle: Boolean,
        bossName: String? = null,
        isRareOrSecretBoss: Boolean = false,
    ) {
        val campaign = CampaignPack.fromId(stats.value.selectedCampaignId)
        musicEngine.syncStageAndBoss(
            stageNumber = stageNumber,
            campaignNumber = campaign.number,
            bossActive = isBossBattle,
            bossName = bossName,
            isRareOrSecretBoss = isRareOrSecretBoss,
        )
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
        setGameplayActive(false)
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
