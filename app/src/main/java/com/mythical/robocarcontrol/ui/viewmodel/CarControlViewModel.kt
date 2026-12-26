package com.mythical.robocarcontrol.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mythical.robocarcontrol.data.repository.BluetoothRepository
import com.mythical.robocarcontrol.data.repository.CarControlRepository
import com.mythical.robocarcontrol.data.repository.SettingsRepository
import com.mythical.robocarcontrol.domain.controller.SpeedMapper
import com.mythical.robocarcontrol.domain.model.AppSettings
import com.mythical.robocarcontrol.domain.model.BluetoothConnectionState
import com.mythical.robocarcontrol.domain.model.BluetoothDeviceInfo
import com.mythical.robocarcontrol.domain.model.CarControlUiState
import com.mythical.robocarcontrol.domain.model.ControlMode
import com.mythical.robocarcontrol.domain.model.MovementDirection
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CarControlViewModel(
    private val bluetoothRepository: BluetoothRepository,
    private val carControlRepository: CarControlRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CarControlUiState(
            isBluetoothAvailable = bluetoothRepository.isBluetoothAvailable,
            settings = settingsRepository.settings.value,
            effectivePwm = SpeedMapper.percentToPwm(
                speedPercent = 65,
                minSpeedPercent = settingsRepository.settings.value.minSpeedPercent,
                maxSpeedPercent = settingsRepository.settings.value.maxSpeedPercent
            )
        )
    )
    val uiState: StateFlow<CarControlUiState> = _uiState.asStateFlow()

    private var speedDebounceJob: Job? = null

    init {
        observeBluetoothState()
        observeSettings()
    }

    private fun observeBluetoothState() {
        viewModelScope.launch {
            bluetoothRepository.connectionState.collect { state ->
                _uiState.update { current ->
                    val nextDirection = if (state is BluetoothConnectionState.Connected) {
                        MovementDirection.STOP
                    } else {
                        MovementDirection.STOP
                    }
                    val nextError = if (state is BluetoothConnectionState.Error) {
                        state.message
                    } else if (state is BluetoothConnectionState.Connected) {
                        null
                    } else {
                        current.errorMessage
                    }
                    current.copy(
                        connectionState = state,
                        currentDirection = nextDirection,
                        errorMessage = nextError
                    )
                }

                // Sync current speed limit immediately after a fresh connection (car stays stopped).
                if (state is BluetoothConnectionState.Connected) {
                    sendCurrentSpeedNow(_uiState.value.speedPercent)
                }
            }
        }

        viewModelScope.launch {
            bluetoothRepository.isBluetoothEnabled.collect { enabled ->
                _uiState.update { it.copy(isBluetoothEnabled = enabled) }
            }
        }

        viewModelScope.launch {
            bluetoothRepository.batteryStatus.collect { battery ->
                _uiState.update { it.copy(batteryStatus = battery) }
            }
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _uiState.update { current ->
                    current.copy(
                        settings = settings,
                        effectivePwm = SpeedMapper.percentToPwm(
                            speedPercent = current.speedPercent,
                            minSpeedPercent = settings.minSpeedPercent,
                            maxSpeedPercent = settings.maxSpeedPercent
                        )
                    )
                }
            }
        }
    }

    fun onPermissionStatusChanged(granted: Boolean) {
        bluetoothRepository.refreshAdapterState()
        _uiState.update { it.copy(hasBluetoothPermissions = granted) }
        if (granted) {
            refreshPairedDevices()
        }
    }

    fun refreshPairedDevices() {
        bluetoothRepository.refreshAdapterState()
        val settings = _uiState.value.settings
        val devices = bluetoothRepository.getPairedDevices(settings.targetDeviceName)
        _uiState.update { current ->
            val currentSelected = current.selectedDeviceAddress
            val autoSelected = when {
                currentSelected != null && devices.any { it.address == currentSelected } -> currentSelected
                else -> devices.firstOrNull { it.isTargetDevice }?.address ?: devices.firstOrNull()?.address
            }
            current.copy(
                pairedDevices = devices,
                selectedDeviceAddress = autoSelected
            )
        }
    }

    fun selectDevice(device: BluetoothDeviceInfo) {
        _uiState.update { it.copy(selectedDeviceAddress = device.address, errorMessage = null) }
    }

    fun connectToSelectedOrTarget() {
        val state = _uiState.value
        if (!state.isBluetoothAvailable) {
            _uiState.update { it.copy(errorMessage = "Bluetooth Classic is unavailable on this device.") }
            return
        }
        if (!state.hasBluetoothPermissions) {
            _uiState.update { it.copy(errorMessage = "Grant Bluetooth permission on the Devices tab first.") }
            return
        }
        val devices = bluetoothRepository.getPairedDevices(state.settings.targetDeviceName)
        val target = devices.firstOrNull { it.address == state.selectedDeviceAddress }
            ?: devices.firstOrNull { it.isTargetDevice }
        if (target == null) {
            _uiState.update {
                it.copy(
                    pairedDevices = devices,
                    errorMessage = "No paired ${state.settings.targetDeviceName} found. Pair it in Android Bluetooth settings."
                )
            }
            return
        }
        connectToDevice(target.address)
    }

    fun connectToDevice(address: String) {
        val settings = _uiState.value.settings
        _uiState.update {
            it.copy(
                selectedDeviceAddress = address,
                errorMessage = null,
                statusNotice = null
            )
        }
        bluetoothRepository.connect(
            address = address,
            timeoutMs = settings.connectionTimeoutMs,
            stopCommand = settings.protocol.stop
        )
    }

    fun disconnect() {
        val settings = _uiState.value.settings
        bluetoothRepository.disconnect(settings.protocol.stop)
        _uiState.update {
            it.copy(
                currentDirection = MovementDirection.STOP,
                lastCommandSent = settings.protocol.stop,
                statusNotice = "Disconnected safely."
            )
        }
    }

    fun onMovementPressed(direction: MovementDirection) {
        val state = _uiState.value
        if (state.currentDirection == direction && direction != MovementDirection.STOP) return

        _uiState.update { it.copy(currentDirection = direction) }
        if (!state.isConnected) {
            return
        }
        viewModelScope.launch {
            carControlRepository.sendMovement(direction, state.settings)
                .onSuccess { cmd ->
                    _uiState.update { it.copy(lastCommandSent = cmd, errorMessage = null) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            currentDirection = MovementDirection.STOP,
                            errorMessage = err.message ?: "Failed to send command."
                        )
                    }
                }
        }
    }

    fun onMovementReleased() {
        if (_uiState.value.settings.releaseToStop) {
            stopCar()
        }
    }

    fun stopCar() {
        val state = _uiState.value
        _uiState.update { it.copy(currentDirection = MovementDirection.STOP) }
        if (!state.isConnected) return
        viewModelScope.launch {
            carControlRepository.sendStop(state.settings)
                .onSuccess { cmd ->
                    _uiState.update { it.copy(lastCommandSent = cmd) }
                }
        }
    }

    fun emergencyStop() {
        speedDebounceJob?.cancel()
        val state = _uiState.value
        _uiState.update {
            it.copy(currentDirection = MovementDirection.STOP)
        }
        if (!state.isConnected) return
        viewModelScope.launch {
            carControlRepository.sendStop(state.settings)
                .onSuccess { cmd ->
                    _uiState.update { it.copy(lastCommandSent = cmd) }
                }
            // Send a second stop pulse for high reliability over RFCOMM.
            delay(40)
            carControlRepository.sendStop(state.settings)
        }
    }

    fun onSpeedChanged(newPercent: Int) {
        val clamped = newPercent.coerceIn(0, 100)
        val settings = _uiState.value.settings
        val pwm = SpeedMapper.percentToPwm(
            speedPercent = clamped,
            minSpeedPercent = settings.minSpeedPercent,
            maxSpeedPercent = settings.maxSpeedPercent
        )
        _uiState.update { it.copy(speedPercent = clamped, effectivePwm = pwm) }

        if (!_uiState.value.isConnected) return
        speedDebounceJob?.cancel()
        speedDebounceJob = viewModelScope.launch {
            delay(45)
            sendCurrentSpeedNow(clamped)
        }
    }

    private suspend fun sendCurrentSpeedNow(percent: Int) {
        val settings = _uiState.value.settings
        if (!settings.sendSpeedCommands) return
        carControlRepository.sendSpeed(percent, settings)
            .onSuccess { (cmd, pwm) ->
                _uiState.update { it.copy(lastCommandSent = cmd, effectivePwm = pwm) }
            }
    }

    fun selectControlMode(mode: ControlMode) {
        val updated = _uiState.value.settings.copy(controlMode = mode)
        settingsRepository.updateSettings(updated)
    }

    fun updateSettings(newSettings: AppSettings) {
        val previous = _uiState.value.settings
        val onlyAppearanceChanged = previous.copy(
            themeMode = newSettings.themeMode,
            dynamicColor = newSettings.dynamicColor
        ) == newSettings
        settingsRepository.updateSettings(newSettings)
        if (!onlyAppearanceChanged) {
            _uiState.update { it.copy(statusNotice = "Settings saved.") }
        }
        if (_uiState.value.isConnected) {
            viewModelScope.launch { sendCurrentSpeedNow(_uiState.value.speedPercent) }
        }
    }

    fun resetProtocolToDefaults() {
        settingsRepository.resetProtocolToDefaults()
        _uiState.update { it.copy(statusNotice = "Protocol reset to ESP32 defaults.") }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun dismissNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }

    fun onAppBackgrounded() {
        if (_uiState.value.isConnected) {
            emergencyStop()
        }
    }

    override fun onCleared() {
        speedDebounceJob?.cancel()
        bluetoothRepository.release()
        super.onCleared()
    }

    class Factory(
        private val bluetoothRepository: BluetoothRepository,
        private val carControlRepository: CarControlRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CarControlViewModel(
                bluetoothRepository = bluetoothRepository,
                carControlRepository = carControlRepository,
                settingsRepository = settingsRepository
            ) as T
        }
    }
}
