package com.example.game.model

import kotlin.math.roundToInt

data class WeaponPowerUpTier(
    val level: Int,
    val label: String,
    val projectileCount: Int,
    val summary: String,
    val traitTag: String? = null,
)

enum class FighterSortOption(val label: String) {
    UNIT("# UNIT"),
    SHIELD("SHIELD"),
    FIRE_RATE("FIRE RATE"),
    DAMAGE("POWER"),
    GENERATOR("GENERATOR"),
    SPEED("SPEED"),
}

fun WeaponPattern.powerUpTiers(): List<WeaponPowerUpTier> = when (this) {
    WeaponPattern.SPREAD_VULCAN -> listOf(
        WeaponPowerUpTier(1, "TWIN VULCAN", 2, "Dual center rapid vulcans"),
        WeaponPowerUpTier(2, "WING FAN", 4, "Adds angled twin wing guns", "WIDE SPREAD"),
        WeaponPowerUpTier(3, "SEEKER PODS", 6, "Unlocks twin homing missiles", "HOMING"),
        WeaponPowerUpTier(4, "FULL BARRAGE", 8, "Adds outer supersonic fan", "8-WAY MAX"),
    )
    WeaponPattern.RAIL_LASER -> listOf(
        WeaponPowerUpTier(1, "DUAL RAIL", 2, "High-velocity twin rail lasers"),
        WeaponPowerUpTier(2, "FLANK VULCAN", 4, "Adds rapid flank vulcans", "FLANK COVER"),
        WeaponPowerUpTier(3, "PIERCING CORE", 5, "Center rail pierces enemy armor", "PIERCING"),
        WeaponPowerUpTier(4, "WING RAILS", 7, "Adds angled wing laser beams", "FULL LOCK"),
    )
    WeaponPattern.HEAVY_GATLING -> listOf(
        WeaponPowerUpTier(1, "TRI-GATLING", 3, "Triple nose heavy autocannons"),
        WeaponPowerUpTier(2, "ROCKET PODS", 5, "Adds twin explosive wing rockets", "EXPLOSIVE"),
        WeaponPowerUpTier(3, "HEAVY FAN", 7, "Adds wide armor-shredding fire", "SUPPRESS"),
        WeaponPowerUpTier(4, "SIEGE CANNON", 8, "Adds center heavy siege rocket", "SIEGE BLAST"),
    )
    WeaponPattern.TRIPLE_PLASMA -> listOf(
        WeaponPowerUpTier(1, "TRI-PLASMA", 3, "Heavy plasma lance + twin bolts"),
        WeaponPowerUpTier(2, "PLASMA ROCKETS", 5, "Adds twin explosive rockets", "EXPLOSIVE"),
        WeaponPowerUpTier(3, "TWIN LANCES", 7, "Adds dual armor-piercing lances", "PIERCING"),
        WeaponPowerUpTier(4, "NOVA SPREAD", 9, "Adds wide outer plasma streams", "9-WAY MAX"),
    )
    WeaponPattern.SIDEWINDER_SWARM -> listOf(
        WeaponPowerUpTier(1, "VULCAN + SEEKER", 4, "Twin vulcans + 2 homing missiles", "HOMING"),
        WeaponPowerUpTier(2, "WING VULCANS", 6, "Adds angled wing vulcans", "SPREAD"),
        WeaponPowerUpTier(3, "QUAD SWARM", 8, "Doubles homing missile salvo", "4X HOMING"),
        WeaponPowerUpTier(4, "NOSE LASER", 9, "Adds center overdrive laser", "LASER CORE"),
    )
    WeaponPattern.TWIN_HELIX -> listOf(
        WeaponPowerUpTier(1, "HELIX BEAMS", 2, "Twin oscillating sine-wave lasers", "WAVE ARC"),
        WeaponPowerUpTier(2, "CENTER VULCAN", 3, "Adds high-speed center cannon", "CENTER LOCK"),
        WeaponPowerUpTier(3, "WING SPREAD", 5, "Adds angled wing vulcans", "WIDE ARC"),
        WeaponPowerUpTier(4, "HELIX SEEKERS", 7, "Unlocks twin homing missiles", "HOMING"),
    )
    WeaponPattern.CROSS_BLASTER -> listOf(
        WeaponPowerUpTier(1, "CROSS FIRE", 3, "Center gun + diagonal lasers", "CROSS ARC"),
        WeaponPowerUpTier(2, "TWIN NOSE", 5, "Upgrades nose to twin vulcans", "RAPID CORE"),
        WeaponPowerUpTier(3, "BLASTER FAN", 7, "Adds wide flank wing blasters", "WIDE FAN"),
        WeaponPowerUpTier(4, "MEGA PIERCE", 8, "Center piercing mega-laser", "PIERCING"),
    )
    WeaponPattern.PRISM_BEAM -> listOf(
        WeaponPowerUpTier(1, "PRISM TWIN", 2, "Dual piercing prism beams", "PIERCING"),
        WeaponPowerUpTier(2, "WING VULCAN", 4, "Adds angled wing vulcans", "FLANK COVER"),
        WeaponPowerUpTier(3, "PRISM SEEKERS", 6, "Unlocks twin homing missiles", "HOMING"),
        WeaponPowerUpTier(4, "QUAD PRISM", 8, "Adds angled wing prism beams", "4X PRISM"),
    )
}

