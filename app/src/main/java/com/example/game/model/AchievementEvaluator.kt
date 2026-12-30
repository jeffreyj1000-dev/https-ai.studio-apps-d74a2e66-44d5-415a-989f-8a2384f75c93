package com.example.game.model

import com.example.data.ArcadeStats

object AchievementEvaluator {

    const val TOTAL_TROPHIES = 100
    const val STANDARD_TROPHIES = 99
    const val MAX_TROPHY_POINTS = 2985
    const val MAX_PLATINUM = 1
    const val MAX_GOLD = 11
    const val MAX_SILVER = 25
    const val MAX_BRONZE = 63

    fun evaluateAll(stats: ArcadeStats, liveHud: HudSnapshot? = null): List<AchievementStatus> {
        val unsavedScore = if (liveHud != null && liveHud.phase !in setOf(PlayPhase.STAGE_CLEAR, PlayPhase.VICTORY, PlayPhase.GAME_OVER)) {
            liveHud.score.coerceAtLeast(0)
        } else {
            0
        }
        val effectiveTopScore = maxOf(stats.topScore, liveHud?.score ?: 0)
        val effectiveEndlessScore = if (liveHud?.mode == GameMode.ENDLESS) {
            maxOf(stats.endlessBestScore, liveHud.score)
        } else {
            stats.endlessBestScore
        }
        val effectiveEndlessWave = if (liveHud?.mode == GameMode.ENDLESS) {
            maxOf(stats.endlessBestWave, liveHud.endlessWave)
        } else {
            stats.endlessBestWave
        }
        val effectiveCombo = maxOf(stats.highestCombo, liveHud?.maxCombo ?: 0)
        val liveActive = liveHud != null && liveHud.phase !in setOf(PlayPhase.STAGE_CLEAR, PlayPhase.VICTORY, PlayPhase.GAME_OVER)
        val effectiveEnemies = stats.totalEnemiesDestroyed + (if (liveActive) liveHud?.enemiesDestroyed ?: 0 else 0)
        val effectiveMedals = stats.totalMedalsCollected + (if (liveActive) liveHud?.medalsCollected ?: 0 else 0)
        val effectiveBombs = stats.totalBombsUsed + (if (liveActive) liveHud?.bombsUsed ?: 0 else 0)
        val effectiveSpecials = stats.totalSpecialsUsed + (if (liveActive) liveHud?.specialsUsed ?: 0 else 0)
        val effectiveBosses = stats.totalBossesDefeated + (if (liveActive) liveHud?.bossesDefeated ?: 0 else 0)
        val effectiveRareDefeated = stats.totalRareDefeated + (if (liveActive) liveHud?.rareEnemiesDefeated ?: 0 else 0)
        val effectiveSecretDefeated = stats.totalSecretDefeated + (if (liveActive) liveHud?.secretEnemiesDefeated ?: 0 else 0)
        val effectiveTurretsDestroyed = stats.totalTurretsDestroyed + (if (liveActive) liveHud?.turretsDestroyed ?: 0 else 0)
        val effectiveMaxPowerReached = stats.totalMaxPowerReached + (if (liveActive) liveHud?.maxPowerReachedCount ?: 0 else 0)
        val effectiveCareerScore = (stats.totalScoreAccumulated + unsavedScore.toLong())
            .coerceAtMost(Int.MAX_VALUE.toLong())
            .toInt()
        val effectiveJetsCount = if (liveHud != null) {
            (stats.jetsFlownIds + liveHud.jetType.id).size
        } else {
            stats.jetsFlownIds.size
        }
        val totalCampaignStages = stats.totalCampaignStagesCleared

        val standardEntries = AchievementId.entries.filter { it != AchievementId.PLATINUM_SKY_MARSHAL }
        val standardStatuses = standardEntries.map { id ->
            val progress = when (id) {
                // Campaign I: Emerald Shield
                AchievementId.FIRST_FLIGHT,
                AchievementId.FOREST_SCOUT,
                AchievementId.FOREST_VANGUARD,
                AchievementId.FOREST_BREAKER,
                AchievementId.STAGE_VETERAN,
                AchievementId.FOREST_CONQUEROR,
                AchievementId.CENTURION,
                -> stats.campaign1Cleared

                // Campaign II: Desert Fury
                AchievementId.DESERT_SORTIE,
                AchievementId.DESERT_RAID,
                AchievementId.DESERT_MIRAGE,
                AchievementId.DESERT_STORM,
                AchievementId.DESERT_MARSHAL,
                AchievementId.DESERT_OVERLORD,
                AchievementId.DESERT_EMPEROR,
                -> stats.campaign2Cleared

                // Campaign III: Crimson Eclipse
                AchievementId.CITADEL_BREACH,
                AchievementId.CITADEL_ASSAULT,
                AchievementId.CITADEL_TRENCH,
                AchievementId.CITADEL_VANGUARD,
                AchievementId.CITADEL_SIEGE,
                AchievementId.CITADEL_DESTROYER,
                AchievementId.CITADEL_SUPREME,
                -> stats.campaign3Cleared

                // Combined Campaigns
                AchievementId.MULTI_FRONT_3,
                AchievementId.MULTI_FRONT_15,
                AchievementId.MULTI_FRONT_50,
                AchievementId.MULTI_FRONT_150,
                AchievementId.GRAND_CAMPAIGN_300,
                -> totalCampaignStages

                // Combat Kills
                AchievementId.KILL_10,
                AchievementId.KILL_50,
                AchievementId.ENEMY_HUNTER_100,
                AchievementId.ENEMY_HUNTER_500,
                AchievementId.ENEMY_HUNTER_1000,
                AchievementId.KILL_5000,
                AchievementId.KILL_10000,
                AchievementId.KILL_25000,
                AchievementId.ENEMY_HUNTER_50K,
                -> effectiveEnemies

                // Rare Hunts
                AchievementId.RARE_HUNTER_1,
                AchievementId.RARE_HUNTER_10,
                AchievementId.RARE_HUNTER_35,
                -> effectiveRareDefeated

                // Combos
                AchievementId.COMBO_X3,
                AchievementId.COMBO_X5,
                AchievementId.COMBO_X8,
                AchievementId.COMBO_MAX_X10,
                -> effectiveCombo

                // Bosses
                AchievementId.BOSS_SLAYER_1,
                AchievementId.BOSS_SLAYER_5,
                AchievementId.BOSS_SLAYER_10,
                AchievementId.BOSS_SLAYER_50,
                AchievementId.BOSS_SLAYER_75,
                AchievementId.BOSS_GODSLAYER_100,
                -> effectiveBosses

                // Secret Hunts
                AchievementId.SECRET_HUNTER_1,
                AchievementId.SECRET_HUNTER_5,
                AchievementId.SECRET_HUNTER_15,
                -> effectiveSecretDefeated

                // Breakable Boss Parts
                AchievementId.PARTS_BREAKER_1,
                AchievementId.PARTS_BREAKER_15,
                AchievementId.PARTS_BREAKER_50,
                -> effectiveTurretsDestroyed

                // Bombs
                AchievementId.BOMB_1,
                AchievementId.BOMB_10,
                AchievementId.BOMB_SPECIALIST,
                AchievementId.BOMB_100,
                -> effectiveBombs

                // Specials
                AchievementId.SPECIAL_1,
                AchievementId.SPECIAL_15,
                AchievementId.SPECIAL_60,
                AchievementId.SPECIAL_120,
                -> effectiveSpecials

                // Medals
                AchievementId.MEDAL_5,
                AchievementId.MEDAL_100,
                AchievementId.MEDAL_300,
                AchievementId.MEDAL_750,
                -> effectiveMedals

                // Lv.4 Power Overdrive
                AchievementId.OVERDRIVE_POWER_1,
                AchievementId.OVERDRIVE_POWER_10,
                -> effectiveMaxPowerReached

                // Jets Flown
                AchievementId.JETS_2,
                AchievementId.JETS_5,
                AchievementId.JETS_10,
                AchievementId.JETS_20,
                AchievementId.WORLD_SQUADRON_33,
                -> effectiveJetsCount

                // Endless Waves
                AchievementId.ENDLESS_WAVE_2,
                AchievementId.ENDLESS_WAVE_5,
                AchievementId.ENDLESS_SURVIVOR,
                AchievementId.ENDLESS_WAVE_20,
                AchievementId.ENDLESS_WAVE_35,
                AchievementId.ENDLESS_LEGEND_50,
                -> effectiveEndlessWave

                // Endless Score
                AchievementId.ENDLESS_SCORE_25K,
                AchievementId.ENDLESS_SCORE_75K,
                AchievementId.ENDLESS_SCORE_150K,
                AchievementId.ENDLESS_SCORE_350K,
                -> effectiveEndlessScore

                // High Score
                AchievementId.HIGH_SCORER_100K,
                AchievementId.HIGH_SCORER_250K,
                AchievementId.HIGH_SCORER_500K,
                AchievementId.HIGH_SCORER_1M,
                AchievementId.HIGH_SCORER_5M,
                -> effectiveTopScore

                // Career Score
                AchievementId.CAREER_SCORE_250K,
                AchievementId.CAREER_SCORE_1M,
                AchievementId.CAREER_TYCOON_10M,
                -> effectiveCareerScore

                // Sorties
                AchievementId.SORTIES_1,
                AchievementId.SORTIES_15,
                AchievementId.SORTIES_40,
                -> stats.totalSortiesPlayed

                // Replayed Stage Victories
                AchievementId.REPLAY_VICTORY_1,
                AchievementId.REPLAY_VICTORY_5,
                -> stats.replayedStagesCleared

                // No-Miss Stages
                AchievementId.UNTOUCHABLE_1,
                AchievementId.UNTOUCHABLE_5,
                AchievementId.UNTOUCHABLE_15,
                -> stats.noMissStagesCleared

                AchievementId.PLATINUM_SKY_MARSHAL -> 0
            }

            AchievementStatus(
                achievement = id,
                progress = progress.coerceIn(0, id.target),
                isUnlocked = progress >= id.target,
            )
        }

        val unlockedStandardCount = standardStatuses.count { it.isUnlocked }
        val platinumStatus = AchievementStatus(
            achievement = AchievementId.PLATINUM_SKY_MARSHAL,
            progress = unlockedStandardCount.coerceIn(0, STANDARD_TROPHIES),
            isUnlocked = unlockedStandardCount >= STANDARD_TROPHIES,
        )

        return standardStatuses + platinumStatus
    }

