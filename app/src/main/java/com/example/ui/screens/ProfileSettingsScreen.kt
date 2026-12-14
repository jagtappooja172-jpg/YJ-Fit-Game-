package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.FitnessRepository
import com.example.ui.YjFitSnapshot
import com.example.ui.components.Icon3DStyle
import com.example.ui.components.MetricTag
import com.example.ui.components.PrimaryTextPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.ThreeDCard
import com.example.ui.components.ThreeDIconBadge
import com.example.ui.components.YjOutlinedButton
import com.example.ui.components.YjPrimaryButton
import com.example.ui.theme.EmeraldMain
import com.example.ui.theme.LocalYjColors
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProfileSettingsScreen(
    snapshot: YjFitSnapshot,
    onPickProfilePhoto: () -> Unit,
    onUpdateProfile: (name: String, heightCm: Int, weightKg: Float, goal: Int, activeMinsGoal: Int) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleBackgroundTracking: (Boolean) -> Unit,
    onToggleReminders: (Boolean, Int) -> Unit,
    onToggleLeaderboardOptIn: (Boolean) -> Unit,
    onSaveCsvExport: () -> Unit,
    onSaveJsonExport: () -> Unit,
    onShareExport: (isCsv: Boolean) -> Unit,
    onClearAllData: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = snapshot.preferences
    val yjColors = LocalYjColors.current
    val context = LocalContext.current
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    val customAvatarBitmap by produceState<Bitmap?>(initialValue = null, prefs.avatarVersion) {
        value = withContext(Dispatchers.IO) {
            val file = FitnessRepository.avatarFile(context)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }
    }

    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = PureWhite,
        checkedTrackColor = yjColors.buttonOrange,
        uncheckedThumbColor = yjColors.primaryBlueText,
        uncheckedTrackColor = yjColors.deepTrack
    )

    val unlockedBadges = snapshot.badges.count { it.unlocked }
    val lifetimeSteps = snapshot.recentStepDays.sumOf { it.steps }
    val lifetimeDist = snapshot.recentStepDays.sumOf { it.distanceKm }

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
        // 1. Premium User Profile Card (Avatar, Username, Level, XP)
        item(key = "profile_card") {
            SectionHeader(
                title = "Athlete Profile",
                subtitle = "Personal goals, achievements, activity history & app settings"
            )
            Spacer(modifier = Modifier.height(6.dp))
            ThreeDCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clickable(onClick = onPickProfilePhoto)
                                .testTag("profile_avatar_picker")
                        ) {
                            if (customAvatarBitmap != null) {
                                Image(
                                    bitmap = customAvatarBitmap!!.asImageBitmap(),
                                    contentDescription = "User profile picture",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .shadow(6.dp, CircleShape)
                                        .clip(CircleShape)
                                        .border(2.5.dp, yjColors.buttonOrange, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.yj_fit_logo),
                                    contentDescription = "Default athlete avatar",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .shadow(6.dp, CircleShape)
                                        .clip(CircleShape)
                                        .border(2.5.dp, EmeraldMain, CircleShape),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(yjColors.buttonOrange)
                                    .border(1.5.dp, PureWhite, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = "Change photo",
                                    tint = PureWhite,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            PrimaryTextPill(text = prefs.displayName)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "LVL ${snapshot.levelProgress.level} • ${snapshot.levelProgress.title}",
                                style = MaterialTheme.typography.titleMedium,
                                color = yjColors.primaryBlueText
                            )
                            Text(
                                text = "${"%,d".format(snapshot.levelProgress.totalXp)} XP",
                                style = MonoMetricSmall,
                                fontWeight = FontWeight.Bold,
                                color = yjColors.buttonOrange
                            )
                        }
                    }

                    YjOutlinedButton(
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier.testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit Profile", modifier = Modifier.padding(end = 4.dp))
                        Text("Edit")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { snapshot.levelProgress.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = yjColors.buttonOrange,
                    trackColor = yjColors.deepTrack
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(yjColors.lightBluePlate)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ProfileStat("HEIGHT", "${prefs.heightCm} cm")
                    ProfileStat("WEIGHT", "${prefs.weightKg.roundToInt()} kg")
                    ProfileStat("STEP GOAL", "${"%,d".format(prefs.dailyStepGoal)}")
                    ProfileStat("ACTIVE GOAL", "${prefs.activeMinutesGoal}m")
                }
            }
        }

        // 2. Achievements & Activity History Summary
        item(key = "profile_achievements_history") {
            ThreeDCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.EmojiEvents,
                            contentDescription = "Achievements",
                            style = Icon3DStyle.GOLD,
                            size = 38.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        PrimaryTextPill(text = "Achievements & History")
                    }
                    MetricTag(label = "$unlockedBadges/${snapshot.badges.size} Badges", highlighted = unlockedBadges > 0)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("LIFETIME STEPS", style = MaterialTheme.typography.labelSmall, color = yjColors.secondaryBlueText)
                        Text("%,d".format(lifetimeSteps), style = MonoMetricMedium, color = yjColors.primaryBlueText)
                    }
                    Column {
                        Text("DISTANCE", style = MaterialTheme.typography.labelSmall, color = yjColors.secondaryBlueText)
                        Text(String.format(Locale.getDefault(), "%.1f km", lifetimeDist), style = MonoMetricMedium, color = yjColors.primaryBlueText)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("WORKOUTS", style = MaterialTheme.typography.labelSmall, color = yjColors.secondaryBlueText)
                        Text("${snapshot.workouts.size}", style = MonoMetricMedium, color = yjColors.primaryBlueText)
                    }
                }
            }
        }

        // 3. Theme & Reminders (App Settings)
        item(key = "appearance_reminders") {
            ThreeDCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.DarkMode,
                            contentDescription = "Theme mode",
                            style = Icon3DStyle.GREEN,
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Vibrant Green Arena Theme",
                                style = MaterialTheme.typography.titleMedium,
                                color = yjColors.primaryBlueText
                            )
                            Text(
                                text = "Switch between Vibrant Green (#16A34A) and Daylight Mint.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = yjColors.secondaryBlueText
                            )
                        }
                    }
                    Switch(
                        checked = prefs.darkThemeEnabled,
                        onCheckedChange = onToggleDarkTheme,
                        colors = switchColors,
                        modifier = Modifier.testTag("dark_mode_switch")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.Notifications,
                            contentDescription = "Daily reminders",
                            style = Icon3DStyle.ORANGE,
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Daily Check-In Reminders",
                                style = MaterialTheme.typography.titleMedium,
                                color = yjColors.primaryBlueText
                            )
                            Text(
                                text = "Local reminder at ${prefs.reminderHour}:00 for steps, stress & energy.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = yjColors.secondaryBlueText
                            )
                        }
                    }
                    Switch(
                        checked = prefs.remindersEnabled,
                        onCheckedChange = { enable ->
                            if (enable) onRequestNotificationPermission()
                            onToggleReminders(enable, prefs.reminderHour)
                        },
                        colors = switchColors,
                        modifier = Modifier.testTag("reminders_switch")
                    )
                }

                if (prefs.remindersEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Reminder Time",
                        style = MaterialTheme.typography.labelLarge,
                        color = yjColors.primaryBlueText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(9, 13, 19, 21).forEach { hour ->
                            FilterChip(
                                selected = prefs.reminderHour == hour,
                                onClick = { onToggleReminders(true, hour) },
                                label = { Text("${hour}:00") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = yjColors.buttonOrange,
                                    selectedLabelColor = PureWhite,
                                    containerColor = yjColors.lightBluePlate,
                                    labelColor = yjColors.primaryBlueText
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
            }
        }

        // 4. Export Fitness History
        item(key = "export_card") {
            ThreeDCard {
                PrimaryTextPill(text = "Export Fitness History")
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Save or share your steps, workouts, heart-rate logs, stress & energy entries without broad storage permissions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = yjColors.secondaryBlueText
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    YjPrimaryButton(
                        onClick = onSaveCsvExport,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_csv_save")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = "Save CSV", modifier = Modifier.padding(end = 6.dp))
                        Text("Save CSV")
                    }
                    YjOutlinedButton(
                        onClick = { onShareExport(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_csv_share")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share CSV", modifier = Modifier.padding(end = 6.dp))
                        Text("Share CSV")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    YjPrimaryButton(
                        onClick = onSaveJsonExport,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_json_save")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = "Save JSON", modifier = Modifier.padding(end = 6.dp))
                        Text("Save JSON")
                    }
                    YjOutlinedButton(
                        onClick = { onShareExport(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_json_share")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share JSON", modifier = Modifier.padding(end = 6.dp))
                        Text("Share JSON")
                    }
                }
            }
        }

        // 5. Privacy Controls & Storage Disclosure
        item(key = "privacy_card") {
            ThreeDCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.Security,
                            contentDescription = "Privacy controls",
                            style = Icon3DStyle.BLUE,
                            size = 36.dp,
                            iconSize = 18.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        PrimaryTextPill(text = "Privacy & Data Storage")
                    }
                    MetricTag(label = "On-Device")
                }
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Weekly Leaderboard Opt-In",
                            style = MaterialTheme.typography.titleMedium,
                            color = yjColors.primaryBlueText
                        )
                        Text(
                            text = "Optional participation in your weekly step tier standings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = yjColors.secondaryBlueText
                        )
                    }
                    Switch(
                        checked = prefs.leaderboardOptIn,
                        onCheckedChange = onToggleLeaderboardOptIn,
                        colors = switchColors,
                        modifier = Modifier.testTag("privacy_leaderboard_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Background Step Counting",
                            style = MaterialTheme.typography.titleMedium,
                            color = yjColors.primaryBlueText
                        )
                        Text(
                            text = "Uses Android health foreground service when enabled.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = yjColors.secondaryBlueText
                        )
                    }
                    Switch(
                        checked = prefs.backgroundTrackingEnabled,
                        enabled = snapshot.isStepHardwareSupported,
                        onCheckedChange = onToggleBackgroundTracking,
                        colors = switchColors,
                        modifier = Modifier.testTag("privacy_background_steps_switch")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Storage & Privacy: Your steps, workouts, heart-rate logs, stress/energy entries, and avatar remain stored locally on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = yjColors.secondaryBlueText
                )

                Spacer(modifier = Modifier.height(14.dp))
                YjOutlinedButton(
                    onClick = { showClearConfirmDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_data_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteForever,
                        contentDescription = "Clear all data",
                        modifier = Modifier.padding(end = 6.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text("Clear All Fitness History", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            initialName = prefs.displayName,
            initialHeight = prefs.heightCm,
            initialWeight = prefs.weightKg,
            initialGoal = prefs.dailyStepGoal,
            initialActiveGoal = prefs.activeMinutesGoal,
            onDismiss = { showEditProfileDialog = false },
            onConfirm = { name, height, weight, goal, activeMins ->
                onUpdateProfile(name, height, weight, goal, activeMins)
                showEditProfileDialog = false
            }
        )
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            containerColor = yjColors.cardBackground,
            titleContentColor = yjColors.primaryBlueText,
            textContentColor = yjColors.secondaryBlueText,
            title = { Text("Clear Fitness History?") },
            text = {
                Text("This permanently deletes all locally recorded steps, workouts, heart-rate logs, stress/energy entries, XP, and mission claims on this device.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllData()
                        showClearConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_clear_data_button")
                ) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel", color = yjColors.secondaryBlueText)
                }
            }
        )
    }
}