val JetType.volleysPerSecond: Float
    get() = 1f / fireInterval

val JetType.fireIntervalMillis: Int
    get() = (fireInterval * 1000f).roundToInt()

val JetType.fireRateRating: Int
    get() = when {
        fireInterval <= 0.091f -> 5
        fireInterval <= 0.097f -> 4
        fireInterval <= 0.104f -> 3
        fireInterval <= 0.111f -> 2
        else -> 1
    }

fun JetType.powerUpTier(level: Int): WeaponPowerUpTier {
    val tiers = weaponPattern.powerUpTiers()
    return tiers[(level - 1).coerceIn(0, tiers.lastIndex)]
}

fun JetType.shotsPerSecond(powerLevel: Int): Float =
    volleysPerSecond * powerUpTier(powerLevel).projectileCount

fun JetType.sortBadgeText(option: FighterSortOption): String = when (option) {
    FighterSortOption.UNIT -> "SHD $maxShield • ${String.format("%.1f", volleysPerSecond)}/s"
    FighterSortOption.SHIELD -> "$maxShield SHD • ${String.format("%.1f", shieldRegenSec)}s"
    FighterSortOption.FIRE_RATE -> "${String.format("%.1f", volleysPerSecond)}/s • LV4 ${powerUpTier(4).projectileCount}X"
    FighterSortOption.DAMAGE -> "DMG ${(damageMultiplier * 100).roundToInt()}% • ATK $firepowerRating"
    FighterSortOption.GENERATOR -> "GEN $generatorRating • SP ${String.format("%.1f", generatorCooldownSec)}s"
    FighterSortOption.SPEED -> "SPD ${(speedMultiplier * 100).roundToInt()}% • B-SPD ${(bulletSpeedMultiplier * 100).roundToInt()}%"
}

fun List<JetType>.sortedByOption(option: FighterSortOption): List<JetType> = when (option) {
    FighterSortOption.UNIT -> sortedBy { it.unitNumber }
    FighterSortOption.SHIELD -> sortedWith(
        compareByDescending<JetType> { it.maxShield }
            .thenBy { it.shieldRegenSec }
            .thenBy { it.unitNumber }
    )
    FighterSortOption.FIRE_RATE -> sortedWith(
        compareBy<JetType> { it.fireInterval }
            .thenByDescending { it.powerUpTier(4).projectileCount }
            .thenBy { it.unitNumber }
    )
    FighterSortOption.DAMAGE -> sortedWith(
        compareByDescending<JetType> { it.damageMultiplier }
            .thenByDescending { it.firepowerRating }
            .thenBy { it.unitNumber }
    )
    FighterSortOption.GENERATOR -> sortedWith(
        compareBy<JetType> { it.generatorCooldownSec }
            .thenBy { it.shieldRegenSec }
            .thenBy { it.unitNumber }
    )
    FighterSortOption.SPEED -> sortedWith(
        compareByDescending<JetType> { it.speedMultiplier }
            .thenByDescending { it.bulletSpeedMultiplier }
            .thenBy { it.unitNumber }
    )
}

