package com.example.sweatworkout.ui.selection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.example.sweatworkout.R
import com.example.sweatworkout.data.LibraryScanResult
import com.example.sweatworkout.domain.MainIntensity
import com.example.sweatworkout.domain.TransitionType

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SelectionScreen(
    onStart: (TransitionType) -> Unit,
    vm: SelectionViewModel = viewModel()
) {
    val selected by vm.selectedType.collectAsState()
    val scan by vm.scanResult.collectAsState()
    val isScanning by vm.isScanning.collectAsState()

    val typeFocusRequesters = remember { TransitionType.entries.map { FocusRequester() } }
    val startFocusRequester = remember { FocusRequester() }

    var focusedArea by remember { mutableStateOf(FocusedArea.Types) }
    var selectedIndex by remember { mutableIntStateOf(TransitionType.entries.indexOf(selected).coerceAtLeast(0)) }

    LaunchedEffect(selected) {
        selectedIndex = TransitionType.entries.indexOf(selected).coerceAtLeast(0)
    }

    LaunchedEffect(Unit) {
        typeFocusRequesters.firstOrNull()?.requestFocus()
    }

    LaunchedEffect(Unit) {
        vm.scan()
    }

    val canStart = scan?.canStart(selected) == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(48.dp)
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionUp -> {
                        focusedArea = FocusedArea.Types
                        typeFocusRequesters.getOrNull(selectedIndex)?.requestFocus()
                        true
                    }

                    Key.DirectionDown -> {
                        focusedArea = FocusedArea.Start
                        startFocusRequester.requestFocus()
                        true
                    }

                    Key.DirectionLeft -> {
                        if (focusedArea == FocusedArea.Types) {
                            val next = (selectedIndex - 1).coerceAtLeast(0)
                            if (next != selectedIndex) {
                                selectedIndex = next
                                val type = TransitionType.entries[selectedIndex]
                                vm.setSelectedType(type)
                                typeFocusRequesters[selectedIndex].requestFocus()
                            }
                            true
                        } else {
                            false
                        }
                    }

                    Key.DirectionRight -> {
                        if (focusedArea == FocusedArea.Types) {
                            val next = (selectedIndex + 1).coerceAtMost(TransitionType.entries.lastIndex)
                            if (next != selectedIndex) {
                                selectedIndex = next
                                val type = TransitionType.entries[selectedIndex]
                                vm.setSelectedType(type)
                                typeFocusRequesters[selectedIndex].requestFocus()
                            }
                            true
                        } else {
                            false
                        }
                    }

                    else -> false
                }
            },
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = stringResource(R.string.title_mode),
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TransitionType.entries.forEachIndexed { index, type ->
                val label = when (type) {
                    TransitionType.BOXING -> "BOXING（${stringResource(R.string.label_boxing)}）"
                    TransitionType.GYM -> "GYM（${stringResource(R.string.label_gym)}）"
                    TransitionType.LATIN -> "LATIN（${stringResource(R.string.label_latin)}）"
                }
                Button(
                    modifier = Modifier
                        .width(260.dp)
                        .height(72.dp)
                        .focusRequester(typeFocusRequesters[index]),
                    onClick = {
                        focusedArea = FocusedArea.Types
                        selectedIndex = index
                        vm.setSelectedType(type)
                        typeFocusRequesters[index].requestFocus()
                    }
                ) {
                    Text(
                        text = label,
                        fontSize = 22.sp,
                        fontWeight = if (type == selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        LibraryStatusPanel(scan = scan, selectedType = selected, isScanning = isScanning)

        Spacer(Modifier.weight(1f))

        Button(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .focusRequester(startFocusRequester),
            enabled = canStart,
            onClick = {
                focusedArea = FocusedArea.Start
                if (canStart) onStart(selected)
            }
        ) {
            Text(
                text = stringResource(R.string.action_start),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LibraryStatusPanel(
    scan: LibraryScanResult?,
    selectedType: TransitionType,
    isScanning: Boolean
) {
    val context = LocalContext.current
    val rootPath = scan?.rootDir?.absolutePath ?: run {
        // 在 scan 为空时也给出一个路径提示
        com.example.sweatworkout.data.VideoLibraryPaths.rootDir(context).absolutePath
    }

    Text(
        text = "${stringResource(R.string.missing_subtitle)}：$rootPath",
        fontSize = 16.sp,
        color = Color(0xFFB0B0B0)
    )
    Spacer(Modifier.height(12.dp))

    if (scan == null || isScanning) {
        Text(text = "正在扫描本地视频…", fontSize = 18.sp)
        return
    }

    val missingForSelected = scan.missingForType(selectedType)
    val anyMainCount = scan.mains.values.sumOf { it.size }
    val byIntensity = MainIntensity.entries.joinToString("  ") { i -> "${i.name}:${scan.mains[i].orEmpty().size}" }

    Text(
        text = "主舞库数量：$anyMainCount（$byIntensity）",
        fontSize = 18.sp
    )
    Spacer(Modifier.height(8.dp))

    if (missingForSelected.isNotEmpty() || scan.issues.isNotEmpty() || anyMainCount == 0) {
        Text(
            text = stringResource(R.string.missing_title),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFF6B6B)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.missing_cannot_start),
            fontSize = 16.sp,
            color = Color(0xFFFF6B6B)
        )
        Spacer(Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            missingForSelected.take(20).forEach {
                Text(text = "缺少：$it", fontSize = 14.sp, color = Color(0xFFFFB3B3))
            }
            if (missingForSelected.size > 20) {
                Text(text = "…还有 ${missingForSelected.size - 20} 项缺失", fontSize = 14.sp, color = Color(0xFFFFB3B3))
            }
            scan.issues.take(10).forEach {
                Text(text = "提示：$it", fontSize = 14.sp, color = Color(0xFFFFB3B3))
            }
        }
    } else {
        Text(
            text = "视频库就绪：按“开始”进入训练。",
            fontSize = 18.sp,
            color = Color(0xFF9AE6B4)
        )
    }
}

private enum class FocusedArea { Types, Start }

