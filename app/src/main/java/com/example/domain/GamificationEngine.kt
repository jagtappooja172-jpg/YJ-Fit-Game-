package com.example.domain

import com.example.data.local.DailyStepEntity
import com.example.data.local.EnergyEntryEntity
import com.example.data.local.HeartRateEntity
import com.example.data.local.MissionClaimEntity
import com.example.data.local.StressEntryEntity
import com.example.data.local.WorkoutSessionEntity
import kotlin.math.roundToInt

enum class WorkoutActivityType(
    val id: String,
    val label: String,
    val metValue: Double,
    val strideFactor: Double
) {
    WALKING("WALKING", "Walking", 3.5, 0.415),
    RUNNING("RUNNING", "Running", 8.3, 0.52),
    CYCLING("CYCLING", "Cycling", 6.8, 0.0);

    companion object {
        fun fromId(raw: String): WorkoutActivityType =
            entries.firstOrNull { it.id == raw } ?: WALKING
    }
}

data class LevelProgress(
    val level: Int,
    val title: String,
    val totalXp: Int,
    val xpIntoLevel: Int,
    val xpNeededForNextLevel: Int,
    val progressFraction: Float
)

data class MissionItem(
    val id: String,
    val title: String,
    val description: String,
    val xpReward: Int,
    val progressText: String,
    val progressFraction: Float,
    val isCompleted: Boolean,
    val isClaimed: Boolean,
    val isWeekly: Boolean
)

data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progressHint: String
)

data class DivisionStanding(
    val rank: Int,
    val divisionName: String,
    val minWeeklySteps: Long,
    val isCurrentUserTier: Boolean
)

data class RewardHistoryItem(
    val key: String,
    val title: String,
    val xpAwarded: Int,
    val claimedAtMillis: Long
)

data class FitnessMilestone(
    val id: String,
    val title: String,
    val currentLabel: String,
    val targetLabel: String,
    val progressFraction: Float,
    val tierReached: Int
)

object GamificationEngine {

    private val levelTitles = listOf(
        "Novice",
        "Pacer",
        "Strider",
        "Cadence",
        "Vanguard",
        "Apex",
        "Emerald Legend"
    )

    fun calculateLevel(totalXp: Int): LevelProgress {
        var remaining = totalXp.coerceAtLeast(0)
        var level = 1
        var threshold = xpForLevel(level)
        while (remaining >= threshold) {
            remaining -= threshold
            level++
            threshold = xpForLevel(level)
        }
        val title = levelTitles.getOrElse(level - 1) { "Emerald Legend $level" }
        return LevelProgress(
            level = level,
            title = title,
            totalXp = totalXp,
            xpIntoLevel = remaining,
            xpNeededForNextLevel = threshold,
            progressFraction = (remaining.toFloat() / threshold.toFloat()).coerceIn(0f, 1f)
        )
    }

    private fun xpForLevel(level: Int): Int = 250 + (level - 1) * 150

    fun estimateDistanceKm(steps: Long, heightCm: Int): Double {
        val strideMeters = (heightCm.coerceIn(100, 240) * 0.415) / 100.0
        return (steps * strideMeters) / 1000.0
    }

    fun estimateWorkoutDistanceKm(
        type: WorkoutActivityType,
        steps: Long,
        heightCm: Int,
        manualDistanceKm: Double? = null
    ): Double {
        if (type == WorkoutActivityType.CYCLING) {
            return (manualDistanceKm ?: 0.0).coerceAtLeast(0.0)
        }
        val strideMeters = (heightCm.coerceIn(100, 240) * type.strideFactor) / 100.0
        return (steps.coerceAtLeast(0L) * strideMeters) / 1000.0
    }

    fun estimateCaloriesKcal(steps: Long, weightKg: Float): Double {
        val factor = (weightKg.coerceIn(30f, 250f) / 70.0)
        return steps * 0.04 * factor
    }

