package com.example.ui.screens

import com.example.game.model.CampaignEndingRepository
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.MusicStyle
import com.example.game.model.GameMode
import com.example.game.model.HudSnapshot
import com.example.game.model.PlayPhase
import com.example.ui.components.CountryFlag
import com.example.ui.components.MouseHoverSteerToggleCard
import com.example.ui.components.PcAndJoystickGuideCard
import com.example.ui.components.TouchControlsToggleCard
import com.example.ui.components.TrophyHudToggleCard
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

@Composable
fun GameOverlayDialog(
    hud: HudSnapshot,
    isMuted: Boolean,
    musicStyle: MusicStyle,
    targetFps: Int,
    movementSensitivity: Float,
    useTouchControls: Boolean = false,
    mouseHoverSteer: Boolean = false,
    showTrophyHud: Boolean = true,
    syncMessage: String?,
    onResume: () -> Unit,
    onNextStage: () -> Unit,
    onRetryStage: () -> Unit,
    onToggleMute: () -> Unit,
    onCycleMusicStyle: () -> Unit,
    onToggleTargetFps: () -> Unit,
    onSensitivityChanged: (Float) -> Unit,
    onUseTouchControlsChanged: (Boolean) -> Unit = {},
    onMouseHoverSteerChanged: (Boolean) -> Unit = {},
    onShowTrophyHudChanged: (Boolean) -> Unit = {},
    onOpenLeaderboard: () -> Unit,
    onReturnHangar: () -> Unit,
    onSaveMission: () -> Unit = {},
    onOpenDataManagement: () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitBlack.copy(alpha = 0.78f))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                width = 2.dp,
                color = when (hud.phase) {
                    PlayPhase.VICTORY -> AfterburnerGold
                    PlayPhase.STAGE_CLEAR -> RadarEmerald
                    PlayPhase.GAME_OVER -> AlertCrimson
                    else -> ArcadeCyan
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (hud.phase) {
                    PlayPhase.PAUSED -> {
                        Text(
                            text = "MISSION PAUSED",
                            style = MaterialTheme.typography.displayMedium,
                            color = ArcadeCyan,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (hud.mode == GameMode.ENDLESS) {
                                "ENDLESS WAVE ${hud.endlessWave} • LOOP ${hud.endlessLoop}"
                            } else {
                                "${hud.campaign.title}\nSTAGE ${hud.stageNumber}/100 • ${hud.stageTitle}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = onResume,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ArcadeCyan, contentColor = CockpitBlack),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pause_resume_button"),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("RESUME SORTIE", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onSaveMission,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RadarEmerald, contentColor = CockpitBlack),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_save_mission_button"),
                        ) {
                            Icon(Icons.Filled.Bookmark, contentDescription = null, tint = CockpitBlack)
                            Spacer(Modifier.width(8.dp))
                            Text("SAVE MISSION", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onCycleMusicStyle,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ArcadeCyan.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_music_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = ArcadeCyan,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "BGM BEAT: ${musicStyle.label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArcadeCyan,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onToggleTargetFps,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                when (targetFps) {
                                    120 -> ArcadeCyan.copy(alpha = 0.8f)
                                    60 -> RadarEmerald.copy(alpha = 0.7f)
                                    else -> CockpitBorder
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_fps_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = null,
                                tint = when (targetFps) {
                                    120 -> ArcadeCyan
                                    60 -> RadarEmerald
                                    else -> AfterburnerGold
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "FRAME RATE: $targetFps FPS",
                                style = MaterialTheme.typography.labelLarge,
                                color = when (targetFps) {
                                    120 -> ArcadeCyan
                                    60 -> RadarEmerald
                                    else -> AfterburnerGold
                                },
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onToggleMute,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CockpitBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_mute_button"),
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = TextPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isMuted) "AUDIO: MUTED" else "AUDIO: ON",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = CockpitSurface,
                            shape = RoundedCornerShape(10.dp),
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
                                        Icon(
                                            imageVector = Icons.Filled.Speed,
                                            contentDescription = null,
                                            tint = ArcadeCyan,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "JET SENSITIVITY",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                        )
                                    }
                                    Text(
                                        text = "%.1fx".format(movementSensitivity),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = ArcadeCyan,
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                androidx.compose.material3.Slider(
                                    value = movementSensitivity,
                                    onValueChange = onSensitivityChanged,
                                    valueRange = 0.5f..2.0f,
                                    steps = 5,
                                    modifier = Modifier.testTag("sensitivity_slider"),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        TouchControlsToggleCard(
                            enabled = useTouchControls,
                            onToggle = onUseTouchControlsChanged,
                            testTag = "pause_touch_controls_switch",
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        TrophyHudToggleCard(
                            enabled = showTrophyHud,
                            onToggle = onShowTrophyHudChanged,
                            testTag = "pause_trophy_hud_switch",
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        MouseHoverSteerToggleCard(
                            enabled = mouseHoverSteer,
                            onToggle = onMouseHoverSteerChanged,
                            testTag = "pause_mouse_hover_switch",
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PcAndJoystickGuideCard()
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onRetryStage,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CockpitBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_retry_button"),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = AfterburnerGold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (hud.mode == GameMode.ENDLESS) "RESTART ENDLESS" else "RESTART STAGE",
                                style = MaterialTheme.typography.labelLarge,
                                color = AfterburnerGold,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenDataManagement,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_data_mgmt_button"),
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, tint = PlasmaViolet)
                            Spacer(Modifier.width(8.dp))
                            Text("DATA MANAGEMENT", style = MaterialTheme.typography.labelLarge, color = PlasmaViolet)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onReturnHangar,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("pause_hangar_button"),
                        ) {
                            Text("RETURN TO HANGAR", style = MaterialTheme.typography.labelLarge, color = AlertCrimson)
                        }
                    }

                    PlayPhase.STAGE_CLEAR -> {
                        Text(
                            text = "STAGE ${hud.stageNumber} / 100 CLEAR!",
                            style = MaterialTheme.typography.displayMedium,
                            color = RadarEmerald,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${hud.campaign.title} • BOSS DESTROYED",
                            style = MaterialTheme.typography.labelLarge,
                            color = AfterburnerGold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        DebriefCard(hud = hud, syncMessage = syncMessage)
                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = onNextStage,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RadarEmerald, contentColor = CockpitBlack),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("next_stage_button"),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("NEXT SECTOR: STAGE ${hud.stageNumber + 1}/100", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenLeaderboard,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AfterburnerGold.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("result_leaderboard_button"),
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = AfterburnerGold)
                            Spacer(Modifier.width(8.dp))
                            Text("LEADERSHIP BOARD", style = MaterialTheme.typography.labelLarge, color = AfterburnerGold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onReturnHangar,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CockpitBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("clear_hangar_button"),
                        ) {
                            Text("RETURN TO HANGAR", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }

                    PlayPhase.VICTORY -> {
                        val ending = CampaignEndingRepository.getEnding(hud.campaign)
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Campaign Victory Trophy",
                            tint = ending.primaryColor,
                            modifier = Modifier.size(52.dp),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ending.cinematicTitle,
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 24.sp),
                            color = ending.primaryColor,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = ending.operationSubtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcadeCyan,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        // Cinematic Lore Box
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CockpitBlack.copy(alpha = 0.85f),
                            border = BorderStroke(1.5.dp, ending.primaryColor.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "OFFICIAL EPILOGUE BRIEFING",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ending.primaryColor,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = ending.epilogueNarrative,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = TextPrimary,
                                    lineHeight = 18.sp,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "TACTICAL RESULT:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AfterburnerGold,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = ending.tacticalOutcome,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "AWARD DECORATION: ${ending.medalName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ending.primaryColor,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = ending.badgeDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        DebriefCard(hud = hud, syncMessage = syncMessage)
                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = onRetryStage,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ending.primaryColor, contentColor = CockpitBlack),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("victory_replay_button"),
                        ) {
                            Text("PLAY AGAIN", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenLeaderboard,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ending.primaryColor.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("result_leaderboard_button"),
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = ending.primaryColor)
                            Spacer(Modifier.width(8.dp))
                            Text("LEADERSHIP BOARD", style = MaterialTheme.typography.labelLarge, color = ending.primaryColor)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onReturnHangar,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CockpitBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("victory_hangar_button"),
                        ) {
                            Text("RETURN TO HANGAR", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }

                    PlayPhase.GAME_OVER -> {
                        val isEndless = hud.mode == GameMode.ENDLESS
                        Text(
                            text = if (isEndless) "ENDLESS SORTIE ENDED" else "ALL LIVES LOST",
                            style = MaterialTheme.typography.headlineMedium,
                            color = AlertCrimson,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isEndless) "WAVE ${hud.endlessWave} REACHED • GAME OVER" else "GAME OVER",
                            style = MaterialTheme.typography.displayMedium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        DebriefCard(hud = hud, syncMessage = syncMessage)
                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = onRetryStage,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isEndless) AfterburnerGold else AlertCrimson,
                                contentColor = if (isEndless) CockpitBlack else TextPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("gameover_retry_button"),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isEndless) "RETRY ENDLESS" else "RESTART STAGE",
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenLeaderboard,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AfterburnerGold.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("result_leaderboard_button"),
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = AfterburnerGold)
                            Spacer(Modifier.width(8.dp))
                            Text("LEADERSHIP BOARD", style = MaterialTheme.typography.labelLarge, color = AfterburnerGold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onReturnHangar,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CockpitBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("gameover_hangar_button"),
                        ) {
                            Text("HANGAR", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun DebriefCard(
    hud: HudSnapshot,
    syncMessage: String?,
) {
    val gradeColor = rankGradeColor(hud.pilotRank)
    Surface(
        color = CockpitSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CockpitBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CountryFlag(country = hud.jetType.country, width = 20.dp, height = 14.dp)
                Text(
                    text = "${hud.jetType.callsign} • ${hud.jetType.country.displayName.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = hud.jetType.accentColor,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "FINAL SCORE",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                    Text(
                        text = hud.score.toString().padStart(7, '0'),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = AfterburnerGold,
                    )
                }
                Surface(
                    color = gradeColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, gradeColor),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "RANK",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = gradeColor,
                        )
                        Text(
                            text = hud.pilotRank,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = gradeColor,
                        )
                    }
                }
            }

            DebriefRow("COMBAT SCORE", "+${hud.combatScore}", TextPrimary)
            DebriefRow("MEDAL & CHAIN PTS", "+${hud.medalScore}", AfterburnerGold)
            DebriefRow("BULLET CANCEL BONUS", "+${hud.cancelBonusScore}", ArcadeCyan)
            DebriefRow("CLEAR & NO-MISS BONUS", "+${hud.clearBonusScore}", RadarEmerald)
            DebriefRow("PEAK MULTIPLIER", "x${hud.maxCombo.coerceAtLeast(1)}", PlasmaViolet)
            if (hud.mode == GameMode.ENDLESS) {
                DebriefRow("WAVE REACHED", "WAVE ${hud.endlessWave} • LOOP ${hud.endlessLoop}", ArcadeCyan)
            }
            DebriefRow("HOSTILES / MEDALS", "${hud.enemiesDestroyed} / ${hud.medalsCollected}", TextSecondary)

            if (!syncMessage.isNullOrBlank()) {
                Surface(
                    color = ArcadeCyan.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = syncMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = ArcadeCyan,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 5.dp, horizontal = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DebriefRow(
    label: String,
    value: String,
    valueColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
        )
    }
}
