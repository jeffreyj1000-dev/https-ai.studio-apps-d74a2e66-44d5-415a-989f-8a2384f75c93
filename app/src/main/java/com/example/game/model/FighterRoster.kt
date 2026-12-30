package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class FighterCategory(val label: String) {
    ALL("ALL (33)"),
    INTERCEPTOR("INTERCEPTOR"),
    STEALTH("STEALTH"),
    HEAVY_STRIKE("HEAVY"),
    EXPERIMENTAL("PROTO"),
    ACE_SQUADRON("ACES"),
}

enum class AirframeChassis {
    SWALLOW_INTERCEPTOR,
    CRIMSON_DELTA,
    TWIN_BOOM_STRIKE,
    FORWARD_CANARD,
    NEEDLE_DART,
    VARIABLE_TOMCAT,
    STAR_CRESCENT,
    VTOL_GUNSHIP,
    HAMMERHEAD_FORTRESS,
    SERAPH_PROTOTYPE,
}

enum class WeaponPattern {
    SPREAD_VULCAN,
    RAIL_LASER,
    HEAVY_GATLING,
    TRIPLE_PLASMA,
    SIDEWINDER_SWARM,
    TWIN_HELIX,
    CROSS_BLASTER,
    PRISM_BEAM,
}

enum class BombPattern {
    PLASMA_BARRAGE,
    NOVA_SHOCKWAVE,
    CARPET_STRIKE,
    ORBITAL_GRID,
    CHRONO_RING,
    PHOENIX_RAIN,
}

data class FighterLivery(
    val hullLight: Int,
    val hullMid: Int,
    val hullDark: Int,
    val trimMain: Int,
    val trimAlt: Int,
    val canopyBright: Int,
    val canopyDeep: Int,
)

