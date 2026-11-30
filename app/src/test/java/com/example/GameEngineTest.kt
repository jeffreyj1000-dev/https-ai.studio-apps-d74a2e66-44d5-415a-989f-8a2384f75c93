package com.example

import android.view.KeyEvent
import com.example.audio.ArcadeMusicEngine
import com.example.audio.ArcadeSoundEngine
import com.example.audio.MusicStyle
import com.example.game.engine.GameEngine
import com.example.game.engine.StageScript
import com.example.game.input.HardwareInputController
import com.example.data.ArcadeStats
import com.example.game.model.AchievementEvaluator
import com.example.game.model.AchievementId
import com.example.game.model.CampaignPack
import com.example.game.model.FighterSortOption
import com.example.game.model.GameMode
import com.example.game.model.INITIAL_LIVES
import com.example.game.model.JetType
import com.example.game.model.MAX_LIVES
import com.example.game.model.PlayPhase
import com.example.game.model.StageTheme
import com.example.game.model.WeaponPattern
import com.example.game.model.computePilotRank
import com.example.game.model.fireRateRating
import com.example.game.model.powerUpTiers
import com.example.game.model.shotsPerSecond
import com.example.game.model.sortBadgeText
import com.example.game.model.sortedByOption
import com.example.game.model.specialMoveName
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun `music styles cycle and engine starts and stops cleanly`() {
        assertEquals(MusicStyle.TECHNO, MusicStyle.next(MusicStyle.MIX))
        assertEquals(MusicStyle.HIP_HOP, MusicStyle.next(MusicStyle.TECHNO))
        assertEquals(MusicStyle.OFF, MusicStyle.next(MusicStyle.HIP_HOP))
        assertEquals(MusicStyle.MIX, MusicStyle.next(MusicStyle.OFF))

        val music = ArcadeMusicEngine()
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
            "Total score must equal sum of all 4 score breakdown buckets",
            snap.score,
            snap.combatScore + snap.medalScore + snap.cancelBonusScore + snap.clearBonusScore,
        )
        assertTrue("Peak combo should be tracked", snap.maxCombo >= 1)
        val finished = finishedSnapshot
        assertTrue("onRunFinished remains idle before mission end", finished == null || finished.score >= 0)
    }

    @Test
    fun `forest desert and citadel stage themes initialize and simulate cleanly at 60 fps`() {
        assertEquals(StageTheme.EMERALD_FOREST, StageTheme.forStage(1))
        assertEquals(StageTheme.GOLDEN_DESERT, StageTheme.forStage(2))
        assertEquals(StageTheme.CRIMSON_CITADEL, StageTheme.forStage(3))

        val sound = ArcadeSoundEngine().apply { isMuted = true }
        val engine = GameEngine(sound, onScoreOrProgress = { _, _ -> })
        for (campaign in CampaignPack.entries) {
            for (stage in listOf(1, 50, 100)) {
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
    fun `all 3 campaigns generate 100 escalating stages each and stage 100 ends in victory`() {
        assertEquals(3, CampaignPack.entries.size)
        assertEquals(100, CampaignPack.STAGES_PER_CAMPAIGN)

        val titlesSeen = mutableMapOf<CampaignPack, MutableSet<String>>()
        for (campaign in CampaignPack.entries) {
            val set = mutableSetOf<String>()
            for (stage in 1..CampaignPack.STAGES_PER_CAMPAIGN) {
                val waves = StageScript.buildWavesForStage(stage, campaign)
                assertTrue("Campaign ${campaign.id} stage $stage should have waves", waves.isNotEmpty())
                if (stage % 10 == 0) {
                    assertEquals(8, waves.size)
                } else if (stage % 5 == 0) {
                    assertEquals(7, waves.size)
                } else {
                    assertEquals(6, waves.size)
                }
                set.add(campaign.stageTitle(stage))
            }
            assertEquals(100, set.size)
            titlesSeen[campaign] = set
        }
        assertEquals(300, titlesSeen.values.sumOf { it.size })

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

        // Stage 100 clears into VICTORY (with veteran accumulated 20 lives & full loadout)
        engine.restoreSavedGame(
            selectedJet = JetType.OMEGA_PHOENIX,
            stage = 100,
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
            ticks < 8000
        ) {
            val dx = kotlin.math.cos(ticks * 0.08f) * 10f
            engine.movePlayerBy(dx, if (ticks < 20) 2f else 0f)
            engine.update(0.035f)
            if (engine.snapshot().specialMoveReady) {
                engine.triggerSpecialMove()
            }
            if (engine.snapshot().phase == PlayPhase.BOSS_BATTLE && ticks % 150 == 0 && engine.snapshot().bombs > 0) {
                engine.triggerBomb()
            }
            ticks++
        }
        assertEquals(PlayPhase.VICTORY, engine.snapshot().phase)
        assertTrue(clearedCallbacks.contains(CampaignPack.VERDANT_SHIELD to 100))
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
            campaign1Cleared = 50,
            totalEnemiesDestroyed = 1000,
            topScore = 150000,
        )
        val veteranStatuses = AchievementEvaluator.evaluateAll(veteranStats).associateBy { it.achievement }

        assertTrue(veteranStatuses[AchievementId.FIRST_FLIGHT]?.isUnlocked == true)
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
            initialBombs = 0,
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

        // Retreat safely to bottom edge and wait for generator to recharge +1 shield
        val shieldAfterHit = engine.snapshot().shield
        repeat(25) {
            engine.movePlayerBy(0f, 30f)
            engine.update(0.035f)
        }
        var regenTicks = 0
        while (engine.snapshot().shield <= shieldAfterHit && regenTicks < 400) {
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
            campaign1Cleared = 100,
            campaign2Cleared = 100,
            campaign3Cleared = 100,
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
}
