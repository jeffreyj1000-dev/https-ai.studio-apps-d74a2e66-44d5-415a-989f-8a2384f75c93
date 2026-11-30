package com.example.game.model

import androidx.compose.ui.graphics.Color

const val WORLD_WIDTH = 360f
const val WORLD_HEIGHT = 640f
const val INITIAL_LIVES = 5
const val MAX_LIVES = 20

enum class GameRoute {
    SPLASH,
    TITLE,
    HANGAR,
    PLAYING,
    LEADERBOARD,
    ACHIEVEMENTS,
    DATA_MANAGEMENT,
}

enum class GameMode {
    ARCADE,
    ENDLESS,
}

enum class PlayPhase {
    STAGE_INTRO,
    WAVE_COMBAT,
    BOSS_WARNING,
    BOSS_BATTLE,
    BOSS_EXPLODING,
    PAUSED,
    STAGE_CLEAR,
    VICTORY,
    GAME_OVER,
}

enum class StageTheme(
    val stageNumber: Int,
    val title: String,
    val shortLabel: String,
    val sectorCode: String,
    val bossKind: BossKind,
    val bgTop: Color,
    val bgBottom: Color,
    val gridAccent: Color,
    val scrollSpeed: Float,
) {
    EMERALD_FOREST(
        stageNumber = 1,
        title = "EMERALD FOREST & DELTA",
        shortLabel = "FOREST",
        sectorCode = "SECTOR 01 // VERDANT CANOPY",
        bossKind = BossKind.POSEIDON_DREADNOUGHT,
        bgTop = Color(0xFF0E6B3A),
        bgBottom = Color(0xFF15803D),
        gridAccent = Color(0xFF4ADE80),
        scrollSpeed = 96f,
    ),
    GOLDEN_DESERT(
        stageNumber = 2,
        title = "SUNBURST DESERT CANYON",
        shortLabel = "DESERT",
        sectorCode = "SECTOR 02 // SAHARA OASIS",
        bossKind = BossKind.VALKYRIE_FORTRESS,
        bgTop = Color(0xFFC25E00),
        bgBottom = Color(0xFFEA8A1A),
        gridAccent = Color(0xFFFDE047),
        scrollSpeed = 116f,
    ),
    CRIMSON_CITADEL(
        stageNumber = 3,
        title = "SCARLET MAGMA CITADEL",
        shortLabel = "CITADEL",
        sectorCode = "SECTOR 03 // CORE CALDERA",
        bossKind = BossKind.OMEGA_SERAPHIM,
        bgTop = Color(0xFF3B1252),
        bgBottom = Color(0xFF881337),
        gridAccent = Color(0xFFFB7185),
        scrollSpeed = 132f,
    );

    companion object {
        fun forStage(number: Int): StageTheme =
            entries.firstOrNull { it.stageNumber == number } ?: EMERALD_FOREST
    }
}

