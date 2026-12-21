package com.varunaditya27.dapple.presentation.entry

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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.varunaditya27.dapple.presentation.common.dateTimeLabel
import com.varunaditya27.dapple.presentation.common.displayTitle
import com.varunaditya27.dapple.presentation.common.epochLabel
import com.varunaditya27.dapple.core.time.formatDuration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(id: String, autoplay: Boolean, onBack: () -> Unit, onTrashed: (String) -> Unit) {
    val vm: EntryViewModel = viewModel(key = id, factory = EntryViewModel.factory(id))
    val detail by vm.detail.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) }
            IconButton(
                onClick = {
                    vm.trash()
                    onTrashed(id)
                    onBack()
                },
                enabled = detail != null,
            ) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.move_to_trash)) }
        }
        val d = detail
        if (d == null) {
            EmptyState(stringResource(R.string.entry_not_found), "")
            return@Column
        }

        var editing by rememberSaveable(id) { mutableStateOf(false) }
        var viewingRevision by rememberSaveable(id) { mutableStateOf<Int?>(null) }
        var showHistory by rememberSaveable(id) { mutableStateOf(false) }
        var draft by rememberSaveable(id) { mutableStateOf("") }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            TitleField(d, vm::setTitle)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.entry_recorded, d.entry.dateTimeLabel()) + "  ·  " + formatDuration(d.audio?.durationMs ?: 0L),
                style = DappleText.Meta,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (d.entry.status == EntryStatus.INTERRUPTED) {
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.state_interrupted), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(16.dp))
            val audio = d.audio
            if (audio != null && audio.integrity == IntegrityStatus.OK && vm.audioFile(audio.relativePath).exists()) {
                AudioPlayer(vm.audioFile(audio.relativePath), audio.durationMs, autoplay)
            } else {
                Text(stringResource(R.string.entry_audio_missing), color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.entry_transcript), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))

            val shown = d.revisions.firstOrNull { it.revisionNumber == viewingRevision } ?: d.current
            when {
                editing -> {
                    BasicTextField(
                        draft,
                        onValueChange = { draft = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            vm.saveTranscript(draft)
                            editing = false
                            viewingRevision = null
                        }, enabled = draft != d.current?.text) { Text(stringResource(R.string.entry_save)) }
                        TextButton(onClick = { editing = false }) { Text(stringResource(R.string.entry_discard_edit)) }
                    }
                }
                shown != null -> {
                    SelectionContainer {
                        Text(
                            shown.text.ifBlank { stringResource(R.string.state_no_speech) },
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (shown.isOriginal && d.revisions.size > 1) {
                        Text(stringResource(R.string.entry_showing_original), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (!shown.isOriginal) {
                        Text(stringResource(R.string.entry_showing_edited, epochLabel(shown.createdAt)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = {
                            draft = d.current?.text.orEmpty()
                            editing = true
                        }) { Text(stringResource(R.string.entry_edit)) }
                        if (d.revisions.size > 1) {
                            TextButton(onClick = {
                                viewingRevision = if (shown.isOriginal) null else d.original?.revisionNumber
                            }) { Text(stringResource(if (shown.isOriginal) R.string.entry_view_current else R.string.entry_view_original)) }
                            TextButton(onClick = { showHistory = true }) { Text(stringResource(R.string.entry_history)) }
                        }
                    }
                }
                else -> TranscriptionStatus(d.transcriptionState, d.transcriptionError, onRetry = vm::retry)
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
        textStyle = MaterialTheme.typography.headlineMedium.copy(color = MaterialTheme.colorScheme.onSurface),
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
private fun TranscriptionStatus(state: TranscriptionState, error: String?, onRetry: () -> Unit) {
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
                if (!error.isNullOrBlank()) {
                    Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
            }
            TranscriptionState.COMPLETED -> Text(stringResource(R.string.state_no_speech), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
