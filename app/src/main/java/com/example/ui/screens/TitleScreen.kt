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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import com.example.data.Localization
import com.example.audio.MusicStyle
import com.example.game.model.CampaignPack
import com.example.game.model.GraphicsQuality
import com.example.game.model.JetType
import com.example.game.model.TrainingDrill
import com.example.ui.DeviceViewportProfile
import com.example.ui.components.AutoFireToggleCard
import com.example.ui.components.CampaignAndStageSelector
import com.example.ui.components.CountryFlag
import com.example.ui.components.GraphicsSettingsCard
import com.example.ui.components.SoundSettingsCard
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
    selectedTrainingDrill: TrainingDrill = TrainingDrill.WAVE_PACING,
    musicStyle: MusicStyle,
    targetFps: Int,
    pilotDisplayName: String,
    isDesktopMode: Boolean = false,
    onSelectCampaign: (CampaignPack) -> Unit,
    onSelectStage: (Int) -> Unit,
    onSelectTrainingDrill: (TrainingDrill) -> Unit = {},
    onStartMission: () -> Unit,
    onStartEndless: () -> Unit,
    onStartTraining: (TrainingDrill) -> Unit = {},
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
    onAutoFireChanged: (Boolean) -> Unit = {},
    onShowTrophyHudChanged: (Boolean) -> Unit = {},
    onLanguageChanged: (String) -> Unit = {},
    onSelectGraphicsQuality: (GraphicsQuality) -> Unit = {},
    onToggleGraphicsShadows: (Boolean) -> Unit = {},
    onToggleGraphicsWaterReflections: (Boolean) -> Unit = {},
    onToggleGraphicsGlowEffects: (Boolean) -> Unit = {},
    onToggleGraphicsWeatherDensity: (Boolean) -> Unit = {},
    onToggleGraphicsParticleDensity: (Boolean) -> Unit = {},
    onToggleGraphicsScreenDistortion: (Boolean) -> Unit = {},
    onToggleGraphicsBloomLighting: (Boolean) -> Unit = {},
    onToggleSoundSpatialAudio: (Boolean) -> Unit = {},
    onToggleSoundSynthReverb: (Boolean) -> Unit = {},
    onToggleSoundBassBoost: (Boolean) -> Unit = {},
) {
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showTrainingDialog by remember { mutableStateOf(false) }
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

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val viewport = remember(maxWidth, maxHeight) {
                DeviceViewportProfile.compute(widthDp = maxWidth.value, heightDp = maxHeight.value)
            }
            val isWideDesktop = viewport.titleWideLayout
            val showDesktopHints = isDesktopMode || isWideDesktop

            if (isWideDesktop) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = viewport.titleMaxWidthDp.dp)
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TitleTopStatusRow(
                        stats = stats,
                        musicStyle = musicStyle,
                        targetFps = targetFps,
                        onToggleTargetFps = onToggleTargetFps,
                        onCycleMusicStyle = onCycleMusicStyle,
                        onToggleMute = onToggleMute,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Left Column: Brand Header, Pilot Bar, Active Fighter & Desktop Input Guide
                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            TitleBrandHeader(
                                pilotDisplayName = pilotDisplayName,
                                useTouchControls = stats.useTouchControls,
                                languageCode = stats.selectedLanguage,
                                onOpenSettings = { showSettingsDialog = true },
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            TitleActiveFighterCard(
                                selectedJet = selectedJet,
                                languageCode = stats.selectedLanguage,
                                onOpenHangar = onOpenHangar,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            PcAndJoystickGuideCard(languageCode = stats.selectedLanguage)
                        }

                        // Right Column: Mission / Campaign Selector, Sortie Launch & Navigation
                        Column(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            TitleCommandDeck(
                                stats = stats,
                                selectedCampaign = selectedCampaign,
                                selectedStage = selectedStage,
                                languageCode = stats.selectedLanguage,
                                onSelectCampaign = onSelectCampaign,
                                onSelectStage = onSelectStage,
                                onResumeSavedMission = onResumeSavedMission,
                                onStartMission = onStartMission,
                                onStartEndless = onStartEndless,
                                onOpenTraining = { showTrainingDialog = true },
                                onOpenHangar = onOpenHangar,
                                onOpenLeaderboard = onOpenLeaderboard,
                                onOpenAchievements = onOpenAchievements,
                                onOpenDataManagement = onOpenDataManagement,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = Localization.getString(stats.selectedLanguage, "shortcuts_bar"),
                        style = MaterialTheme.typography.labelSmall,
                        color = AfterburnerGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.alpha(pulseAlpha),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = viewport.titleMaxWidthDp.dp)
                        .align(Alignment.Center)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = if (viewport.compactHudMode) 12.dp else 20.dp,
                            vertical = if (viewport.compactHudMode) 10.dp else 16.dp,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TitleTopStatusRow(
                        stats = stats,
                        musicStyle = musicStyle,
                        targetFps = targetFps,
                        onToggleTargetFps = onToggleTargetFps,
                        onCycleMusicStyle = onCycleMusicStyle,
                        onToggleMute = onToggleMute,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    TitleBrandHeader(
                        pilotDisplayName = pilotDisplayName,
                        useTouchControls = stats.useTouchControls,
                        languageCode = stats.selectedLanguage,
                        onOpenSettings = { showSettingsDialog = true },
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    TitleActiveFighterCard(
                        selectedJet = selectedJet,
                        languageCode = stats.selectedLanguage,
                        onOpenHangar = onOpenHangar,
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    TitleCommandDeck(
                        stats = stats,
                        selectedCampaign = selectedCampaign,
                        selectedStage = selectedStage,
                        languageCode = stats.selectedLanguage,
                        onSelectCampaign = onSelectCampaign,
                        onSelectStage = onSelectStage,
                        onResumeSavedMission = onResumeSavedMission,
                        onStartMission = onStartMission,
                        onStartEndless = onStartEndless,
                        onOpenTraining = { showTrainingDialog = true },
                        onOpenHangar = onOpenHangar,
                        onOpenLeaderboard = onOpenLeaderboard,
                        onOpenAchievements = onOpenAchievements,
                        onOpenDataManagement = onOpenDataManagement,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = when {
                            showDesktopHints -> Localization.getString(stats.selectedLanguage, "shortcuts_bar")
                            stats.useTouchControls -> "${Localization.getString(stats.selectedLanguage, "touch_virtual_controls")} • ${Localization.getString(stats.selectedLanguage, "hw_ready")}"
                            else -> Localization.getString(stats.selectedLanguage, "touch_drag_ready")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AfterburnerGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.alpha(pulseAlpha),
                    )
                }
            }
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
                onAutoFireChanged = onAutoFireChanged,
                onShowTrophyHudChanged = onShowTrophyHudChanged,
                onLanguageChanged = onLanguageChanged,
                onSelectGraphicsQuality = onSelectGraphicsQuality,
                onToggleGraphicsShadows = onToggleGraphicsShadows,
                onToggleGraphicsWaterReflections = onToggleGraphicsWaterReflections,
                onToggleGraphicsGlowEffects = onToggleGraphicsGlowEffects,
                onToggleGraphicsWeatherDensity = onToggleGraphicsWeatherDensity,
                onToggleGraphicsParticleDensity = onToggleGraphicsParticleDensity,
                onToggleGraphicsScreenDistortion = onToggleGraphicsScreenDistortion,
                onToggleGraphicsBloomLighting = onToggleGraphicsBloomLighting,
                onToggleSoundSpatialAudio = onToggleSoundSpatialAudio,
                onToggleSoundSynthReverb = onToggleSoundSynthReverb,
                onToggleSoundBassBoost = onToggleSoundBassBoost,
                onDismiss = { showSettingsDialog = false },
            )
        }

        if (showTrainingDialog) {
            TrainingDrillDialog(
                selectedCampaign = selectedCampaign,
                selectedStage = selectedStage,
                selectedDrill = selectedTrainingDrill,
                languageCode = stats.selectedLanguage,
                onSelectDrill = onSelectTrainingDrill,
                onStartDrill = { drill ->
                    showTrainingDialog = false
                    onStartTraining(drill)
                },
                onDismiss = { showTrainingDialog = false },
            )
        }
    }
}

@Composable
private fun TitleTopStatusRow(
    stats: ArcadeStats,
    musicStyle: MusicStyle,
    targetFps: Int,
    onToggleTargetFps: () -> Unit,
    onCycleMusicStyle: () -> Unit,
    onToggleMute: () -> Unit,
) {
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
                    text = "${Localization.getString(stats.selectedLanguage, "top_score")} ${stats.topScore.toString().padStart(7, '0')}",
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
}

@Composable
private fun TitleBrandHeader(
    pilotDisplayName: String,
    useTouchControls: Boolean,
    languageCode: String = "en",
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = Localization.getString(languageCode, "sonic_squadron_arcade"),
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
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = Localization.getString(languageCode, "title_subtitle"),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextSecondary,
            letterSpacing = 1.2.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${Localization.getString(languageCode, "pilot")} // ${pilotDisplayName.uppercase()}",
                style = MaterialTheme.typography.labelSmall,
                color = RadarEmerald,
                letterSpacing = 1.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                onClick = onOpenSettings,
                color = CockpitSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                    1.dp,
                    if (useTouchControls) ArcadeCyan.copy(alpha = 0.85f) else CockpitBorder,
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
                        tint = if (useTouchControls) ArcadeCyan else TextPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (useTouchControls) Localization.getString(languageCode, "settings_pad_on") else Localization.getString(languageCode, "settings"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (useTouchControls) ArcadeCyan else TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun TitleActiveFighterCard(
    selectedJet: JetType,
    languageCode: String = "en",
    onOpenHangar: () -> Unit,
) {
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
                    text = "${selectedJet.codeName} • ${Localization.getCountryName(languageCode, selectedJet.country).uppercase()}",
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
                    text = Localization.getString(languageCode, "select_jet"),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = AfterburnerGold,
                )
            }
        }
    }
}

