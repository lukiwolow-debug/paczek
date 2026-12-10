package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "player_progress")
data class PlayerProgressEntity(
  @PrimaryKey val id: Int = 1,
  val coins: Int = 0,
  val bestEndlessScore: Int = 0,
  val bestEndlessDistance: Int = 0,
  val totalCoinsCollected: Int = 0,
  val highestUnlockedLevel: Int = 1,
  val unlockedSkinsCsv: String = "strawberry",
  val equippedSkinId: String = "strawberry",
  val jumpLevel: Int = 0,
  val doubleJumpLevel: Int = 1,
  val magnetLevel: Int = 0,
  val heartLevel: Int = 0,
  val coinMultiplierLevel: Int = 0,
  val soundEnabled: Boolean = true,
)

@Entity(tableName = "level_records")
data class LevelRecordEntity(
  @PrimaryKey val levelId: Int,
  val completed: Boolean = false,
  val stars: Int = 0,
  val bestScore: Int = 0,
)

@Dao
interface ProgressDao {
  @Query("SELECT * FROM player_progress WHERE id = 1")
  fun observeProgress(): Flow<PlayerProgressEntity?>

  @Query("SELECT * FROM player_progress WHERE id = 1")
  suspend fun getProgressOnce(): PlayerProgressEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProgress(entity: PlayerProgressEntity)

  @Query("SELECT * FROM level_records ORDER BY levelId ASC")
  fun observeLevelRecords(): Flow<List<LevelRecordEntity>>

  @Query("SELECT * FROM level_records WHERE levelId = :levelId")
  suspend fun getLevelRecord(levelId: Int): LevelRecordEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLevelRecord(record: LevelRecordEntity)
}

@Database(
  entities = [PlayerProgressEntity::class, LevelRecordEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class PaczekDatabase : RoomDatabase() {
  abstract fun progressDao(): ProgressDao

  companion object {
    @Volatile private var INSTANCE: PaczekDatabase? = null

    fun getInstance(context: Context): PaczekDatabase =
      INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                PaczekDatabase::class.java,
                "paczek_jump_db",
              )
              .build()
              .also { INSTANCE = it }
        }
  }
}
