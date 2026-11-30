package com.example.game.sprites

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class CompiledSprite(
    val normal: ImageBitmap,
    val flash: ImageBitmap,
    val widthPx: Int,
    val heightPx: Int,
)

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

        val flashImage = if (flashPixels != null) {
            val flashBmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            flashBmp.setPixels(flashPixels, 0, width, 0, 0, width, height)
            flashBmp.asImageBitmap()
        } else {
            normalBmp.asImageBitmap()
        }

        return CompiledSprite(
            normal = normalBmp.asImageBitmap(),
            flash = flashImage,
            widthPx = width,
            heightPx = height,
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
}
