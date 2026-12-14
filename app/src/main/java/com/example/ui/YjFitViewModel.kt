package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DailyStepEntity
import com.example.data.local.EnergyEntryEntity
import com.example.data.local.HeartRateEntity
import com.example.data.local.MissionClaimEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.StressEntryEntity
import com.example.data.local.UserPreferences
import com.example.data.local.WorkoutSessionEntity
import com.example.data.local.YjFitDatabase
import com.example.domain.AchievementBadge
import com.example.domain.DateUtils
import com.example.domain.DivisionStanding
import com.example.domain.FitnessMilestone
import com.example.domain.FitnessRepository
import com.example.domain.GamificationEngine
import com.example.domain.LevelProgress
import com.example.domain.MissionItem
import com.example.domain.RewardHistoryItem
import com.example.domain.WorkoutActivityType
import com.example.sensor.BleHeartDevice
import com.example.sensor.BleHeartRateManager
import com.example.sensor.BleHeartRateState
import com.example.sensor.StepCounterManager
import com.example.sensor.StepSensorState
import com.example.service.StepCounterForegroundService
import com.example.service.WellnessReminderWorker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ActiveWorkoutState(
    val selectedType: WorkoutActivityType = WorkoutActivityType.WALKING,
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val startTimeMillis: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val baselineTodaySteps: Long = 0L,
    val workoutSteps: Long = 0L,
    val liveDistanceKm: Double = 0.0,
    val liveCaloriesKcal: Double = 0.0,
    val bpmSamples: List<Int> = emptyList()
)

sealed interface CelebrationEvent {
    data class LevelUp(val newLevel: LevelProgress) : CelebrationEvent
    data class BadgeUnlocked(val badge: AchievementBadge) : CelebrationEvent
}

data class YjFitSnapshot(
    val preferences: UserPreferences,
    val todaySteps: Long,
    val todayDistanceKm: Double,
    val todayCaloriesKcal: Double,
    val todayActiveMinutes: Int,
    val dailyFitnessScore: Int,
    val recentStepDays: List<DailyStepEntity>,
    val weeklyStepsTotal: Long,
    val monthlyStepsTotal: Long,
    val stepSensorState: StepSensorState,
    val isStepHardwareSupported: Boolean,
    val bleState: BleHeartRateState,
    val isBleSupported: Boolean,
    val heartRateHistory: List<HeartRateEntity>,
    val latestHeartRate: HeartRateEntity?,
    val stressHistory: List<StressEntryEntity>,
    val latestStress: StressEntryEntity?,
    val energyHistory: List<EnergyEntryEntity>,
    val latestEnergy: EnergyEntryEntity?,
    val workouts: List<WorkoutSessionEntity>,
    val activeWorkout: ActiveWorkoutState,
    val levelProgress: LevelProgress,
    val missions: List<MissionItem>,
    val badges: List<AchievementBadge>,
    val rewardHistory: List<RewardHistoryItem>,
    val milestones: List<FitnessMilestone>,
    val divisionStandings: List<DivisionStanding>,
    val wellnessSuggestion: String
)

sealed interface UiEvent {
    data class Message(val text: String) : UiEvent
    data class ShareFile(val intent: Intent) : UiEvent
}

class YjFitViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val database = YjFitDatabase.getInstance(application)
    private val preferencesRepo = PreferencesRepository(application)
    private val repository = FitnessRepository(application, database, preferencesRepo)
    private val stepCounterManager = StepCounterManager(application)
    private val bleManager = BleHeartRateManager(application) { bpm, name, address ->
        viewModelScope.launch {
            repository.recordHeartRate(bpm, name, address)
            val active = _activeWorkout.value
            if (active.isActive && !active.isPaused) {
                _activeWorkout.value = active.copy(bpmSamples = active.bpmSamples + bpm)
            }
        }
    }

    private val _stepSensorState = MutableStateFlow<StepSensorState>(
        when {
            !stepCounterManager.isHardwareSensorAvailable -> StepSensorState.Unavailable
            !stepCounterManager.hasActivityPermission() -> StepSensorState.PermissionRequired
            else -> StepSensorState.Listening
        }
    )
    private var stepListenerJob: Job? = null
    private var workoutTimerJob: Job? = null

    private val _activeWorkout = MutableStateFlow(ActiveWorkoutState())
    private val _celebration = MutableStateFlow<CelebrationEvent?>(null)
    val celebration: StateFlow<CelebrationEvent?> = _celebration.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var lastObservedLevel: Int? = null
    private var lastUnlockedBadgeIds: Set<String>? = null
    private var latestTodaySteps: Long = 0L
    private var latestPrefs: UserPreferences = UserPreferences()

    val darkThemeEnabled: StateFlow<Boolean> = preferencesRepo.preferencesFlow
        .combine(_stepSensorState) { prefs, _ -> prefs.darkThemeEnabled }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val sensorAndBleFlow = combine(
        _stepSensorState,
        bleManager.state,
        repository.userPreferences,
        repository.observeTodaySteps(),
        repository.observeRecentStepDays(30)
    ) { sensorState, bleState, prefs, todayEntity, recentDays ->
        CoreTelemetryBundle(sensorState, bleState, prefs, todayEntity, recentDays)
    }

    private val vitalsAndWorkoutsFlow = combine(
        repository.observeHeartRates(),
        repository.observeStressEntries(),
        repository.observeEnergyEntries(),
        repository.observeClaimedMissions(),
        repository.observeWorkouts()
    ) { hrs, stresses, energies, claims, workouts ->
        VitalsBundle(hrs, stresses, energies, claims, workouts)
    }

    val uiState: StateFlow<UiState<YjFitSnapshot>> = combine(
        sensorAndBleFlow,
        vitalsAndWorkoutsFlow,
        _activeWorkout
    ) { core, vitals, activeWorkout ->
        val todayKey = DateUtils.todayKey()
        val last7Keys = DateUtils.recentDayKeys(7).toSet()
        val last30Keys = DateUtils.recentDayKeys(30).toSet()

        val todaySteps = core.todayEntity?.steps ?: 0L
        latestTodaySteps = todaySteps
        latestPrefs = core.prefs

        // Keep active workout steps/distance synced with real hardware steps when active
        val syncedWorkout = if (activeWorkout.isActive && !activeWorkout.isPaused) {
            val deltaSteps = (todaySteps - activeWorkout.baselineTodaySteps).coerceAtLeast(0L)
            val dist = GamificationEngine.estimateWorkoutDistanceKm(
                type = activeWorkout.selectedType,
                steps = deltaSteps,
                heightCm = core.prefs.heightCm
            )
            val kcal = GamificationEngine.estimateWorkoutCaloriesKcal(
                type = activeWorkout.selectedType,
                durationSeconds = activeWorkout.elapsedSeconds,
                steps = deltaSteps,
                weightKg = core.prefs.weightKg
            )
            activeWorkout.copy(
                workoutSteps = deltaSteps,
                liveDistanceKm = dist,
                liveCaloriesKcal = kcal
            )
        } else {
            activeWorkout
        }

        val todayDistance = core.todayEntity?.distanceKm
            ?: GamificationEngine.estimateDistanceKm(todaySteps, core.prefs.heightCm)
        val todayCalories = core.todayEntity?.caloriesKcal
            ?: GamificationEngine.estimateCaloriesKcal(todaySteps, core.prefs.weightKg)

        val weeklySteps = core.recentDays.filter { it.dateKey in last7Keys }.sumOf { it.steps }
        val monthlySteps = core.recentDays.filter { it.dateKey in last30Keys }.sumOf { it.steps }

        val startTodayMillis = DateUtils.startOfDayMillis(0)
        val startWeekMillis = DateUtils.startOfDayMillis(6)

        val todayWorkoutSeconds = vitals.workouts
            .filter { it.startTimeMillis >= startTodayMillis }
            .sumOf { it.durationSeconds }
        val todayWorkoutMinutes = (todayWorkoutSeconds / 60L).toInt()
        val weeklyWorkoutCount = vitals.workouts.count { it.startTimeMillis >= startWeekMillis }

        val todayActiveMinutes = GamificationEngine.estimateActiveMinutes(todaySteps, todayWorkoutSeconds)

        val hasTodayStress = vitals.stresses.any { it.timestampMillis >= startTodayMillis }
        val hasTodayEnergy = vitals.energies.any { it.timestampMillis >= startTodayMillis }

        val dailyFitnessScore = GamificationEngine.calculateDailyFitnessScore(
            todaySteps = todaySteps,
            dailyGoal = core.prefs.dailyStepGoal,
            todayActiveMinutes = todayActiveMinutes,
            activeMinutesGoal = core.prefs.activeMinutesGoal,
            hasTodayStress = hasTodayStress,
            hasTodayEnergy = hasTodayEnergy
        )

        val wellnessDaysThisWeek = (
            vitals.stresses.filter { it.timestampMillis >= startWeekMillis }.map { DateUtils.todayKey(it.timestampMillis) } +
                vitals.energies.filter { it.timestampMillis >= startWeekMillis }.map { DateUtils.todayKey(it.timestampMillis) }
            ).toSet().size

        val levelProgress = GamificationEngine.calculateLevel(core.prefs.totalXp)
        val claimedKeys = vitals.claims.map { it.missionKey }.toSet()

        val missions = GamificationEngine.buildMissions(
            todayKey = todayKey,
            weekKey = repository.currentWeekKey(),
            todaySteps = todaySteps,
            dailyGoal = core.prefs.dailyStepGoal,
            weeklySteps = weeklySteps,
            hasTodayStress = hasTodayStress,
            hasTodayEnergy = hasTodayEnergy,
            wellnessDaysThisWeek = wellnessDaysThisWeek,
            claimedKeys = claimedKeys,
            todayWorkoutMinutes = todayWorkoutMinutes,
            weeklyWorkoutCount = weeklyWorkoutCount
        )

        val badges = GamificationEngine.evaluateBadges(
            allDays = core.recentDays,
            heartRateLogs = vitals.heartRates,
            stressLogs = vitals.stresses,
            energyLogs = vitals.energies,
            longestStreak = core.prefs.longestStreakDays,
            totalXp = core.prefs.totalXp,
            workouts = vitals.workouts
        )

        // Emit lightweight level-up or badge-unlock celebration only on genuine transitions
        val prevLevel = lastObservedLevel
        if (prevLevel != null && levelProgress.level > prevLevel) {
            _celebration.value = CelebrationEvent.LevelUp(levelProgress)
        }
        lastObservedLevel = levelProgress.level

        val currentUnlocked = badges.filter { it.unlocked }.map { it.id }.toSet()
        val prevUnlocked = lastUnlockedBadgeIds
        if (prevUnlocked != null) {
            val newlyUnlockedId = (currentUnlocked - prevUnlocked).firstOrNull()
            if (newlyUnlockedId != null && _celebration.value == null) {
                badges.firstOrNull { it.id == newlyUnlockedId }?.let {
                    _celebration.value = CelebrationEvent.BadgeUnlocked(it)
                }
            }
        }
        lastUnlockedBadgeIds = currentUnlocked

        val latestEnergy = vitals.energies.firstOrNull()
        val latestStress = vitals.stresses.firstOrNull()
        val suggestion = latestEnergy?.suggestion ?: GamificationEngine.generateWellnessSuggestion(
            energyLevel = 65,
            latestStressLevel = latestStress?.level,
            todaySteps = todaySteps,
            dailyGoal = core.prefs.dailyStepGoal
        )

        val snapshot: UiState<YjFitSnapshot> = UiState.Success(
            YjFitSnapshot(
                preferences = core.prefs,
                todaySteps = todaySteps,
                todayDistanceKm = todayDistance,
                todayCaloriesKcal = todayCalories,
                todayActiveMinutes = todayActiveMinutes,
                dailyFitnessScore = dailyFitnessScore,
                recentStepDays = core.recentDays,
                weeklyStepsTotal = weeklySteps,
                monthlyStepsTotal = monthlySteps,
                stepSensorState = core.sensorState,
                isStepHardwareSupported = stepCounterManager.isHardwareSensorAvailable,
                bleState = core.bleState,
                isBleSupported = bleManager.isBleSupported,
                heartRateHistory = vitals.heartRates,
                latestHeartRate = vitals.heartRates.firstOrNull(),
                stressHistory = vitals.stresses,
                latestStress = latestStress,
                energyHistory = vitals.energies,
                latestEnergy = latestEnergy,
                workouts = vitals.workouts,
                activeWorkout = syncedWorkout,
                levelProgress = levelProgress,
                missions = missions,
                badges = badges,
                rewardHistory = GamificationEngine.buildRewardHistory(vitals.claims),
                milestones = GamificationEngine.buildMilestones(
                    allDays = core.recentDays,
                    workouts = vitals.workouts,
                    longestStreak = core.prefs.longestStreakDays
                ),
                divisionStandings = GamificationEngine.buildDivisionStandings(weeklySteps),
                wellnessSuggestion = suggestion
            )
        )
        snapshot
    }.catch { error ->
        emit(UiState.Error(error.localizedMessage ?: "Unable to load fitness data"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    init {
        refreshStepSensor()
    }

    fun dismissCelebration() {
        _celebration.value = null
    }

    fun selectWorkoutType(type: WorkoutActivityType) {
        val current = _activeWorkout.value
        if (!current.isActive) {
            _activeWorkout.value = current.copy(selectedType = type)
        }
    }

    fun startWorkout(type: WorkoutActivityType = _activeWorkout.value.selectedType) {
        if (_activeWorkout.value.isActive) return
        val now = System.currentTimeMillis()
        _activeWorkout.value = ActiveWorkoutState(
            selectedType = type,
            isActive = true,
            isPaused = false,
            startTimeMillis = now,
            elapsedSeconds = 0L,
            baselineTodaySteps = latestTodaySteps,
            workoutSteps = 0L,
            liveDistanceKm = 0.0,
            liveCaloriesKcal = 0.0,
            bpmSamples = emptyList()
        )
        startWorkoutTicker()
    }

    fun pauseWorkout() {
        val current = _activeWorkout.value
        if (!current.isActive || current.isPaused) return
        workoutTimerJob?.cancel()
        _activeWorkout.value = current.copy(isPaused = true)
    }

    fun resumeWorkout() {
        val current = _activeWorkout.value
        if (!current.isActive || !current.isPaused) return
        _activeWorkout.value = current.copy(isPaused = false)
        startWorkoutTicker()
    }

    fun finishWorkout(manualCyclingDistanceKm: Double? = null) {
        val current = _activeWorkout.value
        if (!current.isActive) return
        workoutTimerJob?.cancel()

        val endMillis = System.currentTimeMillis()
        val steps = if (current.selectedType == WorkoutActivityType.CYCLING) 0L
        else (latestTodaySteps - current.baselineTodaySteps).coerceAtLeast(current.workoutSteps)

        val distance = GamificationEngine.estimateWorkoutDistanceKm(
            type = current.selectedType,
            steps = steps,
            heightCm = latestPrefs.heightCm,
            manualDistanceKm = manualCyclingDistanceKm
        )
        val calories = GamificationEngine.estimateWorkoutCaloriesKcal(
            type = current.selectedType,
            durationSeconds = current.elapsedSeconds,
            steps = steps,
            weightKg = latestPrefs.weightKg
        )
        val avgBpm = current.bpmSamples.takeIf { it.isNotEmpty() }?.average()?.toInt()

        _activeWorkout.value = ActiveWorkoutState(selectedType = current.selectedType)

        viewModelScope.launch {
            if (current.elapsedSeconds < 5L) {
                _events.tryEmit(UiEvent.Message("Workout discarded (less than 5 seconds)."))
                return@launch
            }
            val xp = repository.recordWorkoutSession(
                type = current.selectedType,
                startTimeMillis = current.startTimeMillis,
                endTimeMillis = endMillis,
                durationSeconds = current.elapsedSeconds,
                steps = steps,
                distanceKm = distance,
                caloriesKcal = calories,
                avgBpm = avgBpm
            )
            val msg = if (xp > 0) {
                "${current.selectedType.label} workout saved! +$xp XP earned."
            } else {
                "${current.selectedType.label} workout saved."
            }
            _events.tryEmit(UiEvent.Message(msg))
        }
    }

    fun discardWorkout() {
        workoutTimerJob?.cancel()
        val type = _activeWorkout.value.selectedType
        _activeWorkout.value = ActiveWorkoutState(selectedType = type)
        _events.tryEmit(UiEvent.Message("Workout session discarded."))
    }

    private fun startWorkoutTicker() {
        workoutTimerJob?.cancel()
        workoutTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val current = _activeWorkout.value
                if (!current.isActive || current.isPaused) break
                val nextSeconds = current.elapsedSeconds + 1L
                val steps = if (current.selectedType == WorkoutActivityType.CYCLING) 0L
                else (latestTodaySteps - current.baselineTodaySteps).coerceAtLeast(0L)
                val dist = GamificationEngine.estimateWorkoutDistanceKm(
                    type = current.selectedType,
                    steps = steps,
                    heightCm = latestPrefs.heightCm
                )
                val kcal = GamificationEngine.estimateWorkoutCaloriesKcal(
                    type = current.selectedType,
                    durationSeconds = nextSeconds,
                    steps = steps,
                    weightKg = latestPrefs.weightKg
                )
                _activeWorkout.value = current.copy(
                    elapsedSeconds = nextSeconds,
                    workoutSteps = steps,
                    liveDistanceKm = dist,
                    liveCaloriesKcal = kcal
                )
            }
        }
    }

    fun refreshStepSensor() {
        stepListenerJob?.cancel()
        stepListenerJob = viewModelScope.launch {
            stepCounterManager.observeStepSensor().collect { state ->
                _stepSensorState.value = state
                if (state is StepSensorState.Reading) {
                    repository.recordHardwareStepReading(state.cumulativeSinceBoot)
                }
            }
        }
    }

    fun toggleBackgroundTracking(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && !stepCounterManager.isHardwareSensorAvailable) {
                _events.tryEmit(UiEvent.Message("Hardware step counter sensor is not available on this device."))
                return@launch
            }
            preferencesRepo.setBackgroundTracking(enabled)
            val app = getApplication<Application>()
            if (enabled) {
                StepCounterForegroundService.start(app)
                _events.tryEmit(UiEvent.Message("Background step tracking started."))
            } else {
                StepCounterForegroundService.stop(app)
                _events.tryEmit(UiEvent.Message("Background step tracking paused."))
            }
        }
    }

    fun updateDailyGoal(goal: Int) {
        viewModelScope.launch {
            repository.updateDailyGoalAndRecalculate(goal)
            _events.tryEmit(UiEvent.Message("Daily step goal updated to $goal."))
        }
    }

    fun updateProfile(
        name: String,
        heightCm: Int,
        weightKg: Float,
        goal: Int,
        activeMinutesGoal: Int = latestPrefs.activeMinutesGoal
    ) {
        viewModelScope.launch {
            preferencesRepo.updateProfile(name, heightCm, weightKg, goal, activeMinutesGoal)
            repository.updateDailyGoalAndRecalculate(goal)
            _events.tryEmit(UiEvent.Message("Profile saved."))
        }
    }

    fun saveProfileAvatar(uri: Uri) {
        viewModelScope.launch {
            val saved = repository.saveProfileAvatar(uri)
            _events.tryEmit(
                UiEvent.Message(
                    if (saved) "Profile picture updated."
                    else "Could not load selected image."
                )
            )
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setDarkTheme(enabled)
        }
    }

    fun setReminders(enabled: Boolean, hour: Int) {
        viewModelScope.launch {
            preferencesRepo.setReminders(enabled, hour)
            val app = getApplication<Application>()
            if (enabled) {
                WellnessReminderWorker.schedule(app, hour)
                _events.tryEmit(UiEvent.Message("Daily reminder scheduled for ${hour}:00."))
            } else {
                WellnessReminderWorker.cancel(app)
                _events.tryEmit(UiEvent.Message("Daily reminders turned off."))
            }
        }
    }

    fun setLeaderboardOptIn(optIn: Boolean) {
        viewModelScope.launch {
            preferencesRepo.setLeaderboardOptIn(optIn)
            _events.tryEmit(
                UiEvent.Message(
                    if (optIn) "Joined weekly division standings."
                    else "Opted out of weekly division standings."
                )
            )
        }
    }

    fun logStress(level: Int, tag: String, note: String) {
        viewModelScope.launch {
            repository.logStressEntry(level, tag, note)
            _events.tryEmit(UiEvent.Message("Manual stress check-in recorded ($level/10)."))
        }
    }

    fun logEnergy(level: Int, note: String) {
        viewModelScope.launch {
            repository.logEnergyEntry(level, note)
            _events.tryEmit(UiEvent.Message("Energy check-in saved ($level/100)."))
        }
    }

    fun claimMission(mission: MissionItem) {
        viewModelScope.launch {
            val awarded = repository.claimMission(mission)
            if (awarded) {
                _events.tryEmit(UiEvent.Message("+${mission.xpReward} XP claimed for ${mission.title}!"))
            }
        }
    }

    fun requiredBlePermissions(): Array<String> = bleManager.requiredPermissions()
    fun hasBlePermissions(): Boolean = bleManager.hasBlePermissions()
    fun refreshBleAvailability() = bleManager.refreshAvailability()
    fun startBleScan() = bleManager.startScan()
    fun stopBleScan() = bleManager.stopScan()
    fun connectBleDevice(device: BleHeartDevice) = bleManager.connect(device)
    fun disconnectBle() = bleManager.disconnect()

    fun saveConnectedBpmSnapshot() {
        val current = bleManager.state.value
        if (current is BleHeartRateState.Connected && current.bpm != null) {
            viewModelScope.launch {
                repository.recordHeartRate(current.bpm, current.deviceName, current.deviceAddress)
                _events.tryEmit(UiEvent.Message("Saved ${current.bpm} BPM reading."))
            }
        }
    }

    fun clearAllFitnessData() {
        viewModelScope.launch {
            repository.clearAllHealthHistory()
            _events.tryEmit(UiEvent.Message("All local health history cleared."))
        }
    }

    suspend fun generateCsvContent(): String = repository.buildCsvExport()
    suspend fun generateJsonContent(): String = repository.buildJsonExport()

    fun shareExport(isCsv: Boolean) {
        viewModelScope.launch {
            try {
                val content = if (isCsv) repository.buildCsvExport() else repository.buildJsonExport()
                val fileName = if (isCsv) "yj_fit_history.csv" else "yj_fit_history.json"
                val mime = if (isCsv) "text/csv" else "application/json"
                val uri = repository.createShareableExportUri(fileName, content)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "YJ Fit Game Fitness Export")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(sendIntent, "Export Fitness History")
                _events.tryEmit(UiEvent.ShareFile(chooser))
            } catch (e: Exception) {
                _events.tryEmit(UiEvent.Message("Export failed: ${e.localizedMessage ?: "unknown error"}"))
            }
        }
    }

    override fun onCleared() {
        workoutTimerJob?.cancel()
        bleManager.disconnect()
        super.onCleared()
    }

    private data class CoreTelemetryBundle(
        val sensorState: StepSensorState,
        val bleState: BleHeartRateState,
        val prefs: UserPreferences,
        val todayEntity: DailyStepEntity?,
        val recentDays: List<DailyStepEntity>
    )

    private data class VitalsBundle(
        val heartRates: List<HeartRateEntity>,
        val stresses: List<StressEntryEntity>,
        val energies: List<EnergyEntryEntity>,
        val claims: List<MissionClaimEntity>,
        val workouts: List<WorkoutSessionEntity>
    )
}
