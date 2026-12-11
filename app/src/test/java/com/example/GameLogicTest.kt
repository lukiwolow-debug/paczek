package com.example

import com.example.audio.ArcadeSoundEngine
import com.example.game.CloudType
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.LevelGenerator
import com.example.model.DonutSkin
import com.example.model.GameCatalog
import com.example.model.PlayerProgress
import com.example.model.UpgradeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameLogicTest {

  @Test
  fun skinsCatalog_resolvesAllEightSkinsWithFallback() {
    assertEquals(8, DonutSkin.entries.size)
    for (skin in DonutSkin.entries) {
      assertEquals(skin, DonutSkin.fromId(skin.id))
    }
    assertEquals(DonutSkin.STRAWBERRY, DonutSkin.fromId("unknown_skin"))
  }

  @Test
  fun upgrades_calculateCostsAndMaxHeartsCorrectly() {
    assertEquals(3, PlayerProgress(heartLevel = 0).maxHearts)
    assertEquals(4, PlayerProgress(heartLevel = 1).maxHearts)
    assertEquals(5, PlayerProgress(heartLevel = 3).maxHearts)
    assertEquals(5, PlayerProgress(heartLevel = 5).maxHearts)

    assertNull(UpgradeType.JUMP_POWER.nextCost(UpgradeType.JUMP_POWER.maxLevel))
    assertTrue((UpgradeType.DOUBLE_JUMP.nextCost(0) ?: 0) > 0)
  }

  @Test
  fun levelGenerator_createsGoalCloudForAllCampaignLevels() {
    for (level in GameCatalog.levels) {
      val generator = LevelGenerator(level.id)
      val clouds = mutableListOf<com.example.game.CloudPlatform>()
      val blocks = mutableListOf<com.example.game.MysteryBlock>()
      val coins = mutableListOf<com.example.game.CoinEntity>()
      val enemies = mutableListOf<com.example.game.EnemyEntity>()

      generator.generateInitial(clouds, blocks, coins, enemies)
      generator.extendWorldUpTo(generator.goalX + 400f, clouds, blocks, coins, enemies)

      assertTrue("Level ${level.id} should have clouds", clouds.isNotEmpty())
      assertTrue(
        "Level ${level.id} should have goal cloud",
        clouds.any { it.type == CloudType.GOAL },
      )
    }
  }

  @Test
  fun gameEngine_pauseAndMovementWorkCleanly() {
    val soundEngine = ArcadeSoundEngine().apply { enabled = false }
    val engine =
      GameEngine(
        levelId = 1,
        progress = PlayerProgress(soundEnabled = false),
        soundEngine = soundEngine,
        onHaptic = {},
        onRunFinished = {},
      )

    val startX = engine.player.x
    engine.moveRightHeld = true
    repeat(20) { engine.update(0.016f, 460f) }
    assertTrue("Player should move right", engine.player.x > startX)

    engine.pauseIfPlaying()
    assertEquals(GamePhase.PAUSED, engine.phase)
    assertEquals(false, engine.moveRightHeld)

    val pausedX = engine.player.x
    engine.update(0.016f, 460f)
    assertEquals(pausedX, engine.player.x, 0.001f)
  }

  @Test
  fun controlPreferencesAndLeaderboardEntry_haveSafeDefaults() {
    val progress = PlayerProgress(leftHandedControls = true, tapToJump = true)
    assertTrue(progress.leftHandedControls)
    assertTrue(progress.tapToJump)
    assertEquals("Lukrowy Pączek", progress.displayName)

    val entry =
      com.example.model.LeaderboardEntry(
        skinId = "golden",
        score = 450,
        distanceMeters = 210,
      )
    assertEquals(DonutSkin.GOLDEN, entry.skin)
    assertEquals(450, entry.score)
    assertEquals(210, entry.distanceMeters)
  }
}
