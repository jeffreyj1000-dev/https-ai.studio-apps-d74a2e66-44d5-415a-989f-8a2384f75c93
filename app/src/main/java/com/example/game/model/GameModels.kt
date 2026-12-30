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
    TRAINING,
}

enum class TrainingDrill(
    val title: String,
    val subtitle: String,
) {
    WAVE_PACING("PACE & WAVE DRILL", "Full stage pacing, popcorn swarms & tactical set pieces"),
    BOSS_SHOWDOWN("BOSS SHOWDOWN", "Deploy straight into the sector boss battle for pattern mastery"),
    GRAZE_DANMAKU("GRAZE & HITBOX DRILL", "Practice micro-dodging & close-range graze scoring with auto-shields"),
}

enum class StageLengthClass(val badge: String, val label: String) {
    BLITZ("BLITZ", "SHORT SORTIE"),
    STANDARD("STANDARD", "TACTICAL RUN"),
    MARATHON("SIEGE", "LONG OPERATION"),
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
    val locationTint: Color,
    val waterShore: Color,
    val waterFoam: Color,
    val waterShallow: Color,
    val waterDeepTop: Color,
    val waterDeepBottom: Color,
    val waterGlint: Color,
    val cloudBelly: Color,
    val cloudBody: Color,
    val cloudCrest: Color,
    val sunbeamTop: Color,
    val sunbeamMid: Color,
    val rimTint: Color,
    val islandColor: Color,
) {
    // --- CAMP 1: VERDANT SHIELD (5 DISTINCT LOCATIONS) ---
    FOREST_COAST(
        stageNumber = 1,
        title = "VERDANT COASTLINE",
        shortLabel = "COAST",
        sectorCode = "SECTOR 01 // TROPICAL SHORE",
        bossKind = BossKind.POSEIDON_DREADNOUGHT,
        bgTop = Color(0xFF064E3B),
        bgBottom = Color(0xFF0F766E),
        gridAccent = Color(0xFF34D399),
        scrollSpeed = 94f,
        locationTint = Color(0x1406B6D4),
        waterShore = Color(0xFFFDE68A),
        waterFoam = Color(0xFFE0F2FE),
        waterShallow = Color(0xFF06B6D4),
        waterDeepTop = Color(0xFF0284C7),
        waterDeepBottom = Color(0xFF0C4A6E),
        waterGlint = Color(0xFFA5F3FC),
        cloudBelly = Color(0xFF94A3B8),
        cloudBody = Color(0xFFF8FAFC),
        cloudCrest = Color(0xFFFFFFFF),
        sunbeamTop = Color(0xFFFEF08A),
        sunbeamMid = Color(0xFF86EFAC),
        rimTint = Color(0xFF022C22),
        islandColor = Color(0xFF15803D),
    ),
    JADE_DELTA(
        stageNumber = 2,
        title = "JADE RIVER DELTA",
        shortLabel = "DELTA",
        sectorCode = "SECTOR 02 // MANGROVE WATERS",
        bossKind = BossKind.CANOPY_WYVERN,
        bgTop = Color(0xFF042F2E),
        bgBottom = Color(0xFF0D9488),
        gridAccent = Color(0xFF2DD4BF),
        scrollSpeed = 98f,
        locationTint = Color(0x280D9488),
        waterShore = Color(0xFFD9C382),
        waterFoam = Color(0xFFCCFBF1),
        waterShallow = Color(0xFF14B8A6),
        waterDeepTop = Color(0xFF0F766E),
        waterDeepBottom = Color(0xFF042F2E),
        waterGlint = Color(0xFF99F6E4),
        cloudBelly = Color(0xFF64748B),
        cloudBody = Color(0xFFECFDF5),
        cloudCrest = Color(0xFFFFFFFF),
        sunbeamTop = Color(0xFF99F6E4),
        sunbeamMid = Color(0xFF34D399),
        rimTint = Color(0xFF042F2E),
        islandColor = Color(0xFF0F766E),
    ),
    TIMBER_VALLEY(
        stageNumber = 3,
        title = "TIMBER HIGHLAND VALLEY",
        shortLabel = "VALLEY",
        sectorCode = "SECTOR 03 // PINE CANOPY",
        bossKind = BossKind.DELTA_HYDRA,
        bgTop = Color(0xFF14532D),
        bgBottom = Color(0xFF365314),
        gridAccent = Color(0xFF84CC16),
        scrollSpeed = 102f,
        locationTint = Color(0x2465A30D),
        waterShore = Color(0xFFC2B280),
        waterFoam = Color(0xFFECFCCB),
        waterShallow = Color(0xFF0EA5E9),
        waterDeepTop = Color(0xFF0369A1),
        waterDeepBottom = Color(0xFF1E3A5F),
        waterGlint = Color(0xFFBAE6FD),
        cloudBelly = Color(0xFFA8A29E),
        cloudBody = Color(0xFFFEFCE8),
        cloudCrest = Color(0xFFFFFFFF),
        sunbeamTop = Color(0xFFFDE047),
        sunbeamMid = Color(0xFFBEF264),
        rimTint = Color(0xFF1A2E05),
        islandColor = Color(0xFF3F6212),
    ),
    MISTY_CANOPY(
        stageNumber = 4,
        title = "MISTY RAINFOREST CANOPY",
        shortLabel = "CANOPY",
        sectorCode = "SECTOR 04 // HIGH CLOUD DECK",
        bossKind = BossKind.TIMBER_COLOSSUS,
        bgTop = Color(0xFF064E3B),
        bgBottom = Color(0xFF1E3A5F),
        gridAccent = Color(0xFF6EE7B7),
        scrollSpeed = 106f,
        locationTint = Color(0x32164E63),
        waterShore = Color(0xFF94A3B8),
        waterFoam = Color(0xFFE2E8F0),
        waterShallow = Color(0xFF0891B2),
        waterDeepTop = Color(0xFF155E75),
        waterDeepBottom = Color(0xFF0F172A),
        waterGlint = Color(0xFFCBD5E1),
        cloudBelly = Color(0xFF64748B),
        cloudBody = Color(0xFFE2E8F0),
        cloudCrest = Color(0xFFF8FAFC),
        sunbeamTop = Color(0xFFA7F3D0),
        sunbeamMid = Color(0xFF7DD3FC),
        rimTint = Color(0xFF082F49),
        islandColor = Color(0xFF065F46),
    ),
    EMERALD_LAGOON(
        stageNumber = 5,
        title = "EMERALD LAGOON ATOLL",
        shortLabel = "LAGOON",
        sectorCode = "SECTOR 05 // ATOLL COMMAND",
        bossKind = BossKind.TITAN_BEHEMOTH,
        bgTop = Color(0xFF0E7490),
        bgBottom = Color(0xFF047857),
        gridAccent = Color(0xFF22D3EE),
        scrollSpeed = 110f,
        locationTint = Color(0x280284C7),
        waterShore = Color(0xFFFEF3C7),
        waterFoam = Color(0xFFF0FDFA),
        waterShallow = Color(0xFF22D3EE),
        waterDeepTop = Color(0xFF06B6D4),
        waterDeepBottom = Color(0xFF155E75),
        waterGlint = Color(0xFFFFFFFF),
        cloudBelly = Color(0xFF7DD3FC),
        cloudBody = Color(0xFFF0F9FF),
        cloudCrest = Color(0xFFFFFFFF),
        sunbeamTop = Color(0xFFFFFFFF),
        sunbeamMid = Color(0xFF67E8F9),
        rimTint = Color(0xFF064E3B),
        islandColor = Color(0xFF16A34A),
    ),

    // --- CAMP 2: SUNBURST FURY (5 DISTINCT LOCATIONS) ---
    SAHARA_DUNES(
        stageNumber = 6,
        title = "SAHARA GOLDEN DUNES",
        shortLabel = "DUNES",
        sectorCode = "SECTOR 06 // SAND SEA",
        bossKind = BossKind.VALKYRIE_FORTRESS,
        bgTop = Color(0xFF7C2D12),
        bgBottom = Color(0xFFC2410C),
        gridAccent = Color(0xFFFDBA74),
        scrollSpeed = 104f,
        locationTint = Color(0x14F59E0B),
        waterShore = Color(0xFFFED7AA),
        waterFoam = Color(0xFFCCFBF1),
        waterShallow = Color(0xFF14B8A6),
        waterDeepTop = Color(0xFF0D9488),
        waterDeepBottom = Color(0xFF115E59),
        waterGlint = Color(0xFFE0F2FE),
        cloudBelly = Color(0xFFD6B88D),
        cloudBody = Color(0xFFFFFBEB),
        cloudCrest = Color(0xFFFFFFFF),
        sunbeamTop = Color(0xFFFFFBEB),
        sunbeamMid = Color(0xFFFDE047),
        rimTint = Color(0xFF451A03),
        islandColor = Color(0xFFD97706),
    ),
    RED_ROCK_MESA(
        stageNumber = 7,
        title = "RED ROCK CANYON MESA",
        shortLabel = "MESA",
        sectorCode = "SECTOR 07 // SANDSTONE CLIFFS",
        bossKind = BossKind.SCORPION_SCYTHE,
        bgTop = Color(0xFF7F1D1D),
        bgBottom = Color(0xFFB45309),
        gridAccent = Color(0xFFFB923C),
        scrollSpeed = 108f,
        locationTint = Color(0x30DC2626),
        waterShore = Color(0xFFFCA5A5),
        waterFoam = Color(0xFFFFEDD5),
        waterShallow = Color(0xFF0284C7),
        waterDeepTop = Color(0xFF0369A1),
        waterDeepBottom = Color(0xFF1E293B),
        waterGlint = Color(0xFFFED7AA),
        cloudBelly = Color(0xFFC2826E),
        cloudBody = Color(0xFFFFF7ED),
        cloudCrest = Color(0xFFFFEDD5),
        sunbeamTop = Color(0xFFFDBA74),
        sunbeamMid = Color(0xFFFB7185),
        rimTint = Color(0xFF450A0A),
        islandColor = Color(0xFFB91C1C),
    ),
    MIRAGE_OASIS(
        stageNumber = 8,
        title = "MIRAGE PALM OASIS",
        shortLabel = "OASIS",
        sectorCode = "SECTOR 08 // DESERT SPRING",
        bossKind = BossKind.SPHINX_MONOLITH,
        bgTop = Color(0xFF451A03),
        bgBottom = Color(0xFFB45309),
        gridAccent = Color(0xFF2DD4BF),
        scrollSpeed = 112f,
        locationTint = Color(0x2014B8A6),
        waterShore = Color(0xFFFEF08A),
        waterFoam = Color(0xFFECFDF5),
        waterShallow = Color(0xFF2DD4BF),
        waterDeepTop = Color(0xFF0D9488),
        waterDeepBottom = Color(0xFF064E3B),
        waterGlint = Color(0xFFA7F3D0),
        cloudBelly = Color(0xFFB8C4BB),
        cloudBody = Color(0xFFF0FDFA),
        cloudCrest = Color(0xFFFFFFFF),
        sunbeamTop = Color(0xFFFEF9C3),
        sunbeamMid = Color(0xFF5EEAD4),
        rimTint = Color(0xFF1C1917),
        islandColor = Color(0xFF16A34A),
    ),
    SCORCHED_CANYON(
        stageNumber = 9,
        title = "SCORCHED ORE CANYON",
        shortLabel = "CANYON",
        sectorCode = "SECTOR 09 // REFINERY PASS",
        bossKind = BossKind.SIROCCO_RAIDER,
        bgTop = Color(0xFF292524),
        bgBottom = Color(0xFF78350F),
        gridAccent = Color(0xFFF59E0B),
        scrollSpeed = 116f,
        locationTint = Color(0x3A292524),
        waterShore = Color(0xFF78716C),
        waterFoam = Color(0xFFFDE68A),
        waterShallow = Color(0xFFD97706),
        waterDeepTop = Color(0xFF92400E),
        waterDeepBottom = Color(0xFF292524),
        waterGlint = Color(0xFFFBBF24),
        cloudBelly = Color(0xFF78716C),
        cloudBody = Color(0xFFD6D3D1),
        cloudCrest = Color(0xFFF5F5F4),
        sunbeamTop = Color(0xFFFBBF24),
        sunbeamMid = Color(0xFFEA580C),
        rimTint = Color(0xFF1C1917),
        islandColor = Color(0xFF57534E),
    ),
    SOLAR_FORTRESS(
        stageNumber = 10,
        title = "SOLAR DREADNOUGHT BASE",
        shortLabel = "SOLAR",
        sectorCode = "SECTOR 10 // SUNBURST CITADEL",
        bossKind = BossKind.SUNBURST_DREADNOUGHT,
        bgTop = Color(0xFF713F12),
        bgBottom = Color(0xFFD97706),
        gridAccent = Color(0xFFFEF08A),
        scrollSpeed = 120f,
        locationTint = Color(0x28FACC15),
        waterShore = Color(0xFFFEF08A),
        waterFoam = Color(0xFFFFFFFF),
        waterShallow = Color(0xFF38BDF8),
        waterDeepTop = Color(0xFF0284C7),
        waterDeepBottom = Color(0xFF1E3A8A),
        waterGlint = Color(0xFFFEF9C3),
        cloudBelly = Color(0xFFEAB308),
        cloudBody = Color(0xFFFEFCE8),
        cloudCrest = Color(0xFFFFFFFF),
        sunbeamTop = Color(0xFFFFFFFF),
        sunbeamMid = Color(0xFFFACC15),
        rimTint = Color(0xFF422006),
        islandColor = Color(0xFFA16207),
    ),

    // --- CAMP 3: CRIMSON ECLIPSE (5 DISTINCT LOCATIONS) ---
    OUTER_CALDERA(
        stageNumber = 11,
        title = "OUTER VOLCANIC CALDERA",
        shortLabel = "CALDERA",
        sectorCode = "SECTOR 11 // MAGMA RIDGE",
        bossKind = BossKind.PHANTOM_STALKER,
        bgTop = Color(0xFF1E1B4B),
        bgBottom = Color(0xFF4C1D95),
        gridAccent = Color(0xFFA78BFA),
        scrollSpeed = 115f,
        locationTint = Color(0x2C312E81),
        waterShore = Color(0xFF475569),
        waterFoam = Color(0xFF22D3EE),
        waterShallow = Color(0xFF0E7490),
        waterDeepTop = Color(0xFF1E1B4B),
        waterDeepBottom = Color(0xFF0F172A),
        waterGlint = Color(0xFF38BDF8),
        cloudBelly = Color(0xFF475569),
        cloudBody = Color(0xFFC7D2FE),
        cloudCrest = Color(0xFFEEF2FF),
        sunbeamTop = Color(0xFFA78BFA),
        sunbeamMid = Color(0xFF38BDF8),
        rimTint = Color(0xFF1E1B4B),
        islandColor = Color(0xFF334155),
    ),
    OBSIDIAN_SPIRE(
        stageNumber = 12,
        title = "OBSIDIAN SPIRE FORGE",
        shortLabel = "SPIRE",
        sectorCode = "SECTOR 12 // BASALT SPIRES",
        bossKind = BossKind.CALDERA_WYRM,
        bgTop = Color(0xFF31103F),
        bgBottom = Color(0xFF701A75),
        gridAccent = Color(0xFFE879F9),
        scrollSpeed = 120f,
        locationTint = Color(0x2E701A75),
        waterShore = Color(0xFF581C87),
        waterFoam = Color(0xFFF0ABFC),
        waterShallow = Color(0xFFA21CAF),
        waterDeepTop = Color(0xFF4A044E),
        waterDeepBottom = Color(0xFF1F0626),
        waterGlint = Color(0xFFF5D0FE),
        cloudBelly = Color(0xFF581C87),
        cloudBody = Color(0xFFE9D5FF),
        cloudCrest = Color(0xFFFAF5FF),
        sunbeamTop = Color(0xFFE879F9),
        sunbeamMid = Color(0xFFC084FC),
        rimTint = Color(0xFF2E1065),
        islandColor = Color(0xFF3B0764),
    ),
    PLASMA_FOUNDRY(
        stageNumber = 13,
        title = "SCARLET PLASMA FOUNDRY",
        shortLabel = "FOUNDRY",
        sectorCode = "SECTOR 13 // CORE REHAB",
        bossKind = BossKind.OBSIDIAN_BASTION,
        bgTop = Color(0xFF4C0519),
        bgBottom = Color(0xFF9F1239),
        gridAccent = Color(0xFFFDA4AF),
        scrollSpeed = 125f,
        locationTint = Color(0x269F1239),
        waterShore = Color(0xFF475569),
        waterFoam = Color(0xFFFDA4AF),
        waterShallow = Color(0xFF06B6D4),
        waterDeepTop = Color(0xFF0E7490),
        waterDeepBottom = Color(0xFF164E63),
        waterGlint = Color(0xFF67E8F9),
        cloudBelly = Color(0xFF64748B),
        cloudBody = Color(0xFFFFE4E6),
        cloudCrest = Color(0xFFFFFFFF),
        sunbeamTop = Color(0xFFFB7185),
        sunbeamMid = Color(0xFFE040FB),
        rimTint = Color(0xFF4C0519),
        islandColor = Color(0xFF334155),
    ),
    MAGMA_BRIDGE(
        stageNumber = 14,
        title = "BOILING MAGMA BRIDGE",
        shortLabel = "MAGMA",
        sectorCode = "SECTOR 14 // LAVA CHASM",
        bossKind = BossKind.INFERNO_AEGIS,
        bgTop = Color(0xFF450A0A),
        bgBottom = Color(0xFFBE123C),
        gridAccent = Color(0xFFFF6D00),
        scrollSpeed = 130f,
        locationTint = Color(0x34B91C1C),
        waterShore = Color(0xFF27272A),
        waterFoam = Color(0xFFFFEA00),
        waterShallow = Color(0xFFFF6D00),
        waterDeepTop = Color(0xFFDC2626),
        waterDeepBottom = Color(0xFF7F1D1D),
        waterGlint = Color(0xFFFEF08A),
        cloudBelly = Color(0xFF44403C),
        cloudBody = Color(0xFFFECACA),
        cloudCrest = Color(0xFFFFEDD5),
        sunbeamTop = Color(0xFFFF6D00),
        sunbeamMid = Color(0xFFFB7185),
        rimTint = Color(0xFF2B0505),
        islandColor = Color(0xFF1C1917),
    ),
    OMEGA_CORE(
        stageNumber = 15,
        title = "OMEGA ORBITAL CORE",
        shortLabel = "CORE",
        sectorCode = "SECTOR 15 // CITADEL SUNDOWN",
        bossKind = BossKind.OMEGA_SERAPHIM,
        bgTop = Color(0xFF090D1F),
        bgBottom = Color(0xFF3B0764),
        gridAccent = Color(0xFF38BDF8),
        scrollSpeed = 136f,
        locationTint = Color(0x380F172A),
        waterShore = Color(0xFF334155),
        waterFoam = Color(0xFF38BDF8),
        waterShallow = Color(0xFF6366F1),
        waterDeepTop = Color(0xFF1E1B4B),
        waterDeepBottom = Color(0xFF020617),
        waterGlint = Color(0xFF7DD3FC),
        cloudBelly = Color(0xFF334155),
        cloudBody = Color(0xFFE0F2FE),
        cloudCrest = Color(0xFFFFFFFF),
        sunbeamTop = Color(0xFF38BDF8),
        sunbeamMid = Color(0xFFF43F5E),
        rimTint = Color(0xFF020617),
        islandColor = Color(0xFF1E293B),
    );

    val baseTileType: Int
        get() = when (this) {
            FOREST_COAST, JADE_DELTA, TIMBER_VALLEY, MISTY_CANOPY, EMERALD_LAGOON -> 0
            SAHARA_DUNES, RED_ROCK_MESA, MIRAGE_OASIS, SCORCHED_CANYON, SOLAR_FORTRESS -> 1
            OUTER_CALDERA, OBSIDIAN_SPIRE, PLASMA_FOUNDRY, MAGMA_BRIDGE, OMEGA_CORE -> 2
        }

    /** 0..4 variant index inside this location's parent campaign. */
    val locationIndex: Int
        get() = ordinal % 5

    companion object {
        fun forStage(number: Int): StageTheme {
            val size = entries.size
            val idx = (((number - 1) % size) + size) % size
            return entries[idx]
        }
    }
}

