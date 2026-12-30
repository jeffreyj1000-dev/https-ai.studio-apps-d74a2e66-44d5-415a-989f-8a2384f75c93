package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.JetType
import com.example.game.model.WeaponPattern
import com.example.game.model.combatStyle
import com.example.game.model.escapeSummary
import com.example.game.model.fireIntervalMillis
import com.example.game.model.fireRateRating
import com.example.game.model.grantsPowerOnSpecial
import com.example.game.model.powerUpTier
import com.example.game.model.powerUpTiers
import com.example.game.model.shotsPerSecond
import com.example.game.model.specialMoveDescription
import com.example.game.model.specialMoveName
import com.example.game.model.volleysPerSecond
import com.example.game.model.weaponRole
import com.example.data.Localization
import com.example.game.sprites.SpriteAtlas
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun FighterSpotlightHeaderCard(
    jet: JetType,
    animClock: Float,
    previewPowerLevel: Int,
    languageCode: String = "en",
    modifier: Modifier = Modifier,
) {
    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, jet.accentColor.copy(alpha = 0.85f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("fighter_spotlight_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FighterHangarBayCanvas(
                    jet = jet,
                    animClock = animClock,
                    previewPowerLevel = previewPowerLevel,
                    modifier = Modifier
                        .width(114.dp)
                        .height(132.dp),
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = jet.codeName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = jet.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            color = CockpitBlack,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, jet.accentColor.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = jet.pilotTag,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CountryFlag(
                            country = jet.country,
                            width = 28.dp,
                            height = 19.dp,
                        )
                        Text(
                            text = jet.callsign,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = Localization.getCountryName(languageCode, jet.country).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextSecondary,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = jet.description,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = TextPrimary.copy(alpha = 0.9f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TelemetryChip(
                            label = "${Localization.getString(languageCode, "test_lv")}$previewPowerLevel ${Localization.getString(languageCode, "primary_arsenal")}",
                            value = "${String.format("%.1f", jet.shotsPerSecond(previewPowerLevel))}/s",
                            accent = AfterburnerGold,
                            modifier = Modifier.weight(1f),
                        )
                        TelemetryChip(
                            label = Localization.getString(languageCode, "shield_strength"),
                            value = "${jet.maxShield} ${Localization.getString(languageCode, "layers")}",
                            accent = ArcadeCyan,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Unique Special Move Banner
            Surface(
                color = CockpitBlack.copy(alpha = 0.78f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = AfterburnerGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SPECIAL: ${jet.specialMoveName} • BOMB: ${jet.bombName} (${jet.startBombs})",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = AfterburnerGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = jet.specialMoveDescription,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = ArcadeCyan.copy(alpha = 0.9f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (jet.grantsPowerOnSpecial) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Surface(
                                color = RadarEmerald.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.8.dp, RadarEmerald.copy(alpha = 0.65f)),
                            ) {
                                Text(
                                    text = "+1 PWR ON SPECIAL (10s STACK)",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = RadarEmerald,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Fighter Unique Combat Style + Weapon Role + Instant Escape Bomb Summary
            val style = jet.combatStyle
            val role = jet.weaponPattern.weaponRole
            Surface(
                color = CockpitSurface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, jet.accentColor.copy(alpha = 0.42f)),
                modifier = Modifier.fillMaxWidth(),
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
                            text = "STYLE: ${style.styleName}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = jet.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = RadarEmerald.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(5.dp),
                            border = BorderStroke(0.8.dp, RadarEmerald.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = role.shortBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = RadarEmerald,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Text(
                        text = style.perkSummary,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "ESCAPE: ${jet.bombPattern.escapeSummary}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun FighterHangarBayCanvas(
    jet: JetType,
    animClock: Float,
    previewPowerLevel: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF040812), CockpitBlack, Color(0xFF0B1428))
                ),
                RoundedCornerShape(12.dp),
            )
            .border(1.dp, jet.accentColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Blueprint grid lines
            val step = size.width / 4f
            for (i in 1..3) {
                drawLine(
                    color = jet.accentColor.copy(alpha = 0.11f),
                    start = Offset(step * i, 0f),
                    end = Offset(step * i, size.height),
                    strokeWidth = 1f,
                )
            }
            for (j in 1..4) {
                val y = size.height * (j / 5f)
                drawLine(
                    color = jet.accentColor.copy(alpha = 0.11f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                )
            }

            // Sweeping radar scanline
            val scanY = ((animClock * 0.45f) % 1f) * size.height
            drawLine(
                color = ArcadeCyan.copy(alpha = 0.25f),
                start = Offset(0f, scanY),
                end = Offset(size.width, scanY),
                strokeWidth = 2f,
            )

            val jetCenterX = size.width * 0.5f
            val jetCenterY = size.height * 0.67f
            val spriteSize = size.width * 0.54f

            // Live weapon fire-rate & power-up test fire stream
            drawLiveWeaponPreview(
                jet = jet,
                animClock = animClock,
                powerLevel = previewPowerLevel,
                originX = jetCenterX,
                originY = jetCenterY - spriteSize * 0.34f,
            )

            // Energy shield aura & segmented nodes reflecting jet.maxShield
            val shieldRadius = spriteSize * 0.66f
            val pulse = 0.72f + 0.28f * sin(animClock * 4.5f)
            drawCircle(
                color = ArcadeCyan.copy(alpha = 0.11f * pulse),
                radius = shieldRadius,
                center = Offset(jetCenterX, jetCenterY),
            )
            drawCircle(
                color = ArcadeCyan.copy(alpha = 0.48f * pulse),
                radius = shieldRadius,
                center = Offset(jetCenterX, jetCenterY),
                style = Stroke(width = 2.2f),
            )
            if (jet.maxShield >= 4) {
                drawCircle(
                    color = PlasmaViolet.copy(alpha = 0.36f * pulse),
                    radius = shieldRadius + 4.5f,
                    center = Offset(jetCenterX, jetCenterY),
                    style = Stroke(width = 1.4f),
                )
            }
            // Orbiting shield segment markers (1..5)
            val nodeCount = jet.maxShield.coerceIn(1, 5)
            for (i in 0 until nodeCount) {
                val angle = animClock * 1.4f + (i.toFloat() / nodeCount) * (2f * PI.toFloat())
                val nx = jetCenterX + cos(angle) * (shieldRadius + 3f)
                val ny = jetCenterY + sin(angle) * (shieldRadius + 3f)
                drawCircle(
                    color = ArcadeCyan,
                    radius = 2.6f,
                    center = Offset(nx, ny),
                )
            }

            // Flickering dual afterburners (Switch-style multi-layered plasma plume)
            val flameH = spriteSize * (0.26f + 0.08f * sin(animClock * 36f))
            drawOval(
                color = Color(0xFFFF5722).copy(alpha = 0.44f),
                topLeft = Offset(jetCenterX - spriteSize * 0.21f, jetCenterY + spriteSize * 0.27f),
                size = Size(spriteSize * 0.20f, flameH * 1.25f),
            )
            drawOval(
                color = Color(0xFFFF5722).copy(alpha = 0.44f),
                topLeft = Offset(jetCenterX + spriteSize * 0.01f, jetCenterY + spriteSize * 0.27f),
                size = Size(spriteSize * 0.20f, flameH * 1.25f),
            )
            drawOval(
                color = AfterburnerGold.copy(alpha = 0.92f),
                topLeft = Offset(jetCenterX - spriteSize * 0.17f, jetCenterY + spriteSize * 0.28f),
                size = Size(spriteSize * 0.12f, flameH),
            )
            drawOval(
                color = AfterburnerGold.copy(alpha = 0.92f),
                topLeft = Offset(jetCenterX + spriteSize * 0.05f, jetCenterY + spriteSize * 0.28f),
                size = Size(spriteSize * 0.12f, flameH),
            )
            drawOval(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(jetCenterX - spriteSize * 0.14f, jetCenterY + spriteSize * 0.28f),
                size = Size(spriteSize * 0.06f, flameH * 0.55f),
            )
            drawOval(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(jetCenterX + spriteSize * 0.08f, jetCenterY + spriteSize * 0.28f),
                size = Size(spriteSize * 0.06f, flameH * 0.55f),
            )

            // Banking HD Switch-rendered fighter sprite
            val bankSin = sin(animClock * 2.2f)
            val tilt = when {
                bankSin < -0.55f -> -1
                bankSin > 0.55f -> 1
                else -> 0
            }
            val sprite = SpriteAtlas.getPlayerSprite(jet, tilt)
            val pxSize = spriteSize.roundToInt()
            drawImage(
                image = sprite.hdNormal,
                dstOffset = IntOffset(
                    (jetCenterX - pxSize * 0.5f).roundToInt(),
                    (jetCenterY - pxSize * 0.5f).roundToInt(),
                ),
                dstSize = IntSize(pxSize, pxSize),
                filterQuality = FilterQuality.High,
            )
        }

        // Top-left live bay label
        Text(
            text = "LIVE LV$previewPowerLevel",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
            color = ArcadeCyan,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )
        Text(
            text = "SHD ${jet.maxShield}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
            color = RadarEmerald,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
}

private fun DrawScope.drawLiveWeaponPreview(
    jet: JetType,
    animClock: Float,
    powerLevel: Int,
    originX: Float,
    originY: Float,
) {
    val interval = jet.fireInterval.coerceAtLeast(0.06f)
    val currentVolley = floor(animClock / interval).toInt()
    val speedPx = size.height * (1.85f * jet.bulletSpeedMultiplier)
    val mainColor = jet.bulletColor
    val accent = jet.accentColor

    for (idx in (currentVolley - 5)..currentVolley) {
        if (idx < 0) continue
        val fireTime = idx * interval
        val age = animClock - fireTime
        if (age < 0f || age > 0.52f) continue

        val baseY = originY - age * speedPx
        if (baseY < -8f) continue

        fun bolt(dx0: Float, vxRatio: Float, color: Color, length: Float, width: Float) {
            val bx = originX + dx0 + vxRatio * age * size.width
            val by = baseY
            if (bx in 2f..(size.width - 2f)) {
                drawLine(
                    color = color,
                    start = Offset(bx, by),
                    end = Offset(bx - vxRatio * 4f, by + length),
                    strokeWidth = width,
                    cap = StrokeCap.Round,
                )
            }
        }

        when (jet.weaponPattern) {
            WeaponPattern.SPREAD_VULCAN -> {
                bolt(-5f, 0f, mainColor, 8f, 2.4f)
                bolt(5f, 0f, mainColor, 8f, 2.4f)
                if (powerLevel >= 2) {
                    bolt(-9f, -0.35f, accent, 7f, 2.0f)
                    bolt(9f, 0.35f, accent, 7f, 2.0f)
                }
                if (powerLevel >= 3) {
                    bolt(-13f, -0.14f, AfterburnerGold, 10f, 3.0f)
                    bolt(13f, 0.14f, AfterburnerGold, 10f, 3.0f)
                }
                if (powerLevel >= 4) {
                    bolt(-12f, -0.68f, mainColor, 7f, 2.0f)
                    bolt(12f, 0.68f, mainColor, 7f, 2.0f)
                }
            }
            WeaponPattern.RAIL_LASER -> {
                bolt(-4f, 0f, mainColor, 14f, 2.6f)
                bolt(4f, 0f, mainColor, 14f, 2.6f)
                if (powerLevel >= 2) {
                    bolt(-10f, -0.22f, accent, 7f, 2.0f)
                    bolt(10f, 0.22f, accent, 7f, 2.0f)
                }
                if (powerLevel >= 3) {
                    bolt(0f, 0f, Color.White, 18f, 3.4f)
                }
                if (powerLevel >= 4) {
                    bolt(-12f, -0.45f, mainColor, 11f, 2.2f)
                    bolt(12f, 0.45f, mainColor, 11f, 2.2f)
                }
            }
            WeaponPattern.HEAVY_GATLING -> {
                bolt(-6f, -0.06f, mainColor, 9f, 2.8f)
                bolt(0f, 0f, mainColor, 10f, 3.0f)
                bolt(6f, 0.06f, mainColor, 9f, 2.8f)
                if (powerLevel >= 2) {
                    bolt(-12f, 0f, AfterburnerGold, 11f, 3.4f)
                    bolt(12f, 0f, AfterburnerGold, 11f, 3.4f)
                }
                if (powerLevel >= 3) {
                    bolt(-10f, -0.38f, accent, 8f, 2.2f)
                    bolt(10f, 0.38f, accent, 8f, 2.2f)
                }
                if (powerLevel >= 4) {
                    bolt(0f, 0f, AlertCrimson, 13f, 4.0f)
                }
            }
            WeaponPattern.TRIPLE_PLASMA -> {
                bolt(0f, 0f, mainColor, 12f, 3.2f)
                bolt(-9f, -0.14f, accent, 8f, 2.3f)
                bolt(9f, 0.14f, accent, 8f, 2.3f)
                if (powerLevel >= 2) {
                    bolt(-13f, -0.18f, AfterburnerGold, 10f, 3.0f)
                    bolt(13f, 0.18f, AfterburnerGold, 10f, 3.0f)
                }
                if (powerLevel >= 3) {
                    bolt(-6f, 0f, Color.White, 13f, 2.6f)
                    bolt(6f, 0f, Color.White, 13f, 2.6f)
                }
                if (powerLevel >= 4) {
                    bolt(-15f, -0.55f, mainColor, 8f, 2.2f)
                    bolt(15f, 0.55f, mainColor, 8f, 2.2f)
                }
            }
            WeaponPattern.SIDEWINDER_SWARM -> {
                bolt(-4f, 0f, mainColor, 8f, 2.3f)
                bolt(4f, 0f, mainColor, 8f, 2.3f)
                bolt(-11f, -0.26f, AfterburnerGold, 10f, 2.8f)
                bolt(11f, 0.26f, AfterburnerGold, 10f, 2.8f)
                if (powerLevel >= 2) {
                    bolt(-9f, -0.22f, accent, 7f, 2.0f)
                    bolt(9f, 0.22f, accent, 7f, 2.0f)
                }
                if (powerLevel >= 3) {
                    bolt(-15f, -0.45f, AfterburnerGold, 10f, 2.8f)
                    bolt(15f, 0.45f, AfterburnerGold, 10f, 2.8f)
                }
                if (powerLevel >= 4) {
                    bolt(0f, 0f, Color.White, 15f, 3.0f)
                }
            }
            WeaponPattern.TWIN_HELIX -> {
                val wave = sin(fireTime * 16f) * 0.48f
                bolt(-5f, wave, mainColor, 11f, 2.6f)
                bolt(5f, -wave, accent, 11f, 2.6f)
                if (powerLevel >= 2) {
                    bolt(0f, 0f, Color.White, 9f, 2.4f)
                }
                if (powerLevel >= 3) {
                    bolt(-11f, -0.34f, mainColor, 8f, 2.1f)
                    bolt(11f, 0.34f, mainColor, 8f, 2.1f)
                }
                if (powerLevel >= 4) {
                    bolt(-14f, -0.18f, AfterburnerGold, 10f, 2.8f)
                    bolt(14f, 0.18f, AfterburnerGold, 10f, 2.8f)
                }
            }
            WeaponPattern.CROSS_BLASTER -> {
                bolt(0f, 0f, mainColor, 9f, 2.5f)
                bolt(-8f, -0.40f, accent, 10f, 2.4f)
                bolt(8f, 0.40f, accent, 10f, 2.4f)
                if (powerLevel >= 2) {
                    bolt(-5f, 0f, mainColor, 8f, 2.2f)
                    bolt(5f, 0f, mainColor, 8f, 2.2f)
                }
                if (powerLevel >= 3) {
                    bolt(-12f, -0.72f, mainColor, 7f, 2.0f)
                    bolt(12f, 0.72f, mainColor, 7f, 2.0f)
                }
                if (powerLevel >= 4) {
                    bolt(0f, 0f, Color.White, 16f, 3.2f)
                }
            }
            WeaponPattern.PRISM_BEAM -> {
                bolt(-4f, 0f, Color.White, 15f, 2.6f)
                bolt(4f, 0f, Color.White, 15f, 2.6f)
                if (powerLevel >= 2) {
                    bolt(-10f, -0.28f, mainColor, 8f, 2.2f)
                    bolt(10f, 0.28f, mainColor, 8f, 2.2f)
                }
                if (powerLevel >= 3) {
                    bolt(-14f, -0.16f, AfterburnerGold, 10f, 2.9f)
                    bolt(14f, 0.16f, AfterburnerGold, 10f, 2.9f)
                }
                if (powerLevel >= 4) {
                    bolt(-12f, -0.52f, accent, 12f, 2.5f)
                    bolt(12f, 0.52f, accent, 12f, 2.5f)
                }
            }
        }
    }
}

@Composable
fun FighterShieldAndStatsCard(
    jet: JetType,
    languageCode: String = "en",
    modifier: Modifier = Modifier,
) {
    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CockpitBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("shield_strength_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Shield Strength & Generator Core Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Shield Strength Panel
                Surface(
                    color = CockpitSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ArcadeCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = ArcadeCyan,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = Localization.getString(languageCode, "shield_strength"),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = ArcadeCyan,
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (seg in 1..5) {
                                val active = seg <= jet.maxShield
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(9.dp)
                                        .background(
                                            color = if (active) ArcadeCyan else CockpitBlack,
                                            shape = RoundedCornerShape(3.dp),
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (active) Color.White.copy(alpha = 0.5f) else CockpitBorder,
                                            shape = RoundedCornerShape(3.dp),
                                        ),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "${jet.maxShield} / 5 ${Localization.getString(languageCode, "layers")} • +1 / ${String.format("%.1f", jet.shieldRegenSec)}s",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = TextPrimary,
                            maxLines = 1,
                        )
                    }
                }

                // Generator Core Panel
                Surface(
                    color = CockpitSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = PlasmaViolet,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = Localization.getString(languageCode, "generator_core"),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = PlasmaViolet,
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (seg in 1..5) {
                                val active = seg <= jet.generatorRating
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(9.dp)
                                        .background(
                                            color = if (active) PlasmaViolet else CockpitBlack,
                                            shape = RoundedCornerShape(3.dp),
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (active) Color.White.copy(alpha = 0.45f) else CockpitBorder,
                                            shape = RoundedCornerShape(3.dp),
                                        ),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "TIER ${jet.generatorRating} • SP CD ${String.format("%.1f", jet.generatorCooldownSec)}s",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = TextPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 6-Stat Performance Matrix
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FighterStatBar(
                    label = "SPD",
                    valueText = "${String.format("%.2f", jet.speedMultiplier)}x",
                    rating = jet.speedRating,
                    color = jet.accentColor,
                    modifier = Modifier.weight(1f),
                )
                FighterStatBar(
                    label = "ATK",
                    valueText = "${(jet.damageMultiplier * 100).roundToInt()}%",
                    rating = jet.firepowerRating,
                    color = AlertCrimson,
                    modifier = Modifier.weight(1f),
                )
                FighterStatBar(
                    label = "ROF",
                    valueText = "${String.format("%.1f", jet.volleysPerSecond)}/s",
                    rating = jet.fireRateRating,
                    color = RadarEmerald,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(7.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FighterStatBar(
                    label = "SHD",
                    valueText = "${jet.maxShield} HP",
                    rating = jet.shieldRating,
                    color = ArcadeCyan,
                    modifier = Modifier.weight(1f),
                )
                FighterStatBar(
                    label = "GEN",
                    valueText = "${String.format("%.1f", jet.generatorCooldownSec)}s",
                    rating = jet.generatorRating,
                    color = PlasmaViolet,
                    modifier = Modifier.weight(1f),
                )
                FighterStatBar(
                    label = "BMB",
                    valueText = "${jet.startBombs} MAX",
                    rating = jet.bombRating,
                    color = AfterburnerGold,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun FireRatePowerUpCard(
    jet: JetType,
    previewPowerLevel: Int,
    onSelectPowerLevel: (Int) -> Unit,
    languageCode: String = "en",
    modifier: Modifier = Modifier,
) {
    val tiers = jet.weaponPattern.powerUpTiers()
    val activeTier = jet.powerUpTier(previewPowerLevel)
    val shotsPerSec = jet.shotsPerSecond(previewPowerLevel)

    Surface(
        color = CockpitCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AfterburnerGold.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("fire_rate_card"),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = null,
                        tint = RadarEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = Localization.getString(languageCode, "powerup_progression"),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = AfterburnerGold,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = ArcadeCyan.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.8.dp, ArcadeCyan.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = jet.weaponPattern.weaponRole.roleTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                    color = ArcadeCyan,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Surface(
                                color = AfterburnerGold.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(0.8.dp, AfterburnerGold.copy(alpha = 0.55f)),
                            ) {
                                Text(
                                    text = "10s STACK",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                    color = AfterburnerGold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Text(
                            text = jet.weaponName,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${String.format("%.1f", shotsPerSec)} SHOTS/S",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = RadarEmerald,
                    )
                    Text(
                        text = "${jet.fireIntervalMillis}ms • VEL ${(jet.bulletSpeedMultiplier * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = TextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Interactive LV 1 .. LV 4 Power-Up Selector Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tiers.forEach { tier ->
                    val selected = tier.level == previewPowerLevel
                    Surface(
                        onClick = { onSelectPowerLevel(tier.level) },
                        color = if (selected) AfterburnerGold.copy(alpha = 0.2f) else CockpitSurface,
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) AfterburnerGold else CockpitBorder,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("powerup_tier_${tier.level}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "${Localization.getString(languageCode, "test_lv")}${tier.level}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (selected) AfterburnerGold else TextSecondary,
                            )
                            Text(
                                text = "${tier.projectileCount}X",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                color = if (selected) TextPrimary else ArcadeCyan,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Active Power-Up Tier Readout
            Surface(
                color = CockpitSurface,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, CockpitBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${Localization.getString(languageCode, "test_lv")}${activeTier.level} • ${activeTier.label}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = ArcadeCyan,
                        )
                        Text(
                            text = activeTier.summary,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                            color = TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (activeTier.traitTag != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = RadarEmerald.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, RadarEmerald.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = activeTier.traitTag,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = RadarEmerald,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = CockpitSurface,
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = TextSecondary,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun FighterStatBar(
    label: String,
    valueText: String,
    rating: Int,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = TextSecondary,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = color,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (i in 1..5) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .background(
                            color = if (i <= rating) color else CockpitBlack,
                            shape = RoundedCornerShape(2.dp),
                        ),
                )
            }
        }
    }
}
