package com.example.sweatworkout.ui.player

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.tv.material3.AlertDialog
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.LinearProgressIndicator
import androidx.tv.material3.Text
import com.example.sweatworkout.R
import com.example.sweatworkout.util.formatMs

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PlayerScreen(
    onFinished: (plannedMs: Long, actualMs: Long) -> Unit,
    onBackToHome: () -> Unit,
    vm: PlayerViewModel = viewModel()
) {
    val errors by vm.errors.collectAsState()
    val controller by vm.controller.collectAsState()

    var showExitDialog by remember { mutableStateOf(false) }

    if (errors.isNotEmpty()) {
        BackHandler {
            onBackToHome()
        }
    } else {
        BackHandler(enabled = showExitDialog) {
            showExitDialog = false
        }

        BackHandler(enabled = !showExitDialog) {
            showExitDialog = true
        }
    }

    // 播放结束自动进入结束页
    val dummyEndedFlow = remember { kotlinx.coroutines.flow.MutableStateFlow(false) }
    val ended by (controller?.playbackEnded ?: dummyEndedFlow).collectAsState()
    LaunchedEffect(ended, controller) {
        if (ended && controller != null) {
            val planned = controller!!.totalDurationMs.value
            val actual = planned
            onFinished(planned, actual)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false

                if (showExitDialog) return@onPreviewKeyEvent false

                when (event.key) {
                    Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> {
                        vm.togglePlayPause()
                        true
                    }

                    Key.DirectionLeft -> {
                        vm.seekLeft()
                        true
                    }

                    Key.DirectionRight -> {
                        vm.seekRight()
                        true
                    }

                    Key.Back, Key.Escape -> {
                        showExitDialog = true
                        true
                    }

                    else -> false
                }
            }
    ) {
        if (errors.isNotEmpty()) {
            ErrorPanel(
                errors = errors,
                onBack = onBackToHome
            )
        } else if (controller != null) {
            VideoSurface(controller = controller!!)
            PlayerOverlay(controller = controller!!)
        } else {
            Text(
                text = "正在准备播放…",
                modifier = Modifier.align(Alignment.Center),
                fontSize = 22.sp
            )
        }

        if (showExitDialog) {
            ExitConfirmDialog(
                onContinue = { showExitDialog = false },
                onQuit = {
                    val planned = vm.plannedTotalMs()
                    val actual = vm.currentActualMs()
                    onFinished(planned, actual)
                }
            )
        }
    }
}

@Composable
private fun VideoSurface(controller: com.example.sweatworkout.player.WorkoutPlayerController) {
    val context = LocalContext.current
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = {
            PlayerView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                player = controller.player
                setShutterBackgroundColor(android.graphics.Color.BLACK)
            }
        },
        update = { view ->
            view.player = controller.player
        }
    )
}

@Composable
private fun PlayerOverlay(controller: com.example.sweatworkout.player.WorkoutPlayerController) {
    val total by controller.totalDurationMs.collectAsState()
    val global by controller.globalPositionMs.collectAsState()
    val ready by controller.durationReady.collectAsState()
    val playing by controller.isPlaying.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(
                    text = if (playing) "播放中" else "已暂停",
                    fontSize = 18.sp,
                    color = Color(0xFFB0B0B0)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${stringResource(R.string.player_total_time)}：${if (ready) formatMs(total) else stringResource(R.string.player_calculating)}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${stringResource(R.string.player_done_time)}：${formatMs(global)}",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            val progress = if (ready && total > 0) (global.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
            LinearProgressIndicator(
                progress = progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${formatMs(global)} / ${if (ready) formatMs(total) else "--:--"}",
                fontSize = 18.sp,
                color = Color(0xFFB0B0B0)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.player_hint_keys),
                fontSize = 16.sp,
                color = Color(0xFF8A8A8A)
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ExitConfirmDialog(
    onContinue: () -> Unit,
    onQuit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onContinue,
        title = { Text(text = stringResource(R.string.exit_title)) },
        text = { Text(text = stringResource(R.string.exit_message)) },
        confirmButton = {
            Button(onClick = onContinue) {
                Text(text = stringResource(R.string.exit_continue), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Button(onClick = onQuit) {
                Text(text = stringResource(R.string.exit_quit), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ErrorPanel(
    errors: List<String>,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(48.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "无法开始播放", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF6B6B))
        Spacer(Modifier.height(16.dp))
        errors.forEach { Text(text = "错误：$it", fontSize = 18.sp, color = Color(0xFFFFB3B3)) }
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack, modifier = Modifier.width(360.dp).height(72.dp)) {
            Text(text = "返回首页", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

