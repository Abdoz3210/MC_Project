package com.lafamilia.app.domain

import kotlin.math.max
import kotlin.math.roundToInt

/** The sums behind voice notes, kept free of Android so they can be tested. */
object VoiceRules {
    /** Shorter than this is an accidental tap, not a voice note. */
    const val MIN_MS = 700L

    /** Longest voice note: about 480 KB at our bit rate, well under a Firestore document's 1 MB. */
    const val MAX_MS = 120_000L

    const val BARS = 40

    /** Drag this far towards the start side while holding the mic to cancel. */
    const val CANCEL_DRAG_DP = 120

    /**
     * Loudness (of 32767) treated as a normal voice. A quiet room is scaled against this, not
     * against its own loudest moment, so background hiss stays short instead of filling the bubble.
     */
    const val VOICE_LEVEL = 6000

    /**
     * Turns the loudness samples taken while recording into [bars] bars of 0..100, each bar the
     * loudest sample of its slice, scaled so the loudest bar is full height (or against a normal
     * voice level, for a quiet note). Every bar is at least 6 so the shape is visible.
     */
    fun waveform(samples: List<Int>, bars: Int = BARS): List<Int> {
        if (samples.isEmpty()) return List(bars) { 6 }
        val slices = (0 until bars).map { i ->
            val from = i * samples.size / bars
            val to = max(from + 1, (i + 1) * samples.size / bars).coerceAtMost(samples.size)
            samples.subList(from.coerceAtMost(samples.size - 1), to).maxOrNull() ?: 0
        }
        val loudest = max(slices.maxOrNull() ?: 0, VOICE_LEVEL)
        return slices.map { (it * 100f / loudest).roundToInt().coerceIn(6, 100) }
    }

    /** "0:07" on the timer and under the bubble. */
    fun clock(ms: Long): String {
        val seconds = (ms / 1000).coerceAtLeast(0)
        return "%d:%02d".format(seconds / 60, seconds % 60)
    }
}