enum class CampaignPack(
    val id: String,
    val number: Int,
    val title: String,
    val shortLabel: String,
    val subtitle: String,
    val primaryTheme: StageTheme,
    val accentColor: Color,
    val speedFactor: Float,
    val hpFactor: Float,
) {
    VERDANT_SHIELD(
        id = "VERDANT_SHIELD",
        number = 1,
        title = "OP: EMERALD SHIELD",
        shortLabel = "FOREST",
        subtitle = "100-STAGE JUNGLE & DELTA FRONT",
        primaryTheme = StageTheme.EMERALD_FOREST,
        accentColor = Color(0xFF4ADE80),
        speedFactor = 1.00f,
        hpFactor = 1.00f,
    ),
    SUNBURST_FURY(
        id = "SUNBURST_FURY",
        number = 2,
        title = "OP: DESERT FURY",
        shortLabel = "DESERT",
        subtitle = "100-STAGE SAHARA CANYON RAID",
        primaryTheme = StageTheme.GOLDEN_DESERT,
        accentColor = Color(0xFFFBBF24),
        speedFactor = 1.10f,
        hpFactor = 1.18f,
    ),
    CRIMSON_ECLIPSE(
        id = "CRIMSON_ECLIPSE",
        number = 3,
        title = "OP: CRIMSON ECLIPSE",
        shortLabel = "CITADEL",
        subtitle = "100-STAGE MAGMA CITADEL SIEGE",
        primaryTheme = StageTheme.CRIMSON_CITADEL,
        accentColor = Color(0xFFFB7185),
        speedFactor = 1.20f,
        hpFactor = 1.35f,
    );

    fun themeForStage(stageNumber: Int): StageTheme {
        val s = stageNumber.coerceIn(1, STAGES_PER_CAMPAIGN)
        return when (this) {
            VERDANT_SHIELD -> when {
                s % 10 == 0 -> StageTheme.CRIMSON_CITADEL
                s % 5 == 0 -> StageTheme.GOLDEN_DESERT
                else -> StageTheme.EMERALD_FOREST
            }
            SUNBURST_FURY -> when {
                s % 10 == 0 -> StageTheme.CRIMSON_CITADEL
                s % 5 == 0 -> StageTheme.EMERALD_FOREST
                else -> StageTheme.GOLDEN_DESERT
            }
            CRIMSON_ECLIPSE -> when {
                s % 10 == 4 -> StageTheme.GOLDEN_DESERT
                s % 10 == 7 -> StageTheme.EMERALD_FOREST
                else -> StageTheme.CRIMSON_CITADEL
            }
        }
    }

    fun bossForStage(stageNumber: Int): BossKind {
        val s = stageNumber.coerceIn(1, STAGES_PER_CAMPAIGN)
        return when (this) {
            VERDANT_SHIELD -> when (s % 6) {
                0 -> BossKind.OMEGA_SERAPHIM
                1 -> BossKind.POSEIDON_DREADNOUGHT
                2 -> BossKind.VALKYRIE_FORTRESS
                3 -> BossKind.TITAN_BEHEMOTH
                4 -> BossKind.PHANTOM_STALKER
                else -> BossKind.SOLAR_VANGUARD
            }
            SUNBURST_FURY -> when (s % 6) {
                0 -> BossKind.SOLAR_VANGUARD
                1 -> BossKind.TITAN_BEHEMOTH
                2 -> BossKind.VALKYRIE_FORTRESS
                3 -> BossKind.OMEGA_SERAPHIM
                4 -> BossKind.PHANTOM_STALKER
                else -> BossKind.POSEIDON_DREADNOUGHT
            }
            CRIMSON_ECLIPSE -> when (s % 6) {
                0 -> BossKind.OMEGA_SERAPHIM
                1 -> BossKind.SOLAR_VANGUARD
                2 -> BossKind.TITAN_BEHEMOTH
                3 -> BossKind.VALKYRIE_FORTRESS
                4 -> BossKind.PHANTOM_STALKER
                else -> BossKind.POSEIDON_DREADNOUGHT
            }
        }
    }

    fun stageTitle(stageNumber: Int): String {
        val s = stageNumber.coerceIn(1, STAGES_PER_CAMPAIGN)
        val chapters = when (this) {
            VERDANT_SHIELD -> FOREST_CHAPTERS
            SUNBURST_FURY -> DESERT_CHAPTERS
            CRIMSON_ECLIPSE -> CITADEL_CHAPTERS
        }
        val chapterIdx = ((s - 1) / 10).coerceIn(0, chapters.lastIndex)
        val sub = ((s - 1) % 10) + 1
        return if (sub == 10) {
            "${chapters[chapterIdx]} • BOSS"
        } else {
            "${chapters[chapterIdx]} • $sub"
        }
    }

    companion object {
        const val STAGES_PER_CAMPAIGN = 100

        private val FOREST_CHAPTERS = listOf(
            "VERDANT COAST",
            "JADE DELTA",
            "TIMBER VALLEY",
            "MIST CANOPY",
            "BAMBOO RIDGE",
            "EMERALD LAGOON",
            "TROPIC RIVER",
            "FERN HIGHLANDS",
            "RAINFOREST BASTION",
            "CANOPY CITADEL",
        )

        private val DESERT_CHAPTERS = listOf(
            "SAHARA GATE",
            "RED ROCK MESA",
            "AMBER DUNES",
            "MIRAGE OASIS",
            "SCORCHED CANYON",
            "GOLD CONVOY",
            "SIROCCO PASS",
            "SUNKEN OBELISK",
            "SANDSTORM BASIN",
            "SOLAR FORTRESS",
        )

        private val CITADEL_CHAPTERS = listOf(
            "OUTER CALDERA",
            "OBSIDIAN SPIRE",
            "SCARLET TRENCH",
            "PLASMA FOUNDRY",
            "ASHEN PLATEAU",
            "MAGMA BRIDGE",
            "IRON BASTION",
            "ECLIPSE GATE",
            "ORBITAL RING",
            "OMEGA CORE",
        )

        fun fromId(id: String): CampaignPack = entries.firstOrNull { it.id == id } ?: VERDANT_SHIELD
        fun fromNumber(number: Int): CampaignPack = entries.firstOrNull { it.number == number } ?: VERDANT_SHIELD
    }
}

