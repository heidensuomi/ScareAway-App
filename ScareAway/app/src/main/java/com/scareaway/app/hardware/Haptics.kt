package com.scareaway.app.hardware

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Short confirmation buzzes when emergency mode starts and stops. */
class Haptics(context: Context) {

    private val vibrator: Vibrator? =
        context.applicationContext.getSystemService(VibratorManager::class.java)?.defaultVibrator

    fun activation() = vibrate(longArrayOf(0, 120, 70, 120, 70, 300))

    fun deactivation() = vibrate(longArrayOf(0, 90))

    private fun vibrate(pattern: LongArray) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching { v.vibrate(VibrationEffect.createWaveform(pattern, -1)) }
    }
}
