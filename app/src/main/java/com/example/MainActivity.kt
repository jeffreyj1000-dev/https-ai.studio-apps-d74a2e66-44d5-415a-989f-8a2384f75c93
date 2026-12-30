package com.example

import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.MusicStyle
import com.example.data.ArcadePreferences
import com.example.data.LeaderboardRepository
import com.example.game.input.DesktopPlatform
import com.example.game.input.MenuKeyCallbacks
import com.example.game.model.GameMode
import com.example.game.model.GameRoute
import com.example.ui.SkyStrikerViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.performPilotSignOut
import com.example.ui.components.AchievementToast
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.DataManagementScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HangarScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.SplashIntroScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.theme.SkyStrikerTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {

    internal var hardwareKeyHandler: ((KeyEvent) -> Boolean)? = null
    internal var hardwareMotionHandler: ((MotionEvent) -> Boolean)? = null
    internal var hardwareFocusLostHandler: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkyStrikerTheme {
                AppNavigation(
                    onRegisterHardwareHandlers = { keyHandler, motionHandler, focusLostHandler ->
                        hardwareKeyHandler = keyHandler
                        hardwareMotionHandler = motionHandler
                        hardwareFocusLostHandler = focusLostHandler
                    },
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) {
            hardwareFocusLostHandler?.invoke()
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (hardwareKeyHandler?.invoke(event) == true) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        if (hardwareMotionHandler?.invoke(ev) == true) {
            return true
        }
        return super.dispatchGenericMotionEvent(ev)
    }
}

@Composable
private fun AppNavigation(
    auth: FirebaseAuth = Firebase.auth,
    onRegisterHardwareHandlers: (
        (KeyEvent) -> Boolean,
        (MotionEvent) -> Boolean,
        () -> Unit,
    ) -> Unit = { _, _, _ -> },
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedSkyStrikerApp(
                user = user,
                onRegisterHardwareHandlers = onRegisterHardwareHandlers,
            )
        }
    }
}

