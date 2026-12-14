package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DateUtils
import com.example.domain.MissionItem
import com.example.sensor.BleHeartRateState
import com.example.sensor.StepSensorState
import com.example.ui.YjFitSnapshot
import com.example.ui.components.ActionBannerCard
import com.example.ui.components.AnimatedStepRing
import com.example.ui.components.ChartPoint
import com.example.ui.components.Icon3DStyle
import com.example.ui.components.MetricTag
import com.example.ui.components.MonochromeBarChart
import com.example.ui.components.PrimaryTextPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.ThreeDCard
import com.example.ui.components.ThreeDIconBadge
import com.example.ui.components.YjPrimaryButton
import com.example.ui.theme.EmeraldMain
import com.example.ui.theme.LocalYjColors
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.PureWhite
import java.util.Calendar
import java.util.Locale

enum class AppTab {
    HOME, WORKOUT, CHALLENGES, ANALYTICS, PROFILE
}

@Composable
fun DashboardScreen(
    snapshot: YjFitSnapshot,
    isExpandedWidth: Boolean,
    onRequestActivityPermission: () -> Unit,
    onClaimMission: (MissionItem) -> Unit,
    onNavigateTo: (AppTab, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val yjColors = LocalYjColors.current
    val prefs = snapshot.preferences
    val liveBpm: Int? = (snapshot.bleState as? BleHeartRateState.Connected)?.bpm

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    val dayMap = remember(snapshot.recentStepDays) {
        snapshot.recentStepDays.associateBy { it.dateKey }
    }
    val weeklyChartPoints = remember(dayMap) {
        DateUtils.recentDayKeys(7).map { key ->
            val steps = dayMap[key]?.steps ?: 0L
            ChartPoint(
                label = DateUtils.shortDayLabel(key),
                value = steps.toFloat(),
                detail = "%,d steps".format(steps)
            )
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
        // 1. Hero 3D Welcome + Level + XP Card
        item(key = "hero_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, MaterialTheme.shapes.large)
                    .clip(MaterialTheme.shapes.large)
                    .border(1.5.dp, PureWhite.copy(alpha = 0.35f), MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_fit_3d_hero_1797274933171),
                    contentDescription = "YJ Fit Game 3D fitness arena",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    EmeraldMain.copy(alpha = 0.72f),
                                    Color(0xFF0F6B33).copy(alpha = 0.90f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.yj_fit_logo),
                                    contentDescription = "YJ Fit Game logo",
                                    modifier = Modifier
                                        .size(54.dp)
                                        .shadow(6.dp, CircleShape)
                                        .clip(CircleShape)
                                        .border(2.dp, PureWhite, CircleShape),
                                    contentScale = ContentScale.Fit
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "$greeting • ${stringResource(R.string.brand_wordmark)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFDCFCE7)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    PrimaryTextPill(text = "Welcome, ${prefs.displayName}")
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .shadow(4.dp, RoundedCornerShape(12.dp))
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(yjColors.buttonOrange)
                                    .border(1.dp, PureWhite.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Whatshot,
                                    contentDescription = "Current streak",
                                    tint = PureWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${prefs.currentStreakDays}D",
                                    style = MonoMetricSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite
                                )
                            }
                        }

                        // Level & XP Progress Pill inside Hero
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(PureWhite.copy(alpha = 0.95f))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "LVL ${snapshot.levelProgress.level} • ${snapshot.levelProgress.title.uppercase()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = yjColors.primaryBlueText
                                )
                                Text(
                                    text = "${"%,d".format(snapshot.levelProgress.totalXp)} XP",
                                    style = MonoMetricSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = yjColors.buttonOrange
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { snapshot.levelProgress.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = yjColors.buttonOrange,
                                trackColor = yjColors.deepTrack
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${snapshot.levelProgress.xpIntoLevel} / ${snapshot.levelProgress.xpNeededForNextLevel} XP to Level ${snapshot.levelProgress.level + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = yjColors.secondaryBlueText
                            )
                        }
                    }
                }
            }
        }

        // Sensor Permission / Unavailable Notice
        when (snapshot.stepSensorState) {
            StepSensorState.PermissionRequired -> {
                item(key = "step_permission_banner") {
                    ActionBannerCard(
                        icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                        title = "Enable Step Counter Sensor",
                        description = "Allow physical activity recognition to count real walking steps directly from your phone.",
                        actionLabel = "Grant Step Permission",
                        testTag = "grant_step_permission_button",
                        onAction = onRequestActivityPermission
                    )
                }
            }
            StepSensorState.Unavailable -> {
                item(key = "step_unavailable_banner") {
                    ThreeDCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ThreeDIconBadge(
                                icon = Icons.Filled.SensorsOff,
                                contentDescription = "Step sensor unavailable",
                                style = Icon3DStyle.BLUE
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Step Hardware Unavailable",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = yjColors.primaryBlueText
                                )
                                Text(
                                    text = stringResource(R.string.step_sensor_unavailable),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = yjColors.secondaryBlueText
                                )
                            }
                        }
                    }
                }
            }
            else -> Unit
        }

        // 2. 3D Animated Step Counter & Goal Ring + Daily Metrics Grid
        item(key = "steps_progress_card") {
            ThreeDCard(
                modifier = Modifier.testTag("dashboard_steps_card"),
                onClick = { onNavigateTo(AppTab.ANALYTICS, null) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryTextPill(text = "Daily Goal Progress")
                    MetricTag(
                        label = if (prefs.backgroundTrackingEnabled) "BG Active" else "Foreground",
                        highlighted = prefs.backgroundTrackingEnabled
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (isExpandedWidth) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        AnimatedStepRing(
                            steps = snapshot.todaySteps,
                            goal = prefs.dailyStepGoal,
                            ringSize = 204.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HomeMetricTile(
                                icon = Icons.Filled.LocalFireDepartment,
                                style = Icon3DStyle.ORANGE,
                                label = "CALORIES (EST.)",
                                value = String.format(Locale.getDefault(), "%.0f kcal", snapshot.todayCaloriesKcal)
                            )
                            HomeMetricTile(
                                icon = Icons.Filled.Route,
                                style = Icon3DStyle.BLUE,
                                label = "WALKING DISTANCE",
                                value = String.format(Locale.getDefault(), "%.2f km", snapshot.todayDistanceKm)
                            )
                            HomeMetricTile(
                                icon = Icons.Filled.Timer,
                                style = Icon3DStyle.GREEN,
                                label = "ACTIVE TIME",
                                value = "${snapshot.todayActiveMinutes} min"
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedStepRing(
                            steps = snapshot.todaySteps,
                            goal = prefs.dailyStepGoal,
                            ringSize = 212.dp
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactStatPill(
                            icon = Icons.Filled.LocalFireDepartment,
                            style = Icon3DStyle.ORANGE,
                            label = "CALORIES",
                            value = String.format(Locale.getDefault(), "%.0f kcal", snapshot.todayCaloriesKcal),
                            modifier = Modifier.weight(1f)
                        )
                        CompactStatPill(
                            icon = Icons.Filled.Route,
                            style = Icon3DStyle.BLUE,
                            label = "DISTANCE",
                            value = String.format(Locale.getDefault(), "%.2f km", snapshot.todayDistanceKm),
                            modifier = Modifier.weight(1f)
                        )
                        CompactStatPill(
                            icon = Icons.Filled.Timer,
                            style = Icon3DStyle.GREEN,
                            label = "ACTIVE TIME",
                            value = "${snapshot.todayActiveMinutes} min",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Daily Fitness Score + Quick Action Buttons
        item(key = "fitness_score_and_actions") {
            ThreeDCard(modifier = Modifier.testTag("dashboard_fitness_score_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.Speed,
                            contentDescription = "Daily Fitness Score",
                            style = Icon3DStyle.GREEN,
                            size = 44.dp,
                            iconSize = 22.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Daily Fitness Score",
                                style = MaterialTheme.typography.titleMedium,
                                color = yjColors.primaryBlueText
                            )
                            Text(
                                text = "Steps, active minutes & wellness check-ins",
                                style = MaterialTheme.typography.bodyMedium,
                                color = yjColors.secondaryBlueText
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(yjColors.emeraldSoftTint)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${snapshot.dailyFitnessScore}/100",
                            style = MonoMetricMedium,
                            color = EmeraldMain
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (snapshot.dailyFitnessScore / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = EmeraldMain,
                    trackColor = yjColors.deepTrack
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Action Buttons
            SectionHeader(
                title = "Quick Actions",
                subtitle = "Jump straight into training, vitals, or challenges"
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                YjPrimaryButton(
                    onClick = { onNavigateTo(AppTab.WORKOUT, "workout") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_workout")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                        contentDescription = "Start Workout",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Workout", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                YjPrimaryButton(
                    onClick = { onNavigateTo(AppTab.WORKOUT, "heart") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_vitals")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Check Vitals",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Vitals", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThreeDCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_challenges"),
                    onClick = { onNavigateTo(AppTab.CHALLENGES, null) },
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.EmojiEvents,
                            contentDescription = "Challenges",
                            style = Icon3DStyle.GOLD,
                            size = 38.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Challenges",
                                style = MaterialTheme.typography.titleMedium,
                                color = yjColors.primaryBlueText,
                                maxLines = 1
                            )
                            Text(
                                text = "${snapshot.missions.count { it.isCompleted && !it.isClaimed }} ready",
                                style = MaterialTheme.typography.labelSmall,
                                color = yjColors.buttonOrange
                            )
                        }
                    }
                }
                ThreeDCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_action_analytics"),
                    onClick = { onNavigateTo(AppTab.ANALYTICS, null) },
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.FitnessCenter,
                            contentDescription = "Analytics",
                            style = Icon3DStyle.BLUE,
                            size = 38.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Analytics",
                                style = MaterialTheme.typography.titleMedium,
                                color = yjColors.primaryBlueText,
                                maxLines = 1
                            )
                            Text(
                                text = "${snapshot.workouts.size} workouts",
                                style = MaterialTheme.typography.labelSmall,
                                color = yjColors.secondaryBlueText
                            )
                        }
                    }
                }
            }
        }

        // 4. Weekly Activity Summary Card
        item(key = "weekly_summary_card") {
            ThreeDCard(
                modifier = Modifier.testTag("dashboard_weekly_summary"),
                onClick = { onNavigateTo(AppTab.ANALYTICS, null) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrimaryTextPill(text = "Weekly Activity Summary")
                    MetricTag(label = "${"%,d".format(snapshot.weeklyStepsTotal)} steps", highlighted = true)
                }
                Spacer(modifier = Modifier.height(10.dp))
                MonochromeBarChart(
                    points = weeklyChartPoints,
                    goalValue = prefs.dailyStepGoal.toFloat(),
                    emptyText = "Walk with your device to build your 7-day activity chart."
                )
            }
        }

        // 5. Live & Self-Reported Vitals Summary
        item(key = "vitals_grid") {
            SectionHeader(
                title = "Live & Self-Reported Vitals",
                subtitle = "Hardware BLE heart rate paired with manual check-ins"
            )
            Spacer(modifier = Modifier.height(6.dp))

            ThreeDCard(
                modifier = Modifier.testTag("dashboard_heart_rate_card"),
                onClick = { onNavigateTo(AppTab.WORKOUT, "heart") }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.Favorite,
                            contentDescription = "Heart Rate",
                            style = Icon3DStyle.ORANGE,
                            size = 40.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        PrimaryTextPill(text = "Heart Rate")
                    }
                    MetricTag(
                        label = if (liveBpm != null) "BLE Live" else "Bluetooth Sensor",
                        highlighted = liveBpm != null
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (liveBpm != null) {
                    Text(
                        text = "$liveBpm BPM",
                        style = MonoMetricMedium,
                        color = yjColors.primaryBlueText
                    )
                    Text(
                        text = "Streaming from ${(snapshot.bleState as BleHeartRateState.Connected).deviceName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = yjColors.secondaryBlueText
                    )
                } else {
                    Text(
                        text = stringResource(R.string.heart_rate_disconnected),
                        style = MaterialTheme.typography.titleMedium,
                        color = yjColors.primaryBlueText
                    )
                    val lastHr = snapshot.latestHeartRate
                    Text(
                        text = if (lastHr != null) {
                            "Last saved reading: ${lastHr.bpm} BPM from ${lastHr.deviceName}"
                        } else {
                            "Pair a compatible Bluetooth Low Energy heart monitor for real BPM."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = yjColors.secondaryBlueText
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThreeDCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_stress_card"),
                    onClick = { onNavigateTo(AppTab.WORKOUT, "stress") }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.Psychology,
                            contentDescription = "Stress Level",
                            style = Icon3DStyle.BLUE,
                            size = 34.dp,
                            iconSize = 18.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Stress", style = MaterialTheme.typography.titleMedium, color = yjColors.primaryBlueText)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = snapshot.latestStress?.let { "${it.level}/10" } ?: "-- / 10",
                        style = MonoMetricMedium,
                        color = yjColors.primaryBlueText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    MetricTag(label = "Manual Entry")
                }

                ThreeDCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_energy_card"),
                    onClick = { onNavigateTo(AppTab.WORKOUT, "energy") }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.BatteryChargingFull,
                            contentDescription = "Energy Level",
                            style = Icon3DStyle.GREEN,
                            size = 34.dp,
                            iconSize = 18.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Energy", style = MaterialTheme.typography.titleMedium, color = yjColors.primaryBlueText)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = snapshot.latestEnergy?.let { "${it.level}/100" } ?: "-- / 100",
                        style = MonoMetricMedium,
                        color = yjColors.primaryBlueText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    MetricTag(label = "Daily Check-In")
                }
            }
        }

        // 6. Wellness Guidance Card
        item(key = "wellness_tip") {
            ThreeDCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThreeDIconBadge(
                        icon = Icons.Filled.Bolt,
                        contentDescription = "Wellness suggestion",
                        style = Icon3DStyle.ORANGE,
                        size = 36.dp,
                        iconSize = 19.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    PrimaryTextPill(text = "Wellness Guidance")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = snapshot.wellnessSuggestion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = yjColors.secondaryBlueText
                )
            }
        }

        // 7. Daily Challenges Preview
        item(key = "daily_missions_preview") {
            SectionHeader(
                title = "Daily Challenges",
                subtitle = "Earn XP from real steps, workouts & check-ins",
                trailing = {
                    TextButton(
                        onClick = { onNavigateTo(AppTab.CHALLENGES, null) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_view_arena_button")
                    ) {
                        Text("All", color = yjColors.onMainBgPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                snapshot.missions.filter { !it.isWeekly }.take(3).forEach { mission ->
                    ThreeDCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mission.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = yjColors.primaryBlueText
                                )
                                Text(
                                    text = "${mission.progressText} • +${mission.xpReward} XP",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = yjColors.secondaryBlueText
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            when {
                                mission.isClaimed -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Challenge claimed",
                                            tint = EmeraldMain,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            "Claimed",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmeraldMain
                                        )
                                    }
                                }
                                mission.isCompleted -> {
                                    YjPrimaryButton(
                                        onClick = { onClaimMission(mission) },
                                        modifier = Modifier.testTag("claim_mission_${mission.id}")
                                    ) {
                                        Text("Claim +${mission.xpReward}")
                                    }
                                }
                                else -> {
                                    MetricTag(label = "In Progress")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { mission.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = yjColors.buttonOrange,
                            trackColor = yjColors.deepTrack
                        )
                    }
                }
            }
        }

        // 8. Achievement Badges Strip
        item(key = "badges_strip") {
            val unlockedCount = snapshot.badges.count { it.unlocked }
            SectionHeader(
                title = "Achievement Badges",
                subtitle = "$unlockedCount of ${snapshot.badges.size} unlocked",
                trailing = {
                    TextButton(
                        onClick = { onNavigateTo(AppTab.CHALLENGES, null) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Challenges", color = yjColors.onMainBgPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(snapshot.badges, key = { it.id }) { badge ->
                    ThreeDCard(
                        modifier = Modifier.width(172.dp),
                        onClick = { onNavigateTo(AppTab.CHALLENGES, null) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThreeDIconBadge(
                                icon = if (badge.unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                                contentDescription = badge.title,
                                style = if (badge.unlocked) Icon3DStyle.GOLD else Icon3DStyle.BLUE,
                                size = 36.dp,
                                iconSize = 18.dp
                            )
                            MetricTag(
                                label = if (badge.unlocked) "Unlocked" else "Locked",
                                highlighted = badge.unlocked
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = badge.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = yjColors.primaryBlueText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = badge.progressHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = yjColors.secondaryBlueText
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun CompactStatPill(
    icon: ImageVector,
    style: Icon3DStyle,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val yjColors = LocalYjColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(yjColors.lightBluePlate)
            .border(1.dp, yjColors.cardBorder, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ThreeDIconBadge(
            icon = icon,
            contentDescription = label,
            style = style,
            size = 32.dp,
            iconSize = 17.dp,
            isCircular = true
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MonoMetricSmall,
            fontWeight = FontWeight.Bold,
            color = yjColors.primaryBlueText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = yjColors.secondaryBlueText,
            maxLines = 1
        )
    }
}

@Composable
private fun HomeMetricTile(
    icon: ImageVector,
    style: Icon3DStyle,
    label: String,
    value: String
) {
    val yjColors = LocalYjColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(yjColors.lightBluePlate)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        ThreeDIconBadge(
            icon = icon,
            contentDescription = label,
            style = style,
            size = 36.dp,
            iconSize = 18.dp,
            isCircular = true
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = yjColors.secondaryBlueText
            )
            Text(
                text = value,
                style = MonoMetricMedium,
                color = yjColors.primaryBlueText
            )
        }
    }
}