enum class EnemyKind(
    val baseHp: Int,
    val scoreValue: Int,
    val radius: Float,
    val spriteWidth: Float,
    val spriteHeight: Float,
    val isGroundOrNaval: Boolean = false,
    val isHeavyBomber: Boolean = false,
    val isAcePilot: Boolean = false,
    val isChopperType: Boolean = false,
) {
    // Camp 1: Emerald Forest Exclusive
    FOREST_SCOUT(baseHp = 3, scoreValue = 250, radius = 13f, spriteWidth = 34f, spriteHeight = 34f),
    FOREST_CANOPY_CHOPPER(baseHp = 12, scoreValue = 800, radius = 18f, spriteWidth = 46f, spriteHeight = 46f, isChopperType = true),
    FOREST_RIVER_BARGE(baseHp = 46, scoreValue = 3000, radius = 26f, spriteWidth = 60f, spriteHeight = 92f, isGroundOrNaval = true),

    // Camp 2: Golden Desert Exclusive
    DESERT_INTERCEPTOR(baseHp = 6, scoreValue = 450, radius = 15f, spriteWidth = 38f, spriteHeight = 38f),
    DESERT_STRATA_BOMBER(baseHp = 38, scoreValue = 2200, radius = 28f, spriteWidth = 72f, spriteHeight = 60f, isHeavyBomber = true),
    DESERT_HALFTRAK(baseHp = 14, scoreValue = 900, radius = 16f, spriteWidth = 36f, spriteHeight = 36f, isGroundOrNaval = true),

    // Camp 3: Crimson Citadel Exclusive
    CITADEL_STALKER_ACE(baseHp = 18, scoreValue = 1500, radius = 17f, spriteWidth = 42f, spriteHeight = 42f, isAcePilot = true),
    CITADEL_MAGMA_DRONE(baseHp = 5, scoreValue = 350, radius = 13f, spriteWidth = 34f, spriteHeight = 34f),
    CITADEL_BASTION_CRUISER(baseHp = 54, scoreValue = 3500, radius = 28f, spriteWidth = 64f, spriteHeight = 96f, isGroundOrNaval = true),
}

