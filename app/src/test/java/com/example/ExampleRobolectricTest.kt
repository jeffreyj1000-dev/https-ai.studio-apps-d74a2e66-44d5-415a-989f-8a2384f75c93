package com.example

import android.content.Context
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.core.app.ApplicationProvider
import com.example.data.ArcadePreferences
import com.example.game.model.AchievementId
import com.example.game.model.BossKind
import com.example.game.model.CampaignPack
import com.example.game.model.EnemyKind
import com.example.game.model.JetType
import com.example.game.model.PickupKind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.example.game.sprites.FighterSpriteLibrary
import com.example.game.sprites.SpriteAtlas
import com.example.game.sprites.TerrainDetailAtlas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import kotlin.math.abs
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("SKY FIGHTERS EXTREME HD", appName)
  }

  @Test
  fun `all 33 fighter sprites compile cleanly at 32x32 across all bank angles`() {
    assertEquals(33, JetType.entries.size)
    for (jet in JetType.entries) {
      for (tilt in listOf(-1, 0, 1)) {
        val sprite = FighterSpriteLibrary.getSprite(jet, tilt)
        assertEquals(32, sprite.widthPx)
        assertEquals(32, sprite.heightPx)
      }
    }
  }

  @Test
  fun `all enemy, boss, and pickup sprites including 1UP life render cleanly`() {
    for (enemy in EnemyKind.entries) {
      val sp = SpriteAtlas.getEnemySprite(enemy, 0)
      assertTrue(sp.normal.width > 0 && sp.normal.height > 0)
    }
    val bossHashes = mutableSetOf<Long>()
    for (boss in BossKind.entries) {
      for (phase in listOf(1, 2)) {
        val sp = SpriteAtlas.getBossSprite(boss, phase)
        assertTrue(sp.normal.width > 0 && sp.normal.height > 0)
        if (phase == 1) {
          val bmp = sp.normal.asAndroidBitmap()
          var hash = 1125899906842597L
          var opaqueCount = 0
          for (y in 0 until bmp.height) {
            for (x in 0 until bmp.width) {
              val px = bmp.getPixel(x, y)
              if ((px ushr 24) > 0) opaqueCount++
              hash = hash * 31L + px.toLong()
            }
          }
          assertTrue("Boss ${boss.name} sprite should have rich opaque pixels", opaqueCount > 200)
          assertTrue("Boss ${boss.name} collided with another boss sprite bitmap", bossHashes.add(hash))
        }
      }
    }
    assertEquals(BossKind.entries.size, bossHashes.size)
    for (pickup in PickupKind.entries) {
      val sp = SpriteAtlas.getPickupSprite(pickup, 0)
      assertEquals(16, sp.normal.width)
      assertEquals(16, sp.normal.height)
    }
  }

  @Test
  fun `all 15 supersampled terrain detail stamps bake cleanly at 2x HD resolution`() {
    val stamps = listOf(
      TerrainDetailAtlas.forestBroadleaf0,
      TerrainDetailAtlas.forestBroadleaf1,
      TerrainDetailAtlas.forestPineStand,
      TerrainDetailAtlas.forestOutpost,
      TerrainDetailAtlas.forestLagoon,
      TerrainDetailAtlas.forestClearing,
      TerrainDetailAtlas.desertMesa,
      TerrainDetailAtlas.desertOasis,
      TerrainDetailAtlas.desertRefinery,
      TerrainDetailAtlas.desertDunes,
      TerrainDetailAtlas.desertBunker,
      TerrainDetailAtlas.citadelReactor,
      TerrainDetailAtlas.citadelVolcano,
      TerrainDetailAtlas.citadelSilo,
      TerrainDetailAtlas.citadelPylon,
    )
    assertEquals(15, stamps.size)
    for (stamp in stamps) {
      assertTrue("Expected supersampled width >= 180 but was ${stamp.width}", stamp.width >= 180)
      assertTrue("Expected supersampled height >= 148 but was ${stamp.height}", stamp.height >= 148)
    }
  }

  @Test
  fun `switch hd supersampled fighter, enemy, boss, and pickup sprites bake cleanly`() {
    val jetHd = FighterSpriteLibrary.getSprite(JetType.OMEGA_PHOENIX, 0).hdNormal
    assertEquals(128, jetHd.width)
    assertEquals(128, jetHd.height)

    for (enemy in EnemyKind.entries) {
      val sp = SpriteAtlas.getEnemySprite(enemy, 0)
      val expectedScale = if (sp.normal.width <= 48 && sp.normal.height <= 48) 4 else 2
      assertEquals(sp.normal.width * expectedScale, sp.hdNormal.width)
      assertEquals(sp.normal.height * expectedScale, sp.hdFlash.height)
    }
    for (boss in BossKind.entries) {
      val sp = SpriteAtlas.getBossSprite(boss, 1)
      assertTrue(sp.hdNormal.width >= sp.normal.width * 2)
      assertTrue(sp.hdFlash.height >= sp.flash.height * 2)
    }
    for (pickup in PickupKind.entries) {
      val sp = SpriteAtlas.getPickupSprite(pickup, 0)
      assertEquals(64, sp.hdNormal.width)
      assertEquals(64, sp.hdNormal.height)
    }
  }

  @Test
  fun `preloaded continuous terrain base tiles match 2x HD size and wrap seamlessly top-to-bottom`() {
    TerrainDetailAtlas.preloadAll()
    SpriteAtlas.preloadAll()
    assertTrue(TerrainDetailAtlas.isPreloaded)
    assertTrue(SpriteAtlas.isPreloaded)

    val tiles = listOf(
      TerrainDetailAtlas.forestBaseTile,
      TerrainDetailAtlas.desertBaseTile,
      TerrainDetailAtlas.citadelBaseTile,
    )
    for (tile in tiles) {
      assertEquals(1440, tile.width)
      assertEquals(2048, tile.height)
      val bmp = tile.asAndroidBitmap()
      var maxChannelDelta = 0
      for (x in 0 until bmp.width step 18) {
        val topPx = bmp.getPixel(x, 0)
        val botPx = bmp.getPixel(x, bmp.height - 1)
        val dr = abs(((topPx shr 16) and 0xFF) - ((botPx shr 16) and 0xFF))
        val dg = abs(((topPx shr 8) and 0xFF) - ((botPx shr 8) and 0xFF))
        val db = abs((topPx and 0xFF) - (botPx and 0xFF))
        maxChannelDelta = maxOf(maxChannelDelta, dr, dg, db)
      }
      assertTrue("Top and bottom tile edge delta too high: $maxChannelDelta", maxChannelDelta <= 45)
    }
  }

  @Test
  fun `trophy notification history persists once ever even across local progress resets`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = ArcadePreferences(context)

    prefs.markTrophiesNotified(listOf(AchievementId.FIRST_FLIGHT.id, AchievementId.FOREST_SCOUT.id))
    val afterMark = prefs.statsFlow.first()
    assertTrue(AchievementId.FIRST_FLIGHT.id in afterMark.notifiedTrophyIds)
    assertTrue(AchievementId.FOREST_SCOUT.id in afterMark.notifiedTrophyIds)

    prefs.resetAllLocalData()
    val afterReset = prefs.statsFlow.first()
    assertEquals(1, afterReset.highestStageUnlocked)
    assertEquals(0, afterReset.campaign1Cleared)
    assertTrue(
      "Trophy notifications must stay recorded once ever across resets",
      AchievementId.FIRST_FLIGHT.id in afterReset.notifiedTrophyIds &&
        AchievementId.FOREST_SCOUT.id in afterReset.notifiedTrophyIds,
    )
  }

  @Test
  fun `arcade preferences tracks replayed stages and special combat trophy stats and resets cleanly`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = ArcadePreferences(context)
    prefs.resetAllLocalData()

    // First clear unlocks Stage 2 without counting as a replay
    prefs.recordCampaignClear(CampaignPack.VERDANT_SHIELD, 1)
    prefs.recordCampaignClear(CampaignPack.VERDANT_SHIELD, 2)
    val afterFirstClears = prefs.statsFlow.first()
    assertEquals(2, afterFirstClears.campaign1Cleared)
    assertEquals(0, afterFirstClears.replayedStagesCleared)

    // Re-clearing Stage 1 (<= campaign1Cleared) counts as a replay victory
    prefs.recordCampaignClear(CampaignPack.VERDANT_SHIELD, 1)
    prefs.recordCampaignClear(CampaignPack.VERDANT_SHIELD, 2)
    prefs.recordSpecialCombatStats(
      rareDefeated = 3,
      secretDefeated = 2,
      turretsDestroyed = 5,
      maxPowerReached = 1,
    )
    val afterReplay = prefs.statsFlow.first()
    assertEquals(2, afterReplay.campaign1Cleared)
    assertEquals(2, afterReplay.replayedStagesCleared)
    assertEquals(3, afterReplay.totalRareDefeated)
    assertEquals(2, afterReplay.totalSecretDefeated)
    assertEquals(5, afterReplay.totalTurretsDestroyed)
    assertEquals(1, afterReplay.totalMaxPowerReached)

    prefs.resetAllLocalData()
    val afterReset = prefs.statsFlow.first()
    assertEquals(0, afterReset.replayedStagesCleared)
    assertEquals(0, afterReset.totalRareDefeated)
    assertEquals(0, afterReset.totalSecretDefeated)
    assertEquals(0, afterReset.totalTurretsDestroyed)
    assertEquals(0, afterReset.totalMaxPowerReached)
  }
}
