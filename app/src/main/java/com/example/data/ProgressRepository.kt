package com.example.data

import com.example.model.DonutSkin
import com.example.model.LevelRecord
import com.example.model.PlayerProgress
import com.example.model.UpgradeType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProgressRepository(private val dao: ProgressDao) {

  val progressFlow: Flow<PlayerProgress> =
    dao.observeProgress().map { entity ->
      if (entity == null) {
        PlayerProgress()
      } else {
        PlayerProgress(
          coins = entity.coins,
          bestEndlessScore = entity.bestEndlessScore,
          bestEndlessDistance = entity.bestEndlessDistance,
          totalCoinsCollected = entity.totalCoinsCollected,
          highestUnlockedLevel = entity.highestUnlockedLevel.coerceAtLeast(1),
          unlockedSkins =
            entity.unlockedSkinsCsv
              .split(",")
              .map { it.trim() }
              .filter { it.isNotEmpty() }
              .toSet()
              .ifEmpty { setOf(DonutSkin.STRAWBERRY.id) },
          equippedSkinId = entity.equippedSkinId,
          jumpLevel = entity.jumpLevel,
          doubleJumpLevel = entity.doubleJumpLevel,
          magnetLevel = entity.magnetLevel,
          heartLevel = entity.heartLevel,
          coinMultiplierLevel = entity.coinMultiplierLevel,
          soundEnabled = entity.soundEnabled,
        )
      }
    }

  val levelRecordsFlow: Flow<Map<Int, LevelRecord>> =
    dao.observeLevelRecords().map { list ->
      list.associate { it.levelId to LevelRecord(it.levelId, it.completed, it.stars, it.bestScore) }
    }

  private suspend fun getOrCreateEntity(): PlayerProgressEntity {
    val existing = dao.getProgressOnce()
    if (existing != null) return existing
    val initial = PlayerProgressEntity()
    dao.upsertProgress(initial)
    return initial
  }

  suspend fun ensureInitialized() {
    getOrCreateEntity()
  }

  suspend fun recordRunResult(
    levelId: Int,
    earnedCoins: Int,
    score: Int,
    distanceMeters: Int,
    completed: Boolean,
    stars: Int,
  ) {
    val current = getOrCreateEntity()
    val updatedCoins = current.coins + earnedCoins.coerceAtLeast(0)
    val updatedTotalCoins = current.totalCoinsCollected + earnedCoins.coerceAtLeast(0)

    if (levelId == 0) {
      dao.upsertProgress(
        current.copy(
          coins = updatedCoins,
          totalCoinsCollected = updatedTotalCoins,
          bestEndlessScore = maxOf(current.bestEndlessScore, score),
          bestEndlessDistance = maxOf(current.bestEndlessDistance, distanceMeters),
        )
      )
    } else {
      val nextUnlocked =
        if (completed && levelId >= current.highestUnlockedLevel) {
          (levelId + 1).coerceAtMost(5)
        } else {
          current.highestUnlockedLevel
        }
      dao.upsertProgress(
        current.copy(
          coins = updatedCoins,
          totalCoinsCollected = updatedTotalCoins,
          highestUnlockedLevel = nextUnlocked,
        )
      )
      val existingRecord = dao.getLevelRecord(levelId)
      dao.upsertLevelRecord(
        LevelRecordEntity(
          levelId = levelId,
          completed = (existingRecord?.completed == true) || completed,
          stars = maxOf(existingRecord?.stars ?: 0, stars),
          bestScore = maxOf(existingRecord?.bestScore ?: 0, score),
        )
      )
    }
  }

  suspend fun unlockOrEquipSkin(skin: DonutSkin): Boolean {
    val current = getOrCreateEntity()
    val unlocked =
      current.unlockedSkinsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
    if (unlocked.contains(skin.id)) {
      dao.upsertProgress(current.copy(equippedSkinId = skin.id))
      return true
    }
    if (current.coins < skin.price) return false
    unlocked.add(skin.id)
    dao.upsertProgress(
      current.copy(
        coins = current.coins - skin.price,
        unlockedSkinsCsv = unlocked.joinToString(","),
        equippedSkinId = skin.id,
      )
    )
    return true
  }

  suspend fun purchaseUpgrade(type: UpgradeType): Boolean {
    val current = getOrCreateEntity()
    val currentLevel =
      when (type) {
        UpgradeType.JUMP_POWER -> current.jumpLevel
        UpgradeType.DOUBLE_JUMP -> current.doubleJumpLevel
        UpgradeType.COIN_MAGNET -> current.magnetLevel
        UpgradeType.EXTRA_HEARTS -> current.heartLevel
        UpgradeType.COIN_MULTIPLIER -> current.coinMultiplierLevel
      }
    val cost = type.nextCost(currentLevel) ?: return false
    if (current.coins < cost) return false

    val nextLevel = currentLevel + 1
    val updated =
      when (type) {
        UpgradeType.JUMP_POWER -> current.copy(coins = current.coins - cost, jumpLevel = nextLevel)
        UpgradeType.DOUBLE_JUMP ->
          current.copy(coins = current.coins - cost, doubleJumpLevel = nextLevel)
        UpgradeType.COIN_MAGNET ->
          current.copy(coins = current.coins - cost, magnetLevel = nextLevel)
        UpgradeType.EXTRA_HEARTS ->
          current.copy(coins = current.coins - cost, heartLevel = nextLevel)
        UpgradeType.COIN_MULTIPLIER ->
          current.copy(coins = current.coins - cost, coinMultiplierLevel = nextLevel)
      }
    dao.upsertProgress(updated)
    return true
  }

  suspend fun toggleSound() {
    val current = getOrCreateEntity()
    dao.upsertProgress(current.copy(soundEnabled = !current.soundEnabled))
  }
}
