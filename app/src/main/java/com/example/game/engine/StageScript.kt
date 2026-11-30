package com.example.game.engine

import com.example.game.model.CampaignPack
import com.example.game.model.EnemyBehavior
import com.example.game.model.EnemyEntity
import com.example.game.model.EnemyKind
import com.example.game.model.PickupKind
import com.example.game.model.WORLD_WIDTH
import kotlin.random.Random

data class WaveEvent(
    val triggerTimeSec: Float,
    val spawnAction: (nextId: () -> Int) -> List<EnemyEntity>,
)

object StageScript {

    const val STAGE_DURATION_SEC = 28f

    data class CampEnemies(
        val scout: EnemyKind,
        val interceptor: EnemyKind,
        val chopper: EnemyKind,
        val bomber: EnemyKind,
        val cruiser: EnemyKind,
        val ace: EnemyKind,
    )

    private fun getCampEnemies(campaign: CampaignPack): CampEnemies {
        return when (campaign) {
            CampaignPack.VERDANT_SHIELD -> CampEnemies(
                scout = EnemyKind.FOREST_SCOUT,
                interceptor = EnemyKind.FOREST_SCOUT,
                chopper = EnemyKind.FOREST_CANOPY_CHOPPER,
                bomber = EnemyKind.FOREST_CANOPY_CHOPPER,
                cruiser = EnemyKind.FOREST_RIVER_BARGE,
                ace = EnemyKind.FOREST_SCOUT,
            )
            CampaignPack.SUNBURST_FURY -> CampEnemies(
                scout = EnemyKind.DESERT_INTERCEPTOR,
                interceptor = EnemyKind.DESERT_INTERCEPTOR,
                chopper = EnemyKind.DESERT_INTERCEPTOR,
                bomber = EnemyKind.DESERT_STRATA_BOMBER,
                cruiser = EnemyKind.DESERT_HALFTRAK,
                ace = EnemyKind.DESERT_STRATA_BOMBER,
            )
            CampaignPack.CRIMSON_ECLIPSE -> CampEnemies(
                scout = EnemyKind.CITADEL_MAGMA_DRONE,
                interceptor = EnemyKind.CITADEL_MAGMA_DRONE,
                chopper = EnemyKind.CITADEL_MAGMA_DRONE,
                bomber = EnemyKind.CITADEL_STALKER_ACE,
                cruiser = EnemyKind.CITADEL_BASTION_CRUISER,
                ace = EnemyKind.CITADEL_STALKER_ACE,
            )
        }
    }

