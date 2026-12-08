package com.scareaway.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Time the flashlight stays on (and then off) per blink phase. Smaller = faster strobe. */
enum class BlinkSpeed(val label: String, val intervalMs: Long) {
    MAX("Max", 60L),
    FAST("Fast", 100L),
    NORMAL("Normal", 200L),
}

val SUPPORTED_EMERGENCY_NUMBERS = listOf("911", "112", "999", "000")

data class AppSettings(
    val confirmBeforeActivating: Boolean = false,
    val blinkSpeed: BlinkSpeed = BlinkSpeed.FAST,
    val emergencyNumber: String = "911",
)

class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(current())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    /** Reads persisted values fresh. The service uses this at the start of every session. */
    fun current(): AppSettings {
        val speed = runCatching { BlinkSpeed.valueOf(prefs.getString(KEY_BLINK, "") ?: "") }
            .getOrDefault(BlinkSpeed.FAST)
        val number = prefs.getString(KEY_NUMBER, null)
            ?.takeIf { it in SUPPORTED_EMERGENCY_NUMBERS }
            ?: "911"
        return AppSettings(
            confirmBeforeActivating = prefs.getBoolean(KEY_CONFIRM, false),
            blinkSpeed = speed,
            emergencyNumber = number,
        )
    }

    fun setConfirmBeforeActivating(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CONFIRM, enabled).apply()
        _settings.value = current()
    }

    fun setBlinkSpeed(speed: BlinkSpeed) {
        prefs.edit().putString(KEY_BLINK, speed.name).apply()
        _settings.value = current()
    }

    fun setEmergencyNumber(number: String) {
        if (number !in SUPPORTED_EMERGENCY_NUMBERS) return
        prefs.edit().putString(KEY_NUMBER, number).apply()
        _settings.value = current()
    }

    private companion object {
        const val PREFS_NAME = "scare_away_settings"
        const val KEY_CONFIRM = "confirm_before_activating"
        const val KEY_BLINK = "blink_speed"
        const val KEY_NUMBER = "emergency_number"
    }
}