enum class JetType(
    val id: String,
    val unitNumber: Int,
    val country: FighterCountry,
    val callsign: String,
    val codeName: String,
    val pilotTag: String,
    val category: FighterCategory,
    val chassis: AirframeChassis,
    val weaponPattern: WeaponPattern,
    val bombPattern: BombPattern,
    val weaponName: String,
    val bombName: String,
    val description: String,
    val speedRating: Int,
    val firepowerRating: Int,
    val bombRating: Int,
    val shieldRating: Int,
    val generatorRating: Int,
    val accentColor: Color,
    val bulletColor: Color,
    val fireInterval: Float,
    val speedMultiplier: Float,
    val damageMultiplier: Float,
    val bulletSpeedMultiplier: Float,
    val maxShield: Int,
    val shieldRegenSec: Float,
    val generatorCooldownSec: Float,
    val startBombs: Int,
    val livery: FighterLivery,
) {
    EAGLE(
        id = "EAGLE", unitNumber = 1, country = FighterCountry.DOMINICAN_REPUBLIC, callsign = "F-15J EAGLE",
        codeName = "UNIT 01 // BLUE FALCON", pilotTag = "AIR SUPERIORITY",
        category = FighterCategory.INTERCEPTOR, chassis = AirframeChassis.SWALLOW_INTERCEPTOR,
        weaponPattern = WeaponPattern.SPREAD_VULCAN, bombPattern = BombPattern.PLASMA_BARRAGE,
        weaponName = "Spread Vulcan + Homing Missiles", bombName = "HYPER PLASMA BARRAGE",
        description = "Balanced frontline interceptor with wide vulcan fans, lock-on missiles, and steady shields.",
        speedRating = 4, firepowerRating = 4, bombRating = 4, shieldRating = 3, generatorRating = 3,
        accentColor = Color(0xFF00E5FF), bulletColor = Color(0xFF38BDF8),
        fireInterval = 0.105f, speedMultiplier = 1.05f, damageMultiplier = 1.02f, bulletSpeedMultiplier = 1.04f,
        maxShield = 3, shieldRegenSec = 9.0f, generatorCooldownSec = 13.0f, startBombs = 3,
        livery = FighterLivery(0xFFE2E8F0.toInt(), 0xFF64748B.toInt(), 0xFF334155.toInt(), 0xFF2563EB.toInt(), 0xFFFF2A55.toInt(), 0xFF00E5FF.toInt(), 0xFF0284C7.toInt()),
    ),
    VIPER(
        id = "VIPER", unitNumber = 2, country = FighterCountry.USA, callsign = "FS-2 VIPER",
        codeName = "UNIT 02 // CRIMSON FANG", pilotTag = "HIGH-SPEED STEALTH",
        category = FighterCategory.STEALTH, chassis = AirframeChassis.CRIMSON_DELTA,
        weaponPattern = WeaponPattern.RAIL_LASER, bombPattern = BombPattern.NOVA_SHOCKWAVE,
        weaponName = "Piercing Rail-Laser + Wing Bolts", bombName = "SONIC NOVA SHOCKWAVE",
        description = "Agile delta fighter firing piercing lasers with high-output stealth reactor cycling.",
        speedRating = 5, firepowerRating = 4, bombRating = 5, shieldRating = 2, generatorRating = 4,
        accentColor = Color(0xFFFF2A55), bulletColor = Color(0xFFF472B6),
        fireInterval = 0.095f, speedMultiplier = 1.18f, damageMultiplier = 1.12f, bulletSpeedMultiplier = 1.18f,
        maxShield = 2, shieldRegenSec = 7.6f, generatorCooldownSec = 11.0f, startBombs = 3,
        livery = FighterLivery(0xFFFF4D6D.toInt(), 0xFFB91C1C.toInt(), 0xFF450A0A.toInt(), 0xFFFFD600.toInt(), 0xFFFF7A00.toInt(), 0xFF00E5FF.toInt(), 0xFF0369A1.toInt()),
    ),
    THUNDER(
        id = "THUNDER", unitNumber = 3, country = FighterCountry.MEXICO, callsign = "A-10X THUNDER",
        codeName = "UNIT 03 // IRON HAMMER", pilotTag = "HEAVY ASSAULT",
        category = FighterCategory.HEAVY_STRIKE, chassis = AirframeChassis.TWIN_BOOM_STRIKE,
        weaponPattern = WeaponPattern.HEAVY_GATLING, bombPattern = BombPattern.CARPET_STRIKE,
        weaponName = "Twin Gatling + Heavy Rockets", bombName = "ORBITAL CARPET STRIKE",
        description = "Armored strike gunship packing heavy-shield plating, splash rockets, and screen-wide blasts.",
        speedRating = 3, firepowerRating = 5, bombRating = 5, shieldRating = 5, generatorRating = 2,
        accentColor = Color(0xFFFFB300), bulletColor = Color(0xFFFBBF24),
        fireInterval = 0.115f, speedMultiplier = 0.94f, damageMultiplier = 1.32f, bulletSpeedMultiplier = 0.96f,
        maxShield = 5, shieldRegenSec = 11.4f, generatorCooldownSec = 15.0f, startBombs = 4,
        livery = FighterLivery(0xFF84CC16.toInt(), 0xFF4D7C0F.toInt(), 0xFF1E3A1E.toInt(), 0xFFFF7A00.toInt(), 0xFFFFD600.toInt(), 0xFF38BDF8.toInt(), 0xFF0369A1.toInt()),
    ),
    TOMCAT(
        id = "TOMCAT", unitNumber = 4, country = FighterCountry.HAITI, callsign = "F-14D TOMCAT",
        codeName = "UNIT 04 // JOLLY ROGER", pilotTag = "FLEET DEFENDER",
        category = FighterCategory.INTERCEPTOR, chassis = AirframeChassis.VARIABLE_TOMCAT,
        weaponPattern = WeaponPattern.SIDEWINDER_SWARM, bombPattern = BombPattern.PLASMA_BARRAGE,
        weaponName = "Twin Vulcan + Phoenix Swarm", bombName = "FLEET SALVO BARRAGE",
        description = "Carrier-born swing-wing interceptor pairing rapid seeker salvos with boosted dual turbines.",
        speedRating = 4, firepowerRating = 4, bombRating = 4, shieldRating = 3, generatorRating = 4,
        accentColor = Color(0xFF60A5FA), bulletColor = Color(0xFF93C5FD),
        fireInterval = 0.102f, speedMultiplier = 1.08f, damageMultiplier = 1.06f, bulletSpeedMultiplier = 1.07f,
        maxShield = 3, shieldRegenSec = 7.8f, generatorCooldownSec = 11.4f, startBombs = 3,
        livery = FighterLivery(0xFFF1F5F9.toInt(), 0xFF94A3B8.toInt(), 0xFF334155.toInt(), 0xFF1E293B.toInt(), 0xFFFFD600.toInt(), 0xFFFBBF24.toInt(), 0xFFD97706.toInt()),
    ),
    HORNET(
        id = "HORNET", unitNumber = 5, country = FighterCountry.JAMAICA, callsign = "FA-18 HORNET",
        codeName = "UNIT 05 // YELLOW JACKET", pilotTag = "NAVAL STRIKE",
        category = FighterCategory.INTERCEPTOR, chassis = AirframeChassis.SWALLOW_INTERCEPTOR,
        weaponPattern = WeaponPattern.CROSS_BLASTER, bombPattern = BombPattern.ORBITAL_GRID,
        weaponName = "Crossfire Twin Blaster", bombName = "AEGIS LASER MATRIX",
        description = "Tactical multi-role fighter sweeping wide diagonal cannon arcs behind reinforced Aegis shields.",
        speedRating = 4, firepowerRating = 4, bombRating = 4, shieldRating = 4, generatorRating = 3,
        accentColor = Color(0xFFFACC15), bulletColor = Color(0xFFFDE047),
        fireInterval = 0.100f, speedMultiplier = 1.07f, damageMultiplier = 1.08f, bulletSpeedMultiplier = 1.09f,
        maxShield = 4, shieldRegenSec = 8.8f, generatorCooldownSec = 12.6f, startBombs = 3,
        livery = FighterLivery(0xFFFDE047.toInt(), 0xFFCA8A04.toInt(), 0xFF422006.toInt(), 0xFF1E293B.toInt(), 0xFF009B3A.toInt(), 0xFF38BDF8.toInt(), 0xFF0284C7.toInt()),
    ),
    MIRAGE(
        id = "MIRAGE", unitNumber = 6, country = FighterCountry.FRANCE, callsign = "M-2000 MIRAGE",
        codeName = "UNIT 06 // AZURE DART", pilotTag = "SUPERSONIC ACE",
        category = FighterCategory.INTERCEPTOR, chassis = AirframeChassis.CRIMSON_DELTA,
        weaponPattern = WeaponPattern.TRIPLE_PLASMA, bombPattern = BombPattern.CHRONO_RING,
        weaponName = "Tri-Plasma Lance", bombName = "SONIC CHRONO PULSE",
        description = "Razor-sharp delta jet built around quick-charging plasma generators and high velocity bolts.",
        speedRating = 5, firepowerRating = 3, bombRating = 4, shieldRating = 2, generatorRating = 4,
        accentColor = Color(0xFF38BDF8), bulletColor = Color(0xFF7DD3FC),
        fireInterval = 0.094f, speedMultiplier = 1.15f, damageMultiplier = 0.96f, bulletSpeedMultiplier = 1.16f,
        maxShield = 2, shieldRegenSec = 7.4f, generatorCooldownSec = 10.8f, startBombs = 3,
        livery = FighterLivery(0xFFBAE6FD.toInt(), 0xFF0284C7.toInt(), 0xFF0C4A6E.toInt(), 0xFFFFFFFF.toInt(), 0xFFEF4444.toInt(), 0xFFFFD600.toInt(), 0xFFB45309.toInt()),
    ),
    TYPHOON(
        id = "TYPHOON", unitNumber = 7, country = FighterCountry.GERMANY, callsign = "EF-2K TYPHOON",
        codeName = "UNIT 07 // STORM WING", pilotTag = "HIGH ALTITUDE",
        category = FighterCategory.INTERCEPTOR, chassis = AirframeChassis.FORWARD_CANARD,
        weaponPattern = WeaponPattern.SPREAD_VULCAN, bombPattern = BombPattern.ORBITAL_GRID,
        weaponName = "5-Way Storm Vulcan", bombName = "TEMPEST RAIL GRID",
        description = "Canard-equipped interceptor combining 4-layer storm barriers with fast-cycling overdrive cells.",
        speedRating = 4, firepowerRating = 4, bombRating = 3, shieldRating = 4, generatorRating = 4,
        accentColor = Color(0xFF34D399), bulletColor = Color(0xFF6EE7B7),
        fireInterval = 0.100f, speedMultiplier = 1.10f, damageMultiplier = 1.09f, bulletSpeedMultiplier = 1.11f,
        maxShield = 4, shieldRegenSec = 7.5f, generatorCooldownSec = 11.2f, startBombs = 3,
        livery = FighterLivery(0xFFD1FAE5.toInt(), 0xFF10B981.toInt(), 0xFF064E3B.toInt(), 0xFF0F172A.toInt(), 0xFFF59E0B.toInt(), 0xFF00E5FF.toInt(), 0xFF0369A1.toInt()),
    ),
    FLANKER(
        id = "FLANKER", unitNumber = 8, country = FighterCountry.CHILE, callsign = "SU-37 FLANKER",
        codeName = "UNIT 08 // ARCTIC WOLF", pilotTag = "THRUST VECTOR",
        category = FighterCategory.INTERCEPTOR, chassis = AirframeChassis.FORWARD_CANARD,
        weaponPattern = WeaponPattern.TWIN_HELIX, bombPattern = BombPattern.PHOENIX_RAIN,
        weaponName = "Helix Wave Cannons", bombName = "ARCTIC FLARE STORM",
        description = "Ultra-maneuverable twin-engine fighter weaving sine-wave energy bolts with agile power regen.",
        speedRating = 5, firepowerRating = 4, bombRating = 3, shieldRating = 3, generatorRating = 4,
        accentColor = Color(0xFF22D3EE), bulletColor = Color(0xFFA5F3FC),
        fireInterval = 0.098f, speedMultiplier = 1.14f, damageMultiplier = 1.11f, bulletSpeedMultiplier = 1.14f,
        maxShield = 3, shieldRegenSec = 7.7f, generatorCooldownSec = 11.3f, startBombs = 3,
        livery = FighterLivery(0xFFF8FAFC.toInt(), 0xFF60A5FA.toInt(), 0xFF1E3A8A.toInt(), 0xFF00E5FF.toInt(), 0xFFFF2A55.toInt(), 0xFFFFD600.toInt(), 0xFFD97706.toInt()),
    ),
    RAPTOR(
        id = "RAPTOR", unitNumber = 9, country = FighterCountry.UNITED_KINGDOM, callsign = "F-22 RAPTOR",
        codeName = "UNIT 09 // GHOST HAWK", pilotTag = "AIR DOMINANCE",
        category = FighterCategory.STEALTH, chassis = AirframeChassis.NEEDLE_DART,
        weaponPattern = WeaponPattern.RAIL_LASER, bombPattern = BombPattern.ORBITAL_GRID,
        weaponName = "Stealth Dual Railgun", bombName = "PHANTOM ORBITAL BEAM",
        description = "Next-gen stealth dominator slicing through armored cruisers with hyper-velocity rail shots.",
        speedRating = 5, firepowerRating = 5, bombRating = 4, shieldRating = 3, generatorRating = 4,
        accentColor = Color(0xFFA78BFA), bulletColor = Color(0xFFC4B5FD),
        fireInterval = 0.096f, speedMultiplier = 1.16f, damageMultiplier = 1.24f, bulletSpeedMultiplier = 1.22f,
        maxShield = 3, shieldRegenSec = 7.2f, generatorCooldownSec = 10.6f, startBombs = 3,
        livery = FighterLivery(0xFF94A3B8.toInt(), 0xFF475569.toInt(), 0xFF1E293B.toInt(), 0xFF7C3AED.toInt(), 0xFF00E5FF.toInt(), 0xFFFDE047.toInt(), 0xFFB45309.toInt()),
    ),
    NIGHTHAWK(
        id = "NIGHTHAWK", unitNumber = 10, country = FighterCountry.NIGERIA, callsign = "F-117 NIGHTHAWK",
        codeName = "UNIT 10 // BLACK WIDOW", pilotTag = "COVERT BOMBER",
        category = FighterCategory.STEALTH, chassis = AirframeChassis.CRIMSON_DELTA,
        weaponPattern = WeaponPattern.HEAVY_GATLING, bombPattern = BombPattern.CARPET_STRIKE,
        weaponName = "Shadow Vulcan + Smart Bombs", bombName = "STEALTH CARPET RAID",
        description = "Faceted obsidian delta craft delivering high-yield precision rockets behind heavy composite shielding.",
        speedRating = 3, firepowerRating = 5, bombRating = 5, shieldRating = 4, generatorRating = 3,
        accentColor = Color(0xFFF43F5E), bulletColor = Color(0xFFFB7185),
        fireInterval = 0.110f, speedMultiplier = 0.98f, damageMultiplier = 1.28f, bulletSpeedMultiplier = 1.00f,
        maxShield = 4, shieldRegenSec = 9.2f, generatorCooldownSec = 13.2f, startBombs = 4,
        livery = FighterLivery(0xFF475569.toInt(), 0xFF1E293B.toInt(), 0xFF0F172A.toInt(), 0xFFFF2A55.toInt(), 0xFF94A3B8.toInt(), 0xFFFF2A55.toInt(), 0xFF881337.toInt()),
    ),
    BLACKBIRD(
        id = "BLACKBIRD", unitNumber = 11, country = FighterCountry.CANADA, callsign = "SR-71 BLACKBIRD",
        codeName = "UNIT 11 // MACH THREE", pilotTag = "RECON INTERCEPT",
        category = FighterCategory.STEALTH, chassis = AirframeChassis.NEEDLE_DART,
        weaponPattern = WeaponPattern.PRISM_BEAM, bombPattern = BombPattern.CHRONO_RING,
        weaponName = "Mach Prism Laser", bombName = "SONIC BOOM SHOCKWAVE",
        description = "Blistering Mach-3 glass-cannon jet with ultra-light shields and a hyper-tuned Mach reactor.",
        speedRating = 5, firepowerRating = 4, bombRating = 4, shieldRating = 1, generatorRating = 5,
        accentColor = Color(0xFF00E5FF), bulletColor = Color(0xFF67E8F9),
        fireInterval = 0.088f, speedMultiplier = 1.28f, damageMultiplier = 1.14f, bulletSpeedMultiplier = 1.28f,
        maxShield = 1, shieldRegenSec = 5.8f, generatorCooldownSec = 9.4f, startBombs = 3,
        livery = FighterLivery(0xFF334155.toInt(), 0xFF1E293B.toInt(), 0xFF090D16.toInt(), 0xFF00E5FF.toInt(), 0xFFD80621.toInt(), 0xFF00E5FF.toInt(), 0xFF0284C7.toInt()),
    ),
    SPECTRE(
        id = "SPECTRE", unitNumber = 12, country = FighterCountry.THAILAND, callsign = "YF-23 SPECTRE",
        codeName = "UNIT 12 // SILENT SHADE", pilotTag = "PHANTOM OPS",
        category = FighterCategory.STEALTH, chassis = AirframeChassis.NEEDLE_DART,
        weaponPattern = WeaponPattern.SIDEWINDER_SWARM, bombPattern = BombPattern.NOVA_SHOCKWAVE,
        weaponName = "Ghost Bolts + Seeker Pods", bombName = "VOID NOVA PULSE",
        description = "Diamond-winged stealth prototype pairing rapid tracking missiles with a Tier-5 plasma core.",
        speedRating = 5, firepowerRating = 4, bombRating = 4, shieldRating = 3, generatorRating = 5,
        accentColor = Color(0xFFC084FC), bulletColor = Color(0xFFE879F9),
        fireInterval = 0.095f, speedMultiplier = 1.17f, damageMultiplier = 1.13f, bulletSpeedMultiplier = 1.19f,
        maxShield = 3, shieldRegenSec = 6.2f, generatorCooldownSec = 9.8f, startBombs = 3,
        livery = FighterLivery(0xFFCBD5E1.toInt(), 0xFF64748B.toInt(), 0xFF312E81.toInt(), 0xFFC084FC.toInt(), 0xFF38BDF8.toInt(), 0xFF00E5FF.toInt(), 0xFF1D4ED8.toInt()),
    ),
    BANSHEE(
        id = "BANSHEE", unitNumber = 13, country = FighterCountry.ITALY, callsign = "X-32 BANSHEE",
        codeName = "UNIT 13 // VIOLET ECHO", pilotTag = "ELECTRONIC WAR",
        category = FighterCategory.STEALTH, chassis = AirframeChassis.VTOL_GUNSHIP,
        weaponPattern = WeaponPattern.TWIN_HELIX, bombPattern = BombPattern.CHRONO_RING,
        weaponName = "Resonance Twin Helix", bombName = "EMP RESONANCE RING",
        description = "VTOL electronic-warfare striker boasting twin oscillating spirals and super-charged capacitors.",
        speedRating = 4, firepowerRating = 4, bombRating = 5, shieldRating = 3, generatorRating = 5,
        accentColor = Color(0xFFE879F9), bulletColor = Color(0xFFF0ABFC),
        fireInterval = 0.098f, speedMultiplier = 1.06f, damageMultiplier = 1.10f, bulletSpeedMultiplier = 1.08f,
        maxShield = 3, shieldRegenSec = 6.0f, generatorCooldownSec = 9.6f, startBombs = 4,
        livery = FighterLivery(0xFFE9D5FF.toInt(), 0xFF9333EA.toInt(), 0xFF4C1D95.toInt(), 0xFF00E5FF.toInt(), 0xFFFDE047.toInt(), 0xFF38BDF8.toInt(), 0xFF0369A1.toInt()),
    ),
    SHINOBI(
        id = "SHINOBI", unitNumber = 14, country = FighterCountry.INDONESIA, callsign = "ATD-X SHINOBI",
        codeName = "UNIT 14 // NIGHT BLADE", pilotTag = "NINJA STEALTH",
        category = FighterCategory.STEALTH, chassis = AirframeChassis.FORWARD_CANARD,
        weaponPattern = WeaponPattern.CROSS_BLASTER, bombPattern = BombPattern.NOVA_SHOCKWAVE,
        weaponName = "Shuriken Cross Lasers", bombName = "SHADOW CLONE NOVA",
        description = "Agile crimson-and-onyx stealth demonstrator trading heavy armor for razor-fast evasion.",
        speedRating = 5, firepowerRating = 4, bombRating = 4, shieldRating = 2, generatorRating = 3,
        accentColor = Color(0xFFFB7185), bulletColor = Color(0xFFFDA4AF),
        fireInterval = 0.091f, speedMultiplier = 1.22f, damageMultiplier = 1.07f, bulletSpeedMultiplier = 1.21f,
        maxShield = 2, shieldRegenSec = 8.6f, generatorCooldownSec = 12.4f, startBombs = 3,
        livery = FighterLivery(0xFF3F3F46.toInt(), 0xFF18181B.toInt(), 0xFF09090B.toInt(), 0xFFFF2A55.toInt(), 0xFFFFFFFF.toInt(), 0xFFFB7185.toInt(), 0xFF9F1239.toInt()),
    ),
    LIGHTNING(
        id = "LIGHTNING", unitNumber = 15, country = FighterCountry.EGYPT, callsign = "P-38 LIGHTNING",
        codeName = "UNIT 15 // TWIN TERROR", pilotTag = "CLASSIC ACE",
        category = FighterCategory.HEAVY_STRIKE, chassis = AirframeChassis.TWIN_BOOM_STRIKE,
        weaponPattern = WeaponPattern.SPREAD_VULCAN, bombPattern = BombPattern.CARPET_STRIKE,
        weaponName = "Quad Nose Cannons", bombName = "THUNDERHEAD BOMBARD",
        description = "Legendary twin-boom fighter upgraded with armored cowlings and high-caliber nose cannons.",
        speedRating = 3, firepowerRating = 5, bombRating = 4, shieldRating = 4, generatorRating = 2,
        accentColor = Color(0xFF93C5FD), bulletColor = Color(0xFFBFDBFE),
        fireInterval = 0.105f, speedMultiplier = 0.99f, damageMultiplier = 1.22f, bulletSpeedMultiplier = 1.01f,
        maxShield = 4, shieldRegenSec = 11.0f, generatorCooldownSec = 14.6f, startBombs = 4,
        livery = FighterLivery(0xFFF1F5F9.toInt(), 0xFF94A3B8.toInt(), 0xFF475569.toInt(), 0xFF2563EB.toInt(), 0xFFFFD600.toInt(), 0xFF00E5FF.toInt(), 0xFF0369A1.toInt()),
    ),
    HARRIER(
        id = "HARRIER", unitNumber = 16, country = FighterCountry.SPAIN, callsign = "AV-8B HARRIER",
        codeName = "UNIT 16 // RED BARON", pilotTag = "VTOL ASSAULT",
        category = FighterCategory.HEAVY_STRIKE, chassis = AirframeChassis.VTOL_GUNSHIP,
        weaponPattern = WeaponPattern.HEAVY_GATLING, bombPattern = BombPattern.PHOENIX_RAIN,
        weaponName = "Rotary Cannon + Rockets", bombName = "NAPALM PHOENIX RAIN",
        description = "Hover-capable strike jet saturating targets with armor-piercing rockets and balanced defense.",
        speedRating = 3, firepowerRating = 5, bombRating = 4, shieldRating = 3, generatorRating = 3,
        accentColor = Color(0xFFFB923C), bulletColor = Color(0xFFFDBA74),
        fireInterval = 0.108f, speedMultiplier = 0.97f, damageMultiplier = 1.20f, bulletSpeedMultiplier = 0.98f,
        maxShield = 3, shieldRegenSec = 9.4f, generatorCooldownSec = 13.4f, startBombs = 4,
        livery = FighterLivery(0xFFFED7AA.toInt(), 0xFFEA580C.toInt(), 0xFF7C2D12.toInt(), 0xFF1E293B.toInt(), 0xFFFFD600.toInt(), 0xFF38BDF8.toInt(), 0xFF0284C7.toInt()),
    ),
    WARTHOG(
        id = "WARTHOG", unitNumber = 17, country = FighterCountry.SOUTH_AFRICA, callsign = "AC-130 TITAN",
        codeName = "UNIT 17 // DESERT STORM", pilotTag = "SIEGE BREAKER",
        category = FighterCategory.HEAVY_STRIKE, chassis = AirframeChassis.HAMMERHEAD_FORTRESS,
        weaponPattern = WeaponPattern.HEAVY_GATLING, bombPattern = BombPattern.CARPET_STRIKE,
        weaponName = "Heavy Twin Autocannons", bombName = "SATURATION CARPET",
        description = "Flying fortress delivering maximum shell damage behind 5-layer titanium barrier shields.",
        speedRating = 2, firepowerRating = 5, bombRating = 5, shieldRating = 5, generatorRating = 3,
        accentColor = Color(0xFFF59E0B), bulletColor = Color(0xFFFCD34D),
        fireInterval = 0.118f, speedMultiplier = 0.88f, damageMultiplier = 1.42f, bulletSpeedMultiplier = 0.92f,
        maxShield = 5, shieldRegenSec = 8.4f, generatorCooldownSec = 12.8f, startBombs = 5,
        livery = FighterLivery(0xFFFDE68A.toInt(), 0xFFB45309.toInt(), 0xFF451A03.toInt(), 0xFF334155.toInt(), 0xFFFF2A55.toInt(), 0xFF00E5FF.toInt(), 0xFF0369A1.toInt()),
    ),
    VULCAN(
        id = "VULCAN", unitNumber = 18, country = FighterCountry.MOROCCO, callsign = "B-22 VULCAN",
        codeName = "UNIT 18 // MAGMA CORE", pilotTag = "FORTRESS BUSTER",
        category = FighterCategory.HEAVY_STRIKE, chassis = AirframeChassis.HAMMERHEAD_FORTRESS,
        weaponPattern = WeaponPattern.TRIPLE_PLASMA, bombPattern = BombPattern.PHOENIX_RAIN,
        weaponName = "Magma Plasma Mortar", bombName = "VOLCANIC ERUPTION",
        description = "Heavy catamaran gunship built for maximum raw shell impact and 5-tier bastion shields.",
        speedRating = 3, firepowerRating = 5, bombRating = 5, shieldRating = 5, generatorRating = 1,
        accentColor = Color(0xFFEF4444), bulletColor = Color(0xFFF87171),
        fireInterval = 0.112f, speedMultiplier = 0.93f, damageMultiplier = 1.36f, bulletSpeedMultiplier = 0.94f,
        maxShield = 5, shieldRegenSec = 13.2f, generatorCooldownSec = 16.6f, startBombs = 4,
        livery = FighterLivery(0xFFFCA5A5.toInt(), 0xFFDC2626.toInt(), 0xFF7F1D1D.toInt(), 0xFFFFD600.toInt(), 0xFF1E293B.toInt(), 0xFFFFD600.toInt(), 0xFFB45309.toInt()),
    ),
    INTRUDER(
        id = "INTRUDER", unitNumber = 19, country = FighterCountry.BRAZIL, callsign = "A-6 INTRUDER",
        codeName = "UNIT 19 // JUNGLE VIPER", pilotTag = "GROUND ATTACK",
        category = FighterCategory.HEAVY_STRIKE, chassis = AirframeChassis.VTOL_GUNSHIP,
        weaponPattern = WeaponPattern.SIDEWINDER_SWARM, bombPattern = BombPattern.CARPET_STRIKE,
        weaponName = "Cluster Pods + Seekers", bombName = "CLUSTER STORM",
        description = "Jungle-camo heavy attacker with tough 4-layer armor shields and wide cluster spreads.",
        speedRating = 3, firepowerRating = 4, bombRating = 5, shieldRating = 4, generatorRating = 2,
        accentColor = Color(0xFF4ADE80), bulletColor = Color(0xFF86EFAC),
        fireInterval = 0.106f, speedMultiplier = 0.96f, damageMultiplier = 1.15f, bulletSpeedMultiplier = 0.97f,
        maxShield = 4, shieldRegenSec = 10.8f, generatorCooldownSec = 14.4f, startBombs = 4,
        livery = FighterLivery(0xFF86EFAC.toInt(), 0xFF15803D.toInt(), 0xFF14532D.toInt(), 0xFFFACC15.toInt(), 0xFF1E293B.toInt(), 0xFF00E5FF.toInt(), 0xFF0369A1.toInt()),
    ),
    GOLIATH(
        id = "GOLIATH", unitNumber = 20, country = FighterCountry.SWEDEN, callsign = "XB-70 GOLIATH",
        codeName = "UNIT 20 // WHITE TITAN", pilotTag = "SUPERSONIC BOMBER",
        category = FighterCategory.HEAVY_STRIKE, chassis = AirframeChassis.HAMMERHEAD_FORTRESS,
        weaponPattern = WeaponPattern.PRISM_BEAM, bombPattern = BombPattern.ORBITAL_GRID,
        weaponName = "Heavy Twin Laser Array", bombName = "MEGATON LASER GRID",
        description = "Colossal white supersonic bomber pairing twin fortress-cutting lasers with dual-reactor power.",
        speedRating = 3, firepowerRating = 5, bombRating = 5, shieldRating = 4, generatorRating = 4,
        accentColor = Color(0xFFE2E8F0), bulletColor = Color(0xFFFFFFFF),
        fireInterval = 0.108f, speedMultiplier = 0.95f, damageMultiplier = 1.34f, bulletSpeedMultiplier = 1.12f,
        maxShield = 4, shieldRegenSec = 7.9f, generatorCooldownSec = 11.6f, startBombs = 4,
        livery = FighterLivery(0xFFFFFFFF.toInt(), 0xFFCBD5E1.toInt(), 0xFF475569.toInt(), 0xFFFF2A55.toInt(), 0xFF2563EB.toInt(), 0xFF00E5FF.toInt(), 0xFF0284C7.toInt()),
    ),
    STARGAZER(
        id = "STARGAZER", unitNumber = 21, country = FighterCountry.ARGENTINA, callsign = "R-9 STARGAZER",
        codeName = "UNIT 21 // ORBITAL ONE", pilotTag = "SPACE PROTOTYPE",
        category = FighterCategory.EXPERIMENTAL, chassis = AirframeChassis.STAR_CRESCENT,
        weaponPattern = WeaponPattern.PRISM_BEAM, bombPattern = BombPattern.PLASMA_BARRAGE,
        weaponName = "Wave Cannon + Force Bolts", bombName = "ORBITAL HYPER BEAM",
        description = "Experimental orbital interceptor with crescent particle accelerators and rapid-cycle generators.",
        speedRating = 4, firepowerRating = 5, bombRating = 4, shieldRating = 3, generatorRating = 5,
        accentColor = Color(0xFF38BDF8), bulletColor = Color(0xFF00E5FF),
        fireInterval = 0.092f, speedMultiplier = 1.12f, damageMultiplier = 1.26f, bulletSpeedMultiplier = 1.20f,
        maxShield = 3, shieldRegenSec = 5.9f, generatorCooldownSec = 9.5f, startBombs = 3,
        livery = FighterLivery(0xFFF8FAFC.toInt(), 0xFF38BDF8.toInt(), 0xFF0369A1.toInt(), 0xFFFF2A55.toInt(), 0xFFFFD600.toInt(), 0xFFFFD600.toInt(), 0xFFD97706.toInt()),
    ),
    VALKYRIE_X(
        id = "VALKYRIE_X", unitNumber = 22, country = FighterCountry.SOUTH_KOREA, callsign = "VF-1S VALKYRIE",
        codeName = "UNIT 22 // SKULL LEADER", pilotTag = "VARIABLE FIGHTER",
        category = FighterCategory.EXPERIMENTAL, chassis = AirframeChassis.VARIABLE_TOMCAT,
        weaponPattern = WeaponPattern.SPREAD_VULCAN, bombPattern = BombPattern.NOVA_SHOCKWAVE,
        weaponName = "Gunpod Spread + Micro-Missiles", bombName = "ITANO MISSILE CIRCUS",
        description = "Variable fighter combining rapid gunpod fire, heavy shields, and agile thermonuclear turbines.",
        speedRating = 5, firepowerRating = 4, bombRating = 3, shieldRating = 4, generatorRating = 4,
        accentColor = Color(0xFFFACC15), bulletColor = Color(0xFFFEF08A),
        fireInterval = 0.095f, speedMultiplier = 1.14f, damageMultiplier = 1.16f, bulletSpeedMultiplier = 1.15f,
        maxShield = 4, shieldRegenSec = 7.3f, generatorCooldownSec = 10.9f, startBombs = 3,
        livery = FighterLivery(0xFFFFFFFF.toInt(), 0xFFE2E8F0.toInt(), 0xFF334155.toInt(), 0xFFFACC15.toInt(), 0xFF0F172A.toInt(), 0xFF00E5FF.toInt(), 0xFF0284C7.toInt()),
    ),
    CHRONOS(
        id = "CHRONOS", unitNumber = 23, country = FighterCountry.GREECE, callsign = "XT-99 CHRONOS",
        codeName = "UNIT 23 // TIME DIVER", pilotTag = "HYPER PROTOTYPE",
        category = FighterCategory.EXPERIMENTAL, chassis = AirframeChassis.SERAPH_PROTOTYPE,
        weaponPattern = WeaponPattern.TWIN_HELIX, bombPattern = BombPattern.CHRONO_RING,
        weaponName = "Chrono Helix Beams", bombName = "TEMPORAL STASIS RING",
        description = "Split-prong chrono-jet boasting blazing overdrive recharge and twin violet helix streams.",
        speedRating = 5, firepowerRating = 4, bombRating = 5, shieldRating = 2, generatorRating = 5,
        accentColor = Color(0xFF818CF8), bulletColor = Color(0xFFA5B4FC),
        fireInterval = 0.090f, speedMultiplier = 1.16f, damageMultiplier = 1.18f, bulletSpeedMultiplier = 1.23f,
        maxShield = 2, shieldRegenSec = 5.5f, generatorCooldownSec = 9.0f, startBombs = 3,
        livery = FighterLivery(0xFFC7D2FE.toInt(), 0xFF4F46E5.toInt(), 0xFF1E1B4B.toInt(), 0xFF00E5FF.toInt(), 0xFFF472B6.toInt(), 0xFF00E5FF.toInt(), 0xFF0369A1.toInt()),
    ),
    HYPERION(
        id = "HYPERION", unitNumber = 24, country = FighterCountry.INDIA, callsign = "SX-7 HYPERION",
        codeName = "UNIT 24 // SOLAR FLARE", pilotTag = "PLASMA TESTBED",
        category = FighterCategory.EXPERIMENTAL, chassis = AirframeChassis.STAR_CRESCENT,
        weaponPattern = WeaponPattern.TRIPLE_PLASMA, bombPattern = BombPattern.PHOENIX_RAIN,
        weaponName = "Solar Core Plasma", bombName = "SUPERNOVA FLARE",
        description = "Blazing gold-and-orange prototype channeling fusion plasma bursts and 4-layer thermal shields.",
        speedRating = 4, firepowerRating = 5, bombRating = 4, shieldRating = 4, generatorRating = 4,
        accentColor = Color(0xFFFF7A00), bulletColor = Color(0xFFFFB300),
        fireInterval = 0.098f, speedMultiplier = 1.09f, damageMultiplier = 1.27f, bulletSpeedMultiplier = 1.13f,
        maxShield = 4, shieldRegenSec = 7.1f, generatorCooldownSec = 10.7f, startBombs = 3,
        livery = FighterLivery(0xFFFEF08A.toInt(), 0xFFF59E0B.toInt(), 0xFF78350F.toInt(), 0xFFFF2A55.toInt(), 0xFFFFFFFF.toInt(), 0xFF00E5FF.toInt(), 0xFF0284C7.toInt()),
    ),
    SERAPH(
        id = "SERAPH", unitNumber = 25, country = FighterCountry.PHILIPPINES, callsign = "XS-01 SERAPH",
        codeName = "UNIT 25 // ANGEL WING", pilotTag = "ORBITAL TEST",
        category = FighterCategory.EXPERIMENTAL, chassis = AirframeChassis.SERAPH_PROTOTYPE,
        weaponPattern = WeaponPattern.CROSS_BLASTER, bombPattern = BombPattern.ORBITAL_GRID,
        weaponName = "Seraph Cross Lasers", bombName = "HEAVEN'S LASER GRID",
        description = "Ivory-and-cyan experimental wing projecting halo shields and wide criss-cross laser curtains.",
        speedRating = 5, firepowerRating = 4, bombRating = 5, shieldRating = 4, generatorRating = 4,
        accentColor = Color(0xFF2DD4BF), bulletColor = Color(0xFF5EEAD4),
        fireInterval = 0.092f, speedMultiplier = 1.15f, damageMultiplier = 1.17f, bulletSpeedMultiplier = 1.17f,
        maxShield = 4, shieldRegenSec = 7.0f, generatorCooldownSec = 10.5f, startBombs = 3,
        livery = FighterLivery(0xFFFFFFFF.toInt(), 0xFF99F6E4.toInt(), 0xFF0F766E.toInt(), 0xFF00E5FF.toInt(), 0xFFFFD600.toInt(), 0xFFFF2A55.toInt(), 0xFF9F1239.toInt()),
    ),
    DRAGON(
        id = "DRAGON", unitNumber = 26, country = FighterCountry.VIETNAM, callsign = "J-20 DRAGON",
        codeName = "UNIT 26 // JADE EMPEROR", pilotTag = "PROTOTYPE ACE",
        category = FighterCategory.EXPERIMENTAL, chassis = AirframeChassis.FORWARD_CANARD,
        weaponPattern = WeaponPattern.SIDEWINDER_SWARM, bombPattern = BombPattern.PHOENIX_RAIN,
        weaponName = "Dragon Fang Missiles", bombName = "JADE DRAGON BREATH",
        description = "Emerald stealth canard fighter unleashing sweeping dragon-fire salvos with agile energy cores.",
        speedRating = 4, firepowerRating = 5, bombRating = 4, shieldRating = 3, generatorRating = 4,
        accentColor = Color(0xFF10B981), bulletColor = Color(0xFF34D399),
        fireInterval = 0.097f, speedMultiplier = 1.11f, damageMultiplier = 1.25f, bulletSpeedMultiplier = 1.10f,
        maxShield = 3, shieldRegenSec = 7.5f, generatorCooldownSec = 11.1f, startBombs = 3,
        livery = FighterLivery(0xFFA7F3D0.toInt(), 0xFF059669.toInt(), 0xFF064E3B.toInt(), 0xFFFFD600.toInt(), 0xFFFF2A55.toInt(), 0xFFFFD600.toInt(), 0xFFB45309.toInt()),
    ),
    ZERO_SAKURA(
        id = "ZERO_SAKURA", unitNumber = 27, country = FighterCountry.JAPAN, callsign = "A6M-X SAKURA",
        codeName = "UNIT 27 // CHERRY ACE", pilotTag = "KUNOICHI SQUAD",
        category = FighterCategory.ACE_SQUADRON, chassis = AirframeChassis.SWALLOW_INTERCEPTOR,
        weaponPattern = WeaponPattern.CROSS_BLASTER, bombPattern = BombPattern.NOVA_SHOCKWAVE,
        weaponName = "Sakura Twin Blasters", bombName = "PETAL STORM NOVA",
        description = "Custom pink-and-pearl squadron interceptor built for blistering speed and rapid blaster cadence.",
        speedRating = 5, firepowerRating = 4, bombRating = 4, shieldRating = 2, generatorRating = 2,
        accentColor = Color(0xFFF472B6), bulletColor = Color(0xFFF9A8D4),
        fireInterval = 0.087f, speedMultiplier = 1.23f, damageMultiplier = 1.05f, bulletSpeedMultiplier = 1.25f,
        maxShield = 2, shieldRegenSec = 10.4f, generatorCooldownSec = 14.0f, startBombs = 3,
        livery = FighterLivery(0xFFFCE7F3.toInt(), 0xFFF472B6.toInt(), 0xFF9D174D.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFD600.toInt(), 0xFF00E5FF.toInt(), 0xFF0284C7.toInt()),
    ),
    GOLDEN_GRIFFON(
        id = "GOLDEN_GRIFFON", unitNumber = 28, country = FighterCountry.COLOMBIA, callsign = "GF-88 GRIFFON",
        codeName = "UNIT 28 // ROYAL GUARD", pilotTag = "GOLD COMMAND",
        category = FighterCategory.ACE_SQUADRON, chassis = AirframeChassis.VARIABLE_TOMCAT,
        weaponPattern = WeaponPattern.TRIPLE_PLASMA, bombPattern = BombPattern.PLASMA_BARRAGE,
        weaponName = "Sovereign Gold Plasma", bombName = "ROYAL BEAM BARRAGE",
        description = "Gold-plated commander jet firing high-impact triple plasma lances behind 4-tier royal shields.",
        speedRating = 4, firepowerRating = 5, bombRating = 5, shieldRating = 4, generatorRating = 4,
        accentColor = Color(0xFFFFD600), bulletColor = Color(0xFFFEF08A),
        fireInterval = 0.095f, speedMultiplier = 1.10f, damageMultiplier = 1.30f, bulletSpeedMultiplier = 1.09f,
        maxShield = 4, shieldRegenSec = 6.9f, generatorCooldownSec = 10.4f, startBombs = 4,
        livery = FighterLivery(0xFFFEF9C3.toInt(), 0xFFEAB308.toInt(), 0xFF854D0E.toInt(), 0xFFFF2A55.toInt(), 0xFFFFFFFF.toInt(), 0xFF00E5FF.toInt(), 0xFF0369A1.toInt()),
    ),
    CYBER_MANTIS(
        id = "CYBER_MANTIS", unitNumber = 29, country = FighterCountry.GHANA, callsign = "VX-9 MANTIS",
        codeName = "UNIT 29 // NEON VENOM", pilotTag = "CYBER ACE",
        category = FighterCategory.ACE_SQUADRON, chassis = AirframeChassis.SERAPH_PROTOTYPE,
        weaponPattern = WeaponPattern.RAIL_LASER, bombPattern = BombPattern.ORBITAL_GRID,
        weaponName = "Venom Piercing Lasers", bombName = "CYBER MATRIX LOCK",
        description = "Acid-lime cybernetic ace craft with overdrive Tier-5 generators and razor-fast piercing lasers.",
        speedRating = 5, firepowerRating = 5, bombRating = 4, shieldRating = 2, generatorRating = 5,
        accentColor = Color(0xFFA3E635), bulletColor = Color(0xFFBEF264),
        fireInterval = 0.089f, speedMultiplier = 1.19f, damageMultiplier = 1.29f, bulletSpeedMultiplier = 1.26f,
        maxShield = 2, shieldRegenSec = 5.7f, generatorCooldownSec = 9.3f, startBombs = 3,
        livery = FighterLivery(0xFFD9F99D.toInt(), 0xFF65A30D.toInt(), 0xFF1A2E05.toInt(), 0xFF00E5FF.toInt(), 0xFFFF2A55.toInt(), 0xFF00E5FF.toInt(), 0xFF0284C7.toInt()),
    ),
    OMEGA_PHOENIX(
        id = "OMEGA_PHOENIX", unitNumber = 30, country = FighterCountry.KENYA, callsign = "SP-00 PHOENIX",
        codeName = "UNIT 30 // SONIC LEGEND", pilotTag = "ULTIMATE WING",
        category = FighterCategory.ACE_SQUADRON, chassis = AirframeChassis.STAR_CRESCENT,
        weaponPattern = WeaponPattern.PRISM_BEAM, bombPattern = BombPattern.PHOENIX_RAIN,
        weaponName = "Omega Prism + Seekers", bombName = "OMEGA PHOENIX REBIRTH",
        description = "Flagship Sonic Squadron legend uniting 5-layer shields, rapid core regen, and prism beams.",
        speedRating = 5, firepowerRating = 5, bombRating = 5, shieldRating = 5, generatorRating = 5,
        accentColor = Color(0xFFFF2A55), bulletColor = Color(0xFFFFD600),
        fireInterval = 0.084f, speedMultiplier = 1.21f, damageMultiplier = 1.38f, bulletSpeedMultiplier = 1.27f,
        maxShield = 5, shieldRegenSec = 5.2f, generatorCooldownSec = 8.8f, startBombs = 4,
        livery = FighterLivery(0xFFFFFFFF.toInt(), 0xFFFF2A55.toInt(), 0xFF881337.toInt(), 0xFFFFD600.toInt(), 0xFF00E5FF.toInt(), 0xFF00E5FF.toInt(), 0xFF0284C7.toInt()),
    ),
    COQUI(
        id = "COQUI", unitNumber = 31, country = FighterCountry.PUERTO_RICO, callsign = "XF-78 COQUI",
        codeName = "UNIT 31 // BORICUA STAR", pilotTag = "CARIBBEAN ACE",
        category = FighterCategory.ACE_SQUADRON, chassis = AirframeChassis.SWALLOW_INTERCEPTOR,
        weaponPattern = WeaponPattern.CROSS_BLASTER, bombPattern = BombPattern.NOVA_SHOCKWAVE,
        weaponName = "Coqui Cross-Blasters + Seekers", bombName = "BORICUA NOVA WAVE",
        description = "High-agility Caribbean ace interceptor pairing blazing cross-blasters with 3-layer shields.",
        speedRating = 5, firepowerRating = 4, bombRating = 5, shieldRating = 3, generatorRating = 4,
        accentColor = Color(0xFF3B82F6), bulletColor = Color(0xFF60A5FA),
        fireInterval = 0.090f, speedMultiplier = 1.18f, damageMultiplier = 1.19f, bulletSpeedMultiplier = 1.20f,
        maxShield = 3, shieldRegenSec = 6.8f, generatorCooldownSec = 10.2f, startBombs = 4,
        livery = FighterLivery(0xFFFFFFFF.toInt(), 0xFF0050F0.toInt(), 0xFF1E3A8A.toInt(), 0xFFED0000.toInt(), 0xFFFFFFFF.toInt(), 0xFF00E5FF.toInt(), 0xFF0284C7.toInt()),
    ),
    LOONG(
        id = "LOONG", unitNumber = 32, country = FighterCountry.CHINA, callsign = "J-35 LOONG",
        codeName = "UNIT 32 // CRIMSON LOONG", pilotTag = "STEALTH VANGUARD",
        category = FighterCategory.EXPERIMENTAL, chassis = AirframeChassis.FORWARD_CANARD,
        weaponPattern = WeaponPattern.PRISM_BEAM, bombPattern = BombPattern.PHOENIX_RAIN,
        weaponName = "Imperial Prism Twin Lasers", bombName = "CRIMSON DRAGON STORM",
        description = "Forward-canard stealth demonstrator combining 4-layer shields with an ultra-fast Tier-5 core.",
        speedRating = 5, firepowerRating = 5, bombRating = 4, shieldRating = 4, generatorRating = 5,
        accentColor = Color(0xFFDE2910), bulletColor = Color(0xFFFFDE00),
        fireInterval = 0.091f, speedMultiplier = 1.15f, damageMultiplier = 1.31f, bulletSpeedMultiplier = 1.24f,
        maxShield = 4, shieldRegenSec = 5.6f, generatorCooldownSec = 9.2f, startBombs = 3,
        livery = FighterLivery(0xFFFCA5A5.toInt(), 0xFFDE2910.toInt(), 0xFF7F1D1D.toInt(), 0xFFFFDE00.toInt(), 0xFFFFFFFF.toInt(), 0xFF00E5FF.toInt(), 0xFF0284C7.toInt()),
    ),
    HAVANA(
        id = "HAVANA", unitNumber = 33, country = FighterCountry.CUBA, callsign = "MG-29X HAVANA",
        codeName = "UNIT 33 // ANTILLES VIPER", pilotTag = "TACTICAL INTERCEPT",
        category = FighterCategory.INTERCEPTOR, chassis = AirframeChassis.VARIABLE_TOMCAT,
        weaponPattern = WeaponPattern.SIDEWINDER_SWARM, bombPattern = BombPattern.PLASMA_BARRAGE,
        weaponName = "Antilles Vulcan + Seeker Pods", bombName = "HAVANA SKY BARRAGE",
        description = "Variable-geometry interceptor tuned for relentless dogfights, tracking pods, and steady shields.",
        speedRating = 4, firepowerRating = 5, bombRating = 4, shieldRating = 3, generatorRating = 3,
        accentColor = Color(0xFFCF142B), bulletColor = Color(0xFF93C5FD),
        fireInterval = 0.096f, speedMultiplier = 1.12f, damageMultiplier = 1.21f, bulletSpeedMultiplier = 1.08f,
        maxShield = 3, shieldRegenSec = 8.5f, generatorCooldownSec = 12.2f, startBombs = 3,
        livery = FighterLivery(0xFFF8FAFC.toInt(), 0xFF002A8F.toInt(), 0xFF1E293B.toInt(), 0xFFCF142B.toInt(), 0xFFFFFFFF.toInt(), 0xFF00E5FF.toInt(), 0xFF0369A1.toInt()),
    );

    companion object {
        fun fromId(id: String): JetType = entries.firstOrNull { it.id == id } ?: EAGLE

        fun fromCallsign(callsign: String): JetType? =
            entries.firstOrNull { it.callsign.equals(callsign, ignoreCase = true) }
    }
}