    fun estimateWorkoutCaloriesKcal(
        type: WorkoutActivityType,
        durationSeconds: Long,
        steps: Long,
        weightKg: Float
    ): Double {
        val hours = durationSeconds.coerceAtLeast(0L) / 3600.0
        val metKcal = type.metValue * weightKg.coerceIn(30f, 250f) * hours
        val stepKcal = if (type != WorkoutActivityType.CYCLING) {
            estimateCaloriesKcal(steps, weightKg)
        } else 0.0
        return maxOf(metKcal, stepKcal)
    }

    fun estimateActiveMinutes(todaySteps: Long, todayWorkoutSeconds: Long): Int {
        val stepMinutes = (todaySteps / 100L).toInt()
        val workoutMinutes = (todayWorkoutSeconds / 60L).toInt()
        return maxOf(stepMinutes, workoutMinutes).coerceAtLeast(0)
    }

    fun calculateDailyFitnessScore(
        todaySteps: Long,
        dailyGoal: Int,
        todayActiveMinutes: Int,
        activeMinutesGoal: Int,
        hasTodayStress: Boolean,
        hasTodayEnergy: Boolean
    ): Int {
        val stepScore = if (dailyGoal > 0) {
            ((todaySteps.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f) * 60f)
        } else 0f
        val activeScore = if (activeMinutesGoal > 0) {
            ((todayActiveMinutes.toFloat() / activeMinutesGoal.toFloat()).coerceIn(0f, 1f) * 20f)
        } else 0f
        val wellnessScore = (if (hasTodayStress) 10f else 0f) + (if (hasTodayEnergy) 10f else 0f)
        return (stepScore + activeScore + wellnessScore).roundToInt().coerceIn(0, 100)
    }

    fun buildMissions(
        todayKey: String,
        weekKey: String,
        todaySteps: Long,
        dailyGoal: Int,
        weeklySteps: Long,
        hasTodayStress: Boolean,
        hasTodayEnergy: Boolean,
        wellnessDaysThisWeek: Int,
        claimedKeys: Set<String>,
        todayWorkoutMinutes: Int = 0,
        weeklyWorkoutCount: Int = 0
    ): List<MissionItem> {
        val halfGoal = (dailyGoal / 2).coerceAtLeast(500)
        val halfKey = "$todayKey:half_goal"
        val fullKey = "$todayKey:full_goal"
        val checkInKey = "$todayKey:wellness_checkin"
        val dailyWorkoutKey = "$todayKey:daily_workout_15m"
        val weeklyStepsKey = "$weekKey:weekly_40k"
        val weeklyWellnessKey = "$weekKey:weekly_5_checkins"
        val weeklyWorkoutsKey = "$weekKey:weekly_3_workouts"

        val checkInProgress = (if (hasTodayStress) 1 else 0) + (if (hasTodayEnergy) 1 else 0)

        return listOf(
            MissionItem(
                id = halfKey,
                title = "Momentum Builder",
                description = "Reach 50% of your daily step goal ($halfGoal steps)",
                xpReward = 100,
                progressText = "${todaySteps.coerceAtMost(halfGoal.toLong())} / $halfGoal",
                progressFraction = (todaySteps.toFloat() / halfGoal.toFloat()).coerceIn(0f, 1f),
                isCompleted = todaySteps >= halfGoal,
                isClaimed = halfKey in claimedKeys,
                isWeekly = false
            ),
            MissionItem(
                id = fullKey,
                title = "Daily Goal Finisher",
                description = "Complete your $dailyGoal step target today",
                xpReward = 250,
                progressText = "${todaySteps.coerceAtMost(dailyGoal.toLong())} / $dailyGoal",
                progressFraction = (todaySteps.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f),
                isCompleted = todaySteps >= dailyGoal,
                isClaimed = fullKey in claimedKeys,
                isWeekly = false
            ),
            MissionItem(
                id = dailyWorkoutKey,
                title = "Active Session",
                description = "Log 15+ minutes in a tracked workout today",
                xpReward = 150,
                progressText = "${todayWorkoutMinutes.coerceAtMost(15)} / 15 min",
                progressFraction = (todayWorkoutMinutes / 15f).coerceIn(0f, 1f),
                isCompleted = todayWorkoutMinutes >= 15,
                isClaimed = dailyWorkoutKey in claimedKeys,
                isWeekly = false
            ),
            MissionItem(
                id = checkInKey,
                title = "Mind & Energy Check-In",
                description = "Record both Stress and Energy check-ins today",
                xpReward = 120,
                progressText = "$checkInProgress / 2 logs",
                progressFraction = checkInProgress / 2f,
                isCompleted = checkInProgress == 2,
                isClaimed = checkInKey in claimedKeys,
                isWeekly = false
            ),
            MissionItem(
                id = weeklyStepsKey,
                title = "Weekly Endurance",
                description = "Walk 40,000 cumulative steps over the last 7 days",
                xpReward = 500,
                progressText = "${weeklySteps.coerceAtMost(40_000L)} / 40,000",
                progressFraction = (weeklySteps.toFloat() / 40_000f).coerceIn(0f, 1f),
                isCompleted = weeklySteps >= 40_000L,
                isClaimed = weeklyStepsKey in claimedKeys,
                isWeekly = true
            ),
            MissionItem(
                id = weeklyWorkoutsKey,
                title = "Triple Training",
                description = "Finish 3 workout sessions this week",
                xpReward = 400,
                progressText = "${weeklyWorkoutCount.coerceAtMost(3)} / 3 sessions",
                progressFraction = (weeklyWorkoutCount / 3f).coerceIn(0f, 1f),
                isCompleted = weeklyWorkoutCount >= 3,
                isClaimed = weeklyWorkoutsKey in claimedKeys,
                isWeekly = true
            ),
            MissionItem(
                id = weeklyWellnessKey,
                title = "Consistency Architect",
                description = "Log wellness reflections on 5 days this week",
                xpReward = 350,
                progressText = "${wellnessDaysThisWeek.coerceAtMost(5)} / 5 days",
                progressFraction = (wellnessDaysThisWeek / 5f).coerceIn(0f, 1f),
                isCompleted = wellnessDaysThisWeek >= 5,
                isClaimed = weeklyWellnessKey in claimedKeys,
                isWeekly = true
            )
        )
    }

