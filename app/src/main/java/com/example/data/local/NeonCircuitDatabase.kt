package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "player_profiles")
data class PlayerProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val displayName: String,
    val avatarId: Int,
    val totalScore: Long,
    val highestLevel: Int,
    val circuitsSolved: Int,
    val rankTitle: String,
    val relaxLevel: Int,
    val challengeLevel: Int,
    val timeAttackBestScore: Long,
    val isActive: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "score_records",
    foreignKeys = [
        ForeignKey(
            entity = PlayerProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index("recordedAt")]
)
data class ScoreRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val playerName: String,
    val avatarId: Int,
    val mode: String,
    val level: Int,
    val scoreEarned: Long,
    val moves: Int,
    val elapsedSeconds: Int,
    val bonusNodesPowered: Int,
    val recordedAt: Long
)

@Dao
interface NeonCircuitDao {

    @Query("SELECT * FROM player_profiles WHERE isActive = 1 LIMIT 1")
    fun observeActiveProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profiles ORDER BY totalScore DESC, highestLevel DESC, updatedAt ASC LIMIT 20")
    fun observeTopProfiles(): Flow<List<PlayerProfileEntity>>

    @Query("SELECT * FROM score_records ORDER BY recordedAt DESC LIMIT 20")
    fun observeRecentScores(): Flow<List<ScoreRecordEntity>>

    @Query("SELECT * FROM player_profiles ORDER BY id ASC")
    suspend fun getAllProfilesSnapshot(): List<PlayerProfileEntity>

    @Query("SELECT * FROM player_profiles WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveProfileSnapshot(): PlayerProfileEntity?

    @Query("SELECT * FROM player_profiles WHERE id = :id LIMIT 1")
    suspend fun getProfileById(id: Long): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: PlayerProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: PlayerProfileEntity)

    @Query("UPDATE player_profiles SET isActive = 0")
    suspend fun deactivateAllProfiles()

    @Query("UPDATE player_profiles SET isActive = 1 WHERE id = :profileId")
    suspend fun activateProfileById(profileId: Long)

    @Transaction
    suspend fun switchActiveProfile(profileId: Long) {
        deactivateAllProfiles()
        activateProfileById(profileId)
    }

    @Query("DELETE FROM player_profiles WHERE id = :profileId")
    suspend fun deleteProfileById(profileId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScoreRecord(record: ScoreRecordEntity): Long

    @Query("DELETE FROM score_records WHERE profileId = :profileId")
    suspend fun deleteRecordsForProfile(profileId: Long)
}

@Database(
    entities = [PlayerProfileEntity::class, ScoreRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NeonCircuitDatabase : RoomDatabase() {
    abstract fun neonCircuitDao(): NeonCircuitDao

    companion object {
        @Volatile
        private var INSTANCE: NeonCircuitDatabase? = null

        fun getInstance(context: Context): NeonCircuitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NeonCircuitDatabase::class.java,
                    "neon_circuit_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
