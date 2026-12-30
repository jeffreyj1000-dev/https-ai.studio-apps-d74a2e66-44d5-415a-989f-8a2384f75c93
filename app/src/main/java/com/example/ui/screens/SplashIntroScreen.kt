package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Localization
import com.example.ui.theme.AfterburnerGold
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ArcadeCyan
import com.example.ui.theme.CockpitBlack
import com.example.ui.theme.RadarEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SplashIntroScreen(
    languageCode: String = "en",
    onEnterTitle: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "splash_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CockpitBlack)
            .clickable(onClick = onEnterTitle)
            .testTag("splash_screen"),
    ) {
        // Atmospheric background key art
        Image(
            painter = painterResource(id = R.drawable.img_title_hangar),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Dark gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to CockpitBlack.copy(alpha = 0.82f),
                        0.5f to CockpitBlack.copy(alpha = 0.5f),
                        1.0f to CockpitBlack.copy(alpha = 0.95f),
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            // Studio / Creator Banner
            Text(
                text = Localization.getString(languageCode, "splash_presented_by"),
                style = MaterialTheme.typography.labelLarge,
                color = ArcadeCyan,
                letterSpacing = 3.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Creator Credit
            Text(
                text = Localization.getString(languageCode, "splash_created_by"),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 46.sp,
                ),
                color = AfterburnerGold,
                textAlign = TextAlign.Center,
            )

            Box(
                modifier = Modifier
                    .padding(vertical = 16.dp)
                    .width(140.dp)
                    .height(3.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, RadarEmerald, AfterburnerGold, Color.Transparent)
                        )
                    ),
            )

            Spacer(modifier = Modifier.weight(1f))

            // Game Logo Teaser
            Icon(
                imageVector = Icons.Filled.FlightTakeoff,
                contentDescription = null,
                tint = AlertCrimson,
                modifier = Modifier.size(64.dp),
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "SKY FIGHTERS EXTREME HD",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
            )
            Text(
                text = Localization.getString(languageCode, "title_subtitle"),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                letterSpacing = 1.2.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.weight(1f))

            // Enter Button
            Button(
                onClick = onEnterTitle,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AlertCrimson,
                    contentColor = TextPrimary,
                ),
                border = BorderStroke(1.dp, AfterburnerGold.copy(alpha = 0.8f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("enter_title_button"),
            ) {
                Text(
                    text = Localization.getString(languageCode, "press_to_start"),
                    style = MaterialTheme.typography.titleLarge,
                    letterSpacing = 1.5.sp,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = Localization.getString(languageCode, "tap_to_continue"),
                style = MaterialTheme.typography.labelSmall,
                color = AfterburnerGold,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(pulseAlpha),
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
