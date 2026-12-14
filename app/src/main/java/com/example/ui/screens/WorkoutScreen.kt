package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.domain.WorkoutActivityType
import com.example.sensor.BleHeartDevice
import com.example.sensor.BleHeartRateState
import com.example.ui.YjFitSnapshot
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.Icon3DStyle
import com.example.ui.components.MetricTag
import com.example.ui.components.PrimaryTextPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.ThreeDCard
import com.example.ui.components.ThreeDIconBadge
import com.example.ui.components.ThreeDSegmentedBar
import com.example.ui.components.YjOutlinedButton
import com.example.ui.components.YjPrimaryButton
import com.example.ui.theme.EmeraldMain
import com.example.ui.theme.LocalYjColors
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import java.util.Locale

@Composable
fun WorkoutScreen(
    snapshot: YjFitSnapshot,
    initialFocusSection: String?,
    onSelectWorkoutType: (WorkoutActivityType) -> Unit,
    onStartWorkout: (WorkoutActivityType) -> Unit,
    onPauseWorkout: () -> Unit,
    onResumeWorkout: () -> Unit,
    onFinishWorkout: (manualCyclingDistanceKm: Double?) -> Unit,
    onDiscardWorkout: () -> Unit,
    onRequestBlePermissions: () -> Unit,
    onStartBleScan: () -> Unit,
    onStopBleScan: () -> Unit,
    onConnectBleDevice: (BleHeartDevice) -> Unit,
    onDisconnectBle: () -> Unit,
    onSaveBpmSnapshot: () -> Unit,
    onLogStress: (level: Int, tag: String, note: String) -> Unit,
    onLogEnergy: (level: Int, note: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val yjColors = LocalYjColors.current
    var subTabIndex by rememberSaveable {
        mutableIntStateOf(
            if (initialFocusSection in listOf("heart", "stress", "energy")) 1 else 0
        )
    }

    LaunchedEffect(initialFocusSection) {
        when (initialFocusSection) {
            "heart", "stress", "energy" -> subTabIndex = 1
            "workout" -> subTabIndex = 0
        }
    }

    var showCyclingDistanceDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(yjColors.mainBackground, yjColors.mainBackgroundBottom)
                )
            )
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            ThreeDSegmentedBar(
                options = listOf("Live Workout", "Vitals & Check-Ins"),
                selectedIndex = subTabIndex,
                onSelect = { subTabIndex = it },
                testTagPrefix = "workout_subtab"
            )
        }

        if (subTabIndex == 1) {
            VitalsScreen(
                snapshot = snapshot,
                initialFocusSection = initialFocusSection,
                onRequestBlePermissions = onRequestBlePermissions,
                onStartBleScan = onStartBleScan,
                onStopBleScan = onStopBleScan,
                onConnectBleDevice = onConnectBleDevice,
                onDisconnectBle = onDisconnectBle,
                onSaveBpmSnapshot = onSaveBpmSnapshot,
                onLogStress = onLogStress,
                onLogEnergy = onLogEnergy,
                modifier = Modifier.weight(1f)
            )
        } else {
            val active = snapshot.activeWorkout
            val selectedType = active.selectedType
            val liveBpm = (snapshot.bleState as? BleHeartRateState.Connected)?.bpm

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "workout_header") {
                    SectionHeader(
                        title = "Workout Arena",
                        subtitle = "Choose Walking, Running, or Cycling with live timer & history"
                    )
                }

                // 3D Activity Type Selector
                item(key = "activity_selector") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WorkoutActivityType.entries.forEach { type ->
                            val isSelected = selectedType == type
                            val (icon, style) = activityVisual(type)
                            ThreeDCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("workout_type_${type.id.lowercase()}"),
                                onClick = if (!active.isActive) {
                                    { onSelectWorkoutType(type) }
                                } else null,
                                containerColor = if (isSelected) yjColors.lightBluePlate else yjColors.cardBackground,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    ThreeDIconBadge(
                                        icon = icon,
                                        contentDescription = type.label,
                                        style = if (isSelected) Icon3DStyle.ORANGE else style,
                                        size = 48.dp,
                                        iconSize = 24.dp,
                                        isCircular = true
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = type.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = yjColors.primaryBlueText
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    MetricTag(
                                        label = if (isSelected) "Selected" else "${type.metValue} MET",
                                        highlighted = isSelected
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Exercise Timer & Telemetry HUD
                item(key = "exercise_timer_hud") {
                    val (typeIcon, typeStyle) = activityVisual(selectedType)
                    ThreeDCard(modifier = Modifier.testTag("workout_timer_card")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ThreeDIconBadge(
                                    icon = typeIcon,
                                    contentDescription = selectedType.label,
                                    style = typeStyle,
                                    size = 42.dp,
                                    iconSize = 22.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    PrimaryTextPill(text = "${selectedType.label} Timer")
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = when {
                                            !active.isActive -> "Ready to track real activity"
                                            active.isPaused -> "Session paused"
                                            else -> "Tracking live session"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = yjColors.secondaryBlueText
                                    )
                                }
                            }
                            MetricTag(
                                label = when {
                                    !active.isActive -> "READY"
                                    active.isPaused -> "PAUSED"
                                    else -> "LIVE"
                                },
                                highlighted = active.isActive && !active.isPaused
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Big Digital Timer Plate
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(yjColors.lightBluePlate)
                                .border(1.dp, yjColors.cardBorder, RoundedCornerShape(18.dp))
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = formatDurationHms(active.elapsedSeconds),
                                style = MonoMetricLarge,
                                color = yjColors.primaryBlueText,
                                modifier = Modifier.testTag("workout_timer_text")
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Live Telemetry Stats
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WorkoutStatBox(
                                label = "DISTANCE",
                                value = if (selectedType == WorkoutActivityType.CYCLING && !active.isActive) {
                                    "Manual/0 km"
                                } else {
                                    String.format(Locale.getDefault(), "%.2f km", active.liveDistanceKm)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            WorkoutStatBox(
                                label = "CALORIES (EST.)",
                                value = String.format(Locale.getDefault(), "%.0f kcal", active.liveCaloriesKcal),
                                modifier = Modifier.weight(1f)
                            )
                            WorkoutStatBox(
                                label = if (selectedType == WorkoutActivityType.CYCLING) "HEART RATE" else "STEPS",
                                value = if (selectedType == WorkoutActivityType.CYCLING) {
                                    liveBpm?.let { "$it BPM" } ?: "-- BPM"
                                } else {
                                    "%,d".format(active.workoutSteps)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (liveBpm != null && selectedType != WorkoutActivityType.CYCLING) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(yjColors.emeraldSoftTint)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Favorite, contentDescription = "Live BPM", tint = yjColors.buttonOrange, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Live BLE Heart Rate", style = MaterialTheme.typography.labelLarge, color = EmeraldMain)
                                }
                                Text("$liveBpm BPM", style = MonoMetricSmall, fontWeight = FontWeight.Bold, color = EmeraldMain)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (!active.isActive) {
                            YjPrimaryButton(
                                onClick = { onStartWorkout(selectedType) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("start_workout_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Start workout", modifier = Modifier.padding(end = 6.dp))
                                Text("Start ${selectedType.label} Workout")
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (active.isPaused) {
                                    YjPrimaryButton(
                                        onClick = onResumeWorkout,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("resume_workout_button")
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Resume", modifier = Modifier.padding(end = 4.dp))
                                        Text("Resume")
                                    }
                                } else {
                                    YjOutlinedButton(
                                        onClick = onPauseWorkout,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pause_workout_button")
                                    ) {
                                        Icon(Icons.Filled.Pause, contentDescription = "Pause", modifier = Modifier.padding(end = 4.dp))
                                        Text("Pause")
                                    }
                                }

                                YjPrimaryButton(
                                    onClick = {
                                        if (selectedType == WorkoutActivityType.CYCLING && active.elapsedSeconds >= 5L) {
                                            showCyclingDistanceDialog = true
                                        } else {
                                            onFinishWorkout(null)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("finish_workout_button")
                                ) {
                                    Icon(Icons.Filled.Stop, contentDescription = "Finish", modifier = Modifier.padding(end = 4.dp))
                                    Text("Finish")
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(
                                onClick = onDiscardWorkout,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text("Discard Session", color = yjColors.secondaryBlueText)
                            }
                        }
                    }
                }

                // Workout Summary Totals
                item(key = "workout_totals_summary") {
                    val totalMins = (snapshot.workouts.sumOf { it.durationSeconds } / 60L).toInt()
                    val totalDist = snapshot.workouts.sumOf { it.distanceKm }
                    ThreeDCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PrimaryTextPill(text = "Workout Summary")
                            MetricTag(label = "${snapshot.workouts.size} Sessions", highlighted = snapshot.workouts.isNotEmpty())
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("DURATION", style = MaterialTheme.typography.labelSmall, color = yjColors.secondaryBlueText)
                                Text("$totalMins min", style = MonoMetricMedium, color = yjColors.primaryBlueText)
                            }
                            Column {
                                Text("DISTANCE", style = MaterialTheme.typography.labelSmall, color = yjColors.secondaryBlueText)
                                Text(String.format(Locale.getDefault(), "%.2f km", totalDist), style = MonoMetricMedium, color = yjColors.primaryBlueText)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("CALORIES", style = MaterialTheme.typography.labelSmall, color = yjColors.secondaryBlueText)
                                val totalKcal = snapshot.workouts.sumOf { it.caloriesKcal }
                                Text(String.format(Locale.getDefault(), "%.0f kcal", totalKcal), style = MonoMetricMedium, color = yjColors.primaryBlueText)
                            }
                        }
                    }
                }

                // Workout History
                item(key = "workout_history_header") {
                    SectionHeader(
                        title = "Workout History",
                        subtitle = "Completed sessions stored locally"
                    )
                }

                if (snapshot.workouts.isEmpty()) {
                    item(key = "workout_history_empty") {
                        EmptyStateCard(
                            icon = Icons.Filled.FitnessCenter,
                            title = "No Workouts Recorded Yet",
                            message = "Select Walking, Running, or Cycling above and tap Start to record your first real workout session."
                        )
                    }
                } else {
                    items(snapshot.workouts, key = { it.id }) { session ->
                        val type = WorkoutActivityType.fromId(session.activityType)
                        val (icon, style) = activityVisual(type)
                        ThreeDCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    ThreeDIconBadge(
                                        icon = icon,
                                        contentDescription = type.label,
                                        style = style,
                                        size = 42.dp,
                                        iconSize = 21.dp,
                                        isCircular = true
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = type.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = yjColors.primaryBlueText
                                        )
                                        Text(
                                            text = DateUtils.formatDateTime(session.startTimeMillis),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = yjColors.secondaryBlueText
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = formatDurationShort(session.durationSeconds),
                                        style = MonoMetricSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = yjColors.primaryBlueText
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.getDefault(),
                                            "%.2f km • %.0f kcal",
                                            session.distanceKm,
                                            session.caloriesKcal
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = yjColors.secondaryBlueText
                                    )
                                    if (session.avgBpm != null) {
                                        Text(
                                            text = "Avg ${session.avgBpm} BPM",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = yjColors.buttonOrange
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showCyclingDistanceDialog) {
        CyclingDistanceDialog(
            onDismiss = {
                showCyclingDistanceDialog = false
                onFinishWorkout(0.0)
            },
            onConfirm = { distKm ->
                showCyclingDistanceDialog = false
                onFinishWorkout(distKm)
            }
        )
    }
}

@Composable
private fun WorkoutStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val yjColors = LocalYjColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(yjColors.lightBluePlate.copy(alpha = 0.7f))
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = yjColors.secondaryBlueText
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoMetricSmall,
            fontWeight = FontWeight.Bold,
            color = yjColors.primaryBlueText
        )
    }
}

@Composable
private fun CyclingDistanceDialog(
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val yjColors = LocalYjColors.current
    var distanceText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = yjColors.cardBackground,
        title = { PrimaryTextPill(text = "Cycling Distance (Optional)") },
        text = {
            Column {
                Text(
                    text = "Enter distance recorded by your bike computer (km), or skip to save duration & calories only.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = yjColors.secondaryBlueText
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = distanceText,
                    onValueChange = { raw ->
                        distanceText = raw.filter { it.isDigit() || it == '.' }.take(6)
                    },
                    label = { Text("Distance (km)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = yjColors.buttonOrange,
                        unfocusedBorderColor = yjColors.cardBorder,
                        focusedTextColor = yjColors.primaryBlueText,
                        unfocusedTextColor = yjColors.primaryBlueText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            YjPrimaryButton(onClick = {
                onConfirm(distanceText.toDoubleOrNull()?.coerceIn(0.0, 500.0) ?: 0.0)
            }) {
                Text("Save Workout")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Skip Distance", color = yjColors.secondaryBlueText)
            }
        }
    )
}

private fun activityVisual(type: WorkoutActivityType): Pair<ImageVector, Icon3DStyle> = when (type) {
    WorkoutActivityType.WALKING -> Icons.AutoMirrored.Filled.DirectionsWalk to Icon3DStyle.GREEN
    WorkoutActivityType.RUNNING -> Icons.AutoMirrored.Filled.DirectionsRun to Icon3DStyle.ORANGE
    WorkoutActivityType.CYCLING -> Icons.AutoMirrored.Filled.DirectionsBike to Icon3DStyle.BLUE
}

private fun formatDurationHms(totalSeconds: Long): String {
    val h = totalSeconds / 3600L
    val m = (totalSeconds % 3600L) / 60L
    val s = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

private fun formatDurationShort(totalSeconds: Long): String {
    val m = totalSeconds / 60L
    val s = totalSeconds % 60L
    return if (m > 0) "${m}m ${s}s" else "${s}s"
}