@Composable
private fun ProfileStat(label: String, value: String) {
    val yjColors = LocalYjColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = yjColors.secondaryBlueText
        )
        Text(
            text = value,
            style = MonoMetricSmall,
            fontWeight = FontWeight.Bold,
            color = yjColors.primaryBlueText
        )
    }
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialHeight: Int,
    initialWeight: Float,
    initialGoal: Int,
    initialActiveGoal: Int,
    onDismiss: () -> Unit,
    onConfirm: (name: String, heightCm: Int, weightKg: Float, goal: Int, activeMinsGoal: Int) -> Unit
) {
    val yjColors = LocalYjColors.current
    var name by remember { mutableStateOf(initialName) }
    var heightText by remember { mutableStateOf(initialHeight.toString()) }
    var weightText by remember { mutableStateOf(initialWeight.roundToInt().toString()) }
    var goalText by remember { mutableStateOf(initialGoal.toString()) }
    var activeGoalText by remember { mutableStateOf(initialActiveGoal.toString()) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = yjColors.primaryBlueText,
        unfocusedTextColor = yjColors.primaryBlueText,
        focusedBorderColor = yjColors.buttonOrange,
        unfocusedBorderColor = yjColors.cardBorder,
        focusedLabelColor = yjColors.buttonOrange,
        unfocusedLabelColor = yjColors.secondaryBlueText,
        cursorColor = yjColors.buttonOrange
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = yjColors.cardBackground,
        titleContentColor = yjColors.primaryBlueText,
        textContentColor = yjColors.secondaryBlueText,
        title = { PrimaryTextPill(text = "Edit Profile & Goals") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(32) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { heightText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Height (cm)") },
                    singleLine = true,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Weight (kg)") },
                    singleLine = true,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Daily Step Goal") },
                    singleLine = true,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = activeGoalText,
                    onValueChange = { activeGoalText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Daily Active Minutes Goal") },
                    singleLine = true,
                    colors = fieldColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            YjPrimaryButton(
                onClick = {
                    val h = heightText.toIntOrNull()?.coerceIn(100, 240) ?: initialHeight
                    val w = weightText.toFloatOrNull()?.coerceIn(30f, 250f) ?: initialWeight
                    val g = goalText.toIntOrNull()?.coerceIn(1000, 50000) ?: initialGoal
                    val a = activeGoalText.toIntOrNull()?.coerceIn(10, 240) ?: initialActiveGoal
                    onConfirm(name, h, w, g, a)
                },
                modifier = Modifier.testTag("save_profile_confirm")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = yjColors.secondaryBlueText)
            }
        }
    )
}
