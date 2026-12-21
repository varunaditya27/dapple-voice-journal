package com.varunaditya27.dapple.presentation.recording

import com.varunaditya27.dapple.core.design.DappleButton
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.graphicsLayer
import com.varunaditya27.dapple.core.design.components.rememberReducedMotion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.varunaditya27.dapple.core.design.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.core.design.DappleText
import com.varunaditya27.dapple.core.design.Palette
import com.varunaditya27.dapple.core.design.components.RaisedIconButton
import com.varunaditya27.dapple.core.design.components.RecordButton
import com.varunaditya27.dapple.core.design.components.RecordButtonMode
import com.varunaditya27.dapple.core.design.components.Waveform
import com.varunaditya27.dapple.core.time.formatDuration
import com.varunaditya27.dapple.presentation.common.Illustration
import com.varunaditya27.dapple.recording.FailureReason
import com.varunaditya27.dapple.recording.RecordingState

@Composable
fun RecordingScreen(confirmDiscardOnOpen: Boolean, onClose: () -> Unit) {
    val vm: RecordingViewModel = viewModel(factory = RecordingViewModel.Factory)
    val state by vm.state.collectAsStateWithLifecycle()
    val levels by vm.levels.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    var askDiscard by rememberSaveable { mutableStateOf(confirmDiscardOnOpen) }

    // The service starts the recorder a moment after the tap, so Idle only means "done" once we have seen it active.
    var sawActivity by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        if (state !is RecordingState.Idle) sawActivity = true else if (sawActivity) onClose()
    }

    Box(Modifier.fillMaxSize()) {
        Bloom(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            when (val s = state) {
                is RecordingState.Saved -> SavedPanel(s.interrupted) { vm.acknowledge() }
                is RecordingState.Failed -> FailedPanel(s.reason) { vm.acknowledge() }
                else -> {
                    val elapsed = when (s) {
                        is RecordingState.Recording -> s.elapsedMs
                        is RecordingState.Paused -> s.elapsedMs
                        else -> 0L
                    }
                    val paused = s is RecordingState.Paused
                    val busy = s is RecordingState.Idle || s is RecordingState.Preparing || s is RecordingState.Finalising
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiveDot(live = s is RecordingState.Recording)
                        Text(
                            stringResource(
                                when {
                                    s is RecordingState.Idle || s is RecordingState.Preparing -> R.string.record_status_preparing
                                    s is RecordingState.Finalising -> R.string.record_status_saving
                                    paused -> R.string.record_status_paused
                                    else -> R.string.record_status_recording
                                },
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    val elapsedLabel = stringResource(R.string.record_elapsed)
                    Text(
                        formatDuration(elapsed),
                        style = DappleText.Timer,
                        modifier = Modifier.semantics {
                            contentDescription = elapsedLabel
                            stateDescription = formatDuration(elapsed)
                        },
                    )
                    Spacer(Modifier.height(24.dp))
                    Waveform(levels, Palette.Coral)
                    Spacer(Modifier.height(40.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Captioned(stringResource(if (paused) R.string.record_resume else R.string.record_pause)) {
                            RaisedIconButton(
                                if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                stringResource(if (paused) R.string.record_resume else R.string.record_pause),
                                onClick = { if (paused) vm.resume() else vm.pause() },
                                enabled = !busy,
                            )
                        }
                        RecordButton(
                            mode = if (busy) RecordButtonMode.Busy else RecordButtonMode.Recording,
                            label = stringResource(if (paused) R.string.record_status_paused else R.string.record_status_recording),
                            onClick = null,
                            size = 132.dp,
                        )
                        Captioned(stringResource(R.string.notif_stop)) {
                            RaisedIconButton(
                                Icons.Rounded.Stop,
                                stringResource(R.string.record_stop),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                                    vm.stop()
                                },
                                enabled = !busy,
                            )
                        }
                    }
                }
            }
        }
    if (state is RecordingState.Recording || state is RecordingState.Paused) {
        RaisedIconButton(
            Icons.Outlined.DeleteOutline,
            stringResource(R.string.record_discard),
            onClick = { askDiscard = true },
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
            size = 48.dp,
        )
    }
    }

    if (askDiscard && state.let { it is RecordingState.Recording || it is RecordingState.Paused }) {
        AlertDialog(
            onDismissRequest = { askDiscard = false },
            title = { Text(stringResource(R.string.discard_title)) },
            text = { Text(stringResource(R.string.discard_body)) },
            confirmButton = {
                TextButton(onClick = {
                    askDiscard = false
                    vm.discard()
                }) { Text(stringResource(R.string.discard_confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { askDiscard = false }) { Text(stringResource(R.string.discard_keep)) } },
        )
    }
}

@Composable
private fun SavedPanel(interrupted: Boolean, onDone: () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val pop by animateFloatAsState(if (shown) 1f else 0.85f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "pop")
    val fade by animateFloatAsState(if (shown) 1f else 0f, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "fade")
    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
        LightBurst(Modifier.matchParentSize())
        Illustration(R.drawable.illus_cat, Modifier.padding(horizontal = 32.dp).graphicsLayer { scaleX = pop; scaleY = pop; alpha = fade })
    }
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(if (interrupted) R.string.record_saved_interrupted else R.string.record_saved),
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 40.dp),
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.record_saved_hint),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 56.dp),
    )
    Spacer(Modifier.height(32.dp))
    DappleButton(onClick = onDone) { Text(stringResource(R.string.record_done)) }
}