    fun summarize(statuses: List<AchievementStatus>): TrophySummary {
        var platinum = 0
        var gold = 0
        var silver = 0
        var bronze = 0
        var points = 0
        for (status in statuses) {
            if (status.isUnlocked) {
                points += status.achievement.tier.points
                when (status.achievement.tier) {
                    TrophyTier.PLATINUM -> platinum++
                    TrophyTier.GOLD -> gold++
                    TrophyTier.SILVER -> silver++
                    TrophyTier.BRONZE -> bronze++
                }
            }
        }
        val unlockedCount = platinum + gold + silver + bronze
        // PlayStation-style Trophy Level progression (1..100): every 30 Trophy XP advances early levels cleanly
        val pointsPerLevel = 30
        val trophyLevel = (1 + (points / pointsPerLevel)).coerceIn(1, 100)
        val levelProgress = if (trophyLevel >= 100) {
            1f
        } else {
            ((points % pointsPerLevel).toFloat() / pointsPerLevel.toFloat()).coerceIn(0f, 1f)
        }

        return TrophySummary(
            totalTrophies = statuses.size,
            unlockedCount = unlockedCount,
            platinumCount = platinum,
            goldCount = gold,
            silverCount = silver,
            bronzeCount = bronze,
            totalTrophyPoints = points,
            maxTrophyPoints = MAX_TROPHY_POINTS,
            trophyLevel = trophyLevel,
            levelProgressFraction = levelProgress,
        )
    }

