package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ArcadeStats
import com.example.data.Localization
import com.example.data.SavedMissionCheckpoint
import com.example.game.model.CampaignPack
import com.example.game.model.JetType
import com.example.ui.components.CountryFlag
import com.example.ui.theme.AfterburnerGold
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ArcadeCyan
import com.example.ui.theme.CockpitBlack
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitCard
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.RadarEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ConfirmDialogType {
    NONE,
    DELETE_CHECKPOINT,
    RESET_LOCAL_DATA,
    DELETE_CLOUD_DATA,
    FACTORY_RESET,
}

@Composable
fun DataManagementScreen(
    stats: ArcadeStats,
    pilotDisplayName: String,
    currentUserId: String,
    actionMessage: String?,
    languageCode: String = stats.selectedLanguage,
    onDismissActionMessage: () -> Unit,
    onSaveAllData: () -> Unit,
    onResumeMission: () -> Unit,
    onDeleteMissionCheckpoint: () -> Unit,
    onResetLocalData: () -> Unit,
    onDeleteCloudData: () -> Unit,
    onFactoryReset: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    var activeDialog by remember { mutableStateOf(ConfirmDialogType.NONE) }

    val formattedLastSave = remember(stats.lastSavedTimestamp, languageCode) {
        if (stats.lastSavedTimestamp > 0L) {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            sdf.format(Date(stats.lastSavedTimestamp))
        } else {
            Localization.getString(languageCode, "no_previous_save")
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
                .widthIn(max = 760.dp)
                .align(Alignment.Center)
                .padding(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitSurface),
                    border = BorderStroke(1.dp, CockpitBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("data_mgmt_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = ArcadeCyan,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(Localization.getString(languageCode, "back"), color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Localization.getString(languageCode, "flight_recorder"),
                        color = ArcadeCyan,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = Localization.getString(languageCode, "save_purge_system"),
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action feedback banner if non-null
            if (!actionMessage.isNullOrBlank()) {
                Surface(
                    color = CockpitCard,
                    border = BorderStroke(1.dp, RadarEmerald),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = actionMessage,
                            color = RadarEmerald,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onDismissActionMessage,
                            modifier = Modifier.testTag("dismiss_action_message_button"),
                        ) {
                            Text("DISMISS", color = ArcadeCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. Mission Checkpoint Section
                item {
                    MissionCheckpointCard(
                        checkpoint = stats.savedMission,
                        onResumeMission = onResumeMission,
                        onPromptDeleteCheckpoint = { activeDialog = ConfirmDialogType.DELETE_CHECKPOINT },
                    )
                }

                // 2. Local Pilot Data & Manual Save Section
                item {
                    LocalPilotDataCard(
                        pilotDisplayName = pilotDisplayName,
                        currentUserId = currentUserId,
                        stats = stats,
                        formattedLastSave = formattedLastSave,
                        onManualSave = onSaveAllData,
                        onPromptResetLocal = { activeDialog = ConfirmDialogType.RESET_LOCAL_DATA },
                    )
                }

                // 3. Cloud Leaderboard Data Section
                item {
                    CloudDataCard(
                        currentUserId = currentUserId,
                        onPromptDeleteCloud = { activeDialog = ConfirmDialogType.DELETE_CLOUD_DATA },
                    )
                }

                // 4. Danger Zone: Factory Reset
                item {
                    DangerZoneCard(
                        onPromptFactoryReset = { activeDialog = ConfirmDialogType.FACTORY_RESET },
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    // Confirmation Dialogs
    when (activeDialog) {
        ConfirmDialogType.DELETE_CHECKPOINT -> {
            AlertDialog(
                onDismissRequest = { activeDialog = ConfirmDialogType.NONE },
                title = { Text("Delete Saved Mission?", color = TextPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Are you sure you want to discard your saved mid-mission checkpoint? Any uncompleted stage progress will be lost.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            activeDialog = ConfirmDialogType.NONE
                            onDeleteMissionCheckpoint()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                        modifier = Modifier.testTag("confirm_delete_checkpoint_button"),
                    ) {
                        Text("DELETE CHECKPOINT", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = ConfirmDialogType.NONE }) {
                        Text("CANCEL", color = TextSecondary)
                    }
                },
                containerColor = CockpitCard,
            )
        }

        ConfirmDialogType.RESET_LOCAL_DATA -> {
            AlertDialog(
                onDismissRequest = { activeDialog = ConfirmDialogType.NONE },
                title = { Text("Reset Local Progress?", color = AlertCrimson, fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "This will reset your local high scores, campaign stage completion records, combat kill stats, and saved checkpoints back to original defaults. Cloud leaderboard entries will remain intact unless deleted separately.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            activeDialog = ConfirmDialogType.NONE
                            onResetLocalData()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                        modifier = Modifier.testTag("confirm_reset_local_button"),
                    ) {
                        Text("RESET LOCAL DATA", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = ConfirmDialogType.NONE }) {
                        Text("CANCEL", color = TextSecondary)
                    }
                },
                containerColor = CockpitCard,
            )
        }

        ConfirmDialogType.DELETE_CLOUD_DATA -> {
            AlertDialog(
                onDismissRequest = { activeDialog = ConfirmDialogType.NONE },
                title = { Text("Delete Cloud Leaderboard Data?", color = AlertCrimson, fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "This will remove your pilot record and high scores from the global Campaign Leaderboard and Endless Leaderboard, and purge all saved sortie entries from Firestore.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            activeDialog = ConfirmDialogType.NONE
                            onDeleteCloudData()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                        modifier = Modifier.testTag("confirm_delete_cloud_button"),
                    ) {
                        Text("PURGE CLOUD SCORES", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = ConfirmDialogType.NONE }) {
                        Text("CANCEL", color = TextSecondary)
                    }
                },
                containerColor = CockpitCard,
            )
        }

        ConfirmDialogType.FACTORY_RESET -> {
            AlertDialog(
                onDismissRequest = { activeDialog = ConfirmDialogType.NONE },
                title = { Text("FACTORY RESET ALL DATA?", color = AlertCrimson, fontWeight = FontWeight.Black) },
                text = {
                    Text(
                        "WARNING: This will permanently wipe all local progress, settings, flight records, and purge all cloud leaderboard scores and sorties. This action cannot be reversed.",
                        color = TextPrimary,
                        fontSize = 14.sp,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            activeDialog = ConfirmDialogType.NONE
                            onFactoryReset()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                        modifier = Modifier.testTag("confirm_factory_reset_button"),
                    ) {
                        Text("WIPE EVERYTHING", fontWeight = FontWeight.Black)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = ConfirmDialogType.NONE }) {
                        Text("CANCEL", color = TextSecondary)
                    }
                },
                containerColor = CockpitCard,
            )
        }

        ConfirmDialogType.NONE -> { /* No dialog active */ }
    }
}

@Composable
private fun MissionCheckpointCard(
    checkpoint: SavedMissionCheckpoint?,
    onResumeMission: () -> Unit,
    onPromptDeleteCheckpoint: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CockpitCard),
        border = BorderStroke(1.dp, if (checkpoint != null) ArcadeCyan else CockpitBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = "Mission Checkpoint",
                        tint = if (checkpoint != null) ArcadeCyan else TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SAVED MISSION CHECKPOINT",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Surface(
                    color = if (checkpoint != null) RadarEmerald.copy(alpha = 0.15f) else CockpitSurface,
                    shape = RoundedCornerShape(4.dp),
                ) {
                    Text(
                        text = if (checkpoint != null) "SAVED ACTIVE" else "NO SAVE",
                        color = if (checkpoint != null) RadarEmerald else TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (checkpoint != null) {
                val jet = JetType.fromId(checkpoint.jetId)
                val campaign = CampaignPack.fromId(checkpoint.campaignId)
                val savedDate = remember(checkpoint.savedAtTimestamp) {
                    val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
                    sdf.format(Date(checkpoint.savedAtTimestamp))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CockpitSurface, RoundedCornerShape(8.dp))
                        .padding(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("MODE: ${checkpoint.mode}", color = ArcadeCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(savedDate, color = TextMuted, fontSize = 11.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (checkpoint.mode == "ENDLESS") "WAVE ${checkpoint.endlessWave}" else "${campaign.title} - STAGE ${checkpoint.stageNumber}",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("SCORE: ${checkpoint.score}", color = AfterburnerGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CountryFlag(country = jet.country, width = 18.dp, height = 12.dp)
                            Text("JET: ${jet.callsign}", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "LIVES: ${checkpoint.lives}  |  BOMBS: ${checkpoint.bombs}  |  POWER: LV${checkpoint.powerLevel}",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onResumeMission,
                        colors = ButtonDefaults.buttonColors(containerColor = RadarEmerald),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("resume_saved_mission_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Resume",
                            tint = CockpitBlack,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("RESUME MISSION", color = CockpitBlack, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = onPromptDeleteCheckpoint,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
                        border = BorderStroke(1.dp, AlertCrimson),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("delete_saved_mission_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Checkpoint",
                            tint = AlertCrimson,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("DELETE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            } else {
                Text(
                    text = "No mid-flight checkpoint found. You can pause anytime during a mission and tap 'SAVE MISSION' to preserve your current lives, bombs, score, and stage.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}

@Composable
private fun LocalPilotDataCard(
    pilotDisplayName: String,
    currentUserId: String,
    stats: ArcadeStats,
    formattedLastSave: String,
    onManualSave: () -> Unit,
    onPromptResetLocal: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CockpitCard),
        border = BorderStroke(1.dp, CockpitBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Save,
                    contentDescription = "Local Pilot Data",
                    tint = AfterburnerGold,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "LOCAL PILOT STORAGE",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CockpitSurface, RoundedCornerShape(8.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DetailRow("CALLSIGN", pilotDisplayName.ifBlank { "ACE PILOT" })
                DetailRow("PILOT UID", currentUserId.take(16) + if (currentUserId.length > 16) "..." else "")
                DetailRow("TOP SCORE", "${stats.topScore}")
                DetailRow("ENEMIES DOWNED", "${stats.totalEnemiesDestroyed}")
                DetailRow("BOMBS DEPLOYED", "${stats.totalBombsUsed}")
                DetailRow("LAST LOCAL SAVE", formattedLastSave)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onManualSave,
                    colors = ButtonDefaults.buttonColors(containerColor = ArcadeCyan),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("manual_save_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Save Data",
                        tint = CockpitBlack,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SAVE DATA NOW", color = CockpitBlack, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onPromptResetLocal,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AfterburnerGold),
                    border = BorderStroke(1.dp, AfterburnerGold),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("reset_local_progress_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset",
                        tint = AfterburnerGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("RESET STATS", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun CloudDataCard(
    currentUserId: String,
    onPromptDeleteCloud: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CockpitCard),
        border = BorderStroke(1.dp, CockpitBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = "Cloud Leaderboard Data",
                    tint = ArcadeCyan,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CLOUD LEADERBOARD RECORDS",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Your high scores are uploaded to the Firestore global leaderboards and personal sortie log. Purging cloud data removes your entries from the public leaderboards and deletes all recorded sorties associated with your pilot account.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onPromptDeleteCloud,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
                border = BorderStroke(1.dp, AlertCrimson),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("delete_cloud_records_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Cloud Records",
                    tint = AlertCrimson,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("PURGE CLOUD SCORES & LOGS", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun DangerZoneCard(
    onPromptFactoryReset: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AlertCrimson.copy(alpha = 0.08f)),
        border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Danger Zone",
                    tint = AlertCrimson,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CRITICAL DATA CONTROL",
                    color = AlertCrimson,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Perform a complete factory wipe. Clears all local preferences, high scores, checkpoints, unlocked campaigns, combat tallies, and deletes your cloud leaderboard entries.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onPromptFactoryReset,
                colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("factory_reset_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Factory Reset",
                    tint = TextPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("FACTORY RESET (WIPE ALL DATA)", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Text(text = value, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