enum class GraphicsQuality(val id: String, val label: String) {
    LOW("LOW", "LOW"),
    MEDIUM("MEDIUM", "MED"),
    HIGH("HIGH", "HIGH"),
    ULTRA("ULTRA", "ULTRA");

    companion object {
        fun fromId(id: String): GraphicsQuality = entries.firstOrNull { it.id == id } ?: ULTRA
    }
}

data class GraphicsSettings(
    val quality: GraphicsQuality = GraphicsQuality.ULTRA,
    val dynamicShadows: Boolean = true,
    val waterReflections: Boolean = true,
    val glowEffects: Boolean = true,
    val weatherDensity: Boolean = true,
    val particleDensity: Boolean = true,
    val screenDistortion: Boolean = true,
    val bloomLighting: Boolean = true,
) {
    companion object {
        fun preset(quality: GraphicsQuality): GraphicsSettings = when (quality) {
            GraphicsQuality.LOW -> GraphicsSettings(
                quality = GraphicsQuality.LOW,
                dynamicShadows = false,
                waterReflections = false,
                glowEffects = false,
                weatherDensity = false,
                particleDensity = false,
                screenDistortion = false,
                bloomLighting = false,
            )
            GraphicsQuality.MEDIUM -> GraphicsSettings(
                quality = GraphicsQuality.MEDIUM,
                dynamicShadows = true,
                waterReflections = false,
                glowEffects = false,
                weatherDensity = true,
                particleDensity = true,
                screenDistortion = false,
                bloomLighting = false,
            )
            GraphicsQuality.HIGH -> GraphicsSettings(
                quality = GraphicsQuality.HIGH,
                dynamicShadows = true,
                waterReflections = true,
                glowEffects = true,
                weatherDensity = false,
                particleDensity = true,
                screenDistortion = true,
                bloomLighting = true,
            )
            GraphicsQuality.ULTRA -> GraphicsSettings(
                quality = GraphicsQuality.ULTRA,
                dynamicShadows = true,
                waterReflections = true,
                glowEffects = true,
                weatherDensity = true,
                particleDensity = true,
                screenDistortion = true,
                bloomLighting = true,
            )
        }
    }
}

