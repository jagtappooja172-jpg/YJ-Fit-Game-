package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.CelebrationEvent
import com.example.ui.UiEvent
import com.example.ui.UiState
import com.example.ui.YjFitSnapshot
import com.example.ui.YjFitViewModel
import com.example.ui.components.Icon3DStyle
import com.example.ui.components.PrimaryTextPill
import com.example.ui.components.ThreeDIconBadge
import com.example.ui.components.YjPrimaryButton
import com.example.ui.screens.ActivityReportsScreen
import com.example.ui.screens.AppTab
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.WorkoutScreen
import com.example.ui.theme.LocalYjColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.YjFitGameTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: YjFitViewModel = viewModel()
            val darkTheme by viewModel.darkThemeEnabled.collectAsStateWithLifecycle()
            YjFitGameTheme(darkTheme = darkTheme) {
                YjFitRootApp(viewModel = viewModel)
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navDestinations = listOf(
    NavDestination(AppTab.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(AppTab.WORKOUT, R.string.nav_workout, Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_workout"),
    NavDestination(AppTab.CHALLENGES, R.string.nav_challenges, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_challenges"),
    NavDestination(AppTab.ANALYTICS, R.string.nav_analytics, Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_analytics"),
    NavDestination(AppTab.PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun YjFitRootApp(viewModel: YjFitViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val celebration by viewModel.celebration.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var workoutFocus by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = currentTab != AppTab.HOME) {
        currentTab = AppTab.HOME
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.saveProfileAvatar(uri)
        }
    }

    val activityPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        viewModel.refreshStepSensor()
        val activityGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            results[Manifest.permission.ACTIVITY_RECOGNITION] == true
        } else true
        coroutineScope.launch {
            snackbarHostState.showSnackbar(
                if (activityGranted) "Step counter permission enabled."
                else "Activity permission denied. Step counting stays paused."
            )
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Notification permission denied; reminders won't display alerts.")
            }
        }
    }

    val blePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshBleAvailability()
        if (viewModel.hasBlePermissions()) {
            viewModel.startBleScan()
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Bluetooth permission is required to scan heart-rate monitors.")
            }
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                try {
                    val csv = viewModel.generateCsvContent()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    }
                    snackbarHostState.showSnackbar("CSV fitness history saved.")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Failed to save CSV: ${e.localizedMessage ?: "error"}")
                }
            }
        }
    }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                try {
                    val json = viewModel.generateJsonContent()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    snackbarHostState.showSnackbar("JSON fitness backup saved.")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Failed to save JSON: ${e.localizedMessage ?: "error"}")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is UiEvent.ShareFile -> {
                    runCatching { context.startActivity(event.intent) }
                }
            }
        }
    }

    val requestStepPermissions = {
        val perms = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Manifest.permission.ACTIVITY_RECOGNITION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (perms.isNotEmpty()) {
            activityPermissionLauncher.launch(perms.toTypedArray())
        } else {
            viewModel.refreshStepSensor()
        }
    }

    val requestNotificationsOnly = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val yjColors = LocalYjColors.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = yjColors.mainBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = PureWhite,
                        contentColor = yjColors.primaryBlueText,
                        actionColor = yjColors.buttonOrange
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    Surface(
                        shadowElevation = 14.dp,
                        color = yjColors.navBarBackground,
                        modifier = Modifier.border(1.dp, yjColors.cardBorder)
                    ) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = yjColors.navBarBackground,
                            tonalElevation = 0.dp
                        ) {
                            navDestinations.forEach { dest ->
                                val selected = currentTab == dest.tab
                                val label = stringResource(dest.labelRes)
                                val iconScale by animateFloatAsState(
                                    targetValue = if (selected) 1.12f else 1f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "nav_icon_scale"
                                )
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (dest.tab == AppTab.WORKOUT && currentTab != AppTab.WORKOUT) {
                                            workoutFocus = "workout"
                                        }
                                        currentTab = dest.tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label,
                                            modifier = Modifier.graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PureWhite,
                                        selectedTextColor = yjColors.buttonOrange,
                                        indicatorColor = yjColors.buttonOrange,
                                        unselectedIconColor = yjColors.primaryBlueText,
                                        unselectedTextColor = yjColors.secondaryBlueText
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = yjColors.navBarBackground,
                        modifier = Modifier
                            .shadow(8.dp)
                            .border(1.dp, yjColors.cardBorder)
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            val label = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (dest.tab == AppTab.WORKOUT && currentTab != AppTab.WORKOUT) {
                                        workoutFocus = "workout"
                                    }
                                    currentTab = dest.tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = PureWhite,
                                    selectedTextColor = yjColors.buttonOrange,
                                    indicatorColor = yjColors.buttonOrange,
                                    unselectedIconColor = yjColors.primaryBlueText,
                                    unselectedTextColor = yjColors.secondaryBlueText
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp)

                    when (val state = uiState) {
                        UiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(yjColors.mainBackground),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = PureWhite)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Loading YJ Fit Game...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = yjColors.onMainBgPrimary
                                    )
                                }
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        is UiState.Success -> {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = {
                                    (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 28 })
                                        .togetherWith(fadeOut(tween(130)))
                                },
                                label = "tab_transition"
                            ) { tab ->
                                TabContent(
                                    snapshot = state.data,
                                    currentTab = tab,
                                    workoutFocus = workoutFocus,
                                    isExpanded = isExpanded,
                                    viewModel = viewModel,
                                    onNavigateTo = { nextTab, focus ->
                                        workoutFocus = focus
                                        currentTab = nextTab
                                    },
                                    onPickProfilePhoto = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onRequestStepPermissions = requestStepPermissions,
                                    onRequestBlePermissions = {
                                        blePermissionLauncher.launch(viewModel.requiredBlePermissions())
                                    },
                                    onRequestNotificationPermission = requestNotificationsOnly,
                                    onSaveCsvExport = { saveCsvLauncher.launch("yj_fit_history.csv") },
                                    onSaveJsonExport = { saveJsonLauncher.launch("yj_fit_history.json") },
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    celebration?.let { event ->
        CelebrationDialog(
            event = event,
            onDismiss = viewModel::dismissCelebration
        )
    }
}

@Composable
private fun TabContent(
    snapshot: YjFitSnapshot,
    currentTab: AppTab,
    workoutFocus: String?,
    isExpanded: Boolean,
    viewModel: YjFitViewModel,
    onNavigateTo: (AppTab, String?) -> Unit,
    onPickProfilePhoto: () -> Unit,
    onRequestStepPermissions: () -> Unit,
    onRequestBlePermissions: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSaveCsvExport: () -> Unit,
    onSaveJsonExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (currentTab) {
        AppTab.HOME -> DashboardScreen(
            snapshot = snapshot,
            isExpandedWidth = isExpanded,
            onRequestActivityPermission = onRequestStepPermissions,
            onClaimMission = viewModel::claimMission,
            onNavigateTo = onNavigateTo,
            modifier = modifier
        )
        AppTab.WORKOUT -> WorkoutScreen(
            snapshot = snapshot,
            initialFocusSection = workoutFocus,
            onSelectWorkoutType = viewModel::selectWorkoutType,
            onStartWorkout = viewModel::startWorkout,
            onPauseWorkout = viewModel::pauseWorkout,
            onResumeWorkout = viewModel::resumeWorkout,
            onFinishWorkout = viewModel::finishWorkout,
            onDiscardWorkout = viewModel::discardWorkout,
            onRequestBlePermissions = onRequestBlePermissions,
            onStartBleScan = viewModel::startBleScan,
            onStopBleScan = viewModel::stopBleScan,
            onConnectBleDevice = viewModel::connectBleDevice,
            onDisconnectBle = viewModel::disconnectBle,
            onSaveBpmSnapshot = viewModel::saveConnectedBpmSnapshot,
            onLogStress = viewModel::logStress,
            onLogEnergy = viewModel::logEnergy,
            modifier = modifier
        )
        AppTab.CHALLENGES -> ArenaScreen(
            snapshot = snapshot,
            onClaimMission = viewModel::claimMission,
            onToggleLeaderboardOptIn = viewModel::setLeaderboardOptIn,
            modifier = modifier
        )
        AppTab.ANALYTICS -> ActivityReportsScreen(
            snapshot = snapshot,
            onRequestActivityAndNotificationPermissions = onRequestStepPermissions,
            onToggleBackgroundTracking = viewModel::toggleBackgroundTracking,
            onUpdateDailyGoal = viewModel::updateDailyGoal,
            onShareExport = viewModel::shareExport,
            modifier = modifier
        )
        AppTab.PROFILE -> ProfileSettingsScreen(
            snapshot = snapshot,
            onPickProfilePhoto = onPickProfilePhoto,
            onUpdateProfile = viewModel::updateProfile,
            onToggleDarkTheme = viewModel::setDarkTheme,
            onToggleBackgroundTracking = viewModel::toggleBackgroundTracking,
            onToggleReminders = viewModel::setReminders,
            onToggleLeaderboardOptIn = viewModel::setLeaderboardOptIn,
            onSaveCsvExport = onSaveCsvExport,
            onSaveJsonExport = onSaveJsonExport,
            onShareExport = viewModel::shareExport,
            onClearAllData = viewModel::clearAllFitnessData,
            onRequestNotificationPermission = onRequestNotificationPermission,
            modifier = modifier
        )
    }
}

@Composable
private fun CelebrationDialog(
    event: CelebrationEvent,
    onDismiss: () -> Unit
) {
    val yjColors = LocalYjColors.current
    val popScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "celebration_pop"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = yjColors.cardBackground,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = popScale
                        scaleY = popScale
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ThreeDIconBadge(
                    icon = Icons.Filled.EmojiEvents,
                    contentDescription = "Celebration",
                    style = Icon3DStyle.GOLD,
                    size = 64.dp,
                    iconSize = 34.dp,
                    isCircular = true
                )
                Spacer(modifier = Modifier.height(10.dp))
                PrimaryTextPill(
                    text = when (event) {
                        is CelebrationEvent.LevelUp -> "Level Up!"
                        is CelebrationEvent.BadgeUnlocked -> "Badge Unlocked!"
                    }
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (event) {
                    is CelebrationEvent.LevelUp -> {
                        Text(
                            text = "Level ${event.newLevel.level} • ${event.newLevel.title}",
                            style = MaterialTheme.typography.titleLarge,
                            color = yjColors.primaryBlueText,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your real activity earned ${"%,d".format(event.newLevel.totalXp)} total XP. Keep pushing!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = yjColors.secondaryBlueText,
                            textAlign = TextAlign.Center
                        )
                    }
                    is CelebrationEvent.BadgeUnlocked -> {
                        Text(
                            text = event.badge.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = yjColors.primaryBlueText,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = event.badge.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = yjColors.secondaryBlueText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        },
        confirmButton = {
            YjPrimaryButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Awesome!")
            }
        }
    )
}
