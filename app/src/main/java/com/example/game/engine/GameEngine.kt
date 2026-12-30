package com.example.game.engine

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.audio.ArcadeSoundEngine
import com.example.game.model.ActiveBombEffect
import com.example.game.model.BombPattern
import com.example.game.model.BossKind
import com.example.game.model.BossRarity
import com.example.game.model.BossState
import com.example.game.model.BossTurret
import com.example.game.model.BulletEntity
import com.example.game.model.CampaignPack
import com.example.game.model.BulletKind
import com.example.game.model.CloudProp
import com.example.game.model.EnemyBehavior
import com.example.game.model.EnemyEntity
import com.example.game.model.EnemyKind
import com.example.game.model.FloatingTextEntity
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.GraphicsSettings
import com.example.game.model.GroundEnemyUnit
import com.example.game.model.GroundProp
import com.example.game.model.HudSnapshot
import com.example.game.model.INITIAL_LIVES
import com.example.game.model.JetType
import com.example.game.model.MAX_LIVES
import com.example.game.model.SpecialMoveStyle
import com.example.game.model.grantsPowerOnSpecial
import com.example.game.model.specialMoveName
import com.example.game.model.specialMoveStyle
import com.example.game.model.ParticleEntity
import com.example.game.model.PickupEntity
import com.example.game.model.PickupKind
import com.example.game.model.PlayPhase
import com.example.game.model.PlayerState
import com.example.game.model.StageLengthClass
import com.example.game.model.StageTheme
import com.example.game.model.TrainingDrill
import com.example.game.model.TrailStyle
import com.example.game.model.BulletVisualStyle
import com.example.game.model.WORLD_HEIGHT
import com.example.game.model.WORLD_WIDTH
import com.example.game.model.WeaponPattern
import com.example.game.model.combatStyle
import com.example.game.model.computePilotRank
import com.example.game.sprites.EnemyOverlayKind
import com.example.game.sprites.EnemySilhouette
import com.example.game.sprites.EnemyVisualCatalog
import com.example.game.sprites.SpriteAtlas
import com.example.game.sprites.TerrainDetailAtlas
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
    private val soundEngine: ArcadeSoundEngine,
    private val onScoreOrProgress: (score: Int, stageCleared: Int?) -> Unit,
    private val onEndlessProgress: (score: Int, wave: Int) -> Unit = { _, _ -> },
    private val onRunFinished: (HudSnapshot) -> Unit = {},
    private val onCampaignStageCleared: (campaign: CampaignPack, stageCleared: Int) -> Unit = { _, _ -> },
    private val onCombatTelemetryDelta: (
        enemiesDelta: Int,
        bombsDelta: Int,
        medalsDelta: Int,
        bossesDelta: Int,
        specialsDelta: Int,
        scoreDelta: Int,
        peakCombo: Int,
        noMissClear: Boolean,
        jetId: String,
        incrementSortie: Boolean,
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    private val onSpecialTelemetryDelta: (
        rareDelta: Int,
        secretDelta: Int,
        turretsDelta: Int,
        maxPowerDelta: Int,
    ) -> Unit = { _, _, _, _ -> },
) {
    // Incremented every frame to drive Canvas redraw cleanly without allocating Compose UI trees.
    var frameTick by mutableLongStateOf(0L)
        private set

    private var gameMode = GameMode.ARCADE
    private var trainingDrill = TrainingDrill.WAVE_PACING
    private var campaign = CampaignPack.VERDANT_SHIELD
    private var currentStageNumber = 1
    private var currentStageLengthClass = StageLengthClass.STANDARD
    private var currentStageDurationSec = StageScript.STAGE_DURATION_SEC
    private var activeSetPieceBanner: String? = null
    private var setPieceBannerTimer = 0f
    private var galagaHoldActive = false
    private var stageTheme = StageTheme.FOREST_COAST
    private var jetType = JetType.EAGLE
    private var phase = PlayPhase.STAGE_INTRO
    private var phaseBeforePause = PlayPhase.WAVE_COMBAT
    private var endlessWave = 1
    private var endlessLoop = 1
    private var endlessNextWaveTimer = 0f
    private var movementSensitivity = 1.0f
    private var manualFireMode = false
    private var autoFireEnabled = true
    private var isPrimaryFirePressed = false
    private var virtualStickX = 0f
    private var virtualStickY = 0f
    private var hardwareStickX = 0f
    private var hardwareStickY = 0f
    private var keyboardMoveX = 0f
    private var keyboardMoveY = 0f
    private var isHardwareFirePressed = false
    private var isMouseFirePressed = false
    private var isPrecisionModeHeld = false
    private var mouseTargetX: Float? = null
    private var mouseTargetY: Float? = null
    private var wasStickOrMouseTargetActive = false
    private var graphicsSettings = GraphicsSettings()
    private var bossEscortTimer = 0f
    private var pendingBossKind: BossKind? = null
    private var nextBossOverrideForTest: BossKind? = null

    fun setGraphicsSettings(settings: GraphicsSettings) {
        graphicsSettings = settings
        trimParticlesIfNeeded()
    }

    private fun activeFilterQuality(): FilterQuality = when (graphicsSettings.quality) {
        GraphicsQuality.LOW -> FilterQuality.Low
        GraphicsQuality.MEDIUM -> FilterQuality.Medium
        GraphicsQuality.HIGH, GraphicsQuality.ULTRA -> FilterQuality.High
    }

    private fun activeParticleCap(): Int = when (graphicsSettings.quality) {
        GraphicsQuality.LOW -> 96
        GraphicsQuality.MEDIUM -> 160
        GraphicsQuality.HIGH -> 240
        GraphicsQuality.ULTRA -> 320
    }

    private fun trimParticlesIfNeeded() {
        val cap = activeParticleCap()
        val excess = particles.size - cap
        if (excess > 0) {
            particles.subList(0, excess).clear()
        }
    }

    internal fun getGraphicsSettingsForTest(): GraphicsSettings = graphicsSettings
    internal fun activeParticleCountForTest(): Int = particles.size
    internal fun activeParticleCapForTest(): Int = activeParticleCap()
    internal fun activeFilterQualityForTest(): FilterQuality = activeFilterQuality()

    internal fun setNextBossOverrideForTest(kind: BossKind?) {
        nextBossOverrideForTest = kind
    }

    fun setMovementSensitivity(sensitivity: Float) {
        movementSensitivity = sensitivity.coerceIn(0.5f, 2.5f)
    }

    fun setTouchControlsEnabled(enabled: Boolean) {
        manualFireMode = enabled
        if (!enabled) {
            isPrimaryFirePressed = false
            virtualStickX = 0f
            virtualStickY = 0f
            if (hardwareStickX == 0f && hardwareStickY == 0f && keyboardMoveX == 0f && keyboardMoveY == 0f && player.bankTilt != 0) {
                player = player.copy(bankTilt = 0)
            }
        }
    }

    fun setAutoFireEnabled(enabled: Boolean) {
        autoFireEnabled = enabled
    }

    fun isAutoFireEnabled(): Boolean = autoFireEnabled

    fun setPrimaryFirePressed(pressed: Boolean) {
        isPrimaryFirePressed = pressed
    }

    fun setVirtualStickInput(nx: Float, ny: Float) {
        virtualStickX = nx.coerceIn(-1f, 1f)
        virtualStickY = ny.coerceIn(-1f, 1f)
        if (virtualStickX == 0f && virtualStickY == 0f &&
            hardwareStickX == 0f && hardwareStickY == 0f &&
            keyboardMoveX == 0f && keyboardMoveY == 0f &&
            player.bankTilt != 0
        ) {
            player = player.copy(bankTilt = 0)
        }
    }

    fun setHardwareStickInput(nx: Float, ny: Float) {
        hardwareStickX = nx.coerceIn(-1f, 1f)
        hardwareStickY = ny.coerceIn(-1f, 1f)
        if (hardwareStickX != 0f || hardwareStickY != 0f) {
            mouseTargetX = null
            mouseTargetY = null
        }
    }

    fun setKeyboardMoveInput(kx: Float, ky: Float) {
        keyboardMoveX = kx.coerceIn(-1f, 1f)
        keyboardMoveY = ky.coerceIn(-1f, 1f)
        if (keyboardMoveX != 0f || keyboardMoveY != 0f) {
            mouseTargetX = null
            mouseTargetY = null
        }
    }

    fun setHardwareFirePressed(pressed: Boolean) {
        isHardwareFirePressed = pressed
    }

    fun setMouseFirePressed(pressed: Boolean) {
        isMouseFirePressed = pressed
    }

    fun setPrecisionModeHeld(held: Boolean) {
        isPrecisionModeHeld = held
    }

    fun setMouseTargetWorld(worldX: Float?, worldY: Float?) {
        if (worldX == null || worldY == null) {
            mouseTargetX = null
            mouseTargetY = null
        } else {
            mouseTargetX = worldX.coerceIn(20f, WORLD_WIDTH - 20f)
            mouseTargetY = worldY.coerceIn(48f, WORLD_HEIGHT - 36f)
        }
    }

    fun clearAllExternalInputs() {
        virtualStickX = 0f
        virtualStickY = 0f
        hardwareStickX = 0f
        hardwareStickY = 0f
        keyboardMoveX = 0f
        keyboardMoveY = 0f
        isPrimaryFirePressed = false
        isHardwareFirePressed = false
        isMouseFirePressed = false
        isPrecisionModeHeld = false
        mouseTargetX = null
        mouseTargetY = null
        wasStickOrMouseTargetActive = false
        if (player.bankTilt != 0) {
            player = player.copy(bankTilt = 0)
        }
    }

    private var player = PlayerState()
    private var score = 0
    private var topScore = 50000
    private var combatScore = 0
    private var medalScore = 0
    private var cancelBonusScore = 0
    private var grazeCount = 0
    private var grazeBonusScore = 0
    private var clearBonusScore = 0
    private var damageRollAccum = 0
    private var damageRollWindowSec = 0f
    private var dpsEstimate = 0
    private val shrapnelSpawnBuffer = ArrayList<BulletEntity>(16)
    private var comboCount = 0
    private var maxCombo = 0
    private var comboTimer = 0f
    private var enemiesDestroyed = 0
    private var medalsCollected = 0
    private var bombsUsed = 0
    private var specialsUsed = 0
    private var bossesDefeated = 0
    private var rareEnemiesDefeated = 0
    private var secretEnemiesDefeated = 0
    private var turretsDestroyed = 0
    private var maxPowerReachedCount = 0
    private var reportedEnemies = 0
    private var reportedMedals = 0
    private var reportedBombs = 0
    private var reportedSpecials = 0
    private var reportedBosses = 0
    private var reportedRareEnemies = 0
    private var reportedSecretEnemies = 0
    private var reportedTurrets = 0
    private var reportedMaxPowerCount = 0
    private var reportedScore = 0
    private var noMissStage = true

    private var stageTime = 0f
    private var phaseTimer = 0f
    private var animClock = 0f
    private var scrollOffset = 0f
    private var worldScrollY = 0f
    private var screenShakeTimer = 0f
    private var screenShakeIntensity = 0f
    private var screenFlashAlpha = 0f
    private val aircraftShadowFilter = ColorFilter.tint(Color(0x5A030710), BlendMode.SrcIn)
    private val aircraftPenumbraFilter = ColorFilter.tint(Color(0x2602050C), BlendMode.SrcIn)
    private val aircraftShadowBlinkerFilter = ColorFilter.tint(Color(0x2A030710), BlendMode.SrcIn)

    // Pre-allocated render caches for zero-allocation 120 FPS Canvas drawing
    private val stageBgBrushes: Map<StageTheme, Brush> = StageTheme.entries.associateWith { theme ->
        Brush.verticalGradient(
            listOf(theme.bgTop, theme.bgBottom, theme.gridAccent.copy(alpha = 0.5f), theme.bgBottom)
        )
    }
    private val riverBankPath = Path()
    private val riverPath = Path()
    private val waterShorePath = Path()
    private val waterFoamPath = Path()
    private val waterShallowPath = Path()
    private val waterDeepPath = Path()
    private val dunePath = Path()
    private val ridgePath = Path()
    private val sunbeamPath = Path()
    private val shieldHexPath = Path()
    private val waterStepCount = 48
    private val waterYBuf = FloatArray(waterStepCount)
    private val waterCxBuf = FloatArray(waterStepCount)
    private val waterHalfWBuf = FloatArray(waterStepCount)
    private val waterOceanBuf = FloatArray(waterStepCount)
    private val waterDeepBrushes: Map<StageTheme, Brush> = StageTheme.entries.associateWith { theme ->
        Brush.verticalGradient(
            colors = listOf(theme.waterDeepTop, theme.waterDeepBottom),
        )
    }
    private val sunbeamBrushes: Map<StageTheme, Brush> = StageTheme.entries.associateWith { theme ->
        Brush.linearGradient(
            colors = listOf(
                theme.sunbeamTop.copy(alpha = 0.11f),
                theme.sunbeamMid.copy(alpha = 0.048f),
                Color.Transparent,
            ),
            start = Offset(0f, 0f),
            end = Offset(WORLD_WIDTH * 0.85f, WORLD_HEIGHT * 0.72f),
        )
    }
    private val biomeAtmosphereRimBrushes: Map<StageTheme, Brush> = StageTheme.entries.associateWith { theme ->
        val alpha = if (theme.baseTileType == 2) 0.40f else if (theme.baseTileType == 1) 0.30f else 0.34f
        Brush.radialGradient(
            colors = listOf(Color.Transparent, theme.rimTint.copy(alpha = alpha)),
            center = Offset(WORLD_WIDTH * 0.5f, WORLD_HEIGHT * 0.48f),
            radius = WORLD_HEIGHT * 0.62f,
        )
    }

    private val stroke16 = Stroke(width = 1.6f)
    private val stroke18 = Stroke(width = 1.8f)
    private val stroke20 = Stroke(width = 2.0f)
    private val stroke30 = Stroke(width = 3.0f)
    private val stroke35 = Stroke(width = 3.5f)
    private val stroke80 = Stroke(width = 8.0f)
    private val ridgeOuterEmeraldStroke = Stroke(width = 86f, cap = StrokeCap.Round)
    private val ridgeInnerEmeraldStroke = Stroke(width = 48f, cap = StrokeCap.Round)
    private val riverBankOuterStroke = Stroke(width = 78f, cap = StrokeCap.Round)
    private val riverBankInnerStroke = Stroke(width = 62f, cap = StrokeCap.Round)
    private val riverCoreStroke = Stroke(width = 44f, cap = StrokeCap.Round)
    private val riverDeepStroke = Stroke(width = 22f, cap = StrokeCap.Round)
    private val ridgeOuterDesertStroke = Stroke(width = 82f, cap = StrokeCap.Round)
    private val ridgeInnerDesertStroke = Stroke(width = 40f, cap = StrokeCap.Round)
    private val duneOuterStroke = Stroke(width = 18f, cap = StrokeCap.Round)
    private val duneInnerStroke = Stroke(width = 5f, cap = StrokeCap.Round)
    private val magmaOuterStroke = Stroke(width = 60f, cap = StrokeCap.Round)
    private val magmaMidStroke = Stroke(width = 38f, cap = StrokeCap.Round)
    private val magmaCoreStroke = Stroke(width = 14f, cap = StrokeCap.Round)
    private val citadelRivetXs = floatArrayOf(36f, 108f, 180f, 252f, 324f)
    private val gantryPylonXs = floatArrayOf(36f, WORLD_WIDTH - 36f)
    private val infantryOffsets = arrayOf(Offset(-9f, -4f), Offset(9f, -4f), Offset(0f, 6f))
    private val wingmanOffsets = floatArrayOf(-44f, 44f)
    private val bossSideOffsets = floatArrayOf(-48f, 48f)
    private val enemyTwinJetOffsets = floatArrayOf(-7f, 7f)
    private val bomberEngineOffsets = floatArrayOf(-21f, -11f, 11f, 21f)
    private val cruiserTurretOffsets = floatArrayOf(-22f, 18f)
    private val wingmanFanOffsets = floatArrayOf(-44f, 0f, 44f)
    private val spreadAngles3Wide = floatArrayOf(-0.22f, 0f, 0.22f)
    private val spreadAngles5Wide = floatArrayOf(-0.34f, -0.17f, 0f, 0.17f, 0.34f)
    private val spreadAngles3Tight = floatArrayOf(-0.18f, 0f, 0.18f)
    private val spreadAngles3Mid = floatArrayOf(-0.20f, 0f, 0.20f)
    private val spreadAngles3V = floatArrayOf(-0.26f, 0f, 0.26f)
    private val medalBurstVx = floatArrayOf(-150f, 150f)
    private val cachedRingStrokes = Array(49) { idx -> Stroke(width = idx * 0.5f) }
    private fun cachedStroke(width: Float): Stroke {
        val bucket = (width * 2f).roundToInt().coerceIn(1, cachedRingStrokes.lastIndex)
        return cachedRingStrokes[bucket]
    }
    private val speedMoteColor = Color(0xFFE0F2FE).copy(alpha = 0.20f)
    private val enemyThrusterOuterColor = Color(0xFFFF6D00).copy(alpha = 0.56f)
    private val enemyPlasmaOuterColor = Color(0xFFE040FB).copy(alpha = 0.54f)
    private val enemyThrusterCoreColor = Color(0xFFFFEA00).copy(alpha = 0.92f)
    private val enemyCyanCoreColor = Color(0xFF00E5FF).copy(alpha = 0.90f)
    private val rotorDiscColor = Color(0xFFE2E8F0).copy(alpha = 0.24f)
    private val rotorBladeGlintColor = Color.White.copy(alpha = 0.48f)
    private val wakeLineColor = Color(0xFFA5F3FC).copy(alpha = 0.58f)
    private val enemyHpTrackColor = Color.Black.copy(alpha = 0.65f)
    private val enemyHpBarColor = Color(0xFFFF3D00)
    private val waterCausticColor = Color(0xFFBAE6FD).copy(alpha = 0.24f)
    private val waterFoamSpecColor = Color.White.copy(alpha = 0.44f)
    private val playerPlumeHaloColor = Color(0xFFFF5722).copy(alpha = 0.28f)
    private val playerPlumeMidColor = Color(0xFFFFB300).copy(alpha = 0.95f)
    private val playerPlumeCoreColor = Color(0xFF00E5FF)
    private val playerShockDiamondColor = Color(0xFFE0F7FA).copy(alpha = 0.90f)
    private val muzzleBurstHaloColor = Color(0xFFFFFDE7).copy(alpha = 0.50f)
    private val navPortColor = Color(0xFFFF1744)
    private val navStarboardColor = Color(0xFF00E676)
    private val navStrobeWhite = Color(0xFFFFFFFF)
    private val cockpitSpecularColor = Color(0xFFE0F7FA).copy(alpha = 0.72f)
    private val waterMirrorColor = Color(0xFFE0F2FE).copy(alpha = 0.16f)
    private val rareBossAuraColor = Color(0xFFFF1744).copy(alpha = 0.42f)
    private val secretBossAuraColor = Color(0xFFE040FB).copy(alpha = 0.48f)
    private val roadCurbColor = Color(0xFF292524)
    private val secretHexPath = Path()
    private val vignetteTopBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF030712).copy(alpha = 0.42f), Color.Transparent),
        startY = 0f,
        endY = 74f,
    )
    private val vignetteBottomBrush = Brush.verticalGradient(
        colors = listOf(Color.Transparent, Color(0xFF030712).copy(alpha = 0.46f)),
        startY = WORLD_HEIGHT - 84f,
        endY = WORLD_HEIGHT,
    )
    private val floatingTextFillPaint by lazy(LazyThreadSafetyMode.NONE) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 12.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }
    private val floatingTextStrokePaint by lazy(LazyThreadSafetyMode.NONE) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 12.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeWidth = 3.2f
            color = 0xFF060A14.toInt()
        }
    }

    private var nextEntityId = 1
    private var pendingWaves: MutableList<WaveEvent> = mutableListOf()

    private val enemies = mutableListOf<EnemyEntity>()
    private val playerBullets = mutableListOf<BulletEntity>()
    private val enemyBullets = mutableListOf<BulletEntity>()
    private val pickups = mutableListOf<PickupEntity>()
    private val particles = mutableListOf<ParticleEntity>()
    private val floatingTexts = mutableListOf<FloatingTextEntity>()
    private val groundProps = mutableListOf<GroundProp>()
    private val groundEnemies = mutableListOf<GroundEnemyUnit>()
    private val clouds = mutableListOf<CloudProp>()

    private var boss: BossState? = null
    private var activeBomb: ActiveBombEffect? = null
    private var activeSpecial: ActiveSpecialEffect? = null
    private var specialMoveCooldown = 0f
    private var empFreezeTimer = 0f
    private var bossDeathExplosionTimer = 0f

    private data class ActiveSpecialEffect(
        val style: SpecialMoveStyle,
        val accentColor: Color,
        var timer: Float = 0f,
        val duration: Float = 1.5f,
        var subTickTimer: Float = 0f,
    )

    private val rng = Random(System.currentTimeMillis())

    fun startNewGame(
        selectedJet: JetType,
        startStage: Int,
        currentTopScore: Int,
        preservePlayerProgression: Boolean = false,
        mode: GameMode = GameMode.ARCADE,
        campaign: CampaignPack = CampaignPack.VERDANT_SHIELD,
        trainingDrill: TrainingDrill = TrainingDrill.WAVE_PACING,
    ) {
        gameMode = mode
        this.trainingDrill = trainingDrill
        jetType = selectedJet
        this.campaign = campaign
        currentStageNumber = if (mode == GameMode.ENDLESS) {
            1
        } else {
            startStage.coerceIn(1, CampaignPack.STAGES_PER_CAMPAIGN)
        }
        val stageSpec = StageScript.buildStageSpec(currentStageNumber, campaign)
        currentStageLengthClass = stageSpec.lengthClass
        currentStageDurationSec = stageSpec.durationSec
        stageTheme = if (mode == GameMode.ENDLESS) {
            StageTheme.forStage(1)
        } else {
            campaign.themeForStage(currentStageNumber)
        }
        topScore = currentTopScore

        if (!preservePlayerProgression) {
            score = 0
            combatScore = 0
            medalScore = 0
            cancelBonusScore = 0
            grazeCount = 0
            grazeBonusScore = 0
            clearBonusScore = 0
            damageRollAccum = 0
            damageRollWindowSec = 0f
            dpsEstimate = 0
            maxCombo = 0
            val initialTrainPower = if (mode == GameMode.TRAINING && trainingDrill != TrainingDrill.WAVE_PACING) 3 else 1
            player = PlayerState(
                x = WORLD_WIDTH * 0.5f,
                y = WORLD_HEIGHT * 0.80f,
                lives = if (mode == GameMode.ENDLESS) 1 else INITIAL_LIVES,
                bombs = selectedJet.startBombs,
                powerLevel = initialTrainPower,
                powerDecayTimer = if (initialTrainPower > 1) 10.0f else 0f,
                shield = selectedJet.maxShield,
                shieldRegenTimer = 0f,
                invulnTimer = 2.0f,
            )
            enemiesDestroyed = 0
            medalsCollected = 0
            bombsUsed = 0
            specialsUsed = 0
            bossesDefeated = 0
            rareEnemiesDefeated = 0
            secretEnemiesDefeated = 0
            turretsDestroyed = 0
            maxPowerReachedCount = 0
            reportedEnemies = 0
            reportedMedals = 0
            reportedBombs = 0
            reportedSpecials = 0
            reportedBosses = 0
            reportedRareEnemies = 0
            reportedSecretEnemies = 0
            reportedTurrets = 0
            reportedMaxPowerCount = 0
            reportedScore = 0
            endlessWave = 1
            endlessLoop = 1
        } else {
            player = player.copy(
                x = WORLD_WIDTH * 0.5f,
                y = WORLD_HEIGHT * 0.80f,
                shield = selectedJet.maxShield,
                shieldRegenTimer = 0f,
                invulnTimer = 2.0f,
                fireCooldown = 0f,
                bankTilt = 0,
            )
        }

        noMissStage = true
        comboCount = 0
        comboTimer = 0f
        stageTime = 0f
        activeSetPieceBanner = null
        setPieceBannerTimer = 0f
        galagaHoldActive = false
        endlessNextWaveTimer = 0f
        bossEscortTimer = 0f
        pendingBossKind = null
        screenShakeTimer = 0f
        screenFlashAlpha = 0f
        boss = null
        activeBomb = null
        activeSpecial = null
        specialMoveCooldown = 0f
        empFreezeTimer = 0f
        clearAllExternalInputs()

        enemies.clear()
        playerBullets.clear()
        shrapnelSpawnBuffer.clear()
        enemyBullets.clear()
        pickups.clear()
        particles.clear()
        floatingTexts.clear()

        if (mode == GameMode.TRAINING && trainingDrill == TrainingDrill.BOSS_SHOWDOWN) {
            pendingWaves = mutableListOf()
            phase = PlayPhase.BOSS_WARNING
            phaseTimer = 1.4f
            activeSetPieceBanner = "TRAINING // BOSS SHOWDOWN"
            setPieceBannerTimer = 2.2f
        } else {
            phase = PlayPhase.STAGE_INTRO
            phaseTimer = 1.8f
            pendingWaves = if (mode == GameMode.ENDLESS) {
                mutableListOf()
            } else {
                stageSpec.waves.toMutableList()
            }
        }
        seedBackdropProps()
        frameTick++
    }

    fun triggerPracticeBossNow() {
        if (gameMode != GameMode.TRAINING) return
        pendingWaves.clear()
        enemies.clear()
        enemyBullets.clear()
        if (boss == null && phase !in setOf(PlayPhase.BOSS_WARNING, PlayPhase.BOSS_BATTLE, PlayPhase.BOSS_EXPLODING)) {
            phase = PlayPhase.BOSS_WARNING
            phaseTimer = 1.2f
            soundEngine.playWarning()
            activeSetPieceBanner = "TRAINING // BOSS SHOWDOWN"
            setPieceBannerTimer = 2.2f
            frameTick++
        }
    }

    fun restoreSavedGame(
        selectedJet: JetType,
        stage: Int,
        endlessWave: Int,
        initialScore: Int,
        initialLives: Int,
        initialBombs: Int,
        initialPower: Int,
        currentTopScore: Int,
        mode: GameMode,
        campaign: CampaignPack,
    ) {
        startNewGame(
            selectedJet = selectedJet,
            startStage = stage,
            currentTopScore = maxOf(currentTopScore, initialScore),
            preservePlayerProgression = false,
            mode = mode,
            campaign = campaign,
        )
        score = initialScore
        combatScore = initialScore
        reportedScore = initialScore
        if (mode == GameMode.ENDLESS) {
            this.endlessWave = endlessWave
            this.endlessLoop = 1 + (endlessWave / 15)
        }
        val clampedPower = initialPower.coerceIn(1, 4)
        player = player.copy(
            lives = if (mode == GameMode.ENDLESS) 1 else initialLives.coerceIn(1, MAX_LIVES),
            bombs = initialBombs.coerceIn(0, 5),
            powerLevel = clampedPower,
            powerDecayTimer = if (clampedPower > 1) 10.0f else 0f,
            shield = selectedJet.maxShield,
            shieldRegenTimer = 0f,
        )
    }

    fun advanceToNextStage() {
        val nextStage = (currentStageNumber + 1).coerceAtMost(CampaignPack.STAGES_PER_CAMPAIGN)
        startNewGame(
            selectedJet = jetType,
            startStage = nextStage,
            currentTopScore = maxOf(topScore, score),
            preservePlayerProgression = true,
            mode = if (gameMode == GameMode.TRAINING) GameMode.TRAINING else GameMode.ARCADE,
            campaign = campaign,
            trainingDrill = trainingDrill,
        )
    }

    fun retryCurrentStage() {
        startNewGame(
            selectedJet = jetType,
            startStage = if (gameMode == GameMode.ENDLESS) 1 else currentStageNumber,
            currentTopScore = maxOf(topScore, score),
            preservePlayerProgression = false,
            mode = gameMode,
            campaign = campaign,
            trainingDrill = trainingDrill,
        )
    }

    fun pauseGame() {
        if (phase in setOf(
                PlayPhase.STAGE_INTRO,
                PlayPhase.WAVE_COMBAT,
                PlayPhase.BOSS_WARNING,
                PlayPhase.BOSS_BATTLE,
                PlayPhase.BOSS_EXPLODING,
            )
        ) {
            phaseBeforePause = phase
            phase = PlayPhase.PAUSED
            clearAllExternalInputs()
            frameTick++
        }
    }

    fun resumeGame() {
        if (phase == PlayPhase.PAUSED) {
            phase = phaseBeforePause
            frameTick++
        }
    }

    private fun isGalagaEnemy(kind: EnemyKind): Boolean = when (kind) {
        EnemyKind.GALAGA_BEE_SCOUT,
        EnemyKind.GALAGA_BEE_LANCER,
        EnemyKind.GALAGA_BUTTERFLY_SWOOP,
        EnemyKind.GALAGA_BUTTERFLY_ELITE,
        EnemyKind.GALAGA_BOSS_GUARD,
        EnemyKind.GALAGA_BOSS_EMPEROR -> true
        else -> false
    }

    private fun hasActiveGalagaEnemies(): Boolean = enemies.any { isGalagaEnemy(it.kind) }

    internal fun hasActiveGalagaEnemiesForTest(): Boolean = hasActiveGalagaEnemies()

    internal fun stageTimeForTest(): Float = stageTime

    internal fun setStageProgressPercentForTest(percent: Int) {
        val clamped = percent.coerceIn(1, 100)
        galagaHoldActive = false
        enemyBullets.clear()
        if (gameMode == GameMode.ENDLESS) {
            val waveInBlock = (((clamped - 1) / 20) + 1).coerceIn(1, 5)
            val blockBase = ((endlessWave - 1) / 5) * 5
            endlessWave = (blockBase + waveInBlock).coerceAtLeast(1)
            endlessNextWaveTimer = if (clamped >= 100) 0f else 1.5f
            if (clamped >= 100) {
                enemies.clear()
                boss = null
                prepareUpcomingBossForWarning()
                phaseTimer = 2.6f
                if (phase == PlayPhase.PAUSED) {
                    phaseBeforePause = PlayPhase.BOSS_WARNING
                } else {
                    phase = PlayPhase.BOSS_WARNING
                }
            } else {
                enemies.clear()
                boss = null
                if (phase == PlayPhase.PAUSED) {
                    phaseBeforePause = PlayPhase.WAVE_COMBAT
                }
            }
            frameTick++
            return
        }

        val targetTime = (clamped / 100f) * currentStageDurationSec
        stageTime = targetTime
        val fullWaves = StageScript.buildStageSpec(currentStageNumber, campaign).waves
        if (clamped >= 100) {
            pendingWaves = mutableListOf()
            enemies.clear()
            boss = null
            prepareUpcomingBossForWarning()
            phaseTimer = 2.6f
            if (phase == PlayPhase.PAUSED) {
                phaseBeforePause = PlayPhase.BOSS_WARNING
            } else {
                phase = PlayPhase.BOSS_WARNING
            }
        } else {
            pendingWaves = fullWaves.filter { it.triggerTimeSec >= stageTime }.toMutableList()
            enemies.clear()
            boss = null
            if (phase == PlayPhase.PAUSED) {
                phaseBeforePause = PlayPhase.WAVE_COMBAT
            }
        }
        frameTick++
    }

    fun movePlayerBy(worldDx: Float, worldDy: Float) {
        if (phase in setOf(PlayPhase.PAUSED, PlayPhase.STAGE_CLEAR, PlayPhase.VICTORY, PlayPhase.GAME_OVER)) {
            return
        }
        val focusScale = if (isPrecisionModeHeld) 0.52f else 1f
        val sensitivity = jetType.speedMultiplier * movementSensitivity * focusScale
        val newX = (player.x + worldDx * sensitivity).coerceIn(20f, WORLD_WIDTH - 20f)
        val newY = (player.y + worldDy * sensitivity).coerceIn(48f, WORLD_HEIGHT - 36f)
        val tilt = when {
            worldDx < -0.9f -> -1
            worldDx > 0.9f -> 1
            else -> 0
        }
        player = player.copy(x = newX, y = newY, bankTilt = tilt)
    }

    fun releasePlayerDrag() {
        player = player.copy(bankTilt = 0)
    }

    fun triggerBomb() {
        if (phase !in setOf(PlayPhase.WAVE_COMBAT, PlayPhase.BOSS_WARNING, PlayPhase.BOSS_BATTLE)) return
        if (activeBomb != null || player.bombs <= 0) return

        // Reliable emergency escape: immediate invulnerability, shield stabilization, bullet-to-star cancel & instant blast
        player = player.copy(
            bombs = player.bombs - 1,
            shield = maxOf(player.shield, 1),
            invulnTimer = maxOf(player.invulnTimer, 2.8f),
        )
        bombsUsed++
        activeBomb = ActiveBombEffect(
            jetType = jetType,
            timer = 0f,
            duration = 1.65f,
        )
        screenShakeTimer = 0.7f
        screenShakeIntensity = 9f
        screenFlashAlpha = 0.80f
        soundEngine.playBomb()

        convertEnemyBulletsToBonus()
        particles.add(
            ParticleEntity(
                x = player.x,
                y = player.y,
                vx = 0f,
                vy = 0f,
                size = 180f,
                life = 0.42f,
                maxLife = 0.42f,
                color = jetType.accentColor,
                isRing = true,
            )
        )
        val instantWaveDmg = ((48 + player.powerLevel * 12) * jetType.damageMultiplier).roundToInt()
        val instantEnemyIter = enemies.iterator()
        while (instantEnemyIter.hasNext()) {
            val e = instantEnemyIter.next()
            e.hp -= instantWaveDmg
            e.hitFlashTimer = 0.10f
            if (e.hp <= 0) {
                handleEnemyDestroyed(e)
                instantEnemyIter.remove()
            }
        }
        boss?.let { b ->
            if (b.y > 0f) {
                val bossDmg = (instantWaveDmg * 0.65f).roundToInt().coerceAtLeast(18)
                damageBoss(b, bossDmg)
                for (t in b.turrets) {
                    if (!t.isDestroyed) {
                        t.hp -= bossDmg
                        if (t.isDestroyed) {
                            turretsDestroyed++
                            val tx = b.x + t.offsetX
                            val ty = b.y + t.offsetY
                            spawnExplosion(tx, ty, large = true)
                            soundEngine.playExplosion(large = true)
                            combatScore += 2500
                            score += 2500
                            floatingTexts.add(FloatingTextEntity(tx, ty, "+2500", Color(0xFFFFD600), 0.9f))
                        }
                    }
                }
            }
        }
        flushPendingShrapnel()
        spawnFloatingText(player.x, player.y - 28f, "EMERGENCY ESCAPE!", Color(0xFFFFD600), 1.0f)
    }

    fun triggerSpecialMove() {
        if (phase !in setOf(PlayPhase.WAVE_COMBAT, PlayPhase.BOSS_WARNING, PlayPhase.BOSS_BATTLE)) return
        if (specialMoveCooldown > 0f) return

        val style = jetType.specialMoveStyle
        specialsUsed++
        specialMoveCooldown = jetType.generatorCooldownSec
        player = player.copy(invulnTimer = maxOf(player.invulnTimer, 1.5f))
        screenShakeTimer = 0.75f
        screenShakeIntensity = 9f
        screenFlashAlpha = 0.78f
        soundEngine.playSpecialMove()

        val baseDamage = ((180 + (player.powerLevel * 50)) * jetType.damageMultiplier).roundToInt()

        when (style) {
            SpecialMoveStyle.HYPER_LASER_BEAM -> {
                activeSpecial = ActiveSpecialEffect(style, jetType.accentColor, duration = 1.5f)
                // Initial lance surge along player X
                damageColumn(player.x, halfWidth = 42f, dmg = baseDamage)
            }
            SpecialMoveStyle.SEEKER_MISSILE_SWARM -> {
                activeSpecial = ActiveSpecialEffect(style, jetType.accentColor, duration = 1.0f)
                convertEnemyBulletsToBonus()
                val missileSpd = 320f * jetType.bulletSpeedMultiplier
                val missileDmg = ((14 + player.powerLevel * 4) * jetType.damageMultiplier).roundToInt().coerceAtLeast(1)
                for (i in 0 until 16) {
                    val ang = -PI.toFloat() * 0.92f + (i / 15f) * (PI.toFloat() * 0.84f)
                    playerBullets.add(
                        BulletEntity(
                            kind = BulletKind.PLAYER_MISSILE,
                            x = player.x + (i - 7.5f) * 3f,
                            y = player.y - 14f,
                            vx = cos(ang) * missileSpd,
                            vy = sin(ang) * missileSpd,
                            damage = missileDmg,
                            radius = 6f,
                            isPlayer = true,
                        )
                    )
                }
            }
            SpecialMoveStyle.ION_SHOCKWAVE_RING -> {
                activeSpecial = ActiveSpecialEffect(style, jetType.accentColor, duration = 1.35f)
                convertEnemyBulletsToBonus()
                damageAllAirAndGround(baseDamage)
            }
            SpecialMoveStyle.NAPALM_CARPET_DROP -> {
                activeSpecial = ActiveSpecialEffect(style, Color(0xFFFF6D00), duration = 1.55f)
                // Heavy strike on ground troops right away
                damageAllGroundUnits(baseDamage * 2)
            }
            SpecialMoveStyle.EMP_TIME_FREEZE -> {
                activeSpecial = ActiveSpecialEffect(style, Color(0xFF38BDF8), duration = 1.4f)
                empFreezeTimer = 3.2f
                convertEnemyBulletsToBonus()
                damageAllAirAndGround((baseDamage * 0.8f).toInt())
            }
            SpecialMoveStyle.ORBITAL_PRISM_STRIKE -> {
                activeSpecial = ActiveSpecialEffect(style, jetType.accentColor, duration = 1.45f)
                convertEnemyBulletsToBonus()
                for (col in 1..5) {
                    damageColumn(col * (WORLD_WIDTH / 6f), halfWidth = 30f, dmg = baseDamage)
                }
            }
            SpecialMoveStyle.WINGMAN_BLITZ_VOLLEY -> {
                activeSpecial = ActiveSpecialEffect(style, jetType.accentColor, duration = 1.15f)
                fireWingmanFanVolley(
                    damagePerBolt = ((8 + player.powerLevel * 2) * jetType.damageMultiplier).roundToInt().coerceAtLeast(1),
                )
            }
            SpecialMoveStyle.PLASMA_VORTEX_SURGE -> {
                activeSpecial = ActiveSpecialEffect(style, jetType.accentColor, duration = 1.45f)
                convertEnemyBulletsToBonus()
                val vortexSpd = 460f * jetType.bulletSpeedMultiplier
                val vortexDmg = ((12 + player.powerLevel * 3) * jetType.damageMultiplier).roundToInt().coerceAtLeast(1)
                for (i in 0 until 12) {
                    val ang = (2f * PI.toFloat() * i) / 12f
                    playerBullets.add(
                        BulletEntity(
                            kind = BulletKind.PLAYER_LASER,
                            x = player.x,
                            y = player.y - 8f,
                            vx = cos(ang) * vortexSpd,
                            vy = sin(ang) * vortexSpd,
                            damage = vortexDmg,
                            radius = 6f,
                            isPlayer = true,
                            isPiercing = true,
                        )
                    )
                }
            }
        }

        if (jetType.grantsPowerOnSpecial) {
            soundEngine.playPowerUp()
            grantPowerUp(player.x, player.y - 40f, "SPECIAL OVERCLOCK!")
        }

        flushPendingShrapnel()
        spawnFloatingText(player.x, player.y - 24f, jetType.specialMoveName, jetType.accentColor)
    }

    private fun grantPowerUp(
        popupX: Float = player.x,
        popupY: Float = player.y,
        popupPrefix: String = "POWER UP!",
    ) {
        if (player.powerLevel < 4) {
            val nextLv = player.powerLevel + 1
            if (nextLv == 4) {
                maxPowerReachedCount++
            }
            player = player.copy(
                powerLevel = nextLv,
                powerDecayTimer = 10.0f,
            )
            floatingTexts.add(
                FloatingTextEntity(
                    x = popupX,
                    y = popupY,
                    text = "$popupPrefix LV$nextLv (10s)",
                    color = Color(0xFF00E5FF),
                    life = 1.0f,
                    maxLife = 1.0f,
                )
            )
        } else {
            player = player.copy(powerDecayTimer = 10.0f)
            medalScore += 2000
            score += 2000
            floatingTexts.add(
                FloatingTextEntity(
                    x = popupX,
                    y = popupY,
                    text = "MAX PWR 10s // +2000",
                    color = Color(0xFFFFD600),
                    life = 1.0f,
                    maxLife = 1.0f,
                )
            )
        }
    }

    private fun damageColumn(cx: Float, halfWidth: Float, dmg: Int) {
        val eIter = enemies.iterator()
        while (eIter.hasNext()) {
            val e = eIter.next()
            if (kotlin.math.abs(e.x - cx) <= halfWidth + e.kind.radius) {
                e.hp -= dmg
                e.hitFlashTimer = 0.08f
                if (e.hp <= 0) {
                    handleEnemyDestroyed(e)
                    eIter.remove()
                }
            }
        }
        val geIter = groundEnemies.iterator()
        while (geIter.hasNext()) {
            val ge = geIter.next()
            if (ge.visible && ge.y > -10f && kotlin.math.abs(ge.x - cx) <= halfWidth + ge.width * 0.4f) {
                ge.hp -= dmg
                if (ge.hp <= 0) {
                    handleGroundEnemyDestroyed(ge)
                    geIter.remove()
                }
            }
        }
        boss?.let { b ->
            if (b.y > 0f && kotlin.math.abs(b.x - cx) <= halfWidth + b.kind.width * 0.42f) {
                damageBoss(b, dmg)
                for (t in b.turrets) {
                    if (!t.isDestroyed && kotlin.math.abs((b.x + t.offsetX) - cx) <= halfWidth + 24f) {
                        t.hp -= dmg
                        if (t.isDestroyed) {
                            turretsDestroyed++
                            val tx = b.x + t.offsetX
                            val ty = b.y + t.offsetY
                            spawnExplosion(tx, ty, large = true)
                            soundEngine.playExplosion(large = true)
                            combatScore += 2500
                            score += 2500
                            floatingTexts.add(FloatingTextEntity(tx, ty, "+2500", Color(0xFFFFD600), 0.9f))
                        }
                    }
                }
            }
        }
    }

    private fun damageAllAirAndGround(dmg: Int) {
        val eIter = enemies.iterator()
        while (eIter.hasNext()) {
            val e = eIter.next()
            e.hp -= dmg
            e.hitFlashTimer = 0.08f
            if (e.hp <= 0) {
                handleEnemyDestroyed(e)
                eIter.remove()
            }
        }
        damageAllGroundUnits(dmg)
        boss?.let { b ->
            if (b.y > 0f) {
                damageBoss(b, dmg)
                for (t in b.turrets) {
                    if (!t.isDestroyed) {
                        t.hp -= dmg / 2
                        if (t.isDestroyed) {
                            turretsDestroyed++
                            val tx = b.x + t.offsetX
                            val ty = b.y + t.offsetY
                            spawnExplosion(tx, ty, large = true)
                            soundEngine.playExplosion(large = true)
                            combatScore += 2500
                            score += 2500
                            floatingTexts.add(FloatingTextEntity(tx, ty, "+2500", Color(0xFFFFD600), 0.9f))
                        }
                    }
                }
            }
        }
    }

    private fun damageAllGroundUnits(dmg: Int) {
        val geIter = groundEnemies.iterator()
        while (geIter.hasNext()) {
            val ge = geIter.next()
            if (!ge.visible || ge.y <= -10f) continue
            ge.hp -= dmg
            if (ge.hp <= 0) {
                handleGroundEnemyDestroyed(ge)
                geIter.remove()
            }
        }
    }

    private fun fireWingmanFanVolley(damagePerBolt: Int) {
        for (wingOffset in wingmanFanOffsets) {
            val sx = (player.x + wingOffset).coerceIn(14f, WORLD_WIDTH - 14f)
            val sy = player.y - 10f
            for (i in -2..2) {
                val vx = i * 85f
                playerBullets.add(
                    BulletEntity(
                        kind = BulletKind.PLAYER_LASER,
                        x = sx,
                        y = sy,
                        vx = vx,
                        vy = -680f,
                        damage = damagePerBolt,
                        radius = 5.5f,
                        isPlayer = true,
                        isPiercing = (i == 0),
                    )
                )
            }
        }
    }

    private fun handleGroundEnemyDestroyed(ge: GroundEnemyUnit) {
        enemiesDestroyed++
        comboCount = (comboCount + 1).coerceAtMost(10)
        if (comboCount > maxCombo) maxCombo = comboCount
        comboTimer = 3.2f + jetType.combatStyle.comboWindowBonusSec
        val basePts = when (ge.kind) {
            0 -> 450 // AA Tank
            1 -> 550 // Pillbox Bunker
            2 -> 500 // SAM Radar
            else -> 350 // Rocket Infantry Squad
        }
        val pts = basePts + (basePts * (comboCount - 1).coerceAtLeast(0)) / 10
        combatScore += pts
        score += pts
        spawnExplosion(ge.x, ge.y, large = ge.kind != 3)
        soundEngine.playExplosion(large = false)
        spawnFloatingText(ge.x, ge.y - 8f, "+$pts", Color(0xFFFFD600))
        if (rng.nextFloat() < 0.35f) {
            pickups.add(
                PickupEntity(
                    kind = if (rng.nextFloat() < 0.22f) PickupKind.POWER else PickupKind.MEDAL,
                    x = ge.x,
                    y = ge.y,
                    vx = (rng.nextFloat() - 0.5f) * 28f,
                    vy = -42f,
                )
            )
        }
    }

    private fun spawnFloatingText(
        x: Float,
        y: Float,
        text: String,
        color: Color,
        life: Float = 1.1f,
    ) {
        floatingTexts.add(
            FloatingTextEntity(
                x = x,
                y = y,
                text = text,
                color = color,
                life = life,
                maxLife = life,
            )
        )
    }

    private fun currentDifficultyTier(): Int = if (gameMode == GameMode.ENDLESS) {
        ((endlessWave - 1) / 10).coerceAtMost(16)
    } else {
        ((currentStageNumber - 1) / 50).coerceAtMost(19)
    }

    fun update(rawDt: Float) {
        if (phase == PlayPhase.PAUSED ||
            phase == PlayPhase.STAGE_CLEAR ||
            phase == PlayPhase.VICTORY ||
            phase == PlayPhase.GAME_OVER
        ) {
            return
        }

        val dt = rawDt.coerceIn(0.001f, 0.04f)
        animClock += dt
        val scrollDelta = stageTheme.scrollSpeed * dt
        scrollOffset = (scrollOffset + scrollDelta) % 128f
        worldScrollY += scrollDelta

        if (screenShakeTimer > 0f) {
            screenShakeTimer = (screenShakeTimer - dt).coerceAtLeast(0f)
        }
        if (screenFlashAlpha > 0f) {
            screenFlashAlpha = (screenFlashAlpha - dt * 1.9f).coerceAtLeast(0f)
        }
        if (specialMoveCooldown > 0f) {
            specialMoveCooldown = (specialMoveCooldown - dt).coerceAtLeast(0f)
        }
        if (empFreezeTimer > 0f) {
            empFreezeTimer = (empFreezeTimer - dt).coerceAtLeast(0f)
        }
        if (setPieceBannerTimer > 0f) {
            setPieceBannerTimer = (setPieceBannerTimer - dt).coerceAtLeast(0f)
            if (setPieceBannerTimer <= 0f) {
                activeSetPieceBanner = null
            }
        }
        damageRollWindowSec += dt
        if (damageRollWindowSec >= 0.55f) {
            val instantRate = (damageRollAccum / damageRollWindowSec).roundToInt()
            dpsEstimate = if (instantRate > 0) ((dpsEstimate * 0.45f) + (instantRate * 0.55f)).roundToInt() else (dpsEstimate * 0.65f).roundToInt()
            damageRollAccum = 0
            damageRollWindowSec = 0f
        }
        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) comboCount = 0
        }

        updateBackdropProps(dt)

        when (phase) {
            PlayPhase.STAGE_INTRO -> {
                phaseTimer -= dt
                updatePlayerVirtualStick(dt)
                updatePlayerAutoFire(dt)
                updateBullets(dt)
                updateParticles(dt)
                if (phaseTimer <= 0f) {
                    phase = PlayPhase.WAVE_COMBAT
                    if (gameMode == GameMode.ENDLESS) {
                        spawnEndlessWave()
                    }
                }
            }
            PlayPhase.WAVE_COMBAT -> {
                val galagaBlocking = hasActiveGalagaEnemies()
                if (galagaBlocking) {
                    if (!galagaHoldActive) {
                        galagaHoldActive = true
                        activeSetPieceBanner = "GALAGA HOLD // DESTROY TO ADVANCE"
                        setPieceBannerTimer = 2.4f
                    }
                } else {
                    if (galagaHoldActive) {
                        galagaHoldActive = false
                        if (activeSetPieceBanner == "GALAGA HOLD // DESTROY TO ADVANCE") {
                            activeSetPieceBanner = null
                            setPieceBannerTimer = 0f
                        }
                    }
                    stageTime += dt
                    if (gameMode == GameMode.ENDLESS) {
                        endlessNextWaveTimer -= dt
                    } else {
                        spawnPendingWaves()
                    }
                }
                updatePlayerTimers(dt)
                updatePlayerVirtualStick(dt)
                updatePlayerAutoFire(dt)
                updateBombEffect(dt)
                updateSpecialEffect(dt)
                updateEnemies(dt)
                updateBullets(dt)
                updatePickups(dt)
                updateParticles(dt)

                if (!galagaBlocking && !hasActiveGalagaEnemies()) {
                    if (gameMode == GameMode.ENDLESS) {
                        if (enemies.isEmpty() || (endlessNextWaveTimer <= 0f && enemies.size <= 3)) {
                            endlessWave++
                            if (endlessWave % 5 == 0) {
                                prepareUpcomingBossForWarning()
                                phase = PlayPhase.BOSS_WARNING
                                phaseTimer = 2.6f
                                soundEngine.playWarning()
                                val warnText = when (pendingBossKind?.rarity) {
                                    BossRarity.SECRET -> "SECRET BOSS ALERT // WAVE $endlessWave!"
                                    BossRarity.RARE -> "RARE ANOMALY BOSS // WAVE $endlessWave!"
                                    else -> "BOSS WAVE $endlessWave!"
                                }
                                floatingTexts.add(
                                    FloatingTextEntity(
                                        x = WORLD_WIDTH * 0.5f,
                                        y = WORLD_HEIGHT * 0.32f,
                                        text = warnText,
                                        color = when (pendingBossKind?.rarity) {
                                            BossRarity.SECRET -> Color(0xFFE040FB)
                                            BossRarity.RARE -> Color(0xFFFF5252)
                                            else -> Color(0xFFFFD600)
                                        },
                                        life = 1.5f,
                                        maxLife = 1.5f,
                                    )
                                )
                            } else {
                                spawnEndlessWave()
                            }
                        }
                    } else if (gameMode == GameMode.TRAINING && trainingDrill == TrainingDrill.GRAZE_DANMAKU &&
                        pendingWaves.isEmpty() && enemies.isEmpty()
                    ) {
                        stageTime = 0f
                        pendingWaves = StageScript.buildStageSpec(currentStageNumber, campaign).waves.toMutableList()
                        activeSetPieceBanner = "GRAZE DRILL // PATTERN LOOP"
                        setPieceBannerTimer = 2.0f
                    } else if (pendingWaves.isEmpty() && enemies.isEmpty() && stageTime >= currentStageDurationSec - 2f) {
                        prepareUpcomingBossForWarning()
                        phase = PlayPhase.BOSS_WARNING
                        phaseTimer = 2.6f
                        soundEngine.playWarning()
                    }
                }
            }
            PlayPhase.BOSS_WARNING -> {
                phaseTimer -= dt
                updatePlayerTimers(dt)
                updatePlayerVirtualStick(dt)
                updatePlayerAutoFire(dt)
                updateBombEffect(dt)
                updateSpecialEffect(dt)
                updateBullets(dt)
                updatePickups(dt)
                updateParticles(dt)
                if (phaseTimer <= 0f) {
                    spawnStageBoss()
                    phase = PlayPhase.BOSS_BATTLE
                }
            }
            PlayPhase.BOSS_BATTLE -> {
                updatePlayerTimers(dt)
                updatePlayerVirtualStick(dt)
                updatePlayerAutoFire(dt)
                updateBombEffect(dt)
                updateSpecialEffect(dt)
                updateBoss(dt)
                updateEnemies(dt)
                updateBullets(dt)
                updatePickups(dt)
                updateParticles(dt)
            }
            PlayPhase.BOSS_EXPLODING -> {
                phaseTimer -= dt
                bossDeathExplosionTimer -= dt
                if (bossDeathExplosionTimer <= 0f) {
                    bossDeathExplosionTimer = 0.14f
                    val b = boss
                    if (b != null) {
                        val rx = b.x + rng.nextFloat() * b.kind.width * 0.7f - b.kind.width * 0.35f
                        val ry = b.y + rng.nextFloat() * b.kind.height * 0.7f - b.kind.height * 0.35f
                        spawnExplosion(rx, ry, large = true)
                        soundEngine.playExplosion(large = true)
                        screenShakeTimer = 0.25f
                        screenShakeIntensity = 7f
                    }
                }
                updateParticles(dt)
                updatePickups(dt)
                if (phaseTimer <= 0f) {
                    completeStage()
                }
            }
            else -> Unit
        }

        if (score > topScore) {
            topScore = score
        }

        trimParticlesIfNeeded()
        frameTick++
    }

    fun snapshot(): HudSnapshot {
        val currentBoss = boss
        val progress = if (gameMode == GameMode.ENDLESS) {
            val waveInBlock = ((endlessWave - 1) % 5) + 1
            (waveInBlock / 5f).coerceIn(0f, 1f)
        } else {
            (stageTime / currentStageDurationSec.coerceAtLeast(1f)).coerceIn(0f, 1f)
        }
        return HudSnapshot(
            phase = phase,
            mode = gameMode,
            campaign = campaign,
            stageNumber = if (gameMode == GameMode.ENDLESS) stageTheme.stageNumber else currentStageNumber,
            stageTitle = if (gameMode == GameMode.ENDLESS) stageTheme.title else campaign.stageTitle(currentStageNumber),
            stageLengthClass = currentStageLengthClass,
            activeSetPieceBanner = activeSetPieceBanner,
            trainingDrill = trainingDrill,
            endlessWave = endlessWave,
            endlessLoop = endlessLoop,
            jetType = jetType,
            score = score,
            topScore = topScore,
            combatScore = combatScore,
            medalScore = medalScore,
            cancelBonusScore = cancelBonusScore,
            grazeCount = grazeCount,
            grazeBonusScore = grazeBonusScore,
            clearBonusScore = clearBonusScore,
            dpsEstimate = dpsEstimate,
            comboCount = comboCount,
            maxCombo = maxCombo,
            comboTimeFraction = (comboTimer / (3.2f + jetType.combatStyle.comboWindowBonusSec)).coerceIn(0f, 1f),
            pilotRank = computePilotRank(score, gameMode, maxCombo, noMissStage),
            lives = player.lives,
            bombs = player.bombs,
            powerLevel = player.powerLevel,
            powerRemainingSec = if (player.powerLevel > 1) ceil(player.powerDecayTimer).toInt().coerceIn(0, 30) else 0,
            powerTimerFraction = if (player.powerLevel > 1) (player.powerDecayTimer / 10.0f).coerceIn(0f, 1f) else 0f,
            shield = player.shield,
            maxShield = jetType.maxShield,
            shieldRegenFraction = if (player.shield >= jetType.maxShield) {
                1f
            } else {
                (player.shieldRegenTimer / jetType.shieldRegenSec).coerceIn(0f, 1f)
            },
            bossName = currentBoss?.kind?.bossName ?: if (phase == PlayPhase.BOSS_WARNING) pendingBossKind?.bossName else null,
            bossSubtitle = currentBoss?.kind?.subtitle ?: if (phase == PlayPhase.BOSS_WARNING) pendingBossKind?.subtitle else null,
            bossRarity = currentBoss?.kind?.rarity ?: pendingBossKind?.rarity ?: BossRarity.STANDARD,
            bossHpFraction = if (currentBoss != null) {
                (currentBoss.hp.toFloat() / currentBoss.maxHp.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            },
            bossPhase = currentBoss?.phase ?: 1,
            stageProgress = progress,
            enemiesDestroyed = enemiesDestroyed,
            medalsCollected = medalsCollected,
            bombsUsed = bombsUsed,
            specialsUsed = specialsUsed,
            bossesDefeated = bossesDefeated,
            rareEnemiesDefeated = rareEnemiesDefeated,
            secretEnemiesDefeated = secretEnemiesDefeated,
            turretsDestroyed = turretsDestroyed,
            maxPowerReachedCount = maxPowerReachedCount,
            noMissStage = noMissStage,
            specialMoveReady = specialMoveCooldown <= 0f,
            specialMoveCooldownFraction = (specialMoveCooldown / jetType.generatorCooldownSec).coerceIn(0f, 1f),
            specialCooldownRemainingSec = kotlin.math.ceil(specialMoveCooldown).toInt().coerceAtLeast(0),
        )
    }

    private fun flushCombatDelta(noMissClear: Boolean, incrementSortie: Boolean) {
        if (gameMode == GameMode.TRAINING) return
        val dEnemies = (enemiesDestroyed - reportedEnemies).coerceAtLeast(0)
        val dBombs = (bombsUsed - reportedBombs).coerceAtLeast(0)
        val dMedals = (medalsCollected - reportedMedals).coerceAtLeast(0)
        val dBosses = (bossesDefeated - reportedBosses).coerceAtLeast(0)
        val dSpecials = (specialsUsed - reportedSpecials).coerceAtLeast(0)
        val dRare = (rareEnemiesDefeated - reportedRareEnemies).coerceAtLeast(0)
        val dSecret = (secretEnemiesDefeated - reportedSecretEnemies).coerceAtLeast(0)
        val dTurrets = (turretsDestroyed - reportedTurrets).coerceAtLeast(0)
        val dMaxPower = (maxPowerReachedCount - reportedMaxPowerCount).coerceAtLeast(0)
        val dScore = (score - reportedScore).coerceAtLeast(0)
        reportedEnemies = enemiesDestroyed
        reportedBombs = bombsUsed
        reportedMedals = medalsCollected
        reportedBosses = bossesDefeated
        reportedSpecials = specialsUsed
        reportedRareEnemies = rareEnemiesDefeated
        reportedSecretEnemies = secretEnemiesDefeated
        reportedTurrets = turretsDestroyed
        reportedMaxPowerCount = maxPowerReachedCount
        reportedScore = score
        onCombatTelemetryDelta(
            dEnemies,
            dBombs,
            dMedals,
            dBosses,
            dSpecials,
            dScore,
            maxCombo,
            noMissClear,
            jetType.id,
            incrementSortie,
        )
        if (dRare > 0 || dSecret > 0 || dTurrets > 0 || dMaxPower > 0) {
            onSpecialTelemetryDelta(dRare, dSecret, dTurrets, dMaxPower)
        }
    }

    fun isSimulationActive(): Boolean =
        phase != PlayPhase.PAUSED &&
            phase != PlayPhase.STAGE_CLEAR &&
            phase != PlayPhase.VICTORY &&
            phase != PlayPhase.GAME_OVER

    /**
     * Zero-allocation bitmask of discrete HUD state so the 120 FPS render loop only creates
     * a new HudSnapshot when critical HUD fields change or on periodic counter refreshes.
     */
    fun hudSyncSignature(): Long {
        val b = boss
        val bossPresentBit = if (b != null) 1L else 0L
        val bossPhaseVal = b?.phase ?: 0
        val specReadyBit = if (specialMoveCooldown <= 0f) 1L else 0L
        val bannerBit = if (activeSetPieceBanner != null) 1L else 0L
        val specSec = kotlin.math.ceil(specialMoveCooldown).toInt().coerceIn(0, 63)
        val pwrSec = if (player.powerLevel > 1) ceil(player.powerDecayTimer).toInt().coerceIn(0, 15) else 0
        var sig = phase.ordinal.toLong() and 0x7L
        sig = (sig shl 5) or (player.lives.toLong() and 0x1FL)
        sig = (sig shl 4) or (player.shield.toLong() and 0xFL)
        sig = (sig shl 4) or (player.bombs.toLong() and 0xFL)
        sig = (sig shl 3) or (player.powerLevel.toLong() and 0x7L)
        sig = (sig shl 4) or (pwrSec.toLong() and 0xFL)
        sig = (sig shl 1) or bossPresentBit
        sig = (sig shl 2) or (bossPhaseVal.toLong() and 0x3L)
        sig = (sig shl 1) or specReadyBit
        sig = (sig shl 1) or bannerBit
        sig = (sig shl 6) or (specSec.toLong() and 0x3FL)
        sig = (sig shl 8) or (grazeCount.toLong() and 0xFFL)
        sig = (sig shl 10) or (endlessWave.toLong() and 0x3FFL)
        sig = (sig shl 10) or (currentStageNumber.toLong() and 0x3FFL)
        sig = (sig shl 1) or (if (comboCount > 0) 1L else 0L)
        return sig
    }

    private fun announceRareWaveMonsters(spawned: List<EnemyEntity>) {
        var announcedRarity = BossRarity.STANDARD
        for (enemy in spawned) {
            if (enemy.rarity == BossRarity.SECRET) {
                announcedRarity = BossRarity.SECRET
                break
            } else if (enemy.rarity == BossRarity.RARE) {
                announcedRarity = BossRarity.RARE
            }
        }
        if (announcedRarity != BossRarity.STANDARD) {
            val isSecret = announcedRarity == BossRarity.SECRET
            floatingTexts.add(
                FloatingTextEntity(
                    x = WORLD_WIDTH * 0.5f,
                    y = WORLD_HEIGHT * 0.18f,
                    text = if (isSecret) "◆ SECRET ANOMALY HOSTILE!" else "★ RARE ELITE HOSTILE!",
                    color = if (isSecret) Color(0xFFE040FB) else Color(0xFFFFD600),
                    life = 1.35f,
                    maxLife = 1.35f,
                )
            )
        }
    }

    private fun spawnEndlessWave() {
        val difficultyTier = currentDifficultyTier()
        val waveEnemies = StageScript.buildEndlessWave(
            waveNumber = endlessWave,
            loopTier = endlessLoop,
            rng = rng,
            nextId = { nextEntityId++ },
        )
        enemies.addAll(waveEnemies)
        announceRareWaveMonsters(waveEnemies)
        endlessNextWaveTimer = (7.6f - difficultyTier * 0.35f - (endlessLoop - 1) * 0.3f).coerceAtLeast(4.4f)
        floatingTexts.add(
            FloatingTextEntity(
                x = WORLD_WIDTH * 0.5f,
                y = WORLD_HEIGHT * 0.24f,
                text = "WAVE $endlessWave",
                color = Color(0xFF00E5FF),
                life = 1.0f,
                maxLife = 1.0f,
            )
        )
        if (endlessWave > 1 && (endlessWave - 1) % 10 == 0) {
            floatingTexts.add(
                FloatingTextEntity(
                    x = WORLD_WIDTH * 0.5f,
                    y = WORLD_HEIGHT * 0.31f,
                    text = "THREAT TIER ${difficultyTier + 1} // DIFFICULTY UP!",
                    color = Color(0xFFFF6D00),
                    life = 1.7f,
                    maxLife = 1.7f,
                )
            )
        }
    }

    private fun placeGroundPropAtCurrentY(prop: GroundProp, preferredX: Float) {
        val wy = waterWorldY(prop.y)
        val z = ((wy % 4600f) + 4600f) % 4600f
        val oceanF = waterOceanFactorAt(z)
        if (oceanF > 0.42f) {
            prop.visible = false
            return
        }

        val hw = waterHalfWidthAt(wy, z)
        val waterCenter = waterCenterAt(wy, oceanF)
        val safePad = (prop.width * 0.44f).coerceIn(22f, 44f)
        val leftBankMax = waterCenter - hw - safePad
        val rightBankMin = waterCenter + hw + safePad
        val canLeft = hw <= 3f || leftBankMax >= 24f
        val canRight = hw <= 3f || rightBankMin <= WORLD_WIDTH - 24f

        if (!canLeft && !canRight) {
            prop.visible = false
            return
        }

        var px = preferredX.coerceIn(24f, WORLD_WIDTH - 24f)
        if (hw > 3f && px > leftBankMax && px < rightBankMin) {
            px = when {
                canLeft && canRight -> {
                    if (kotlin.math.abs(px - leftBankMax) <= kotlin.math.abs(px - rightBankMin)) {
                        (leftBankMax - rng.nextFloat() * 16f).coerceAtLeast(24f)
                    } else {
                        (rightBankMin + rng.nextFloat() * 16f).coerceAtMost(WORLD_WIDTH - 24f)
                    }
                }
                canLeft -> (24f + rng.nextFloat() * (leftBankMax - 24f).coerceAtLeast(0f)).coerceIn(24f, leftBankMax)
                else -> (rightBankMin + rng.nextFloat() * (WORLD_WIDTH - 24f - rightBankMin).coerceAtLeast(0f)).coerceIn(rightBankMin, WORLD_WIDTH - 24f)
            }
        }

        when (stageTheme.baseTileType) {
            0 -> {
                val roadX = WORLD_WIDTH * 0.18f
                if (oceanF < 0.55f && kotlin.math.abs(px - roadX) < 28f) {
                    val altLeft = roadX - 30f
                    val altRight = roadX + 32f
                    px = if (px < roadX && altLeft >= 24f) altLeft else altRight
                }
            }
            1 -> {
                val roadX = WORLD_WIDTH * 0.72f
                if (oceanF < 0.55f && kotlin.math.abs(px - roadX) < 42f) {
                    val altLeft = roadX - 46f
                    val altRight = roadX + 48f
                    px = if (px < roadX || altRight > WORLD_WIDTH - 24f) altLeft else altRight
                }
            }
            else -> {
                val magmaCenter = citadelMagmaCenterAt(wy)
                if (prop.kind != 1 && kotlin.math.abs(px - magmaCenter) < 42f) {
                    val altLeft = magmaCenter - 46f
                    val altRight = magmaCenter + 46f
                    px = if (px < magmaCenter && altLeft >= 24f) altLeft else altRight
                }
            }
        }

        px = px.coerceIn(24f, WORLD_WIDTH - 24f)
        // Final check so road/magma avoidance never pushes prop back into the river
        if (hw > 3f && px > leftBankMax && px < rightBankMin) {
            prop.visible = false
            return
        }
        prop.x = px
        prop.visible = true
    }

    private fun placeGroundEnemySafely(ge: GroundEnemyUnit, preferredX: Float) {
        val wy = waterWorldY(ge.y)
        val z = ((wy % 4600f) + 4600f) % 4600f
        val oceanF = waterOceanFactorAt(z)
        if (oceanF > 0.42f) {
            ge.visible = false
            return
        }
        val hw = waterHalfWidthAt(wy, z)
        val waterCenter = waterCenterAt(wy, oceanF)
        val safePad = 24f
        val leftBankMax = waterCenter - hw - safePad
        val rightBankMin = waterCenter + hw + safePad
        val canLeft = hw <= 3f || leftBankMax >= 28f
        val canRight = hw <= 3f || rightBankMin <= WORLD_WIDTH - 28f

        if (!canLeft && !canRight) {
            ge.visible = false
            return
        }

        var gx = preferredX.coerceIn(28f, WORLD_WIDTH - 28f)
        if (hw > 3f && gx > leftBankMax && gx < rightBankMin) {
            gx = when {
                canLeft && canRight -> {
                    if (kotlin.math.abs(gx - leftBankMax) <= kotlin.math.abs(gx - rightBankMin)) {
                        (leftBankMax - rng.nextFloat() * 18f).coerceAtLeast(28f)
                    } else {
                        (rightBankMin + rng.nextFloat() * 18f).coerceAtMost(WORLD_WIDTH - 28f)
                    }
                }
                canLeft -> (28f + rng.nextFloat() * (leftBankMax - 28f).coerceAtLeast(0f)).coerceIn(28f, leftBankMax)
                else -> (rightBankMin + rng.nextFloat() * (WORLD_WIDTH - 28f - rightBankMin).coerceAtLeast(0f)).coerceIn(rightBankMin, WORLD_WIDTH - 28f)
            }
        }
        if (stageTheme.baseTileType == 2) {
            val magmaCenter = citadelMagmaCenterAt(wy)
            if (kotlin.math.abs(gx - magmaCenter) < 32f) {
                val altLeft = magmaCenter - 36f
                val altRight = magmaCenter + 36f
                gx = if (gx < magmaCenter && altLeft >= 28f) altLeft else altRight
            }
            if (hw > 3f && gx > leftBankMax && gx < rightBankMin) {
                ge.visible = false
                return
            }
        }
        ge.x = gx.coerceIn(28f, WORLD_WIDTH - 28f)
        ge.visible = true
    }

    private fun seedBackdropProps() {
        groundProps.clear()
        groundEnemies.clear()
        clouds.clear()
        val tier = currentDifficultyTier()
        val groundHp = 18 + tier * 7
        val bandMargin = 140f
        val bandTotal = WORLD_HEIGHT + bandMargin * 2f
        for (i in 0 until 24) {
            val py = -bandMargin + (i / 24f) * bandTotal + rng.nextFloat() * 24f
            val prop = GroundProp(
                x = ((i * 73f + rng.nextFloat() * 42f) % (WORLD_WIDTH - 48f)) + 24f,
                y = py,
                width = 50f + rng.nextFloat() * 58f,
                height = 50f + rng.nextFloat() * 68f,
                kind = i % 8,
                speedScale = 1.0f,
                visible = true,
            )
            placeGroundPropAtCurrentY(prop, prop.x)
            groundProps.add(prop)
        }
        val initialGroundCount = (6 + tier.coerceAtMost(3))
        for (i in 0 until initialGroundCount) {
            val ge = GroundEnemyUnit(
                x = ((i * 92f + rng.nextFloat() * 44f) % (WORLD_WIDTH - 64f)) + 32f,
                y = -50f - i * 85f,
                width = 34f,
                height = 30f,
                kind = i % 4,
                hp = groundHp,
                maxHp = groundHp,
                fireTimer = 1.3f + rng.nextFloat() * 1.1f,
                speedScale = 1.0f,
            )
            placeGroundEnemySafely(ge, ge.x)
            groundEnemies.add(ge)
        }
        for (i in 0 until 12) {
            val isHighLayer = i >= 7
            val cw = if (isHighLayer) 64f + rng.nextFloat() * 76f else 88f + rng.nextFloat() * 96f
            val ch = if (isHighLayer) 22f + rng.nextFloat() * 22f else 42f + rng.nextFloat() * 44f
            clouds.add(
                CloudProp(
                    x = rng.nextFloat() * WORLD_WIDTH,
                    y = -80f + rng.nextFloat() * (WORLD_HEIGHT + 160f),
                    width = cw,
                    height = ch,
                    speed = if (isHighLayer) 210f + rng.nextFloat() * 85f else 135f + rng.nextFloat() * 55f,
                    alpha = if (isHighLayer) 0.11f + rng.nextFloat() * 0.08f else 0.16f + rng.nextFloat() * 0.10f,
                    layer = if (isHighLayer) 1 else 0,
                )
            )
        }
    }

    private fun updateBackdropProps(dt: Float) {
        val groundSpeed = stageTheme.scrollSpeed
        val tier = currentDifficultyTier()
        val desiredGroundUnits = 5 + tier.coerceAtMost(4)
        val groundHp = 18 + tier * 7
        val activeWaveCombat = phase == PlayPhase.WAVE_COMBAT
        val bandMargin = 140f
        val bandTotal = WORLD_HEIGHT + bandMargin * 2f

        for (prop in groundProps) {
            prop.y += groundSpeed * prop.speedScale * dt
            if (prop.y > WORLD_HEIGHT + bandMargin) {
                prop.y -= bandTotal
                placeGroundPropAtCurrentY(prop, rng.nextFloat() * WORLD_WIDTH)
            }
        }
        if (activeWaveCombat && groundEnemies.size < desiredGroundUnits) {
            val ge = GroundEnemyUnit(
                x = 34f + rng.nextFloat() * (WORLD_WIDTH - 68f),
                y = -55f - rng.nextFloat() * 90f,
                width = 34f,
                height = 30f,
                kind = rng.nextInt(4),
                hp = groundHp,
                maxHp = groundHp,
                fireTimer = 1.4f + rng.nextFloat() * 1.0f,
                speedScale = 1.0f,
            )
            placeGroundEnemySafely(ge, ge.x)
            groundEnemies.add(ge)
        }
        val freezeScale = if (empFreezeTimer > 0f) 0.25f else 1f
        for (ge in groundEnemies) {
            ge.y += groundSpeed * ge.speedScale * dt
            if (ge.y - ge.height * 0.5f > WORLD_HEIGHT + 52f) {
                ge.y = -ge.height - 45f - rng.nextFloat() * 60f
                ge.hp = groundHp
                placeGroundEnemySafely(ge, rng.nextFloat() * (WORLD_WIDTH - 68f) + 34f)
            }
            if (ge.visible && activeWaveCombat && empFreezeTimer <= 0f) {
                ge.fireTimer -= dt * (1f + tier * 0.08f)
                if (ge.fireTimer <= 0f && ge.y in 24f..(WORLD_HEIGHT * 0.72f)) {
                    ge.fireTimer = (2.1f - tier * 0.08f).coerceAtLeast(1.1f) + rng.nextFloat() * 0.7f
                    val bulletSpd = (148f + tier * 9f).coerceAtMost(220f) * freezeScale
                    when (ge.kind) {
                        0 -> { // AA Tank twin shot
                            spawnAimedBullet(ge.x - 4f, ge.y, bulletSpd, BulletKind.ENEMY_NEEDLE)
                            spawnAimedBullet(ge.x + 4f, ge.y, bulletSpd, BulletKind.ENEMY_NEEDLE, spreadAngle = 0.14f)
                        }
                        1 -> { // Pillbox Bunker 3-way orb burst
                            for (a in spreadAngles3Wide) {
                                spawnAimedBullet(ge.x, ge.y, bulletSpd * 0.9f, BulletKind.ENEMY_ORB, spreadAngle = a)
                            }
                        }
                        2 -> { // Mobile SAM / Radar launcher
                            spawnAimedBullet(ge.x, ge.y, bulletSpd * 1.1f, BulletKind.ENEMY_PLASMA)
                        }
                        else -> { // Ground Rocket Infantry Squad
                            spawnAimedBullet(ge.x, ge.y, bulletSpd * 0.95f, BulletKind.ENEMY_NEEDLE)
                        }
                    }
                }
            }
        }
        for (cloud in clouds) {
            cloud.y += cloud.speed * dt
            if (cloud.y - cloud.height * 0.65f > WORLD_HEIGHT + 72f) {
                cloud.y = -cloud.height * 0.65f - 64f
                cloud.x = rng.nextFloat() * WORLD_WIDTH
            }
        }
    }

    private fun spawnPendingWaves() {
        val iterator = pendingWaves.iterator()
        while (iterator.hasNext()) {
            val wave = iterator.next()
            if (stageTime >= wave.triggerTimeSec) {
                val spawned = wave.spawnAction { nextEntityId++ }
                enemies.addAll(spawned)
                announceRareWaveMonsters(spawned)
                if (wave.setPieceBanner != null) {
                    activeSetPieceBanner = wave.setPieceBanner
                    setPieceBannerTimer = 2.6f
                    if (wave.setPieceBanner.startsWith("SET PIECE")) {
                        soundEngine.playWarning()
                    }
                }
                iterator.remove()
            }
        }
    }

    private fun updatePlayerTimers(dt: Float) {
        var inv = player.invulnTimer
        if (inv > 0f) inv = (inv - dt).coerceAtLeast(0f)
        var muzzle = player.muzzleFlashTimer
        if (muzzle > 0f) muzzle = (muzzle - dt).coerceAtLeast(0f)

        var shield = player.shield
        var regenTimer = player.shieldRegenTimer
        if (shield < jetType.maxShield) {
            regenTimer += dt
            if (regenTimer >= jetType.shieldRegenSec) {
                shield = (shield + 1).coerceAtMost(jetType.maxShield)
                regenTimer = 0f
                particles.add(
                    ParticleEntity(
                        x = player.x,
                        y = player.y,
                        vx = 0f,
                        vy = 0f,
                        size = 34f,
                        life = 0.30f,
                        maxLife = 0.30f,
                        color = Color(0xFF00E5FF),
                        isRing = true,
                    )
                )
                spawnFloatingText(player.x, player.y - 26f, "SHIELD +1", Color(0xFF00E5FF), 0.75f)
                soundEngine.playShieldRestore()
            }
        } else {
            regenTimer = 0f
        }

        var powerLv = player.powerLevel
        var powerTimer = player.powerDecayTimer
        if (powerLv > 1) {
            if (powerTimer <= 0f) powerTimer = 10.0f
            powerTimer -= dt
            if (powerTimer <= 0f) {
                powerLv = (powerLv - 1).coerceAtLeast(1)
                powerTimer = if (powerLv > 1) (powerTimer + 10.0f).coerceAtLeast(0.1f) else 0f
                spawnFloatingText(
                    x = player.x,
                    y = player.y - 34f,
                    text = "POWER DOWN LV$powerLv",
                    color = Color(0xFFFFB300),
                    life = 0.95f,
                )
            }
        } else {
            powerTimer = 0f
        }

        if (inv != player.invulnTimer ||
            muzzle != player.muzzleFlashTimer ||
            shield != player.shield ||
            regenTimer != player.shieldRegenTimer ||
            powerLv != player.powerLevel ||
            powerTimer != player.powerDecayTimer
        ) {
            player = player.copy(
                invulnTimer = inv,
                muzzleFlashTimer = muzzle,
                shield = shield,
                shieldRegenTimer = regenTimer,
                powerLevel = powerLv,
                powerDecayTimer = powerTimer,
            )
        }
    }

    private fun addPlayerBullet(
        kind: BulletKind,
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        baseDamage: Int,
        radius: Float,
        isPiercing: Boolean = false,
        isExplosive: Boolean = false,
    ) {
        val scaledDmg = (baseDamage * jetType.damageMultiplier).roundToInt().coerceAtLeast(1)
        val spdScale = jetType.bulletSpeedMultiplier
        playerBullets.add(
            BulletEntity(
                kind = kind,
                x = x,
                y = y,
                vx = vx * spdScale,
                vy = vy * spdScale,
                damage = scaledDmg,
                radius = radius,
                isPlayer = true,
                isPiercing = isPiercing,
                isExplosive = isExplosive,
            )
        )
    }

    private fun updatePlayerVirtualStick(dt: Float) {
        val rawX = virtualStickX + hardwareStickX + keyboardMoveX
        val rawY = virtualStickY + hardwareStickY + keyboardMoveY
        val rawMag = hypot(rawX, rawY)
        val focusScale = if (isPrecisionModeHeld) 0.52f else 1f

        if (rawMag > 0.001f) {
            wasStickOrMouseTargetActive = true
            val normX = if (rawMag > 1f) rawX / rawMag else rawX
            val normY = if (rawMag > 1f) rawY / rawMag else rawY
            val speedPerSec = 260f * jetType.speedMultiplier * movementSensitivity * focusScale
            val newX = (player.x + normX * speedPerSec * dt).coerceIn(20f, WORLD_WIDTH - 20f)
            val newY = (player.y + normY * speedPerSec * dt).coerceIn(48f, WORLD_HEIGHT - 36f)
            val tilt = when {
                normX < -0.22f -> -1
                normX > 0.22f -> 1
                else -> 0
            }
            player = player.copy(x = newX, y = newY, bankTilt = tilt)
            return
        }

        val targetX = mouseTargetX
        val targetY = mouseTargetY
        if (targetX != null && targetY != null) {
            wasStickOrMouseTargetActive = true
            val dx = targetX - player.x
            val dy = targetY - player.y
            val dist = hypot(dx, dy)
            if (dist > 0.35f) {
                val maxStep = 980f * jetType.speedMultiplier * movementSensitivity * focusScale * dt
                val ratio = (maxStep / dist).coerceAtMost(1f)
                val newX = (player.x + dx * ratio).coerceIn(20f, WORLD_WIDTH - 20f)
                val newY = (player.y + dy * ratio).coerceIn(48f, WORLD_HEIGHT - 36f)
                val tilt = when {
                    dx * ratio < -1.1f -> -1
                    dx * ratio > 1.1f -> 1
                    else -> 0
                }
                player = player.copy(x = newX, y = newY, bankTilt = tilt)
            } else if (player.bankTilt != 0) {
                player = player.copy(bankTilt = 0)
            }
            return
        }

        if (wasStickOrMouseTargetActive) {
            wasStickOrMouseTargetActive = false
            if (player.bankTilt != 0) {
                player = player.copy(bankTilt = 0)
            }
        }
    }

    private fun updatePlayerAutoFire(dt: Float) {
        val nextCd = (player.fireCooldown - dt).coerceAtLeast(0f)
        if (nextCd > 0f) {
            player = player.copy(fireCooldown = nextCd)
            return
        }
        val anyManualFireHeld = isPrimaryFirePressed || isHardwareFirePressed || isMouseFirePressed
        val shouldAutoFire = autoFireEnabled && !manualFireMode
        if (!shouldAutoFire && !anyManualFireHeld) {
            player = player.copy(fireCooldown = 0f)
            return
        }
        player = player.copy(
            fireCooldown = jetType.fireInterval,
            muzzleFlashTimer = 0.045f,
        )

        val px = player.x
        val py = player.y - 16f
        val lv = player.powerLevel
        val pan = ((px / WORLD_WIDTH) * 2f - 1f).coerceIn(-0.6f, 0.6f)

        when (jetType.weaponPattern) {
            WeaponPattern.SPREAD_VULCAN -> {
                addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 6f, py, 0f, -640f, 2, 4.5f)
                addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 6f, py, 0f, -640f, 2, 4.5f)
                if (lv >= 2) {
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 14f, py + 6f, -95f, -620f, 1, 4f)
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 14f, py + 6f, 95f, -620f, 1, 4f)
                }
                if (lv >= 3) {
                    addPlayerBullet(BulletKind.PLAYER_MISSILE, px - 20f, py + 8f, -35f, -380f, 3, 5f)
                    addPlayerBullet(BulletKind.PLAYER_MISSILE, px + 20f, py + 8f, 35f, -380f, 3, 5f)
                }
                if (lv >= 4) {
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 18f, py + 10f, -190f, -590f, 1, 4f)
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 18f, py + 10f, 190f, -590f, 1, 4f)
                }
                soundEngine.playWeaponShot(jetType.weaponPattern, pan = pan)
            }
            WeaponPattern.RAIL_LASER -> {
                addPlayerBullet(BulletKind.PLAYER_LASER, px - 5f, py, 0f, -760f, 2, 5f, isPiercing = false)
                addPlayerBullet(BulletKind.PLAYER_LASER, px + 5f, py, 0f, -760f, 2, 5f, isPiercing = false)
                if (lv >= 2) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px - 15f, py + 6f, -60f, -700f, 1, 4.2f)
                    addPlayerBullet(BulletKind.PLAYER_LASER, px + 15f, py + 6f, 60f, -700f, 1, 4.2f)
                }
                if (lv >= 3) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px, py - 4f, 0f, -820f, 3, 5.5f, isPiercing = true)
                }
                if (lv >= 4) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px - 18f, py + 8f, -135f, -700f, 2, 4.5f)
                    addPlayerBullet(BulletKind.PLAYER_LASER, px + 18f, py + 8f, 135f, -700f, 2, 4.5f)
                }
                soundEngine.playWeaponShot(jetType.weaponPattern, pan = pan)
            }
            WeaponPattern.HEAVY_GATLING -> {
                addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 7f, py, -15f, -580f, 2, 5f)
                addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 7f, py, 15f, -580f, 2, 5f)
                addPlayerBullet(BulletKind.PLAYER_VULCAN, px, py - 4f, 0f, -610f, 2, 5f)
                if (lv >= 2) {
                    addPlayerBullet(BulletKind.PLAYER_ROCKET, px - 16f, py + 6f, 0f, -490f, 3, 6f, isExplosive = true)
                    addPlayerBullet(BulletKind.PLAYER_ROCKET, px + 16f, py + 6f, 0f, -490f, 3, 6f, isExplosive = true)
                }
                if (lv >= 3) {
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 14f, py + 4f, -110f, -560f, 2, 4.5f)
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 14f, py + 4f, 110f, -560f, 2, 4.5f)
                }
                if (lv >= 4) {
                    addPlayerBullet(BulletKind.PLAYER_ROCKET, px, py - 8f, 0f, -530f, 4, 7f, isExplosive = true)
                }
                soundEngine.playWeaponShot(jetType.weaponPattern, pan = pan)
            }
            WeaponPattern.TRIPLE_PLASMA -> {
                addPlayerBullet(BulletKind.PLAYER_LASER, px, py - 6f, 0f, -680f, 3, 6f)
                addPlayerBullet(BulletKind.PLAYER_LASER, px - 12f, py + 4f, -38f, -660f, 2, 4.8f)
                addPlayerBullet(BulletKind.PLAYER_LASER, px + 12f, py + 4f, 38f, -660f, 2, 4.8f)
                if (lv >= 2) {
                    addPlayerBullet(BulletKind.PLAYER_ROCKET, px - 18f, py + 8f, -45f, -560f, 2, 5.5f, isExplosive = true)
                    addPlayerBullet(BulletKind.PLAYER_ROCKET, px + 18f, py + 8f, 45f, -560f, 2, 5.5f, isExplosive = true)
                }
                if (lv >= 3) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px - 8f, py - 2f, 0f, -720f, 2, 5f, isPiercing = true)
                    addPlayerBullet(BulletKind.PLAYER_LASER, px + 8f, py - 2f, 0f, -720f, 2, 5f, isPiercing = true)
                }
                if (lv >= 4) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px - 22f, py + 10f, -155f, -640f, 2, 4.5f)
                    addPlayerBullet(BulletKind.PLAYER_LASER, px + 22f, py + 10f, 155f, -640f, 2, 4.5f)
                }
                soundEngine.playWeaponShot(jetType.weaponPattern, pan = pan)
            }
            WeaponPattern.SIDEWINDER_SWARM -> {
                addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 5f, py, 0f, -660f, 2, 4.5f)
                addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 5f, py, 0f, -660f, 2, 4.5f)
                addPlayerBullet(BulletKind.PLAYER_MISSILE, px - 14f, py + 4f, -80f, -410f, 2, 5f)
                addPlayerBullet(BulletKind.PLAYER_MISSILE, px + 14f, py + 4f, 80f, -410f, 2, 5f)
                if (lv >= 2) {
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 12f, py + 4f, -70f, -630f, 1, 4f)
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 12f, py + 4f, 70f, -630f, 1, 4f)
                }
                if (lv >= 3) {
                    addPlayerBullet(BulletKind.PLAYER_MISSILE, px - 22f, py + 10f, -140f, -380f, 3, 5.2f)
                    addPlayerBullet(BulletKind.PLAYER_MISSILE, px + 22f, py + 10f, 140f, -380f, 3, 5.2f)
                }
                if (lv >= 4) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px, py - 6f, 0f, -750f, 2, 5f)
                }
                soundEngine.playWeaponShot(jetType.weaponPattern, pan = pan)
            }
            WeaponPattern.TWIN_HELIX -> {
                val wave = sin(animClock * 16f) * 140f
                addPlayerBullet(BulletKind.PLAYER_LASER, px - 6f, py, wave, -700f, 2, 4.8f)
                addPlayerBullet(BulletKind.PLAYER_LASER, px + 6f, py, -wave, -700f, 2, 4.8f)
                if (lv >= 2) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px, py - 4f, 0f, -720f, 2, 4.5f)
                }
                if (lv >= 3) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px - 15f, py + 6f, -95f, -680f, 2, 4.5f)
                    addPlayerBullet(BulletKind.PLAYER_LASER, px + 15f, py + 6f, 95f, -680f, 2, 4.5f)
                }
                if (lv >= 4) {
                    addPlayerBullet(BulletKind.PLAYER_MISSILE, px - 18f, py + 8f, -60f, -420f, 3, 5f)
                    addPlayerBullet(BulletKind.PLAYER_MISSILE, px + 18f, py + 8f, 60f, -420f, 3, 5f)
                }
                soundEngine.playWeaponShot(jetType.weaponPattern, pan = pan)
            }
            WeaponPattern.CROSS_BLASTER -> {
                addPlayerBullet(BulletKind.PLAYER_LASER, px, py - 6f, 0f, -720f, 2, 4.8f)
                addPlayerBullet(BulletKind.PLAYER_LASER, px - 10f, py + 2f, -110f, -650f, 2, 4.5f)
                addPlayerBullet(BulletKind.PLAYER_LASER, px + 10f, py + 2f, 110f, -650f, 2, 4.5f)
                if (lv >= 2) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px - 6f, py, 0f, -720f, 2, 4.5f)
                    addPlayerBullet(BulletKind.PLAYER_LASER, px + 6f, py, 0f, -720f, 2, 4.5f)
                }
                if (lv >= 3) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px - 16f, py + 6f, -210f, -640f, 1, 4.2f)
                    addPlayerBullet(BulletKind.PLAYER_LASER, px + 16f, py + 6f, 210f, -640f, 1, 4.2f)
                }
                if (lv >= 4) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px, py - 8f, 0f, -800f, 3, 5.5f, isPiercing = true)
                }
                soundEngine.playWeaponShot(jetType.weaponPattern, pan = pan)
            }
            WeaponPattern.PRISM_BEAM -> {
                addPlayerBullet(BulletKind.PLAYER_LASER, px - 4f, py - 4f, 0f, -790f, 2, 5f, isPiercing = true)
                addPlayerBullet(BulletKind.PLAYER_LASER, px + 4f, py - 4f, 0f, -790f, 2, 5f, isPiercing = true)
                if (lv >= 2) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px - 13f, py + 4f, -80f, -720f, 2, 4.5f)
                    addPlayerBullet(BulletKind.PLAYER_LASER, px + 13f, py + 4f, 80f, -720f, 2, 4.5f)
                }
                if (lv >= 3) {
                    addPlayerBullet(BulletKind.PLAYER_MISSILE, px - 20f, py + 8f, -50f, -410f, 3, 5f)
                    addPlayerBullet(BulletKind.PLAYER_MISSILE, px + 20f, py + 8f, 50f, -410f, 3, 5f)
                }
                if (lv >= 4) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px - 16f, py + 6f, -150f, -710f, 2, 4.8f)
                    addPlayerBullet(BulletKind.PLAYER_LASER, px + 16f, py + 6f, 150f, -710f, 2, 4.8f)
                }
                soundEngine.playWeaponShot(jetType.weaponPattern, pan = pan)
            }
        }
    }

    private fun updateBombEffect(dt: Float) {
        val bomb = activeBomb ?: return
        bomb.timer += dt
        bomb.subTickTimer -= dt

        if (bomb.subTickTimer <= 0f) {
            bomb.subTickTimer = 0.12f
            convertEnemyBulletsToBonus()

            // Damage all active enemies
            val enemyIter = enemies.iterator()
            while (enemyIter.hasNext()) {
                val e = enemyIter.next()
                e.hp -= 5
                e.hitFlashTimer = 0.08f
                if (e.hp <= 0) {
                    handleEnemyDestroyed(e)
                    enemyIter.remove()
                }
            }

            // Damage boss
            boss?.let { b ->
                if (b.y > 0f) {
                    damageBoss(b, 14)
                }
            }

            // Extra spectacle explosions for Carpet Strike & Phoenix Rain bombs
            if (bomb.jetType.bombPattern == BombPattern.CARPET_STRIKE ||
                bomb.jetType.bombPattern == BombPattern.PHOENIX_RAIN
            ) {
                val bx = 40f + rng.nextFloat() * (WORLD_WIDTH - 80f)
                val by = 80f + rng.nextFloat() * (WORLD_HEIGHT - 200f)
                spawnExplosion(bx, by, large = true)
            }
        }

        if (bomb.timer >= bomb.duration) {
            activeBomb = null
        }
    }

    private fun updateSpecialEffect(dt: Float) {
        val sp = activeSpecial ?: return
        sp.timer += dt
        sp.subTickTimer -= dt

        if (sp.subTickTimer <= 0f) {
            sp.subTickTimer = 0.14f
            val dmgScale = jetType.damageMultiplier
            when (sp.style) {
                SpecialMoveStyle.HYPER_LASER_BEAM -> {
                    damageColumn(player.x, halfWidth = 34f, dmg = ((26 + player.powerLevel * 8) * dmgScale).roundToInt())
                }
                SpecialMoveStyle.ION_SHOCKWAVE_RING -> {
                    convertEnemyBulletsToBonus()
                    val progress = (sp.timer / sp.duration).coerceIn(0f, 1f)
                    val ringR = progress * WORLD_HEIGHT * 0.72f
                    val ringDmg = ((24 + player.powerLevel * 6) * dmgScale).roundToInt()
                    val eIter = enemies.iterator()
                    while (eIter.hasNext()) {
                        val e = eIter.next()
                        val d = hypot(e.x - player.x, e.y - player.y)
                        if (kotlin.math.abs(d - ringR) < 72f) {
                            e.hp -= ringDmg
                            e.hitFlashTimer = 0.08f
                            if (e.hp <= 0) {
                                handleEnemyDestroyed(e)
                                eIter.remove()
                            }
                        }
                    }
                }
                SpecialMoveStyle.NAPALM_CARPET_DROP -> {
                    val tx = 36f + rng.nextFloat() * (WORLD_WIDTH - 72f)
                    val ty = 70f + rng.nextFloat() * (WORLD_HEIGHT - 160f)
                    spawnExplosion(tx, ty, large = true)
                    soundEngine.playExplosion(large = false)
                    val airDmg = ((35 + player.powerLevel * 8) * dmgScale).roundToInt()
                    val groundDmg = ((45 + player.powerLevel * 10) * dmgScale).roundToInt()
                    val eIter = enemies.iterator()
                    while (eIter.hasNext()) {
                        val e = eIter.next()
                        if (hypot(e.x - tx, e.y - ty) < 88f) {
                            e.hp -= airDmg
                            if (e.hp <= 0) {
                                handleEnemyDestroyed(e)
                                eIter.remove()
                            }
                        }
                    }
                    val geIter = groundEnemies.iterator()
                    while (geIter.hasNext()) {
                        val ge = geIter.next()
                        if (ge.visible && ge.y > -10f && hypot(ge.x - tx, ge.y - ty) < 96f) {
                            ge.hp -= groundDmg
                            if (ge.hp <= 0) {
                                handleGroundEnemyDestroyed(ge)
                                geIter.remove()
                            }
                        }
                    }
                    boss?.let { b -> if (b.y > 0f) damageBoss(b, (22 * dmgScale).roundToInt()) }
                }
                SpecialMoveStyle.EMP_TIME_FREEZE -> {
                    convertEnemyBulletsToBonus()
                }
                SpecialMoveStyle.ORBITAL_PRISM_STRIKE -> {
                    val colDmg = ((18 + player.powerLevel * 5) * dmgScale).roundToInt()
                    for (col in 1..5) {
                        damageColumn(col * (WORLD_WIDTH / 6f), halfWidth = 22f, dmg = colDmg)
                    }
                }
                SpecialMoveStyle.WINGMAN_BLITZ_VOLLEY -> {
                    fireWingmanFanVolley(damagePerBolt = ((6 + player.powerLevel * 2) * dmgScale).roundToInt().coerceAtLeast(1))
                }
                SpecialMoveStyle.PLASMA_VORTEX_SURGE -> {
                    convertEnemyBulletsToBonus()
                    val vortexDmg = ((28 + player.powerLevel * 6) * dmgScale).roundToInt()
                    val eIter = enemies.iterator()
                    while (eIter.hasNext()) {
                        val e = eIter.next()
                        if (hypot(e.x - player.x, e.y - player.y) < 165f) {
                            e.hp -= vortexDmg
                            e.hitFlashTimer = 0.08f
                            if (e.hp <= 0) {
                                handleEnemyDestroyed(e)
                                eIter.remove()
                            }
                        }
                    }
                    boss?.let { b -> if (b.y > 0f) damageBoss(b, (22 * dmgScale).roundToInt()) }
                }
                SpecialMoveStyle.SEEKER_MISSILE_SWARM -> {
                    convertEnemyBulletsToBonus()
                }
            }
        }

        if (sp.timer >= sp.duration) {
            activeSpecial = null
        }
    }

    private fun updateEnemies(dt: Float) {
        val tier = currentDifficultyTier()
        val motionScale = if (empFreezeTimer > 0f) 0.25f else 1f
        val iter = enemies.iterator()
        while (iter.hasNext()) {
            val e = iter.next()
            e.age += dt * motionScale
            if (e.hitFlashTimer > 0f) e.hitFlashTimer = (e.hitFlashTimer - dt).coerceAtLeast(0f)

            when (e.behavior) {
                EnemyBehavior.STRAIGHT_DOWN -> {
                    e.x += e.vx * dt * motionScale
                    e.y += e.vy * dt * motionScale
                }
                EnemyBehavior.SINE_SWOOP -> {
                    e.x += sin(e.age * 3.2f + e.phaseSeed) * 115f * dt * motionScale
                    e.y += e.vy * dt * motionScale
                }
                EnemyBehavior.DIVE_BANK_LEFT -> {
                    e.x -= (55f + e.age * 35f) * dt * motionScale
                    e.y += e.vy * dt * motionScale
                }
                EnemyBehavior.DIVE_BANK_RIGHT -> {
                    e.x += (55f + e.age * 35f) * dt * motionScale
                    e.y += e.vy * dt * motionScale
                }
                EnemyBehavior.HOVER_AND_SPREAD -> {
                    val hoverTargetY = if (e.kind.isHeavyBomber) 128f else 185f
                    if (e.y < hoverTargetY) {
                        e.y += e.vy * dt * motionScale
                    } else if (e.age < 5.5f) {
                        e.x += sin(e.age * 1.6f + e.phaseSeed) * 42f * dt * motionScale
                    } else {
                        e.y += (e.vy * 1.4f) * dt * motionScale
                    }
                }
                EnemyBehavior.NAVAL_CRUISE -> {
                    e.y += e.vy * dt * motionScale
                }
                EnemyBehavior.ACE_FLANK -> {
                    if (e.age < 1.2f) {
                        e.y += e.vy * dt * motionScale
                    } else if (e.age < 3.4f) {
                        val dir = if (player.x > e.x) 1f else -1f
                        e.x += dir * 82f * dt * motionScale
                        e.y += 28f * dt * motionScale
                    } else {
                        e.y += e.vy * 1.35f * dt * motionScale
                    }
                }
                EnemyBehavior.FIGURE_EIGHT -> {
                    val center = e.anchorX.coerceIn(72f, WORLD_WIDTH - 72f)
                    e.x = (center + sin(e.age * 2.1f + e.phaseSeed) * 62f).coerceIn(24f, WORLD_WIDTH - 24f)
                    e.y += (e.vy * 0.62f + sin(e.age * 4.2f + e.phaseSeed) * 46f) * dt * motionScale
                }
                EnemyBehavior.BOOMERANG_DIVE -> {
                    val vyFactor = when {
                        e.age < 1.45f -> 1.35f
                        e.age < 2.25f -> -0.58f
                        else -> 1.48f
                    }
                    e.x += cos(e.age * 2.4f + e.phaseSeed) * 58f * dt * motionScale
                    e.y += e.vy * vyFactor * dt * motionScale
                }
                EnemyBehavior.TELEPORT_BLINK -> {
                    e.stateTimer += dt * motionScale
                    if (e.y < 110f) {
                        e.y += e.vy * 0.9f * dt * motionScale
                    } else {
                        e.y += e.vy * 0.25f * dt * motionScale
                    }
                    if (e.stateTimer >= 2.0f) {
                        e.stateTimer = 0f
                        val offset = if (e.x < WORLD_WIDTH * 0.5f) 115f else -115f
                        val jitter = sin(e.age * 7.3f + e.phaseSeed) * 42f
                        e.x = (e.x + offset + jitter).coerceIn(36f, WORLD_WIDTH - 36f)
                        e.alpha = 0.35f
                        e.fireTimer = 0.22f
                    } else {
                        e.alpha = (e.alpha + dt * 2.2f).coerceAtMost(1f)
                    }
                }
                EnemyBehavior.BURST_DASH -> {
                    val phase = (e.age + e.phaseSeed) % 1.8f
                    if (phase < 1.15f) {
                        e.y += e.vy * 0.38f * dt * motionScale
                        e.x += sin(e.age * 3.0f + e.phaseSeed) * 28f * dt * motionScale
                    } else {
                        val dir = if (player.x > e.x) 1f else -1f
                        e.x += dir * 64f * dt * motionScale
                        e.y += e.vy * 2.15f * dt * motionScale
                    }
                }
                EnemyBehavior.ZIGZAG_STRAFE -> {
                    val zigDir = if (((e.age * 2.2f + e.phaseSeed).toInt() and 1) == 0) 1f else -1f
                    e.x = (e.x + zigDir * 135f * dt * motionScale).coerceIn(24f, WORLD_WIDTH - 24f)
                    e.y += e.vy * 0.92f * dt * motionScale
                }
                EnemyBehavior.PINCER_FLANK -> {
                    val targetX = if (e.age < 2.2f) player.x else (if (e.anchorX < WORLD_WIDTH * 0.5f) 28f else WORLD_WIDTH - 28f)
                    val dx = (targetX - e.x).coerceIn(-125f, 125f)
                    e.x += dx * 1.3f * dt * motionScale
                    e.y += e.vy * 0.85f * dt * motionScale
                }
                EnemyBehavior.KAMIKAZE_LOCK -> {
                    if (e.age < 1.1f) {
                        val aimX = (player.x - e.x).coerceIn(-90f, 90f)
                        e.vx += (aimX * 2.2f - e.vx) * (dt * 4f).coerceAtMost(1f)
                        e.y += e.vy * 0.72f * dt * motionScale
                    } else {
                        val ang = atan2(player.y - e.y, player.x - e.x)
                        val spd = (e.vy * 1.75f).coerceAtLeast(165f)
                        e.vx = cos(ang) * spd * 0.45f
                        e.y += maxOf(95f, sin(ang) * spd) * dt * motionScale
                    }
                    e.x += e.vx * dt * motionScale
                }
                EnemyBehavior.OSCILLATING_WALL -> {
                    val waveAmp = (WORLD_WIDTH * 0.34f).coerceAtMost(128f)
                    e.x = (WORLD_WIDTH * 0.5f + sin(e.age * 1.35f + e.phaseSeed) * waveAmp).coerceIn(30f, WORLD_WIDTH - 30f)
                    e.y += e.vy * 0.52f * dt * motionScale
                }
                EnemyBehavior.SNIPER_PAUSE -> {
                    if (e.y < 145f) {
                        e.y += e.vy * 1.1f * dt * motionScale
                    } else if (e.age < 4.6f) {
                        e.x += sin(e.age * 0.9f + e.phaseSeed) * 14f * dt * motionScale
                    } else {
                        e.y += e.vy * 1.65f * dt * motionScale
                    }
                }
                EnemyBehavior.ORBIT_SPIRAL -> {
                    val center = e.anchorX.coerceIn(72f, WORLD_WIDTH - 72f)
                    val radius = 36f + 16f * sin(e.age * 1.4f + e.phaseSeed)
                    val ang = e.age * 3.1f + e.phaseSeed
                    e.x = (center + cos(ang) * radius).coerceIn(24f, WORLD_WIDTH - 24f)
                    e.y += (e.vy * 0.55f + sin(ang) * 58f) * dt * motionScale
                }
                EnemyBehavior.MINE_LAYER -> {
                    val sway = sin(e.age * 1.7f + e.phaseSeed) * 95f
                    e.x = (e.x + sway * dt * motionScale).coerceIn(32f, WORLD_WIDTH - 32f)
                    e.y += e.vy * 0.56f * dt * motionScale
                }
                EnemyBehavior.CORKSCREW_DIVE -> {
                    e.x = (e.x + cos(e.age * 6.5f + e.phaseSeed) * 130f * dt * motionScale).coerceIn(22f, WORLD_WIDTH - 22f)
                    e.y += (e.vy * 1.05f + sin(e.age * 6.5f + e.phaseSeed) * 60f) * dt * motionScale
                }
                EnemyBehavior.STEALTH_FADE -> {
                    e.x = (e.x + sin(e.age * 2.2f + e.phaseSeed) * 74f * dt * motionScale).coerceIn(26f, WORLD_WIDTH - 26f)
                    e.y += e.vy * 0.72f * dt * motionScale
                    val fade = 0.55f + 0.45f * sin(e.age * 3.4f + e.phaseSeed)
                    e.alpha = fade.coerceIn(0.24f, 1f)
                }
                EnemyBehavior.MORTAR_LOB -> {
                    val cycle = (e.age + e.phaseSeed) % 2.4f
                    if (cycle < 1.3f) {
                        e.y += e.vy * 0.85f * dt * motionScale
                    } else {
                        e.y += e.vy * 0.12f * dt * motionScale
                    }
                }
                EnemyBehavior.EMP_PULSE -> {
                    val targetY = 162f + (e.phaseSeed % 3f) * 16f
                    if (e.y < targetY) {
                        e.y += e.vy * dt * motionScale
                    } else if (e.age < 5.2f) {
                        e.x = (e.x + sin(e.age * 1.25f + e.phaseSeed) * 34f * dt * motionScale).coerceIn(32f, WORLD_WIDTH - 32f)
                    } else {
                        e.y += e.vy * 1.25f * dt * motionScale
                    }
                }
                EnemyBehavior.SIDE_SWEEP -> {
                    val dir = if (e.anchorX < WORLD_WIDTH * 0.5f) 1f else -1f
                    if (e.y < 140f) {
                        e.y += e.vy * 1.15f * dt * motionScale
                    } else if (e.age < 3.6f) {
                        e.x += dir * 112f * dt * motionScale
                        e.y += e.vy * 0.18f * dt * motionScale
                    } else {
                        e.y += e.vy * 1.45f * dt * motionScale
                    }
                }
                EnemyBehavior.TWIN_SYNC -> {
                    val mirror = if (e.anchorX < WORLD_WIDTH * 0.5f) 1f else -1f
                    e.x = (e.x + sin(e.age * 2.8f + e.phaseSeed) * 92f * mirror * dt * motionScale).coerceIn(26f, WORLD_WIDTH - 26f)
                    e.y += e.vy * 0.80f * dt * motionScale
                }
                EnemyBehavior.REAR_AMBUSH -> {
                    if (e.age < 1.35f) {
                        val edgeX = if (e.anchorX < WORLD_WIDTH * 0.5f) 28f else WORLD_WIDTH - 28f
                        e.x += (edgeX - e.x) * (dt * 3f).coerceAtMost(1f)
                        e.y += e.vy * 1.45f * dt * motionScale
                    } else {
                        val cutDir = if (e.anchorX < WORLD_WIDTH * 0.5f) 1f else -1f
                        e.x += cutDir * 124f * dt * motionScale
                        e.y += e.vy * 0.35f * dt * motionScale
                    }
                }
                EnemyBehavior.GALAGA_LOOP_ENTRY -> {
                    // Classic Galaga sweeping outer entry with a 360-degree loop-the-loop before settling into grid slot
                    val fromLeft = e.anchorX < WORLD_WIDTH * 0.5f
                    val dir = if (fromLeft) 1f else -1f
                    if (e.age < 1.15f) {
                        val t = e.age / 1.15f
                        val sweepX = if (fromLeft) -20f + t * (WORLD_WIDTH * 0.62f) else WORLD_WIDTH + 20f - t * (WORLD_WIDTH * 0.62f)
                        val sweepY = -18f + t * 230f
                        e.x += (sweepX - e.x) * (dt * 7.5f).coerceAtMost(1f)
                        e.y += (sweepY - e.y) * (dt * 7.5f).coerceAtMost(1f)
                    } else if (e.age < 2.25f) {
                        val ang = ((e.age - 1.15f) / 1.10f) * (2f * PI.toFloat())
                        val centerX = WORLD_WIDTH * 0.5f - dir * 56f
                        val centerY = 195f
                        val tx = centerX + sin(ang) * 58f * dir
                        val ty = centerY + cos(ang) * 46f
                        e.x += (tx - e.x) * (dt * 9.5f).coerceAtMost(1f)
                        e.y += (ty - e.y) * (dt * 9.5f).coerceAtMost(1f)
                    } else if (e.age < 6.4f) {
                        val breatheX = e.anchorX + sin(animClock * 2.1f) * 28f
                        val breatheY = e.anchorY + sin(animClock * 3.4f + e.phaseSeed) * 6f
                        e.x += (breatheX - e.x) * (dt * 4.4f).coerceAtMost(1f)
                        e.y += (breatheY - e.y) * (dt * 4.4f).coerceAtMost(1f)
                    } else {
                        val diveT = e.age - 6.4f
                        e.x = (e.x + sin(diveT * 4.2f + e.phaseSeed) * 98f * dir * dt * motionScale).coerceIn(24f, WORLD_WIDTH - 24f)
                        e.y += e.vy * 1.48f * dt * motionScale
                    }
                }
                EnemyBehavior.GALAGA_GRID_HOVER -> {
                    // Slides neatly into classic dual-row formation, pulses left-right together, then breaks rank to dive
                    val breakTime = 4.2f + (e.phaseSeed % 2.8f)
                    if (e.age < breakTime) {
                        val formX = e.anchorX + sin(animClock * 1.95f) * 32f
                        val formY = e.anchorY + sin(animClock * 3.1f + e.phaseSeed) * 5f
                        e.x += (formX - e.x) * (dt * 3.9f).coerceAtMost(1f)
                        e.y += (formY - e.y) * (dt * 3.2f).coerceAtMost(1f)
                    } else {
                        val aimDx = (player.x - e.x).coerceIn(-160f, 160f)
                        val wave = sin((e.age - breakTime) * 5.2f + e.phaseSeed) * 68f
                        e.x = (e.x + (aimDx * 0.65f + wave) * dt * motionScale).coerceIn(24f, WORLD_WIDTH - 24f)
                        e.y += e.vy * 1.52f * dt * motionScale
                    }
                }
                EnemyBehavior.GALAGA_SWOOP_DIVE -> {
                    // Brief formation hold, then dramatic curving swoop-dive arc straight across player lane
                    val holdTime = 1.65f + (e.phaseSeed % 1.4f)
                    if (e.age < holdTime) {
                        val formX = e.anchorX + sin(animClock * 2.1f) * 26f
                        val formY = e.anchorY
                        e.x += (formX - e.x) * (dt * 4.5f).coerceAtMost(1f)
                        e.y += (formY - e.y) * (dt * 4.0f).coerceAtMost(1f)
                    } else {
                        val dtDive = e.age - holdTime
                        val sideDir = if (e.anchorX < WORLD_WIDTH * 0.5f) 1f else -1f
                        val arcVx = cos(dtDive * 2.6f) * 145f * sideDir + (player.x - e.x).coerceIn(-110f, 110f) * 0.35f
                        e.x = (e.x + arcVx * dt * motionScale).coerceIn(24f, WORLD_WIDTH - 24f)
                        e.y += e.vy * (1.25f + (dtDive * 0.25f).coerceAtMost(0.75f)) * dt * motionScale
                    }
                }
                EnemyBehavior.GALAGA_ARC_CHALLENGE -> {
                    // Classic Galaga Challenging Stage smooth mirrored ribbon weaving across the arena
                    val fromLeft = e.anchorX < WORLD_WIDTH * 0.5f
                    val dir = if (fromLeft) 1f else -1f
                    val t = e.age
                    val vxTarget = cos(t * 2.85f + e.phaseSeed) * 175f * dir
                    val vyTarget = e.vy * (0.78f + 0.55f * sin(t * 2.4f + e.phaseSeed))
                    e.x = (e.x + vxTarget * dt * motionScale).coerceIn(24f, WORLD_WIDTH - 24f)
                    e.y += vyTarget * dt * motionScale
                }
            }

            // Enemy firing logic (paused during EMP freeze)
            if (empFreezeTimer <= 0f) {
                e.fireTimer -= dt * (1f + tier * 0.04f)
                if (e.fireTimer <= 0f && e.y in 20f..(WORLD_HEIGHT - 120f)) {
                    fireEnemyPattern(e)
                }
            }

            // Player collision check (non-ground units only!)
            if (!e.kind.isGroundOrNaval && player.invulnTimer <= 0f) {
                val dist = hypot(e.x - player.x, e.y - player.y)
                if (dist < e.kind.radius + 5f) {
                    damagePlayer()
                }
            }

            if (e.y > WORLD_HEIGHT + 90f || e.x < -80f || e.x > WORLD_WIDTH + 80f) {
                if (isGalagaEnemy(e.kind)) {
                    // Galaga enemies must be destroyed to resume progression; wrap off-screen units back to the top.
                    e.y = -32f
                    e.x = e.anchorX.coerceIn(32f, WORLD_WIDTH - 32f)
                    e.age = 0f
                } else {
                    iter.remove()
                }
            }
        }
    }

    private fun fireEnemyPattern(e: EnemyEntity) {
        val tier = currentDifficultyTier()
        val stageBoost = if (gameMode == GameMode.ENDLESS) {
            (1f + (endlessLoop - 1) * 0.12f + (endlessWave - 1) * 0.012f + tier * 0.09f).coerceAtMost(1.95f)
        } else {
            val stageProgress = (currentStageNumber - 1).toFloat() / (CampaignPack.STAGES_PER_CAMPAIGN - 1)
            ((1f + stageProgress * 0.45f + tier * 0.04f) * campaign.speedFactor).coerceAtMost(1.95f)
        }
        if (e.rarity != BossRarity.STANDARD) {
            val isSecret = e.rarity == BossRarity.SECRET
            e.fireTimer = (if (isSecret) 0.92f else 1.08f) / stageBoost
            val baseAng = atan2(player.y - (e.y + 10f), player.x - e.x)
            val spokes = if (isSecret) 5 else 3
            val half = spokes / 2
            val initSpd = (if (isSecret) 215f else 195f) * stageBoost
            for (i in -half..half) {
                val ang = baseAng + i * 0.19f
                val curveTurn = i * (if (isSecret) 0.24f else 0.18f)
                enemyBullets.add(
                    BulletEntity(
                        kind = if (isSecret) BulletKind.ENEMY_PLASMA else BulletKind.ENEMY_NEEDLE,
                        x = e.x,
                        y = e.y + 10f,
                        vx = cos(ang) * initSpd,
                        vy = sin(ang) * initSpd,
                        damage = 1,
                        radius = if (isSecret) 5.2f else 4.8f,
                        isPlayer = false,
                        accel = if (isSecret) 155f else 125f,
                        turnRate = curveTurn,
                        maxSpeed = 410f,
                    )
                )
            }
            return
        }
        when (e.behavior) {
            EnemyBehavior.SNIPER_PAUSE -> {
                e.fireTimer = 1.45f / stageBoost
                spawnAimedBullet(e.x, e.y + 14f, 305f * stageBoost, BulletKind.ENEMY_NEEDLE)
                spawnAimedBullet(e.x, e.y + 14f, 255f * stageBoost, BulletKind.ENEMY_NEEDLE, spreadAngle = -0.08f)
                spawnAimedBullet(e.x, e.y + 14f, 255f * stageBoost, BulletKind.ENEMY_NEEDLE, spreadAngle = 0.08f)
                return
            }
            EnemyBehavior.ORBIT_SPIRAL -> {
                e.fireTimer = 0.85f / stageBoost
                val baseAng = e.age * 2.8f + e.phaseSeed
                for (k in 0 until 4) {
                    val ang = baseAng + k * (PI.toFloat() * 0.5f)
                    enemyBullets.add(
                        BulletEntity(
                            kind = BulletKind.ENEMY_PLASMA,
                            x = e.x,
                            y = e.y + 6f,
                            vx = cos(ang) * 148f * stageBoost,
                            vy = sin(ang) * 148f * stageBoost,
                            damage = 1,
                            radius = 4.8f,
                            isPlayer = false,
                            turnRate = 0.22f,
                        )
                    )
                }
                return
            }
            EnemyBehavior.MINE_LAYER -> {
                e.fireTimer = 1.65f / stageBoost
                val spokes = 6
                for (k in 0 until spokes) {
                    val ang = (2f * PI.toFloat() * k) / spokes + e.phaseSeed
                    enemyBullets.add(
                        BulletEntity(
                            kind = BulletKind.ENEMY_RING,
                            x = e.x,
                            y = e.y + 8f,
                            vx = cos(ang) * 92f * stageBoost,
                            vy = sin(ang) * 92f * stageBoost + 32f,
                            damage = 1,
                            radius = 5.4f,
                            isPlayer = false,
                        )
                    )
                }
                return
            }
            EnemyBehavior.EMP_PULSE -> {
                e.fireTimer = 1.55f / stageBoost
                val count = (10 + campaign.number).coerceAtMost(14)
                for (k in 0 until count) {
                    val ang = (2f * PI.toFloat() * k) / count + e.age * 0.5f
                    enemyBullets.add(
                        BulletEntity(
                            kind = BulletKind.ENEMY_RING,
                            x = e.x,
                            y = e.y + 6f,
                            vx = cos(ang) * 124f * stageBoost,
                            vy = sin(ang) * 124f * stageBoost,
                            damage = 1,
                            radius = 5.2f,
                            isPlayer = false,
                        )
                    )
                }
                return
            }
            EnemyBehavior.MORTAR_LOB -> {
                e.fireTimer = 1.60f / stageBoost
                for (a in spreadAngles5Wide) {
                    spawnAimedBullet(e.x, e.y + 10f, 168f * stageBoost, BulletKind.ENEMY_ORB, spreadAngle = a)
                }
                return
            }
            EnemyBehavior.TELEPORT_BLINK, EnemyBehavior.STEALTH_FADE -> {
                e.fireTimer = 1.15f / stageBoost
                for (a in spreadAngles3Wide) {
                    spawnAimedBullet(e.x, e.y + 10f, 228f * stageBoost, BulletKind.ENEMY_PLASMA, spreadAngle = a)
                }
                return
            }
            EnemyBehavior.CORKSCREW_DIVE, EnemyBehavior.FIGURE_EIGHT, EnemyBehavior.TWIN_SYNC -> {
                e.fireTimer = 1.22f / stageBoost
                val baseAng = atan2(player.y - (e.y + 10f), player.x - e.x)
                for (i in -1..1) {
                    val ang = baseAng + i * 0.20f
                    enemyBullets.add(
                        BulletEntity(
                            kind = BulletKind.ENEMY_NEEDLE,
                            x = e.x,
                            y = e.y + 10f,
                            vx = cos(ang) * 205f * stageBoost,
                            vy = sin(ang) * 205f * stageBoost,
                            damage = 1,
                            radius = 4.6f,
                            isPlayer = false,
                            turnRate = i * 0.16f,
                        )
                    )
                }
                return
            }
            EnemyBehavior.BOOMERANG_DIVE, EnemyBehavior.BURST_DASH, EnemyBehavior.REAR_AMBUSH -> {
                e.fireTimer = 1.28f / stageBoost
                spawnAimedBullet(e.x, e.y + 12f, 232f * stageBoost, BulletKind.ENEMY_NEEDLE, spreadAngle = -0.15f)
                spawnAimedBullet(e.x, e.y + 12f, 232f * stageBoost, BulletKind.ENEMY_NEEDLE, spreadAngle = 0.15f)
                return
            }
            EnemyBehavior.GALAGA_LOOP_ENTRY,
            EnemyBehavior.GALAGA_GRID_HOVER,
            EnemyBehavior.GALAGA_SWOOP_DIVE,
            EnemyBehavior.GALAGA_ARC_CHALLENGE -> {
                when (e.kind) {
                    EnemyKind.GALAGA_BEE_SCOUT -> {
                        e.fireTimer = 1.55f / stageBoost
                        spawnAimedBullet(e.x, e.y + 10f, 185f * stageBoost, BulletKind.ENEMY_NEEDLE)
                    }
                    EnemyKind.GALAGA_BEE_LANCER -> {
                        e.fireTimer = 1.28f / stageBoost
                        spawnAimedBullet(e.x, e.y + 10f, 212f * stageBoost, BulletKind.ENEMY_NEEDLE, spreadAngle = -0.12f)
                        spawnAimedBullet(e.x, e.y + 10f, 212f * stageBoost, BulletKind.ENEMY_NEEDLE, spreadAngle = 0.12f)
                    }
                    EnemyKind.GALAGA_BUTTERFLY_SWOOP -> {
                        e.fireTimer = 1.32f / stageBoost
                        spawnAimedBullet(e.x, e.y + 12f, 200f * stageBoost, BulletKind.ENEMY_ORB, spreadAngle = -0.18f)
                        spawnAimedBullet(e.x, e.y + 12f, 200f * stageBoost, BulletKind.ENEMY_ORB, spreadAngle = 0.18f)
                    }
                    EnemyKind.GALAGA_BUTTERFLY_ELITE -> {
                        e.fireTimer = 1.12f / stageBoost
                        val baseAng = atan2(player.y - (e.y + 10f), player.x - e.x)
                        for (i in -1..1) {
                            val ang = baseAng + i * 0.21f
                            enemyBullets.add(
                                BulletEntity(
                                    kind = BulletKind.ENEMY_PLASMA,
                                    x = e.x,
                                    y = e.y + 10f,
                                    vx = cos(ang) * 208f * stageBoost,
                                    vy = sin(ang) * 208f * stageBoost,
                                    damage = 1,
                                    radius = 4.6f,
                                    isPlayer = false,
                                    turnRate = i * 0.14f,
                                )
                            )
                        }
                    }
                    EnemyKind.GALAGA_BOSS_GUARD -> {
                        e.fireTimer = 1.38f / stageBoost
                        // Tractor-ring burst + twin aimed needles
                        for (k in 0 until 6) {
                            val ang = (2f * PI.toFloat() * k) / 6f + e.age * 0.6f
                            enemyBullets.add(
                                BulletEntity(
                                    kind = BulletKind.ENEMY_RING,
                                    x = e.x,
                                    y = e.y + 12f,
                                    vx = cos(ang) * 142f * stageBoost,
                                    vy = sin(ang) * 142f * stageBoost,
                                    damage = 1,
                                    radius = 5.0f,
                                    isPlayer = false,
                                )
                            )
                        }
                        spawnAimedBullet(e.x, e.y + 14f, 224f * stageBoost, BulletKind.ENEMY_NEEDLE)
                    }
                    EnemyKind.GALAGA_BOSS_EMPEROR -> {
                        e.fireTimer = 1.18f / stageBoost
                        val spokes = 10
                        for (k in 0 until spokes) {
                            val ang = (2f * PI.toFloat() * k) / spokes + e.age * 0.85f
                            enemyBullets.add(
                                BulletEntity(
                                    kind = BulletKind.ENEMY_RING,
                                    x = e.x,
                                    y = e.y + 12f,
                                    vx = cos(ang) * 158f * stageBoost,
                                    vy = sin(ang) * 158f * stageBoost,
                                    damage = 1,
                                    radius = 5.3f,
                                    isPlayer = false,
                                )
                            )
                        }
                        for (a in spreadAngles3Mid) {
                            spawnAimedBullet(e.x, e.y + 14f, 240f * stageBoost, BulletKind.ENEMY_PLASMA, spreadAngle = a)
                        }
                    }
                    else -> {
                        e.fireTimer = 1.40f / stageBoost
                        spawnAimedBullet(e.x, e.y + 10f, 195f * stageBoost, BulletKind.ENEMY_NEEDLE)
                    }
                }
                return
            }
            else -> Unit
        }
        when {
            e.kind.isHeavyBomber -> {
                e.fireTimer = 1.25f / stageBoost
                val count = (8 + (currentStageNumber % 5) + campaign.number * 2).coerceAtMost(18)
                for (i in 0 until count) {
                    val angle = (2f * PI.toFloat() * i) / count + e.age
                    enemyBullets.add(
                        BulletEntity(
                            kind = BulletKind.ENEMY_RING,
                            x = e.x,
                            y = e.y + 10f,
                            vx = cos(angle) * 155f * stageBoost,
                            vy = sin(angle) * 155f * stageBoost,
                            damage = 1,
                            radius = 5.5f,
                            isPlayer = false,
                        )
                    )
                }
            }
            e.kind.isAcePilot -> {
                e.fireTimer = 1.05f / stageBoost
                for (a in spreadAngles3Tight) {
                    spawnAimedBullet(e.x, e.y + 12f, 240f * stageBoost, BulletKind.ENEMY_NEEDLE, spreadAngle = a)
                }
            }
            e.kind.isChopperType -> {
                e.fireTimer = 1.35f / stageBoost
                for (a in spreadAngles3V) {
                    spawnAimedBullet(e.x, e.y + 12f, 185f * stageBoost, BulletKind.ENEMY_ORB, spreadAngle = a)
                }
            }
            e.kind.isGroundOrNaval -> {
                e.fireTimer = 1.55f / stageBoost
                spawnAimedBullet(e.x, e.y - 14f, 175f * stageBoost, BulletKind.ENEMY_ORB)
                spawnAimedBullet(e.x, e.y + 14f, 175f * stageBoost, BulletKind.ENEMY_ORB, spreadAngle = -0.22f)
                spawnAimedBullet(e.x, e.y + 14f, 175f * stageBoost, BulletKind.ENEMY_ORB, spreadAngle = 0.22f)
            }
            e.kind == EnemyKind.DESERT_INTERCEPTOR -> {
                e.fireTimer = 1.45f / stageBoost
                spawnAimedBullet(e.x, e.y + 12f, 215f * stageBoost, BulletKind.ENEMY_NEEDLE, spreadAngle = -0.14f)
                spawnAimedBullet(e.x, e.y + 12f, 215f * stageBoost, BulletKind.ENEMY_NEEDLE, spreadAngle = 0.14f)
            }
            else -> {
                e.fireTimer = 1.65f / stageBoost
                spawnAimedBullet(e.x, e.y + 10f, 195f * stageBoost, BulletKind.ENEMY_ORB)
            }
        }
    }

    private fun spawnAimedBullet(
        sx: Float,
        sy: Float,
        speed: Float,
        kind: BulletKind,
        spreadAngle: Float = 0f,
    ) {
        val angle = atan2(player.y - sy, player.x - sx) + spreadAngle
        enemyBullets.add(
            BulletEntity(
                kind = kind,
                x = sx,
                y = sy,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                damage = 1,
                radius = 4.8f,
                isPlayer = false,
            )
        )
    }

    private fun prepareUpcomingBossForWarning() {
        nextBossOverrideForTest?.let { override ->
            pendingBossKind = override
            nextBossOverrideForTest = null
            return
        }
        pendingBossKind = if (gameMode == GameMode.ENDLESS) {
            val standardList = BossKind.standardBosses
            val bossIndex = ((endlessWave / 5) - 1).coerceAtLeast(0)
            val spreadIndex = ((bossIndex * 10) + (bossIndex / 3)) % standardList.size
            val roll = rng.nextFloat()
            when {
                roll < 0.08f -> BossKind.secretBosses[rng.nextInt(BossKind.secretBosses.size)]
                roll < 0.24f -> BossKind.rareBosses[rng.nextInt(BossKind.rareBosses.size)]
                else -> standardList[spreadIndex]
            }
        } else {
            val standard = campaign.bossForStage(currentStageNumber)
            val roll = rng.nextFloat()
            val secretChance = if (gameMode == GameMode.TRAINING) 0.10f else if (currentStageNumber >= 2) 0.08f else 0.04f
            val rareTotalChance = if (gameMode == GameMode.TRAINING) 0.30f else if (currentStageNumber >= 2) 0.24f else 0.14f
            when {
                roll < secretChance -> BossKind.secretBosses[rng.nextInt(BossKind.secretBosses.size)]
                roll < rareTotalChance -> BossKind.rareBosses[rng.nextInt(BossKind.rareBosses.size)]
                else -> standard
            }
        }
    }

    private fun spawnBossEscortPair() {
        val escortsCount = if (boss?.kind?.rarity != BossRarity.STANDARD || rng.nextFloat() < 0.55f) 2 else 1
        val camp = when (stageTheme.baseTileType) {
            0 -> Pair(EnemyKind.FOREST_SCOUT, EnemyKind.FOREST_CANOPY_CHOPPER)
            1 -> Pair(EnemyKind.DESERT_INTERCEPTOR, EnemyKind.DESERT_INTERCEPTOR)
            else -> Pair(EnemyKind.CITADEL_MAGMA_DRONE, EnemyKind.CITADEL_MAGMA_DRONE)
        }
        val tier = currentDifficultyTier()
        val hpScale = 1f + tier * 0.16f
        for (idx in 0 until escortsCount) {
            val isLeft = idx == 0
            val kind = if (idx == 0) camp.first else camp.second
            val startX = if (isLeft) 56f + rng.nextFloat() * 34f else WORLD_WIDTH - 56f - rng.nextFloat() * 34f
            val roll = rng.nextFloat()
            val escortRarity = when {
                roll < 0.06f -> BossRarity.SECRET
                roll < 0.26f -> BossRarity.RARE
                else -> BossRarity.STANDARD
            }
            val drop = when {
                escortRarity == BossRarity.SECRET -> PickupKind.BOMB
                escortRarity == BossRarity.RARE -> PickupKind.POWER
                idx == 0 -> PickupKind.POWER
                rng.nextFloat() < 0.45f -> PickupKind.POWER
                else -> PickupKind.MEDAL
            }
            val rarityHpBoost = when (escortRarity) {
                BossRarity.SECRET -> 2.3f
                BossRarity.RARE -> 1.7f
                BossRarity.STANDARD -> 1.0f
            }
            val scaledHp = (kind.baseHp * hpScale * rarityHpBoost).roundToInt().coerceAtLeast(kind.baseHp)
            enemies.add(
                EnemyEntity(
                    id = nextEntityId++,
                    kind = kind,
                    behavior = if (isLeft) EnemyBehavior.DIVE_BANK_RIGHT else EnemyBehavior.DIVE_BANK_LEFT,
                    x = startX,
                    y = -24f - idx * 14f,
                    vx = if (isLeft) 22f else -22f,
                    vy = 112f * (if (escortRarity == BossRarity.STANDARD) 1f else 1.15f),
                    hp = scaledHp,
                    maxHp = scaledHp,
                    fireTimer = 0.85f + idx * 0.35f,
                    dropPickup = drop,
                    phaseSeed = idx * 1.4f,
                    rarity = escortRarity,
                )
            )
        }
    }

    private fun spawnStageBoss() {
        val kind = pendingBossKind ?: run {
            prepareUpcomingBossForWarning()
            pendingBossKind!!
        }
        pendingBossKind = null
        bossEscortTimer = 4.2f
        val difficultyTier = currentDifficultyTier()
        val isTenthBoss = if (gameMode == GameMode.ENDLESS) {
            val bossTier = endlessWave / 5
            bossTier >= 1 && bossTier % 10 == 0
        } else {
            currentStageNumber >= 10 && currentStageNumber % 10 == 0
        }
        val tenthBossMult = if (isTenthBoss) 2f else 1f
        val hpScale = (if (gameMode == GameMode.ENDLESS) {
            val bossTier = (endlessWave / 5).coerceAtLeast(1)
            val endlessEarlyGrace = if (endlessWave <= 5) 0.84f else 1.0f
            ((0.90f + (bossTier - 1) * 0.28f + difficultyTier * 0.30f) * endlessEarlyGrace).coerceAtMost(4.8f)
        } else {
            val stageProgress = (currentStageNumber - 1).toFloat() / (CampaignPack.STAGES_PER_CAMPAIGN - 1)
            val stageEarlyGrace = if (currentStageNumber <= 10) 0.80f else 1.0f
            ((0.75f + stageProgress * 2.25f) * campaign.hpFactor * (1f + difficultyTier * 0.08f) * stageEarlyGrace).coerceAtMost(5.0f)
        }) * 25f * tenthBossMult
        val turrets = when (kind) {
            BossKind.POSEIDON_DREADNOUGHT -> {
                val thp = (110 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -68f, offsetY = 12f, hp = thp, maxHp = thp, fireTimer = 1.1f),
                    BossTurret(offsetX = 68f, offsetY = 12f, hp = thp, maxHp = thp, fireTimer = 1.4f),
                    BossTurret(offsetX = -32f, offsetY = -18f, hp = (thp * 1.1f).toInt(), maxHp = (thp * 1.1f).toInt(), fireTimer = 0.95f),
                    BossTurret(offsetX = 32f, offsetY = -18f, hp = (thp * 1.1f).toInt(), maxHp = (thp * 1.1f).toInt(), fireTimer = 1.0f),
                )
            }
            BossKind.CANOPY_WYVERN -> {
                val thp = (118 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -76f, offsetY = 4f, hp = thp, maxHp = thp, fireTimer = 0.95f),
                    BossTurret(offsetX = 76f, offsetY = 4f, hp = thp, maxHp = thp, fireTimer = 1.05f),
                    BossTurret(offsetX = -34f, offsetY = 22f, hp = (thp * 1.15f).toInt(), maxHp = (thp * 1.15f).toInt(), fireTimer = 0.85f),
                    BossTurret(offsetX = 34f, offsetY = 22f, hp = (thp * 1.15f).toInt(), maxHp = (thp * 1.15f).toInt(), fireTimer = 0.85f),
                )
            }
            BossKind.DELTA_HYDRA -> {
                val thp = (125 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -74f, offsetY = 16f, hp = thp, maxHp = thp, fireTimer = 1.0f),
                    BossTurret(offsetX = 74f, offsetY = 16f, hp = thp, maxHp = thp, fireTimer = 1.0f),
                    BossTurret(offsetX = -38f, offsetY = -10f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.9f),
                    BossTurret(offsetX = 38f, offsetY = -10f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.9f),
                    BossTurret(offsetX = 0f, offsetY = 28f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.78f),
                )
            }
            BossKind.TIMBER_COLOSSUS -> {
                val thp = (132 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -80f, offsetY = 8f, hp = thp, maxHp = thp, fireTimer = 1.05f),
                    BossTurret(offsetX = 80f, offsetY = 8f, hp = thp, maxHp = thp, fireTimer = 1.05f),
                    BossTurret(offsetX = -42f, offsetY = 26f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.88f),
                    BossTurret(offsetX = 42f, offsetY = 26f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.88f),
                    BossTurret(offsetX = 0f, offsetY = -20f, hp = (thp * 1.35f).toInt(), maxHp = (thp * 1.35f).toInt(), fireTimer = 0.82f),
                )
            }
            BossKind.TITAN_BEHEMOTH -> {
                val thp = (140 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -82f, offsetY = 14f, hp = thp, maxHp = thp, fireTimer = 1.0f),
                    BossTurret(offsetX = 82f, offsetY = 14f, hp = thp, maxHp = thp, fireTimer = 1.0f),
                    BossTurret(offsetX = -44f, offsetY = -22f, hp = (thp * 1.15f).toInt(), maxHp = (thp * 1.15f).toInt(), fireTimer = 0.9f),
                    BossTurret(offsetX = 44f, offsetY = -22f, hp = (thp * 1.15f).toInt(), maxHp = (thp * 1.15f).toInt(), fireTimer = 0.9f),
                    BossTurret(offsetX = -18f, offsetY = 32f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.8f),
                    BossTurret(offsetX = 18f, offsetY = 32f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.8f),
                )
            }
            BossKind.EMERALD_TEMPEST -> {
                val thp = (146 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -84f, offsetY = 18f, hp = thp, maxHp = thp, fireTimer = 0.88f),
                    BossTurret(offsetX = 84f, offsetY = 18f, hp = thp, maxHp = thp, fireTimer = 0.88f),
                    BossTurret(offsetX = -46f, offsetY = -14f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.78f),
                    BossTurret(offsetX = 46f, offsetY = -14f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.78f),
                    BossTurret(offsetX = -20f, offsetY = 30f, hp = (thp * 1.35f).toInt(), maxHp = (thp * 1.35f).toInt(), fireTimer = 0.72f),
                    BossTurret(offsetX = 20f, offsetY = 30f, hp = (thp * 1.35f).toInt(), maxHp = (thp * 1.35f).toInt(), fireTimer = 0.72f),
                )
            }
            BossKind.VALKYRIE_FORTRESS -> {
                val thp = (130 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -78f, offsetY = 18f, hp = thp, maxHp = thp, fireTimer = 0.9f),
                    BossTurret(offsetX = 78f, offsetY = 18f, hp = thp, maxHp = thp, fireTimer = 1.2f),
                    BossTurret(offsetX = -42f, offsetY = -6f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.8f),
                    BossTurret(offsetX = 42f, offsetY = -6f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.85f),
                    BossTurret(offsetX = 0f, offsetY = 24f, hp = (thp * 1.4f).toInt(), maxHp = (thp * 1.4f).toInt(), fireTimer = 0.7f),
                )
            }
            BossKind.SCORPION_SCYTHE -> {
                val thp = (136 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -82f, offsetY = 26f, hp = thp, maxHp = thp, fireTimer = 0.82f),
                    BossTurret(offsetX = 82f, offsetY = 26f, hp = thp, maxHp = thp, fireTimer = 0.82f),
                    BossTurret(offsetX = -44f, offsetY = 6f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.75f),
                    BossTurret(offsetX = 44f, offsetY = 6f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.75f),
                    BossTurret(offsetX = 0f, offsetY = -22f, hp = (thp * 1.35f).toInt(), maxHp = (thp * 1.35f).toInt(), fireTimer = 0.68f),
                )
            }
            BossKind.SPHINX_MONOLITH -> {
                val thp = (148 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -70f, offsetY = 14f, hp = thp, maxHp = thp, fireTimer = 0.92f),
                    BossTurret(offsetX = 70f, offsetY = 14f, hp = thp, maxHp = thp, fireTimer = 0.92f),
                    BossTurret(offsetX = -34f, offsetY = -22f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.8f),
                    BossTurret(offsetX = 34f, offsetY = -22f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.8f),
                    BossTurret(offsetX = 0f, offsetY = 30f, hp = (thp * 1.45f).toInt(), maxHp = (thp * 1.45f).toInt(), fireTimer = 0.68f),
                )
            }
            BossKind.SIROCCO_RAIDER -> {
                val thp = (142 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -86f, offsetY = 8f, hp = thp, maxHp = thp, fireTimer = 0.78f),
                    BossTurret(offsetX = 86f, offsetY = 8f, hp = thp, maxHp = thp, fireTimer = 0.78f),
                    BossTurret(offsetX = -42f, offsetY = 22f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.72f),
                    BossTurret(offsetX = 42f, offsetY = 22f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.72f),
                    BossTurret(offsetX = 0f, offsetY = -16f, hp = (thp * 1.35f).toInt(), maxHp = (thp * 1.35f).toInt(), fireTimer = 0.65f),
                )
            }
            BossKind.SUNBURST_DREADNOUGHT -> {
                val thp = (162 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -84f, offsetY = 18f, hp = thp, maxHp = thp, fireTimer = 0.80f),
                    BossTurret(offsetX = 84f, offsetY = 18f, hp = thp, maxHp = thp, fireTimer = 0.80f),
                    BossTurret(offsetX = -46f, offsetY = -12f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.70f),
                    BossTurret(offsetX = 46f, offsetY = -12f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.70f),
                    BossTurret(offsetX = -20f, offsetY = 32f, hp = (thp * 1.4f).toInt(), maxHp = (thp * 1.4f).toInt(), fireTimer = 0.62f),
                    BossTurret(offsetX = 20f, offsetY = 32f, hp = (thp * 1.4f).toInt(), maxHp = (thp * 1.4f).toInt(), fireTimer = 0.62f),
                )
            }
            BossKind.SOLAR_VANGUARD -> {
                val thp = (180 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -88f, offsetY = 20f, hp = thp, maxHp = thp, fireTimer = 0.75f),
                    BossTurret(offsetX = 88f, offsetY = 20f, hp = thp, maxHp = thp, fireTimer = 0.75f),
                    BossTurret(offsetX = -48f, offsetY = -12f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.65f),
                    BossTurret(offsetX = 48f, offsetY = -12f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.65f),
                    BossTurret(offsetX = -20f, offsetY = -34f, hp = (thp * 1.5f).toInt(), maxHp = (thp * 1.5f).toInt(), fireTimer = 0.55f),
                    BossTurret(offsetX = 20f, offsetY = -34f, hp = (thp * 1.5f).toInt(), maxHp = (thp * 1.5f).toInt(), fireTimer = 0.55f),
                )
            }
            BossKind.PHANTOM_STALKER -> {
                val thp = (135 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -74f, offsetY = 10f, hp = thp, maxHp = thp, fireTimer = 0.85f),
                    BossTurret(offsetX = 74f, offsetY = 10f, hp = thp, maxHp = thp, fireTimer = 0.85f),
                    BossTurret(offsetX = -36f, offsetY = -18f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.75f),
                    BossTurret(offsetX = 36f, offsetY = -18f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.75f),
                    BossTurret(offsetX = 0f, offsetY = 26f, hp = (thp * 1.4f).toInt(), maxHp = (thp * 1.4f).toInt(), fireTimer = 0.65f),
                )
            }
            BossKind.CALDERA_WYRM -> {
                val thp = (146 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -78f, offsetY = 16f, hp = thp, maxHp = thp, fireTimer = 0.82f),
                    BossTurret(offsetX = 78f, offsetY = 16f, hp = thp, maxHp = thp, fireTimer = 0.82f),
                    BossTurret(offsetX = -38f, offsetY = -14f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.72f),
                    BossTurret(offsetX = 38f, offsetY = -14f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.72f),
                    BossTurret(offsetX = 0f, offsetY = 28f, hp = (thp * 1.45f).toInt(), maxHp = (thp * 1.45f).toInt(), fireTimer = 0.62f),
                )
            }
            BossKind.OBSIDIAN_BASTION -> {
                val thp = (158 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -82f, offsetY = 14f, hp = thp, maxHp = thp, fireTimer = 0.85f),
                    BossTurret(offsetX = 82f, offsetY = 14f, hp = thp, maxHp = thp, fireTimer = 0.85f),
                    BossTurret(offsetX = -46f, offsetY = -16f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.75f),
                    BossTurret(offsetX = 46f, offsetY = -16f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.75f),
                    BossTurret(offsetX = -22f, offsetY = 30f, hp = (thp * 1.4f).toInt(), maxHp = (thp * 1.4f).toInt(), fireTimer = 0.65f),
                    BossTurret(offsetX = 22f, offsetY = 30f, hp = (thp * 1.4f).toInt(), maxHp = (thp * 1.4f).toInt(), fireTimer = 0.65f),
                )
            }
            BossKind.INFERNO_AEGIS -> {
                val thp = (166 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -80f, offsetY = 18f, hp = thp, maxHp = thp, fireTimer = 0.76f),
                    BossTurret(offsetX = 80f, offsetY = 18f, hp = thp, maxHp = thp, fireTimer = 0.76f),
                    BossTurret(offsetX = -42f, offsetY = -10f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.66f),
                    BossTurret(offsetX = 42f, offsetY = -10f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.66f),
                    BossTurret(offsetX = -18f, offsetY = 34f, hp = (thp * 1.45f).toInt(), maxHp = (thp * 1.45f).toInt(), fireTimer = 0.58f),
                    BossTurret(offsetX = 18f, offsetY = 34f, hp = (thp * 1.45f).toInt(), maxHp = (thp * 1.45f).toInt(), fireTimer = 0.58f),
                )
            }
            BossKind.OMEGA_SERAPHIM -> {
                val thp = (150 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -72f, offsetY = 24f, hp = thp, maxHp = thp, fireTimer = 0.8f),
                    BossTurret(offsetX = 72f, offsetY = 24f, hp = thp, maxHp = thp, fireTimer = 1.1f),
                    BossTurret(offsetX = -38f, offsetY = -14f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.75f),
                    BossTurret(offsetX = 38f, offsetY = -14f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.75f),
                    BossTurret(offsetX = 0f, offsetY = 12f, hp = (thp * 1.5f).toInt(), maxHp = (thp * 1.5f).toInt(), fireTimer = 0.65f),
                )
            }
            BossKind.ECLIPSE_OVERLORD -> {
                val thp = (192 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -88f, offsetY = 22f, hp = thp, maxHp = thp, fireTimer = 0.70f),
                    BossTurret(offsetX = 88f, offsetY = 22f, hp = thp, maxHp = thp, fireTimer = 0.70f),
                    BossTurret(offsetX = -48f, offsetY = -14f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.62f),
                    BossTurret(offsetX = 48f, offsetY = -14f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.62f),
                    BossTurret(offsetX = -22f, offsetY = -36f, hp = (thp * 1.5f).toInt(), maxHp = (thp * 1.5f).toInt(), fireTimer = 0.54f),
                    BossTurret(offsetX = 22f, offsetY = -36f, hp = (thp * 1.5f).toInt(), maxHp = (thp * 1.5f).toInt(), fireTimer = 0.54f),
                )
            }
            BossKind.VINE_GOLIATH -> {
                val thp = (142 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -92f, offsetY = 26f, hp = thp, maxHp = thp, fireTimer = 0.85f),
                    BossTurret(offsetX = 92f, offsetY = 26f, hp = thp, maxHp = thp, fireTimer = 0.85f),
                    BossTurret(offsetX = -44f, offsetY = -12f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.95f),
                    BossTurret(offsetX = 44f, offsetY = -12f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.95f),
                )
            }
            BossKind.HYDRO_STALKER -> {
                val thp = (148 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -82f, offsetY = 30f, hp = thp, maxHp = thp, fireTimer = 0.78f),
                    BossTurret(offsetX = 82f, offsetY = 30f, hp = thp, maxHp = thp, fireTimer = 0.78f),
                    BossTurret(offsetX = -82f, offsetY = -18f, hp = (thp * 1.15f).toInt(), maxHp = (thp * 1.15f).toInt(), fireTimer = 1.05f),
                    BossTurret(offsetX = 82f, offsetY = -18f, hp = (thp * 1.15f).toInt(), maxHp = (thp * 1.15f).toInt(), fireTimer = 1.05f),
                )
            }
            BossKind.JUNGLE_BASTION -> {
                val thp = (160 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -88f, offsetY = 10f, hp = thp, maxHp = thp, fireTimer = 0.92f),
                    BossTurret(offsetX = 88f, offsetY = 10f, hp = thp, maxHp = thp, fireTimer = 0.92f),
                    BossTurret(offsetX = -46f, offsetY = 24f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.76f),
                    BossTurret(offsetX = 46f, offsetY = 24f, hp = (thp * 1.2f).toInt(), maxHp = (thp * 1.2f).toInt(), fireTimer = 0.76f),
                    BossTurret(offsetX = 0f, offsetY = -28f, hp = (thp * 1.4f).toInt(), maxHp = (thp * 1.4f).toInt(), fireTimer = 0.68f),
                )
            }
            BossKind.VERDANT_LEVIATHAN -> {
                val thp = (168 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -96f, offsetY = -8f, hp = thp, maxHp = thp, fireTimer = 0.74f),
                    BossTurret(offsetX = 96f, offsetY = -8f, hp = thp, maxHp = thp, fireTimer = 0.74f),
                    BossTurret(offsetX = -50f, offsetY = 18f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.68f),
                    BossTurret(offsetX = 50f, offsetY = 18f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.68f),
                    BossTurret(offsetX = 0f, offsetY = 34f, hp = (thp * 1.45f).toInt(), maxHp = (thp * 1.45f).toInt(), fireTimer = 0.60f),
                )
            }
            BossKind.DUNE_SCARAB -> {
                val thp = (156 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -86f, offsetY = 20f, hp = thp, maxHp = thp, fireTimer = 0.86f),
                    BossTurret(offsetX = 86f, offsetY = 20f, hp = thp, maxHp = thp, fireTimer = 0.86f),
                    BossTurret(offsetX = -56f, offsetY = -22f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.80f),
                    BossTurret(offsetX = 56f, offsetY = -22f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.80f),
                )
            }
            BossKind.MIRAGE_STRIKER -> {
                val thp = (146 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -94f, offsetY = 28f, hp = thp, maxHp = thp, fireTimer = 0.66f),
                    BossTurret(offsetX = 94f, offsetY = 28f, hp = thp, maxHp = thp, fireTimer = 0.66f),
                    BossTurret(offsetX = 0f, offsetY = -20f, hp = (thp * 1.35f).toInt(), maxHp = (thp * 1.35f).toInt(), fireTimer = 0.58f),
                )
            }
            BossKind.SAHARA_MONOLITH -> {
                val thp = (176 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -88f, offsetY = -4f, hp = (thp * 1.15f).toInt(), maxHp = (thp * 1.15f).toInt(), fireTimer = 0.84f),
                    BossTurret(offsetX = 88f, offsetY = -4f, hp = (thp * 1.15f).toInt(), maxHp = (thp * 1.15f).toInt(), fireTimer = 0.84f),
                    BossTurret(offsetX = -32f, offsetY = 24f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.72f),
                    BossTurret(offsetX = 32f, offsetY = 24f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.72f),
                    BossTurret(offsetX = 0f, offsetY = -32f, hp = (thp * 1.45f).toInt(), maxHp = (thp * 1.45f).toInt(), fireTimer = 0.64f),
                )
            }
            BossKind.SOLAR_TYRANT -> {
                val thp = (182 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -92f, offsetY = 12f, hp = thp, maxHp = thp, fireTimer = 0.72f),
                    BossTurret(offsetX = 92f, offsetY = 12f, hp = thp, maxHp = thp, fireTimer = 0.72f),
                    BossTurret(offsetX = -52f, offsetY = -26f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.66f),
                    BossTurret(offsetX = 52f, offsetY = -26f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.66f),
                    BossTurret(offsetX = -26f, offsetY = 28f, hp = (thp * 1.35f).toInt(), maxHp = (thp * 1.35f).toInt(), fireTimer = 0.60f),
                    BossTurret(offsetX = 26f, offsetY = 28f, hp = (thp * 1.35f).toInt(), maxHp = (thp * 1.35f).toInt(), fireTimer = 0.60f),
                )
            }
            BossKind.MAGMA_DRAKE -> {
                val thp = (168 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -94f, offsetY = 8f, hp = thp, maxHp = thp, fireTimer = 0.72f),
                    BossTurret(offsetX = 94f, offsetY = 8f, hp = thp, maxHp = thp, fireTimer = 0.72f),
                    BossTurret(offsetX = -42f, offsetY = 24f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.64f),
                    BossTurret(offsetX = 42f, offsetY = 24f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.64f),
                )
            }
            BossKind.PLASMA_SENTINEL -> {
                val thp = (176 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -88f, offsetY = -18f, hp = thp, maxHp = thp, fireTimer = 0.68f),
                    BossTurret(offsetX = 88f, offsetY = -18f, hp = thp, maxHp = thp, fireTimer = 0.68f),
                    BossTurret(offsetX = -80f, offsetY = 24f, hp = thp, maxHp = thp, fireTimer = 0.74f),
                    BossTurret(offsetX = 80f, offsetY = 24f, hp = thp, maxHp = thp, fireTimer = 0.74f),
                    BossTurret(offsetX = 0f, offsetY = 4f, hp = (thp * 1.5f).toInt(), maxHp = (thp * 1.5f).toInt(), fireTimer = 0.56f),
                )
            }
            BossKind.BASTION_OVERLORD -> {
                val thp = (188 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -90f, offsetY = 18f, hp = thp, maxHp = thp, fireTimer = 0.74f),
                    BossTurret(offsetX = 90f, offsetY = 18f, hp = thp, maxHp = thp, fireTimer = 0.74f),
                    BossTurret(offsetX = -48f, offsetY = -20f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.65f),
                    BossTurret(offsetX = 48f, offsetY = -20f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.65f),
                    BossTurret(offsetX = -24f, offsetY = 30f, hp = (thp * 1.4f).toInt(), maxHp = (thp * 1.4f).toInt(), fireTimer = 0.58f),
                    BossTurret(offsetX = 24f, offsetY = 30f, hp = (thp * 1.4f).toInt(), maxHp = (thp * 1.4f).toInt(), fireTimer = 0.58f),
                )
            }
            BossKind.ECLIPSE_JUGGERNAUT -> {
                val thp = (204 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -96f, offsetY = 20f, hp = thp, maxHp = thp, fireTimer = 0.66f),
                    BossTurret(offsetX = 96f, offsetY = 20f, hp = thp, maxHp = thp, fireTimer = 0.66f),
                    BossTurret(offsetX = -56f, offsetY = -12f, hp = (thp * 1.35f).toInt(), maxHp = (thp * 1.35f).toInt(), fireTimer = 0.58f),
                    BossTurret(offsetX = 56f, offsetY = -12f, hp = (thp * 1.35f).toInt(), maxHp = (thp * 1.35f).toInt(), fireTimer = 0.58f),
                    BossTurret(offsetX = -24f, offsetY = -36f, hp = (thp * 1.55f).toInt(), maxHp = (thp * 1.55f).toInt(), fireTimer = 0.52f),
                    BossTurret(offsetX = 24f, offsetY = -36f, hp = (thp * 1.55f).toInt(), maxHp = (thp * 1.55f).toInt(), fireTimer = 0.52f),
                )
            }
            BossKind.CRIMSON_VALKYRIE_X -> {
                val thp = (155 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -92f, offsetY = 14f, hp = thp, maxHp = thp, fireTimer = 0.62f),
                    BossTurret(offsetX = 92f, offsetY = 14f, hp = thp, maxHp = thp, fireTimer = 0.62f),
                    BossTurret(offsetX = -46f, offsetY = -16f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.56f),
                    BossTurret(offsetX = 46f, offsetY = -16f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.56f),
                )
            }
            BossKind.ABYSSAL_HYDRA_APEX -> {
                val thp = (165 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -88f, offsetY = 18f, hp = thp, maxHp = thp, fireTimer = 0.64f),
                    BossTurret(offsetX = 88f, offsetY = 18f, hp = thp, maxHp = thp, fireTimer = 0.64f),
                    BossTurret(offsetX = -42f, offsetY = -14f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.58f),
                    BossTurret(offsetX = 42f, offsetY = -14f, hp = (thp * 1.25f).toInt(), maxHp = (thp * 1.25f).toInt(), fireTimer = 0.58f),
                    BossTurret(offsetX = 0f, offsetY = 30f, hp = (thp * 1.4f).toInt(), maxHp = (thp * 1.4f).toInt(), fireTimer = 0.50f),
                )
            }
            BossKind.VOID_SOVEREIGN -> {
                val thp = (182 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -94f, offsetY = 16f, hp = thp, maxHp = thp, fireTimer = 0.55f),
                    BossTurret(offsetX = 94f, offsetY = 16f, hp = thp, maxHp = thp, fireTimer = 0.55f),
                    BossTurret(offsetX = -50f, offsetY = -18f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.50f),
                    BossTurret(offsetX = 50f, offsetY = -18f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.50f),
                    BossTurret(offsetX = 0f, offsetY = -36f, hp = (thp * 1.5f).toInt(), maxHp = (thp * 1.5f).toInt(), fireTimer = 0.44f),
                )
            }
            BossKind.CHRONO_SERAPH -> {
                val thp = (196 * hpScale).roundToInt()
                listOf(
                    BossTurret(offsetX = -96f, offsetY = 12f, hp = thp, maxHp = thp, fireTimer = 0.52f),
                    BossTurret(offsetX = 96f, offsetY = 12f, hp = thp, maxHp = thp, fireTimer = 0.52f),
                    BossTurret(offsetX = -52f, offsetY = -16f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.48f),
                    BossTurret(offsetX = 52f, offsetY = -16f, hp = (thp * 1.3f).toInt(), maxHp = (thp * 1.3f).toInt(), fireTimer = 0.48f),
                    BossTurret(offsetX = -22f, offsetY = 30f, hp = (thp * 1.45f).toInt(), maxHp = (thp * 1.45f).toInt(), fireTimer = 0.42f),
                    BossTurret(offsetX = 22f, offsetY = 30f, hp = (thp * 1.45f).toInt(), maxHp = (thp * 1.45f).toInt(), fireTimer = 0.42f),
                )
            }
        }
        val bossMaxHp = (kind.maxHp * hpScale).roundToInt()
        boss = BossState(
            kind = kind,
            x = WORLD_WIDTH * 0.5f,
            y = -95f,
            hp = bossMaxHp,
            maxHp = bossMaxHp,
            phase = 1,
            turrets = turrets,
        )
    }

    private fun updateBoss(dt: Float) {
        val b = boss ?: return
        b.age += dt
        if (b.hitFlashTimer > 0f) b.hitFlashTimer = (b.hitFlashTimer - dt).coerceAtLeast(0f)

        // Entry descent
        val targetY = 114f
        if (b.y < targetY) {
            b.y = (b.y + 85f * dt).coerceAtMost(targetY)
            return
        }

        // Lateral patrol movement tailored per boss silhouette
        val kindSpeedBoost = when (b.kind) {
            BossKind.CHRONO_SERAPH -> 1.78f
            BossKind.VOID_SOVEREIGN -> 1.70f
            BossKind.CRIMSON_VALKYRIE_X -> 1.62f
            BossKind.ABYSSAL_HYDRA_APEX -> 1.54f
            BossKind.PHANTOM_STALKER, BossKind.MIRAGE_STRIKER -> 1.44f
            BossKind.SIROCCO_RAIDER, BossKind.MAGMA_DRAKE -> 1.32f
            BossKind.SCORPION_SCYTHE, BossKind.HYDRO_STALKER -> 1.28f
            BossKind.ECLIPSE_OVERLORD, BossKind.VERDANT_LEVIATHAN -> 1.26f
            BossKind.CANOPY_WYVERN, BossKind.PLASMA_SENTINEL -> 1.24f
            BossKind.CALDERA_WYRM, BossKind.SOLAR_TYRANT -> 1.20f
            BossKind.SOLAR_VANGUARD -> 1.18f
            BossKind.EMERALD_TEMPEST, BossKind.VINE_GOLIATH -> 1.12f
            BossKind.INFERNO_AEGIS, BossKind.DUNE_SCARAB -> 1.08f
            BossKind.ECLIPSE_JUGGERNAUT -> 1.02f
            BossKind.TITAN_BEHEMOTH, BossKind.SPHINX_MONOLITH, BossKind.SAHARA_MONOLITH -> 0.82f
            BossKind.TIMBER_COLOSSUS, BossKind.OBSIDIAN_BASTION, BossKind.JUNGLE_BASTION, BossKind.BASTION_OVERLORD -> 0.86f
            else -> 1.0f
        }
        val swayFreq = (if (b.phase == 1) 0.75f else 1.25f) * kindSpeedBoost
        val swayAmp = if (b.kind.rarity != BossRarity.STANDARD) {
            if (b.phase == 1) 86f else 104f
        } else {
            if (b.phase == 1) 74f else 92f
        }
        b.x = WORLD_WIDTH * 0.5f + sin(b.age * swayFreq) * swayAmp
        b.y = targetY + sin(b.age * 1.4f) * (if (b.kind.rarity != BossRarity.STANDARD) 16f else 12f)

        // Periodic boss escort wave dropping timed POWER upgrades
        bossEscortTimer -= dt
        if (bossEscortTimer <= 0f) {
            bossEscortTimer = if (b.kind.rarity != BossRarity.STANDARD) 5.5f else 6.8f
            if (enemies.size < 4) {
                spawnBossEscortPair()
            }
        }

        // Update sub-turrets
        for (turret in b.turrets) {
            if (turret.hitFlashTimer > 0f) turret.hitFlashTimer = (turret.hitFlashTimer - dt).coerceAtLeast(0f)
            if (!turret.isDestroyed) {
                turret.fireTimer -= dt
                if (turret.fireTimer <= 0f) {
                    val isAnomaly = b.kind.rarity != BossRarity.STANDARD
                    turret.fireTimer = if (isAnomaly) {
                        if (b.phase == 1) 1.15f else 0.78f
                    } else {
                        if (b.phase == 1) 1.55f else 1.05f
                    }
                    val tx = b.x + turret.offsetX
                    val ty = b.y + turret.offsetY
                    val spd = if (isAnomaly) 232f else 195f
                    val kind = if (isAnomaly) BulletKind.ENEMY_NEEDLE else BulletKind.ENEMY_ORB
                    spawnAimedBullet(tx, ty, spd, kind, spreadAngle = -0.15f)
                    spawnAimedBullet(tx, ty, spd, kind, spreadAngle = 0.15f)
                }
            }
        }

        // Mega beam telegraph & firing (Phase 2)
        if (b.beamActiveTimer > 0f) {
            b.beamActiveTimer -= dt
            b.beamX = b.x
            if (player.invulnTimer <= 0f && kotlin.math.abs(player.x - b.beamX) < 18f && player.y > b.y + 30f) {
                damagePlayer()
            }
        } else if (b.beamChargeTimer > 0f) {
            b.beamChargeTimer -= dt
            b.beamX = b.x
            if (b.beamChargeTimer <= 0f) {
                b.beamActiveTimer = 1.05f
                screenShakeTimer = 0.35f
                screenShakeIntensity = 6f
                soundEngine.playExplosion(large = false)
            }
        }

        // Main Boss Danmaku Patterns
        b.patternTimer -= dt
        if (b.patternTimer <= 0f) {
            if (b.kind.rarity != BossRarity.STANDARD) {
                // Rare & Secret bosses: faster, curving & accelerating signature attacks
                val isSecret = b.kind.rarity == BossRarity.SECRET
                if (b.phase == 1) {
                    b.patternTimer = if (isSecret) 0.54f else 0.62f
                    val step = (b.age * 2.5f).toInt() % 3
                    when (step) {
                        0 -> {
                            // High-velocity accelerating needle volley aimed toward player
                            val halfFan = if (isSecret) 5 else 4
                            val baseAng = atan2(player.y - (b.y + 38f), player.x - b.x)
                            for (i in -halfFan..halfFan) {
                                val ang = baseAng + i * 0.13f
                                val initSpd = if (isSecret) 225f else 205f
                                enemyBullets.add(
                                    BulletEntity(
                                        kind = BulletKind.ENEMY_NEEDLE,
                                        x = b.x,
                                        y = b.y + 38f,
                                        vx = cos(ang) * initSpd,
                                        vy = sin(ang) * initSpd,
                                        damage = 1,
                                        radius = 4.9f,
                                        isPlayer = false,
                                        accel = 175f,
                                        maxSpeed = 420f,
                                    )
                                )
                            }
                        }
                        1 -> {
                            // Curving vortex / chrono petal ring
                            val spokes = if (isSecret) 12 else 10
                            val dir = if (((b.age * 2f).toInt() and 1) == 0) 1f else -1f
                            for (i in 0 until spokes) {
                                val ang = (2f * PI.toFloat() * i) / spokes + b.spiralAngle
                                enemyBullets.add(
                                    BulletEntity(
                                        kind = if (isSecret) BulletKind.ENEMY_PLASMA else BulletKind.ENEMY_RING,
                                        x = b.x,
                                        y = b.y + 20f,
                                        vx = cos(ang) * 165f,
                                        vy = sin(ang) * 165f,
                                        damage = 1,
                                        radius = 5.4f,
                                        isPlayer = false,
                                        accel = 95f,
                                        turnRate = dir * 0.85f,
                                        maxSpeed = 380f,
                                    )
                                )
                            }
                            b.spiralAngle += 0.42f
                        }
                        else -> {
                            // Crisscrossing twin lateral lances
                            val count = if (isSecret) 5 else 4
                            for (side in -1..1 step 2) {
                                val ox = b.x + side * 66f
                                val baseAim = atan2(player.y - (b.y + 26f), player.x - ox)
                                for (k in 0 until count) {
                                    val ang = baseAim + (k - count * 0.5f) * 0.16f
                                    enemyBullets.add(
                                        BulletEntity(
                                            kind = BulletKind.ENEMY_NEEDLE,
                                            x = ox,
                                            y = b.y + 26f,
                                            vx = cos(ang) * 195f,
                                            vy = sin(ang) * 195f,
                                            damage = 1,
                                            radius = 4.8f,
                                            isPlayer = false,
                                            accel = 160f,
                                            maxSpeed = 400f,
                                        )
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Rare/Secret Phase 2: counter-curving hyper spiral + fast beam telegraph
                    b.patternTimer = if (isSecret) 0.15f else 0.17f
                    val arms = if (isSecret) 10 else 8
                    for (i in 0 until arms) {
                        val ang = b.spiralAngle + (2f * PI.toFloat() * i) / arms
                        val turn = if ((i and 1) == 0) 0.72f else -0.72f
                        enemyBullets.add(
                            BulletEntity(
                                kind = if ((i and 1) == 0) BulletKind.ENEMY_PLASMA else BulletKind.ENEMY_NEEDLE,
                                x = b.x,
                                y = b.y + 20f,
                                vx = cos(ang) * 190f,
                                vy = sin(ang) * 190f,
                                damage = 1,
                                radius = 5.0f,
                                isPlayer = false,
                                accel = 110f,
                                turnRate = turn,
                                maxSpeed = 410f,
                            )
                        )
                    }
                    b.spiralAngle += if (isSecret) 0.44f else 0.39f
                    if (((b.age * 10f).toInt() % 11) == 0 && b.beamChargeTimer <= 0f && b.beamActiveTimer <= 0f) {
                        b.beamChargeTimer = 0.68f
                        b.beamX = b.x
                    }
                }
                return
            }

            if (b.phase == 1) {
                b.patternTimer = when (b.kind) {
                    BossKind.PHANTOM_STALKER, BossKind.ECLIPSE_OVERLORD, BossKind.ECLIPSE_JUGGERNAUT, BossKind.MIRAGE_STRIKER -> 0.74f
                    BossKind.SOLAR_VANGUARD, BossKind.INFERNO_AEGIS, BossKind.SIROCCO_RAIDER,
                    BossKind.SOLAR_TYRANT, BossKind.PLASMA_SENTINEL, BossKind.BASTION_OVERLORD -> 0.80f
                    BossKind.SCORPION_SCYTHE, BossKind.CALDERA_WYRM, BossKind.EMERALD_TEMPEST,
                    BossKind.VERDANT_LEVIATHAN, BossKind.MAGMA_DRAKE, BossKind.HYDRO_STALKER -> 0.85f
                    BossKind.VINE_GOLIATH, BossKind.DUNE_SCARAB -> 0.90f
                    else -> 0.95f
                }
                val step = (b.age * 2f).toInt() % 3
                when (step) {
                    0 -> {
                        val halfFan = when (b.kind) {
                            BossKind.ECLIPSE_JUGGERNAUT, BossKind.SOLAR_TYRANT, BossKind.VERDANT_LEVIATHAN -> 5
                            BossKind.PHANTOM_STALKER, BossKind.SOLAR_VANGUARD, BossKind.ECLIPSE_OVERLORD,
                            BossKind.INFERNO_AEGIS, BossKind.MIRAGE_STRIKER, BossKind.MAGMA_DRAKE, BossKind.PLASMA_SENTINEL -> 4
                            else -> 3
                        }
                        val spd = if (b.kind.campOwner == CampaignPack.CRIMSON_ECLIPSE) 212f else 185f
                        for (i in -halfFan..halfFan) {
                            spawnAimedBullet(b.x, b.y + 42f, spd, BulletKind.ENEMY_NEEDLE, spreadAngle = i * 0.14f)
                        }
                    }
                    1 -> {
                        val spokes = when (b.kind) {
                            BossKind.ECLIPSE_JUGGERNAUT, BossKind.BASTION_OVERLORD, BossKind.SOLAR_TYRANT -> 12
                            BossKind.TITAN_BEHEMOTH, BossKind.SOLAR_VANGUARD, BossKind.ECLIPSE_OVERLORD,
                            BossKind.SUNBURST_DREADNOUGHT, BossKind.OBSIDIAN_BASTION,
                            BossKind.JUNGLE_BASTION, BossKind.SAHARA_MONOLITH, BossKind.PLASMA_SENTINEL -> 10
                            else -> 8
                        }
                        for (side in bossSideOffsets) {
                            for (i in 0 until spokes) {
                                val ang = (2f * PI.toFloat() * i) / spokes + b.spiralAngle
                                enemyBullets.add(
                                    BulletEntity(
                                        kind = BulletKind.ENEMY_RING,
                                        x = b.x + side,
                                        y = b.y + 24f,
                                        vx = cos(ang) * 150f,
                                        vy = sin(ang) * 150f,
                                        damage = 1,
                                        radius = 5.5f,
                                        isPlayer = false,
                                    )
                                )
                            }
                        }
                        b.spiralAngle += 0.35f
                    }
                    else -> {
                        val cols = when (b.kind) {
                            BossKind.BASTION_OVERLORD, BossKind.SAHARA_MONOLITH, BossKind.JUNGLE_BASTION -> 10
                            BossKind.TITAN_BEHEMOTH, BossKind.TIMBER_COLOSSUS, BossKind.SPHINX_MONOLITH,
                            BossKind.OBSIDIAN_BASTION, BossKind.VINE_GOLIATH, BossKind.DUNE_SCARAB -> 9
                            else -> 7
                        }
                        for (i in 0 until cols) {
                            val bx = 32f + i * ((WORLD_WIDTH - 64f) / (cols - 1))
                            enemyBullets.add(
                                BulletEntity(
                                    kind = BulletKind.ENEMY_ORB,
                                    x = bx,
                                    y = b.y + 46f,
                                    vx = 0f,
                                    vy = 168f,
                                    damage = 1,
                                    radius = 5.5f,
                                    isPlayer = false,
                                )
                            )
                        }
                    }
                }
            } else {
                // Phase 2: Intense Rotating Spiral + Aimed Bursts + Beam Telegraph
                b.patternTimer = when (b.kind) {
                    BossKind.ECLIPSE_OVERLORD, BossKind.ECLIPSE_JUGGERNAUT -> 0.18f
                    BossKind.SOLAR_VANGUARD, BossKind.INFERNO_AEGIS, BossKind.SOLAR_TYRANT, BossKind.BASTION_OVERLORD -> 0.20f
                    BossKind.PHANTOM_STALKER, BossKind.SIROCCO_RAIDER, BossKind.CALDERA_WYRM,
                    BossKind.MIRAGE_STRIKER, BossKind.PLASMA_SENTINEL, BossKind.VERDANT_LEVIATHAN -> 0.21f
                    BossKind.MAGMA_DRAKE, BossKind.HYDRO_STALKER, BossKind.SAHARA_MONOLITH -> 0.22f
                    else -> 0.24f
                }
                val arms = when (b.kind) {
                    BossKind.POSEIDON_DREADNOUGHT -> 4
                    BossKind.CANOPY_WYVERN, BossKind.VALKYRIE_FORTRESS -> 5
                    BossKind.DELTA_HYDRA, BossKind.SCORPION_SCYTHE, BossKind.OMEGA_SERAPHIM,
                    BossKind.TITAN_BEHEMOTH, BossKind.VINE_GOLIATH -> 6
                    BossKind.TIMBER_COLOSSUS, BossKind.SPHINX_MONOLITH, BossKind.PHANTOM_STALKER,
                    BossKind.CALDERA_WYRM, BossKind.HYDRO_STALKER, BossKind.DUNE_SCARAB -> 7
                    BossKind.EMERALD_TEMPEST, BossKind.SIROCCO_RAIDER, BossKind.OBSIDIAN_BASTION,
                    BossKind.SUNBURST_DREADNOUGHT, BossKind.INFERNO_AEGIS, BossKind.SOLAR_VANGUARD,
                    BossKind.JUNGLE_BASTION, BossKind.MIRAGE_STRIKER, BossKind.SAHARA_MONOLITH, BossKind.MAGMA_DRAKE -> 8
                    BossKind.ECLIPSE_OVERLORD, BossKind.VERDANT_LEVIATHAN, BossKind.SOLAR_TYRANT,
                    BossKind.PLASMA_SENTINEL, BossKind.BASTION_OVERLORD -> 9
                    BossKind.ECLIPSE_JUGGERNAUT, BossKind.VOID_SOVEREIGN, BossKind.CHRONO_SERAPH -> 10
                    BossKind.CRIMSON_VALKYRIE_X, BossKind.ABYSSAL_HYDRA_APEX -> 8
                }
                val bulletKind = when (b.kind) {
                    BossKind.TITAN_BEHEMOTH, BossKind.TIMBER_COLOSSUS, BossKind.SPHINX_MONOLITH,
                    BossKind.OBSIDIAN_BASTION, BossKind.JUNGLE_BASTION, BossKind.SAHARA_MONOLITH,
                    BossKind.BASTION_OVERLORD -> BulletKind.ENEMY_RING
                    BossKind.PHANTOM_STALKER, BossKind.CANOPY_WYVERN, BossKind.SCORPION_SCYTHE,
                    BossKind.SIROCCO_RAIDER, BossKind.HYDRO_STALKER, BossKind.MIRAGE_STRIKER -> BulletKind.ENEMY_NEEDLE
                    BossKind.DELTA_HYDRA, BossKind.SUNBURST_DREADNOUGHT, BossKind.CALDERA_WYRM,
                    BossKind.VINE_GOLIATH, BossKind.DUNE_SCARAB, BossKind.MAGMA_DRAKE -> BulletKind.ENEMY_ORB
                    else -> BulletKind.ENEMY_PLASMA
                }
                for (i in 0 until arms) {
                    val ang = b.spiralAngle + (2f * PI.toFloat() * i) / arms
                    enemyBullets.add(
                        BulletEntity(
                            kind = bulletKind,
                            x = b.x,
                            y = b.y + 22f,
                            vx = cos(ang) * 175f,
                            vy = sin(ang) * 175f,
                            damage = 1,
                            radius = 5.2f,
                            isPlayer = false,
                        )
                    )
                }
                b.spiralAngle += if (b.kind.campOwner == CampaignPack.CRIMSON_ECLIPSE) 0.37f else 0.34f

                if (((b.age * 10f).toInt() % 14) == 0 && b.beamChargeTimer <= 0f && b.beamActiveTimer <= 0f) {
                    b.beamChargeTimer = 0.95f
                    b.beamX = b.x
                }
            }
        }
    }

    private fun damageBoss(b: BossState, dmg: Int) {
        b.hp -= dmg
        b.hitFlashTimer = 0.055f

        if (b.phase == 1 && b.hp <= b.maxHp / 2 && b.hp > 0) {
            b.phase = 2
            b.patternTimer = 0.6f
            screenShakeTimer = 0.55f
            screenShakeIntensity = 8f
            screenFlashAlpha = 0.55f
            soundEngine.playExplosion(large = true)
            convertEnemyBulletsToBonus()
            spawnExplosion(b.x - 36f, b.y + 10f, large = true)
            spawnExplosion(b.x + 36f, b.y + 10f, large = true)
            floatingTexts.add(
                FloatingTextEntity(
                    x = b.x,
                    y = b.y + 52f,
                    text = "CORE OVERDRIVE!",
                    color = Color(0xFFFFB300),
                    life = 1.2f,
                    maxLife = 1.2f,
                )
            )
        }

        if (b.hp <= 0) {
            b.hp = 0
            bossesDefeated++
            when (b.kind.rarity) {
                BossRarity.RARE -> rareEnemiesDefeated++
                BossRarity.SECRET -> secretEnemiesDefeated++
                BossRarity.STANDARD -> Unit
            }
            phase = PlayPhase.BOSS_EXPLODING
            phaseTimer = 2.1f
            bossDeathExplosionTimer = 0.05f
            combatScore += b.kind.scoreValue
            score += b.kind.scoreValue
            convertEnemyBulletsToBonus()
            // Arcade stages drop 1UP extra life; Endless mode has 1 life max so drops BOMB/POWER instead
            val dropKind = if (gameMode == GameMode.ENDLESS) {
                if (player.bombs < 5) PickupKind.BOMB else PickupKind.POWER
            } else {
                PickupKind.LIFE
            }
            pickups.add(
                PickupEntity(
                    kind = dropKind,
                    x = b.x,
                    y = b.y.coerceAtLeast(64f),
                    vx = 0f,
                    vy = -42f,
                )
            )
            if (b.kind.rarity != BossRarity.STANDARD) {
                pickups.add(
                    PickupEntity(
                        kind = PickupKind.POWER,
                        x = (b.x - 28f).coerceIn(28f, WORLD_WIDTH - 28f),
                        y = b.y.coerceAtLeast(64f),
                        vx = -20f,
                        vy = -48f,
                    )
                )
                pickups.add(
                    PickupEntity(
                        kind = PickupKind.MEDAL,
                        x = (b.x + 28f).coerceIn(28f, WORLD_WIDTH - 28f),
                        y = b.y.coerceAtLeast(64f),
                        vx = 20f,
                        vy = -48f,
                    )
                )
            }
            floatingTexts.add(
                FloatingTextEntity(
                    x = b.x,
                    y = b.y,
                    text = "+${b.kind.scoreValue}",
                    color = Color(0xFFFFD600),
                    life = 1.4f,
                    maxLife = 1.4f,
                )
            )
        }
    }

    private fun updateBullets(dt: Float) {
        // Player bullets (zero-alloc indexed loop with swap-remove and squared-distance collision checks)
        val activeBoss = boss
        var pIdx = playerBullets.size - 1
        while (pIdx >= 0) {
            val bullet = playerBullets[pIdx]
            bullet.age += dt

            // Homing missile tracking (zero-alloc nearest-enemy search)
            if (bullet.kind == BulletKind.PLAYER_MISSILE) {
                var targetX = Float.NaN
                var targetY = Float.NaN
                var bestDistSq = Float.MAX_VALUE
                for (ei in 0 until enemies.size) {
                    val en = enemies[ei]
                    val dx = en.x - bullet.x
                    val dy = en.y - bullet.y
                    val dSq = dx * dx + dy * dy
                    if (dSq < bestDistSq) {
                        bestDistSq = dSq
                        targetX = en.x
                        targetY = en.y
                    }
                }
                if (bestDistSq == Float.MAX_VALUE && activeBoss != null && activeBoss.y > 0f) {
                    targetX = activeBoss.x
                    targetY = activeBoss.y
                }
                if (!targetX.isNaN()) {
                    val desiredAngle = atan2(targetY - bullet.y, targetX - bullet.x)
                    val speed = 420f
                    val blend = (1f - exp(-8.5f * dt)).coerceIn(0.02f, 0.45f)
                    bullet.vx = bullet.vx * (1f - blend) + cos(desiredAngle) * speed * blend
                    bullet.vy = bullet.vy * (1f - blend) + sin(desiredAngle) * speed * blend
                }
            }

            bullet.x += bullet.vx * dt
            bullet.y += bullet.vy * dt

            if (bullet.y < -30f || bullet.y > WORLD_HEIGHT + 30f || bullet.x < -30f || bullet.x > WORLD_WIDTH + 30f) {
                val last = playerBullets.size - 1
                if (pIdx != last) playerBullets[pIdx] = playerBullets[last]
                playerBullets.removeAt(last)
                pIdx--
                continue
            }

            var consumed = false

            // Hit enemies
            var eIdx = enemies.size - 1
            while (eIdx >= 0) {
                val e = enemies[eIdx]
                val dx = e.x - bullet.x
                val dy = e.y - bullet.y
                val hitR = e.kind.radius + bullet.radius
                if (dx * dx + dy * dy < hitR * hitR) {
                    e.hp -= bullet.damage
                    damageRollAccum += bullet.damage
                    e.hitFlashTimer = 0.055f
                    combatScore += 15
                    score += 15
                    spawnHitSparks(bullet.x, bullet.y, jetType.bulletColor)
                    soundEngine.playHit()

                    if (bullet.isExplosive) {
                        spawnExplosion(bullet.x, bullet.y, large = false)
                        val splashSq = 42f * 42f
                        for (oi in 0 until enemies.size) {
                            val other = enemies[oi]
                            if (other !== e) {
                                val sdx = other.x - bullet.x
                                val sdy = other.y - bullet.y
                                if (sdx * sdx + sdy * sdy < splashSq) {
                                    other.hp -= 2
                                    damageRollAccum += 2
                                    other.hitFlashTimer = 0.05f
                                }
                            }
                        }
                    }

                    if (e.hp <= 0) {
                        handleEnemyDestroyed(e)
                        val lastE = enemies.size - 1
                        if (eIdx != lastE) enemies[eIdx] = enemies[lastE]
                        enemies.removeAt(lastE)
                    }
                    if (!bullet.isPiercing) {
                        consumed = true
                        break
                    }
                }
                eIdx--
            }

            // Hit ground troops & armored vehicles
            if (!consumed) {
                var geIdx = groundEnemies.size - 1
                while (geIdx >= 0) {
                    val ge = groundEnemies[geIdx]
                    if (ge.visible && ge.y > -10f) {
                        val dx = ge.x - bullet.x
                        val dy = ge.y - bullet.y
                        val hitR = ge.width * 0.55f + bullet.radius
                        if (dx * dx + dy * dy < hitR * hitR) {
                            ge.hp -= bullet.damage
                            damageRollAccum += bullet.damage
                            combatScore += 10
                            score += 10
                            spawnHitSparks(bullet.x, bullet.y, Color(0xFFFFB300))
                            soundEngine.playHit()
                            if (ge.hp <= 0) {
                                handleGroundEnemyDestroyed(ge)
                                val lastGe = groundEnemies.size - 1
                                if (geIdx != lastGe) groundEnemies[geIdx] = groundEnemies[lastGe]
                                groundEnemies.removeAt(lastGe)
                            }
                            if (!bullet.isPiercing) {
                                consumed = true
                                break
                            }
                        }
                    }
                    geIdx--
                }
            }

            // Hit boss / turrets
            if (!consumed) {
                val b = activeBoss
                if (b != null && b.hp > 0 && b.y > -20f) {
                    val bossDmg = (bullet.damage * jetType.combatStyle.bossDamageBonus).roundToInt().coerceAtLeast(1)
                    val halfW = b.kind.width * 0.42f
                    val halfH = b.kind.height * 0.36f
                    var hitTurret = false
                    val turretR = 22f + bullet.radius
                    val turretRSq = turretR * turretR
                    for (ti in 0 until b.turrets.size) {
                        val turret = b.turrets[ti]
                        if (!turret.isDestroyed) {
                            val tx = b.x + turret.offsetX
                            val ty = b.y + turret.offsetY
                            val tdx = tx - bullet.x
                            val tdy = ty - bullet.y
                            val directHit = tdx * tdx + tdy * tdy < turretRSq
                            val apronAlignedHit = bullet.vy < 0f &&
                                kotlin.math.abs(tdx) < 20f + bullet.radius &&
                                bullet.y in (ty - 18f)..(b.y + halfH)
                            if (directHit || apronAlignedHit) {
                                turret.hp -= bossDmg
                                turret.hitFlashTimer = 0.06f
                                damageRollAccum += bossDmg
                                damageBoss(b, bossDmg)
                                spawnHitSparks(bullet.x, bullet.y, Color(0xFFFFB300))
                                if (turret.isDestroyed) {
                                    turretsDestroyed++
                                    spawnExplosion(tx, ty, large = true)
                                    soundEngine.playExplosion(large = true)
                                    combatScore += 2500
                                    score += 2500
                                    floatingTexts.add(FloatingTextEntity(tx, ty, "+2500", Color(0xFFFFD600), 0.9f))
                                }
                                hitTurret = true
                                consumed = !bullet.isPiercing
                                break
                            }
                        }
                    }
                    if (!hitTurret) {
                        if (bullet.x in (b.x - halfW)..(b.x + halfW) &&
                            bullet.y in (b.y - halfH)..(b.y + halfH)
                        ) {
                            damageRollAccum += bossDmg
                            damageBoss(b, bossDmg)
                            combatScore += 20
                            score += 20
                            spawnHitSparks(bullet.x, bullet.y, jetType.bulletColor)
                            soundEngine.playHit()
                            consumed = !bullet.isPiercing
                        }
                    }
                }
            }

            if (consumed) {
                val last = playerBullets.size - 1
                if (pIdx != last) playerBullets[pIdx] = playerBullets[last]
                playerBullets.removeAt(last)
            }
            pIdx--
        }
        flushPendingShrapnel()

        // Enemy bullets (fair 3.6f precision hitbox + 21f Graze risk-reward perimeter, zero-alloc swap-remove)
        var playerHit = false
        val px = player.x
        val py = player.y
        val invuln = player.invulnTimer > 0f
        var ebIdx = enemyBullets.size - 1
        while (ebIdx >= 0) {
            val eb = enemyBullets[ebIdx]
            eb.age += dt
            if (eb.turnRate != 0f) {
                val angleDelta = eb.turnRate * dt
                val c = cos(angleDelta)
                val s = sin(angleDelta)
                val nvx = eb.vx * c - eb.vy * s
                val nvy = eb.vx * s + eb.vy * c
                eb.vx = nvx
                eb.vy = nvy
            }
            if (eb.accel != 0f) {
                val curSpdSq = eb.vx * eb.vx + eb.vy * eb.vy
                if (curSpdSq > 1f) {
                    val curSpd = kotlin.math.sqrt(curSpdSq)
                    val newSpd = (curSpd + eb.accel * dt).coerceAtMost(eb.maxSpeed)
                    val scale = newSpd / curSpd
                    eb.vx *= scale
                    eb.vy *= scale
                }
            }
            eb.x += eb.vx * dt
            eb.y += eb.vy * dt

            if (eb.y < -30f || eb.y > WORLD_HEIGHT + 30f || eb.x < -30f || eb.x > WORLD_WIDTH + 30f) {
                val last = enemyBullets.size - 1
                if (ebIdx != last) enemyBullets[ebIdx] = enemyBullets[last]
                enemyBullets.removeAt(last)
                ebIdx--
                continue
            }

            val dx = eb.x - px
            val dy = eb.y - py
            val distSq = dx * dx + dy * dy
            val hitRadius = eb.radius + 3.6f
            val hitRadiusSq = hitRadius * hitRadius
            if (!invuln && distSq < hitRadiusSq) {
                val last = enemyBullets.size - 1
                if (ebIdx != last) enemyBullets[ebIdx] = enemyBullets[last]
                enemyBullets.removeAt(last)
                playerHit = true
                break
            } else if (!eb.isGrazed && distSq >= hitRadiusSq) {
                val grazeRadius = eb.radius + 21f
                if (distSq < grazeRadius * grazeRadius) {
                    eb.isGrazed = true
                    grazeCount++
                    val style = jetType.combatStyle
                    val gPts = ((120 + comboCount * 35) * style.grazeScoreMultiplier).roundToInt()
                    grazeBonusScore += gPts
                    score += gPts
                    if (comboCount > 0) {
                        comboTimer = maxOf(comboTimer, 1.4f + style.comboWindowBonusSec * 0.5f)
                    }
                    if (specialMoveCooldown > 0f) {
                        specialMoveCooldown = (specialMoveCooldown - style.grazeCooldownBonus).coerceAtLeast(0f)
                    }
                    val safeDx = if (dx == 0f) 1f else dx
                    val norm = kotlin.math.sqrt(safeDx * safeDx + dy * dy).coerceAtLeast(1f)
                    particles.add(
                        ParticleEntity(
                            x = (px + eb.x) * 0.5f,
                            y = (py + eb.y) * 0.5f,
                            vx = (safeDx / norm) * 75f,
                            vy = (dy / norm) * 75f,
                            size = 4.2f,
                            life = 0.24f,
                            maxLife = 0.24f,
                            color = Color(0xFF38BDF8),
                        )
                    )
                    if (grazeCount == 1 || grazeCount % 3 == 0) {
                        spawnFloatingText(px, py - 26f, "GRAZE +$gPts", Color(0xFF38BDF8), 0.72f)
                    }
                }
            }
            ebIdx--
        }
        if (playerHit) {
            damagePlayer()
        }
    }

    private fun handleEnemyDestroyed(e: EnemyEntity) {
        val style = jetType.combatStyle
        enemiesDestroyed++
        when (e.rarity) {
            BossRarity.RARE -> rareEnemiesDefeated++
            BossRarity.SECRET -> secretEnemiesDefeated++
            BossRarity.STANDARD -> Unit
        }
        comboCount = (comboCount + 1).coerceAtMost(10)
        if (comboCount > maxCombo) maxCombo = comboCount
        comboTimer = 3.2f + style.comboWindowBonusSec
        val rarityScoreMult = when (e.rarity) {
            BossRarity.SECRET -> 5
            BossRarity.RARE -> 3
            BossRarity.STANDARD -> 1
        }
        val basePts = e.kind.scoreValue * rarityScoreMult
        val killPts = basePts + (basePts * (comboCount - 1).coerceAtLeast(0)) / 10
        combatScore += killPts
        score += killPts
        if (e.rarity != BossRarity.STANDARD) {
            floatingTexts.add(
                FloatingTextEntity(
                    x = e.x,
                    y = e.y - 8f,
                    text = if (e.rarity == BossRarity.SECRET) "SECRET +$killPts" else "RARE +$killPts",
                    color = if (e.rarity == BossRarity.SECRET) Color(0xFFE040FB) else Color(0xFFFFD600),
                    life = 1.0f,
                    maxLife = 1.0f,
                )
            )
        }
        val isLarge = e.kind.isHeavyBomber || e.kind.isGroundOrNaval || e.rarity != BossRarity.STANDARD
        spawnExplosion(e.x, e.y, large = isLarge)
        soundEngine.playExplosion(large = isLarge)
        if (isLarge) {
            screenShakeTimer = 0.2f
            screenShakeIntensity = 4.5f
        }

        if (style.killShieldRestoreEvery > 0 &&
            enemiesDestroyed % style.killShieldRestoreEvery == 0 &&
            player.shield < jetType.maxShield
        ) {
            player = player.copy(shield = player.shield + 1, shieldRegenTimer = 0f)
            soundEngine.playShieldRestore()
            spawnFloatingText(player.x, player.y - 30f, "SYPHON SHIELD +1", Color(0xFF00E5FF), 0.85f)
        }

        if (style.shrapnelOnKill) {
            val shardDmg = (2 * jetType.damageMultiplier).roundToInt().coerceAtLeast(1)
            for (vx in medalBurstVx) {
                shrapnelSpawnBuffer.add(
                    BulletEntity(
                        kind = BulletKind.PLAYER_VULCAN,
                        x = e.x,
                        y = e.y,
                        vx = vx,
                        vy = -440f,
                        damage = shardDmg,
                        radius = 4f,
                        isPlayer = true,
                    )
                )
            }
        }

        val drop = e.dropPickup ?: if (rng.nextFloat() < 0.24f) PickupKind.MEDAL else null
        if (drop != null) {
            pickups.add(
                PickupEntity(
                    kind = drop,
                    x = e.x,
                    y = e.y,
                    vx = (rng.nextFloat() - 0.5f) * 32f,
                    vy = -45f,
                )
            )
        }
    }

    private fun flushPendingShrapnel() {
        if (shrapnelSpawnBuffer.isNotEmpty()) {
            playerBullets.addAll(shrapnelSpawnBuffer)
            shrapnelSpawnBuffer.clear()
        }
    }

    private fun damagePlayer() {
        if (player.invulnTimer > 0f) return

        // Energy Shield absorbs hit before hull life is lost
        if (player.shield > 0) {
            val nextShield = player.shield - 1
            enemyBullets.removeAll { hypot(it.x - player.x, it.y - player.y) < 95f }
            player = player.copy(
                shield = nextShield,
                shieldRegenTimer = 0f,
                invulnTimer = 1.25f,
            )
            particles.add(
                ParticleEntity(
                    x = player.x,
                    y = player.y,
                    vx = 0f,
                    vy = 0f,
                    size = 46f,
                    life = 0.34f,
                    maxLife = 0.34f,
                    color = Color(0xFF00E5FF),
                    isRing = true,
                )
            )
            spawnHitSparks(player.x, player.y, Color(0xFF00E5FF))
            soundEngine.playShieldHit()
            screenShakeTimer = 0.22f
            screenShakeIntensity = 4.5f
            screenFlashAlpha = 0.24f
            spawnFloatingText(
                x = player.x,
                y = player.y - 24f,
                text = if (nextShield > 0) "SHIELD HIT!" else "SHIELD DOWN!",
                color = if (nextShield > 0) Color(0xFF00E5FF) else Color(0xFFFFB300),
                life = 0.9f,
            )
            return
        }

        if (gameMode == GameMode.TRAINING) {
            comboCount = 0
            comboTimer = 0f
            enemyBullets.removeAll { hypot(it.x - player.x, it.y - player.y) < 130f }
            player = player.copy(
                shield = jetType.maxShield,
                shieldRegenTimer = 0f,
                invulnTimer = 2.0f,
            )
            soundEngine.playShieldRestore()
            screenShakeTimer = 0.2f
            screenShakeIntensity = 4f
            spawnFloatingText(
                x = player.x,
                y = player.y - 26f,
                text = "TRAINING SHIELD RESET!",
                color = Color(0xFF38BDF8),
                life = 1.0f,
            )
            return
        }

        noMissStage = false
        comboCount = 0
        comboTimer = 0f
        spawnExplosion(player.x, player.y, large = true)
        soundEngine.playExplosion(large = true)
        screenShakeTimer = 0.45f
        screenShakeIntensity = 8f
        screenFlashAlpha = 0.45f

        val remainingLives = player.lives - 1
        if (remainingLives <= 0) {
            player = player.copy(lives = 0, shield = 0, shieldRegenTimer = 0f, invulnTimer = 0f)
            phase = PlayPhase.GAME_OVER
            if (score > topScore) topScore = score
            if (gameMode == GameMode.ENDLESS) {
                onEndlessProgress(score, endlessWave)
            } else {
                onScoreOrProgress(score, null)
            }
            flushCombatDelta(noMissClear = false, incrementSortie = true)
            onRunFinished(snapshot())
        } else {
            // Clear nearby bullets for fair recovery and restore jet shields
            enemyBullets.removeAll { hypot(it.x - player.x, it.y - player.y) < 120f }
            val nextPower = maxOf(1, player.powerLevel - 1)
            player = player.copy(
                lives = remainingLives,
                shield = jetType.maxShield,
                shieldRegenTimer = 0f,
                powerLevel = nextPower,
                powerDecayTimer = if (nextPower > 1) 10.0f else 0f,
                invulnTimer = 2.4f,
            )
        }
    }

    private fun updatePickups(dt: Float) {
        val iter = pickups.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.age += dt
            p.vy = (p.vy + 145f * dt).coerceAtMost(105f)
            p.x = (p.x + p.vx * dt).coerceIn(18f, WORLD_WIDTH - 18f)
            p.y += p.vy * dt

            // Magnetic pull when close to player (wider pull for boss 1UP life drops)
            val dist = hypot(p.x - player.x, p.y - player.y)
            val pullRadius = if (p.kind == PickupKind.LIFE) 115f else 64f
            if (dist < pullRadius) {
                p.x += (player.x - p.x) * 7.5f * dt
                p.y += (player.y - p.y) * 7.5f * dt
            }

            if (dist < 24f) {
                when (p.kind) {
                    PickupKind.POWER -> {
                        soundEngine.playPowerUp()
                        grantPowerUp(p.x, p.y, popupPrefix = "POWER UP!")
                    }
                    PickupKind.BOMB -> {
                        soundEngine.playPowerUp()
                        if (player.bombs < 5) {
                            player = player.copy(bombs = player.bombs + 1)
                            floatingTexts.add(FloatingTextEntity(p.x, p.y, "+1 BOMB!", Color(0xFF38BDF8), 0.9f))
                        } else {
                            medalScore += 3000
                            score += 3000
                            floatingTexts.add(FloatingTextEntity(p.x, p.y, "BOMB +3000", Color(0xFF38BDF8), 0.9f))
                        }
                    }
                    PickupKind.MEDAL -> {
                        soundEngine.playMedal()
                        medalsCollected++
                        comboCount = (comboCount + 1).coerceAtMost(10)
                        if (comboCount > maxCombo) maxCombo = comboCount
                        comboTimer = 3.2f + jetType.combatStyle.comboWindowBonusSec
                        val pts = comboCount * 500
                        medalScore += pts
                        score += pts
                        floatingTexts.add(FloatingTextEntity(p.x, p.y, "+$pts", Color(0xFFFFD600), 0.75f))
                    }
                    PickupKind.LIFE -> {
                        soundEngine.playPowerUp()
                        if (gameMode != GameMode.ENDLESS && player.lives < MAX_LIVES) {
                            player = player.copy(lives = player.lives + 1)
                            floatingTexts.add(FloatingTextEntity(p.x, p.y, "1UP! +1 LIFE", Color(0xFF00E676), 1.15f))
                        } else {
                            medalScore += 5000
                            score += 5000
                            val txt = if (gameMode == GameMode.ENDLESS) "ENDLESS +5000" else "MAX LIVES +5000"
                            floatingTexts.add(FloatingTextEntity(p.x, p.y, txt, Color(0xFFFFD600), 1.0f))
                        }
                    }
                }
                iter.remove()
                continue
            }

            if (p.y > WORLD_HEIGHT + 30f) {
                iter.remove()
            }
        }
    }

    private fun convertEnemyBulletsToBonus() {
        if (enemyBullets.isEmpty()) return
        val ptsPerBullet = 50 * maxOf(1, comboCount / 2)
        for (eb in enemyBullets) {
            cancelBonusScore += ptsPerBullet
            score += ptsPerBullet
            particles.add(
                ParticleEntity(
                    x = eb.x,
                    y = eb.y,
                    vx = (player.x - eb.x) * 1.4f,
                    vy = (player.y - eb.y) * 1.4f,
                    size = 4f,
                    life = 0.35f,
                    maxLife = 0.35f,
                    color = Color(0xFFFFD600),
                )
            )
        }
        enemyBullets.clear()
    }

    private fun completeStage() {
        if (gameMode == GameMode.ENDLESS) {
            val sectorBonus = 5000 * endlessLoop + (if (noMissStage) 5000 else 0)
            clearBonusScore += sectorBonus
            score += sectorBonus
            if (score > topScore) topScore = score
            soundEngine.playStageClear()
            onEndlessProgress(score, endlessWave)
            flushCombatDelta(noMissClear = false, incrementSortie = false)

            pickups.add(
                PickupEntity(
                    kind = PickupKind.BOMB,
                    x = WORLD_WIDTH * 0.5f,
                    y = 140f,
                    vx = 0f,
                    vy = -25f,
                )
            )

            val nextStageNum = (stageTheme.stageNumber % StageTheme.entries.size) + 1
            if (nextStageNum == 1) {
                endlessLoop++
            }
            stageTheme = StageTheme.forStage(nextStageNum)
            for (prop in groundProps) {
                placeGroundPropAtCurrentY(prop, prop.x)
            }
            for (ge in groundEnemies) {
                placeGroundEnemySafely(ge, ge.x)
            }
            boss = null
            noMissStage = true
            endlessWave++
            phase = PlayPhase.WAVE_COMBAT
            spawnEndlessWave()
            floatingTexts.add(
                FloatingTextEntity(
                    x = WORLD_WIDTH * 0.5f,
                    y = WORLD_HEIGHT * 0.36f,
                    text = "${stageTheme.shortLabel} • LOOP $endlessLoop!",
                    color = Color(0xFFFFD600),
                    life = 1.5f,
                    maxLife = 1.5f,
                )
            )
            return
        }

        if (gameMode == GameMode.TRAINING) {
            soundEngine.playStageClear()
            phase = PlayPhase.STAGE_CLEAR
            onRunFinished(snapshot())
            return
        }

        // Collect any remaining boss 1UP life drop before the Stage Clear dialog freezes gameplay
        val pickupIter = pickups.iterator()
        while (pickupIter.hasNext()) {
            val p = pickupIter.next()
            if (p.kind == PickupKind.LIFE) {
                if (player.lives < MAX_LIVES) {
                    player = player.copy(lives = player.lives + 1)
                } else {
                    medalScore += 5000
                    score += 5000
                }
                pickupIter.remove()
            }
        }

        val clearBonus = (player.lives * 5000) + (player.bombs * 2000) + (if (noMissStage) 10000 else 0)
        clearBonusScore += clearBonus
        score += clearBonus
        if (score > topScore) topScore = score
        soundEngine.playStageClear()
        onScoreOrProgress(score, currentStageNumber)
        onCampaignStageCleared(campaign, currentStageNumber)
        flushCombatDelta(noMissClear = noMissStage, incrementSortie = true)
        phase = if (currentStageNumber >= CampaignPack.STAGES_PER_CAMPAIGN) PlayPhase.VICTORY else PlayPhase.STAGE_CLEAR
        onRunFinished(snapshot())
    }

    private fun spawnHitSparks(x: Float, y: Float, color: Color) {
        val sparkCount = when (graphicsSettings.quality) {
            GraphicsQuality.LOW -> 2
            GraphicsQuality.MEDIUM -> 3
            else -> 5
        }
        val cap = activeParticleCap()
        if (particles.size >= cap) return
        for (i in 0 until sparkCount) {
            val ang = rng.nextFloat() * 2f * PI.toFloat()
            val spd = 80f + rng.nextFloat() * 115f
            particles.add(
                ParticleEntity(
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    size = 2.6f,
                    life = 0.20f,
                    maxLife = 0.20f,
                    color = color,
                    isStreak = true,
                )
            )
        }
    }

    private fun spawnExplosion(x: Float, y: Float, large: Boolean) {
        val quality = graphicsSettings.quality
        val count = when (quality) {
            GraphicsQuality.LOW -> if (large) 8 else 4
            GraphicsQuality.MEDIUM -> if (large) 14 else 7
            GraphicsQuality.HIGH -> if (large) 20 else 10
            GraphicsQuality.ULTRA -> if (large) 24 else 12
        }
        // Expanding shockwave ring
        particles.add(
            ParticleEntity(
                x = x,
                y = y,
                vx = 0f,
                vy = 0f,
                size = if (large) 66f else 32f,
                life = if (large) 0.44f else 0.28f,
                maxLife = if (large) 0.44f else 0.28f,
                color = Color(0xFFFFB300),
                isRing = true,
            )
        )
        // Billowing smoke puffs
        val smokeCount = when (quality) {
            GraphicsQuality.LOW -> if (large) 2 else 1
            GraphicsQuality.MEDIUM -> if (large) 4 else 2
            else -> if (large) 7 else 3
        }
        for (s in 0 until smokeCount) {
            val ang = rng.nextFloat() * 2f * PI.toFloat()
            val spd = (if (large) 42f else 26f) * (0.4f + rng.nextFloat() * 0.8f)
            particles.add(
                ParticleEntity(
                    x = x + (rng.nextFloat() - 0.5f) * (if (large) 18f else 8f),
                    y = y + (rng.nextFloat() - 0.5f) * (if (large) 18f else 8f),
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd + 18f,
                    size = if (large) 14f + rng.nextFloat() * 9f else 8f + rng.nextFloat() * 4f,
                    life = if (large) 0.62f + rng.nextFloat() * 0.24f else 0.40f + rng.nextFloat() * 0.14f,
                    maxLife = if (large) 0.86f else 0.54f,
                    color = Color(0xFF1E293B),
                    isSmoke = true,
                )
            )
        }
        // Directional plasma sparks + incandescent fireball chunks
        for (i in 0 until count) {
            val ang = rng.nextFloat() * 2f * PI.toFloat()
            val spd = (if (large) 185f else 120f) * (0.3f + rng.nextFloat() * 0.95f)
            val col = when (i % 4) {
                0 -> Color(0xFFFFFFFF)
                1 -> Color(0xFFFFEA00)
                2 -> Color(0xFFFF6D00)
                else -> Color(0xFFFF1744)
            }
            val isStreak = i % 2 == 0
            particles.add(
                ParticleEntity(
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    size = if (large) 5.8f + rng.nextFloat() * 4.2f else 3.6f + rng.nextFloat() * 2.4f,
                    life = 0.28f + rng.nextFloat() * 0.26f,
                    maxLife = 0.54f,
                    color = col,
                    isStreak = isStreak,
                )
            )
        }
        trimParticlesIfNeeded()
    }

    private fun updateParticles(dt: Float) {
        var pi = particles.size - 1
        while (pi >= 0) {
            val pt = particles[pi]
            pt.life -= dt
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            if (pt.life <= 0f) {
                val last = particles.size - 1
                if (pi != last) particles[pi] = particles[last]
                particles.removeAt(last)
            }
            pi--
        }
        var ti = floatingTexts.size - 1
        while (ti >= 0) {
            val ft = floatingTexts[ti]
            ft.life -= dt
            ft.y -= 28f * dt
            if (ft.life <= 0f) {
                val last = floatingTexts.size - 1
                if (ti != last) floatingTexts[ti] = floatingTexts[last]
                floatingTexts.removeAt(last)
            }
            ti--
        }
    }

    /**
     * Renders the entire virtual 360x640 arcade arena inside the caller's scaled DrawScope.
     */
    fun renderToCanvas(drawScope: DrawScope) {
        with(drawScope) {
            // Read frameTick so Compose tracks updates inside Canvas draw lambda.
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick

            val shakeActive = graphicsSettings.screenDistortion && screenShakeTimer > 0f
            val shakeX = if (shakeActive) (rng.nextFloat() - 0.5f) * 2f * screenShakeIntensity else 0f
            val shakeY = if (shakeActive) (rng.nextFloat() - 0.5f) * 2f * screenShakeIntensity else 0f

            // 1. Vivid Stage Backdrop (cached 4-stop Genesis gradient Brush, zero per-frame allocation)
            val bgBrush = stageBgBrushes[stageTheme] ?: stageBgBrushes.getValue(StageTheme.FOREST_COAST)
            drawRect(
                brush = bgBrush,
                topLeft = Offset.Zero,
                size = Size(WORLD_WIDTH, WORLD_HEIGHT),
            )

            drawStageTerrain(shakeX, shakeY)

            // 2. Ground Enemy Troops & Vehicles + Naval Cruisers underneath air units
            drawGroundEnemies(shakeX, shakeY)
            val animFrame = (animClock * 12f).toInt()
            for (e in enemies) {
                if (e.kind.isGroundOrNaval) {
                    drawEnemySprite(e, animFrame, shakeX, shakeY)
                }
            }

            // 3. Adaptive Volumetric Multi-Layered Clouds (LOD cuts overdraw >55% on LOW/MEDIUM devices)
            val bellyColor = stageTheme.cloudBelly
            val bodyColor = stageTheme.cloudBody
            val crestColor = stageTheme.cloudCrest
            val cloudTier = graphicsSettings.quality
            for (cloud in clouds) {
                if (cloud.layer == 0) {
                    val cx = cloud.x + shakeX * 1.10f
                    val cy = cloud.y + shakeY * 1.10f
                    val cw = cloud.width
                    val ch = cloud.height
                    if (graphicsSettings.dynamicShadows) {
                        val penumbraColor = Color.Black.copy(alpha = cloud.alpha * 0.16f)
                        drawOval(
                            color = penumbraColor,
                            topLeft = Offset(cx - cw * 0.58f + 24f, cy - ch * 0.48f + 32f),
                            size = Size(cw * 1.16f, ch * 1.02f),
                        )
                        if (cloudTier == GraphicsQuality.HIGH || cloudTier == GraphicsQuality.ULTRA) {
                            val umbraColor = Color.Black.copy(alpha = cloud.alpha * 0.24f)
                            drawOval(
                                color = umbraColor,
                                topLeft = Offset(cx - cw * 0.44f + 22f, cy - ch * 0.40f + 29f),
                                size = Size(cw * 0.88f, ch * 0.82f),
                            )
                        }
                    }
                    if (cloudTier == GraphicsQuality.LOW) {
                        drawOval(
                            color = bodyColor.copy(alpha = cloud.alpha * 0.86f),
                            topLeft = Offset(cx - cw * 0.46f, cy - ch * 0.42f),
                            size = Size(cw * 0.92f, ch * 0.82f),
                        )
                        drawOval(
                            color = crestColor.copy(alpha = cloud.alpha * 0.88f),
                            topLeft = Offset(cx - cw * 0.30f, cy - ch * 0.38f),
                            size = Size(cw * 0.54f, ch * 0.48f),
                        )
                    } else if (cloudTier == GraphicsQuality.MEDIUM) {
                        drawOval(
                            color = bellyColor.copy(alpha = cloud.alpha * 0.72f),
                            topLeft = Offset(cx - cw * 0.44f, cy - ch * 0.12f),
                            size = Size(cw * 0.88f, ch * 0.62f),
                        )
                        drawOval(
                            color = bodyColor.copy(alpha = cloud.alpha * 0.92f),
                            topLeft = Offset(cx - cw * 0.44f, cy - ch * 0.44f),
                            size = Size(cw * 0.86f, ch * 0.80f),
                        )
                        drawOval(
                            color = crestColor.copy(alpha = cloud.alpha * 0.90f),
                            topLeft = Offset(cx - cw * 0.32f, cy - ch * 0.40f),
                            size = Size(cw * 0.56f, ch * 0.50f),
                        )
                    } else {
                        // Full volumetric 7-puff cloud for HIGH / ULTRA
                        drawOval(
                            color = bellyColor.copy(alpha = cloud.alpha * 0.72f),
                            topLeft = Offset(cx - cw * 0.54f, cy - ch * 0.18f),
                            size = Size(cw * 0.58f, ch * 0.66f),
                        )
                        drawOval(
                            color = bellyColor.copy(alpha = cloud.alpha * 0.72f),
                            topLeft = Offset(cx - cw * 0.02f, cy - ch * 0.16f),
                            size = Size(cw * 0.58f, ch * 0.64f),
                        )
                        drawOval(
                            color = bellyColor.copy(alpha = cloud.alpha * 0.78f),
                            topLeft = Offset(cx - cw * 0.36f, cy - ch * 0.08f),
                            size = Size(cw * 0.74f, ch * 0.58f),
                        )
                        drawOval(
                            color = bodyColor.copy(alpha = cloud.alpha * 0.90f),
                            topLeft = Offset(cx - cw * 0.52f, cy - ch * 0.30f),
                            size = Size(cw * 0.54f, ch * 0.62f),
                        )
                        drawOval(
                            color = bodyColor.copy(alpha = cloud.alpha * 0.90f),
                            topLeft = Offset(cx - cw * 0.02f, cy - ch * 0.26f),
                            size = Size(cw * 0.54f, ch * 0.60f),
                        )
                        drawOval(
                            color = bodyColor.copy(alpha = cloud.alpha * 0.96f),
                            topLeft = Offset(cx - cw * 0.42f, cy - ch * 0.48f),
                            size = Size(cw * 0.84f, ch * 0.82f),
                        )
                        drawOval(
                            color = crestColor.copy(alpha = cloud.alpha * 0.92f),
                            topLeft = Offset(cx - cw * 0.32f, cy - ch * 0.42f),
                            size = Size(cw * 0.56f, ch * 0.50f),
                        )
                    }
                }
            }

            // 4. Altitude-Calibrated Aircraft Silhouette Shadows (Sonic Wings Special two-pass umbra + penumbra)
            if (graphicsSettings.dynamicShadows) {
                for (e in enemies) {
                    val es = SpriteAtlas.getEnemySprite(e.kind, animFrame)
                    when {
                        e.kind.isGroundOrNaval -> {
                            // Water/highway-hugging dreadnought hull contact shadow
                            drawAircraftSilhouetteShadow(
                                image = es.hdNormal,
                                centerX = e.x + shakeX,
                                centerY = e.y + shakeY,
                                drawWidth = e.kind.spriteWidth * 1.03f,
                                drawHeight = e.kind.spriteHeight * 1.03f,
                                offsetX = 4.5f,
                                offsetY = 6f,
                                withPenumbra = false,
                            )
                        }
                        e.kind.isChopperType -> {
                            // Low nap-of-the-earth chopper shadow + spinning rotor blade ground shadow
                            val sw = e.kind.spriteWidth * 0.94f
                            val sh = e.kind.spriteHeight * 0.94f
                            drawAircraftSilhouetteShadow(
                                image = es.hdNormal,
                                centerX = e.x + shakeX,
                                centerY = e.y + shakeY,
                                drawWidth = sw,
                                drawHeight = sh,
                                offsetX = 10f,
                                offsetY = 14f,
                                withPenumbra = false,
                            )
                            val rcx = e.x + 10f + shakeX
                            val rcy = e.y + 12f + shakeY
                            val rot = animClock * 28f + e.id
                            val rRad = sw * 0.44f
                            drawCircle(
                                color = Color(0x1E030710),
                                radius = rRad,
                                center = Offset(rcx, rcy),
                            )
                            drawLine(
                                color = Color(0x40030710),
                                start = Offset(rcx - cos(rot) * rRad, rcy - sin(rot) * rRad),
                                end = Offset(rcx + cos(rot) * rRad, rcy + sin(rot) * rRad),
                                strokeWidth = 2.2f,
                                cap = StrokeCap.Round,
                            )
                        }
                        e.kind.isHeavyBomber -> {
                            drawAircraftSilhouetteShadow(
                                image = es.hdNormal,
                                centerX = e.x + shakeX,
                                centerY = e.y + shakeY,
                                drawWidth = e.kind.spriteWidth * 0.82f,
                                drawHeight = e.kind.spriteHeight * 0.82f,
                                offsetX = 27f,
                                offsetY = 36f,
                                withPenumbra = true,
                            )
                        }
                        e.kind.isAcePilot -> {
                            drawAircraftSilhouetteShadow(
                                image = es.hdNormal,
                                centerX = e.x + shakeX,
                                centerY = e.y + shakeY,
                                drawWidth = e.kind.spriteWidth * 0.84f,
                                drawHeight = e.kind.spriteHeight * 0.84f,
                                offsetX = 20f,
                                offsetY = 27f,
                                withPenumbra = true,
                            )
                        }
                        else -> {
                            drawAircraftSilhouetteShadow(
                                image = es.hdNormal,
                                centerX = e.x + shakeX,
                                centerY = e.y + shakeY,
                                drawWidth = e.kind.spriteWidth * 0.85f,
                                drawHeight = e.kind.spriteHeight * 0.85f,
                                offsetX = 18f,
                                offsetY = 24f,
                                withPenumbra = false,
                            )
                        }
                    }
                }
                boss?.let { b ->
                    val bs = SpriteAtlas.getBossSprite(b.kind, b.phase)
                    val hover = sin(animClock * 2.2f) * 1.6f
                    drawAircraftSilhouetteShadow(
                        image = bs.hdNormal,
                        centerX = b.x + shakeX,
                        centerY = b.y + shakeY,
                        drawWidth = b.kind.width * 0.84f,
                        drawHeight = b.kind.height * 0.84f,
                        offsetX = 32f + hover * 0.7f,
                        offsetY = 43f + hover,
                        withPenumbra = true,
                    )
                }
                val playerShadowSprite = SpriteAtlas.getPlayerSprite(jetType, player.bankTilt)
                val playerBlinkHide = player.invulnTimer > 0f && ((animClock * 18f).toInt() % 2 == 0)
                val bankCompress = if (player.bankTilt != 0) 0.94f else 1f
                val playerShadowXOff = 17f * bankCompress
                val playerShadowYOff = 23f * bankCompress
                drawAircraftSilhouetteShadow(
                    image = playerShadowSprite.hdNormal,
                    centerX = player.x + shakeX,
                    centerY = player.y + shakeY,
                    drawWidth = 46f * bankCompress,
                    drawHeight = 46f,
                    offsetX = playerShadowXOff,
                    offsetY = playerShadowYOff,
                    withPenumbra = !playerBlinkHide,
                    umbraFilter = if (playerBlinkHide) aircraftShadowBlinkerFilter else aircraftShadowFilter,
                )
                // Wingman Option Pods silhouette shadows when unlocked at Power Level >= 3
                if (player.powerLevel >= 3) {
                    val podBob = sin(animClock * 8f) * 3f
                    for (wingOff in wingmanOffsets) {
                        val podShadowX = player.x + wingOff * 0.68f + playerShadowXOff + shakeX
                        val podShadowY = player.y + 8f + podBob + playerShadowYOff + shakeY
                        drawCircle(color = Color(0x2202050C), radius = 6.8f, center = Offset(podShadowX + 1.5f, podShadowY + 2f))
                        drawCircle(color = Color(0x4E030710), radius = 4.8f, center = Offset(podShadowX, podShadowY))
                    }
                }
            }

            // 5. Boss & Beam
            boss?.let { b ->
                drawBoss(b, shakeX, shakeY)
            }

            // 6. Air Enemies
            for (e in enemies) {
                if (!e.kind.isGroundOrNaval) {
                    drawEnemySprite(e, animFrame, shakeX, shakeY)
                }
            }

            // 7. Pickups with radiant pulse aura
            val pulse = 0.65f + 0.35f * sin(animClock * 9f)
            for (p in pickups) {
                val auraColor = when (p.kind) {
                    PickupKind.POWER -> Color(0xFF00E5FF)
                    PickupKind.BOMB -> Color(0xFF38BDF8)
                    PickupKind.MEDAL -> Color(0xFFFFEA00)
                    PickupKind.LIFE -> Color(0xFF00E676)
                }
                val px = p.x + shakeX
                val py = p.y + shakeY
                drawCircle(
                    color = auraColor.copy(alpha = 0.24f * pulse),
                    radius = if (p.kind == PickupKind.LIFE) 20f else 16f,
                    center = Offset(px, py),
                )
                if (p.kind == PickupKind.LIFE) {
                    drawCircle(
                        color = Color(0xFF69F0AE).copy(alpha = 0.75f * pulse),
                        radius = 15.5f + 2.5f * pulse,
                        center = Offset(px, py),
                        style = stroke18,
                    )
                }
                val sprite = SpriteAtlas.getPickupSprite(p.kind, (animClock * 8f).toInt())
                val sz = if (p.kind == PickupKind.LIFE) 26f else 24f
                drawImage(
                    image = sprite.hdNormal,
                    dstOffset = IntOffset((px - sz * 0.5f).roundToInt(), (py - sz * 0.5f).roundToInt()),
                    dstSize = IntSize(sz.roundToInt(), sz.roundToInt()),
                    filterQuality = activeFilterQuality(),
                )
            }

            // 8. Player Bullets
            for (b in playerBullets) {
                drawPlayerBullet(b, shakeX, shakeY)
            }

            // 9. Player Jet + Wingman Pods + Wingtip Contrails + Afterburner + Fair Hitbox Core
            drawPlayerJet(shakeX, shakeY)

            // 9b. Desktop Mouse Hover Targeting Reticle (zero-alloc)
            val tx = mouseTargetX
            val ty = mouseTargetY
            if (tx != null && ty != null && isSimulationActive()) {
                val rx = tx + shakeX
                val ry = ty + shakeY
                val reticleColor = if (isPrecisionModeHeld) Color(0xFFFFD54F) else Color(0xFF00E5FF)
                val dxRet = rx - (player.x + shakeX)
                val dyRet = ry - (player.y + shakeY)
                if (dxRet * dxRet + dyRet * dyRet > 324f) {
                    drawLine(
                        color = reticleColor.copy(alpha = 0.24f),
                        start = Offset(player.x + shakeX, player.y + shakeY),
                        end = Offset(rx, ry),
                        strokeWidth = 1.2f,
                    )
                }
                drawCircle(
                    color = reticleColor.copy(alpha = 0.72f),
                    radius = 10f,
                    center = Offset(rx, ry),
                    style = stroke16,
                )
                drawLine(reticleColor.copy(alpha = 0.85f), Offset(rx - 14f, ry), Offset(rx - 6f, ry), strokeWidth = 1.5f)
                drawLine(reticleColor.copy(alpha = 0.85f), Offset(rx + 6f, ry), Offset(rx + 14f, ry), strokeWidth = 1.5f)
                drawLine(reticleColor.copy(alpha = 0.85f), Offset(rx, ry - 14f), Offset(rx, ry - 6f), strokeWidth = 1.5f)
                drawLine(reticleColor.copy(alpha = 0.85f), Offset(rx, ry + 6f), Offset(rx, ry + 14f), strokeWidth = 1.5f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.9f),
                    radius = 1.8f,
                    center = Offset(rx, ry),
                )
            }

            // 10. Active Bomb & Signature Special Move Spectacles
            activeBomb?.let { drawBombSpectacle(it, shakeX, shakeY) }
            activeSpecial?.let { drawSpecialMoveSpectacle(it, shakeX, shakeY) }

            // 11. High-Altitude Supersonic Parallax Cirrus Streaks (Layer 1)
            for (cloud in clouds) {
                if (cloud.layer == 1) {
                    val cx = cloud.x + shakeX * 1.3f
                    val cy = cloud.y + shakeY * 1.3f
                    val cw = cloud.width
                    val ch = cloud.height
                    drawOval(
                        color = Color.White.copy(alpha = cloud.alpha * 0.36f),
                        topLeft = Offset(cx - cw * 0.54f, cy - ch * 0.36f),
                        size = Size(cw * 1.08f, ch * 0.68f),
                    )
                    drawOval(
                        color = Color(0xFFF8FAFC).copy(alpha = cloud.alpha * 0.50f),
                        topLeft = Offset(cx - cw * 0.42f, cy - ch * 0.28f),
                        size = Size(cw * 0.84f, ch * 0.48f),
                    )
                    drawLine(
                        color = Color(0xFFE0F2FE).copy(alpha = cloud.alpha * 0.48f),
                        start = Offset(cx - cw * 0.34f, cy - ch * 0.08f),
                        end = Offset(cx + cw * 0.38f, cy + ch * 0.24f),
                        strokeWidth = 2.6f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            // 12. Ambient Location Weather & High-Speed Atmospheric Motes (zero-alloc, distinct per camp location)
            when (stageTheme.baseTileType) {
                0 -> {
                    val moteCol = when (stageTheme) {
                        StageTheme.FOREST_COAST -> Color(0xFF67E8F9)
                        StageTheme.JADE_DELTA -> Color(0xFF34D399)
                        StageTheme.TIMBER_VALLEY -> Color(0xFFBEF264)
                        StageTheme.MISTY_CANOPY -> Color(0xFFE2E8F0)
                        else -> Color(0xFFA5F3FC)
                    }
                    val count = if (graphicsSettings.weatherDensity) {
                        if (stageTheme == StageTheme.MISTY_CANOPY) 20 else 16
                    } else {
                        6
                    }
                    for (mIdx in 0 until count) {
                        val drift = sin(animClock * 2.1f + mIdx * 1.3f) * (if (stageTheme == StageTheme.MISTY_CANOPY) 22f else 14f)
                        val mx = (((mIdx * 67f + 29f + drift + shakeX * 1.3f) % (WORLD_WIDTH - 16f)) + (WORLD_WIDTH - 16f)) % (WORLD_WIDTH - 16f) + 8f
                        val mSpeed = 1.45f + (mIdx % 3) * 0.38f
                        val my = ((worldScrollY * mSpeed + mIdx * 47f) % (WORLD_HEIGHT + 60f)) - 30f
                        if (stageTheme == StageTheme.MISTY_CANOPY && mIdx % 4 == 0) {
                            drawOval(
                                color = Color(0xFFE2E8F0).copy(alpha = 0.08f),
                                topLeft = Offset(mx - 42f, my - 12f),
                                size = Size(84f, 24f),
                            )
                        } else if (mIdx % 3 == 0) {
                            drawCircle(
                                color = moteCol.copy(alpha = 0.45f),
                                radius = if (stageTheme == StageTheme.JADE_DELTA) 2.5f else 2.1f,
                                center = Offset(mx, my),
                            )
                        } else {
                            drawLine(
                                color = if (stageTheme == StageTheme.EMERALD_LAGOON) Color(0xFFE0F2FE).copy(alpha = 0.32f) else speedMoteColor,
                                start = Offset(mx, my),
                                end = Offset(mx + if (stageTheme == StageTheme.FOREST_COAST) 3f else 0f, my + 8f + (mIdx % 4) * 3.5f),
                                strokeWidth = 1.3f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
                1 -> {
                    val gustCol = when (stageTheme) {
                        StageTheme.RED_ROCK_MESA -> Color(0xFFFCA5A5).copy(alpha = 0.28f)
                        StageTheme.MIRAGE_OASIS -> Color(0xFF99F6E4).copy(alpha = 0.26f)
                        StageTheme.SCORCHED_CANYON -> Color(0xFFF59E0B).copy(alpha = 0.30f)
                        StageTheme.SOLAR_FORTRESS -> Color(0xFFFEF08A).copy(alpha = 0.34f)
                        else -> Color(0xFFFEF3C7).copy(alpha = 0.28f)
                    }
                    val count = if (graphicsSettings.weatherDensity) 16 else 6
                    for (mIdx in 0 until count) {
                        val windSpeed = if (stageTheme == StageTheme.SCORCHED_CANYON) 135f else 110f
                        val wx = ((animClock * windSpeed + mIdx * 79f + shakeX * 1.4f) % (WORLD_WIDTH + 90f)) - 45f
                        val mSpeed = 1.55f + (mIdx % 3) * 0.45f
                        val wy = ((worldScrollY * mSpeed + mIdx * 53f) % (WORLD_HEIGHT + 60f)) - 30f
                        if ((stageTheme == StageTheme.MIRAGE_OASIS || stageTheme == StageTheme.SOLAR_FORTRESS) && mIdx % 4 == 0) {
                            drawCircle(
                                color = gustCol.copy(alpha = 0.52f),
                                radius = 2.4f,
                                center = Offset(wx.coerceIn(8f, WORLD_WIDTH - 8f), wy),
                            )
                        } else {
                            drawLine(
                                color = gustCol,
                                start = Offset(wx, wy),
                                end = Offset(wx + 24f + (mIdx % 3) * 10f, wy + 5f),
                                strokeWidth = if (stageTheme == StageTheme.RED_ROCK_MESA) 2.2f else 1.8f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
                else -> {
                    val primaryEmber = when (stageTheme) {
                        StageTheme.OUTER_CALDERA -> Color(0xFFA78BFA)
                        StageTheme.OBSIDIAN_SPIRE -> Color(0xFFE879F9)
                        StageTheme.PLASMA_FOUNDRY -> Color(0xFFFB7185)
                        StageTheme.MAGMA_BRIDGE -> Color(0xFFFF6D00)
                        else -> Color(0xFF38BDF8)
                    }
                    val secondaryEmber = when (stageTheme) {
                        StageTheme.OUTER_CALDERA -> Color(0xFF38BDF8)
                        StageTheme.OBSIDIAN_SPIRE -> Color(0xFFF0ABFC)
                        StageTheme.OMEGA_CORE -> Color(0xFFF43F5E)
                        else -> Color(0xFFFFEA00)
                    }
                    val count = if (graphicsSettings.weatherDensity) 18 else 6
                    for (mIdx in 0 until count) {
                        val sway = sin(animClock * 3.2f + mIdx * 0.9f) * 10f
                        val ex = (((mIdx * 59f + 21f + sway + shakeX * 1.35f) % (WORLD_WIDTH - 16f)) + (WORLD_WIDTH - 16f)) % (WORLD_WIDTH - 16f) + 8f
                        val ey = WORLD_HEIGHT - (((animClock * (65f + (mIdx % 4) * 22f) + mIdx * 41f) % (WORLD_HEIGHT + 60f)) - 30f)
                        val emberColor = if (mIdx % 2 == 0) primaryEmber else secondaryEmber
                        if (stageTheme == StageTheme.OMEGA_CORE && mIdx % 3 == 0) {
                            drawLine(
                                color = emberColor.copy(alpha = 0.45f),
                                start = Offset(ex, ey),
                                end = Offset(ex, ey - 14f),
                                strokeWidth = 1.6f,
                                cap = StrokeCap.Round,
                            )
                        } else {
                            drawCircle(
                                color = emberColor.copy(alpha = 0.25f),
                                radius = 4.2f,
                                center = Offset(ex, ey),
                            )
                            drawCircle(
                                color = emberColor.copy(alpha = 0.72f),
                                radius = 1.7f,
                                center = Offset(ex, ey),
                            )
                        }
                    }
                }
            }

            // 13. Volumetric NW-to-SE Atmospheric Sunbeams / Reactor Glow Shafts (pre-cached Brush, zero alloc)
            if (graphicsSettings.glowEffects && graphicsSettings.bloomLighting) {
                val beamBrush = sunbeamBrushes[stageTheme] ?: sunbeamBrushes.getValue(StageTheme.FOREST_COAST)
                val beamSway = sin(animClock * 0.45f) * 28f
                for (bIdx in 0 until 2) {
                    val xStart = -40f + bIdx * 185f + beamSway + shakeX * 0.5f
                    val beamW = 86f + bIdx * 24f
                    sunbeamPath.reset()
                    sunbeamPath.moveTo(xStart, 0f)
                    sunbeamPath.lineTo(xStart + beamW, 0f)
                    sunbeamPath.lineTo(xStart + beamW + 210f, WORLD_HEIGHT)
                    sunbeamPath.lineTo(xStart + 210f, WORLD_HEIGHT)
                    sunbeamPath.close()
                    drawPath(path = sunbeamPath, brush = beamBrush)
                }
            }

            // 13b. High-Contrast Enemy Projectiles rendered ABOVE foreground clouds & sunbeams for instant readability
            for (eb in enemyBullets) {
                drawEnemyBullet(eb, shakeX, shakeY)
            }

            // 14. Switch-Grade Particles, Smoke Plumes, Velocity Sparks & Shockwave Rings
            val denseParticles = graphicsSettings.particleDensity
            val drawRings = graphicsSettings.screenDistortion
            val drawBloom = graphicsSettings.bloomLighting
            for (ptIdx in particles.indices) {
                val pt = particles[ptIdx]
                if (!denseParticles && !pt.isRing && (ptIdx and 1) == 1) continue
                val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                val px = pt.x + shakeX
                val py = pt.y + shakeY
                when {
                    pt.isRing -> {
                        if (!drawRings) continue
                        val progress = 1f - alpha
                        val radius = pt.size * (0.24f + progress * 0.96f)
                        drawCircle(
                            color = pt.color.copy(alpha = alpha * 0.78f),
                            radius = radius,
                            center = Offset(px, py),
                            style = if (alpha > 0.45f) stroke35 else stroke20,
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = alpha * 0.62f),
                            radius = (radius * 0.84f).coerceAtLeast(2f),
                            center = Offset(px, py),
                            style = stroke16,
                        )
                    }
                    pt.isSmoke -> {
                        val expand = 1f + (1f - alpha) * 0.85f
                        drawCircle(
                            color = pt.color.copy(alpha = alpha * 0.52f),
                            radius = pt.size * expand,
                            center = Offset(px, py),
                        )
                    }
                    pt.isStreak -> {
                        val tailScale = 0.055f * (0.4f + alpha * 0.6f)
                        drawLine(
                            color = pt.color.copy(alpha = alpha * 0.42f),
                            start = Offset(px - pt.vx * tailScale * 1.4f, py - pt.vy * tailScale * 1.4f),
                            end = Offset(px + pt.vx * tailScale * 0.4f, py + pt.vy * tailScale * 0.4f),
                            strokeWidth = pt.size * 1.15f,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = Color.White.copy(alpha = alpha * 0.92f),
                            start = Offset(px - pt.vx * tailScale * 0.7f, py - pt.vy * tailScale * 0.7f),
                            end = Offset(px + pt.vx * tailScale * 0.4f, py + pt.vy * tailScale * 0.4f),
                            strokeWidth = (pt.size * 0.55f).coerceAtLeast(1.2f),
                            cap = StrokeCap.Round,
                        )
                    }
                    else -> {
                        val r = pt.size * (0.45f + alpha * 0.65f)
                        if (drawBloom) {
                            drawCircle(
                                color = pt.color.copy(alpha = alpha * 0.22f),
                                radius = r * 2.35f,
                                center = Offset(px, py),
                            )
                        }
                        if (denseParticles) {
                            drawCircle(
                                color = pt.color.copy(alpha = alpha * 0.46f),
                                radius = r * 1.48f,
                                center = Offset(px, py),
                            )
                        }
                        drawCircle(
                            color = pt.color.copy(alpha = alpha),
                            radius = r,
                            center = Offset(px, py),
                        )
                        if (alpha > 0.42f && r >= 2.2f) {
                            drawCircle(
                                color = Color.White.copy(alpha = (alpha - 0.35f).coerceIn(0f, 0.85f)),
                                radius = r * 0.46f,
                                center = Offset(px, py),
                            )
                        }
                    }
                }
            }

            // 15. Floating Score Popups rendered directly on Canvas for 120 FPS smoothness
            if (floatingTexts.isNotEmpty()) {
                val canvas = drawContext.canvas.nativeCanvas
                for (ft in floatingTexts) {
                    val alpha = (ft.life / ft.maxLife).coerceIn(0f, 1f)
                    val aInt = (alpha * 255f).roundToInt().coerceIn(0, 255)
                    floatingTextStrokePaint.alpha = aInt
                    floatingTextFillPaint.color = ft.color.toArgb()
                    floatingTextFillPaint.alpha = aInt
                    val fx = (ft.x + shakeX).coerceIn(32f, WORLD_WIDTH - 32f)
                    val fy = ft.y + shakeY
                    canvas.drawText(ft.text, fx, fy, floatingTextStrokePaint)
                    canvas.drawText(ft.text, fx, fy, floatingTextFillPaint)
                }
            }

            // 16. Screen Flash on Bomb / Boss Phase Break
            if (screenFlashAlpha > 0f) {
                drawRect(
                    color = Color.White.copy(alpha = screenFlashAlpha * 0.55f),
                    topLeft = Offset.Zero,
                    size = Size(WORLD_WIDTH, WORLD_HEIGHT),
                )
            }

            // 17. Cinematic Switch HD Atmospheric Framing & Depth Vignette (cached Brushes, zero allocation)
            val rimBrush = biomeAtmosphereRimBrushes[stageTheme] ?: biomeAtmosphereRimBrushes.getValue(StageTheme.FOREST_COAST)
            drawRect(
                brush = rimBrush,
                topLeft = Offset.Zero,
                size = Size(WORLD_WIDTH, WORLD_HEIGHT),
            )
            drawRect(
                brush = vignetteTopBrush,
                topLeft = Offset.Zero,
                size = Size(WORLD_WIDTH, 74f),
            )
            drawRect(
                brush = vignetteBottomBrush,
                topLeft = Offset(0f, WORLD_HEIGHT - 84f),
                size = Size(WORLD_WIDTH, 84f),
            )
        }
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun stageWaterOffset(): Float = 1080f + (currentStageNumber - 1).coerceAtLeast(0) * 1150f

    private fun waterWorldZ(screenY: Float): Float {
        val wy = worldScrollY - screenY + stageWaterOffset()
        return ((wy % 4600f) + 4600f) % 4600f
    }

    private fun waterWorldY(screenY: Float): Float = worldScrollY - screenY + stageWaterOffset()

    private fun waterOceanFactorAt(z: Float): Float =
        smoothstep(2150f, 2520f, z) * (1f - smoothstep(3260f, 3600f, z))

    private fun waterRiverFactorAt(z: Float): Float =
        smoothstep(680f, 980f, z) * (1f - smoothstep(3960f, 4240f, z))

    private fun citadelMagmaCenterAt(wy: Float): Float =
        WORLD_WIDTH * 0.50f + sin(wy * 0.011f + 1.8f) * 76f

    private fun waterCenterAt(wy: Float, oceanF: Float): Float {
        val freq = if (stageTheme.baseTileType == 2) 0.013f else 0.011f + stageTheme.locationIndex * 0.0005f
        val baseAnchor = when (stageTheme.baseTileType) {
            0 -> WORLD_WIDTH * (0.50f + (stageTheme.locationIndex - 2) * 0.04f)
            1 -> WORLD_WIDTH * (0.44f + (stageTheme.locationIndex - 2) * 0.04f)
            else -> WORLD_WIDTH * (0.50f + (stageTheme.locationIndex - 2) * 0.03f)
        }
        val meander = (sin(wy * freq) * 66f + cos(wy * freq * 0.45f) * 24f) * (1f - oceanF * 0.65f)
        return baseAnchor + meander
    }

    private fun waterHalfWidthAt(wy: Float, z: Float): Float {
        val riverF = waterRiverFactorAt(z)
        val oceanF = waterOceanFactorAt(z)
        if (riverF <= 0.001f && oceanF <= 0.001f) return 0f
        val shoreWave = sin(wy * 0.019f) * 18f + cos(wy * 0.008f) * 14f
        val riverHalf = when (stageTheme) {
            StageTheme.JADE_DELTA, StageTheme.EMERALD_LAGOON -> 32f
            StageTheme.MIRAGE_OASIS -> 28f
            StageTheme.MAGMA_BRIDGE -> 26f
            StageTheme.SCORCHED_CANYON, StageTheme.OUTER_CALDERA, StageTheme.OBSIDIAN_SPIRE -> 18f
            else -> if (stageTheme.baseTileType == 2) 20f else 24f
        }
        return riverHalf * riverF + oceanF * (WORLD_WIDTH * 0.62f + shoreWave)
    }

    /**
     * Draws smooth on-and-off rivers, coastal inlets, and expansive open-water seas/lakes
     * driven by worldScrollY so flying across each stage conveys genuine long-distance aerial travel.
     * Returns max open-water factor visible on screen (0f overland .. 1f open sea).
     */
    private fun DrawScope.drawTravelWaterLayer(shakeX: Float, shakeY: Float): Float {
        var maxOceanF = 0f
        val sampleStep = 16f
        val gridMod = ((worldScrollY % sampleStep) + sampleStep) % sampleStep
        var anyWet = false

        for (i in 0 until waterStepCount) {
            val ry = gridMod - 32f + i * sampleStep
            val wy = waterWorldY(ry)
            val z = ((wy % 4600f) + 4600f) % 4600f
            val oceanF = waterOceanFactorAt(z)
            val hw = waterHalfWidthAt(wy, z)
            val cx = waterCenterAt(wy, oceanF) + shakeX * 0.6f
            waterYBuf[i] = ry + shakeY * 0.6f
            waterCxBuf[i] = cx
            waterHalfWBuf[i] = hw
            waterOceanBuf[i] = oceanF
            if (hw > 0.5f) anyWet = true
            if (oceanF > maxOceanF) maxOceanF = oceanF
        }

        if (!anyWet) {
            return 0f
        }

        val shoreCol = stageTheme.waterShore.copy(alpha = if (stageTheme.baseTileType == 2) 0.72f else 0.60f)
        val foamCol = stageTheme.waterFoam.copy(alpha = if (stageTheme.baseTileType == 2) 0.48f else 0.58f)
        val shallowCol = stageTheme.waterShallow.copy(alpha = 0.87f)
        val deepBrush = waterDeepBrushes[stageTheme] ?: waterDeepBrushes.getValue(StageTheme.FOREST_COAST)

        // Build and draw each contiguous wet run independently so river ends taper smoothly without bridging dry gaps
        var scanIdx = 0
        while (scanIdx < waterStepCount) {
            while (scanIdx < waterStepCount && waterHalfWBuf[scanIdx] <= 0.5f) {
                scanIdx++
            }
            if (scanIdx >= waterStepCount) break
            val runStart = scanIdx
            while (scanIdx < waterStepCount && waterHalfWBuf[scanIdx] > 0.5f) {
                scanIdx++
            }
            val runEnd = scanIdx - 1
            if (runEnd > runStart) {
                waterShorePath.reset()
                waterFoamPath.reset()
                waterShallowPath.reset()
                waterDeepPath.reset()

                for (idx in runStart..runEnd) {
                    val y = waterYBuf[idx]
                    val cx = waterCxBuf[idx]
                    val hw = waterHalfWBuf[idx]
                    val tipTaper = smoothstep(0.5f, 14f, hw)
                    val shorePad = (14f + waterOceanBuf[idx] * 10f) * tipTaper
                    val foamPad = (6f + waterOceanBuf[idx] * 4f) * tipTaper
                    val deepHw = (hw * 0.64f * tipTaper).coerceAtLeast(0f)

                    if (idx == runStart) {
                        waterShorePath.moveTo(cx - hw - shorePad, y)
                        waterFoamPath.moveTo(cx - hw - foamPad, y)
                        waterShallowPath.moveTo(cx - hw, y)
                        waterDeepPath.moveTo(cx - deepHw, y)
                    } else {
                        waterShorePath.lineTo(cx - hw - shorePad, y)
                        waterFoamPath.lineTo(cx - hw - foamPad, y)
                        waterShallowPath.lineTo(cx - hw, y)
                        waterDeepPath.lineTo(cx - deepHw, y)
                    }
                }
                for (idx in runEnd downTo runStart) {
                    val y = waterYBuf[idx]
                    val cx = waterCxBuf[idx]
                    val hw = waterHalfWBuf[idx]
                    val tipTaper = smoothstep(0.5f, 14f, hw)
                    val shorePad = (14f + waterOceanBuf[idx] * 10f) * tipTaper
                    val foamPad = (6f + waterOceanBuf[idx] * 4f) * tipTaper
                    val deepHw = (hw * 0.64f * tipTaper).coerceAtLeast(0f)

                    waterShorePath.lineTo(cx + hw + shorePad, y)
                    waterFoamPath.lineTo(cx + hw + foamPad, y)
                    waterShallowPath.lineTo(cx + hw, y)
                    waterDeepPath.lineTo(cx + deepHw, y)
                }
                waterShorePath.close()
                waterFoamPath.close()
                waterShallowPath.close()
                waterDeepPath.close()

                drawPath(path = waterShorePath, color = shoreCol)
                drawPath(path = waterFoamPath, color = foamCol)
                drawPath(path = waterShallowPath, color = shallowCol)
                drawPath(path = waterDeepPath, brush = deepBrush)
            }
        }

        // Animated water currents, ocean swells & specular sun glints anchored to worldRowId (zero teleport/jump)
        val glintColor = stageTheme.waterGlint.copy(alpha = if (stageTheme.baseTileType == 2) 0.54f else 0.66f)
        val glintStep = 40f
        var wyScreen = ((worldScrollY % glintStep) + glintStep) % glintStep - glintStep
        while (wyScreen < WORLD_HEIGHT + glintStep) {
            val wy = waterWorldY(wyScreen)
            val worldRowId = kotlin.math.floor((wy / glintStep).toDouble()).toInt()
            val z = ((wy % 4600f) + 4600f) % 4600f
            val oceanF = waterOceanFactorAt(z)
            val hw = waterHalfWidthAt(wy, z)
            if (hw > 10f) {
                val cx = waterCenterAt(wy, oceanF) + shakeX * 0.6f
                val leftLim = (cx - hw + 10f).coerceIn(8f, WORLD_WIDTH - 8f)
                val rightLim = (cx + hw - 10f).coerceIn(8f, WORLD_WIDTH - 8f)
                if (rightLim > leftLim + 12f) {
                    val syGlint = wyScreen + shakeY * 0.6f
                    if (oceanF > 0.35f) {
                        // Wide open-water horizontal swells, subsurface caustics & sparkling crests
                        val rowBase = ((worldRowId * 57) % 68 + 68) % 68
                        val swellSway = sin(animClock * 1.3f + worldRowId * 0.9f) * 14f
                        val xShift = ((rowBase + swellSway) % 68f + 68f) % 68f
                        var wx = leftLim + xShift
                        val isOddRow = (worldRowId and 1) != 0
                        val waveLen = if (isOddRow) 34f else 22f
                        while (wx < rightLim - 24f) {
                            if (isOddRow) {
                                drawOval(
                                    color = waterCausticColor,
                                    topLeft = Offset(wx + 2f, syGlint - 4f),
                                    size = Size(waveLen * 1.15f, 7f),
                                )
                            }
                            drawLine(
                                color = glintColor,
                                start = Offset(wx, syGlint),
                                end = Offset(wx + waveLen, syGlint + 1.5f),
                                strokeWidth = 2.0f,
                                cap = StrokeCap.Round,
                            )
                            if (!isOddRow) {
                                drawLine(
                                    color = waterFoamSpecColor,
                                    start = Offset(wx + 5f, syGlint + 9f),
                                    end = Offset(wx + waveLen * 0.65f, syGlint + 9.5f),
                                    strokeWidth = 1.4f,
                                    cap = StrokeCap.Round,
                                )
                            }
                            wx += 84f
                        }
                    } else {
                        // River current streaks, submerged cobble sheen & sunlit riffles following channel centerline
                        val riffleOff = sin(worldRowId * 1.37f) * ((hw - 12f).coerceAtLeast(0f) * 0.32f)
                        if (graphicsSettings.waterReflections) {
                            drawOval(
                                color = waterCausticColor,
                                topLeft = Offset(cx - hw * 0.42f, syGlint - 5f),
                                size = Size(hw * 0.84f, 8f),
                            )
                        }
                        drawLine(
                            color = glintColor,
                            start = Offset(cx + riffleOff - 12f, syGlint),
                            end = Offset(cx + riffleOff + 9f, syGlint + 2f),
                            strokeWidth = 2.2f,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = waterFoamSpecColor,
                            start = Offset(cx - riffleOff - 4f, syGlint + 11f),
                            end = Offset(cx - riffleOff + 14f, syGlint + 13f),
                            strokeWidth = 1.5f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
            wyScreen += glintStep
        }

        // Dynamic water mirror reflections for aircraft flying directly above rivers/seas
        if (graphicsSettings.waterReflections) {
            if (isPointInWaterForTest(player.x, player.y)) {
                val wave = sin(animClock * 11f) * 2.5f
                drawOval(
                    color = waterMirrorColor,
                    topLeft = Offset(player.x - 16f + wave + shakeX * 0.6f, player.y + 8f + shakeY * 0.6f),
                    size = Size(32f, 24f),
                )
            }
            boss?.let { b ->
                if (b.y > 0f && isPointInWaterForTest(b.x, b.y)) {
                    val wave = sin(animClock * 7f) * 4f
                    drawOval(
                        color = waterMirrorColor,
                        topLeft = Offset(b.x - b.kind.width * 0.28f + wave + shakeX * 0.6f, b.y + 18f + shakeY * 0.6f),
                        size = Size(b.kind.width * 0.56f, b.kind.height * 0.42f),
                    )
                }
            }
        }

        // Open-water scenic islands / sandbars / sea-fortress atolls scrolling continuously at world speed
        val stageWorldOff = stageWaterOffset()
        val islandSlots = 2
        for (slot in 0 until islandSlots) {
            val islandCenterZ = if (slot == 0) 2740f else 3040f
            val islandXFrac = if (slot == 0) 0.34f else 0.70f
            val wrappedIslandY = (((worldScrollY + stageWorldOff - islandCenterZ) % 4600f) + 4600f) % 4600f
            val drawIslandY = if (wrappedIslandY > 4200f) wrappedIslandY - 4600f else wrappedIslandY
            if (drawIslandY in -100f..(WORLD_HEIGHT + 100f)) {
                val ix = WORLD_WIDTH * islandXFrac + shakeX * 0.7f
                val iy = drawIslandY + shakeY * 0.7f
                val scale = if (slot == 0) 1.0f else 0.78f
                drawOval(
                    color = foamCol.copy(alpha = 0.42f),
                    topLeft = Offset(ix - 60f * scale, iy - 42f * scale),
                    size = Size(120f * scale, 84f * scale),
                )
                drawOval(
                    color = shoreCol.copy(alpha = 0.88f),
                    topLeft = Offset(ix - 54f * scale, iy - 36f * scale),
                    size = Size(108f * scale, 72f * scale),
                )
                drawOval(
                    color = stageTheme.islandColor,
                    topLeft = Offset(ix - 40f * scale, iy - 26f * scale),
                    size = Size(80f * scale, 52f * scale),
                )
                val islandStamp = when (stageTheme) {
                    StageTheme.FOREST_COAST -> if (slot == 0) TerrainDetailAtlas.forestBroadleaf0 else TerrainDetailAtlas.forestOutpost
                    StageTheme.JADE_DELTA -> if (slot == 0) TerrainDetailAtlas.forestLagoon else TerrainDetailAtlas.forestBroadleaf1
                    StageTheme.TIMBER_VALLEY -> if (slot == 0) TerrainDetailAtlas.forestPineStand else TerrainDetailAtlas.forestClearing
                    StageTheme.MISTY_CANOPY -> if (slot == 0) TerrainDetailAtlas.forestBroadleaf1 else TerrainDetailAtlas.forestPineStand
                    StageTheme.EMERALD_LAGOON -> if (slot == 0) TerrainDetailAtlas.forestLagoon else TerrainDetailAtlas.forestOutpost
                    StageTheme.SAHARA_DUNES -> if (slot == 0) TerrainDetailAtlas.desertDunes else TerrainDetailAtlas.desertOasis
                    StageTheme.RED_ROCK_MESA -> if (slot == 0) TerrainDetailAtlas.desertMesa else TerrainDetailAtlas.desertBunker
                    StageTheme.MIRAGE_OASIS -> if (slot == 0) TerrainDetailAtlas.desertOasis else TerrainDetailAtlas.desertDunes
                    StageTheme.SCORCHED_CANYON -> if (slot == 0) TerrainDetailAtlas.desertRefinery else TerrainDetailAtlas.desertMesa
                    StageTheme.SOLAR_FORTRESS -> if (slot == 0) TerrainDetailAtlas.desertBunker else TerrainDetailAtlas.desertRefinery
                    StageTheme.OUTER_CALDERA -> if (slot == 0) TerrainDetailAtlas.citadelVolcano else TerrainDetailAtlas.lunarCrater
                    StageTheme.OBSIDIAN_SPIRE -> if (slot == 0) TerrainDetailAtlas.citadelPylon else TerrainDetailAtlas.citadelSilo
                    StageTheme.PLASMA_FOUNDRY -> if (slot == 0) TerrainDetailAtlas.citadelReactor else TerrainDetailAtlas.citadelPylon
                    StageTheme.MAGMA_BRIDGE -> if (slot == 0) TerrainDetailAtlas.citadelVolcano else TerrainDetailAtlas.citadelReactor
                    StageTheme.OMEGA_CORE -> if (slot == 0) TerrainDetailAtlas.lunarBasin else TerrainDetailAtlas.citadelReactor
                }
                val stampW = (76f * scale).roundToInt()
                val stampH = (68f * scale).roundToInt()
                drawImage(
                    image = islandStamp,
                    dstOffset = IntOffset((ix - stampW * 0.5f).roundToInt(), (iy - stampH * 0.5f).roundToInt()),
                    dstSize = IntSize(stampW, stampH),
                    filterQuality = activeFilterQuality(),
                )
            }
        }

        // Naval patrol gunboat / barge cruising smoothly inside channels & seas (fades cleanly in shallows)
        val bargeY = ((worldScrollY * 1.18f + 240f) % 1040f) - 100f
        if (bargeY in -70f..(WORLD_HEIGHT + 70f)) {
            val bargeWy = waterWorldY(bargeY)
            val bargeZ = ((bargeWy % 4600f) + 4600f) % 4600f
            val bargeOceanF = waterOceanFactorAt(bargeZ)
            val bargeHw = waterHalfWidthAt(bargeWy, bargeZ)
            val bargeAlpha = smoothstep(16f, 26f, bargeHw)
            if (bargeAlpha > 0.02f) {
                val rawWaterCx = waterCenterAt(bargeWy, bargeOceanF)
                val maxDrift = (bargeHw - 12f).coerceAtLeast(0f)
                val offsetX = (sin(bargeWy * 0.007f) * (bargeHw * 0.25f)).coerceIn(-maxDrift, maxDrift)
                val bargeCx = (rawWaterCx + offsetX + shakeX).coerceIn(28f, WORLD_WIDTH - 28f)
                drawLine(color = Color.White.copy(alpha = 0.55f * bargeAlpha), start = Offset(bargeCx - 5f, bargeY + 10f), end = Offset(bargeCx - 13f, bargeY + 28f), strokeWidth = 2.1f)
                drawLine(color = Color.White.copy(alpha = 0.55f * bargeAlpha), start = Offset(bargeCx + 5f, bargeY + 10f), end = Offset(bargeCx + 13f, bargeY + 28f), strokeWidth = 2.1f)
                drawRoundRect(color = Color(0xFF334155).copy(alpha = bargeAlpha), topLeft = Offset(bargeCx - 7f, bargeY - 13f), size = Size(14f, 26f), cornerRadius = CornerRadius(3f, 3f))
                drawRect(color = Color(0xFF94A3B8).copy(alpha = bargeAlpha), topLeft = Offset(bargeCx - 4f, bargeY - 8f), size = Size(8f, 13f))
                drawCircle(color = (if (stageTheme.baseTileType == 2) stageTheme.gridAccent else Color(0xFFFFEA00)).copy(alpha = bargeAlpha), radius = 2.1f, center = Offset(bargeCx, bargeY - 2f))
            }
        }

        return maxOceanF
    }

    private fun DrawScope.drawStageTerrain(shakeX: Float, shakeY: Float) {
        // 0. Continuous Pre-Loaded 2x HD Seamless Biome Terrain Carpet (zero pop-in, zero seam)
        val baseTile = when (stageTheme.baseTileType) {
            0 -> TerrainDetailAtlas.forestBaseTile
            1 -> TerrainDetailAtlas.desertBaseTile
            else -> TerrainDetailAtlas.citadelBaseTile
        }
        val tileH = TerrainDetailAtlas.BASE_TILE_WORLD_H
        val tileHInt = tileH.roundToInt()
        val tileWInt = TerrainDetailAtlas.BASE_TILE_WORLD_W.roundToInt() + 20
        val tileModY = (((worldScrollY % tileH) + tileH) % tileH + shakeY).roundToInt()
        var tileTopY = tileModY - tileHInt
        if (tileTopY > 0) tileTopY -= tileHInt
        val tileDstX = shakeX.roundToInt() - 10
        while (tileTopY < WORLD_HEIGHT.roundToInt() + 16) {
            drawImage(
                image = baseTile,
                dstOffset = IntOffset(tileDstX, tileTopY),
                dstSize = IntSize(tileWInt, tileHInt),
                filterQuality = activeFilterQuality(),
            )
            tileTopY += tileHInt
        }
        // Subtle per-location atmospheric color grading so all 5 zones per camp look unmistakably distinct
        drawRect(
            color = stageTheme.locationTint,
            topLeft = Offset.Zero,
            size = Size(WORLD_WIDTH, WORLD_HEIGHT),
        )

        when (stageTheme.baseTileType) {
            0 -> {
                // Far parallax forested valley ridge (0.42x scroll speed)
                val farScroll = worldScrollY * 0.42f
                ridgePath.reset()
                var fY = -36f
                var farStarted = false
                while (fY <= WORLD_HEIGHT + 36f) {
                    val fPhase = (fY - farScroll) * 0.015f
                    val fX = WORLD_WIDTH * 0.28f + sin(fPhase) * 42f + cos(fPhase * 0.6f) * 18f
                    if (!farStarted) {
                        ridgePath.moveTo(fX + shakeX * 0.35f, fY + shakeY * 0.35f)
                        farStarted = true
                    } else {
                        ridgePath.lineTo(fX + shakeX * 0.35f, fY + shakeY * 0.35f)
                    }
                    fY += 32f
                }
                drawPath(path = ridgePath, color = Color(0xFF064E3B).copy(alpha = 0.48f), style = ridgeOuterEmeraldStroke)
                drawPath(path = ridgePath, color = Color(0xFF047857).copy(alpha = 0.30f), style = ridgeInnerEmeraldStroke)

                // Dynamic On-and-Off River & Open Coastal Sea
                val maxOceanF = drawTravelWaterLayer(shakeX, shakeY)

                // Continuous world-locked dirt patrol road (zero 32px stutter, rounded gravel start/end caps at riverbanks)
                val roadX = WORLD_WIDTH * 0.18f + shakeX * 0.7f
                val segH = 10f
                val roadGridMod = ((worldScrollY % segH) + segH) % segH
                var segY = roadGridMod - 20f
                var prevAlpha = 0f
                while (segY < WORLD_HEIGHT + 20f) {
                    val segWy = waterWorldY(segY + segH * 0.5f)
                    val segZ = ((segWy % 4600f) + 4600f) % 4600f
                    val oceanF = waterOceanFactorAt(segZ)
                    val segHw = waterHalfWidthAt(segWy, segZ)
                    val segWaterCx = waterCenterAt(segWy, oceanF) + shakeX * 0.6f
                    val waterClear = if (segHw > 2f) smoothstep(segHw + 4f, segHw + 22f, kotlin.math.abs(roadX - segWaterCx)) else 1f
                    val roadAlphaScale = (1f - smoothstep(0.45f, 0.85f, oceanF)) * waterClear

                    val nextWy = waterWorldY(segY + segH * 1.5f)
                    val nextZ = ((nextWy % 4600f) + 4600f) % 4600f
                    val nextOceanF = waterOceanFactorAt(nextZ)
                    val nextHw = waterHalfWidthAt(nextWy, nextZ)
                    val nextWaterCx = waterCenterAt(nextWy, nextOceanF) + shakeX * 0.6f
                    val nextWaterClear = if (nextHw > 2f) smoothstep(nextHw + 4f, nextHw + 22f, kotlin.math.abs(roadX - nextWaterCx)) else 1f
                    val nextAlpha = (1f - smoothstep(0.45f, 0.85f, nextOceanF)) * nextWaterClear

                    if (roadAlphaScale > 0.02f) {
                        // Rounded gravel turnaround cap when road starts cleanly after water
                        if (prevAlpha <= 0.05f && roadAlphaScale > 0.05f) {
                            drawCircle(
                                color = Color(0xFF78350F).copy(alpha = 0.56f * roadAlphaScale),
                                radius = 13f,
                                center = Offset(roadX, segY + 1f),
                            )
                            drawCircle(
                                color = Color(0xFFD97706).copy(alpha = 0.36f * roadAlphaScale),
                                radius = 8f,
                                center = Offset(roadX, segY + 1f),
                            )
                        }
                        drawRect(
                            color = roadCurbColor.copy(alpha = 0.38f * roadAlphaScale),
                            topLeft = Offset(roadX - 14f, segY),
                            size = Size(28f, segH + 1f),
                        )
                        drawRect(
                            color = Color(0xFF78350F).copy(alpha = 0.58f * roadAlphaScale),
                            topLeft = Offset(roadX - 13f, segY),
                            size = Size(26f, segH + 1f),
                        )
                        drawRect(
                            color = Color(0xFFD97706).copy(alpha = 0.40f * roadAlphaScale),
                            topLeft = Offset(roadX - 8f, segY),
                            size = Size(16f, segH + 1f),
                        )
                        drawLine(
                            color = Color(0xFF451A03).copy(alpha = 0.45f * roadAlphaScale),
                            start = Offset(roadX - 4f, segY),
                            end = Offset(roadX - 4f, segY + segH + 1f),
                            strokeWidth = 2f,
                        )
                        drawLine(
                            color = Color(0xFF451A03).copy(alpha = 0.45f * roadAlphaScale),
                            start = Offset(roadX + 4f, segY),
                            end = Offset(roadX + 4f, segY + segH + 1f),
                            strokeWidth = 2f,
                        )
                        // Rounded gravel turnaround cap when road ends before water
                        if (nextAlpha <= 0.05f && roadAlphaScale > 0.05f) {
                            drawCircle(
                                color = Color(0xFF78350F).copy(alpha = 0.56f * roadAlphaScale),
                                radius = 13f,
                                center = Offset(roadX, segY + segH),
                            )
                            drawCircle(
                                color = Color(0xFFD97706).copy(alpha = 0.36f * roadAlphaScale),
                                radius = 8f,
                                center = Offset(roadX, segY + segH),
                            )
                        }
                    }
                    prevAlpha = roadAlphaScale
                    segY += segH
                }
                var postY = (worldScrollY % 64f) - 32f
                while (postY < WORLD_HEIGHT + 32f) {
                    val pWy = waterWorldY(postY)
                    val pz = ((pWy % 4600f) + 4600f) % 4600f
                    val pOceanF = waterOceanFactorAt(pz)
                    val pHw = waterHalfWidthAt(pWy, pz)
                    val pWaterCx = waterCenterAt(pWy, pOceanF) + shakeX * 0.6f
                    val pWaterClear = if (pHw > 2f) smoothstep(pHw + 4f, pHw + 22f, kotlin.math.abs(roadX - pWaterCx)) else 1f
                    val postAlpha = (1f - smoothstep(0.30f, 0.65f, pOceanF)) * pWaterClear
                    if (postAlpha > 0.05f) {
                        drawCircle(color = Color(0xFFFEF3C7).copy(alpha = 0.55f * postAlpha), radius = 1.6f, center = Offset(roadX - 11f, postY))
                        drawCircle(color = Color(0xFFFEF3C7).copy(alpha = 0.55f * postAlpha), radius = 1.6f, center = Offset(roadX + 11f, postY))
                    }
                    postY += 64f
                }

                // Forest Forward Airfield Clearing (smoothly faded near coastlines so it never pops in/out)
                val campY = (worldScrollY % 960f) - 120f
                if (campY in -75f..(WORLD_HEIGHT + 75f)) {
                    val campWy = waterWorldY(campY)
                    val campZ = ((campWy % 4600f) + 4600f) % 4600f
                    val campOceanF = waterOceanFactorAt(campZ)
                    val campHw = waterHalfWidthAt(campWy, campZ)
                    val campWaterClear = if (campHw > 2f) {
                        smoothstep(campHw + 16f, campHw + 34f, kotlin.math.abs((roadX + 40f) - waterCenterAt(campWy, campOceanF)))
                    } else {
                        1f
                    }
                    val campAlpha = (1f - smoothstep(42f, 70f, campHw)) * campWaterClear
                    if (campAlpha > 0.03f) {
                        drawRoundRect(
                            color = Color(0xFF3F6212).copy(alpha = 0.88f * campAlpha),
                            topLeft = Offset(roadX + 16f, campY - 28f),
                            size = Size(48f, 56f),
                            cornerRadius = CornerRadius(6f, 6f),
                        )
                        drawRect(
                            color = Color(0xFF334155).copy(alpha = campAlpha),
                            topLeft = Offset(roadX + 21f, campY - 22f),
                            size = Size(38f, 20f),
                        )
                        drawRect(
                            color = Color(0xFF64748B).copy(alpha = campAlpha),
                            topLeft = Offset(roadX + 23f, campY - 18f),
                            size = Size(34f, 5f),
                        )
                        drawRect(
                            color = Color(0xFFFEF08A).copy(alpha = 0.78f * campAlpha),
                            topLeft = Offset(roadX + 25f, campY - 11f),
                            size = Size(8f, 2f),
                        )
                        drawRect(
                            color = Color(0xFFFEF08A).copy(alpha = 0.78f * campAlpha),
                            topLeft = Offset(roadX + 37f, campY - 11f),
                            size = Size(8f, 2f),
                        )
                        drawCircle(color = Color(0xFFFACC15).copy(alpha = 0.75f * campAlpha), radius = 9f, center = Offset(roadX + 34f, campY + 13f), style = stroke16)
                        val radarAng = animClock * 4.2f
                        drawLine(
                            color = Color(0xFF4ADE80).copy(alpha = campAlpha),
                            start = Offset(roadX + 52f - cos(radarAng) * 5f, campY + 12f - sin(radarAng) * 5f),
                            end = Offset(roadX + 52f + cos(radarAng) * 5f, campY + 12f + sin(radarAng) * 5f),
                            strokeWidth = 2f,
                        )
                    }
                }

                // Detailed Steel Suspension Bridge smoothly fading with river span width
                val bridgeY = (worldScrollY % 920f) - 110f
                if (bridgeY in -55f..(WORLD_HEIGHT + 55f)) {
                    val bridgeWy = waterWorldY(bridgeY)
                    val bridgeZ = ((bridgeWy % 4600f) + 4600f) % 4600f
                    val bridgeOceanF = waterOceanFactorAt(bridgeZ)
                    val bridgeHw = waterHalfWidthAt(bridgeWy, bridgeZ)
                    val bridgeAlpha = smoothstep(12f, 22f, bridgeHw) * (1f - smoothstep(66f, 82f, bridgeHw))
                    if (bridgeAlpha > 0.03f) {
                        val bridgeCx = waterCenterAt(bridgeWy, bridgeOceanF)
                        val deckHalf = (bridgeHw + 16f).coerceIn(42f, 96f)
                        val deckWidth = deckHalf * 2f
                        // Concrete shore abutments grounding bridge onto both riverbanks
                        drawRect(
                            color = Color(0xFF475569).copy(alpha = bridgeAlpha),
                            topLeft = Offset(bridgeCx - deckHalf - 8f + shakeX, bridgeY - 15f + shakeY),
                            size = Size(12f, 30f),
                        )
                        drawRect(
                            color = Color(0xFF475569).copy(alpha = bridgeAlpha),
                            topLeft = Offset(bridgeCx + deckHalf - 4f + shakeX, bridgeY - 15f + shakeY),
                            size = Size(12f, 30f),
                        )
                        drawRect(
                            color = Color.Black.copy(alpha = 0.35f * bridgeAlpha),
                            topLeft = Offset(bridgeCx - deckHalf + shakeX + 6f, bridgeY - 12f + shakeY + 10f),
                            size = Size(deckWidth, 26f),
                        )
                        drawRect(
                            color = Color(0xFF334155).copy(alpha = bridgeAlpha),
                            topLeft = Offset(bridgeCx - deckHalf + shakeX, bridgeY - 13f + shakeY),
                            size = Size(deckWidth, 26f),
                        )
                        drawRect(
                            color = Color(0xFF94A3B8).copy(alpha = bridgeAlpha),
                            topLeft = Offset(bridgeCx - deckHalf + shakeX, bridgeY - 9f + shakeY),
                            size = Size(deckWidth, 18f),
                        )
                        drawLine(
                            color = Color(0xFFFDE047).copy(alpha = 0.85f * bridgeAlpha),
                            start = Offset(bridgeCx - deckHalf + 4f + shakeX, bridgeY + shakeY),
                            end = Offset(bridgeCx + deckHalf - 4f + shakeX, bridgeY + shakeY),
                            strokeWidth = 2f,
                        )
                        val beaconPulse = 0.45f + 0.55f * sin(animClock * 7f)
                        for (sideSign in -1..1 step 2) {
                            val pxOff = sideSign * deckHalf * 0.44f
                            val pylonX = bridgeCx + pxOff + shakeX
                            drawLine(
                                color = Color(0xFFCBD5E1).copy(alpha = 0.52f * bridgeAlpha),
                                start = Offset(pylonX, bridgeY - 15f + shakeY),
                                end = Offset(bridgeCx + sideSign * deckHalf * 0.88f + shakeX, bridgeY - 6f + shakeY),
                                strokeWidth = 1.1f,
                            )
                            drawLine(
                                color = Color(0xFFCBD5E1).copy(alpha = 0.52f * bridgeAlpha),
                                start = Offset(pylonX, bridgeY + 15f + shakeY),
                                end = Offset(bridgeCx + sideSign * deckHalf * 0.88f + shakeX, bridgeY + 6f + shakeY),
                                strokeWidth = 1.1f,
                            )
                            drawRect(
                                color = Color(0xFFCBD5E1).copy(alpha = bridgeAlpha),
                                topLeft = Offset(pylonX - 3f, bridgeY - 16f + shakeY),
                                size = Size(6f, 32f),
                            )
                            drawCircle(
                                color = Color(0xFFFF1744).copy(alpha = beaconPulse * bridgeAlpha),
                                radius = 2.4f,
                                center = Offset(pylonX, bridgeY - 14f + shakeY),
                            )
                        }
                    }
                }

                // Sonic Wings Special-inspired 2x HD multi-canopy trees, pines, airbases, clearings & lagoons
                for (prop in groundProps) {
                    if (!prop.visible) continue
                    val py = prop.y + shakeY * 0.8f
                    if (py < -90f || py > WORLD_HEIGHT + 90f) continue
                    val px = prop.x + shakeX * 0.8f
                    val img = when (prop.kind) {
                        0, 4 -> if ((prop.width.toInt() and 1) == 0) TerrainDetailAtlas.forestBroadleaf0 else TerrainDetailAtlas.forestBroadleaf1
                        1, 6 -> TerrainDetailAtlas.forestPineStand
                        2 -> TerrainDetailAtlas.forestOutpost
                        3 -> TerrainDetailAtlas.forestLagoon
                        else -> TerrainDetailAtlas.forestClearing
                    }
                    val drawW = (prop.width * 1.14f).roundToInt().coerceIn(58, 114)
                    val drawH = (prop.height * 0.98f).roundToInt().coerceIn(52, 102)
                    drawImage(
                        image = img,
                        dstOffset = IntOffset((px - drawW * 0.5f).roundToInt(), (py - drawH * 0.5f).roundToInt()),
                        dstSize = IntSize(drawW, drawH),
                        filterQuality = activeFilterQuality(),
                    )
                }
                @Suppress("UNUSED_VARIABLE")
                val _unusedMaxOceanF = maxOceanF
            }
            1 -> {
                // Far parallax sandstone canyon terrace (0.42x scroll speed)
                val farScroll = worldScrollY * 0.42f
                ridgePath.reset()
                var fY = -36f
                var farStarted = false
                while (fY <= WORLD_HEIGHT + 36f) {
                    val fPhase = (fY - farScroll) * 0.014f
                    val fX = WORLD_WIDTH * 0.34f + cos(fPhase) * 48f
                    if (!farStarted) {
                        ridgePath.moveTo(fX + shakeX * 0.35f, fY + shakeY * 0.35f)
                        farStarted = true
                    } else {
                        ridgePath.lineTo(fX + shakeX * 0.35f, fY + shakeY * 0.35f)
                    }
                    fY += 32f
                }
                drawPath(path = ridgePath, color = Color(0xFF7C2D12).copy(alpha = 0.36f), style = ridgeOuterDesertStroke)
                drawPath(path = ridgePath, color = Color(0xFFB45309).copy(alpha = 0.24f), style = ridgeInnerDesertStroke)

                // Sweeping wind-carved sand dune ridges (exact 6 * 140f = 840f seamless offscreen cycle)
                val duneCycle = 840f
                for (dIdx in 0 until 6) {
                    val rawOff = worldScrollY + dIdx * 140f
                    val baseY = (rawOff % duneCycle) - 100f
                    if (baseY < -64f || baseY > WORLD_HEIGHT + 64f) continue
                    val cycleId = kotlin.math.floor(rawOff / duneCycle).toInt()
                    val phaseSeed = (cycleId * 6 + dIdx) * 0.73f
                    dunePath.reset()
                    var dx = 0f
                    dunePath.moveTo(0f, baseY + sin(phaseSeed) * 14f + shakeY * 0.5f)
                    while (dx <= WORLD_WIDTH) {
                        val curve = sin(dx * 0.024f + phaseSeed) * 16f
                        dunePath.lineTo(dx + shakeX * 0.5f, baseY + curve + shakeY * 0.5f)
                        dx += 30f
                    }
                    drawPath(path = dunePath, color = Color(0xFF9A3412).copy(alpha = 0.34f), style = duneOuterStroke)
                    drawPath(path = dunePath, color = Color(0xFFFEF08A).copy(alpha = 0.44f), style = duneInnerStroke)
                }

                // Dynamic On-and-Off Desert Canal / Oasis River & Turquoise Inland Sea
                val maxOceanF = drawTravelWaterLayer(shakeX, shakeY)

                // Subtle wind-swept desert sand streaks (clean offscreen loop 720f)
                for (sIdx in 0..4) {
                    val sx = ((animClock * 55f + sIdx * 95f) % (WORLD_WIDTH + 100f)) - 50f
                    val sy = ((worldScrollY * 0.5f + sIdx * 144f) % 720f) - 40f
                    drawLine(
                        color = Color(0xFFFEF3C7).copy(alpha = 0.24f),
                        start = Offset(sx, sy),
                        end = Offset(sx + 48f, sy + 6f),
                        strokeWidth = 2f,
                        cap = StrokeCap.Round,
                    )
                }

                // World-locked Desert highway strip + parallel oil pipeline (zero stutter, rounded start/end caps)
                val roadX = WORLD_WIDTH * 0.72f + shakeX * 0.7f
                val segH = 10f
                val roadGridMod = ((worldScrollY % segH) + segH) % segH
                var segY = roadGridMod - 20f
                var prevRoadAlpha = 0f
                while (segY < WORLD_HEIGHT + 20f) {
                    val segWy = waterWorldY(segY + segH * 0.5f)
                    val segZ = ((segWy % 4600f) + 4600f) % 4600f
                    val oceanF = waterOceanFactorAt(segZ)
                    val segHw = waterHalfWidthAt(segWy, segZ)
                    val segWaterCx = waterCenterAt(segWy, oceanF) + shakeX * 0.6f
                    val wideWaterFade = if (segHw > 54f) 1f - smoothstep(54f, 82f, segHw) else 1f
                    val roadAlphaScale = (1f - smoothstep(0.45f, 0.85f, oceanF)) * wideWaterFade
                    val pipeWaterClear = if (segHw > 2f) smoothstep(segHw + 2f, segHw + 16f, kotlin.math.abs((roadX + 34f) - segWaterCx)) else 1f
                    val pipeAlpha = roadAlphaScale * pipeWaterClear
                    val overRiver = segHw in 6f..54f && kotlin.math.abs(roadX - segWaterCx) < segHw + 22f

                    val nextWy = waterWorldY(segY + segH * 1.5f)
                    val nextZ = ((nextWy % 4600f) + 4600f) % 4600f
                    val nextOceanF = waterOceanFactorAt(nextZ)
                    val nextHw = waterHalfWidthAt(nextWy, nextZ)
                    val nextWideFade = if (nextHw > 54f) 1f - smoothstep(54f, 82f, nextHw) else 1f
                    val nextRoadAlpha = (1f - smoothstep(0.45f, 0.85f, nextOceanF)) * nextWideFade

                    if (pipeAlpha > 0.02f) {
                        drawLine(
                            color = Color(0xFF94A3B8).copy(alpha = 0.65f * pipeAlpha),
                            start = Offset(roadX + 34f, segY),
                            end = Offset(roadX + 34f, segY + segH + 1f),
                            strokeWidth = 4f,
                        )
                    }
                    if (roadAlphaScale > 0.02f) {
                        if (prevRoadAlpha <= 0.05f && roadAlphaScale > 0.05f) {
                            drawCircle(
                                color = Color(0xFF57534E).copy(alpha = 0.85f * roadAlphaScale),
                                radius = 20f,
                                center = Offset(roadX, segY + 1f),
                            )
                        }
                        if (overRiver) {
                            // Concrete highway causeway bridge span across desert river
                            drawRect(
                                color = Color.Black.copy(alpha = 0.28f * roadAlphaScale),
                                topLeft = Offset(roadX - 23f, segY + 2f),
                                size = Size(50f, segH + 1f),
                            )
                            drawRect(
                                color = Color(0xFF94A3B8).copy(alpha = 0.92f * roadAlphaScale),
                                topLeft = Offset(roadX - 25f, segY),
                                size = Size(50f, segH + 1f),
                            )
                        }
                        drawRect(
                            color = roadCurbColor.copy(alpha = 0.48f * roadAlphaScale),
                            topLeft = Offset(roadX - 25f, segY),
                            size = Size(50f, segH + 1f),
                        )
                        drawRect(
                            color = Color(0xFF44403C).copy(alpha = 0.55f * roadAlphaScale),
                            topLeft = Offset(roadX - 24f, segY),
                            size = Size(48f, segH + 1f),
                        )
                        drawRect(
                            color = Color(0xFF57534E).copy(alpha = 0.85f * roadAlphaScale),
                            topLeft = Offset(roadX - 20f, segY),
                            size = Size(40f, segH + 1f),
                        )
                        drawRect(
                            color = Color(0xFFFDE047).copy(alpha = 0.55f * roadAlphaScale),
                            topLeft = Offset(roadX - 20f, segY),
                            size = Size(2f, segH + 1f),
                        )
                        drawRect(
                            color = Color(0xFFFDE047).copy(alpha = 0.55f * roadAlphaScale),
                            topLeft = Offset(roadX + 18f, segY),
                            size = Size(2f, segH + 1f),
                        )
                        if (nextRoadAlpha <= 0.05f && roadAlphaScale > 0.05f) {
                            drawCircle(
                                color = Color(0xFF57534E).copy(alpha = 0.85f * roadAlphaScale),
                                radius = 20f,
                                center = Offset(roadX, segY + segH),
                            )
                        }
                    }
                    prevRoadAlpha = roadAlphaScale
                    segY += segH
                }
                var dashY = (worldScrollY % 48f) - 48f
                while (dashY < WORLD_HEIGHT + 48f) {
                    val dWy = waterWorldY(dashY + 9f)
                    val dZ = ((dWy % 4600f) + 4600f) % 4600f
                    val dOceanF = waterOceanFactorAt(dZ)
                    val dHw = waterHalfWidthAt(dWy, dZ)
                    val dWideFade = if (dHw > 54f) 1f - smoothstep(54f, 82f, dHw) else 1f
                    val dashAlpha = (1f - smoothstep(0.45f, 0.85f, dOceanF)) * dWideFade
                    if (dashAlpha > 0.04f) {
                        drawRect(
                            color = Color(0xFFFEF08A).copy(alpha = 0.88f * dashAlpha),
                            topLeft = Offset(roadX - 1.5f, dashY),
                            size = Size(3f, 18f),
                        )
                    }
                    dashY += 48f
                }

                // Desert Forward Base Helipad + Refinery Flare Stack + Highway Sign Gantry (smoothly faded at shorelines)
                val padY = (worldScrollY % 1080f) - 180f
                if (padY in -130f..(WORLD_HEIGHT + 130f)) {
                    val padWy = waterWorldY(padY)
                    val padZ = ((padWy % 4600f) + 4600f) % 4600f
                    val padOceanF = waterOceanFactorAt(padZ)
                    val padHw = waterHalfWidthAt(padWy, padZ)
                    val padWaterCx = waterCenterAt(padWy, padOceanF) + shakeX * 0.6f
                    val padWaterClear = if (padHw > 2f) {
                        val minClear = minOf(
                            kotlin.math.abs((roadX - 43f) - padWaterCx),
                            kotlin.math.abs((roadX + 34f) - padWaterCx),
                            kotlin.math.abs(roadX - padWaterCx),
                        )
                        smoothstep(padHw + 20f, padHw + 38f, minClear)
                    } else {
                        1f
                    }
                    val padAlpha = (1f - smoothstep(40f, 58f, padHw)) * (1f - smoothstep(0.35f, 0.72f, padOceanF)) * padWaterClear
                    if (padAlpha > 0.03f) {
                        drawRoundRect(
                            color = Color(0xFF44403C).copy(alpha = padAlpha),
                            topLeft = Offset(roadX - 62f, padY - 26f),
                            size = Size(38f, 52f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                        drawCircle(
                            color = Color(0xFFFACC15).copy(alpha = 0.85f * padAlpha),
                            radius = 11f,
                            center = Offset(roadX - 43f, padY + 3f),
                            style = stroke20,
                        )
                        drawCircle(color = Color(0xFFCBD5E1).copy(alpha = padAlpha), radius = 5f, center = Offset(roadX - 51f, padY - 15f))
                        drawCircle(color = Color(0xFFCBD5E1).copy(alpha = padAlpha), radius = 5f, center = Offset(roadX - 35f, padY - 15f))
                        val flarePulse = 4.5f + 2.2f * sin(animClock * 16f)
                        drawCircle(color = Color(0xFF334155).copy(alpha = padAlpha), radius = 7f, center = Offset(roadX + 34f, padY))
                        drawCircle(color = Color(0xFFFF5722).copy(alpha = 0.8f * padAlpha), radius = flarePulse, center = Offset(roadX + 34f, padY - 2f))
                        drawCircle(color = Color(0xFFFFEA00).copy(alpha = padAlpha), radius = flarePulse * 0.5f, center = Offset(roadX + 34f, padY - 2f))
                        drawRect(color = Color(0xFF1E293B).copy(alpha = padAlpha), topLeft = Offset(roadX - 24f, padY + 95f), size = Size(48f, 7f))
                        drawRect(color = Color(0xFF15803D).copy(alpha = padAlpha), topLeft = Offset(roadX - 14f, padY + 94f), size = Size(28f, 8f))
                    }
                }

                for (prop in groundProps) {
                    if (!prop.visible) continue
                    val py = prop.y + shakeY * 0.8f
                    if (py < -90f || py > WORLD_HEIGHT + 90f) continue
                    val px = prop.x + shakeX * 0.8f
                    val img = when (prop.kind) {
                        0 -> TerrainDetailAtlas.desertMesa
                        1 -> TerrainDetailAtlas.desertOasis
                        2 -> TerrainDetailAtlas.desertRefinery
                        3 -> TerrainDetailAtlas.desertDunes
                        4 -> TerrainDetailAtlas.desertBunker
                        6 -> TerrainDetailAtlas.lunarCrater
                        7 -> TerrainDetailAtlas.lunarBasin
                        else -> TerrainDetailAtlas.desertDunes
                    }
                    val drawW = (prop.width * 1.14f).roundToInt().coerceIn(60, 118)
                    val drawH = (prop.height * 0.96f).roundToInt().coerceIn(52, 100)
                    drawImage(
                        image = img,
                        dstOffset = IntOffset((px - drawW * 0.5f).roundToInt(), (py - drawH * 0.5f).roundToInt()),
                        dstSize = IntSize(drawW, drawH),
                        filterQuality = activeFilterQuality(),
                    )
                }
                @Suppress("UNUSED_VARIABLE")
                val _unusedMaxOceanF = maxOceanF
            }
            else -> {
                // Far parallax sub-deck steel trusses (0.42x scroll speed)
                val subScroll = (worldScrollY * 0.42f) % 128f - 64f
                var subY = subScroll
                while (subY < WORLD_HEIGHT + 64f) {
                    drawRect(
                        color = Color(0xFF0F172A).copy(alpha = 0.48f),
                        topLeft = Offset(0f, subY),
                        size = Size(WORLD_WIDTH, 22f),
                    )
                    drawLine(
                        color = Color(0xFFE040FB).copy(alpha = 0.14f),
                        start = Offset(0f, subY + 11f),
                        end = Offset(WORLD_WIDTH, subY + 11f),
                        strokeWidth = 2f,
                    )
                    subY += 128f
                }

                // Armored Citadel Deck Plates & Rivets aligned to worldScrollY
                var gy = (worldScrollY % 64f) - 64f
                while (gy < WORLD_HEIGHT + 64f) {
                    drawLine(
                        color = Color(0xFFFB7185).copy(alpha = 0.18f),
                        start = Offset(0f, gy),
                        end = Offset(WORLD_WIDTH, gy),
                        strokeWidth = 1.6f,
                    )
                    for (rx in citadelRivetXs) {
                        drawCircle(color = Color(0xFF94A3B8).copy(alpha = 0.32f), radius = 1.6f, center = Offset(rx, gy + 12f))
                    }
                    gy += 64f
                }
                for (gx in gantryPylonXs) {
                    drawLine(
                        color = Color(0xFF00E5FF).copy(alpha = 0.24f),
                        start = Offset(gx + shakeX * 0.5f, 0f),
                        end = Offset(gx + shakeX * 0.5f, WORLD_HEIGHT),
                        strokeWidth = 2.4f,
                    )
                }

                // Dynamic On-and-Off Citadel Coolant River & Geothermal Abyssal Sea
                drawTravelWaterLayer(shakeX, shakeY)

                // Winding glowing molten magma vein cleanly breaking before coolant rivers & geothermal seas
                riverBankPath.reset()
                riverPath.reset()
                val stepY = 16f
                val magmaGridMod = ((worldScrollY % stepY) + stepY) % stepY
                var ry = magmaGridMod - 32f
                var anyMagma = false
                var inDrySpan = false
                while (ry <= WORLD_HEIGHT + 32f) {
                    val wy = waterWorldY(ry)
                    val z = ((wy % 4600f) + 4600f) % 4600f
                    val oceanF = waterOceanFactorAt(z)
                    val hw = waterHalfWidthAt(wy, z)
                    val waterCx = waterCenterAt(wy, oceanF)
                    val centerX = citadelMagmaCenterAt(wy)
                    val clearsWater = oceanF < 0.36f && (hw <= 3f || kotlin.math.abs(centerX - waterCx) > hw + 34f)
                    if (clearsWater) {
                        val mx = centerX + shakeX * 0.6f
                        val my = ry + shakeY * 0.6f
                        if (!inDrySpan) {
                            riverBankPath.moveTo(mx, my)
                            riverPath.moveTo(mx, my)
                            inDrySpan = true
                        } else {
                            riverBankPath.lineTo(mx, my)
                            riverPath.lineTo(mx, my)
                        }
                        anyMagma = true
                    } else {
                        inDrySpan = false
                    }
                    ry += stepY
                }
                if (anyMagma) {
                    drawPath(path = riverBankPath, color = Color(0xFFDC2626).copy(alpha = 0.58f), style = magmaOuterStroke)
                    drawPath(path = riverBankPath, color = Color(0xFFF97316).copy(alpha = 0.78f), style = magmaMidStroke)
                    drawPath(path = riverPath, color = Color(0xFFFDE047).copy(alpha = 0.88f), style = magmaCoreStroke)
                }

                var my = (worldScrollY % 60f) - 30f
                while (my < WORLD_HEIGHT + 30f) {
                    val mWy = waterWorldY(my)
                    val mz = ((mWy % 4600f) + 4600f) % 4600f
                    val mOceanF = waterOceanFactorAt(mz)
                    val mHw = waterHalfWidthAt(mWy, mz)
                    val mWaterCx = waterCenterAt(mWy, mOceanF)
                    val mx = citadelMagmaCenterAt(mWy)
                    if (mOceanF < 0.36f && (mHw <= 3f || kotlin.math.abs(mx - mWaterCx) > mHw + 34f)) {
                        val bubbleR = 3.5f + 2f * sin(animClock * 7f + my * 0.05f)
                        drawCircle(color = Color.White.copy(alpha = 0.72f), radius = bubbleR, center = Offset(mx + shakeX * 0.6f, my + shakeY * 0.6f))
                    }
                    my += 60f
                }

                // Steel Bastion Gantry Bridge (920f full offscreen cycle)
                val gantryY = (worldScrollY % 920f) - 110f
                if (gantryY in -55f..(WORLD_HEIGHT + 55f)) {
                    drawRect(
                        color = Color.Black.copy(alpha = 0.45f),
                        topLeft = Offset(24f + shakeX, gantryY - 6f + shakeY),
                        size = Size(WORLD_WIDTH - 48f, 28f),
                    )
                    drawRect(
                        color = Color(0xFF1E293B),
                        topLeft = Offset(24f + shakeX, gantryY - 13f + shakeY),
                        size = Size(WORLD_WIDTH - 48f, 26f),
                    )
                    var hx = 48f
                    while (hx < WORLD_WIDTH - 58f) {
                        drawRect(
                            color = Color(0xFFFACC15).copy(alpha = 0.65f),
                            topLeft = Offset(hx + shakeX, gantryY - 11f + shakeY),
                            size = Size(10f, 4f),
                        )
                        hx += 24f
                    }
                    drawRect(
                        color = Color(0xFFE040FB).copy(alpha = 0.55f),
                        topLeft = Offset(24f + shakeX, gantryY - 2f + shakeY),
                        size = Size(WORLD_WIDTH - 48f, 4f),
                    )
                    for (px in gantryPylonXs) {
                        drawCircle(color = Color(0xFF334155), radius = 10f, center = Offset(px + shakeX, gantryY + shakeY))
                        drawCircle(color = Color(0xFF00E5FF), radius = 4.5f, center = Offset(px + shakeX, gantryY + shakeY))
                    }
                }

                for (prop in groundProps) {
                    if (!prop.visible) continue
                    val py = prop.y + shakeY * 0.8f
                    if (py < -90f || py > WORLD_HEIGHT + 90f) continue
                    val px = prop.x + shakeX * 0.8f
                    val img = when (prop.kind) {
                        0, 4 -> TerrainDetailAtlas.citadelReactor
                        1 -> TerrainDetailAtlas.citadelVolcano
                        2 -> TerrainDetailAtlas.citadelSilo
                        3 -> TerrainDetailAtlas.citadelPylon
                        5, 6 -> TerrainDetailAtlas.lunarCrater
                        7 -> TerrainDetailAtlas.lunarBasin
                        else -> TerrainDetailAtlas.citadelPylon
                    }
                    val drawW = (prop.width * 1.12f).roundToInt().coerceIn(60, 112)
                    val drawH = (prop.height * 0.94f).roundToInt().coerceIn(54, 98)
                    drawImage(
                        image = img,
                        dstOffset = IntOffset((px - drawW * 0.5f).roundToInt(), (py - drawH * 0.5f).roundToInt()),
                        dstSize = IntSize(drawW, drawH),
                        filterQuality = activeFilterQuality(),
                    )
                    if (prop.kind == 1 || prop.kind == 3) {
                        val beamAng = animClock * 2.4f + py * 0.02f
                        drawLine(
                            color = if (prop.kind == 1) Color(0xFFFF2A55).copy(alpha = 0.28f) else Color(0xFF00E5FF).copy(alpha = 0.26f),
                            start = Offset(px, py),
                            end = Offset(px + cos(beamAng) * 34f, py + sin(beamAng) * 34f),
                            strokeWidth = 4.5f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }

        // Per-location signature environmental landmarks & background structures (15 unique camp locations)
        drawLocationSignatureOverlay(shakeX, shakeY)
    }

    private fun DrawScope.drawLocationSignatureOverlay(shakeX: Float, shakeY: Float) {
        val sx = shakeX * 0.72f
        val sy = shakeY * 0.72f
        when (stageTheme) {
            StageTheme.FOREST_COAST -> {
                // Sun-bleached coastal reef shelves & white tidal surf arcs on flanks
                val step = 180f
                var y = ((worldScrollY * 0.85f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    val wave = sin((worldScrollY - y) * 0.01f) * 14f
                    drawOval(
                        color = Color(0xFF06B6D4).copy(alpha = 0.14f),
                        topLeft = Offset(WORLD_WIDTH - 78f + wave + sx, y + sy),
                        size = Size(104f, 68f),
                    )
                    drawOval(
                        color = Color(0xFFE0F2FE).copy(alpha = 0.18f),
                        topLeft = Offset(WORLD_WIDTH - 68f + wave + sx, y + 10f + sy),
                        size = Size(82f, 44f),
                        style = stroke20,
                    )
                    y += step
                }
            }
            StageTheme.JADE_DELTA -> {
                // Braided jade silt channels & giant floating mangrove lily clusters
                val step = 140f
                var y = ((worldScrollY * 0.90f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    val sway = sin((worldScrollY * 0.008f) + y * 0.02f) * 18f
                    drawLine(
                        color = Color(0xFF14B8A6).copy(alpha = 0.22f),
                        start = Offset(44f + sway + sx, y + sy),
                        end = Offset(112f - sway * 0.5f + sx, y + 92f + sy),
                        strokeWidth = 10f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = Color(0xFF34D399).copy(alpha = 0.26f),
                        radius = 7f,
                        center = Offset(58f + sway + sx, y + 28f + sy),
                    )
                    drawCircle(
                        color = Color(0xFF6EE7B7).copy(alpha = 0.22f),
                        radius = 5f,
                        center = Offset(70f + sway + sx, y + 36f + sy),
                    )
                    y += step
                }
            }
            StageTheme.TIMBER_VALLEY -> {
                // Stepped pine highland contour terraces & warm sunlit ridge ledges
                val step = 128f
                var y = ((worldScrollY * 0.72f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    drawRoundRect(
                        color = Color(0xFF14532D).copy(alpha = 0.18f),
                        topLeft = Offset(-16f + sx, y + sy),
                        size = Size(92f, 54f),
                        cornerRadius = CornerRadius(24f, 24f),
                    )
                    drawRoundRect(
                        color = Color(0xFF84CC16).copy(alpha = 0.14f),
                        topLeft = Offset(WORLD_WIDTH - 80f + sx, y + 52f + sy),
                        size = Size(96f, 48f),
                        cornerRadius = CornerRadius(22f, 22f),
                        style = stroke20,
                    )
                    y += step
                }
            }
            StageTheme.MISTY_CANOPY -> {
                // Low-altitude translucent rainforest valley fog ribbons drifting diagonally
                val step = 156f
                var y = ((worldScrollY * 0.62f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    val drift = sin(animClock * 0.55f + y * 0.012f) * 32f
                    drawOval(
                        color = Color(0xFFE2E8F0).copy(alpha = 0.13f),
                        topLeft = Offset(-36f + drift + sx, y + sy),
                        size = Size(240f, 64f),
                    )
                    drawOval(
                        color = Color(0xFFA7F3D0).copy(alpha = 0.10f),
                        topLeft = Offset(140f - drift + sx, y + 72f + sy),
                        size = Size(250f, 58f),
                    )
                    y += step
                }
            }
            StageTheme.EMERALD_LAGOON -> {
                // Bright turquoise coral ring atolls & overwater pier causeways
                val step = 220f
                var y = ((worldScrollY * 0.88f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    drawCircle(
                        color = Color(0xFF22D3EE).copy(alpha = 0.22f),
                        radius = 44f,
                        center = Offset(76f + sx, y + 60f + sy),
                        style = stroke80,
                    )
                    drawCircle(
                        color = Color(0xFFFEF3C7).copy(alpha = 0.24f),
                        radius = 34f,
                        center = Offset(76f + sx, y + 60f + sy),
                        style = stroke20,
                    )
                    drawLine(
                        color = Color(0xFFE2E8F0).copy(alpha = 0.28f),
                        start = Offset(WORLD_WIDTH - 96f + sx, y + 140f + sy),
                        end = Offset(WORLD_WIDTH + sx, y + 140f + sy),
                        strokeWidth = 6f,
                    )
                    y += step
                }
            }
            StageTheme.SAHARA_DUNES -> {
                // Wind-carved crescent golden dune slip-faces
                val step = 148f
                var y = ((worldScrollY * 0.82f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    drawLine(
                        color = Color(0xFFFEF08A).copy(alpha = 0.18f),
                        start = Offset(12f + sx, y + sy),
                        end = Offset(148f + sx, y + 42f + sy),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color(0xFF7C2D12).copy(alpha = 0.16f),
                        start = Offset(12f + sx, y + 6f + sy),
                        end = Offset(148f + sx, y + 48f + sy),
                        strokeWidth = 7f,
                        cap = StrokeCap.Round,
                    )
                    y += step
                }
            }
            StageTheme.RED_ROCK_MESA -> {
                // Layered terracotta sandstone cliff strata & stepped butte shadows
                val step = 172f
                var y = ((worldScrollY * 0.80f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    drawRoundRect(
                        color = Color(0xFF450A0A).copy(alpha = 0.24f),
                        topLeft = Offset(WORLD_WIDTH - 92f + sx, y + 14f + sy),
                        size = Size(106f, 82f),
                        cornerRadius = CornerRadius(12f, 12f),
                    )
                    drawRoundRect(
                        color = Color(0xFFEA580C).copy(alpha = 0.22f),
                        topLeft = Offset(WORLD_WIDTH - 86f + sx, y + 6f + sy),
                        size = Size(92f, 70f),
                        cornerRadius = CornerRadius(10f, 10f),
                    )
                    drawRoundRect(
                        color = Color(0xFFFED7AA).copy(alpha = 0.18f),
                        topLeft = Offset(WORLD_WIDTH - 76f + sx, y + 16f + sy),
                        size = Size(70f, 48f),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = stroke18,
                    )
                    y += step
                }
            }
            StageTheme.MIRAGE_OASIS -> {
                // Shimmering desert spring pools & lush palm-fed irrigation canals
                val step = 200f
                var y = ((worldScrollY * 0.86f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    drawOval(
                        color = Color(0xFF16A34A).copy(alpha = 0.22f),
                        topLeft = Offset(26f + sx, y + 32f + sy),
                        size = Size(86f, 52f),
                    )
                    drawOval(
                        color = Color(0xFF2DD4BF).copy(alpha = 0.28f),
                        topLeft = Offset(40f + sx, y + 42f + sy),
                        size = Size(58f, 32f),
                    )
                    drawLine(
                        color = Color(0xFF5EEAD4).copy(alpha = 0.24f),
                        start = Offset(98f + sx, y + 58f + sy),
                        end = Offset(172f + sx, y + 58f + sy),
                        strokeWidth = 3.5f,
                    )
                    y += step
                }
            }
            StageTheme.SCORCHED_CANYON -> {
                // Parallel steel ore-refinery pipeline corridors & glowing slag vents
                val pipeX1 = 36f + sx
                val pipeX2 = 48f + sx
                drawLine(color = Color(0xFF78716C).copy(alpha = 0.34f), start = Offset(pipeX1, 0f), end = Offset(pipeX1, WORLD_HEIGHT), strokeWidth = 5f)
                drawLine(color = Color(0xFFA8A29E).copy(alpha = 0.28f), start = Offset(pipeX2, 0f), end = Offset(pipeX2, WORLD_HEIGHT), strokeWidth = 4f)
                val step = 112f
                var y = ((worldScrollY * 0.96f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    drawRect(
                        color = Color(0xFF292524).copy(alpha = 0.45f),
                        topLeft = Offset(pipeX1 - 6f, y + sy),
                        size = Size(24f, 8f),
                    )
                    drawCircle(
                        color = Color(0xFFF59E0B).copy(alpha = 0.32f),
                        radius = 6f,
                        center = Offset(WORLD_WIDTH - 42f + sx, y + 40f + sy),
                    )
                    y += step
                }
            }
            StageTheme.SOLAR_FORTRESS -> {
                // Gleaming geometric heliostat solar-mirror collector panels & gold power buses
                val step = 136f
                var y = ((worldScrollY * 0.92f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    for (side in 0..1) {
                        val px = if (side == 0) 20f + sx else WORLD_WIDTH - 68f + sx
                        drawRect(
                            color = Color(0xFF0284C7).copy(alpha = 0.26f),
                            topLeft = Offset(px, y + sy),
                            size = Size(48f, 30f),
                        )
                        drawRect(
                            color = Color(0xFFFEF08A).copy(alpha = 0.36f),
                            topLeft = Offset(px, y + sy),
                            size = Size(48f, 30f),
                            style = stroke16,
                        )
                        drawLine(
                            color = Color(0xFFFFFFFF).copy(alpha = 0.26f),
                            start = Offset(px + 24f, y + sy),
                            end = Offset(px + 24f, y + 30f + sy),
                            strokeWidth = 1.4f,
                        )
                    }
                    y += step
                }
            }
            StageTheme.OUTER_CALDERA -> {
                // Cooling basalt fractures glowing with violet-indigo rift energy
                val step = 152f
                var y = ((worldScrollY * 0.86f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    drawLine(
                        color = Color(0xFFA78BFA).copy(alpha = 0.26f),
                        start = Offset(18f + sx, y + sy),
                        end = Offset(82f + sx, y + 44f + sy),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color(0xFF38BDF8).copy(alpha = 0.20f),
                        start = Offset(82f + sx, y + 44f + sy),
                        end = Offset(54f + sx, y + 96f + sy),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round,
                    )
                    y += step
                }
            }
            StageTheme.OBSIDIAN_SPIRE -> {
                // Angled basalt pylon silhouettes & pulsing magenta conduit tethers
                val step = 168f
                var y = ((worldScrollY * 0.90f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    val pulse = 0.20f + 0.10f * sin(animClock * 3.0f + y * 0.02f)
                    drawLine(
                        color = Color(0xFFE879F9).copy(alpha = pulse),
                        start = Offset(28f + sx, y + sy),
                        end = Offset(WORLD_WIDTH - 28f + sx, y + 36f + sy),
                        strokeWidth = 2.0f,
                    )
                    drawCircle(
                        color = Color(0xFFF0ABFC).copy(alpha = pulse + 0.12f),
                        radius = 5.5f,
                        center = Offset(28f + sx, y + sy),
                    )
                    drawCircle(
                        color = Color(0xFFF0ABFC).copy(alpha = pulse + 0.12f),
                        radius = 5.5f,
                        center = Offset(WORLD_WIDTH - 28f + sx, y + 36f + sy),
                    )
                    y += step
                }
            }
            StageTheme.PLASMA_FOUNDRY -> {
                // Scarlet plasma manifold tracks & hazard caution stripes
                val step = 120f
                var y = ((worldScrollY * 0.96f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    drawRect(
                        color = Color(0xFFF43F5E).copy(alpha = 0.18f),
                        topLeft = Offset(14f + sx, y + sy),
                        size = Size(12f, 52f),
                    )
                    drawRect(
                        color = Color(0xFFF43F5E).copy(alpha = 0.18f),
                        topLeft = Offset(WORLD_WIDTH - 26f + sx, y + sy),
                        size = Size(12f, 52f),
                    )
                    drawLine(
                        color = Color(0xFFFDA4AF).copy(alpha = 0.26f),
                        start = Offset(20f + sx, y + 6f + sy),
                        end = Offset(20f + sx, y + 46f + sy),
                        strokeWidth = 2f,
                    )
                    drawLine(
                        color = Color(0xFFFDA4AF).copy(alpha = 0.26f),
                        start = Offset(WORLD_WIDTH - 20f + sx, y + 6f + sy),
                        end = Offset(WORLD_WIDTH - 20f + sx, y + 46f + sy),
                        strokeWidth = 2f,
                    )
                    y += step
                }
            }
            StageTheme.MAGMA_BRIDGE -> {
                // Heavy steel blast-bridge spans & glowing molten lava grates
                val step = 192f
                var y = ((worldScrollY * 0.94f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    drawRect(
                        color = Color(0xFF1C1917).copy(alpha = 0.42f),
                        topLeft = Offset(0f, y + sy),
                        size = Size(WORLD_WIDTH, 28f),
                    )
                    drawLine(
                        color = Color(0xFFFF6D00).copy(alpha = 0.44f),
                        start = Offset(0f, y + 2f + sy),
                        end = Offset(WORLD_WIDTH, y + 2f + sy),
                        strokeWidth = 2.4f,
                    )
                    drawLine(
                        color = Color(0xFFFFEA00).copy(alpha = 0.32f),
                        start = Offset(0f, y + 26f + sy),
                        end = Offset(WORLD_WIDTH, y + 26f + sy),
                        strokeWidth = 1.8f,
                    )
                    y += step
                }
            }
            StageTheme.OMEGA_CORE -> {
                // Concentric glowing orbital reactor core rings & precision star-grid nodes
                val step = 240f
                var y = ((worldScrollY * 0.78f) % step) - step
                while (y < WORLD_HEIGHT + step) {
                    val cx = WORLD_WIDTH * 0.5f + sx
                    val cy = y + 90f + sy
                    drawCircle(
                        color = Color(0xFF38BDF8).copy(alpha = 0.18f),
                        radius = 78f,
                        center = Offset(cx, cy),
                        style = stroke20,
                    )
                    drawCircle(
                        color = Color(0xFFF43F5E).copy(alpha = 0.16f),
                        radius = 48f,
                        center = Offset(cx, cy),
                        style = stroke16,
                    )
                    val orbitAng = animClock * 0.9f
                    drawCircle(
                        color = Color(0xFF7DD3FC).copy(alpha = 0.40f),
                        radius = 4f,
                        center = Offset(cx + cos(orbitAng) * 78f, cy + sin(orbitAng) * 78f),
                    )
                    drawCircle(
                        color = Color(0xFFFB7185).copy(alpha = 0.40f),
                        radius = 4f,
                        center = Offset(cx - cos(orbitAng) * 78f, cy - sin(orbitAng) * 78f),
                    )
                    y += step
                }
            }
        }
    }

    private fun DrawScope.drawAircraftSilhouetteShadow(
        image: androidx.compose.ui.graphics.ImageBitmap,
        centerX: Float,
        centerY: Float,
        drawWidth: Float,
        drawHeight: Float,
        offsetX: Float,
        offsetY: Float,
        withPenumbra: Boolean,
        umbraFilter: ColorFilter = aircraftShadowFilter,
    ) {
        val sx = centerX + offsetX
        val sy = centerY + offsetY
        if (withPenumbra) {
            val pw = drawWidth * 1.07f
            val ph = drawHeight * 1.07f
            drawImage(
                image = image,
                dstOffset = IntOffset(
                    (sx - pw * 0.5f + 2f).roundToInt(),
                    (sy - ph * 0.5f + 3f).roundToInt(),
                ),
                dstSize = IntSize(pw.roundToInt(), ph.roundToInt()),
                colorFilter = aircraftPenumbraFilter,
                filterQuality = activeFilterQuality(),
            )
        }
        drawImage(
            image = image,
            dstOffset = IntOffset(
                (sx - drawWidth * 0.5f).roundToInt(),
                (sy - drawHeight * 0.5f).roundToInt(),
            ),
            dstSize = IntSize(drawWidth.roundToInt(), drawHeight.roundToInt()),
            colorFilter = umbraFilter,
            filterQuality = activeFilterQuality(),
        )
    }

    private fun DrawScope.drawGroundEnemies(shakeX: Float, shakeY: Float) {
        for (ge in groundEnemies) {
            if (!ge.visible || ge.y < -30f || ge.y > WORLD_HEIGHT + 30f) continue
            val gx = ge.x + shakeX
            val gy = ge.y + shakeY
            val aimAng = atan2(player.y - ge.y, player.x - ge.x)
            val perpX = -sin(aimAng) * 2.2f
            val perpY = cos(aimAng) * 2.2f

            when (ge.kind) {
                0 -> {
                    // Armored Heavy AA Tank with reactive skirt, tread cleats & twin cannons
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.38f),
                        topLeft = Offset(gx - 14f, gy - 11f),
                        size = Size(28f, 24f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                    drawRect(color = Color(0xFF1E293B), topLeft = Offset(gx - 13f, gy - 12f), size = Size(6f, 24f))
                    drawRect(color = Color(0xFF1E293B), topLeft = Offset(gx + 7f, gy - 12f), size = Size(6f, 24f))
                    drawRect(color = Color(0xFF64748B), topLeft = Offset(gx - 12f, gy - 9f), size = Size(4f, 3f))
                    drawRect(color = Color(0xFF64748B), topLeft = Offset(gx - 12f, gy + 5f), size = Size(4f, 3f))
                    drawRect(color = Color(0xFF64748B), topLeft = Offset(gx + 8f, gy - 9f), size = Size(4f, 3f))
                    drawRect(color = Color(0xFF64748B), topLeft = Offset(gx + 8f, gy + 5f), size = Size(4f, 3f))
                    drawRoundRect(
                        color = Color(0xFF4D7C0F),
                        topLeft = Offset(gx - 9f, gy - 10f),
                        size = Size(18f, 20f),
                        cornerRadius = CornerRadius(3f, 3f),
                    )
                    drawRect(color = Color(0xFF84CC16).copy(alpha = 0.55f), topLeft = Offset(gx - 7f, gy - 7f), size = Size(14f, 4f))
                    drawCircle(color = Color(0xFF365314), radius = 6.8f, center = Offset(gx, gy))
                    drawCircle(color = Color(0xFFA3E635), radius = 2.2f, center = Offset(gx - 1f, gy - 1f))
                    drawLine(
                        color = Color(0xFFE2E8F0),
                        start = Offset(gx + perpX, gy + perpY),
                        end = Offset(gx + perpX + cos(aimAng) * 16f, gy + perpY + sin(aimAng) * 16f),
                        strokeWidth = 2.3f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color(0xFFE2E8F0),
                        start = Offset(gx - perpX, gy - perpY),
                        end = Offset(gx - perpX + cos(aimAng) * 16f, gy - perpY + sin(aimAng) * 16f),
                        strokeWidth = 2.3f,
                        cap = StrokeCap.Round,
                    )
                }
                1 -> {
                    // Reinforced Concrete Pillbox Bunker with sandbag rim & red rangefinder slit
                    drawCircle(color = Color(0xFF1E293B).copy(alpha = 0.55f), radius = 17.5f, center = Offset(gx + 3f, gy + 3f))
                    drawCircle(color = Color(0xFF92400E).copy(alpha = 0.72f), radius = 16.5f, center = Offset(gx, gy))
                    drawCircle(color = Color(0xFF475569), radius = 15f, center = Offset(gx, gy))
                    drawCircle(color = Color(0xFF64748B), radius = 12f, center = Offset(gx, gy))
                    drawCircle(color = Color(0xFF94A3B8), radius = 8.2f, center = Offset(gx, gy))
                    drawCircle(color = Color(0xFFFF1744), radius = 3.8f, center = Offset(gx, gy))
                    drawCircle(color = Color(0xFFFFEA00), radius = 1.6f, center = Offset(gx, gy))
                    drawLine(
                        color = Color(0xFF0F172A),
                        start = Offset(gx, gy),
                        end = Offset(gx + cos(aimAng) * 15.5f, gy + sin(aimAng) * 15.5f),
                        strokeWidth = 3.6f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color(0xFFCBD5E1),
                        start = Offset(gx + cos(aimAng) * 12f, gy + sin(aimAng) * 12f),
                        end = Offset(gx + cos(aimAng) * 16f, gy + sin(aimAng) * 16f),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round,
                    )
                }
                2 -> {
                    // Mobile SAM / Radar Half-Track with dual warhead rails & rotating radar sweep
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.35f),
                        topLeft = Offset(gx - 11f, gy - 11f),
                        size = Size(24f, 26f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                    drawRoundRect(
                        color = Color(0xFF334155),
                        topLeft = Offset(gx - 12f, gy - 13f),
                        size = Size(24f, 26f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                    drawRect(color = Color(0xFFD97706), topLeft = Offset(gx - 8f, gy - 8f), size = Size(16f, 16f))
                    drawRect(color = Color(0xFFE2E8F0), topLeft = Offset(gx - 6f, gy - 12f), size = Size(3.2f, 9f))
                    drawRect(color = Color(0xFFE2E8F0), topLeft = Offset(gx + 3f, gy - 12f), size = Size(3.2f, 9f))
                    drawCircle(color = Color(0xFFFF1744), radius = 1.9f, center = Offset(gx - 4.5f, gy - 12f))
                    drawCircle(color = Color(0xFFFF1744), radius = 1.9f, center = Offset(gx + 4.5f, gy - 12f))
                    val sweep = animClock * 4.8f
                    drawCircle(color = Color(0xFF00E5FF).copy(alpha = 0.16f), radius = 11f, center = Offset(gx, gy))
                    drawLine(
                        color = Color(0xFF00E5FF),
                        start = Offset(gx - cos(sweep) * 9.5f, gy - sin(sweep) * 9.5f),
                        end = Offset(gx + cos(sweep) * 9.5f, gy + sin(sweep) * 9.5f),
                        strokeWidth = 2.6f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(color = Color(0xFFFFEA00), radius = 2.5f, center = Offset(gx, gy))
                }
                else -> {
                    // Ground Infantry Rocket Squad with tactical helmets & RPG launchers (zero-alloc)
                    for (off in infantryOffsets) {
                        val sx = gx + off.x
                        val sy = gy + off.y
                        drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = 5f, center = Offset(sx + 2f, sy + 2f))
                        drawCircle(color = Color(0xFF15803D), radius = 4.6f, center = Offset(sx, sy))
                        drawCircle(color = Color(0xFF4ADE80), radius = 2.4f, center = Offset(sx - 0.8f, sy - 0.8f))
                        drawCircle(color = Color(0xFFFF1744), radius = 1.8f, center = Offset(sx, sy - 1f))
                        drawLine(
                            color = Color(0xFFE2E8F0),
                            start = Offset(sx, sy),
                            end = Offset(sx + cos(aimAng) * 8.5f, sy + sin(aimAng) * 8.5f),
                            strokeWidth = 2.1f,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

            // Mini HP bar when damaged
            if (ge.hp < ge.maxHp) {
                val frac = (ge.hp.toFloat() / ge.maxHp.toFloat()).coerceIn(0f, 1f)
                drawRect(
                    color = enemyHpTrackColor,
                    topLeft = Offset(gx - 12f, gy - 20f),
                    size = Size(24f, 3.5f),
                )
                drawRect(
                    color = enemyHpBarColor,
                    topLeft = Offset(gx - 12f, gy - 20f),
                    size = Size(24f * frac, 3.5f),
                )
            }
        }
    }

    private fun DrawScope.drawPlayerJet(shakeX: Float, shakeY: Float) {
        if (player.invulnTimer > 0f && ((animClock * 18f).toInt() % 2 == 0)) {
            drawCircle(
                color = Color(0xFF00E5FF),
                radius = 4.5f,
                center = Offset(player.x + shakeX, player.y + shakeY),
            )
            return
        }

        // Active Switch-Grade Hexagonal Energy Shield Barrier Aura
        if (player.shield > 0) {
            val shieldRatio = (player.shield.toFloat() / jetType.maxShield.toFloat()).coerceIn(0.2f, 1f)
            val shieldColor = if (player.shield == 1) Color(0xFFFFB300) else Color(0xFF00E5FF)
            val shimmer = 0.22f + 0.12f * sin(animClock * 9f)
            val px = player.x + shakeX
            val py = player.y + shakeY
            drawCircle(
                color = shieldColor.copy(alpha = shimmer * shieldRatio),
                radius = 27.5f,
                center = Offset(px, py),
            )
            // Rotating hexagonal lattice shield perimeter
            shieldHexPath.reset()
            val rot = animClock * 1.4f
            for (v in 0 until 6) {
                val ang = rot + v * (PI.toFloat() / 3f)
                val hx = px + cos(ang) * 26.5f
                val hy = py + sin(ang) * 26.5f
                if (v == 0) shieldHexPath.moveTo(hx, hy) else shieldHexPath.lineTo(hx, hy)
            }
            shieldHexPath.close()
            drawPath(
                path = shieldHexPath,
                color = shieldColor.copy(alpha = 0.36f * shieldRatio + 0.12f),
                style = stroke16,
            )
            drawCircle(
                color = shieldColor.copy(alpha = 0.68f * shieldRatio + 0.18f),
                radius = 25.5f,
                center = Offset(px, py),
                style = stroke18,
            )
            drawArc(
                color = Color.White.copy(alpha = 0.72f * shieldRatio),
                startAngle = -145f + (animClock * 40f) % 360f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(px - 25.5f, py - 25.5f),
                size = Size(51f, 51f),
                style = stroke20,
            )
        }

        // Subtle energy charge halo when signature special move is ready
        if (specialMoveCooldown <= 0f) {
            val readyPulse = 0.35f + 0.25f * sin(animClock * 6f)
            drawCircle(
                color = jetType.accentColor.copy(alpha = readyPulse * 0.34f),
                radius = 30f,
                center = Offset(player.x + shakeX, player.y + shakeY),
                style = stroke16,
            )
        }

        // Wingman Option Pods unlocked at Power Level >= 3 (Switch HD glowing drones)
        if (player.powerLevel >= 3) {
            val podBob = sin(animClock * 8f) * 3f
            for (wingOff in wingmanOffsets) {
                val podX = player.x + wingOff * 0.68f + shakeX
                val podY = player.y + 8f + podBob + shakeY
                drawCircle(color = jetType.accentColor.copy(alpha = 0.36f), radius = 10.5f, center = Offset(podX, podY))
                drawCircle(color = Color(0xFF1E293B), radius = 6.2f, center = Offset(podX, podY))
                drawCircle(color = jetType.bulletColor, radius = 3.6f, center = Offset(podX, podY))
                drawCircle(color = Color.White, radius = 1.6f, center = Offset(podX, podY - 1f))
            }
        }

        // Fighter-styled wingtip condensation contrails
        val trailStyle = jetType.combatStyle.trailStyle
        val trailAlpha = if (player.bankTilt != 0) 0.72f else 0.38f
        val trailLen = 30f + sin(animClock * 24f) * 5f
        val bankSway = player.bankTilt * -4.5f
        val (trailPrimary, trailSecondary, trailWidth) = when (trailStyle) {
            TrailStyle.SAKURA_PETAL -> Triple(Color(0xFFF472B6), Color(0xFFFCE7F3), 2.3f)
            TrailStyle.PRISM_RAINBOW -> Triple(Color(0xFF38BDF8), Color(0xFFE879F9), 2.5f)
            TrailStyle.TWIN_BOOM_SMOKE -> Triple(Color(0xFFCBD5E1), Color(0xFFFFB300), 2.8f)
            TrailStyle.SOLAR_FLARE -> Triple(Color(0xFFFDE047), Color(0xFFFF5722), 2.6f)
            TrailStyle.PHANTOM_SPARK -> Triple(Color(0xFFC084FC), Color(0xFF22D3EE), 2.2f)
            TrailStyle.DELTA_ION -> Triple(Color(0xFF00E5FF), Color.White, 2.0f)
            TrailStyle.TWIN_RIBBON -> Triple(Color.White, jetType.accentColor, 2.2f)
        }
        for (side in -1..1 step 2) {
            val startX = player.x + side * 19f + shakeX
            val startY = player.y + 10f + shakeY
            val midX = player.x + side * 20.5f + bankSway * 0.5f + shakeX
            val midY = startY + trailLen * 0.45f
            val endX = player.x + side * 22f + bankSway + shakeX
            val endY = startY + trailLen
            drawLine(
                color = trailPrimary.copy(alpha = trailAlpha * 0.85f),
                start = Offset(startX, startY),
                end = Offset(midX, midY),
                strokeWidth = trailWidth,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = trailSecondary.copy(alpha = trailAlpha * 0.52f),
                start = Offset(midX, midY),
                end = Offset(endX, endY),
                strokeWidth = trailWidth * 0.65f,
                cap = StrokeCap.Round,
            )
            if (trailStyle == TrailStyle.SAKURA_PETAL || trailStyle == TrailStyle.PHANTOM_SPARK) {
                val sparkBob = ((animClock * 20f + side * 3f) % 10f)
                drawCircle(
                    color = trailPrimary.copy(alpha = 0.72f),
                    radius = 1.9f,
                    center = Offset(endX - side * 1.5f, endY + sparkBob * 0.4f),
                )
            }
        }

        // Multi-stage animated twin afterburner flames + volumetric halo + Mach shock diamonds
        val flameLen = 16.5f + sin(animClock * 44f) * 5.8f
        val leftNozzleX = player.x - 7.2f + shakeX
        val rightNozzleX = player.x + 7.2f + shakeX
        val nozzleY = player.y + 18f + shakeY
        if (graphicsSettings.glowEffects) {
            drawOval(
                color = playerPlumeHaloColor,
                topLeft = Offset(leftNozzleX - 7.2f, nozzleY - 2f),
                size = Size(14.4f, flameLen * 1.52f),
            )
            drawOval(
                color = playerPlumeHaloColor,
                topLeft = Offset(rightNozzleX - 7.2f, nozzleY - 2f),
                size = Size(14.4f, flameLen * 1.52f),
            )
        }
        drawOval(
            color = playerPlumeMidColor,
            topLeft = Offset(leftNozzleX - 3.3f, nozzleY + 0.5f),
            size = Size(6.6f, flameLen),
        )
        drawOval(
            color = playerPlumeMidColor,
            topLeft = Offset(rightNozzleX - 3.3f, nozzleY + 0.5f),
            size = Size(6.6f, flameLen),
        )
        drawOval(
            color = playerPlumeCoreColor,
            topLeft = Offset(leftNozzleX - 1.7f, nozzleY + 0.5f),
            size = Size(3.4f, flameLen * 0.68f),
        )
        drawOval(
            color = playerPlumeCoreColor,
            topLeft = Offset(rightNozzleX - 1.7f, nozzleY + 0.5f),
            size = Size(3.4f, flameLen * 0.68f),
        )
        val diamondPulse = 0.5f * sin(animClock * 52f)
        drawCircle(color = playerShockDiamondColor, radius = 2.0f, center = Offset(leftNozzleX, nozzleY + 5f + diamondPulse))
        drawCircle(color = playerShockDiamondColor, radius = 2.0f, center = Offset(rightNozzleX, nozzleY + 5f + diamondPulse))
        drawCircle(color = Color.White.copy(alpha = 0.72f), radius = 1.3f, center = Offset(leftNozzleX, nozzleY + 10.5f - diamondPulse))
        drawCircle(color = Color.White.copy(alpha = 0.72f), radius = 1.3f, center = Offset(rightNozzleX, nozzleY + 10.5f - diamondPulse))

        val sprite = SpriteAtlas.getPlayerSprite(jetType, player.bankTilt)
        val drawSize = 54f
        drawImage(
            image = sprite.hdNormal,
            dstOffset = IntOffset(
                (player.x - drawSize * 0.5f + shakeX).roundToInt(),
                (player.y - drawSize * 0.5f + shakeY).roundToInt(),
            ),
            dstSize = IntSize(drawSize.roundToInt(), drawSize.roundToInt()),
            filterQuality = activeFilterQuality(),
        )

        // Cockpit glass specular glint, port/starboard wingtip nav strobes, & Lv4 Overclock arc
        drawLine(
            color = cockpitSpecularColor,
            start = Offset(player.x - 1.5f + shakeX, player.y - 12f + shakeY),
            end = Offset(player.x + 1.5f + shakeX, player.y - 5f + shakeY),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round,
        )
        val strobeOn = ((animClock * 5.5f).toInt() % 3) == 0
        drawCircle(
            color = navPortColor.copy(alpha = if (strobeOn) 0.95f else 0.45f),
            radius = if (strobeOn) 2.5f else 1.7f,
            center = Offset(player.x - 19f + shakeX, player.y + 8f + shakeY),
        )
        drawCircle(
            color = navStarboardColor.copy(alpha = if (strobeOn) 0.95f else 0.45f),
            radius = if (strobeOn) 2.5f else 1.7f,
            center = Offset(player.x + 19f + shakeX, player.y + 8f + shakeY),
        )
        if (strobeOn && graphicsSettings.glowEffects) {
            drawCircle(
                color = navStrobeWhite.copy(alpha = 0.72f),
                radius = 1.6f,
                center = Offset(player.x + shakeX, player.y + 19f + shakeY),
            )
        }
        if (player.powerLevel >= 4 && graphicsSettings.glowEffects) {
            val ocPulse = 0.25f + 0.18f * sin(animClock * 14f)
            drawCircle(
                color = jetType.bulletColor.copy(alpha = ocPulse),
                radius = 29f,
                center = Offset(player.x + shakeX, player.y + shakeY),
                style = stroke16,
            )
        }

        // Nose + twin wing cannon lens-flare starburst muzzle flashes
        if (player.muzzleFlashTimer > 0f && graphicsSettings.glowEffects) {
            val mx = player.x + shakeX
            val my = player.y - 23f + shakeY
            drawCircle(
                color = jetType.bulletColor.copy(alpha = 0.34f),
                radius = 12.5f,
                center = Offset(mx, my),
            )
            drawCircle(
                color = muzzleBurstHaloColor,
                radius = 7.6f,
                center = Offset(mx, my),
            )
            drawLine(
                color = Color.White.copy(alpha = 0.92f),
                start = Offset(mx - 12f, my),
                end = Offset(mx + 12f, my),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.96f),
                radius = 4.6f,
                center = Offset(mx, my),
            )
            drawCircle(
                color = jetType.bulletColor.copy(alpha = 0.82f),
                radius = 4.4f,
                center = Offset(player.x - 11f + shakeX, player.y - 12f + shakeY),
            )
            drawCircle(
                color = jetType.bulletColor.copy(alpha = 0.82f),
                radius = 4.4f,
                center = Offset(player.x + 11f + shakeX, player.y - 12f + shakeY),
            )
        }

        // Visible 21f Graze perimeter ring (shown when bullets approach, in Focus mode, or in Training)
        var bulletNear = false
        val nearThresholdSq = 62f * 62f
        val pDrawX = player.x
        val pDrawY = player.y
        for (bi in 0 until enemyBullets.size) {
            val eb = enemyBullets[bi]
            val bdx = eb.x - pDrawX
            val bdy = eb.y - pDrawY
            if (bdx * bdx + bdy * bdy < nearThresholdSq) {
                bulletNear = true
                break
            }
        }
        if (bulletNear || isPrecisionModeHeld || gameMode == GameMode.TRAINING) {
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = if (bulletNear) 0.48f else 0.26f),
                radius = 21f,
                center = Offset(player.x + shakeX, player.y + shakeY),
                style = stroke16,
            )
        }

        // Accurate small 3.6f cockpit hitbox core with crisp dark rim & glowing white center
        drawCircle(
            color = Color(0xFF040812).copy(alpha = 0.88f),
            radius = 5.2f,
            center = Offset(player.x + shakeX, player.y + shakeY),
        )
        drawCircle(
            color = Color(0xFF00E5FF).copy(alpha = 0.90f),
            radius = 3.8f,
            center = Offset(player.x + shakeX, player.y + shakeY),
        )
        drawCircle(
            color = Color.White,
            radius = 2.0f,
            center = Offset(player.x + shakeX, player.y + shakeY),
        )
    }

    private fun DrawScope.drawEnemySprite(
        e: EnemyEntity,
        animFrame: Int,
        shakeX: Float,
        shakeY: Float,
    ) {
        val ex = e.x + shakeX
        val ey = e.y + shakeY
        val w = e.kind.spriteWidth
        val h = e.kind.spriteHeight

        if (e.rarity == BossRarity.SECRET) {
            val hexR = maxOf(w, h) * 0.56f + 2.5f * sin(animClock * 9f + e.id)
            secretHexPath.reset()
            val rot = animClock * 2.2f + e.id
            for (v in 0 until 6) {
                val ang = rot + v * (PI.toFloat() / 3f)
                val hx = ex + cos(ang) * hexR
                val hy = ey + sin(ang) * hexR
                if (v == 0) secretHexPath.moveTo(hx, hy) else secretHexPath.lineTo(hx, hy)
            }
            secretHexPath.close()
            drawPath(path = secretHexPath, color = secretBossAuraColor, style = stroke20)
            if (graphicsSettings.glowEffects) {
                drawCircle(color = secretBossAuraColor.copy(alpha = 0.24f), radius = hexR * 0.72f, center = Offset(ex, ey))
            }
        } else if (e.rarity == BossRarity.RARE) {
            val rareR = maxOf(w, h) * 0.52f + 2.2f * sin(animClock * 10f + e.id)
            drawCircle(color = rareBossAuraColor, radius = rareR, center = Offset(ex, ey), style = stroke20)
            if (graphicsSettings.glowEffects) {
                drawCircle(color = Color(0xFFFFD600).copy(alpha = 0.20f), radius = rareR * 0.68f, center = Offset(ex, ey))
            }
        }

        val visual = EnemyVisualCatalog.specFor(e.kind)
        // Pre-sprite layer: animated exhaust thruster plumes (pointing upward behind downward-diving jets) & naval wakes
        val plumeFlicker = 6.5f + sin(animClock * 42f + e.id * 1.7f) * 2.8f
        val spriteAlpha = e.alpha.coerceIn(0.20f, 1f)
        val isGalagaAlien = visual.silhouette == EnemySilhouette.GALAGA_BEE ||
            visual.silhouette == EnemySilhouette.GALAGA_BUTTERFLY ||
            visual.silhouette == EnemySilhouette.GALAGA_BOSS_BUG
        when {
            isGalagaAlien -> Unit // Winged pixel-art space insects flap without jet exhaust plumes
            visual.isNavalWake -> {
                // Animated V-shaped ocean/river wake trailing behind naval barges & cruisers
                val wakeWave = 4f + sin(animClock * 10f + e.id) * 2.5f
                drawLine(
                    color = wakeLineColor,
                    start = Offset(ex - 10f, ey - h * 0.44f),
                    end = Offset(ex - 22f - wakeWave, ey - h * 0.64f),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = wakeLineColor,
                    start = Offset(ex + 10f, ey - h * 0.44f),
                    end = Offset(ex + 22f + wakeWave, ey - h * 0.64f),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round,
                )
            }
            visual.isSandDust -> {
                val dustPulse = 2.5f + sin(animClock * 12f + e.id) * 1.4f
                drawCircle(
                    color = Color(0xFFFDE68A).copy(alpha = 0.24f),
                    radius = 5.5f + dustPulse * 0.4f,
                    center = Offset(ex - 7f, ey - h * 0.48f),
                )
                drawCircle(
                    color = Color(0xFFFDE68A).copy(alpha = 0.24f),
                    radius = 5.5f + dustPulse * 0.4f,
                    center = Offset(ex + 7f, ey - h * 0.48f),
                )
            }
            e.kind.isHeavyBomber -> {
                for (engOff in bomberEngineOffsets) {
                    drawOval(
                        color = visual.thrusterOuter.copy(alpha = spriteAlpha),
                        topLeft = Offset(ex + engOff - 3.5f, ey - h * 0.36f - plumeFlicker * 0.9f),
                        size = Size(7f, plumeFlicker + 3f),
                    )
                }
            }
            visual.hasTwinJets || e.kind.isAcePilot -> {
                for (jetOff in enemyTwinJetOffsets) {
                    drawOval(
                        color = visual.thrusterOuter.copy(alpha = spriteAlpha),
                        topLeft = Offset(ex + jetOff - 4f, ey - h * 0.44f - plumeFlicker * 1.15f),
                        size = Size(8f, plumeFlicker * 1.15f + 4f),
                    )
                    drawOval(
                        color = visual.thrusterCore.copy(alpha = spriteAlpha),
                        topLeft = Offset(ex + jetOff - 2f, ey - h * 0.42f - plumeFlicker * 0.7f),
                        size = Size(4f, plumeFlicker * 0.7f + 2f),
                    )
                }
            }
            !e.kind.isChopperType -> {
                drawOval(
                    color = visual.thrusterOuter.copy(alpha = spriteAlpha),
                    topLeft = Offset(ex - 4f, ey - h * 0.48f - plumeFlicker),
                    size = Size(8f, plumeFlicker + 4f),
                )
                drawOval(
                    color = visual.thrusterCore.copy(alpha = spriteAlpha),
                    topLeft = Offset(ex - 2f, ey - h * 0.46f - plumeFlicker * 0.6f),
                    size = Size(4f, plumeFlicker * 0.65f + 2f),
                )
            }
        }

        val sprite = SpriteAtlas.getEnemySprite(e.kind, animFrame)
        val img = if (e.hitFlashTimer > 0f) sprite.hdFlash else sprite.hdNormal
        val tintFilter = if (e.hitFlashTimer <= 0f && visual.tintArgb != 0) {
            ColorFilter.tint(Color(visual.tintArgb).copy(alpha = 0.72f), BlendMode.Hardlight)
        } else {
            null
        }
        drawImage(
            image = img,
            dstOffset = IntOffset(
                (ex - w * 0.5f).roundToInt(),
                (ey - h * 0.5f).roundToInt(),
            ),
            dstSize = IntSize(w.roundToInt(), h.roundToInt()),
            alpha = spriteAlpha,
            colorFilter = tintFilter,
            filterQuality = activeFilterQuality(),
        )

        // Post-sprite detail overlays: Chopper rotor wash ring, Cruiser rotating cannons, and unique enemy emblems
        if (e.kind.isChopperType) {
            val rotorY = ey - 2f
            drawCircle(
                color = rotorDiscColor.copy(alpha = 0.55f * spriteAlpha),
                radius = w * 0.46f,
                center = Offset(ex, rotorY),
                style = stroke16,
            )
            val rot = animClock * 28f + e.id
            drawLine(
                color = rotorBladeGlintColor.copy(alpha = spriteAlpha),
                start = Offset(ex - cos(rot) * w * 0.43f, rotorY - sin(rot) * w * 0.43f),
                end = Offset(ex + cos(rot) * w * 0.43f, rotorY + sin(rot) * w * 0.43f),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round,
            )
        } else if (visual.hasTurret) {
            val aimAng = atan2(player.y - e.y, player.x - e.x)
            val cosA = cos(aimAng) * 9f
            val sinA = sin(aimAng) * 9f
            val offsets = if (h >= 70f) cruiserTurretOffsets else floatArrayOf(-1f)
            for (tyOff in offsets) {
                val ty = ey + tyOff
                drawLine(
                    color = Color(0xFF0F172A),
                    start = Offset(ex, ty),
                    end = Offset(ex + cosA, ty + sinA),
                    strokeWidth = 3.0f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = Offset(ex, ty),
                    end = Offset(ex + cosA * 0.9f, ty + sinA * 0.9f),
                    strokeWidth = 1.5f,
                    cap = StrokeCap.Round,
                )
            }
        }
        when (visual.overlay) {
            EnemyOverlayKind.SHIELD_ARC -> {
                drawCircle(
                    color = visual.thrusterOuter.copy(alpha = 0.48f + 0.2f * sin(animClock * 6f + e.id)),
                    radius = maxOf(w, h) * 0.50f,
                    center = Offset(ex, ey),
                    style = stroke16,
                )
            }
            EnemyOverlayKind.EMP_RING -> {
                val pulseR = maxOf(w, h) * (0.42f + 0.20f * ((animClock * 1.4f + e.phaseSeed) % 1f))
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = 0.52f),
                    radius = pulseR,
                    center = Offset(ex, ey),
                    style = stroke16,
                )
            }
            EnemyOverlayKind.SNIPER_SIGHT -> {
                val aimAng = atan2(player.y - ey, player.x - ex)
                drawLine(
                    color = Color(0xFFFF1744).copy(alpha = 0.35f + 0.25f * sin(animClock * 14f)),
                    start = Offset(ex, ey + 8f),
                    end = Offset(ex + cos(aimAng) * 85f, ey + 8f + sin(aimAng) * 85f),
                    strokeWidth = 1.2f,
                )
            }
            EnemyOverlayKind.MINE_PODS -> {
                val glow = visual.thrusterCore.copy(alpha = 0.72f)
                drawCircle(color = glow, radius = 3.2f, center = Offset(ex - w * 0.28f, ey + 4f))
                drawCircle(color = glow, radius = 3.2f, center = Offset(ex + w * 0.28f, ey + 4f))
            }
            EnemyOverlayKind.PRISM_CORE -> {
                val coreR = 4.2f + 1.4f * sin(animClock * 12f + e.id)
                drawCircle(color = visual.thrusterOuter.copy(alpha = 0.85f), radius = coreR, center = Offset(ex, ey))
                drawCircle(color = Color.White, radius = coreR * 0.45f, center = Offset(ex, ey))
            }
            EnemyOverlayKind.TWIN_PODS -> {
                drawCircle(color = visual.thrusterOuter, radius = 2.8f, center = Offset(ex - w * 0.34f, ey + 2f))
                drawCircle(color = visual.thrusterOuter, radius = 2.8f, center = Offset(ex + w * 0.34f, ey + 2f))
            }
            EnemyOverlayKind.STEALTH_SHIMMER -> {
                drawCircle(
                    color = Color(0xFF94A3B8).copy(alpha = 0.28f * spriteAlpha),
                    radius = maxOf(w, h) * 0.48f,
                    center = Offset(ex, ey),
                    style = stroke16,
                )
            }
            EnemyOverlayKind.ARTILLERY_BARREL -> {
                drawCircle(color = Color(0xFF0F172A), radius = 4.4f, center = Offset(ex, ey))
                drawCircle(color = visual.thrusterOuter, radius = 2.4f, center = Offset(ex, ey))
            }
            EnemyOverlayKind.GALAGA_TRACTOR -> {
                // Pulsing concentric arcade tractor-beam arcs projecting below Boss Galaga aliens
                val baseR = w * 0.36f
                val pulse = (animClock * 1.8f + e.phaseSeed) % 1f
                for (ring in 0..2) {
                    val phase = (pulse + ring * 0.33f) % 1f
                    val ringY = ey + h * 0.40f + phase * 38f
                    val ringRx = baseR * (0.55f + phase * 0.95f)
                    val ringRy = 4.5f + phase * 5.0f
                    val ringAlpha = (1f - phase) * 0.58f * spriteAlpha
                    val beamColor = if (e.kind == EnemyKind.GALAGA_BOSS_EMPEROR && ring == 1) {
                        Color(0xFFFDE047)
                    } else {
                        Color(0xFF22D3EE)
                    }
                    drawOval(
                        color = beamColor.copy(alpha = ringAlpha),
                        topLeft = Offset(ex - ringRx, ringY - ringRy),
                        size = Size(ringRx * 2f, ringRy * 2f),
                        style = stroke16,
                    )
                }
            }
            EnemyOverlayKind.NONE -> Unit
        }

        // Sleek armor bar on multi-HP heavy enemies when damaged, or always on Rare/Secret monsters
        if ((e.maxHp > 6 && e.hp < e.maxHp) || e.rarity != BossRarity.STANDARD) {
            val barW = (w * 0.72f).coerceIn(22f, 48f)
            val frac = (e.hp.toFloat() / e.maxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            drawRect(
                color = enemyHpTrackColor,
                topLeft = Offset(ex - barW * 0.5f, ey - h * 0.56f),
                size = Size(barW, 3.2f),
            )
            drawRect(
                color = when (e.rarity) {
                    BossRarity.SECRET -> Color(0xFFE040FB)
                    BossRarity.RARE -> Color(0xFFFFD600)
                    BossRarity.STANDARD -> enemyHpBarColor
                },
                topLeft = Offset(ex - barW * 0.5f, ey - h * 0.56f),
                size = Size(barW * frac, 3.2f),
            )
        }
    }

    private fun DrawScope.drawBoss(b: BossState, shakeX: Float, shakeY: Float) {
        // Beam telegraph or active beam
        if (b.beamChargeTimer > 0f) {
            val pulse = 0.4f + 0.5f * sin(animClock * 32f)
            drawLine(
                color = Color(0xFFFF2A55).copy(alpha = pulse),
                start = Offset(b.beamX + shakeX, b.y + 38f + shakeY),
                end = Offset(b.beamX + shakeX, WORLD_HEIGHT),
                strokeWidth = 3f,
            )
            drawCircle(
                color = Color(0xFFFFD600).copy(alpha = 0.85f),
                radius = 16f * (1f - b.beamChargeTimer),
                center = Offset(b.beamX + shakeX, b.y + 38f + shakeY),
            )
        } else if (b.beamActiveTimer > 0f) {
            drawRect(
                color = Color(0xFFFF2A55).copy(alpha = 0.65f),
                topLeft = Offset(b.beamX - 18f + shakeX, b.y + 36f + shakeY),
                size = Size(36f, WORLD_HEIGHT - b.y),
            )
            drawRect(
                color = Color.White.copy(alpha = 0.9f),
                topLeft = Offset(b.beamX - 8f + shakeX, b.y + 36f + shakeY),
                size = Size(16f, WORLD_HEIGHT - b.y),
            )
        }

        // Boss animated rear thruster plumes
        val thrustLen = 14f + sin(animClock * 38f) * 6f
        for (sideOff in bossSideOffsets) {
            drawOval(
                color = Color(0xFFFF5722).copy(alpha = 0.55f),
                topLeft = Offset(b.x + sideOff - 7f + shakeX, b.y - b.kind.height * 0.48f - thrustLen + shakeY),
                size = Size(14f, thrustLen + 6f),
            )
            drawOval(
                color = Color(0xFF00E5FF).copy(alpha = 0.85f),
                topLeft = Offset(b.x + sideOff - 3.5f + shakeX, b.y - b.kind.height * 0.45f - thrustLen * 0.6f + shakeY),
                size = Size(7f, thrustLen * 0.65f),
            )
        }

        // Rare / Secret Boss animated sovereign prism halo & Phase 2 Core Overdrive ring
        if (b.kind.rarity == BossRarity.SECRET) {
            val haloR = b.kind.width * 0.42f + 4f * sin(animClock * 7f)
            secretHexPath.reset()
            val rot = animClock * 1.15f
            for (v in 0 until 6) {
                val ang = rot + v * (PI.toFloat() / 3f)
                val hx = b.x + cos(ang) * haloR + shakeX
                val hy = b.y + sin(ang) * haloR * 0.62f + shakeY
                if (v == 0) secretHexPath.moveTo(hx, hy) else secretHexPath.lineTo(hx, hy)
            }
            secretHexPath.close()
            drawPath(path = secretHexPath, color = secretBossAuraColor, style = stroke30)
            if (graphicsSettings.glowEffects && graphicsSettings.bloomLighting) {
                drawCircle(
                    color = secretBossAuraColor.copy(alpha = 0.24f),
                    radius = haloR * 0.72f,
                    center = Offset(b.x + shakeX, b.y + shakeY),
                )
            }
        } else if (b.kind.rarity == BossRarity.RARE) {
            val rareR = b.kind.width * 0.38f + 3.5f * sin(animClock * 8f)
            drawCircle(
                color = rareBossAuraColor,
                radius = rareR,
                center = Offset(b.x + shakeX, b.y + shakeY),
                style = stroke20,
            )
            if (graphicsSettings.glowEffects && graphicsSettings.bloomLighting) {
                drawCircle(
                    color = rareBossAuraColor.copy(alpha = 0.22f),
                    radius = rareR * 0.68f,
                    center = Offset(b.x + shakeX, b.y + shakeY),
                )
            }
        }
        if (b.phase >= 2) {
            val auraR = 30f + 4f * sin(animClock * 10f)
            drawCircle(
                color = Color(0xFFFF2A55).copy(alpha = 0.36f),
                radius = auraR,
                center = Offset(b.x + shakeX, b.y + shakeY),
                style = stroke35,
            )
        }

        val sprite = SpriteAtlas.getBossSprite(b.kind, b.phase)
        val img = if (b.hitFlashTimer > 0f) sprite.hdFlash else sprite.hdNormal
        val w = b.kind.width
        val h = b.kind.height
        drawImage(
            image = img,
            dstOffset = IntOffset(
                (b.x - w * 0.5f + shakeX).roundToInt(),
                (b.y - h * 0.5f + shakeY).roundToInt(),
            ),
            dstSize = IntSize(w.roundToInt(), h.roundToInt()),
            filterQuality = activeFilterQuality(),
        )

        // Sub-turret glowing housings with player-tracking cannons, HP rings, and scorched damage sparks
        for ((tIdx, turret) in b.turrets.withIndex()) {
            val tx = b.x + turret.offsetX + shakeX
            val ty = b.y + turret.offsetY + shakeY
            if (!turret.isDestroyed) {
                val aimAng = atan2(player.y - (b.y + turret.offsetY), player.x - (b.x + turret.offsetX))
                val col = if (turret.hitFlashTimer > 0f) Color.White else Color(0xFFFF2A55)
                val hpFrac = (turret.hp.toFloat() / turret.maxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                drawCircle(color = Color(0xFF0F172A), radius = 10.5f, center = Offset(tx, ty))
                drawCircle(color = Color(0xFF334155), radius = 9.0f, center = Offset(tx, ty))
                drawCircle(color = col, radius = 7.0f, center = Offset(tx, ty))
                // Armor ring gauge around breakable sub-part
                if (hpFrac < 0.99f) {
                    drawArc(
                        color = if (hpFrac > 0.45f) Color(0xFF38BDF8) else Color(0xFFFFB300),
                        startAngle = -90f,
                        sweepAngle = 360f * hpFrac,
                        useCenter = false,
                        topLeft = Offset(tx - 11f, ty - 11f),
                        size = Size(22f, 22f),
                        style = stroke16,
                    )
                }
                drawLine(
                    color = Color(0xFF0F172A),
                    start = Offset(tx, ty),
                    end = Offset(tx + cos(aimAng) * 13f, ty + sin(aimAng) * 13f),
                    strokeWidth = 3.8f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = Offset(tx, ty),
                    end = Offset(tx + cos(aimAng) * 12.2f, ty + sin(aimAng) * 12.2f),
                    strokeWidth = 2.0f,
                    cap = StrokeCap.Round,
                )
                drawCircle(color = Color(0xFFFFD600), radius = 3.2f, center = Offset(tx, ty))
            } else {
                // Scorched ruined socket with flickering electrical sparks & smoke wisp
                val smokeDrift = ((animClock * 22f + tIdx * 7f) % 16f)
                drawCircle(
                    color = Color(0xFF1E293B).copy(alpha = (1f - smokeDrift / 16f) * 0.55f),
                    radius = 5f + smokeDrift * 0.28f,
                    center = Offset(tx - smokeDrift * 0.2f, ty - smokeDrift),
                )
                drawCircle(color = Color(0xFF1E293B), radius = 7.5f, center = Offset(tx, ty))
                drawCircle(color = Color(0xFF090D16), radius = 4.6f, center = Offset(tx, ty))
                if (((animClock * 16f).toInt() + tIdx * 3) % 5 == 0) {
                    drawCircle(color = Color(0xFFFFD600).copy(alpha = 0.85f), radius = 2.8f, center = Offset(tx + 2f, ty - 2f))
                }
            }
        }
    }

    private fun DrawScope.drawPlayerBullet(b: BulletEntity, shakeX: Float, shakeY: Float) {
        val bx = b.x + shakeX
        val by = b.y + shakeY
        val visualStyle = jetType.combatStyle.bulletVisualStyle
        when (b.kind) {
            BulletKind.PLAYER_VULCAN -> {
                when (visualStyle) {
                    BulletVisualStyle.RAZOR_NEEDLE -> {
                        drawLine(
                            color = jetType.bulletColor.copy(alpha = 0.45f),
                            start = Offset(bx, by - 13f),
                            end = Offset(bx, by + 11f),
                            strokeWidth = 5.5f,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(bx, by - 11f),
                            end = Offset(bx, by + 9f),
                            strokeWidth = 2.0f,
                            cap = StrokeCap.Round,
                        )
                    }
                    BulletVisualStyle.PLASMA_ORB -> {
                        drawCircle(color = jetType.bulletColor.copy(alpha = 0.36f), radius = 8.2f, center = Offset(bx, by))
                        drawCircle(color = jetType.bulletColor, radius = 4.8f, center = Offset(bx, by))
                        drawCircle(color = Color.White, radius = 2.3f, center = Offset(bx, by))
                    }
                    BulletVisualStyle.RING_PULSE -> {
                        drawCircle(color = jetType.bulletColor.copy(alpha = 0.42f), radius = 7.4f, center = Offset(bx, by), style = stroke20)
                        drawCircle(color = Color.White, radius = 2.6f, center = Offset(bx, by))
                    }
                    BulletVisualStyle.CHEVRON_ARROW -> {
                        drawLine(color = jetType.bulletColor, start = Offset(bx, by - 9f), end = Offset(bx - 4.5f, by + 4f), strokeWidth = 3.2f, cap = StrokeCap.Round)
                        drawLine(color = jetType.bulletColor, start = Offset(bx, by - 9f), end = Offset(bx + 4.5f, by + 4f), strokeWidth = 3.2f, cap = StrokeCap.Round)
                        drawCircle(color = Color.White, radius = 2.1f, center = Offset(bx, by - 4f))
                    }
                    BulletVisualStyle.STANDARD_BOLT -> {
                        drawRoundRect(
                            color = jetType.bulletColor.copy(alpha = 0.34f),
                            topLeft = Offset(bx - 5.5f, by - 12f),
                            size = Size(11f, 24f),
                            cornerRadius = CornerRadius(5f, 5f),
                        )
                        drawRoundRect(
                            color = jetType.bulletColor,
                            topLeft = Offset(bx - 3f, by - 9.5f),
                            size = Size(6f, 19f),
                            cornerRadius = CornerRadius(3f, 3f),
                        )
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(bx - 1.5f, by - 7.5f),
                            size = Size(3f, 13f),
                            cornerRadius = CornerRadius(1.5f, 1.5f),
                        )
                    }
                }
            }
            BulletKind.PLAYER_LASER -> {
                val beamW = if (visualStyle == BulletVisualStyle.RAZOR_NEEDLE) 2.6f else 3.6f
                if (graphicsSettings.bloomLighting) {
                    drawRoundRect(
                        color = jetType.bulletColor.copy(alpha = 0.34f),
                        topLeft = Offset(bx - 7.5f, by - 19f),
                        size = Size(15f, 38f),
                        cornerRadius = CornerRadius(7f, 7f),
                    )
                }
                drawRoundRect(
                    color = jetType.bulletColor.copy(alpha = 0.96f),
                    topLeft = Offset(bx - beamW, by - 16.5f),
                    size = Size(beamW * 2f, 33f),
                    cornerRadius = CornerRadius(3.5f, 3.5f),
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(bx - 1.6f, by - 14.5f),
                    size = Size(3.2f, 29f),
                    cornerRadius = CornerRadius(1.5f, 1.5f),
                )
                if (graphicsSettings.bloomLighting) {
                    drawCircle(color = jetType.bulletColor.copy(alpha = 0.55f), radius = 6.2f, center = Offset(bx, by - 15f))
                }
                drawCircle(color = Color.White.copy(alpha = 0.92f), radius = 3.0f, center = Offset(bx, by - 15f))
            }
            BulletKind.PLAYER_MISSILE -> {
                // Exhaust smoke puffs trailing behind homing missile
                drawCircle(color = Color(0xFF94A3B8).copy(alpha = 0.36f), radius = 4.2f, center = Offset(bx, by + 16f))
                drawCircle(color = Color(0xFFCBD5E1).copy(alpha = 0.24f), radius = 5.4f, center = Offset(bx, by + 23f))
                drawCircle(
                    color = Color(0xFFFF6D00).copy(alpha = 0.45f),
                    radius = 8.2f,
                    center = Offset(bx, by + 8f),
                )
                drawOval(
                    color = Color(0xFFFFD600),
                    topLeft = Offset(bx - 2.6f, by + 4f),
                    size = Size(5.2f, 10f),
                )
                drawRoundRect(
                    color = Color(0xFFF8FAFC),
                    topLeft = Offset(bx - 3.2f, by - 7.5f),
                    size = Size(6.4f, 12.5f),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                )
                drawCircle(color = Color(0xFFFF1744), radius = 2.4f, center = Offset(bx, by - 7.5f))
            }
            BulletKind.PLAYER_ROCKET -> {
                drawCircle(
                    color = Color(0xFFFF6D00).copy(alpha = 0.48f),
                    radius = 10.5f,
                    center = Offset(bx, by + 3f),
                )
                drawCircle(
                    color = Color(0xFFFF9100),
                    radius = 6.2f,
                    center = Offset(bx, by + 3f),
                )
                drawRoundRect(
                    color = Color(0xFFFFEA00),
                    topLeft = Offset(bx - 3.5f, by - 9.5f),
                    size = Size(7f, 16f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(bx - 1.6f, by - 7.5f),
                    size = Size(3.2f, 11f),
                    cornerRadius = CornerRadius(1.5f, 1.5f),
                )
            }
            else -> Unit
        }
    }

    private fun DrawScope.drawEnemyBullet(eb: BulletEntity, shakeX: Float, shakeY: Float) {
        val bx = eb.x + shakeX
        val by = eb.y + shakeY
        val pulse = 0.85f + 0.15f * sin(animClock * 18f + eb.x * 0.1f)
        when (eb.kind) {
            BulletKind.ENEMY_ORB -> {
                if (graphicsSettings.glowEffects) {
                    drawCircle(color = Color(0xFFFF5722).copy(alpha = 0.42f * pulse), radius = 11.2f, center = Offset(bx, by))
                }
                drawCircle(color = Color(0xFF02040A).copy(alpha = 0.92f), radius = 8.4f, center = Offset(bx, by))
                drawCircle(color = Color(0xFFFF3D00), radius = 6.4f, center = Offset(bx, by))
                drawCircle(color = Color(0xFFFFFDE7), radius = 3.4f, center = Offset(bx, by))
            }
            BulletKind.ENEMY_NEEDLE -> {
                val spd = hypot(eb.vx, eb.vy).coerceAtLeast(1f)
                val nx = eb.vx / spd
                val ny = eb.vy / spd
                drawLine(
                    color = Color(0xFF02040A).copy(alpha = 0.90f),
                    start = Offset(bx - nx * 10.5f, by - ny * 10.5f),
                    end = Offset(bx + nx * 8.5f, by + ny * 8.5f),
                    strokeWidth = 8.4f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color(0xFFFF1744),
                    start = Offset(bx - nx * 9.0f, by - ny * 9.0f),
                    end = Offset(bx + nx * 7.2f, by + ny * 7.2f),
                    strokeWidth = 5.2f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.White,
                    start = Offset(bx - nx * 4.5f, by - ny * 4.5f),
                    end = Offset(bx + nx * 5.2f, by + ny * 5.2f),
                    strokeWidth = 2.3f,
                    cap = StrokeCap.Round,
                )
            }
            BulletKind.ENEMY_RING -> {
                val rot = animClock * 11f
                if (graphicsSettings.glowEffects) {
                    drawCircle(color = Color(0xFFE040FB).copy(alpha = 0.42f * pulse), radius = 11.4f, center = Offset(bx, by))
                }
                drawCircle(color = Color(0xFF02040A).copy(alpha = 0.92f), radius = 8.8f, center = Offset(bx, by))
                drawLine(
                    color = Color(0xFFF5D0FE),
                    start = Offset(bx - cos(rot) * 9.2f, by - sin(rot) * 9.2f),
                    end = Offset(bx + cos(rot) * 9.2f, by + sin(rot) * 9.2f),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color(0xFFF5D0FE),
                    start = Offset(bx + sin(rot) * 9.2f, by - cos(rot) * 9.2f),
                    end = Offset(bx - sin(rot) * 9.2f, by + cos(rot) * 9.2f),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round,
                )
                drawCircle(color = Color(0xFFD500F9), radius = 6.5f, center = Offset(bx, by))
                drawCircle(color = Color.White, radius = 3.2f, center = Offset(bx, by))
            }
            BulletKind.ENEMY_PLASMA -> {
                if (graphicsSettings.glowEffects) {
                    drawCircle(color = Color(0xFF00E5FF).copy(alpha = 0.46f * pulse), radius = 11.0f, center = Offset(bx, by))
                }
                drawCircle(color = Color(0xFF02040A).copy(alpha = 0.92f), radius = 8.2f, center = Offset(bx, by))
                drawCircle(color = Color(0xFF00E5FF), radius = 6.1f, center = Offset(bx, by))
                drawCircle(color = Color.White, radius = 3.1f, center = Offset(bx, by))
            }
            else -> Unit
        }
    }

    private fun DrawScope.drawBombSpectacle(bomb: ActiveBombEffect, shakeX: Float, shakeY: Float) {
        val progress = (bomb.timer / bomb.duration).coerceIn(0f, 1f)
        val fade = (1f - progress).coerceIn(0f, 1f)
        val accent = bomb.jetType.accentColor
        when (bomb.jetType.bombPattern) {
            BombPattern.PLASMA_BARRAGE -> {
                val sweep = sin(progress * PI.toFloat()) * 110f
                for (lane in -1..1) {
                    val offset = lane * (40f + sweep)
                    val cx = WORLD_WIDTH * 0.5f + offset + shakeX
                    drawRect(
                        color = accent.copy(alpha = fade * 0.55f),
                        topLeft = Offset(cx - 26f, 0f),
                        size = Size(52f, WORLD_HEIGHT),
                    )
                    drawRect(
                        color = Color.White.copy(alpha = fade * 0.9f),
                        topLeft = Offset(cx - 10f, 0f),
                        size = Size(20f, WORLD_HEIGHT),
                    )
                }
            }
            BombPattern.NOVA_SHOCKWAVE -> {
                val r1 = progress * WORLD_HEIGHT * 0.78f
                val r2 = ((progress - 0.15f).coerceAtLeast(0f)) * WORLD_HEIGHT * 0.78f
                drawCircle(
                    color = accent.copy(alpha = fade * 0.7f),
                    radius = r1,
                    center = Offset(player.x + shakeX, player.y + shakeY),
                    style = cachedStroke(18f * fade + 4f),
                )
                drawCircle(
                    color = Color(0xFFFFD600).copy(alpha = fade * 0.85f),
                    radius = r2,
                    center = Offset(player.x + shakeX, player.y + shakeY),
                    style = cachedStroke(10f * fade + 2f),
                )
            }
            BombPattern.CARPET_STRIKE -> {
                drawRect(
                    color = accent.copy(alpha = fade * 0.24f),
                    topLeft = Offset.Zero,
                    size = Size(WORLD_WIDTH, WORLD_HEIGHT),
                )
            }
            BombPattern.ORBITAL_GRID -> {
                for (col in 1..4) {
                    val x = col * (WORLD_WIDTH / 5f) + shakeX
                    drawRect(
                        color = accent.copy(alpha = fade * 0.6f),
                        topLeft = Offset(x - 10f, 0f),
                        size = Size(20f, WORLD_HEIGHT),
                    )
                    drawRect(
                        color = Color.White.copy(alpha = fade * 0.85f),
                        topLeft = Offset(x - 3f, 0f),
                        size = Size(6f, WORLD_HEIGHT),
                    )
                }
                val scanY = progress * WORLD_HEIGHT + shakeY
                drawRect(
                    color = Color(0xFFFFD600).copy(alpha = fade * 0.75f),
                    topLeft = Offset(0f, scanY - 8f),
                    size = Size(WORLD_WIDTH, 16f),
                )
            }
            BombPattern.CHRONO_RING -> {
                val rOuter = (1f - progress * 0.4f) * WORLD_WIDTH * 0.9f
                val rInner = progress * WORLD_WIDTH * 0.85f
                drawCircle(
                    color = accent.copy(alpha = fade * 0.7f),
                    radius = rOuter,
                    center = Offset(WORLD_WIDTH * 0.5f + shakeX, WORLD_HEIGHT * 0.45f + shakeY),
                    style = cachedStroke(12f * fade + 2f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = fade * 0.85f),
                    radius = rInner,
                    center = Offset(WORLD_WIDTH * 0.5f + shakeX, WORLD_HEIGHT * 0.45f + shakeY),
                    style = cachedStroke(6f * fade + 2f),
                )
            }
            BombPattern.PHOENIX_RAIN -> {
                drawRect(
                    color = Color(0xFFFF3D00).copy(alpha = fade * 0.28f),
                    topLeft = Offset.Zero,
                    size = Size(WORLD_WIDTH, WORLD_HEIGHT),
                )
                val wingSpan = 40f + progress * 170f
                drawLine(
                    color = Color(0xFFFFD600).copy(alpha = fade * 0.9f),
                    start = Offset(player.x - wingSpan + shakeX, player.y + shakeY),
                    end = Offset(player.x + shakeX, player.y - wingSpan * 0.8f + shakeY),
                    strokeWidth = 10f * fade + 2f,
                )
                drawLine(
                    color = Color(0xFFFFD600).copy(alpha = fade * 0.9f),
                    start = Offset(player.x + wingSpan + shakeX, player.y + shakeY),
                    end = Offset(player.x + shakeX, player.y - wingSpan * 0.8f + shakeY),
                    strokeWidth = 10f * fade + 2f,
                )
            }
        }
    }

    private fun DrawScope.drawSpecialMoveSpectacle(
        sp: ActiveSpecialEffect,
        shakeX: Float,
        shakeY: Float,
    ) {
        val progress = (sp.timer / sp.duration).coerceIn(0f, 1f)
        val fade = (1f - progress).coerceIn(0f, 1f)
        val accent = sp.accentColor
        when (sp.style) {
            SpecialMoveStyle.HYPER_LASER_BEAM -> {
                val beamW = 52f * (0.4f + 0.6f * fade)
                val cx = player.x + shakeX
                drawRect(
                    color = accent.copy(alpha = 0.45f * fade),
                    topLeft = Offset(cx - beamW * 0.65f, 0f),
                    size = Size(beamW * 1.3f, player.y + shakeY),
                )
                drawRect(
                    color = Color.White.copy(alpha = 0.92f * fade),
                    topLeft = Offset(cx - beamW * 0.28f, 0f),
                    size = Size(beamW * 0.56f, player.y + shakeY),
                )
            }
            SpecialMoveStyle.ION_SHOCKWAVE_RING -> {
                val r = progress * WORLD_HEIGHT * 0.72f
                drawCircle(
                    color = accent.copy(alpha = 0.72f * fade),
                    radius = r,
                    center = Offset(player.x + shakeX, player.y + shakeY),
                    style = cachedStroke(16f * fade + 3f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f * fade),
                    radius = (r * 0.78f).coerceAtLeast(4f),
                    center = Offset(player.x + shakeX, player.y + shakeY),
                    style = cachedStroke(6f * fade + 1.5f),
                )
            }
            SpecialMoveStyle.EMP_TIME_FREEZE -> {
                drawRect(
                    color = Color(0xFF0284C7).copy(alpha = 0.22f * fade),
                    topLeft = Offset.Zero,
                    size = Size(WORLD_WIDTH, WORLD_HEIGHT),
                )
                val r = (1f - progress * 0.5f) * WORLD_WIDTH * 0.85f
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = 0.75f * fade),
                    radius = r,
                    center = Offset(player.x + shakeX, player.y + shakeY),
                    style = cachedStroke(8f * fade + 2f),
                )
            }
            SpecialMoveStyle.ORBITAL_PRISM_STRIKE -> {
                for (col in 1..5) {
                    val x = col * (WORLD_WIDTH / 6f) + shakeX
                    drawRect(
                        color = accent.copy(alpha = 0.52f * fade),
                        topLeft = Offset(x - 14f, 0f),
                        size = Size(28f, WORLD_HEIGHT),
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.85f * fade),
                        topLeft = Offset(x - 5f, 0f),
                        size = Size(10f, WORLD_HEIGHT),
                    )
                }
            }
            SpecialMoveStyle.WINGMAN_BLITZ_VOLLEY -> {
                for (wingOff in wingmanOffsets) {
                    val wx = (player.x + wingOff).coerceIn(14f, WORLD_WIDTH - 14f) + shakeX
                    val wy = player.y + 8f + shakeY
                    drawCircle(color = accent.copy(alpha = 0.45f * fade), radius = 16f, center = Offset(wx, wy))
                    drawCircle(color = Color.White.copy(alpha = 0.85f * fade), radius = 7f, center = Offset(wx, wy))
                }
            }
            SpecialMoveStyle.PLASMA_VORTEX_SURGE -> {
                val baseAng = progress * 14f
                for (arm in 0 until 4) {
                    val ang = baseAng + arm * (PI.toFloat() * 0.5f)
                    val r = 45f + progress * 130f
                    drawLine(
                        color = accent.copy(alpha = 0.75f * fade),
                        start = Offset(player.x + shakeX, player.y + shakeY),
                        end = Offset(player.x + cos(ang) * r + shakeX, player.y + sin(ang) * r + shakeY),
                        strokeWidth = 7f * fade + 2f,
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(
                    color = Color.White.copy(alpha = 0.6f * fade),
                    radius = 155f,
                    center = Offset(player.x + shakeX, player.y + shakeY),
                    style = stroke30,
                )
            }
            SpecialMoveStyle.NAPALM_CARPET_DROP, SpecialMoveStyle.SEEKER_MISSILE_SWARM -> {
                drawCircle(
                    color = accent.copy(alpha = 0.48f * fade),
                    radius = 48f * (0.5f + progress),
                    center = Offset(player.x + shakeX, player.y + shakeY),
                    style = cachedStroke(6f * fade + 2f),
                )
            }
        }
    }

    fun getFloatingTexts(): List<FloatingTextEntity> = floatingTexts

    internal fun getGroundPropsForTest(): List<com.example.game.model.GroundProp> = groundProps

    internal fun getGroundEnemiesForTest(): List<com.example.game.model.GroundEnemyUnit> = groundEnemies

    internal fun getEnemiesForTest(): List<EnemyEntity> = enemies

    internal fun getEnemyBulletsForTest(): List<BulletEntity> = enemyBullets

    internal fun getPickupsForTest(): List<PickupEntity> = pickups

    internal fun spawnPickupForTest(kind: PickupKind, x: Float = player.x, y: Float = player.y) {
        pickups.add(
            PickupEntity(
                kind = kind,
                x = x,
                y = y,
                vx = 0f,
                vy = 0f,
            )
        )
    }

    internal fun spawnRareWaveEnemyForTest(
        kind: EnemyKind = EnemyKind.FOREST_SCOUT,
        rarity: BossRarity = BossRarity.RARE,
        x: Float = WORLD_WIDTH * 0.5f,
        y: Float = 140f,
    ) {
        val hpMult = when (rarity) {
            BossRarity.SECRET -> 2.4f
            BossRarity.RARE -> 1.75f
            BossRarity.STANDARD -> 1.0f
        }
        val hp = (kind.baseHp * hpMult).toInt().coerceAtLeast(kind.baseHp)
        enemies.add(
            EnemyEntity(
                id = nextEntityId++,
                kind = kind,
                behavior = EnemyBehavior.HOVER_AND_SPREAD,
                x = x,
                y = y,
                vx = 0f,
                vy = 60f,
                hp = hp,
                maxHp = hp,
                fireTimer = 0.02f,
                dropPickup = if (rarity == BossRarity.SECRET) PickupKind.BOMB else PickupKind.POWER,
                rarity = rarity,
            )
        )
    }

    internal fun currentBossMaxHpForTest(): Int = boss?.maxHp ?: 0

    internal fun spawnStageBossForTest(stageNumber: Int, kind: BossKind) {
        currentStageNumber = stageNumber
        gameMode = GameMode.ARCADE
        phase = PlayPhase.BOSS_BATTLE
        pendingBossKind = kind
        spawnStageBoss()
    }

    internal fun spawnBehaviorEnemyForTest(
        kind: EnemyKind,
        behavior: EnemyBehavior,
        x: Float = WORLD_WIDTH * 0.5f,
        y: Float = 120f,
        anchorY: Float = 110f,
    ) {
        enemies.add(
            EnemyEntity(
                id = nextEntityId++,
                kind = kind,
                behavior = behavior,
                x = x,
                y = y,
                vy = 85f,
                hp = kind.baseHp,
                maxHp = kind.baseHp,
                fireTimer = 0.05f,
                anchorX = x,
                anchorY = anchorY,
            )
        )
    }

    internal fun isPointInWaterForTest(x: Float, y: Float): Boolean {
        val wy = waterWorldY(y)
        val z = ((wy % 4600f) + 4600f) % 4600f
        val oceanF = waterOceanFactorAt(z)
        if (oceanF > 0.42f) return true
        val hw = waterHalfWidthAt(wy, z)
        if (hw <= 3f) return false
        val cx = waterCenterAt(wy, oceanF)
        return kotlin.math.abs(x - cx) < hw
    }
}