data class SoundSettings(
    val spatialAudio: Boolean = true,
    val synthReverb: Boolean = true,
    val bassBoost: Boolean = true,
)

enum class CampaignPack(
    val id: String,
    val number: Int,
    val title: String,
    val shortLabel: String,
    val subtitle: String,
    val storyTitle: String,
    val storySummary: String,
    val tacticalBriefing: String,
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
        subtitle = "1,000-STAGE JUNGLE & DELTA FRONT",
        storyTitle = "SILENCING THE CANOPY SYNDICATE",
        storySummary = "Rogue hydro-barons have seized the Emerald Basin across five coastal, delta, valley, cloud-canopy, and lagoon theaters.",
        tacticalBriefing = "Sweep amphibious barges across five lush locations and dismantle ten jungle-forged dreadnoughts.",
        primaryTheme = StageTheme.FOREST_COAST,
        accentColor = Color(0xFF4ADE80),
        speedFactor = 1.00f,
        hpFactor = 1.00f,
    ),
    SUNBURST_FURY(
        id = "SUNBURST_FURY",
        number = 2,
        title = "OP: DESERT FURY",
        shortLabel = "DESERT",
        subtitle = "1,000-STAGE SAHARA CANYON RAID",
        storyTitle = "BREAKTHROUGH AT SUNBURST MESA",
        storySummary = "The Iron Mirage Armada blockades five arid fronts from golden dunes and red rock mesas to oasis springs, ore canyons, and solar forts.",
        tacticalBriefing = "Pierce convoy corridors across five desert locations and topple ten warlord flagships.",
        primaryTheme = StageTheme.SAHARA_DUNES,
        accentColor = Color(0xFFFBBF24),
        speedFactor = 1.10f,
        hpFactor = 1.18f,
    ),
    CRIMSON_ECLIPSE(
        id = "CRIMSON_ECLIPSE",
        number = 3,
        title = "OP: CRIMSON ECLIPSE",
        shortLabel = "CITADEL",
        subtitle = "1,000-STAGE MAGMA CITADEL SIEGE",
        storyTitle = "DESCENT INTO THE SCARLET CALDERA",
        storySummary = "Inside the volcanic Citadel, the Eclipse Directorate commands five fortified zones from outer calderas and basalt spires to the orbital core.",
        tacticalBriefing = "Thread high-contrast barrages across five volcanic locations and defeat ten Eclipse dreadnoughts.",
        primaryTheme = StageTheme.OUTER_CALDERA,
        accentColor = Color(0xFFFB7185),
        speedFactor = 1.20f,
        hpFactor = 1.35f,
    );

    fun exclusiveThemes(): List<StageTheme> = when (this) {
        VERDANT_SHIELD -> StageTheme.entries.subList(0, 5)
        SUNBURST_FURY -> StageTheme.entries.subList(5, 10)
        CRIMSON_ECLIPSE -> StageTheme.entries.subList(10, 15)
    }

    fun themeForStage(stageNumber: Int): StageTheme {
        val s = stageNumber.coerceIn(1, STAGES_PER_CAMPAIGN)
        val themes = exclusiveThemes()
        return themes[(s - 1) % themes.size]
    }

    fun exclusiveBosses(): List<BossKind> = when (this) {
        VERDANT_SHIELD -> listOf(
            BossKind.POSEIDON_DREADNOUGHT,
            BossKind.CANOPY_WYVERN,
            BossKind.DELTA_HYDRA,
            BossKind.TIMBER_COLOSSUS,
            BossKind.TITAN_BEHEMOTH,
            BossKind.EMERALD_TEMPEST,
            BossKind.VINE_GOLIATH,
            BossKind.HYDRO_STALKER,
            BossKind.JUNGLE_BASTION,
            BossKind.VERDANT_LEVIATHAN,
        )
        SUNBURST_FURY -> listOf(
            BossKind.VALKYRIE_FORTRESS,
            BossKind.SCORPION_SCYTHE,
            BossKind.SPHINX_MONOLITH,
            BossKind.SIROCCO_RAIDER,
            BossKind.SUNBURST_DREADNOUGHT,
            BossKind.SOLAR_VANGUARD,
            BossKind.DUNE_SCARAB,
            BossKind.MIRAGE_STRIKER,
            BossKind.SAHARA_MONOLITH,
            BossKind.SOLAR_TYRANT,
        )
        CRIMSON_ECLIPSE -> listOf(
            BossKind.PHANTOM_STALKER,
            BossKind.CALDERA_WYRM,
            BossKind.OBSIDIAN_BASTION,
            BossKind.INFERNO_AEGIS,
            BossKind.OMEGA_SERAPHIM,
            BossKind.ECLIPSE_OVERLORD,
            BossKind.MAGMA_DRAKE,
            BossKind.PLASMA_SENTINEL,
            BossKind.BASTION_OVERLORD,
            BossKind.ECLIPSE_JUGGERNAUT,
        )
    }

    fun bossForStage(stageNumber: Int): BossKind {
        val s = stageNumber.coerceIn(1, STAGES_PER_CAMPAIGN)
        val roster = exclusiveBosses()
        return roster[(s - 1) % roster.size]
    }

    fun stageTitle(stageNumber: Int): String {
        val s = stageNumber.coerceIn(1, STAGES_PER_CAMPAIGN)
        val chapters = when (this) {
            VERDANT_SHIELD -> FOREST_CHAPTERS
            SUNBURST_FURY -> DESERT_CHAPTERS
            CRIMSON_ECLIPSE -> CITADEL_CHAPTERS
        }
        val chapterIdx = ((s - 1) / 100).coerceIn(0, chapters.lastIndex)
        val sub = ((s - 1) % 100) + 1
        return if (sub % 10 == 0) {
            "${chapters[chapterIdx]} • BOSS $sub"
        } else {
            "${chapters[chapterIdx]} • $sub"
        }
    }

    companion object {
        const val STAGES_PER_CAMPAIGN = 1000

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

    // --- 50 NEW UNIQUE ENEMIES ---
    // Verdant Shield / Forest (17 new)
    FOREST_WASP_DART(baseHp = 4, scoreValue = 300, radius = 12f, spriteWidth = 32f, spriteHeight = 32f),
    FOREST_VINE_SPINNER(baseHp = 8, scoreValue = 520, radius = 15f, spriteWidth = 36f, spriteHeight = 36f),
    FOREST_MOSS_MORTAR(baseHp = 22, scoreValue = 1200, radius = 18f, spriteWidth = 42f, spriteHeight = 42f, isGroundOrNaval = true),
    FOREST_FERN_GLIDER(baseHp = 6, scoreValue = 420, radius = 14f, spriteWidth = 38f, spriteHeight = 34f),
    FOREST_SWAMP_SKIMMER(baseHp = 16, scoreValue = 980, radius = 17f, spriteWidth = 40f, spriteHeight = 56f, isGroundOrNaval = true),
    FOREST_CANOPY_SNIPER(baseHp = 11, scoreValue = 760, radius = 15f, spriteWidth = 38f, spriteHeight = 38f, isAcePilot = true),
    FOREST_BRAMBLE_BOMBER(baseHp = 36, scoreValue = 2100, radius = 26f, spriteWidth = 68f, spriteHeight = 58f, isHeavyBomber = true),
    FOREST_HORNET_SWARMER(baseHp = 5, scoreValue = 340, radius = 13f, spriteWidth = 34f, spriteHeight = 34f),
    FOREST_MANTIS_INTERCEPTOR(baseHp = 10, scoreValue = 680, radius = 15f, spriteWidth = 38f, spriteHeight = 38f),
    FOREST_SPORE_CARRIER(baseHp = 19, scoreValue = 1150, radius = 20f, spriteWidth = 48f, spriteHeight = 48f, isHeavyBomber = true),
    FOREST_IRONBARK_TANK(baseHp = 28, scoreValue = 1650, radius = 20f, spriteWidth = 44f, spriteHeight = 44f, isGroundOrNaval = true),
    FOREST_RAPTOR_CHOPPER(baseHp = 16, scoreValue = 1020, radius = 19f, spriteWidth = 48f, spriteHeight = 48f, isChopperType = true),
    FOREST_TORRENT_GUNBOAT(baseHp = 40, scoreValue = 2450, radius = 24f, spriteWidth = 54f, spriteHeight = 82f, isGroundOrNaval = true),
    FOREST_BLIGHT_VALKYRIE(baseHp = 15, scoreValue = 1280, radius = 16f, spriteWidth = 40f, spriteHeight = 40f, isAcePilot = true),
    FOREST_TEMPEST_DRONE(baseHp = 7, scoreValue = 480, radius = 14f, spriteWidth = 34f, spriteHeight = 34f),
    FOREST_APEX_REAPER(baseHp = 21, scoreValue = 1720, radius = 17f, spriteWidth = 44f, spriteHeight = 44f, isAcePilot = true),
    FOREST_EMERALD_AEGIS(baseHp = 32, scoreValue = 1950, radius = 22f, spriteWidth = 52f, spriteHeight = 52f, isChopperType = true),

    // Sunburst Fury / Desert (17 new)
    DESERT_MIRAGE_JET(baseHp = 9, scoreValue = 690, radius = 14f, spriteWidth = 36f, spriteHeight = 36f),
    DESERT_SAND_VIPER(baseHp = 6, scoreValue = 460, radius = 13f, spriteWidth = 36f, spriteHeight = 34f),
    DESERT_DUNE_BUGGY(baseHp = 11, scoreValue = 720, radius = 15f, spriteWidth = 34f, spriteHeight = 36f, isGroundOrNaval = true),
    DESERT_SCORPION_CHOPPER(baseHp = 18, scoreValue = 1120, radius = 19f, spriteWidth = 48f, spriteHeight = 48f, isChopperType = true),
    DESERT_SCARAB_MINELAYER(baseHp = 24, scoreValue = 1420, radius = 21f, spriteWidth = 50f, spriteHeight = 46f, isHeavyBomber = true),
    DESERT_SOLAR_LANCER(baseHp = 13, scoreValue = 920, radius = 15f, spriteWidth = 40f, spriteHeight = 40f, isAcePilot = true),
    DESERT_SIROCCO_GLIDER(baseHp = 8, scoreValue = 540, radius = 15f, spriteWidth = 40f, spriteHeight = 36f),
    DESERT_PYRAMID_BARGE(baseHp = 48, scoreValue = 3100, radius = 27f, spriteWidth = 60f, spriteHeight = 88f, isGroundOrNaval = true),
    DESERT_NOMAD_ACE(baseHp = 20, scoreValue = 1600, radius = 17f, spriteWidth = 42f, spriteHeight = 42f, isAcePilot = true),
    DESERT_HEATWAVE_DRONE(baseHp = 7, scoreValue = 490, radius = 14f, spriteWidth = 34f, spriteHeight = 34f),
    DESERT_CANYON_ARTILLERY(baseHp = 30, scoreValue = 1780, radius = 21f, spriteWidth = 44f, spriteHeight = 46f, isGroundOrNaval = true),
    DESERT_FALCON_STRIKER(baseHp = 12, scoreValue = 820, radius = 15f, spriteWidth = 38f, spriteHeight = 38f),
    DESERT_OBELISK_FRIGATE(baseHp = 52, scoreValue = 3350, radius = 27f, spriteWidth = 60f, spriteHeight = 90f, isGroundOrNaval = true),
    DESERT_JACKAL_HOUND(baseHp = 6, scoreValue = 510, radius = 13f, spriteWidth = 34f, spriteHeight = 34f),
    DESERT_SPHINX_BOMBER(baseHp = 44, scoreValue = 2650, radius = 29f, spriteWidth = 74f, spriteHeight = 62f, isHeavyBomber = true),
    DESERT_DUST_PHANTOM(baseHp = 14, scoreValue = 1100, radius = 15f, spriteWidth = 38f, spriteHeight = 38f, isAcePilot = true),
    DESERT_SUNFORGE_TITAN(baseHp = 34, scoreValue = 2050, radius = 22f, spriteWidth = 54f, spriteHeight = 52f, isChopperType = true),

    // Crimson Eclipse / Citadel (16 new)
    CITADEL_VOID_WISP(baseHp = 9, scoreValue = 720, radius = 13f, spriteWidth = 34f, spriteHeight = 34f),
    CITADEL_EMBER_SHRIKE(baseHp = 10, scoreValue = 760, radius = 15f, spriteWidth = 38f, spriteHeight = 38f),
    CITADEL_ASH_VALKYRIE(baseHp = 19, scoreValue = 1560, radius = 17f, spriteWidth = 42f, spriteHeight = 42f, isAcePilot = true),
    CITADEL_BASALT_ARTILLERY(baseHp = 34, scoreValue = 2120, radius = 22f, spriteWidth = 48f, spriteHeight = 48f, isGroundOrNaval = true),
    CITADEL_ONYX_CHOPPER(baseHp = 22, scoreValue = 1380, radius = 20f, spriteWidth = 50f, spriteHeight = 50f, isChopperType = true),
    CITADEL_FURNACE_BOMBER(baseHp = 46, scoreValue = 2950, radius = 29f, spriteWidth = 74f, spriteHeight = 64f, isHeavyBomber = true),
    CITADEL_RIFT_LANCER(baseHp = 16, scoreValue = 1220, radius = 16f, spriteWidth = 40f, spriteHeight = 40f, isAcePilot = true),
    CITADEL_CINDER_MINELAYER(baseHp = 26, scoreValue = 1580, radius = 21f, spriteWidth = 50f, spriteHeight = 46f, isHeavyBomber = true),
    CITADEL_SHADOW_REAPER(baseHp = 22, scoreValue = 1860, radius = 17f, spriteWidth = 44f, spriteHeight = 44f, isAcePilot = true),
    CITADEL_MAGMA_LEVIATHAN(baseHp = 64, scoreValue = 4200, radius = 30f, spriteWidth = 68f, spriteHeight = 100f, isGroundOrNaval = true),
    CITADEL_PRISM_ORB(baseHp = 14, scoreValue = 980, radius = 15f, spriteWidth = 36f, spriteHeight = 36f),
    CITADEL_DOOM_LOCUST(baseHp = 8, scoreValue = 590, radius = 14f, spriteWidth = 36f, spriteHeight = 34f),
    CITADEL_PULSE_SENTINEL(baseHp = 24, scoreValue = 1480, radius = 20f, spriteWidth = 46f, spriteHeight = 46f, isChopperType = true),
    CITADEL_SCARLET_SERAPH(baseHp = 25, scoreValue = 2150, radius = 18f, spriteWidth = 46f, spriteHeight = 44f, isAcePilot = true),
    CITADEL_OBSIDIAN_TANK(baseHp = 38, scoreValue = 2380, radius = 22f, spriteWidth = 48f, spriteHeight = 50f, isGroundOrNaval = true),
    CITADEL_ECLIPSE_DREADWING(baseHp = 52, scoreValue = 3450, radius = 30f, spriteWidth = 76f, spriteHeight = 64f, isHeavyBomber = true),

    // --- 6 GALAGA-STYLE FORMATION ALIENS (VARYING DIFFICULTIES) ---
    GALAGA_BEE_SCOUT(baseHp = 3, scoreValue = 320, radius = 13f, spriteWidth = 34f, spriteHeight = 32f),
    GALAGA_BEE_LANCER(baseHp = 6, scoreValue = 540, radius = 14f, spriteWidth = 36f, spriteHeight = 34f),
    GALAGA_BUTTERFLY_SWOOP(baseHp = 9, scoreValue = 780, radius = 15f, spriteWidth = 40f, spriteHeight = 36f),
    GALAGA_BUTTERFLY_ELITE(baseHp = 15, scoreValue = 1260, radius = 16f, spriteWidth = 42f, spriteHeight = 38f, isAcePilot = true),
    GALAGA_BOSS_GUARD(baseHp = 28, scoreValue = 2250, radius = 20f, spriteWidth = 50f, spriteHeight = 46f, isHeavyBomber = true),
    GALAGA_BOSS_EMPEROR(baseHp = 48, scoreValue = 3900, radius = 24f, spriteWidth = 58f, spriteHeight = 52f, isHeavyBomber = true),
}

