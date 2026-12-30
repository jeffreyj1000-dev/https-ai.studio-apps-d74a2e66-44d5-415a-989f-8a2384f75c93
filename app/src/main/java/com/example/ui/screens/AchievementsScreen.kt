package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArcadeStats
import com.example.data.Localization
import com.example.game.model.AchievementEvaluator
import com.example.game.model.AchievementStatus
import com.example.game.model.TrophyCategory
import com.example.game.model.TrophySummary
import com.example.game.model.TrophyTier
import com.example.ui.components.PlayStationTrophyBadge
import com.example.ui.components.mouseWheelHorizontalScroll
import com.example.ui.theme.ArcadeCyan
import com.example.ui.theme.CockpitBlack
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.RadarEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class TrophyFilterMode(val label: String) {
    ALL("ALL (100)"),
    NEXT("NEXT TO EARN"),
    EARNED("EARNED"),
}

@Composable
fun AchievementsScreen(
    stats: ArcadeStats,
    trackedTrophyId: String = stats.trackedTrophyId,
    languageCode: String = stats.selectedLanguage,
    onPinTrophy: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val statuses = remember(stats) { AchievementEvaluator.evaluateAll(stats) }
    val summary = remember(statuses) { AchievementEvaluator.summarize(statuses) }

    var filterMode by remember { mutableStateOf(TrophyFilterMode.ALL) }
    var selectedTier by remember { mutableStateOf<TrophyTier?>(null) }
    var selectedCategory by remember { mutableStateOf<TrophyCategory?>(null) }

    val filteredStatuses = remember(statuses, filterMode, selectedTier, selectedCategory) {
        statuses
            .filter { status ->
                val matchesMode = when (filterMode) {
                    TrophyFilterMode.ALL -> true
                    TrophyFilterMode.NEXT -> !status.isUnlocked
                    TrophyFilterMode.EARNED -> status.isUnlocked
                }
                val matchesTier = selectedTier == null || status.achievement.tier == selectedTier
                val matchesCat = selectedCategory == null || status.achievement.category == selectedCategory
                matchesMode && matchesTier && matchesCat
            }
            .let { list ->
                if (filterMode == TrophyFilterMode.NEXT) {
                    list.sortedWith(
                        compareByDescending<AchievementStatus> { it.progressFraction }
                            .thenByDescending { it.achievement.tier.sortOrder }
                            .thenBy { it.achievement.target }
                    )
                } else {
                    list
                }
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitBlack),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 780.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onBack,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CockpitSurface,
                        contentColor = ArcadeCyan,
                    ),
                    border = BorderStroke(1.dp, ArcadeCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("achievements_back_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(Localization.getString(languageCode, "back"), style = MaterialTheme.typography.labelLarge)
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Localization.getString(languageCode, "trophy_vault"),
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeCyan,
                        letterSpacing = 2.sp,
                    )
                    Text(
                        text = "${summary.unlockedCount} / ${summary.totalTrophies} ${Localization.getString(languageCode, "trophies_count_suffix")}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TrophyTier.GOLD.color,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // PlayStation-style Trophy Summary Card
            TrophyVaultSummaryCard(summary = summary)

            Spacer(modifier = Modifier.height(10.dp))

            // Primary Status Filter Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (mode in TrophyFilterMode.entries) {
                    val selected = filterMode == mode
                    val labelKey = when (mode) {
                        TrophyFilterMode.ALL -> "filter_all_100"
                        TrophyFilterMode.NEXT -> "filter_next"
                        TrophyFilterMode.EARNED -> "filter_earned"
                    }
                    FilterChipSurface(
                        label = Localization.getString(languageCode, labelKey),
                        selected = selected,
                        accent = ArcadeCyan,
                        onClick = { filterMode = mode },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Tier + Category Filter Strip
            val chipScrollState = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(chipScrollState)
                    .mouseWheelHorizontalScroll(chipScrollState),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChipSurface(
                    label = "ALL TIERS",
                    selected = selectedTier == null,
                    accent = ArcadeCyan,
                    onClick = { selectedTier = null },
                )
                for (tier in TrophyTier.entries) {
                    FilterChipSurface(
                        label = tier.label,
                        selected = selectedTier == tier,
                        accent = tier.color,
                        onClick = { selectedTier = if (selectedTier == tier) null else tier },
                    )
                }
                for (cat in TrophyCategory.entries) {
                    FilterChipSurface(
                        label = cat.label,
                        selected = selectedCategory == cat,
                        accent = RadarEmerald,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 100 Trophies List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(
                    items = filteredStatuses,
                    key = { it.achievement.id },
                ) { status ->
                    TrophyVaultCard(
                        status = status,
                        isPinned = trackedTrophyId == status.achievement.id,
                        onPinToggle = {
                            onPinTrophy(
                                if (trackedTrophyId == status.achievement.id) "" else status.achievement.id
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrophyVaultSummaryCard(summary: TrophySummary) {
    val completionFraction =
        (summary.unlockedCount.toFloat() / summary.totalTrophies.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, TrophyTier.GOLD.color.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = ArcadeCyan.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, ArcadeCyan),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "TROPHY LV",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = ArcadeCyan,
                            )
                            Text(
                                text = "${summary.trophyLevel}",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                                color = TextPrimary,
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "${summary.totalTrophyPoints} / ${summary.maxTrophyPoints} PTS",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TrophyTier.GOLD.color,
                        )
                        Text(
                            text = "${(completionFraction * 100f).toInt()}% COMPLETION",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                }

                // Platinum earned indicator
                PlayStationTrophyBadge(
                    tier = TrophyTier.PLATINUM,
                    unlocked = summary.platinumCount > 0,
                    sizeDp = 38,
                )
            }

            // Tier counts row (P / G / S / B)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TierCounterPill(TrophyTier.PLATINUM, summary.platinumCount, AchievementEvaluator.MAX_PLATINUM, Modifier.weight(1f))
                TierCounterPill(TrophyTier.GOLD, summary.goldCount, AchievementEvaluator.MAX_GOLD, Modifier.weight(1f))
                TierCounterPill(TrophyTier.SILVER, summary.silverCount, AchievementEvaluator.MAX_SILVER, Modifier.weight(1f))
                TierCounterPill(TrophyTier.BRONZE, summary.bronzeCount, AchievementEvaluator.MAX_BRONZE, Modifier.weight(1f))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .background(CockpitBlack, RoundedCornerShape(4.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(completionFraction)
                        .height(7.dp)
                        .background(TrophyTier.GOLD.color, RoundedCornerShape(4.dp)),
                )
            }
        }
    }
}

@Composable
private fun TierCounterPill(
    tier: TrophyTier,
    count: Int,
    maxCount: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = CockpitSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, tier.color.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = tier.color,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$count/$maxCount",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (count > 0) tier.color else TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FilterChipSurface(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.2f) else CockpitSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) accent else CockpitBorder),
        modifier = modifier.height(36.dp),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (selected) accent else TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TrophyVaultCard(
    status: AchievementStatus,
    isPinned: Boolean,
    onPinToggle: () -> Unit,
) {
    val ach = status.achievement
    val tier = ach.tier

    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.5.dp,
            color = when {
                status.isUnlocked -> tier.color.copy(alpha = 0.85f)
                isPinned -> ArcadeCyan
                else -> CockpitBorder
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("achievement_item_${ach.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    color = if (status.isUnlocked) tier.color.copy(alpha = 0.22f) else CockpitSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, if (status.isUnlocked) tier.color else CockpitBorder),
                    modifier = Modifier.size(46.dp),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (status.isUnlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (status.isUnlocked) tier.color else tier.color.copy(alpha = 0.5f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                color = tier.color.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.8.dp, tier.color.copy(alpha = 0.65f)),
                            ) {
                                Text(
                                    text = tier.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                    ),
                                    color = tier.color,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                            Text(
                                text = ach.category.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = TextSecondary,
                            )
                        }
                        Text(
                            text = "+${ach.rewardPoints} PTS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = tier.color,
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = ach.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (status.isUnlocked) TextPrimary else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = ach.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }

            // Explicit How-To-Obtain Callout
            Surface(
                color = CockpitSurface,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, ArcadeCyan.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = ArcadeCyan,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "HOW TO OBTAIN: ${ach.howToObtain}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = ArcadeCyan.copy(alpha = 0.92f),
                    )
                }
            }

            // Progress Bar + Pin-to-HUD / Earned Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .background(CockpitBlack, RoundedCornerShape(3.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(status.progressFraction)
                            .height(6.dp)
                            .background(
                                color = if (status.isUnlocked) RadarEmerald else tier.color,
                                shape = RoundedCornerShape(3.dp),
                            ),
                    )
                }
                Text(
                    text = "${status.progress} / ${ach.target}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (status.isUnlocked) RadarEmerald else TextSecondary,
                )
                if (status.isUnlocked) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Unlocked",
                        tint = RadarEmerald,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    OutlinedButton(
                        onClick = onPinToggle,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isPinned) ArcadeCyan else CockpitBorder),
                        modifier = Modifier.height(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = null,
                            tint = if (isPinned) ArcadeCyan else TextSecondary,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isPinned) "HUD PINNED" else "PIN TO HUD",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = if (isPinned) ArcadeCyan else TextSecondary,
                        )
                    }
                }
            }
        }
    }
}
