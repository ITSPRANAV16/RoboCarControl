package com.mythical.robocarcontrol.data.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import com.mythical.robocarcontrol.domain.model.BatteryStatus
import com.mythical.robocarcontrol.domain.model.BluetoothConnectionState
import com.mythical.robocarcontrol.domain.model.BluetoothDeviceInfo
import com.mythical.robocarcontrol.utils.BluetoothPermissions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.UUID

/**
 * Manages a real Bluetooth Classic RFCOMM SPP connection to the ESP32-WROOM-32.
 * All blocking socket operations execute on [Dispatchers.IO].
 */
class BluetoothConnectionManager(private val context: Context) {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val socketMutex = Mutex()
    private val writeMutex = Mutex()

    private var activeSocket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    private var connectJob: Job? = null
    private var readJob: Job? = null
    private var receiverRegistered = false

    private val _connectionState =
        MutableStateFlow<BluetoothConnectionState>(BluetoothConnectionState.Disconnected)
    val connectionState: StateFlow<BluetoothConnectionState> = _connectionState.asStateFlow()

    private val _isBluetoothEnabled = MutableStateFlow(bluetoothAdapter?.isEnabled == true)
    val isBluetoothEnabled: StateFlow<Boolean> = _isBluetoothEnabled.asStateFlow()

    private val _batteryStatus = MutableStateFlow<BatteryStatus>(BatteryStatus.Unavailable)
    val batteryStatus: StateFlow<BatteryStatus> = _batteryStatus.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val incomingMessages: SharedFlow<String> = _incomingMessages.asSharedFlow()

