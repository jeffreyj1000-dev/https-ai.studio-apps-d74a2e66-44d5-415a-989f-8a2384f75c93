package com.example.ui.screens

import android.app.Activity
import android.os.Build
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isBackPressed
import androidx.compose.ui.input.pointer.isForwardPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.MusicStyle
import com.example.data.ArcadeStats
import com.example.data.Localization
import com.example.game.engine.GameEngine
import com.example.game.model.AchievementEvaluator
import com.example.game.model.BossRarity
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.HudSnapshot
import com.example.game.model.MAX_LIVES
import com.example.game.model.PlayPhase
import com.example.game.model.StageLengthClass
import com.example.game.model.WORLD_HEIGHT
import com.example.game.model.WORLD_WIDTH
import com.example.game.sprites.SpriteAtlas
import com.example.game.sprites.TerrainDetailAtlas
import com.example.ui.AdaptiveViewportMetrics
import com.example.ui.DeviceViewportProfile
import com.example.ui.components.CountryFlag
import com.example.ui.components.TouchActionButtonsCluster
import com.example.ui.components.TrophyHudOverlay
import com.example.ui.components.TrophyObtainGuideDialog
import com.example.ui.components.VirtualJoystickPad
import com.example.ui.theme.AfterburnerGold
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ArcadeCyan
import com.example.ui.theme.CockpitBlack
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.RadarEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    engine: GameEngine,
    stats: ArcadeStats = ArcadeStats(),
    isMuted: Boolean,
    musicStyle: MusicStyle,
    targetFps: Int,
    movementSensitivity: Float,
    useTouchControls: Boolean,
    mouseHoverSteer: Boolean = false,
    autoFireEnabled: Boolean = true,
    isDesktopMode: Boolean = false,
    syncMessage: String?,
    onToggleMute: () -> Unit,
    onCycleMusicStyle: () -> Unit,
    onRemixMusic: () -> String = { "" },
    musicRemixLabel: () -> String = { "" },
    onToggleTargetFps: () -> Unit,
    onSensitivityChanged: (Float) -> Unit,
    onUseTouchControlsChanged: (Boolean) -> Unit,
    onMouseHoverSteerChanged: (Boolean) -> Unit = {},
    onAutoFireChanged: (Boolean) -> Unit = {},
    onShowTrophyHudChanged: (Boolean) -> Unit = {},
    onSelectGraphicsQuality: (GraphicsQuality) -> Unit = {},
    onToggleGraphicsShadows: (Boolean) -> Unit = {},
    onToggleGraphicsWaterReflections: (Boolean) -> Unit = {},
    onToggleGraphicsGlowEffects: (Boolean) -> Unit = {},
    onToggleGraphicsWeatherDensity: (Boolean) -> Unit = {},
    onToggleGraphicsParticleDensity: (Boolean) -> Unit = {},
    onToggleGraphicsScreenDistortion: (Boolean) -> Unit = {},
    onToggleGraphicsBloomLighting: (Boolean) -> Unit = {},
    onToggleSoundSpatialAudio: (Boolean) -> Unit = {},
    onToggleSoundSynthReverb: (Boolean) -> Unit = {},
    onToggleSoundBassBoost: (Boolean) -> Unit = {},
    onPinTrophy: (String) -> Unit = {},
    onLiveHudSample: (HudSnapshot) -> Unit = {},
    onGameplayActiveChanged: (Boolean) -> Unit = {},
    onSyncMusic: (stageNumber: Int, isBossBattle: Boolean, bossName: String?, isRareOrSecretBoss: Boolean) -> Unit,
    onOpenLeaderboard: () -> Unit,
    onReturnHangar: () -> Unit,
    onSaveMission: () -> Unit = {},
    onOpenDataManagement: () -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current

    LaunchedEffect(Unit) {
        if (!TerrainDetailAtlas.isPreloaded || !SpriteAtlas.isPreloaded) {
            withContext(Dispatchers.Default) {
                if (!TerrainDetailAtlas.isPreloaded) TerrainDetailAtlas.preloadAll()
                if (!SpriteAtlas.isPreloaded) SpriteAtlas.preloadAll()
            }
        }
    }

    // Negotiate 30 / 60 / 120 Hz display refresh rate & Android 15+ frame-rate toolkit hints.
    DisposableEffect(context, view, targetFps) {
        val activity = context as? Activity
        val window = activity?.window
        val originalRate = window?.attributes?.preferredRefreshRate ?: 0f
        val originalModeId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && window != null) {
            window.attributes.preferredDisplayModeId
        } else {
            0
        }
        val originalArrBalanced =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && window != null) {
                window.isFrameRatePowerSavingsBalanced
            } else {
                true
            }

        val desiredRate = when (targetFps) {
            120 -> 120f
            60 -> 60f
            else -> 30f
        }

        if (window != null) {
            val lp = window.attributes
            lp.preferredRefreshRate = desiredRate
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    activity?.display ?: @Suppress("DEPRECATION") window.windowManager?.defaultDisplay
                } else {
                    @Suppress("DEPRECATION")
                    window.windowManager?.defaultDisplay
                }
                val currentMode = activeDisplay?.mode
                if (activeDisplay != null && currentMode != null) {
                    val sameResModes = activeDisplay.supportedModes.filter {
                        it.physicalWidth == currentMode.physicalWidth &&
                            it.physicalHeight == currentMode.physicalHeight
                    }.ifEmpty { activeDisplay.supportedModes.toList() }

                    val bestMode = if (targetFps == 120) {
                        sameResModes
                            .filter { it.refreshRate >= 118f }
                            .minByOrNull { abs(it.refreshRate - 120f) }
                            ?: sameResModes.maxByOrNull { it.refreshRate }
                    } else {
                        sameResModes.minByOrNull { abs(it.refreshRate - desiredRate) }
                    }
                    if (bestMode != null) {
                        lp.preferredDisplayModeId = bestMode.modeId
                    }
                }
            }
            window.attributes = lp
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                window.isFrameRatePowerSavingsBalanced = targetFps != 120 && targetFps < 120
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            view.requestedFrameRate = desiredRate
        }

        onDispose {
            engine.clearAllExternalInputs()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                view.requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
            }
            if (window != null) {
                val lp = window.attributes
                lp.preferredRefreshRate = originalRate
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    lp.preferredDisplayModeId = originalModeId
                }
                window.attributes = lp
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    window.isFrameRatePowerSavingsBalanced = originalArrBalanced
                }
            }
        }
    }

    // Root container isolates ArcadePlayfieldLayer from HUD/FPS/Warning state so the game Canvas
    // never triggers Compose layout/recomposition churn during 120 FPS combat.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitBlack),
    ) {
        ArcadePlayfieldLayer(
            engine = engine,
            useTouchControls = useTouchControls,
            mouseHoverSteer = mouseHoverSteer,
            movementSensitivity = movementSensitivity,
            onSensitivityChanged = onSensitivityChanged,
        )

        GameplayOverlayLayer(
            engine = engine,
            stats = stats,
            isMuted = isMuted,
            musicStyle = musicStyle,
            targetFps = targetFps,
            movementSensitivity = movementSensitivity,
            useTouchControls = useTouchControls,
            mouseHoverSteer = mouseHoverSteer,
            autoFireEnabled = autoFireEnabled,
            isDesktopMode = isDesktopMode,
            syncMessage = syncMessage,
            onToggleMute = onToggleMute,
            onCycleMusicStyle = onCycleMusicStyle,
            onRemixMusic = onRemixMusic,
            musicRemixLabel = musicRemixLabel,
            onToggleTargetFps = onToggleTargetFps,
            onSensitivityChanged = onSensitivityChanged,
            onUseTouchControlsChanged = onUseTouchControlsChanged,
            onMouseHoverSteerChanged = onMouseHoverSteerChanged,
            onAutoFireChanged = onAutoFireChanged,
            onShowTrophyHudChanged = onShowTrophyHudChanged,
            onSelectGraphicsQuality = onSelectGraphicsQuality,
            onToggleGraphicsShadows = onToggleGraphicsShadows,
            onToggleGraphicsWaterReflections = onToggleGraphicsWaterReflections,
            onToggleGraphicsGlowEffects = onToggleGraphicsGlowEffects,
            onToggleGraphicsWeatherDensity = onToggleGraphicsWeatherDensity,
            onToggleGraphicsParticleDensity = onToggleGraphicsParticleDensity,
            onToggleGraphicsScreenDistortion = onToggleGraphicsScreenDistortion,
            onToggleGraphicsBloomLighting = onToggleGraphicsBloomLighting,
            onToggleSoundSpatialAudio = onToggleSoundSpatialAudio,
            onToggleSoundSynthReverb = onToggleSoundSynthReverb,
            onToggleSoundBassBoost = onToggleSoundBassBoost,
            onPinTrophy = onPinTrophy,
            onLiveHudSample = onLiveHudSample,
            onGameplayActiveChanged = onGameplayActiveChanged,
            onSyncMusic = onSyncMusic,
            onOpenLeaderboard = onOpenLeaderboard,
            onReturnHangar = onReturnHangar,
            onSaveMission = onSaveMission,
            onOpenDataManagement = onOpenDataManagement,
        )
    }
}

