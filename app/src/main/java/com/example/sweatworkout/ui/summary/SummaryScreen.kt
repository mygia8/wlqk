package com.example.sweatworkout.ui.summary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.example.sweatworkout.R
import com.example.sweatworkout.util.formatMs
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun SummaryScreen(
    plannedMs: Long,
    actualMs: Long,
    onAutoBackHome: () -> Unit
) {
    LaunchedEffect(Unit) {
        delay(4000)
        onAutoBackHome()
    }

    val pct = if (plannedMs > 0) ((actualMs.toDouble() / plannedMs.toDouble()) * 100.0).coerceIn(0.0, 100.0) else 0.0
    val pctText = "${pct.roundToInt()}%"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(64.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.summary_title),
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(24.dp))

        Text(
            text = "${stringResource(R.string.summary_planned)}：${formatMs(plannedMs)}",
            fontSize = 22.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "${stringResource(R.string.summary_actual)}：${formatMs(actualMs)}（$pctText）",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.summary_encourage),
            fontSize = 20.sp,
            color = Color(0xFFB0B0B0)
        )
    }
}

