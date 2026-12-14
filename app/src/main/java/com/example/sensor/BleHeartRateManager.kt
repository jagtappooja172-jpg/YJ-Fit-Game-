package com.example.sensor

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class BleHeartDevice(
    val name: String,
    val address: String,
    val rssi: Int,
    internal val device: BluetoothDevice
)

sealed interface BleHeartRateState {
    data object Unavailable : BleHeartRateState
    data object BluetoothDisabled : BleHeartRateState
    data object PermissionRequired : BleHeartRateState
    data object Disconnected : BleHeartRateState
    data class Scanning(val devices: List<BleHeartDevice>) : BleHeartRateState
    data class Connecting(val deviceName: String) : BleHeartRateState
    data class Connected(
        val deviceName: String,
        val deviceAddress: String,
        val bpm: Int?,
        val updatedAtMillis: Long?
    ) : BleHeartRateState
    data class Error(val message: String) : BleHeartRateState
}

class BleHeartRateManager(
    private val context: Context,
    private val onMeasuredBpm: (bpm: Int, deviceName: String, deviceAddress: String) -> Unit
) {
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _state = MutableStateFlow<BleHeartRateState>(initialState())
    val state: StateFlow<BleHeartRateState> = _state.asStateFlow()

    private val discoveredDevices = LinkedHashMap<String, BleHeartDevice>()
    private var activeGatt: BluetoothGatt? = null
    private var activeScanCallback: ScanCallback? = null
    private var lastSavedMillis: Long = 0L

    val isBleSupported: Boolean
        get() = context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    fun hasBlePermissions(): Boolean {
        return requiredPermissions().all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun initialState(): BleHeartRateState {
        if (!isBleSupported || bluetoothAdapter == null) return BleHeartRateState.Unavailable
        if (!hasBlePermissions()) return BleHeartRateState.PermissionRequired
        if (bluetoothAdapter?.isEnabled != true) return BleHeartRateState.BluetoothDisabled
        return BleHeartRateState.Disconnected
    }

    fun refreshAvailability() {
        val current = _state.value
        if (current is BleHeartRateState.Connected || current is BleHeartRateState.Connecting) return
        _state.value = initialState()
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        if (!isBleSupported || bluetoothAdapter == null) {
            _state.value = BleHeartRateState.Unavailable
            return
        }
        if (!hasBlePermissions()) {
            _state.value = BleHeartRateState.PermissionRequired
            return
        }
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) {
            _state.value = BleHeartRateState.BluetoothDisabled
            return
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _state.value = BleHeartRateState.Error("BLE scanner is unavailable on this device.")
            return
        }

        stopScanInternal()
        discoveredDevices.clear()
        _state.value = BleHeartRateState.Scanning(emptyList())

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val btDevice = result.device ?: return
                val address = btDevice.address ?: return
                val name = try {
                    btDevice.name?.takeIf { it.isNotBlank() } ?: result.scanRecord?.deviceName ?: "Heart Rate Sensor"
                } catch (_: SecurityException) {
                    "Heart Rate Sensor"
                }
                discoveredDevices[address] = BleHeartDevice(
                    name = name,
                    address = address,
                    rssi = result.rssi,
                    device = btDevice
                )
                _state.value = BleHeartRateState.Scanning(discoveredDevices.values.toList())
            }

            override fun onScanFailed(errorCode: Int) {
                _state.value = BleHeartRateState.Error("BLE scan failed (code $errorCode). Ensure Bluetooth is on.")
            }
        }
        activeScanCallback = callback

        try {
            val hrFilter = ScanFilter.Builder()
                .setServiceUuid(ParcelUuid(HEART_RATE_SERVICE_UUID))
                .build()
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build()
            scanner.startScan(listOf(hrFilter), settings, callback)
        } catch (se: SecurityException) {
            Log.w(TAG, "Missing BLE scan permission", se)
            _state.value = BleHeartRateState.PermissionRequired
        } catch (e: Exception) {
            _state.value = BleHeartRateState.Error(e.localizedMessage ?: "Unable to start BLE scan")
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        stopScanInternal()
        if (_state.value is BleHeartRateState.Scanning) {
            _state.value = BleHeartRateState.Disconnected
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopScanInternal() {
        val cb = activeScanCallback ?: return
        activeScanCallback = null
        try {
            bluetoothAdapter?.bluetoothLeScanner?.stopScan(cb)
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    fun connect(deviceItem: BleHeartDevice) {
        if (!hasBlePermissions()) {
            _state.value = BleHeartRateState.PermissionRequired
            return
        }
        stopScanInternal()
        disconnectGattOnly()
        _state.value = BleHeartRateState.Connecting(deviceItem.name)

        try {
            activeGatt = deviceItem.device.connectGatt(
                context,
                false,
                createGattCallback(deviceItem.name, deviceItem.address),
                BluetoothDevice.TRANSPORT_LE
            )
        } catch (se: SecurityException) {
            _state.value = BleHeartRateState.PermissionRequired
        } catch (e: Exception) {
            _state.value = BleHeartRateState.Error(e.localizedMessage ?: "Connection failed")
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        stopScanInternal()
        disconnectGattOnly()
        _state.value = initialState()
    }

    @SuppressLint("MissingPermission")
    private fun disconnectGattOnly() {
        try {
            activeGatt?.disconnect()
            activeGatt?.close()
        } catch (_: Exception) {
        } finally {
            activeGatt = null
        }
    }

    @SuppressLint("MissingPermission")
    private fun createGattCallback(deviceName: String, deviceAddress: String): BluetoothGattCallback {
        return object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS && newState != BluetoothProfile.STATE_CONNECTED) {
                    gatt.close()
                    if (activeGatt == gatt) activeGatt = null
                    _state.value = BleHeartRateState.Error("Sensor connection ended (status $status)")
                    return
                }
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    _state.value = BleHeartRateState.Connected(
                        deviceName = deviceName,
                        deviceAddress = deviceAddress,
                        bpm = null,
                        updatedAtMillis = null
                    )
                    try {
                        gatt.discoverServices()
                    } catch (_: SecurityException) {
                        _state.value = BleHeartRateState.PermissionRequired
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    gatt.close()
                    if (activeGatt == gatt) activeGatt = null
                    _state.value = initialState()
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    _state.value = BleHeartRateState.Error("Unable to discover Heart Rate service.")
                    return
                }
                val service = gatt.getService(HEART_RATE_SERVICE_UUID)
                val characteristic = service?.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)
                if (characteristic == null) {
                    _state.value = BleHeartRateState.Error("Device does not expose standard Heart Rate (0x180D).")
                    return
                }
                try {
                    gatt.setCharacteristicNotification(characteristic, true)
                    val descriptor = characteristic.getDescriptor(CCCD_UUID)
                    if (descriptor != null) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                        } else {
                            @Suppress("DEPRECATION")
                            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                            @Suppress("DEPRECATION")
                            gatt.writeDescriptor(descriptor)
                        }
                    }
                } catch (_: SecurityException) {
                    _state.value = BleHeartRateState.PermissionRequired
                }
            }

            @Deprecated("Deprecated in API 33")
            override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
                @Suppress("DEPRECATION")
                val payload = characteristic.value ?: return
                handleHeartRatePayload(characteristic.uuid, payload, deviceName, deviceAddress)
            }

            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray
            ) {
                handleHeartRatePayload(characteristic.uuid, value, deviceName, deviceAddress)
            }
        }
    }

    private fun handleHeartRatePayload(
        uuid: UUID,
        value: ByteArray,
        deviceName: String,
        deviceAddress: String
    ) {
        if (uuid != HEART_RATE_MEASUREMENT_UUID || value.size < 2) return
        val flags = value[0].toInt() and 0xFF
        val isUint16 = (flags and 0x01) != 0
        val bpm = if (isUint16 && value.size >= 3) {
            (value[1].toInt() and 0xFF) or ((value[2].toInt() and 0xFF) shl 8)
        } else {
            value[1].toInt() and 0xFF
        }
        if (bpm !in 25..240) return

        val now = System.currentTimeMillis()
        _state.value = BleHeartRateState.Connected(
            deviceName = deviceName,
            deviceAddress = deviceAddress,
            bpm = bpm,
            updatedAtMillis = now
        )
        if (now - lastSavedMillis >= 5_000L) {
            lastSavedMillis = now
            onMeasuredBpm(bpm, deviceName, deviceAddress)
        }
    }

    companion object {
        private const val TAG = "BleHeartRateManager"
        val HEART_RATE_SERVICE_UUID: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        val HEART_RATE_MEASUREMENT_UUID: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