    /**
     * Picks the primary trophy target for the dedicated in-game Trophy HUD:
     * 1) If the user pinned a specific locked trophy, return that trophy.
     * 2) Otherwise pick the locked trophy closest to completion (highest progressFraction, tie-breaking by lower tier/ordinal).
     * 3) If all 100 are unlocked, return Platinum as the mastered showcase trophy.
     */
    fun pickHudTarget(
        statuses: List<AchievementStatus>,
        trackedTrophyId: String,
    ): AchievementStatus? {
        if (statuses.isEmpty()) return null
        if (trackedTrophyId.isNotBlank()) {
            val pinned = statuses.firstOrNull { it.achievement.id == trackedTrophyId && !it.isUnlocked }
            if (pinned != null) return pinned
        }
        val locked = statuses.filter { !it.isUnlocked }
        if (locked.isEmpty()) {
            return statuses.firstOrNull { it.achievement == AchievementId.PLATINUM_SKY_MARSHAL }
        }
        return locked.sortedWith(
            compareByDescending<AchievementStatus> { it.progressFraction }
                .thenByDescending { it.achievement.tier.sortOrder }
                .thenBy { it.achievement.target }
                .thenBy { it.achievement.ordinal }
        ).first()
    }

    fun pickObtainGuideList(
        statuses: List<AchievementStatus>,
        trackedTrophyId: String,
        limit: Int = 5,
    ): List<AchievementStatus> {
        val locked = statuses.filter { !it.isUnlocked }
        if (locked.isEmpty()) {
            return statuses.filter { it.achievement == AchievementId.PLATINUM_SKY_MARSHAL }
        }
        return locked.sortedWith(
            compareByDescending<AchievementStatus> { it.achievement.id == trackedTrophyId }
                .thenByDescending { it.progressFraction }
                .thenByDescending { it.achievement.tier.sortOrder }
                .thenBy { it.achievement.target }
        ).take(limit)
    }

    fun totalUnlockedPoints(stats: ArcadeStats): Int =
        evaluateAll(stats)
            .filter { it.isUnlocked }
            .sumOf { it.achievement.rewardPoints }
}
