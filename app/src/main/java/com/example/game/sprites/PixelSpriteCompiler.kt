package com.example.game.sprites

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

class CompiledSprite(
    val normal: ImageBitmap,
    val flash: ImageBitmap,
    val widthPx: Int,
    val heightPx: Int,
    hdNormalProvider: () -> ImageBitmap,
    hdFlashProvider: () -> ImageBitmap,
) {
    val hdNormal: ImageBitmap by lazy(LazyThreadSafetyMode.PUBLICATION, hdNormalProvider)
    val hdFlash: ImageBitmap by lazy(LazyThreadSafetyMode.PUBLICATION, hdFlashProvider)
}

object PixelSpriteCompiler {

    fun compile(
        rows: List<String>,
        palette: Map<Char, Int>,
        mirrorHorizontal: Boolean = false,
        generateFlash: Boolean = true,
    ): CompiledSprite {
        val height = rows.size
        val width = rows.maxOfOrNull { it.length } ?: 1
        val pixels = IntArray(width * height)
        val flashPixels = if (generateFlash) IntArray(width * height) else null

        for (y in 0 until height) {
            val row = rows[y]
            for (x in 0 until width) {
                val srcX = if (mirrorHorizontal) (width - 1 - x) else x
                val ch = if (srcX < row.length) row[srcX] else '.'
                val argb = palette[ch] ?: 0x00000000
                val idx = y * width + x
                pixels[idx] = argb
                if (flashPixels != null) {
                    val alpha = (argb ushr 24) and 0xFF
                    flashPixels[idx] = if (alpha > 16) 0xFFFFFFFF.toInt() else 0x00000000
                }
            }
        }

        val normalBmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        normalBmp.setPixels(pixels, 0, width, 0, 0, width, height)
        val normalImg = normalBmp.asImageBitmap()

        val flashImg = if (flashPixels != null) {
            val flashBmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            flashBmp.setPixels(flashPixels, 0, width, 0, 0, width, height)
            flashBmp.asImageBitmap()
        } else {
            normalImg
        }

        val passes = if (width <= 48 && height <= 48) 2 else 1

        return CompiledSprite(
            normal = normalImg,
            flash = flashImg,
            widthPx = width,
            heightPx = height,
            hdNormalProvider = {
                bakeSwitchHdBitmap(pixels, width, height, passes = passes, isFlash = false)
            },
            hdFlashProvider = {
                if (flashPixels != null) {
                    bakeSwitchHdBitmap(flashPixels, width, height, passes = passes, isFlash = true)
                } else {
                    bakeSwitchHdBitmap(pixels, width, height, passes = passes, isFlash = false)
                }
            },
        )
    }

    /**
     * Compiles symmetric sprites by supplying only the left half of each row (which gets mirrored).
     */
    fun compileSymmetric(
        leftHalfRows: List<String>,
        palette: Map<Char, Int>,
        centerColumn: Char? = null,
        generateFlash: Boolean = true,
    ): CompiledSprite {
        val fullRows = leftHalfRows.map { half ->
            val reversed = half.reversed()
            if (centerColumn != null) "$half$centerColumn$reversed" else "$half$reversed"
        }
        return compile(fullRows, palette, mirrorHorizontal = false, generateFlash = generateFlash)
    }

    /**
     * Upsamples sprite silhouettes via multi-pass EPX/Scale2x edge reconstruction and applies a
     * realistic 2.5D aerospace PBR-inspired lighting pass: bilateral painted-metal gradient smoothing,
     * heightfield surface normals, Blinn-Phong metallic speculars, slim feathered panel/rim edges,
     * brushed-metal micro-grain, Fresnel canopy glass reflections, and nozzle glow spill.
     */
    private fun bakeSwitchHdBitmap(
        srcPixels: IntArray,
        srcW: Int,
        srcH: Int,
        passes: Int,
        isFlash: Boolean,
    ): ImageBitmap {
        var cur = srcPixels
        var curW = srcW
        var curH = srcH
        repeat(passes) {
            cur = scale2xEpx(cur, curW, curH)
            curW *= 2
            curH *= 2
        }

        val out = IntArray(cur.size)
        if (isFlash) {
            softenSilhouetteAlpha(cur, out, curW, curH)
        } else {
            val smoothed = smoothPaintedMetal(cur, curW, curH)
            val heightMap = buildHeightField(smoothed, curW, curH)
            applyRealisticAerospaceShader(smoothed, heightMap, out, curW, curH)
        }

        val bmp = Bitmap.createBitmap(curW, curH, Bitmap.Config.ARGB_8888)
        bmp.setPixels(out, 0, curW, 0, 0, curW, curH)
        return bmp.asImageBitmap()
    }