@Composable
private fun FailedPanel(reason: FailureReason, onClose: () -> Unit) {
    Text(
        stringResource(
            when (reason) {
                FailureReason.PERMISSION -> R.string.fail_permission
                FailureReason.STORAGE_LOW -> R.string.fail_storage
                FailureReason.RECORDER_ERROR -> R.string.fail_recorder
                FailureReason.NOTHING_RECORDED -> R.string.fail_empty
                FailureReason.SAVE_FAILED -> R.string.fail_save
            },
        ),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 48.dp),
    )
    Spacer(Modifier.height(24.dp))
    DappleButton(onClick = onClose) { Text(stringResource(R.string.fail_close)) }
}

@Composable
private fun Captioned(caption: String, button: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        button()
        Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A small dot that breathes while the microphone is open, so it is clear the phone is listening. */
@Composable
private fun LiveDot(live: Boolean) {
    val still = rememberReducedMotion()
    val alpha by rememberInfiniteTransition(label = "live").animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "live-alpha",
    )
    Box(Modifier.size(10.dp).graphicsLayer { this.alpha = if (live && !still) alpha else 1f }.background(if (live) Palette.Flame else Palette.CocoaSoft, CircleShape))
}

/** Saving sends a ring of light outward, once. */
@Composable
private fun LightBurst(modifier: Modifier = Modifier) {
    val still = com.varunaditya27.dapple.core.design.components.rememberReducedMotion()
    val spread = remember { androidx.compose.animation.core.Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { if (!still) spread.animateTo(1f, tween(1100, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
    androidx.compose.foundation.Canvas(modifier) {
        val p = spread.value
        val count = 18
        for (i in 0 until count) {
            val angle = Math.toRadians(i * 360.0 / count + (i % 2) * 9.0)
            val reach = 150.dp.toPx() * (if (i % 2 == 0) 1f else 0.72f) * p
            val at = center + androidx.compose.ui.geometry.Offset((kotlin.math.cos(angle) * reach).toFloat(), (kotlin.math.sin(angle) * reach).toFloat())
            val colour = if (i % 3 == 0) Palette.Poppy else if (i % 3 == 1) Palette.Apricot else Palette.Butter
            drawCircle(colour.copy(alpha = (1f - p * p)), (3f + 4f * (1f - p)) * density, at)
        }
    }
}

/** Starting to record sends a wash of orange out from where the disc was, then lets it clear. */
@Composable
private fun Bloom(modifier: Modifier = Modifier) {
    val still = com.varunaditya27.dapple.core.design.components.rememberReducedMotion()
    val spread = remember { androidx.compose.animation.core.Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { if (!still) spread.animateTo(1f, tween(1000, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
    androidx.compose.foundation.Canvas(modifier) {
        val p = spread.value
        val origin = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height * 0.66f)
        val radius = kotlin.math.hypot(size.width, size.height) * p
        val alpha = 0.85f * (1f - p)
        drawCircle(
            androidx.compose.ui.graphics.Brush.radialGradient(listOf(Palette.Flame.copy(alpha = alpha), Palette.Peach.copy(alpha = alpha * 0.6f), androidx.compose.ui.graphics.Color.Transparent), origin, radius.coerceAtLeast(1f)),
            radius,
            origin,
        )
    }
}
