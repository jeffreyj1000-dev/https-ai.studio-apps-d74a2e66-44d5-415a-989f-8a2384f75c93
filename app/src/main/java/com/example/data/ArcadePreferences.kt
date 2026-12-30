package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.CampaignPack
import com.example.game.model.GraphicsQuality
import com.example.game.model.GraphicsSettings
import com.example.game.model.SoundSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.arcadeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sky_striker_arcade_prefs"
)

data class SavedMissionCheckpoint(
    val mode: String,
    val campaignId: String,
    val stageNumber: Int,
    val endlessWave: Int,
    val score: Int,
    val lives: Int,
    val bombs: Int,
    val powerLevel: Int,
    val jetId: String,
    val savedAtTimestamp: Long,
) {
    fun serialize(): String =
        "$mode|$campaignId|$stageNumber|$endlessWave|$score|$lives|$bombs|$powerLevel|$jetId|$savedAtTimestamp"

    companion object {
        fun deserialize(raw: String): SavedMissionCheckpoint? {
            val parts = raw.split("|")
            if (parts.size < 10) return null
            return try {
                SavedMissionCheckpoint(
                    mode = parts[0],
                    campaignId = parts[1],
                    stageNumber = parts[2].toInt(),
                    endlessWave = parts[3].toInt(),
                    score = parts[4].toInt(),
                    lives = parts[5].toInt(),
                    bombs = parts[6].toInt(),
                    powerLevel = parts[7].toInt(),
                    jetId = parts[8],
                    savedAtTimestamp = parts[9].toLong(),
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}

data class ArcadeStats(
    val topScore: Int = 50000,
    val highestStageUnlocked: Int = 1,
    val selectedCampaignId: String = CampaignPack.VERDANT_SHIELD.id,
    val campaign1Cleared: Int = 0,
    val campaign2Cleared: Int = 0,
    val campaign3Cleared: Int = 0,
    val selectedJetId: String = "EAGLE",
    val isMuted: Boolean = false,
    val musicStyleId: String = "MIX",
    val endlessBestScore: Int = 0,
    val endlessBestWave: Int = 0,
    val targetFps: Int = 120,
    val movementSensitivity: Float = 1.0f,
    val useTouchControls: Boolean = false,
    val mouseHoverSteer: Boolean = false,
    val autoFireEnabled: Boolean = true,
    val pcDefaultsApplied: Boolean = false,
    val totalEnemiesDestroyed: Int = 0,
    val totalBombsUsed: Int = 0,
    val totalMedalsCollected: Int = 0,
    val totalBossesDefeated: Int = 0,
    val totalSpecialsUsed: Int = 0,
    val totalSortiesPlayed: Int = 0,
    val highestCombo: Int = 0,
    val noMissStagesCleared: Int = 0,
    val totalRareDefeated: Int = 0,
    val totalSecretDefeated: Int = 0,
    val totalTurretsDestroyed: Int = 0,
    val totalMaxPowerReached: Int = 0,
    val replayedStagesCleared: Int = 0,
    val totalScoreAccumulated: Long = 0L,
    val jetsFlownIds: Set<String> = emptySet(),
    val showTrophyHud: Boolean = false,
    val trackedTrophyId: String = "",
    val notifiedTrophyIds: Set<String> = emptySet(),
    val lastSavedTimestamp: Long = 0L,
    val savedMission: SavedMissionCheckpoint? = null,
    val selectedLanguage: String = "en",
    val graphicsQualityId: String = GraphicsQuality.ULTRA.id,
    val graphicsShadows: Boolean = true,
    val graphicsWaterReflections: Boolean = true,
    val graphicsGlowEffects: Boolean = true,
    val graphicsWeatherDensity: Boolean = true,
    val graphicsParticleDensity: Boolean = true,
    val graphicsScreenDistortion: Boolean = true,
    val graphicsBloomLighting: Boolean = true,
    val soundSpatialAudio: Boolean = true,
    val soundSynthReverb: Boolean = true,
    val soundBassBoost: Boolean = true,
) {
    fun toGraphicsSettings(): GraphicsSettings = GraphicsSettings(
        quality = GraphicsQuality.fromId(graphicsQualityId),
        dynamicShadows = graphicsShadows,
        waterReflections = graphicsWaterReflections,
        glowEffects = graphicsGlowEffects,
        weatherDensity = graphicsWeatherDensity,
        particleDensity = graphicsParticleDensity,
        screenDistortion = graphicsScreenDistortion,
        bloomLighting = graphicsBloomLighting,
    )

    fun toSoundSettings(): SoundSettings = SoundSettings(
        spatialAudio = soundSpatialAudio,
        synthReverb = soundSynthReverb,
        bassBoost = soundBassBoost,
    )

    fun clearedForCampaign(pack: CampaignPack): Int = when (pack) {
        CampaignPack.VERDANT_SHIELD -> campaign1Cleared
        CampaignPack.SUNBURST_FURY -> campaign2Cleared
        CampaignPack.CRIMSON_ECLIPSE -> campaign3Cleared
    }

    fun maxUnlockedStageForCampaign(pack: CampaignPack): Int =
        (clearedForCampaign(pack) + 1).coerceIn(1, CampaignPack.STAGES_PER_CAMPAIGN)

    fun isStageUnlocked(pack: CampaignPack, stageNumber: Int): Boolean =
        stageNumber in 1..maxUnlockedStageForCampaign(pack)

    fun isStageReplayable(pack: CampaignPack, stageNumber: Int): Boolean =
        stageNumber in 1..clearedForCampaign(pack)

    val totalCampaignStagesCleared: Int
        get() = campaign1Cleared + campaign2Cleared + campaign3Cleared
}

class ArcadePreferences(private val context: Context) {

    private object Keys {
        val TOP_SCORE = intPreferencesKey("top_score")
        val HIGHEST_STAGE = intPreferencesKey("highest_stage_unlocked")
        val SELECTED_CAMPAIGN = stringPreferencesKey("selected_campaign_id")
        val CAMPAIGN_1_CLEARED = intPreferencesKey("campaign_1_cleared")
        val CAMPAIGN_2_CLEARED = intPreferencesKey("campaign_2_cleared")
        val CAMPAIGN_3_CLEARED = intPreferencesKey("campaign_3_cleared")
        val SELECTED_JET = stringPreferencesKey("selected_jet_id")
        val IS_MUTED = booleanPreferencesKey("is_muted")
        val MUSIC_STYLE = stringPreferencesKey("music_style")
        val ENDLESS_BEST_SCORE = intPreferencesKey("endless_best_score")
        val ENDLESS_BEST_WAVE = intPreferencesKey("endless_best_wave")
        val TARGET_FPS = intPreferencesKey("target_fps")
        val MOVEMENT_SENSITIVITY = floatPreferencesKey("movement_sensitivity")
        val USE_TOUCH_CONTROLS = booleanPreferencesKey("use_touch_controls")
        val MOUSE_HOVER_STEER = booleanPreferencesKey("mouse_hover_steer")
        val AUTO_FIRE_ENABLED = booleanPreferencesKey("auto_fire_enabled")
        val PC_DEFAULTS_APPLIED = booleanPreferencesKey("pc_defaults_applied")
        val TOTAL_ENEMIES = intPreferencesKey("total_enemies_destroyed")
        val TOTAL_BOMBS = intPreferencesKey("total_bombs_used")
        val TOTAL_MEDALS = intPreferencesKey("total_medals_collected")
        val TOTAL_BOSSES = intPreferencesKey("total_bosses_defeated")
        val TOTAL_SPECIALS = intPreferencesKey("total_specials_used")
        val TOTAL_SORTIES = intPreferencesKey("total_sorties_played")
        val HIGHEST_COMBO = intPreferencesKey("highest_combo")
        val NO_MISS_STAGES = intPreferencesKey("no_miss_stages_cleared")
        val TOTAL_RARE_DEFEATED = intPreferencesKey("total_rare_defeated")
        val TOTAL_SECRET_DEFEATED = intPreferencesKey("total_secret_defeated")
        val TOTAL_TURRETS_DESTROYED = intPreferencesKey("total_turrets_destroyed")
        val TOTAL_MAX_POWER_REACHED = intPreferencesKey("total_max_power_reached")
        val REPLAY_STAGES_CLEARED = intPreferencesKey("replay_stages_cleared")
        val TOTAL_SCORE_ACCUMULATED = longPreferencesKey("total_score_accumulated")
        val JETS_FLOWN_IDS = stringPreferencesKey("jets_flown_ids")
        val SHOW_TROPHY_HUD = booleanPreferencesKey("show_trophy_hud")
        val TRACKED_TROPHY_ID = stringPreferencesKey("tracked_trophy_id")
        val NOTIFIED_TROPHY_IDS = stringPreferencesKey("notified_trophy_ids")
        val LAST_SAVED_TIMESTAMP = longPreferencesKey("last_saved_timestamp")
        val SAVED_MISSION_DATA = stringPreferencesKey("saved_mission_data")
        val LANGUAGE = stringPreferencesKey("selected_language")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val GRAPHICS_SHADOWS = booleanPreferencesKey("graphics_shadows")
        val GRAPHICS_WATER = booleanPreferencesKey("graphics_water_reflections")
        val GRAPHICS_GLOW = booleanPreferencesKey("graphics_glow_effects")
        val GRAPHICS_WEATHER = booleanPreferencesKey("graphics_weather_density")
        val GRAPHICS_PARTICLE = booleanPreferencesKey("graphics_particle_density")
        val GRAPHICS_DISTORTION = booleanPreferencesKey("graphics_screen_distortion")
        val GRAPHICS_BLOOM = booleanPreferencesKey("graphics_bloom_lighting")
        val SOUND_SPATIAL = booleanPreferencesKey("sound_spatial_audio")
        val SOUND_REVERB = booleanPreferencesKey("sound_synth_reverb")
        val SOUND_BASS = booleanPreferencesKey("sound_bass_boost")
    }

    val statsFlow: Flow<ArcadeStats> = context.arcadeDataStore.data.map { prefs ->
        val rawJets = prefs[Keys.JETS_FLOWN_IDS].orEmpty()
        val parsedJets = if (rawJets.isBlank()) {
            emptySet()
        } else {
            rawJets.split(",").filter { it.isNotBlank() }.toSet()
        }
        val rawNotified = prefs[Keys.NOTIFIED_TROPHY_IDS].orEmpty()
        val parsedNotified = if (rawNotified.isBlank()) {
            emptySet()
        } else {
            rawNotified.split(",").filter { it.isNotBlank() }.toSet()
        }
        ArcadeStats(
            topScore = prefs[Keys.TOP_SCORE] ?: 50000,
            highestStageUnlocked = (prefs[Keys.HIGHEST_STAGE] ?: 1)
                .coerceIn(1, CampaignPack.STAGES_PER_CAMPAIGN),
            selectedCampaignId = prefs[Keys.SELECTED_CAMPAIGN] ?: CampaignPack.VERDANT_SHIELD.id,
            campaign1Cleared = (prefs[Keys.CAMPAIGN_1_CLEARED] ?: 0).coerceIn(0, CampaignPack.STAGES_PER_CAMPAIGN),
            campaign2Cleared = (prefs[Keys.CAMPAIGN_2_CLEARED] ?: 0).coerceIn(0, CampaignPack.STAGES_PER_CAMPAIGN),
            campaign3Cleared = (prefs[Keys.CAMPAIGN_3_CLEARED] ?: 0).coerceIn(0, CampaignPack.STAGES_PER_CAMPAIGN),
            selectedJetId = prefs[Keys.SELECTED_JET] ?: "EAGLE",
            isMuted = prefs[Keys.IS_MUTED] ?: false,
            musicStyleId = prefs[Keys.MUSIC_STYLE] ?: "MIX",
            endlessBestScore = prefs[Keys.ENDLESS_BEST_SCORE] ?: 0,
            endlessBestWave = prefs[Keys.ENDLESS_BEST_WAVE] ?: 0,
            targetFps = when (prefs[Keys.TARGET_FPS] ?: 120) {
                30 -> 30
                60 -> 60
                else -> 120
            },
            movementSensitivity = (prefs[Keys.MOVEMENT_SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 2.5f),
            useTouchControls = prefs[Keys.USE_TOUCH_CONTROLS] ?: false,
            mouseHoverSteer = prefs[Keys.MOUSE_HOVER_STEER] ?: false,
            autoFireEnabled = prefs[Keys.AUTO_FIRE_ENABLED] ?: true,
            pcDefaultsApplied = prefs[Keys.PC_DEFAULTS_APPLIED] ?: false,
            totalEnemiesDestroyed = prefs[Keys.TOTAL_ENEMIES] ?: 0,
            totalBombsUsed = prefs[Keys.TOTAL_BOMBS] ?: 0,
            totalMedalsCollected = prefs[Keys.TOTAL_MEDALS] ?: 0,
            totalBossesDefeated = prefs[Keys.TOTAL_BOSSES] ?: 0,
            totalSpecialsUsed = prefs[Keys.TOTAL_SPECIALS] ?: 0,
            totalSortiesPlayed = prefs[Keys.TOTAL_SORTIES] ?: 0,
            highestCombo = prefs[Keys.HIGHEST_COMBO] ?: 0,
            noMissStagesCleared = prefs[Keys.NO_MISS_STAGES] ?: 0,
            totalRareDefeated = prefs[Keys.TOTAL_RARE_DEFEATED] ?: 0,
            totalSecretDefeated = prefs[Keys.TOTAL_SECRET_DEFEATED] ?: 0,
            totalTurretsDestroyed = prefs[Keys.TOTAL_TURRETS_DESTROYED] ?: 0,
            totalMaxPowerReached = prefs[Keys.TOTAL_MAX_POWER_REACHED] ?: 0,
            replayedStagesCleared = prefs[Keys.REPLAY_STAGES_CLEARED] ?: 0,
            totalScoreAccumulated = prefs[Keys.TOTAL_SCORE_ACCUMULATED] ?: 0L,
            jetsFlownIds = parsedJets,
            showTrophyHud = prefs[Keys.SHOW_TROPHY_HUD] ?: false,
            trackedTrophyId = prefs[Keys.TRACKED_TROPHY_ID] ?: "",
            notifiedTrophyIds = parsedNotified,
            lastSavedTimestamp = prefs[Keys.LAST_SAVED_TIMESTAMP] ?: 0L,
            savedMission = prefs[Keys.SAVED_MISSION_DATA]?.let { SavedMissionCheckpoint.deserialize(it) },
            selectedLanguage = prefs[Keys.LANGUAGE] ?: "en",
            graphicsQualityId = prefs[Keys.GRAPHICS_QUALITY] ?: GraphicsQuality.ULTRA.id,
            graphicsShadows = prefs[Keys.GRAPHICS_SHADOWS] ?: true,
            graphicsWaterReflections = prefs[Keys.GRAPHICS_WATER] ?: true,
            graphicsGlowEffects = prefs[Keys.GRAPHICS_GLOW] ?: true,
            graphicsWeatherDensity = prefs[Keys.GRAPHICS_WEATHER] ?: true,
            graphicsParticleDensity = prefs[Keys.GRAPHICS_PARTICLE] ?: true,
            graphicsScreenDistortion = prefs[Keys.GRAPHICS_DISTORTION] ?: true,
            graphicsBloomLighting = prefs[Keys.GRAPHICS_BLOOM] ?: true,
            soundSpatialAudio = prefs[Keys.SOUND_SPATIAL] ?: true,
            soundSynthReverb = prefs[Keys.SOUND_REVERB] ?: true,
            soundBassBoost = prefs[Keys.SOUND_BASS] ?: true,
        )
    }

    suspend fun recordScoreAndProgress(score: Int, stageCleared: Int?) {
        context.arcadeDataStore.edit { prefs ->
            val currentTop = prefs[Keys.TOP_SCORE] ?: 50000
            if (score > currentTop) {
                prefs[Keys.TOP_SCORE] = score
            }
            if (stageCleared != null) {
                val currentHighest = prefs[Keys.HIGHEST_STAGE] ?: 1
                val nextStage = (stageCleared + 1).coerceIn(1, CampaignPack.STAGES_PER_CAMPAIGN)
                if (nextStage > currentHighest) {
                    prefs[Keys.HIGHEST_STAGE] = nextStage
                }
            }
        }
    }

    suspend fun markTrophiesNotified(ids: Collection<String>) {
        if (ids.isEmpty()) return
        context.arcadeDataStore.edit { prefs ->
            val existing = prefs[Keys.NOTIFIED_TROPHY_IDS]
                .orEmpty()
                .split(",")
                .filter { it.isNotBlank() }
                .toMutableSet()
            if (existing.addAll(ids.filter { it.isNotBlank() })) {
                prefs[Keys.NOTIFIED_TROPHY_IDS] = existing.joinToString(",")
            }
        }
    }

    suspend fun recordCampaignClear(campaign: CampaignPack, stageCleared: Int) {
        val clamped = stageCleared.coerceIn(1, CampaignPack.STAGES_PER_CAMPAIGN)
        val key = when (campaign) {
            CampaignPack.VERDANT_SHIELD -> Keys.CAMPAIGN_1_CLEARED
            CampaignPack.SUNBURST_FURY -> Keys.CAMPAIGN_2_CLEARED
            CampaignPack.CRIMSON_ECLIPSE -> Keys.CAMPAIGN_3_CLEARED
        }
        context.arcadeDataStore.edit { prefs ->
            val prev = prefs[key] ?: 0
            if (clamped > prev) {
                prefs[key] = clamped
            } else {
                prefs[Keys.REPLAY_STAGES_CLEARED] = (prefs[Keys.REPLAY_STAGES_CLEARED] ?: 0) + 1
            }
        }
    }

    suspend fun recordSpecialCombatStats(
        rareDefeated: Int,
        secretDefeated: Int,
        turretsDestroyed: Int,
        maxPowerReached: Int,
    ) {
        if (rareDefeated <= 0 && secretDefeated <= 0 && turretsDestroyed <= 0 && maxPowerReached <= 0) return
        context.arcadeDataStore.edit { prefs ->
            if (rareDefeated > 0) {
                prefs[Keys.TOTAL_RARE_DEFEATED] = (prefs[Keys.TOTAL_RARE_DEFEATED] ?: 0) + rareDefeated
            }
            if (secretDefeated > 0) {
                prefs[Keys.TOTAL_SECRET_DEFEATED] = (prefs[Keys.TOTAL_SECRET_DEFEATED] ?: 0) + secretDefeated
            }
            if (turretsDestroyed > 0) {
                prefs[Keys.TOTAL_TURRETS_DESTROYED] = (prefs[Keys.TOTAL_TURRETS_DESTROYED] ?: 0) + turretsDestroyed
            }
            if (maxPowerReached > 0) {
                prefs[Keys.TOTAL_MAX_POWER_REACHED] = (prefs[Keys.TOTAL_MAX_POWER_REACHED] ?: 0) + maxPowerReached
            }
        }
    }

    suspend fun setSelectedCampaign(campaignId: String) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.SELECTED_CAMPAIGN] = campaignId
        }
    }

    suspend fun recordEndlessRun(score: Int, wave: Int) {
        context.arcadeDataStore.edit { prefs ->
            val currentTop = prefs[Keys.TOP_SCORE] ?: 50000
            if (score > currentTop) {
                prefs[Keys.TOP_SCORE] = score
            }
            val currentEndlessTop = prefs[Keys.ENDLESS_BEST_SCORE] ?: 0
            if (score > currentEndlessTop) {
                prefs[Keys.ENDLESS_BEST_SCORE] = score
            }
            val currentBestWave = prefs[Keys.ENDLESS_BEST_WAVE] ?: 0
            if (wave > currentBestWave) {
                prefs[Keys.ENDLESS_BEST_WAVE] = wave
            }
        }
    }

    suspend fun setSelectedJet(jetId: String) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.SELECTED_JET] = jetId
        }
    }

    suspend fun setMuted(muted: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.IS_MUTED] = muted
        }
    }

    suspend fun setMusicStyle(styleId: String) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.MUSIC_STYLE] = styleId
        }
    }

    suspend fun setTargetFps(fps: Int) {
        val normalized = when (fps) {
            30 -> 30
            120 -> 120
            else -> 60
        }
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.TARGET_FPS] = normalized
        }
    }

    suspend fun setMovementSensitivity(sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.5f, 2.5f)
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.MOVEMENT_SENSITIVITY] = clamped
        }
    }

    suspend fun setUseTouchControls(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.USE_TOUCH_CONTROLS] = enabled
        }
    }

    suspend fun setMouseHoverSteer(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.MOUSE_HOVER_STEER] = enabled
        }
    }

    suspend fun setAutoFireEnabled(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.AUTO_FIRE_ENABLED] = enabled
        }
    }

    suspend fun applyPcDefaultsOnce() {
        context.arcadeDataStore.edit { prefs ->
            if (prefs[Keys.PC_DEFAULTS_APPLIED] != true) {
                prefs[Keys.PC_DEFAULTS_APPLIED] = true
                if (prefs[Keys.MOUSE_HOVER_STEER] == null) {
                    prefs[Keys.MOUSE_HOVER_STEER] = true
                }
            }
        }
    }

    suspend fun setShowTrophyHud(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.SHOW_TROPHY_HUD] = enabled
        }
    }

    suspend fun setTrackedTrophyId(trophyId: String) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.TRACKED_TROPHY_ID] = trophyId
        }
    }

    suspend fun recordCombatStats(
        enemies: Int,
        bombs: Int,
        medals: Int = 0,
        bosses: Int = 0,
        specials: Int = 0,
        scoreDelta: Int = 0,
        peakCombo: Int = 0,
        noMissClear: Boolean = false,
        jetId: String? = null,
        incrementSortie: Boolean = true,
    ) {
        context.arcadeDataStore.edit { prefs ->
            if (enemies > 0) {
                prefs[Keys.TOTAL_ENEMIES] = (prefs[Keys.TOTAL_ENEMIES] ?: 0) + enemies
            }
            if (bombs > 0) {
                prefs[Keys.TOTAL_BOMBS] = (prefs[Keys.TOTAL_BOMBS] ?: 0) + bombs
            }
            if (medals > 0) {
                prefs[Keys.TOTAL_MEDALS] = (prefs[Keys.TOTAL_MEDALS] ?: 0) + medals
            }
            if (bosses > 0) {
                prefs[Keys.TOTAL_BOSSES] = (prefs[Keys.TOTAL_BOSSES] ?: 0) + bosses
            }
            if (specials > 0) {
                prefs[Keys.TOTAL_SPECIALS] = (prefs[Keys.TOTAL_SPECIALS] ?: 0) + specials
            }
            if (incrementSortie) {
                prefs[Keys.TOTAL_SORTIES] = (prefs[Keys.TOTAL_SORTIES] ?: 0) + 1
            }
            if (scoreDelta > 0) {
                prefs[Keys.TOTAL_SCORE_ACCUMULATED] = (prefs[Keys.TOTAL_SCORE_ACCUMULATED] ?: 0L) + scoreDelta.toLong()
            }
            val currentMaxCombo = prefs[Keys.HIGHEST_COMBO] ?: 0
            if (peakCombo > currentMaxCombo) {
                prefs[Keys.HIGHEST_COMBO] = peakCombo
            }
            if (noMissClear) {
                prefs[Keys.NO_MISS_STAGES] = (prefs[Keys.NO_MISS_STAGES] ?: 0) + 1
            }
            if (!jetId.isNullOrBlank()) {
                val existing = prefs[Keys.JETS_FLOWN_IDS].orEmpty()
                    .split(",")
                    .filter { it.isNotBlank() }
                    .toMutableSet()
                if (existing.add(jetId)) {
                    prefs[Keys.JETS_FLOWN_IDS] = existing.joinToString(",")
                }
            }
        }
    }

    suspend fun saveMissionCheckpoint(checkpoint: SavedMissionCheckpoint) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.SAVED_MISSION_DATA] = checkpoint.serialize()
            prefs[Keys.LAST_SAVED_TIMESTAMP] = checkpoint.savedAtTimestamp
        }
    }

    suspend fun clearSavedMission() {
        context.arcadeDataStore.edit { prefs ->
            prefs.remove(Keys.SAVED_MISSION_DATA)
        }
    }

    suspend fun touchManualSave() {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.LAST_SAVED_TIMESTAMP] = System.currentTimeMillis()
        }
    }

    suspend fun setLanguage(language: String) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language
        }
    }

    suspend fun applyGraphicsPreset(quality: GraphicsQuality) {
        val preset = GraphicsSettings.preset(quality)
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.GRAPHICS_QUALITY] = preset.quality.id
            prefs[Keys.GRAPHICS_SHADOWS] = preset.dynamicShadows
            prefs[Keys.GRAPHICS_WATER] = preset.waterReflections
            prefs[Keys.GRAPHICS_GLOW] = preset.glowEffects
            prefs[Keys.GRAPHICS_WEATHER] = preset.weatherDensity
            prefs[Keys.GRAPHICS_PARTICLE] = preset.particleDensity
            prefs[Keys.GRAPHICS_DISTORTION] = preset.screenDistortion
            prefs[Keys.GRAPHICS_BLOOM] = preset.bloomLighting
        }
    }

    suspend fun setGraphicsShadows(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.GRAPHICS_SHADOWS] = enabled
        }
    }

    suspend fun setGraphicsWaterReflections(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.GRAPHICS_WATER] = enabled
        }
    }

    suspend fun setGraphicsGlowEffects(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.GRAPHICS_GLOW] = enabled
        }
    }

    suspend fun setGraphicsWeatherDensity(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.GRAPHICS_WEATHER] = enabled
        }
    }

    suspend fun setGraphicsParticleDensity(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.GRAPHICS_PARTICLE] = enabled
        }
    }

    suspend fun setGraphicsScreenDistortion(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.GRAPHICS_DISTORTION] = enabled
        }
    }

    suspend fun setGraphicsBloomLighting(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.GRAPHICS_BLOOM] = enabled
        }
    }

    suspend fun setSoundSpatialAudio(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.SOUND_SPATIAL] = enabled
        }
    }

    suspend fun setSoundSynthReverb(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.SOUND_REVERB] = enabled
        }
    }

    suspend fun setSoundBassBoost(enabled: Boolean) {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.SOUND_BASS] = enabled
        }
    }

    suspend fun resetAllLocalData() {
        context.arcadeDataStore.edit { prefs ->
            prefs[Keys.TOP_SCORE] = 50000
            prefs[Keys.CAMPAIGN_1_CLEARED] = 0
            prefs[Keys.CAMPAIGN_2_CLEARED] = 0
            prefs[Keys.CAMPAIGN_3_CLEARED] = 0
            prefs[Keys.HIGHEST_STAGE] = 1
            prefs[Keys.ENDLESS_BEST_SCORE] = 0
            prefs[Keys.ENDLESS_BEST_WAVE] = 0
            prefs[Keys.TOTAL_ENEMIES] = 0
            prefs[Keys.TOTAL_BOMBS] = 0
            prefs[Keys.TOTAL_MEDALS] = 0
            prefs[Keys.TOTAL_BOSSES] = 0
            prefs[Keys.TOTAL_SPECIALS] = 0
            prefs[Keys.TOTAL_SORTIES] = 0
            prefs[Keys.HIGHEST_COMBO] = 0
            prefs[Keys.NO_MISS_STAGES] = 0
            prefs[Keys.TOTAL_RARE_DEFEATED] = 0
            prefs[Keys.TOTAL_SECRET_DEFEATED] = 0
            prefs[Keys.TOTAL_TURRETS_DESTROYED] = 0
            prefs[Keys.TOTAL_MAX_POWER_REACHED] = 0
            prefs[Keys.REPLAY_STAGES_CLEARED] = 0
            prefs[Keys.TOTAL_SCORE_ACCUMULATED] = 0L
            prefs.remove(Keys.JETS_FLOWN_IDS)
            prefs.remove(Keys.TRACKED_TROPHY_ID)
            prefs.remove(Keys.SAVED_MISSION_DATA)
            prefs[Keys.LAST_SAVED_TIMESTAMP] = System.currentTimeMillis()
        }
    }
}
