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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkyStrikerTheme {
                AppNavigation(
                    onRegisterHardwareHandlers = { keyHandler, motionHandler ->
                        hardwareKeyHandler = keyHandler
                        hardwareMotionHandler = motionHandler
                    },
                )
            }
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
    onRegisterHardwareHandlers: ((KeyEvent) -> Boolean, (MotionEvent) -> Boolean) -> Unit = { _, _ -> },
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
    onRegisterHardwareHandlers: ((KeyEvent) -> Boolean, (MotionEvent) -> Boolean) -> Unit,
) {
    val pilotDisplayName = remember(user.uid, user.displayName, user.email) {
        (user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "ACE PILOT").take(30)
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
                )
            }
        },
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val route by viewModel.route.collectAsStateWithLifecycle()
    val selectedStage by viewModel.selectedStage.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val arcadeLeaderboardState by viewModel.arcadeLeaderboardState.collectAsStateWithLifecycle()
    val endlessLeaderboardState by viewModel.endlessLeaderboardState.collectAsStateWithLifecycle()
    val trophyLeaderboardState by viewModel.trophyLeaderboardState.collectAsStateWithLifecycle()
    val myRunsState by viewModel.myRunsState.collectAsStateWithLifecycle()
    val syncMessage by viewModel.lastScoreSyncMessage.collectAsStateWithLifecycle()
    val latestAchievementToast by viewModel.latestAchievementToast.collectAsStateWithLifecycle()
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
        val keyHandler: (KeyEvent) -> Boolean = { event ->
            viewModel.hardwareInput.handleKeyEvent(
                event = event,
                isPlayingRoute = viewModel.route.value == GameRoute.PLAYING,
                onToggleMute = viewModel::toggleMute,
                onCycleMusic = viewModel::cycleMusicStyle,
            )
        }
        val motionHandler: (MotionEvent) -> Boolean = { ev ->
            viewModel.hardwareInput.handleGenericMotionEvent(
                event = ev,
                isPlayingRoute = viewModel.route.value == GameRoute.PLAYING,
            )
        }
        onRegisterHardwareHandlers(keyHandler, motionHandler)
        onDispose {
            viewModel.hardwareInput.reset()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (route) {
            GameRoute.SPLASH -> {
                SplashIntroScreen(
                    onEnterTitle = viewModel::enterTitle,
                )
            }
            GameRoute.TITLE -> {
                TitleScreen(
                    stats = stats,
                    selectedStage = selectedStage,
                    musicStyle = musicStyle,
                    targetFps = stats.targetFps,
                    pilotDisplayName = pilotDisplayName,
                    onSelectCampaign = viewModel::selectCampaign,
                    onSelectStage = viewModel::selectStage,
                    onStartMission = { viewModel.startMission(modeOverride = GameMode.ARCADE) },
                    onStartEndless = { viewModel.startMission(modeOverride = GameMode.ENDLESS) },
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
                    onShowTrophyHudChanged = viewModel::setShowTrophyHud,
                )
            }
            GameRoute.HANGAR -> {
                HangarScreen(
                    stats = stats,
                    selectedStage = selectedStage,
                    selectedMode = selectedMode,
                    onSelectJet = viewModel::selectJet,
                    onSelectCampaign = viewModel::selectCampaign,
                    onSelectStage = viewModel::selectStage,
                    onSelectMode = viewModel::selectMode,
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
                    syncMessage = syncMessage,
                    onToggleMute = viewModel::toggleMute,
                    onCycleMusicStyle = viewModel::cycleMusicStyle,
                    onToggleTargetFps = viewModel::toggleTargetFps,
                    onSensitivityChanged = viewModel::setMovementSensitivity,
                    onUseTouchControlsChanged = viewModel::setUseTouchControls,
                    onMouseHoverSteerChanged = viewModel::setMouseHoverSteer,
                    onShowTrophyHudChanged = viewModel::setShowTrophyHud,
                    onPinTrophy = viewModel::setTrackedTrophyId,
                    onLiveHudSample = viewModel::checkLiveTrophyUnlocks,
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .align(Alignment.TopCenter),
        ) {
            AchievementToast(
                achievement = latestAchievementToast,
                onDismiss = viewModel::dismissAchievementToast,
            )
        }
    }
}
