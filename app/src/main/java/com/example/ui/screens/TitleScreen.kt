package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.ArcadeStats
import com.example.audio.MusicStyle
import com.example.game.model.CampaignPack
import com.example.game.model.JetType
import com.example.ui.components.CampaignAndStageSelector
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
fun TitleScreen(
    stats: ArcadeStats,
    selectedStage: Int,
    musicStyle: MusicStyle,
    targetFps: Int,
    pilotDisplayName: String,
    onSelectCampaign: (CampaignPack) -> Unit,
    onSelectStage: (Int) -> Unit,
    onStartMission: () -> Unit,
    onStartEndless: () -> Unit,
    onOpenHangar: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenAchievements: () -> Unit,
    onResumeSavedMission: () -> Unit,
    onOpenDataManagement: () -> Unit,
    onToggleMute: () -> Unit,
    onCycleMusicStyle: () -> Unit,
    onToggleTargetFps: () -> Unit,
    onSensitivityChanged: (Float) -> Unit = {},
    onUseTouchControlsChanged: (Boolean) -> Unit = {},
    onMouseHoverSteerChanged: (Boolean) -> Unit = {},
    onShowTrophyHudChanged: (Boolean) -> Unit = {},
) {
    var showSettingsDialog by remember { mutableStateOf(false) }
    val selectedJet = JetType.fromId(stats.selectedJetId)
    val selectedCampaign = CampaignPack.fromId(stats.selectedCampaignId)
    val pulseTransition = rememberInfiniteTransition(label = "title_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitBlack),
    ) {
        // Key art backdrop
        Image(
            painter = painterResource(id = R.drawable.img_title_hangar),
            contentDescription = "Sky Striker squadron key art",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Cinematic dark gradient scrim for crisp arcade HUD readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to CockpitBlack.copy(alpha = 0.85f),
                        0.32f to CockpitBlack.copy(alpha = 0.30f),
                        0.62f to CockpitBlack.copy(alpha = 0.65f),
                        1.0f to CockpitBlack.copy(alpha = 0.96f),
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Arcade Status Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = CockpitSurface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AfterburnerGold.copy(alpha = 0.65f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Top Score",
                            tint = AfterburnerGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "TOP ${stats.topScore.toString().padStart(7, '0')}",
                            style = MaterialTheme.typography.labelLarge,
                            color = AfterburnerGold,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        onClick = onToggleTargetFps,
                        color = CockpitSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            when (targetFps) {
                                120 -> ArcadeCyan.copy(alpha = 0.8f)
                                60 -> RadarEmerald.copy(alpha = 0.7f)
                                else -> AfterburnerGold.copy(alpha = 0.7f)
                            },
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("title_fps_button"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$targetFps FPS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = when (targetFps) {
                                    120 -> ArcadeCyan
                                    60 -> RadarEmerald
                                    else -> AfterburnerGold
                                },
                            )
                        }
                    }

                    Surface(
                        onClick = onCycleMusicStyle,
                        color = CockpitSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (musicStyle == MusicStyle.OFF) CockpitBorder else ArcadeCyan.copy(alpha = 0.65f),
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("title_music_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = "Cycle music style",
                                tint = if (musicStyle == MusicStyle.OFF) TextSecondary else ArcadeCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = musicStyle.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (musicStyle == MusicStyle.OFF) TextSecondary else TextPrimary,
                            )
                        }
                    }

                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .size(48.dp)
                            .background(CockpitSurface.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                            .border(1.dp, CockpitBorder, RoundedCornerShape(8.dp))
                            .testTag("title_mute_button"),
                    ) {
                        Icon(
                            imageVector = if (stats.isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = if (stats.isMuted) "Unmute audio" else "Mute audio",
                            tint = if (stats.isMuted) TextSecondary else ArcadeCyan,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Arcade Logo Header
            Text(
                text = "SONIC SQUADRON ARCADE",
                style = MaterialTheme.typography.labelLarge,
                color = ArcadeCyan,
                letterSpacing = 3.sp,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "SKY FIGHTERS EXTREME HD",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .width(180.dp)
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, AlertCrimson, AfterburnerGold, ArcadeCyan, Color.Transparent)
                        )
                    ),
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "PILOT // ${pilotDisplayName.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RadarEmerald,
                    letterSpacing = 1.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = { showSettingsDialog = true },
                    color = CockpitSurface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (stats.useTouchControls) ArcadeCyan.copy(alpha = 0.85f) else CockpitBorder,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("title_settings_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Open settings",
                            tint = if (stats.useTouchControls) ArcadeCyan else TextPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (stats.useTouchControls) "SETTINGS • PAD ON" else "SETTINGS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (stats.useTouchControls) ArcadeCyan else TextPrimary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Active Fighter Strip (tap to open Fighter Jet Select)
            Surface(
                onClick = onOpenHangar,
                color = CockpitCard.copy(alpha = 0.90f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, selectedJet.accentColor.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("title_active_fighter_card"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedJet.codeName} • ${selectedJet.country.displayName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = selectedJet.accentColor,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CountryFlag(
                                country = selectedJet.country,
                                width = 26.dp,
                                height = 18.dp,
                            )
                            Text(
                                text = selectedJet.callsign,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                            )
                        }
                        Text(
                            text = selectedJet.weaponName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "SPD ${selectedJet.speedRating} • ATK ${selectedJet.firepowerRating} • BMB ${selectedJet.bombRating} • SHD ${selectedJet.shieldRating} • GEN ${selectedJet.generatorRating}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = ArcadeCyan,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Icon(
                            imageVector = Icons.Filled.FlightTakeoff,
                            contentDescription = "Select fighter jet",
                            tint = selectedJet.accentColor,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "SELECT JET",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = AfterburnerGold,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3 Campaigns (100 Stages Each) + Stage Picker
            CampaignAndStageSelector(
                stats = stats,
                selectedCampaign = selectedCampaign,
                selectedStage = selectedStage,
                onSelectCampaign = onSelectCampaign,
                onSelectStage = onSelectStage,
                testTagPrefix = "title",
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Resume Saved Mission Checkpoint (if active)
            if (stats.savedMission != null) {
                val checkpoint = stats.savedMission
                Button(
                    onClick = onResumeSavedMission,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RadarEmerald,
                        contentColor = CockpitBlack,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("title_resume_mission_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = CockpitBlack,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (checkpoint.mode == "ENDLESS") {
                            "RESUME WAVE ${checkpoint.endlessWave} (SCORE ${checkpoint.score})"
                        } else {
                            "RESUME STAGE ${checkpoint.stageNumber} (SCORE ${checkpoint.score})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Primary Sortie Button
            Button(
                onClick = onStartMission,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AlertCrimson,
                    contentColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_mission_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "SORTIE MISSION",
                    style = MaterialTheme.typography.titleLarge,
                    letterSpacing = 1.5.sp,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Endless Survival Mode Button
            OutlinedButton(
                onClick = onStartEndless,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, AfterburnerGold.copy(alpha = 0.85f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CockpitCard.copy(alpha = 0.88f),
                    contentColor = AfterburnerGold,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("start_endless_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.AllInclusive,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (stats.endlessBestWave > 0) {
                        "ENDLESS MODE • BEST W${stats.endlessBestWave}"
                    } else {
                        "ENDLESS MODE"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    letterSpacing = 1.2.sp,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Navigation Row: Hangar, Rank, Badges, Data
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenHangar,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, ArcadeCyan.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CockpitSurface.copy(alpha = 0.78f),
                        contentColor = ArcadeCyan,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("select_aircraft_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "HANGAR",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onOpenLeaderboard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, AfterburnerGold.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CockpitSurface.copy(alpha = 0.78f),
                        contentColor = AfterburnerGold,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_leaderboard_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "RANK",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onOpenAchievements,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, RadarEmerald.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CockpitSurface.copy(alpha = 0.78f),
                        contentColor = RadarEmerald,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_achievements_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MilitaryTech,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "TROPHIES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onOpenDataManagement,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, PlasmaViolet.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CockpitSurface.copy(alpha = 0.78f),
                        contentColor = PlasmaViolet,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_data_management_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Save,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "DATA",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (stats.useTouchControls) {
                    "VIRTUAL PAD • KEYBOARD / MOUSE / JOYSTICK READY"
                } else {
                    "TOUCH DRAG • KEYBOARD / MOUSE / JOYSTICK READY"
                },
                style = MaterialTheme.typography.labelSmall,
                color = AfterburnerGold,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(pulseAlpha),
            )
        }

        if (showSettingsDialog) {
            TitleSettingsDialog(
                stats = stats,
                musicStyle = musicStyle,
                targetFps = targetFps,
                onToggleMute = onToggleMute,
                onCycleMusicStyle = onCycleMusicStyle,
                onToggleTargetFps = onToggleTargetFps,
                onSensitivityChanged = onSensitivityChanged,
                onUseTouchControlsChanged = onUseTouchControlsChanged,
                onMouseHoverSteerChanged = onMouseHoverSteerChanged,
                onShowTrophyHudChanged = onShowTrophyHudChanged,
                onDismiss = { showSettingsDialog = false },
            )
        }
    }
}

@Composable
private fun TitleSettingsDialog(
    stats: ArcadeStats,
    musicStyle: MusicStyle,
    targetFps: Int,
    onToggleMute: () -> Unit,
    onCycleMusicStyle: () -> Unit,
    onToggleTargetFps: () -> Unit,
    onSensitivityChanged: (Float) -> Unit,
    onUseTouchControlsChanged: (Boolean) -> Unit,
    onMouseHoverSteerChanged: (Boolean) -> Unit,
    onShowTrophyHudChanged: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, ArcadeCyan.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("title_settings_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "FLIGHT SETTINGS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ArcadeCyan,
                )

                TouchControlsToggleCard(
                    enabled = stats.useTouchControls,
                    onToggle = onUseTouchControlsChanged,
                    testTag = "title_touch_controls_switch",
                )

                TrophyHudToggleCard(
                    enabled = stats.showTrophyHud,
                    onToggle = onShowTrophyHudChanged,
                    testTag = "title_trophy_hud_switch",
                )

                MouseHoverSteerToggleCard(
                    enabled = stats.mouseHoverSteer,
                    onToggle = onMouseHoverSteerChanged,
                    testTag = "title_mouse_hover_switch",
                )

                PcAndJoystickGuideCard()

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
                                text = "%.1fx".format(stats.movementSensitivity),
                                style = MaterialTheme.typography.labelLarge,
                                color = ArcadeCyan,
                            )
                        }
                        Slider(
                            value = stats.movementSensitivity,
                            onValueChange = onSensitivityChanged,
                            valueRange = 0.5f..2.0f,
                            steps = 5,
                            modifier = Modifier.testTag("title_sensitivity_slider"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onToggleTargetFps,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ArcadeCyan.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = "$targetFps FPS",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcadeCyan,
                        )
                    }
                    OutlinedButton(
                        onClick = onCycleMusicStyle,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AfterburnerGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = "BGM: ${musicStyle.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = AfterburnerGold,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onToggleMute,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CockpitBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(
                        text = if (stats.isMuted) "AUDIO: MUTED" else "AUDIO: ON",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcadeCyan,
                        contentColor = CockpitBlack,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("title_settings_close_button"),
                ) {
                    Text(
                        text = "DONE",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
