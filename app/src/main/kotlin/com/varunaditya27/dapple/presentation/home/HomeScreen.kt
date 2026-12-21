package com.varunaditya27.dapple.presentation.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.varunaditya27.dapple.DappleApplication
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.core.design.DappleText
import com.varunaditya27.dapple.core.design.components.RecordButton
import com.varunaditya27.dapple.core.design.components.RecordButtonMode
import com.varunaditya27.dapple.data.AppSettings
import com.varunaditya27.dapple.recording.RecordingService
import com.varunaditya27.dapple.recording.RecordingState
import com.varunaditya27.dapple.recording.isActive
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HomeScreen(onOpenRecording: () -> Unit) {
    val context = LocalContext.current
    val container = (context.applicationContext as DappleApplication).container
    val settings by container.settings.settings.collectAsState(initial = AppSettings())
    val recordingState by container.recording.state.collectAsState()
    val haptics = LocalHapticFeedback.current

    val start = rememberRecordStarter {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        RecordingService.start(context)
        onOpenRecording()
    }
    val recording = recordingState.isActive || recordingState is RecordingState.Saved

    Box(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp)) {
        Column(Modifier.align(Alignment.TopStart)) {
            Text(greeting(settings.displayName), style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            RecordButton(
                mode = if (recording) RecordButtonMode.Recording else RecordButtonMode.Idle,
                label = stringResource(if (recording) R.string.record_stop else R.string.record_start),
                onClick = if (recording) onOpenRecording else start,
            )
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.record_tap), style = DappleText.Tagline)
        }
    }
}

@Composable
private fun greeting(name: String): String {
    val hour = LocalTime.now().hour
    val base = stringResource(
        when {
            hour < 12 -> R.string.greeting_morning
            hour < 18 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        },
    )
    return if (name.isBlank()) stringResource(R.string.greeting_plain, base) else stringResource(R.string.greeting_with_name, base, name)
}
