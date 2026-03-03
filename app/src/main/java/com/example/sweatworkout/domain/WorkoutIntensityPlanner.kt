package com.example.sweatworkout.domain

import android.util.Log
import com.example.sweatworkout.data.MainDanceVideo
import kotlin.random.Random

data class PlannedMainSequence(
    val mains: List<MainDanceVideo>,
    val warnings: List<String>
)

class WorkoutIntensityPlanner(
    private val random: Random = Random.Default
) {
    private data class IntensityRule(
        val allowed: List<MainIntensity>,
        val preferred: List<MainIntensity>
    )

    private val rules: List<IntensityRule> = listOf(
        // M1：热身起步，不要一上来就拉满
        IntensityRule(
            allowed = listOf(MainIntensity.LOW, MainIntensity.MID),
            preferred = listOf(MainIntensity.LOW, MainIntensity.MID)
        ),
        // M2：进入状态，优先 MID
        IntensityRule(
            allowed = listOf(MainIntensity.LOW, MainIntensity.MID, MainIntensity.HIGH),
            preferred = listOf(MainIntensity.MID)
        ),
        // M3：偏强，允许 MID/HIGH
        IntensityRule(
            allowed = listOf(MainIntensity.MID, MainIntensity.HIGH),
            preferred = listOf(MainIntensity.HIGH, MainIntensity.MID)
        ),
        // M4：维持强度，优先 HIGH
        IntensityRule(
            allowed = listOf(MainIntensity.HIGH, MainIntensity.MID),
            preferred = listOf(MainIntensity.HIGH, MainIntensity.MID)
        ),
        // M5：收尾回落，避免最高强度结束（优先 MID/LOW）
        IntensityRule(
            allowed = listOf(MainIntensity.LOW, MainIntensity.MID, MainIntensity.HIGH),
            preferred = listOf(MainIntensity.MID, MainIntensity.LOW)
        )
    )

    fun planMainDances(available: Map<MainIntensity, List<MainDanceVideo>>): PlannedMainSequence {
        val warnings = mutableListOf<String>()
        val all = available.values.flatten()
        if (all.isEmpty()) {
            warnings += "主舞库为空：无法生成 5 首主舞。"
            return PlannedMainSequence(emptyList(), warnings)
        }

        val usedPaths = LinkedHashSet<String>()
        val result = mutableListOf<MainDanceVideo>()

        fun candidates(intensities: List<MainIntensity>, unusedOnly: Boolean): List<MainDanceVideo> {
            val pool = intensities.flatMap { available[it].orEmpty() }
            return if (!unusedOnly) {
                pool
            } else {
                pool.filter { it.file.absolutePath !in usedPaths }
            }
        }

        fun pickOne(pool: List<MainDanceVideo>): MainDanceVideo? {
            if (pool.isEmpty()) return null
            return pool[random.nextInt(pool.size)]
        }

        for (slot in 0 until 5) {
            val rule = rules[slot]

            // 1) 先从 preferred 中找未使用过的视频
            var chosen = pickOne(candidates(rule.preferred, unusedOnly = true))

            // 2) preferred 没有，再从 allowed 中找未使用过的视频
            if (chosen == null) {
                chosen = pickOne(candidates(rule.allowed, unusedOnly = true))
            }

            // 3) 再不行，说明对应强度目录可能为空或总体库不足：从全部强度未使用中兜底
            if (chosen == null) {
                chosen = pickOne(all.filter { it.file.absolutePath !in usedPaths })
            }

            // 4) 仍然不行（总体库不足 5）：允许重复
            if (chosen == null) {
                chosen = pickOne(all)
                if (chosen != null) {
                    warnings += "主舞库不足 5 首，已重复使用：${chosen.file.name}"
                }
            }

            if (chosen != null) {
                if (!usedPaths.add(chosen.file.absolutePath)) {
                    warnings += "主舞发生重复（库不足或兜底触发）：${chosen.file.name}"
                }
                result += chosen
            } else {
                warnings += "slot=${slot + 1} 未能选择到主舞（不可达分支）。"
            }
        }

        warnings.distinct().forEach { Log.d("Planner", it) }
        return PlannedMainSequence(result, warnings.distinct())
    }
}

