package com.example.data

import com.example.model.DonutSkin
import com.example.model.GameCatalog
import com.example.model.LeaderboardEntry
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
        entity.toDomain()
      }
    }

  val levelRecordsFlow: Flow<Map<Int, LevelRecord>> =
    dao.observeLevelRecords().map { list ->
      list.associate { it.levelId to LevelRecord(it.levelId, it.completed, it.stars, it.bestScore) }
    }

  val leaderboardFlow: Flow<List<LeaderboardEntry>> =
    dao.observeLeaderboard().map { list ->
      list.map { entity ->
        LeaderboardEntry(
          id = entity.id,
          displayName = entity.displayName,
          skinId = entity.skinId,
          score = entity.score,
          distanceMeters = entity.distanceMeters,
          coinsEarned = entity.coinsEarned,
          starsEarned = entity.starsEarned,
          levelId = entity.levelId,
          modeLabel = entity.modeLabel,
          achievedAtMillis = entity.achievedAtMillis,
        )
      }
    }

  private suspend fun getOrCreateEntity(): PlayerProgressEntity {
    val existing = dao.getProgressOnce()
    if (existing != null) return existing
    val initial = PlayerProgressEntity()
    dao.upsertProgress(initial)
    return initial
  }

  suspend fun ensureInitialized() {
    val entity = getOrCreateEntity()
    if (dao.getLeaderboardCount() == 0) {
      val now = System.currentTimeMillis()
      if (entity.bestEndlessScore > 0 || entity.bestEndlessDistance > 0) {
        dao.insertLeaderboardEntry(
          LeaderboardEntryEntity(
            displayName = entity.displayName.ifBlank { "Lukrowy Pączek" },
            skinId = entity.equippedSkinId,
            score = entity.bestEndlessScore,
            distanceMeters = entity.bestEndlessDistance,
            coinsEarned = 0,
            starsEarned = 0,
            levelId = 0,
            modeLabel = "Tryb Nieskończony",
            achievedAtMillis = now,
          )
        )
      }
      val levelRecords = dao.getAllLevelRecordsOnce()
      for (rec in levelRecords) {
        if (rec.bestScore > 0) {
          dao.insertLeaderboardEntry(
            LeaderboardEntryEntity(
              displayName = entity.displayName.ifBlank { "Lukrowy Pączek" },
              skinId = entity.equippedSkinId,
              score = rec.bestScore,
              distanceMeters = GameCatalog.getLevel(rec.levelId).targetDistanceMeters,
              coinsEarned = 0,
              starsEarned = rec.stars,
              levelId = rec.levelId,
              modeLabel = GameCatalog.getLevel(rec.levelId).name,
              achievedAtMillis = now,
            )
          )
        }
      }
    }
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
    val safeCoins = earnedCoins.coerceAtLeast(0)
    val safeScore = score.coerceAtLeast(0)
    val safeDistance = distanceMeters.coerceAtLeast(0)
    val updatedCoins = current.coins + safeCoins
    val updatedTotalCoins = current.totalCoinsCollected + safeCoins

    if (levelId == 0) {
      dao.upsertProgress(
        current.copy(
          coins = updatedCoins,
          totalCoinsCollected = updatedTotalCoins,
          bestEndlessScore = maxOf(current.bestEndlessScore, safeScore),
          bestEndlessDistance = maxOf(current.bestEndlessDistance, safeDistance),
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
          bestScore = maxOf(existingRecord?.bestScore ?: 0, safeScore),
        )
      )
    }

    if (safeScore > 0 || safeDistance > 0 || safeCoins > 0) {
      val modeLabel =
        if (levelId == 0) "Tryb Nieskończony"
        else "Poziom $levelId: ${GameCatalog.getLevel(levelId).name}"
      dao.insertLeaderboardEntry(
        LeaderboardEntryEntity(
          displayName = current.displayName.ifBlank { "Lukrowy Pączek" },
          skinId = current.equippedSkinId,
          score = safeScore,
          distanceMeters = safeDistance,
          coinsEarned = safeCoins,
          starsEarned = if (levelId == 0) 0 else stars.coerceIn(0, 3),
          levelId = levelId,
          modeLabel = modeLabel,
          achievedAtMillis = System.currentTimeMillis(),
        )
      )
    }
  }

  suspend fun clearLeaderboard() {
    dao.clearLeaderboard()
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

  suspend fun updateControlSettings(
    leftHandedControls: Boolean? = null,
    tapToJump: Boolean? = null,
    soundEnabled: Boolean? = null,
    displayName: String? = null,
  ) {
    val current = getOrCreateEntity()
    dao.upsertProgress(
      current.copy(
        leftHandedControls = leftHandedControls ?: current.leftHandedControls,
        tapToJump = tapToJump ?: current.tapToJump,
        soundEnabled = soundEnabled ?: current.soundEnabled,
        displayName = displayName?.trim()?.take(40)?.ifBlank { current.displayName } ?: current.displayName,
      )
    )
  }

  private fun PlayerProgressEntity.toDomain(): PlayerProgress =
    PlayerProgress(
      displayName = displayName.ifBlank { "Lukrowy Pączek" },
      coins = coins,
      bestEndlessScore = bestEndlessScore,
      bestEndlessDistance = bestEndlessDistance,
      totalCoinsCollected = totalCoinsCollected,
      highestUnlockedLevel = highestUnlockedLevel.coerceAtLeast(1),
      unlockedSkins =
        unlockedSkinsCsv
          .split(",")
          .map { it.trim() }
          .filter { it.isNotEmpty() }
          .toSet()
          .ifEmpty { setOf(DonutSkin.STRAWBERRY.id) },
      equippedSkinId = equippedSkinId,
      jumpLevel = jumpLevel,
      doubleJumpLevel = doubleJumpLevel,
      magnetLevel = magnetLevel,
      heartLevel = heartLevel,
      coinMultiplierLevel = coinMultiplierLevel,
      soundEnabled = soundEnabled,
      leftHandedControls = leftHandedControls,
      tapToJump = tapToJump,
    )
}
