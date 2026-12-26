package com.mythical.robocarcontrol.data.repository

import com.mythical.robocarcontrol.data.bluetooth.BluetoothConnectionManager
import com.mythical.robocarcontrol.domain.model.BatteryStatus
import com.mythical.robocarcontrol.domain.model.BluetoothConnectionState
import com.mythical.robocarcontrol.domain.model.BluetoothDeviceInfo
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

class BluetoothRepository(
    private val connectionManager: BluetoothConnectionManager
) {
    val connectionState: StateFlow<BluetoothConnectionState> = connectionManager.connectionState
    val isBluetoothEnabled: StateFlow<Boolean> = connectionManager.isBluetoothEnabled
    val batteryStatus: StateFlow<BatteryStatus> = connectionManager.batteryStatus
    val incomingMessages: SharedFlow<String> = connectionManager.incomingMessages
    val isBluetoothAvailable: Boolean get() = connectionManager.isBluetoothAvailable

    fun refreshAdapterState() {
        connectionManager.refreshAdapterState()
    }

    fun getPairedDevices(targetDeviceName: String): List<BluetoothDeviceInfo> =
        connectionManager.getPairedDevices(targetDeviceName)

    fun connect(address: String, timeoutMs: Long, stopCommand: String) {
        connectionManager.connect(address, timeoutMs, stopCommand)
    }

    fun disconnect(stopCommand: String) {
        connectionManager.disconnect(stopCommand)
    }

    suspend fun sendCommand(command: String, appendNewline: Boolean = false): Result<Unit> =
        connectionManager.sendCommand(command, appendNewline)

    fun release() {
        connectionManager.release()
    }
}
