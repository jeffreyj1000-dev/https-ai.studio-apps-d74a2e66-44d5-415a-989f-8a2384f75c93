package com.example.game.engine

import com.example.game.model.BossRarity
import com.example.game.model.CampaignPack
import com.example.game.model.EnemyBehavior
import com.example.game.model.EnemyEntity
import com.example.game.model.EnemyKind
import com.example.game.model.PickupKind
import com.example.game.model.StageLengthClass
import com.example.game.model.WORLD_WIDTH
import kotlin.math.roundToInt
import kotlin.random.Random

data class WaveEvent(
    val triggerTimeSec: Float,
    val setPieceBanner: String? = null,
    val spawnAction: (nextId: () -> Int) -> List<EnemyEntity>,
)

data class StageSpec(
    val lengthClass: StageLengthClass,
    val durationSec: Float,
    val waves: List<WaveEvent>,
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

    val forestRoster = listOf(
        EnemyKind.FOREST_SCOUT,
        EnemyKind.FOREST_WASP_DART,
        EnemyKind.FOREST_HORNET_SWARMER,
        EnemyKind.FOREST_FERN_GLIDER,
        EnemyKind.FOREST_TEMPEST_DRONE,
        EnemyKind.FOREST_VINE_SPINNER,
        EnemyKind.FOREST_MANTIS_INTERCEPTOR,
        EnemyKind.FOREST_CANOPY_CHOPPER,
        EnemyKind.FOREST_RAPTOR_CHOPPER,
        EnemyKind.FOREST_EMERALD_AEGIS,
        EnemyKind.FOREST_CANOPY_SNIPER,
        EnemyKind.FOREST_BLIGHT_VALKYRIE,
        EnemyKind.FOREST_APEX_REAPER,
        EnemyKind.FOREST_SPORE_CARRIER,
        EnemyKind.FOREST_BRAMBLE_BOMBER,
        EnemyKind.FOREST_MOSS_MORTAR,
        EnemyKind.FOREST_SWAMP_SKIMMER,
        EnemyKind.FOREST_IRONBARK_TANK,
        EnemyKind.FOREST_TORRENT_GUNBOAT,
        EnemyKind.FOREST_RIVER_BARGE,
    )

    val desertRoster = listOf(
        EnemyKind.DESERT_INTERCEPTOR,
        EnemyKind.DESERT_SAND_VIPER,
        EnemyKind.DESERT_JACKAL_HOUND,
        EnemyKind.DESERT_HEATWAVE_DRONE,
        EnemyKind.DESERT_SIROCCO_GLIDER,
        EnemyKind.DESERT_MIRAGE_JET,
        EnemyKind.DESERT_FALCON_STRIKER,
        EnemyKind.DESERT_SCORPION_CHOPPER,
        EnemyKind.DESERT_SUNFORGE_TITAN,
        EnemyKind.DESERT_SOLAR_LANCER,
        EnemyKind.DESERT_NOMAD_ACE,
        EnemyKind.DESERT_DUST_PHANTOM,
        EnemyKind.DESERT_SCARAB_MINELAYER,
        EnemyKind.DESERT_STRATA_BOMBER,
        EnemyKind.DESERT_SPHINX_BOMBER,
        EnemyKind.DESERT_DUNE_BUGGY,
        EnemyKind.DESERT_HALFTRAK,
        EnemyKind.DESERT_CANYON_ARTILLERY,
        EnemyKind.DESERT_PYRAMID_BARGE,
        EnemyKind.DESERT_OBELISK_FRIGATE,
    )

    val citadelRoster = listOf(
        EnemyKind.CITADEL_MAGMA_DRONE,
        EnemyKind.CITADEL_DOOM_LOCUST,
        EnemyKind.CITADEL_VOID_WISP,
        EnemyKind.CITADEL_PRISM_ORB,
        EnemyKind.CITADEL_EMBER_SHRIKE,
        EnemyKind.CITADEL_RIFT_LANCER,
        EnemyKind.CITADEL_ONYX_CHOPPER,
        EnemyKind.CITADEL_PULSE_SENTINEL,
        EnemyKind.CITADEL_ASH_VALKYRIE,
        EnemyKind.CITADEL_SHADOW_REAPER,
        EnemyKind.CITADEL_SCARLET_SERAPH,
        EnemyKind.CITADEL_STALKER_ACE,
        EnemyKind.CITADEL_CINDER_MINELAYER,
        EnemyKind.CITADEL_FURNACE_BOMBER,
        EnemyKind.CITADEL_ECLIPSE_DREADWING,
        EnemyKind.CITADEL_BASALT_ARTILLERY,
        EnemyKind.CITADEL_OBSIDIAN_TANK,
        EnemyKind.CITADEL_BASTION_CRUISER,
        EnemyKind.CITADEL_MAGMA_LEVIATHAN,
    )

    fun signatureBehaviorFor(kind: EnemyKind, fallback: EnemyBehavior): EnemyBehavior = when (kind) {
        // Forest unique behaviors
        EnemyKind.FOREST_WASP_DART -> EnemyBehavior.BURST_DASH
        EnemyKind.FOREST_VINE_SPINNER -> EnemyBehavior.ORBIT_SPIRAL
        EnemyKind.FOREST_MOSS_MORTAR -> EnemyBehavior.MORTAR_LOB
        EnemyKind.FOREST_FERN_GLIDER -> EnemyBehavior.SIDE_SWEEP
        EnemyKind.FOREST_SWAMP_SKIMMER -> EnemyBehavior.ZIGZAG_STRAFE
        EnemyKind.FOREST_CANOPY_SNIPER -> EnemyBehavior.SNIPER_PAUSE
        EnemyKind.FOREST_BRAMBLE_BOMBER -> EnemyBehavior.OSCILLATING_WALL
        EnemyKind.FOREST_HORNET_SWARMER -> EnemyBehavior.ZIGZAG_STRAFE
        EnemyKind.FOREST_MANTIS_INTERCEPTOR -> EnemyBehavior.PINCER_FLANK
        EnemyKind.FOREST_SPORE_CARRIER -> EnemyBehavior.MINE_LAYER
        EnemyKind.FOREST_IRONBARK_TANK -> EnemyBehavior.MORTAR_LOB
        EnemyKind.FOREST_RAPTOR_CHOPPER -> EnemyBehavior.TWIN_SYNC
        EnemyKind.FOREST_TORRENT_GUNBOAT -> EnemyBehavior.NAVAL_CRUISE
        EnemyKind.FOREST_BLIGHT_VALKYRIE -> EnemyBehavior.CORKSCREW_DIVE
        EnemyKind.FOREST_TEMPEST_DRONE -> EnemyBehavior.FIGURE_EIGHT
        EnemyKind.FOREST_APEX_REAPER -> EnemyBehavior.STEALTH_FADE
        EnemyKind.FOREST_EMERALD_AEGIS -> EnemyBehavior.EMP_PULSE

        // Desert unique behaviors
        EnemyKind.DESERT_MIRAGE_JET -> EnemyBehavior.TELEPORT_BLINK
        EnemyKind.DESERT_SAND_VIPER -> EnemyBehavior.ZIGZAG_STRAFE
        EnemyKind.DESERT_DUNE_BUGGY -> EnemyBehavior.BURST_DASH
        EnemyKind.DESERT_SCORPION_CHOPPER -> EnemyBehavior.BOOMERANG_DIVE
        EnemyKind.DESERT_SCARAB_MINELAYER -> EnemyBehavior.MINE_LAYER
        EnemyKind.DESERT_SOLAR_LANCER -> EnemyBehavior.SNIPER_PAUSE
        EnemyKind.DESERT_SIROCCO_GLIDER -> EnemyBehavior.BOOMERANG_DIVE
        EnemyKind.DESERT_PYRAMID_BARGE -> EnemyBehavior.NAVAL_CRUISE
        EnemyKind.DESERT_NOMAD_ACE -> EnemyBehavior.REAR_AMBUSH
        EnemyKind.DESERT_HEATWAVE_DRONE -> EnemyBehavior.OSCILLATING_WALL
        EnemyKind.DESERT_CANYON_ARTILLERY -> EnemyBehavior.MORTAR_LOB
        EnemyKind.DESERT_FALCON_STRIKER -> EnemyBehavior.BURST_DASH
        EnemyKind.DESERT_OBELISK_FRIGATE -> EnemyBehavior.SIDE_SWEEP
        EnemyKind.DESERT_JACKAL_HOUND -> EnemyBehavior.KAMIKAZE_LOCK
        EnemyKind.DESERT_SPHINX_BOMBER -> EnemyBehavior.MINE_LAYER
        EnemyKind.DESERT_DUST_PHANTOM -> EnemyBehavior.STEALTH_FADE
        EnemyKind.DESERT_SUNFORGE_TITAN -> EnemyBehavior.EMP_PULSE

        // Citadel unique behaviors
        EnemyKind.CITADEL_VOID_WISP -> EnemyBehavior.TELEPORT_BLINK
        EnemyKind.CITADEL_EMBER_SHRIKE -> EnemyBehavior.CORKSCREW_DIVE
        EnemyKind.CITADEL_ASH_VALKYRIE -> EnemyBehavior.FIGURE_EIGHT
        EnemyKind.CITADEL_BASALT_ARTILLERY -> EnemyBehavior.MORTAR_LOB
        EnemyKind.CITADEL_ONYX_CHOPPER -> EnemyBehavior.EMP_PULSE
        EnemyKind.CITADEL_FURNACE_BOMBER -> EnemyBehavior.ORBIT_SPIRAL
        EnemyKind.CITADEL_RIFT_LANCER -> EnemyBehavior.SNIPER_PAUSE
        EnemyKind.CITADEL_CINDER_MINELAYER -> EnemyBehavior.MINE_LAYER
        EnemyKind.CITADEL_SHADOW_REAPER -> EnemyBehavior.STEALTH_FADE
        EnemyKind.CITADEL_MAGMA_LEVIATHAN -> EnemyBehavior.NAVAL_CRUISE
        EnemyKind.CITADEL_PRISM_ORB -> EnemyBehavior.ORBIT_SPIRAL
        EnemyKind.CITADEL_DOOM_LOCUST -> EnemyBehavior.BOOMERANG_DIVE
        EnemyKind.CITADEL_PULSE_SENTINEL -> EnemyBehavior.EMP_PULSE
        EnemyKind.CITADEL_SCARLET_SERAPH -> EnemyBehavior.TWIN_SYNC
        EnemyKind.CITADEL_OBSIDIAN_TANK -> EnemyBehavior.OSCILLATING_WALL
        EnemyKind.CITADEL_ECLIPSE_DREADWING -> EnemyBehavior.REAR_AMBUSH

        // Galaga formation units keep their wave-assigned formation choreography
        EnemyKind.GALAGA_BEE_SCOUT,
        EnemyKind.GALAGA_BEE_LANCER,
        EnemyKind.GALAGA_BUTTERFLY_SWOOP,
        EnemyKind.GALAGA_BUTTERFLY_ELITE,
        EnemyKind.GALAGA_BOSS_GUARD,
        EnemyKind.GALAGA_BOSS_EMPEROR -> fallback

        else -> fallback
    }

    private fun pick(list: List<EnemyKind>, index: Int): EnemyKind =
        list[((index % list.size) + list.size) % list.size]

    private fun getCampEnemies(campaign: CampaignPack, stageNumber: Int = 1, waveIndex: Int = 0): CampEnemies {
        val seed = (stageNumber - 1) * 3 + waveIndex
        return when (campaign) {
            CampaignPack.VERDANT_SHIELD -> CampEnemies(
                scout = pick(listOf(EnemyKind.FOREST_SCOUT, EnemyKind.FOREST_WASP_DART, EnemyKind.FOREST_HORNET_SWARMER, EnemyKind.FOREST_TEMPEST_DRONE), seed),
                interceptor = pick(listOf(EnemyKind.FOREST_FERN_GLIDER, EnemyKind.FOREST_VINE_SPINNER, EnemyKind.FOREST_MANTIS_INTERCEPTOR, EnemyKind.FOREST_SCOUT), seed + 1),
                chopper = pick(listOf(EnemyKind.FOREST_CANOPY_CHOPPER, EnemyKind.FOREST_RAPTOR_CHOPPER, EnemyKind.FOREST_EMERALD_AEGIS), seed),
                bomber = pick(listOf(EnemyKind.FOREST_SPORE_CARRIER, EnemyKind.FOREST_BRAMBLE_BOMBER, EnemyKind.FOREST_CANOPY_CHOPPER), seed + 2),
                cruiser = pick(listOf(EnemyKind.FOREST_RIVER_BARGE, EnemyKind.FOREST_SWAMP_SKIMMER, EnemyKind.FOREST_MOSS_MORTAR, EnemyKind.FOREST_IRONBARK_TANK, EnemyKind.FOREST_TORRENT_GUNBOAT), seed),
                ace = pick(listOf(EnemyKind.FOREST_CANOPY_SNIPER, EnemyKind.FOREST_BLIGHT_VALKYRIE, EnemyKind.FOREST_APEX_REAPER, EnemyKind.FOREST_MANTIS_INTERCEPTOR), seed + 1),
            )
            CampaignPack.SUNBURST_FURY -> CampEnemies(
                scout = pick(listOf(EnemyKind.DESERT_INTERCEPTOR, EnemyKind.DESERT_SAND_VIPER, EnemyKind.DESERT_JACKAL_HOUND, EnemyKind.DESERT_HEATWAVE_DRONE), seed),
                interceptor = pick(listOf(EnemyKind.DESERT_MIRAGE_JET, EnemyKind.DESERT_SIROCCO_GLIDER, EnemyKind.DESERT_FALCON_STRIKER, EnemyKind.DESERT_INTERCEPTOR), seed + 1),
                chopper = pick(listOf(EnemyKind.DESERT_SCORPION_CHOPPER, EnemyKind.DESERT_SUNFORGE_TITAN, EnemyKind.DESERT_MIRAGE_JET), seed),
                bomber = pick(listOf(EnemyKind.DESERT_STRATA_BOMBER, EnemyKind.DESERT_SCARAB_MINELAYER, EnemyKind.DESERT_SPHINX_BOMBER), seed + 2),
                cruiser = pick(listOf(EnemyKind.DESERT_HALFTRAK, EnemyKind.DESERT_DUNE_BUGGY, EnemyKind.DESERT_CANYON_ARTILLERY, EnemyKind.DESERT_PYRAMID_BARGE, EnemyKind.DESERT_OBELISK_FRIGATE), seed),
                ace = pick(listOf(EnemyKind.DESERT_SOLAR_LANCER, EnemyKind.DESERT_NOMAD_ACE, EnemyKind.DESERT_DUST_PHANTOM, EnemyKind.DESERT_FALCON_STRIKER), seed + 1),
            )
            CampaignPack.CRIMSON_ECLIPSE -> CampEnemies(
                scout = pick(listOf(EnemyKind.CITADEL_MAGMA_DRONE, EnemyKind.CITADEL_DOOM_LOCUST, EnemyKind.CITADEL_VOID_WISP, EnemyKind.CITADEL_PRISM_ORB), seed),
                interceptor = pick(listOf(EnemyKind.CITADEL_EMBER_SHRIKE, EnemyKind.CITADEL_PRISM_ORB, EnemyKind.CITADEL_VOID_WISP, EnemyKind.CITADEL_DOOM_LOCUST), seed + 1),
                chopper = pick(listOf(EnemyKind.CITADEL_ONYX_CHOPPER, EnemyKind.CITADEL_PULSE_SENTINEL, EnemyKind.CITADEL_MAGMA_DRONE), seed),
                bomber = pick(listOf(EnemyKind.CITADEL_CINDER_MINELAYER, EnemyKind.CITADEL_FURNACE_BOMBER, EnemyKind.CITADEL_ECLIPSE_DREADWING), seed + 2),
                cruiser = pick(listOf(EnemyKind.CITADEL_BASTION_CRUISER, EnemyKind.CITADEL_BASALT_ARTILLERY, EnemyKind.CITADEL_OBSIDIAN_TANK, EnemyKind.CITADEL_MAGMA_LEVIATHAN), seed),
                ace = pick(listOf(EnemyKind.CITADEL_STALKER_ACE, EnemyKind.CITADEL_RIFT_LANCER, EnemyKind.CITADEL_ASH_VALKYRIE, EnemyKind.CITADEL_SHADOW_REAPER, EnemyKind.CITADEL_SCARLET_SERAPH), seed + 1),
            )
        }
    }

    fun stageLengthClassFor(stageNumber: Int): StageLengthClass {
        val s = stageNumber.coerceIn(1, CampaignPack.STAGES_PER_CAMPAIGN)
        return when {
            s == 1 || (s % 4 == 2 && s % 10 != 0) -> StageLengthClass.BLITZ
            s % 10 == 0 || s % 5 == 0 || s % 7 == 3 -> StageLengthClass.MARATHON
            else -> StageLengthClass.STANDARD
        }
    }

    fun stageLengthMultiplierFor(stageNumber: Int): Float {
        val s = stageNumber.coerceIn(1, CampaignPack.STAGES_PER_CAMPAIGN)
        return when (s % 10) {
            0, 5 -> 2.0f       // 20% of stages: 2x length
            3, 7, 9 -> 1.5f    // 30% of stages: +50% length
            else -> 1.0f       // 50% of stages: unchanged (1,2,4,6,8)
        }
    }

    fun buildStageSpec(
        stageNumber: Int,
        campaign: CampaignPack = CampaignPack.VERDANT_SHIELD,
    ): StageSpec {
        val clampedStage = stageNumber.coerceIn(1, CampaignPack.STAGES_PER_CAMPAIGN)
        val lengthClass = stageLengthClassFor(clampedStage)
        val lengthMult = stageLengthMultiplierFor(clampedStage)
        val rng = Random(campaign.number * 10_007 + clampedStage * 97)
        val baseWaveCount = when (lengthClass) {
            StageLengthClass.BLITZ -> if (clampedStage == 1) 8 else 6 + (clampedStage % 2) * 2
            StageLengthClass.STANDARD -> 12 + (clampedStage % 2) * 2
            StageLengthClass.MARATHON -> when {
                clampedStage % 10 == 0 -> 28
                clampedStage % 5 == 0 -> 24
                else -> 20
            }
        }
        val waveCount = (baseWaveCount * lengthMult).roundToInt().coerceAtLeast(baseWaveCount)
        val waveStepSec = when (lengthClass) {
            StageLengthClass.BLITZ -> 3.8f
            StageLengthClass.STANDARD -> 3.9f
            StageLengthClass.MARATHON -> 4.0f
        }
        val durationSec = 2.2f + waveCount * waveStepSec + 4.8f

        val chapterTier = ((clampedStage - 1) / 50).coerceAtMost(20) // 0..20 smooth tiers across 1,000 stages
        val stageProgress = (clampedStage - 1).toFloat() / (CampaignPack.STAGES_PER_CAMPAIGN - 1)
        val earlyGrace = if (clampedStage <= 10) 0.82f + clampedStage * 0.018f else 1.0f
        val hpScale = (0.80f + stageProgress * 1.45f + chapterTier * 0.08f) * campaign.hpFactor * earlyGrace
        val speedScale = (0.92f + stageProgress * 0.45f + chapterTier * 0.015f) * campaign.speedFactor
        val camp = getCampEnemies(campaign, clampedStage, 0)

        fun applyRarity(
            enemy: EnemyEntity,
            rarity: BossRarity,
        ): EnemyEntity {
            if (rarity == BossRarity.STANDARD) return enemy
            val hpMult = if (rarity == BossRarity.SECRET) 2.4f else 1.75f
            val speedMult = if (rarity == BossRarity.SECRET) 1.24f else 1.15f
            val boostedHp = (enemy.hp * hpMult).toInt().coerceAtLeast(enemy.hp + 3)
            val rarityDrop = if (rarity == BossRarity.SECRET) {
                enemy.dropPickup ?: PickupKind.BOMB
            } else {
                PickupKind.POWER
            }
            return enemy.copy(
                vy = enemy.vy * speedMult,
                hp = boostedHp,
                maxHp = boostedHp,
                dropPickup = rarityDrop,
                rarity = rarity,
            )
        }

        fun makeEnemy(
            nextId: () -> Int,
            kind: EnemyKind,
            behavior: EnemyBehavior,
            x: Float,
            y: Float,
            vy: Float,
            dropPickup: PickupKind? = null,
            phaseSeed: Float = 0f,
            hpOverride: Int? = null,
            rarity: BossRarity = BossRarity.STANDARD,
            anchorX: Float = x,
            anchorY: Float = 110f,
        ): EnemyEntity {
            val scaledHp = hpOverride ?: (kind.baseHp * hpScale).toInt().coerceAtLeast(kind.baseHp)
            val resolvedBehavior = if (clampedStage == 1 && behavior == EnemyBehavior.STRAIGHT_DOWN) {
                behavior
            } else {
                signatureBehaviorFor(kind, behavior)
            }
            val base = EnemyEntity(
                id = nextId(),
                kind = kind,
                behavior = resolvedBehavior,
                x = x.coerceIn(28f, WORLD_WIDTH - 28f),
                y = y,
                vy = vy * speedScale,
                hp = scaledHp,
                maxHp = scaledHp,
                dropPickup = dropPickup,
                phaseSeed = phaseSeed,
                rarity = BossRarity.STANDARD,
                anchorX = anchorX.coerceIn(32f, WORLD_WIDTH - 32f),
                anchorY = anchorY,
            )
            return applyRarity(base, rarity)
        }

        val events = mutableListOf<WaveEvent>()

        for (w in 0 until waveCount) {
            val triggerSec = 0.9f + w * waveStepSec
            val isPopcornWave = w == 0 || (w % 3 == 0 && w != waveCount - 1)
            val isSetPieceWave = (w == waveCount / 2 && waveCount >= 4) ||
                (lengthClass == StageLengthClass.MARATHON && (w == 4 || w == 8 || w == waveCount - 1))
            val isGalagaWave = !isSetPieceWave && !isPopcornWave && (w % 3 == 1 || (w == 2 && clampedStage % 2 == 0))
            val galagaTemplate = when {
                clampedStage <= 3 && campaign == CampaignPack.VERDANT_SHIELD ->
                    11 + ((w + clampedStage) % 2) // Easy V-Wing & Dual-Row intro
                clampedStage <= 12 ->
                    11 + ((w + clampedStage + campaign.number) % 4)
                else ->
                    11 + ((w + clampedStage + campaign.number) % 5) // Full 5-formation Galaga mix incl. Emperor Phalanx
            }
            val templateIdx = when {
                isSetPieceWave -> {
                    val slot = (w + clampedStage + campaign.number) % 5
                    if (slot == 4) 15 else 7 + slot
                }
                isGalagaWave -> galagaTemplate
                isPopcornWave -> if (w % 2 == 0) 0 else 4
                else -> (w + clampedStage + campaign.number * 3) % 7
            }
            val banner: String? = when (templateIdx) {
                7 -> "SET PIECE // ARMADA ESCORT"
                8 -> "SET PIECE // CONVOY AMBUSH"
                9 -> "SET PIECE // CROSSFIRE CORRIDOR"
                10 -> "SET PIECE // CITADEL GAUNTLET"
                11 -> "GALAGA SWARM // V-FORMATION"
                12 -> "GALAGA GRID // DUAL PHALANX"
                13 -> "CHALLENGING STAGE // LOOP RIBBON"
                14 -> "GALAGA ROYAL // GUARD DIAMOND"
                15 -> "GALAGA ARMADA // EMPEROR PHALANX"
                else -> if (w == 0) "POPCORN VANGUARD // ENGAGE!" else null
            }
            val waveSeed = rng.nextInt()
            events.add(
                WaveEvent(triggerTimeSec = triggerSec, setPieceBanner = banner) { nextId ->
                    val waveRng = Random(waveSeed)
                    val camp = getCampEnemies(campaign, clampedStage, w)
                    val dropA = when {
                        w == 0 || w == 3 || w == 7 || w == 11 -> PickupKind.POWER
                        w % 2 == 1 -> PickupKind.MEDAL
                        else -> null
                    }
                    val dropB = if (w == waveCount - 1 || w == 6) PickupKind.BOMB else PickupKind.MEDAL

                    val rawList = when (templateIdx) {
                        0 -> {
                            // Crisp fast "popcorn" scout V-swarm (low HP, snappy rush)
                            val count = (5 + (chapterTier / 4)).coerceAtMost(7)
                            val popcornHp = (camp.scout.baseHp * earlyGrace).toInt().coerceIn(1, 3)
                            (0 until count).map { i ->
                                val frac = if (count <= 1) 0.5f else i.toFloat() / (count - 1)
                                makeEnemy(
                                    nextId = nextId,
                                    kind = camp.scout,
                                    behavior = EnemyBehavior.STRAIGHT_DOWN,
                                    x = 38f + frac * (WORLD_WIDTH - 76f),
                                    y = -20f - kotlin.math.abs(i - count / 2) * 18f,
                                    vy = 152f,
                                    dropPickup = if (i == count / 2) dropA else null,
                                    hpOverride = popcornHp,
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
                            // Fast popcorn bank rush
                            val count = 5 + (chapterTier / 5).coerceAtMost(2)
                            val popcornHp = (camp.scout.baseHp * earlyGrace).toInt().coerceIn(1, 3)
                            (0 until count).map { i ->
                                makeEnemy(
                                    nextId = nextId,
                                    kind = camp.scout,
                                    behavior = if (i % 2 == 0) EnemyBehavior.DIVE_BANK_RIGHT else EnemyBehavior.DIVE_BANK_LEFT,
                                    x = 38f + i * ((WORLD_WIDTH - 76f) / (count - 1).coerceAtLeast(1)),
                                    y = -20f - i * 18f,
                                    vy = 158f,
                                    dropPickup = if (i == count - 1) dropA else null,
                                    hpOverride = popcornHp,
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
                        6 -> {
                            val list = mutableListOf(
                                makeEnemy(nextId, camp.ace, EnemyBehavior.ACE_FLANK, 76f, -30f, 132f, dropA),
                                makeEnemy(nextId, camp.ace, EnemyBehavior.ACE_FLANK, WORLD_WIDTH - 76f, -30f, 132f, PickupKind.MEDAL),
                            )
                            if (clampedStage % 5 == 0 || campaign != CampaignPack.VERDANT_SHIELD) {
                                list.add(makeEnemy(nextId, camp.bomber, EnemyBehavior.HOVER_AND_SPREAD, WORLD_WIDTH * 0.5f, -54f, 56f, dropB))
                            }
                            list
                        }
                        7 -> {
                            // Set Piece: Armada Escort (heavy bomber center + flanking interceptors)
                            listOf(
                                makeEnemy(nextId, camp.bomber, EnemyBehavior.HOVER_AND_SPREAD, WORLD_WIDTH * 0.5f, -54f, 54f, dropB),
                                makeEnemy(nextId, camp.interceptor, EnemyBehavior.SINE_SWOOP, 64f, -28f, 128f, dropA, phaseSeed = 0.2f),
                                makeEnemy(nextId, camp.interceptor, EnemyBehavior.SINE_SWOOP, WORLD_WIDTH - 64f, -28f, 128f, PickupKind.MEDAL, phaseSeed = 2.4f),
                                makeEnemy(nextId, camp.scout, EnemyBehavior.DIVE_BANK_RIGHT, 38f, -18f, 152f),
                                makeEnemy(nextId, camp.scout, EnemyBehavior.DIVE_BANK_LEFT, WORLD_WIDTH - 38f, -18f, 152f),
                            )
                        }
                        8 -> {
                            // Set Piece: Convoy Ambush (twin cruisers + overhead gunships)
                            listOf(
                                makeEnemy(nextId, camp.cruiser, EnemyBehavior.NAVAL_CRUISE, WORLD_WIDTH * 0.28f, -64f, 44f, dropA),
                                makeEnemy(nextId, camp.cruiser, EnemyBehavior.NAVAL_CRUISE, WORLD_WIDTH * 0.72f, -90f, 44f, dropB),
                                makeEnemy(nextId, camp.chopper, EnemyBehavior.HOVER_AND_SPREAD, WORLD_WIDTH * 0.5f, -34f, 76f, PickupKind.MEDAL),
                            )
                        }
                        9 -> {
                            // Set Piece: Crossfire Corridor (synchronized double-flank ace pinch)
                            listOf(
                                makeEnemy(nextId, camp.ace, EnemyBehavior.ACE_FLANK, 56f, -28f, 134f, dropA),
                                makeEnemy(nextId, camp.ace, EnemyBehavior.ACE_FLANK, WORLD_WIDTH - 56f, -28f, 134f, dropB),
                                makeEnemy(nextId, camp.chopper, EnemyBehavior.HOVER_AND_SPREAD, 118f, -44f, 80f),
                                makeEnemy(nextId, camp.chopper, EnemyBehavior.HOVER_AND_SPREAD, WORLD_WIDTH - 118f, -44f, 80f),
                            )
                        }
                        10 -> {
                            // Set Piece: Citadel Gauntlet (cruiser + bomber + ace vanguard)
                            listOf(
                                makeEnemy(nextId, camp.cruiser, EnemyBehavior.NAVAL_CRUISE, WORLD_WIDTH * 0.5f, -62f, 45f, dropB),
                                makeEnemy(nextId, camp.bomber, EnemyBehavior.HOVER_AND_SPREAD, 96f, -48f, 56f, dropA),
                                makeEnemy(nextId, camp.bomber, EnemyBehavior.HOVER_AND_SPREAD, WORLD_WIDTH - 96f, -48f, 56f, PickupKind.MEDAL),
                                makeEnemy(nextId, camp.ace, EnemyBehavior.STRAIGHT_DOWN, WORLD_WIDTH * 0.5f, -28f, 136f),
                            )
                        }
                        11 -> {
                            // Galaga Formation 1: V-Wing Bee Swarm (Easy -> Med)
                            val count = 7
                            val isHarder = clampedStage > 8 || campaign != CampaignPack.VERDANT_SHIELD
                            (0 until count).map { i ->
                                val slotX = 48f + i * ((WORLD_WIDTH - 96f) / (count - 1))
                                val distFromMid = kotlin.math.abs(i - count / 2)
                                val kind = if (i == count / 2 && isHarder) EnemyKind.GALAGA_BEE_LANCER
                                else if (distFromMid == 1 && clampedStage > 18) EnemyKind.GALAGA_BEE_LANCER
                                else EnemyKind.GALAGA_BEE_SCOUT
                                makeEnemy(
                                    nextId = nextId,
                                    kind = kind,
                                    behavior = EnemyBehavior.GALAGA_LOOP_ENTRY,
                                    x = if (i < count / 2) 28f else WORLD_WIDTH - 28f,
                                    y = -24f - distFromMid * 26f,
                                    vy = 112f,
                                    dropPickup = if (i == count / 2) dropA else null,
                                    phaseSeed = i * 0.65f,
                                    anchorX = slotX,
                                    anchorY = 92f + distFromMid * 24f,
                                )
                            }
                        }
                        12 -> {
                            // Galaga Formation 2: Classic Dual-Row Arcade Grid (Butterflies top, Bees bottom)
                            val cols = 5
                            val list = mutableListOf<EnemyEntity>()
                            for (c in 0 until cols) {
                                val slotX = 56f + c * ((WORLD_WIDTH - 112f) / (cols - 1))
                                val topKind = if (c == cols / 2 && (clampedStage > 6 || campaign == CampaignPack.CRIMSON_ECLIPSE)) {
                                    EnemyKind.GALAGA_BUTTERFLY_ELITE
                                } else {
                                    EnemyKind.GALAGA_BUTTERFLY_SWOOP
                                }
                                list.add(
                                    makeEnemy(
                                        nextId = nextId,
                                        kind = topKind,
                                        behavior = EnemyBehavior.GALAGA_GRID_HOVER,
                                        x = slotX,
                                        y = -48f - c * 10f,
                                        vy = 98f,
                                        dropPickup = if (c == cols / 2) dropA else null,
                                        phaseSeed = c * 0.55f,
                                        anchorX = slotX,
                                        anchorY = 88f,
                                    )
                                )
                                val botKind = if (c % 2 == 0 && clampedStage > 12) EnemyKind.GALAGA_BEE_LANCER else EnemyKind.GALAGA_BEE_SCOUT
                                list.add(
                                    makeEnemy(
                                        nextId = nextId,
                                        kind = botKind,
                                        behavior = EnemyBehavior.GALAGA_GRID_HOVER,
                                        x = slotX,
                                        y = -22f - c * 10f,
                                        vy = 104f,
                                        dropPickup = if (c == cols - 1) PickupKind.MEDAL else null,
                                        phaseSeed = 1.2f + c * 0.55f,
                                        anchorX = slotX,
                                        anchorY = 136f,
                                    )
                                )
                            }
                            list
                        }
                        13 -> {
                            // Galaga Formation 3: Double-Loop Challenging Stage Ribbon
                            val count = 8
                            (0 until count).map { i ->
                                val fromLeft = i % 2 == 0
                                val startX = if (fromLeft) 36f else WORLD_WIDTH - 36f
                                val kind = when {
                                    i >= 6 && clampedStage > 10 -> EnemyKind.GALAGA_BUTTERFLY_ELITE
                                    i % 3 == 0 -> EnemyKind.GALAGA_BUTTERFLY_SWOOP
                                    clampedStage > 14 -> EnemyKind.GALAGA_BEE_LANCER
                                    else -> EnemyKind.GALAGA_BEE_SCOUT
                                }
                                makeEnemy(
                                    nextId = nextId,
                                    kind = kind,
                                    behavior = EnemyBehavior.GALAGA_ARC_CHALLENGE,
                                    x = startX,
                                    y = -24f - i * 32f,
                                    vy = 110f,
                                    dropPickup = if (i == count - 1) dropA else if (i == 3) PickupKind.MEDAL else null,
                                    phaseSeed = i * 0.48f,
                                    anchorX = if (fromLeft) 72f else WORLD_WIDTH - 72f,
                                    anchorY = 120f,
                                )
                            }
                        }
                        14 -> {
                            // Galaga Formation 4: Royal Guard Diamond (Boss Galaga Guard + Butterfly wingmen)
                            val cx = WORLD_WIDTH * 0.5f
                            listOf(
                                makeEnemy(nextId, EnemyKind.GALAGA_BOSS_GUARD, EnemyBehavior.GALAGA_GRID_HOVER, cx, -60f, 84f, dropB, phaseSeed = 0.2f, anchorX = cx, anchorY = 82f),
                                makeEnemy(nextId, EnemyKind.GALAGA_BUTTERFLY_ELITE, EnemyBehavior.GALAGA_SWOOP_DIVE, cx - 72f, -38f, 108f, dropA, phaseSeed = 0.7f, anchorX = cx - 72f, anchorY = 122f),
                                makeEnemy(nextId, EnemyKind.GALAGA_BUTTERFLY_ELITE, EnemyBehavior.GALAGA_SWOOP_DIVE, cx + 72f, -38f, 108f, PickupKind.MEDAL, phaseSeed = 1.4f, anchorX = cx + 72f, anchorY = 122f),
                                makeEnemy(nextId, EnemyKind.GALAGA_BUTTERFLY_SWOOP, EnemyBehavior.GALAGA_SWOOP_DIVE, cx - 120f, -20f, 118f, phaseSeed = 1.9f, anchorX = cx - 118f, anchorY = 158f),
                                makeEnemy(nextId, EnemyKind.GALAGA_BUTTERFLY_SWOOP, EnemyBehavior.GALAGA_SWOOP_DIVE, cx + 120f, -20f, 118f, phaseSeed = 2.4f, anchorX = cx + 118f, anchorY = 158f),
                                makeEnemy(nextId, EnemyKind.GALAGA_BEE_LANCER, EnemyBehavior.GALAGA_LOOP_ENTRY, 36f, -12f, 124f, phaseSeed = 0.4f, anchorX = cx - 44f, anchorY = 166f),
                                makeEnemy(nextId, EnemyKind.GALAGA_BEE_LANCER, EnemyBehavior.GALAGA_LOOP_ENTRY, WORLD_WIDTH - 36f, -12f, 124f, phaseSeed = 1.1f, anchorX = cx + 44f, anchorY = 166f),
                            )
                        }
                        else -> {
                            // Galaga Formation 5: Emperor Armada Phalanx (Boss Emperor + Twin Guards + Elite Screen)
                            val cx = WORLD_WIDTH * 0.5f
                            listOf(
                                makeEnemy(nextId, EnemyKind.GALAGA_BOSS_EMPEROR, EnemyBehavior.GALAGA_GRID_HOVER, cx, -68f, 76f, dropB, phaseSeed = 0.0f, anchorX = cx, anchorY = 76f),
                                makeEnemy(nextId, EnemyKind.GALAGA_BOSS_GUARD, EnemyBehavior.GALAGA_GRID_HOVER, cx - 88f, -52f, 82f, dropA, phaseSeed = 0.8f, anchorX = cx - 88f, anchorY = 104f),
                                makeEnemy(nextId, EnemyKind.GALAGA_BOSS_GUARD, EnemyBehavior.GALAGA_GRID_HOVER, cx + 88f, -52f, 82f, PickupKind.MEDAL, phaseSeed = 1.6f, anchorX = cx + 88f, anchorY = 104f),
                                makeEnemy(nextId, EnemyKind.GALAGA_BUTTERFLY_ELITE, EnemyBehavior.GALAGA_SWOOP_DIVE, cx - 128f, -28f, 114f, phaseSeed = 0.5f, anchorX = cx - 124f, anchorY = 148f),
                                makeEnemy(nextId, EnemyKind.GALAGA_BUTTERFLY_ELITE, EnemyBehavior.GALAGA_SWOOP_DIVE, cx + 128f, -28f, 114f, phaseSeed = 1.2f, anchorX = cx + 124f, anchorY = 148f),
                                makeEnemy(nextId, EnemyKind.GALAGA_BEE_LANCER, EnemyBehavior.GALAGA_LOOP_ENTRY, 30f, -16f, 126f, phaseSeed = 0.3f, anchorX = cx - 54f, anchorY = 158f),
                                makeEnemy(nextId, EnemyKind.GALAGA_BEE_LANCER, EnemyBehavior.GALAGA_LOOP_ENTRY, WORLD_WIDTH - 30f, -16f, 126f, phaseSeed = 1.0f, anchorX = cx + 54f, anchorY = 158f),
                                makeEnemy(nextId, EnemyKind.GALAGA_BEE_SCOUT, EnemyBehavior.GALAGA_SWOOP_DIVE, cx, -12f, 128f, phaseSeed = 2.0f, anchorX = cx, anchorY = 158f),
                            )
                        }
                    }
                    // Upgrade squad leader / elite unit into Rare or Secret anomaly monster across stages
                    if (w >= 1 && rawList.isNotEmpty()) {
                        val rarityRoll = waveRng.nextFloat()
                        val anomalyRarity = when {
                            rarityRoll < (if (isSetPieceWave) 0.14f else 0.05f) -> BossRarity.SECRET
                            rarityRoll < (if (isSetPieceWave) 0.36f else 0.18f) -> BossRarity.RARE
                            else -> BossRarity.STANDARD
                        }
                        if (anomalyRarity != BossRarity.STANDARD) {
                            rawList.mapIndexed { idx, enemy ->
                                if (idx == 0) applyRarity(enemy, anomalyRarity) else enemy
                            }
                        } else {
                            rawList
                        }
                    } else {
                        rawList
                    }
                }
            )
        }

        return StageSpec(
            lengthClass = lengthClass,
            durationSec = durationSec,
            waves = events,
        )
    }

    fun buildWavesForStage(
        stageNumber: Int,
        campaign: CampaignPack = CampaignPack.VERDANT_SHIELD,
    ): List<WaveEvent> = buildStageSpec(stageNumber, campaign).waves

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
        val camp = getCampEnemies(campaign, waveNumber, waveNumber)

        fun spawn(
            kind: EnemyKind,
            behavior: EnemyBehavior,
            x: Float,
            y: Float,
            vy: Float,
            dropPickup: PickupKind? = null,
            phaseSeed: Float = 0f,
            anchorX: Float = x,
            anchorY: Float = 110f,
        ): EnemyEntity {
            val bonus = when {
                kind.isGroundOrNaval || kind.isHeavyBomber -> hpBonusHeavy
                kind.isChopperType || kind.isAcePilot -> hpBonusSmall * 2
                else -> hpBonusSmall
            }
            val scaledHp = ((kind.baseHp + bonus) * hpMult).toInt().coerceAtLeast(kind.baseHp)
            return EnemyEntity(
                id = nextId(),
                kind = kind,
                behavior = signatureBehaviorFor(kind, behavior),
                x = x.coerceIn(28f, WORLD_WIDTH - 28f),
                y = y,
                vy = vy * speedScale,
                hp = scaledHp,
                maxHp = scaledHp,
                dropPickup = dropPickup,
                phaseSeed = phaseSeed,
                anchorX = anchorX.coerceIn(32f, WORLD_WIDTH - 32f),
                anchorY = anchorY,
            )
        }

        val powerOrMedal = if (waveNumber == 1 || waveNumber % 3 == 0) PickupKind.POWER else PickupKind.MEDAL
        val bombOrMedal = if (waveNumber % 4 == 0) PickupKind.BOMB else PickupKind.MEDAL
        val template = (waveNumber - 1) % 9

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
                // Endless Galaga Dual-Row Grid Formation
                val cols = 5
                val list = mutableListOf<EnemyEntity>()
                for (c in 0 until cols) {
                    val slotX = 56f + c * ((WORLD_WIDTH - 112f) / (cols - 1))
                    val topKind = if (c == cols / 2 && waveNumber >= 6) EnemyKind.GALAGA_BUTTERFLY_ELITE else EnemyKind.GALAGA_BUTTERFLY_SWOOP
                    val botKind = if (c % 2 == 0 && waveNumber >= 8) EnemyKind.GALAGA_BEE_LANCER else EnemyKind.GALAGA_BEE_SCOUT
                    list.add(spawn(topKind, EnemyBehavior.GALAGA_GRID_HOVER, slotX, -48f - c * 8f, 102f, if (c == cols / 2) powerOrMedal else null, c * 0.5f, anchorX = slotX, anchorY = 88f))
                    list.add(spawn(botKind, EnemyBehavior.GALAGA_GRID_HOVER, slotX, -22f - c * 8f, 108f, if (c == cols - 1) PickupKind.MEDAL else null, 1.1f + c * 0.5f, anchorX = slotX, anchorY = 136f))
                }
                list
            }
            3 -> {
                listOf(
                    spawn(camp.chopper, EnemyBehavior.HOVER_AND_SPREAD, 84f, -34f, 80f, powerOrMedal),
                    spawn(camp.chopper, EnemyBehavior.HOVER_AND_SPREAD, WORLD_WIDTH - 84f, -44f, 80f, bombOrMedal),
                    spawn(camp.scout, EnemyBehavior.DIVE_BANK_RIGHT, 42f, -22f, 148f),
                    spawn(camp.scout, EnemyBehavior.DIVE_BANK_LEFT, WORLD_WIDTH - 42f, -22f, 148f),
                )
            }
            4 -> {
                val cx = WORLD_WIDTH * (0.35f + rng.nextFloat() * 0.30f)
                listOf(
                    spawn(camp.cruiser, EnemyBehavior.NAVAL_CRUISE, cx, -58f, 46f, bombOrMedal),
                    spawn(camp.interceptor, EnemyBehavior.SINE_SWOOP, 62f, -30f, 124f, PickupKind.MEDAL, phaseSeed = 0.4f),
                    spawn(camp.interceptor, EnemyBehavior.SINE_SWOOP, WORLD_WIDTH - 62f, -30f, 124f, powerOrMedal, phaseSeed = 2.6f),
                )
            }
            5 -> {
                // Endless Galaga Challenge Ribbon
                val count = 7
                (0 until count).map { i ->
                    val fromLeft = i % 2 == 0
                    val kind = if (i >= 5 && waveNumber >= 10) EnemyKind.GALAGA_BUTTERFLY_ELITE
                    else if (i % 2 == 0) EnemyKind.GALAGA_BEE_LANCER
                    else EnemyKind.GALAGA_BUTTERFLY_SWOOP
                    spawn(
                        kind = kind,
                        behavior = EnemyBehavior.GALAGA_ARC_CHALLENGE,
                        x = if (fromLeft) 36f else WORLD_WIDTH - 36f,
                        y = -24f - i * 28f,
                        vy = 114f,
                        dropPickup = if (i == count - 1) powerOrMedal else null,
                        phaseSeed = i * 0.55f,
                        anchorX = if (fromLeft) 72f else WORLD_WIDTH - 72f,
                        anchorY = 120f,
                    )
                }
            }
            6 -> {
                listOf(
                    spawn(camp.bomber, EnemyBehavior.HOVER_AND_SPREAD, WORLD_WIDTH * 0.5f, -48f, 56f, powerOrMedal),
                    spawn(camp.ace, EnemyBehavior.ACE_FLANK, 64f, -32f, 132f, PickupKind.MEDAL),
                    spawn(camp.ace, EnemyBehavior.ACE_FLANK, WORLD_WIDTH - 64f, -32f, 132f, bombOrMedal),
                )
            }
            7 -> {
                // Endless Galaga Emperor Armada Phalanx
                val cx = WORLD_WIDTH * 0.5f
                val centerBoss = if (waveNumber >= 12) EnemyKind.GALAGA_BOSS_EMPEROR else EnemyKind.GALAGA_BOSS_GUARD
                listOf(
                    spawn(centerBoss, EnemyBehavior.GALAGA_GRID_HOVER, cx, -64f, 80f, bombOrMedal, 0.0f, anchorX = cx, anchorY = 78f),
                    spawn(EnemyKind.GALAGA_BOSS_GUARD, EnemyBehavior.GALAGA_GRID_HOVER, cx - 90f, -48f, 84f, powerOrMedal, 0.8f, anchorX = cx - 90f, anchorY = 108f),
                    spawn(EnemyKind.GALAGA_BOSS_GUARD, EnemyBehavior.GALAGA_GRID_HOVER, cx + 90f, -48f, 84f, PickupKind.MEDAL, 1.6f, anchorX = cx + 90f, anchorY = 108f),
                    spawn(EnemyKind.GALAGA_BUTTERFLY_ELITE, EnemyBehavior.GALAGA_SWOOP_DIVE, cx - 122f, -24f, 114f, phaseSeed = 0.6f, anchorX = cx - 122f, anchorY = 152f),
                    spawn(EnemyKind.GALAGA_BUTTERFLY_ELITE, EnemyBehavior.GALAGA_SWOOP_DIVE, cx + 122f, -24f, 114f, phaseSeed = 1.4f, anchorX = cx + 122f, anchorY = 152f),
                    spawn(EnemyKind.GALAGA_BEE_LANCER, EnemyBehavior.GALAGA_LOOP_ENTRY, 32f, -14f, 126f, phaseSeed = 0.4f, anchorX = cx - 50f, anchorY = 160f),
                    spawn(EnemyKind.GALAGA_BEE_LANCER, EnemyBehavior.GALAGA_LOOP_ENTRY, WORLD_WIDTH - 32f, -14f, 126f, phaseSeed = 1.1f, anchorX = cx + 50f, anchorY = 160f),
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
        if (result.isNotEmpty() && waveNumber >= 2) {
            val anomalyRoll = rng.nextFloat()
            val rareTier = when {
                anomalyRoll < 0.07f -> BossRarity.SECRET
                anomalyRoll < 0.24f -> BossRarity.RARE
                else -> BossRarity.STANDARD
            }
            if (rareTier != BossRarity.STANDARD) {
                val targetIdx = if (result.size > 1) result.size / 2 else 0
                val orig = result[targetIdx]
                val hpMult = if (rareTier == BossRarity.SECRET) 2.35f else 1.72f
                val spdMult = if (rareTier == BossRarity.SECRET) 1.24f else 1.15f
                val boostedHp = (orig.hp * hpMult).toInt().coerceAtLeast(orig.hp + 4)
                result[targetIdx] = orig.copy(
                    vy = orig.vy * spdMult,
                    hp = boostedHp,
                    maxHp = boostedHp,
                    dropPickup = if (rareTier == BossRarity.SECRET) PickupKind.BOMB else PickupKind.POWER,
                    rarity = rareTier,
                )
            }
        }
        return result
    }
}
