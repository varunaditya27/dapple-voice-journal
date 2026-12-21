package com.varunaditya27.dapple.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.varunaditya27.dapple.DappleApplication
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.core.design.DappleText
import com.varunaditya27.dapple.core.design.components.RecordButton
import com.varunaditya27.dapple.core.design.components.RecordButtonMode
import com.varunaditya27.dapple.data.AppSettings
import com.varunaditya27.dapple.presentation.common.EntryRow
import com.varunaditya27.dapple.recording.RecordingService
import com.varunaditya27.dapple.recording.RecordingState
import com.varunaditya27.dapple.recording.isActive
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HomeScreen(
    onOpenRecording: () -> Unit,
    onOpenEntry: (id: String, play: Boolean) -> Unit,
    onViewAll: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val container = (context.applicationContext as DappleApplication).container
    val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
    val settings by container.settings.settings.collectAsState(initial = AppSettings())
    val recordingState by container.recording.state.collectAsState()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    val start = rememberRecordStarter {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        RecordingService.start(context)
        onOpenRecording()
    }
    val recording = recordingState.isActive || recordingState is RecordingState.Saved

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(greeting(settings.displayName), style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onOpenSettings) { Icon(Icons.Outlined.Settings, stringResource(R.string.settings)) }
        }
        Spacer(Modifier.height(24.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            RecordButton(
                mode = if (recording) RecordButtonMode.Recording else RecordButtonMode.Idle,
                label = stringResource(if (recording) R.string.record_stop else R.string.record_start),
                onClick = if (recording) onOpenRecording else start,
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.record_tap), style = DappleText.Tagline)
        }
        if (recent.isNotEmpty()) {
            Spacer(Modifier.height(32.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.recent_memories), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onViewAll) { Text(stringResource(R.string.view_all)) }
            }
            Spacer(Modifier.height(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                recent.forEach { summary ->
                    EntryRow(
                        summary,
                        onOpen = { onOpenEntry(summary.entry.id, false) },
                        onPlay = { onOpenEntry(summary.entry.id, true) },
                        onTrash = { vm.trash(summary.entry.id) },
                    )
                }
            }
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
