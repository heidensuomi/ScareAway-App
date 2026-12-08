package com.scareaway.app.hardware

import kotlin.math.PI
import kotlin.math.sin

/**
 * Generates one cycle of an emergency "wail" siren (rising and falling tone) as 16-bit mono PCM.
 * The cycle is tuned to contain a whole number of waveform periods so it loops without a click.
 * Synthesising it means the app needs no bundled audio file.
 */
object SirenSynth {
    const val SAMPLE_RATE = 44_100
    private const val CYCLE_SECONDS = 1.4
    private const val LOW_HZ = 600.0
    private const val HIGH_HZ = 1_500.0

    val pcm: ShortArray by lazy { generate() }

    private fun generate(): ShortArray {
        val frames = (SAMPLE_RATE * CYCLE_SECONDS).toInt()

        // Frequency sweep: low -> high -> low, smoothed so the pitch glides.
        val freqs = DoubleArray(frames) { i ->
            val t = i.toDouble() / frames
            val triangle = if (t < 0.5) t * 2 else (1 - t) * 2
            val eased = triangle * triangle * (3 - 2 * triangle)
            LOW_HZ + (HIGH_HZ - LOW_HZ) * eased
        }

        // Nudge the sweep so total phase is an exact multiple of 2*PI => seamless loop point.
        val cycles = freqs.sum() / SAMPLE_RATE
        val scale = Math.round(cycles).toDouble() / cycles

        val out = ShortArray(frames)
        var phase = 0.0
        for (i in 0 until frames) {
            phase += 2 * PI * freqs[i] * scale / SAMPLE_RATE
            // Add odd harmonics and clip slightly: a harsher, louder, more piercing tone.
            val sample = sin(phase) + 0.45 * sin(3 * phase) + 0.2 * sin(5 * phase)
            val clipped = (sample * 1.3).coerceIn(-1.0, 1.0)
            out[i] = (clipped * 0.97 * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