enum class BossRarity {
    STANDARD,
    RARE,
    SECRET,
}

enum class BossKind(
    val bossName: String,
    val subtitle: String,
    val maxHp: Int,
    val scoreValue: Int,
    val width: Float,
    val height: Float,
    private val campNumber: Int,
    val rarity: BossRarity = BossRarity.STANDARD,
) {
    // --- CAMP 1: VERDANT SHIELD EXCLUSIVE BOSSES (6) ---
    POSEIDON_DREADNOUGHT(
        bossName = "POSEIDON DREADNOUGHT",
        subtitle = "AMPHIBIOUS SKY-CARRIER MK-IV",
        maxHp = 820,
        scoreValue = 25000,
        width = 216f,
        height = 148f,
        campNumber = 1,
    ),
    CANOPY_WYVERN(
        bossName = "CANOPY WYVERN",
        subtitle = "JUNGLE TILT-ROTOR GUNSHIP",
        maxHp = 960,
        scoreValue = 32000,
        width = 224f,
        height = 142f,
        campNumber = 1,
    ),
    DELTA_HYDRA(
        bossName = "DELTA HYDRA",
        subtitle = "TRI-HULL RIVER MONITOR",
        maxHp = 1080,
        scoreValue = 38000,
        width = 228f,
        height = 152f,
        campNumber = 1,
    ),
    TIMBER_COLOSSUS(
        bossName = "TIMBER COLOSSUS",
        subtitle = "ARMORED CANOPY AIRSHIP",
        maxHp = 1180,
        scoreValue = 44000,
        width = 232f,
        height = 148f,
        campNumber = 1,
    ),
    TITAN_BEHEMOTH(
        bossName = "TITAN BEHEMOTH",
        subtitle = "HEAVY ARMORED SIEGE FORTRESS",
        maxHp = 1350,
        scoreValue = 55000,
        width = 240f,
        height = 152f,
        campNumber = 1,
    ),
    EMERALD_TEMPEST(
        bossName = "EMERALD TEMPEST",
        subtitle = "VERDANT APEX COMMAND CARRIER",
        maxHp = 1460,
        scoreValue = 64000,
        width = 242f,
        height = 160f,
        campNumber = 1,
    ),
    VINE_GOLIATH(
        bossName = "VINE GOLIATH",
        subtitle = "TENTACLE JUNGLE MECH",
        maxHp = 1520,
        scoreValue = 72000,
        width = 236f,
        height = 154f,
        campNumber = 1,
    ),
    HYDRO_STALKER(
        bossName = "HYDRO STALKER",
        subtitle = "AMPHIBIOUS SUB-CARRIER",
        maxHp = 1600,
        scoreValue = 78000,
        width = 238f,
        height = 152f,
        campNumber = 1,
    ),
    JUNGLE_BASTION(
        bossName = "JUNGLE BASTION",
        subtitle = "FOREST ARTILLERY FORTRESS",
        maxHp = 1680,
        scoreValue = 84000,
        width = 242f,
        height = 158f,
        campNumber = 1,
    ),
    VERDANT_LEVIATHAN(
        bossName = "VERDANT LEVIATHAN",
        subtitle = "CANOPY DRAGON SUPREMACY",
        maxHp = 1850,
        scoreValue = 95000,
        width = 246f,
        height = 164f,
        campNumber = 1,
    ),

    // --- CAMP 2: SUNBURST FURY EXCLUSIVE BOSSES (10) ---
    VALKYRIE_FORTRESS(
        bossName = "VALKYRIE B-99",
        subtitle = "SUPERSONIC STEALTH FLYING WING",
        maxHp = 1150,
        scoreValue = 40000,
        width = 236f,
        height = 140f,
        campNumber = 2,
    ),
    SCORPION_SCYTHE(
        bossName = "SCORPION SCYTHE",
        subtitle = "TWIN-PINCER DUNE STRIKER",
        maxHp = 1240,
        scoreValue = 46000,
        width = 232f,
        height = 154f,
        campNumber = 2,
    ),
    SPHINX_MONOLITH(
        bossName = "SPHINX MONOLITH",
        subtitle = "FLOATING OBELISK CITADEL",
        maxHp = 1380,
        scoreValue = 54000,
        width = 226f,
        height = 158f,
        campNumber = 2,
    ),
    SIROCCO_RAIDER(
        bossName = "SIROCCO RAIDER",
        subtitle = "SANDSTORM VARIABLE BOMBER",
        maxHp = 1310,
        scoreValue = 51000,
        width = 236f,
        height = 144f,
        campNumber = 2,
    ),
    SUNBURST_DREADNOUGHT(
        bossName = "SUNBURST DREADNOUGHT",
        subtitle = "MIRAGE REFINERY SKY-RIG",
        maxHp = 1540,
        scoreValue = 68000,
        width = 244f,
        height = 162f,
        campNumber = 2,
    ),
    SOLAR_VANGUARD(
        bossName = "SOLAR VANGUARD",
        subtitle = "SUNBURST FLAGSHIP COMMANDER",
        maxHp = 1780,
        scoreValue = 85000,
        width = 248f,
        height = 170f,
        campNumber = 2,
    ),
    DUNE_SCARAB(
        bossName = "DUNE SCARAB",
        subtitle = "SAHARA ARMORED WALKER",
        maxHp = 1620,
        scoreValue = 75000,
        width = 238f,
        height = 152f,
        campNumber = 2,
    ),
    MIRAGE_STRIKER(
        bossName = "MIRAGE STRIKER",
        subtitle = "STEALTH HOLOGRAPHIC JET",
        maxHp = 1700,
        scoreValue = 82000,
        width = 240f,
        height = 146f,
        campNumber = 2,
    ),
    SAHARA_MONOLITH(
        bossName = "SAHARA MONOLITH",
        subtitle = "ANCIENT RUIN SUPER-STRUCTURE",
        maxHp = 1800,
        scoreValue = 90000,
        width = 242f,
        height = 160f,
        campNumber = 2,
    ),
    SOLAR_TYRANT(
        bossName = "SOLAR TYRANT",
        subtitle = "SUNBURST SOLAR COMMANDER",
        maxHp = 1920,
        scoreValue = 99000,
        width = 248f,
        height = 168f,
        campNumber = 2,
    ),

    // --- CAMP 3: CRIMSON ECLIPSE EXCLUSIVE BOSSES (10) ---
    PHANTOM_STALKER(
        bossName = "PHANTOM STALKER",
        subtitle = "ECLIPSE STEALTH INTERCEPTOR CARRIER",
        maxHp = 1280,
        scoreValue = 50000,
        width = 224f,
        height = 136f,
        campNumber = 3,
    ),
    CALDERA_WYRM(
        bossName = "CALDERA WYRM",
        subtitle = "ARTICULATED MAGMA CRUISER",
        maxHp = 1480,
        scoreValue = 60000,
        width = 234f,
        height = 160f,
        campNumber = 3,
    ),
    OBSIDIAN_BASTION(
        bossName = "OBSIDIAN BASTION",
        subtitle = "HEAVY REACTOR PLATFORM",
        maxHp = 1600,
        scoreValue = 69000,
        width = 242f,
        height = 156f,
        campNumber = 3,
    ),
    INFERNO_AEGIS(
        bossName = "INFERNO AEGIS",
        subtitle = "CRIMSON PRISM BATTLESHIP",
        maxHp = 1720,
        scoreValue = 78000,
        width = 240f,
        height = 164f,
        campNumber = 3,
    ),
    OMEGA_SERAPHIM(
        bossName = "OMEGA SERAPHIM",
        subtitle = "ORBITAL DRAGON BATTLESHIP",
        maxHp = 1820,
        scoreValue = 86000,
        width = 232f,
        height = 164f,
        campNumber = 3,
    ),
    ECLIPSE_OVERLORD(
        bossName = "ECLIPSE OVERLORD",
        subtitle = "CITADEL CORE SUPERWEAPON",
        maxHp = 1960,
        scoreValue = 98000,
        width = 250f,
        height = 172f,
        campNumber = 3,
    ),
    MAGMA_DRAKE(
        bossName = "MAGMA DRAKE",
        subtitle = "MOLTEN VOLCANIC DRAGON",
        maxHp = 1750,
        scoreValue = 81000,
        width = 240f,
        height = 162f,
        campNumber = 3,
    ),
    PLASMA_SENTINEL(
        bossName = "PLASMA SENTINEL",
        subtitle = "ORBITAL LASER PLATFORM",
        maxHp = 1840,
        scoreValue = 88000,
        width = 242f,
        height = 160f,
        campNumber = 3,
    ),
    BASTION_OVERLORD(
        bossName = "BASTION OVERLORD",
        subtitle = "CITADEL TITAN COMMANDER",
        maxHp = 1940,
        scoreValue = 96000,
        width = 246f,
        height = 166f,
        campNumber = 3,
    ),
    ECLIPSE_JUGGERNAUT(
        bossName = "ECLIPSE JUGGERNAUT",
        subtitle = "SUPREME DOOMSDAY CORE",
        maxHp = 2100,
        scoreValue = 110000,
        width = 252f,
        height = 176f,
        campNumber = 3,
    ),

    // --- RARE & SECRET RANDOM ENCOUNTER BOSSES (4) ---
    CRIMSON_VALKYRIE_X(
        bossName = "CRIMSON VALKYRIE-X",
        subtitle = "RARE // SUPERSONIC INTERCEPTOR",
        maxHp = 1320,
        scoreValue = 72000,
        width = 236f,
        height = 148f,
        campNumber = 0,
        rarity = BossRarity.RARE,
    ),
    ABYSSAL_HYDRA_APEX(
        bossName = "ABYSSAL HYDRA APEX",
        subtitle = "RARE // TRI-CORE LEVIATHAN",
        maxHp = 1480,
        scoreValue = 82000,
        width = 244f,
        height = 158f,
        campNumber = 0,
        rarity = BossRarity.RARE,
    ),
    VOID_SOVEREIGN(
        bossName = "VOID SOVEREIGN",
        subtitle = "SECRET // QUANTUM SINGULARITY",
        maxHp = 1660,
        scoreValue = 125000,
        width = 248f,
        height = 166f,
        campNumber = 0,
        rarity = BossRarity.SECRET,
    ),
    CHRONO_SERAPH(
        bossName = "CHRONO SERAPH",
        subtitle = "SECRET // CELESTIAL HYPER-FRAME",
        maxHp = 1780,
        scoreValue = 145000,
        width = 250f,
        height = 170f,
        campNumber = 0,
        rarity = BossRarity.SECRET,
    );

    val campOwner: CampaignPack?
        get() = if (campNumber in 1..3) CampaignPack.fromNumber(campNumber) else null

    companion object {
        val standardBosses: List<BossKind> by lazy { entries.filter { it.rarity == BossRarity.STANDARD } }
        val rareBosses: List<BossKind> by lazy { entries.filter { it.rarity == BossRarity.RARE } }
        val secretBosses: List<BossKind> by lazy { entries.filter { it.rarity == BossRarity.SECRET } }
    }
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
    var visible: Boolean = true,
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
    FIGURE_EIGHT,
    BOOMERANG_DIVE,
    TELEPORT_BLINK,
    BURST_DASH,
    ZIGZAG_STRAFE,
    PINCER_FLANK,
    KAMIKAZE_LOCK,
    OSCILLATING_WALL,
    SNIPER_PAUSE,
    ORBIT_SPIRAL,
    MINE_LAYER,
    CORKSCREW_DIVE,
    STEALTH_FADE,
    MORTAR_LOB,
    EMP_PULSE,
    SIDE_SWEEP,
    TWIN_SYNC,
    REAR_AMBUSH,
    GALAGA_LOOP_ENTRY,
    GALAGA_GRID_HOVER,
    GALAGA_SWOOP_DIVE,
    GALAGA_ARC_CHALLENGE,
}

