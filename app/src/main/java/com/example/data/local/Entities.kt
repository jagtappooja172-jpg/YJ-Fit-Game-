package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_steps")
data class DailyStepEntity(
    @PrimaryKey val dateKey: String, // YYYY-MM-DD
    val steps: Long,
    val goalSteps: Int,
    val distanceKm: Double,
    val caloriesKcal: Double,
    val lastUpdatedMillis: Long
)

@Entity(tableName = "heart_rate_records")
data class HeartRateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bpm: Int,
    val deviceName: String,
    val deviceAddress: String,
    val timestampMillis: Long
)

@Entity(tableName = "stress_entries")
data class StressEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val level: Int, // 1..10 manual self-report
    val tag: String,
    val note: String,
    val timestampMillis: Long,
    val isManualEstimate: Boolean = true
)

@Entity(tableName = "energy_entries")
data class EnergyEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val level: Int, // 1..100
    val note: String,
    val suggestion: String,
    val timestampMillis: Long
)

@Entity(tableName = "mission_claims")
data class MissionClaimEntity(
    @PrimaryKey val missionKey: String, // e.g., "2026-12-13:half_goal"
    val xpAwarded: Int,
    val claimedAtMillis: Long
)

@Entity(tableName = "workouts")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val activityType: String, // WALKING, RUNNING, CYCLING
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationSeconds: Long,
    val steps: Long,
    val distanceKm: Double,
    val caloriesKcal: Double,
    val avgBpm: Int? = null
)
