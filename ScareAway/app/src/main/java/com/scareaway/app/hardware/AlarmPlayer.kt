package com.scareaway.app.hardware

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log

/**
 * Loops the synthesised siren on the ALARM audio stream using a static AudioTrack
 * (gapless looping, instant pause/resume, no files or MediaPlayer state machine).
 * Raises the alarm-stream volume to maximum and restores it on release().
 */
class AlarmPlayer(context: Context) {

    private val audioManager = context.applicationContext.getSystemService(AudioManager::class.java)
    private var track: AudioTrack? = null
    private var originalAlarmVolume: Int? = null

    var isPlaying: Boolean = false
        private set

    val hasTrack: Boolean get() = track != null

    /** @return true if the siren is now playing. */
    fun start(): Boolean {
        if (track != null) return true
        return try {
            raiseAlarmVolume()
            val pcm = SirenSynth.pcm

            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SirenSynth.SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val newTrack = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            newTrack.write(pcm, 0, pcm.size)
            // A static track only reports STATE_INITIALIZED once data has been written.
            if (newTrack.state != AudioTrack.STATE_INITIALIZED) {
                newTrack.release()
                restoreAlarmVolume()
                return false
            }
            newTrack.setLoopPoints(0, pcm.size, -1) // -1 = loop forever
            newTrack.setVolume(AudioTrack.getMaxVolume())
            newTrack.play()

            track = newTrack
            isPlaying = true
            true
        } catch (e: Exception) {
            Log.e(TAG, "Could not start alarm", e)
            release()
            false
        }
    }

    fun pause() {
        track?.let { runCatching { it.pause() } }
        isPlaying = false
    }

    fun resume() {
        track?.let {
            runCatching { it.play() }
            isPlaying = true
        }
    }

    /** Stops playback, frees the audio track and restores the user's alarm volume. Idempotent. */
    fun release() {
        track?.let { t ->
            runCatching { t.pause() }
            runCatching { t.flush() }
            runCatching { t.stop() }
            runCatching { t.release() }
        }
        track = null
        isPlaying = false
        restoreAlarmVolume()
    }

    private fun raiseAlarmVolume() {
        runCatching {
            if (originalAlarmVolume == null) {
                originalAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            }
            audioManager.setStreamVolume(
                AudioManager.STREAM_ALARM,
                audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM),
                0,
            )
        }
    }

    private fun restoreAlarmVolume() {
        originalAlarmVolume?.let { volume ->
            runCatching { audioManager.setStreamVolume(AudioManager.STREAM_ALARM, volume, 0) }
        }
        originalAlarmVolume = null
    }

    private companion object {
        const val TAG = "AlarmPlayer"
    }
}
