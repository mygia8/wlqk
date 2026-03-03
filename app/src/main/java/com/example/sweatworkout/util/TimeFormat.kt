package com.example.sweatworkout.util

import kotlin.math.max

fun formatMs(ms: Long): String {
    if (ms < 0) return "--:--"
    val totalSeconds = max(0, ms / 1000)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