@Composable
private fun ArcadePlayfieldLayer(
    engine: GameEngine,
    useTouchControls: Boolean,
    mouseHoverSteer: Boolean,
    movementSensitivity: Float,
    onSensitivityChanged: (Float) -> Unit,
) {
    val currentSensitivity by rememberUpdatedState(movementSensitivity)
    val currentSensitivityCallback by rememberUpdatedState(onSensitivityChanged)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val scale = min(maxW / WORLD_WIDTH, maxH / WORLD_HEIGHT).coerceAtLeast(0.1f)
        val canvasWidthPx = WORLD_WIDTH * scale
        val canvasHeightPx = WORLD_HEIGHT * scale
        val canvasLeftPx = (maxW - canvasWidthPx) * 0.5f
        val canvasTopPx = (maxH - canvasHeightPx) * 0.5f
        val canvasWidthDp = with(density) { canvasWidthPx.toDp() }
        val canvasHeightDp = with(density) { canvasHeightPx.toDp() }

        // Interactive Playfield Box: handles Touch Drag (when touch pad off) + full PC Mouse controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerHoverIcon(PointerIcon.Crosshair)
                .pointerInput(engine, scale, useTouchControls, mouseHoverSteer, canvasLeftPx, canvasTopPx) {
                    awaitPointerEventScope {
                        var prevMousePrimary = false
                        var prevMouseSecondary = false
                        var prevMouseAux = false
                        var touchDragging = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val mouseChange = event.changes.firstOrNull { it.type == PointerType.Mouse }
                                if (mouseChange != null) {
                                    if (event.type == PointerEventType.Scroll) {
                                        val scrollY = mouseChange.scrollDelta.y
                                        if (abs(scrollY) > 0.01f && engine.isSimulationActive()) {
                                            mouseChange.consume()
                                            val rawNext = (currentSensitivity - scrollY * 0.1f).coerceIn(0.5f, 2.0f)
                                            val stepped = ((rawNext * 10f).roundToInt() / 10f).coerceIn(0.5f, 2.0f)
                                            if (abs(stepped - currentSensitivity) >= 0.05f) {
                                                currentSensitivityCallback(stepped)
                                            }
                                        }
                                        continue
                                    }

                                    val buttons = event.buttons
                                    val primaryDown = buttons.isPrimaryPressed
                                    val secondaryDown = buttons.isSecondaryPressed
                                    val auxDown = buttons.isTertiaryPressed ||
                                        buttons.isBackPressed ||
                                        buttons.isForwardPressed

                                    if (primaryDown != prevMousePrimary) {
                                        engine.setMouseFirePressed(primaryDown)
                                        prevMousePrimary = primaryDown
                                    }

                                    if (secondaryDown && !prevMouseSecondary) {
                                        mouseChange.consume()
                                        engine.triggerBomb()
                                    }
                                    prevMouseSecondary = secondaryDown

                                    if (auxDown && !prevMouseAux) {
                                        mouseChange.consume()
                                        engine.triggerSpecialMove()
                                    }
                                    prevMouseAux = auxDown

                                    if (event.type == PointerEventType.Exit) {
                                        engine.setMouseTargetWorld(null, null)
                                        if (prevMousePrimary) {
                                            prevMousePrimary = false
                                            engine.setMouseFirePressed(false)
                                        }
                                        engine.releasePlayerDrag()
                                    } else if (mouseHoverSteer) {
                                        val worldX = (mouseChange.position.x - canvasLeftPx) / scale
                                        val worldY = (mouseChange.position.y - canvasTopPx) / scale
                                        engine.setMouseTargetWorld(worldX, worldY)
                                    } else if (primaryDown) {
                                        val delta = mouseChange.positionChange()
                                        if (delta != Offset.Zero) {
                                            mouseChange.consume()
                                            engine.movePlayerBy(delta.x / scale, delta.y / scale)
                                        }
                                    } else if (event.type == PointerEventType.Release) {
                                        engine.releasePlayerDrag()
                                    }
                                } else if (!useTouchControls) {
                                    val activeTouch = event.changes.firstOrNull { it.pressed }
                                    if (activeTouch != null) {
                                        val delta = activeTouch.positionChange()
                                        if (delta != Offset.Zero) {
                                            activeTouch.consume()
                                            engine.movePlayerBy(delta.x / scale, delta.y / scale)
                                            touchDragging = true
                                        }
                                    } else if (touchDragging) {
                                        touchDragging = false
                                        engine.releasePlayerDrag()
                                    }
                                }
                            }
                        } finally {
                            engine.setMouseFirePressed(false)
                            engine.setMouseTargetWorld(null, null)
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            ArcadePlayfieldCanvas(
                engine = engine,
                scale = scale,
                canvasWidthDp = canvasWidthDp,
                canvasHeightDp = canvasHeightDp,
            )
        }
    }
}

