package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.FighterCountry
import com.example.ui.theme.CockpitSurface
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CountryFlag(
    country: FighterCountry,
    modifier: Modifier = Modifier,
    width: Dp = 26.dp,
    height: Dp = 18.dp,
) {
    val shape = RoundedCornerShape(3.dp)
    Canvas(
        modifier = modifier
            .size(width = width, height = height)
            .clip(shape)
            .border(0.8.dp, Color.White.copy(alpha = 0.45f), shape)
            .semantics { contentDescription = "${country.displayName} flag" },
    ) {
        drawFlag(country)
    }
}

@Composable
fun CountryFlagBadge(
    country: FighterCountry,
    modifier: Modifier = Modifier,
    showFullName: Boolean = false,
    accentColor: Color = Color.White,
) {
    Surface(
        color = CockpitSurface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(6.dp),
        modifier = modifier.border(0.8.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            CountryFlag(country = country, width = 22.dp, height = 15.dp)
            Text(
                text = if (showFullName) country.displayName.uppercase() else country.isoCode,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = TextPrimary,
                maxLines = 1,
            )
        }
    }
}

private fun DrawScope.drawFlag(country: FighterCountry) {
    val w = size.width
    val h = size.height

    when (country) {
        FighterCountry.DOMINICAN_REPUBLIC -> {
            // Blue & red quarters divided by white cross + center coat of arms crest
            val domBlue = Color(0xFF002D62)
            val domRed = Color(0xFFCE1126)
            drawRect(Color.White)
            drawRect(domBlue, Offset(0f, 0f), Size(w * 0.42f, h * 0.40f))
            drawRect(domRed, Offset(w * 0.58f, 0f), Size(w * 0.42f, h * 0.40f))
            drawRect(domRed, Offset(0f, h * 0.60f), Size(w * 0.42f, h * 0.40f))
            drawRect(domBlue, Offset(w * 0.58f, h * 0.60f), Size(w * 0.42f, h * 0.40f))
            // Center emblem
            drawCircle(Color(0xFF15803D), radius = h * 0.12f, center = Offset(w * 0.5f, h * 0.5f))
            drawCircle(Color(0xFFFACC15), radius = h * 0.06f, center = Offset(w * 0.5f, h * 0.5f))
        }

        FighterCountry.USA -> {
            // 13 red/white stripes + navy canton with white star dots
            val usaRed = Color(0xFFB22234)
            val usaBlue = Color(0xFF3C3B6E)
            drawRect(Color.White)
            val stripeH = h / 13f
            for (i in 0 until 13 step 2) {
                drawRect(usaRed, Offset(0f, i * stripeH), Size(w, stripeH + 0.5f))
            }
            val cantonW = w * 0.44f
            val cantonH = stripeH * 7f
            drawRect(usaBlue, Offset.Zero, Size(cantonW, cantonH))
            for (row in 0..2) {
                for (col in 0..3) {
                    val sx = cantonW * (0.16f + col * 0.22f)
                    val sy = cantonH * (0.22f + row * 0.28f)
                    drawCircle(Color.White, radius = h * 0.032f, center = Offset(sx, sy))
                }
            }
        }

        FighterCountry.MEXICO -> {
            // Vertical tricolor green, white, red + eagle crest
            drawVerticalTricolor(Color(0xFF006847), Color.White, Color(0xFFCE1126))
            drawCircle(Color(0xFF92400E), radius = h * 0.13f, center = Offset(w * 0.5f, h * 0.5f))
            drawCircle(Color(0xFF15803D), radius = h * 0.06f, center = Offset(w * 0.5f, h * 0.56f))
        }

        FighterCountry.HAITI -> {
            // Horizontal blue over red + centered white rectangle with coat of arms
            drawRect(Color(0xFF00209F), Offset.Zero, Size(w, h * 0.5f))
            drawRect(Color(0xFFD21034), Offset(0f, h * 0.5f), Size(w, h * 0.5f))
            val boxW = w * 0.28f
            val boxH = h * 0.36f
            drawRect(Color.White, Offset((w - boxW) * 0.5f, (h - boxH) * 0.5f), Size(boxW, boxH))
            drawCircle(Color(0xFF15803D), radius = h * 0.10f, center = Offset(w * 0.5f, h * 0.50f))
            drawRect(Color(0xFFFACC15), Offset(w * 0.45f, h * 0.52f), Size(w * 0.10f, h * 0.08f))
        }

        FighterCountry.JAMAICA -> {
            // Gold diagonal saltire over green (top/bottom) and black (left/right)
            val jamGreen = Color(0xFF009B3A)
            val jamGold = Color(0xFFFED100)
            drawRect(Color.Black)
            drawTriangle(Offset(0f, 0f), Offset(w, 0f), Offset(w * 0.5f, h * 0.5f), jamGreen)
            drawTriangle(Offset(0f, h), Offset(w, h), Offset(w * 0.5f, h * 0.5f), jamGreen)
            drawLine(jamGold, Offset(0f, 0f), Offset(w, h), strokeWidth = h * 0.19f)
            drawLine(jamGold, Offset(w, 0f), Offset(0f, h), strokeWidth = h * 0.19f)
        }

        FighterCountry.FRANCE -> drawVerticalTricolor(Color(0xFF002395), Color.White, Color(0xFFED2939))

        FighterCountry.GERMANY -> drawHorizontalTricolor(Color(0xFF111827), Color(0xFFDD0000), Color(0xFFFFCE00))

        FighterCountry.CHILE -> {
            drawRect(Color.White, Offset.Zero, Size(w, h * 0.5f))
            drawRect(Color(0xFFD52B1E), Offset(0f, h * 0.5f), Size(w, h * 0.5f))
            drawRect(Color(0xFF0039A6), Offset.Zero, Size(w * 0.36f, h * 0.5f))
            drawFilledStar(Offset(w * 0.18f, h * 0.25f), outerR = h * 0.14f, innerR = h * 0.058f, Color.White)
        }

        FighterCountry.UNITED_KINGDOM -> {
            val ukBlue = Color(0xFF012169)
            val ukRed = Color(0xFFC8102E)
            drawRect(ukBlue)
            drawLine(Color.White, Offset(0f, 0f), Offset(w, h), strokeWidth = h * 0.22f)
            drawLine(Color.White, Offset(w, 0f), Offset(0f, h), strokeWidth = h * 0.22f)
            drawLine(ukRed, Offset(0f, 0f), Offset(w, h), strokeWidth = h * 0.10f)
            drawLine(ukRed, Offset(w, 0f), Offset(0f, h), strokeWidth = h * 0.10f)
            drawRect(Color.White, Offset(w * 0.40f, 0f), Size(w * 0.20f, h))
            drawRect(Color.White, Offset(0f, h * 0.36f), Size(w, h * 0.28f))
            drawRect(ukRed, Offset(w * 0.44f, 0f), Size(w * 0.12f, h))
            drawRect(ukRed, Offset(0f, h * 0.42f), Size(w, h * 0.16f))
        }

        FighterCountry.NIGERIA -> drawVerticalTricolor(Color(0xFF008751), Color.White, Color(0xFF008751))

        FighterCountry.CANADA -> {
            val canRed = Color(0xFFD80621)
            drawRect(Color.White)
            drawRect(canRed, Offset.Zero, Size(w * 0.26f, h))
            drawRect(canRed, Offset(w * 0.74f, 0f), Size(w * 0.26f, h))
            // Stylized crisp maple leaf
            val leaf = Path().apply {
                moveTo(w * 0.50f, h * 0.16f)
                lineTo(w * 0.55f, h * 0.34f)
                lineTo(w * 0.65f, h * 0.32f)
                lineTo(w * 0.58f, h * 0.52f)
                lineTo(w * 0.64f, h * 0.60f)
                lineTo(w * 0.52f, h * 0.64f)
                lineTo(w * 0.52f, h * 0.84f)
                lineTo(w * 0.48f, h * 0.84f)
                lineTo(w * 0.48f, h * 0.64f)
                lineTo(w * 0.36f, h * 0.60f)
                lineTo(w * 0.42f, h * 0.52f)
                lineTo(w * 0.35f, h * 0.32f)
                lineTo(w * 0.45f, h * 0.34f)
                close()
            }
            drawPath(leaf, canRed)
        }

        FighterCountry.THAILAND -> {
            val thaRed = Color(0xFFA51931)
            val thaBlue = Color(0xFF2D2A4A)
            drawRect(thaRed, Offset(0f, 0f), Size(w, h * 0.167f))
            drawRect(Color.White, Offset(0f, h * 0.167f), Size(w, h * 0.167f))
            drawRect(thaBlue, Offset(0f, h * 0.333f), Size(w, h * 0.334f))
            drawRect(Color.White, Offset(0f, h * 0.667f), Size(w, h * 0.167f))
            drawRect(thaRed, Offset(0f, h * 0.833f), Size(w, h * 0.167f))
        }

        FighterCountry.ITALY -> drawVerticalTricolor(Color(0xFF009246), Color.White, Color(0xFFCE2B37))

        FighterCountry.INDONESIA -> {
            drawRect(Color(0xFFFF0000), Offset.Zero, Size(w, h * 0.5f))
            drawRect(Color.White, Offset(0f, h * 0.5f), Size(w, h * 0.5f))
        }

        FighterCountry.EGYPT -> {
            drawHorizontalTricolor(Color(0xFFCE1126), Color.White, Color(0xFF111827))
            drawCircle(Color(0xFFC09300), radius = h * 0.11f, center = Offset(w * 0.5f, h * 0.5f))
        }

        FighterCountry.SPAIN -> {
            val espRed = Color(0xFFAA151B)
            val espGold = Color(0xFFF1BF00)
            drawRect(espRed, Offset.Zero, Size(w, h * 0.25f))
            drawRect(espGold, Offset(0f, h * 0.25f), Size(w, h * 0.50f))
            drawRect(espRed, Offset(0f, h * 0.75f), Size(w, h * 0.25f))
            drawRect(espRed, Offset(w * 0.24f, h * 0.35f), Size(w * 0.12f, h * 0.28f))
            drawCircle(Color(0xFF854D0E), radius = h * 0.07f, center = Offset(w * 0.30f, h * 0.35f))
        }

        FighterCountry.SOUTH_AFRICA -> {
            val zafRed = Color(0xFFE03C31)
            val zafBlue = Color(0xFF001489)
            val zafGreen = Color(0xFF007749)
            val zafGold = Color(0xFFFFB81C)
            drawRect(zafRed, Offset.Zero, Size(w, h * 0.5f))
            drawRect(zafBlue, Offset(0f, h * 0.5f), Size(w, h * 0.5f))
            drawRect(Color.White, Offset(0f, h * 0.34f), Size(w, h * 0.32f))
            drawTriangle(Offset(0f, 0f), Offset(w * 0.45f, h * 0.5f), Offset(0f, h), Color.White)
            drawRect(zafGreen, Offset(w * 0.32f, h * 0.40f), Size(w * 0.68f, h * 0.20f))
            drawTriangle(Offset(0f, h * 0.06f), Offset(w * 0.40f, h * 0.5f), Offset(0f, h * 0.94f), zafGreen)
            drawTriangle(Offset(0f, h * 0.17f), Offset(w * 0.28f, h * 0.5f), Offset(0f, h * 0.83f), zafGold)
            drawTriangle(Offset(0f, h * 0.24f), Offset(w * 0.22f, h * 0.5f), Offset(0f, h * 0.76f), Color.Black)
        }

        FighterCountry.MOROCCO -> {
            drawRect(Color(0xFFC1272D))
            drawStarOutline(Offset(w * 0.5f, h * 0.5f), radius = h * 0.28f, Color(0xFF006233))
        }

        FighterCountry.BRAZIL -> {
            drawRect(Color(0xFF009C3B))
            val diamond = Path().apply {
                moveTo(w * 0.5f, h * 0.12f)
                lineTo(w * 0.86f, h * 0.5f)
                lineTo(w * 0.5f, h * 0.88f)
                lineTo(w * 0.14f, h * 0.5f)
                close()
            }
            drawPath(diamond, Color(0xFFFFDF00))
            drawCircle(Color(0xFF002776), radius = h * 0.24f, center = Offset(w * 0.5f, h * 0.5f))
            drawLine(
                color = Color.White,
                start = Offset(w * 0.36f, h * 0.46f),
                end = Offset(w * 0.64f, h * 0.54f),
                strokeWidth = h * 0.05f,
            )
        }

        FighterCountry.SWEDEN -> {
            drawRect(Color(0xFF006AA7))
            drawRect(Color(0xFFFECC02), Offset(w * 0.30f, 0f), Size(w * 0.14f, h))
            drawRect(Color(0xFFFECC02), Offset(0f, h * 0.40f), Size(w, h * 0.20f))
        }

        FighterCountry.ARGENTINA -> {
            val argBlue = Color(0xFF74ACDF)
            drawHorizontalTricolor(argBlue, Color.White, argBlue)
            drawCircle(Color(0xFFF6B40E), radius = h * 0.13f, center = Offset(w * 0.5f, h * 0.5f))
        }

        FighterCountry.SOUTH_KOREA -> {
            drawRect(Color.White)
            val center = Offset(w * 0.5f, h * 0.5f)
            val r = h * 0.24f
            drawArc(
                color = Color(0xFFCD2E3A),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
            )
            drawArc(
                color = Color(0xFF0047A0),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
            )
            drawLine(Color.Black, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.28f, h * 0.16f), strokeWidth = h * 0.07f)
            drawLine(Color.Black, Offset(w * 0.72f, h * 0.16f), Offset(w * 0.82f, h * 0.26f), strokeWidth = h * 0.07f)
            drawLine(Color.Black, Offset(w * 0.18f, h * 0.74f), Offset(w * 0.28f, h * 0.84f), strokeWidth = h * 0.07f)
            drawLine(Color.Black, Offset(w * 0.72f, h * 0.84f), Offset(w * 0.82f, h * 0.74f), strokeWidth = h * 0.07f)
        }

        FighterCountry.GREECE -> {
            val grcBlue = Color(0xFF0D5EAF)
            drawRect(Color.White)
            val stripeH = h / 9f
            for (i in 0 until 9 step 2) {
                drawRect(grcBlue, Offset(0f, i * stripeH), Size(w, stripeH + 0.5f))
            }
            val canton = stripeH * 5f
            drawRect(grcBlue, Offset.Zero, Size(canton * 1.15f, canton))
            drawRect(Color.White, Offset(canton * 0.45f, 0f), Size(canton * 0.25f, canton))
            drawRect(Color.White, Offset(0f, canton * 0.38f), Size(canton * 1.15f, canton * 0.24f))
        }

        FighterCountry.INDIA -> {
            drawHorizontalTricolor(Color(0xFFFF9933), Color.White, Color(0xFF138808))
            drawCircle(
                color = Color(0xFF000080),
                radius = h * 0.13f,
                center = Offset(w * 0.5f, h * 0.5f),
                style = Stroke(width = h * 0.045f),
            )
            drawCircle(Color(0xFF000080), radius = h * 0.04f, center = Offset(w * 0.5f, h * 0.5f))
        }

        FighterCountry.PHILIPPINES -> {
            drawRect(Color(0xFF0038A8), Offset.Zero, Size(w, h * 0.5f))
            drawRect(Color(0xFFCE1126), Offset(0f, h * 0.5f), Size(w, h * 0.5f))
            drawTriangle(Offset.Zero, Offset(w * 0.44f, h * 0.5f), Offset(0f, h), Color.White)
            drawCircle(Color(0xFFFCD116), radius = h * 0.12f, center = Offset(w * 0.16f, h * 0.5f))
        }

        FighterCountry.VIETNAM -> {
            drawRect(Color(0xFFDA251D))
            drawFilledStar(Offset(w * 0.5f, h * 0.5f), outerR = h * 0.30f, innerR = h * 0.12f, Color(0xFFFFFF00))
        }

        FighterCountry.JAPAN -> {
            drawRect(Color.White)
            drawCircle(Color(0xFFBC002D), radius = h * 0.28f, center = Offset(w * 0.5f, h * 0.5f))
        }

        FighterCountry.COLOMBIA -> {
            drawRect(Color(0xFFFCD116), Offset.Zero, Size(w, h * 0.50f))
            drawRect(Color(0xFF003893), Offset(0f, h * 0.50f), Size(w, h * 0.25f))
            drawRect(Color(0xFFCE1126), Offset(0f, h * 0.75f), Size(w, h * 0.25f))
        }

        FighterCountry.GHANA -> {
            drawHorizontalTricolor(Color(0xFFCF0921), Color(0xFFFCD116), Color(0xFF006B3F))
            drawFilledStar(Offset(w * 0.5f, h * 0.5f), outerR = h * 0.16f, innerR = h * 0.065f, Color.Black)
        }

        FighterCountry.KENYA -> {
            drawRect(Color.Black, Offset(0f, 0f), Size(w, h * 0.30f))
            drawRect(Color.White, Offset(0f, h * 0.30f), Size(w, h * 0.06f))
            drawRect(Color(0xFFBB0000), Offset(0f, h * 0.36f), Size(w, h * 0.28f))
            drawRect(Color.White, Offset(0f, h * 0.64f), Size(w, h * 0.06f))
            drawRect(Color(0xFF006600), Offset(0f, h * 0.70f), Size(w, h * 0.30f))
            // Crossed spears + Maasai shield
            drawLine(Color.White, Offset(w * 0.42f, h * 0.24f), Offset(w * 0.58f, h * 0.76f), strokeWidth = 1.4f)
            drawLine(Color.White, Offset(w * 0.58f, h * 0.24f), Offset(w * 0.42f, h * 0.76f), strokeWidth = 1.4f)
            drawOval(Color(0xFFBB0000), Offset(w * 0.43f, h * 0.26f), Size(w * 0.14f, h * 0.48f))
            drawOval(Color.Black, Offset(w * 0.46f, h * 0.34f), Size(w * 0.08f, h * 0.32f))
            drawCircle(Color.White, radius = h * 0.045f, center = Offset(w * 0.5f, h * 0.5f))
        }

        FighterCountry.PUERTO_RICO -> {
            // 5 red & white horizontal stripes + royal blue hoist triangle + white star
            val prRed = Color(0xFFED0000)
            val prBlue = Color(0xFF0050F0)
            val stripeH = h / 5f
            drawRect(Color.White)
            drawRect(prRed, Offset(0f, 0f), Size(w, stripeH + 0.5f))
            drawRect(prRed, Offset(0f, stripeH * 2f), Size(w, stripeH + 0.5f))
            drawRect(prRed, Offset(0f, stripeH * 4f), Size(w, stripeH + 0.5f))
            drawTriangle(Offset.Zero, Offset(w * 0.48f, h * 0.5f), Offset(0f, h), prBlue)
            drawFilledStar(Offset(w * 0.17f, h * 0.5f), outerR = h * 0.17f, innerR = h * 0.068f, Color.White)
        }

        FighterCountry.CHINA -> {
            // Crimson field + large golden star + 4 smaller golden stars arcing right
            val cnGold = Color(0xFFFFDE00)
            drawRect(Color(0xFFDE2910))
            drawFilledStar(Offset(w * 0.20f, h * 0.30f), outerR = h * 0.16f, innerR = h * 0.064f, cnGold)
            drawFilledStar(Offset(w * 0.37f, h * 0.16f), outerR = h * 0.055f, innerR = h * 0.022f, cnGold)
            drawFilledStar(Offset(w * 0.43f, h * 0.27f), outerR = h * 0.055f, innerR = h * 0.022f, cnGold)
            drawFilledStar(Offset(w * 0.43f, h * 0.41f), outerR = h * 0.055f, innerR = h * 0.022f, cnGold)
            drawFilledStar(Offset(w * 0.37f, h * 0.52f), outerR = h * 0.055f, innerR = h * 0.022f, cnGold)
        }

        FighterCountry.CUBA -> {
            // 5 blue & white horizontal stripes + red hoist triangle + white star
            val cuBlue = Color(0xFF002A8F)
            val cuRed = Color(0xFFCF142B)
            val stripeH = h / 5f
            drawRect(Color.White)
            drawRect(cuBlue, Offset(0f, 0f), Size(w, stripeH + 0.5f))
            drawRect(cuBlue, Offset(0f, stripeH * 2f), Size(w, stripeH + 0.5f))
            drawRect(cuBlue, Offset(0f, stripeH * 4f), Size(w, stripeH + 0.5f))
            drawTriangle(Offset.Zero, Offset(w * 0.48f, h * 0.5f), Offset(0f, h), cuRed)
            drawFilledStar(Offset(w * 0.17f, h * 0.5f), outerR = h * 0.17f, innerR = h * 0.068f, Color.White)
        }
    }
}

