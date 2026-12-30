package com.example

import androidx.compose.ui.graphics.FilterQuality
import com.example.audio.ArcadeSoundEngine
import com.example.game.engine.GameEngine
import com.example.game.model.BossKind
import com.example.game.model.CampaignPack
import com.example.game.model.EnemyBehavior
import com.example.game.model.EnemyKind
import com.example.game.model.GraphicsQuality
import com.example.game.model.GraphicsSettings
import com.example.game.model.JetType
import com.example.game.model.WORLD_HEIGHT
import com.example.game.model.WORLD_WIDTH
import com.example.ui.DeviceFormFactor
import com.example.ui.DeviceViewportProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeviceOptimizationSimulationTest {

    @Test
    fun `all 20 Android phone, foldable, tablet, and iOS-equivalent viewports scale cleanly without clipping or control overlap`() {
        val targetAspect = WORLD_WIDTH / WORLD_HEIGHT

        for (device in DeviceViewportProfile.simulatedDevices) {
            val metrics = DeviceViewportProfile.compute(
                widthDp = device.widthDp,
                heightDp = device.heightDp,
                density = device.density,
                refreshRateHz = device.refreshRateHz,
                isLowRam = device.isLowRam,
            )

            // Playfield fits strictly inside available viewport with exact aspect ratio preserved
            assertTrue("${device.name}: playfield width overflow", metrics.playfieldWidthDp <= device.widthDp + 0.1f)
            assertTrue("${device.name}: playfield height overflow", metrics.playfieldHeightDp <= device.heightDp + 0.1f)
            val actualAspect = metrics.playfieldWidthDp / metrics.playfieldHeightDp
            assertTrue(
                "${device.name}: aspect ratio distorted ($actualAspect vs $targetAspect)",
                abs(actualAspect - targetAspect) < 0.002f,
            )

            // Touch targets must always be >= 48dp for accessibility
            assertTrue("${device.name}: special button < 48dp", metrics.specialButtonSizeDp >= 48f)
            assertTrue("${device.name}: bomb button < 48dp", metrics.bombButtonSizeDp >= 48f)
            assertTrue("${device.name}: fire button < 48dp", metrics.fireButtonSizeDp >= 48f)
            assertTrue("${device.name}: joystick too small", metrics.joystickSizeDp >= 100f)

            // Joystick + right action cluster must never overlap horizontally
            val rightClusterWidthDp = metrics.specialButtonSizeDp + 10f + metrics.fireButtonSizeDp
            val usedBottomWidth = metrics.joystickSizeDp + rightClusterWidthDp + metrics.controlHorizontalMarginDp * 2f
            assertTrue(
                "${device.name}: bottom controls overlap (${usedBottomWidth}dp > ${device.widthDp}dp)",
                usedBottomWidth <= device.widthDp - 8f,
            )

            // Vertical controls fit cleanly on short landscape phones
            val rightClusterHeightDp = metrics.bombButtonSizeDp + 24f + metrics.fireButtonSizeDp
            assertTrue(
                "${device.name}: bottom controls exceed screen height",
                rightClusterHeightDp + metrics.controlBottomMarginDp <= device.heightDp * 0.72f,
            )

            // Side rails only turn on when there is genuinely roomy margin beside the arena
            if (metrics.showSideRails) {
                val sideMargin = (device.widthDp - metrics.playfieldWidthDp) * 0.5f
                assertTrue("${device.name}: side rails enabled without enough margin ($sideMargin)", sideMargin >= 170f)
                assertTrue("${device.name}: rail width out of range", metrics.railWidthDp in 168f..268f)
            }

            // Landscape short phones never switch Title into tall two-column desktop grid
            if (metrics.formFactor == DeviceFormFactor.SHORT_LANDSCAPE_PHONE) {
                assertFalse("${device.name}: short landscape should stay compact", metrics.titleWideLayout)
                assertTrue("${device.name}: short landscape should enable compact HUD", metrics.compactHudMode)
            }
        }

        // Spot-check key device classes
        val budget = DeviceViewportProfile.simulatedDevices.first { it.id == "android_budget_720p" }
        val budgetMetrics = DeviceViewportProfile.compute(budget.widthDp, budget.heightDp, budget.density, budget.refreshRateHz, budget.isLowRam)
        assertEquals(DeviceFormFactor.COMPACT_PHONE, budgetMetrics.formFactor)
        assertEquals(GraphicsQuality.MEDIUM, budgetMetrics.recommendedQuality)
        assertEquals(60, budgetMetrics.recommendedTargetFps)

        val tabUltra = DeviceViewportProfile.simulatedDevices.first { it.id == "tab_s9_ultra_land" }
        val tabMetrics = DeviceViewportProfile.compute(tabUltra.widthDp, tabUltra.heightDp, tabUltra.density, tabUltra.refreshRateHz, tabUltra.isLowRam)
        assertEquals(DeviceFormFactor.TABLET_LANDSCAPE, tabMetrics.formFactor)
        assertTrue(tabMetrics.showSideRails)
        assertEquals(120, tabMetrics.recommendedTargetFps)

        val ipadProLand = DeviceViewportProfile.simulatedDevices.first { it.id == "ipad_pro_129_land" }
        val ipadLandMetrics = DeviceViewportProfile.compute(ipadProLand.widthDp, ipadProLand.heightDp, ipadProLand.density, ipadProLand.refreshRateHz, ipadProLand.isLowRam)
        assertEquals(DeviceFormFactor.TABLET_LANDSCAPE, ipadLandMetrics.formFactor)
        assertTrue(ipadLandMetrics.showSideRails)

        val zFoldInner = DeviceViewportProfile.simulatedDevices.first { it.id == "zfold5_inner" }
        val zFoldMetrics = DeviceViewportProfile.compute(zFoldInner.widthDp, zFoldInner.heightDp, zFoldInner.density, zFoldInner.refreshRateHz, zFoldInner.isLowRam)
        assertEquals(DeviceFormFactor.FOLDABLE_INNER, zFoldMetrics.formFactor)
        assertFalse(zFoldMetrics.showSideRails)
    }

    @Test
    fun `graphics quality tiers enforce filter quality and particle caps under extreme combat load`() {
        val expectedFilters = mapOf(
            GraphicsQuality.LOW to FilterQuality.Low,
            GraphicsQuality.MEDIUM to FilterQuality.Medium,
            GraphicsQuality.HIGH to FilterQuality.High,
            GraphicsQuality.ULTRA to FilterQuality.High,
        )
        val expectedCaps = mapOf(
            GraphicsQuality.LOW to 96,
            GraphicsQuality.MEDIUM to 160,
            GraphicsQuality.HIGH to 240,
            GraphicsQuality.ULTRA to 320,
        )

        for (quality in GraphicsQuality.entries) {
            val engine = GameEngine(
                soundEngine = ArcadeSoundEngine(),
                onScoreOrProgress = { _, _ -> },
            )
            engine.setGraphicsSettings(GraphicsSettings.preset(quality))
            assertEquals(expectedFilters[quality], engine.activeFilterQualityForTest())
            assertEquals(expectedCaps[quality], engine.activeParticleCapForTest())

            engine.startNewGame(JetType.OMEGA_PHOENIX, startStage = 20, currentTopScore = 0, campaign = CampaignPack.CRIMSON_ECLIPSE)
            engine.spawnStageBossForTest(stageNumber = 20, kind = BossKind.ECLIPSE_OVERLORD)
            // Spawn dense Galaga Emperor formation alongside boss
            repeat(12) { idx ->
                engine.spawnBehaviorEnemyForTest(
                    kind = if (idx % 3 == 0) EnemyKind.GALAGA_BOSS_EMPEROR else EnemyKind.GALAGA_BUTTERFLY_ELITE,
                    behavior = EnemyBehavior.GALAGA_GRID_HOVER,
                    x = 36f + (idx % 6) * 56f,
                    y = 60f + (idx / 6) * 44f,
                    anchorY = 90f + (idx / 6) * 40f,
                )
            }

            engine.setPrimaryFirePressed(true)
            repeat(240) { tick ->
                if (tick % 60 == 20) engine.triggerBomb()
                engine.update(1f / 60f)
                assertTrue(
                    "Quality $quality exceeded particle cap (${engine.activeParticleCountForTest()} > ${expectedCaps[quality]})",
                    engine.activeParticleCountForTest() <= expectedCaps.getValue(quality),
                )
            }
        }
    }

    @Test
    fun `frame simulation timing stays well within 60Hz and 120Hz budgets across representative device profiles`() {
        val sampleDevices = listOf(
            "android_budget_720p",
            "galaxy_s24",
            "zfold5_inner",
            "tab_s9_ultra_land",
            "iphone_se3",
            "iphone_16_pro_max",
            "ipad_mini_port",
            "ipad_pro_129_land",
        ).map { id -> DeviceViewportProfile.simulatedDevices.first { it.id == id } }

        val report = StringBuilder("Multi-Device Simulation Benchmark:\n")
        for (device in sampleDevices) {
            val metrics = DeviceViewportProfile.compute(
                widthDp = device.widthDp,
                heightDp = device.heightDp,
                density = device.density,
                refreshRateHz = device.refreshRateHz,
                isLowRam = device.isLowRam,
            )
            val engine = GameEngine(
                soundEngine = ArcadeSoundEngine(),
                onScoreOrProgress = { _, _ -> },
            )
            engine.setGraphicsSettings(GraphicsSettings.preset(metrics.recommendedQuality))
            engine.startNewGame(JetType.EAGLE, startStage = 10, currentTopScore = 0, campaign = CampaignPack.SUNBURST_FURY)
            engine.setPrimaryFirePressed(true)

            val dt = 1f / metrics.recommendedTargetFps.toFloat()
            val frameCount = metrics.recommendedTargetFps * 5 // 5 full seconds of combat
            val startNanos = System.nanoTime()
            for (i in 0 until frameCount) {
                if (i == frameCount / 2) engine.triggerBomb()
                engine.update(dt)
            }
            val elapsedMs = (System.nanoTime() - startNanos) / 1_000_000.0
            val avgFrameMs = elapsedMs / frameCount
            val budgetMs = 1000.0 / metrics.recommendedTargetFps
            report.append(
                " - ${device.name} (${device.widthDp.toInt()}x${device.heightDp.toInt()}dp, ${metrics.formFactor}, " +
                    "${metrics.recommendedQuality}, ${metrics.recommendedTargetFps}Hz): " +
                    "avg=${"%.3f".format(avgFrameMs)}ms (budget=${"%.2f".format(budgetMs)}ms), " +
                    "particles=${engine.activeParticleCountForTest()}/${engine.activeParticleCapForTest()}\n"
            )
            assertTrue(
                "${device.name}: average simulation step ${avgFrameMs}ms exceeded frame budget ${budgetMs}ms",
                avgFrameMs < budgetMs,
            )
        }
        println(report.toString())
    }
}
