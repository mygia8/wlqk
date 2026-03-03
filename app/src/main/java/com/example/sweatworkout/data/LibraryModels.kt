package com.example.sweatworkout.data

import com.example.sweatworkout.domain.MainIntensity
import com.example.sweatworkout.domain.TransitionType
import java.io.File

data class TransitionVideo(
    val type: TransitionType,
    val index: Int, // 1..6
    val file: File
)

data class MainDanceVideo(
    val intensity: MainIntensity,
    val file: File
)

data class LibraryScanResult(
    val rootDir: File,
    val transitions: Map<TransitionType, List<TransitionVideo>>,
    val mains: Map<MainIntensity, List<MainDanceVideo>>,
    val missingFiles: List<String>,
    val issues: List<String>
) {
    fun missingForType(type: TransitionType): List<String> =
        missingFiles.filter { it.startsWith("transitions/$type/") }

    fun canStart(type: TransitionType): Boolean {
        val missingTransitions = missingForType(type)
        val anyMain = mains.values.flatten().isNotEmpty()
        return missingTransitions.isEmpty() && anyMain
    }
}