private fun DrawScope.drawVerticalTricolor(left: Color, mid: Color, right: Color) {
    val third = size.width / 3f
    drawRect(left, Offset.Zero, Size(third + 0.5f, size.height))
    drawRect(mid, Offset(third, 0f), Size(third + 0.5f, size.height))
    drawRect(right, Offset(third * 2f, 0f), Size(third + 0.5f, size.height))
}

private fun DrawScope.drawHorizontalTricolor(top: Color, mid: Color, bottom: Color) {
    val third = size.height / 3f
    drawRect(top, Offset.Zero, Size(size.width, third + 0.5f))
    drawRect(mid, Offset(0f, third), Size(size.width, third + 0.5f))
    drawRect(bottom, Offset(0f, third * 2f), Size(size.width, third + 0.5f))
}

private fun DrawScope.drawTriangle(p1: Offset, p2: Offset, p3: Offset, color: Color) {
    val path = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(p3.x, p3.y)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawFilledStar(center: Offset, outerR: Float, innerR: Float, color: Color) {
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = (-PI / 2.0) + i * (PI / 5.0)
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawStarOutline(center: Offset, radius: Float, color: Color) {
    val path = Path()
    val order = intArrayOf(0, 2, 4, 1, 3, 0)
    order.forEachIndexed { idx, vertex ->
        val angle = (-PI / 2.0) + vertex * (2.0 * PI / 5.0)
        val x = center.x + (cos(angle) * radius).toFloat()
        val y = center.y + (sin(angle) * radius).toFloat()
        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, color, style = Stroke(width = 1.6f))
}
