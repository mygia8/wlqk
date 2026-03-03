package com.example.sweatworkout

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            SweatWorkoutTheme {
                SweatWorkoutApp()
            }
        }
    }
}

@Composable
private fun SweatWorkoutTheme(content: @Composable () -> Unit) {
    SideEffect {
        @Suppress("DEPRECATION")
        // TV 全屏时保持系统栏最小干扰
    }
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Color.Black,
            surface = Color(0xFF0B0B0B),
            onBackground = Color.White,
            onSurface = Color.White,
            primary = Color(0xFF8AB4F8),
            onPrimary = Color.Black,
        ),
        content = content
    )
}

