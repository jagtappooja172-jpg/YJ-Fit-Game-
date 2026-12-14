package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DateUtils
import com.example.sensor.BleHeartDevice
import com.example.sensor.BleHeartRateState
import com.example.ui.YjFitSnapshot
import com.example.ui.components.ActionBannerCard
import com.example.ui.components.ChartPoint
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.Icon3DStyle
import com.example.ui.components.MetricTag
import com.example.ui.components.MonochromeTrendChart
import com.example.ui.components.PrimaryTextPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.ThreeDCard
import com.example.ui.components.ThreeDIconBadge
import com.example.ui.components.YjOutlinedButton
import com.example.ui.components.YjPrimaryButton
import com.example.ui.theme.LocalYjColors
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VitalsScreen(
    snapshot: YjFitSnapshot,
    initialFocusSection: String?,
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
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(initialFocusSection) {
        when (initialFocusSection) {
            "heart" -> listState.animateScrollToItem(1)
            "stress" -> listState.animateScrollToItem(2)
            "energy" -> listState.animateScrollToItem(3)
        }
    }

    var selectedStressLevel by remember { mutableIntStateOf(snapshot.latestStress?.level ?: 4) }
    var selectedStressTag by remember { mutableStateOf("Work") }
    var stressNote by remember { mutableStateOf("") }

    var energySlider by remember { mutableFloatStateOf((snapshot.latestEnergy?.level ?: 70).toFloat()) }
    var energyNote by remember { mutableStateOf("") }

    val stressTags = listOf("Work", "Training", "Sleep", "Recovery", "Commute")

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = yjColors.buttonOrange,
        selectedLabelColor = PureWhite,
        containerColor = PureWhite,
        labelColor = yjColors.primaryBlueText
    )

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = yjColors.buttonOrange,
        unfocusedBorderColor = yjColors.cardBorder,
        focusedLabelColor = yjColors.buttonOrange,
        unfocusedLabelColor = yjColors.secondaryBlueText,
        focusedTextColor = yjColors.primaryBlueText,
        unfocusedTextColor = yjColors.primaryBlueText,
        cursorColor = yjColors.buttonOrange
    )

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "vitals_jump_bar") {
            SectionHeader(
                title = "Vitals & Check-Ins",
                subtitle = "BLE heart rate monitors, manual stress & 1–100 energy logs"
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = initialFocusSection == "heart",
                    onClick = { coroutineScope.launch { listState.animateScrollToItem(1) } },
                    label = { Text("Heart Rate") },
                    colors = chipColors,
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
                FilterChip(
                    selected = initialFocusSection == "stress",
                    onClick = { coroutineScope.launch { listState.animateScrollToItem(2) } },
                    label = { Text("Stress") },
                    colors = chipColors,
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
                FilterChip(
                    selected = initialFocusSection == "energy",
                    onClick = { coroutineScope.launch { listState.animateScrollToItem(3) } },
                    label = { Text("Energy") },
                    colors = chipColors,
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
        }

        // 1. HEART RATE (BLE ONLY - ZERO FAKE READINGS)
        item(key = "heart_rate_section") {
            ThreeDCard(modifier = Modifier.testTag("vitals_heart_rate_section")) {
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
                        PrimaryTextPill(text = "Heart Rate Monitor")
                    }
                    MetricTag(label = "BLE 0x180D")
                }
                Spacer(modifier = Modifier.height(10.dp))

                when (val ble = snapshot.bleState) {
                    BleHeartRateState.Unavailable -> {
                        Text(
                            text = stringResource(R.string.heart_rate_disconnected),
                            style = MaterialTheme.typography.titleMedium,
                            color = yjColors.primaryBlueText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.ble_unavailable),
                            style = MaterialTheme.typography.bodyMedium,
                            color = yjColors.secondaryBlueText
                        )
                    }
                    BleHeartRateState.PermissionRequired -> {
                        ActionBannerCard(
                            icon = Icons.Filled.Bluetooth,
                            title = stringResource(R.string.heart_rate_disconnected),
                            description = "Grant Nearby Devices permission to scan for compatible Bluetooth heart-rate straps or wearables.",
                            actionLabel = "Grant Bluetooth Permission",
                            testTag = "ble_permission_button",
                            onAction = onRequestBlePermissions
                        )
                    }
                    BleHeartRateState.BluetoothDisabled -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.BluetoothDisabled,
                                contentDescription = "Bluetooth disabled",
                                tint = yjColors.primaryBlueText
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.heart_rate_disconnected),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = yjColors.primaryBlueText
                                )
                                Text(
                                    text = "Turn on Bluetooth in Android system settings, then tap scan.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = yjColors.secondaryBlueText
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        YjPrimaryButton(
                            onClick = onStartBleScan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ble_retry_button")
                        ) {
                            Text("Check Bluetooth & Scan")
                        }
                    }
                    BleHeartRateState.Disconnected -> {
                        Text(
                            text = stringResource(R.string.heart_rate_disconnected),
                            style = MaterialTheme.typography.titleMedium,
                            color = yjColors.primaryBlueText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Real-time readings appear only when a compatible BLE Heart Rate monitor is connected.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = yjColors.secondaryBlueText
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        YjPrimaryButton(
                            onClick = onStartBleScan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ble_scan_button")
                        ) {
                            Icon(Icons.Filled.Bluetooth, contentDescription = "Scan BLE", modifier = Modifier.padding(end = 6.dp))
                            Text("Scan for Heart Rate Sensors")
                        }
                    }
                    is BleHeartRateState.Scanning -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Scanning for 0x180D BLE monitors...",
                                style = MaterialTheme.typography.titleMedium,
                                color = yjColors.primaryBlueText
                            )
                            YjOutlinedButton(
                                onClick = onStopBleScan,
                                modifier = Modifier.testTag("ble_stop_scan_button")
                            ) {
                                Text("Stop")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (ble.devices.isEmpty()) {
                            Text(
                                text = "Keep your chest strap or wearable awake nearby.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = yjColors.secondaryBlueText
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ble.devices.forEach { device ->
                                    ThreeDCard(onClick = { onConnectBleDevice(device) }) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(device.name, style = MaterialTheme.typography.titleMedium, color = yjColors.primaryBlueText)
                                                Text(
                                                    "${device.address} • ${device.rssi} dBm",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = yjColors.secondaryBlueText
                                                )
                                            }
                                            MetricTag(label = "Connect", highlighted = true)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is BleHeartRateState.Connecting -> {
                        Text(
                            text = "Connecting to ${ble.deviceName}...",
                            style = MaterialTheme.typography.titleMedium,
                            color = yjColors.primaryBlueText
                        )
                    }
                    is BleHeartRateState.Connected -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = ble.bpm?.let { "$it BPM" } ?: "Waiting for signal...",
                                    style = MonoMetricLarge,
                                    color = yjColors.primaryBlueText
                                )
                                Text(
                                    text = "Connected: ${ble.deviceName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = yjColors.secondaryBlueText
                                )
                            }
                            MetricTag(label = "Live Sensor", highlighted = true)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (ble.bpm != null) {
                                YjPrimaryButton(
                                    onClick = onSaveBpmSnapshot,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_bpm_button")
                                ) {
                                    Text("Save Reading")
                                }
                            }
                            YjOutlinedButton(
                                onClick = onDisconnectBle,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ble_disconnect_button")
                            ) {
                                Text("Disconnect")
                            }
                        }
                    }
                    is BleHeartRateState.Error -> {
                        Text(
                            text = stringResource(R.string.heart_rate_disconnected),
                            style = MaterialTheme.typography.titleMedium,
                            color = yjColors.primaryBlueText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ble.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        YjPrimaryButton(
                            onClick = onStartBleScan,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Retry Scan")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Heart Rate History", style = MaterialTheme.typography.titleMedium, color = yjColors.primaryBlueText)
                Spacer(modifier = Modifier.height(8.dp))
                val hrPoints = remember(snapshot.heartRateHistory) {
                    snapshot.heartRateHistory.take(20).reversed().map {
                        ChartPoint(
                            label = DateUtils.formatTime(it.timestampMillis),
                            value = it.bpm.toFloat()
                        )
                    }
                }
                MonochromeTrendChart(
                    points = hrPoints,
                    minY = 40f,
                    maxY = 190f,
                    unitLabel = "BPM",
                    emptyText = "No BLE heart rate measurements recorded yet."
                )
            }
        }

        // 2. STRESS TRACKER
        item(key = "stress_section") {
            ThreeDCard(modifier = Modifier.testTag("vitals_stress_section")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.Psychology,
                            contentDescription = "Stress Tracker",
                            style = Icon3DStyle.BLUE,
                            size = 40.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        PrimaryTextPill(text = "Stress Tracker")
                    }
                    MetricTag(label = "Manual Entry")
                }
                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = "Stress estimate disclosure",
                        tint = yjColors.primaryBlueText,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.stress_clinical_disclaimer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = yjColors.secondaryBlueText
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Self-Reported Stress Level: $selectedStressLevel / 10",
                    style = MonoMetricSmall,
                    color = yjColors.primaryBlueText
                )
                Slider(
                    value = selectedStressLevel.toFloat(),
                    onValueChange = { selectedStressLevel = it.roundToInt().coerceIn(1, 10) },
                    valueRange = 1f..10f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = yjColors.buttonOrange,
                        activeTrackColor = yjColors.buttonOrange,
                        inactiveTrackColor = yjColors.deepTrack
                    ),
                    modifier = Modifier.testTag("stress_level_slider")
                )

                Text("Context Tag", style = MaterialTheme.typography.labelLarge, color = yjColors.primaryBlueText)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    stressTags.forEach { tag ->
                        FilterChip(
                            selected = selectedStressTag == tag,
                            onClick = { selectedStressTag = tag },
                            label = { Text(tag) },
                            colors = chipColors,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = stressNote,
                    onValueChange = { stressNote = it.take(180) },
                    label = { Text("Optional reflection note") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stress_note_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                YjPrimaryButton(
                    onClick = {
                        onLogStress(selectedStressLevel, selectedStressTag, stressNote)
                        stressNote = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_stress_button")
                ) {
                    Text("Save Manual Stress Log")
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Weekly Stress Trend (Manual Estimates)", style = MaterialTheme.typography.titleMedium, color = yjColors.primaryBlueText)
                Spacer(modifier = Modifier.height(8.dp))
                val stressPoints = remember(snapshot.stressHistory) {
                    snapshot.stressHistory.take(14).reversed().map {
                        ChartPoint(
                            label = DateUtils.formatTime(it.timestampMillis),
                            value = it.level.toFloat()
                        )
                    }
                }
                MonochromeTrendChart(
                    points = stressPoints,
                    minY = 1f,
                    maxY = 10f,
                    unitLabel = "/ 10",
                    emptyText = "Log your first manual stress check-in above."
                )
            }
        }

        // 3. ENERGY TRACKER
        item(key = "energy_section") {
            val energyInt = energySlider.roundToInt().coerceIn(1, 100)
            ThreeDCard(modifier = Modifier.testTag("vitals_energy_section")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThreeDIconBadge(
                            icon = Icons.Filled.BatteryChargingFull,
                            contentDescription = "Energy Tracker",
                            style = Icon3DStyle.GREEN,
                            size = 40.dp,
                            iconSize = 20.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        PrimaryTextPill(text = "Energy Tracker")
                    }
                    MetricTag(label = "1–100 Scale")
                }
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Current Energy: $energyInt / 100",
                    style = MonoMetricSmall,
                    color = yjColors.primaryBlueText
                )
                Slider(
                    value = energySlider,
                    onValueChange = { energySlider = it },
                    valueRange = 1f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = yjColors.buttonOrange,
                        activeTrackColor = yjColors.buttonOrange,
                        inactiveTrackColor = yjColors.deepTrack
                    ),
                    modifier = Modifier.testTag("energy_level_slider")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(25, 50, 75, 95).forEach { preset ->
                        FilterChip(
                            selected = energyInt == preset,
                            onClick = { energySlider = preset.toFloat() },
                            label = { Text("$preset") },
                            colors = chipColors,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = energyNote,
                    onValueChange = { energyNote = it.take(180) },
                    label = { Text("Daily energy note (sleep, focus, soreness)") },
                    singleLine = true,
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("energy_note_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                YjPrimaryButton(
                    onClick = {
                        onLogEnergy(energyInt, energyNote)
                        energyNote = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_energy_button")
                ) {
                    Text("Save Energy Check-In")
                }

                Spacer(modifier = Modifier.height(14.dp))
                PrimaryTextPill(text = "Wellness Suggestion")
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = snapshot.wellnessSuggestion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = yjColors.secondaryBlueText
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text("Energy Progress Chart", style = MaterialTheme.typography.titleMedium, color = yjColors.primaryBlueText)
                Spacer(modifier = Modifier.height(8.dp))
                val energyPoints = remember(snapshot.energyHistory) {
                    snapshot.energyHistory.take(14).reversed().map {
                        ChartPoint(
                            label = DateUtils.formatTime(it.timestampMillis),
                            value = it.level.toFloat()
                        )
                    }
                }
                MonochromeTrendChart(
                    points = energyPoints,
                    minY = 0f,
                    maxY = 100f,
                    unitLabel = "/ 100",
                    emptyText = "No energy logs yet. Save today's score to track trends."
                )
            }
        }

        if (snapshot.latestEnergy == null && snapshot.latestStress == null && snapshot.latestHeartRate == null) {
            item(key = "vitals_tip_empty") {
                EmptyStateCard(
                    icon = Icons.Filled.Info,
                    title = "Build Your Vitals Baseline",
                    message = "Log your first stress or energy check-in, or connect a Bluetooth heart-rate monitor to populate charts."
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
