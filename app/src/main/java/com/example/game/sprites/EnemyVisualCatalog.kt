package com.example.game.sprites

import androidx.compose.ui.graphics.Color
import com.example.game.model.EnemyKind

enum class EnemySilhouette {
    SCOUT,
    INTERCEPTOR,
    CHOPPER,
    BOMBER,
    CRUISER,
    ACE,
    GALAGA_BEE,
    GALAGA_BUTTERFLY,
    GALAGA_BOSS_BUG,
}

enum class EnemyOverlayKind {
    NONE,
    SHIELD_ARC,
    EMP_RING,
    SNIPER_SIGHT,
    MINE_PODS,
    STEALTH_SHIMMER,
    PRISM_CORE,
    TWIN_PODS,
    ARTILLERY_BARREL,
    GALAGA_TRACTOR,
}

data class EnemyVisualSpec(
    val silhouette: EnemySilhouette,
    val tintArgb: Int, // 0 = no tint (original sprite)
    val thrusterOuter: Color,
    val thrusterCore: Color,
    val overlay: EnemyOverlayKind = EnemyOverlayKind.NONE,
    val hasTwinJets: Boolean = false,
    val isNavalWake: Boolean = false,
    val isSandDust: Boolean = false,
    val hasTurret: Boolean = false,
)

object EnemyVisualCatalog {

    private val defaultThrusterOuter = Color(0xFFFF6D00)
    private val defaultThrusterCore = Color(0xFFFFEA00)
    private val plasmaOuter = Color(0xFFE040FB)
    private val cyanCore = Color(0xFF18FFFF)
    private val emeraldOuter = Color(0xFF00E676)
    private val crimsonOuter = Color(0xFFFF1744)
    private val amberOuter = Color(0xFFFFAB00)
    private val cobaltOuter = Color(0xFF2979FF)
    private val iceCore = Color(0xFFE0F7FA)

