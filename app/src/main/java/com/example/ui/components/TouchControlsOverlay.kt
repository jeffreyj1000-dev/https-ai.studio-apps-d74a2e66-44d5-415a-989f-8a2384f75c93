package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Localization
import com.example.game.model.GraphicsQuality
import com.example.game.model.GraphicsSettings
import com.example.game.model.SoundSettings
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
import kotlin.math.hypot

@Composable
fun VirtualJoystickPad(
    onStickChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 130.dp,
) {
    val currentCallback by rememberUpdatedState(onStickChanged)
    var knobNormalized by remember { mutableStateOf(Offset.Zero) }
    var isEngaged by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(sizeDp)
            .semantics {
                contentDescription = "Virtual movement joystick"
            }
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val maxRadius = (size.width * 0.34f).coerceAtLeast(1f)

                    fun updateFromPosition(pos: Offset) {
                        val dx = pos.x - center.x
                        val dy = pos.y - center.y
                        val dist = hypot(dx, dy)
                        val clampedDist = dist.coerceAtMost(maxRadius)
                        val scale = if (dist > 0.001f) clampedDist / dist else 0f
                        val nx = ((dx * scale) / maxRadius).coerceIn(-1f, 1f)
                        val ny = ((dy * scale) / maxRadius).coerceIn(-1f, 1f)
                        knobNormalized = Offset(nx, ny)
                        val mag = hypot(nx, ny)
                        if (mag < 0.08f) {
                            currentCallback(0f, 0f)
                        } else {
                            currentCallback(nx, ny)
                        }
                    }

                    isEngaged = true
                    updateFromPosition(down.position)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val tracked = event.changes.firstOrNull { it.id == down.id }
                            if (tracked == null || !tracked.pressed) {
                                tracked?.consume()
                                break
                            }
                            tracked.consume()
                            updateFromPosition(tracked.position)
                        }
                    } finally {
                        isEngaged = false
                        knobNormalized = Offset.Zero
                        currentCallback(0f, 0f)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val outerRadius = size.minDimension * 0.45f
            val travelRadius = size.minDimension * 0.34f

            // Outer translucent base disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CockpitSurface.copy(alpha = if (isEngaged) 0.72f else 0.52f),
                        CockpitBlack.copy(alpha = if (isEngaged) 0.78f else 0.58f),
                    ),
                    center = center,
                    radius = outerRadius,
                ),
                radius = outerRadius,
                center = center,
            )

            // Outer bezel ring
            drawCircle(
                color = if (isEngaged) ArcadeCyan.copy(alpha = 0.85f) else CockpitBorder.copy(alpha = 0.8f),
                radius = outerRadius,
                center = center,
                style = Stroke(width = if (isEngaged) 3f else 2f),
            )

            // Inner reference guide circle
            drawCircle(
                color = ArcadeCyan.copy(alpha = if (isEngaged) 0.25f else 0.14f),
                radius = outerRadius * 0.55f,
                center = center,
                style = Stroke(width = 1.5f),
            )

            // Cardinal directional ticks
            val tickInner = outerRadius * 0.76f
            val tickOuter = outerRadius * 0.92f
            val tickColor = ArcadeCyan.copy(alpha = if (isEngaged) 0.7f else 0.4f)
            drawLine(tickColor, Offset(center.x, center.y - tickOuter), Offset(center.x, center.y - tickInner), strokeWidth = 2.5f)
            drawLine(tickColor, Offset(center.x, center.y + tickInner), Offset(center.x, center.y + tickOuter), strokeWidth = 2.5f)
            drawLine(tickColor, Offset(center.x - tickOuter, center.y), Offset(center.x - tickInner, center.y), strokeWidth = 2.5f)
            drawLine(tickColor, Offset(center.x + tickInner, center.y), Offset(center.x + tickOuter, center.y), strokeWidth = 2.5f)

            // Movable thumb stick nub
            val knobCenter = Offset(
                center.x + knobNormalized.x * travelRadius,
                center.y + knobNormalized.y * travelRadius,
            )
            val knobRadius = size.minDimension * 0.19f
            if (isEngaged) {
                drawCircle(
                    color = ArcadeCyan.copy(alpha = 0.28f),
                    radius = knobRadius * 1.32f,
                    center = knobCenter,
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isEngaged) {
                        listOf(Color.White, ArcadeCyan, Color(0xFF0284C7))
                    } else {
                        listOf(ArcadeCyan.copy(alpha = 0.85f), CockpitSurface, CockpitBlack)
                    },
                    center = knobCenter,
                    radius = knobRadius,
                ),
                radius = knobRadius,
                center = knobCenter,
            )
            drawCircle(
                color = if (isEngaged) Color.White else ArcadeCyan.copy(alpha = 0.75f),
                radius = knobRadius,
                center = knobCenter,
                style = Stroke(width = 2f),
            )
        }
    }
}

