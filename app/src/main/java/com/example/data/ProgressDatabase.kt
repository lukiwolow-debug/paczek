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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "player_progress")
data class PlayerProgressEntity(
  @PrimaryKey val id: Int = 1,
  val displayName: String = "Lukrowy Pączek",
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
  val leftHandedControls: Boolean = false,
  val tapToJump: Boolean = false,
  val lastSyncedUid: String = "",
)

@Entity(tableName = "level_records")
data class LevelRecordEntity(
  @PrimaryKey val levelId: Int,
  val completed: Boolean = false,
  val stars: Int = 0,
  val bestScore: Int = 0,
)

@Entity(tableName = "leaderboard_entries")
data class LeaderboardEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val displayName: String,
  val skinId: String,
  val score: Int,
  val distanceMeters: Int,
  val coinsEarned: Int,
  val starsEarned: Int,
  val levelId: Int,
  val modeLabel: String,
  val achievedAtMillis: Long,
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

  @Query("SELECT * FROM level_records ORDER BY levelId ASC")
  suspend fun getAllLevelRecordsOnce(): List<LevelRecordEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLevelRecord(record: LevelRecordEntity)

  @Query("SELECT * FROM leaderboard_entries ORDER BY score DESC, achievedAtMillis DESC LIMIT 100")
  fun observeLeaderboard(): Flow<List<LeaderboardEntryEntity>>

  @Query("SELECT COUNT(*) FROM leaderboard_entries")
  suspend fun getLeaderboardCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLeaderboardEntry(entry: LeaderboardEntryEntity)

  @Query("DELETE FROM leaderboard_entries")
  suspend fun clearLeaderboard()
}

@Database(
  entities = [PlayerProgressEntity::class, LevelRecordEntity::class, LeaderboardEntryEntity::class],
  version = 3,
  exportSchema = false,
)
abstract class PaczekDatabase : RoomDatabase() {
  abstract fun progressDao(): ProgressDao

  companion object {
    @Volatile private var INSTANCE: PaczekDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE player_progress ADD COLUMN displayName TEXT NOT NULL DEFAULT 'Lukrowy Pączek'"
          )
          db.execSQL(
            "ALTER TABLE player_progress ADD COLUMN leftHandedControls INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL("ALTER TABLE player_progress ADD COLUMN tapToJump INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE player_progress ADD COLUMN lastSyncedUid TEXT NOT NULL DEFAULT ''")
        }
      }

    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `leaderboard_entries` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `displayName` TEXT NOT NULL,
              `skinId` TEXT NOT NULL,
              `score` INTEGER NOT NULL,
              `distanceMeters` INTEGER NOT NULL,
              `coinsEarned` INTEGER NOT NULL,
              `starsEarned` INTEGER NOT NULL,
              `levelId` INTEGER NOT NULL,
              `modeLabel` TEXT NOT NULL,
              `achievedAtMillis` INTEGER NOT NULL
            )
            """.trimIndent()
          )
        }
      }

    fun getInstance(context: Context): PaczekDatabase =
      INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                PaczekDatabase::class.java,
                "paczek_jump_db",
              )
              .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
              .build()
              .also { INSTANCE = it }
        }
  }
}
