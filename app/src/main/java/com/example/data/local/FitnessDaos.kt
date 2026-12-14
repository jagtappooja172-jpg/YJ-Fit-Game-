package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StepDao {
    @Query("SELECT * FROM daily_steps WHERE dateKey = :dateKey LIMIT 1")
    fun observeDay(dateKey: String): Flow<DailyStepEntity?>

    @Query("SELECT * FROM daily_steps WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getDay(dateKey: String): DailyStepEntity?

    @Query("SELECT * FROM daily_steps ORDER BY dateKey DESC LIMIT :limit")
    fun observeRecentDays(limit: Int): Flow<List<DailyStepEntity>>

    @Query("SELECT * FROM daily_steps ORDER BY dateKey ASC")
    suspend fun getAllDays(): List<DailyStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDay(entity: DailyStepEntity)

    @Query("DELETE FROM daily_steps")
    suspend fun clearAll()
}

@Dao
interface HeartRateDao {
    @Query("SELECT * FROM heart_rate_records ORDER BY timestampMillis DESC LIMIT 50")
    fun observeRecent(): Flow<List<HeartRateEntity>>

    @Query("SELECT * FROM heart_rate_records ORDER BY timestampMillis DESC LIMIT 1")
    fun observeLatest(): Flow<HeartRateEntity?>

    @Query("SELECT * FROM heart_rate_records ORDER BY timestampMillis ASC")
    suspend fun getAll(): List<HeartRateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: HeartRateEntity)

    @Query("DELETE FROM heart_rate_records")
    suspend fun clearAll()
}

@Dao
interface StressDao {
    @Query("SELECT * FROM stress_entries ORDER BY timestampMillis DESC LIMIT 60")
    fun observeRecent(): Flow<List<StressEntryEntity>>

    @Query("SELECT * FROM stress_entries ORDER BY timestampMillis DESC LIMIT 1")
    fun observeLatest(): Flow<StressEntryEntity?>

    @Query("SELECT * FROM stress_entries ORDER BY timestampMillis ASC")
    suspend fun getAll(): List<StressEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: StressEntryEntity)

    @Query("DELETE FROM stress_entries")
    suspend fun clearAll()
}

@Dao
interface EnergyDao {
    @Query("SELECT * FROM energy_entries ORDER BY timestampMillis DESC LIMIT 60")
    fun observeRecent(): Flow<List<EnergyEntryEntity>>

    @Query("SELECT * FROM energy_entries ORDER BY timestampMillis DESC LIMIT 1")
    fun observeLatest(): Flow<EnergyEntryEntity?>

    @Query("SELECT * FROM energy_entries ORDER BY timestampMillis ASC")
    suspend fun getAll(): List<EnergyEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: EnergyEntryEntity)

    @Query("DELETE FROM energy_entries")
    suspend fun clearAll()
}

@Dao
interface MissionClaimDao {
    @Query("SELECT * FROM mission_claims ORDER BY claimedAtMillis DESC")
    fun observeAllClaims(): Flow<List<MissionClaimEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM mission_claims WHERE missionKey = :key)")
    suspend fun isClaimed(key: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertClaim(claim: MissionClaimEntity): Long

    @Query("DELETE FROM mission_claims")
    suspend fun clearAll()
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workouts ORDER BY startTimeMillis DESC LIMIT 100")
    fun observeRecent(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workouts ORDER BY startTimeMillis ASC")
    suspend fun getAll(): List<WorkoutSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: WorkoutSessionEntity)

    @Query("DELETE FROM workouts")
    suspend fun clearAll()
}
