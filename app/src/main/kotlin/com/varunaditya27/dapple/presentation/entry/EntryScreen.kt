package com.varunaditya27.dapple.presentation.entry

import com.varunaditya27.dapple.core.design.components.appear
import com.varunaditya27.dapple.core.design.DappleButton
import com.varunaditya27.dapple.core.design.sheen
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.varunaditya27.dapple.core.design.hourColors
import com.varunaditya27.dapple.presentation.common.dateHeader
import com.varunaditya27.dapple.presentation.common.timeLabel
import java.time.LocalTime
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.varunaditya27.dapple.core.design.Palette
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import com.varunaditya27.dapple.core.design.components.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.core.design.DappleText
import com.varunaditya27.dapple.domain.model.EntryDetail
import com.varunaditya27.dapple.domain.model.EntryStatus
import com.varunaditya27.dapple.domain.model.IntegrityStatus
import com.varunaditya27.dapple.domain.model.TranscriptionState
import com.varunaditya27.dapple.presentation.common.EmptyState
import com.varunaditya27.dapple.presentation.common.Illustration
import com.varunaditya27.dapple.presentation.common.StateLabel
import com.varunaditya27.dapple.presentation.common.capturedAt
import com.varunaditya27.dapple.presentation.common.dateTimeLabel
import com.varunaditya27.dapple.presentation.common.displayTitle
import com.varunaditya27.dapple.presentation.common.epochLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(id: String, autoplay: Boolean, onBack: () -> Unit, onTrashed: (String) -> Unit) {
    val vm: EntryViewModel = viewModel(key = id, factory = EntryViewModel.factory(id))
    val state by vm.state.collectAsStateWithLifecycle()

    var editing by rememberSaveable(id) { mutableStateOf(false) }
    var draft by rememberSaveable(id) { mutableStateOf("") }
    val ready = (state as? EntryState.Ready)?.detail
    val sky by animateColorAsState(
        hourColors(ready?.entry?.capturedAt()?.hour ?: LocalTime.now().hour).first.copy(alpha = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) 0.16f else 0.5f),
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "sky",
    )
    val page = MaterialTheme.colorScheme.background
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current).toFloat()
    Column(
        Modifier
            .fillMaxSize()
            // The sky also paints the strip behind the status bar, so there is no seam.
            .drawBehind {
                val top = Offset(0f, -statusBar)
                val area = Size(size.width, size.height + statusBar)
                drawRect(page, top, area)
                drawRect(Brush.verticalGradient(0f to sky, 0.45f to Color.Transparent, startY = -statusBar, endY = size.height), top, area)
            },
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) }
            Spacer(Modifier.weight(1f))
            if (ready?.current != null && !editing) {
                IconButton(onClick = {
                    draft = ready.current?.text.orEmpty()
                    editing = true
                }) { Icon(Icons.Outlined.Edit, stringResource(R.string.entry_edit)) }
            }
            IconButton(
                onClick = {
                    vm.trash()
                    onTrashed(id)
                    onBack()
                },
                enabled = state is EntryState.Ready,
            ) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.move_to_trash)) }
        }
        val d = when (val s = state) {
            EntryState.Loading -> {
                EntrySkeleton()
                return@Column
            }
            EntryState.Missing -> {
                EmptyState(stringResource(R.string.entry_not_found), "")
                return@Column
            }
            is EntryState.Ready -> s.detail
        }

        var viewingRevision by rememberSaveable(id) { mutableStateOf<Int?>(null) }
        var showHistory by rememberSaveable(id) { mutableStateOf(false) }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Box(Modifier.appear(0)) { TitleField(d, vm::setTitle) }
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.entry_when, dateHeader(d.entry.capturedAt().toLocalDate()), d.entry.timeLabel()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.appear(1),
            )
            if (d.entry.status == EntryStatus.INTERRUPTED) {
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.state_interrupted), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.appear(1))
            }
            Spacer(Modifier.height(16.dp))
            val audio = d.audio
            if (audio != null && audio.integrity == IntegrityStatus.OK && vm.audioFile(audio.relativePath).exists()) {
                AudioPlayer(vm.audioFile(audio.relativePath), audio.durationMs, autoplay, orbKey = "orb-${d.entry.id}", hour = d.entry.capturedAt().hour)
            } else {
                Text(stringResource(R.string.entry_audio_missing), color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(20.dp))

            val shown = d.revisions.firstOrNull { it.revisionNumber == viewingRevision } ?: d.current
            when {
                editing -> {
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { focus.requestFocus() }
                    Page(editing = true) {
                        BasicTextField(
                            draft,
                            onValueChange = { draft = it },
                            textStyle = DappleText.Transcript.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DappleButton(onClick = {
                            vm.saveTranscript(draft)
                            editing = false
                            viewingRevision = null
                        }, enabled = draft != d.current?.text) { Text(stringResource(R.string.entry_save)) }
                        TextButton(onClick = { editing = false }) { Text(stringResource(R.string.entry_discard_edit)) }
                    }
                }
                shown != null -> {
                    Page {
                        SelectionContainer {
                            Text(
                                shown.text.ifBlank { stringResource(R.string.state_no_speech) },
                                style = DappleText.Transcript,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (shown.isOriginal && d.revisions.size > 1) {
                        Text(stringResource(R.string.entry_showing_original), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (!shown.isOriginal) {
                        Text(stringResource(R.string.entry_showing_edited, epochLabel(shown.createdAt)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (d.revisions.size > 1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = {
                                viewingRevision = if (shown.isOriginal) null else d.original?.revisionNumber
                            }) { Text(stringResource(if (shown.isOriginal) R.string.entry_view_current else R.string.entry_view_original)) }
                            TextButton(onClick = { showHistory = true }) { Text(stringResource(R.string.entry_history)) }
                        }
                    }
                }
                else -> Box(Modifier.appear(3)) { TranscriptionStatus(d.transcriptionState, onRetry = vm::retry) }
            }
            Spacer(Modifier.height(32.dp))
        }

        if (showHistory) {
            ModalBottomSheet(onDismissRequest = { showHistory = false }) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    d.revisions.sortedByDescending { it.revisionNumber }.forEach { revision ->
                        TextButton(onClick = {
                            viewingRevision = revision.revisionNumber
                            showHistory = false
                        }, Modifier.fillMaxWidth()) {
                            Text(
                                if (revision.isOriginal) {
                                    stringResource(R.string.entry_revision_original, epochLabel(revision.createdAt))
                                } else {
                                    stringResource(R.string.entry_revision_edit, revision.revisionNumber - 1, epochLabel(revision.createdAt))
                                },
                                Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun TitleField(detail: EntryDetail, onSave: (String) -> Unit) {
    val shown = detail.entry.displayTitle()
    var text by rememberSaveable(detail.entry.id) { mutableStateOf(shown) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(shown) { if (!focused) text = shown }
    val commit = { if (text.trim() != shown) onSave(text) }
    BasicTextField(
        text,
        onValueChange = { text = it },
        textStyle = MaterialTheme.typography.headlineLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { commit() }),
        modifier = Modifier.fillMaxWidth().onFocusChanged {
            if (focused && !it.isFocused) commit()
            focused = it.isFocused
        },
    )
}

@Composable
private fun TranscriptionStatus(state: TranscriptionState, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        when (state) {
            TranscriptionState.PENDING, TranscriptionState.PROCESSING, TranscriptionState.RETRY_PENDING -> {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Illustration(R.drawable.illus_cat)
                    Text(stringResource(R.string.transcribing_title), style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic))
                    Text(stringResource(R.string.transcribing_body), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    StateLabel(state, hasText = false)
                }
            }
            TranscriptionState.FAILED -> {
                StateLabel(state, hasText = false)
                Text(stringResource(R.string.failed_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
            TranscriptionState.COMPLETED -> Text(stringResource(R.string.state_no_speech), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The words sit on a paper page, like a journal. */
@Composable
private fun Page(editing: Boolean = false, content: @Composable () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().appear(4),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (editing) 2.dp else 1.dp, if (editing) Palette.Flame else MaterialTheme.colorScheme.outlineVariant),
    ) { Box(Modifier.sheen().padding(horizontal = 20.dp, vertical = 18.dp)) { content() } }
}

/** Shapes of the page, shimmering softly, so there is something alive while the memory loads. */
@Composable
private fun EntrySkeleton() {
    val still = com.varunaditya27.dapple.core.design.components.rememberReducedMotion()
    val sweep by androidx.compose.animation.core.rememberInfiniteTransition(label = "skeleton").animateFloat(
        0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1200, easing = androidx.compose.animation.core.LinearEasing)), label = "sweep",
    )
    val base = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val glint = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
    val x = if (still) 0.5f else sweep
    val brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
        0f to base, (x - 0.15f).coerceIn(0f, 1f) to base, x.coerceIn(0f, 1f) to glint, (x + 0.15f).coerceIn(0f, 1f) to base, 1f to base,
    )
    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.fillMaxWidth(0.6f).height(34.dp).background(brush, RoundedCornerShape(12.dp)))
        Box(Modifier.fillMaxWidth(0.35f).height(16.dp).background(brush, RoundedCornerShape(8.dp)))
        Box(Modifier.fillMaxWidth().height(64.dp).background(brush, RoundedCornerShape(32.dp)))
        Box(Modifier.fillMaxWidth().height(120.dp).background(brush, RoundedCornerShape(24.dp)))
    }
}