data class PlayerState(
    val x: Float = WORLD_WIDTH * 0.5f,
    val y: Float = WORLD_HEIGHT * 0.80f,
    val lives: Int = INITIAL_LIVES,
    val bombs: Int = 3,
    val powerLevel: Int = 1,
    val powerDecayTimer: Float = 0f,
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
    val rarity: BossRarity = BossRarity.STANDARD,
    var anchorX: Float = x,
    var stateTimer: Float = 0f,
    var alpha: Float = 1f,
    var anchorY: Float = 110f,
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
    var isGrazed: Boolean = false,
    var accel: Float = 0f,
    var turnRate: Float = 0f,
    val maxSpeed: Float = 440f,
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
    val isSmoke: Boolean = false,
    val isStreak: Boolean = false,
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
    var visible: Boolean = true,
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
    val stageLengthClass: StageLengthClass = StageLengthClass.STANDARD,
    val activeSetPieceBanner: String? = null,
    val trainingDrill: TrainingDrill = TrainingDrill.WAVE_PACING,
    val endlessWave: Int = 1,
    val endlessLoop: Int = 1,
    val jetType: JetType = JetType.EAGLE,
    val score: Int = 0,
    val topScore: Int = 50000,
    val combatScore: Int = 0,
    val medalScore: Int = 0,
    val cancelBonusScore: Int = 0,
    val grazeCount: Int = 0,
    val grazeBonusScore: Int = 0,
    val clearBonusScore: Int = 0,
    val dpsEstimate: Int = 0,
    val comboCount: Int = 0,
    val maxCombo: Int = 0,
    val comboTimeFraction: Float = 0f,
    val pilotRank: String = "C",
    val lives: Int = INITIAL_LIVES,
    val bombs: Int = 3,
    val powerLevel: Int = 1,
    val powerRemainingSec: Int = 0,
    val powerTimerFraction: Float = 0f,
    val shield: Int = 3,
    val maxShield: Int = 3,
    val shieldRegenFraction: Float = 1f,
    val bossName: String? = null,
    val bossSubtitle: String? = null,
    val bossRarity: BossRarity = BossRarity.STANDARD,
    val bossHpFraction: Float = 0f,
    val bossPhase: Int = 1,
    val stageProgress: Float = 0f,
    val enemiesDestroyed: Int = 0,
    val medalsCollected: Int = 0,
    val bombsUsed: Int = 0,
    val specialsUsed: Int = 0,
    val bossesDefeated: Int = 0,
    val rareEnemiesDefeated: Int = 0,
    val secretEnemiesDefeated: Int = 0,
    val turretsDestroyed: Int = 0,
    val maxPowerReachedCount: Int = 0,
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
