package com.liquidgeo.app.service

import com.liquidgeo.app.data.model.SimulationConfig
import com.liquidgeo.app.data.model.TelemetrySnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Process-wide reactive bridge between MockLocationService, Floating Joystick Overlay, and MainViewModel.
 */
object SimulationStateHub {
    private val _config = MutableStateFlow(SimulationConfig())
    val config: StateFlow<SimulationConfig> = _config.asStateFlow()

    private val _telemetry = MutableStateFlow(TelemetrySnapshot())
    val telemetry: StateFlow<TelemetrySnapshot> = _telemetry.asStateFlow()

    private val _joystickEnabled = MutableStateFlow(false)
    val joystickEnabled: StateFlow<Boolean> = _joystickEnabled.asStateFlow()

    @Volatile
    var joystickX: Float = 0f
    @Volatile
    var joystickY: Float = 0f
    @Volatile
    var resetRequested: Boolean = false

    fun updateConfig(newConfig: SimulationConfig, requestReset: Boolean = false) {
        _config.value = newConfig
        if (requestReset) {
            resetRequested = true
        }
    }

    fun updateTelemetry(transform: (TelemetrySnapshot) -> TelemetrySnapshot) {
        _telemetry.update(transform)
    }

    fun setJoystickVector(vx: Float, vy: Float) {
        joystickX = vx.coerceIn(-1f, 1f)
        joystickY = vy.coerceIn(-1f, 1f)
    }

    fun setJoystickOverlayVisible(visible: Boolean) {
        _joystickEnabled.value = visible
    }
}
