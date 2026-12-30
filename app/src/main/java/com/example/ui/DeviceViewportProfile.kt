package com.example.ui

import com.example.game.model.GraphicsQuality
import com.example.game.model.WORLD_HEIGHT
import com.example.game.model.WORLD_WIDTH
import kotlin.math.min

enum class DeviceFormFactor {
    COMPACT_PHONE,
    STANDARD_PHONE,
    SHORT_LANDSCAPE_PHONE,
    FOLDABLE_INNER,
    TABLET_PORTRAIT,
    TABLET_LANDSCAPE,
}

data class SimulatedDeviceSpec(
    val id: String,
    val name: String,
    val platformFamily: String,
    val widthDp: Float,
    val heightDp: Float,
    val density: Float,
    val refreshRateHz: Int,
    val isLowRam: Boolean = false,
) {
    val widthPx: Int get() = (widthDp * density).toInt()
    val heightPx: Int get() = (heightDp * density).toInt()
}

data class AdaptiveViewportMetrics(
    val formFactor: DeviceFormFactor,
    val scale: Float,
    val playfieldWidthDp: Float,
    val playfieldHeightDp: Float,
    val showSideRails: Boolean,
    val railWidthDp: Float,
    val joystickSizeDp: Float,
    val specialButtonSizeDp: Float,
    val bombButtonSizeDp: Float,
    val fireButtonSizeDp: Float,
    val controlHorizontalMarginDp: Float,
    val controlBottomMarginDp: Float,
    val hudHorizontalPaddingDp: Float,
    val compactHudMode: Boolean,
    val titleWideLayout: Boolean,
    val titleMaxWidthDp: Float,
    val hangarWideLayout: Boolean,
    val recommendedQuality: GraphicsQuality,
    val recommendedTargetFps: Int,
)

object DeviceViewportProfile {

    /**
     * Representative matrix covering Android phones (budget 720p, compact, ultra-tall 21:9,
     * flagship), foldables (cover & inner), Android tablets, and iOS-equivalent phone/iPad
     * viewport dimensions & aspect ratios.
     */
    val simulatedDevices: List<SimulatedDeviceSpec> = listOf(
        // Android phones
        SimulatedDeviceSpec("android_budget_720p", "Budget Android 720p", "Android Phone", 360f, 640f, 2.0f, 60, isLowRam = true),
        SimulatedDeviceSpec("android_compact", "Compact Android", "Android Phone", 360f, 780f, 3.0f, 90, isLowRam = false),
        SimulatedDeviceSpec("galaxy_s24", "Galaxy S24", "Android Phone", 384f, 832f, 2.8125f, 120),
        SimulatedDeviceSpec("pixel_9", "Pixel 9", "Android Phone", 412f, 915f, 2.625f, 120),
        SimulatedDeviceSpec("galaxy_s24_ultra", "Galaxy S24 Ultra", "Android Phone", 412f, 891f, 3.5f, 120),
        SimulatedDeviceSpec("xperia_21_9", "Xperia 21:9 Tall", "Android Phone", 360f, 840f, 3.0f, 120),
        SimulatedDeviceSpec("android_landscape", "Android Phone Landscape", "Android Phone", 832f, 384f, 2.8125f, 120),
        // Android foldables
        SimulatedDeviceSpec("zfold5_cover", "Galaxy Z Fold 5 Cover", "Android Foldable", 344f, 882f, 2.625f, 120),
        SimulatedDeviceSpec("zfold5_inner", "Galaxy Z Fold 5 Inner", "Android Foldable", 690f, 828f, 2.625f, 120),
        SimulatedDeviceSpec("pixel_fold_inner", "Pixel Fold Inner", "Android Foldable", 730f, 842f, 2.625f, 120),
        // Android tablets
        SimulatedDeviceSpec("tab_s9_fe_port", "Galaxy Tab S9 FE Portrait", "Android Tablet", 800f, 1280f, 1.8f, 90),
        SimulatedDeviceSpec("tab_s9_ultra_land", "Galaxy Tab S9 Ultra Landscape", "Android Tablet", 1366f, 854f, 2.0f, 120),
        // iOS-equivalent phone & tablet viewports
        SimulatedDeviceSpec("iphone_se3", "iPhone SE (3rd Gen) Eq.", "iOS Phone Eq.", 375f, 667f, 2.0f, 60),
        SimulatedDeviceSpec("iphone_16", "iPhone 16 Eq.", "iOS Phone Eq.", 393f, 852f, 3.0f, 60),
        SimulatedDeviceSpec("iphone_16_pro_max", "iPhone 16 Pro Max Eq.", "iOS Phone Eq.", 440f, 956f, 3.0f, 120),
        SimulatedDeviceSpec("iphone_landscape", "iPhone 16 Landscape Eq.", "iOS Phone Eq.", 852f, 393f, 3.0f, 60),
        SimulatedDeviceSpec("ipad_mini_port", "iPad Mini Portrait Eq.", "iOS Tablet Eq.", 744f, 1133f, 2.0f, 60),
        SimulatedDeviceSpec("ipad_air_port", "iPad Air Portrait Eq.", "iOS Tablet Eq.", 820f, 1180f, 2.0f, 60),
        SimulatedDeviceSpec("ipad_pro_129_port", "iPad Pro 12.9 Portrait Eq.", "iOS Tablet Eq.", 1024f, 1366f, 2.0f, 120),
        SimulatedDeviceSpec("ipad_pro_129_land", "iPad Pro 12.9 Landscape Eq.", "iOS Tablet Eq.", 1366f, 1024f, 2.0f, 120),
    )

