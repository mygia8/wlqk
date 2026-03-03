package com.example.sweatworkout.domain

import android.util.Log
import com.example.sweatworkout.data.LibraryScanResult
import com.example.sweatworkout.data.MainDanceVideo
import com.example.sweatworkout.data.TransitionVideo

data class WorkoutQueueResult(
    val items: List<WorkoutItem>,
    val warnings: List<String>,
    val errors: List<String>
)

class WorkoutQueueBuilder(
    private val planner: WorkoutIntensityPlanner = WorkoutIntensityPlanner()
) {
    fun build(scan: LibraryScanResult, transitionType: TransitionType): WorkoutQueueResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val transitionVideos: List<TransitionVideo> = scan.transitions[transitionType].orEmpty()
        if (transitionVideos.size < 6) {
            errors += "过渡舞不完整：$transitionType 需要 6 段（T01..T06）"
        }

        val planned: List<MainDanceVideo> = planner.planMainDances(scan.mains).also {
            warnings += it.warnings
        }.mains

        if (planned.isEmpty()) {
            errors += "主舞库为空：至少需要 1 个主舞视频"
        }

        if (errors.isNotEmpty()) {
            Log.d("WorkoutQueue", "build failed: ${errors.joinToString()}")
            return WorkoutQueueResult(emptyList(), warnings.distinct(), errors)
        }

        val t = transitionVideos.sortedBy { it.index }
        val m = planned.take(5)

        val items = listOf(
            WorkoutItem.TransitionItem(transitionType, 1, t[0].file),
            WorkoutItem.MainItem(m[0].intensity, m[0].file),
            WorkoutItem.TransitionItem(transitionType, 2, t[1].file),
            WorkoutItem.MainItem(m[1].intensity, m[1].file),
            WorkoutItem.TransitionItem(transitionType, 3, t[2].file),
            WorkoutItem.MainItem(m[2].intensity, m[2].file),
            WorkoutItem.TransitionItem(transitionType, 4, t[3].file),
            WorkoutItem.MainItem(m[3].intensity, m[3].file),
            WorkoutItem.TransitionItem(transitionType, 5, t[4].file),
            WorkoutItem.MainItem(m[4].intensity, m[4].file),
            WorkoutItem.TransitionItem(transitionType, 6, t[5].file),
        )

        Log.d("WorkoutQueue", "Queue(11) for $transitionType")
        items.forEachIndexed { index, item ->
            when (item) {
                is WorkoutItem.TransitionItem ->
                    Log.d("WorkoutQueue", "#$index Transition T%02d %s".format(item.index, item.file.name))
                is WorkoutItem.MainItem ->
                    Log.d("WorkoutQueue", "#$index Main ${item.intensity} ${item.file.name}")
            }
        }

        return WorkoutQueueResult(items, warnings.distinct(), errors)
    }
}

