package com.mythical.robocarcontrol

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mythical.robocarcontrol.data.bluetooth.BluetoothConnectionManager
import com.mythical.robocarcontrol.data.repository.BluetoothRepository
import com.mythical.robocarcontrol.data.repository.CarControlRepository
import com.mythical.robocarcontrol.data.repository.SettingsRepository
import com.mythical.robocarcontrol.ui.navigation.RoboCarApp
import com.mythical.robocarcontrol.ui.theme.RoboCarControlTheme
import com.mythical.robocarcontrol.ui.viewmodel.CarControlViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: CarControlViewModel by viewModels {
        val connectionManager = BluetoothConnectionManager(applicationContext)
        val bluetoothRepository = BluetoothRepository(connectionManager)
        val carControlRepository = CarControlRepository(bluetoothRepository)
        val settingsRepository = SettingsRepository(applicationContext)
        CarControlViewModel.Factory(
            bluetoothRepository = bluetoothRepository,
            carControlRepository = carControlRepository,
            settingsRepository = settingsRepository
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            RoboCarControlTheme(
                themeMode = uiState.settings.themeMode,
                dynamicColor = uiState.settings.dynamicColor
            ) {
                RoboCarApp(viewModel = viewModel)
            }
        }
    }

    override fun onStop() {
        // Safety: stop motors immediately whenever the app leaves the foreground.
        viewModel.onAppBackgrounded()
        super.onStop()
    }
}
