package com.example.game.sprites

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Supersampled (2x HD) pre-rendered 32-bit arcade terrain stamps inspired by Sonic Wings Special:
 * - Multi-canopy botanical broadleaf trees with organic scalloped leaf crowns, trunks, exposed root
 *   spurs, under-canopy crevices, and SE directional umbra/penumbra shadows.
 * - Multi-altitude pine/conifer stands with serrated 12-point bough tiers and radial needle highlights.
 * - Forward airbases with concrete apron joints, corrugated steel hangars, tie-down recon fighters,
 *   fuel silos, ATC radar towers, and helipads.
 * - Desert sandstone strata mesas, multi-palm oases with curved feather fronds, refinery manifolds,
 *   barchan dunes, and desert radar bunkers.
 * - Armored citadel reactor decks, obsidian magma craters, missile silos, and shield pylons.
 *
 * Baked lazily once into ImageBitmaps for zero per-frame allocations at 120 FPS.
 */
object TerrainDetailAtlas {

    const val BASE_TILE_WORLD_W = 360f
    const val BASE_TILE_WORLD_H = 512f
    private const val BASE_TILE_PX_W = 1440
    private const val BASE_TILE_PX_H = 2048

    @Volatile
    var isPreloaded: Boolean = false
        private set

    val forestBaseTile: ImageBitmap by lazy { bakeForestContinuousBaseTile() }
    val desertBaseTile: ImageBitmap by lazy { bakeDesertContinuousBaseTile() }
    val citadelBaseTile: ImageBitmap by lazy { bakeCitadelContinuousBaseTile() }

    val forestBroadleaf0: ImageBitmap by lazy { bakeBroadleafTreeVariant(variant = 0) }
    val forestBroadleaf1: ImageBitmap by lazy { bakeBroadleafTreeVariant(variant = 1) }
    val forestPineStand: ImageBitmap by lazy { bakePineTreeStand() }
    val forestOutpost: ImageBitmap by lazy { bakeForestAirbaseCompound() }
    val forestLagoon: ImageBitmap by lazy { bakeForestLagoonPier() }
    val forestClearing: ImageBitmap by lazy { bakeForestRockMeadow() }

    val desertMesa: ImageBitmap by lazy { bakeDesertSandstoneMesa() }
    val desertOasis: ImageBitmap by lazy { bakeDesertOasisPalms() }
    val desertRefinery: ImageBitmap by lazy { bakeDesertRefineryOutpost() }
    val desertDunes: ImageBitmap by lazy { bakeDesertDuneBoulders() }
    val desertBunker: ImageBitmap by lazy { bakeDesertRadarBunker() }

    val citadelReactor: ImageBitmap by lazy { bakeCitadelReactorDeck() }
    val citadelVolcano: ImageBitmap by lazy { bakeCitadelObsidianCrater() }
    val citadelSilo: ImageBitmap by lazy { bakeCitadelArmoredSilo() }
    val citadelPylon: ImageBitmap by lazy { bakeCitadelShieldTower() }

    val lunarCrater: ImageBitmap by lazy { bakeLunarImpactCrater() }
    val lunarBasin: ImageBitmap by lazy { bakeLunarRegolithBasin() }

    /**
     * Pre-bakes all 2x HD seamless base terrain tiles and terrain detail stamps asynchronously
     * before entering combat so zero lazy bitmap baking occurs mid-flight.
     */
    fun preloadAll() {
        forestBaseTile
        desertBaseTile
        citadelBaseTile
        forestBroadleaf0
        forestBroadleaf1
        forestPineStand
        forestOutpost
        forestLagoon
        forestClearing
        desertMesa
        desertOasis
        desertRefinery
        desertDunes
        desertBunker
        citadelReactor
        citadelVolcano
        citadelSilo
        citadelPylon
        lunarCrater
        lunarBasin
        isPreloaded = true
    }

    private inline fun drawPeriodicY(tileH: Float, cy: Float, maxRadius: Float, drawAt: (Float) -> Unit) {
        drawAt(cy)
        if (cy < maxRadius) drawAt(cy + tileH)
        if (cy > tileH - maxRadius) drawAt(cy - tileH)
    }