@Composable
private fun TitleCommandDeck(
    stats: ArcadeStats,
    selectedCampaign: CampaignPack,
    selectedStage: Int,
    languageCode: String = "en",
    onSelectCampaign: (CampaignPack) -> Unit,
    onSelectStage: (Int) -> Unit,
    onResumeSavedMission: () -> Unit,
    onStartMission: () -> Unit,
    onStartEndless: () -> Unit,
    onOpenTraining: () -> Unit,
    onOpenHangar: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenDataManagement: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CampaignAndStageSelector(
            stats = stats,
            selectedCampaign = selectedCampaign,
            selectedStage = selectedStage,
            languageCode = languageCode,
            onSelectCampaign = onSelectCampaign,
            onSelectStage = onSelectStage,
            testTagPrefix = "title",
        )

        Spacer(modifier = Modifier.height(10.dp))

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
                        "${Localization.getString(languageCode, "resume_wave_prefix")} ${checkpoint.endlessWave} (${Localization.getString(languageCode, "score_label")} ${checkpoint.score})"
                    } else {
                        "${Localization.getString(languageCode, "resume_stage_prefix")} ${checkpoint.stageNumber} (${Localization.getString(languageCode, "score_label")} ${checkpoint.score})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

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
                text = Localization.getString(languageCode, "sort_mission"),
                style = MaterialTheme.typography.titleLarge,
                letterSpacing = 1.5.sp,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onStartEndless,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, AfterburnerGold.copy(alpha = 0.85f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CockpitCard.copy(alpha = 0.88f),
                    contentColor = AfterburnerGold,
                ),
                modifier = Modifier
                    .weight(1.15f)
                    .height(50.dp)
                    .testTag("start_endless_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.AllInclusive,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (stats.endlessBestWave > 0) {
                        "${Localization.getString(languageCode, "endless_1_life")} • W${stats.endlessBestWave}"
                    } else {
                        Localization.getString(languageCode, "endless_1_life")
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            OutlinedButton(
                onClick = onOpenTraining,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, RadarEmerald.copy(alpha = 0.85f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CockpitCard.copy(alpha = 0.88f),
                    contentColor = RadarEmerald,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("start_training_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Speed,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = Localization.getString(languageCode, "training"),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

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
                    text = Localization.getString(languageCode, "hangar"),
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
                    text = Localization.getString(languageCode, "rank"),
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
                    text = Localization.getString(languageCode, "trophies"),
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
                    text = Localization.getString(languageCode, "data"),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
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
    onAutoFireChanged: (Boolean) -> Unit,
    onShowTrophyHudChanged: (Boolean) -> Unit,
    onLanguageChanged: (String) -> Unit,
    onSelectGraphicsQuality: (GraphicsQuality) -> Unit,
    onToggleGraphicsShadows: (Boolean) -> Unit,
    onToggleGraphicsWaterReflections: (Boolean) -> Unit,
    onToggleGraphicsGlowEffects: (Boolean) -> Unit,
    onToggleGraphicsWeatherDensity: (Boolean) -> Unit,
    onToggleGraphicsParticleDensity: (Boolean) -> Unit,
    onToggleGraphicsScreenDistortion: (Boolean) -> Unit,
    onToggleGraphicsBloomLighting: (Boolean) -> Unit,
    onToggleSoundSpatialAudio: (Boolean) -> Unit,
    onToggleSoundSynthReverb: (Boolean) -> Unit,
    onToggleSoundBassBoost: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, ArcadeCyan.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .testTag("title_settings_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = Localization.getString(stats.selectedLanguage, "flight_settings"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ArcadeCyan,
                )

                // Language Selection Card (Top 7 Languages)
                Surface(
                    color = CockpitSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CockpitBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${Localization.getString(stats.selectedLanguage, "language")} // ${stats.selectedLanguage.uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcadeCyan,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val currentLang = stats.selectedLanguage
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Localization.supportedLanguages.take(4).forEach { (code, name) ->
                                OutlinedButton(
                                    onClick = { onLanguageChanged(code) },
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, if (currentLang == code) ArcadeCyan else CockpitBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (currentLang == code) ArcadeCyan.copy(alpha = 0.2f) else CockpitCard,
                                        contentColor = if (currentLang == code) ArcadeCyan else TextPrimary,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .testTag("lang_$code"),
                                ) {
                                    Text(name.take(3).uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Localization.supportedLanguages.drop(4).forEach { (code, name) ->
                                OutlinedButton(
                                    onClick = { onLanguageChanged(code) },
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, if (currentLang == code) ArcadeCyan else CockpitBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (currentLang == code) ArcadeCyan.copy(alpha = 0.2f) else CockpitCard,
                                        contentColor = if (currentLang == code) ArcadeCyan else TextPrimary,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .testTag("lang_$code"),
                                ) {
                                    Text(name.take(3).uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                TouchControlsToggleCard(
                    enabled = stats.useTouchControls,
                    onToggle = onUseTouchControlsChanged,
                    testTag = "title_touch_controls_switch",
                    languageCode = stats.selectedLanguage,
                )

                TrophyHudToggleCard(
                    enabled = stats.showTrophyHud,
                    onToggle = onShowTrophyHudChanged,
                    testTag = "title_trophy_hud_switch",
                    languageCode = stats.selectedLanguage,
                )

                MouseHoverSteerToggleCard(
                    enabled = stats.mouseHoverSteer,
                    onToggle = onMouseHoverSteerChanged,
                    testTag = "title_mouse_hover_switch",
                    languageCode = stats.selectedLanguage,
                )

                AutoFireToggleCard(
                    enabled = stats.autoFireEnabled,
                    onToggle = onAutoFireChanged,
                    testTag = "title_auto_fire_switch",
                    languageCode = stats.selectedLanguage,
                )

                GraphicsSettingsCard(
                    graphicsSettings = stats.toGraphicsSettings(),
                    languageCode = stats.selectedLanguage,
                    onSelectPreset = onSelectGraphicsQuality,
                    onToggleShadows = onToggleGraphicsShadows,
                    onToggleWaterReflections = onToggleGraphicsWaterReflections,
                    onToggleGlowEffects = onToggleGraphicsGlowEffects,
                    onToggleWeatherDensity = onToggleGraphicsWeatherDensity,
                    onToggleParticleDensity = onToggleGraphicsParticleDensity,
                    onToggleScreenDistortion = onToggleGraphicsScreenDistortion,
                    onToggleBloomLighting = onToggleGraphicsBloomLighting,
                    testTagPrefix = "title",
                )

                SoundSettingsCard(
                    soundSettings = stats.toSoundSettings(),
                    languageCode = stats.selectedLanguage,
                    onToggleSpatialAudio = onToggleSoundSpatialAudio,
                    onToggleSynthReverb = onToggleSoundSynthReverb,
                    onToggleBassBoost = onToggleSoundBassBoost,
                    testTagPrefix = "title",
                )

                PcAndJoystickGuideCard(languageCode = stats.selectedLanguage)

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
                                    text = Localization.getString(stats.selectedLanguage, "jet_sensitivity"),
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
                        text = if (stats.isMuted) Localization.getString(stats.selectedLanguage, "audio_muted") else Localization.getString(stats.selectedLanguage, "audio_on"),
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
                        text = Localization.getString(stats.selectedLanguage, "done"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrainingDrillDialog(
    selectedCampaign: CampaignPack,
    selectedStage: Int,
    selectedDrill: TrainingDrill,
    languageCode: String = "en",
    onSelectDrill: (TrainingDrill) -> Unit,
    onStartDrill: (TrainingDrill) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = CockpitCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, RadarEmerald.copy(alpha = 0.85f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("training_drill_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = Localization.getString(languageCode, "training_mode"),
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                    color = RadarEmerald,
                )
                Text(
                    text = "${Localization.getCampaignTitle(languageCode, selectedCampaign)} • ${Localization.getString(languageCode, "stage_prefix")} $selectedStage • ${Localization.getString(languageCode, "auto_shield_recovery")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcadeCyan,
                )

                TrainingDrill.entries.forEach { drill ->
                    val isSelected = drill == selectedDrill
                    Surface(
                        onClick = { onSelectDrill(drill) },
                        color = if (isSelected) RadarEmerald.copy(alpha = 0.16f) else CockpitSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) RadarEmerald else CockpitBorder,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("training_drill_${drill.name}"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = Localization.getTrainingDrillName(languageCode, drill),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) RadarEmerald else TextPrimary,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = Localization.getTrainingDrillDescription(languageCode, drill),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CockpitBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("training_cancel_button"),
                    ) {
                        Text(Localization.getString(languageCode, "close"), style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    }
                    Button(
                        onClick = { onStartDrill(selectedDrill) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RadarEmerald,
                            contentColor = CockpitBlack,
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("training_deploy_button"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(Localization.getString(languageCode, "start_drill"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