enum class BossKind(
    val bossName: String,
    val subtitle: String,
    val maxHp: Int,
    val scoreValue: Int,
    val width: Float,
    val height: Float,
) {
    POSEIDON_DREADNOUGHT(
        bossName = "POSEIDON DREADNOUGHT",
        subtitle = "AMPHIBIOUS SKY-CARRIER MK-IV",
        maxHp = 820,
        scoreValue = 25000,
        width = 216f,
        height = 148f,
    ),
    VALKYRIE_FORTRESS(
        bossName = "VALKYRIE B-99",
        subtitle = "SUPERSONIC STEALTH FLYING WING",
        maxHp = 1150,
        scoreValue = 40000,
        width = 236f,
        height = 140f,
    ),
    OMEGA_SERAPHIM(
        bossName = "OMEGA SERAPHIM",
        subtitle = "ORBITAL DRAGON BATTLESHIP",
        maxHp = 1550,
        scoreValue = 75000,
        width = 232f,
        height = 164f,
    ),
    TITAN_BEHEMOTH(
        bossName = "TITAN BEHEMOTH",
        subtitle = "HEAVY ARMORED SIEGE FORTRESS",
        maxHp = 1350,
        scoreValue = 55000,
        width = 240f,
        height = 152f,
    ),
    PHANTOM_STALKER(
        bossName = "PHANTOM STALKER",
        subtitle = "STEALTH INTERCEPTOR CARRIER",
        maxHp = 1250,
        scoreValue = 50000,
        width = 224f,
        height = 136f,
    ),
    SOLAR_VANGUARD(
        bossName = "SOLAR VANGUARD",
        subtitle = "ORBITAL FLAGSHIP COMMANDER",
        maxHp = 1850,
        scoreValue = 90000,
        width = 248f,
        height = 170f,
    );
}

data class GroundEnemyUnit(
    var x: Float,
    var y: Float,
    val width: Float,
    val height: Float,
    val kind: Int, // 0: AA Tank, 1: Pillbox Bunker, 2: Radar Jammer, 3: Missile Launcher
    var hp: Int = 22,
    val maxHp: Int = 22,
    var fireTimer: Float = 1.4f,
    val speedScale: Float = 0.85f,
)

enum class PickupKind {
    POWER,
    BOMB,
    MEDAL,
    LIFE,
}

enum class BulletKind {
    PLAYER_VULCAN,
    PLAYER_LASER,
    PLAYER_MISSILE,
    PLAYER_ROCKET,
    ENEMY_ORB,
    ENEMY_NEEDLE,
    ENEMY_RING,
    ENEMY_PLASMA,
}

enum class EnemyBehavior {
    STRAIGHT_DOWN,
    SINE_SWOOP,
    DIVE_BANK_LEFT,
    DIVE_BANK_RIGHT,
    HOVER_AND_SPREAD,
    NAVAL_CRUISE,
    ACE_FLANK,
}

data class PlayerState(
    val x: Float = WORLD_WIDTH * 0.5f,
    val y: Float = WORLD_HEIGHT * 0.80f,
    val lives: Int = INITIAL_LIVES,
    val bombs: Int = 3,
    val powerLevel: Int = 1,
    val shield: Int = 3,
    val shieldRegenTimer: Float = 0f,
    val invulnTimer: Float = 0f,
    val fireCooldown: Float = 0f,
    val bankTilt: Int = 0, // -1 left, 0 center, 1 right
    val muzzleFlashTimer: Float = 0f,
)

data class EnemyEntity(
    val id: Int,
    val kind: EnemyKind,
    val behavior: EnemyBehavior,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 90f,
    var hp: Int = kind.baseHp,
    val maxHp: Int = kind.baseHp,
    var age: Float = 0f,
    var fireTimer: Float = 0.8f,
    var hitFlashTimer: Float = 0f,
    val dropPickup: PickupKind? = null,
    val phaseSeed: Float = 0f,
)

data class BossTurret(
    val offsetX: Float,
    val offsetY: Float,
    var hp: Int,
    val maxHp: Int,
    var fireTimer: Float,
    var hitFlashTimer: Float = 0f,
) {
    val isDestroyed: Boolean get() = hp <= 0
}

