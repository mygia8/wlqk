package com.example.sweatworkout.data

import android.content.Context
import android.util.Log
import com.example.sweatworkout.domain.MainIntensity
import com.example.sweatworkout.domain.TransitionType
import java.io.File

class VideoScanner {
    fun scan(context: Context): LibraryScanResult {
        val root = VideoLibraryPaths.rootDir(context)
        val missing = mutableListOf<String>()
        val issues = mutableListOf<String>()

        if (!root.exists()) {
            issues += "目录不存在：${root.absolutePath}"
        }

        val transitionsRoot = VideoLibraryPaths.transitionsDir(root)
        val transitions = TransitionType.entries.associateWith { type ->
            val typeDir = File(transitionsRoot, type.name)
            val list = mutableListOf<TransitionVideo>()
            for (i in 1..6) {
                val name = "T%02d.mp4".format(i)
                val file = File(typeDir, name)
                if (file.exists() && file.isFile) {
                    list += TransitionVideo(type, i, file)
                } else {
                    missing += "transitions/$type/$name"
                }
            }
            list
        }

        val mainsRoot = VideoLibraryPaths.mainsDir(root)
        val mains = MainIntensity.entries.associateWith { intensity ->
            val dir = File(mainsRoot, intensity.name)
            val mp4s = dir.listFiles()
                ?.filter { it.isFile && it.extension.equals("mp4", ignoreCase = true) }
                ?.sortedBy { it.name.lowercase() }
                .orEmpty()

            if (!dir.exists()) {
                issues += "目录不存在：mains/${intensity.name}/"
            } else if (mp4s.isEmpty()) {
                issues += "目录为空：mains/${intensity.name}/"
            }

            mp4s.map { MainDanceVideo(intensity, it) }
        }

        Log.d("VideoScanner", "root=${root.absolutePath}")
        Log.d("VideoScanner", "missing=${missing.size}, issues=${issues.size}")

        return LibraryScanResult(
            rootDir = root,
            transitions = transitions,
            mains = mains,
            missingFiles = missing.sorted(),
            issues = issues
        )
    }
}

