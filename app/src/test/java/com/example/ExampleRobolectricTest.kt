package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.model.BossKind
import com.example.game.model.EnemyKind
import com.example.game.model.JetType
import com.example.game.model.PickupKind
import com.example.game.sprites.FighterSpriteLibrary
import com.example.game.sprites.SpriteAtlas
import com.example.game.sprites.TerrainDetailAtlas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
    for (boss in BossKind.entries) {
      for (phase in listOf(1, 2)) {
        val sp = SpriteAtlas.getBossSprite(boss, phase)
        assertTrue(sp.normal.width > 0 && sp.normal.height > 0)
      }
    }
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
}