data class BossState(
    val kind: BossKind,
    var x: Float = WORLD_WIDTH * 0.5f,
    var y: Float = -110f,
    var hp: Int = kind.maxHp,
    val maxHp: Int = kind.maxHp,
    var phase: Int = 1, // 1 or 2
    var age: Float = 0f,
    var patternTimer: Float = 0f,
    var spiralAngle: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var beamChargeTimer: Float = 0f,
    var beamActiveTimer: Float = 0f,
    var beamX: Float = WORLD_WIDTH * 0.5f,
    val turrets: List<BossTurret> = emptyList(),
)

data class BulletEntity(
    val kind: BulletKind,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val damage: Int,
    val radius: Float,
    val isPlayer: Boolean,
    var age: Float = 0f,
    val isPiercing: Boolean = false,
    val isExplosive: Boolean = false,
)

data class PickupEntity(
    val kind: PickupKind,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var age: Float = 0f,
)

data class ParticleEntity(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var life: Float,
    val maxLife: Float,
    val color: Color,
    val isRing: Boolean = false,
)

data class FloatingTextEntity(
    var x: Float,
    var y: Float,
    var text: String,
    val color: Color,
    var life: Float,
    val maxLife: Float = 0.85f,
)

data class ActiveBombEffect(
    val jetType: JetType,
    var timer: Float,
    val duration: Float,
    var subTickTimer: Float = 0f,
)

data class GroundProp(
    var x: Float,
    var y: Float,
    val width: Float,
    val height: Float,
    val kind: Int,
    val speedScale: Float = 1f,
)

data class CloudProp(
    var x: Float,
    var y: Float,
    val width: Float,
    val height: Float,
    val speed: Float,
    val alpha: Float,
    val layer: Int = 0,
)

data class HudSnapshot(
    val phase: PlayPhase = PlayPhase.STAGE_INTRO,
    val mode: GameMode = GameMode.ARCADE,
    val campaign: CampaignPack = CampaignPack.VERDANT_SHIELD,
    val stageNumber: Int = 1,
    val stageTitle: String = CampaignPack.VERDANT_SHIELD.stageTitle(1),
    val endlessWave: Int = 1,
    val endlessLoop: Int = 1,
    val jetType: JetType = JetType.EAGLE,
    val score: Int = 0,
    val topScore: Int = 50000,
    val combatScore: Int = 0,
    val medalScore: Int = 0,
    val cancelBonusScore: Int = 0,
    val clearBonusScore: Int = 0,
    val comboCount: Int = 0,
    val maxCombo: Int = 0,
    val comboTimeFraction: Float = 0f,
    val pilotRank: String = "C",
    val lives: Int = INITIAL_LIVES,
    val bombs: Int = 3,
    val powerLevel: Int = 1,
    val shield: Int = 3,
    val maxShield: Int = 3,
    val shieldRegenFraction: Float = 1f,
    val bossName: String? = null,
    val bossSubtitle: String? = null,
    val bossHpFraction: Float = 0f,
    val bossPhase: Int = 1,
    val stageProgress: Float = 0f,
    val enemiesDestroyed: Int = 0,
    val medalsCollected: Int = 0,
    val bombsUsed: Int = 0,
    val specialsUsed: Int = 0,
    val bossesDefeated: Int = 0,
    val noMissStage: Boolean = true,
    val specialMoveReady: Boolean = true,
    val specialMoveCooldownFraction: Float = 0f,
    val specialCooldownRemainingSec: Int = 0,
)

fun computePilotRank(
    score: Int,
    mode: GameMode,
    maxCombo: Int,
    noMissStage: Boolean,
): String {
    return if (mode == GameMode.ENDLESS) {
        when {
            score >= 220_000 -> "S+"
            score >= 135_000 -> "S"
            score >= 75_000 -> "A"
            score >= 30_000 -> "B"
            else -> "C"
        }
    } else {
        when {
            score >= 140_000 || (score >= 100_000 && noMissStage && maxCombo >= 6) -> "S+"
            score >= 90_000 -> "S"
            score >= 55_000 -> "A"
            score >= 25_000 -> "B"
            else -> "C"
        }
    }
}
