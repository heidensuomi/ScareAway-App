package com.scareaway.app.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class EmergencyMode { FOLLOWING, CALL_HELP }

enum class FlashlightStatus { PENDING, FLASHING, NO_HARDWARE, BLOCKED, COOLING_DOWN, OFF }

enum class AlarmStatus { PENDING, PLAYING, INTERRUPTED, ERROR, OFF }

/**
 * Whether the system dialer was opened. This is NOT the same as "a call was placed":
 * the user must press the call button in the phone app, and we cannot observe that.
 */
enum class DialerStatus { NOT_REQUESTED, OPENED, FAILED }

data class EmergencyState(
    val isActive: Boolean = false,
    val mode: EmergencyMode? = null,
    val startedAtMillis: Long = 0L,
    val flashlight: FlashlightStatus = FlashlightStatus.OFF,
    val alarm: AlarmStatus = AlarmStatus.OFF,
    val dialer: DialerStatus = DialerStatus.NOT_REQUESTED,
)

/**
 * Process-wide source of truth for the running emergency session.
 * The UI writes the initial state (so the screen switches instantly); the foreground
 * service owns the hardware and keeps the rest of the state up to date.
 */
object EmergencySession {
    private val _state = MutableStateFlow(EmergencyState())
    val state: StateFlow<EmergencyState> = _state.asStateFlow()

    /** Returns false when a session is already active (protects against double activation). */
    @Synchronized
    fun tryBegin(mode: EmergencyMode, deviceHasFlash: Boolean): Boolean {
        if (_state.value.isActive) return false
        _state.value = EmergencyState(
            isActive = true,
            mode = mode,
            startedAtMillis = System.currentTimeMillis(),
            flashlight = if (deviceHasFlash) FlashlightStatus.PENDING else FlashlightStatus.NO_HARDWARE,
            alarm = AlarmStatus.PENDING,
        )
        return true
    }

    /** Ignored when no session is active, so late callbacks can never "revive" a stopped session. */
    fun update(transform: (EmergencyState) -> EmergencyState) {
        _state.update { current -> if (current.isActive) transform(current) else current }
    }

    fun reset() {
        _state.value = EmergencyState()
    }
}