@Composable
fun TouchActionButtonsCluster(
    bombs: Int,
    specialMoveReady: Boolean,
    specialCooldownRemainingSec: Int,
    onPrimaryFireChanged: (Boolean) -> Unit,
    onTriggerBomb: () -> Unit,
    onTriggerSpecial: () -> Unit,
    modifier: Modifier = Modifier,
    specialSizeDp: Dp = 56.dp,
    bombSizeDp: Dp = 58.dp,
    fireSizeDp: Dp = 76.dp,
) {
    val currentFireCallback by rememberUpdatedState(onPrimaryFireChanged)
    var fireHeld by remember { mutableStateOf(false) }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        // Special Move Button
        val canSpecial = specialMoveReady
        Surface(
            onClick = onTriggerSpecial,
            enabled = canSpecial,
            shape = CircleShape,
            color = if (canSpecial) ArcadeCyan.copy(alpha = 0.90f) else CockpitSurface.copy(alpha = 0.58f),
            border = BorderStroke(
                width = 2.dp,
                color = if (canSpecial) RadarEmerald else CockpitBorder,
            ),
            modifier = Modifier
                .size(specialSizeDp.coerceAtLeast(48.dp))
                .alpha(if (canSpecial) 1f else 0.55f)
                .testTag("special_move_button"),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.FlashOn,
                    contentDescription = "Activate Special Move",
                    tint = if (canSpecial) CockpitBlack else TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = if (canSpecial) "SPECIAL" else "${specialCooldownRemainingSec}s",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                    color = if (canSpecial) CockpitBlack else TextPrimary,
                )
            }
        }

        // Dedicated Bomb + Dedicated Primary Fire Column
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Bomb Button + Bomb Stock Pips
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(bottom = 4.dp),
                ) {
                    for (i in 0 until bombs) {
                        Box(
                            modifier = Modifier
                                .size(width = 9.dp, height = 4.dp)
                                .background(AfterburnerGold, RoundedCornerShape(2.dp)),
                        )
                    }
                }
                val canBomb = bombs > 0
                Surface(
                    onClick = onTriggerBomb,
                    enabled = canBomb,
                    shape = CircleShape,
                    color = if (canBomb) AlertCrimson.copy(alpha = 0.90f) else CockpitSurface.copy(alpha = 0.58f),
                    border = BorderStroke(
                        width = 2.dp,
                        color = if (canBomb) AfterburnerGold else CockpitBorder,
                    ),
                    modifier = Modifier
                        .size(bombSizeDp.coerceAtLeast(48.dp))
                        .alpha(if (canBomb) 1f else 0.55f)
                        .testTag("bomb_button"),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "Activate Special Bomb",
                            tint = if (canBomb) AfterburnerGold else TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "BOMB",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = TextPrimary,
                        )
                    }
                }
            }

            // Dedicated Primary Fire Hold Button
            Surface(
                shape = CircleShape,
                color = if (fireHeld) {
                    AfterburnerGold.copy(alpha = 0.94f)
                } else {
                    CockpitSurface.copy(alpha = 0.78f)
                },
                border = BorderStroke(
                    width = if (fireHeld) 2.5.dp else 2.dp,
                    color = if (fireHeld) Color.White else ArcadeCyan,
                ),
                modifier = Modifier
                    .size(fireSizeDp.coerceAtLeast(56.dp))
                    .semantics {
                        role = Role.Button
                        contentDescription = "Primary fire button"
                    }
                    .testTag("touch_fire_button")
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            fireHeld = true
                            currentFireCallback(true)
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val tracked = event.changes.firstOrNull { it.id == down.id }
                                    if (tracked == null || !tracked.pressed) {
                                        tracked?.consume()
                                        break
                                    }
                                    tracked.consume()
                                }
                            } finally {
                                fireHeld = false
                                currentFireCallback(false)
                            }
                        }
                    },
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.GpsFixed,
                        contentDescription = null,
                        tint = if (fireHeld) CockpitBlack else ArcadeCyan,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "FIRE",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                        ),
                        color = if (fireHeld) CockpitBlack else TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