    private val specs: Map<EnemyKind, EnemyVisualSpec> = mapOf(
        // Original 9 (preserve original untouched liveries)
        EnemyKind.FOREST_SCOUT to EnemyVisualSpec(EnemySilhouette.SCOUT, 0, defaultThrusterOuter, defaultThrusterCore),
        EnemyKind.FOREST_CANOPY_CHOPPER to EnemyVisualSpec(EnemySilhouette.CHOPPER, 0, emeraldOuter, iceCore),
        EnemyKind.FOREST_RIVER_BARGE to EnemyVisualSpec(EnemySilhouette.CRUISER, 0, defaultThrusterOuter, defaultThrusterCore, isNavalWake = true, hasTurret = true),
        EnemyKind.DESERT_INTERCEPTOR to EnemyVisualSpec(EnemySilhouette.INTERCEPTOR, 0, plasmaOuter, cyanCore, hasTwinJets = true),
        EnemyKind.DESERT_STRATA_BOMBER to EnemyVisualSpec(EnemySilhouette.BOMBER, 0, defaultThrusterOuter, defaultThrusterCore),
        EnemyKind.DESERT_HALFTRAK to EnemyVisualSpec(EnemySilhouette.CRUISER, 0, amberOuter, defaultThrusterCore, isSandDust = true, hasTurret = true),
        EnemyKind.CITADEL_STALKER_ACE to EnemyVisualSpec(EnemySilhouette.ACE, 0, defaultThrusterOuter, cyanCore, hasTwinJets = true),
        EnemyKind.CITADEL_MAGMA_DRONE to EnemyVisualSpec(EnemySilhouette.SCOUT, 0, defaultThrusterOuter, defaultThrusterCore),
        EnemyKind.CITADEL_BASTION_CRUISER to EnemyVisualSpec(EnemySilhouette.CRUISER, 0, crimsonOuter, defaultThrusterCore, isNavalWake = true, hasTurret = true),

        // 17 New Verdant Shield / Forest Enemies
        EnemyKind.FOREST_WASP_DART to EnemyVisualSpec(EnemySilhouette.SCOUT, 0xFFA3E635.toInt(), emeraldOuter, defaultThrusterCore),
        EnemyKind.FOREST_VINE_SPINNER to EnemyVisualSpec(EnemySilhouette.INTERCEPTOR, 0xFF34D399.toInt(), emeraldOuter, cyanCore, EnemyOverlayKind.PRISM_CORE),
        EnemyKind.FOREST_MOSS_MORTAR to EnemyVisualSpec(EnemySilhouette.CRUISER, 0xFF4D7C0F.toInt(), amberOuter, defaultThrusterCore, EnemyOverlayKind.ARTILLERY_BARREL, isSandDust = true, hasTurret = true),
        EnemyKind.FOREST_FERN_GLIDER to EnemyVisualSpec(EnemySilhouette.INTERCEPTOR, 0xFF2DD4BF.toInt(), cyanCore, iceCore, hasTwinJets = true),
        EnemyKind.FOREST_SWAMP_SKIMMER to EnemyVisualSpec(EnemySilhouette.CRUISER, 0xFF0F766E.toInt(), emeraldOuter, cyanCore, isNavalWake = true, hasTurret = true),
        EnemyKind.FOREST_CANOPY_SNIPER to EnemyVisualSpec(EnemySilhouette.ACE, 0xFF84CC16.toInt(), emeraldOuter, defaultThrusterCore, EnemyOverlayKind.SNIPER_SIGHT, hasTwinJets = true),
        EnemyKind.FOREST_BRAMBLE_BOMBER to EnemyVisualSpec(EnemySilhouette.BOMBER, 0xFF15803D.toInt(), amberOuter, defaultThrusterCore, EnemyOverlayKind.MINE_PODS),
        EnemyKind.FOREST_HORNET_SWARMER to EnemyVisualSpec(EnemySilhouette.SCOUT, 0xFFFACC15.toInt(), amberOuter, iceCore, EnemyOverlayKind.TWIN_PODS),
        EnemyKind.FOREST_MANTIS_INTERCEPTOR to EnemyVisualSpec(EnemySilhouette.INTERCEPTOR, 0xFF10B981.toInt(), emeraldOuter, iceCore, hasTwinJets = true),
        EnemyKind.FOREST_SPORE_CARRIER to EnemyVisualSpec(EnemySilhouette.BOMBER, 0xFFC084FC.toInt(), plasmaOuter, emeraldOuter, EnemyOverlayKind.MINE_PODS),
        EnemyKind.FOREST_IRONBARK_TANK to EnemyVisualSpec(EnemySilhouette.CRUISER, 0xFF92400E.toInt(), amberOuter, defaultThrusterCore, EnemyOverlayKind.ARTILLERY_BARREL, isSandDust = true, hasTurret = true),
        EnemyKind.FOREST_RAPTOR_CHOPPER to EnemyVisualSpec(EnemySilhouette.CHOPPER, 0xFF22C55E.toInt(), emeraldOuter, defaultThrusterCore, EnemyOverlayKind.TWIN_PODS),
        EnemyKind.FOREST_TORRENT_GUNBOAT to EnemyVisualSpec(EnemySilhouette.CRUISER, 0xFF0284C7.toInt(), cobaltOuter, cyanCore, isNavalWake = true, hasTurret = true),
        EnemyKind.FOREST_BLIGHT_VALKYRIE to EnemyVisualSpec(EnemySilhouette.ACE, 0xFF14B8A6.toInt(), plasmaOuter, emeraldOuter, hasTwinJets = true),
        EnemyKind.FOREST_TEMPEST_DRONE to EnemyVisualSpec(EnemySilhouette.SCOUT, 0xFF38BDF8.toInt(), cobaltOuter, iceCore, EnemyOverlayKind.EMP_RING),
        EnemyKind.FOREST_APEX_REAPER to EnemyVisualSpec(EnemySilhouette.ACE, 0xFF064E3B.toInt(), emeraldOuter, cyanCore, EnemyOverlayKind.STEALTH_SHIMMER, hasTwinJets = true),
        EnemyKind.FOREST_EMERALD_AEGIS to EnemyVisualSpec(EnemySilhouette.CHOPPER, 0xFF00E676.toInt(), emeraldOuter, iceCore, EnemyOverlayKind.SHIELD_ARC),

        // 17 New Sunburst Fury / Desert Enemies
        EnemyKind.DESERT_MIRAGE_JET to EnemyVisualSpec(EnemySilhouette.INTERCEPTOR, 0xFF38BDF8.toInt(), cyanCore, iceCore, EnemyOverlayKind.STEALTH_SHIMMER, hasTwinJets = true),
        EnemyKind.DESERT_SAND_VIPER to EnemyVisualSpec(EnemySilhouette.SCOUT, 0xFFF59E0B.toInt(), amberOuter, defaultThrusterCore),
        EnemyKind.DESERT_DUNE_BUGGY to EnemyVisualSpec(EnemySilhouette.CRUISER, 0xFFD97706.toInt(), amberOuter, defaultThrusterCore, isSandDust = true, hasTurret = true),
        EnemyKind.DESERT_SCORPION_CHOPPER to EnemyVisualSpec(EnemySilhouette.CHOPPER, 0xFFB45309.toInt(), crimsonOuter, amberOuter, EnemyOverlayKind.TWIN_PODS),
        EnemyKind.DESERT_SCARAB_MINELAYER to EnemyVisualSpec(EnemySilhouette.BOMBER, 0xFFCA8A04.toInt(), amberOuter, defaultThrusterCore, EnemyOverlayKind.MINE_PODS),
        EnemyKind.DESERT_SOLAR_LANCER to EnemyVisualSpec(EnemySilhouette.ACE, 0xFFFDE047.toInt(), amberOuter, iceCore, EnemyOverlayKind.SNIPER_SIGHT, hasTwinJets = true),
        EnemyKind.DESERT_SIROCCO_GLIDER to EnemyVisualSpec(EnemySilhouette.INTERCEPTOR, 0xFFFB923C.toInt(), defaultThrusterOuter, defaultThrusterCore, hasTwinJets = true),
        EnemyKind.DESERT_PYRAMID_BARGE to EnemyVisualSpec(EnemySilhouette.CRUISER, 0xFFEAB308.toInt(), amberOuter, iceCore, EnemyOverlayKind.SHIELD_ARC, isSandDust = true, hasTurret = true),
        EnemyKind.DESERT_NOMAD_ACE to EnemyVisualSpec(EnemySilhouette.ACE, 0xFFEA580C.toInt(), crimsonOuter, defaultThrusterCore, hasTwinJets = true),
        EnemyKind.DESERT_HEATWAVE_DRONE to EnemyVisualSpec(EnemySilhouette.SCOUT, 0xFFF97316.toInt(), crimsonOuter, amberOuter, EnemyOverlayKind.EMP_RING),
        EnemyKind.DESERT_CANYON_ARTILLERY to EnemyVisualSpec(EnemySilhouette.CRUISER, 0xFF78350F.toInt(), defaultThrusterOuter, defaultThrusterCore, EnemyOverlayKind.ARTILLERY_BARREL, isSandDust = true, hasTurret = true),
        EnemyKind.DESERT_FALCON_STRIKER to EnemyVisualSpec(EnemySilhouette.INTERCEPTOR, 0xFFFBBF24.toInt(), amberOuter, iceCore, EnemyOverlayKind.TWIN_PODS, hasTwinJets = true),
        EnemyKind.DESERT_OBELISK_FRIGATE to EnemyVisualSpec(EnemySilhouette.CRUISER, 0xFF9A3412.toInt(), amberOuter, cyanCore, EnemyOverlayKind.PRISM_CORE, isSandDust = true, hasTurret = true),
        EnemyKind.DESERT_JACKAL_HOUND to EnemyVisualSpec(EnemySilhouette.SCOUT, 0xFFDC2626.toInt(), crimsonOuter, defaultThrusterCore),
        EnemyKind.DESERT_SPHINX_BOMBER to EnemyVisualSpec(EnemySilhouette.BOMBER, 0xFFF59E0B.toInt(), defaultThrusterOuter, iceCore, EnemyOverlayKind.SHIELD_ARC),
        EnemyKind.DESERT_DUST_PHANTOM to EnemyVisualSpec(EnemySilhouette.ACE, 0xFFD6D3D1.toInt(), amberOuter, iceCore, EnemyOverlayKind.STEALTH_SHIMMER, hasTwinJets = true),
        EnemyKind.DESERT_SUNFORGE_TITAN to EnemyVisualSpec(EnemySilhouette.CHOPPER, 0xFFFB7185.toInt(), defaultThrusterOuter, defaultThrusterCore, EnemyOverlayKind.SHIELD_ARC),

        // 16 New Crimson Eclipse / Citadel Enemies
        EnemyKind.CITADEL_VOID_WISP to EnemyVisualSpec(EnemySilhouette.SCOUT, 0xFFA855F7.toInt(), plasmaOuter, cyanCore, EnemyOverlayKind.STEALTH_SHIMMER),
        EnemyKind.CITADEL_EMBER_SHRIKE to EnemyVisualSpec(EnemySilhouette.INTERCEPTOR, 0xFFEF4444.toInt(), crimsonOuter, defaultThrusterCore, hasTwinJets = true),
        EnemyKind.CITADEL_ASH_VALKYRIE to EnemyVisualSpec(EnemySilhouette.ACE, 0xFF94A3B8.toInt(), plasmaOuter, iceCore, EnemyOverlayKind.TWIN_PODS, hasTwinJets = true),
        EnemyKind.CITADEL_BASALT_ARTILLERY to EnemyVisualSpec(EnemySilhouette.CRUISER, 0xFF57534E.toInt(), crimsonOuter, defaultThrusterCore, EnemyOverlayKind.ARTILLERY_BARREL, isSandDust = true, hasTurret = true),
        EnemyKind.CITADEL_ONYX_CHOPPER to EnemyVisualSpec(EnemySilhouette.CHOPPER, 0xFF475569.toInt(), crimsonOuter, plasmaOuter, EnemyOverlayKind.EMP_RING),
        EnemyKind.CITADEL_FURNACE_BOMBER to EnemyVisualSpec(EnemySilhouette.BOMBER, 0xFFDC2626.toInt(), defaultThrusterOuter, defaultThrusterCore, EnemyOverlayKind.PRISM_CORE),
        EnemyKind.CITADEL_RIFT_LANCER to EnemyVisualSpec(EnemySilhouette.ACE, 0xFFD946EF.toInt(), plasmaOuter, cyanCore, EnemyOverlayKind.SNIPER_SIGHT, hasTwinJets = true),
        EnemyKind.CITADEL_CINDER_MINELAYER to EnemyVisualSpec(EnemySilhouette.BOMBER, 0xFFB91C1C.toInt(), crimsonOuter, amberOuter, EnemyOverlayKind.MINE_PODS),
        EnemyKind.CITADEL_SHADOW_REAPER to EnemyVisualSpec(EnemySilhouette.ACE, 0xFF312E81.toInt(), plasmaOuter, iceCore, EnemyOverlayKind.STEALTH_SHIMMER, hasTwinJets = true),
        EnemyKind.CITADEL_MAGMA_LEVIATHAN to EnemyVisualSpec(EnemySilhouette.CRUISER, 0xFF991B1B.toInt(), crimsonOuter, defaultThrusterCore, EnemyOverlayKind.SHIELD_ARC, isNavalWake = true, hasTurret = true),
        EnemyKind.CITADEL_PRISM_ORB to EnemyVisualSpec(EnemySilhouette.SCOUT, 0xFFEC4899.toInt(), plasmaOuter, iceCore, EnemyOverlayKind.PRISM_CORE),
        EnemyKind.CITADEL_DOOM_LOCUST to EnemyVisualSpec(EnemySilhouette.INTERCEPTOR, 0xFFF43F5E.toInt(), crimsonOuter, plasmaOuter),
        EnemyKind.CITADEL_PULSE_SENTINEL to EnemyVisualSpec(EnemySilhouette.CHOPPER, 0xFF7C3AED.toInt(), cobaltOuter, plasmaOuter, EnemyOverlayKind.EMP_RING),
        EnemyKind.CITADEL_SCARLET_SERAPH to EnemyVisualSpec(EnemySilhouette.ACE, 0xFFFF1744.toInt(), crimsonOuter, iceCore, EnemyOverlayKind.SHIELD_ARC, hasTwinJets = true),
        EnemyKind.CITADEL_OBSIDIAN_TANK to EnemyVisualSpec(EnemySilhouette.CRUISER, 0xFF334155.toInt(), plasmaOuter, crimsonOuter, EnemyOverlayKind.ARTILLERY_BARREL, isSandDust = true, hasTurret = true),
        EnemyKind.CITADEL_ECLIPSE_DREADWING to EnemyVisualSpec(EnemySilhouette.BOMBER, 0xFF581C87.toInt(), plasmaOuter, crimsonOuter, EnemyOverlayKind.SHIELD_ARC),

        // 6 Galaga-Style Formation Aliens
        EnemyKind.GALAGA_BEE_SCOUT to EnemyVisualSpec(EnemySilhouette.GALAGA_BEE, 0, amberOuter, defaultThrusterCore),
        EnemyKind.GALAGA_BEE_LANCER to EnemyVisualSpec(EnemySilhouette.GALAGA_BEE, 0xFF38BDF8.toInt(), cobaltOuter, cyanCore, EnemyOverlayKind.TWIN_PODS),
        EnemyKind.GALAGA_BUTTERFLY_SWOOP to EnemyVisualSpec(EnemySilhouette.GALAGA_BUTTERFLY, 0, crimsonOuter, amberOuter),
        EnemyKind.GALAGA_BUTTERFLY_ELITE to EnemyVisualSpec(EnemySilhouette.GALAGA_BUTTERFLY, 0xFFD946EF.toInt(), plasmaOuter, cyanCore, EnemyOverlayKind.PRISM_CORE),
        EnemyKind.GALAGA_BOSS_GUARD to EnemyVisualSpec(EnemySilhouette.GALAGA_BOSS_BUG, 0, emeraldOuter, cyanCore, EnemyOverlayKind.GALAGA_TRACTOR),
        EnemyKind.GALAGA_BOSS_EMPEROR to EnemyVisualSpec(EnemySilhouette.GALAGA_BOSS_BUG, 0xFFF59E0B.toInt(), amberOuter, iceCore, EnemyOverlayKind.GALAGA_TRACTOR),
    )

    fun specFor(kind: EnemyKind): EnemyVisualSpec =
        specs[kind] ?: EnemyVisualSpec(EnemySilhouette.SCOUT, 0, defaultThrusterOuter, defaultThrusterCore)
}
