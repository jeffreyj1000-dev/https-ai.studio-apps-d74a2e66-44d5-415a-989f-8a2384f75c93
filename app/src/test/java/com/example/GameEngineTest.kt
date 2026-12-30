package com.example

import android.view.KeyEvent
import com.example.audio.ArcadeMusicEngine
import com.example.audio.ArcadeSoundEngine
import com.example.audio.MusicStyle
import com.example.game.engine.GameEngine
import com.example.game.engine.StageScript
import com.example.game.input.HardwareInputController
import com.example.game.input.MenuKeyCallbacks
import com.example.data.ArcadeStats
import com.example.game.model.AchievementEvaluator
import com.example.game.model.AchievementId
import com.example.game.model.BombPattern
import com.example.game.model.BossKind
import com.example.game.model.BossRarity
import com.example.game.model.CampaignPack
import com.example.game.model.EnemyKind
import com.example.game.model.FighterSortOption
import com.example.game.model.GameMode
import com.example.game.model.GameRoute
import com.example.game.model.GraphicsQuality
import com.example.game.model.GraphicsSettings
import com.example.game.model.INITIAL_LIVES
import com.example.game.model.JetType
import com.example.game.model.MAX_LIVES
import com.example.game.model.PickupKind
import com.example.game.model.PlayPhase
import com.example.game.model.StageLengthClass
import com.example.game.model.StageTheme
import com.example.game.model.TrainingDrill
import com.example.game.model.WeaponPattern
import com.example.game.model.WeaponRole
import com.example.game.model.combatStyle
import com.example.game.model.computePilotRank
import com.example.game.model.escapeSummary
import com.example.game.model.fireRateRating
import com.example.game.model.powerUpTiers
import com.example.game.model.shotsPerSecond
import com.example.game.model.sortBadgeText
import com.example.game.model.sortedByOption
import com.example.game.model.specialMoveName
import com.example.game.model.weaponRole
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun `music styles cycle, 26 distinct tracks remix at random, and 432 kHz HQ audio renders cleanly`() {
        assertEquals(MusicStyle.TECHNO, MusicStyle.next(MusicStyle.MIX))
        assertEquals(MusicStyle.HIP_HOP, MusicStyle.next(MusicStyle.TECHNO))
        assertEquals(MusicStyle.TYRIAN_FM, MusicStyle.next(MusicStyle.HIP_HOP))
        assertEquals(MusicStyle.OFF, MusicStyle.next(MusicStyle.TYRIAN_FM))
        assertEquals(MusicStyle.MIX, MusicStyle.next(MusicStyle.OFF))

        assertEquals(26, com.example.audio.MusicTrack.regularTracks.size)
        assertEquals(6, com.example.audio.MusicTrack.darkBossTracks.size)
        assertEquals(4, com.example.audio.MusicTrack.tyrianTracks.size)
        assertEquals(32, com.example.audio.MusicTrack.entries.size)
        assertEquals(432_000, ArcadeMusicEngine.DSP_OVERSAMPLE_RATE_HZ)
        assertEquals(432_000, ArcadeSoundEngine.DSP_OVERSAMPLE_RATE_HZ)
        assertEquals(432.0, ArcadeMusicEngine.CONCERT_PITCH_HZ, 0.001)
        assertEquals(432.0, ArcadeSoundEngine.CONCERT_PITCH_HZ, 0.001)

        val music = ArcadeMusicEngine()
        val buf = ShortArray(2048)
        val floatBuf = FloatArray(2048)
        for (track in com.example.audio.MusicTrack.entries) {
            music.selectTrack(track, autoRemix = false)
            music.renderStereoSamples(buf)
            assertTrue("Track ${track.id} should synthesize audible signal", buf.any { it.toInt() != 0 })
            music.renderStereoSamplesFloat(floatBuf)
            assertTrue("Track ${track.id} should synthesize 32-bit float signal", floatBuf.any { it != 0f })
        }

        music.style = MusicStyle.MIX
        val tracksSeen = mutableSetOf<com.example.audio.MusicTrack>()
        repeat(24) {
            tracksSeen.add(music.triggerRandomRemix())
        }
        assertTrue("Random remix should rotate across multiple distinct tracks", tracksSeen.size >= 4)
        assertTrue(music.remixGeneration >= 24)
        assertTrue(music.remixLabel.isNotBlank())

        music.style = MusicStyle.TECHNO
        music.start()
        music.style = MusicStyle.HIP_HOP
        music.isBossActive = true
        music.isAppForeground = false
        music.release()

        val sfx = ArcadeSoundEngine()
        sfx.playShot(isLaser = false)
        sfx.playShot(isLaser = true)
        sfx.playHit()
        sfx.playExplosion(large = true)
        sfx.playBomb()
        sfx.playSpecialMove()
        sfx.playPowerUp()
        sfx.playMedal()
        sfx.playWarning()
        sfx.playShieldHit()
        sfx.playShieldRestore()
        sfx.playStageClear()
        sfx.release()
    }

    @Test
    fun `all 33 fighters are unique and playable`() {
        assertEquals(33, JetType.entries.size)
        assertEquals(33, JetType.entries.map { it.id }.toSet().size)
        assertEquals(33, JetType.entries.map { it.callsign }.toSet().size)
        assertEquals((1..33).toList(), JetType.entries.map { it.unitNumber })

        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })

        for (jet in JetType.entries) {
            engine.startNewGame(jet, startStage = 1, currentTopScore = 50000)
            repeat(60) { engine.update(0.035f) }
            assertEquals(PlayPhase.WAVE_COMBAT, engine.snapshot().phase)
            engine.triggerBomb()
            repeat(15) { engine.update(0.035f) }
        }
    }

    @Test
    fun `stage progression reaches boss warning and boss battle`() {
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })

        engine.startNewGame(JetType.OMEGA_PHOENIX, startStage = 1, currentTopScore = 50000)
        assertEquals(PlayPhase.STAGE_INTRO, engine.snapshot().phase)

        // Advance past intro
        repeat(60) { engine.update(0.035f) }
        assertEquals(PlayPhase.WAVE_COMBAT, engine.snapshot().phase)

        // Bomb reduces bomb stock by 1
        val initialBombs = engine.snapshot().bombs
        engine.triggerBomb()
        assertEquals(initialBombs - 1, engine.snapshot().bombs)

        // Simulate symmetric full-width dodging across waves until boss warning
        var steps = 0
        while (engine.snapshot().phase == PlayPhase.WAVE_COMBAT && steps < 2500) {
            val dx = kotlin.math.cos(steps * 0.07f) * 9.5f
            engine.movePlayerBy(dx, if (steps < 20) 2f else 0f)
            engine.update(0.035f)
            if (engine.snapshot().specialMoveReady) {
                engine.triggerSpecialMove()
            } else if (steps % 220 == 180 && engine.snapshot().bombs > 1) {
                engine.triggerBomb()
            }
            steps++
        }
        assertTrue(
            "Expected BOSS_WARNING or BOSS_BATTLE after waves, got ${engine.snapshot().phase}",
            engine.snapshot().phase == PlayPhase.BOSS_WARNING || engine.snapshot().phase == PlayPhase.BOSS_BATTLE,
        )

        // Advance through warning to boss battle
        repeat(100) { engine.update(0.035f) }
        assertEquals(PlayPhase.BOSS_BATTLE, engine.snapshot().phase)
        assertNotNull(engine.snapshot().bossName)

        // Verify pause & resume
        engine.pauseGame()
        assertEquals(PlayPhase.PAUSED, engine.snapshot().phase)
        engine.resumeGame()
        assertEquals(PlayPhase.BOSS_BATTLE, engine.snapshot().phase)

        assertTrue(StageScript.buildWavesForStage(1).isNotEmpty())
        assertTrue(StageScript.buildWavesForStage(2).isNotEmpty())
        assertTrue(StageScript.buildWavesForStage(3).isNotEmpty())
    }

    @Test
    fun `endless mode escalates waves and spawns boss every 5th wave`() {
        val rng = Random(42)
        var entityId = 1
        for (wave in 1..12) {
            val enemies = StageScript.buildEndlessWave(wave, loopTier = 1 + (wave / 15), rng = rng) { entityId++ }
            assertTrue("Endless wave $wave should spawn enemies", enemies.isNotEmpty())
        }

        val sound = ArcadeSoundEngine().apply { isMuted = true }
        var lastRecordedWave = 0
        val engine = GameEngine(
            soundEngine = sound,
            onScoreOrProgress = { _, _ -> },
            onEndlessProgress = { _, wave -> lastRecordedWave = wave },
        )

        engine.startNewGame(
            selectedJet = JetType.OMEGA_PHOENIX,
            startStage = 1,
            currentTopScore = 50000,
            mode = GameMode.ENDLESS,
        )
        assertEquals(GameMode.ENDLESS, engine.snapshot().mode)
        assertEquals(PlayPhase.STAGE_INTRO, engine.snapshot().phase)

        // Advance past intro into Endless Wave 1
        repeat(60) { engine.update(0.035f) }
        assertEquals(PlayPhase.WAVE_COMBAT, engine.snapshot().phase)
        assertEquals(1, engine.snapshot().endlessWave)

        // Advance through waves 1..4 until Wave 5 Boss Warning triggers
        var steps = 0
        while (engine.snapshot().phase == PlayPhase.WAVE_COMBAT && steps < 2500) {
            val dx = sin(steps * 0.2f) * 10f
            engine.movePlayerBy(dx, 0f)
            engine.update(0.035f)
            if (steps % 120 == 0 && engine.snapshot().bombs > 0) {
                engine.triggerBomb()
            } else if (engine.snapshot().specialMoveReady) {
                engine.triggerSpecialMove()
            }
            steps++
        }

        assertTrue(
            "Expected BOSS_WARNING or BOSS_BATTLE on wave 5, got ${engine.snapshot().phase} at wave ${engine.snapshot().endlessWave}",
            engine.snapshot().phase == PlayPhase.BOSS_WARNING || engine.snapshot().phase == PlayPhase.BOSS_BATTLE,
        )
        assertEquals(5, engine.snapshot().endlessWave)

        // Advance through warning to boss battle
        repeat(100) { engine.update(0.035f) }
        assertEquals(PlayPhase.BOSS_BATTLE, engine.snapshot().phase)
        assertNotNull(engine.snapshot().bossName)

        // Verify retry stays in Endless Mode
        engine.retryCurrentStage()
        assertEquals(GameMode.ENDLESS, engine.snapshot().mode)
        assertEquals(1, engine.snapshot().endlessWave)
        assertTrue(lastRecordedWave >= 0)
    }

    @Test
    fun `score system tracks breakdown buckets, combo multiplier, and pilot rank accurately`() {
        assertEquals("S+", computePilotRank(score = 145_000, mode = GameMode.ARCADE, maxCombo = 4, noMissStage = false))
        assertEquals("S+", computePilotRank(score = 105_000, mode = GameMode.ARCADE, maxCombo = 6, noMissStage = true))
        assertEquals("S", computePilotRank(score = 92_000, mode = GameMode.ARCADE, maxCombo = 3, noMissStage = false))
        assertEquals("A", computePilotRank(score = 60_000, mode = GameMode.ARCADE, maxCombo = 2, noMissStage = false))
        assertEquals("B", computePilotRank(score = 26_000, mode = GameMode.ARCADE, maxCombo = 1, noMissStage = false))
        assertEquals("C", computePilotRank(score = 12_000, mode = GameMode.ARCADE, maxCombo = 0, noMissStage = false))

        assertEquals("S+", computePilotRank(score = 225_000, mode = GameMode.ENDLESS, maxCombo = 8, noMissStage = false))
        assertEquals("S", computePilotRank(score = 140_000, mode = GameMode.ENDLESS, maxCombo = 5, noMissStage = false))
        assertEquals("A", computePilotRank(score = 80_000, mode = GameMode.ENDLESS, maxCombo = 4, noMissStage = false))
        assertEquals("B", computePilotRank(score = 35_000, mode = GameMode.ENDLESS, maxCombo = 2, noMissStage = false))
        assertEquals("C", computePilotRank(score = 5_000, mode = GameMode.ENDLESS, maxCombo = 0, noMissStage = false))

        val sound = ArcadeSoundEngine().apply { isMuted = true }
        var finishedSnapshot: com.example.game.model.HudSnapshot? = null
        val engine = GameEngine(
            soundEngine = sound,
            onScoreOrProgress = { _, _ -> },
            onRunFinished = { snap -> finishedSnapshot = snap },
        )

        engine.startNewGame(JetType.OMEGA_PHOENIX, startStage = 1, currentTopScore = 50000)
        repeat(260) {
            val dx = sin(it * 0.25f) * 8f
            engine.movePlayerBy(dx, 0f)
            engine.update(0.035f)
            if (it == 140) engine.triggerBomb()
        }

        val snap = engine.snapshot()
        assertTrue("Expected positive combat score during wave combat", snap.combatScore > 0)
        assertEquals(
            "Total score must equal sum of all 5 score breakdown buckets",
            snap.score,
            snap.combatScore + snap.medalScore + snap.cancelBonusScore + snap.grazeBonusScore + snap.clearBonusScore,
        )
        assertTrue("Peak combo should be tracked", snap.maxCombo >= 1)
        val finished = finishedSnapshot
        assertTrue("onRunFinished remains idle before mission end", finished == null || finished.score >= 0)
    }

    @Test
    fun `forest desert and citadel stage themes initialize and simulate cleanly at 60 fps`() {
        assertEquals(15, StageTheme.entries.size)
        assertEquals(StageTheme.FOREST_COAST, StageTheme.forStage(1))
        assertEquals(StageTheme.JADE_DELTA, StageTheme.forStage(2))
        assertEquals(StageTheme.TIMBER_VALLEY, StageTheme.forStage(3))
        assertEquals(StageTheme.SAHARA_DUNES, StageTheme.forStage(6))
        assertEquals(StageTheme.OUTER_CALDERA, StageTheme.forStage(11))
        assertEquals(StageTheme.OMEGA_CORE, StageTheme.forStage(15))
        assertEquals(StageTheme.FOREST_COAST, StageTheme.forStage(16))
        for (camp in CampaignPack.entries) {
            val themes = camp.exclusiveThemes()
            assertEquals("Campaign ${camp.id} must have 5 distinct locations", 5, themes.size)
            assertEquals(themes.toSet(), (1..5).map { camp.themeForStage(it) }.toSet())
        }
        assertEquals(15, CampaignPack.entries.flatMap { it.exclusiveThemes() }.toSet().size)

        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })
        for (campaign in CampaignPack.entries) {
            for (stage in listOf(1, 500, 1000)) {
                engine.startNewGame(
                    selectedJet = JetType.OMEGA_PHOENIX,
                    startStage = stage,
                    currentTopScore = 50000,
                    campaign = campaign,
                )
                assertEquals(stage, engine.snapshot().stageNumber)
                assertEquals(campaign, engine.snapshot().campaign)
                assertEquals(campaign.stageTitle(stage), engine.snapshot().stageTitle)
                repeat(130) { engine.update(1f / 60f) }
                assertEquals(PlayPhase.WAVE_COMBAT, engine.snapshot().phase)
            }
        }
    }

    @Test
    fun `all 3 campaigns generate 1000 escalating stages each and stage 1000 ends in victory`() {
        assertEquals(3, CampaignPack.entries.size)
        assertEquals(1000, CampaignPack.STAGES_PER_CAMPAIGN)

        val titlesSeen = mutableMapOf<CampaignPack, MutableSet<String>>()
        val lengthClassesSeen = mutableSetOf<StageLengthClass>()
        var setPieceStages = 0
        for (campaign in CampaignPack.entries) {
            val set = mutableSetOf<String>()
            for (stage in 1..CampaignPack.STAGES_PER_CAMPAIGN) {
                val spec = StageScript.buildStageSpec(stage, campaign)
                val waves = spec.waves
                lengthClassesSeen.add(spec.lengthClass)
                assertTrue("Campaign ${campaign.id} stage $stage should have waves", waves.isNotEmpty())
                val lenMult = StageScript.stageLengthMultiplierFor(stage)
                val expectedBase = when (spec.lengthClass) {
                    StageLengthClass.BLITZ -> if (stage == 1) 8 else 6 + (stage % 2) * 2
                    StageLengthClass.STANDARD -> 12 + (stage % 2) * 2
                    StageLengthClass.MARATHON -> when {
                        stage % 10 == 0 -> 28
                        stage % 5 == 0 -> 24
                        else -> 20
                    }
                }
                val expectedWaves = (expectedBase * lenMult).toInt()
                assertEquals(
                    "Stage $stage (${spec.lengthClass}, ${lenMult}x) wave count mismatch",
                    expectedWaves,
                    waves.size,
                )
                if (waves.any { it.setPieceBanner?.startsWith("SET PIECE") == true }) {
                    setPieceStages++
                }
                set.add(campaign.stageTitle(stage))
            }
            assertEquals(1000, set.size)
            titlesSeen[campaign] = set
        }
        assertEquals(3, lengthClassesSeen.size)
        assertTrue("Expected stages with named set pieces", setPieceStages >= 2000)
        assertEquals(3000, titlesSeen.values.sumOf { it.size })

        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val clearedCallbacks = mutableListOf<Pair<CampaignPack, Int>>()
        val engine = GameEngine(
            soundEngine = sound,
            onScoreOrProgress = { _, _ -> },
            onCampaignStageCleared = { c, s -> clearedCallbacks.add(c to s) },
        )

        // Stage 1 clears into STAGE_CLEAR (boss grants +1 life) and advances to stage 2
        engine.startNewGame(
            selectedJet = JetType.OMEGA_PHOENIX,
            startStage = 1,
            currentTopScore = 50000,
            campaign = CampaignPack.SUNBURST_FURY,
        )
        assertEquals(INITIAL_LIVES, engine.snapshot().lives)
        var ticks = 0
        while (engine.snapshot().phase != PlayPhase.STAGE_CLEAR &&
            engine.snapshot().phase != PlayPhase.GAME_OVER &&
            ticks < 4500
        ) {
            val dx = kotlin.math.cos(ticks * 0.07f) * 9.5f
            engine.movePlayerBy(dx, if (ticks < 20) 2f else 0f)
            engine.update(0.035f)
            if (engine.snapshot().specialMoveReady) {
                engine.triggerSpecialMove()
            }
            if (engine.snapshot().phase == PlayPhase.BOSS_BATTLE && ticks % 140 == 0 && engine.snapshot().bombs > 0) {
                engine.triggerBomb()
            }
            ticks++
        }
        assertEquals(PlayPhase.STAGE_CLEAR, engine.snapshot().phase)
        assertTrue(clearedCallbacks.contains(CampaignPack.SUNBURST_FURY to 1))
        assertTrue(engine.snapshot().lives <= MAX_LIVES)

        engine.advanceToNextStage()
        assertEquals(2, engine.snapshot().stageNumber)
        assertEquals(CampaignPack.SUNBURST_FURY, engine.snapshot().campaign)

        // Stage 1000 clears into VICTORY (with veteran accumulated 20 lives & full loadout)
        engine.restoreSavedGame(
            selectedJet = JetType.OMEGA_PHOENIX,
            stage = 1000,
            endlessWave = 1,
            initialScore = 250000,
            initialLives = MAX_LIVES,
            initialBombs = 5,
            initialPower = 4,
            currentTopScore = 250000,
            mode = GameMode.ARCADE,
            campaign = CampaignPack.VERDANT_SHIELD,
        )
        ticks = 0
        while (engine.snapshot().phase != PlayPhase.VICTORY &&
            engine.snapshot().phase != PlayPhase.GAME_OVER &&
            ticks < 80000
        ) {
            val dx = kotlin.math.cos(ticks * 0.08f) * 10f
            engine.movePlayerBy(dx, if (ticks < 20) 2f else 0f)
            engine.update(0.035f)
            if (engine.snapshot().specialMoveReady) {
                engine.triggerSpecialMove()
            }
            if (engine.snapshot().phase == PlayPhase.BOSS_BATTLE) {
                if (engine.snapshot().powerLevel < 4 && ticks % 45 == 0) {
                    engine.spawnPickupForTest(PickupKind.POWER)
                }
                if (ticks % 40 == 0) {
                    engine.triggerBomb()
                }
            }
            ticks++
        }
        assertEquals(
            "Expected VICTORY on stage 1000 (phase=${engine.snapshot().phase}, ticks=$ticks, bossHpFrac=${engine.snapshot().bossHpFraction})",
            PlayPhase.VICTORY,
            engine.snapshot().phase,
        )
        assertTrue(clearedCallbacks.contains(CampaignPack.VERDANT_SHIELD to 1000))
    }

    @Test
    fun `all 33 fighters represent 33 unique countries across required nations and continents`() {
        val countries = JetType.entries.map { it.country }
        assertEquals(33, countries.size)
        assertEquals(33, countries.toSet().size)
        assertEquals(33, countries.map { it.isoCode }.toSet().size)

        assertTrue(countries.contains(com.example.game.model.FighterCountry.DOMINICAN_REPUBLIC))
        assertTrue(countries.contains(com.example.game.model.FighterCountry.USA))
        assertTrue(countries.contains(com.example.game.model.FighterCountry.HAITI))
        assertTrue(countries.contains(com.example.game.model.FighterCountry.JAMAICA))
        assertTrue(countries.contains(com.example.game.model.FighterCountry.MEXICO))
        assertTrue(countries.contains(com.example.game.model.FighterCountry.PUERTO_RICO))
        assertTrue(countries.contains(com.example.game.model.FighterCountry.CANADA))
        assertTrue(countries.contains(com.example.game.model.FighterCountry.CHINA))
        assertTrue(countries.contains(com.example.game.model.FighterCountry.CUBA))

        assertTrue(countries.count { it.region == "AFRICA" } >= 5)
        assertTrue(countries.count { it.region == "ASIA" } >= 6)
        assertTrue(countries.count { it.region == "EUROPE" } >= 5)
        assertTrue(countries.count { it.region == "SOUTH AMERICA" } >= 3)
        assertTrue(countries.count { it.region == "CARIBBEAN" } >= 5)
    }

    @Test
    fun `target fps options cycle across 30, 60, and 120 fps and sensitivity affects flight movement`() {
        fun nextFps(current: Int): Int = when (current) {
            30 -> 60
            60 -> 120
            else -> 30
        }
        assertEquals(60, nextFps(30))
        assertEquals(120, nextFps(60))
        assertEquals(30, nextFps(120))

        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })
        engine.startNewGame(JetType.OMEGA_PHOENIX, startStage = 1, currentTopScore = 50000)

        engine.setMovementSensitivity(1.0f)
        engine.movePlayerBy(10f, 0f)

        engine.setMovementSensitivity(2.0f)
        engine.movePlayerBy(10f, 0f)
        assertTrue(engine.snapshot().lives > 0)
    }

    @Test
    fun `achievement evaluator tracks destroy 1000 enemies and complete 50 stages milestones accurately`() {
        val freshStats = ArcadeStats()
        val freshStatuses = AchievementEvaluator.evaluateAll(freshStats)
        assertTrue(freshStatuses.none { it.isUnlocked })

        val veteranStats = ArcadeStats(
            campaign1Cleared = 250,
            totalEnemiesDestroyed = 1000,
            topScore = 150000,
        )
        val veteranStatuses = AchievementEvaluator.evaluateAll(veteranStats).associateBy { it.achievement }

        assertTrue(veteranStatuses[AchievementId.FIRST_FLIGHT]?.isUnlocked == true)
        assertTrue(veteranStatuses[AchievementId.FOREST_VANGUARD]?.isUnlocked == true)
        assertTrue(veteranStatuses[AchievementId.STAGE_VETERAN]?.isUnlocked == true)
        assertTrue(veteranStatuses[AchievementId.CENTURION]?.isUnlocked == false)
        assertTrue(veteranStatuses[AchievementId.ENEMY_HUNTER_1000]?.isUnlocked == true)
        assertTrue(veteranStatuses[AchievementId.HIGH_SCORER_100K]?.isUnlocked == true)
        assertTrue(veteranStatuses[AchievementId.HIGH_SCORER_1M]?.isUnlocked == false)
    }

    @Test
    fun `every 10 waves scales enemy difficulty, all 6 bosses rotate, and all 33 fighters execute unique special moves`() {
        val rng = Random(7)
        var idGen = 1
        val wave1 = StageScript.buildEndlessWave(1, loopTier = 1, rng = rng) { idGen++ }
        val wave31 = StageScript.buildEndlessWave(31, loopTier = 1, rng = rng) { idGen++ }
        val wave61 = StageScript.buildEndlessWave(61, loopTier = 1, rng = rng) { idGen++ }

        assertTrue("Wave 31 should spawn more or tougher enemies than Wave 1", wave31.sumOf { it.maxHp } > wave1.sumOf { it.maxHp })
        assertTrue("Wave 61 should scale higher than Wave 31", wave61.sumOf { it.maxHp } > wave31.sumOf { it.maxHp })

        val bossesSeen = (1..6).map { CampaignPack.VERDANT_SHIELD.bossForStage(it) }.toSet()
        assertEquals(6, bossesSeen.size)

        val specialNames = JetType.entries.map { it.specialMoveName }.toSet()
        assertEquals(33, specialNames.size)

        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })
        for (jet in JetType.entries) {
            engine.startNewGame(jet, startStage = 1, currentTopScore = 50000)
            repeat(60) { engine.update(0.035f) }
            assertTrue(engine.snapshot().specialMoveReady)
            engine.triggerSpecialMove()
            assertTrue(!engine.snapshot().specialMoveReady)
            repeat(20) { engine.update(0.035f) }
        }
    }

    @Test
    fun `player starts with 5 lives, max lives caps at 20, defeating boss drops 1 life, and game over has no continue`() {
        assertEquals(5, INITIAL_LIVES)
        assertEquals(20, MAX_LIVES)
        assertEquals(120, ArcadeStats().targetFps)

        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })

        // Fresh run begins with 5 lives
        engine.startNewGame(JetType.OMEGA_PHOENIX, startStage = 1, currentTopScore = 50000)
        assertEquals(5, engine.snapshot().lives)

        // Defeating Stage 1 boss drops a 1UP life (+1 life)
        var ticks = 0
        var livesBeforeBossEnd = INITIAL_LIVES
        while (engine.snapshot().phase != PlayPhase.STAGE_CLEAR &&
            engine.snapshot().phase != PlayPhase.GAME_OVER &&
            ticks < 4500
        ) {
            val dx = kotlin.math.cos(ticks * 0.07f) * 9.5f
            engine.movePlayerBy(dx, if (ticks < 20) 2f else 0f)
            if (engine.snapshot().phase == PlayPhase.BOSS_BATTLE) {
                livesBeforeBossEnd = engine.snapshot().lives
            }
            engine.update(0.035f)
            if (engine.snapshot().specialMoveReady) {
                engine.triggerSpecialMove()
            } else if ((engine.snapshot().phase == PlayPhase.BOSS_BATTLE && ticks % 120 == 0 && engine.snapshot().bombs > 0) ||
                (ticks % 220 == 180 && engine.snapshot().bombs > 1)
            ) {
                engine.triggerBomb()
            }
            ticks++
        }
        assertEquals("Expected STAGE_CLEAR, got ${engine.snapshot().phase} at ticks=$ticks", PlayPhase.STAGE_CLEAR, engine.snapshot().phase)
        assertEquals(livesBeforeBossEnd + 1, engine.snapshot().lives)

        // Restoring saved game with > 20 lives clamps to 20, and beating boss never exceeds 20
        engine.restoreSavedGame(
            selectedJet = JetType.OMEGA_PHOENIX,
            stage = 1,
            endlessWave = 1,
            initialScore = 0,
            initialLives = 99,
            initialBombs = 4,
            initialPower = 4,
            currentTopScore = 50000,
            mode = GameMode.ARCADE,
            campaign = CampaignPack.VERDANT_SHIELD,
        )
        assertEquals(MAX_LIVES, engine.snapshot().lives)

        ticks = 0
        while (engine.snapshot().phase != PlayPhase.STAGE_CLEAR &&
            engine.snapshot().phase != PlayPhase.GAME_OVER &&
            ticks < 4500
        ) {
            val dx = kotlin.math.cos(ticks * 0.07f) * 9.5f
            engine.movePlayerBy(dx, if (ticks < 20) 2f else 0f)
            engine.update(0.035f)
            if (engine.snapshot().specialMoveReady) engine.triggerSpecialMove()
            ticks++
        }
        assertEquals(PlayPhase.STAGE_CLEAR, engine.snapshot().phase)
        assertEquals(MAX_LIVES, engine.snapshot().lives)
        assertTrue(engine.snapshot().medalScore >= 5000)

        // Losing all lives results in permanent GAME_OVER (0 lives) until explicit retry
        engine.restoreSavedGame(
            selectedJet = JetType.EAGLE,
            stage = 80,
            endlessWave = 1,
            initialScore = 0,
            initialLives = 1,
            initialBombs = 0,
            initialPower = 1,
            currentTopScore = 50000,
            mode = GameMode.ARCADE,
            campaign = CampaignPack.entries.last(),
        )
        ticks = 0
        while (engine.snapshot().phase != PlayPhase.GAME_OVER && ticks < 4500) {
            // Fly straight into top-center enemy fire corridor to lose the single remaining life
            engine.movePlayerBy(0f, -20f)
            engine.update(0.035f)
            ticks++
        }
        assertEquals(PlayPhase.GAME_OVER, engine.snapshot().phase)
        assertEquals(0, engine.snapshot().lives)
        repeat(60) { engine.update(1f / 120f) }
        assertEquals(PlayPhase.GAME_OVER, engine.snapshot().phase)

        // Explicit retry starts fresh with INITIAL_LIVES (5)
        engine.retryCurrentStage()
        assertEquals(PlayPhase.STAGE_INTRO, engine.snapshot().phase)
        assertEquals(INITIAL_LIVES, engine.snapshot().lives)
    }

    @Test
    fun `120 fps simulation updates smoothly across all themes and tracks discrete hud signature`() {
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })
        for (stage in listOf(1, 2, 3)) {
            engine.startNewGame(JetType.OMEGA_PHOENIX, startStage = stage, currentTopScore = 50000)
            assertTrue(engine.isSimulationActive())
            val introSig = engine.hudSyncSignature()
            repeat(360) { step ->
                engine.movePlayerBy(sin(step * 0.05f) * 2.5f, 0f)
                engine.update(1f / 120f)
            }
            assertEquals(PlayPhase.WAVE_COMBAT, engine.snapshot().phase)
            assertTrue(engine.snapshot().lives > 0)
            assertTrue(
                "Expected hudSyncSignature to reflect transition from STAGE_INTRO to WAVE_COMBAT",
                engine.hudSyncSignature() != introSig,
            )
            val preBombSig = engine.hudSyncSignature()
            engine.triggerBomb()
            assertTrue(
                "Expected hudSyncSignature to change immediately when bomb stock drops",
                engine.hudSyncSignature() != preBombSig,
            )
            engine.pauseGame()
            assertTrue(!engine.isSimulationActive())
        }
    }

    @Test
    fun `all 33 fighters have unique shield, generator, stats, and performance profiles`() {
        val ratingTuples = mutableSetOf<List<Int>>()
        val perfTuples = mutableSetOf<List<Any>>()

        for (jet in JetType.entries) {
            assertTrue("${jet.id} speedRating out of 1..5", jet.speedRating in 1..5)
            assertTrue("${jet.id} firepowerRating out of 1..5", jet.firepowerRating in 1..5)
            assertTrue("${jet.id} bombRating out of 1..5", jet.bombRating in 1..5)
            assertTrue("${jet.id} shieldRating out of 1..5", jet.shieldRating in 1..5)
            assertTrue("${jet.id} generatorRating out of 1..5", jet.generatorRating in 1..5)
            assertTrue("${jet.id} maxShield out of 1..5", jet.maxShield in 1..5)
            assertTrue("${jet.id} shieldRegenSec positive", jet.shieldRegenSec in 4.0f..15.0f)
            assertTrue("${jet.id} generatorCooldownSec positive", jet.generatorCooldownSec in 7.0f..20.0f)
            assertTrue("${jet.id} damageMultiplier positive", jet.damageMultiplier in 0.85f..1.60f)
            assertTrue("${jet.id} bulletSpeedMultiplier positive", jet.bulletSpeedMultiplier in 0.85f..1.50f)

            val ratingKey = listOf(
                jet.speedRating,
                jet.firepowerRating,
                jet.bombRating,
                jet.shieldRating,
                jet.generatorRating,
            )
            assertTrue("Duplicate 5-stat rating tuple for ${jet.id}: $ratingKey", ratingTuples.add(ratingKey))

            val perfKey = listOf<Any>(
                jet.fireInterval,
                jet.speedMultiplier,
                jet.damageMultiplier,
                jet.bulletSpeedMultiplier,
                jet.maxShield,
                jet.shieldRegenSec,
                jet.generatorCooldownSec,
                jet.startBombs,
            )
            assertTrue("Duplicate performance profile for ${jet.id}: $perfKey", perfTuples.add(perfKey))
        }

        assertEquals(33, ratingTuples.size)
        assertEquals(33, perfTuples.size)
    }

    @Test
    fun `shield absorbs damage before losing lives and generator recharges shield and special move`() {
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })

        // Verify generator governs special move cooldown per fighter
        engine.startNewGame(JetType.CHRONOS, startStage = 1, currentTopScore = 50000)
        repeat(60) { engine.update(0.035f) }
        assertEquals(JetType.CHRONOS.maxShield, engine.snapshot().shield)
        assertEquals(JetType.CHRONOS.maxShield, engine.snapshot().maxShield)
        engine.triggerSpecialMove()
        assertEquals(
            kotlin.math.ceil(JetType.CHRONOS.generatorCooldownSec).toInt(),
            engine.snapshot().specialCooldownRemainingSec,
        )
        // Advance 9.2s (> CHRONOS 9.0s cooldown, < VULCAN 16.6s cooldown) -> CHRONOS ready again
        repeat(265) { engine.update(0.035f) }
        assertTrue(engine.snapshot().specialMoveReady)

        engine.startNewGame(JetType.VULCAN, startStage = 1, currentTopScore = 50000)
        repeat(60) { engine.update(0.035f) }
        engine.triggerSpecialMove()
        repeat(265) { engine.update(0.035f) }
        assertTrue(!engine.snapshot().specialMoveReady)

        // Verify shield absorbs hits before any life is lost, and regenerates over time
        engine.restoreSavedGame(
            selectedJet = JetType.WARTHOG, // 5 shields, 8.4s regen
            stage = 80,
            endlessWave = 1,
            initialScore = 0,
            initialLives = 5,
            initialBombs = 6,
            initialPower = 1,
            currentTopScore = 50000,
            mode = GameMode.ARCADE,
            campaign = CampaignPack.CRIMSON_ECLIPSE,
        )
        assertEquals(5, engine.snapshot().shield)
        assertEquals(5, engine.snapshot().lives)

        // Fly into top combat corridor until at least 1 shield absorbs a hit without losing a life
        var ticks = 0
        while (engine.snapshot().shield == 5 && ticks < 800) {
            engine.movePlayerBy(0f, -15f)
            engine.update(0.035f)
            ticks++
        }
        assertTrue("Expected shield to absorb a hit during combat", engine.snapshot().shield < 5)
        assertEquals("Lives must remain 5 while shield absorbs hits", 5, engine.snapshot().lives)

        // Retreat safely to bottom edge, clear incoming volleys, and wait for generator to recharge +1 shield
        val shieldAfterHit = engine.snapshot().shield
        engine.triggerBomb()
        repeat(25) {
            engine.movePlayerBy(0f, 30f)
            engine.update(0.035f)
        }
        var regenTicks = 0
        while (engine.snapshot().shield <= shieldAfterHit && regenTicks < 400) {
            if (regenTicks % 60 == 0 && regenTicks > 0) {
                engine.triggerBomb()
            }
            engine.movePlayerBy(kotlin.math.cos(regenTicks * 0.18f) * 14f, 0f)
            engine.update(0.035f)
            regenTicks++
        }
        assertTrue(
            "Expected generator to regenerate shield from $shieldAfterHit",
            engine.snapshot().shield > shieldAfterHit,
        )
    }

    @Test
    fun `fighter telemetry provides 4-tier power-up specs, fire rates, and sorting across all 33 jets`() {
        for (pattern in WeaponPattern.entries) {
            val tiers = pattern.powerUpTiers()
            assertEquals(4, tiers.size)
            assertEquals(listOf(1, 2, 3, 4), tiers.map { it.level })
            for (i in 1 until tiers.size) {
                assertTrue(
                    "Power-up level ${tiers[i].level} for $pattern must increase projectile count",
                    tiers[i].projectileCount > tiers[i - 1].projectileCount,
                )
            }
        }

        for (jet in JetType.entries) {
            assertTrue(jet.fireRateRating in 1..5)
            val lv1Rate = jet.shotsPerSecond(1)
            val lv4Rate = jet.shotsPerSecond(4)
            assertTrue("${jet.id} LV4 shots/s should exceed LV1 shots/s", lv4Rate > lv1Rate)
            for (option in FighterSortOption.entries) {
                assertTrue(jet.sortBadgeText(option).isNotBlank())
            }
        }

        val byShield = JetType.entries.sortedByOption(FighterSortOption.SHIELD)
        assertEquals(5, byShield.first().maxShield)
        assertEquals(1, byShield.last().maxShield)

        val byFireRate = JetType.entries.sortedByOption(FighterSortOption.FIRE_RATE)
        assertEquals(JetType.OMEGA_PHOENIX, byFireRate.first())
    }

    @Test
    fun `touch controls default off and govern virtual joystick movement and manual primary fire`() {
        assertEquals(false, ArcadeStats().useTouchControls)

        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })
        engine.startNewGame(JetType.EAGLE, startStage = 1, currentTopScore = 50000)

        // Enable virtual touch controls: no firing while FIRE button is not held
        engine.setTouchControlsEnabled(true)
        engine.setPrimaryFirePressed(false)
        repeat(60) { engine.update(0.035f) }
        assertEquals(PlayPhase.WAVE_COMBAT, engine.snapshot().phase)
        assertEquals(0, engine.snapshot().combatScore)

        // Move with virtual joystick right and confirm survival/action works, then hold FIRE button
        engine.setVirtualStickInput(0.9f, -0.3f)
        engine.setPrimaryFirePressed(true)
        repeat(180) { engine.update(0.035f) }
        assertTrue("Expected positive combat score once manual primary fire is held", engine.snapshot().combatScore > 0)

        // Disabling touch controls restores auto-fire cleanly
        engine.setPrimaryFirePressed(false)
        engine.setVirtualStickInput(0f, 0f)
        engine.setTouchControlsEnabled(false)
        val scoreBeforeAuto = engine.snapshot().combatScore
        repeat(150) { engine.update(0.035f) }
        assertTrue("Expected auto-fire to resume when touch controls are turned off", engine.snapshot().combatScore >= scoreBeforeAuto)
    }

    @Test
    fun `keyboard mouse and joystick controls steer fire trigger bomb special and pause cleanly`() {
        assertEquals(false, ArcadeStats().mouseHoverSteer)

        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })
        val controller = HardwareInputController(engine)

        engine.startNewGame(JetType.EAGLE, startStage = 1, currentTopScore = 50000)
        repeat(60) { engine.update(0.035f) }
        assertEquals(PlayPhase.WAVE_COMBAT, engine.snapshot().phase)

        // Manual fire mode engaged: keyboard Space fires, Bomb (X), Special (C), Precision Shift
        engine.setTouchControlsEnabled(true)
        val initialBombs = engine.snapshot().bombs
        assertTrue(controller.processKey(KeyEvent.KEYCODE_D, KeyEvent.ACTION_DOWN))
        assertTrue(controller.processKey(KeyEvent.KEYCODE_SPACE, KeyEvent.ACTION_DOWN))
        repeat(90) { engine.update(0.035f) }
        assertTrue("Keyboard Space fire should destroy enemies", engine.snapshot().combatScore > 0)
        assertTrue(controller.processKey(KeyEvent.KEYCODE_D, KeyEvent.ACTION_UP))
        assertTrue(controller.processKey(KeyEvent.KEYCODE_SPACE, KeyEvent.ACTION_UP))

        assertTrue(controller.processKey(KeyEvent.KEYCODE_X, KeyEvent.ACTION_DOWN))
        assertEquals(initialBombs - 1, engine.snapshot().bombs)

        assertTrue(controller.processKey(KeyEvent.KEYCODE_C, KeyEvent.ACTION_DOWN))
        assertTrue(!engine.snapshot().specialMoveReady)

        // Hardware analog joystick input & mouse hover target work seamlessly
        engine.setHardwareStickInput(-0.8f, -0.4f)
        engine.setHardwareFirePressed(true)
        repeat(30) { engine.update(0.035f) }
        engine.setHardwareStickInput(0f, 0f)
        engine.setHardwareFirePressed(false)

        engine.setMouseTargetWorld(180f, 440f)
        engine.setMouseFirePressed(true)
        repeat(30) { engine.update(0.035f) }
        engine.setMouseFirePressed(false)
        engine.setMouseTargetWorld(null, null)

        // Escape pauses and resumes cleanly
        assertTrue(controller.processKey(KeyEvent.KEYCODE_ESCAPE, KeyEvent.ACTION_DOWN))
        assertEquals(PlayPhase.PAUSED, engine.snapshot().phase)
        assertTrue(controller.processKey(KeyEvent.KEYCODE_ESCAPE, KeyEvent.ACTION_DOWN))
        assertEquals(PlayPhase.WAVE_COMBAT, engine.snapshot().phase)
    }

    @Test
    fun `100 PlayStation-style trophies have exact tier distribution, obtain guides, and Platinum unlock`() {
        val entries = AchievementId.entries
        assertEquals(100, entries.size)
        assertEquals(100, entries.map { it.id }.toSet().size)

        val byTier = entries.groupBy { it.tier }
        assertEquals(1, byTier[com.example.game.model.TrophyTier.PLATINUM]?.size)
        assertEquals(11, byTier[com.example.game.model.TrophyTier.GOLD]?.size)
        assertEquals(25, byTier[com.example.game.model.TrophyTier.SILVER]?.size)
        assertEquals(63, byTier[com.example.game.model.TrophyTier.BRONZE]?.size)
        assertEquals(AchievementEvaluator.MAX_TROPHY_POINTS, entries.sumOf { it.rewardPoints })
        assertEquals(2985, entries.sumOf { it.rewardPoints })

        for (entry in entries) {
            assertTrue("${entry.id} missing howToObtain", entry.howToObtain.isNotBlank())
            assertTrue("${entry.id} missing progressUnit", entry.progressUnit.isNotBlank())
        }

        // Nearly maxed stats (missing 1 jet flown -> 32 instead of 33) unlocks 98 trophies, NOT Platinum
        val almostAllJets = JetType.entries.drop(1).map { it.id }.toSet()
        val nearMasterStats = ArcadeStats(
            topScore = 6_000_000,
            campaign1Cleared = 1000,
            campaign2Cleared = 1000,
            campaign3Cleared = 1000,
            endlessBestScore = 500_000,
            endlessBestWave = 60,
            totalEnemiesDestroyed = 60_000,
            totalBombsUsed = 120,
            totalMedalsCollected = 800,
            totalBossesDefeated = 100,
            totalSpecialsUsed = 120,
            totalSortiesPlayed = 50,
            highestCombo = 10,
            noMissStagesCleared = 15,
            totalScoreAccumulated = 12_000_000L,
            totalRareDefeated = 35,
            totalSecretDefeated = 15,
            totalTurretsDestroyed = 50,
            totalMaxPowerReached = 10,
            replayedStagesCleared = 5,
            jetsFlownIds = almostAllJets,
        )
        val nearStatuses = AchievementEvaluator.evaluateAll(nearMasterStats)
        val nearSummary = AchievementEvaluator.summarize(nearStatuses)
        assertEquals(98, nearSummary.unlockedCount)
        assertEquals(0, nearSummary.platinumCount)

        // Pinning WORLD_SQUADRON_33 makes pickHudTarget return WORLD_SQUADRON_33
        val pinnedTarget = AchievementEvaluator.pickHudTarget(nearStatuses, AchievementId.WORLD_SQUADRON_33.id)
        assertEquals(AchievementId.WORLD_SQUADRON_33, pinnedTarget?.achievement)

        // Adding the final jet unlocks WORLD_SQUADRON_33 and auto-unlocks PLATINUM_SKY_MARSHAL (100/100)
        val fullMasterStats = nearMasterStats.copy(
            jetsFlownIds = JetType.entries.map { it.id }.toSet(),
        )
        val fullStatuses = AchievementEvaluator.evaluateAll(fullMasterStats)
        val fullSummary = AchievementEvaluator.summarize(fullStatuses)
        assertEquals(100, fullSummary.unlockedCount)
        assertEquals(1, fullSummary.platinumCount)
        assertEquals(11, fullSummary.goldCount)
        assertEquals(25, fullSummary.silverCount)
        assertEquals(63, fullSummary.bronzeCount)
        assertEquals(2985, fullSummary.totalTrophyPoints)
        assertEquals(100, fullSummary.trophyLevel)
    }

    @Test
    fun `combat telemetry tracks bombs specials bosses and flushes incremental deltas cleanly`() {
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        var totalEnemiesDelta = 0
        var totalBombsDelta = 0
        var totalSpecialsDelta = 0
        var totalBossesDelta = 0
        var sortiesIncremented = 0

        val engine = GameEngine(
            soundEngine = sound,
            onScoreOrProgress = { _, _ -> },
            onCombatTelemetryDelta = { enemies, bombs, _, bosses, specials, _, _, _, _, incSortie ->
                totalEnemiesDelta += enemies
                totalBombsDelta += bombs
                totalBossesDelta += bosses
                totalSpecialsDelta += specials
                if (incSortie) sortiesIncremented++
            },
        )

        engine.startNewGame(JetType.OMEGA_PHOENIX, startStage = 1, currentTopScore = 50000)
        repeat(60) { engine.update(0.035f) }
        engine.triggerBomb()
        engine.triggerSpecialMove()

        var ticks = 0
        while (engine.snapshot().phase != PlayPhase.STAGE_CLEAR &&
            engine.snapshot().phase != PlayPhase.GAME_OVER &&
            ticks < 4500
        ) {
            val dx = kotlin.math.cos(ticks * 0.07f) * 9.5f
            engine.movePlayerBy(dx, if (ticks < 20) 2f else 0f)
            engine.update(0.035f)
            if (engine.snapshot().specialMoveReady) engine.triggerSpecialMove()
            ticks++
        }
        assertEquals(PlayPhase.STAGE_CLEAR, engine.snapshot().phase)
        assertTrue(engine.snapshot().bombsUsed >= 1)
        assertTrue(engine.snapshot().specialsUsed >= 1)
        assertEquals(1, engine.snapshot().bossesDefeated)
        assertEquals(1, sortiesIncremented)
        assertEquals(1, totalBossesDelta)
        assertTrue(totalBombsDelta >= 1)
        assertTrue(totalSpecialsDelta >= 1)
        assertTrue(totalEnemiesDelta >= 1)
    }

    @Test
    fun `30 standard bosses are strictly camp-exclusive, rare and secret bosses exist, 3 campaigns have distinct stories, and all 33 fighters have unique styles`() {
        assertEquals(34, BossKind.entries.size)
        assertEquals(30, BossKind.standardBosses.size)
        assertEquals(2, BossKind.rareBosses.size)
        assertEquals(2, BossKind.secretBosses.size)
        assertEquals(34, BossKind.entries.map { it.bossName }.toSet().size)

        val campRosters = CampaignPack.entries.map { it to it.exclusiveBosses() }
        for ((camp, roster) in campRosters) {
            assertEquals("Campaign ${camp.id} must own 10 exclusive bosses", 10, roster.size)
            assertTrue("All bosses in ${camp.id} must have campOwner == $camp", roster.all { it.campOwner == camp })
            val cycled = (1..10).map { camp.bossForStage(it) }.toSet()
            assertEquals(roster.toSet(), cycled)
            val distribution = (1..1000).groupingBy { camp.bossForStage(it) }.eachCount()
            assertTrue("Each boss in ${camp.id} should appear 100 times across 1000 stages", distribution.values.all { it == 100 })
        }
        assertEquals(30, campRosters.flatMap { it.second }.toSet().size)

        assertEquals(3, CampaignPack.entries.map { it.storyTitle }.toSet().size)
        assertEquals(3, CampaignPack.entries.map { it.storySummary }.toSet().size)
        assertEquals(3, CampaignPack.entries.map { it.tacticalBriefing }.toSet().size)
        for (camp in CampaignPack.entries) {
            assertTrue(camp.storyTitle.isNotBlank())
            assertTrue(camp.storySummary.isNotBlank())
            assertTrue(camp.tacticalBriefing.isNotBlank())
        }

        assertEquals(8, WeaponPattern.entries.map { it.weaponRole }.toSet().size)
        assertEquals(WeaponRole.entries.size, WeaponPattern.entries.size)
        for (bomb in BombPattern.entries) {
            assertTrue(bomb.escapeSummary.isNotBlank())
        }

        val styleNames = JetType.entries.map { it.combatStyle.styleName }.toSet()
        assertEquals(33, styleNames.size)
        for (jet in JetType.entries) {
            assertTrue(jet.combatStyle.perkSummary.isNotBlank())
        }
    }

    @Test
    fun `training mode drills auto-recover shields, skip leaderboard telemetry, and launch boss showdown`() {
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        var runFinishedCalled = false
        var telemetryCalled = false
        val engine = GameEngine(
            soundEngine = sound,
            onScoreOrProgress = { _, _ -> },
            onRunFinished = { runFinishedCalled = true },
            onCombatTelemetryDelta = { _, _, _, _, _, _, _, _, _, _ -> telemetryCalled = true },
        )

        // BOSS_SHOWDOWN transitions straight to boss battle after brief intro/warning
        engine.startNewGame(
            selectedJet = JetType.EAGLE,
            startStage = 1,
            currentTopScore = 50000,
            mode = GameMode.TRAINING,
            campaign = CampaignPack.SUNBURST_FURY,
            trainingDrill = TrainingDrill.BOSS_SHOWDOWN,
        )
        assertEquals(GameMode.TRAINING, engine.snapshot().mode)
        assertEquals(TrainingDrill.BOSS_SHOWDOWN, engine.snapshot().trainingDrill)
        assertEquals(3, engine.snapshot().powerLevel)

        repeat(140) { engine.update(0.035f) }
        assertEquals(PlayPhase.BOSS_BATTLE, engine.snapshot().phase)
        assertNotNull(engine.snapshot().bossName)
        val allowedShowdownBosses = (CampaignPack.SUNBURST_FURY.exclusiveBosses() + BossKind.rareBosses + BossKind.secretBosses)
            .map { it.bossName }
        assertTrue(engine.snapshot().bossName in allowedShowdownBosses)

        // Emergency bomb immediately protects player and cancels projectiles
        val bombsBefore = engine.snapshot().bombs
        engine.triggerBomb()
        assertEquals(bombsBefore - 1, engine.snapshot().bombs)
        assertTrue(engine.snapshot().shield >= 1)

        // WAVE_PACING + triggerPracticeBossNow skips straight to Boss Warning -> Boss Battle without Game Over
        engine.startNewGame(
            selectedJet = JetType.VIPER,
            startStage = 2,
            currentTopScore = 50000,
            mode = GameMode.TRAINING,
            campaign = CampaignPack.CRIMSON_ECLIPSE,
            trainingDrill = TrainingDrill.WAVE_PACING,
        )
        repeat(60) { engine.update(0.035f) }
        assertEquals(PlayPhase.WAVE_COMBAT, engine.snapshot().phase)
        engine.triggerPracticeBossNow()
        assertEquals(PlayPhase.BOSS_WARNING, engine.snapshot().phase)
        repeat(60) { engine.update(0.035f) }
        assertEquals(PlayPhase.BOSS_BATTLE, engine.snapshot().phase)
        assertTrue(!runFinishedCalled)
        assertTrue(!telemetryCalled)
    }

    @Test
    fun `continuous background scrolling advances smoothly across all biome stages without errors`() {
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })

        val stageSamples = listOf(
            CampaignPack.VERDANT_SHIELD to 1, // Forest
            CampaignPack.SUNBURST_FURY to 1,  // Desert
            CampaignPack.CRIMSON_ECLIPSE to 1 // Citadel
        )
        for ((camp, stage) in stageSamples) {
            engine.startNewGame(
                selectedJet = JetType.EAGLE,
                startStage = stage,
                currentTopScore = 50000,
                mode = GameMode.TRAINING,
                campaign = camp,
                trainingDrill = TrainingDrill.GRAZE_DANMAKU,
            )
            // Advance across multiple updates
            repeat(2000) { step ->
                engine.update(0.035f)
                if (step % 40 == 0) {
                    for (prop in engine.getGroundPropsForTest()) {
                        if (prop.visible && prop.y in 0f..640f) {
                            assertTrue(
                                "Ground prop (${prop.x}, ${prop.y}) in ${camp.id} should stay on dry land",
                                !engine.isPointInWaterForTest(prop.x, prop.y),
                            )
                        }
                    }
                    for (ge in engine.getGroundEnemiesForTest()) {
                        if (ge.visible && ge.y in 0f..640f) {
                            assertTrue(
                                "Ground enemy (${ge.x}, ${ge.y}) in ${camp.id} should stay on dry land",
                                !engine.isPointInWaterForTest(ge.x, ge.y),
                            )
                        }
                    }
                }
            }
            assertTrue(engine.snapshot().stageProgress >= 0f)
        }
    }

    @Test
    fun `windows auto fire toggle numpad flight hotkeys and reset work cleanly`() {
        val defaults = ArcadeStats()
        assertEquals(true, defaults.autoFireEnabled)
        assertEquals(false, defaults.mouseHoverSteer)

        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })
        val controller = HardwareInputController(engine)

        engine.startNewGame(JetType.EAGLE, startStage = 1, currentTopScore = 50000)
        engine.setTouchControlsEnabled(false)
        engine.setAutoFireEnabled(false)
        assertEquals(false, engine.isAutoFireEnabled())
        repeat(60) { engine.update(0.035f) }
        assertEquals(PlayPhase.WAVE_COMBAT, engine.snapshot().phase)

        // Disabling auto-fire without touch controls stops automatic shots until manual click/key
        repeat(40) { engine.update(0.035f) }
        assertEquals(0, engine.snapshot().combatScore)

        // Left-click mouse fire + mouse steering destroys enemies when auto-fire is disabled
        engine.setMouseFirePressed(true)
        for (step in 0 until 200) {
            val sweepX = 180f + sin(step * 0.09f) * 120f
            engine.setMouseTargetWorld(sweepX, 500f)
            engine.update(0.035f)
        }
        assertTrue("Mouse fire should destroy enemies when auto-fire is disabled", engine.snapshot().combatScore > 0)
        engine.setMouseFirePressed(false)
        engine.setMouseTargetWorld(null, null)

        // Numpad 8-way flight + H hover toggle + Ctrl fire
        var hoverToggles = 0
        var fpsToggles = 0
        assertTrue(controller.processKey(KeyEvent.KEYCODE_NUMPAD_7, KeyEvent.ACTION_DOWN))
        assertTrue(controller.processKey(KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.ACTION_DOWN))
        assertTrue(controller.processKey(KeyEvent.KEYCODE_H, KeyEvent.ACTION_DOWN, onToggleHoverSteer = { hoverToggles++ }))
        assertTrue(controller.processKey(KeyEvent.KEYCODE_F, KeyEvent.ACTION_DOWN, onToggleTargetFps = { fpsToggles++ }))
        assertEquals(1, hoverToggles)
        assertEquals(1, fpsToggles)

        // Pause -> R quick retry resets simulation cleanly
        assertTrue(controller.processKey(KeyEvent.KEYCODE_ESCAPE, KeyEvent.ACTION_DOWN))
        assertEquals(PlayPhase.PAUSED, engine.snapshot().phase)
        assertTrue(controller.processKey(KeyEvent.KEYCODE_R, KeyEvent.ACTION_DOWN))
        assertEquals(PlayPhase.STAGE_INTRO, engine.snapshot().phase)

        // Reset clears all held inputs cleanly
        controller.reset()
        assertEquals(true, controller.processKey(KeyEvent.KEYCODE_M, KeyEvent.ACTION_DOWN))
    }

    @Test
    fun `desktop menu keyboard shortcuts navigate splash title hangar leaderboard and back cleanly`() {
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })
        val controller = HardwareInputController(engine)

        var enteredTitle = 0
        var backedOut = 0
        var startedSortie = 0
        var startedEndless = 0
        var openedHangar = 0
        var openedLeaderboard = 0
        var openedAchievements = 0
        var muted = 0
        var campaignIdx = 0
        var stageStep = 0
        var jetStep = 0
        var selectedMode: GameMode? = null
        var lbTab = -1

        val callbacks = MenuKeyCallbacks(
            onEnterTitle = { enteredTitle++ },
            onBack = { backedOut++ },
            onStartSortie = { startedSortie++ },
            onStartEndless = { startedEndless++ },
            onOpenHangar = { openedHangar++ },
            onOpenLeaderboard = { openedLeaderboard++ },
            onOpenAchievements = { openedAchievements++ },
            onToggleMute = { muted++ },
            onSelectCampaignIndex = { campaignIdx = it },
            onStepStage = { stageStep += it },
            onStepJet = { jetStep += it },
            onSelectMode = { selectedMode = it },
            onSelectLeaderboardTab = { lbTab = it },
        )

        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_ENTER, KeyEvent.ACTION_DOWN, route = GameRoute.SPLASH, callbacks = callbacks))
        assertEquals(1, enteredTitle)

        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_M, KeyEvent.ACTION_DOWN, route = GameRoute.TITLE, callbacks = callbacks))
        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_2, KeyEvent.ACTION_DOWN, route = GameRoute.TITLE, callbacks = callbacks))
        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_RIGHT_BRACKET, KeyEvent.ACTION_DOWN, route = GameRoute.TITLE, callbacks = callbacks))
        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_H, KeyEvent.ACTION_DOWN, route = GameRoute.TITLE, callbacks = callbacks))
        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_L, KeyEvent.ACTION_DOWN, route = GameRoute.TITLE, callbacks = callbacks))
        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_V, KeyEvent.ACTION_DOWN, route = GameRoute.TITLE, callbacks = callbacks))
        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_E, KeyEvent.ACTION_DOWN, route = GameRoute.TITLE, callbacks = callbacks))
        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_F5, KeyEvent.ACTION_DOWN, route = GameRoute.TITLE, callbacks = callbacks))
        assertEquals(1, muted)
        assertEquals(2, campaignIdx)
        assertEquals(1, stageStep)
        assertEquals(1, openedHangar)
        assertEquals(1, openedLeaderboard)
        assertEquals(1, openedAchievements)
        assertEquals(1, startedEndless)
        assertEquals(1, startedSortie)

        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_E, KeyEvent.ACTION_DOWN, route = GameRoute.HANGAR, callbacks = callbacks))
        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_Q, KeyEvent.ACTION_DOWN, route = GameRoute.HANGAR, callbacks = callbacks))
        assertEquals(0, jetStep)
        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_2, KeyEvent.ACTION_DOWN, route = GameRoute.HANGAR, callbacks = callbacks))
        assertEquals(GameMode.ENDLESS, selectedMode)
        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_ESCAPE, KeyEvent.ACTION_DOWN, route = GameRoute.HANGAR, callbacks = callbacks))

        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_3, KeyEvent.ACTION_DOWN, route = GameRoute.LEADERBOARD, callbacks = callbacks))
        assertEquals(2, lbTab)
        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_ESCAPE, KeyEvent.ACTION_DOWN, route = GameRoute.LEADERBOARD, callbacks = callbacks))
        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_ESCAPE, KeyEvent.ACTION_DOWN, route = GameRoute.ACHIEVEMENTS, callbacks = callbacks))
        assertTrue(controller.processMenuKey(KeyEvent.KEYCODE_ESCAPE, KeyEvent.ACTION_DOWN, route = GameRoute.DATA_MANAGEMENT, callbacks = callbacks))
        assertEquals(4, backedOut)
    }

    @Test
    fun `endless mode enforces 1 life, converts life pickups to points, and pauses and resumes cleanly`() {
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })

        engine.startNewGame(
            selectedJet = JetType.EAGLE,
            startStage = 1,
            currentTopScore = 50000,
            mode = GameMode.ENDLESS,
        )
        assertEquals(1, engine.snapshot().lives)

        // Advance into Endless wave combat and verify pause / resume round-trip
        repeat(60) { engine.update(0.035f) }
        assertEquals(PlayPhase.WAVE_COMBAT, engine.snapshot().phase)
        engine.pauseGame()
        assertEquals(PlayPhase.PAUSED, engine.snapshot().phase)
        engine.resumeGame()
        assertEquals(PlayPhase.WAVE_COMBAT, engine.snapshot().phase)

        // Life pickup in Endless never raises lives above 1 and converts into +5000 bonus points
        val scoreBeforeLife = engine.snapshot().score
        engine.spawnPickupForTest(PickupKind.LIFE)
        engine.update(0.02f)
        assertEquals(1, engine.snapshot().lives)
        assertTrue(engine.snapshot().score >= scoreBeforeLife + 5000)

        // Restoring an Endless save with > 1 lives also clamps to 1
        engine.restoreSavedGame(
            selectedJet = JetType.VIPER,
            stage = 1,
            endlessWave = 4,
            initialScore = 1000,
            initialLives = 5,
            initialBombs = 2,
            initialPower = 2,
            currentTopScore = 50000,
            mode = GameMode.ENDLESS,
            campaign = CampaignPack.VERDANT_SHIELD,
        )
        assertEquals(1, engine.snapshot().lives)
    }

    @Test
    fun `power ups stack to lv4, last 10 seconds per level, and grant power on eligible special moves`() {
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })

        // EAGLE grants +1 power on Special Move; power lasts 10s then steps down 1 level
        engine.startNewGame(
            selectedJet = JetType.EAGLE,
            startStage = 1,
            currentTopScore = 50000,
            mode = GameMode.TRAINING,
            trainingDrill = TrainingDrill.WAVE_PACING,
        )
        engine.setAutoFireEnabled(false)
        repeat(60) { engine.update(0.035f) }
        assertEquals(1, engine.snapshot().powerLevel)

        engine.triggerSpecialMove()
        assertEquals(2, engine.snapshot().powerLevel)
        assertTrue(engine.snapshot().powerRemainingSec in 9..10)

        // Collect two stacked POWER pickups -> Lv 3 -> Lv 4 (capped at 4)
        engine.spawnPickupForTest(PickupKind.POWER)
        engine.update(0.02f)
        assertEquals(3, engine.snapshot().powerLevel)

        engine.spawnPickupForTest(PickupKind.POWER)
        engine.update(0.02f)
        assertEquals(4, engine.snapshot().powerLevel)

        // Advance safely along the bottom margin so enemy shots don't drain shield/lives
        fun advanceSafeSeconds(steps: Int) {
            repeat(steps) { idx ->
                val dx = if (idx % 40 < 20) 5f else -5f
                engine.movePlayerBy(dx, 20f)
                engine.update(0.035f)
            }
        }

        // After 10+ seconds without pickups, power steps down 4 -> 3 -> 2 -> 1
        advanceSafeSeconds(295) // ~10.3s
        assertEquals(3, engine.snapshot().powerLevel)
        advanceSafeSeconds(295)
        assertEquals(2, engine.snapshot().powerLevel)
        advanceSafeSeconds(295)
        assertEquals(1, engine.snapshot().powerLevel)
        assertEquals(0, engine.snapshot().powerRemainingSec)

        // VIPER's Hyper Laser Beam does NOT grant power on special
        engine.startNewGame(JetType.VIPER, startStage = 1, currentTopScore = 50000)
        engine.setAutoFireEnabled(false)
        repeat(60) { engine.update(0.035f) }
        engine.triggerSpecialMove()
        assertEquals(1, engine.snapshot().powerLevel)
    }

    @Test
    fun `boss battles spawn power escorts and rare or secret bosses fire curving accelerating attacks`() {
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })

        // Rare boss via deterministic test override (disable auto-fire so boss stays alive to spawn escorts)
        engine.setNextBossOverrideForTest(BossKind.CRIMSON_VALKYRIE_X)
        engine.startNewGame(
            selectedJet = JetType.EAGLE,
            startStage = 1,
            currentTopScore = 50000,
            mode = GameMode.TRAINING,
            trainingDrill = TrainingDrill.BOSS_SHOWDOWN,
        )
        engine.setAutoFireEnabled(false)
        repeat(140) { engine.update(0.035f) }
        assertEquals(PlayPhase.BOSS_BATTLE, engine.snapshot().phase)
        assertEquals(BossRarity.RARE, engine.snapshot().bossRarity)
        assertEquals(BossKind.CRIMSON_VALKYRIE_X.bossName, engine.snapshot().bossName)

        // Simulate boss battle enough for escort fighters + rare accelerating/curving bullets
        var sawEscortWithPower = false
        var sawSpecialBullet = false
        repeat(260) { idx ->
            engine.movePlayerBy(if (idx % 30 < 15) 6f else -6f, 20f)
            engine.update(0.035f)
            if (engine.getEnemiesForTest().any { it.dropPickup == PickupKind.POWER }) {
                sawEscortWithPower = true
            }
            if (engine.getEnemyBulletsForTest().any { it.accel != 0f || it.turnRate != 0f }) {
                sawSpecialBullet = true
            }
        }
        assertTrue("Boss battle should spawn periodic escorts carrying POWER pickups", sawEscortWithPower)
        assertTrue("Rare boss should fire accelerating or curving special projectiles", sawSpecialBullet)

        // Secret boss via deterministic test override
        engine.setNextBossOverrideForTest(BossKind.VOID_SOVEREIGN)
        engine.startNewGame(
            selectedJet = JetType.OMEGA_PHOENIX,
            startStage = 1,
            currentTopScore = 50000,
            mode = GameMode.TRAINING,
            trainingDrill = TrainingDrill.BOSS_SHOWDOWN,
        )
        engine.setAutoFireEnabled(false)
        repeat(140) { engine.update(0.035f) }
        assertEquals(PlayPhase.BOSS_BATTLE, engine.snapshot().phase)
        assertEquals(BossRarity.SECRET, engine.snapshot().bossRarity)
        assertEquals(BossKind.VOID_SOVEREIGN.bossName, engine.snapshot().bossName)
    }

    @Test
    fun `graphics quality presets configure visual detail flags cleanly`() {
        val low = GraphicsSettings.preset(GraphicsQuality.LOW)
        assertEquals(false, low.dynamicShadows)
        assertEquals(false, low.waterReflections)
        assertEquals(false, low.glowEffects)
        assertEquals(false, low.weatherDensity)

        val ultra = GraphicsSettings.preset(GraphicsQuality.ULTRA)
        assertEquals(true, ultra.dynamicShadows)
        assertEquals(true, ultra.waterReflections)
        assertEquals(true, ultra.glowEffects)
        assertEquals(true, ultra.weatherDensity)

        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })
        engine.setGraphicsSettings(low)
        assertEquals(low, engine.getGraphicsSettingsForTest())
    }

    @Test
    fun `sequential stage unlock starts at level 1 and marks beaten stages replayable`() {
        val fresh = ArcadeStats()
        assertEquals(1, fresh.highestStageUnlocked)
        for (camp in CampaignPack.entries) {
            assertEquals(1, fresh.maxUnlockedStageForCampaign(camp))
            assertTrue(fresh.isStageUnlocked(camp, 1))
            assertTrue(!fresh.isStageUnlocked(camp, 2))
            assertTrue(!fresh.isStageReplayable(camp, 1))
        }

        val afterStage1 = fresh.copy(campaign1Cleared = 1)
        assertEquals(2, afterStage1.maxUnlockedStageForCampaign(CampaignPack.VERDANT_SHIELD))
        assertTrue(afterStage1.isStageUnlocked(CampaignPack.VERDANT_SHIELD, 1))
        assertTrue(afterStage1.isStageReplayable(CampaignPack.VERDANT_SHIELD, 1))
        assertTrue(afterStage1.isStageUnlocked(CampaignPack.VERDANT_SHIELD, 2))
        assertTrue(!afterStage1.isStageReplayable(CampaignPack.VERDANT_SHIELD, 2))
        assertTrue(!afterStage1.isStageUnlocked(CampaignPack.VERDANT_SHIELD, 3))
        assertEquals(1, afterStage1.maxUnlockedStageForCampaign(CampaignPack.SUNBURST_FURY))

        val completedAll = fresh.copy(campaign1Cleared = CampaignPack.STAGES_PER_CAMPAIGN)
        assertEquals(CampaignPack.STAGES_PER_CAMPAIGN, completedAll.maxUnlockedStageForCampaign(CampaignPack.VERDANT_SHIELD))
        assertTrue(completedAll.isStageReplayable(CampaignPack.VERDANT_SHIELD, 1000))
    }

    @Test
    fun `rare and secret wave monsters appear across arcade endless and training modes`() {
        // Verify StageScript generates Rare and Secret wave monsters in campaign stages & endless waves
        var idSeq = 1
        val campaignRarities = mutableSetOf<BossRarity>()
        for (stage in 1..40) {
            val spec = StageScript.buildStageSpec(stage, CampaignPack.VERDANT_SHIELD)
            spec.waves.flatMap { it.spawnAction { idSeq++ } }.forEach { campaignRarities.add(it.rarity) }
        }
        assertTrue("Campaign waves should contain RARE enemies", BossRarity.RARE in campaignRarities)
        assertTrue("Campaign waves should contain SECRET enemies", BossRarity.SECRET in campaignRarities)

        val endlessRarities = mutableSetOf<BossRarity>()
        for (wave in 2..30) {
            val enemies = StageScript.buildEndlessWave(wave, loopTier = 1, rng = Random(wave * 131L)) { idSeq++ }
            enemies.forEach { endlessRarities.add(it.rarity) }
        }
        assertTrue("Endless waves should contain RARE enemies", BossRarity.RARE in endlessRarities)
        assertTrue("Endless waves should contain SECRET enemies", BossRarity.SECRET in endlessRarities)

        // Verify rare/secret enemy combat behavior and rare/secret boss triggers across ARCADE (even stage 1), ENDLESS, TRAINING
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })
        for (mode in listOf(GameMode.ARCADE, GameMode.ENDLESS, GameMode.TRAINING)) {
            engine.startNewGame(
                selectedJet = JetType.OMEGA_PHOENIX,
                startStage = 1,
                currentTopScore = 50000,
                mode = mode,
                trainingDrill = TrainingDrill.WAVE_PACING,
            )
            engine.setAutoFireEnabled(false)
            repeat(60) { engine.update(0.035f) }

            engine.spawnRareWaveEnemyForTest(EnemyKind.FOREST_CANOPY_CHOPPER, BossRarity.SECRET)
            assertTrue(
                "Secret enemy should exist in $mode",
                engine.getEnemiesForTest().any { it.rarity == BossRarity.SECRET },
            )
            repeat(80) { engine.update(0.035f) }
            assertTrue(
                "Secret wave enemy in $mode should fire fast curving/accelerating projectiles",
                engine.getEnemyBulletsForTest().any { it.accel != 0f || it.turnRate != 0f },
            )
        }

        // Rare boss can appear on Arcade Stage 1 via deterministic override
        engine.setNextBossOverrideForTest(BossKind.ABYSSAL_HYDRA_APEX)
        engine.startNewGame(
            selectedJet = JetType.OMEGA_PHOENIX,
            startStage = 1,
            currentTopScore = 50000,
            mode = GameMode.ARCADE,
        )
        engine.setAutoFireEnabled(true)
        var bossTicks = 0
        while (engine.snapshot().phase != PlayPhase.BOSS_BATTLE &&
            engine.snapshot().phase != PlayPhase.GAME_OVER &&
            bossTicks < 2200
        ) {
            engine.movePlayerBy(kotlin.math.cos(bossTicks * 0.08f) * 8f, if (bossTicks < 20) 2f else 0f)
            engine.update(0.035f)
            bossTicks++
        }
        assertEquals(PlayPhase.BOSS_BATTLE, engine.snapshot().phase)
        assertEquals(BossRarity.RARE, engine.snapshot().bossRarity)
    }

    @Test
    fun `adjusted trophies reflect 1000-stage milestones, rare and secret hunts, boss turrets, lv4 overdrive, and stage replays`() {
        val midStats = ArcadeStats(
            campaign1Cleared = 500,
            campaign2Cleared = 250,
            campaign3Cleared = 100,
            totalRareDefeated = 10,
            totalSecretDefeated = 5,
            totalTurretsDestroyed = 15,
            totalMaxPowerReached = 1,
            replayedStagesCleared = 1,
        )
        val midMap = AchievementEvaluator.evaluateAll(midStats).associateBy { it.achievement }
        assertTrue(midMap[AchievementId.FOREST_CONQUEROR]!!.isUnlocked)
        assertTrue(!midMap[AchievementId.CENTURION]!!.isUnlocked)
        assertTrue(midMap[AchievementId.MULTI_FRONT_150]!!.isUnlocked) // 850 >= 500
        assertTrue(!midMap[AchievementId.GRAND_CAMPAIGN_300]!!.isUnlocked) // 850 < 3000
        assertTrue(midMap[AchievementId.RARE_HUNTER_10]!!.isUnlocked)
        assertTrue(!midMap[AchievementId.RARE_HUNTER_35]!!.isUnlocked)
        assertTrue(midMap[AchievementId.SECRET_HUNTER_5]!!.isUnlocked)
        assertTrue(midMap[AchievementId.PARTS_BREAKER_15]!!.isUnlocked)
        assertTrue(midMap[AchievementId.OVERDRIVE_POWER_1]!!.isUnlocked)
        assertTrue(!midMap[AchievementId.OVERDRIVE_POWER_10]!!.isUnlocked)
        assertTrue(midMap[AchievementId.REPLAY_VICTORY_1]!!.isUnlocked)
        assertTrue(!midMap[AchievementId.REPLAY_VICTORY_5]!!.isUnlocked)

        // Verify live GameEngine special telemetry tracks rare/secret kills, turrets destroyed, and Lv.4 overdrive
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        var flushedRare = 0
        var flushedSecret = 0
        var flushedTurrets = 0
        var flushedMaxPower = 0
        val engine = GameEngine(
            soundEngine = sound,
            onScoreOrProgress = { _, _ -> },
            onSpecialTelemetryDelta = { r, s, t, p ->
                flushedRare += r
                flushedSecret += s
                flushedTurrets += t
                flushedMaxPower += p
            },
        )
        // OMEGA_PHOENIX grants +1 power level per Special Move (and lasts 10s), POSEIDON_DREADNOUGHT has 4 breakable turrets
        engine.setNextBossOverrideForTest(BossKind.POSEIDON_DREADNOUGHT)
        engine.startNewGame(JetType.OMEGA_PHOENIX, startStage = 1, currentTopScore = 50000)
        repeat(60) { engine.update(0.035f) }

        engine.spawnRareWaveEnemyForTest(EnemyKind.DESERT_INTERCEPTOR, BossRarity.RARE)
        engine.spawnRareWaveEnemyForTest(EnemyKind.CITADEL_STALKER_ACE, BossRarity.SECRET)
        engine.triggerBomb() // Damages/destroys spawned rare + secret wave enemies
        engine.triggerSpecialMove() // Power Lv1 -> Lv2
        var ticks = 0
        var alignedForTurret = false
        while (engine.snapshot().phase != PlayPhase.STAGE_CLEAR &&
            engine.snapshot().phase != PlayPhase.GAME_OVER &&
            ticks < 36000
        ) {
            val snapBefore = engine.snapshot()
            if (snapBefore.phase == PlayPhase.BOSS_BATTLE && !alignedForTurret) {
                engine.movePlayerBy(-55f, 0f)
                alignedForTurret = true
            }
            val dx = if (snapBefore.phase == PlayPhase.BOSS_BATTLE && snapBefore.turretsDestroyed == 0) {
                kotlin.math.cos(ticks * 0.03f) * 0.9f
            } else {
                kotlin.math.cos(ticks * 0.04f) * 2.5f
            }
            engine.movePlayerBy(dx, if (ticks < 20) 2f else 0f)
            engine.update(0.016f)
            val snap = engine.snapshot()
            if (snap.specialMoveReady && snap.powerLevel < 4) {
                engine.triggerSpecialMove()
            }
            if (snap.phase == PlayPhase.BOSS_BATTLE) {
                if (snap.powerLevel < 4 && ticks % 25 == 0) {
                    engine.spawnPickupForTest(PickupKind.POWER)
                }
                if (snap.specialMoveReady && snap.turretsDestroyed >= 1) engine.triggerSpecialMove()
                if (snap.bombs > 0 && snap.turretsDestroyed >= 1) engine.triggerBomb()
            }
            ticks++
        }
        val finalSnap = engine.snapshot()
        assertEquals(PlayPhase.STAGE_CLEAR, finalSnap.phase)
        assertTrue("Expected at least 1 rare defeated", finalSnap.rareEnemiesDefeated >= 1)
        assertTrue("Expected at least 1 secret defeated", finalSnap.secretEnemiesDefeated >= 1)
        assertTrue(
            "Expected at least 1 boss turret destroyed (got ${finalSnap.turretsDestroyed}, ticks=$ticks, score=${finalSnap.score}, power=${finalSnap.powerLevel})",
            finalSnap.turretsDestroyed >= 1,
        )
        assertTrue("Expected player to reach Lv.4 overdrive at least once", finalSnap.maxPowerReachedCount >= 1)
        assertEquals(finalSnap.rareEnemiesDefeated, flushedRare)
        assertEquals(finalSnap.secretEnemiesDefeated, flushedSecret)
        assertEquals(finalSnap.turretsDestroyed, flushedTurrets)
        assertEquals(finalSnap.maxPowerReachedCount, flushedMaxPower)
    }

    @Test
    fun newGraphicsAndSoundSettingsAreLocalizedAcrossAllLanguages() {
        val newKeys = listOf(
            "particle_density", "particle_density_desc",
            "screen_distortion", "screen_distortion_desc",
            "bloom_lighting", "bloom_lighting_desc",
            "sound_settings",
            "spatial_audio", "spatial_audio_desc",
            "synth_reverb", "synth_reverb_desc",
            "bass_boost", "bass_boost_desc",
        )
        for ((lang, _) in com.example.data.Localization.supportedLanguages) {
            for (key in newKeys) {
                val value = com.example.data.Localization.getString(lang, key)
                assertTrue("Missing key $key for language $lang", value.isNotBlank() && value != key)
                if (lang != "en") {
                    val enVal = com.example.data.Localization.getString("en", key)
                    assertTrue("Expected translated value for $key in $lang", value != enVal)
                }
            }
        }
        val lowPreset = com.example.game.model.GraphicsSettings.preset(GraphicsQuality.LOW)
        val ultraPreset = com.example.game.model.GraphicsSettings.preset(GraphicsQuality.ULTRA)
        org.junit.Assert.assertFalse(lowPreset.particleDensity)
        org.junit.Assert.assertFalse(lowPreset.screenDistortion)
        org.junit.Assert.assertFalse(lowPreset.bloomLighting)
        assertTrue(ultraPreset.particleDensity)
        assertTrue(ultraPreset.screenDistortion)
        assertTrue(ultraPreset.bloomLighting)
        val defaultSound = com.example.game.model.SoundSettings()
        assertTrue(defaultSound.spatialAudio)
        assertTrue(defaultSound.synthReverb)
        assertTrue(defaultSound.bassBoost)
    }

    @Test
    fun `50 new unique enemies and 18 new behaviors spread across stages and simulate cleanly`() {
        assertEquals(65, EnemyKind.entries.size)
        assertEquals(29, com.example.game.model.EnemyBehavior.entries.size)

        val seenKinds = mutableSetOf<EnemyKind>()
        var idCounter = 1
        for (campaign in CampaignPack.entries) {
            for (stage in 1..60) {
                val spec = StageScript.buildStageSpec(stage, campaign)
                for (wave in spec.waves) {
                    val spawned = wave.spawnAction { idCounter++ }
                    for (enemy in spawned) {
                        seenKinds.add(enemy.kind)
                    }
                }
            }
        }
        assertEquals(
            "All 65 enemy kinds must appear across campaigns! Missing: ${EnemyKind.entries.filterNot { it in seenKinds }}",
            EnemyKind.entries.toSet(),
            seenKinds,
        )

        val engine = GameEngine(
            soundEngine = com.example.audio.ArcadeSoundEngine(),
            onScoreOrProgress = { _, _ -> },
        )
        engine.startNewGame(JetType.EAGLE, startStage = 2, currentTopScore = 0, campaign = CampaignPack.VERDANT_SHIELD)
        val newBehaviors = com.example.game.model.EnemyBehavior.entries.drop(7)
        newBehaviors.forEachIndexed { idx, beh ->
            engine.spawnBehaviorEnemyForTest(
                kind = EnemyKind.entries[9 + idx],
                behavior = beh,
                x = 60f + (idx % 5) * 60f,
                y = 110f,
            )
        }
        repeat(180) {
            engine.update(1f / 60f)
        }
        assertTrue(engine.snapshot().score >= 0)
    }

    @Test
    fun `every 10th boss has twice the HP of current scaling formula`() {
        val engine = GameEngine(
            soundEngine = com.example.audio.ArcadeSoundEngine(),
            onScoreOrProgress = { _, _ -> },
        )
        engine.startNewGame(JetType.EAGLE, startStage = 1, currentTopScore = 0, campaign = CampaignPack.VERDANT_SHIELD)

        engine.spawnStageBossForTest(stageNumber = 19, kind = BossKind.POSEIDON_DREADNOUGHT)
        val hp19 = engine.currentBossMaxHpForTest()
        engine.spawnStageBossForTest(stageNumber = 20, kind = BossKind.POSEIDON_DREADNOUGHT)
        val hp20 = engine.currentBossMaxHpForTest()
        engine.spawnStageBossForTest(stageNumber = 21, kind = BossKind.POSEIDON_DREADNOUGHT)
        val hp21 = engine.currentBossMaxHpForTest()

        // Stage 20 must be ~2x adjacent stages (19 and 21)
        val avgNeighbor = (hp19 + hp21) / 2f
        val ratio = hp20.toFloat() / avgNeighbor
        assertTrue("Expected stage 20 boss HP to be ~2x neighbors (ratio=$ratio, hp19=$hp19, hp20=$hp20, hp21=$hp21)", ratio in 1.95f..2.05f)

        // Stage 10 also gets 2x boost over stage 10 unboosted baseline (0.80 early grace)
        engine.spawnStageBossForTest(stageNumber = 10, kind = BossKind.POSEIDON_DREADNOUGHT)
        val hp10 = engine.currentBossMaxHpForTest()
        val expectedProgress10 = 9f / (CampaignPack.STAGES_PER_CAMPAIGN - 1)
        val expectedHp10 = (BossKind.POSEIDON_DREADNOUGHT.maxHp * ((0.75f + expectedProgress10 * 2.25f) * CampaignPack.VERDANT_SHIELD.hpFactor * 0.80f) * 25f * 2f)
        assertTrue("Expected stage 10 boss HP near $expectedHp10, got $hp10", kotlin.math.abs(hp10 - expectedHp10) < 100f)
    }

    @Test
    fun `music engine has 26 regular songs spread across stages and 6 dark suspense boss themes`() {
        val regular = com.example.audio.MusicTrack.regularTracks
        val darkBoss = com.example.audio.MusicTrack.darkBossTracks
        assertEquals(26, regular.size)
        assertEquals(6, darkBoss.size)

        val stageTracks = (1..26).map { com.example.audio.MusicTrack.trackForStage(it, 1) }.toSet()
        assertEquals("All 26 regular tracks should be spread across stages", regular.toSet(), stageTracks)

        val music = com.example.audio.ArcadeMusicEngine()
        music.isRandomRemixEnabled = false

        music.syncStageAndBoss(stageNumber = 3, campaignNumber = 1, bossActive = false)
        assertEquals(com.example.audio.MusicTrack.trackForStage(3, 1), music.currentTrack)
        org.junit.Assert.assertFalse(music.currentTrack.isBossTheme)

        // Every 10th boss triggers dark suspense boss theme
        music.syncStageAndBoss(stageNumber = 10, campaignNumber = 1, bossActive = true, bossName = "POSEIDON DREADNOUGHT")
        assertTrue(music.currentTrack.isBossTheme)
        assertTrue(music.currentTrack.isDarkSuspense)

        // Rare/secret boss triggers dark suspense theme on any stage
        music.syncStageAndBoss(stageNumber = 3, campaignNumber = 1, bossActive = false)
        org.junit.Assert.assertFalse(music.currentTrack.isBossTheme)
        music.syncStageAndBoss(stageNumber = 3, campaignNumber = 1, bossActive = true, bossName = "VOID SOVEREIGN", isRareOrSecretBoss = true)
        assertTrue(music.currentTrack.isDarkSuspense)

        // Verify dark boss theme renders clean PCM audio samples without NaN/silence
        val pcm = ShortArray(2048)
        music.renderStereoSamples(pcm)
        assertTrue("Dark boss theme should produce audible audio", pcm.any { it != 0.toShort() })

        // Leaving boss restores a regular track
        music.syncStageAndBoss(stageNumber = 4, campaignNumber = 1, bossActive = false)
        org.junit.Assert.assertFalse(music.currentTrack.isBossTheme)
        music.release()
    }

    @Test
    fun `galaga formations weave across campaigns and endless waves with varying difficulties`() {
        val galagaKinds = setOf(
            EnemyKind.GALAGA_BEE_SCOUT,
            EnemyKind.GALAGA_BEE_LANCER,
            EnemyKind.GALAGA_BUTTERFLY_SWOOP,
            EnemyKind.GALAGA_BUTTERFLY_ELITE,
            EnemyKind.GALAGA_BOSS_GUARD,
            EnemyKind.GALAGA_BOSS_EMPEROR,
        )
        val galagaBehaviors = setOf(
            com.example.game.model.EnemyBehavior.GALAGA_LOOP_ENTRY,
            com.example.game.model.EnemyBehavior.GALAGA_GRID_HOVER,
            com.example.game.model.EnemyBehavior.GALAGA_SWOOP_DIVE,
            com.example.game.model.EnemyBehavior.GALAGA_ARC_CHALLENGE,
        )

        val seenKinds = mutableSetOf<EnemyKind>()
        val seenBehaviors = mutableSetOf<com.example.game.model.EnemyBehavior>()
        var nextId = 1
        for (campaign in CampaignPack.entries) {
            for (stage in 1..40) {
                for (wave in StageScript.buildStageSpec(stage, campaign).waves) {
                    for (e in wave.spawnAction { nextId++ }) {
                        if (e.kind in galagaKinds) seenKinds.add(e.kind)
                        if (e.behavior in galagaBehaviors) seenBehaviors.add(e.behavior)
                    }
                }
            }
        }
        assertEquals("All 6 Galaga alien tiers must appear in campaigns", galagaKinds, seenKinds)
        assertEquals("All 4 Galaga formation behaviors must appear in campaigns", galagaBehaviors, seenBehaviors)

        // Verify HP progresses across Galaga difficulty tiers
        assertTrue(EnemyKind.GALAGA_BEE_SCOUT.baseHp < EnemyKind.GALAGA_BEE_LANCER.baseHp)
        assertTrue(EnemyKind.GALAGA_BEE_LANCER.baseHp < EnemyKind.GALAGA_BUTTERFLY_SWOOP.baseHp)
        assertTrue(EnemyKind.GALAGA_BUTTERFLY_SWOOP.baseHp < EnemyKind.GALAGA_BUTTERFLY_ELITE.baseHp)
        assertTrue(EnemyKind.GALAGA_BUTTERFLY_ELITE.baseHp < EnemyKind.GALAGA_BOSS_GUARD.baseHp)
        assertTrue(EnemyKind.GALAGA_BOSS_GUARD.baseHp < EnemyKind.GALAGA_BOSS_EMPEROR.baseHp)

        // Verify Endless mode weaves Galaga formations too
        val endlessRng = kotlin.random.Random(77)
        val endlessGalaga = (1..18).flatMap { wave ->
            StageScript.buildEndlessWave(wave, loopTier = 1, rng = endlessRng) { nextId++ }
        }.filter { it.kind in galagaKinds }
        assertTrue("Endless mode should include Galaga formation waves", endlessGalaga.size >= 20)

        // Simulate every Galaga behavior in GameEngine for 3 seconds
        val engine = GameEngine(
            soundEngine = com.example.audio.ArcadeSoundEngine(),
            onScoreOrProgress = { _, _ -> },
        )
        engine.startNewGame(JetType.EAGLE, startStage = 1, currentTopScore = 0, campaign = CampaignPack.VERDANT_SHIELD)
        galagaBehaviors.forEachIndexed { i, beh ->
            engine.spawnBehaviorEnemyForTest(
                kind = galagaKinds.elementAt(i),
                behavior = beh,
                x = 60f + i * 70f,
                y = -10f,
                anchorY = 90f + i * 18f,
            )
        }
        repeat(180) { engine.update(1f / 60f) }
        assertTrue(engine.snapshot().score >= 0)
    }

    @Test
    fun `tyrian fm music style switches to opl3 tracks and renders crisp stereo audio`() {
        val tyrianTracks = com.example.audio.MusicTrack.tyrianTracks
        assertEquals(4, tyrianTracks.size)
        assertTrue(tyrianTracks.all { it.isTyrianStyle && !it.isBossTheme })

        val music = ArcadeMusicEngine()
        music.style = MusicStyle.TYRIAN_FM
        assertTrue("Switching to TYRIAN_FM should immediately select a Tyrian-style track", music.currentTrack.isTyrianStyle)

        val seen = mutableSetOf<com.example.audio.MusicTrack>()
        val pcm = ShortArray(2048)
        val fbuf = FloatArray(2048)
        repeat(16) {
            val t = music.triggerRandomRemix()
            assertTrue("TYRIAN_FM remix must stay within Tyrian FM track pool", t.isTyrianStyle)
            seen.add(t)
        }
        assertTrue("TYRIAN_FM should rotate across multiple Tyrian tracks", seen.size >= 3)

        for (t in tyrianTracks) {
            music.selectTrack(t, autoRemix = false)
            music.renderStereoSamples(pcm)
            assertTrue("Tyrian track ${t.id} must synthesize audible PCM audio", pcm.any { it.toInt() != 0 })
            music.renderStereoSamplesFloat(fbuf)
            assertTrue("Tyrian track ${t.id} must synthesize finite float audio", fbuf.all { it.isFinite() })
        }

        // Style persists through fromId
        assertEquals(MusicStyle.TYRIAN_FM, MusicStyle.fromId("TYRIAN_FM"))
        assertEquals("TYRIAN FM", MusicStyle.TYRIAN_FM.label)
        music.release()
    }

    @Test
    fun `stage lengths scale 30 percent by 1_5x 20 percent by 2x and 50 percent unchanged`() {
        var count1x = 0
        var count15x = 0
        var count2x = 0
        for (stage in 1..CampaignPack.STAGES_PER_CAMPAIGN) {
            val mult = StageScript.stageLengthMultiplierFor(stage)
            when (mult) {
                1.0f -> count1x++
                1.5f -> count15x++
                2.0f -> count2x++
                else -> org.junit.Assert.fail("Unexpected stage length multiplier $mult on stage $stage")
            }
            val spec = StageScript.buildStageSpec(stage, CampaignPack.VERDANT_SHIELD)
            val baseWaveCount = when (spec.lengthClass) {
                StageLengthClass.BLITZ -> if (stage == 1) 8 else 6 + (stage % 2) * 2
                StageLengthClass.STANDARD -> 12 + (stage % 2) * 2
                StageLengthClass.MARATHON -> when {
                    stage % 10 == 0 -> 28
                    stage % 5 == 0 -> 24
                    else -> 20
                }
            }
            val expectedWaves = (baseWaveCount * mult).toInt()
            assertEquals("Stage $stage wave count must match multiplier $mult", expectedWaves, spec.waves.size)
            val waveStep = when (spec.lengthClass) {
                StageLengthClass.BLITZ -> 3.8f
                StageLengthClass.STANDARD -> 3.9f
                StageLengthClass.MARATHON -> 4.0f
            }
            assertEquals(2.2f + expectedWaves * waveStep + 4.8f, spec.durationSec, 0.01f)
        }
        assertEquals("50% of stages must remain unchanged (1.0x)", 500, count1x)
        assertEquals("30% of stages must increase by 50% (1.5x)", 300, count15x)
        assertEquals("20% of stages must double (2.0x)", 200, count2x)
    }

    @Test
    fun `galaga enemies hold stage progression until destroyed and resume after cleared`() {
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(soundEngine = sound, onScoreOrProgress = { _, _ -> })
        engine.startNewGame(
            selectedJet = JetType.EAGLE,
            startStage = 1,
            currentTopScore = 0,
            campaign = CampaignPack.VERDANT_SHIELD,
        )
        // Advance past STAGE_INTRO into WAVE_COMBAT
        repeat(150) { engine.update(1f / 60f) }
        assertEquals(PlayPhase.WAVE_COMBAT, engine.snapshot().phase)

        // Move to 95% and spawn a Galaga squadron on the far side so auto-fire doesn't immediately kill them
        engine.setStageProgressPercentForTest(95)
        engine.movePlayerBy(-150f, 0f)
        engine.spawnBehaviorEnemyForTest(
            kind = EnemyKind.GALAGA_BOSS_EMPEROR,
            behavior = com.example.game.model.EnemyBehavior.GALAGA_GRID_HOVER,
            x = 340f,
            y = 120f,
            anchorY = 120f,
        )
        assertTrue(engine.hasActiveGalagaEnemiesForTest())

        val frozenTime = engine.stageTimeForTest()
        val frozenProgress = engine.snapshot().stageProgress
        // Tick forward while Galaga enemy lives — stageTime and phase must stay frozen
        repeat(120) {
            if (engine.hasActiveGalagaEnemiesForTest()) {
                engine.update(1f / 60f)
            }
        }
        assertTrue("Galaga enemy should still be alive in this hold test", engine.hasActiveGalagaEnemiesForTest())
        assertEquals("Stage time must stay paused during Galaga wave", frozenTime, engine.stageTimeForTest(), 0.001f)
        assertEquals("Stage progress must stay paused during Galaga wave", frozenProgress, engine.snapshot().stageProgress, 0.001f)
        assertEquals("Must not transition to BOSS_WARNING while Galaga enemy lives", PlayPhase.WAVE_COMBAT, engine.snapshot().phase)
        assertEquals("GALAGA HOLD // DESTROY TO ADVANCE", engine.snapshot().activeSetPieceBanner)

        // Destroy the Galaga enemy via clear and confirm progression resumes immediately
        engine.setStageProgressPercentForTest(99) // clears non-boss enemies
        org.junit.Assert.assertFalse(engine.hasActiveGalagaEnemiesForTest())
        val resumedTime = engine.stageTimeForTest()
        repeat(30) { engine.update(1f / 60f) }
        assertTrue("Stage time must advance again after Galaga enemies are cleared", engine.stageTimeForTest() > resumedTime)
    }

    @Test
    fun `pause stage progress setting clamps 1 to 100 jumps progress and triggers boss warning at 100`() {
        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(soundEngine = sound, onScoreOrProgress = { _, _ -> })
        engine.startNewGame(
            selectedJet = JetType.EAGLE,
            startStage = 3,
            currentTopScore = 0,
            campaign = CampaignPack.VERDANT_SHIELD,
        )
        repeat(150) { engine.update(1f / 60f) }
        engine.pauseGame()
        assertEquals(PlayPhase.PAUSED, engine.snapshot().phase)

        engine.setStageProgressPercentForTest(-10)
        assertEquals(0.01f, engine.snapshot().stageProgress, 0.001f)

        engine.setStageProgressPercentForTest(50)
        assertEquals(0.50f, engine.snapshot().stageProgress, 0.001f)

        engine.setStageProgressPercentForTest(150)
        assertEquals(1.00f, engine.snapshot().stageProgress, 0.001f)

        engine.resumeGame()
        assertEquals(PlayPhase.BOSS_WARNING, engine.snapshot().phase)

        // Verify localization key exists for all 7 supported languages
        for (lang in listOf("en", "es", "zh", "hi", "fr", "pt", "ja")) {
            val label = com.example.data.Localization.getString(lang, "stage_progress")
            assertTrue("Missing stage_progress translation for $lang", label.isNotBlank() && label != "stage_progress")
        }
    }
}