@Composable
private fun GameplayOverlayLayer(
    engine: GameEngine,
    stats: ArcadeStats,
    isMuted: Boolean,
    musicStyle: MusicStyle,
    targetFps: Int,
    movementSensitivity: Float,
    useTouchControls: Boolean,
    mouseHoverSteer: Boolean,
    autoFireEnabled: Boolean,
    isDesktopMode: Boolean,
    syncMessage: String?,
    onToggleMute: () -> Unit,
    onCycleMusicStyle: () -> Unit,
    onRemixMusic: () -> String,
    musicRemixLabel: () -> String,
    onToggleTargetFps: () -> Unit,
    onSensitivityChanged: (Float) -> Unit,
    onUseTouchControlsChanged: (Boolean) -> Unit,
    onMouseHoverSteerChanged: (Boolean) -> Unit,
    onAutoFireChanged: (Boolean) -> Unit,
    onShowTrophyHudChanged: (Boolean) -> Unit,
    onSelectGraphicsQuality: (GraphicsQuality) -> Unit,
    onToggleGraphicsShadows: (Boolean) -> Unit,
    onToggleGraphicsWaterReflections: (Boolean) -> Unit,
    onToggleGraphicsGlowEffects: (Boolean) -> Unit,
    onToggleGraphicsWeatherDensity: (Boolean) -> Unit,
    onToggleGraphicsParticleDensity: (Boolean) -> Unit,
    onToggleGraphicsScreenDistortion: (Boolean) -> Unit,
    onToggleGraphicsBloomLighting: (Boolean) -> Unit,
    onToggleSoundSpatialAudio: (Boolean) -> Unit,
    onToggleSoundSynthReverb: (Boolean) -> Unit,
    onToggleSoundBassBoost: (Boolean) -> Unit,
    onPinTrophy: (String) -> Unit,
    onLiveHudSample: (HudSnapshot) -> Unit,
    onGameplayActiveChanged: (Boolean) -> Unit,
    onSyncMusic: (stageNumber: Int, isBossBattle: Boolean, bossName: String?, isRareOrSecretBoss: Boolean) -> Unit,
    onOpenLeaderboard: () -> Unit,
    onReturnHangar: () -> Unit,
    onSaveMission: () -> Unit,
    onOpenDataManagement: () -> Unit,
) {
    var hud by remember(engine) { mutableStateOf(engine.snapshot()) }
    var measuredFps by remember(targetFps) { mutableIntStateOf(targetFps) }
    var showTrophyGuideDialog by remember { mutableStateOf(false) }
    var pausedByGuide by remember { mutableStateOf(false) }

    val isActiveGameplayPhase = hud.phase == PlayPhase.STAGE_INTRO ||
        hud.phase == PlayPhase.WAVE_COMBAT ||
        hud.phase == PlayPhase.BOSS_WARNING ||
        hud.phase == PlayPhase.BOSS_BATTLE ||
        hud.phase == PlayPhase.BOSS_EXPLODING

    LaunchedEffect(isActiveGameplayPhase) {
        onGameplayActiveChanged(isActiveGameplayPhase)
        if (!isActiveGameplayPhase) {
            onLiveHudSample(hud)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onGameplayActiveChanged(false)
        }
    }

    BackHandler {
        if (showTrophyGuideDialog) {
            showTrophyGuideDialog = false
            if (pausedByGuide) {
                pausedByGuide = false
                engine.resumeGame()
                hud = engine.snapshot()
            }
        } else {
            if (hud.phase == PlayPhase.PAUSED) {
                engine.resumeGame()
            } else {
                engine.pauseGame()
            }
            hud = engine.snapshot()
        }
    }

    var trophyEvalTick by remember { mutableLongStateOf(0L) }

    // Decoupled 30 / 60 / 120 FPS Arcade Game Loop:
    // Canvas reads engine.frameTick directly inside DrawScope without recomposing Compose UI.
    // HUD snapshot allocation only occurs when discrete signature changes or on ~10Hz counter ticks.
    LaunchedEffect(engine, targetFps) {
        var lastNanos = 0L
        var stepAccumNanos = 0L
        var fpsWindowStartNanos = 0L
        var fpsFrameCount = 0
        var lastHudSyncNanos = 0L
        var lastTrophyEvalNanos = 0L
        var lastHudSignature = engine.hudSyncSignature()
        var lastMusicStage = -1
        var lastMusicBoss = false
        val fixedStepNanos = when (targetFps) {
            30 -> 33_333_333L
            60 -> 16_666_667L
            else -> 8_333_333L
        }
        val jitterSnapNanos = 1_500_000L

        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    fpsWindowStartNanos = nanos
                    lastHudSyncNanos = nanos
                    lastTrophyEvalNanos = nanos
                } else {
                    val frameDeltaNanos = (nanos - lastNanos).coerceIn(0L, 50_000_000L)
                    lastNanos = nanos
                    stepAccumNanos += frameDeltaNanos

                    // Snap tiny vsync jitter within 1.5ms to prevent skipped frames or beat judder.
                    if (stepAccumNanos < fixedStepNanos && fixedStepNanos - stepAccumNanos <= jitterSnapNanos) {
                        stepAccumNanos = fixedStepNanos
                    }

                    var updatesRun = 0
                    val dt = fixedStepNanos / 1_000_000_000f
                    while (stepAccumNanos >= fixedStepNanos && updatesRun < 2) {
                        stepAccumNanos -= fixedStepNanos
                        engine.update(dt)
                        updatesRun++
                    }
                    // Drop excess backlog after an OS/GC pause so one slow frame never cascades into a stutter storm.
                    if (stepAccumNanos > fixedStepNanos) {
                        stepAccumNanos = fixedStepNanos
                    }

                    if (updatesRun > 0) {
                        fpsFrameCount++

                        val elapsedFpsNanos = nanos - fpsWindowStartNanos
                        if (elapsedFpsNanos >= 500_000_000L) {
                            val fps = ((fpsFrameCount * 1_000_000_000.0) / elapsedFpsNanos)
                                .roundToInt()
                                .coerceIn(1, 240)
                            measuredFps = fps
                            fpsFrameCount = 0
                            fpsWindowStartNanos = nanos
                        }

                        val sig = engine.hudSyncSignature()
                        val periodicDue = engine.isSimulationActive() &&
                            (nanos - lastHudSyncNanos) >= 100_000_000L
                        if (sig != lastHudSignature || periodicDue) {
                            lastHudSignature = sig
                            lastHudSyncNanos = nanos
                            val snap = engine.snapshot()
                            if (snap != hud) {
                                hud = snap
                            }
                            if ((nanos - lastTrophyEvalNanos) >= 500_000_000L || !engine.isSimulationActive()) {
                                lastTrophyEvalNanos = nanos
                                trophyEvalTick++
                            }
                            val isBossMusic =
                                snap.phase == PlayPhase.BOSS_WARNING || snap.phase == PlayPhase.BOSS_BATTLE
                            if (snap.stageNumber != lastMusicStage || isBossMusic != lastMusicBoss) {
                                lastMusicStage = snap.stageNumber
                                lastMusicBoss = isBossMusic
                                onSyncMusic(
                                    snap.stageNumber,
                                    isBossMusic,
                                    snap.bossName,
                                    snap.bossRarity != com.example.game.model.BossRarity.STANDARD,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val trophyEvalKey = if (!isActiveGameplayPhase || showTrophyGuideDialog) hud else trophyEvalTick
    val liveTrophyStatuses = remember(stats, trophyEvalKey, isActiveGameplayPhase, showTrophyGuideDialog) {
        val evalHud = if (!isActiveGameplayPhase || stats.showTrophyHud || showTrophyGuideDialog) hud else null
        AchievementEvaluator.evaluateAll(stats, evalHud)
    }
    val trophySummary = remember(liveTrophyStatuses) {
        AchievementEvaluator.summarize(liveTrophyStatuses)
    }
    val hudTrophyTarget = remember(liveTrophyStatuses, stats.trackedTrophyId) {
        AchievementEvaluator.pickHudTarget(liveTrophyStatuses, stats.trackedTrophyId)
    }
    val guideTrophyList = remember(liveTrophyStatuses, stats.trackedTrophyId) {
        AchievementEvaluator.pickObtainGuideList(liveTrophyStatuses, stats.trackedTrophyId, limit = 6)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewport = remember(maxWidth, maxHeight) {
            DeviceViewportProfile.compute(widthDp = maxWidth.value, heightDp = maxHeight.value)
        }
        val showSideRails = viewport.showSideRails
        val railWidth = viewport.railWidthDp.dp

        if (showSideRails) {
            DesktopLeftTelemetryRail(
                hud = hud,
                showTrophyHud = stats.showTrophyHud,
                trophyTarget = hudTrophyTarget,
                trophySummary = trophySummary,
                trackedTrophyId = stats.trackedTrophyId,
                onOpenTrophyGuide = {
                    if (engine.isSimulationActive()) {
                        engine.pauseGame()
                        hud = engine.snapshot()
                        pausedByGuide = true
                    } else {
                        pausedByGuide = false
                    }
                    showTrophyGuideDialog = true
                },
                onTriggerPracticeBoss = {
                    engine.triggerPracticeBossNow()
                    hud = engine.snapshot()
                },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(railWidth)
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 10.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            )

            DesktopRightCommandRail(
                hud = hud,
                measuredFps = measuredFps,
                targetFps = targetFps,
                isMuted = isMuted,
                musicStyle = musicStyle,
                mouseHoverSteer = mouseHoverSteer,
                autoFireEnabled = autoFireEnabled,
                movementSensitivity = movementSensitivity,
                isDesktopMode = isDesktopMode,
                languageCode = stats.selectedLanguage,
                onToggleTargetFps = onToggleTargetFps,
                onToggleMute = onToggleMute,
                onCycleMusicStyle = onCycleMusicStyle,
                onMouseHoverSteerChanged = onMouseHoverSteerChanged,
                onAutoFireChanged = onAutoFireChanged,
                onPauseClick = {
                    pausedByGuide = false
                    if (engine.isSimulationActive()) {
                        engine.pauseGame()
                    } else if (hud.phase == PlayPhase.PAUSED) {
                        engine.resumeGame()
                    }
                    hud = engine.snapshot()
                },
                onTriggerBomb = {
                    engine.triggerBomb()
                    hud = engine.snapshot()
                },
                onTriggerSpecial = {
                    engine.triggerSpecialMove()
                    hud = engine.snapshot()
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(railWidth)
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 6.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            )
        } else {
            TopArcadeHud(
                hud = hud,
                measuredFps = measuredFps,
                targetFps = targetFps,
                hudHorizontalPadding = viewport.hudHorizontalPaddingDp.dp,
                compactMode = viewport.compactHudMode,
                showTrophyHud = stats.showTrophyHud,
                trophyTarget = hudTrophyTarget,
                trophySummary = trophySummary,
                trackedTrophyId = stats.trackedTrophyId,
                onOpenTrophyGuide = {
                    if (engine.isSimulationActive()) {
                        engine.pauseGame()
                        hud = engine.snapshot()
                        pausedByGuide = true
                    } else {
                        pausedByGuide = false
                    }
                    showTrophyGuideDialog = true
                },
                onTriggerPracticeBoss = {
                    engine.triggerPracticeBossNow()
                    hud = engine.snapshot()
                },
                onToggleTargetFps = onToggleTargetFps,
                onPauseClick = {
                    pausedByGuide = false
                    if (engine.isSimulationActive()) {
                        engine.pauseGame()
                    } else if (hud.phase == PlayPhase.PAUSED) {
                        engine.resumeGame()
                    }
                    hud = engine.snapshot()
                },
            )
        }

        StageIntroBanner(
            hud = hud,
            modifier = Modifier.align(Alignment.Center),
        )

        BossWarningBanner(
            visible = hud.phase == PlayPhase.BOSS_WARNING,
            bossRarity = hud.bossRarity,
            bossName = hud.bossName,
            languageCode = stats.selectedLanguage,
            modifier = Modifier.align(Alignment.Center),
        )

        // Bottom Touch Controls (Virtual Joystick + Fire / Special / Bomb) OR Standard Special + Bomb
        if ((hud.phase == PlayPhase.STAGE_INTRO ||
                hud.phase == PlayPhase.WAVE_COMBAT ||
                hud.phase == PlayPhase.BOSS_WARNING ||
                hud.phase == PlayPhase.BOSS_BATTLE) &&
            (!showSideRails || useTouchControls)
        ) {
            BottomGameplayControls(
                engine = engine,
                useTouchControls = useTouchControls,
                viewport = viewport,
                bombs = hud.bombs,
                specialMoveReady = hud.specialMoveReady,
                specialCooldownRemainingSec = hud.specialCooldownRemainingSec,
                onTriggerBomb = {
                    engine.triggerBomb()
                    hud = engine.snapshot()
                },
                onTriggerSpecial = {
                    engine.triggerSpecialMove()
                    hud = engine.snapshot()
                },
            )
        }

        // Pause / Stage Clear / Victory / Game Over Dialogs
        if ((hud.phase == PlayPhase.PAUSED && !showTrophyGuideDialog) ||
            hud.phase == PlayPhase.STAGE_CLEAR ||
            hud.phase == PlayPhase.VICTORY ||
            hud.phase == PlayPhase.GAME_OVER
        ) {
            GameOverlayDialog(
                hud = hud,
                isMuted = isMuted,
                musicStyle = musicStyle,
                targetFps = targetFps,
                movementSensitivity = movementSensitivity,
                useTouchControls = useTouchControls,
                mouseHoverSteer = mouseHoverSteer,
                autoFireEnabled = autoFireEnabled,
                showTrophyHud = stats.showTrophyHud,
                graphicsSettings = stats.toGraphicsSettings(),
                soundSettings = stats.toSoundSettings(),
                languageCode = stats.selectedLanguage,
                syncMessage = syncMessage,
                onResume = {
                    engine.resumeGame()
                    hud = engine.snapshot()
                },
                onNextStage = {
                    engine.advanceToNextStage()
                    hud = engine.snapshot()
                },
                onRetryStage = {
                    engine.retryCurrentStage()
                    hud = engine.snapshot()
                },
                onToggleMute = onToggleMute,
                onCycleMusicStyle = onCycleMusicStyle,
                onRemixMusic = onRemixMusic,
                musicRemixLabel = musicRemixLabel(),
                onToggleTargetFps = onToggleTargetFps,
                onSensitivityChanged = onSensitivityChanged,
                onUseTouchControlsChanged = onUseTouchControlsChanged,
                onMouseHoverSteerChanged = onMouseHoverSteerChanged,
                onAutoFireChanged = onAutoFireChanged,
                onShowTrophyHudChanged = onShowTrophyHudChanged,
                onSelectGraphicsQuality = onSelectGraphicsQuality,
                onToggleGraphicsShadows = onToggleGraphicsShadows,
                onToggleGraphicsWaterReflections = onToggleGraphicsWaterReflections,
                onToggleGraphicsGlowEffects = onToggleGraphicsGlowEffects,
                onToggleGraphicsWeatherDensity = onToggleGraphicsWeatherDensity,
                onToggleGraphicsParticleDensity = onToggleGraphicsParticleDensity,
                onToggleGraphicsScreenDistortion = onToggleGraphicsScreenDistortion,
                onToggleGraphicsBloomLighting = onToggleGraphicsBloomLighting,
                onToggleSoundSpatialAudio = onToggleSoundSpatialAudio,
                onToggleSoundSynthReverb = onToggleSoundSynthReverb,
                onToggleSoundBassBoost = onToggleSoundBassBoost,
                onOpenLeaderboard = onOpenLeaderboard,
                onReturnHangar = onReturnHangar,
                onSaveMission = onSaveMission,
                onOpenDataManagement = onOpenDataManagement,
            )
        }

        if (showTrophyGuideDialog) {
            TrophyObtainGuideDialog(
                summary = trophySummary,
                guideStatuses = guideTrophyList,
                trackedTrophyId = stats.trackedTrophyId,
                onPinTrophy = onPinTrophy,
                onHideHud = { onShowTrophyHudChanged(false) },
                onDismiss = {
                    showTrophyGuideDialog = false
                    if (pausedByGuide) {
                        pausedByGuide = false
                        engine.resumeGame()
                        hud = engine.snapshot()
                    }
                },
            )
        }
    }
}

@Composable
private fun TopArcadeHud(
    hud: HudSnapshot,
    measuredFps: Int,
    targetFps: Int,
    hudHorizontalPadding: Dp = 12.dp,
    compactMode: Boolean = false,
    showTrophyHud: Boolean,
    trophyTarget: com.example.game.model.AchievementStatus?,
    trophySummary: com.example.game.model.TrophySummary,
    trackedTrophyId: String,
    onOpenTrophyGuide: () -> Unit,
    onTriggerPracticeBoss: () -> Unit,
    onToggleTargetFps: () -> Unit,
    onPauseClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = hudHorizontalPadding, vertical = if (compactMode) 4.dp else 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compactMode) 5.dp else 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Score & Lives Panel (weighted so Endless mode badges never push Pause off-screen)
            Surface(
                color = CockpitSurface.copy(alpha = 0.80f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CockpitBorder.copy(alpha = 0.85f)),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "1UP ",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeCyan,
                        )
                        Text(
                            text = hud.score.toString().padStart(7, '0'),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val rankColor = rankGradeColor(hud.pilotRank)
                        Surface(
                            color = rankColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, rankColor.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = hud.pilotRank,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = rankColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                        if (hud.comboCount > 1) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "x${hud.comboCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = AfterburnerGold,
                                modifier = Modifier.testTag("hud_combo_multiplier"),
                            )
                        }
                    }

                    if (hud.comboCount > 1 && hud.comboTimeFraction > 0f) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(124.dp)
                                .height(3.dp)
                                .background(CockpitBlack, RoundedCornerShape(2.dp)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(hud.comboTimeFraction.coerceIn(0f, 1f))
                                    .height(3.dp)
                                    .background(AfterburnerGold, RoundedCornerShape(2.dp)),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    ) {
                        CountryFlag(
                            country = hud.jetType.country,
                            width = 18.dp,
                            height = 12.dp,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        if (hud.lives > 0) {
                            Icon(
                                imageVector = Icons.Filled.Flight,
                                contentDescription = "Lives remaining",
                                tint = hud.jetType.accentColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (hud.mode == GameMode.ENDLESS) "1 LIFE" else "×${hud.lives}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    hud.mode == GameMode.ENDLESS -> AlertCrimson
                                    hud.lives >= MAX_LIVES -> AfterburnerGold
                                    else -> TextPrimary
                                },
                                maxLines = 1,
                                modifier = Modifier.testTag("hud_lives_count"),
                            )
                        } else {
                            Text(
                                text = "0 LIVES",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = AlertCrimson,
                                maxLines = 1,
                                modifier = Modifier.testTag("hud_lives_count"),
                            )
                        }
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = if (hud.powerRemainingSec > 0) {
                                "PWR LV${hud.powerLevel} ${hud.powerRemainingSec}s"
                            } else {
                                "PWR LV${hud.powerLevel}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (hud.powerLevel >= 4) AfterburnerGold else RadarEmerald,
                            maxLines = 1,
                            modifier = Modifier.testTag("hud_power_status"),
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = "GRZ ${hud.grazeCount}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = if (hud.grazeCount > 0) ArcadeCyan else TextSecondary,
                            maxLines = 1,
                            modifier = Modifier.testTag("hud_graze_count"),
                        )
                        if (hud.mode == GameMode.ENDLESS) {
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = "W${hud.endlessWave} L${hud.endlessLoop}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = ArcadeCyan,
                                maxLines = 1,
                                modifier = Modifier.testTag("hud_endless_wave"),
                            )
                        } else if (hud.mode == GameMode.TRAINING) {
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = "DPS ${hud.dpsEstimate}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = RadarEmerald,
                                maxLines = 1,
                                modifier = Modifier.testTag("hud_training_dps"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Shield Segments & Generator Recharge Bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "SHD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (hud.shield > 0) ArcadeCyan else AlertCrimson,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.testTag("hud_shield_pips"),
                        ) {
                            val shieldColor = when {
                                hud.shield <= 0 -> AlertCrimson
                                hud.shield == 1 -> AfterburnerGold
                                else -> ArcadeCyan
                            }
                            for (i in 1..hud.maxShield.coerceAtLeast(1)) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 11.dp, height = 5.dp)
                                        .background(
                                            color = if (i <= hud.shield) shieldColor else CockpitBlack,
                                            shape = RoundedCornerShape(1.5.dp),
                                        )
                                        .border(
                                            width = 0.5.dp,
                                            color = if (i <= hud.shield) shieldColor else CockpitBorder,
                                            shape = RoundedCornerShape(1.5.dp),
                                        ),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "GEN",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = PlasmaViolet,
                        )
                        val genFill =
                            if (hud.specialMoveReady) 1f else (1f - hud.specialMoveCooldownFraction).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(5.dp)
                                .background(CockpitBlack, RoundedCornerShape(2.dp))
                                .border(0.5.dp, CockpitBorder, RoundedCornerShape(2.dp)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(genFill)
                                    .height(5.dp)
                                    .background(
                                        color = if (hud.specialMoveReady) RadarEmerald else PlasmaViolet,
                                        shape = RoundedCornerShape(2.dp),
                                    ),
                            )
                        }
                    }
                }
            }

            // Right Panel: TOP score, Live FPS Badge & Pause Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    onClick = onToggleTargetFps,
                    color = CockpitSurface.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        when (targetFps) {
                            120 -> ArcadeCyan.copy(alpha = 0.8f)
                            60 -> RadarEmerald.copy(alpha = 0.7f)
                            else -> AfterburnerGold.copy(alpha = 0.7f)
                        },
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hud_fps_toggle_button"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "$measuredFps",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = when (targetFps) {
                                120 -> ArcadeCyan
                                60 -> RadarEmerald
                                else -> AfterburnerGold
                            },
                        )
                        Text(
                            text = "FPS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = TextSecondary,
                        )
                    }
                }

                Surface(
                    color = CockpitSurface.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CockpitBorder.copy(alpha = 0.85f)),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = "TOP",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = AfterburnerGold,
                        )
                        Text(
                            text = hud.topScore.toString().padStart(7, '0'),
                            style = MaterialTheme.typography.labelLarge,
                            color = AfterburnerGold,
                        )
                    }
                }

                IconButton(
                    onClick = onPauseClick,
                    modifier = Modifier
                        .requiredSize(48.dp)
                        .background(CockpitSurface.copy(alpha = 0.88f), RoundedCornerShape(10.dp))
                        .border(1.dp, ArcadeCyan.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .testTag("game_pause_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = "Pause game",
                        tint = TextPrimary,
                    )
                }
            }
        }

        // Training Mode Quick Controls (Spawn Boss Immediately + Practice Tag)
        if (hud.mode == GameMode.TRAINING &&
            hud.phase in setOf(PlayPhase.STAGE_INTRO, PlayPhase.WAVE_COMBAT) &&
            hud.bossName == null
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = RadarEmerald.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, RadarEmerald.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = "TRAINING // ${hud.trainingDrill.title}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = RadarEmerald,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
                Surface(
                    onClick = onTriggerPracticeBoss,
                    color = AlertCrimson.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AfterburnerGold),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("training_spawn_boss_button"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "BOSS NOW",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = AfterburnerGold,
                        )
                    }
                }
            }
        }

        // Animated Set Piece Alert Ribbon
        AnimatedVisibility(
            visible = !hud.activeSetPieceBanner.isNullOrBlank() && hud.phase == PlayPhase.WAVE_COMBAT,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Surface(
                color = CockpitBlack.copy(alpha = 0.86f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.2.dp, AfterburnerGold.copy(alpha = 0.85f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .testTag("hud_set_piece_banner"),
            ) {
                Text(
                    text = hud.activeSetPieceBanner ?: "",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = AfterburnerGold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 5.dp, horizontal = 10.dp),
                )
            }
        }

        // Dedicated In-Game PlayStation Trophy Obtain HUD
        if (showTrophyHud && trophyTarget != null &&
            hud.phase in setOf(
                PlayPhase.STAGE_INTRO,
                PlayPhase.WAVE_COMBAT,
                PlayPhase.BOSS_WARNING,
                PlayPhase.BOSS_BATTLE,
                PlayPhase.BOSS_EXPLODING,
            )
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            TrophyHudOverlay(
                targetStatus = trophyTarget,
                summary = trophySummary,
                isPinned = trackedTrophyId == trophyTarget.achievement.id,
                onOpenGuide = onOpenTrophyGuide,
                modifier = Modifier.align(Alignment.Start),
            )
        }

        // Boss Health Bar when Boss is active
        AnimatedVisibility(
            visible = hud.bossName != null &&
                (hud.phase == PlayPhase.BOSS_BATTLE || hud.phase == PlayPhase.BOSS_EXPLODING),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            val rarityBorderColor = when (hud.bossRarity) {
                BossRarity.SECRET -> PlasmaViolet
                BossRarity.RARE -> AfterburnerGold
                BossRarity.STANDARD -> AlertCrimson
            }
            Surface(
                color = Color(0xDE0B1222),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.3.dp, rarityBorderColor.copy(alpha = 0.9f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            if (hud.bossRarity != BossRarity.STANDARD) {
                                Surface(
                                    color = rarityBorderColor.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(0.8.dp, rarityBorderColor),
                                ) {
                                    Text(
                                        text = hud.bossRarity.name,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = rarityBorderColor,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            Text(
                                text = hud.bossName ?: "",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            color = (if (hud.bossPhase >= 2) AfterburnerGold else rarityBorderColor).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(0.8.dp, (if (hud.bossPhase >= 2) AfterburnerGold else rarityBorderColor).copy(alpha = 0.65f)),
                        ) {
                            Text(
                                text = if (hud.bossPhase >= 2) "PHASE 2 // OVERDRIVE" else "PHASE 1",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                color = if (hud.bossPhase >= 2) AfterburnerGold else rarityBorderColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .background(CockpitBlack, RoundedCornerShape(5.dp))
                            .border(1.dp, CockpitBorder, RoundedCornerShape(5.dp)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hud.bossHpFraction)
                                .height(10.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        if (hud.bossPhase >= 2) {
                                            listOf(AlertCrimson, Color(0xFFFF6D00), AfterburnerGold)
                                        } else {
                                            listOf(Color(0xFFE11D48), AlertCrimson, Color(0xFFFF6D00))
                                        }
                                    ),
                                    RoundedCornerShape(5.dp),
                                ),
                        )
                        // Top specular gloss strip
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hud.bossHpFraction)
                                .height(3.dp)
                                .background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)),
                        )
                        // Phase threshold divider
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .width(2.dp)
                                .height(10.dp)
                                .background(Color.White.copy(alpha = 0.85f)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StageIntroBanner(
    hud: HudSnapshot,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = hud.phase == PlayPhase.STAGE_INTRO,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            color = Color(0xE60B1325),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.8.dp, if (hud.mode == GameMode.ENDLESS) AfterburnerGold else hud.campaign.accentColor),
            shadowElevation = 10.dp,
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = when (hud.mode) {
                        GameMode.ENDLESS -> "ENDLESS SURVIVAL"
                        GameMode.TRAINING -> "TRAINING // ${hud.trainingDrill.title}"
                        GameMode.ARCADE -> "${hud.campaign.title} • STAGE ${hud.stageNumber}/1000"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = when (hud.mode) {
                        GameMode.ENDLESS -> AfterburnerGold
                        GameMode.TRAINING -> RadarEmerald
                        GameMode.ARCADE -> hud.campaign.accentColor
                    },
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (hud.mode == GameMode.ENDLESS) "WAVE 1 // ${hud.stageTitle}" else hud.stageTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                )
                if (hud.mode == GameMode.ARCADE) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val lenColor = when (hud.stageLengthClass) {
                        StageLengthClass.BLITZ -> RadarEmerald
                        StageLengthClass.STANDARD -> ArcadeCyan
                        StageLengthClass.MARATHON -> PlasmaViolet
                    }
                    Surface(
                        color = lenColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, lenColor.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = "${hud.stageLengthClass.badge} • ${hud.stageLengthClass.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = lenColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = hud.campaign.storyTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CountryFlag(country = hud.jetType.country, width = 22.dp, height = 15.dp)
                    Text(
                        text = "${hud.jetType.callsign} • ${hud.jetType.country.displayName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when (hud.mode) {
                        GameMode.ENDLESS -> "1 LIFE SURVIVAL • BOSS EVERY 5 WAVES"
                        GameMode.TRAINING -> "GRAZE ENEMY FIRE • AUTO-SHIELD ACTIVE"
                        GameMode.ARCADE -> "ENGAGE HOSTILES!"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = AfterburnerGold,
                )
            }
        }
    }
}

@Composable
private fun BossWarningBanner(
    visible: Boolean,
    bossRarity: BossRarity = BossRarity.STANDARD,
    bossName: String? = null,
    languageCode: String = "en",
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        // Infinite transition only runs while Boss Warning siren is visible so it causes
        // zero animation ticks or recompositions during normal 120 FPS gameplay.
        val warningPulse = rememberInfiniteTransition(label = "boss_warn")
        val warnAlpha by warningPulse.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(260),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "warn_alpha",
        )

        val bannerColor = when (bossRarity) {
            BossRarity.SECRET -> PlasmaViolet
            BossRarity.RARE -> Color(0xFFB45309)
            BossRarity.STANDARD -> AlertCrimson
        }
        val borderColor = when (bossRarity) {
            BossRarity.SECRET -> ArcadeCyan
            BossRarity.RARE -> AfterburnerGold
            BossRarity.STANDARD -> AfterburnerGold
        }
        val subtitleText = when (bossRarity) {
            BossRarity.SECRET -> "${Localization.getString(languageCode, "secret_boss_warning")}${if (!bossName.isNullOrBlank()) " // $bossName" else ""}"
            BossRarity.RARE -> "${Localization.getString(languageCode, "rare_boss_warning")}${if (!bossName.isNullOrBlank()) " // $bossName" else ""}"
            BossRarity.STANDARD -> "HUGE BATTLESHIP APPROACHING"
        }

        Surface(
            color = bannerColor.copy(alpha = 0.92f * warnAlpha),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(2.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Column(
                modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Warning",
                        tint = borderColor,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (bossRarity) {
                            BossRarity.SECRET -> "SECRET ANOMALY!"
                            BossRarity.RARE -> "RARE ALERT!"
                            BossRarity.STANDARD -> "WARNING!"
                        },
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        letterSpacing = 3.sp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Warning",
                        tint = borderColor,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelLarge,
                    color = borderColor,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun BottomGameplayControls(
    engine: GameEngine,
    useTouchControls: Boolean,
    viewport: AdaptiveViewportMetrics,
    bombs: Int,
    specialMoveReady: Boolean,
    specialCooldownRemainingSec: Int,
    onTriggerBomb: () -> Unit,
    onTriggerSpecial: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (useTouchControls) {
            VirtualJoystickPad(
                onStickChanged = { nx, ny -> engine.setVirtualStickInput(nx, ny) },
                sizeDp = viewport.joystickSizeDp.dp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(
                        start = viewport.controlHorizontalMarginDp.dp,
                        bottom = viewport.controlBottomMarginDp.dp,
                    ),
            )

            TouchActionButtonsCluster(
                bombs = bombs,
                specialMoveReady = specialMoveReady,
                specialCooldownRemainingSec = specialCooldownRemainingSec,
                onPrimaryFireChanged = { pressed -> engine.setPrimaryFirePressed(pressed) },
                onTriggerBomb = onTriggerBomb,
                onTriggerSpecial = onTriggerSpecial,
                specialSizeDp = viewport.specialButtonSizeDp.dp,
                bombSizeDp = viewport.bombButtonSizeDp.dp,
                fireSizeDp = viewport.fireButtonSizeDp.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(
                        end = viewport.controlHorizontalMarginDp.dp,
                        bottom = viewport.controlBottomMarginDp.dp,
                    ),
            )
        } else {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                // Special Move Button
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val canSpecial = specialMoveReady
                    Surface(
                        onClick = onTriggerSpecial,
                        enabled = canSpecial,
                        shape = CircleShape,
                        color = if (canSpecial) ArcadeCyan.copy(alpha = 0.90f) else CockpitSurface.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = 2.dp,
                            color = if (canSpecial) RadarEmerald else CockpitBorder,
                        ),
                        modifier = Modifier
                            .size(60.dp)
                            .alpha(if (canSpecial) 1f else 0.5f)
                            .testTag("special_move_button"),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FlashOn,
                                contentDescription = "Activate Special Move",
                                tint = if (canSpecial) CockpitBlack else TextSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = if (canSpecial) "SPECIAL" else "${specialCooldownRemainingSec}s",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (canSpecial) CockpitBlack else TextPrimary,
                            )
                        }
                    }
                }

                // Bomb Button & Pips
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(bottom = 6.dp),
                    ) {
                        for (i in 0 until bombs) {
                            Box(
                                modifier = Modifier
                                    .size(width = 10.dp, height = 5.dp)
                                    .background(AfterburnerGold, RoundedCornerShape(2.dp)),
                            )
                        }
                    }
                    val canBomb = bombs > 0
                    Surface(
                        onClick = onTriggerBomb,
                        enabled = canBomb,
                        shape = CircleShape,
                        color = if (canBomb) AlertCrimson.copy(alpha = 0.90f) else CockpitSurface.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = 2.dp,
                            color = if (canBomb) AfterburnerGold else CockpitBorder,
                        ),
                        modifier = Modifier
                            .size(60.dp)
                            .alpha(if (canBomb) 1f else 0.5f)
                            .testTag("bomb_button"),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = "Activate Special Bomb",
                                tint = if (canBomb) AfterburnerGold else TextSecondary,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = "BOMB",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArcadePlayfieldCanvas(
    engine: GameEngine,
    scale: Float,
    canvasWidthDp: Dp,
    canvasHeightDp: Dp,
) {
    Box(
        modifier = Modifier
            .size(width = canvasWidthDp, height = canvasHeightDp)
            .border(1.dp, CockpitBorder.copy(alpha = 0.6f))
            .clipToBounds(),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            withTransform({
                scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            }) {
                engine.renderToCanvas(this)
            }
        }
    }
}