    fun evaluateBadges(
        allDays: List<DailyStepEntity>,
        heartRateLogs: List<HeartRateEntity>,
        stressLogs: List<StressEntryEntity>,
        energyLogs: List<EnergyEntryEntity>,
        longestStreak: Int,
        totalXp: Int,
        workouts: List<WorkoutSessionEntity> = emptyList()
    ): List<AchievementBadge> {
        val maxDaySteps = allDays.maxOfOrNull { it.steps } ?: 0L
        val lifetimeSteps = allDays.sumOf { it.steps }
        val goalsCompleted = allDays.count { it.steps >= it.goalSteps }

        return listOf(
            AchievementBadge(
                id = "first_steps",
                title = "First Stride",
                description = "Record at least 1,000 steps in a single day",
                unlocked = maxDaySteps >= 1_000L,
                progressHint = "${maxDaySteps.coerceAtMost(1_000L)} / 1,000 steps"
            ),
            AchievementBadge(
                id = "goal_8k",
                title = "Daily Finisher",
                description = "Hit your daily step goal for the first time",
                unlocked = goalsCompleted >= 1,
                progressHint = "$goalsCompleted goal days"
            ),
            AchievementBadge(
                id = "first_workout",
                title = "Session Starter",
                description = "Complete your first tracked Walking, Running, or Cycling workout",
                unlocked = workouts.isNotEmpty(),
                progressHint = "${workouts.size.coerceAtMost(1)} / 1 workout"
            ),
            AchievementBadge(
                id = "workout_10",
                title = "Arena Regular",
                description = "Complete 10 tracked workout sessions",
                unlocked = workouts.size >= 10,
                progressHint = "${workouts.size.coerceAtMost(10)} / 10 workouts"
            ),
            AchievementBadge(
                id = "streak_3",
                title = "3-Day Rhythm",
                description = "Meet your daily step goal 3 days in a row",
                unlocked = longestStreak >= 3,
                progressHint = "${longestStreak.coerceAtMost(3)} / 3 days"
            ),
            AchievementBadge(
                id = "streak_7",
                title = "Emerald Iron",
                description = "Maintain a 7-day walking goal streak",
                unlocked = longestStreak >= 7,
                progressHint = "${longestStreak.coerceAtMost(7)} / 7 days"
            ),
            AchievementBadge(
                id = "heart_sync",
                title = "Pulse Synced",
                description = "Capture a real reading from a BLE heart-rate monitor",
                unlocked = heartRateLogs.isNotEmpty(),
                progressHint = "${heartRateLogs.size} BPM logs"
            ),
            AchievementBadge(
                id = "stress_aware",
                title = "Mindful Observer",
                description = "Record 5 manual stress check-ins",
                unlocked = stressLogs.size >= 5,
                progressHint = "${stressLogs.size.coerceAtMost(5)} / 5 entries"
            ),
            AchievementBadge(
                id = "energy_tracker",
                title = "Energy Architect",
                description = "Record 5 daily energy check-ins",
                unlocked = energyLogs.size >= 5,
                progressHint = "${energyLogs.size.coerceAtMost(5)} / 5 entries"
            ),
            AchievementBadge(
                id = "lifetime_50k",
                title = "50K Milestone",
                description = "Accumulate 50,000 lifetime steps",
                unlocked = lifetimeSteps >= 50_000L || totalXp >= 1500,
                progressHint = "${lifetimeSteps.coerceAtMost(50_000L)} / 50,000 steps"
            )
        )
    }