    private fun scale2xEpx(src: IntArray, w: Int, h: Int): IntArray {
        val dstW = w * 2
        val dst = IntArray(dstW * h * 2)
        for (y in 0 until h) {
            val yUp = if (y > 0) y - 1 else y
            val yDn = if (y < h - 1) y + 1 else y
            val rowOff = y * w
            val upOff = yUp * w
            val dnOff = yDn * w
            val dstTopOff = (y * 2) * dstW
            val dstBotOff = dstTopOff + dstW

            for (x in 0 until w) {
                val xLt = if (x > 0) x - 1 else x
                val xRt = if (x < w - 1) x + 1 else x

                val p = src[rowOff + x]
                val a = src[upOff + x]
                val b = src[rowOff + xRt]
                val c = src[rowOff + xLt]
                val d = src[dnOff + x]

                val p1: Int
                val p2: Int
                val p3: Int
                val p4: Int

                if (!colorsSimilar(a, d) && !colorsSimilar(c, b)) {
                    p1 = if (colorsSimilar(c, a)) a else p
                    p2 = if (colorsSimilar(a, b)) b else p
                    p3 = if (colorsSimilar(d, c)) c else p
                    p4 = if (colorsSimilar(b, d)) d else p
                } else {
                    p1 = p
                    p2 = p
                    p3 = p
                    p4 = p
                }

                val dx = x * 2
                dst[dstTopOff + dx] = p1
                dst[dstTopOff + dx + 1] = p2
                dst[dstBotOff + dx] = p3
                dst[dstBotOff + dx + 1] = p4
            }
        }
        return dst
    }

    private fun colorsSimilar(c1: Int, c2: Int): Boolean {
        if (c1 == c2) return true
        val a1 = (c1 ushr 24) and 0xFF
        val a2 = (c2 ushr 24) and 0xFF
        if (a1 < 20 && a2 < 20) return true
        if ((a1 < 20) != (a2 < 20)) return false
        val dr = abs(((c1 ushr 16) and 0xFF) - ((c2 ushr 16) and 0xFF))
        val dg = abs(((c1 ushr 8) and 0xFF) - ((c2 ushr 8) and 0xFF))
        val db = abs((c1 and 0xFF) - (c2 and 0xFF))
        return dr + dg + db < 28
    }

