package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ArcadeStats
import com.example.data.Localization
import com.example.game.engine.StageScript
import com.example.game.model.CampaignPack
import com.example.game.model.StageLengthClass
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
import kotlinx.coroutines.launch

@Composable
fun CampaignAndStageSelector(
    stats: ArcadeStats,
    selectedCampaign: CampaignPack,
    selectedStage: Int,
    languageCode: String = "en",
    onSelectCampaign: (CampaignPack) -> Unit,
    onSelectStage: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    var showStageBrowser by remember { mutableStateOf(false) }

    val maxUnlockedStage = stats.maxUnlockedStageForCampaign(selectedCampaign)
    val isReplayableSelected = stats.isStageReplayable(selectedCampaign, selectedStage)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 3 Distinct Campaigns Row (1,000 stages each)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CampaignPack.entries.forEach { pack ->
                val isSelected = pack == selectedCampaign
                val cleared = stats.clearedForCampaign(pack)
                Surface(
                    onClick = { onSelectCampaign(pack) },
                    color = if (isSelected) pack.accentColor.copy(alpha = 0.20f) else CockpitSurface.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) pack.accentColor else CockpitBorder,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("${testTagPrefix}_campaign_${pack.number}"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "${Localization.getString(languageCode, "camp_prefix")} ${pack.number}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (isSelected) pack.accentColor else TextSecondary,
                            maxLines = 1,
                        )
                        Text(
                            text = Localization.getCampaignTitle(languageCode, pack),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (isSelected) TextPrimary else pack.accentColor.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "$cleared/${CampaignPack.STAGES_PER_CAMPAIGN}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (cleared >= CampaignPack.STAGES_PER_CAMPAIGN) AfterburnerGold else TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Short Unique Campaign Story Briefing Card
        Surface(
            color = CockpitBlack.copy(alpha = 0.80f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, selectedCampaign.accentColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_campaign_story_card"),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = Localization.getCampaignTitle(languageCode, selectedCampaign),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = selectedCampaign.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = selectedCampaign.accentColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(5.dp),
                        border = BorderStroke(0.8.dp, selectedCampaign.accentColor.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = "${selectedCampaign.exclusiveBosses().size} BOSSES • ${selectedCampaign.exclusiveThemes().size} ZONES",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = selectedCampaign.accentColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    text = selectedCampaign.storySummary,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp),
                    color = TextPrimary.copy(alpha = 0.88f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Stage 1..1000 Unlocked Stepper + Grid Browser Trigger
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = {
                    val prev = if (selectedStage <= 1) maxUnlockedStage else selectedStage - 1
                    onSelectStage(prev.coerceIn(1, maxUnlockedStage))
                },
                color = CockpitSurface.copy(alpha = 0.90f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CockpitBorder),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTagPrefix}_stage_prev"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous stage",
                        tint = selectedCampaign.accentColor,
                    )
                }
            }

            Surface(
                onClick = { showStageBrowser = true },
                color = CockpitCard.copy(alpha = 0.92f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, selectedCampaign.accentColor.copy(alpha = 0.65f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("${testTagPrefix}_stage_picker"),
            ) {
                val lengthClass = StageScript.stageLengthClassFor(selectedStage)
                val stageLoc = selectedCampaign.themeForStage(selectedStage)
                val stageBoss = selectedCampaign.bossForStage(selectedStage)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${Localization.getCampaignTitle(languageCode, selectedCampaign)} • ${Localization.getString(languageCode, "stage_prefix")} ${selectedStage.toString().padStart(4, '0')}/${CampaignPack.STAGES_PER_CAMPAIGN}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = selectedCampaign.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${stageLoc.shortLabel} • ${stageBoss.bossName}",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = (if (isReplayableSelected) RadarEmerald else AfterburnerGold).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(5.dp),
                        border = BorderStroke(0.8.dp, (if (isReplayableSelected) RadarEmerald else AfterburnerGold).copy(alpha = 0.6f)),
                    ) {
                        Text(
                            text = "${lengthClass.badge} • ${if (isReplayableSelected) Localization.getString(languageCode, "replay_stage") else Localization.getString(languageCode, "new_sector")}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = if (isReplayableSelected) RadarEmerald else AfterburnerGold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = "Browse stages",
                        tint = selectedCampaign.accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Surface(
                onClick = {
                    val next = if (selectedStage >= maxUnlockedStage) 1 else selectedStage + 1
                    onSelectStage(next.coerceIn(1, maxUnlockedStage))
                },
                color = CockpitSurface.copy(alpha = 0.90f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CockpitBorder),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTagPrefix}_stage_next"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next stage",
                        tint = selectedCampaign.accentColor,
                    )
                }
            }
        }
    }

    if (showStageBrowser) {
        StageGridModalDialog(
            campaign = selectedCampaign,
            clearedCount = stats.clearedForCampaign(selectedCampaign),
            maxUnlockedStage = maxUnlockedStage,
            selectedStage = selectedStage,
            languageCode = languageCode,
            onSelectStage = { stage ->
                onSelectStage(stage)
                showStageBrowser = false
            },
            onDismiss = { showStageBrowser = false },
        )
    }
}

