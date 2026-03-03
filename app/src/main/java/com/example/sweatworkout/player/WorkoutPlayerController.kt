package com.example.sweatworkout.player

import android.content.Context
import android.util.Log
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.ExoPlayer
import com.example.sweatworkout.domain.WorkoutItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max

class WorkoutPlayerController(
    context: Context,
    initialItems: List<WorkoutItem>,
) {
    companion object {
        const val GLOBAL_SEEK_STEP_MS = 30_000L
        private const val TICK_MS = 200L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(context).build()
    val player: ExoPlayer get() = exoPlayer

    private val _items = MutableStateFlow(initialItems)
    val items: StateFlow<List<WorkoutItem>> = _items

    private val _totalDurationMs = MutableStateFlow(0L)
    val totalDurationMs: StateFlow<Long> = _totalDurationMs

    private val _durationReady = MutableStateFlow(false)
    val durationReady: StateFlow<Boolean> = _durationReady

    private val _currentItemIndex = MutableStateFlow(0)
    val currentItemIndex: StateFlow<Int> = _currentItemIndex

    private val _currentItemPositionMs = MutableStateFlow(0L)
    val currentItemPositionMs: StateFlow<Long> = _currentItemPositionMs

    private val _globalPositionMs = MutableStateFlow(0L)
    val globalPositionMs: StateFlow<Long> = _globalPositionMs

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _playbackEnded = MutableStateFlow(false)
    val playbackEnded: StateFlow<Boolean> = _playbackEnded

    private var tickerJob: Job? = null

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                refreshDurationsFromTimeline(timeline)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                _currentItemIndex.value = exoPlayer.currentMediaItemIndex
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    _playbackEnded.value = true
                }
            }
        })

        val mediaItems = initialItems.mapIndexed { index, item ->
            MediaItem.Builder()
                .setUri(item.file.toUri())
                .setTag(index)
                .build()
        }
        exoPlayer.setMediaItems(mediaItems, /* resetPosition= */ true)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true

        startTicker()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val index = exoPlayer.currentMediaItemIndex
                val itemPos = exoPlayer.currentPosition

                _currentItemIndex.value = index
                _currentItemPositionMs.value = itemPos
                _globalPositionMs.value = computeGlobalPosition(index, itemPos)

                delay(TICK_MS)
            }
        }
    }

    private fun computeGlobalPosition(itemIndex: Int, itemPositionMs: Long): Long {
        val items = _items.value
        val prefix = items.take(itemIndex).sumOf { if (it.durationMs == C.TIME_UNSET) 0L else max(0L, it.durationMs) }
        return prefix + max(0L, itemPositionMs)
    }

    private fun refreshDurationsFromTimeline(timeline: Timeline) {
        val current = _items.value
        if (current.isEmpty()) return

        val window = Timeline.Window()
        val updated = current.mapIndexed { index, item ->
            if (index >= timeline.windowCount) return@mapIndexed item
            timeline.getWindow(index, window)
            val d = window.durationMs
            if (d != C.TIME_UNSET && d >= 0) {
                when (item) {
                    is WorkoutItem.TransitionItem -> item.copy(durationMs = d)
                    is WorkoutItem.MainItem -> item.copy(durationMs = d)
                }
            } else {
                item
            }
        }

        val timelineReady = updated.all { it.durationMs != C.TIME_UNSET && it.durationMs >= 0 }

        val withAxis = recomputeAxis(updated)
        val total = withAxis.lastOrNull()?.endMs ?: 0L

        _items.value = withAxis
        _totalDurationMs.value = total
        _durationReady.value = timelineReady && total > 0

        Log.d("Timeline", "durationReady=${_durationReady.value}, totalMs=$total")
    }

    private fun recomputeAxis(items: List<WorkoutItem>): List<WorkoutItem> {
        var acc = 0L
        return items.map { item ->
            val d = if (item.durationMs == C.TIME_UNSET) 0L else max(0L, item.durationMs)
            val start = acc
            val end = start + d
            acc = end
            when (item) {
                is WorkoutItem.TransitionItem -> item.copy(startMs = start, endMs = end)
                is WorkoutItem.MainItem -> item.copy(startMs = start, endMs = end)
            }
        }
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
    }

    fun seekGlobalBy(deltaMs: Long) {
        val total = _totalDurationMs.value
        if (total <= 0L || !_durationReady.value) {
            Log.d("GlobalSeek", "ignored: duration not ready, total=$total")
            return
        }

        val current = _globalPositionMs.value
        val target = (current + deltaMs).coerceIn(0L, total)
        seekGlobalTo(target)
    }

    fun seekGlobalTo(targetMs: Long) {
        val mapping = mapGlobalToItem(targetMs) ?: run {
            Log.d("GlobalSeek", "map failed: target=$targetMs")
            return
        }
        val (index, offset) = mapping
        Log.d("GlobalSeek", "target=$targetMs -> index=$index offset=$offset")
        exoPlayer.seekTo(index, offset)
    }

    private fun mapGlobalToItem(globalMs: Long): Pair<Int, Long>? {
        val list = _items.value
        if (list.isEmpty()) return null

        val clamped = globalMs.coerceIn(0L, _totalDurationMs.value)

        val foundIndex = list.indexOfFirst { clamped >= it.startMs && clamped < it.endMs }
        if (foundIndex >= 0) {
            return foundIndex to (clamped - list[foundIndex].startMs)
        }

        // clamped == totalDuration 时，落在最后一段末尾
        val lastIndex = list.lastIndex
        if (lastIndex >= 0 && clamped == _totalDurationMs.value) {
            val last = list[lastIndex]
            val offset = max(0L, last.endMs - last.startMs)
            return lastIndex to offset
        }

        return null
    }

    fun stopAndRelease() {
        tickerJob?.cancel()
        tickerJob = null
        scope.cancel()
        try {
            exoPlayer.stop()
        } finally {
            exoPlayer.release()
        }
    }
}

