package com.example

import com.example.data.local.DailyStepEntity
import com.example.data.local.HeartRateEntity
import com.example.data.local.MissionClaimEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.domain.GamificationEngine
import com.example.domain.WorkoutActivityType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GamificationEngineTest {

    @Test
    fun `level curve advances monotonically from Novice`() {
        val lvl1 = GamificationEngine.calculateLevel(0)
        assertEquals(1, lvl1.level)
        assertEquals("Novice", lvl1.title)

        val lvl2 = GamificationEngine.calculateLevel(250)
        assertEquals(2, lvl2.level)
        assertEquals("Pacer", lvl2.title)
        assertEquals(0, lvl2.xpIntoLevel)
    }

    @Test
    fun `missions track completion and claimed status`() {
        val missions = GamificationEngine.buildMissions(
            todayKey = "2026-12-13",
            weekKey = "2026-W50",
            todaySteps = 4500L,
            dailyGoal = 8000,
            weeklySteps = 42000L,
            hasTodayStress = true,
            hasTodayEnergy = false,
            wellnessDaysThisWeek = 3,
            claimedKeys = setOf("2026-12-13:half_goal"),
            todayWorkoutMinutes = 20,
            weeklyWorkoutCount = 3
        )

        val half = missions.first { it.id == "2026-12-13:half_goal" }
        assertTrue(half.isCompleted)
        assertTrue(half.isClaimed)

        val full = missions.first { it.id == "2026-12-13:full_goal" }
        assertFalse(full.isCompleted)

        val weekly = missions.first { it.id == "2026-W50:weekly_40k" }
        assertTrue(weekly.isCompleted)
        assertFalse(weekly.isClaimed)

        val dailyWorkout = missions.first { it.id == "2026-12-13:daily_workout_15m" }
        assertTrue(dailyWorkout.isCompleted)

        val weeklyWorkouts = missions.first { it.id == "2026-W50:weekly_3_workouts" }
        assertTrue(weeklyWorkouts.isCompleted)
    }

    @Test
    fun `badges unlock only from real logged telemetry`() {
        val badgesEmpty = GamificationEngine.evaluateBadges(
            allDays = emptyList(),
            heartRateLogs = emptyList(),
            stressLogs = emptyList(),
            energyLogs = emptyList(),
            longestStreak = 0,
            totalXp = 0
        )
        assertTrue(badgesEmpty.none { it.unlocked })

        val badgesEarned = GamificationEngine.evaluateBadges(
            allDays = listOf(DailyStepEntity("2026-12-13", 8200L, 8000, 5.8, 328.0, 1L)),
            heartRateLogs = listOf(HeartRateEntity(1L, 72, "Polar H10", "AA:BB", 1L)),
            stressLogs = emptyList(),
            energyLogs = emptyList(),
            longestStreak = 3,
            totalXp = 400,
            workouts = listOf(
                WorkoutSessionEntity(1L, WorkoutActivityType.RUNNING.id, 100L, 1000L, 900L, 1800L, 1.6, 145.0, 142)
            )
        )
        assertTrue(badgesEarned.first { it.id == "first_steps" }.unlocked)
        assertTrue(badgesEarned.first { it.id == "goal_8k" }.unlocked)
        assertTrue(badgesEarned.first { it.id == "streak_3" }.unlocked)
        assertTrue(badgesEarned.first { it.id == "heart_sync" }.unlocked)
        assertTrue(badgesEarned.first { it.id == "first_workout" }.unlocked)
    }

    @Test
    fun `daily fitness score and milestones reflect real recorded data`() {
        val zeroScore = GamificationEngine.calculateDailyFitnessScore(
            todaySteps = 0L,
            dailyGoal = 8000,
            todayActiveMinutes = 0,
            activeMinutesGoal = 30,
            hasTodayStress = false,
            hasTodayEnergy = false
        )
        assertEquals(0, zeroScore)

        val fullScore = GamificationEngine.calculateDailyFitnessScore(
            todaySteps = 8000L,
            dailyGoal = 8000,
            todayActiveMinutes = 30,
            activeMinutesGoal = 30,
            hasTodayStress = true,
            hasTodayEnergy = true
        )
        assertEquals(100, fullScore)

        val history = GamificationEngine.buildRewardHistory(
            listOf(MissionClaimEntity("2026-12-14:half_goal", 100, 1700000000000L))
        )
        assertEquals(1, history.size)
        assertEquals(100, history.first().xpAwarded)
        assertTrue(history.first().title.contains("Momentum Builder"))
    }
}