enum class SpecialMoveStyle {
    HYPER_LASER_BEAM,
    SEEKER_MISSILE_SWARM,
    ION_SHOCKWAVE_RING,
    NAPALM_CARPET_DROP,
    EMP_TIME_FREEZE,
    ORBITAL_PRISM_STRIKE,
    WINGMAN_BLITZ_VOLLEY,
    PLASMA_VORTEX_SURGE,
}

val JetType.grantsPowerOnSpecial: Boolean
    get() = when (specialMoveStyle) {
        SpecialMoveStyle.ION_SHOCKWAVE_RING,
        SpecialMoveStyle.PLASMA_VORTEX_SURGE,
        SpecialMoveStyle.WINGMAN_BLITZ_VOLLEY -> true
        else -> false
    }

val JetType.specialMoveStyle: SpecialMoveStyle
    get() = when (this) {
        JetType.EAGLE -> SpecialMoveStyle.ION_SHOCKWAVE_RING
        JetType.VIPER -> SpecialMoveStyle.HYPER_LASER_BEAM
        JetType.THUNDER -> SpecialMoveStyle.NAPALM_CARPET_DROP
        JetType.TOMCAT -> SpecialMoveStyle.SEEKER_MISSILE_SWARM
        JetType.HORNET -> SpecialMoveStyle.EMP_TIME_FREEZE
        JetType.MIRAGE -> SpecialMoveStyle.ORBITAL_PRISM_STRIKE
        JetType.TYPHOON -> SpecialMoveStyle.WINGMAN_BLITZ_VOLLEY
        JetType.FLANKER -> SpecialMoveStyle.PLASMA_VORTEX_SURGE
        JetType.RAPTOR -> SpecialMoveStyle.HYPER_LASER_BEAM
        JetType.NIGHTHAWK -> SpecialMoveStyle.EMP_TIME_FREEZE
        JetType.BLACKBIRD -> SpecialMoveStyle.HYPER_LASER_BEAM
        JetType.SPECTRE -> SpecialMoveStyle.PLASMA_VORTEX_SURGE
        JetType.BANSHEE -> SpecialMoveStyle.ION_SHOCKWAVE_RING
        JetType.SHINOBI -> SpecialMoveStyle.SEEKER_MISSILE_SWARM
        JetType.LIGHTNING -> SpecialMoveStyle.WINGMAN_BLITZ_VOLLEY
        JetType.HARRIER -> SpecialMoveStyle.NAPALM_CARPET_DROP
        JetType.WARTHOG -> SpecialMoveStyle.NAPALM_CARPET_DROP
        JetType.VULCAN -> SpecialMoveStyle.ORBITAL_PRISM_STRIKE
        JetType.INTRUDER -> SpecialMoveStyle.NAPALM_CARPET_DROP
        JetType.GOLIATH -> SpecialMoveStyle.HYPER_LASER_BEAM
        JetType.STARGAZER -> SpecialMoveStyle.PLASMA_VORTEX_SURGE
        JetType.VALKYRIE_X -> SpecialMoveStyle.SEEKER_MISSILE_SWARM
        JetType.CHRONOS -> SpecialMoveStyle.EMP_TIME_FREEZE
        JetType.HYPERION -> SpecialMoveStyle.ORBITAL_PRISM_STRIKE
        JetType.SERAPH -> SpecialMoveStyle.ION_SHOCKWAVE_RING
        JetType.DRAGON -> SpecialMoveStyle.PLASMA_VORTEX_SURGE
        JetType.ZERO_SAKURA -> SpecialMoveStyle.WINGMAN_BLITZ_VOLLEY
        JetType.GOLDEN_GRIFFON -> SpecialMoveStyle.ORBITAL_PRISM_STRIKE
        JetType.CYBER_MANTIS -> SpecialMoveStyle.HYPER_LASER_BEAM
        JetType.OMEGA_PHOENIX -> SpecialMoveStyle.SEEKER_MISSILE_SWARM
        JetType.COQUI -> SpecialMoveStyle.WINGMAN_BLITZ_VOLLEY
        JetType.LOONG -> SpecialMoveStyle.PLASMA_VORTEX_SURGE
        JetType.HAVANA -> SpecialMoveStyle.HYPER_LASER_BEAM
    }