enum class WeaponRole(
    val shortBadge: String,
    val roleTitle: String,
    val roleSummary: String,
) {
    CROWD_SWEEPER(
        shortBadge = "CROWD CONTROL",
        roleTitle = "MULTI-LANE SWEEPER",
        roleSummary = "Wide vulcan arcs sweep rapid popcorn squadrons across the full screen.",
    ),
    ARMOR_PIERCER(
        shortBadge = "ARMOR PIERCER",
        roleTitle = "HIGH-VELOCITY RAIL",
        roleSummary = "Focused piercing rail beams punch straight through columns & boss hulls.",
    ),
    SIEGE_BREAKER(
        shortBadge = "SIEGE BREAKER",
        roleTitle = "EXPLOSIVE ASSAULT",
        roleSummary = "Heavy autocannons & splash rockets demolish armored cruisers and bunkers.",
    ),
    BOSS_SLAYER(
        shortBadge = "BOSS SLAYER",
        roleTitle = "PLASMA BURST LANCE",
        roleSummary = "Dense plasma lances & twin rockets melt breakable boss turrets quickly.",
    ),
    HOMING_HUNTER(
        shortBadge = "HOMING SWARM",
        roleTitle = "AUTO-LOCK SEEKERS",
        roleSummary = "Multi-angle seeker missiles chase fast flanking aces anywhere in airspace.",
    ),
    WAVE_WEAVER(
        shortBadge = "CORRIDOR SWEEP",
        roleTitle = "SINUSOIDAL HELIX",
        roleSummary = "Oscillating energy waves weave across central and flank attack lanes.",
    ),
    FLANK_CONTROL(
        shortBadge = "FLANK CONTROL",
        roleTitle = "DIAGONAL CROSSFIRE",
        roleSummary = "Diagonal cross-lasers intercept side-diving ambush wings cleanly.",
    ),
    PRISM_DOMINATOR(
        shortBadge = "PRISM DOMINATOR",
        roleTitle = "ALL-RANGE PIERCER",
        roleSummary = "Twin piercing prism beams plus seekers excel against waves and bosses.",
    ),
}

val WeaponPattern.weaponRole: WeaponRole
    get() = when (this) {
        WeaponPattern.SPREAD_VULCAN -> WeaponRole.CROWD_SWEEPER
        WeaponPattern.RAIL_LASER -> WeaponRole.ARMOR_PIERCER
        WeaponPattern.HEAVY_GATLING -> WeaponRole.SIEGE_BREAKER
        WeaponPattern.TRIPLE_PLASMA -> WeaponRole.BOSS_SLAYER
        WeaponPattern.SIDEWINDER_SWARM -> WeaponRole.HOMING_HUNTER
        WeaponPattern.TWIN_HELIX -> WeaponRole.WAVE_WEAVER
        WeaponPattern.CROSS_BLASTER -> WeaponRole.FLANK_CONTROL
        WeaponPattern.PRISM_BEAM -> WeaponRole.PRISM_DOMINATOR
    }

val BombPattern.escapeSummary: String
    get() = when (this) {
        BombPattern.PLASMA_BARRAGE -> "Instant invulnerability + bullet-to-star cancel + triple plasma columns"
        BombPattern.NOVA_SHOCKWAVE -> "Instant invulnerability + radial shockwave clearing screen fire"
        BombPattern.CARPET_STRIKE -> "Instant emergency shield + rolling heavy explosive bombardment"
        BombPattern.ORBITAL_GRID -> "Instant bullet cancel + synchronized 4-lane orbital sweep"
        BombPattern.CHRONO_RING -> "Instant temporal flash + expanding stasis rings & star conversion"
        BombPattern.PHOENIX_RAIN -> "Instant crimson wing guard + twin diagonal inferno sweep"
    }

enum class TrailStyle {
    TWIN_RIBBON,
    DELTA_ION,
    TWIN_BOOM_SMOKE,
    PHANTOM_SPARK,
    PRISM_RAINBOW,
    SAKURA_PETAL,
    SOLAR_FLARE,
}