    val isBluetoothAvailable: Boolean
        get() = bluetoothAdapter != null

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    val enabled = state == BluetoothAdapter.STATE_ON
                    _isBluetoothEnabled.value = enabled
                    if (!enabled) {
                        handleUnexpectedDisconnect("Bluetooth was turned off.")
                    }
                }

                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val current = _connectionState.value
                    if (current is BluetoothConnectionState.Connected && device?.address == current.address) {
                        handleUnexpectedDisconnect("Connection lost with ${current.deviceName}.")
                    }
                }
            }
        }
    }

    init {
        registerReceiverIfNeeded()
    }

    fun refreshAdapterState() {
        _isBluetoothEnabled.value = bluetoothAdapter?.isEnabled == true
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(targetDeviceName: String): List<BluetoothDeviceInfo> {
        val adapter = bluetoothAdapter ?: return emptyList()
        if (!BluetoothPermissions.hasConnectPermission(context)) return emptyList()
        return runCatching {
            adapter.bondedDevices.orEmpty()
                .map { device ->
                    val name = device.name?.takeIf { it.isNotBlank() } ?: "Unknown Device"
                    BluetoothDeviceInfo(
                        name = name,
                        address = device.address,
                        isTargetDevice = name.equals(targetDeviceName, ignoreCase = true) ||
                            name.contains(targetDeviceName, ignoreCase = true)
                    )
                }
                .sortedWith(
                    compareByDescending<BluetoothDeviceInfo> { it.isTargetDevice }
                        .thenBy { it.name.lowercase() }
                )
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    fun connect(
        address: String,
        timeoutMs: Long,
        stopCommand: String
    ) {
        val adapter = bluetoothAdapter
        if (adapter == null) {
            _connectionState.value = BluetoothConnectionState.Error(
                "This device does not support Bluetooth Classic.",
                lastDeviceAddress = address
            )
            return
        }
        if (!BluetoothPermissions.hasConnectPermission(context)) {
            _connectionState.value = BluetoothConnectionState.Error(
                "Bluetooth permission is required to connect.",
                lastDeviceAddress = address
            )
            return
        }
        if (!adapter.isEnabled) {
            _isBluetoothEnabled.value = false
            _connectionState.value = BluetoothConnectionState.Error(
                "Please enable Bluetooth on your phone.",
                lastDeviceAddress = address
            )
            return
        }

        connectJob?.cancel()
        connectJob = scope.launch {
            closeResourcesInternal(sendStopCommand = stopCommand)
            val device: BluetoothDevice = try {
                adapter.getRemoteDevice(address)
            } catch (e: IllegalArgumentException) {
                _connectionState.value = BluetoothConnectionState.Error(
                    "Invalid Bluetooth address: $address",
                    lastDeviceAddress = address
                )
                return@launch
            }

            val deviceName = runCatching { device.name }.getOrNull()
                ?.takeIf { it.isNotBlank() } ?: address
            _connectionState.value = BluetoothConnectionState.Connecting(deviceName, address)
            _batteryStatus.value = BatteryStatus.Unavailable

            val socket = try {
                device.createRfcommSocketToServiceRecord(SPP_UUID)
            } catch (e: IOException) {
                _connectionState.value = BluetoothConnectionState.Error(
                    "Could not create RFCOMM socket for $deviceName.",
                    lastDeviceAddress = address
                )
                return@launch
            } catch (e: SecurityException) {
                _connectionState.value = BluetoothConnectionState.Error(
                    "Bluetooth connect permission denied.",
                    lastDeviceAddress = address
                )
                return@launch
            }

            try {
                withTimeout(timeoutMs.coerceIn(3_000L, 30_000L)) {
                    runCatching { adapter.cancelDiscovery() }
                    socket.connect()
                }

                socketMutex.withLock {
                    activeSocket = socket
                    outputStream = socket.outputStream
                }

                _connectionState.value = BluetoothConnectionState.Connected(deviceName, address)

                // Safety: immediately send STOP after connecting so no residual motion happens.
                sendCommand(stopCommand, appendNewline = false)
                startReadLoop(socket, deviceName, address)
            } catch (e: TimeoutCancellationException) {
                runCatching { socket.close() }
                _connectionState.value = BluetoothConnectionState.Error(
                    "Connection to $deviceName timed out after ${timeoutMs / 1000}s.",
                    lastDeviceAddress = address
                )
            } catch (e: CancellationException) {
                runCatching { socket.close() }
                throw e
            } catch (e: IOException) {
                runCatching { socket.close() }
                _connectionState.value = BluetoothConnectionState.Error(
                    "Unable to connect to $deviceName. Confirm ESP32 is powered on and paired.",
                    lastDeviceAddress = address
                )
            } catch (e: SecurityException) {
                runCatching { socket.close() }
                _connectionState.value = BluetoothConnectionState.Error(
                    "Bluetooth connect permission denied.",
                    lastDeviceAddress = address
                )
            }
        }
    }

    suspend fun sendCommand(
        command: String,
        appendNewline: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (command.isBlank()) return@withContext Result.failure(IllegalArgumentException("Empty command"))
        val stream = socketMutex.withLock { outputStream }
            ?: return@withContext Result.failure(IllegalStateException("Not connected to ESP32"))

        writeMutex.withLock {
            try {
                val trimmed = command.trim()
                val text = if (appendNewline || trimmed.length > 1) "$trimmed\n" else trimmed
                val payload = text.toByteArray(Charsets.US_ASCII)
                stream.write(payload)
                stream.flush()
                Result.success(Unit)
            } catch (e: IOException) {
                handleUnexpectedDisconnect("Write failed. Link disconnected.")
                Result.failure(e)
            }
        }
    }

    fun disconnect(stopCommand: String) {
        connectJob?.cancel()
        connectJob = null
        scope.launch {
            closeResourcesInternal(sendStopCommand = stopCommand)
            _batteryStatus.value = BatteryStatus.Unavailable
            _connectionState.value = BluetoothConnectionState.Disconnected
        }
    }

    fun release() {
        connectJob?.cancel()
        readJob?.cancel()
        scope.launch {
            closeResourcesInternal(sendStopCommand = null)
        }
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(stateReceiver) }
            receiverRegistered = false
        }
    }

    private fun startReadLoop(socket: BluetoothSocket, deviceName: String, address: String) {
        readJob?.cancel()
        readJob = scope.launch(Dispatchers.IO) {
            try {
                val reader = BufferedReader(InputStreamReader(socket.inputStream, Charsets.US_ASCII))
                while (isActive) {
                    val line = reader.readLine() ?: break
                    val trimmed = line.trim()
                    if (trimmed.isNotEmpty()) {
                        _incomingMessages.tryEmit(trimmed)
                        parseTelemetryIfPresent(trimmed)
                    }
                }
                if (_connectionState.value is BluetoothConnectionState.Connected) {
                    handleUnexpectedDisconnect("Disconnected from $deviceName.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                if (_connectionState.value is BluetoothConnectionState.Connected) {
                    handleUnexpectedDisconnect("Connection lost with $deviceName.")
                }
            }
        }
    }

    /**
     * Only populates [BatteryStatus.Available] if the ESP32 explicitly sends real
     * telemetry formatted as `BAT:<voltage>:<percent>`, e.g. `BAT:7.42:81`.
     */
    private fun parseTelemetryIfPresent(message: String) {
        if (!message.startsWith("BAT:")) return
        val parts = message.removePrefix("BAT:").split(":")
        if (parts.size != 2) return
        val voltage = parts[0].toFloatOrNull() ?: return
        val percent = parts[1].toIntOrNull()?.coerceIn(0, 100) ?: return
        if (voltage in 0.1f..30f) {
            _batteryStatus.value = BatteryStatus.Available(voltageVolts = voltage, percentage = percent)
        }
    }

    private fun handleUnexpectedDisconnect(message: String) {
        val lastAddress = when (val state = _connectionState.value) {
            is BluetoothConnectionState.Connected -> state.address
            is BluetoothConnectionState.Connecting -> state.address
            is BluetoothConnectionState.Error -> state.lastDeviceAddress
            BluetoothConnectionState.Disconnected -> null
        }
        scope.launch {
            closeResourcesInternal(sendStopCommand = null)
            _batteryStatus.value = BatteryStatus.Unavailable
            _connectionState.value = BluetoothConnectionState.Error(message, lastDeviceAddress = lastAddress)
        }
    }

    private suspend fun closeResourcesInternal(sendStopCommand: String?) {
        readJob?.cancel()
        readJob = null
        val (socket, stream) = socketMutex.withLock {
            val pair = activeSocket to outputStream
            activeSocket = null
            outputStream = null
            pair
        }
        if (sendStopCommand != null && stream != null) {
            runCatching {
                stream.write(sendStopCommand.trim().toByteArray(Charsets.US_ASCII))
                stream.flush()
            }
        }
        runCatching { stream?.close() }
        runCatching { socket?.close() }
    }

    private fun registerReceiverIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(stateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(stateReceiver, filter)
            }
            receiverRegistered = true
        }
    }

    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}
