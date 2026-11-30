package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.game.model.AchievementStatus
import com.example.game.model.TrophySummary
import com.example.game.model.TrophyTier
import com.example.ui.theme.ArcadeCyan
import com.example.ui.theme.CockpitBlack
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.RadarEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PlayStationTrophyBadge(
    tier: TrophyTier,
    unlocked: Boolean,
    sizeDp: Int = 28,
    modifier: Modifier = Modifier,
) {
    val tint = if (unlocked) tier.color else tier.color.copy(alpha = 0.55f)
    Surface(
        color = tint.copy(alpha = if (unlocked) 0.22f else 0.08f),
        shape = CircleShape,
        border = BorderStroke(1.2.dp, tint.copy(alpha = if (unlocked) 0.95f else 0.45f)),
        modifier = modifier.size(sizeDp.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = "${tier.label} trophy",
                tint = tint,
                modifier = Modifier.size((sizeDp * 0.62f).dp),
            )
        }
    }
}

@Composable
fun TrophyHudOverlay(
    targetStatus: AchievementStatus,
    summary: TrophySummary,
    isPinned: Boolean,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ach = targetStatus.achievement
    val tier = ach.tier

    Surface(
        onClick = onOpenGuide,
        color = CockpitSurface.copy(alpha = 0.80f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, tier.color.copy(alpha = 0.72f)),
        modifier = modifier.testTag("trophy_hud_card"),
    ) {
        Column(
            modifier = Modifier
                .width(236.dp)
                .padding(horizontal = 9.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    PlayStationTrophyBadge(
                        tier = tier,
                        unlocked = targetStatus.isUnlocked,
                        sizeDp = 22,
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "${tier.label} TROPHY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                ),
                                color = tier.color,
                            )
                            if (isPinned) {
                                Icon(
                                    imageVector = Icons.Filled.PushPin,
                                    contentDescription = "Pinned trophy",
                                    tint = ArcadeCyan,
                                    modifier = Modifier.size(10.dp),
                                )
                            }
                        }
                        Text(
                            text = ach.title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    color = CockpitBlack.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(0.75.dp, ArcadeCyan.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = "${summary.unlockedCount}/100 • GUIDE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = ArcadeCyan,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "HOW: ${ach.howToObtain}",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp, lineHeight = 12.sp),
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .background(CockpitBlack, RoundedCornerShape(3.dp))
                        .border(0.5.dp, CockpitBorder, RoundedCornerShape(3.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(targetStatus.progressFraction)
                            .height(5.dp)
                            .background(
                                color = if (targetStatus.isUnlocked) RadarEmerald else tier.color,
                                shape = RoundedCornerShape(3.dp),
                            ),
                    )
                }
                Text(
                    text = "${targetStatus.progress}/${ach.target}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (targetStatus.isUnlocked) RadarEmerald else tier.color,
                )
            }
        }
    }
}

@Composable
fun TrophyObtainGuideDialog(
    summary: TrophySummary,
    guideStatuses: List<AchievementStatus>,
    trackedTrophyId: String,
    onPinTrophy: (String) -> Unit,
    onHideHud: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, ArcadeCyan.copy(alpha = 0.85f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("trophy_guide_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "TROPHY OBTAIN GUIDE",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = ArcadeCyan,
                        )
                        Text(
                            text = "LV ${summary.trophyLevel} • ${summary.unlockedCount}/100 EARNED • ${summary.totalTrophyPoints} PTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                }

                for (status in guideStatuses) {
                    val ach = status.achievement
                    val tier = ach.tier
                    val pinned = trackedTrophyId == ach.id
                    Surface(
                        color = CockpitSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (pinned) ArcadeCyan else tier.color.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    PlayStationTrophyBadge(
                                        tier = tier,
                                        unlocked = status.isUnlocked,
                                        sizeDp = 28,
                                    )
                                    Column {
                                        Text(
                                            text = "${tier.label} (+${ach.rewardPoints} PTS)",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = tier.color,
                                        )
                                        Text(
                                            text = ach.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary,
                                        )
                                    }
                                }

                                if (status.isUnlocked) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Earned",
                                        tint = RadarEmerald,
                                        modifier = Modifier.size(20.dp),
                                    )
                                } else {
                                    OutlinedButton(
                                        onClick = { onPinTrophy(if (pinned) "" else ach.id) },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (pinned) ArcadeCyan else CockpitBorder,
                                        ),
                                        modifier = Modifier.height(34.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PushPin,
                                            contentDescription = null,
                                            tint = if (pinned) ArcadeCyan else TextSecondary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (pinned) "PINNED" else "PIN",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (pinned) ArcadeCyan else TextSecondary,
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "HOW TO OBTAIN: ${ach.howToObtain}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = ArcadeCyan.copy(alpha = 0.92f),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                    text = "${status.progress} / ${ach.target} ${ach.progressUnit}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onHideHud()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CockpitBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text("HIDE HUD", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcadeCyan,
                            contentColor = CockpitBlack,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Text("RESUME", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun TrophyHudToggleCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = { onToggle(!enabled) },
        color = CockpitSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) ArcadeCyan.copy(alpha = 0.8f) else CockpitBorder,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = if (enabled) TrophyTier.GOLD.color else TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "IN-GAME TROPHY OBTAIN HUD",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = TextPrimary,
                    )
                    Text(
                        text = if (enabled) {
                            "Shows live unlock guide & trophy tracker"
                        } else {
                            "Hidden during flight"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        color = if (enabled) ArcadeCyan else TextSecondary,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = CockpitBlack,
                    checkedTrackColor = ArcadeCyan,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = CockpitBlack,
                    uncheckedBorderColor = CockpitBorder,
                ),
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}