val JetType.specialMoveName: String
    get() = when (this) {
        JetType.EAGLE -> "CARIBBEAN SKYSHOCK"
        JetType.VIPER -> "CRIMSON RAIL LANCE"
        JetType.THUNDER -> "AZTEC IRON BARRAGE"
        JetType.TOMCAT -> "CORSAIR PHOENIX SWARM"
        JetType.HORNET -> "EMERALD STING PULSE"
        JetType.MIRAGE -> "TRICOLORE PRISM ARC"
        JetType.TYPHOON -> "VALKYRIE WING BLITZ"
        JetType.FLANKER -> "ANDES COBRA VORTEX"
        JetType.RAPTOR -> "APEX STEALTH BEAM"
        JetType.NIGHTHAWK -> "OBSIDIAN ECLIPSE EMP"
        JetType.BLACKBIRD -> "MACH-3 ION SPEAR"
        JetType.SPECTRE -> "BANGKOK PHANTOM SURGE"
        JetType.BANSHEE -> "SIREN SONIC RUPTURE"
        JetType.SHINOBI -> "SHADOW SHURIKEN SALVO"
        JetType.LIGHTNING -> "PHARAOH TWIN THUNDER"
        JetType.HARRIER -> "MATADOR VTOL NAPALM"
        JetType.WARTHOG -> "TITAN GUNSHIP STORM"
        JetType.VULCAN -> "ATLAS ORBITAL CRATER"
        JetType.INTRUDER -> "AMAZON CLUSTER RAIN"
        JetType.GOLIATH -> "NORDIC SOLAR LANCE"
        JetType.STARGAZER -> "PAMPA STARLIGHT NOVA"
        JetType.VALKYRIE_X -> "SEOUL MACROSS BARRAGE"
        JetType.CHRONOS -> "OLYMPUS TIME FREEZE"
        JetType.HYPERION -> "CHAKRA PRISM CANNON"
        JetType.SERAPH -> "MANILA HALO RESONANCE"
        JetType.DRAGON -> "JADE DRAGON SPIRAL"
        JetType.ZERO_SAKURA -> "SAKURA PETAL TEMPEST"
        JetType.GOLDEN_GRIFFON -> "EL DORADO SUN STRIKE"
        JetType.CYBER_MANTIS -> "ACCRA CYBER SLASH"
        JetType.OMEGA_PHOENIX -> "SOLAR PHOENIX ASCENSION"
        JetType.COQUI -> "COQUI SKY BARRAGE"
        JetType.LOONG -> "CELESTIAL LOONG VORTEX"
        JetType.HAVANA -> "CARIBBEAN THUNDERBOLT"
    }