enum class BulletVisualStyle {
    STANDARD_BOLT,
    RAZOR_NEEDLE,
    PLASMA_ORB,
    RING_PULSE,
    CHEVRON_ARROW,
}

data class FighterCombatStyle(
    val styleName: String,
    val perkSummary: String,
    val grazeCooldownBonus: Float = 0.45f,
    val comboWindowBonusSec: Float = 0f,
    val bossDamageBonus: Float = 1.0f,
    val killShieldRestoreEvery: Int = 0,
    val shrapnelOnKill: Boolean = false,
    val grazeScoreMultiplier: Float = 1.0f,
    val trailStyle: TrailStyle = TrailStyle.TWIN_RIBBON,
    val bulletVisualStyle: BulletVisualStyle = BulletVisualStyle.STANDARD_BOLT,
)

val JetType.combatStyle: FighterCombatStyle
    get() = when (this) {
        JetType.EAGLE -> FighterCombatStyle(
            styleName = "FALCON BALANCER",
            perkSummary = "+20% Graze Score & steady +0.6s combo retention",
            grazeCooldownBonus = 0.50f, comboWindowBonusSec = 0.6f, grazeScoreMultiplier = 1.20f,
            trailStyle = TrailStyle.TWIN_RIBBON, bulletVisualStyle = BulletVisualStyle.STANDARD_BOLT,
        )
        JetType.VIPER -> FighterCombatStyle(
            styleName = "FANG ARMOR-CUTTER",
            perkSummary = "+15% Boss/Turret DMG & razor-thin crimson needles",
            grazeCooldownBonus = 0.48f, bossDamageBonus = 1.15f,
            trailStyle = TrailStyle.DELTA_ION, bulletVisualStyle = BulletVisualStyle.RAZOR_NEEDLE,
        )
        JetType.THUNDER -> FighterCombatStyle(
            styleName = "IRON SHRAPNELIST",
            perkSummary = "Kills burst twin shrapnel shards + heavy +12% boss punch",
            grazeCooldownBonus = 0.42f, bossDamageBonus = 1.12f, shrapnelOnKill = true,
            trailStyle = TrailStyle.TWIN_BOOM_SMOKE, bulletVisualStyle = BulletVisualStyle.PLASMA_ORB,
        )
        JetType.TOMCAT -> FighterCombatStyle(
            styleName = "SWING-WING PURSUER",
            perkSummary = "+0.9s extended combo lock & swift carrier special cycling",
            grazeCooldownBonus = 0.55f, comboWindowBonusSec = 0.9f,
            trailStyle = TrailStyle.TWIN_RIBBON, bulletVisualStyle = BulletVisualStyle.CHEVRON_ARROW,
        )
        JetType.HORNET -> FighterCombatStyle(
            styleName = "AEGIS CAPACITOR",
            perkSummary = "Shield +1 every 24 enemy kills & high-clarity gold arcs",
            grazeCooldownBonus = 0.48f, killShieldRestoreEvery = 24,
            trailStyle = TrailStyle.TWIN_RIBBON, bulletVisualStyle = BulletVisualStyle.CHEVRON_ARROW,
        )
        JetType.MIRAGE -> FighterCombatStyle(
            styleName = "MIRAGE GRAZE DANCER",
            perkSummary = "Close grazes shave 0.80s Special cooldown & +35% graze pts",
            grazeCooldownBonus = 0.80f, grazeScoreMultiplier = 1.35f,
            trailStyle = TrailStyle.DELTA_ION, bulletVisualStyle = BulletVisualStyle.PLASMA_ORB,
        )
        JetType.TYPHOON -> FighterCombatStyle(
            styleName = "STORM INTERDICTOR",
            perkSummary = "Kills emit twin flank shards & +0.7s combo stability",
            grazeCooldownBonus = 0.52f, comboWindowBonusSec = 0.7f, shrapnelOnKill = true,
            trailStyle = TrailStyle.TWIN_RIBBON, bulletVisualStyle = BulletVisualStyle.STANDARD_BOLT,
        )
        JetType.FLANKER -> FighterCombatStyle(
            styleName = "COBRA DRIFT ACE",
            perkSummary = "+40% Graze points + 0.70s cooldown boost on bullet skim",
            grazeCooldownBonus = 0.70f, grazeScoreMultiplier = 1.40f,
            trailStyle = TrailStyle.PHANTOM_SPARK, bulletVisualStyle = BulletVisualStyle.RING_PULSE,
        )
        JetType.RAPTOR -> FighterCombatStyle(
            styleName = "APEX TURRET SNIPER",
            perkSummary = "+18% Boss & breakable turret damage with stealth rail bolts",
            grazeCooldownBonus = 0.52f, bossDamageBonus = 1.18f,
            trailStyle = TrailStyle.DELTA_ION, bulletVisualStyle = BulletVisualStyle.RAZOR_NEEDLE,
        )
        JetType.NIGHTHAWK -> FighterCombatStyle(
            styleName = "OBSIDIAN BREACHER",
            perkSummary = "Bomb-ready stealth + shrapnel bursts & +14% boss damage",
            grazeCooldownBonus = 0.45f, bossDamageBonus = 1.14f, shrapnelOnKill = true,
            trailStyle = TrailStyle.TWIN_BOOM_SMOKE, bulletVisualStyle = BulletVisualStyle.PLASMA_ORB,
        )
        JetType.BLACKBIRD -> FighterCombatStyle(
            styleName = "MACH-3 HYPER-GRAZER",
            perkSummary = "+65% Graze bonus & fastest 0.90s cooldown recovery per graze",
            grazeCooldownBonus = 0.90f, grazeScoreMultiplier = 1.65f,
            trailStyle = TrailStyle.DELTA_ION, bulletVisualStyle = BulletVisualStyle.RAZOR_NEEDLE,
        )
        JetType.SPECTRE -> FighterCombatStyle(
            styleName = "PHANTOM CHAINER",
            perkSummary = "+1.4s combo timer + 0.65s graze overdrive boost",
            grazeCooldownBonus = 0.65f, comboWindowBonusSec = 1.4f,
            trailStyle = TrailStyle.PHANTOM_SPARK, bulletVisualStyle = BulletVisualStyle.CHEVRON_ARROW,
        )
        JetType.BANSHEE -> FighterCombatStyle(
            styleName = "SONIC HARVESTER",
            perkSummary = "Shield +1 every 26 kills & +30% Graze resonance bonus",
            grazeCooldownBonus = 0.62f, killShieldRestoreEvery = 26, grazeScoreMultiplier = 1.30f,
            trailStyle = TrailStyle.PHANTOM_SPARK, bulletVisualStyle = BulletVisualStyle.RING_PULSE,
        )
        JetType.SHINOBI -> FighterCombatStyle(
            styleName = "KUNOICHI BLADE-SKIM",
            perkSummary = "+50% Graze bonus + shrapnel kunai burst on takedown",
            grazeCooldownBonus = 0.75f, shrapnelOnKill = true, grazeScoreMultiplier = 1.50f,
            trailStyle = TrailStyle.SAKURA_PETAL, bulletVisualStyle = BulletVisualStyle.RAZOR_NEEDLE,
        )
        JetType.LIGHTNING -> FighterCombatStyle(
            styleName = "TWIN-BOOM VANGUARD",
            perkSummary = "Heavy twin-boom barrage + +12% boss core damage",
            grazeCooldownBonus = 0.44f, bossDamageBonus = 1.12f,
            trailStyle = TrailStyle.TWIN_BOOM_SMOKE, bulletVisualStyle = BulletVisualStyle.STANDARD_BOLT,
        )
        JetType.HARRIER -> FighterCombatStyle(
            styleName = "VTOL FLARE-HUNTER",
            perkSummary = "Kills burst fiery shrapnel + Shield +1 every 28 kills",
            grazeCooldownBonus = 0.46f, killShieldRestoreEvery = 28, shrapnelOnKill = true,
            trailStyle = TrailStyle.SOLAR_FLARE, bulletVisualStyle = BulletVisualStyle.PLASMA_ORB,
        )
        JetType.WARTHOG -> FighterCombatStyle(
            styleName = "TITAN BASTION",
            perkSummary = "Siege-grade +18% Boss/Turret DMG + Shield +1 every 22 kills",
            grazeCooldownBonus = 0.40f, bossDamageBonus = 1.18f, killShieldRestoreEvery = 22,
            trailStyle = TrailStyle.TWIN_BOOM_SMOKE, bulletVisualStyle = BulletVisualStyle.PLASMA_ORB,
        )
        JetType.VULCAN -> FighterCombatStyle(
            styleName = "CALDERA CRACKER",
            perkSummary = "+20% Boss damage & magma shrapnel shards on enemy kills",
            grazeCooldownBonus = 0.42f, bossDamageBonus = 1.20f, shrapnelOnKill = true,
            trailStyle = TrailStyle.SOLAR_FLARE, bulletVisualStyle = BulletVisualStyle.PLASMA_ORB,
        )
        JetType.INTRUDER -> FighterCombatStyle(
            styleName = "JUNGLE LEECH",
            perkSummary = "Shield +1 every 20 kills + +0.8s sustained combo window",
            grazeCooldownBonus = 0.46f, comboWindowBonusSec = 0.8f, killShieldRestoreEvery = 20,
            trailStyle = TrailStyle.TWIN_BOOM_SMOKE, bulletVisualStyle = BulletVisualStyle.CHEVRON_ARROW,
        )
        JetType.GOLIATH -> FighterCombatStyle(
            styleName = "STRATOS DREAD-SLAYER",
            perkSummary = "+19% Boss hull damage with crisp white-hot twin beams",
            grazeCooldownBonus = 0.48f, bossDamageBonus = 1.19f,
            trailStyle = TrailStyle.PRISM_RAINBOW, bulletVisualStyle = BulletVisualStyle.RAZOR_NEEDLE,
        )
        JetType.STARGAZER -> FighterCombatStyle(
            styleName = "ORBITAL PRISM-WEAVER",
            perkSummary = "+45% Graze bonus & +14% Boss damage via orbital optics",
            grazeCooldownBonus = 0.72f, bossDamageBonus = 1.14f, grazeScoreMultiplier = 1.45f,
            trailStyle = TrailStyle.PRISM_RAINBOW, bulletVisualStyle = BulletVisualStyle.RING_PULSE,
        )
        JetType.VALKYRIE_X -> FighterCombatStyle(
            styleName = "SKULL LEADER SWARM",
            perkSummary = "+1.2s Combo chain lock + shrapnel micro-bursts on kill",
            grazeCooldownBonus = 0.58f, comboWindowBonusSec = 1.2f, shrapnelOnKill = true,
            trailStyle = TrailStyle.DELTA_ION, bulletVisualStyle = BulletVisualStyle.CHEVRON_ARROW,
        )
        JetType.CHRONOS -> FighterCombatStyle(
            styleName = "TEMPORAL OVERDRIVE",
            perkSummary = "+1.8s Longest combo window & 0.82s Graze time-shave",
            grazeCooldownBonus = 0.82f, comboWindowBonusSec = 1.8f,
            trailStyle = TrailStyle.PHANTOM_SPARK, bulletVisualStyle = BulletVisualStyle.RING_PULSE,
        )
        JetType.HYPERION -> FighterCombatStyle(
            styleName = "SOLAR FUSION LANCE",
            perkSummary = "+16% Boss damage + blazing solar flare afterburners",
            grazeCooldownBonus = 0.56f, bossDamageBonus = 1.16f,
            trailStyle = TrailStyle.SOLAR_FLARE, bulletVisualStyle = BulletVisualStyle.PLASMA_ORB,
        )
        JetType.SERAPH -> FighterCombatStyle(
            styleName = "HALO WARDEN",
            perkSummary = "Shield +1 every 22 kills & +35% Graze aura bonus",
            grazeCooldownBonus = 0.66f, killShieldRestoreEvery = 22, grazeScoreMultiplier = 1.35f,
            trailStyle = TrailStyle.PRISM_RAINBOW, bulletVisualStyle = BulletVisualStyle.CHEVRON_ARROW,
        )
        JetType.DRAGON -> FighterCombatStyle(
            styleName = "JADE FANG HUNTER",
            perkSummary = "+15% Boss DMG + shrapnel fang bursts on aerial kills",
            grazeCooldownBonus = 0.56f, bossDamageBonus = 1.15f, shrapnelOnKill = true,
            trailStyle = TrailStyle.PRISM_RAINBOW, bulletVisualStyle = BulletVisualStyle.CHEVRON_ARROW,
        )
        JetType.ZERO_SAKURA -> FighterCombatStyle(
            styleName = "SAKURA PETAL BLITZ",
            perkSummary = "+55% Graze score + trailing cherry-blossom slipstream",
            grazeCooldownBonus = 0.78f, comboWindowBonusSec = 0.8f, grazeScoreMultiplier = 1.55f,
            trailStyle = TrailStyle.SAKURA_PETAL, bulletVisualStyle = BulletVisualStyle.RING_PULSE,
        )
        JetType.GOLDEN_GRIFFON -> FighterCombatStyle(
            styleName = "SOVEREIGN COMMAND",
            perkSummary = "+17% Boss DMG + +1.1s Combo preservation aura",
            grazeCooldownBonus = 0.58f, comboWindowBonusSec = 1.1f, bossDamageBonus = 1.17f,
            trailStyle = TrailStyle.SOLAR_FLARE, bulletVisualStyle = BulletVisualStyle.PLASMA_ORB,
        )
        JetType.CYBER_MANTIS -> FighterCombatStyle(
            styleName = "NEON CRIT-EDGE",
            perkSummary = "+18% Boss/Turret DMG + 0.76s Graze capacitor surge",
            grazeCooldownBonus = 0.76f, bossDamageBonus = 1.18f,
            trailStyle = TrailStyle.PHANTOM_SPARK, bulletVisualStyle = BulletVisualStyle.RAZOR_NEEDLE,
        )
        JetType.OMEGA_PHOENIX -> FighterCombatStyle(
            styleName = "PHOENIX ASCENSION",
            perkSummary = "Shield +1/20 kills, +18% Boss DMG & +50% Graze overdrive",
            grazeCooldownBonus = 0.85f, comboWindowBonusSec = 1.3f, bossDamageBonus = 1.18f,
            killShieldRestoreEvery = 20, grazeScoreMultiplier = 1.50f,
            trailStyle = TrailStyle.SOLAR_FLARE, bulletVisualStyle = BulletVisualStyle.CHEVRON_ARROW,
        )
        JetType.COQUI -> FighterCombatStyle(
            styleName = "CARIBBEAN CYCLONE",
            perkSummary = "Shrapnel bursts + +45% Graze score & +1.0s combo timer",
            grazeCooldownBonus = 0.70f, comboWindowBonusSec = 1.0f, shrapnelOnKill = true, grazeScoreMultiplier = 1.45f,
            trailStyle = TrailStyle.DELTA_ION, bulletVisualStyle = BulletVisualStyle.CHEVRON_ARROW,
        )
        JetType.LOONG -> FighterCombatStyle(
            styleName = "IMPERIAL VANGUARD",
            perkSummary = "+19% Boss DMG + crimson flare contrails & 0.68s Graze surge",
            grazeCooldownBonus = 0.68f, bossDamageBonus = 1.19f,
            trailStyle = TrailStyle.SOLAR_FLARE, bulletVisualStyle = BulletVisualStyle.RAZOR_NEEDLE,
        )
        JetType.HAVANA -> FighterCombatStyle(
            styleName = "ANTILLES DOGFIGHTER",
            perkSummary = "+1.3s Combo lock, +13% Boss DMG & shrapnel wing bursts",
            grazeCooldownBonus = 0.60f, comboWindowBonusSec = 1.3f, bossDamageBonus = 1.13f, shrapnelOnKill = true,
            trailStyle = TrailStyle.TWIN_RIBBON, bulletVisualStyle = BulletVisualStyle.STANDARD_BOLT,
        )
    }

