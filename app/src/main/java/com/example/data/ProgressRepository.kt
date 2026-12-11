package com.example.data

import com.example.model.DonutSkin
import com.example.model.LevelRecord
import com.example.model.LevelRecordDoc
import com.example.model.PlayerProgress
import com.example.model.UpgradeType
import com.example.model.UserSaveDoc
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

  suspend fun getSnapshot(): Pair<PlayerProgress, Map<Int, LevelRecord>> {
    val entity = getOrCreateEntity()
    val records =
      dao.getAllLevelRecordsOnce().associate {
        it.levelId to LevelRecord(it.levelId, it.completed, it.stars, it.bestScore)
      }
    return entity.toDomain() to records
  }

  suspend fun getLastSyncedUid(): String = getOrCreateEntity().lastSyncedUid

  suspend fun setLastSyncedUid(uid: String) {
    val current = getOrCreateEntity()
    dao.upsertProgress(current.copy(lastSyncedUid = uid))
  }

  suspend fun resetLocalForAccountSwitch(newUid: String, defaultDisplayName: String) {
    dao.clearAllLevelRecords()
    dao.upsertProgress(
      PlayerProgressEntity(
        displayName = defaultDisplayName.take(40).ifBlank { "Lukrowy Pączek" },
        lastSyncedUid = newUid,
      )
    )
  }

  suspend fun applyCloudState(
    uid: String,
    cloudSave: UserSaveDoc,
    cloudRecords: List<LevelRecordDoc>,
  ): Pair<PlayerProgress, Map<Int, LevelRecord>> {
    val current = getOrCreateEntity()
    val sameAccount = current.lastSyncedUid.isBlank() || current.lastSyncedUid == uid

    val localSkins =
      if (sameAccount) {
        current.unlockedSkinsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
      } else {
        emptySet()
      }
    val mergedSkins =
      (cloudSave.unlockedSkins.filter { it.isNotBlank() }.toSet() + localSkins + DonutSkin.STRAWBERRY.id)

    val mergedEntity =
      if (sameAccount && current.totalCoinsCollected > cloudSave.totalCoinsCollected.toInt()) {
        // Offline progress is newer than cloud; preserve higher records and merge unlocks
        current.copy(
          displayName = cloudSave.displayName.ifBlank { current.displayName }.take(40),
          coins = maxOf(current.coins, cloudSave.coins.toInt().coerceAtLeast(0)),
          bestEndlessScore =
            maxOf(current.bestEndlessScore, cloudSave.bestEndlessScore.toInt().coerceAtLeast(0)),
          bestEndlessDistance =
            maxOf(
              current.bestEndlessDistance,
              cloudSave.bestEndlessDistance.toInt().coerceAtLeast(0),
            ),
          totalCoinsCollected =
            maxOf(current.totalCoinsCollected, cloudSave.totalCoinsCollected.toInt().coerceAtLeast(0)),
          highestUnlockedLevel =
            maxOf(
              current.highestUnlockedLevel,
              cloudSave.highestUnlockedLevel.toInt().coerceIn(1, 5),
            ),
          unlockedSkinsCsv = mergedSkins.joinToString(","),
          equippedSkinId =
            cloudSave.equippedSkinId.ifBlank { current.equippedSkinId },
          jumpLevel = maxOf(current.jumpLevel, cloudSave.jumpLevel.toInt().coerceIn(0, 5)),
          doubleJumpLevel =
            maxOf(current.doubleJumpLevel, cloudSave.doubleJumpLevel.toInt().coerceIn(0, 5)),
          magnetLevel = maxOf(current.magnetLevel, cloudSave.magnetLevel.toInt().coerceIn(0, 5)),
          heartLevel = maxOf(current.heartLevel, cloudSave.heartLevel.toInt().coerceIn(0, 5)),
          coinMultiplierLevel =
            maxOf(
              current.coinMultiplierLevel,
              cloudSave.coinMultiplierLevel.toInt().coerceIn(0, 5),
            ),
          soundEnabled = cloudSave.soundEnabled,
          leftHandedControls = cloudSave.leftHandedControls,
          tapToJump = cloudSave.tapToJump,
          lastSyncedUid = uid,
        )
      } else {
        PlayerProgressEntity(
          id = 1,
          displayName = cloudSave.displayName.ifBlank { "Lukrowy Pączek" }.take(40),
          coins = cloudSave.coins.toInt().coerceAtLeast(0),
          bestEndlessScore = cloudSave.bestEndlessScore.toInt().coerceAtLeast(0),
          bestEndlessDistance = cloudSave.bestEndlessDistance.toInt().coerceAtLeast(0),
          totalCoinsCollected = cloudSave.totalCoinsCollected.toInt().coerceAtLeast(0),
          highestUnlockedLevel = cloudSave.highestUnlockedLevel.toInt().coerceIn(1, 5),
          unlockedSkinsCsv = mergedSkins.joinToString(","),
          equippedSkinId = cloudSave.equippedSkinId.ifBlank { DonutSkin.STRAWBERRY.id },
          jumpLevel = cloudSave.jumpLevel.toInt().coerceIn(0, 5),
          doubleJumpLevel = cloudSave.doubleJumpLevel.toInt().coerceIn(0, 5),
          magnetLevel = cloudSave.magnetLevel.toInt().coerceIn(0, 5),
          heartLevel = cloudSave.heartLevel.toInt().coerceIn(0, 5),
          coinMultiplierLevel = cloudSave.coinMultiplierLevel.toInt().coerceIn(0, 5),
          soundEnabled = cloudSave.soundEnabled,
          leftHandedControls = cloudSave.leftHandedControls,
          tapToJump = cloudSave.tapToJump,
          lastSyncedUid = uid,
        )
      }
    dao.upsertProgress(mergedEntity)

    if (!sameAccount) {
      dao.clearAllLevelRecords()
    }
    for (doc in cloudRecords) {
      val lvl = doc.levelId.toInt()
      if (lvl in 1..5) {
        val localRec = if (sameAccount) dao.getLevelRecord(lvl) else null
        dao.upsertLevelRecord(
          LevelRecordEntity(
            levelId = lvl,
            completed = doc.completed || (localRec?.completed == true),
            stars = maxOf(doc.stars.toInt().coerceIn(0, 3), localRec?.stars ?: 0),
            bestScore = maxOf(doc.bestScore.toInt().coerceAtLeast(0), localRec?.bestScore ?: 0),
          )
        )
      }
    }

    return getSnapshot()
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
