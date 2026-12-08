package com.scareaway.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ServiceCompat
import com.scareaway.app.data.SettingsRepository
import com.scareaway.app.domain.AlarmStatus
import com.scareaway.app.domain.EmergencyMode
import com.scareaway.app.domain.EmergencySession
import com.scareaway.app.domain.FlashlightStatus
import com.scareaway.app.hardware.AlarmPlayer
import com.scareaway.app.hardware.FlashlightController
import com.scareaway.app.hardware.Haptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Owns every piece of hardware used during an emergency session: torch, siren, audio focus,
 * wake lock. One start path and one stop path guarantee the flashlight and alarm always start
 * and stop together, and releaseResources() is idempotent so nothing can be left running.
 *
 * Runs as a foreground service so it survives the app being backgrounded or swiped away.
 * START_NOT_STICKY: if Android ever kills the process, nothing restarts on its own.
 */
class EmergencyService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var flashlight: FlashlightController
    private lateinit var alarm: AlarmPlayer
    private lateinit var haptics: Haptics
    private lateinit var audioManager: AudioManager
    private lateinit var powerManager: PowerManager

    private var focusRequest: AudioFocusRequest? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var blinkJob: Job? = null
    private var interruptionJob: Job? = null
    private var running = false

    @Volatile
    private var thermalThrottled = false

    private val thermalListener = PowerManager.OnThermalStatusChangedListener { status ->
        thermalThrottled = status >= PowerManager.THERMAL_STATUS_SEVERE
    }

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                interruptionJob?.cancel()
                resumeAlarm()
            }
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> onAudioInterrupted()
            // AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK is ignored on purpose: an alarm must stay loud.
            else -> Unit
        }
    }

    override fun onCreate() {
        super.onCreate()
        flashlight = FlashlightController(this)
        alarm = AlarmPlayer(this)
        haptics = Haptics(this)
        audioManager = getSystemService(AudioManager::class.java)
        powerManager = getSystemService(PowerManager::class.java)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val mode = intent.getStringExtra(EXTRA_MODE)
                    ?.let { name -> runCatching { EmergencyMode.valueOf(name) }.getOrNull() }
                    ?: EmergencyMode.FOLLOWING
                beginSession(mode)
            }
            ACTION_STOP -> endSession()
            else -> if (!running) stopSelf()
        }
        return START_NOT_STICKY
    }

    // ---------------------------------------------------------------- session start / stop

    private fun beginSession(mode: EmergencyMode) {
        // Must happen immediately: Android requires startForeground() shortly after
        // startForegroundService(), even if we end up not running.
        promoteToForeground()
        if (running) return
        running = true

        EmergencySession.tryBegin(mode, flashlight.hasFlash) // no-op if the UI already did it
        acquireWakeLock()
        haptics.activation()

        requestAudioFocus()
        val alarmStarted = alarm.start()
        EmergencySession.update {
            it.copy(alarm = if (alarmStarted) AlarmStatus.PLAYING else AlarmStatus.ERROR)
        }

        powerManager.addThermalStatusListener(mainExecutor, thermalListener)
        thermalThrottled = powerManager.currentThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE

        startBlinking(SettingsRepository(this).current().blinkSpeed.intervalMs)
    }

    private fun endSession() {
        if (running) haptics.deactivation()
        releaseResources()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /** Idempotent. Also called from onDestroy so a killed/destroyed service never leaves anything on. */
    private fun releaseResources() {
        running = false
        interruptionJob?.cancel()
        blinkJob?.cancel() // cancel first, so the loop cannot switch the torch on again
        flashlight.turnOff()
        alarm.release()
        runCatching { focusRequest?.let { audioManager.abandonAudioFocusRequest(it) } }
        focusRequest = null
        runCatching { powerManager.removeThermalStatusListener(thermalListener) }
        runCatching { wakeLock?.takeIf { it.isHeld }?.release() }
        wakeLock = null
        EmergencySession.reset()
    }

    override fun onDestroy() {
        releaseResources()
        scope.cancel()
        super.onDestroy()
    }

    // ---------------------------------------------------------------- flashlight

    private fun startBlinking(intervalMs: Long) {
        blinkJob?.cancel()
        if (!flashlight.hasFlash) {
            publishFlashlight(FlashlightStatus.NO_HARDWARE)
            return
        }
        blinkJob = scope.launch {
            var on = false
            while (isActive) {
                if (thermalThrottled) {
                    // Device is overheating: pause the strobe, keep the siren going.
                    flashlight.turnOff()
                    on = false
                    publishFlashlight(FlashlightStatus.COOLING_DOWN)
                    delay(THERMAL_RECHECK_MS)
                    continue
                }
                val next = !on
                if (flashlight.set(next)) {
                    on = next
                    publishFlashlight(FlashlightStatus.FLASHING)
                    delay(intervalMs)
                } else {
                    // Torch busy (another app is using the camera) - keep retrying.
                    on = false
                    publishFlashlight(FlashlightStatus.BLOCKED)
                    delay(RETRY_DELAY_MS)
                }
            }
        }
    }

    private fun publishFlashlight(status: FlashlightStatus) {
        EmergencySession.update { it.copy(flashlight = status) }
    }

    // ---------------------------------------------------------------- audio focus & calls

    private fun requestAudioFocus() {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(attributes)
            .setAcceptsDelayedFocusGain(false)
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener(focusListener, Handler(Looper.getMainLooper()))
            .build()
        // Result intentionally ignored: even if focus is refused (e.g. already in a call),
        // the alarm still plays - safety first.
        audioManager.requestAudioFocus(request)
        focusRequest = request
    }

    /**
     * Another app took audio focus. If it is a phone call (including the emergency call the user
     * places from the dialer) the siren pauses so the caller can be heard, and resumes
     * automatically afterwards. If it is NOT a call, the siren resumes after a short grace period.
     */
    private fun onAudioInterrupted() {
        if (!running) return
        if (alarm.isPlaying) {
            alarm.pause()
            EmergencySession.update { it.copy(alarm = AlarmStatus.INTERRUPTED) }
        }
        interruptionJob?.cancel()
        interruptionJob = scope.launch {
            delay(INTERRUPTION_GRACE_MS)
            while (isActive && isCallAudioActive()) delay(INTERRUPTION_POLL_MS)
            resumeAlarm()
        }
    }

    private fun resumeAlarm() {
        if (!running || !alarm.hasTrack) return
        if (!alarm.isPlaying) alarm.resume()
        EmergencySession.update {
            if (it.alarm == AlarmStatus.INTERRUPTED) it.copy(alarm = AlarmStatus.PLAYING) else it
        }
    }

    private fun isCallAudioActive(): Boolean = when (audioManager.mode) {
        AudioManager.MODE_IN_CALL,
        AudioManager.MODE_IN_COMMUNICATION,
        AudioManager.MODE_RINGTONE,
        AudioManager.MODE_CALL_SCREENING -> true
        else -> false
    }

    // ---------------------------------------------------------------- foreground & wake lock

    private fun promoteToForeground() {
        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                EmergencyNotifications.build(this),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } catch (e: Exception) {
            // The app is in the foreground when the user taps a button, so it can keep running
            // as a plain started service even if promotion fails.
            Log.e(TAG, "Could not enter foreground mode", e)
        }
    }

    private fun acquireWakeLock() {
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ScareAway:Emergency")
            .apply {
                setReferenceCounted(false)
                acquire(WAKE_LOCK_TIMEOUT_MS)
            }
    }

    companion object {
        private const val TAG = "EmergencyService"
        private const val NOTIFICATION_ID = 4711

        const val ACTION_START = "com.scareaway.app.action.START"
        const val ACTION_STOP = "com.scareaway.app.action.STOP"
        const val EXTRA_MODE = "mode"

        private const val RETRY_DELAY_MS = 750L
        private const val THERMAL_RECHECK_MS = 1_000L
        private const val INTERRUPTION_GRACE_MS = 2_000L
        private const val INTERRUPTION_POLL_MS = 1_000L
        private const val WAKE_LOCK_TIMEOUT_MS = 4 * 60 * 60 * 1_000L

        fun startIntent(context: Context, mode: EmergencyMode): Intent =
            Intent(context, EmergencyService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_MODE, mode.name)

        fun stopIntent(context: Context): Intent =
            Intent(context, EmergencyService::class.java).setAction(ACTION_STOP)
    }
}
