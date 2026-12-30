package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LeaderboardEntry
import com.example.data.Localization
import com.example.data.PilotRunRecord
import com.example.data.TrophyLeaderboardEntry
import com.example.data.UiState
import com.example.game.model.JetType
import com.example.game.model.TrophyTier
import com.example.ui.components.CountryFlag
import com.example.ui.theme.AfterburnerGold
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ArcadeCyan
import com.example.ui.theme.CockpitBlack
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.RadarEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class LeaderboardTab {
    CAMPAIGN,
    ENDLESS,
    TROPHIES,
    MY_RUNS,
}

@Composable
fun LeaderboardScreen(
    currentUserId: String,
    pilotDisplayName: String,
    arcadeState: UiState<List<LeaderboardEntry>>,
    endlessState: UiState<List<LeaderboardEntry>>,
    trophyState: UiState<List<TrophyLeaderboardEntry>>,
    myRunsState: UiState<List<PilotRunRecord>>,
    selectedTabIndex: Int = 0,
    onSelectTabIndex: (Int) -> Unit = {},
    languageCode: String = "en",
    onBack: () -> Unit,
    onSignOut: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val tabs = LeaderboardTab.entries
    var localTabIndex by remember(selectedTabIndex) {
        mutableIntStateOf(selectedTabIndex.coerceIn(0, tabs.lastIndex))
    }
    val activeTab = tabs[localTabIndex.coerceIn(0, tabs.lastIndex)]
    val selectTab: (LeaderboardTab) -> Unit = { tab ->
        val idx = tabs.indexOf(tab)
        localTabIndex = idx
        onSelectTabIndex(idx)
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .background(CockpitSurface, RoundedCornerShape(10.dp))
                        .testTag("leaderboard_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to title",
                        tint = ArcadeCyan,
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = Localization.getString(languageCode, "squadron_rankings"),
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeCyan,
                        letterSpacing = 2.sp,
                    )
                    Text(
                        text = Localization.getString(languageCode, "leadership_board"),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                }

                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .size(48.dp)
                        .background(CockpitSurface, RoundedCornerShape(10.dp))
                        .testTag("sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign out of Google account",
                        tint = AlertCrimson,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Pilot Banner + Scoring Rules Summary
            Surface(
                color = CockpitCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ArcadeCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.MilitaryTech,
                                contentDescription = null,
                                tint = AfterburnerGold,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "PILOT: ${pilotDisplayName.uppercase()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "LIVE CLOUD SYNC",
                            style = MaterialTheme.typography.labelSmall,
                            color = RadarEmerald,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ScoringRuleChip(
                            label = "CHAIN x1–x10",
                            sub = "Kills & Medals",
                            color = AfterburnerGold,
                            modifier = Modifier.weight(1f),
                        )
                        ScoringRuleChip(
                            label = "CANCEL BONUS",
                            sub = "Bomb / Boss",
                            color = ArcadeCyan,
                            modifier = Modifier.weight(1f),
                        )
                        ScoringRuleChip(
                            label = "RANK S+ TO C",
                            sub = "No-Miss +10K",
                            color = RadarEmerald,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LeaderboardTabButton(
                    label = Localization.getString(languageCode, "tab_campaign"),
                    icon = Icons.Filled.EmojiEvents,
                    selected = activeTab == LeaderboardTab.CAMPAIGN,
                    accent = ArcadeCyan,
                    onClick = { selectTab(LeaderboardTab.CAMPAIGN) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("leaderboard_tab_arcade"),
                )
                LeaderboardTabButton(
                    label = Localization.getString(languageCode, "tab_endless"),
                    icon = Icons.Filled.AllInclusive,
                    selected = activeTab == LeaderboardTab.ENDLESS,
                    accent = AfterburnerGold,
                    onClick = { selectTab(LeaderboardTab.ENDLESS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("leaderboard_tab_endless"),
                )
                LeaderboardTabButton(
                    label = Localization.getString(languageCode, "tab_trophies"),
                    icon = Icons.Filled.MilitaryTech,
                    selected = activeTab == LeaderboardTab.TROPHIES,
                    accent = TrophyTier.PLATINUM.color,
                    onClick = { selectTab(LeaderboardTab.TROPHIES) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("leaderboard_tab_trophies"),
                )
                LeaderboardTabButton(
                    label = Localization.getString(languageCode, "tab_my_runs"),
                    icon = Icons.Filled.History,
                    selected = activeTab == LeaderboardTab.MY_RUNS,
                    accent = RadarEmerald,
                    onClick = { selectTab(LeaderboardTab.MY_RUNS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("leaderboard_tab_runs"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (activeTab) {
                LeaderboardTab.CAMPAIGN -> LeaderboardEntriesList(
                    state = arcadeState,
                    currentUserId = currentUserId,
                    isEndless = false,
                )
                LeaderboardTab.ENDLESS -> LeaderboardEntriesList(
                    state = endlessState,
                    currentUserId = currentUserId,
                    isEndless = true,
                )
                LeaderboardTab.TROPHIES -> TrophyLeaderboardList(
                    state = trophyState,
                    currentUserId = currentUserId,
                )
                LeaderboardTab.MY_RUNS -> MyRunsList(state = myRunsState)
            }
        }
    }
}

@Composable
private fun ScoringRuleChip(
    label: String,
    sub: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = CockpitSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = color,
                maxLines = 1,
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                color = TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LeaderboardTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.2f) else CockpitSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else CockpitBorder,
        ),
        modifier = modifier
            .height(48.dp)
            .pointerHoverIcon(PointerIcon.Hand),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else TextSecondary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.5.sp),
                color = if (selected) accent else TextSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LeaderboardEntriesList(
    state: UiState<List<LeaderboardEntry>>,
    currentUserId: String,
    isEndless: Boolean,
) {
    when (state) {
        UiState.Loading -> LoadingPanel("FETCHING SQUADRON RANKINGS...")
        is UiState.Error -> ErrorPanel(state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyPanel(
                    if (isEndless) "NO ENDLESS RECORDS YET.\nLAUNCH ENDLESS MODE TO CLAIM #1!"
                    else "NO CAMPAIGN RECORDS YET.\nCOMPLETE A SORTIE TO CLAIM #1!"
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(state.data, key = { _, item -> item.userId.ifBlank { item.id } }) { index, entry ->
                        LeaderboardEntryRow(
                            position = index + 1,
                            entry = entry,
                            isCurrentUser = entry.userId == currentUserId,
                            isEndless = isEndless,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardEntryRow(
    position: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean,
    isEndless: Boolean,
) {
    val rankColor = when (position) {
        1 -> AfterburnerGold
        2 -> Color(0xFFE2E8F0)
        3 -> Color(0xFFFB923C)
        else -> TextSecondary
    }
    val gradeColor = rankGradeColor(entry.pilotRank)

    Surface(
        color = if (isCurrentUser) ArcadeCyan.copy(alpha = 0.14f) else CockpitCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isCurrentUser || position == 1) 1.5.dp else 1.dp,
            color = when {
                isCurrentUser -> ArcadeCyan
                position == 1 -> AfterburnerGold.copy(alpha = 0.7f)
                else -> CockpitBorder
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Standing Position
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(rankColor.copy(alpha = 0.14f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "#$position",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = rankColor,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.pilotName.ifBlank { "ACE PILOT" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isCurrentUser) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = ArcadeCyan.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Text(
                                text = "YOU",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = ArcadeCyan,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                val entryJet = JetType.fromCallsign(entry.jetCallsign)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (entryJet != null) {
                        CountryFlag(country = entryJet.country, width = 18.dp, height = 12.dp)
                    }
                    Text(
                        text = if (isEndless) {
                            "${entry.jetCallsign} • WAVE ${entry.endlessWave} • MAX x${entry.maxCombo.coerceAtLeast(1L)}"
                        } else {
                            "${entry.jetCallsign} • STG ${entry.stageReached}/1000 • MAX x${entry.maxCombo.coerceAtLeast(1L)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Pilot Rank Grade Pill
            Surface(
                color = gradeColor.copy(alpha = 0.18f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, gradeColor.copy(alpha = 0.65f)),
            ) {
                Text(
                    text = entry.pilotRank.ifBlank { "C" },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = gradeColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Final Score
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = entry.score.toString().padStart(7, '0'),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (position == 1) AfterburnerGold else TextPrimary,
                )
                Text(
                    text = "${entry.enemiesDestroyed} KILLS",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun TrophyLeaderboardList(
    state: UiState<List<TrophyLeaderboardEntry>>,
    currentUserId: String,
) {
    when (state) {
        UiState.Loading -> LoadingPanel("FETCHING TROPHY HUNTER RANKINGS...")
        is UiState.Error -> ErrorPanel(state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyPanel("NO TROPHY HUNTERS RANKED YET.\nEARN TROPHIES IN COMBAT TO CLIMB THE VAULT BOARD!")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(state.data, key = { _, item -> item.userId.ifBlank { item.id } }) { index, entry ->
                        TrophyLeaderboardRow(
                            position = index + 1,
                            entry = entry,
                            isCurrentUser = entry.userId == currentUserId,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrophyLeaderboardRow(
    position: Int,
    entry: TrophyLeaderboardEntry,
    isCurrentUser: Boolean,
) {
    val rankColor = when (position) {
        1 -> AfterburnerGold
        2 -> TrophyTier.SILVER.color
        3 -> TrophyTier.BRONZE.color
        else -> TextSecondary
    }

    Surface(
        color = if (isCurrentUser) ArcadeCyan.copy(alpha = 0.14f) else CockpitCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isCurrentUser || position == 1) 1.5.dp else 1.dp,
            color = when {
                isCurrentUser -> ArcadeCyan
                position == 1 -> AfterburnerGold.copy(alpha = 0.75f)
                else -> CockpitBorder
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(rankColor.copy(alpha = 0.14f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "#$position",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = rankColor,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.pilotName.ifBlank { "ACE PILOT" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isCurrentUser) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = ArcadeCyan.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(4.dp),
                        ) {
                            Text(
                                text = "YOU",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = ArcadeCyan,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                val jet = JetType.fromCallsign(entry.favoriteJetCallsign) ?: JetType.fromId(entry.favoriteJetId)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    CountryFlag(country = jet.country, width = 18.dp, height = 12.dp)
                    Text(
                        text = "LV ${entry.trophyLevel} • P:${entry.platinumCount} G:${entry.goldCount} S:${entry.silverCount} B:${entry.bronzeCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                color = TrophyTier.PLATINUM.color.copy(alpha = 0.16f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, TrophyTier.PLATINUM.color.copy(alpha = 0.6f)),
            ) {
                Text(
                    text = "${entry.unlockedCount}/100",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TrophyTier.PLATINUM.color,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${entry.trophyPoints}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (position == 1) AfterburnerGold else TextPrimary,
                )
                Text(
                    text = "TROPHY PTS",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun MyRunsList(
    state: UiState<List<PilotRunRecord>>,
) {
    when (state) {
        UiState.Loading -> LoadingPanel("LOADING YOUR SORTIE LOGS...")
        is UiState.Error -> ErrorPanel(state.message)
        is UiState.Success -> {
            if (state.data.isEmpty()) {
                EmptyPanel("NO SORTIES LOGGED YET.\nFLY A MISSION TO RECORD YOUR SCORE BREAKDOWN!")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(state.data, key = { idx, item -> item.id.ifBlank { "run_$idx" } }) { _, run ->
                        PilotRunCard(run)
                    }
                }
            }
        }
    }
}

@Composable
private fun PilotRunCard(run: PilotRunRecord) {
    val isEndless = run.mode == "ENDLESS"
    val modeColor = if (isEndless) AfterburnerGold else ArcadeCyan
    val gradeColor = rankGradeColor(run.pilotRank)

    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CockpitBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = modeColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = if (isEndless) "ENDLESS W${run.endlessWave}" else "CAMPAIGN STG ${run.stageReached}/1000",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = modeColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    val runJet = JetType.fromCallsign(run.jetCallsign)
                    if (runJet != null) {
                        CountryFlag(country = runJet.country, width = 18.dp, height = 12.dp)
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = run.jetCallsign,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = gradeColor.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, gradeColor.copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = "RANK ${run.pilotRank}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = gradeColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = run.score.toString().padStart(7, '0'),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AfterburnerGold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ScoreStatBox("COMBAT", run.combatScore, TextPrimary, Modifier.weight(1f))
                ScoreStatBox("MEDALS", run.medalScore, AfterburnerGold, Modifier.weight(1f))
                ScoreStatBox("CANCEL", run.cancelBonusScore, ArcadeCyan, Modifier.weight(1f))
                ScoreStatBox("CLEAR", run.clearBonusScore, RadarEmerald, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "PEAK CHAIN: x${run.maxCombo.coerceAtLeast(1L)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PlasmaViolet,
                )
                Text(
                    text = "${run.enemiesDestroyed} KILLS • ${run.medalsCollected} MEDALS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun ScoreStatBox(
    label: String,
    value: Long,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = CockpitSurface,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = TextSecondary,
                maxLines = 1,
            )
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                color = valueColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LoadingPanel(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = ArcadeCyan)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.labelLarge,
                color = ArcadeCyan,
            )
        }
    }
}

@Composable
private fun ErrorPanel(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = AlertCrimson.copy(alpha = 0.14f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, AlertCrimson),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Bolt, contentDescription = null, tint = AlertCrimson)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun EmptyPanel(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = AfterburnerGold.copy(alpha = 0.7f),
                modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

fun rankGradeColor(rank: String): Color = when (rank) {
    "S+" -> AfterburnerGold
    "S" -> ArcadeCyan
    "A" -> RadarEmerald
    "B" -> PlasmaViolet
    else -> TextSecondary
}
