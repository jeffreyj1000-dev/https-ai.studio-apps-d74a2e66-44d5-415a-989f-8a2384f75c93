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
import com.example.game.model.GroundEnemyUnit
import com.example.game.model.GroundProp
import com.example.game.model.HudSnapshot
import com.example.game.model.INITIAL_LIVES
import com.example.game.model.JetType
import com.example.game.model.MAX_LIVES
import com.example.game.model.SpecialMoveStyle
import com.example.game.model.specialMoveName
import com.example.game.model.specialMoveStyle
import com.example.game.model.ParticleEntity
import com.example.game.model.PickupEntity
import com.example.game.model.PickupKind
import com.example.game.model.PlayPhase
import com.example.game.model.PlayerState
import com.example.game.model.StageTheme
import com.example.game.model.WORLD_HEIGHT
import com.example.game.model.WORLD_WIDTH
import com.example.game.model.WeaponPattern
import com.example.game.model.computePilotRank
import com.example.game.sprites.SpriteAtlas
import com.example.game.sprites.TerrainDetailAtlas
import kotlin.math.PI
import kotlin.math.atan2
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
) {
    // Incremented every frame to drive Canvas redraw cleanly without allocating Compose UI trees.
    var frameTick by mutableLongStateOf(0L)
        private set

    private var gameMode = GameMode.ARCADE
    private var campaign = CampaignPack.VERDANT_SHIELD
    private var currentStageNumber = 1
    private var stageTheme = StageTheme.EMERALD_FOREST
    private var jetType = JetType.EAGLE
    private var phase = PlayPhase.STAGE_INTRO
    private var phaseBeforePause = PlayPhase.WAVE_COMBAT
    private var endlessWave = 1
    private var endlessLoop = 1
    private var endlessNextWaveTimer = 0f
    private var movementSensitivity = 1.0f
    private var manualFireMode = false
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
    private var clearBonusScore = 0
    private var comboCount = 0
    private var maxCombo = 0
    private var comboTimer = 0f
    private var enemiesDestroyed = 0
    private var medalsCollected = 0
    private var bombsUsed = 0
    private var specialsUsed = 0
    private var bossesDefeated = 0
    private var reportedEnemies = 0
    private var reportedMedals = 0
    private var reportedBombs = 0
    private var reportedSpecials = 0
    private var reportedBosses = 0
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
    private val stageBgBrushes: Map<StageTheme, Brush> = mapOf(
        StageTheme.EMERALD_FOREST to Brush.verticalGradient(
            listOf(Color(0xFF064E3B), Color(0xFF0B5D32), Color(0xFF15803D), Color(0xFF16A34A)),
        ),
        StageTheme.GOLDEN_DESERT to Brush.verticalGradient(
            listOf(Color(0xFF9A3412), Color(0xFFC25E00), Color(0xFFD97706), Color(0xFFF59E0B)),
        ),
        StageTheme.CRIMSON_CITADEL to Brush.verticalGradient(
            listOf(Color(0xFF1E0B36), Color(0xFF311042), Color(0xFF6B1D3B), Color(0xFF9F1239)),
        ),
    )
    private val riverBankPath = Path()
    private val riverPath = Path()
    private val dunePath = Path()
    private val ridgePath = Path()
    private val scanlineColor = Color.Black.copy(alpha = 0.032f)
    private val scanlinePath: Path by lazy(LazyThreadSafetyMode.NONE) {
        Path().apply {
            var scanY = 0f
            while (scanY < WORLD_HEIGHT) {
                addRect(Rect(0f, scanY - 0.6f, WORLD_WIDTH, scanY + 0.6f))
                scanY += 6f
            }
        }
    }
    private val stroke16 = Stroke(width = 1.6f)
    private val stroke18 = Stroke(width = 1.8f)
    private val stroke20 = Stroke(width = 2.0f)
    private val stroke30 = Stroke(width = 3.0f)
    private val stroke35 = Stroke(width = 3.5f)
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
    private val bridgePylonOffsets = floatArrayOf(-24f, 24f)
    private val gantryPylonXs = floatArrayOf(36f, WORLD_WIDTH - 36f)
    private val infantryOffsets = arrayOf(Offset(-9f, -4f), Offset(9f, -4f), Offset(0f, 6f))
    private val wingmanOffsets = floatArrayOf(-44f, 44f)
    private val bossSideOffsets = floatArrayOf(-48f, 48f)
    private val enemyTwinJetOffsets = floatArrayOf(-7f, 7f)
    private val bomberEngineOffsets = floatArrayOf(-21f, -11f, 11f, 21f)
    private val cruiserTurretOffsets = floatArrayOf(-22f, 18f)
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
    ) {
        gameMode = mode
        jetType = selectedJet
        this.campaign = campaign
        currentStageNumber = if (mode == GameMode.ENDLESS) {
            1
        } else {
            startStage.coerceIn(1, CampaignPack.STAGES_PER_CAMPAIGN)
        }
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
            clearBonusScore = 0
            maxCombo = 0
            player = PlayerState(
                x = WORLD_WIDTH * 0.5f,
                y = WORLD_HEIGHT * 0.80f,
                lives = INITIAL_LIVES,
                bombs = selectedJet.startBombs,
                powerLevel = 1,
                shield = selectedJet.maxShield,
                shieldRegenTimer = 0f,
                invulnTimer = 2.0f,
            )
            enemiesDestroyed = 0
            medalsCollected = 0
            bombsUsed = 0
            specialsUsed = 0
            bossesDefeated = 0
            reportedEnemies = 0
            reportedMedals = 0
            reportedBombs = 0
            reportedSpecials = 0
            reportedBosses = 0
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
        phaseTimer = 1.8f
        endlessNextWaveTimer = 0f
        phase = PlayPhase.STAGE_INTRO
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
        enemyBullets.clear()
        pickups.clear()
        particles.clear()
        floatingTexts.clear()

        pendingWaves = if (mode == GameMode.ENDLESS) {
            mutableListOf()
        } else {
            StageScript.buildWavesForStage(currentStageNumber, campaign).toMutableList()
        }
        seedBackdropProps()
        frameTick++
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
        player = player.copy(
            lives = initialLives.coerceIn(1, MAX_LIVES),
            bombs = initialBombs.coerceIn(0, 5),
            powerLevel = initialPower.coerceIn(1, 4),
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
            mode = GameMode.ARCADE,
            campaign = campaign,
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

        player = player.copy(
            bombs = player.bombs - 1,
            invulnTimer = maxOf(player.invulnTimer, 2.6f),
        )
        bombsUsed++
        activeBomb = ActiveBombEffect(
            jetType = jetType,
            timer = 0f,
            duration = 1.65f,
        )
        screenShakeTimer = 0.7f
        screenShakeIntensity = 9f
        screenFlashAlpha = 0.75f
        soundEngine.playBomb()

        // Immediately cancel all enemy bullets into score stars!
        convertEnemyBulletsToBonus()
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

        spawnFloatingText(player.x, player.y - 24f, jetType.specialMoveName, jetType.accentColor)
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
            if (kotlin.math.abs(ge.x - cx) <= halfWidth + ge.width * 0.4f) {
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
                    if (!t.isDestroyed) t.hp -= dmg / 2
                }
            }
        }
    }

    private fun damageAllGroundUnits(dmg: Int) {
        val geIter = groundEnemies.iterator()
        while (geIter.hasNext()) {
            val ge = geIter.next()
            ge.hp -= dmg
            if (ge.hp <= 0) {
                handleGroundEnemyDestroyed(ge)
                geIter.remove()
            }
        }
    }

    private fun fireWingmanFanVolley(damagePerBolt: Int) {
        for (wingOffset in listOf(-44f, 0f, 44f)) {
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
        comboTimer = 3.2f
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
        (endlessWave - 1) / 10
    } else {
        (currentStageNumber - 1) / 10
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
                stageTime += dt
                if (gameMode == GameMode.ENDLESS) {
                    endlessNextWaveTimer -= dt
                } else {
                    spawnPendingWaves()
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

                if (gameMode == GameMode.ENDLESS) {
                    if (enemies.isEmpty() || (endlessNextWaveTimer <= 0f && enemies.size <= 3)) {
                        endlessWave++
                        if (endlessWave % 5 == 0) {
                            phase = PlayPhase.BOSS_WARNING
                            phaseTimer = 2.6f
                            soundEngine.playWarning()
                            floatingTexts.add(
                                FloatingTextEntity(
                                    x = WORLD_WIDTH * 0.5f,
                                    y = WORLD_HEIGHT * 0.32f,
                                    text = "BOSS WAVE $endlessWave!",
                                    color = Color(0xFFFFD600),
                                    life = 1.4f,
                                    maxLife = 1.4f,
                                )
                            )
                        } else {
                            spawnEndlessWave()
                        }
                    }
                } else if (pendingWaves.isEmpty() && enemies.isEmpty() && stageTime >= StageScript.STAGE_DURATION_SEC - 2f) {
                    phase = PlayPhase.BOSS_WARNING
                    phaseTimer = 2.6f
                    soundEngine.playWarning()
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

        frameTick++
    }

    fun snapshot(): HudSnapshot {
        val currentBoss = boss
        val progress = if (gameMode == GameMode.ENDLESS) {
            val waveInBlock = ((endlessWave - 1) % 5) + 1
            (waveInBlock / 5f).coerceIn(0f, 1f)
        } else {
            (stageTime / StageScript.STAGE_DURATION_SEC).coerceIn(0f, 1f)
        }
        return HudSnapshot(
            phase = phase,
            mode = gameMode,
            campaign = campaign,
            stageNumber = if (gameMode == GameMode.ENDLESS) stageTheme.stageNumber else currentStageNumber,
            stageTitle = if (gameMode == GameMode.ENDLESS) stageTheme.title else campaign.stageTitle(currentStageNumber),
            endlessWave = endlessWave,
            endlessLoop = endlessLoop,
            jetType = jetType,
            score = score,
            topScore = topScore,
            combatScore = combatScore,
            medalScore = medalScore,
            cancelBonusScore = cancelBonusScore,
            clearBonusScore = clearBonusScore,
            comboCount = comboCount,
            maxCombo = maxCombo,
            comboTimeFraction = (comboTimer / 3.2f).coerceIn(0f, 1f),
            pilotRank = computePilotRank(score, gameMode, maxCombo, noMissStage),
            lives = player.lives,
            bombs = player.bombs,
            powerLevel = player.powerLevel,
            shield = player.shield,
            maxShield = jetType.maxShield,
            shieldRegenFraction = if (player.shield >= jetType.maxShield) {
                1f
            } else {
                (player.shieldRegenTimer / jetType.shieldRegenSec).coerceIn(0f, 1f)
            },
            bossName = currentBoss?.kind?.bossName,
            bossSubtitle = currentBoss?.kind?.subtitle,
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
            noMissStage = noMissStage,
            specialMoveReady = specialMoveCooldown <= 0f,
            specialMoveCooldownFraction = (specialMoveCooldown / jetType.generatorCooldownSec).coerceIn(0f, 1f),
            specialCooldownRemainingSec = kotlin.math.ceil(specialMoveCooldown).toInt().coerceAtLeast(0),
        )
    }

    private fun flushCombatDelta(noMissClear: Boolean, incrementSortie: Boolean) {
        val dEnemies = (enemiesDestroyed - reportedEnemies).coerceAtLeast(0)
        val dBombs = (bombsUsed - reportedBombs).coerceAtLeast(0)
        val dMedals = (medalsCollected - reportedMedals).coerceAtLeast(0)
        val dBosses = (bossesDefeated - reportedBosses).coerceAtLeast(0)
        val dSpecials = (specialsUsed - reportedSpecials).coerceAtLeast(0)
        val dScore = (score - reportedScore).coerceAtLeast(0)
        reportedEnemies = enemiesDestroyed
        reportedBombs = bombsUsed
        reportedMedals = medalsCollected
        reportedBosses = bossesDefeated
        reportedSpecials = specialsUsed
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
        val specSec = kotlin.math.ceil(specialMoveCooldown).toInt().coerceIn(0, 63)
        var sig = phase.ordinal.toLong() and 0xFL
        sig = (sig shl 5) or (player.lives.toLong() and 0x1FL)
        sig = (sig shl 4) or (player.shield.toLong() and 0xFL)
        sig = (sig shl 4) or (player.bombs.toLong() and 0xFL)
        sig = (sig shl 3) or (player.powerLevel.toLong() and 0x7L)
        sig = (sig shl 1) or bossPresentBit
        sig = (sig shl 2) or (bossPhaseVal.toLong() and 0x3L)
        sig = (sig shl 1) or specReadyBit
        sig = (sig shl 6) or (specSec.toLong() and 0x3FL)
        sig = (sig shl 12) or (endlessWave.toLong() and 0xFFFL)
        sig = (sig shl 8) or (currentStageNumber.toLong() and 0xFFL)
        sig = (sig shl 1) or (if (comboCount > 0) 1L else 0L)
        return sig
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

    private fun seedBackdropProps() {
        groundProps.clear()
        groundEnemies.clear()
        clouds.clear()
        val tier = currentDifficultyTier()
        val groundHp = 18 + tier * 7
        for (i in 0 until 24) {
            groundProps.add(
                GroundProp(
                    x = ((i * 73f + rng.nextFloat() * 42f) % (WORLD_WIDTH - 40f)) + 20f,
                    y = (i / 24f) * WORLD_HEIGHT + rng.nextFloat() * 28f,
                    width = 50f + rng.nextFloat() * 58f,
                    height = 50f + rng.nextFloat() * 68f,
                    kind = i % 6,
                    speedScale = 0.85f,
                )
            )
        }
        val initialGroundCount = (6 + tier.coerceAtMost(3))
        for (i in 0 until initialGroundCount) {
            groundEnemies.add(
                GroundEnemyUnit(
                    x = ((i * 92f + rng.nextFloat() * 44f) % (WORLD_WIDTH - 64f)) + 32f,
                    y = -40f - i * 85f,
                    width = 34f,
                    height = 30f,
                    kind = i % 4,
                    hp = groundHp,
                    maxHp = groundHp,
                    fireTimer = 1.3f + rng.nextFloat() * 1.1f,
                    speedScale = 0.85f,
                )
            )
        }
        for (i in 0 until 12) {
            val isHighLayer = i >= 7
            clouds.add(
                CloudProp(
                    x = rng.nextFloat() * WORLD_WIDTH,
                    y = rng.nextFloat() * WORLD_HEIGHT,
                    width = if (isHighLayer) 64f + rng.nextFloat() * 76f else 88f + rng.nextFloat() * 96f,
                    height = if (isHighLayer) 22f + rng.nextFloat() * 22f else 42f + rng.nextFloat() * 44f,
                    speed = if (isHighLayer) 210f + rng.nextFloat() * 85f else 135f + rng.nextFloat() * 55f,
                    alpha = if (isHighLayer) 0.11f + rng.nextFloat() * 0.08f else 0.16f + rng.nextFloat() * 0.10f,
                    layer = if (isHighLayer) 1 else 0,
                )
            )
        }
    }

    private fun updateBackdropProps(dt: Float) {
        val groundSpeed = stageTheme.scrollSpeed * 0.8f
        val tier = currentDifficultyTier()
        val desiredGroundUnits = 5 + tier.coerceAtMost(4)
        val groundHp = 18 + tier * 7
        val activeWaveCombat = phase == PlayPhase.WAVE_COMBAT

        for (prop in groundProps) {
            prop.y += groundSpeed * prop.speedScale * dt
            if (prop.y - prop.height * 0.5f > WORLD_HEIGHT + 40f) {
                prop.y = -prop.height - 20f
                prop.x = rng.nextFloat() * WORLD_WIDTH
            }
        }
        if (activeWaveCombat && groundEnemies.size < desiredGroundUnits) {
            groundEnemies.add(
                GroundEnemyUnit(
                    x = 34f + rng.nextFloat() * (WORLD_WIDTH - 68f),
                    y = -45f - rng.nextFloat() * 90f,
                    width = 34f,
                    height = 30f,
                    kind = rng.nextInt(4),
                    hp = groundHp,
                    maxHp = groundHp,
                    fireTimer = 1.4f + rng.nextFloat() * 1.0f,
                    speedScale = 0.85f,
                )
            )
        }
        val freezeScale = if (empFreezeTimer > 0f) 0.25f else 1f
        for (ge in groundEnemies) {
            ge.y += groundSpeed * ge.speedScale * dt
            if (ge.y - ge.height * 0.5f > WORLD_HEIGHT + 40f) {
                ge.y = -ge.height - 25f - rng.nextFloat() * 60f
                ge.x = rng.nextFloat() * (WORLD_WIDTH - 68f) + 34f
                ge.hp = groundHp
            }
            if (activeWaveCombat && empFreezeTimer <= 0f) {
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
                            for (a in listOf(-0.22f, 0f, 0.22f)) {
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
            if (cloud.y - cloud.height > WORLD_HEIGHT + 20f) {
                cloud.y = -cloud.height - 30f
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

        if (inv != player.invulnTimer ||
            muzzle != player.muzzleFlashTimer ||
            shield != player.shield ||
            regenTimer != player.shieldRegenTimer
        ) {
            player = player.copy(
                invulnTimer = inv,
                muzzleFlashTimer = muzzle,
                shield = shield,
                shieldRegenTimer = regenTimer,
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
        if (manualFireMode && !anyManualFireHeld) {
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
                soundEngine.playShot(isLaser = false)
            }
            WeaponPattern.RAIL_LASER -> {
                addPlayerBullet(BulletKind.PLAYER_LASER, px - 5f, py, 0f, -760f, 2, 5f, isPiercing = false)
                addPlayerBullet(BulletKind.PLAYER_LASER, px + 5f, py, 0f, -760f, 2, 5f, isPiercing = false)
                if (lv >= 2) {
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 15f, py + 6f, -60f, -680f, 1, 4f)
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 15f, py + 6f, 60f, -680f, 1, 4f)
                }
                if (lv >= 3) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px, py - 4f, 0f, -820f, 3, 5.5f, isPiercing = true)
                }
                if (lv >= 4) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px - 18f, py + 8f, -135f, -700f, 2, 4.5f)
                    addPlayerBullet(BulletKind.PLAYER_LASER, px + 18f, py + 8f, 135f, -700f, 2, 4.5f)
                }
                soundEngine.playShot(isLaser = true)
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
                soundEngine.playShot(isLaser = false)
            }
            WeaponPattern.TRIPLE_PLASMA -> {
                addPlayerBullet(BulletKind.PLAYER_LASER, px, py - 6f, 0f, -680f, 3, 6f)
                addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 12f, py + 4f, -38f, -650f, 2, 4.8f)
                addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 12f, py + 4f, 38f, -650f, 2, 4.8f)
                if (lv >= 2) {
                    addPlayerBullet(BulletKind.PLAYER_ROCKET, px - 18f, py + 8f, -45f, -560f, 2, 5.5f, isExplosive = true)
                    addPlayerBullet(BulletKind.PLAYER_ROCKET, px + 18f, py + 8f, 45f, -560f, 2, 5.5f, isExplosive = true)
                }
                if (lv >= 3) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px - 8f, py - 2f, 0f, -720f, 2, 5f, isPiercing = true)
                    addPlayerBullet(BulletKind.PLAYER_LASER, px + 8f, py - 2f, 0f, -720f, 2, 5f, isPiercing = true)
                }
                if (lv >= 4) {
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 22f, py + 10f, -155f, -610f, 2, 4.5f)
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 22f, py + 10f, 155f, -610f, 2, 4.5f)
                }
                soundEngine.playShot(isLaser = true)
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
                soundEngine.playShot(isLaser = false)
            }
            WeaponPattern.TWIN_HELIX -> {
                val wave = sin(animClock * 16f) * 140f
                addPlayerBullet(BulletKind.PLAYER_LASER, px - 6f, py, wave, -700f, 2, 4.8f)
                addPlayerBullet(BulletKind.PLAYER_LASER, px + 6f, py, -wave, -700f, 2, 4.8f)
                if (lv >= 2) {
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px, py - 4f, 0f, -690f, 2, 4.5f)
                }
                if (lv >= 3) {
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 15f, py + 6f, -95f, -650f, 2, 4.5f)
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 15f, py + 6f, 95f, -650f, 2, 4.5f)
                }
                if (lv >= 4) {
                    addPlayerBullet(BulletKind.PLAYER_MISSILE, px - 18f, py + 8f, -60f, -420f, 3, 5f)
                    addPlayerBullet(BulletKind.PLAYER_MISSILE, px + 18f, py + 8f, 60f, -420f, 3, 5f)
                }
                soundEngine.playShot(isLaser = true)
            }
            WeaponPattern.CROSS_BLASTER -> {
                addPlayerBullet(BulletKind.PLAYER_VULCAN, px, py - 6f, 0f, -680f, 2, 4.8f)
                addPlayerBullet(BulletKind.PLAYER_LASER, px - 10f, py + 2f, -110f, -650f, 2, 4.5f)
                addPlayerBullet(BulletKind.PLAYER_LASER, px + 10f, py + 2f, 110f, -650f, 2, 4.5f)
                if (lv >= 2) {
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 6f, py, 0f, -680f, 2, 4.5f)
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 6f, py, 0f, -680f, 2, 4.5f)
                }
                if (lv >= 3) {
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 16f, py + 6f, -210f, -610f, 1, 4.2f)
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 16f, py + 6f, 210f, -610f, 1, 4.2f)
                }
                if (lv >= 4) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px, py - 8f, 0f, -800f, 3, 5.5f, isPiercing = true)
                }
                soundEngine.playShot(isLaser = true)
            }
            WeaponPattern.PRISM_BEAM -> {
                addPlayerBullet(BulletKind.PLAYER_LASER, px - 4f, py - 4f, 0f, -790f, 2, 5f, isPiercing = true)
                addPlayerBullet(BulletKind.PLAYER_LASER, px + 4f, py - 4f, 0f, -790f, 2, 5f, isPiercing = true)
                if (lv >= 2) {
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px - 13f, py + 4f, -80f, -680f, 2, 4.5f)
                    addPlayerBullet(BulletKind.PLAYER_VULCAN, px + 13f, py + 4f, 80f, -680f, 2, 4.5f)
                }
                if (lv >= 3) {
                    addPlayerBullet(BulletKind.PLAYER_MISSILE, px - 20f, py + 8f, -50f, -410f, 3, 5f)
                    addPlayerBullet(BulletKind.PLAYER_MISSILE, px + 20f, py + 8f, 50f, -410f, 3, 5f)
                }
                if (lv >= 4) {
                    addPlayerBullet(BulletKind.PLAYER_LASER, px - 16f, py + 6f, -150f, -710f, 2, 4.8f)
                    addPlayerBullet(BulletKind.PLAYER_LASER, px + 16f, py + 6f, 150f, -710f, 2, 4.8f)
                }
                soundEngine.playShot(isLaser = true)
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
                        if (hypot(ge.x - tx, ge.y - ty) < 96f) {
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
                iter.remove()
            }
        }
    }

    private fun fireEnemyPattern(e: EnemyEntity) {
        val tier = currentDifficultyTier()
        val stageBoost = if (gameMode == GameMode.ENDLESS) {
            (1f + (endlessLoop - 1) * 0.12f + (endlessWave - 1) * 0.012f + tier * 0.10f).coerceAtMost(1.95f)
        } else {
            ((1f + (currentStageNumber - 1) * 0.007f + tier * 0.08f) * campaign.speedFactor).coerceAtMost(1.95f)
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
                for (a in listOf(-0.18f, 0f, 0.18f)) {
                    spawnAimedBullet(e.x, e.y + 12f, 240f * stageBoost, BulletKind.ENEMY_NEEDLE, spreadAngle = a)
                }
            }
            e.kind.isChopperType -> {
                e.fireTimer = 1.35f / stageBoost
                for (a in listOf(-0.26f, 0f, 0.26f)) {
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

    private fun spawnStageBoss() {
        val kind = if (gameMode == GameMode.ENDLESS) {
            when ((endlessWave / 5) % 6) {
                0 -> BossKind.POSEIDON_DREADNOUGHT
                1 -> BossKind.VALKYRIE_FORTRESS
                2 -> BossKind.OMEGA_SERAPHIM
                3 -> BossKind.TITAN_BEHEMOTH
                4 -> BossKind.PHANTOM_STALKER
                else -> BossKind.SOLAR_VANGUARD
            }
        } else {
            campaign.bossForStage(currentStageNumber)
        }
        val difficultyTier = if (gameMode == GameMode.ENDLESS) {
            (endlessWave - 1) / 10
        } else {
            (currentStageNumber - 1) / 10
        }
        val hpScale = if (gameMode == GameMode.ENDLESS) {
            val bossTier = (endlessWave / 5).coerceAtLeast(1)
            val endlessEarlyGrace = if (endlessWave <= 5) 0.84f else 1.0f
            ((0.90f + (bossTier - 1) * 0.28f + difficultyTier * 0.38f) * endlessEarlyGrace).coerceAtMost(4.8f)
        } else {
            val stageEarlyGrace = if (currentStageNumber <= 10) 0.80f else 1.0f
            ((0.75f + (currentStageNumber - 1) * 0.024f) * campaign.hpFactor * (1f + difficultyTier * 0.38f) * stageEarlyGrace).coerceAtMost(4.8f)
        }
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

        // Lateral patrol movement (faster in Phase 2, Phantom Stalker dashes faster)
        val kindSpeedBoost = when (b.kind) {
            BossKind.PHANTOM_STALKER -> 1.42f
            BossKind.SOLAR_VANGUARD -> 1.18f
            BossKind.TITAN_BEHEMOTH -> 0.82f
            else -> 1.0f
        }
        val swayFreq = (if (b.phase == 1) 0.75f else 1.25f) * kindSpeedBoost
        val swayAmp = if (b.phase == 1) 74f else 92f
        b.x = WORLD_WIDTH * 0.5f + sin(b.age * swayFreq) * swayAmp
        b.y = targetY + sin(b.age * 1.4f) * 12f

        // Update sub-turrets
        for (turret in b.turrets) {
            if (turret.hitFlashTimer > 0f) turret.hitFlashTimer = (turret.hitFlashTimer - dt).coerceAtLeast(0f)
            if (!turret.isDestroyed) {
                turret.fireTimer -= dt
                if (turret.fireTimer <= 0f) {
                    turret.fireTimer = if (b.phase == 1) 1.55f else 1.05f
                    val tx = b.x + turret.offsetX
                    val ty = b.y + turret.offsetY
                    spawnAimedBullet(tx, ty, 195f, BulletKind.ENEMY_ORB, spreadAngle = -0.15f)
                    spawnAimedBullet(tx, ty, 195f, BulletKind.ENEMY_ORB, spreadAngle = 0.15f)
                }
            }
        }

        // Mega beam telegraph & firing (Phase 2 or Stage 2/3)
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
            if (b.phase == 1) {
                b.patternTimer = when (b.kind) {
                    BossKind.PHANTOM_STALKER -> 0.78f
                    BossKind.SOLAR_VANGUARD -> 0.82f
                    else -> 0.95f
                }
                val step = (b.age * 2f).toInt() % 3
                when (step) {
                    0 -> {
                        // Aimed fan tailored per boss
                        val halfFan = if (b.kind == BossKind.PHANTOM_STALKER || b.kind == BossKind.SOLAR_VANGUARD) 4 else 3
                        val spd = if (b.kind == BossKind.PHANTOM_STALKER) 215f else 185f
                        for (i in -halfFan..halfFan) {
                            spawnAimedBullet(b.x, b.y + 42f, spd, BulletKind.ENEMY_NEEDLE, spreadAngle = i * 0.15f)
                        }
                    }
                    1 -> {
                        // Twin wing radial burst
                        val spokes = if (b.kind == BossKind.TITAN_BEHEMOTH || b.kind == BossKind.SOLAR_VANGUARD) 10 else 8
                        for (side in listOf(-48f, 48f)) {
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
                        // Curtain volley
                        val cols = if (b.kind == BossKind.TITAN_BEHEMOTH) 9 else 7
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
                    BossKind.SOLAR_VANGUARD -> 0.21f
                    BossKind.PHANTOM_STALKER -> 0.22f
                    else -> 0.24f
                }
                val arms = when (b.kind) {
                    BossKind.POSEIDON_DREADNOUGHT -> 4
                    BossKind.VALKYRIE_FORTRESS -> 5
                    BossKind.OMEGA_SERAPHIM -> 6
                    BossKind.TITAN_BEHEMOTH -> 6
                    BossKind.PHANTOM_STALKER -> 7
                    BossKind.SOLAR_VANGUARD -> 8
                }
                val bulletKind = when (b.kind) {
                    BossKind.TITAN_BEHEMOTH -> BulletKind.ENEMY_RING
                    BossKind.PHANTOM_STALKER -> BulletKind.ENEMY_NEEDLE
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
                b.spiralAngle += 0.34f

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
            phase = PlayPhase.BOSS_EXPLODING
            phaseTimer = 2.1f
            bossDeathExplosionTimer = 0.05f
            combatScore += b.kind.scoreValue
            score += b.kind.scoreValue
            convertEnemyBulletsToBonus()
            // Every defeated boss drops a 1UP extra life pickup
            pickups.add(
                PickupEntity(
                    kind = PickupKind.LIFE,
                    x = b.x,
                    y = b.y.coerceAtLeast(64f),
                    vx = 0f,
                    vy = -42f,
                )
            )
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
        // Player bullets
        val pIter = playerBullets.iterator()
        while (pIter.hasNext()) {
            val bullet = pIter.next()
            bullet.age += dt

            // Homing missile tracking
            if (bullet.kind == BulletKind.PLAYER_MISSILE) {
                val targetX: Float?
                val targetY: Float?
                val nearestEnemy = enemies.minByOrNull { hypot(it.x - bullet.x, it.y - bullet.y) }
                val activeBoss = boss
                if (nearestEnemy != null) {
                    targetX = nearestEnemy.x
                    targetY = nearestEnemy.y
                } else if (activeBoss != null && activeBoss.y > 0f) {
                    targetX = activeBoss.x
                    targetY = activeBoss.y
                } else {
                    targetX = null
                    targetY = null
                }
                if (targetX != null && targetY != null) {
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
                pIter.remove()
                continue
            }

            var consumed = false

            // Hit enemies
            val eIter = enemies.iterator()
            while (eIter.hasNext()) {
                val e = eIter.next()
                val dist = hypot(e.x - bullet.x, e.y - bullet.y)
                if (dist < e.kind.radius + bullet.radius) {
                    e.hp -= bullet.damage
                    e.hitFlashTimer = 0.055f
                    combatScore += 15
                    score += 15
                    spawnHitSparks(bullet.x, bullet.y, jetType.bulletColor)
                    soundEngine.playHit()

                    if (bullet.isExplosive) {
                        spawnExplosion(bullet.x, bullet.y, large = false)
                        // Splash damage nearby
                        for (other in enemies) {
                            if (other !== e && hypot(other.x - bullet.x, other.y - bullet.y) < 42f) {
                                other.hp -= 2
                                other.hitFlashTimer = 0.05f
                            }
                        }
                    }

                    if (e.hp <= 0) {
                        handleEnemyDestroyed(e)
                        eIter.remove()
                    }
                    if (!bullet.isPiercing) {
                        consumed = true
                        break
                    }
                }
            }

            // Hit ground troops & armored vehicles
            if (!consumed) {
                val geIter = groundEnemies.iterator()
                while (geIter.hasNext()) {
                    val ge = geIter.next()
                    if (ge.y > -10f && hypot(ge.x - bullet.x, ge.y - bullet.y) < ge.width * 0.55f + bullet.radius) {
                        ge.hp -= bullet.damage
                        combatScore += 10
                        score += 10
                        spawnHitSparks(bullet.x, bullet.y, Color(0xFFFFB300))
                        soundEngine.playHit()
                        if (ge.hp <= 0) {
                            handleGroundEnemyDestroyed(ge)
                            geIter.remove()
                        }
                        if (!bullet.isPiercing) {
                            consumed = true
                            break
                        }
                    }
                }
            }

            // Hit boss / turrets
            if (!consumed) {
                val b = boss
                if (b != null && b.hp > 0 && b.y > -20f) {
                    // Check turrets first
                    var hitTurret = false
                    for (turret in b.turrets) {
                        if (!turret.isDestroyed) {
                            val tx = b.x + turret.offsetX
                            val ty = b.y + turret.offsetY
                            if (hypot(tx - bullet.x, ty - bullet.y) < 22f + bullet.radius) {
                                turret.hp -= bullet.damage
                                turret.hitFlashTimer = 0.06f
                                damageBoss(b, bullet.damage)
                                spawnHitSparks(bullet.x, bullet.y, Color(0xFFFFB300))
                                if (turret.isDestroyed) {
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
                    // Check main boss hull
                    if (!hitTurret) {
                        val halfW = b.kind.width * 0.42f
                        val halfH = b.kind.height * 0.36f
                        if (bullet.x in (b.x - halfW)..(b.x + halfW) &&
                            bullet.y in (b.y - halfH)..(b.y + halfH)
                        ) {
                            damageBoss(b, bullet.damage)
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
                pIter.remove()
            }
        }

        // Enemy bullets
        var playerHit = false
        val ebIter = enemyBullets.iterator()
        while (ebIter.hasNext()) {
            val eb = ebIter.next()
            eb.age += dt
            eb.x += eb.vx * dt
            eb.y += eb.vy * dt

            if (eb.y < -30f || eb.y > WORLD_HEIGHT + 30f || eb.x < -30f || eb.x > WORLD_WIDTH + 30f) {
                ebIter.remove()
                continue
            }

            if (player.invulnTimer <= 0f) {
                val dist = hypot(eb.x - player.x, eb.y - player.y)
                if (dist < eb.radius + 4.5f) {
                    ebIter.remove()
                    playerHit = true
                    break
                }
            }
        }
        if (playerHit) {
            damagePlayer()
        }
    }

    private fun handleEnemyDestroyed(e: EnemyEntity) {
        enemiesDestroyed++
        comboCount = (comboCount + 1).coerceAtMost(10)
        if (comboCount > maxCombo) maxCombo = comboCount
        comboTimer = 3.2f
        val killPts = e.kind.scoreValue + (e.kind.scoreValue * (comboCount - 1).coerceAtLeast(0)) / 10
        combatScore += killPts
        score += killPts
        val isLarge = e.kind.isHeavyBomber || e.kind.isGroundOrNaval
        spawnExplosion(e.x, e.y, large = isLarge)
        soundEngine.playExplosion(large = isLarge)
        if (isLarge) {
            screenShakeTimer = 0.2f
            screenShakeIntensity = 4.5f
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
            player = player.copy(
                lives = remainingLives,
                shield = jetType.maxShield,
                shieldRegenTimer = 0f,
                powerLevel = maxOf(1, player.powerLevel - 1),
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
                        if (player.powerLevel < 4) {
                            player = player.copy(powerLevel = player.powerLevel + 1)
                            floatingTexts.add(FloatingTextEntity(p.x, p.y, "POWER UP!", Color(0xFF00E5FF), 0.9f))
                        } else {
                            medalScore += 2000
                            score += 2000
                            floatingTexts.add(FloatingTextEntity(p.x, p.y, "MAX +2000", Color(0xFFFFD600), 0.9f))
                        }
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
                        comboTimer = 3.2f
                        val pts = comboCount * 500
                        medalScore += pts
                        score += pts
                        floatingTexts.add(FloatingTextEntity(p.x, p.y, "+$pts", Color(0xFFFFD600), 0.75f))
                    }
                    PickupKind.LIFE -> {
                        soundEngine.playPowerUp()
                        if (player.lives < MAX_LIVES) {
                            player = player.copy(lives = player.lives + 1)
                            floatingTexts.add(FloatingTextEntity(p.x, p.y, "1UP! +1 LIFE", Color(0xFF00E676), 1.15f))
                        } else {
                            medalScore += 5000
                            score += 5000
                            floatingTexts.add(FloatingTextEntity(p.x, p.y, "MAX LIVES +5000", Color(0xFFFFD600), 1.0f))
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

            pickups.add(
                PickupEntity(
                    kind = PickupKind.BOMB,
                    x = WORLD_WIDTH * 0.5f,
                    y = 140f,
                    vx = 0f,
                    vy = -25f,
                )
            )

            val nextStageNum = (stageTheme.stageNumber % 3) + 1
            if (nextStageNum == 1) {
                endlessLoop++
            }
            stageTheme = StageTheme.forStage(nextStageNum)
            boss = null
            noMissStage = true
            endlessWave++
            phase = PlayPhase.WAVE_COMBAT
            spawnEndlessWave()
            floatingTexts.add(
                FloatingTextEntity(
                    x = WORLD_WIDTH * 0.5f,
                    y = WORLD_HEIGHT * 0.36f,
                    text = "SECTOR ${stageTheme.stageNumber} • LOOP $endlessLoop!",
                    color = Color(0xFFFFD600),
                    life = 1.5f,
                    maxLife = 1.5f,
                )
            )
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
        for (i in 0 until 4) {
            val ang = rng.nextFloat() * 2f * PI.toFloat()
            val spd = 65f + rng.nextFloat() * 90f
            particles.add(
                ParticleEntity(
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    size = 2.8f,
                    life = 0.22f,
                    maxLife = 0.22f,
                    color = color,
                )
            )
        }
    }

    private fun spawnExplosion(x: Float, y: Float, large: Boolean) {
        val count = if (large) 20 else 10
        particles.add(
            ParticleEntity(
                x = x,
                y = y,
                vx = 0f,
                vy = 0f,
                size = if (large) 58f else 28f,
                life = if (large) 0.42f else 0.26f,
                maxLife = if (large) 0.42f else 0.26f,
                color = Color(0xFFFFB300),
                isRing = true,
            )
        )
        for (i in 0 until count) {
            val ang = rng.nextFloat() * 2f * PI.toFloat()
            val spd = (if (large) 160f else 105f) * (0.3f + rng.nextFloat() * 0.9f)
            val col = when (i % 3) {
                0 -> Color(0xFFFFFFFF)
                1 -> Color(0xFFFFD600)
                else -> Color(0xFFFF4D00)
            }
            particles.add(
                ParticleEntity(
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    size = if (large) 5.5f + rng.nextFloat() * 4f else 3.5f + rng.nextFloat() * 2.5f,
                    life = 0.32f + rng.nextFloat() * 0.26f,
                    maxLife = 0.58f,
                    color = col,
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val pt = pIter.next()
            pt.life -= dt
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            if (pt.life <= 0f) pIter.remove()
        }
        val tIter = floatingTexts.iterator()
        while (tIter.hasNext()) {
            val ft = tIter.next()
            ft.life -= dt
            ft.y -= 28f * dt
            if (ft.life <= 0f) tIter.remove()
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

            val shakeX = if (screenShakeTimer > 0f) (rng.nextFloat() - 0.5f) * 2f * screenShakeIntensity else 0f
            val shakeY = if (screenShakeTimer > 0f) (rng.nextFloat() - 0.5f) * 2f * screenShakeIntensity else 0f

            // 1. Vivid Stage Backdrop (cached 4-stop Genesis gradient Brush, zero per-frame allocation)
            val bgBrush = stageBgBrushes[stageTheme] ?: stageBgBrushes.getValue(StageTheme.EMERALD_FOREST)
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

            // 3. Multi-Layer Parallax Clouds (Layer 0: Cumulus w/ Ground Shadows, Layer 1: High-Speed Cirrus)
            for (cloud in clouds) {
                if (cloud.layer == 0) {
                    val cx = cloud.x + shakeX * 1.10f
                    val cy = cloud.y + shakeY * 1.10f
                    val cw = cloud.width
                    val ch = cloud.height
                    // Multi-lobed SE cumulus shadow cast onto terrain below
                    val cloudShadowColor = Color.Black.copy(alpha = cloud.alpha * 0.34f)
                    drawOval(
                        color = cloudShadowColor,
                        topLeft = Offset(cx - cw * 0.54f + 22f, cy - ch * 0.28f + 29f),
                        size = Size(cw * 0.56f, ch * 0.68f),
                    )
                    drawOval(
                        color = cloudShadowColor,
                        topLeft = Offset(cx - cw * 0.04f + 22f, cy - ch * 0.24f + 29f),
                        size = Size(cw * 0.58f, ch * 0.66f),
                    )
                    drawOval(
                        color = cloudShadowColor,
                        topLeft = Offset(cx - cw * 0.42f + 22f, cy - ch * 0.48f + 29f),
                        size = Size(cw * 0.84f, ch * 0.86f),
                    )
                    // Left & right cumulus lobes + main body + sunlit crown
                    drawOval(
                        color = Color(0xFFE2E8F0).copy(alpha = cloud.alpha * 0.82f),
                        topLeft = Offset(cx - cw * 0.54f, cy - ch * 0.28f),
                        size = Size(cw * 0.56f, ch * 0.68f),
                    )
                    drawOval(
                        color = Color(0xFFE2E8F0).copy(alpha = cloud.alpha * 0.82f),
                        topLeft = Offset(cx - cw * 0.04f, cy - ch * 0.24f),
                        size = Size(cw * 0.58f, ch * 0.66f),
                    )
                    drawOval(
                        color = Color.White.copy(alpha = cloud.alpha),
                        topLeft = Offset(cx - cw * 0.42f, cy - ch * 0.48f),
                        size = Size(cw * 0.84f, ch * 0.86f),
                    )
                    drawOval(
                        color = Color(0xFFFFFBEB).copy(alpha = cloud.alpha * 0.88f),
                        topLeft = Offset(cx - cw * 0.28f, cy - ch * 0.36f),
                        size = Size(cw * 0.56f, ch * 0.52f),
                    )
                }
            }

            // 4. Altitude-Calibrated Aircraft Silhouette Shadows (Sonic Wings Special two-pass umbra + penumbra)
            for (e in enemies) {
                val es = SpriteAtlas.getEnemySprite(e.kind, animFrame)
                when {
                    e.kind.isGroundOrNaval -> {
                        // Water/highway-hugging dreadnought hull contact shadow
                        drawAircraftSilhouetteShadow(
                            image = es.normal,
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
                            image = es.normal,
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
                            image = es.normal,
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
                            image = es.normal,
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
                            image = es.normal,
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
                    image = bs.normal,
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
                image = playerShadowSprite.normal,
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
                    image = sprite.normal,
                    dstOffset = IntOffset((px - sz * 0.5f).roundToInt(), (py - sz * 0.5f).roundToInt()),
                    dstSize = IntSize(sz.roundToInt(), sz.roundToInt()),
                    filterQuality = FilterQuality.None,
                )
            }

            // 8. Player Bullets
            for (b in playerBullets) {
                drawPlayerBullet(b, shakeX, shakeY)
            }

            // 9. Player Jet + Wingman Pods + Wingtip Contrails + Afterburner + Fair Hitbox Core
            drawPlayerJet(shakeX, shakeY)

            // 10. Active Bomb & Signature Special Move Spectacles
            activeBomb?.let { drawBombSpectacle(it, shakeX, shakeY) }
            activeSpecial?.let { drawSpecialMoveSpectacle(it, shakeX, shakeY) }

            // 11. Enemy Bullets (high-contrast Sega Genesis neon bloom + white core)
            for (eb in enemyBullets) {
                drawEnemyBullet(eb, shakeX, shakeY)
            }

            // 12. High-Altitude Supersonic Parallax Cirrus Streaks (Layer 1)
            for (cloud in clouds) {
                if (cloud.layer == 1) {
                    val cx = cloud.x + shakeX * 1.3f
                    val cy = cloud.y + shakeY * 1.3f
                    val cw = cloud.width
                    val ch = cloud.height
                    drawOval(
                        color = Color.White.copy(alpha = cloud.alpha * 0.52f),
                        topLeft = Offset(cx - cw * 0.5f, cy - ch * 0.35f),
                        size = Size(cw, ch * 0.65f),
                    )
                    drawLine(
                        color = Color(0xFFE0F2FE).copy(alpha = cloud.alpha * 0.45f),
                        start = Offset(cx - cw * 0.3f, cy - ch * 0.1f),
                        end = Offset(cx + cw * 0.35f, cy + ch * 0.25f),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round,
                    )
                }
            }

            // 13. High-Speed Atmospheric Parallax Motes (instant Mach speed sense, zero-alloc)
            for (mIdx in 0 until 14) {
                val mx = ((mIdx * 67f + 29f + shakeX * 1.4f) % (WORLD_WIDTH - 16f)) + 8f
                val mSpeed = 1.65f + (mIdx % 3) * 0.42f
                val my = ((worldScrollY * mSpeed + mIdx * 49f) % (WORLD_HEIGHT + 30f)) - 15f
                val mLen = 9f + (mIdx % 4) * 4f
                drawLine(
                    color = speedMoteColor,
                    start = Offset(mx, my),
                    end = Offset(mx, my + mLen),
                    strokeWidth = 1.3f,
                    cap = StrokeCap.Round,
                )
            }

            // 14. Particles & Shockwave Rings
            for (pt in particles) {
                val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                if (pt.isRing) {
                    val progress = 1f - alpha
                    val radius = pt.size * (0.25f + progress * 0.95f)
                    drawCircle(
                        color = pt.color.copy(alpha = alpha * 0.85f),
                        radius = radius,
                        center = Offset(pt.x + shakeX, pt.y + shakeY),
                        style = Stroke(width = 4.5f * alpha + 1.2f),
                    )
                } else {
                    drawCircle(
                        color = pt.color.copy(alpha = alpha),
                        radius = pt.size * (0.4f + alpha * 0.65f),
                        center = Offset(pt.x + shakeX, pt.y + shakeY),
                    )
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

            // 17. Cinematic Top/Bottom Edge Depth Vignette (cached Brushes, zero allocation)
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

            // 18. Subtle 16-bit Sega Genesis CRT Micro-Scanlines (single pre-baked Path call)
            drawPath(path = scanlinePath, color = scanlineColor)
        }
    }

    private fun DrawScope.drawStageTerrain(shakeX: Float, shakeY: Float) {
        when (stageTheme) {
            StageTheme.EMERALD_FOREST -> {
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
                drawPath(path = ridgePath, color = Color(0xFF064E3B).copy(alpha = 0.55f), style = ridgeOuterEmeraldStroke)
                drawPath(path = ridgePath, color = Color(0xFF047857).copy(alpha = 0.35f), style = ridgeInnerEmeraldStroke)

                // Multi-layered undulating forest meadow contour shelves
                val bandSpacing = 128f
                var by = scrollOffset - bandSpacing
                while (by < WORLD_HEIGHT + bandSpacing) {
                    drawOval(
                        color = Color(0xFF22C55E).copy(alpha = 0.14f),
                        topLeft = Offset(-36f + shakeX * 0.4f, by),
                        size = Size(WORLD_WIDTH * 0.72f, 72f),
                    )
                    drawOval(
                        color = Color(0xFF4ADE80).copy(alpha = 0.08f),
                        topLeft = Offset(WORLD_WIDTH * 0.44f + shakeX * 0.4f, by + 32f),
                        size = Size(WORLD_WIDTH * 0.68f, 58f),
                    )
                    by += bandSpacing
                }

                // Winding patrol dirt road on left flank with tire ruts & roadside posts
                val roadX = WORLD_WIDTH * 0.18f + shakeX * 0.7f
                drawRect(
                    color = Color(0xFF78350F).copy(alpha = 0.55f),
                    topLeft = Offset(roadX - 13f, 0f),
                    size = Size(26f, WORLD_HEIGHT),
                )
                drawRect(
                    color = Color(0xFFD97706).copy(alpha = 0.38f),
                    topLeft = Offset(roadX - 8f, 0f),
                    size = Size(16f, WORLD_HEIGHT),
                )
                drawLine(
                    color = Color(0xFF451A03).copy(alpha = 0.45f),
                    start = Offset(roadX - 4f, 0f),
                    end = Offset(roadX - 4f, WORLD_HEIGHT),
                    strokeWidth = 2f,
                )
                drawLine(
                    color = Color(0xFF451A03).copy(alpha = 0.45f),
                    start = Offset(roadX + 4f, 0f),
                    end = Offset(roadX + 4f, WORLD_HEIGHT),
                    strokeWidth = 2f,
                )
                var postY = (worldScrollY % 64f) - 32f
                while (postY < WORLD_HEIGHT + 32f) {
                    drawCircle(color = Color(0xFFFEF3C7).copy(alpha = 0.55f), radius = 1.6f, center = Offset(roadX - 11f, postY))
                    drawCircle(color = Color(0xFFFEF3C7).copy(alpha = 0.55f), radius = 1.6f, center = Offset(roadX + 11f, postY))
                    postY += 64f
                }

                // Forest Forward Airfield Clearing with runway stripes, fuel tanks & spinning radar
                val campY = (worldScrollY % 520f) - 70f
                drawRoundRect(
                    color = Color(0xFF3F6212).copy(alpha = 0.88f),
                    topLeft = Offset(roadX + 16f, campY - 28f),
                    size = Size(48f, 56f),
                    cornerRadius = CornerRadius(6f, 6f),
                )
                drawRect(
                    color = Color(0xFF334155),
                    topLeft = Offset(roadX + 21f, campY - 22f),
                    size = Size(38f, 20f),
                )
                drawRect(
                    color = Color(0xFF64748B),
                    topLeft = Offset(roadX + 23f, campY - 18f),
                    size = Size(34f, 5f),
                )
                drawRect(
                    color = Color(0xFFFEF08A).copy(alpha = 0.78f),
                    topLeft = Offset(roadX + 25f, campY - 11f),
                    size = Size(8f, 2f),
                )
                drawRect(
                    color = Color(0xFFFEF08A).copy(alpha = 0.78f),
                    topLeft = Offset(roadX + 37f, campY - 11f),
                    size = Size(8f, 2f),
                )
                // Helipad & animated radar dish
                drawCircle(color = Color(0xFFFACC15).copy(alpha = 0.75f), radius = 9f, center = Offset(roadX + 34f, campY + 13f), style = stroke16)
                val radarAng = animClock * 4.2f
                drawLine(
                    color = Color(0xFF4ADE80),
                    start = Offset(roadX + 52f - cos(radarAng) * 5f, campY + 12f - sin(radarAng) * 5f),
                    end = Offset(roadX + 52f + cos(radarAng) * 5f, campY + 12f + sin(radarAng) * 5f),
                    strokeWidth = 2f,
                )

                // Winding emerald-turquoise delta river scrolling seamlessly with worldScrollY
                riverBankPath.reset()
                riverPath.reset()
                val stepY = 24f
                var ry = -stepY
                var started = false
                while (ry <= WORLD_HEIGHT + stepY) {
                    val phase = (ry - worldScrollY) * 0.011f
                    val centerX = WORLD_WIDTH * 0.56f + sin(phase) * 70f + cos(phase * 0.45f) * 24f
                    if (!started) {
                        riverBankPath.moveTo(centerX, ry)
                        riverPath.moveTo(centerX, ry)
                        started = true
                    } else {
                        riverBankPath.lineTo(centerX + shakeX * 0.6f, ry + shakeY * 0.6f)
                        riverPath.lineTo(centerX + shakeX * 0.6f, ry + shakeY * 0.6f)
                    }
                    ry += stepY
                }
                drawPath(path = riverBankPath, color = Color(0xFFFDE68A).copy(alpha = 0.48f), style = riverBankOuterStroke)
                drawPath(path = riverBankPath, color = Color(0xFF22D3EE).copy(alpha = 0.55f), style = riverBankInnerStroke)
                drawPath(path = riverPath, color = Color(0xFF0891B2).copy(alpha = 0.90f), style = riverCoreStroke)
                drawPath(path = riverPath, color = Color(0xFF0E7490).copy(alpha = 0.75f), style = riverDeepStroke)

                // River water glints & whitewater rapids foam
                var wy = (scrollOffset * 1.25f) % 42f - 42f
                while (wy < WORLD_HEIGHT + 42f) {
                    val phase = (wy - worldScrollY) * 0.011f
                    val cx = WORLD_WIDTH * 0.56f + sin(phase) * 70f + cos(phase * 0.45f) * 24f
                    drawLine(
                        color = Color(0xFFA5F3FC).copy(alpha = 0.68f),
                        start = Offset(cx - 14f + shakeX, wy + shakeY),
                        end = Offset(cx + 10f + shakeX, wy + 2f + shakeY),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.42f),
                        start = Offset(cx - 5f + shakeX, wy + 12f + shakeY),
                        end = Offset(cx + 15f + shakeX, wy + 14f + shakeY),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round,
                    )
                    wy += 42f
                }

                // River patrol barge cruising down channel with white V-wake
                val bargeY = ((worldScrollY * 1.18f + 160f) % 480f) - 40f
                val bargePhase = (bargeY - worldScrollY) * 0.011f
                val bargeCx = WORLD_WIDTH * 0.56f + sin(bargePhase) * 70f + cos(bargePhase * 0.45f) * 24f + shakeX
                drawLine(color = Color.White.copy(alpha = 0.5f), start = Offset(bargeCx - 5f, bargeY + 10f), end = Offset(bargeCx - 11f, bargeY + 24f), strokeWidth = 2f)
                drawLine(color = Color.White.copy(alpha = 0.5f), start = Offset(bargeCx + 5f, bargeY + 10f), end = Offset(bargeCx + 11f, bargeY + 24f), strokeWidth = 2f)
                drawRoundRect(color = Color(0xFF334155), topLeft = Offset(bargeCx - 7f, bargeY - 12f), size = Size(14f, 24f), cornerRadius = CornerRadius(3f, 3f))
                drawRect(color = Color(0xFF94A3B8), topLeft = Offset(bargeCx - 4f, bargeY - 7f), size = Size(8f, 12f))
                drawCircle(color = Color(0xFFFFEA00), radius = 2f, center = Offset(bargeCx, bargeY - 2f))

                // Detailed Steel Suspension Bridge crossing the river with shadow, deck, diagonal cables & tower pylons
                val bridgeY = (worldScrollY % 420f) - 40f
                val bridgePhase = (bridgeY - worldScrollY) * 0.011f
                val bridgeCx = WORLD_WIDTH * 0.56f + sin(bridgePhase) * 70f + cos(bridgePhase * 0.45f) * 24f
                drawRect(
                    color = Color.Black.copy(alpha = 0.35f),
                    topLeft = Offset(bridgeCx - 54f + shakeX + 6f, bridgeY - 12f + shakeY + 10f),
                    size = Size(108f, 26f),
                )
                drawRect(
                    color = Color(0xFF334155),
                    topLeft = Offset(bridgeCx - 54f + shakeX, bridgeY - 13f + shakeY),
                    size = Size(108f, 26f),
                )
                drawRect(
                    color = Color(0xFF94A3B8),
                    topLeft = Offset(bridgeCx - 54f + shakeX, bridgeY - 9f + shakeY),
                    size = Size(108f, 18f),
                )
                drawLine(
                    color = Color(0xFFFDE047).copy(alpha = 0.85f),
                    start = Offset(bridgeCx - 50f + shakeX, bridgeY + shakeY),
                    end = Offset(bridgeCx + 50f + shakeX, bridgeY + shakeY),
                    strokeWidth = 2f,
                )
                val beaconPulse = 0.45f + 0.55f * sin(animClock * 7f)
                for (pxOff in bridgePylonOffsets) {
                    val pylonX = bridgeCx + pxOff + shakeX
                    drawLine(
                        color = Color(0xFFCBD5E1).copy(alpha = 0.52f),
                        start = Offset(pylonX, bridgeY - 15f + shakeY),
                        end = Offset(bridgeCx + pxOff * 1.9f + shakeX, bridgeY - 6f + shakeY),
                        strokeWidth = 1.1f,
                    )
                    drawLine(
                        color = Color(0xFFCBD5E1).copy(alpha = 0.52f),
                        start = Offset(pylonX, bridgeY + 15f + shakeY),
                        end = Offset(bridgeCx + pxOff * 1.9f + shakeX, bridgeY + 6f + shakeY),
                        strokeWidth = 1.1f,
                    )
                    drawRect(
                        color = Color(0xFFCBD5E1),
                        topLeft = Offset(pylonX - 3f, bridgeY - 16f + shakeY),
                        size = Size(6f, 32f),
                    )
                    drawCircle(
                        color = Color(0xFFFF1744).copy(alpha = beaconPulse),
                        radius = 2.4f,
                        center = Offset(pylonX, bridgeY - 14f + shakeY),
                    )
                }

                // Sonic Wings Special-inspired 2x HD multi-canopy trees, pines, airbases, clearings & lagoons
                for (prop in groundProps) {
                    val py = prop.y + shakeY * 0.8f
                    val riverPhase = (prop.y - worldScrollY) * 0.011f
                    val riverCenter = WORLD_WIDTH * 0.56f + sin(riverPhase) * 70f + cos(riverPhase * 0.45f) * 24f
                    // Keep forest trees & outposts naturally flanking the river & dirt road rather than sitting mid-stream
                    var px = prop.x + shakeX * 0.8f
                    if (kotlin.math.abs(px - riverCenter) < 42f) {
                        px = if (px < riverCenter) riverCenter - 46f else riverCenter + 46f
                    }
                    if (kotlin.math.abs(px - roadX) < 26f) {
                        px = if (px < roadX) roadX - 28f else roadX + 30f
                    }
                    px = px.coerceIn(22f, WORLD_WIDTH - 22f)
                    val img = when (prop.kind) {
                        0, 4 -> if ((prop.width.toInt() and 1) == 0) TerrainDetailAtlas.forestBroadleaf0 else TerrainDetailAtlas.forestBroadleaf1
                        1 -> TerrainDetailAtlas.forestPineStand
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
                        filterQuality = FilterQuality.Medium,
                    )
                }
            }
            StageTheme.GOLDEN_DESERT -> {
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
                drawPath(path = ridgePath, color = Color(0xFF7C2D12).copy(alpha = 0.40f), style = ridgeOuterDesertStroke)
                drawPath(path = ridgePath, color = Color(0xFFB45309).copy(alpha = 0.28f), style = ridgeInnerDesertStroke)

                // Sweeping wind-carved sand dune ridges scrolling continuously
                var dy = -48f
                while (dy < WORLD_HEIGHT + 96f) {
                    val baseY = ((dy + worldScrollY) % (WORLD_HEIGHT + 96f)) - 48f
                    dunePath.reset()
                    var dx = 0f
                    dunePath.moveTo(0f, baseY + sin((worldScrollY - dy) * 0.02f) * 14f)
                    while (dx <= WORLD_WIDTH) {
                        val curve = sin(dx * 0.024f + dy * 0.05f) * 16f
                        dunePath.lineTo(dx + shakeX * 0.5f, baseY + curve + shakeY * 0.5f)
                        dx += 30f
                    }
                    drawPath(path = dunePath, color = Color(0xFF9A3412).copy(alpha = 0.38f), style = duneOuterStroke)
                    drawPath(path = dunePath, color = Color(0xFFFEF08A).copy(alpha = 0.48f), style = duneInnerStroke)
                    dy += 116f
                }

                // Subtle wind-swept desert sand streaks
                for (sIdx in 0..4) {
                    val sx = ((animClock * 55f + sIdx * 95f) % (WORLD_WIDTH + 80f)) - 40f
                    val sy = ((worldScrollY * 0.5f + sIdx * 130f) % WORLD_HEIGHT)
                    drawLine(
                        color = Color(0xFFFEF3C7).copy(alpha = 0.24f),
                        start = Offset(sx, sy),
                        end = Offset(sx + 48f, sy + 6f),
                        strokeWidth = 2f,
                        cap = StrokeCap.Round,
                    )
                }

                // Desert highway strip + parallel oil pipeline
                val roadX = WORLD_WIDTH * 0.72f + shakeX * 0.7f
                drawLine(
                    color = Color(0xFF94A3B8).copy(alpha = 0.65f),
                    start = Offset(roadX + 34f, 0f),
                    end = Offset(roadX + 34f, WORLD_HEIGHT),
                    strokeWidth = 4f,
                )
                drawRect(
                    color = Color(0xFF44403C).copy(alpha = 0.55f),
                    topLeft = Offset(roadX - 24f, 0f),
                    size = Size(48f, WORLD_HEIGHT),
                )
                drawRect(
                    color = Color(0xFF57534E).copy(alpha = 0.85f),
                    topLeft = Offset(roadX - 20f, 0f),
                    size = Size(40f, WORLD_HEIGHT),
                )
                drawRect(
                    color = Color(0xFFFDE047).copy(alpha = 0.55f),
                    topLeft = Offset(roadX - 20f, 0f),
                    size = Size(2f, WORLD_HEIGHT),
                )
                drawRect(
                    color = Color(0xFFFDE047).copy(alpha = 0.55f),
                    topLeft = Offset(roadX + 18f, 0f),
                    size = Size(2f, WORLD_HEIGHT),
                )
                var dashY = scrollOffset - 48f
                while (dashY < WORLD_HEIGHT + 48f) {
                    drawRect(
                        color = Color(0xFFFEF08A).copy(alpha = 0.88f),
                        topLeft = Offset(roadX - 1.5f, dashY),
                        size = Size(3f, 18f),
                    )
                    dashY += 48f
                }

                // Desert Forward Base Helipad + Refinery Flare Stack + Highway Sign Gantry
                val padY = (worldScrollY % 480f) - 60f
                drawRoundRect(
                    color = Color(0xFF44403C),
                    topLeft = Offset(roadX - 62f, padY - 26f),
                    size = Size(38f, 52f),
                    cornerRadius = CornerRadius(4f, 4f),
                )
                drawCircle(
                    color = Color(0xFFFACC15).copy(alpha = 0.85f),
                    radius = 11f,
                    center = Offset(roadX - 43f, padY + 3f),
                    style = stroke20,
                )
                drawCircle(color = Color(0xFFCBD5E1), radius = 5f, center = Offset(roadX - 51f, padY - 15f))
                drawCircle(color = Color(0xFFCBD5E1), radius = 5f, center = Offset(roadX - 35f, padY - 15f))
                // Refinery flare flame on pipeline side
                val flarePulse = 4.5f + 2.2f * sin(animClock * 16f)
                drawCircle(color = Color(0xFF334155), radius = 7f, center = Offset(roadX + 34f, padY))
                drawCircle(color = Color(0xFFFF5722).copy(alpha = 0.8f), radius = flarePulse, center = Offset(roadX + 34f, padY - 2f))
                drawCircle(color = Color(0xFFFFEA00), radius = flarePulse * 0.5f, center = Offset(roadX + 34f, padY - 2f))
                // Highway overhead gantry
                drawRect(color = Color(0xFF1E293B), topLeft = Offset(roadX - 24f, padY + 95f), size = Size(48f, 7f))
                drawRect(color = Color(0xFF15803D), topLeft = Offset(roadX - 14f, padY + 94f), size = Size(28f, 8f))

                for (prop in groundProps) {
                    var px = prop.x + shakeX * 0.8f
                    val py = prop.y + shakeY * 0.8f
                    // Keep desert mesas, oases, refineries & bunkers beside the highway asphalt strip
                    if (kotlin.math.abs(px - roadX) < 42f) {
                        px = if (px < roadX) roadX - 46f else roadX + 48f
                    }
                    px = px.coerceIn(24f, WORLD_WIDTH - 24f)
                    val img = when (prop.kind) {
                        0 -> TerrainDetailAtlas.desertMesa
                        1 -> TerrainDetailAtlas.desertOasis
                        2 -> TerrainDetailAtlas.desertRefinery
                        3, 4 -> TerrainDetailAtlas.desertDunes
                        else -> TerrainDetailAtlas.desertBunker
                    }
                    val drawW = (prop.width * 1.14f).roundToInt().coerceIn(60, 118)
                    val drawH = (prop.height * 0.96f).roundToInt().coerceIn(52, 100)
                    drawImage(
                        image = img,
                        dstOffset = IntOffset((px - drawW * 0.5f).roundToInt(), (py - drawH * 0.5f).roundToInt()),
                        dstSize = IntSize(drawW, drawH),
                        filterQuality = FilterQuality.Medium,
                    )
                }
            }
            StageTheme.CRIMSON_CITADEL -> {
                // Far parallax sub-deck steel trusses (0.42x scroll speed)
                val subScroll = (worldScrollY * 0.42f) % 128f - 64f
                var subY = subScroll
                while (subY < WORLD_HEIGHT + 64f) {
                    drawRect(
                        color = Color(0xFF0F172A).copy(alpha = 0.55f),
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

                // Armored Citadel Deck Plates & Rivets (zero-allocation citadelRivetXs)
                var gy = scrollOffset - 64f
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

                // Winding glowing molten magma river + pulsing bubbles
                riverBankPath.reset()
                riverPath.reset()
                val stepY = 24f
                var ry = -stepY
                var started = false
                while (ry <= WORLD_HEIGHT + stepY) {
                    val phase = (ry - worldScrollY) * 0.013f
                    val centerX = WORLD_WIDTH * 0.48f + sin(phase) * 68f
                    if (!started) {
                        riverBankPath.moveTo(centerX, ry)
                        riverPath.moveTo(centerX, ry)
                        started = true
                    } else {
                        riverBankPath.lineTo(centerX + shakeX * 0.6f, ry + shakeY * 0.6f)
                        riverPath.lineTo(centerX + shakeX * 0.6f, ry + shakeY * 0.6f)
                    }
                    ry += stepY
                }
                drawPath(path = riverBankPath, color = Color(0xFFDC2626).copy(alpha = 0.72f), style = magmaOuterStroke)
                drawPath(path = riverBankPath, color = Color(0xFFF97316).copy(alpha = 0.88f), style = magmaMidStroke)
                drawPath(path = riverPath, color = Color(0xFFFDE047).copy(alpha = 0.94f), style = magmaCoreStroke)

                var my = (scrollOffset * 1.1f) % 60f - 30f
                while (my < WORLD_HEIGHT + 30f) {
                    val phase = (my - worldScrollY) * 0.013f
                    val mx = WORLD_WIDTH * 0.48f + sin(phase) * 68f
                    val bubbleR = 3.5f + 2f * sin(animClock * 7f + my * 0.05f)
                    drawCircle(color = Color.White.copy(alpha = 0.75f), radius = bubbleR, center = Offset(mx + shakeX, my + shakeY))
                    my += 60f
                }

                // Steel Bastion Gantry Bridge with hazard chevron stripes & reactor pylons
                val gantryY = (worldScrollY % 380f) - 50f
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

                for (prop in groundProps) {
                    var px = prop.x + shakeX * 0.8f
                    val py = prop.y + shakeY * 0.8f
                    val magmaPhase = (prop.y - worldScrollY) * 0.013f
                    val magmaCenter = WORLD_WIDTH * 0.48f + sin(magmaPhase) * 68f
                    // Keep fortified bastion decks & silos on the solid armor flanks beside the magma river
                    if (prop.kind != 1 && kotlin.math.abs(px - magmaCenter) < 42f) {
                        px = if (px < magmaCenter) magmaCenter - 46f else magmaCenter + 46f
                    }
                    px = px.coerceIn(24f, WORLD_WIDTH - 24f)
                    val img = when (prop.kind) {
                        0, 4 -> TerrainDetailAtlas.citadelReactor
                        1 -> TerrainDetailAtlas.citadelVolcano
                        2 -> TerrainDetailAtlas.citadelSilo
                        else -> TerrainDetailAtlas.citadelPylon
                    }
                    val drawW = (prop.width * 1.12f).roundToInt().coerceIn(60, 112)
                    val drawH = (prop.height * 0.94f).roundToInt().coerceIn(54, 98)
                    drawImage(
                        image = img,
                        dstOffset = IntOffset((px - drawW * 0.5f).roundToInt(), (py - drawH * 0.5f).roundToInt()),
                        dstSize = IntSize(drawW, drawH),
                        filterQuality = FilterQuality.Medium,
                    )
                    if (prop.kind == 1 || prop.kind == 3 || prop.kind == 5) {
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
                filterQuality = FilterQuality.Low,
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
            filterQuality = FilterQuality.None,
        )
    }

    private fun DrawScope.drawGroundEnemies(shakeX: Float, shakeY: Float) {
        for (ge in groundEnemies) {
            if (ge.y < -30f || ge.y > WORLD_HEIGHT + 30f) continue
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

        // Active Energy Shield Barrier Aura
        if (player.shield > 0) {
            val shieldRatio = (player.shield.toFloat() / jetType.maxShield.toFloat()).coerceIn(0.2f, 1f)
            val shieldColor = if (player.shield == 1) Color(0xFFFFB300) else Color(0xFF00E5FF)
            val shimmer = 0.22f + 0.12f * sin(animClock * 9f)
            drawCircle(
                color = shieldColor.copy(alpha = shimmer * shieldRatio),
                radius = 25.5f,
                center = Offset(player.x + shakeX, player.y + shakeY),
            )
            drawCircle(
                color = shieldColor.copy(alpha = 0.62f * shieldRatio + 0.18f),
                radius = 25.5f,
                center = Offset(player.x + shakeX, player.y + shakeY),
                style = stroke18,
            )
        }

        // Subtle energy charge halo when signature special move is ready
        if (specialMoveCooldown <= 0f) {
            val readyPulse = 0.35f + 0.25f * sin(animClock * 6f)
            drawCircle(
                color = jetType.accentColor.copy(alpha = readyPulse * 0.34f),
                radius = 29f,
                center = Offset(player.x + shakeX, player.y + shakeY),
                style = stroke16,
            )
        }

        // Wingman Option Pods unlocked at Power Level >= 3 (classic Genesis shmup flanking bits)
        if (player.powerLevel >= 3) {
            val podBob = sin(animClock * 8f) * 3f
            for (wingOff in wingmanOffsets) {
                val podX = player.x + wingOff * 0.68f + shakeX
                val podY = player.y + 8f + podBob + shakeY
                drawCircle(color = jetType.accentColor.copy(alpha = 0.30f), radius = 8.5f, center = Offset(podX, podY))
                drawCircle(color = Color(0xFF1E293B), radius = 5.5f, center = Offset(podX, podY))
                drawCircle(color = jetType.bulletColor, radius = 3.2f, center = Offset(podX, podY))
                drawCircle(color = Color.White, radius = 1.5f, center = Offset(podX, podY - 1f))
            }
        }

        // Wingtip vapor contrails (multi-segment ribbon)
        val trailAlpha = if (player.bankTilt != 0) 0.58f else 0.30f
        val trailLen = 28f + sin(animClock * 24f) * 5f
        drawLine(
            color = jetType.accentColor.copy(alpha = trailAlpha),
            start = Offset(player.x - 19f + shakeX, player.y + 10f + shakeY),
            end = Offset(player.x - 21f + shakeX, player.y + 10f + trailLen + shakeY),
            strokeWidth = 2.0f,
        )
        drawLine(
            color = jetType.accentColor.copy(alpha = trailAlpha),
            start = Offset(player.x + 19f + shakeX, player.y + 10f + shakeY),
            end = Offset(player.x + 21f + shakeX, player.y + 10f + trailLen + shakeY),
            strokeWidth = 2.0f,
        )

        // Multi-stage animated twin afterburner flames + Mach shock diamonds
        val flameLen = 14f + sin(animClock * 44f) * 5.5f
        drawOval(
            color = Color(0xFFFF5722).copy(alpha = 0.48f),
            topLeft = Offset(player.x - 12f + shakeX, player.y + 18f + shakeY),
            size = Size(9.5f, flameLen * 1.28f),
        )
        drawOval(
            color = Color(0xFFFF5722).copy(alpha = 0.48f),
            topLeft = Offset(player.x + 2.5f + shakeX, player.y + 18f + shakeY),
            size = Size(9.5f, flameLen * 1.28f),
        )
        drawOval(
            color = Color(0xFFFFB300).copy(alpha = 0.94f),
            topLeft = Offset(player.x - 10.2f + shakeX, player.y + 18.5f + shakeY),
            size = Size(6f, flameLen),
        )
        drawOval(
            color = Color(0xFFFFB300).copy(alpha = 0.94f),
            topLeft = Offset(player.x + 4.2f + shakeX, player.y + 18.5f + shakeY),
            size = Size(6f, flameLen),
        )
        drawOval(
            color = Color(0xFF00E5FF),
            topLeft = Offset(player.x - 8.7f + shakeX, player.y + 18.5f + shakeY),
            size = Size(3f, flameLen * 0.65f),
        )
        drawOval(
            color = Color(0xFF00E5FF),
            topLeft = Offset(player.x + 5.7f + shakeX, player.y + 18.5f + shakeY),
            size = Size(3f, flameLen * 0.65f),
        )
        drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 1.6f, center = Offset(player.x - 7.2f + shakeX, player.y + 23f + shakeY))
        drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 1.6f, center = Offset(player.x + 7.2f + shakeX, player.y + 23f + shakeY))

        val sprite = SpriteAtlas.getPlayerSprite(jetType, player.bankTilt)
        val drawSize = 54f
        drawImage(
            image = sprite.normal,
            dstOffset = IntOffset(
                (player.x - drawSize * 0.5f + shakeX).roundToInt(),
                (player.y - drawSize * 0.5f + shakeY).roundToInt(),
            ),
            dstSize = IntSize(drawSize.roundToInt(), drawSize.roundToInt()),
            filterQuality = FilterQuality.None,
        )

        // Nose + twin wing cannon muzzle flashes
        if (player.muzzleFlashTimer > 0f) {
            drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = 6.5f,
                center = Offset(player.x + shakeX, player.y - 23f + shakeY),
            )
            drawCircle(
                color = jetType.bulletColor.copy(alpha = 0.75f),
                radius = 4.2f,
                center = Offset(player.x - 11f + shakeX, player.y - 12f + shakeY),
            )
            drawCircle(
                color = jetType.bulletColor.copy(alpha = 0.75f),
                radius = 4.2f,
                center = Offset(player.x + 11f + shakeX, player.y - 12f + shakeY),
            )
        }

        // Tiny glowing shmup hitbox dot at cockpit center
        drawCircle(
            color = Color(0xFF00E5FF).copy(alpha = 0.7f),
            radius = 4.2f,
            center = Offset(player.x + shakeX, player.y + shakeY),
        )
        drawCircle(
            color = Color.White,
            radius = 2.1f,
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

        // Pre-sprite layer: animated exhaust thruster plumes (pointing upward behind downward-diving jets) & naval wakes
        val plumeFlicker = 6.5f + sin(animClock * 42f + e.id * 1.7f) * 2.8f
        when {
            e.kind == EnemyKind.FOREST_SCOUT || e.kind == EnemyKind.CITADEL_MAGMA_DRONE -> {
                drawOval(
                    color = enemyThrusterOuterColor,
                    topLeft = Offset(ex - 4f, ey - h * 0.48f - plumeFlicker),
                    size = Size(8f, plumeFlicker + 4f),
                )
                drawOval(
                    color = enemyThrusterCoreColor,
                    topLeft = Offset(ex - 2f, ey - h * 0.46f - plumeFlicker * 0.6f),
                    size = Size(4f, plumeFlicker * 0.65f + 2f),
                )
            }
            e.kind == EnemyKind.DESERT_INTERCEPTOR -> {
                for (jetOff in enemyTwinJetOffsets) {
                    drawOval(
                        color = enemyPlasmaOuterColor,
                        topLeft = Offset(ex + jetOff - 3.5f, ey - h * 0.45f - plumeFlicker),
                        size = Size(7f, plumeFlicker + 4f),
                    )
                    drawOval(
                        color = enemyCyanCoreColor,
                        topLeft = Offset(ex + jetOff - 1.8f, ey - h * 0.43f - plumeFlicker * 0.6f),
                        size = Size(3.6f, plumeFlicker * 0.6f + 2f),
                    )
                }
            }
            e.kind.isHeavyBomber -> {
                for (engOff in bomberEngineOffsets) {
                    drawOval(
                        color = enemyThrusterOuterColor,
                        topLeft = Offset(ex + engOff - 3.5f, ey - h * 0.36f - plumeFlicker * 0.9f),
                        size = Size(7f, plumeFlicker + 3f),
                    )
                }
            }
            e.kind.isAcePilot -> {
                for (jetOff in enemyTwinJetOffsets) {
                    drawOval(
                        color = enemyThrusterOuterColor,
                        topLeft = Offset(ex + jetOff - 4f, ey - h * 0.44f - plumeFlicker * 1.25f),
                        size = Size(8f, plumeFlicker * 1.25f + 4f),
                    )
                    drawOval(
                        color = enemyCyanCoreColor,
                        topLeft = Offset(ex + jetOff - 2f, ey - h * 0.42f - plumeFlicker * 0.75f),
                        size = Size(4f, plumeFlicker * 0.75f + 2f),
                    )
                }
            }
            e.kind.isGroundOrNaval -> {
                // Animated V-shaped ocean/road wake trailing behind naval/ground units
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
            e.kind.isChopperType -> Unit
        }

        val sprite = SpriteAtlas.getEnemySprite(e.kind, animFrame)
        val img = if (e.hitFlashTimer > 0f) sprite.flash else sprite.normal
        drawImage(
            image = img,
            dstOffset = IntOffset(
                (ex - w * 0.5f).roundToInt(),
                (ey - h * 0.5f).roundToInt(),
            ),
            dstSize = IntSize(w.roundToInt(), h.roundToInt()),
            filterQuality = FilterQuality.None,
        )

        // Post-sprite detail overlays: Chopper rotor wash ring, Cruiser rotating cannons, and damage bars
        if (e.kind.isChopperType) {
            val rotorY = ey - 2f
            drawCircle(
                color = rotorDiscColor,
                radius = w * 0.46f,
                center = Offset(ex, rotorY),
                style = stroke16,
            )
            val rot = animClock * 28f + e.id
            drawLine(
                color = rotorBladeGlintColor,
                start = Offset(ex - cos(rot) * w * 0.43f, rotorY - sin(rot) * w * 0.43f),
                end = Offset(ex + cos(rot) * w * 0.43f, rotorY + sin(rot) * w * 0.43f),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round,
            )
        } else if (e.kind.isGroundOrNaval) {
            val aimAng = atan2(player.y - e.y, player.x - e.x)
            val cosA = cos(aimAng) * 10f
            val sinA = sin(aimAng) * 10f
            for (tyOff in cruiserTurretOffsets) {
                val ty = ey + tyOff
                drawLine(
                    color = Color(0xFF0F172A),
                    start = Offset(ex, ty),
                    end = Offset(ex + cosA, ty + sinA),
                    strokeWidth = 3.2f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = Offset(ex, ty),
                    end = Offset(ex + cosA * 0.9f, ty + sinA * 0.9f),
                    strokeWidth = 1.6f,
                    cap = StrokeCap.Round,
                )
            }
        }

        // Sleek armor bar on multi-HP heavy enemies when damaged
        if (e.maxHp > 6 && e.hp < e.maxHp) {
            val barW = (w * 0.72f).coerceIn(22f, 48f)
            val frac = (e.hp.toFloat() / e.maxHp.toFloat()).coerceIn(0f, 1f)
            drawRect(
                color = enemyHpTrackColor,
                topLeft = Offset(ex - barW * 0.5f, ey - h * 0.56f),
                size = Size(barW, 3.2f),
            )
            drawRect(
                color = enemyHpBarColor,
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

        // Phase 2 Core Overdrive rotating plasma ring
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
        val img = if (b.hitFlashTimer > 0f) sprite.flash else sprite.normal
        val w = b.kind.width
        val h = b.kind.height
        drawImage(
            image = img,
            dstOffset = IntOffset(
                (b.x - w * 0.5f + shakeX).roundToInt(),
                (b.y - h * 0.5f + shakeY).roundToInt(),
            ),
            dstSize = IntSize(w.roundToInt(), h.roundToInt()),
            filterQuality = FilterQuality.None,
        )

        // Sub-turret glowing housings with player-tracking cannons
        for (turret in b.turrets) {
            val tx = b.x + turret.offsetX + shakeX
            val ty = b.y + turret.offsetY + shakeY
            if (!turret.isDestroyed) {
                val aimAng = atan2(player.y - (b.y + turret.offsetY), player.x - (b.x + turret.offsetX))
                val col = if (turret.hitFlashTimer > 0f) Color.White else Color(0xFFFF2A55)
                drawCircle(color = Color(0xFF0F172A), radius = 9.5f, center = Offset(tx, ty))
                drawCircle(color = col, radius = 7.5f, center = Offset(tx, ty))
                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = Offset(tx, ty),
                    end = Offset(tx + cos(aimAng) * 12f, ty + sin(aimAng) * 12f),
                    strokeWidth = 2.8f,
                    cap = StrokeCap.Round,
                )
                drawCircle(color = Color(0xFFFFD600), radius = 3.2f, center = Offset(tx, ty))
            } else {
                drawCircle(color = Color(0xFF1E293B), radius = 7f, center = Offset(tx, ty))
                drawCircle(color = Color(0xFF0F172A), radius = 4f, center = Offset(tx, ty))
            }
        }
    }

    private fun DrawScope.drawPlayerBullet(b: BulletEntity, shakeX: Float, shakeY: Float) {
        val bx = b.x + shakeX
        val by = b.y + shakeY
        when (b.kind) {
            BulletKind.PLAYER_VULCAN -> {
                drawRect(
                    color = jetType.bulletColor.copy(alpha = 0.35f),
                    topLeft = Offset(bx - 5f, by - 11f),
                    size = Size(10f, 22f),
                )
                drawRect(
                    color = jetType.bulletColor,
                    topLeft = Offset(bx - 3f, by - 9f),
                    size = Size(6f, 18f),
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset(bx - 1.5f, by - 7f),
                    size = Size(3f, 12f),
                )
            }
            BulletKind.PLAYER_LASER -> {
                drawRect(
                    color = jetType.bulletColor.copy(alpha = 0.35f),
                    topLeft = Offset(bx - 6.5f, by - 18f),
                    size = Size(13f, 36f),
                )
                drawRect(
                    color = jetType.bulletColor.copy(alpha = 0.95f),
                    topLeft = Offset(bx - 3.5f, by - 16f),
                    size = Size(7f, 32f),
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset(bx - 1.5f, by - 14f),
                    size = Size(3f, 28f),
                )
                drawCircle(color = Color.White.copy(alpha = 0.8f), radius = 3.2f, center = Offset(bx, by - 15f))
            }
            BulletKind.PLAYER_MISSILE -> {
                drawCircle(
                    color = Color(0xFFFFB300).copy(alpha = 0.42f),
                    radius = 7.5f,
                    center = Offset(bx, by + 7f),
                )
                drawRect(
                    color = Color(0xFFFFB300),
                    topLeft = Offset(bx - 2.5f, by + 4f),
                    size = Size(5f, 9f),
                )
                drawRect(
                    color = Color(0xFFF8FAFC),
                    topLeft = Offset(bx - 3f, by - 7f),
                    size = Size(6f, 12f),
                )
                drawCircle(color = Color(0xFFFF3D00), radius = 2.2f, center = Offset(bx, by - 7f))
            }
            BulletKind.PLAYER_ROCKET -> {
                drawCircle(
                    color = Color(0xFFFF7A00).copy(alpha = 0.45f),
                    radius = 9f,
                    center = Offset(bx, by + 3f),
                )
                drawCircle(
                    color = Color(0xFFFF7A00),
                    radius = 6f,
                    center = Offset(bx, by + 3f),
                )
                drawRect(
                    color = Color(0xFFFFEA00),
                    topLeft = Offset(bx - 3.5f, by - 9f),
                    size = Size(7f, 15f),
                )
            }
            else -> Unit
        }
    }

    private fun DrawScope.drawEnemyBullet(eb: BulletEntity, shakeX: Float, shakeY: Float) {
        val bx = eb.x + shakeX
        val by = eb.y + shakeY
        when (eb.kind) {
            BulletKind.ENEMY_ORB -> {
                drawCircle(color = Color(0xFFFF3D00).copy(alpha = 0.34f), radius = 9.4f, center = Offset(bx, by))
                drawCircle(color = Color(0xFFFF3D00), radius = 6.2f, center = Offset(bx, by))
                drawCircle(color = Color(0xFFFFF59D), radius = 3.2f, center = Offset(bx, by))
            }
            BulletKind.ENEMY_NEEDLE -> {
                val spd = hypot(eb.vx, eb.vy).coerceAtLeast(1f)
                val nx = eb.vx / spd
                val ny = eb.vy / spd
                drawLine(
                    color = Color(0xFFFF1744).copy(alpha = 0.72f),
                    start = Offset(bx - nx * 8f, by - ny * 8f),
                    end = Offset(bx + nx * 6f, by + ny * 6f),
                    strokeWidth = 5.5f,
                    cap = StrokeCap.Round,
                )
                drawCircle(color = Color(0xFFFF1744), radius = 5.2f, center = Offset(bx, by))
                drawCircle(color = Color.White, radius = 2.6f, center = Offset(bx, by))
            }
            BulletKind.ENEMY_RING -> {
                val rot = animClock * 10f
                drawCircle(color = Color(0xFFE040FB).copy(alpha = 0.34f), radius = 9.6f, center = Offset(bx, by))
                drawLine(
                    color = Color(0xFFF0ABFC),
                    start = Offset(bx - cos(rot) * 8f, by - sin(rot) * 8f),
                    end = Offset(bx + cos(rot) * 8f, by + sin(rot) * 8f),
                    strokeWidth = 2.2f,
                )
                drawCircle(color = Color(0xFFD500F9), radius = 6.4f, center = Offset(bx, by))
                drawCircle(color = Color.White, radius = 3.0f, center = Offset(bx, by))
            }
            BulletKind.ENEMY_PLASMA -> {
                drawCircle(color = Color(0xFF00E5FF).copy(alpha = 0.34f), radius = 9.0f, center = Offset(bx, by))
                drawCircle(color = Color(0xFF00E5FF), radius = 6.0f, center = Offset(bx, by))
                drawCircle(color = Color.White, radius = 2.8f, center = Offset(bx, by))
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
                    style = Stroke(width = 18f * fade + 4f),
                )
                drawCircle(
                    color = Color(0xFFFFD600).copy(alpha = fade * 0.85f),
                    radius = r2,
                    center = Offset(player.x + shakeX, player.y + shakeY),
                    style = Stroke(width = 10f * fade + 2f),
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
                    style = Stroke(width = 12f * fade + 2f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = fade * 0.85f),
                    radius = rInner,
                    center = Offset(WORLD_WIDTH * 0.5f + shakeX, WORLD_HEIGHT * 0.45f + shakeY),
                    style = Stroke(width = 6f * fade + 2f),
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
                    style = Stroke(width = 16f * fade + 3f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f * fade),
                    radius = (r * 0.78f).coerceAtLeast(4f),
                    center = Offset(player.x + shakeX, player.y + shakeY),
                    style = Stroke(width = 6f * fade + 1.5f),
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
                    style = Stroke(width = 8f * fade + 2f),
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
                    style = Stroke(width = 6f * fade + 2f),
                )
            }
        }
    }

    fun getFloatingTexts(): List<FloatingTextEntity> = floatingTexts
}