    private fun bakeForestContinuousBaseTile(): ImageBitmap {
        val w = BASE_TILE_PX_W
        val h = BASE_TILE_PX_H
        val wf = w.toFloat()
        val hf = h.toFloat()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()
        val tileRng = Random(1017)

        // 1. Horizontal tonal grass relief (identical top and bottom edges for zero seam)
        p.shader = LinearGradient(
            0f, 0f, wf, 0f,
            intArrayOf(0xFF064E3B.toInt(), 0xFF0F6B3A.toInt(), 0xFF15803D.toInt(), 0xFF0E6838.toInt(), 0xFF064E3B.toInt()),
            floatArrayOf(0f, 0.25f, 0.54f, 0.80f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, wf, hf, p)
        p.shader = null

        // 2. Soft sunlit meadow patches & shaded woodland glades wrapped seamlessly across Y
        for (i in 0 until 26) {
            val mx = tileRng.nextFloat() * wf
            val my = tileRng.nextFloat() * hf
            val rx = 74f + tileRng.nextFloat() * 110f
            val ry = 54f + tileRng.nextFloat() * 88f
            val isLight = (i % 3 != 0)
            p.color = if (isLight) {
                if (i % 2 == 0) 0x344ADE80 else 0x2684CC16
            } else {
                0x36022C22
            }
            drawPeriodicY(hf, my, ry + 8f) { wy ->
                c.drawOval(RectF(mx - rx, wy - ry, mx + rx, wy + ry), p)
            }
        }

        // 3. Seamless periodic highland contour shelves (exact integer cycle counts)
        for (band in 0 until 4) {
            val baseX = wf * (0.14f + band * 0.24f)
            val amp = 34f + (band % 2) * 18f
            val cycles = 2 + (band % 2)
            path.reset()
            var sy = -16f
            var first = true
            while (sy <= hf + 16f) {
                val ang = (sy / hf) * (2f * PI.toFloat()) * cycles + band * 1.1f
                val sx = baseX + sin(ang) * amp + cos(ang * 2f) * 12f
                if (first) {
                    path.moveTo(sx, sy)
                    first = false
                } else {
                    path.lineTo(sx, sy)
                }
                sy += 16f
            }
            p.style = Paint.Style.STROKE
            p.strokeCap = Paint.Cap.ROUND
            p.strokeWidth = 28f
            p.color = 0x24022C22
            c.drawPath(path, p)
            p.strokeWidth = 8f
            p.color = 0x2686EFAC
            c.drawPath(path, p)
            p.style = Paint.Style.FILL
        }

        // 4. Micro undergrowth fern rosettes, grass blades & wildflower specks wrapped across tile edges
        for (i in 0 until 240) {
            val gx = tileRng.nextFloat() * wf
            val gy = tileRng.nextFloat() * hf
            val r = 2.4f + tileRng.nextFloat() * 4.4f
            p.color = when (i % 5) {
                0 -> 0x44052E16
                1 -> 0x4E16A34A
                2 -> 0x484ADE80
                3 -> 0x3CBEE64A.toInt()
                else -> 0x50FDE047
            }
            drawPeriodicY(hf, gy, r + 6f) { wy ->
                if (i % 5 == 4 && i % 15 == 4) {
                    c.drawCircle(gx, wy, 2.2f, p)
                } else {
                    c.drawCircle(gx, wy, r, p)
                }
            }
        }

        return bmp.asImageBitmap()
    }

    private fun bakeDesertContinuousBaseTile(): ImageBitmap {
        val w = BASE_TILE_PX_W
        val h = BASE_TILE_PX_H
        val wf = w.toFloat()
        val hf = h.toFloat()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()
        val tileRng = Random(2049)

        // 1. Seamless warm Sahara sandstone gradient across X (top & bottom edges match 100%)
        p.shader = LinearGradient(
            0f, 0f, wf, 0f,
            intArrayOf(0xFF9A3412.toInt(), 0xFFC25E00.toInt(), 0xFFD97706.toInt(), 0xFFEA8A1A.toInt(), 0xFFB45309.toInt()),
            floatArrayOf(0f, 0.24f, 0.52f, 0.78f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, wf, hf, p)
        p.shader = null

        // 2. Soft wind-blown sand drifts & sandstone gravel flats wrapped across Y
        for (i in 0 until 24) {
            val dx = tileRng.nextFloat() * wf
            val dy = tileRng.nextFloat() * hf
            val rx = 86f + tileRng.nextFloat() * 124f
            val ry = 42f + tileRng.nextFloat() * 68f
            p.color = when (i % 3) {
                0 -> 0x28FDE68A
                1 -> 0x267C2D12
                else -> 0x22FED7AA
            }
            drawPeriodicY(hf, dy, ry + 8f) { wy ->
                c.drawOval(RectF(dx - rx, wy - ry, dx + rx, wy + ry), p)
            }
        }

        // 3. Continuous diagonal-sweeping wind-carved sand dune crests (periodic along Y)
        val crestCount = 8
        val crestStep = hf / crestCount
        for (cIdx in 0 until crestCount) {
            val baseCy = cIdx * crestStep + crestStep * 0.5f
            path.reset()
            var sx = -16f
            var first = true
            while (sx <= wf + 16f) {
                val wave = sin((sx / wf) * 2f * PI.toFloat() * 2f + cIdx * 0.85f) * 24f +
                    cos((sx / wf) * 2f * PI.toFloat() + cIdx * 1.4f) * 12f
                val sy = baseCy + wave
                if (first) {
                    path.moveTo(sx, sy)
                    first = false
                } else {
                    path.lineTo(sx, sy)
                }
                sx += 20f
            }
            drawPeriodicY(hf, baseCy, 56f) { wy ->
                val dyShift = wy - baseCy
                c.save()
                c.translate(0f, dyShift)
                p.style = Paint.Style.STROKE
                p.strokeCap = Paint.Cap.ROUND
                p.strokeWidth = 22f
                p.color = 0x2E7C2D12
                c.drawPath(path, p)
                p.strokeWidth = 6f
                p.color = 0x42FEF08A
                c.drawPath(path, p)
                p.style = Paint.Style.FILL
                c.restore()
            }
        }

        // 4. Fine desert pebbles, sandstone grit & wind ripples wrapped cleanly
        for (i in 0 until 210) {
            val px = tileRng.nextFloat() * wf
            val py = tileRng.nextFloat() * hf
            p.color = when (i % 4) {
                0 -> 0x467C2D12
                1 -> 0x44FDE047
                2 -> 0x389A3412
                else -> 0x3CFED7AA
            }
            drawPeriodicY(hf, py, 10f) { wy ->
                if (i % 3 == 0) {
                    c.drawLine(px, wy, px + 18f, wy + 2.5f, p.apply { strokeWidth = 1.6f })
                } else {
                    c.drawCircle(px, wy, 2.0f + (i % 3), p)
                }
            }
        }

        return bmp.asImageBitmap()
    }

    private fun bakeCitadelContinuousBaseTile(): ImageBitmap {
        val w = BASE_TILE_PX_W
        val h = BASE_TILE_PX_H
        val wf = w.toFloat()
        val hf = h.toFloat()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val tileRng = Random(3091)

        // 1. Basalt / volcanic fortress steel base wash along X (zero top/bottom seam)
        p.shader = LinearGradient(
            0f, 0f, wf, 0f,
            intArrayOf(0xFF140826.toInt(), 0xFF28103C.toInt(), 0xFF4C1535.toInt(), 0xFF2B113E.toInt(), 0xFF140826.toInt()),
            floatArrayOf(0f, 0.25f, 0.50f, 0.75f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, wf, hf, p)
        p.shader = null

        // 2. Modular armored citadel deck plates (8 exact rows of 128px = 1024px)
        val panelH = 128f
        val panelW = 180f
        for (row in 0 until 8) {
            val py = row * panelH
            for (col in 0 until 4) {
                val px = col * panelW
                val inset = 6f
                p.style = Paint.Style.FILL
                p.color = if ((row + col) % 2 == 0) 0x2C1E293B else 0x260F172A
                c.drawRoundRect(RectF(px + inset, py + inset, px + panelW - inset, py + panelH - inset), 10f, 10f, p)

                // Recessed bevel highlight & dark seam
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.0f
                p.color = 0x2A64748B
                c.drawRect(px + inset, py + inset, px + panelW - inset, py + panelH - inset, p)

                // Corner rivets
                p.style = Paint.Style.FILL
                p.color = 0x4094A3B8
                c.drawCircle(px + 15f, py + 15f, 2.5f, p)
                c.drawCircle(px + panelW - 15f, py + 15f, 2.5f, p)
                c.drawCircle(px + 15f, py + panelH - 15f, 2.5f, p)
                c.drawCircle(px + panelW - 15f, py + panelH - 15f, 2.5f, p)

                // Cooling louver grill on alternating tiles
                if ((row + col * 2) % 3 == 0) {
                    p.color = 0x52020617
                    for (slot in 0 until 4) {
                        val sy = py + 36f + slot * 14f
                        c.drawRect(px + 34f, sy, px + panelW - 34f, sy + 5f, p)
                    }
                }
            }
        }

        // 3. Continuous subterranean plasma & magma conduits running seamlessly top-to-bottom
        val conduitXs = floatArrayOf(wf * 0.16f, wf * 0.84f)
        for (cx in conduitXs) {
            p.color = 0xFF0F172A.toInt()
            c.drawRect(cx - 10f, 0f, cx + 10f, hf, p)
            p.color = 0x5538BDF8
            c.drawRect(cx - 2.5f, 0f, cx + 2.5f, hf, p)
        }

        // 4. Volcanic scorch soot & ember pit decals wrapped seamlessly
        for (i in 0 until 20) {
            val sx = tileRng.nextFloat() * wf
            val sy = tileRng.nextFloat() * hf
            val r = 24f + tileRng.nextFloat() * 44f
            p.color = if (i % 3 == 0) 0x24EA580C else 0x30020617
            drawPeriodicY(hf, sy, r + 6f) { wy ->
                c.drawCircle(sx, wy, r, p)
            }
        }

        return bmp.asImageBitmap()
    }

    /**
     * Builds an organic scalloped botanical leaf cluster silhouette so canopies read like real
     * overlapping tree boughs instead of plain geometric circles.
     */
    private fun buildScallopedLobePath(
        out: Path,
        cx: Float,
        cy: Float,
        radius: Float,
        lobes: Int,
        phaseOffset: Float,
        scallopDepth: Float = 0.14f,
    ) {
        out.reset()
        val steps = lobes * 4
        for (i in 0 until steps) {
            val ang = (i.toFloat() / steps) * (2f * PI.toFloat()) + phaseOffset
            val wave = cos((i.toFloat() / steps) * lobes * 2f * PI.toFloat())
            val r = radius * (1f + wave * scallopDepth)
            val px = cx + cos(ang) * r
            val py = cy + sin(ang) * r
            if (i == 0) out.moveTo(px, py) else out.lineTo(px, py)
        }
        out.close()
    }

    private fun drawFacetedBoulder(
        c: Canvas,
        p: Paint,
        path: Path,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        darkCol: Int,
        midCol: Int,
        lightCol: Int,
        shadowCol: Int,
    ) {
        // SE cast ground shadow
        p.style = Paint.Style.FILL
        p.color = shadowCol
        c.drawOval(RectF(cx - rx * 0.55f + 8f, cy - ry * 0.35f + 9f, cx + rx * 1.15f + 8f, cy + ry * 0.95f + 9f), p)

        // Base angular rock silhouette
        path.reset()
        path.moveTo(cx - rx * 0.92f, cy + ry * 0.18f)
        path.lineTo(cx - rx * 0.65f, cy - ry * 0.72f)
        path.lineTo(cx + rx * 0.12f, cy - ry * 0.95f)
        path.lineTo(cx + rx * 0.88f, cy - ry * 0.42f)
        path.lineTo(cx + rx * 0.96f, cy + ry * 0.44f)
        path.lineTo(cx + rx * 0.18f, cy + ry * 0.90f)
        path.lineTo(cx - rx * 0.72f, cy + ry * 0.76f)
        path.close()
        p.color = darkCol
        c.drawPath(path, p)

        // Mid sunlit plane
        path.reset()
        path.moveTo(cx - rx * 0.84f, cy + ry * 0.06f)
        path.lineTo(cx - rx * 0.58f, cy - ry * 0.68f)
        path.lineTo(cx + rx * 0.10f, cy - ry * 0.88f)
        path.lineTo(cx + rx * 0.66f, cy - ry * 0.36f)
        path.lineTo(cx + rx * 0.24f, cy + ry * 0.36f)
        path.lineTo(cx - rx * 0.54f, cy + ry * 0.44f)
        path.close()
        p.color = midCol
        c.drawPath(path, p)

        // Crisp NW sunlit facet crest
        path.reset()
        path.moveTo(cx - rx * 0.64f, cy - ry * 0.16f)
        path.lineTo(cx - rx * 0.50f, cy - ry * 0.62f)
        path.lineTo(cx + rx * 0.08f, cy - ry * 0.80f)
        path.lineTo(cx + rx * 0.24f, cy - ry * 0.34f)
        path.lineTo(cx - rx * 0.28f, cy - ry * 0.05f)
        path.close()
        p.color = lightCol
        c.drawPath(path, p)

        // Micro fracture crack
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.8f
        p.strokeCap = Paint.Cap.ROUND
        p.color = darkCol
        c.drawLine(cx - rx * 0.10f, cy - ry * 0.20f, cx + rx * 0.36f, cy + ry * 0.34f, p)
        p.style = Paint.Style.FILL
    }

    private fun bakeBroadleafTreeVariant(variant: Int): ImageBitmap {
        val w = 192
        val h = 192
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val lobePath = Path()

        // 1. Directional SE ground cast shadow (penumbra + dense umbra aligned to NW sun)
        p.color = 0x3002140A.toInt()
        c.drawOval(RectF(56f, 64f, 184f, 184f), p)
        p.color = 0x6202180C.toInt()
        c.drawOval(RectF(58f, 66f, 170f, 172f), p)

        // 2. Understory grass & fern tufts around the root collar
        p.color = 0xFF065F46.toInt()
        c.drawCircle(70f, 152f, 12f, p)
        c.drawCircle(116f, 148f, 11f, p)
        p.color = 0xFF22C55E.toInt()
        c.drawCircle(68f, 149f, 7f, p)
        c.drawCircle(114f, 145f, 6f, p)

        // 3. Textured gnarled trunk, bark ridge highlight & exposed radial root spurs
        p.color = 0xFF2E1608.toInt()
        c.drawRoundRect(RectF(78f, 102f, 106f, 162f), 8f, 8f, p)
        p.color = 0xFF5C3418.toInt()
        c.drawRoundRect(RectF(80f, 104f, 96f, 158f), 6f, 6f, p)
        p.color = 0xFF85522C.toInt()
        c.drawRoundRect(RectF(82f, 108f, 88f, 152f), 3f, 3f, p)
        // Exposed root spurs & V-branches peeking through lower foliage
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 6f
        p.color = 0xFF3E220F.toInt()
        c.drawLine(82f, 148f, 64f, 166f, p)
        c.drawLine(100f, 148f, 120f, 164f, p)
        c.drawLine(92f, 152f, 92f, 168f, p)
        p.strokeWidth = 5f
        p.color = 0xFF4A2B13.toInt()
        c.drawLine(88f, 112f, 68f, 92f, p)
        c.drawLine(95f, 110f, 116f, 90f, p)
        p.style = Paint.Style.FILL

        // 4. Multi-tiered botanical foliage clusters (9 organic scalloped crowns)
        data class CrownCluster(val x: Float, val y: Float, val r: Float, val lobes: Int, val phase: Float)
        val clusters = if (variant == 0) {
            listOf(
                CrownCluster(58f, 108f, 38f, 9, 0.2f),
                CrownCluster(124f, 110f, 36f, 8, 0.7f),
                CrownCluster(92f, 124f, 35f, 8, 0.4f),
                CrownCluster(52f, 74f, 35f, 9, 1.1f),
                CrownCluster(128f, 74f, 36f, 8, 0.3f),
                CrownCluster(90f, 54f, 42f, 10, 0.6f),
                CrownCluster(66f, 92f, 33f, 8, 0.9f),
                CrownCluster(112f, 88f, 32f, 9, 1.3f),
                CrownCluster(88f, 84f, 38f, 10, 0.1f),
            )
        } else {
            listOf(
                CrownCluster(54f, 102f, 37f, 8, 0.5f),
                CrownCluster(128f, 106f, 38f, 9, 0.1f),
                CrownCluster(90f, 122f, 37f, 9, 0.8f),
                CrownCluster(64f, 60f, 38f, 10, 0.2f),
                CrownCluster(118f, 64f, 35f, 8, 1.2f),
                CrownCluster(92f, 78f, 43f, 10, 0.4f),
                CrownCluster(48f, 82f, 29f, 7, 1.0f),
                CrownCluster(132f, 84f, 28f, 8, 0.6f),
                CrownCluster(82f, 52f, 34f, 9, 1.4f),
            )
        }

        // Outer botanical silhouette rim
        p.color = 0xFF022C22.toInt()
        for (cl in clusters) {
            buildScallopedLobePath(lobePath, cl.x, cl.y, cl.r + 3.5f, cl.lobes, cl.phase, 0.13f)
            c.drawPath(lobePath, p)
        }

        // Deep shaded lower canopy pockets
        p.color = 0xFF064E3B.toInt()
        for (cl in clusters) {
            buildScallopedLobePath(lobePath, cl.x + 2.5f, cl.y + 3.5f, cl.r * 0.96f, cl.lobes, cl.phase, 0.14f)
            c.drawPath(lobePath, p)
        }

        // Mid forest emerald layer
        p.color = 0xFF15803D.toInt()
        for (cl in clusters) {
            buildScallopedLobePath(lobePath, cl.x - 1f, cl.y - 1f, cl.r * 0.84f, cl.lobes, cl.phase + 0.2f, 0.15f)
            c.drawPath(lobePath, p)
        }

        // Upper-left sunlit emerald crowns + crisp micro-foliage tufts
        p.color = 0xFF22C55E.toInt()
        for (cl in clusters.drop(2)) {
            buildScallopedLobePath(
                lobePath,
                cl.x - cl.r * 0.18f,
                cl.y - cl.r * 0.22f,
                cl.r * 0.62f,
                cl.lobes - 1,
                cl.phase + 0.4f,
                0.16f,
            )
            c.drawPath(lobePath, p)
        }

        // Sunlit chartreuse canopy crests
        p.color = 0xFF84CC16.toInt()
        for (cl in clusters.takeLast(5)) {
            buildScallopedLobePath(
                lobePath,
                cl.x - cl.r * 0.24f,
                cl.y - cl.r * 0.28f,
                cl.r * 0.39f,
                7,
                cl.phase,
                0.15f,
            )
            c.drawPath(lobePath, p)
        }

        // Razor-sharp sunlit leaf-cluster flecks
        p.color = 0xFFBEF264.toInt()
        val fleckOffsets = listOf(
            Triple(78f, 40f, 8.5f),
            Triple(52f, 58f, 6.5f),
            Triple(110f, 48f, 6.2f),
            Triple(74f, 70f, 7.0f),
            Triple(102f, 72f, 5.5f),
            Triple(44f, 92f, 5.0f),
        )
        for ((fx, fy, fr) in fleckOffsets) {
            c.drawCircle(fx, fy, fr, p)
            c.drawCircle(fx - fr * 0.9f, fy + fr * 0.7f, fr * 0.48f, p)
        }
        p.color = 0xFFECFCCB.toInt()
        c.drawCircle(76f, 38f, 3.6f, p)
        c.drawCircle(50f, 56f, 2.8f, p)
        c.drawCircle(72f, 68f, 2.8f, p)

        return bmp.asImageBitmap()
    }

    private fun bakePineTreeStand(): ImageBitmap {
        val w = 184
        val h = 184
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()

        data class PineTree(val x: Float, val y: Float, val r: Float)
        val pines = listOf(
            PineTree(52f, 114f, 32f),
            PineTree(126f, 116f, 31f),
            PineTree(58f, 66f, 33f),
            PineTree(122f, 68f, 30f),
            PineTree(90f, 90f, 42f),
        )

        // SE Directional cast shadows on forest floor
        p.color = 0x3602140A.toInt()
        for (tree in pines) {
            c.drawOval(
                RectF(
                    tree.x - tree.r * 0.4f + 14f,
                    tree.y - tree.r * 0.3f + 16f,
                    tree.x + tree.r * 1.25f + 14f,
                    tree.y + tree.r * 1.05f + 16f,
                ),
                p,
            )
        }
        p.color = 0x5A03180C.toInt()
        for (tree in pines) {
            c.drawOval(
                RectF(
                    tree.x - tree.r * 0.35f + 10f,
                    tree.y - tree.r * 0.25f + 12f,
                    tree.x + tree.r * 1.05f + 10f,
                    tree.y + tree.r * 0.90f + 12f,
                ),
                p,
            )
        }

        // Mossy boulder under pines
        drawFacetedBoulder(
            c, p, path,
            cx = 36f, cy = 148f, rx = 14f, ry = 10f,
            darkCol = 0xFF334155.toInt(), midCol = 0xFF64748B.toInt(),
            lightCol = 0xFFCBD5E1.toInt(), shadowCol = 0x5503180C.toInt(),
        )

        // Render each conifer from back to front with 4 serrated star-bough tiers + needle lines
        for (tree in pines) {
            // Timber trunk base
            p.style = Paint.Style.FILL
            p.color = 0xFF3E1F0D.toInt()
            c.drawCircle(tree.x, tree.y + tree.r * 0.56f, 6.5f, p)

            for (tier in 0..3) {
                val tr = tree.r * (1.0f - tier * 0.20f)
                val ty = tree.y - tier * (tree.r * 0.15f)
                val points = 11
                path.reset()
                for (i in 0 until points * 2) {
                    val ang = (i * PI / points) - PI / 2.0 + tier * 0.22
                    val rad = if (i % 2 == 0) tr else tr * 0.50f
                    val px = tree.x + cos(ang).toFloat() * rad
                    val py = ty + sin(ang).toFloat() * rad
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()

                // Deep conifer under-shadow
                p.style = Paint.Style.FILL
                p.color = when (tier) {
                    0 -> 0xFF022C22.toInt()
                    1 -> 0xFF052E16.toInt()
                    2 -> 0xFF064E3B.toInt()
                    else -> 0xFF065F46.toInt()
                }
                c.drawPath(path, p)

                // Sunlit NW half shifted slightly NW
                c.save()
                c.translate(-2.4f, -2.4f)
                c.scale(0.84f, 0.84f, tree.x, ty)
                p.color = when (tier) {
                    0 -> 0xFF14532D.toInt()
                    1 -> 0xFF15803D.toInt()
                    2 -> 0xFF16A34A.toInt()
                    else -> 0xFF4ADE80.toInt()
                }
                c.drawPath(path, p)
                c.restore()

                // Fine radiating pine-needle ribs on upper tiers for razor-sharp foliage grain
                if (tier >= 1) {
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = 1.6f
                    p.strokeCap = Paint.Cap.ROUND
                    p.color = if (tier == 3) 0xFFBEF264.toInt() else 0xFF4ADE80.toInt()
                    for (b in 0 until points) {
                        val ang = (b * 2.0 * PI / points) - PI / 2.0 + tier * 0.22
                        val nx = tree.x - 1.5f + cos(ang).toFloat() * (tr * 0.78f)
                        val ny = ty - 1.5f + sin(ang).toFloat() * (tr * 0.78f)
                        c.drawLine(tree.x - 1.5f, ty - 1.5f, nx, ny, p)
                    }
                    p.style = Paint.Style.FILL
                }
            }
            // Crisp sunlit pine crown tip
            p.color = 0xFFECFCCB.toInt()
            c.drawCircle(tree.x - 2f, tree.y - tree.r * 0.45f, 3.8f, p)
        }

        return bmp.asImageBitmap()
    }

    private fun bakeForestAirbaseCompound(): ImageBitmap {
        val w = 224
        val h = 180
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()

        // Graded earth clearing + perimeter gravel apron
        p.color = 0xFF365314.toInt()
        c.drawRoundRect(RectF(10f, 10f, 214f, 170f), 18f, 18f, p)
        p.color = 0xFF3F6212.toInt()
        c.drawRoundRect(RectF(16f, 16f, 206f, 162f), 14f, 14f, p)

        // Concrete tarmac drop shadow & slab base
        p.color = 0x60052E16.toInt()
        c.drawRoundRect(RectF(26f, 26f, 200f, 158f), 8f, 8f, p)
        p.color = 0xFF475569.toInt()
        c.drawRoundRect(RectF(20f, 20f, 194f, 152f), 8f, 8f, p)
        p.color = 0xFF526075.toInt()
        c.drawRoundRect(RectF(24f, 24f, 190f, 148f), 6f, 6f, p)

        // Concrete expansion slab grid & subtle tire skid marks
        p.color = 0xFF334155.toInt()
        p.strokeWidth = 1.8f
        for (gx in 48..172 step 36) {
            c.drawLine(gx.toFloat(), 24f, gx.toFloat(), 148f, p)
        }
        for (gy in 50..130 step 32) {
            c.drawLine(24f, gy.toFloat(), 190f, gy.toFloat(), p)
        }
        // Yellow taxiway guideline
        p.color = 0xFFFACC15.toInt()
        p.strokeWidth = 2.6f
        c.drawLine(112f, 28f, 112f, 144f, p)
        c.drawLine(32f, 118f, 182f, 118f, p)

        // Main Corrugated Steel Hangar + directional SE shadow
        p.style = Paint.Style.FILL
        p.color = 0x700F172A.toInt()
        c.drawRoundRect(RectF(36f, 38f, 118f, 96f), 6f, 6f, p)
        // Dark open hangar bay threshold
        p.color = 0xFF0F172A.toInt()
        c.drawRect(34f, 84f, 104f, 94f, p)
        // Corrugated steel roof gradient
        p.shader = LinearGradient(28f, 28f, 110f, 86f, 0xFFE2E8F0.toInt(), 0xFF475569.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(28f, 28f, 110f, 86f), 6f, 6f, p)
        p.shader = null
        // Corrugation ribs & skylight panels
        p.color = 0xFF64748B.toInt()
        p.strokeWidth = 1.6f
        for (ry in 34..80 step 7) {
            c.drawLine(32f, ry.toFloat(), 106f, ry.toFloat(), p)
        }
        p.color = 0xFF38BDF8.toInt()
        c.drawRect(44f, 40f, 64f, 46f, p)
        c.drawRect(74f, 40f, 94f, 46f, p)
        // Rooftop turbine vents
        for (vx in listOf(42f, 96f)) {
            p.color = 0xFF1E293B.toInt()
            c.drawCircle(vx, 66f, 6.5f, p)
            p.color = 0xFFCBD5E1.toInt()
            c.drawCircle(vx, 66f, 3.8f, p)
        }
        // Yellow/black chevron apron bar
        p.color = 0xFFFACC15.toInt()
        c.drawRect(32f, 88f, 106f, 93f, p)
        p.color = 0xFF0F172A.toInt()
        for (cx in 34..100 step 12) {
            c.drawRect(cx.toFloat(), 88f, (cx + 5).toFloat(), 93f, p)
        }

        // Parked mini fighter jet on tarmac pad (with crisp silhouette shadow)
        val jx = 154f
        val jy = 122f
        p.color = 0x550F172A.toInt()
        c.drawOval(RectF(jx - 10f, jy - 10f, jx + 18f, jy + 18f), p)
        path.reset()
        path.moveTo(jx, jy - 16f)
        path.lineTo(jx + 4f, jy - 4f)
        path.lineTo(jx + 15f, jy + 7f)
        path.lineTo(jx + 4f, jy + 7f)
        path.lineTo(jx + 7f, jy + 14f)
        path.lineTo(jx - 7f, jy + 14f)
        path.lineTo(jx - 4f, jy + 7f)
        path.lineTo(jx - 15f, jy + 7f)
        path.lineTo(jx - 4f, jy - 4f)
        path.close()
        p.color = 0xFFCBD5E1.toInt()
        c.drawPath(path, p)
        p.color = 0xFF0284C7.toInt()
        c.drawOval(RectF(jx - 2.2f, jy - 9f, jx + 2.2f, jy - 1f), p)

        // Twin cylindrical fuel tanks + piping manifold
        p.color = 0xFF94A3B8.toInt()
        c.drawRect(142f, 44f, 174f, 49f, p)
        for (sy in listOf(42f, 76f)) {
            p.color = 0x600F172A.toInt()
            c.drawCircle(164f, sy + 6f, 14f, p)
            p.shader = LinearGradient(144f, sy - 14f, 172f, sy + 14f, 0xFFF8FAFC.toInt(), 0xFF475569.toInt(), Shader.TileMode.CLAMP)
            c.drawCircle(158f, sy, 14f, p)
            p.shader = null
            p.color = 0xFFEF4444.toInt()
            c.drawCircle(158f, sy, 4.5f, p)
        }

        // Helipad circle with 'H' & corner marker beacons
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3.2f
        p.color = 0xFFFDE047.toInt()
        c.drawCircle(72f, 122f, 19f, p)
        p.style = Paint.Style.FILL
        c.drawRect(64f, 112f, 68f, 132f, p)
        c.drawRect(76f, 112f, 80f, 132f, p)
        c.drawRect(64f, 120f, 80f, 124f, p)
        for ((bx, by) in listOf(50f to 102f, 94f to 102f, 50f to 142f, 94f to 142f)) {
            p.color = 0xFF22D3EE.toInt()
            c.drawCircle(bx, by, 2.4f, p)
        }

        // Small ATC Watchtower with cyan glass cab & SE shadow
        p.color = 0x660F172A.toInt()
        c.drawRect(120f, 46f, 138f, 66f, p)
        p.color = 0xFF94A3B8.toInt()
        c.drawRoundRect(RectF(114f, 38f, 132f, 56f), 4f, 4f, p)
        p.color = 0xFF00E5FF.toInt()
        c.drawRoundRect(RectF(117f, 41f, 129f, 53f), 3f, 3f, p)

        return bmp.asImageBitmap()
    }

    private fun bakeForestLagoonPier(): ImageBitmap {
        val w = 208
        val h = 160
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Layered sandy shoreline & damp beach shelf
        p.color = 0xFFB45309.toInt()
        c.drawOval(RectF(18f, 16f, 192f, 144f), p)
        p.color = 0xFFFDE68A.toInt()
        c.drawOval(RectF(24f, 21f, 186f, 139f), p)
        p.color = 0xFFD97706.toInt()
        c.drawOval(RectF(32f, 27f, 178f, 133f), p)

        // Deep emerald-turquoise lagoon pool
        p.shader = RadialGradient(108f, 80f, 74f, 0xFF0E7490.toInt(), 0xFF22D3EE.toInt(), Shader.TileMode.CLAMP)
        c.drawOval(RectF(36f, 30f, 174f, 130f), p)
        p.shader = null

        // Shallow turquoise shelf & shoreline foam glints
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.6f
        p.color = 0xFFA5F3FC.toInt()
        c.drawOval(RectF(40f, 34f, 170f, 126f), p)
        p.strokeWidth = 2.0f
        p.color = 0xFFE0F2FE.toInt()
        c.drawArc(RectF(56f, 46f, 152f, 114f), 195f, 115f, false, p)
        c.drawArc(RectF(70f, 56f, 140f, 102f), 20f, 95f, false, p)
        p.style = Paint.Style.FILL

        // Timber pier with cast shadow over water, planks & pilings
        p.color = 0x55042F2E.toInt()
        c.drawRect(14f, 76f, 96f, 98f, p)
        p.color = 0xFF5C280B.toInt()
        c.drawRect(10f, 68f, 92f, 88f, p)
        p.color = 0xFFB45309.toInt()
        for (px in 14..86 step 9) {
            c.drawRect(px.toFloat(), 70f, (px + 6).toFloat(), 86f, p)
        }
        p.color = 0xFF78350F.toInt()
        for (pilingX in listOf(22f, 52f, 84f)) {
            c.drawCircle(pilingX, 69f, 3.6f, p)
            c.drawCircle(pilingX, 87f, 3.6f, p)
        }

        // Moored wooden skiff beside pier with water shadow
        p.color = 0x50042F2E.toInt()
        c.drawOval(RectF(72f, 94f, 106f, 112f), p)
        p.color = 0xFFF8FAFC.toInt()
        c.drawOval(RectF(68f, 90f, 102f, 106f), p)
        p.color = 0xFFB45309.toInt()
        c.drawOval(RectF(73f, 93f, 95f, 103f), p)

        // Shoreline fern & reed clusters
        for ((fx, fy, fr) in listOf(Triple(28f, 36f, 18f), Triple(172f, 118f, 16f), Triple(164f, 32f, 14f))) {
            p.color = 0xFF064E3B.toInt()
            c.drawCircle(fx + 3f, fy + 3f, fr, p)
            p.color = 0xFF16A34A.toInt()
            c.drawCircle(fx, fy, fr * 0.85f, p)
            p.color = 0xFF4ADE80.toInt()
            c.drawCircle(fx - 3f, fy - 3f, fr * 0.45f, p)
        }

        return bmp.asImageBitmap()
    }

    private fun bakeForestRockMeadow(): ImageBitmap {
        val w = 184
        val h = 156
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()

        // Moss & clover meadow patch
        p.color = 0x8014532D.toInt()
        c.drawOval(RectF(14f, 18f, 170f, 138f), p)
        p.color = 0x9922C55E.toInt()
        c.drawOval(RectF(28f, 28f, 156f, 126f), p)
        p.color = 0x7784CC16.toInt()
        c.drawOval(RectF(42f, 38f, 130f, 104f), p)

        // Fallen mossy log
        p.color = 0x5503180C.toInt()
        c.drawRoundRect(RectF(48f, 108f, 106f, 122f), 6f, 6f, p)
        p.color = 0xFF5C3418.toInt()
        c.drawRoundRect(RectF(44f, 104f, 102f, 118f), 6f, 6f, p)
        p.color = 0xFF4ADE80.toInt()
        c.drawCircle(60f, 108f, 5f, p)
        c.drawCircle(82f, 107f, 4f, p)

        // Faceted granite boulders
        drawFacetedBoulder(
            c, p, path,
            cx = 64f, cy = 68f, rx = 24f, ry = 19f,
            darkCol = 0xFF334155.toInt(), midCol = 0xFF64748B.toInt(),
            lightCol = 0xFFE2E8F0.toInt(), shadowCol = 0x62052E16.toInt(),
        )
        drawFacetedBoulder(
            c, p, path,
            cx = 118f, cy = 84f, rx = 18f, ry = 15f,
            darkCol = 0xFF334155.toInt(), midCol = 0xFF64748B.toInt(),
            lightCol = 0xFFCBD5E1.toInt(), shadowCol = 0x62052E16.toInt(),
        )
        drawFacetedBoulder(
            c, p, path,
            cx = 92f, cy = 54f, rx = 12f, ry = 10f,
            darkCol = 0xFF475569.toInt(), midCol = 0xFF94A3B8.toInt(),
            lightCol = 0xFFF1F5F9.toInt(), shadowCol = 0x55052E16.toInt(),
        )

        // Crisp wildflower tufts
        val yellows = listOf(38f to 96f, 134f to 48f, 142f to 108f, 52f to 40f)
        p.color = 0xFFFDE047.toInt()
        for ((fx, fy) in yellows) {
            c.drawCircle(fx, fy, 4.2f, p)
        }
        p.color = 0xFFF472B6.toInt()
        c.drawCircle(140f, 58f, 3.8f, p)
        c.drawCircle(46f, 102f, 3.6f, p)
        c.drawCircle(122f, 118f, 3.6f, p)

        return bmp.asImageBitmap()
    }

    private fun bakeDesertSandstoneMesa(): ImageBitmap {
        val w = 224
        val h = 184
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()

        // Diagonal SE cliff shadow cast onto desert floor
        p.color = 0x3A431407.toInt()
        c.drawRoundRect(RectF(42f, 40f, 214f, 174f), 32f, 32f, p)
        p.color = 0x6A431407.toInt()
        c.drawRoundRect(RectF(34f, 34f, 200f, 162f), 28f, 28f, p)

        // Base scree terrace
        p.color = 0xFF7C2D12.toInt()
        c.drawRoundRect(RectF(14f, 18f, 182f, 146f), 28f, 28f, p)

        // Mid canyon stratum with vertical cliff ribs
        p.color = 0xFFB45309.toInt()
        c.drawRoundRect(RectF(24f, 24f, 168f, 128f), 22f, 22f, p)
        p.color = 0xFF9A3412.toInt()
        p.strokeWidth = 3f
        for (gx in 42..154 step 18) {
            c.drawLine(gx.toFloat(), 114f, (gx + 7).toFloat(), 138f, p)
        }

        // Upper canyon bench
        p.color = 0xFFD97706.toInt()
        c.drawRoundRect(RectF(32f, 30f, 152f, 112f), 18f, 18f, p)

        // Sun-bleached flat sandstone plateau
        p.shader = LinearGradient(36f, 34f, 142f, 102f, 0xFFFED7AA.toInt(), 0xFFEA580C.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(38f, 36f, 142f, 102f), 14f, 14f, p)
        p.shader = null

        // Sharp canyon rim highlight & erosion fissure cracks
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3.2f
        p.color = 0xFFFEF08A.toInt()
        c.drawArc(RectF(40f, 38f, 140f, 100f), 175f, 115f, false, p)
        p.strokeWidth = 2.4f
        p.strokeCap = Paint.Cap.ROUND
        p.color = 0xFF7C2D12.toInt()
        c.drawLine(60f, 44f, 84f, 72f, p)
        c.drawLine(84f, 72f, 76f, 92f, p)
        c.drawLine(120f, 50f, 104f, 82f, p)
        p.style = Paint.Style.FILL

        // Flanking faceted desert boulders
        drawFacetedBoulder(
            c, p, path,
            cx = 28f, cy = 136f, rx = 12f, ry = 9f,
            darkCol = 0xFF7C2D12.toInt(), midCol = 0xFFC2410C.toInt(),
            lightCol = 0xFFFDBA74.toInt(), shadowCol = 0x55431407.toInt(),
        )
        drawFacetedBoulder(
            c, p, path,
            cx = 172f, cy = 42f, rx = 11f, ry = 8f,
            darkCol = 0xFF7C2D12.toInt(), midCol = 0xFFC2410C.toInt(),
            lightCol = 0xFFFDBA74.toInt(), shadowCol = 0x55431407.toInt(),
        )

        return bmp.asImageBitmap()
    }

    private fun bakeDesertOasisPalms(): ImageBitmap {
        val w = 220
        val h = 172
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()

        // Golden sand shore -> damp silt -> mossy reed ring
        p.color = 0xFFFEF08A.toInt()
        c.drawOval(RectF(20f, 22f, 198f, 150f), p)
        p.color = 0xFFD97706.toInt()
        c.drawOval(RectF(30f, 28f, 188f, 144f), p)
        p.color = 0xFF4D7C0F.toInt()
        c.drawOval(RectF(36f, 34f, 182f, 138f), p)

        // Crystal turquoise-cobalt oasis spring
        p.shader = RadialGradient(108f, 86f, 68f, 0xFF0369A1.toInt(), 0xFF22D3EE.toInt(), Shader.TileMode.CLAMP)
        c.drawOval(RectF(44f, 40f, 174f, 132f), p)
        p.shader = null

        // Shimmering water rim & caustic arcs
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.4f
        p.color = 0xFFA5F3FC.toInt()
        c.drawOval(RectF(46f, 42f, 172f, 130f), p)
        p.strokeWidth = 2.0f
        p.color = 0xFFE0F2FE.toInt()
        c.drawArc(RectF(62f, 52f, 154f, 118f), 190f, 118f, false, p)
        c.drawArc(RectF(74f, 64f, 144f, 108f), 15f, 88f, false, p)
        p.style = Paint.Style.FILL

        // Sandstone ledge beside pool
        drawFacetedBoulder(
            c, p, path,
            cx = 166f, cy = 78f, rx = 13f, ry = 10f,
            darkCol = 0xFF78350F.toInt(), midCol = 0xFFD97706.toInt(),
            lightCol = 0xFFFEF08A.toInt(), shadowCol = 0x440369A1.toInt(),
        )

        // 4 detailed Date Palms with curved ringed trunks & feathered Bezier fronds
        data class PalmTree(val x: Float, val y: Float, val r: Float, val trunkDx: Float)
        val palms = listOf(
            PalmTree(44f, 52f, 32f, -8f),
            PalmTree(166f, 54f, 28f, 6f),
            PalmTree(152f, 118f, 30f, 7f),
            PalmTree(54f, 124f, 26f, -6f),
        )
        for (palm in palms) {
            // SE ground shadow cast across sand
            p.color = 0x4C451A03.toInt()
            c.drawCircle(palm.x + 14f, palm.y + 16f, palm.r * 0.85f, p)

            // Curved segmented trunk
            p.style = Paint.Style.STROKE
            p.strokeCap = Paint.Cap.ROUND
            p.strokeWidth = 6.5f
            p.color = 0xFF78350F.toInt()
            c.drawLine(palm.x + palm.trunkDx, palm.y + 18f, palm.x, palm.y, p)
            p.strokeWidth = 3.2f
            p.color = 0xFFB45309.toInt()
            c.drawLine(palm.x + palm.trunkDx - 1f, palm.y + 17f, palm.x - 1f, palm.y, p)
            p.style = Paint.Style.FILL

            // 8 radiating pointed feather-shaped palm fronds
            val frondCount = 8
            for (fIdx in 0 until frondCount) {
                val ang = fIdx * (2f * PI.toFloat() / frondCount) + 0.25f
                val cosA = cos(ang)
                val sinA = sin(ang)
                val perpX = -sinA
                val perpY = cosA
                val tipX = palm.x + cosA * palm.r
                val tipY = palm.y + sinA * palm.r
                val midX = palm.x + cosA * (palm.r * 0.52f)
                val midY = palm.y + sinA * (palm.r * 0.52f)

                path.reset()
                path.moveTo(palm.x, palm.y)
                path.lineTo(midX + perpX * (palm.r * 0.20f), midY + perpY * (palm.r * 0.20f))
                path.lineTo(tipX, tipY)
                path.lineTo(midX - perpX * (palm.r * 0.20f), midY - perpY * (palm.r * 0.20f))
                path.close()

                p.color = if (fIdx % 2 == 0) 0xFF065F46.toInt() else 0xFF15803D.toInt()
                c.drawPath(path, p)

                // Sunlit center frond spine
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.2f
                p.color = 0xFF4ADE80.toInt()
                c.drawLine(palm.x, palm.y, tipX * 0.90f + palm.x * 0.10f, tipY * 0.90f + palm.y * 0.10f, p)
                p.style = Paint.Style.FILL
            }
            // Golden date cluster at crown center
            p.color = 0xFFFACC15.toInt()
            c.drawCircle(palm.x, palm.y, 4.2f, p)
        }

        return bmp.asImageBitmap()
    }

    private fun bakeDesertRefineryOutpost(): ImageBitmap {
        val w = 204
        val h = 180
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Berm pad + cast shadow
        p.color = 0x58431407.toInt()
        c.drawRoundRect(RectF(26f, 26f, 186f, 166f), 12f, 12f, p)
        p.color = 0xFF44403C.toInt()
        c.drawRoundRect(RectF(18f, 18f, 176f, 156f), 10f, 10f, p)
        p.color = 0xFF57534E.toInt()
        c.drawRoundRect(RectF(24f, 24f, 170f, 150f), 8f, 8f, p)

        // Slab seams
        p.color = 0xFF44403C.toInt()
        p.strokeWidth = 1.6f
        c.drawLine(24f, 86f, 170f, 86f, p)
        c.drawLine(96f, 24f, 96f, 150f, p)

        // Elevated steel pipeline manifold
        p.color = 0xFF94A3B8.toInt()
        c.drawRect(50f, 50f, 144f, 60f, p)
        p.color = 0xFFFACC15.toInt()
        c.drawRect(88f, 48f, 106f, 62f, p)

        // Dual heavy storage tanks with radial roof trusses
        for (tx in listOf(56f, 134f)) {
            p.color = 0x660F172A.toInt()
            c.drawCircle(tx + 7f, 62f, 24f, p)
            p.shader = LinearGradient(tx - 22f, 34f, tx + 22f, 78f, 0xFFF8FAFC.toInt(), 0xFF475569.toInt(), Shader.TileMode.CLAMP)
            c.drawCircle(tx, 56f, 24f, p)
            p.shader = null
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.4f
            p.color = 0xFF64748B.toInt()
            c.drawLine(tx - 22f, 56f, tx + 22f, 56f, p)
            c.drawLine(tx, 34f, tx, 78f, p)
            p.style = Paint.Style.FILL
            p.color = 0xFFEA580C.toInt()
            c.drawCircle(tx, 56f, 7.5f, p)
        }

        // Helipad deck
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3.8f
        p.color = 0xFFFACC15.toInt()
        c.drawCircle(96f, 118f, 23f, p)
        p.style = Paint.Style.FILL
        c.drawRect(86f, 106f, 91f, 130f, p)
        c.drawRect(101f, 106f, 106f, 130f, p)
        c.drawRect(86f, 116f, 106f, 120f, p)

        return bmp.asImageBitmap()
    }

    private fun bakeDesertDuneBoulders(): ImageBitmap {
        val w = 184
        val h = 148
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()

        // Crescent barchan sand dune: shaded terracotta slip face + bright golden crest
        path.reset()
        path.moveTo(16f, 94f)
        path.quadTo(88f, 22f, 166f, 84f)
        path.quadTo(116f, 136f, 24f, 114f)
        path.close()
        p.color = 0x8C9A3412.toInt()
        c.drawPath(path, p)

        path.reset()
        path.moveTo(16f, 94f)
        path.quadTo(88f, 22f, 166f, 84f)
        path.quadTo(92f, 70f, 16f, 94f)
        path.close()
        p.color = 0xB8FEF08A.toInt()
        c.drawPath(path, p)

        // Wind-ripple micro-lines
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.6f
        p.color = 0x66FDE047.toInt()
        c.drawArc(RectF(28f, 44f, 138f, 94f), 190f, 135f, false, p)
        c.drawArc(RectF(42f, 54f, 132f, 96f), 195f, 120f, false, p)
        p.style = Paint.Style.FILL

        // Faceted desert rocks & hardy scrub
        drawFacetedBoulder(
            c, p, path,
            cx = 76f, cy = 82f, rx = 18f, ry = 14f,
            darkCol = 0xFF7C2D12.toInt(), midCol = 0xFFEA580C.toInt(),
            lightCol = 0xFFFED7AA.toInt(), shadowCol = 0x55431407.toInt(),
        )
        p.color = 0x44451A03.toInt()
        c.drawCircle(124f, 94f, 11f, p)
        p.color = 0xFF3F6212.toInt()
        c.drawCircle(118f, 88f, 10f, p)
        p.color = 0xFF84CC16.toInt()
        c.drawCircle(116f, 86f, 6f, p)

        return bmp.asImageBitmap()
    }

    private fun bakeDesertRadarBunker(): ImageBitmap {
        val w = 196
        val h = 168
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()

        // SE drop shadow
        p.color = 0x62431407.toInt()
        c.drawRoundRect(RectF(32f, 34f, 174f, 146f), 14f, 14f, p)

        // Sandbag & concrete apron
        p.color = 0xFF9A3412.toInt()
        c.drawRoundRect(RectF(22f, 24f, 162f, 136f), 14f, 14f, p)
        p.color = 0xFF57534E.toInt()
        c.drawRoundRect(RectF(30f, 32f, 154f, 128f), 10f, 10f, p)

        // Angled reinforced concrete casemate roof
        p.shader = LinearGradient(40f, 40f, 140f, 118f, 0xFFD6D3D1.toInt(), 0xFF57534E.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(42f, 44f, 142f, 116f), 8f, 8f, p)
        p.shader = null

        // Camouflage netting patch over SW corner
        path.reset()
        path.moveTo(38f, 76f)
        path.lineTo(86f, 82f)
        path.lineTo(78f, 122f)
        path.lineTo(36f, 116f)
        path.close()
        p.color = 0xAA65A30D.toInt()
        c.drawPath(path, p)

        // Radar dish pedestal & parabolic reflector
        p.color = 0xFF1E293B.toInt()
        c.drawCircle(104f, 78f, 18f, p)
        p.color = 0xFFE2E8F0.toInt()
        c.drawArc(RectF(88f, 62f, 120f, 94f), 205f, 145f, true, p)
        p.color = 0xFF00E5FF.toInt()
        c.drawCircle(104f, 78f, 4.5f, p)

        return bmp.asImageBitmap()
    }

    private fun bakeCitadelReactorDeck(): ImageBitmap {
        val w = 216
        val h = 176
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // SE drop shadow & beveled steel hull
        p.color = 0x80020617.toInt()
        c.drawRoundRect(RectF(28f, 28f, 198f, 160f), 14f, 14f, p)
        p.shader = LinearGradient(18f, 18f, 186f, 148f, 0xFF334155.toInt(), 0xFF0F172A.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(18f, 18f, 188f, 148f), 12f, 12f, p)
        p.shader = null

        // Sharp cyan/cobalt armor trim
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3.2f
        p.color = 0xFF38BDF8.toInt()
        c.drawRoundRect(RectF(20f, 20f, 186f, 146f), 10f, 10f, p)
        p.style = Paint.Style.FILL

        // Corner armored bolts
        p.color = 0xFFCBD5E1.toInt()
        for ((rx, ry) in listOf(32f to 32f, 174f to 32f, 32f to 134f, 174f to 134f)) {
            c.drawCircle(rx, ry, 4.2f, p)
        }

        // Cooling louver vents with recessed shadows
        p.color = 0xFF020617.toInt()
        for (vy in 42..118 step 12) {
            c.drawRect(34f, vy.toFloat(), 64f, (vy + 6).toFloat(), p)
            c.drawRect(142f, vy.toFloat(), 172f, (vy + 6).toFloat(), p)
        }

        // Glowing plasma conduits
        p.color = 0xFF38BDF8.toInt()
        c.drawRect(64f, 80f, 142f, 86f, p)
        c.drawRect(100f, 28f, 106f, 138f, p)

        // Multi-ring fusion reactor core
        p.color = 0xFF1E1B4B.toInt()
        c.drawCircle(103f, 83f, 32f, p)
        p.color = 0xFF6D28D9.toInt()
        c.drawCircle(103f, 83f, 25f, p)
        p.color = 0xFFE040FB.toInt()
        c.drawCircle(103f, 83f, 17f, p)
        p.color = 0xFF00E5FF.toInt()
        c.drawCircle(103f, 83f, 10f, p)
        p.color = 0xFFFFFFFF.toInt()
        c.drawCircle(101f, 81f, 4.5f, p)

        return bmp.asImageBitmap()
    }

    private fun bakeCitadelObsidianCrater(): ImageBitmap {
        val w = 192
        val h = 192
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()

        // SE basalt shadow
        p.color = 0x7A020617.toInt()
        c.drawCircle(104f, 104f, 64f, p)

        // Jagged obsidian volcanic rim
        path.reset()
        val points = 12
        for (i in 0 until points) {
            val ang = i * (2f * PI.toFloat() / points)
            val rad = if (i % 2 == 0) 64f else 52f
            val px = 94f + cos(ang) * rad
            val py = 94f + sin(ang) * rad
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        p.color = 0xFF1E1B4B.toInt()
        c.drawPath(path, p)

        p.color = 0xFF334155.toInt()
        c.drawCircle(90f, 90f, 44f, p)

        // Molten caldera pool
        p.shader = RadialGradient(94f, 94f, 34f, 0xFFFEF08A.toInt(), 0xFFDC2626.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(94f, 94f, 32f, p)
        p.shader = null

        // Floating cooled basalt crust island inside lava
        p.color = 0xFF1E293B.toInt()
        c.drawOval(RectF(82f, 86f, 104f, 102f), p)

        // Radiant magma fissures snaking outward
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 4.6f
        p.color = 0xFFF97316.toInt()
        c.drawLine(94f, 94f, 44f, 70f, p)
        c.drawLine(94f, 94f, 138f, 56f, p)
        c.drawLine(94f, 94f, 128f, 134f, p)
        c.drawLine(94f, 94f, 48f, 122f, p)
        p.strokeWidth = 2.0f
        p.color = 0xFFFEF08A.toInt()
        c.drawLine(94f, 94f, 52f, 74f, p)
        c.drawLine(94f, 94f, 130f, 62f, p)
        p.style = Paint.Style.FILL

        return bmp.asImageBitmap()
    }

    private fun bakeCitadelArmoredSilo(): ImageBitmap {
        val w = 192
        val h = 164
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Drop shadow & heavy armored deck plate
        p.color = 0x7A020617.toInt()
        c.drawRoundRect(RectF(22f, 26f, 178f, 146f), 12f, 12f, p)
        p.color = 0xFF0F172A.toInt()
        c.drawRoundRect(RectF(14f, 18f, 170f, 138f), 10f, 10f, p)
        p.color = 0xFF1E293B.toInt()
        c.drawRoundRect(RectF(22f, 26f, 162f, 130f), 8f, 8f, p)

        // Twin recessed containment silos + hydraulic rim
        for (dx in listOf(62f, 122f)) {
            p.color = 0xFF020617.toInt()
            c.drawCircle(dx, 74f, 25f, p)
            p.shader = LinearGradient(dx - 22f, 50f, dx + 22f, 98f, 0xFFE2E8F0.toInt(), 0xFF334155.toInt(), Shader.TileMode.CLAMP)
            c.drawCircle(dx, 74f, 22f, p)
            p.shader = null
            p.color = 0xFFFF1744.toInt()
            c.drawCircle(dx, 74f, 8f, p)
            p.color = 0xFFFFEA00.toInt()
            c.drawCircle(dx - 2f, 72f, 3f, p)
        }

        // Diagonal yellow-black hazard strip
        p.color = 0xFFFACC15.toInt()
        c.drawRect(34f, 110f, 150f, 120f, p)
        p.color = 0xFF0F172A.toInt()
        for (hx in 40..140 step 18) {
            c.drawRect(hx.toFloat(), 110f, (hx + 8).toFloat(), 120f, p)
        }

        return bmp.asImageBitmap()
    }

    private fun bakeCitadelShieldTower(): ImageBitmap {
        val w = 196
        val h = 172
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()

        // SE cast shadow
        p.color = 0x7A020617.toInt()
        c.drawCircle(106f, 94f, 54f, p)

        // Octagonal armored plinth
        path.reset()
        for (i in 0 until 8) {
            val ang = i * (2f * PI.toFloat() / 8f) + PI.toFloat() / 8f
            val px = 94f + cos(ang) * 54f
            val py = 84f + sin(ang) * 50f
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        p.color = 0xFF1E293B.toInt()
        c.drawPath(path, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.8f
        p.color = 0xFFE040FB.toInt()
        c.drawPath(path, p)
        p.style = Paint.Style.FILL

        // Stabilizer fins
        p.color = 0xFF475569.toInt()
        c.drawRect(88f, 34f, 100f, 134f, p)
        c.drawRect(44f, 78f, 144f, 90f, p)

        // Central shield emitter rings
        p.color = 0xFF311042.toInt()
        c.drawCircle(94f, 84f, 26f, p)
        p.color = 0xFFE040FB.toInt()
        c.drawCircle(94f, 84f, 16f, p)
        p.color = 0xFF00E5FF.toInt()
        c.drawCircle(94f, 84f, 8.5f, p)
        p.color = 0xFFFFFFFF.toInt()
        c.drawCircle(92f, 82f, 3.8f, p)

        return bmp.asImageBitmap()
    }

    private fun bakeLunarImpactCrater(): ImageBitmap {
        val w = 224
        val h = 224
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()
        val cx = 112f
        val cy = 112f

        // 1. Radial lunar ejecta blanket & regolith dust rays
        p.shader = RadialGradient(
            cx, cy, 108f,
            intArrayOf(0x68CBD5E1, 0x3694A3B8, 0x00475569),
            floatArrayOf(0.45f, 0.78f, 1.0f),
            Shader.TileMode.CLAMP,
        )
        c.drawCircle(cx, cy, 108f, p)
        p.shader = null

        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        for (a in 0 until 12) {
            val ang = a * (2f * PI.toFloat() / 12f) + 0.18f
            val rIn = 64f
            val rOut = 92f + (a % 3) * 7f
            p.strokeWidth = 3.6f - (a % 2) * 1.2f
            p.color = if (a % 2 == 0) 0x48E2E8F0 else 0x3494A3B8
            c.drawLine(cx + cos(ang) * rIn, cy + sin(ang) * rIn, cx + cos(ang) * rOut, cy + sin(ang) * rOut, p)
        }
        p.style = Paint.Style.FILL

        // 2. SE outer rampart cast shadow
        p.color = 0x7A020617
        c.drawCircle(cx + 8f, cy + 9f, 76f, p)

        // 3. Elevated sunlit NW / shaded SE terraced crater rim
        p.shader = LinearGradient(
            cx - 72f, cy - 72f, cx + 72f, cy + 72f,
            intArrayOf(0xFFE2E8F0.toInt(), 0xFF94A3B8.toInt(), 0xFF475569.toInt(), 0xFF1E293B.toInt()),
            floatArrayOf(0f, 0.35f, 0.72f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawCircle(cx, cy, 74f, p)
        p.shader = null

        // 4. Inner crater bowl with deep NW umbra wall & sunlit SE inner slope
        p.shader = LinearGradient(
            cx - 56f, cy - 56f, cx + 56f, cy + 56f,
            intArrayOf(0xFF090D16.toInt(), 0xFF1E293B.toInt(), 0xFF475569.toInt(), 0xFF94A3B8.toInt()),
            floatArrayOf(0f, 0.42f, 0.76f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawCircle(cx, cy, 58f, p)
        p.shader = null

        // 5. Terraced concentric rock shelf inside crater wall
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.6f
        p.color = 0x55CBD5E1
        c.drawArc(RectF(cx - 50f, cy - 50f, cx + 50f, cy + 50f), 15f, 110f, false, p)
        p.color = 0x88020617.toInt()
        c.drawArc(RectF(cx - 52f, cy - 52f, cx + 52f, cy + 52f), 190f, 125f, false, p)
        p.style = Paint.Style.FILL

        // 6. Central rebound peak with NW highlight & SE shadow
        drawFacetedBoulder(
            c, p, path,
            cx = cx, cy = cy, rx = 14f, ry = 12f,
            darkCol = 0xFF1E293B.toInt(), midCol = 0xFF64748B.toInt(),
            lightCol = 0xFFF1F5F9.toInt(), shadowCol = 0x88020617.toInt(),
        )

        // 7. Secondary micro-craters on the rim & flank
        for ((mx, my, mr) in listOf(Triple(66f, 64f, 9f), Triple(162f, 148f, 11f), Triple(148f, 58f, 7f))) {
            p.color = 0xFF64748B.toInt()
            c.drawCircle(mx, my, mr, p)
            p.color = 0xFF0F172A.toInt()
            c.drawCircle(mx + 1.2f, my + 1.2f, mr * 0.68f, p)
        }

        return bmp.asImageBitmap()
    }

    private fun bakeLunarRegolithBasin(): ImageBitmap {
        val w = 248
        val h = 192
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()

        // 1. Soft basalt mare floor & subtle cast rim shadow
        p.color = 0x62020617
        c.drawOval(RectF(18f, 24f, 238f, 178f), p)

        p.shader = LinearGradient(
            14f, 14f, 232f, 174f,
            intArrayOf(0xFF475569.toInt(), 0xFF334155.toInt(), 0xFF1E293B.toInt()),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawRoundRect(RectF(14f, 16f, 230f, 170f), 36f, 36f, p)
        p.shader = null

        // 2. Dark sunken regolith mare pool
        p.shader = LinearGradient(
            26f, 28f, 218f, 158f,
            intArrayOf(0xFF0B1120.toInt(), 0xFF1E293B.toInt(), 0xFF334155.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        c.drawRoundRect(RectF(26f, 28f, 218f, 158f), 28f, 28f, p)
        p.shader = null

        // 3. Nested basalt impact depressions
        for ((ox, oy, rx, ry) in listOf(
            listOf(76f, 66f, 32f, 24f),
            listOf(166f, 118f, 40f, 28f),
            listOf(154f, 58f, 20f, 16f),
        )) {
            p.color = 0xFF64748B.toInt()
            c.drawOval(RectF(ox - rx, oy - ry, ox + rx, oy + ry), p)
            p.color = 0xFF090D16.toInt()
            c.drawOval(RectF(ox - rx * 0.80f + 1.5f, oy - ry * 0.80f + 1.5f, ox + rx * 0.82f, oy + ry * 0.82f), p)
            p.color = 0xFF334155.toInt()
            c.drawOval(RectF(ox - rx * 0.45f + 3f, oy - ry * 0.45f + 3f, ox + rx * 0.55f, oy + ry * 0.55f), p)
        }

        // 4. Tectonic lunar rille fault canyon + bright sunlit rim glint
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        path.moveTo(38f, 134f)
        path.cubicTo(84f, 102f, 136f, 148f, 210f, 48f)
        p.strokeWidth = 4.2f
        p.color = 0xFF020617.toInt()
        c.drawPath(path, p)
        p.strokeWidth = 1.6f
        p.color = 0x66CBD5E1
        c.drawPath(path, p)

        // 5. NW crisp illuminated basin rim
        p.strokeWidth = 2.4f
        p.color = 0x99CBD5E1.toInt()
        c.drawArc(RectF(15f, 17f, 229f, 169f), 175f, 105f, false, p)
        p.style = Paint.Style.FILL

        // 6. Angular lunar meteorite rocks
        drawFacetedBoulder(
            c, p, path,
            cx = 104f, cy = 106f, rx = 13f, ry = 10f,
            darkCol = 0xFF0F172A.toInt(), midCol = 0xFF475569.toInt(),
            lightCol = 0xFFE2E8F0.toInt(), shadowCol = 0x7A020617.toInt(),
        )

        return bmp.asImageBitmap()
    }
}