    fun buildWavesForStage(
        stageNumber: Int,
        campaign: CampaignPack = CampaignPack.VERDANT_SHIELD,
    ): List<WaveEvent> {
        val clampedStage = stageNumber.coerceIn(1, CampaignPack.STAGES_PER_CAMPAIGN)
        val rng = Random(campaign.number * 10_007 + clampedStage * 97)
        val waveCount = when {
            clampedStage % 10 == 0 -> 8
            clampedStage % 5 == 0 -> 7
            else -> 6
        }
        val chapterTier = (clampedStage - 1) / 10 // 0..9 (every 10 stages)
        val stageProgress = (clampedStage - 1).toFloat() / (CampaignPack.STAGES_PER_CAMPAIGN - 1)
        val earlyGrace = if (clampedStage <= 10) 0.82f + clampedStage * 0.018f else 1.0f
        val hpScale = (0.80f + stageProgress * 0.58f + chapterTier * 0.16f) * campaign.hpFactor * earlyGrace
        val speedScale = (0.92f + stageProgress * 0.38f + chapterTier * 0.05f) * campaign.speedFactor
        val camp = getCampEnemies(campaign)

        fun makeEnemy(
            nextId: () -> Int,
            kind: EnemyKind,
            behavior: EnemyBehavior,
            x: Float,
            y: Float,
            vy: Float,
            dropPickup: PickupKind? = null,
            phaseSeed: Float = 0f,
        ): EnemyEntity {
            val scaledHp = (kind.baseHp * hpScale).toInt().coerceAtLeast(kind.baseHp)
            return EnemyEntity(
                id = nextId(),
                kind = kind,
                behavior = behavior,
                x = x.coerceIn(28f, WORLD_WIDTH - 28f),
                y = y,
                vy = vy * speedScale,
                hp = scaledHp,
                maxHp = scaledHp,
                dropPickup = dropPickup,
                phaseSeed = phaseSeed,
            )
        }

        val timings = listOf(1.0f, 4.4f, 8.0f, 11.8f, 15.6f, 19.4f, 22.8f, 25.4f)
        val events = mutableListOf<WaveEvent>()

        for (w in 0 until waveCount) {
            val triggerSec = timings[w]
            val templateIdx = (w + clampedStage + campaign.number * 3) % 7
            val waveSeed = rng.nextInt()
            events.add(
                WaveEvent(triggerSec) { nextId ->
                    val waveRng = Random(waveSeed)
                    val dropA = when {
                        w == 0 || w == 3 -> PickupKind.POWER
                        w % 2 == 1 -> PickupKind.MEDAL
                        else -> null
                    }
                    val dropB = if (w == waveCount - 1) PickupKind.BOMB else PickupKind.MEDAL

                    when (templateIdx) {
                        0 -> {
                            val count = 3 + (chapterTier / 3).coerceAtMost(3)
                            (0 until count).map { i ->
                                val frac = if (count <= 1) 0.5f else i.toFloat() / (count - 1)
                                val kind = if (chapterTier >= 1 && i == count / 2) camp.ace else camp.scout
                                makeEnemy(
                                    nextId = nextId,
                                    kind = kind,
                                    behavior = EnemyBehavior.STRAIGHT_DOWN,
                                    x = 46f + frac * (WORLD_WIDTH - 92f),
                                    y = -24f - kotlin.math.abs(i - count / 2) * 22f,
                                    vy = 136f,
                                    dropPickup = if (i == count / 2) dropA else null,
                                )
                            }
                        }
                        1 -> {
                            val count = 3 + (chapterTier / 4).coerceAtMost(2)
                            (0 until count).map { i ->
                                val x = 52f + i * ((WORLD_WIDTH - 104f) / (count - 1).coerceAtLeast(1))
                                makeEnemy(
                                    nextId = nextId,
                                    kind = if (campaign == CampaignPack.CRIMSON_ECLIPSE && i == 1) camp.ace else camp.interceptor,
                                    behavior = EnemyBehavior.SINE_SWOOP,
                                    x = x,
                                    y = -26f - i * 24f,
                                    vy = 114f,
                                    dropPickup = if (i == count - 1) dropA else null,
                                    phaseSeed = i * 1.1f + waveRng.nextFloat() * 0.4f,
                                )
                            }
                        }
                        2 -> {
                            listOf(
                                makeEnemy(nextId, camp.chopper, EnemyBehavior.HOVER_AND_SPREAD, 92f, -32f, 78f, dropA),
                                makeEnemy(nextId, camp.chopper, EnemyBehavior.HOVER_AND_SPREAD, WORLD_WIDTH - 92f, -42f, 78f, PickupKind.MEDAL),
                                makeEnemy(nextId, camp.scout, EnemyBehavior.STRAIGHT_DOWN, WORLD_WIDTH * 0.5f, -52f, 145f),
                            )
                        }
                        3 -> {
                            val cx = if (waveRng.nextBoolean()) WORLD_WIDTH * 0.34f else WORLD_WIDTH * 0.66f
                            listOf(
                                makeEnemy(nextId, camp.cruiser, EnemyBehavior.NAVAL_CRUISE, cx, -58f, 44f, dropB),
                                makeEnemy(nextId, camp.scout, EnemyBehavior.DIVE_BANK_LEFT, 52f, -24f, 148f),
                                makeEnemy(nextId, camp.scout, EnemyBehavior.DIVE_BANK_RIGHT, WORLD_WIDTH - 52f, -24f, 148f, dropA),
                            )
                        }
                        4 -> {
                            val count = 4 + (chapterTier / 4).coerceAtMost(2)
                            (0 until count).map { i ->
                                makeEnemy(
                                    nextId = nextId,
                                    kind = if (i % 3 == 0 && chapterTier >= 2) camp.interceptor else camp.scout,
                                    behavior = if (i % 2 == 0) EnemyBehavior.DIVE_BANK_RIGHT else EnemyBehavior.DIVE_BANK_LEFT,
                                    x = 40f + i * ((WORLD_WIDTH - 80f) / (count - 1).coerceAtLeast(1)),
                                    y = -24f - i * 22f,
                                    vy = 150f,
                                    dropPickup = if (i == count - 1) dropA else null,
                                )
                            }
                        }
                        5 -> {
                            listOf(
                                makeEnemy(nextId, camp.bomber, EnemyBehavior.HOVER_AND_SPREAD, WORLD_WIDTH * 0.5f, -48f, 55f, dropA),
                                makeEnemy(nextId, camp.chopper, EnemyBehavior.HOVER_AND_SPREAD, 64f, -36f, 74f),
                                makeEnemy(nextId, camp.chopper, EnemyBehavior.HOVER_AND_SPREAD, WORLD_WIDTH - 64f, -36f, 74f, PickupKind.MEDAL),
                            )
                        }
                        else -> {
                            val list = mutableListOf(
                                makeEnemy(nextId, camp.ace, EnemyBehavior.ACE_FLANK, 76f, -30f, 132f, dropA),
                                makeEnemy(nextId, camp.ace, EnemyBehavior.ACE_FLANK, WORLD_WIDTH - 76f, -30f, 132f, PickupKind.MEDAL),
                            )
                            if (clampedStage % 5 == 0 || campaign != CampaignPack.VERDANT_SHIELD) {
                                list.add(makeEnemy(nextId, camp.bomber, EnemyBehavior.HOVER_AND_SPREAD, WORLD_WIDTH * 0.5f, -54f, 56f, dropB))
                            }
                            list
                        }
                    }
                }
            )
        }

        return events
    }