@Composable
private fun StageGridModalDialog(
    campaign: CampaignPack,
    clearedCount: Int,
    maxUnlockedStage: Int,
    selectedStage: Int,
    languageCode: String = "en",
    onSelectStage: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = (selectedStage - 1).coerceIn(0, CampaignPack.STAGES_PER_CAMPAIGN - 1),
    )
    val coroutineScope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, campaign.accentColor),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 620.dp)
                .heightIn(max = 560.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${Localization.getString(languageCode, "camp_prefix")} ${campaign.number} // 3,000 STAGES",
                            style = MaterialTheme.typography.labelSmall,
                            color = campaign.accentColor,
                        )
                        Text(
                            text = Localization.getCampaignTitle(languageCode, campaign),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${Localization.getString(languageCode, "stages_cleared")} $clearedCount / 3000 • ${Localization.getString(languageCode, "stage_prefix")} $maxUnlockedStage",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = TextSecondary,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .background(CockpitSurface, RoundedCornerShape(10.dp))
                            .border(1.dp, CockpitBorder, RoundedCornerShape(10.dp)),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close stage selector",
                            tint = TextPrimary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Jump Ranges (100-stage blocks across 1..1000)
                val rangeScrollState = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .mouseWheelHorizontalScroll(rangeScrollState)
                        .horizontalScroll(rangeScrollState),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val ranges = (0 until 10).map { block -> (block * 100 + 1) to ((block + 1) * 100) }
                    ranges.forEach { (start, end) ->
                        val rangeUnlocked = start <= maxUnlockedStage
                        Surface(
                            onClick = {
                                coroutineScope.launch {
                                    gridState.animateScrollToItem(start - 1)
                                }
                            },
                            color = if (rangeUnlocked) CockpitSurface else CockpitSurface.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (rangeUnlocked) campaign.accentColor.copy(alpha = 0.55f) else CockpitBorder.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "$start–$end",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (rangeUnlocked) campaign.accentColor else TextSecondary.copy(alpha = 0.6f),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(5),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 4.dp),
                ) {
                    items(CampaignPack.STAGES_PER_CAMPAIGN, key = { it + 1 }) { index ->
                        val stageNum = index + 1
                        val isSelected = stageNum == selectedStage
                        val isCleared = stageNum <= clearedCount
                        val isUnlocked = stageNum <= maxUnlockedStage
                        val isBossMilestone = stageNum % 10 == 0
                        val stageLen = StageScript.stageLengthClassFor(stageNum)
                        val borderColor = when {
                            !isUnlocked -> CockpitBorder.copy(alpha = 0.40f)
                            isSelected -> campaign.accentColor
                            isCleared -> RadarEmerald.copy(alpha = 0.65f)
                            isBossMilestone -> AfterburnerGold.copy(alpha = 0.75f)
                            stageLen == StageLengthClass.MARATHON -> PlasmaViolet.copy(alpha = 0.68f)
                            else -> AfterburnerGold.copy(alpha = 0.55f)
                        }
                        Surface(
                            onClick = { onSelectStage(stageNum) },
                            enabled = isUnlocked,
                            color = when {
                                !isUnlocked -> CockpitSurface.copy(alpha = 0.40f)
                                isSelected -> campaign.accentColor.copy(alpha = 0.28f)
                                isBossMilestone -> AlertCrimson.copy(alpha = 0.16f)
                                stageLen == StageLengthClass.MARATHON -> PlasmaViolet.copy(alpha = 0.12f)
                                else -> CockpitSurface
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("stage_grid_item_$stageNum"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = stageNum.toString(),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    ),
                                    color = when {
                                        !isUnlocked -> TextSecondary.copy(alpha = 0.45f)
                                        isSelected -> TextPrimary
                                        isBossMilestone -> AfterburnerGold
                                        stageLen == StageLengthClass.MARATHON -> PlasmaViolet
                                        else -> TextPrimary
                                    },
                                )
                                Text(
                                    text = when (stageLen) {
                                        StageLengthClass.BLITZ -> "S"
                                        StageLengthClass.STANDARD -> "M"
                                        StageLengthClass.MARATHON -> "L"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                                    color = when {
                                        !isUnlocked -> TextSecondary.copy(alpha = 0.35f)
                                        stageLen == StageLengthClass.BLITZ -> RadarEmerald
                                        stageLen == StageLengthClass.STANDARD -> TextSecondary
                                        else -> PlasmaViolet
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 4.dp, bottom = 2.dp),
                                )
                                if (!isUnlocked) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Locked stage",
                                        tint = TextSecondary.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(10.dp),
                                    )
                                } else if (isCleared) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Cleared and replayable",
                                        tint = RadarEmerald,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(10.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = if (isBossMilestone) "Chapter Boss" else "Next Stage",
                                        tint = AfterburnerGold,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(10.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
