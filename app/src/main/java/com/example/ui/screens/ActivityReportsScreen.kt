package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DateUtils
import com.example.sensor.StepSensorState
import com.example.ui.YjFitSnapshot
import com.example.ui.components.ActionBannerCard
import com.example.ui.components.ChartPoint
import com.example.ui.components.Icon3DStyle
import com.example.ui.components.MetricTag
import com.example.ui.components.MonochromeBarChart
import com.example.ui.components.PrimaryTextPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.ThreeDCard
import com.example.ui.components.ThreeDIconBadge
import com.example.ui.components.ThreeDSegmentedBar
import com.example.ui.components.YjPrimaryButton
import com.example.ui.theme.EmeraldMain
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.LocalYjColors
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.PureWhite
import java.util.Locale
import kotlin.math.roundToInt

private enum class ReportPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

private enum class ChartMetric(val label: String) {
    STEPS("Steps"),
    CALORIES("Calories"),
    DISTANCE("Distance")
}

@Composable
fun ActivityReportsScreen(
    snapshot: YjFitSnapshot,
    onRequestActivityAndNotificationPermissions: () -> Unit,
    onToggleBackgroundTracking: (Boolean) -> Unit,
    onUpdateDailyGoal: (Int) -> Unit,
    onShareExport: (isCsv: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val yjColors = LocalYjColors.current
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.WEEKLY) }
    var selectedMetricIdx by remember { mutableIntStateOf(0) }
    var showGoalDialog by remember { mutableStateOf(false) }

    val prefs = snapshot.preferences
    val dayMap = remember(snapshot.recentStepDays) {
        snapshot.recentStepDays.associateBy { it.dateKey }
    }
    val selectedMetric = ChartMetric.entries[selectedMetricIdx]

    val periodDayKeys = remember(selectedPeriod) {
        when (selectedPeriod) {
            ReportPeriod.DAILY -> listOf(DateUtils.todayKey())
            ReportPeriod.WEEKLY -> DateUtils.recentDayKeys(7)
            ReportPeriod.MONTHLY -> DateUtils.recentDayKeys(30)
        }
    }

    val chartPoints = remember(dayMap, periodDayKeys, selectedMetric, selectedPeriod) {
        periodDayKeys.map { key ->
            val entity = dayMap[key]
            val label = when (selectedPeriod) {
                ReportPeriod.DAILY -> "Today"
                ReportPeriod.WEEKLY -> DateUtils.shortDayLabel(key)
                ReportPeriod.MONTHLY -> DateUtils.monthDayLabel(key)
            }
            when (selectedMetric) {
                ChartMetric.STEPS -> {
                    val v = entity?.steps ?: 0L
                    ChartPoint(label, v.toFloat(), "%,d steps".format(v))
                }
                ChartMetric.CALORIES -> {
                    val v = entity?.caloriesKcal ?: 0.0
                    ChartPoint(label, v.toFloat(), String.format(Locale.getDefault(), "%.0f kcal", v))
                }
                ChartMetric.DISTANCE -> {
                    val v = entity?.distanceKm ?: 0.0
                    ChartPoint(label, v.toFloat(), String.format(Locale.getDefault(), "%.2f km", v))
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(yjColors.mainBackground, yjColors.mainBackgroundBottom)
                )
            ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "activity_header") {
            SectionHeader(
                title = "Analytics & Reports",
                subtitle = "Daily, weekly & monthly step, calorie & distance telemetry",
                trailing = {
                    YjPrimaryButton(
                        onClick = { showGoalDialog = true },
                        modifier = Modifier.testTag("edit_step_goal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit step goal",
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text("${"%,d".format(prefs.dailyStepGoal)}")
                    }
                }
            )
        }

        if (snapshot.stepSensorState == StepSensorState.PermissionRequired) {
            item(key = "activity_perm_card") {
                ActionBannerCard(
                    icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                    title = "Activity Permission Needed",
                    description = "Grant physical activity permission so YJ Fit Game can read your hardware step sensor.",
                    actionLabel = "Allow Step Tracking",
                    testTag = "activity_grant_permission_button",
                    onAction = onRequestActivityAndNotificationPermissions
                )
            }
        } else if (snapshot.stepSensorState == StepSensorState.Unavailable) {
            item(key = "activity_sensor_unavailable") {
                ThreeDCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.SensorsOff,
                            contentDescription = "No step sensor",
                            style = Icon3DStyle.BLUE
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.step_sensor_unavailable),
                            style = MaterialTheme.typography.bodyMedium,
                            color = yjColors.secondaryBlueText
                        )
                    }
                }
            }
        }

        // Personal Goal Progress Card
        item(key = "personal_goal_progress") {
            val weeklyGoal = prefs.dailyStepGoal * 7L
            val stepGoalFrac = if (prefs.dailyStepGoal > 0) (snapshot.todaySteps.toFloat() / prefs.dailyStepGoal).coerceIn(0f, 1f) else 0f
            val activeGoalFrac = if (prefs.activeMinutesGoal > 0) (snapshot.todayActiveMinutes.toFloat() / prefs.activeMinutesGoal).coerceIn(0f, 1f) else 0f
            val weeklyGoalFrac = if (weeklyGoal > 0) (snapshot.weeklyStepsTotal.toFloat() / weeklyGoal).coerceIn(0f, 1f) else 0f

            ThreeDCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.TrackChanges,
                            contentDescription = "Personal Goal Progress",
                            style = Icon3DStyle.GREEN,
                            size = 38.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        PrimaryTextPill(text = "Personal Goal Progress")
                    }
                    MetricTag(label = "${(stepGoalFrac * 100).roundToInt()}% Today", highlighted = stepGoalFrac >= 1f)
                }
                Spacer(modifier = Modifier.height(12.dp))

                GoalProgressRow(
                    label = "Daily Step Goal",
                    valueText = "${"%,d".format(snapshot.todaySteps)} / ${"%,d".format(prefs.dailyStepGoal)}",
                    fraction = stepGoalFrac
                )
                Spacer(modifier = Modifier.height(10.dp))
                GoalProgressRow(
                    label = "Active Time Goal",
                    valueText = "${snapshot.todayActiveMinutes} / ${prefs.activeMinutesGoal} min",
                    fraction = activeGoalFrac
                )
                Spacer(modifier = Modifier.height(10.dp))
                GoalProgressRow(
                    label = "Weekly Step Target",
                    valueText = "${"%,d".format(snapshot.weeklyStepsTotal)} / ${"%,d".format(weeklyGoal)}",
                    fraction = weeklyGoalFrac
                )
            }
        }

        // Period Selector Chips
        item(key = "period_tabs") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        label = { Text(period.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = yjColors.buttonOrange,
                            selectedLabelColor = PureWhite,
                            containerColor = PureWhite,
                            labelColor = yjColors.primaryBlueText
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("period_${period.name.lowercase()}")
                    )
                }
            }
        }

        // Report Summary + Metric Switcher (Steps / Calories / Distance)
        item(key = "report_summary_card") {
            val keySet = periodDayKeys.toSet()
            val daysWindow = snapshot.recentStepDays.filter { it.dateKey in keySet }
            val totalSteps = daysWindow.sumOf { it.steps }
            val totalDistance = daysWindow.sumOf { it.distanceKm }
            val totalCalories = daysWindow.sumOf { it.caloriesKcal }
            val goalsHit = daysWindow.count { it.steps >= it.goalSteps }

            ThreeDCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryTextPill(text = "${selectedPeriod.label} Report")
                    MetricTag(label = "$goalsHit GOALS HIT", highlighted = goalsHit > 0)
                }
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("STEPS", style = MaterialTheme.typography.labelSmall, color = yjColors.secondaryBlueText)
                        Text("%,d".format(totalSteps), style = MonoMetricMedium, color = yjColors.primaryBlueText)
                    }
                    Column {
                        Text("DISTANCE (EST.)", style = MaterialTheme.typography.labelSmall, color = yjColors.secondaryBlueText)
                        Text(String.format(Locale.getDefault(), "%.2f km", totalDistance), style = MonoMetricMedium, color = yjColors.primaryBlueText)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("CALORIES (EST.)", style = MaterialTheme.typography.labelSmall, color = yjColors.secondaryBlueText)
                        Text(String.format(Locale.getDefault(), "%.0f kcal", totalCalories), style = MonoMetricMedium, color = yjColors.primaryBlueText)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                ThreeDSegmentedBar(
                    options = ChartMetric.entries.map { it.label },
                    selectedIndex = selectedMetricIdx,
                    onSelect = { selectedMetricIdx = it },
                    testTagPrefix = "analytics_metric"
                )
                Spacer(modifier = Modifier.height(14.dp))

                val goalForMetric: Float? = when (selectedMetric) {
                    ChartMetric.STEPS -> prefs.dailyStepGoal.toFloat()
                    ChartMetric.CALORIES -> null
                    ChartMetric.DISTANCE -> null
                }

                MonochromeBarChart(
                    points = chartPoints,
                    goalValue = goalForMetric,
                    accentBarColor = when (selectedMetric) {
                        ChartMetric.STEPS -> yjColors.buttonOrange
                        ChartMetric.CALORIES -> EmeraldMain
                        ChartMetric.DISTANCE -> InfoBlue
                    },
                    emptyText = "Walk with your device to populate ${selectedMetric.label.lowercase()} history."
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Distance and calories are calculated estimates using your height (${prefs.heightCm} cm) and weight (${prefs.weightKg.roundToInt()} kg).",
                    style = MaterialTheme.typography.labelSmall,
                    color = yjColors.secondaryBlueText
                )
            }
        }

        // Background Tracking Control
        item(key = "background_tracking_card") {
            ThreeDCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Background Step Service",
                            style = MaterialTheme.typography.titleMedium,
                            color = yjColors.primaryBlueText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (snapshot.isStepHardwareSupported) {
                                "Keeps counting steps via a low-priority health notification when minimized."
                            } else {
                                "Requires a hardware step counter sensor."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = yjColors.secondaryBlueText
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = prefs.backgroundTrackingEnabled,
                        enabled = snapshot.isStepHardwareSupported,
                        onCheckedChange = { wantEnabled ->
                            if (wantEnabled && snapshot.stepSensorState == StepSensorState.PermissionRequired) {
                                onRequestActivityAndNotificationPermissions()
                            } else {
                                if (wantEnabled) onRequestActivityAndNotificationPermissions()
                                onToggleBackgroundTracking(wantEnabled)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureWhite,
                            checkedTrackColor = yjColors.buttonOrange,
                            uncheckedThumbColor = yjColors.primaryBlueText,
                            uncheckedTrackColor = yjColors.deepTrack
                        ),
                        modifier = Modifier.testTag("activity_background_tracking_switch")
                    )
                }
            }
        }

        // Quick Export Report Actions
        item(key = "quick_export_card") {
            ThreeDCard {
                PrimaryTextPill(text = "Export Activity Report")
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Share your full fitness history as CSV or JSON.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = yjColors.secondaryBlueText
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    YjPrimaryButton(
                        onClick = { onShareExport(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activity_share_csv_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = "Share CSV", modifier = Modifier.padding(end = 6.dp))
                        Text("Share CSV")
                    }
                    YjPrimaryButton(
                        onClick = { onShareExport(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activity_share_json_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = "Share JSON", modifier = Modifier.padding(end = 6.dp))
                        Text("Share JSON")
                    }
                }
            }
        }

        // Daily Log Breakdown
        if (snapshot.recentStepDays.isNotEmpty()) {
            item(key = "history_header") {
                SectionHeader(title = "Recorded Days", subtitle = "Hardware-counted daily history")
            }
            items(snapshot.recentStepDays, key = { it.dateKey }) { day ->
                ThreeDCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = DateUtils.monthDayLabel(day.dateKey),
                                style = MaterialTheme.typography.titleMedium,
                                color = yjColors.primaryBlueText
                            )
                            Text(
                                text = String.format(
                                    Locale.getDefault(),
                                    "%.2f km • %.0f kcal est.",
                                    day.distanceKm,
                                    day.caloriesKcal
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = yjColors.secondaryBlueText
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "%,d".format(day.steps),
                                style = MonoMetricMedium,
                                color = yjColors.primaryBlueText
                            )
                            MetricTag(
                                label = if (day.steps >= day.goalSteps) "Goal Met" else "Goal ${"%,d".format(day.goalSteps)}",
                                highlighted = day.steps >= day.goalSteps
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showGoalDialog) {
        StepGoalDialog(
            currentGoal = prefs.dailyStepGoal,
            onDismiss = { showGoalDialog = false },
            onConfirm = {
                onUpdateDailyGoal(it)
                showGoalDialog = false
            }
        )
    }
}

@Composable
private fun GoalProgressRow(
    label: String,
    valueText: String,
    fraction: Float
) {
    val yjColors = LocalYjColors.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = yjColors.primaryBlueText)
            Text(valueText, style = MonoMetricSmall, color = yjColors.secondaryBlueText)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = yjColors.buttonOrange,
            trackColor = yjColors.deepTrack
        )
    }
}