    fun buildEndlessWave(
        waveNumber: Int,
        loopTier: Int,
        rng: Random,
        nextId: () -> Int,
    ): List<EnemyEntity> {
        val difficultyTier = (waveNumber - 1) / 10
        val earlyEndlessGrace = if (waveNumber <= 3) 0.82f else 1.0f
        val hpMult = (0.85f + difficultyTier * 0.32f) * earlyEndlessGrace
        val hpBonusSmall = ((loopTier - 1) * 2 + (waveNumber - 1) / 3 + difficultyTier * 3).coerceAtMost(28)
        val hpBonusHeavy = ((loopTier - 1) * 8 + (waveNumber - 1) * 2 + difficultyTier * 16).coerceAtMost(120)
        val speedScale = (0.92f + (waveNumber - 1) * 0.024f + difficultyTier * 0.11f + (loopTier - 1) * 0.08f).coerceAtMost(1.85f)
        val extraEscorts = difficultyTier.coerceAtMost(4)

        // Rotate camps every 10 endless waves so players experience all 3 camp-exclusive rosters
        val campIndex = ((waveNumber - 1) / 10) % 3
        val campaign = when (campIndex) {
            1 -> CampaignPack.SUNBURST_FURY
            2 -> CampaignPack.CRIMSON_ECLIPSE
            else -> CampaignPack.VERDANT_SHIELD
        }
        val camp = getCampEnemies(campaign)

        fun spawn(
            kind: EnemyKind,
            behavior: EnemyBehavior,
            x: Float,
            y: Float,
            vy: Float,
            dropPickup: PickupKind? = null,
            phaseSeed: Float = 0f,
        ): EnemyEntity {
            val bonus = when (kind) {
                EnemyKind.FOREST_RIVER_BARGE, EnemyKind.DESERT_STRATA_BOMBER, EnemyKind.CITADEL_BASTION_CRUISER, EnemyKind.DESERT_HALFTRAK -> hpBonusHeavy
                EnemyKind.FOREST_CANOPY_CHOPPER, EnemyKind.CITADEL_STALKER_ACE -> hpBonusSmall * 2
                else -> hpBonusSmall
            }
            val scaledHp = ((kind.baseHp + bonus) * hpMult).toInt().coerceAtLeast(kind.baseHp)
            return EnemyEntity(
                id = nextId(),
                kind = kind,
                behavior = behavior,
                x = x.coerceIn(28f, WORLD_WIDTH - 28f),
                y = y,
                vy = vy * speedScale,
                hp = scaledHp,
                maxHp = scaledHp,
                dropPickup = dropPickup,
                phaseSeed = phaseSeed,
            )
        }

        val powerOrMedal = if (waveNumber == 1 || waveNumber % 3 == 0) PickupKind.POWER else PickupKind.MEDAL
        val bombOrMedal = if (waveNumber % 4 == 0) PickupKind.BOMB else PickupKind.MEDAL
        val template = (waveNumber - 1) % 6

        val baseList = when (template) {
            0 -> {
                val count = (4 + (waveNumber / 6).coerceAtMost(3) + (extraEscorts / 2)).coerceAtMost(9)
                (0 until count).map { i ->
                    val frac = if (count <= 1) 0.5f else i.toFloat() / (count - 1)
                    val x = 44f + frac * (WORLD_WIDTH - 88f)
                    val y = -24f - kotlin.math.abs(i - count / 2) * 24f
                    val kind = if ((waveNumber >= 4 || difficultyTier >= 1) && i == count / 2) camp.ace else camp.scout
                    val drop = when (i) {
                        count / 2 -> powerOrMedal
                        count - 1 -> PickupKind.MEDAL
                        else -> null
                    }
                    spawn(kind, EnemyBehavior.STRAIGHT_DOWN, x, y, 138f, drop)
                }
            }
            1 -> {
                val count = (4 + (waveNumber / 8).coerceAtMost(2) + (extraEscorts / 2)).coerceAtMost(8)
                (0 until count).map { i ->
                    val x = 52f + i * ((WORLD_WIDTH - 104f) / (count - 1).coerceAtLeast(1))
                    spawn(
                        kind = if (i % 2 == 0 || difficultyTier >= 2) camp.interceptor else camp.scout,
                        behavior = EnemyBehavior.SINE_SWOOP,
                        x = x,
                        y = -24f - i * 20f,
                        vy = 118f,
                        dropPickup = if (i == count - 1) powerOrMedal else if (i == 0) PickupKind.MEDAL else null,
                        phaseSeed = i * 0.95f + rng.nextFloat() * 0.5f,
                    )
                }
            }
            2 -> {
                listOf(
                    spawn(camp.chopper, EnemyBehavior.HOVER_AND_SPREAD, 84f, -34f, 80f, powerOrMedal),
                    spawn(camp.chopper, EnemyBehavior.HOVER_AND_SPREAD, WORLD_WIDTH - 84f, -44f, 80f, bombOrMedal),
                    spawn(camp.scout, EnemyBehavior.DIVE_BANK_RIGHT, 42f, -22f, 148f),
                    spawn(camp.scout, EnemyBehavior.DIVE_BANK_LEFT, WORLD_WIDTH - 42f, -22f, 148f),
                )
            }
            3 -> {
                val cx = WORLD_WIDTH * (0.35f + rng.nextFloat() * 0.30f)
                listOf(
                    spawn(camp.cruiser, EnemyBehavior.NAVAL_CRUISE, cx, -58f, 46f, bombOrMedal),
                    spawn(camp.interceptor, EnemyBehavior.SINE_SWOOP, 62f, -30f, 124f, PickupKind.MEDAL, phaseSeed = 0.4f),
                    spawn(camp.interceptor, EnemyBehavior.SINE_SWOOP, WORLD_WIDTH - 62f, -30f, 124f, powerOrMedal, phaseSeed = 2.6f),
                )
            }
            4 -> {
                listOf(
                    spawn(camp.bomber, EnemyBehavior.HOVER_AND_SPREAD, WORLD_WIDTH * 0.5f, -48f, 56f, powerOrMedal),
                    spawn(camp.ace, EnemyBehavior.ACE_FLANK, 64f, -32f, 132f, PickupKind.MEDAL),
                    spawn(camp.ace, EnemyBehavior.ACE_FLANK, WORLD_WIDTH - 64f, -32f, 132f, bombOrMedal),
                )
            }
            else -> {
                listOf(
                    spawn(camp.bomber, EnemyBehavior.HOVER_AND_SPREAD, 102f, -48f, 56f, powerOrMedal),
                    spawn(camp.cruiser, EnemyBehavior.NAVAL_CRUISE, WORLD_WIDTH - 102f, -62f, 48f, bombOrMedal),
                    spawn(camp.ace, EnemyBehavior.ACE_FLANK, WORLD_WIDTH * 0.5f, -30f, 140f, PickupKind.MEDAL),
                    spawn(camp.interceptor, EnemyBehavior.DIVE_BANK_RIGHT, 44f, -24f, 148f),
                    spawn(camp.interceptor, EnemyBehavior.DIVE_BANK_LEFT, WORLD_WIDTH - 44f, -24f, 148f),
                )
            }
        }

        if (extraEscorts == 0) return baseList

        val result = baseList.toMutableList()
        for (k in 0 until extraEscorts) {
            val sideX = if (k % 2 == 0) 48f + k * 14f else WORLD_WIDTH - 48f - k * 14f
            val escortKind = if (difficultyTier >= 2 && k == 0) camp.ace else camp.interceptor
            result.add(
                spawn(
                    kind = escortKind,
                    behavior = if (k % 2 == 0) EnemyBehavior.DIVE_BANK_RIGHT else EnemyBehavior.DIVE_BANK_LEFT,
                    x = sideX,
                    y = -36f - k * 24f,
                    vy = 144f,
                )
            )
        }
        return result
    }
}
