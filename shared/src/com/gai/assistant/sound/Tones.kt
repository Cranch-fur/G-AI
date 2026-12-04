package com.gai.assistant.sound

import com.gai.assistant.data.OpenSound
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Open sounds, synthesised so there are no audio files to bundle or license.
 * Output: 16-bit signed mono PCM at [RATE] Hz, peak around -7 dBFS.
 */
object Tones {
    const val RATE = 44_100

    private val cache = HashMap<OpenSound, ShortArray>()

    fun pcm(sound: OpenSound): ShortArray? =
        if (sound == OpenSound.OFF) null else synchronized(cache) { cache.getOrPut(sound) { render(sound) } }

    private class Note(val start: Double, val freq: Double, val len: Double, val attack: Double, val decay: Double,
                       val gain: Double, val sweepTo: Double? = null, val overtone: Double = 0.18)

    private fun render(sound: OpenSound): ShortArray {
        val notes = when (sound) {
            // Two bell notes, a fifth apart.
            OpenSound.CHIME -> listOf(
                Note(0.00, 1318.5, 0.42, 0.004, 9.0, 0.55),
                Note(0.09, 1975.5, 0.48, 0.004, 8.0, 0.45),
            )
            // A quick upward "blip".
            OpenSound.BUBBLE -> listOf(
                Note(0.00, 420.0, 0.16, 0.006, 16.0, 0.8, sweepTo = 980.0, overtone = 0.05),
                Note(0.07, 760.0, 0.14, 0.006, 20.0, 0.45, sweepTo = 1320.0, overtone = 0.05),
            )
            // Three rising glints with a shimmer.
            OpenSound.SPARKLE -> listOf(
                Note(0.00, 1568.0, 0.26, 0.003, 14.0, 0.40, overtone = 0.30),
                Note(0.06, 2093.0, 0.26, 0.003, 14.0, 0.38, overtone = 0.30),
                Note(0.12, 2637.0, 0.36, 0.003, 11.0, 0.36, overtone = 0.30),
            )
            // Warm, quiet two-note pad.
            OpenSound.SOFT -> listOf(
                Note(0.00, 440.0, 0.55, 0.045, 5.5, 0.55, overtone = 0.08),
                Note(0.03, 659.3, 0.55, 0.045, 5.5, 0.40, overtone = 0.08),
            )
            OpenSound.OFF -> emptyList()
        }
        val total = notes.maxOf { it.start + it.len }
        val buf = DoubleArray((total * RATE).toInt() + 1)
        for (n in notes) {
            val from = (n.start * RATE).toInt()
            val count = (n.len * RATE).toInt()
            var phase = 0.0
            var phase2 = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / RATE
                val f = n.sweepTo?.let { n.freq + (it - n.freq) * min(1.0, t / (n.len * 0.6)) } ?: n.freq
                phase += 2 * PI * f / RATE
                phase2 += 2 * PI * f * 2.0 / RATE
                val env = min(1.0, t / n.attack) * exp(-n.decay * t) *
                    min(1.0, (n.len - t) / 0.02) // short fade-out, no click
                buf[from + i] += n.gain * env * (sin(phase) + n.overtone * sin(phase2))
            }
        }
        val peak = buf.maxOf { kotlin.math.abs(it) }.coerceAtLeast(1e-9)
        val scale = 0.45 * Short.MAX_VALUE / peak
        return ShortArray(buf.size) { (buf[it] * scale).toInt().toShort() }
    }
}
