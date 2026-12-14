package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.DailyStepEntity
import com.example.data.local.EnergyEntryEntity
import com.example.data.local.HeartRateEntity
import com.example.data.local.MissionClaimEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.StressEntryEntity
import com.example.data.local.UserPreferences
import com.example.data.local.WorkoutSessionEntity
import com.example.data.local.YjFitDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale

class FitnessRepository(
    private val context: Context,
    private val database: YjFitDatabase,
    val preferences: PreferencesRepository
) {
    private val stepDao = database.stepDao()
    private val heartRateDao = database.heartRateDao()
    private val stressDao = database.stressDao()
    private val energyDao = database.energyDao()
    private val missionClaimDao = database.missionClaimDao()
    private val workoutDao = database.workoutDao()

    fun observeTodaySteps(): Flow<DailyStepEntity?> = stepDao.observeDay(DateUtils.todayKey())
    fun observeRecentStepDays(limit: Int = 30): Flow<List<DailyStepEntity>> = stepDao.observeRecentDays(limit)
    fun observeHeartRates(): Flow<List<HeartRateEntity>> = heartRateDao.observeRecent()
    fun observeLatestHeartRate(): Flow<HeartRateEntity?> = heartRateDao.observeLatest()
    fun observeStressEntries(): Flow<List<StressEntryEntity>> = stressDao.observeRecent()
    fun observeLatestStress(): Flow<StressEntryEntity?> = stressDao.observeLatest()
    fun observeEnergyEntries(): Flow<List<EnergyEntryEntity>> = energyDao.observeRecent()
    fun observeLatestEnergy(): Flow<EnergyEntryEntity?> = energyDao.observeLatest()
    fun observeClaimedMissions(): Flow<List<MissionClaimEntity>> = missionClaimDao.observeAllClaims()
    fun observeWorkouts(): Flow<List<WorkoutSessionEntity>> = workoutDao.observeRecent()
    val userPreferences: Flow<UserPreferences> = preferences.preferencesFlow

    /**
     * Converts hardware cumulative Sensor.TYPE_STEP_COUNTER reading into accurate daily steps,
     * safely handling device reboots and day rollovers without ever inventing synthetic steps.
     */
    suspend fun recordHardwareStepReading(cumulativeStepsSinceBoot: Long) = withContext(Dispatchers.IO) {
        if (cumulativeStepsSinceBoot < 0L) return@withContext
        val prefs = preferences.current()
        val today = DateUtils.todayKey()
        val existingDay = stepDao.getDay(today)

        val delta: Long = when {
            prefs.lastSensorBootSteps < 0L -> 0L // First reading ever establishes baseline
            cumulativeStepsSinceBoot < prefs.lastSensorBootSteps -> cumulativeStepsSinceBoot // Reboot occurred
            else -> cumulativeStepsSinceBoot - prefs.lastSensorBootSteps
        }

        val updatedSteps = if (prefs.lastSensorDayKey == today) {
            (existingDay?.steps ?: 0L) + delta
        } else {
            if (existingDay != null) existingDay.steps + delta else delta
        }.coerceAtLeast(0L)

        preferences.updateSensorCheckpoint(today, cumulativeStepsSinceBoot)

        val distanceKm = GamificationEngine.estimateDistanceKm(updatedSteps, prefs.heightCm)
        val caloriesKcal = GamificationEngine.estimateCaloriesKcal(updatedSteps, prefs.weightKg)

        stepDao.upsertDay(
            DailyStepEntity(
                dateKey = today,
                steps = updatedSteps,
                goalSteps = prefs.dailyStepGoal,
                distanceKm = distanceKm,
                caloriesKcal = caloriesKcal,
                lastUpdatedMillis = System.currentTimeMillis()
            )
        )

        evaluateAndAwardProgress(today, updatedSteps, prefs)
    }

    suspend fun recordWorkoutSession(
        type: WorkoutActivityType,
        startTimeMillis: Long,
        endTimeMillis: Long,
        durationSeconds: Long,
        steps: Long,
        distanceKm: Double,
        caloriesKcal: Double,
        avgBpm: Int?
    ): Int = withContext(Dispatchers.IO) {
        if (durationSeconds <= 0L) return@withContext 0
        workoutDao.insert(
            WorkoutSessionEntity(
                activityType = type.id,
                startTimeMillis = startTimeMillis,
                endTimeMillis = endTimeMillis,
                durationSeconds = durationSeconds,
                steps = steps.coerceAtLeast(0L),
                distanceKm = distanceKm.coerceAtLeast(0.0),
                caloriesKcal = caloriesKcal.coerceAtLeast(0.0),
                avgBpm = avgBpm
            )
        )

        // Award real XP only for verified completed workout >= 60 seconds (capped once per session)
        if (durationSeconds >= 60L) {
            val bonusXp = ((durationSeconds / 60L).toInt().coerceIn(1, 30) * 3) + 10
            val claimKey = "${DateUtils.todayKey(endTimeMillis)}:workout_${endTimeMillis}"
            val rowId = missionClaimDao.insertClaim(
                MissionClaimEntity(
                    missionKey = claimKey,
                    xpAwarded = bonusXp,
                    claimedAtMillis = endTimeMillis
                )
            )
            if (rowId != -1L) {
                preferences.addXp(bonusXp)
                return@withContext bonusXp
            }
        }
        0
    }

    suspend fun recordHeartRate(bpm: Int, deviceName: String, deviceAddress: String) = withContext(Dispatchers.IO) {
        if (bpm !in 25..240) return@withContext
        heartRateDao.insert(
            HeartRateEntity(
                bpm = bpm,
                deviceName = deviceName.ifBlank { "BLE Heart Monitor" },
                deviceAddress = deviceAddress,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun logStressEntry(level: Int, tag: String, note: String) = withContext(Dispatchers.IO) {
        val clamped = level.coerceIn(1, 10)
        stressDao.insert(
            StressEntryEntity(
                level = clamped,
                tag = tag.trim().ifBlank { "General" },
                note = note.trim().take(240),
                timestampMillis = System.currentTimeMillis(),
                isManualEstimate = true
            )
        )
        val prefs = preferences.current()
        val todaySteps = stepDao.getDay(DateUtils.todayKey())?.steps ?: 0L
        evaluateAndAwardProgress(DateUtils.todayKey(), todaySteps, prefs)
    }

    suspend fun logEnergyEntry(level: Int, note: String) = withContext(Dispatchers.IO) {
        val clamped = level.coerceIn(1, 100)
        val prefs = preferences.current()
        val todaySteps = stepDao.getDay(DateUtils.todayKey())?.steps ?: 0L
        val latestStress = stressDao.getAll().lastOrNull()?.level
        val suggestion = GamificationEngine.generateWellnessSuggestion(
            energyLevel = clamped,
            latestStressLevel = latestStress,
            todaySteps = todaySteps,
            dailyGoal = prefs.dailyStepGoal
        )
        energyDao.insert(
            EnergyEntryEntity(
                level = clamped,
                note = note.trim().take(240),
                suggestion = suggestion,
                timestampMillis = System.currentTimeMillis()
            )
        )
        evaluateAndAwardProgress(DateUtils.todayKey(), todaySteps, prefs)
    }

    suspend fun updateDailyGoalAndRecalculate(newGoal: Int) = withContext(Dispatchers.IO) {
        preferences.setDailyStepGoal(newGoal)
        val today = DateUtils.todayKey()
        val prefs = preferences.current()
        val existing = stepDao.getDay(today)
        if (existing != null) {
            stepDao.upsertDay(
                existing.copy(
                    goalSteps = prefs.dailyStepGoal,
                    distanceKm = GamificationEngine.estimateDistanceKm(existing.steps, prefs.heightCm),
                    caloriesKcal = GamificationEngine.estimateCaloriesKcal(existing.steps, prefs.weightKg),
                    lastUpdatedMillis = System.currentTimeMillis()
                )
            )
            evaluateAndAwardProgress(today, existing.steps, prefs)
        }
    }

    suspend fun claimMission(mission: MissionItem): Boolean = withContext(Dispatchers.IO) {
        if (!mission.isCompleted || mission.isClaimed) return@withContext false
        val rowId = missionClaimDao.insertClaim(
            MissionClaimEntity(
                missionKey = mission.id,
                xpAwarded = mission.xpReward,
                claimedAtMillis = System.currentTimeMillis()
            )
        )
        if (rowId != -1L) {
            preferences.addXp(mission.xpReward)
            true
        } else {
            false
        }
    }

    suspend fun saveProfileAvatar(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            var sampleSize = 1
            val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            while (maxDim / sampleSize > 512) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext false

            val size = minOf(bitmap.width, bitmap.height)
            val xOff = (bitmap.width - size) / 2
            val yOff = (bitmap.height - size) / 2
            val cropped = Bitmap.createBitmap(bitmap, xOff, yOff, size, size)
            val scaled = Bitmap.createScaledBitmap(cropped, 256, 256, true)

            val outFile = avatarFile(context)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            if (cropped != bitmap) cropped.recycle()
            if (scaled != cropped) scaled.recycle()
            bitmap.recycle()

            preferences.bumpAvatarVersion()
            true
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun evaluateAndAwardProgress(
        today: String,
        todaySteps: Long,
        prefs: UserPreferences
    ) {
        if (todaySteps >= prefs.dailyStepGoal && prefs.lastGoalMetDate != today) {
            val yesterday = DateUtils.dayKeyOffset(1)
            val newStreak = if (prefs.lastGoalMetDate == yesterday) prefs.currentStreakDays + 1 else 1
            val newLongest = maxOf(prefs.longestStreakDays, newStreak)
            preferences.updateStreak(newStreak, newLongest, today)
            if (newStreak >= 3) {
                val streakBonusKey = "$today:streak_bonus"
                if (!missionClaimDao.isClaimed(streakBonusKey)) {
                    val inserted = missionClaimDao.insertClaim(
                        MissionClaimEntity(streakBonusKey, 75, System.currentTimeMillis())
                    )
                    if (inserted != -1L) preferences.addXp(75)
                }
            }
        }
    }

    fun currentWeekKey(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}-W${cal.get(Calendar.WEEK_OF_YEAR)}"
    }

    suspend fun clearAllHealthHistory() = withContext(Dispatchers.IO) {
        stepDao.clearAll()
        heartRateDao.clearAll()
        stressDao.clearAll()
        energyDao.clearAll()
        missionClaimDao.clearAll()
        workoutDao.clearAll()
        preferences.clearAllFitnessProgress()
    }

    suspend fun buildCsvExport(): String = withContext(Dispatchers.IO) {
        val steps = stepDao.getAllDays()
        val hrs = heartRateDao.getAll()
        val stress = stressDao.getAll()
        val energy = energyDao.getAll()
        val workouts = workoutDao.getAll()

        val sb = StringBuilder()
        sb.appendLine("type,date_or_timestamp,value,goal_or_scale,unit,context_or_device,note")
        for (s in steps) {
            sb.appendLine("steps,${csvCell(s.dateKey)},${s.steps},${s.goalSteps},steps,${String.format(Locale.US, "%.2f km / %.0f kcal", s.distanceKm, s.caloriesKcal)},")
        }
        for (w in workouts) {
            sb.appendLine("workout,${csvCell(DateUtils.formatDateTime(w.startTimeMillis))},${w.durationSeconds},${w.steps},seconds,${csvCell(w.activityType)},${String.format(Locale.US, "%.2f km / %.0f kcal", w.distanceKm, w.caloriesKcal)}")
        }
        for (h in hrs) {
            sb.appendLine("heart_rate,${csvCell(DateUtils.formatDateTime(h.timestampMillis))},${h.bpm},BLE_SENSOR,BPM,${csvCell(h.deviceName)},${csvCell(h.deviceAddress)}")
        }
        for (st in stress) {
            sb.appendLine("stress_manual,${csvCell(DateUtils.formatDateTime(st.timestampMillis))},${st.level},10,level_estimate,${csvCell(st.tag)},${csvCell(st.note)}")
        }
        for (en in energy) {
            sb.appendLine("energy_manual,${csvCell(DateUtils.formatDateTime(en.timestampMillis))},${en.level},100,score,SelfReported,${csvCell(en.note)}")
        }
        sb.toString()
    }

    suspend fun buildJsonExport(): String = withContext(Dispatchers.IO) {
        val prefs = preferences.current()
        val steps = stepDao.getAllDays()
        val hrs = heartRateDao.getAll()
        val stress = stressDao.getAll()
        val energy = energyDao.getAll()
        val workouts = workoutDao.getAll()

        val root = JSONObject().apply {
            put("app", "YJ Fit Game")
            put("exportedAtMillis", System.currentTimeMillis())
            put("profile", JSONObject().apply {
                put("displayName", prefs.displayName)
                put("dailyStepGoal", prefs.dailyStepGoal)
                put("activeMinutesGoal", prefs.activeMinutesGoal)
                put("heightCm", prefs.heightCm)
                put("weightKg", prefs.weightKg)
                put("totalXp", prefs.totalXp)
                put("currentStreakDays", prefs.currentStreakDays)
            })
            put("dailySteps", JSONArray().apply {
                steps.forEach {
                    put(JSONObject().apply {
                        put("dateKey", it.dateKey)
                        put("steps", it.steps)
                        put("goalSteps", it.goalSteps)
                        put("distanceKm", it.distanceKm)
                        put("caloriesKcal", it.caloriesKcal)
                    })
                }
            })
            put("workouts", JSONArray().apply {
                workouts.forEach {
                    put(JSONObject().apply {
                        put("activityType", it.activityType)
                        put("startTimeMillis", it.startTimeMillis)
                        put("endTimeMillis", it.endTimeMillis)
                        put("durationSeconds", it.durationSeconds)
                        put("steps", it.steps)
                        put("distanceKm", it.distanceKm)
                        put("caloriesKcal", it.caloriesKcal)
                        if (it.avgBpm != null) put("avgBpm", it.avgBpm)
                    })
                }
            })
            put("heartRateRecords", JSONArray().apply {
                hrs.forEach {
                    put(JSONObject().apply {
                        put("timestampMillis", it.timestampMillis)
                        put("bpm", it.bpm)
                        put("deviceName", it.deviceName)
                        put("source", "BLE_HEART_RATE_SENSOR")
                    })
                }
            })
            put("stressEntries", JSONArray().apply {
                stress.forEach {
                    put(JSONObject().apply {
                        put("timestampMillis", it.timestampMillis)
                        put("level", it.level)
                        put("tag", it.tag)
                        put("note", it.note)
                        put("isManualEstimate", it.isManualEstimate)
                    })
                }
            })
            put("energyEntries", JSONArray().apply {
                energy.forEach {
                    put(JSONObject().apply {
                        put("timestampMillis", it.timestampMillis)
                        put("level", it.level)
                        put("note", it.note)
                        put("suggestion", it.suggestion)
                    })
                }
            })
        }
        root.toString(2)
    }

    suspend fun createShareableExportUri(fileName: String, content: String): Uri = withContext(Dispatchers.IO) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, fileName)
        file.writeText(content)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun csvCell(raw: String): String {
        val escaped = raw.replace("\"", "\"\"").replace("\n", " ").replace("\r", " ")
        return "\"$escaped\""
    }

    companion object {
        fun avatarFile(context: Context): File = File(context.filesDir, "profile_avatar.jpg")
    }
}