@Composable
private fun AuthenticatedSkyStrikerApp(
    user: FirebaseUser,
    onRegisterHardwareHandlers: (
        (KeyEvent) -> Boolean,
        (MotionEvent) -> Boolean,
        () -> Unit,
    ) -> Unit,
) {
    val pilotDisplayName = remember(user.uid, user.displayName, user.email) {
        (user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "ACE PILOT").take(30)
    }

    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val desktopEnv = remember(context, configuration) {
        DesktopPlatform.inspect(context)
    }

    val viewModel: SkyStrikerViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SkyStrikerViewModel(
                    preferences = ArcadePreferences(app.applicationContext),
                    leaderboardRepository = LeaderboardRepository(db),
                    currentUserId = user.uid,
                    pilotDisplayName = pilotDisplayName,
                    isPcEnvironment = desktopEnv.isPcOrWindows,
                )
            }
        },
    )

    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val route by viewModel.route.collectAsStateWithLifecycle()
    val selectedStage by viewModel.selectedStage.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val selectedTrainingDrill by viewModel.selectedTrainingDrill.collectAsStateWithLifecycle()
    val selectedLeaderboardTab by viewModel.selectedLeaderboardTab.collectAsStateWithLifecycle()
    val arcadeLeaderboardState by viewModel.arcadeLeaderboardState.collectAsStateWithLifecycle()
    val endlessLeaderboardState by viewModel.endlessLeaderboardState.collectAsStateWithLifecycle()
    val trophyLeaderboardState by viewModel.trophyLeaderboardState.collectAsStateWithLifecycle()
    val myRunsState by viewModel.myRunsState.collectAsStateWithLifecycle()
    val syncMessage by viewModel.lastScoreSyncMessage.collectAsStateWithLifecycle()
    val latestAchievementToast by viewModel.latestAchievementToast.collectAsStateWithLifecycle()
    val isGameplayActive by viewModel.isGameplayActive.collectAsStateWithLifecycle()
    val dataActionMessage by viewModel.dataActionMessage.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    val musicStyle = MusicStyle.fromId(stats.musicStyleId)

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.setAppForeground(true)
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.setAppForeground(false)
                    viewModel.pauseIfPlaying()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(viewModel) {
        val menuCallbacks = MenuKeyCallbacks(
            onEnterTitle = viewModel::enterTitle,
            onBack = viewModel::backToTitle,
            onStartSortie = { viewModel.startMission() },
            onStartEndless = { viewModel.startMission(modeOverride = GameMode.ENDLESS) },
            onOpenHangar = viewModel::openHangar,
            onOpenLeaderboard = viewModel::openLeaderboard,
            onOpenAchievements = viewModel::openAchievements,
            onToggleMute = viewModel::toggleMute,
            onCycleMusic = viewModel::cycleMusicStyle,
            onRemixMusic = { viewModel.remixMusicTrack() },
            onToggleTargetFps = viewModel::toggleTargetFps,
            onToggleHoverSteer = viewModel::toggleMouseHoverSteer,
            onSelectCampaignIndex = viewModel::selectCampaignByNumber,
            onStepStage = viewModel::stepStage,
            onStepJet = viewModel::stepSelectedJet,
            onSelectMode = viewModel::selectMode,
            onSelectLeaderboardTab = viewModel::selectLeaderboardTab,
        )
        val keyHandler: (KeyEvent) -> Boolean = { event ->
            viewModel.hardwareInput.handleRouteKeyEvent(
                event = event,
                route = viewModel.route.value,
                callbacks = menuCallbacks,
            )
        }
        val motionHandler: (MotionEvent) -> Boolean = { ev ->
            viewModel.hardwareInput.handleGenericMotionEvent(
                event = ev,
                isPlayingRoute = viewModel.route.value == GameRoute.PLAYING,
            )
        }
        val focusLostHandler: () -> Unit = {
            viewModel.hardwareInput.reset()
        }
        onRegisterHardwareHandlers(keyHandler, motionHandler, focusLostHandler)
        onDispose {
            viewModel.hardwareInput.reset()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (route) {
            GameRoute.SPLASH -> {
                SplashIntroScreen(
                    languageCode = stats.selectedLanguage,
                    onEnterTitle = viewModel::enterTitle,
                )
            }
            GameRoute.TITLE -> {
                TitleScreen(
                    stats = stats,
                    selectedStage = selectedStage,
                    selectedTrainingDrill = selectedTrainingDrill,
                    musicStyle = musicStyle,
                    targetFps = stats.targetFps,
                    pilotDisplayName = pilotDisplayName,
                    isDesktopMode = desktopEnv.isDesktopInputActive,
                    onSelectCampaign = viewModel::selectCampaign,
                    onSelectStage = viewModel::selectStage,
                    onSelectTrainingDrill = viewModel::selectTrainingDrill,
                    onStartMission = { viewModel.startMission(modeOverride = GameMode.ARCADE) },
                    onStartEndless = { viewModel.startMission(modeOverride = GameMode.ENDLESS) },
                    onStartTraining = { drill -> viewModel.startTrainingMission(drill) },
                    onOpenHangar = viewModel::openHangar,
                    onOpenLeaderboard = viewModel::openLeaderboard,
                    onOpenAchievements = viewModel::openAchievements,
                    onResumeSavedMission = viewModel::resumeSavedMission,
                    onOpenDataManagement = viewModel::openDataManagement,
                    onToggleMute = viewModel::toggleMute,
                    onCycleMusicStyle = viewModel::cycleMusicStyle,
                    onToggleTargetFps = viewModel::toggleTargetFps,
                    onSensitivityChanged = viewModel::setMovementSensitivity,
                    onUseTouchControlsChanged = viewModel::setUseTouchControls,
                    onMouseHoverSteerChanged = viewModel::setMouseHoverSteer,
                    onAutoFireChanged = viewModel::setAutoFireEnabled,
                    onShowTrophyHudChanged = viewModel::setShowTrophyHud,
                    onLanguageChanged = viewModel::setLanguage,
                    onSelectGraphicsQuality = viewModel::setGraphicsQuality,
                    onToggleGraphicsShadows = viewModel::setGraphicsShadows,
                    onToggleGraphicsWaterReflections = viewModel::setGraphicsWaterReflections,
                    onToggleGraphicsGlowEffects = viewModel::setGraphicsGlowEffects,
                    onToggleGraphicsWeatherDensity = viewModel::setGraphicsWeatherDensity,
                    onToggleGraphicsParticleDensity = viewModel::setGraphicsParticleDensity,
                    onToggleGraphicsScreenDistortion = viewModel::setGraphicsScreenDistortion,
                    onToggleGraphicsBloomLighting = viewModel::setGraphicsBloomLighting,
                    onToggleSoundSpatialAudio = viewModel::setSoundSpatialAudio,
                    onToggleSoundSynthReverb = viewModel::setSoundSynthReverb,
                    onToggleSoundBassBoost = viewModel::setSoundBassBoost,
                )
            }
            GameRoute.HANGAR -> {
                HangarScreen(
                    stats = stats,
                    selectedStage = selectedStage,
                    selectedMode = selectedMode,
                    selectedTrainingDrill = selectedTrainingDrill,
                    onSelectJet = viewModel::selectJet,
                    onSelectCampaign = viewModel::selectCampaign,
                    onSelectStage = viewModel::selectStage,
                    onSelectMode = viewModel::selectMode,
                    onSelectTrainingDrill = viewModel::selectTrainingDrill,
                    onLaunchMission = { viewModel.startMission() },
                    onBack = viewModel::backToTitle,
                )
            }
            GameRoute.PLAYING -> {
                GameScreen(
                    engine = viewModel.engine,
                    stats = stats,
                    isMuted = stats.isMuted,
                    musicStyle = musicStyle,
                    targetFps = stats.targetFps,
                    movementSensitivity = stats.movementSensitivity,
                    useTouchControls = stats.useTouchControls,
                    mouseHoverSteer = stats.mouseHoverSteer,
                    autoFireEnabled = stats.autoFireEnabled,
                    isDesktopMode = desktopEnv.isDesktopInputActive,
                    syncMessage = syncMessage,
                    onToggleMute = viewModel::toggleMute,
                    onCycleMusicStyle = viewModel::cycleMusicStyle,
                    onRemixMusic = viewModel::remixMusicTrack,
                    musicRemixLabel = viewModel::currentMusicRemixLabel,
                    onToggleTargetFps = viewModel::toggleTargetFps,
                    onSensitivityChanged = viewModel::setMovementSensitivity,
                    onUseTouchControlsChanged = viewModel::setUseTouchControls,
                    onMouseHoverSteerChanged = viewModel::setMouseHoverSteer,
                    onAutoFireChanged = viewModel::setAutoFireEnabled,
                    onShowTrophyHudChanged = viewModel::setShowTrophyHud,
                    onSelectGraphicsQuality = viewModel::setGraphicsQuality,
                    onToggleGraphicsShadows = viewModel::setGraphicsShadows,
                    onToggleGraphicsWaterReflections = viewModel::setGraphicsWaterReflections,
                    onToggleGraphicsGlowEffects = viewModel::setGraphicsGlowEffects,
                    onToggleGraphicsWeatherDensity = viewModel::setGraphicsWeatherDensity,
                    onToggleGraphicsParticleDensity = viewModel::setGraphicsParticleDensity,
                    onToggleGraphicsScreenDistortion = viewModel::setGraphicsScreenDistortion,
                    onToggleGraphicsBloomLighting = viewModel::setGraphicsBloomLighting,
                    onToggleSoundSpatialAudio = viewModel::setSoundSpatialAudio,
                    onToggleSoundSynthReverb = viewModel::setSoundSynthReverb,
                    onToggleSoundBassBoost = viewModel::setSoundBassBoost,
                    onPinTrophy = viewModel::setTrackedTrophyId,
                    onLiveHudSample = viewModel::checkLiveTrophyUnlocks,
                    onGameplayActiveChanged = viewModel::setGameplayActive,
                    onSyncMusic = viewModel::syncMusicForHud,
                    onOpenLeaderboard = viewModel::openLeaderboard,
                    onReturnHangar = viewModel::returnToHangarFromGame,
                    onSaveMission = viewModel::saveCurrentMission,
                    onOpenDataManagement = viewModel::openDataManagement,
                )
            }
            GameRoute.LEADERBOARD -> {
                LeaderboardScreen(
                    currentUserId = viewModel.currentUserId,
                    pilotDisplayName = viewModel.pilotDisplayName,
                    arcadeState = arcadeLeaderboardState,
                    endlessState = endlessLeaderboardState,
                    trophyState = trophyLeaderboardState,
                    myRunsState = myRunsState,
                    selectedTabIndex = selectedLeaderboardTab,
                    onSelectTabIndex = viewModel::selectLeaderboardTab,
                    languageCode = stats.selectedLanguage,
                    onBack = viewModel::backToTitle,
                    onSignOut = {
                        viewModel.setAppForeground(false)
                        performPilotSignOut(
                            credentialManager = credentialManager,
                            scope = scope,
                        )
                    },
                )
            }
            GameRoute.ACHIEVEMENTS -> {
                AchievementsScreen(
                    stats = stats,
                    trackedTrophyId = stats.trackedTrophyId,
                    languageCode = stats.selectedLanguage,
                    onPinTrophy = viewModel::setTrackedTrophyId,
                    onBack = viewModel::backToTitle,
                )
            }
            GameRoute.DATA_MANAGEMENT -> {
                DataManagementScreen(
                    stats = stats,
                    pilotDisplayName = pilotDisplayName,
                    currentUserId = viewModel.currentUserId,
                    actionMessage = dataActionMessage,
                    languageCode = stats.selectedLanguage,
                    onDismissActionMessage = viewModel::dismissDataActionMessage,
                    onSaveAllData = viewModel::saveAllDataManual,
                    onResumeMission = viewModel::resumeSavedMission,
                    onDeleteMissionCheckpoint = viewModel::deleteSavedMission,
                    onResetLocalData = viewModel::resetLocalProgressData,
                    onDeleteCloudData = viewModel::deleteCloudLeaderboardData,
                    onFactoryReset = viewModel::factoryResetAllData,
                    onBack = viewModel::backToTitle,
                )
            }
        }

        val allowTrophyToast = route != GameRoute.PLAYING || !isGameplayActive
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .align(Alignment.TopCenter),
        ) {
            AchievementToast(
                achievement = if (allowTrophyToast) latestAchievementToast else null,
                onDismiss = viewModel::dismissAchievementToast,
            )
        }
    }
}