    /**
     * Edge-preserving bilateral tone filter that turns flat quantized pixel bands into smooth
     * painted aerospace gradients while keeping dark panel seams, markings, and edges crisp.
     */
    private fun smoothPaintedMetal(src: IntArray, w: Int, h: Int): IntArray {
        val dst = IntArray(src.size)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val c = src[idx]
                val a = (c ushr 24) and 0xFF
                if (a < 20) {
                    dst[idx] = c
                    continue
                }
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val lum = r * 0.299f + g * 0.587f + b * 0.114f
                if (lum < 26f) {
                    dst[idx] = c
                    continue
                }

                var rAcc = r * 2.0f
                var gAcc = g * 2.0f
                var bAcc = b * 2.0f
                var wAcc = 2.0f

                for (oy in -1..1) {
                    val sy = y + oy
                    if (sy !in 0 until h) continue
                    for (ox in -1..1) {
                        if (ox == 0 && oy == 0) continue
                        val sx = x + ox
                        if (sx !in 0 until w) continue
                        val nc = src[sy * w + sx]
                        val na = (nc ushr 24) and 0xFF
                        if (na < 180) continue
                        val nr = (nc ushr 16) and 0xFF
                        val ng = (nc ushr 8) and 0xFF
                        val nb = nc and 0xFF
                        val nLum = nr * 0.299f + ng * 0.587f + nb * 0.114f
                        if (nLum < 26f) continue
                        val dist = abs(nr - r) + abs(ng - g) + abs(nb - b)
                        if (dist < 82) {
                            val weight = (1f - dist / 96f) * (if (ox == 0 || oy == 0) 0.9f else 0.55f)
                            rAcc += nr * weight
                            gAcc += ng * weight
                            bAcc += nb * weight
                            wAcc += weight
                        }
                    }
                }
                val rr = (rAcc / wAcc).roundToInt().coerceIn(0, 255)
                val gg = (gAcc / wAcc).roundToInt().coerceIn(0, 255)
                val bb = (bAcc / wAcc).roundToInt().coerceIn(0, 255)
                dst[idx] = (a shl 24) or (rr shl 16) or (gg shl 8) or bb
            }
        }
        return dst
    }

    /**
     * Estimates a smooth 2.5D hull thickness & crown heightmap across the silhouette for true
     * surface normal derivation without any external bump texture assets.
     */
    private fun buildHeightField(src: IntArray, w: Int, h: Int): FloatArray {
        val field = FloatArray(src.size)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val c = src[idx]
                val a = (c ushr 24) and 0xFF
                if (a < 20) {
                    field[idx] = 0f
                    continue
                }
                var occ = 0f
                var count = 0f
                for (oy in -2..2) {
                    val sy = y + oy
                    for (ox in -2..2) {
                        val sx = x + ox
                        count += 1f
                        if (sx in 0 until w && sy in 0 until h) {
                            val nc = src[sy * w + sx]
                            val na = (nc ushr 24) and 0xFF
                            if (na > 180) {
                                val nr = (nc ushr 16) and 0xFF
                                val ng = (nc ushr 8) and 0xFF
                                val nb = nc and 0xFF
                                val nLum = (nr * 0.299f + ng * 0.587f + nb * 0.114f) / 255f
                                occ += if (nLum < 0.10f) 0.35f else (0.72f + nLum * 0.28f)
                            }
                        }
                    }
                }
                field[idx] = (occ / count).coerceIn(0f, 1f)
            }
        }
        return field
    }

    private fun applyRealisticAerospaceShader(
        src: IntArray,
        heightMap: FloatArray,
        dst: IntArray,
        w: Int,
        h: Int,
    ) {
        val invW = 1f / w.coerceAtLeast(1)
        val invH = 1f / h.coerceAtLeast(1)
        // Normalized NW sun direction (-0.48, -0.62, 0.62) & Blinn half-vector toward camera (0, 0, 1)
        val lx = -0.48f
        val ly = -0.62f
        val lz = 0.62f
        val hx = -0.26f
        val hy = -0.34f
        val hz = 0.90f

        for (y in 0 until h) {
            val nyCoord = (y * invH - 0.5f) * 2f
            for (x in 0 until w) {
                val idx = y * w + x
                val c = src[idx]
                val a = (c ushr 24) and 0xFF

                if (a < 16) {
                    // Multi-sample exterior sub-pixel anti-aliasing rim
                    var rSum = 0
                    var gSum = 0
                    var bSum = 0
                    var hits = 0
                    for (oy in -1..1) {
                        val sy = y + oy
                        if (sy !in 0 until h) continue
                        for (ox in -1..1) {
                            if (ox == 0 && oy == 0) continue
                            val sx = x + ox
                            if (sx !in 0 until w) continue
                            val nc = src[sy * w + sx]
                            val na = (nc ushr 24) and 0xFF
                            if (na > 190) {
                                rSum += (nc ushr 16) and 0xFF
                                gSum += (nc ushr 8) and 0xFF
                                bSum += nc and 0xFF
                                hits++
                            }
                        }
                    }
                    dst[idx] = if (hits >= 3) {
                        val aa = ((hits - 1) * 32).coerceIn(26, 132)
                        (aa shl 24) or ((rSum / hits) shl 16) or ((gSum / hits) shl 8) or (bSum / hits)
                    } else {
                        0x00000000
                    }
                    continue
                }

                var r = (c ushr 16) and 0xFF
                var g = (c ushr 8) and 0xFF
                var b = c and 0xFF
                val lum = r * 0.299f + g * 0.587f + b * 0.114f
                val nxCoord = (x * invW - 0.5f) * 2f

                // Detect exterior vs interior dark structural lines
                if (lum < 25f) {
                    var nearTransparent = false
                    for (oy in -1..1) {
                        val sy = y + oy
                        for (ox in -1..1) {
                            val sx = x + ox
                            if (sx !in 0 until w || sy !in 0 until h || ((src[sy * w + sx] ushr 24) and 0xFF) < 20) {
                                nearTransparent = true
                                break
                            }
                        }
                        if (nearTransparent) break
                    }
                    if (nearTransparent) {
                        // Sleek tapered gunmetal-titanium outer rim instead of thick cartoon black outlines
                        val edgeAlpha = (a * 0.74f).roundToInt().coerceIn(96, 218)
                        r = (r + 24).coerceAtMost(255)
                        g = (g + 30).coerceAtMost(255)
                        b = (b + 42).coerceAtMost(255)
                        dst[idx] = (edgeAlpha shl 24) or (r shl 16) or (g shl 8) or b
                    } else {
                        // Crisp recessed panel seam ambient occlusion
                        r = (r + 8).coerceAtMost(255)
                        g = (g + 12).coerceAtMost(255)
                        b = (b + 22).coerceAtMost(255)
                        dst[idx] = (a shl 24) or (r shl 16) or (g shl 8) or b
                    }
                    continue
                }

                // Heightfield central-difference 3D surface normal (nx, ny, nz)
                val hL = if (x > 0) heightMap[idx - 1] else 0f
                val hR = if (x < w - 1) heightMap[idx + 1] else 0f
                val hU = if (y > 0) heightMap[idx - w] else 0f
                val hD = if (y < h - 1) heightMap[idx + w] else 0f
                val gx = (hL - hR) * 3.8f
                val gy = (hU - hD) * 3.8f
                val gz = 0.70f
                val nLen = sqrt(gx * gx + gy * gy + gz * gz).coerceAtLeast(0.001f)
                val snx = gx / nLen
                val sny = gy / nLen
                val snz = gz / nLen

                // Machined panel-seam bevel catchlights (Tyrian / Super Stardust Delta hull relief)
                var bevelBoost = 0f
                if (x > 0 && y > 0) {
                    val cUp = src[idx - w]
                    val cLt = src[idx - 1]
                    val upLum = ((cUp ushr 16) and 0xFF) * 0.299f + ((cUp ushr 8) and 0xFF) * 0.587f + (cUp and 0xFF) * 0.114f
                    val ltLum = ((cLt ushr 16) and 0xFF) * 0.299f + ((cLt ushr 8) and 0xFF) * 0.587f + (cLt and 0xFF) * 0.114f
                    if (((cUp ushr 24) and 0xFF) > 160 && upLum < 25f) bevelBoost += 0.08f
                    if (((cLt ushr 24) and 0xFF) > 160 && ltLum < 25f) bevelBoost += 0.06f
                }

                // Dual-lobe Blinn-Phong sunlight key + cool sky bounce + Fresnel grazing sheen
                val diff = max(0f, snx * lx + sny * ly + snz * lz)
                val skyBounce = max(0f, snx * 0.42f + sny * 0.45f + snz * 0.38f)
                val ndh = max(0f, snx * hx + sny * hy + snz * hz)
                val tightSpec = ndh.pow(34f)
                val satinSpec = ndh.pow(8f)
                val fresnel = (1f - snz).coerceIn(0f, 1f).pow(2.1f)

                val centerCrown = (1f - abs(nxCoord) * 0.48f).coerceIn(0.52f, 1f)
                var shade = 0.79f + diff * 0.32f + skyBounce * 0.09f + (centerCrown - 0.75f) * 0.18f + bevelBoost

                // Anisotropic brushed-titanium aerospace alloy micro-grain aligned with wing sweep
                val sweepCoord = (x * 2 + y * 5) and 7
                val grain = (sweepCoord - 3.5f) * 0.0085f
                shade += grain

                val isCanopyGlass = b > r + 48 && g > 125 && lum > 80f
                val isAfterburnerFlame = (r > 215 && g in 80..248 && b < 110) || (r > 210 && b > 200 && g < 140)
                val isEnergyCore = (b > 215 && g > 200 && r < 140) || (r > 220 && b > 220 && g < 120)

                if (isCanopyGlass) {
                    // 2-layer curved smoked-sapphire canopy dome with Fresnel sky gradient + twin gloss streaks
                    val gloss1 = abs(nxCoord * 0.78f + nyCoord * 0.62f + 0.24f)
                    val gloss2 = abs(nxCoord * 0.68f - nyCoord * 0.54f - 0.18f)
                    val domeDepth = (0.84f + snz * 0.24f)
                    val horizonTint = (1f - abs(nyCoord)).coerceIn(0f, 1f) * 18f
                    r = (r * 0.64f * domeDepth + tightSpec * 34f).roundToInt().coerceAtMost(255)
                    g = (g * 0.94f * domeDepth + fresnel * 46f + horizonTint).roundToInt().coerceAtMost(255)
                    b = (b * 1.08f * domeDepth + fresnel * 70f + horizonTint).roundToInt().coerceAtMost(255)
                    if (gloss1 < 0.14f) {
                        val boost = ((0.14f - gloss1) / 0.14f * 84f).roundToInt()
                        r = (r + boost).coerceAtMost(255)
                        g = (g + boost).coerceAtMost(255)
                        b = (b + (boost * 0.92f).roundToInt()).coerceAtMost(255)
                    } else if (gloss2 < 0.09f) {
                        r = (r + 30).coerceAtMost(255)
                        g = (g + 42).coerceAtMost(255)
                        b = (b + 50).coerceAtMost(255)
                    }
                } else if (isAfterburnerFlame) {
                    // Self-luminous hot plasma / jet afterburner plume
                    r = (r * 1.09f + 18f).roundToInt().coerceIn(0, 255)
                    g = (g * 1.07f + 14f).roundToInt().coerceIn(0, 255)
                    b = (b * 1.05f + 10f).roundToInt().coerceIn(0, 255)
                } else if (isEnergyCore) {
                    // Emissive reactor/nav node bloom boost
                    r = (r * 1.06f + 12f).roundToInt().coerceIn(0, 255)
                    g = (g * 1.08f + 16f).roundToInt().coerceIn(0, 255)
                    b = (b * 1.08f + 18f).roundToInt().coerceIn(0, 255)
                } else {
                    // Machined aerospace titanium hull response + dual-lobe specular + cool sky rim
                    val metalReflect = (tightSpec * 44f + satinSpec * 20f) * (0.38f + lum / 255f * 0.62f)
                    val specInt = metalReflect.roundToInt().coerceAtMost(54)
                    val rimBlue = (fresnel * 24f).roundToInt()
                    r = (r * shade + specInt).roundToInt().coerceIn(0, 255)
                    g = (g * shade + specInt + (rimBlue * 0.62f).roundToInt()).roundToInt().coerceIn(0, 255)
                    b = (b * shade + (specInt * 1.12f).roundToInt() + rimBlue).roundToInt().coerceIn(0, 255)
                }

                dst[idx] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
    }

    private fun softenSilhouetteAlpha(src: IntArray, dst: IntArray, w: Int, h: Int) {
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val c = src[idx]
                val a = (c ushr 24) and 0xFF
                if (a >= 16) {
                    dst[idx] = c
                } else {
                    var hits = 0
                    for (oy in -1..1) {
                        val sy = y + oy
                        if (sy !in 0 until h) continue
                        for (ox in -1..1) {
                            if (ox == 0 && oy == 0) continue
                            val sx = x + ox
                            if (sx !in 0 until w) continue
                            if (((src[sy * w + sx] ushr 24) and 0xFF) > 200) hits++
                        }
                    }
                    dst[idx] = if (hits >= 3) {
                        val aa = ((hits - 1) * 34).coerceIn(28, 125)
                        (aa shl 24) or 0x00FFFFFF
                    } else {
                        0x00000000
                    }
                }
            }
        }
    }
}