    fun compute(
        widthDp: Float,
        heightDp: Float,
        density: Float = 2.625f,
        refreshRateHz: Int = 120,
        isLowRam: Boolean = false,
    ): AdaptiveViewportMetrics {
        val safeW = widthDp.coerceAtLeast(280f)
        val safeH = heightDp.coerceAtLeast(320f)
        val aspect = safeW / safeH

        val formFactor = when {
            safeH < 480f && safeW > safeH -> DeviceFormFactor.SHORT_LANDSCAPE_PHONE
            safeW >= 960f && safeW > safeH -> DeviceFormFactor.TABLET_LANDSCAPE
            safeW >= 740f && safeH >= 960f -> DeviceFormFactor.TABLET_PORTRAIT
            safeW >= 600f && aspect in 0.68f..1.28f -> DeviceFormFactor.FOLDABLE_INNER
            safeW < 380f || safeH < 700f -> DeviceFormFactor.COMPACT_PHONE
            else -> DeviceFormFactor.STANDARD_PHONE
        }

        val scale = min(safeW / WORLD_WIDTH, safeH / WORLD_HEIGHT).coerceAtLeast(0.1f)
        val playfieldW = WORLD_WIDTH * scale
        val playfieldH = WORLD_HEIGHT * scale
        val sideMarginDp = (safeW - playfieldW) * 0.5f

        val showSideRails = safeW >= 780f && sideMarginDp >= 170f
        val railWidthDp = (sideMarginDp - 16f).coerceIn(168f, 268f)

        val joystickSizeDp = when (formFactor) {
            DeviceFormFactor.SHORT_LANDSCAPE_PHONE -> 108f
            DeviceFormFactor.COMPACT_PHONE -> 114f
            DeviceFormFactor.STANDARD_PHONE -> 130f
            DeviceFormFactor.FOLDABLE_INNER -> 136f
            DeviceFormFactor.TABLET_PORTRAIT, DeviceFormFactor.TABLET_LANDSCAPE -> 146f
        }

        // Keep every interactive button strictly >= 48.dp touch target across all devices.
        val specialButtonSizeDp = when (formFactor) {
            DeviceFormFactor.SHORT_LANDSCAPE_PHONE, DeviceFormFactor.COMPACT_PHONE -> 50f
            DeviceFormFactor.STANDARD_PHONE, DeviceFormFactor.FOLDABLE_INNER -> 56f
            DeviceFormFactor.TABLET_PORTRAIT, DeviceFormFactor.TABLET_LANDSCAPE -> 62f
        }
        val bombButtonSizeDp = when (formFactor) {
            DeviceFormFactor.SHORT_LANDSCAPE_PHONE, DeviceFormFactor.COMPACT_PHONE -> 52f
            DeviceFormFactor.STANDARD_PHONE, DeviceFormFactor.FOLDABLE_INNER -> 58f
            DeviceFormFactor.TABLET_PORTRAIT, DeviceFormFactor.TABLET_LANDSCAPE -> 64f
        }
        val fireButtonSizeDp = when (formFactor) {
            DeviceFormFactor.SHORT_LANDSCAPE_PHONE, DeviceFormFactor.COMPACT_PHONE -> 66f
            DeviceFormFactor.STANDARD_PHONE, DeviceFormFactor.FOLDABLE_INNER -> 76f
            DeviceFormFactor.TABLET_PORTRAIT, DeviceFormFactor.TABLET_LANDSCAPE -> 84f
        }

        val controlHorizontalMarginDp = when (formFactor) {
            DeviceFormFactor.COMPACT_PHONE -> 10f
            DeviceFormFactor.SHORT_LANDSCAPE_PHONE -> 16f
            DeviceFormFactor.STANDARD_PHONE -> 14f
            else -> 20f
        }
        val controlBottomMarginDp = when (formFactor) {
            DeviceFormFactor.SHORT_LANDSCAPE_PHONE -> 10f
            DeviceFormFactor.COMPACT_PHONE -> 12f
            else -> 16f
        }

        val compactHudMode = safeW < 385f || formFactor == DeviceFormFactor.SHORT_LANDSCAPE_PHONE
        val hudHorizontalPaddingDp = if (compactHudMode) 8f else 12f
        val titleWideLayout = safeW >= 820f && safeH >= 520f
        val titleMaxWidthDp = if (titleWideLayout) 1120f else if (safeW >= 680f) 660f else 560f
        val hangarWideLayout = safeW >= 700f

        val recommendedQuality = recommendedGraphicsQuality(
            widthDp = safeW,
            heightDp = safeH,
            density = density,
            isLowRam = isLowRam,
        )
        val recommendedFps = when {
            isLowRam -> 60
            refreshRateHz >= 118 -> 120
            else -> 60
        }

        return AdaptiveViewportMetrics(
            formFactor = formFactor,
            scale = scale,
            playfieldWidthDp = playfieldW,
            playfieldHeightDp = playfieldH,
            showSideRails = showSideRails,
            railWidthDp = railWidthDp,
            joystickSizeDp = joystickSizeDp,
            specialButtonSizeDp = specialButtonSizeDp,
            bombButtonSizeDp = bombButtonSizeDp,
            fireButtonSizeDp = fireButtonSizeDp,
            controlHorizontalMarginDp = controlHorizontalMarginDp,
            controlBottomMarginDp = controlBottomMarginDp,
            hudHorizontalPaddingDp = hudHorizontalPaddingDp,
            compactHudMode = compactHudMode,
            titleWideLayout = titleWideLayout,
            titleMaxWidthDp = titleMaxWidthDp,
            hangarWideLayout = hangarWideLayout,
            recommendedQuality = recommendedQuality,
            recommendedTargetFps = recommendedFps,
        )
    }

    fun recommendedGraphicsQuality(
        widthDp: Float,
        heightDp: Float,
        density: Float,
        isLowRam: Boolean,
    ): GraphicsQuality {
        val totalPixels = (widthDp * density) * (heightDp * density)
        return when {
            isLowRam -> GraphicsQuality.MEDIUM
            totalPixels > 5_200_000f -> GraphicsQuality.HIGH // High-res tablets & 1440p+ phones balance fillrate & sharpness
            totalPixels > 1_200_000f -> GraphicsQuality.ULTRA
            else -> GraphicsQuality.HIGH
        }
    }
}