    fun buildMilestones(
        allDays: List<DailyStepEntity>,
        workouts: List<WorkoutSessionEntity>,
        longestStreak: Int
    ): List<FitnessMilestone> {
        val lifetimeSteps = allDays.sumOf { it.steps }
        val stepTargets = listOf(10_000L, 50_000L, 100_000L, 250_000L, 500_000L)
        val nextStepTarget = stepTargets.firstOrNull { lifetimeSteps < it } ?: stepTargets.last()
        val stepTier = stepTargets.count { lifetimeSteps >= it }

        val lifetimeDist = allDays.sumOf { it.distanceKm } +
            workouts.filter { it.activityType == WorkoutActivityType.CYCLING.id }.sumOf { it.distanceKm }
        val distTargets = listOf(10.0, 50.0, 100.0, 250.0)
        val nextDistTarget = distTargets.firstOrNull { lifetimeDist < it } ?: distTargets.last()
        val distTier = distTargets.count { lifetimeDist >= it }

        val totalWorkoutMins = (workouts.sumOf { it.durationSeconds } / 60L).toInt()
        val workoutMinTargets = listOf(30, 120, 300, 600)
        val nextMinTarget = workoutMinTargets.firstOrNull { totalWorkoutMins < it } ?: workoutMinTargets.last()
        val minTier = workoutMinTargets.count { totalWorkoutMins >= it }

        val streakTargets = listOf(3, 7, 14, 30)
        val nextStreakTarget = streakTargets.firstOrNull { longestStreak < it } ?: streakTargets.last()
        val streakTier = streakTargets.count { longestStreak >= it }

        return listOf(
            FitnessMilestone(
                id = "ms_steps",
                title = "Lifetime Steps",
                currentLabel = "%,d".format(lifetimeSteps),
                targetLabel = "%,d steps".format(nextStepTarget),
                progressFraction = (lifetimeSteps.toFloat() / nextStepTarget.toFloat()).coerceIn(0f, 1f),
                tierReached = stepTier
            ),
            FitnessMilestone(
                id = "ms_dist",
                title = "Distance Covered",
                currentLabel = String.format(java.util.Locale.getDefault(), "%.1f km", lifetimeDist),
                targetLabel = String.format(java.util.Locale.getDefault(), "%.0f km", nextDistTarget),
                progressFraction = (lifetimeDist / nextDistTarget).toFloat().coerceIn(0f, 1f),
                tierReached = distTier
            ),
            FitnessMilestone(
                id = "ms_workouts",
                title = "Tracked Training Time",
                currentLabel = "$totalWorkoutMins min",
                targetLabel = "$nextMinTarget min",
                progressFraction = (totalWorkoutMins.toFloat() / nextMinTarget.toFloat()).coerceIn(0f, 1f),
                tierReached = minTier
            ),
            FitnessMilestone(
                id = "ms_streak",
                title = "Best Goal Streak",
                currentLabel = "$longestStreak days",
                targetLabel = "$nextStreakTarget days",
                progressFraction = (longestStreak.toFloat() / nextStreakTarget.toFloat()).coerceIn(0f, 1f),
                tierReached = streakTier
            )
        )
    }

