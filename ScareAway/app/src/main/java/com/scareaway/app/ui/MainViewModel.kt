package com.scareaway.app.ui

import android.app.Application
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import com.scareaway.app.data.AppSettings
import com.scareaway.app.data.BlinkSpeed
import com.scareaway.app.data.SettingsRepository
import com.scareaway.app.domain.DialerStatus
import com.scareaway.app.domain.EmergencyMode
import com.scareaway.app.domain.EmergencySession
import com.scareaway.app.domain.EmergencyState
import com.scareaway.app.hardware.FlashlightController
import com.scareaway.app.service.EmergencyService
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

sealed interface UiEvent {
    data class OpenDialer(val number: String) : UiEvent
    data class ShowMessage(val text: String) : UiEvent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val settingsRepository = SettingsRepository(app)

    val settings: StateFlow<AppSettings> = settingsRepository.settings
    val session: StateFlow<EmergencyState> = EmergencySession.state

    private val _pendingConfirmation = MutableStateFlow<EmergencyMode?>(null)
    val pendingConfirmation: StateFlow<EmergencyMode?> = _pendingConfirmation.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var lastPressAt = 0L

    // ---------------------------------------------------------------- emergency buttons

    fun onEmergencyButton(mode: EmergencyMode) {
        // Protection against repeated / accidental double taps.
        val now = SystemClock.elapsedRealtime()
        if (now - lastPressAt < DEBOUNCE_MS) return
        lastPressAt = now
        if (session.value.isActive) return

        if (settings.value.confirmBeforeActivating) {
            _pendingConfirmation.value = mode
        } else {
            activate(mode)
        }
    }

    fun onConfirmActivation() {
        val mode = _pendingConfirmation.value ?: return
        _pendingConfirmation.value = null
        activate(mode)
    }

    fun onDismissConfirmation() {
        _pendingConfirmation.value = null
    }

    private fun activate(mode: EmergencyMode) {
        // Switch the UI instantly; the service fills in real hardware status a moment later.
        if (!EmergencySession.tryBegin(mode, FlashlightController.deviceHasFlash(app))) return
        try {
            ContextCompat.startForegroundService(app, EmergencyService.startIntent(app, mode))
        } catch (e: Exception) {
            EmergencySession.reset()
            _events.trySend(UiEvent.ShowMessage("Could not start emergency mode. Please try again."))
            return
        }
        if (mode == EmergencyMode.CALL_HELP) {
            // Opens the system dialer with the number pre-filled. The user must press call.
            _events.trySend(UiEvent.OpenDialer(settings.value.emergencyNumber))
        }
    }

    fun onStop() {
        try {
            app.startService(EmergencyService.stopIntent(app))
        } catch (e: Exception) {
            // Service could not be reached, so there is nothing running to stop.
            EmergencySession.reset()
        }
    }

    // ---------------------------------------------------------------- dialer

    fun onOpenDialerRequested() {
        _events.trySend(UiEvent.OpenDialer(settings.value.emergencyNumber))
    }

    fun onDialerOpened() {
        EmergencySession.update { it.copy(dialer = DialerStatus.OPENED) }
    }

    fun onDialerFailed() {
        EmergencySession.update { it.copy(dialer = DialerStatus.FAILED) }
    }

    // ---------------------------------------------------------------- settings

    fun setConfirmBeforeActivating(enabled: Boolean) =
        settingsRepository.setConfirmBeforeActivating(enabled)

    fun setBlinkSpeed(speed: BlinkSpeed) = settingsRepository.setBlinkSpeed(speed)

    fun setEmergencyNumber(number: String) = settingsRepository.setEmergencyNumber(number)

    private companion object {
        const val DEBOUNCE_MS = 1_200L
    }
}
