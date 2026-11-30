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
