package com.example.sweatworkout.domain

import androidx.media3.common.C
import java.io.File

sealed class WorkoutItem(
    open val file: File,
    open var durationMs: Long = C.TIME_UNSET,
    open var startMs: Long = 0L,
    open var endMs: Long = 0L
) {
    data class TransitionItem(
        val type: TransitionType,
        val index: Int, // 1..6
        override val file: File,
        override var durationMs: Long = C.TIME_UNSET,
        override var startMs: Long = 0L,
        override var endMs: Long = 0L
    ) : WorkoutItem(file, durationMs, startMs, endMs)

    data class MainItem(
        val intensity: MainIntensity,
        override val file: File,
        override var durationMs: Long = C.TIME_UNSET,
        override var startMs: Long = 0L,
        override var endMs: Long = 0L
    ) : WorkoutItem(file, durationMs, startMs, endMs)
}