fun TouchControlsToggleCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    testTag: String,
    languageCode: String = "en",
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
                    imageVector = Icons.Filled.Gamepad,
                    contentDescription = null,
                    tint = if (enabled) ArcadeCyan else TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = Localization.getString(languageCode, "touch_virtual_controls"),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = TextPrimary,
                    )
                    Text(
                        text = Localization.getString(languageCode, "touch_controls_desc"),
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

@Composable
fun MouseHoverSteerToggleCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    testTag: String,
    languageCode: String = "en",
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
                    imageVector = Icons.Filled.GpsFixed,
                    contentDescription = null,
                    tint = if (enabled) ArcadeCyan else TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = Localization.getString(languageCode, "mouse_hover_steer"),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = TextPrimary,
                    )
                    Text(
                        text = Localization.getString(languageCode, "mouse_hover_desc"),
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

@Composable
fun AutoFireToggleCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    testTag: String,
    languageCode: String = "en",
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = { onToggle(!enabled) },
        color = CockpitSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) RadarEmerald.copy(alpha = 0.8f) else AfterburnerGold.copy(alpha = 0.7f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .pointerHoverIcon(PointerIcon.Hand),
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
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = if (enabled) RadarEmerald else AfterburnerGold,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = Localization.getString(languageCode, "auto_fire"),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = TextPrimary,
                    )
                    Text(
                        text = Localization.getString(languageCode, "auto_fire_desc"),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        color = if (enabled) RadarEmerald else AfterburnerGold,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = CockpitBlack,
                    checkedTrackColor = RadarEmerald,
                    uncheckedThumbColor = AfterburnerGold,
                    uncheckedTrackColor = CockpitBlack,
                    uncheckedBorderColor = CockpitBorder,
                ),
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}

