package com.example.sweatworkout.ui.player

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.sweatworkout.Routes
import com.example.sweatworkout.data.LibraryScanResult
import com.example.sweatworkout.data.VideoScanner
import com.example.sweatworkout.domain.TransitionType
import com.example.sweatworkout.domain.WorkoutQueueBuilder
import com.example.sweatworkout.player.WorkoutPlayerController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlayerViewModel(
    app: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(app) {
    private val scanner = VideoScanner()
    private val builder = WorkoutQueueBuilder()

    private val type: TransitionType =
        savedStateHandle.get<String>(Routes.ArgType)
            ?.let { runCatching { TransitionType.valueOf(it) }.getOrNull() }
            ?: TransitionType.BOXING

    private val _scan = MutableStateFlow<LibraryScanResult?>(null)
    val scan: StateFlow<LibraryScanResult?> = _scan.asStateFlow()

    private val _errors = MutableStateFlow<List<String>>(emptyList())
    val errors: StateFlow<List<String>> = _errors.asStateFlow()

    private val _warnings = MutableStateFlow<List<String>>(emptyList())
    val warnings: StateFlow<List<String>> = _warnings.asStateFlow()

    private val _controller = MutableStateFlow<WorkoutPlayerController?>(null)
    val controller: StateFlow<WorkoutPlayerController?> = _controller.asStateFlow()

    val transitionType: TransitionType get() = type

    init {
        viewModelScope.launch {
            val scan = withContext(Dispatchers.IO) { scanner.scan(getApplication()) }
            _scan.value = scan

            val queue = builder.build(scan, type)
            _errors.value = queue.errors
            _warnings.value = queue.warnings

            if (queue.errors.isNotEmpty()) {
                Log.d("PlayerVM", "queue build errors: ${queue.errors.joinToString()}")
                return@launch
            }

            Log.d("PlayerVM", "starting workout type=$type")
            queue.warnings.forEach { Log.d("PlayerVM", "warning: $it") }

            _controller.value = WorkoutPlayerController(getApplication(), queue.items)
        }
    }

    fun togglePlayPause() {
        _controller.value?.togglePlayPause()
    }

    fun seekLeft() {
        _controller.value?.seekGlobalBy(-WorkoutPlayerController.GLOBAL_SEEK_STEP_MS)
    }

    fun seekRight() {
        _controller.value?.seekGlobalBy(WorkoutPlayerController.GLOBAL_SEEK_STEP_MS)
    }

    fun currentActualMs(): Long = _controller.value?.globalPositionMs?.value ?: 0L
    fun plannedTotalMs(): Long = _controller.value?.totalDurationMs?.value ?: 0L

    override fun onCleared() {
        super.onCleared()
        _controller.value?.stopAndRelease()
        _controller.value = null
    }
}