    fun buildRewardHistory(claims: List<MissionClaimEntity>): List<RewardHistoryItem> {
        return claims.map { claim ->
            RewardHistoryItem(
                key = claim.missionKey,
                title = formatMissionTitle(claim.missionKey),
                xpAwarded = claim.xpAwarded,
                claimedAtMillis = claim.claimedAtMillis
            )
        }
    }

    private fun formatMissionTitle(missionKey: String): String {
        val parts = missionKey.split(":")
        val prefix = parts.getOrNull(0) ?: ""
        val suffix = parts.getOrNull(1) ?: missionKey
        val label = when {
            suffix == "half_goal" -> "Momentum Builder"
            suffix == "full_goal" -> "Daily Goal Finisher"
            suffix == "wellness_checkin" -> "Mind & Energy Check-In"
            suffix == "daily_workout_15m" -> "Active Session"
            suffix == "weekly_40k" -> "Weekly Endurance"
            suffix == "weekly_5_checkins" -> "Consistency Architect"
            suffix == "weekly_3_workouts" -> "Triple Training"
            suffix == "streak_bonus" -> "3+ Day Streak Bonus"
            suffix.startsWith("workout_") -> "Workout Completion Bonus"
            else -> suffix.replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
        return if (prefix.isNotBlank() && prefix != suffix) "$label ($prefix)" else label
    }

    fun generateWellnessSuggestion(
        energyLevel: Int,
        latestStressLevel: Int?,
        todaySteps: Long,
        dailyGoal: Int
    ): String {
        val stepRatio = if (dailyGoal > 0) todaySteps.toFloat() / dailyGoal else 0f
        return when {
            energyLevel <= 30 && (latestStressLevel ?: 0) >= 7 ->
                "Low energy paired with high self-reported stress. Prioritize hydration, 5 minutes of slow nasal breathing, and light rest."
            energyLevel <= 40 ->
                "Energy is running low. Take a 10-minute screen break, drink water, and step outdoors for gentle daylight."
            (latestStressLevel ?: 0) >= 7 ->
                "Stress feels elevated. Try a steady 10-minute walk at an easy pace to decompress without overexertion."
            stepRatio < 0.35f && energyLevel >= 60 ->
                "Strong energy reserves available. A brisk 15-minute walk can add ~1,500 steps and momentum toward today's goal."
            stepRatio >= 1.0f ->
                "Daily step goal achieved. Cool down with gentle calf and hip stretching and wind down early tonight."
            else ->
                "Steady balance today. Keep moving with short 5-minute walking breaks every hour and stay hydrated."
        }
    }

    fun buildDivisionStandings(weeklySteps: Long): List<DivisionStanding> {
        val tiers = listOf(
            "Emerald Apex" to 56_000L,
            "Platinum Strider" to 40_000L,
            "Titanium Pacer" to 25_000L,
            "Graphite Walker" to 10_000L,
            "Starter Tier" to 0L
        )
        val matchedIndex = tiers.indexOfFirst { weeklySteps >= it.second }.let { if (it == -1) tiers.lastIndex else it }
        return tiers.mapIndexed { idx, (name, minSteps) ->
            DivisionStanding(
                rank = idx + 1,
                divisionName = name,
                minWeeklySteps = minSteps,
                isCurrentUserTier = idx == matchedIndex
            )
        }
    }
}