@Composable
fun Modifier.mouseWheelHorizontalScroll(scrollState: ScrollState): Modifier {
    val scope = rememberCoroutineScope()
    return this.pointerInput(scrollState) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type == PointerEventType.Scroll) {
                    val change = event.changes.firstOrNull() ?: continue
                    val delta = if (kotlin.math.abs(change.scrollDelta.x) > 0.01f) {
                        change.scrollDelta.x
                    } else {
                        change.scrollDelta.y
                    }
                    if (kotlin.math.abs(delta) > 0.01f) {
                        change.consume()
                        scope.launch {
                            scrollState.scrollBy(delta * 56f)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PcAndJoystickGuideCard(
    languageCode: String = "en",
    modifier: Modifier = Modifier,
) {
    Surface(
        color = CockpitBlack.copy(alpha = 0.68f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CockpitBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = Localization.getString(languageCode, "pc_controls_guide"),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = AfterburnerGold,
            )
            Text(
                text = Localization.getString(languageCode, "pc_guide_keys"),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                color = TextSecondary,
            )
            Text(
                text = Localization.getString(languageCode, "pc_guide_shortcuts"),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                color = TextSecondary,
            )
            Text(
                text = Localization.getString(languageCode, "pc_guide_mouse"),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                color = TextSecondary,
            )
            Text(
                text = Localization.getString(languageCode, "pc_guide_joystick"),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                color = ArcadeCyan,
            )
        }
    }
}

@Composable
fun GraphicsSettingsCard(
    graphicsSettings: GraphicsSettings,
    languageCode: String = "en",
    onSelectPreset: (GraphicsQuality) -> Unit,
    onToggleShadows: (Boolean) -> Unit,
    onToggleWaterReflections: (Boolean) -> Unit,
    onToggleGlowEffects: (Boolean) -> Unit,
    onToggleWeatherDensity: (Boolean) -> Unit,
    onToggleParticleDensity: (Boolean) -> Unit = {},
    onToggleScreenDistortion: (Boolean) -> Unit = {},
    onToggleBloomLighting: (Boolean) -> Unit = {},
    testTagPrefix: String = "settings",
    modifier: Modifier = Modifier,
) {
    Surface(
        color = CockpitSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.65f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = PlasmaViolet,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Localization.getString(languageCode, "graphics_settings"),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }
                Text(
                    text = Localization.getGraphicsPreset(languageCode, graphicsSettings.quality),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ArcadeCyan,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                GraphicsQuality.entries.forEach { preset ->
                    val isSelected = graphicsSettings.quality == preset
                    OutlinedButton(
                        onClick = { onSelectPreset(preset) },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) ArcadeCyan else CockpitBorder,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isSelected) ArcadeCyan.copy(alpha = 0.22f) else CockpitCard,
                            contentColor = if (isSelected) ArcadeCyan else TextSecondary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .testTag("${testTagPrefix}_gfx_${preset.id.lowercase()}"),
                    ) {
                        Text(
                            text = Localization.getGraphicsPreset(languageCode, preset),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }

            GraphicsEffectSwitchRow(
                title = Localization.getString(languageCode, "dynamic_shadows"),
                subtitle = Localization.getString(languageCode, "dynamic_shadows_desc"),
                checked = graphicsSettings.dynamicShadows,
                onCheckedChange = onToggleShadows,
                testTag = "${testTagPrefix}_gfx_shadows_switch",
            )
            GraphicsEffectSwitchRow(
                title = Localization.getString(languageCode, "water_reflections"),
                subtitle = Localization.getString(languageCode, "water_reflections_desc"),
                checked = graphicsSettings.waterReflections,
                onCheckedChange = onToggleWaterReflections,
                testTag = "${testTagPrefix}_gfx_water_switch",
            )
            GraphicsEffectSwitchRow(
                title = Localization.getString(languageCode, "glow_effects"),
                subtitle = Localization.getString(languageCode, "glow_effects_desc"),
                checked = graphicsSettings.glowEffects,
                onCheckedChange = onToggleGlowEffects,
                testTag = "${testTagPrefix}_gfx_glow_switch",
            )
            GraphicsEffectSwitchRow(
                title = Localization.getString(languageCode, "weather_density"),
                subtitle = Localization.getString(languageCode, "weather_density_desc"),
                checked = graphicsSettings.weatherDensity,
                onCheckedChange = onToggleWeatherDensity,
                testTag = "${testTagPrefix}_gfx_weather_switch",
            )
            GraphicsEffectSwitchRow(
                title = Localization.getString(languageCode, "particle_density"),
                subtitle = Localization.getString(languageCode, "particle_density_desc"),
                checked = graphicsSettings.particleDensity,
                onCheckedChange = onToggleParticleDensity,
                testTag = "${testTagPrefix}_gfx_particles_switch",
            )
            GraphicsEffectSwitchRow(
                title = Localization.getString(languageCode, "screen_distortion"),
                subtitle = Localization.getString(languageCode, "screen_distortion_desc"),
                checked = graphicsSettings.screenDistortion,
                onCheckedChange = onToggleScreenDistortion,
                testTag = "${testTagPrefix}_gfx_distortion_switch",
            )
            GraphicsEffectSwitchRow(
                title = Localization.getString(languageCode, "bloom_lighting"),
                subtitle = Localization.getString(languageCode, "bloom_lighting_desc"),
                checked = graphicsSettings.bloomLighting,
                onCheckedChange = onToggleBloomLighting,
                testTag = "${testTagPrefix}_gfx_bloom_switch",
            )
        }
    }
}

@Composable
fun SoundSettingsCard(
    soundSettings: SoundSettings,
    languageCode: String = "en",
    onToggleSpatialAudio: (Boolean) -> Unit,
    onToggleSynthReverb: (Boolean) -> Unit,
    onToggleBassBoost: (Boolean) -> Unit,
    testTagPrefix: String = "settings",
    modifier: Modifier = Modifier,
) {
    Surface(
        color = CockpitSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, ArcadeCyan.copy(alpha = 0.65f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = ArcadeCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = Localization.getString(languageCode, "sound_settings"),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                    )
                }
                Text(
                    text = Localization.getString(languageCode, "sound_hq_tag"),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ArcadeCyan,
                )
            }

            GraphicsEffectSwitchRow(
                title = Localization.getString(languageCode, "spatial_audio"),
                subtitle = Localization.getString(languageCode, "spatial_audio_desc"),
                checked = soundSettings.spatialAudio,
                onCheckedChange = onToggleSpatialAudio,
                testTag = "${testTagPrefix}_sfx_spatial_switch",
            )
            GraphicsEffectSwitchRow(
                title = Localization.getString(languageCode, "synth_reverb"),
                subtitle = Localization.getString(languageCode, "synth_reverb_desc"),
                checked = soundSettings.synthReverb,
                onCheckedChange = onToggleSynthReverb,
                testTag = "${testTagPrefix}_sfx_reverb_switch",
            )
            GraphicsEffectSwitchRow(
                title = Localization.getString(languageCode, "bass_boost"),
                subtitle = Localization.getString(languageCode, "bass_boost_desc"),
                checked = soundSettings.bassBoost,
                onCheckedChange = onToggleBassBoost,
                testTag = "${testTagPrefix}_sfx_bass_switch",
            )
        }
    }
}

@Composable
private fun GraphicsEffectSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                color = if (checked) ArcadeCyan else TextSecondary,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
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
