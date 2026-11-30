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
import com.example.game.model.CampaignPack
import com.example.ui.theme.AfterburnerGold
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CockpitBlack
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.RadarEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun CampaignAndStageSelector(
    stats: ArcadeStats,
    selectedCampaign: CampaignPack,
    selectedStage: Int,
    onSelectCampaign: (CampaignPack) -> Unit,
    onSelectStage: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    var showStageBrowser by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 3 Distinct Campaigns Row (100 stages each)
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
                            text = "CAMP ${pack.number}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (isSelected) pack.accentColor else TextSecondary,
                            maxLines = 1,
                        )
                        Text(
                            text = pack.shortLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (isSelected) TextPrimary else pack.accentColor.copy(alpha = 0.9f),
                            maxLines = 1,
                        )
                        Text(
                            text = "$cleared/100",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (cleared >= 100) AfterburnerGold else TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Stage 1..100 Quick Stepper + Grid Browser Trigger
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = {
                    val prev = if (selectedStage <= 1) CampaignPack.STAGES_PER_CAMPAIGN else selectedStage - 1
                    onSelectStage(prev)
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
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedCampaign.title} • STG ${selectedStage.toString().padStart(3, '0')}/100",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = selectedCampaign.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = selectedCampaign.stageTitle(selectedStage),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = "Browse all 100 stages",
                        tint = selectedCampaign.accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Surface(
                onClick = {
                    val next = if (selectedStage >= CampaignPack.STAGES_PER_CAMPAIGN) 1 else selectedStage + 1
                    onSelectStage(next)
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
            selectedStage = selectedStage,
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
    selectedStage: Int,
    onSelectStage: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = (selectedStage - 1).coerceIn(0, 99),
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
                            text = "CAMPAIGN ${campaign.number} // 100 STAGES",
                            style = MaterialTheme.typography.labelSmall,
                            color = campaign.accentColor,
                        )
                        Text(
                            text = campaign.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "CLEARED $clearedCount / 100 • GOLD = CHAPTER BOSS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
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

                // Quick Jump Ranges (1-20, 21-40, 41-60, 61-80, 81-100)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val ranges = listOf(1 to 20, 21 to 40, 41 to 60, 61 to 80, 81 to 100)
                    ranges.forEach { (start, end) ->
                        Surface(
                            onClick = {
                                coroutineScope.launch {
                                    gridState.animateScrollToItem(start - 1)
                                }
                            },
                            color = CockpitSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, campaign.accentColor.copy(alpha = 0.5f)),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "$start–$end",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = campaign.accentColor,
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
                        val isBossMilestone = stageNum % 10 == 0
                        val borderColor = when {
                            isSelected -> campaign.accentColor
                            isBossMilestone -> AfterburnerGold.copy(alpha = 0.75f)
                            isCleared -> RadarEmerald.copy(alpha = 0.6f)
                            else -> CockpitBorder
                        }
                        Surface(
                            onClick = { onSelectStage(stageNum) },
                            color = when {
                                isSelected -> campaign.accentColor.copy(alpha = 0.28f)
                                isBossMilestone -> AlertCrimson.copy(alpha = 0.16f)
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
                                        fontSize = 13.sp,
                                    ),
                                    color = when {
                                        isSelected -> TextPrimary
                                        isBossMilestone -> AfterburnerGold
                                        else -> TextPrimary
                                    },
                                )
                                if (isCleared) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Cleared",
                                        tint = RadarEmerald,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(10.dp),
                                    )
                                } else if (isBossMilestone) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "Chapter Boss",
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
