package com.example.sweatworkout.data

import android.content.Context
import android.os.Environment
import java.io.File

object VideoLibraryPaths {
    private const val ROOT_DIR_NAME = "SweatWorkout"

    fun rootDir(context: Context): File {
        val movies = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
        return File(movies, ROOT_DIR_NAME)
    }

    fun transitionsDir(root: File): File = File(root, "transitions")
    fun mainsDir(root: File): File = File(root, "mains")
}