@Composable
private fun StepGoalDialog(
    currentGoal: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val yjColors = LocalYjColors.current
    var sliderGoal by remember(currentGoal) { mutableFloatStateOf(currentGoal.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = yjColors.cardBackground,
        title = { PrimaryTextPill(text = "Customize Daily Step Goal") },
        text = {
            Column {
                Text(
                    text = "${"%,d".format((sliderGoal / 500f).roundToInt() * 500)} steps / day",
                    style = MonoMetricMedium,
                    color = yjColors.primaryBlueText
                )
                Spacer(modifier = Modifier.height(12.dp))
                Slider(
                    value = sliderGoal,
                    onValueChange = { sliderGoal = it },
                    valueRange = 2000f..25000f,
                    steps = 45,
                    colors = SliderDefaults.colors(
                        thumbColor = yjColors.buttonOrange,
                        activeTrackColor = yjColors.buttonOrange,
                        inactiveTrackColor = yjColors.deepTrack
                    )
                )
                Text(
                    text = "Recommended baseline is 8,000 steps per day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = yjColors.secondaryBlueText
                )
            }
        },
        confirmButton = {
            YjPrimaryButton(
                onClick = { onConfirm(((sliderGoal / 500f).roundToInt() * 500).coerceIn(1000, 50000)) },
                modifier = Modifier.testTag("save_step_goal_confirm")
            ) {
                Text("Save Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = yjColors.secondaryBlueText)
            }
        }
    )
}