@Composable
private fun DesktopLeftTelemetryRail(
    hud: HudSnapshot,
    showTrophyHud: Boolean,
    trophyTarget: com.example.game.model.AchievementStatus?,
    trophySummary: com.example.game.model.TrophySummary,
    trackedTrophyId: String,
    onOpenTrophyGuide: () -> Unit,
    onTriggerPracticeBoss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Primary Combat Telemetry Card
        Surface(
            color = CockpitSurface.copy(alpha = 0.88f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CockpitBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "1UP SCORE",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeCyan,
                    )
                    val rankColor = rankGradeColor(hud.pilotRank)
                    Surface(
                        color = rankColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, rankColor.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = "RANK ${hud.pilotRank}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = rankColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                Text(
                    text = hud.score.toString().padStart(7, '0'),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                )

                if (hud.comboCount > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "CHAIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                        Text(
                            text = "x${hud.comboCount}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = AfterburnerGold,
                            modifier = Modifier.testTag("hud_combo_multiplier"),
                        )
                    }
                    if (hud.comboTimeFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(CockpitBlack, RoundedCornerShape(2.dp)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(hud.comboTimeFraction.coerceIn(0f, 1f))
                                    .height(4.dp)
                                    .background(AfterburnerGold, RoundedCornerShape(2.dp)),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CountryFlag(
                        country = hud.jetType.country,
                        width = 20.dp,
                        height = 14.dp,
                    )
                    Text(
                        text = hud.jetType.callsign,
                        style = MaterialTheme.typography.labelLarge,
                        color = hud.jetType.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Flight,
                            contentDescription = "Lives remaining",
                            tint = hud.jetType.accentColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (hud.lives > 0) {
                                if (hud.mode == GameMode.ENDLESS) "1 LIFE" else "×${hud.lives}"
                            } else {
                                "0 LIVES"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                hud.lives <= 0 -> AlertCrimson
                                hud.mode == GameMode.ENDLESS -> AlertCrimson
                                hud.lives >= MAX_LIVES -> AfterburnerGold
                                else -> TextPrimary
                            },
                            modifier = Modifier.testTag("hud_lives_count"),
                        )
                    }
                    Text(
                        text = if (hud.powerRemainingSec > 0) {
                            "PWR LV${hud.powerLevel} (${hud.powerRemainingSec}s)"
                        } else {
                            "PWR LV${hud.powerLevel}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (hud.powerLevel >= 4) AfterburnerGold else RadarEmerald,
                        modifier = Modifier.testTag("hud_power_status"),
                    )
                    Text(
                        text = "GRZ ${hud.grazeCount}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (hud.grazeCount > 0) ArcadeCyan else TextSecondary,
                        modifier = Modifier.testTag("hud_graze_count"),
                    )
                }

                // Shield Segments
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "SHIELD",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = if (hud.shield > 0) ArcadeCyan else AlertCrimson,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.testTag("hud_shield_pips"),
                    ) {
                        val shieldColor = when {
                            hud.shield <= 0 -> AlertCrimson
                            hud.shield == 1 -> AfterburnerGold
                            else -> ArcadeCyan
                        }
                        for (i in 1..hud.maxShield.coerceAtLeast(1)) {
                            Box(
                                modifier = Modifier
                                    .size(width = 14.dp, height = 6.dp)
                                    .background(
                                        color = if (i <= hud.shield) shieldColor else CockpitBlack,
                                        shape = RoundedCornerShape(2.dp),
                                    )
                                    .border(
                                        width = 0.5.dp,
                                        color = if (i <= hud.shield) shieldColor else CockpitBorder,
                                        shape = RoundedCornerShape(2.dp),
                                    ),
                            )
                        }
                    }
                }

                // Special Generator Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "GEN",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = PlasmaViolet,
                    )
                    val genFill =
                        if (hud.specialMoveReady) 1f else (1f - hud.specialMoveCooldownFraction).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .background(CockpitBlack, RoundedCornerShape(3.dp))
                            .border(0.5.dp, CockpitBorder, RoundedCornerShape(3.dp)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(genFill)
                                .height(6.dp)
                                .background(
                                    color = if (hud.specialMoveReady) RadarEmerald else PlasmaViolet,
                                    shape = RoundedCornerShape(3.dp),
                                ),
                        )
                    }
                }
            }
        }

        // Sector / Mode Telemetry Card
        Surface(
            color = CockpitCard.copy(alpha = 0.88f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, hud.campaign.accentColor.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = when (hud.mode) {
                        GameMode.ENDLESS -> "ENDLESS SURVIVAL"
                        GameMode.TRAINING -> "TRAINING // ${hud.trainingDrill.title}"
                        GameMode.ARCADE -> "${hud.campaign.title} • STG ${hud.stageNumber}/1000"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = when (hud.mode) {
                        GameMode.ENDLESS -> AfterburnerGold
                        GameMode.TRAINING -> RadarEmerald
                        GameMode.ARCADE -> hud.campaign.accentColor
                    },
                )
                Text(
                    text = hud.stageTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (hud.mode == GameMode.ENDLESS) {
                    Text(
                        text = "WAVE ${hud.endlessWave} • LOOP ${hud.endlessLoop}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeCyan,
                        modifier = Modifier.testTag("hud_endless_wave"),
                    )
                } else if (hud.mode == GameMode.TRAINING) {
                    Text(
                        text = "DPS ${hud.dpsEstimate}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = RadarEmerald,
                        modifier = Modifier.testTag("hud_training_dps"),
                    )
                    if (hud.phase in setOf(PlayPhase.STAGE_INTRO, PlayPhase.WAVE_COMBAT) && hud.bossName == null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            onClick = onTriggerPracticeBoss,
                            color = AlertCrimson.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, AfterburnerGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .testTag("training_spawn_boss_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "SPAWN BOSS NOW",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AfterburnerGold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated Set Piece Alert Ribbon
        AnimatedVisibility(
            visible = !hud.activeSetPieceBanner.isNullOrBlank() && hud.phase == PlayPhase.WAVE_COMBAT,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Surface(
                color = CockpitBlack.copy(alpha = 0.88f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.2.dp, AfterburnerGold.copy(alpha = 0.85f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hud_set_piece_banner"),
            ) {
                Text(
                    text = hud.activeSetPieceBanner ?: "",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = AfterburnerGold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                )
            }
        }

        // Boss Health Bar Card
        AnimatedVisibility(
            visible = hud.bossName != null &&
                (hud.phase == PlayPhase.BOSS_BATTLE || hud.phase == PlayPhase.BOSS_EXPLODING),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            val desktopRarityColor = when (hud.bossRarity) {
                BossRarity.SECRET -> PlasmaViolet
                BossRarity.RARE -> AfterburnerGold
                BossRarity.STANDARD -> AlertCrimson
            }
            Surface(
                color = Color(0xDE0B1222),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.2.dp, desktopRarityColor.copy(alpha = 0.88f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = hud.bossName ?: "",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            if (hud.bossRarity != BossRarity.STANDARD) {
                                append(hud.bossRarity.name)
                                append(" • ")
                            }
                            append(if (hud.bossPhase >= 2) "PHASE 2 // OVERDRIVE" else "PHASE 1")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = if (hud.bossPhase >= 2) AfterburnerGold else desktopRarityColor,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .background(CockpitBlack, RoundedCornerShape(5.dp))
                            .border(1.dp, CockpitBorder, RoundedCornerShape(5.dp)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hud.bossHpFraction)
                                .height(10.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        if (hud.bossPhase >= 2) {
                                            listOf(AlertCrimson, Color(0xFFFF6D00), AfterburnerGold)
                                        } else {
                                            listOf(Color(0xFFE11D48), AlertCrimson, Color(0xFFFF6D00))
                                        }
                                    ),
                                    RoundedCornerShape(5.dp),
                                ),
                        )
                    }
                }
            }
        }

        // Trophy Obtain Tracker
        if (showTrophyHud && trophyTarget != null &&
            hud.phase in setOf(
                PlayPhase.STAGE_INTRO,
                PlayPhase.WAVE_COMBAT,
                PlayPhase.BOSS_WARNING,
                PlayPhase.BOSS_BATTLE,
                PlayPhase.BOSS_EXPLODING,
            )
        ) {
            TrophyHudOverlay(
                targetStatus = trophyTarget,
                summary = trophySummary,
                isPinned = trackedTrophyId == trophyTarget.achievement.id,
                onOpenGuide = onOpenTrophyGuide,
            )
        }
    }
}

@Composable
private fun DesktopRightCommandRail(
    hud: HudSnapshot,
    measuredFps: Int,
    targetFps: Int,
    isMuted: Boolean,
    musicStyle: MusicStyle,
    mouseHoverSteer: Boolean,
    autoFireEnabled: Boolean,
    movementSensitivity: Float,
    isDesktopMode: Boolean,
    languageCode: String = "en",
    onToggleTargetFps: () -> Unit,
    onToggleMute: () -> Unit,
    onCycleMusicStyle: () -> Unit,
    onMouseHoverSteerChanged: (Boolean) -> Unit,
    onAutoFireChanged: (Boolean) -> Unit,
    onPauseClick: () -> Unit,
    onTriggerBomb: () -> Unit,
    onTriggerSpecial: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // TOP Score + FPS + Pause Header Row
        Surface(
            color = CockpitSurface.copy(alpha = 0.88f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CockpitBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = Localization.getString(languageCode, "top_score"),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = AfterburnerGold,
                        )
                        Text(
                            text = hud.topScore.toString().padStart(7, '0'),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AfterburnerGold,
                        )
                    }
                    Surface(
                        onClick = onToggleTargetFps,
                        color = CockpitBlack,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            when (targetFps) {
                                120 -> ArcadeCyan.copy(alpha = 0.8f)
                                60 -> RadarEmerald.copy(alpha = 0.7f)
                                else -> AfterburnerGold.copy(alpha = 0.7f)
                            },
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .testTag("hud_fps_toggle_button"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "$measuredFps",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = when (targetFps) {
                                    120 -> ArcadeCyan
                                    60 -> RadarEmerald
                                    else -> AfterburnerGold
                                },
                            )
                            Text(
                                text = "FPS [F]",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = TextSecondary,
                            )
                        }
                    }
                }

                Surface(
                    onClick = onPauseClick,
                    color = CockpitCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ArcadeCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .testTag("game_pause_button"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = "Pause game",
                            tint = ArcadeCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${Localization.getString(languageCode, "pause")} [ESC]",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                        )
                    }
                }
            }
        }

        // Quick Weapon Triggers (Bomb + Special)
        Surface(
            color = CockpitCard.copy(alpha = 0.88f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CockpitBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "ORDNANCE & SYSTEMS",
                    style = MaterialTheme.typography.labelSmall,
                    color = AfterburnerGold,
                )

                val canBomb = hud.bombs > 0
                Surface(
                    onClick = onTriggerBomb,
                    enabled = canBomb,
                    color = if (canBomb) AlertCrimson.copy(alpha = 0.85f) else CockpitBlack,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, if (canBomb) AfterburnerGold else CockpitBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .alpha(if (canBomb) 1f else 0.55f)
                        .pointerHoverIcon(if (canBomb) PointerIcon.Hand else PointerIcon.Default)
                        .testTag("bomb_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = "Activate Special Bomb",
                                tint = if (canBomb) AfterburnerGold else TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${Localization.getString(languageCode, "hud_bombs")} ×${hud.bombs}",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                        }
                        Text(
                            text = "[X / RMB]",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = AfterburnerGold,
                        )
                    }
                }

                val canSpecial = hud.specialMoveReady
                Surface(
                    onClick = onTriggerSpecial,
                    enabled = canSpecial,
                    color = if (canSpecial) ArcadeCyan.copy(alpha = 0.85f) else CockpitBlack,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, if (canSpecial) RadarEmerald else CockpitBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .alpha(if (canSpecial) 1f else 0.55f)
                        .pointerHoverIcon(if (canSpecial) PointerIcon.Hand else PointerIcon.Default)
                        .testTag("special_move_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.FlashOn,
                                contentDescription = "Activate Special Move",
                                tint = if (canSpecial) CockpitBlack else TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (canSpecial) Localization.getString(languageCode, "special_ready") else "${Localization.getString(languageCode, "charge_prefix")} ${hud.specialCooldownRemainingSec}s",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (canSpecial) CockpitBlack else TextPrimary,
                            )
                        }
                        Text(
                            text = "[C / MMB]",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = if (canSpecial) CockpitBlack else ArcadeCyan,
                        )
                    }
                }
            }
        }

        // Quick PC Controls & Audio Toggles
        Surface(
            color = CockpitSurface.copy(alpha = 0.88f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ArcadeCyan.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (isDesktopMode) Localization.getString(languageCode, "windows_pc_flight_deck") else Localization.getString(languageCode, "desktop_controls"),
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcadeCyan,
                )

                Surface(
                    onClick = { onMouseHoverSteerChanged(!mouseHoverSteer) },
                    color = if (mouseHoverSteer) ArcadeCyan.copy(alpha = 0.16f) else CockpitBlack,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (mouseHoverSteer) ArcadeCyan else CockpitBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.GpsFixed,
                                contentDescription = "Toggle mouse hover steer",
                                tint = if (mouseHoverSteer) ArcadeCyan else TextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (mouseHoverSteer) Localization.getString(languageCode, "hover_steer_on") else Localization.getString(languageCode, "drag_steer"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (mouseHoverSteer) ArcadeCyan else TextPrimary,
                            )
                        }
                        Text("[H]", style = MaterialTheme.typography.labelSmall, color = AfterburnerGold)
                    }
                }

                Surface(
                    onClick = { onAutoFireChanged(!autoFireEnabled) },
                    color = if (autoFireEnabled) RadarEmerald.copy(alpha = 0.16f) else AfterburnerGold.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (autoFireEnabled) RadarEmerald else AfterburnerGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (autoFireEnabled) Localization.getString(languageCode, "auto_fire_on") else Localization.getString(languageCode, "manual_fire"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (autoFireEnabled) RadarEmerald else AfterburnerGold,
                        )
                        Text(
                            text = if (autoFireEnabled) "AUTO" else "LMB/SPC",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = TextSecondary,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        onClick = onToggleMute,
                        color = CockpitBlack,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CockpitBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Toggle mute",
                                tint = if (isMuted) TextSecondary else ArcadeCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("[M]", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }

                    Surface(
                        onClick = onCycleMusicStyle,
                        color = CockpitBlack,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CockpitBorder),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = "Cycle music style",
                                tint = if (musicStyle == MusicStyle.OFF) TextSecondary else AfterburnerGold,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = musicStyle.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Speed,
                            contentDescription = null,
                            tint = ArcadeCyan,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = Localization.getString(languageCode, "sensitivity_wheel"),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = TextSecondary,
                        )
                    }
                    Text(
                        text = "%.1fx".format(movementSensitivity),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ArcadeCyan,
                    )
                }

                Text(
                    text = Localization.getString(languageCode, "desktop_move_hint"),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                    color = TextSecondary,
                )
            }
        }
    }
}