val JetType.specialMoveDescription: String
    get() = when (this) {
        JetType.EAGLE -> "Expanding ion ring clears enemy fire and blasts nearby squadrons."
        JetType.VIPER -> "Ultra-dense crimson rail beam slices straight through air & boss armor."
        JetType.THUNDER -> "Carpet napalm blitz obliterates ground troops and low-altitude raiders."
        JetType.TOMCAT -> "Unleashes 16 heat-seeking Phoenix missiles locked onto every target."
        JetType.HORNET -> "High-voltage EMP shockwave converts all enemy bullets into gold stars."
        JetType.MIRAGE -> "Refracts orbital prism pillars across the entire combat corridor."
        JetType.TYPHOON -> "Fires a razor-sharp 18-bolt supersonic wingman fan across the sky."
        JetType.FLANKER -> "Spins a high-energy plasma vortex shredding enemies at close & mid range."
        JetType.RAPTOR -> "Concentrated stealth laser sweeps the airspace with devastating armor pierce."
        JetType.NIGHTHAWK -> "Blacks out enemy targeting and converts projectiles into bonus medals."
        JetType.BLACKBIRD -> "Mach-3 stratospherical ion spear pierces straight through boss hulls."
        JetType.SPECTRE -> "Twin-phase plasma surge destabilizes enemy formations and ground batteries."
        JetType.BANSHEE -> "Acoustic shockwave rings shatter incoming barrages and armor plating."
        JetType.SHINOBI -> "Launches rapid homing kunai-seekers tracking air and ground targets."
        JetType.LIGHTNING -> "Twin-boom blitz unleashes twin lightning arcs down both flanks."
        JetType.HARRIER -> "Vertical thrust blast rains incendiary shells onto enemy ground troops."
        JetType.WARTHOG -> "Heavy gunship saturation fire blankets the battlefield in explosive shells."
        JetType.VULCAN -> "Calls down precision orbital bombardments across five impact zones."
        JetType.INTRUDER -> "Blankets enemy trenches and armor columns in multi-stage cluster blasts."
        JetType.GOLIATH -> "Gigawatt solar beam vaporizes everything along the central flight axis."
        JetType.STARGAZER -> "Radiates cosmic plasma spirals sweeping all quadrants of the screen."
        JetType.VALKYRIE_X -> "Releases a signature micro-missile macross swarm locking onto all foes."
        JetType.CHRONOS -> "Freezes enemy projectile momentum and turns bullets into bonus stars."
        JetType.HYPERION -> "Channels radiant prism lances down three synchronized firing lanes."
        JetType.SERAPH -> "Emits twin angelic resonance waves shielding the jet and clearing fire."
        JetType.DRAGON -> "Summons dual spiraling plasma dragons tearing through boss defenses."
        JetType.ZERO_SAKURA -> "Scatters supersonic petal blades across a wide 160-degree arc."
        JetType.GOLDEN_GRIFFON -> "Calls sovereign golden beams that incinerate aerial and ground units."
        JetType.CYBER_MANTIS -> "Twin neon cyber-lasers cleave through armor with high critical damage."
        JetType.OMEGA_PHOENIX -> "Ultimate phoenix rebirth salvo combining seekers and radiant shockwaves."
        JetType.COQUI -> "Fires a blazing twin-wingman Caribbean volley across the entire battlezone."
        JetType.LOONG -> "Unleashes an imperial crimson plasma vortex tearing through boss armor."
        JetType.HAVANA -> "Focuses a piercing supersonic rail-lance straight through enemy columns."
    }

