package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArcadeStats
import com.example.game.model.CampaignPack
import com.example.game.model.FighterCategory
import com.example.game.model.FighterSortOption
import com.example.game.model.GameMode
import com.example.game.model.JetType
import com.example.game.model.fireRateRating
import com.example.game.model.sortBadgeText
import com.example.game.model.sortedByOption
import com.example.game.sprites.SpriteAtlas
import com.example.ui.components.CampaignAndStageSelector
import com.example.ui.components.CountryFlag
import com.example.ui.components.FighterShieldAndStatsCard
import com.example.ui.components.FighterSpotlightHeaderCard
import com.example.ui.components.FireRatePowerUpCard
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
import kotlin.math.roundToInt

@Composable
fun HangarScreen(
    stats: ArcadeStats,
    selectedStage: Int,
    selectedMode: GameMode,
    onSelectJet: (JetType) -> Unit,
    onSelectCampaign: (CampaignPack) -> Unit,
    onSelectStage: (Int) -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onLaunchMission: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val selectedJet = JetType.fromId(stats.selectedJetId)
    val selectedCampaign = CampaignPack.fromId(stats.selectedCampaignId)
    var selectedCategory by remember { mutableStateOf(FighterCategory.ALL) }
    var sortOption by remember { mutableStateOf(FighterSortOption.UNIT) }
    var previewPowerLevel by remember { mutableIntStateOf(1) }
    var showStagePicker by remember { mutableStateOf(false) }
    var animClock by remember { mutableFloatStateOf(0f) }

    val visibleJets = remember(selectedCategory, sortOption) {
        val filtered = if (selectedCategory == FighterCategory.ALL) {
            JetType.entries
        } else {
            JetType.entries.filter { it.category == selectedCategory }
        }
        filtered.sortedByOption(sortOption)
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    animClock += ((nanos - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                }
                lastNanos = nanos
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(CockpitBlack, Color(0xFF0C152B), CockpitBlack)
                )
            )
            .testTag("fighter_select_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            FighterSelectTopBar(
                selectedJet = selectedJet,
                onBack = onBack,
            )

            Spacer(modifier = Modifier.height(10.dp))

            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                val isWideLayout = maxWidth >= 700.dp

                if (isWideLayout) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        // Left Pane: Category + Stat Sort + Fighter Grid
                        Column(
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight(),
                        ) {
                            FilterAndSortBar(
                                selectedCategory = selectedCategory,
                                sortOption = sortOption,
                                onSelectCategory = { selectedCategory = it },
                                onSelectSort = { sortOption = it },
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 160.dp),
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(bottom = 8.dp),
                            ) {
                                items(visibleJets, key = { it.id }) { jet ->
                                    FighterGridTile(
                                        jet = jet,
                                        isSelected = jet == selectedJet,
                                        sortOption = sortOption,
                                        onClick = { onSelectJet(jet) },
                                    )
                                }
                            }
                        }

                        // Right Pane: Detailed Telemetry, Shield, Fire Rate & Power-Ups + Deploy
                        Column(
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                FighterSpotlightHeaderCard(
                                    jet = selectedJet,
                                    animClock = animClock,
                                    previewPowerLevel = previewPowerLevel,
                                )
                                FighterShieldAndStatsCard(jet = selectedJet)
                                FireRatePowerUpCard(
                                    jet = selectedJet,
                                    previewPowerLevel = previewPowerLevel,
                                    onSelectPowerLevel = { previewPowerLevel = it },
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            MissionDeployFooter(
                                stats = stats,
                                selectedJet = selectedJet,
                                selectedCampaign = selectedCampaign,
                                selectedStage = selectedStage,
                                selectedMode = selectedMode,
                                showStagePicker = showStagePicker,
                                onToggleStagePicker = { showStagePicker = !showStagePicker },
                                onSelectMode = onSelectMode,
                                onSelectCampaign = onSelectCampaign,
                                onSelectStage = onSelectStage,
                                onLaunchMission = onLaunchMission,
                            )
                        }
                    }
                } else {
                    // Compact Portrait Layout: Unified Scrollable Inspector + Grid + Pinned Deploy Footer
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 152.dp),
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 10.dp),
                        ) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "spotlight_header") {
                                FighterSpotlightHeaderCard(
                                    jet = selectedJet,
                                    animClock = animClock,
                                    previewPowerLevel = previewPowerLevel,
                                )
                            }
                            item(span = { GridItemSpan(maxLineSpan) }, key = "shield_stats_card") {
                                FighterShieldAndStatsCard(jet = selectedJet)
                            }
                            item(span = { GridItemSpan(maxLineSpan) }, key = "fire_rate_powerup_card") {
                                FireRatePowerUpCard(
                                    jet = selectedJet,
                                    previewPowerLevel = previewPowerLevel,
                                    onSelectPowerLevel = { previewPowerLevel = it },
                                )
                            }
                            item(span = { GridItemSpan(maxLineSpan) }, key = "filter_sort_bar") {
                                FilterAndSortBar(
                                    selectedCategory = selectedCategory,
                                    sortOption = sortOption,
                                    onSelectCategory = { selectedCategory = it },
                                    onSelectSort = { sortOption = it },
                                )
                            }
                            items(visibleJets, key = { it.id }) { jet ->
                                FighterGridTile(
                                    jet = jet,
                                    isSelected = jet == selectedJet,
                                    sortOption = sortOption,
                                    onClick = { onSelectJet(jet) },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        MissionDeployFooter(
                            stats = stats,
                            selectedJet = selectedJet,
                            selectedCampaign = selectedCampaign,
                            selectedStage = selectedStage,
                            selectedMode = selectedMode,
                            showStagePicker = showStagePicker,
                            onToggleStagePicker = { showStagePicker = !showStagePicker },
                            onSelectMode = onSelectMode,
                            onSelectCampaign = onSelectCampaign,
                            onSelectStage = onSelectStage,
                            onLaunchMission = onLaunchMission,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FighterSelectTopBar(
    selectedJet: JetType,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .background(CockpitSurface, RoundedCornerShape(10.dp))
                    .border(1.dp, CockpitBorder, RoundedCornerShape(10.dp))
                    .testTag("hangar_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to title",
                    tint = ArcadeCyan,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "FIGHTER JET SELECT",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${JetType.entries.size} AIRCRAFT • SHIELDS & POWER-UPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcadeCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, selectedJet.accentColor.copy(alpha = 0.7f)),
        ) {
            Text(
                text = "${selectedJet.unitNumber.toString().padStart(2, '0')} / ${JetType.entries.size}",
                style = MaterialTheme.typography.labelLarge,
                color = selectedJet.accentColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun FilterAndSortBar(
    selectedCategory: FighterCategory,
    sortOption: FighterSortOption,
    onSelectCategory: (FighterCategory) -> Unit,
    onSelectSort: (FighterSortOption) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FighterCategory.entries.forEach { category ->
                val active = category == selectedCategory
                Surface(
                    onClick = { onSelectCategory(category) },
                    color = if (active) ArcadeCyan.copy(alpha = 0.2f) else CockpitSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) ArcadeCyan else CockpitBorder,
                    ),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("hangar_filter_${category.name}"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ArcadeCyan else TextSecondary,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SORT:",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = TextSecondary,
                modifier = Modifier.padding(end = 2.dp),
            )
            FighterSortOption.entries.forEach { option ->
                val active = option == sortOption
                Surface(
                    onClick = { onSelectSort(option) },
                    color = if (active) AfterburnerGold.copy(alpha = 0.2f) else CockpitBlack,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(
                        width = if (active) 1.5.dp else 1.dp,
                        color = if (active) AfterburnerGold else CockpitBorder,
                    ),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("sort_option_${option.name}"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = if (active) AfterburnerGold else TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FighterGridTile(
    jet: JetType,
    isSelected: Boolean,
    sortOption: FighterSortOption,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = if (isSelected) CockpitCard else CockpitSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) jet.accentColor else CockpitBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hangar_jet_${jet.id}"),
    ) {
        Column(modifier = Modifier.padding(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(CockpitBlack, RoundedCornerShape(8.dp))
                        .border(1.dp, jet.accentColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sprite = SpriteAtlas.getPlayerSprite(jet, 0)
                        val pxSize = (size.width * 0.78f).roundToInt()
                        val offset = ((size.width - pxSize) * 0.5f).roundToInt()
                        drawImage(
                            image = sprite.normal,
                            dstOffset = IntOffset(offset, offset),
                            dstSize = IntSize(pxSize, pxSize),
                            filterQuality = FilterQuality.None,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "#${jet.unitNumber.toString().padStart(2, '0')} • ${jet.country.displayName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = jet.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        CountryFlag(
                            country = jet.country,
                            width = 20.dp,
                            height = 14.dp,
                        )
                        Text(
                            text = jet.callsign,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.5.sp),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = jet.sortBadgeText(sortOption),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = RadarEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Compact 5-stat profile micro-bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MiniStatPill("SHD", jet.shieldRating, ArcadeCyan, Modifier.weight(1f))
                MiniStatPill("ROF", jet.fireRateRating, RadarEmerald, Modifier.weight(1f))
                MiniStatPill("ATK", jet.firepowerRating, AlertCrimson, Modifier.weight(1f))
                MiniStatPill("GEN", jet.generatorRating, PlasmaViolet, Modifier.weight(1f))
                MiniStatPill("SPD", jet.speedRating, jet.accentColor, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniStatPill(
    label: String,
    rating: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$label$rating",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
            color = color,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(CockpitBlack, RoundedCornerShape(2.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (rating / 5f).coerceIn(0.2f, 1f))
                    .fillMaxHeight()
                    .background(color, RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
private fun MissionDeployFooter(
    stats: ArcadeStats,
    selectedJet: JetType,
    selectedCampaign: CampaignPack,
    selectedStage: Int,
    selectedMode: GameMode,
    showStagePicker: Boolean,
    onToggleStagePicker: () -> Unit,
    onSelectMode: (GameMode) -> Unit,
    onSelectCampaign: (CampaignPack) -> Unit,
    onSelectStage: (Int) -> Unit,
    onLaunchMission: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AnimatedVisibility(visible = showStagePicker) {
            if (selectedMode == GameMode.ARCADE) {
                CampaignAndStageSelector(
                    stats = stats,
                    selectedCampaign = selectedCampaign,
                    selectedStage = selectedStage,
                    onSelectCampaign = onSelectCampaign,
                    onSelectStage = onSelectStage,
                    testTagPrefix = "hangar",
                )
            } else {
                Surface(
                    color = CockpitCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AfterburnerGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "BOSS EVERY 5 WAVES • SCALING SECTORS",
                            style = MaterialTheme.typography.labelSmall,
                            color = AfterburnerGold,
                        )
                        Text(
                            text = if (stats.endlessBestWave > 0) "BEST W${stats.endlessBestWave}" else "NEW RUN",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeCyan,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val isCampaign = selectedMode == GameMode.ARCADE
            Surface(
                onClick = { onSelectMode(GameMode.ARCADE) },
                color = if (isCampaign) ArcadeCyan.copy(alpha = 0.22f) else CockpitSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    width = if (isCampaign) 1.5.dp else 1.dp,
                    color = if (isCampaign) ArcadeCyan else CockpitBorder,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("hangar_mode_campaign"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "CAMPAIGN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isCampaign) ArcadeCyan else TextSecondary,
                    )
                }
            }

            Surface(
                onClick = { onSelectMode(GameMode.ENDLESS) },
                color = if (!isCampaign) AfterburnerGold.copy(alpha = 0.22f) else CockpitSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    width = if (!isCampaign) 1.5.dp else 1.dp,
                    color = if (!isCampaign) AfterburnerGold else CockpitBorder,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("hangar_mode_endless"),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AllInclusive,
                        contentDescription = null,
                        tint = if (!isCampaign) AfterburnerGold else TextSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "ENDLESS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (!isCampaign) AfterburnerGold else TextSecondary,
                    )
                }
            }

            Surface(
                onClick = onToggleStagePicker,
                color = CockpitCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CockpitBorder),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("hangar_stage_toggle"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isCampaign) "C${selectedCampaign.number} S$selectedStage" else "INFO",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    Icon(
                        imageVector = if (showStagePicker) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = "Toggle stage selector",
                        tint = ArcadeCyan,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Button(
            onClick = onLaunchMission,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (selectedMode == GameMode.ENDLESS) AfterburnerGold else AlertCrimson,
                contentColor = if (selectedMode == GameMode.ENDLESS) CockpitBlack else TextPrimary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("hangar_launch_button"),
        ) {
            Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (selectedMode == GameMode.ENDLESS) {
                    "DEPLOY ENDLESS • ${selectedJet.callsign}"
                } else {
                    "DEPLOY C${selectedCampaign.number} STG $selectedStage • ${selectedJet.callsign}"
                },
                style = MaterialTheme.typography.titleLarge,
                letterSpacing = 1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
