package com.varunaditya27.dapple.presentation.trash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import com.varunaditya27.dapple.core.design.components.BrushStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import com.varunaditya27.dapple.core.design.components.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.varunaditya27.dapple.core.design.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.domain.model.EntrySummary
import com.varunaditya27.dapple.domain.repository.EntryRepository
import com.varunaditya27.dapple.presentation.common.EmptyState
import com.varunaditya27.dapple.presentation.common.EntryRow
import com.varunaditya27.dapple.presentation.common.container
import com.varunaditya27.dapple.presentation.common.epochLabel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrashViewModel(private val repository: EntryRepository) : ViewModel() {
    val entries: StateFlow<List<EntrySummary>?> = repository.observeTrash()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun restore(id: String) = viewModelScope.launch { repository.restore(id) }
    fun deleteForever(id: String) = viewModelScope.launch { repository.deletePermanently(id) }
    fun emptyTrash() = viewModelScope.launch { repository.emptyTrash() }

    companion object {
        val Factory = viewModelFactory { initializer { TrashViewModel(container.entries) } }
    }
}

@Composable
fun TrashScreen(onBack: () -> Unit) {
    val vm: TrashViewModel = viewModel(factory = TrashViewModel.Factory)
    val entries by vm.entries.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<String?>(null) }
    var emptying by remember { mutableStateOf(false) }
    val list = entries.orEmpty()

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(top = 24.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.trash_title), style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(2.dp))
                BrushStroke(length = 56.dp)
            }
            TextButton(onClick = { emptying = true }, enabled = list.isNotEmpty()) { Text(stringResource(R.string.trash_empty_action)) }
        }
        if (entries != null && list.isEmpty()) {
            EmptyState(stringResource(R.string.trash_empty_title), stringResource(R.string.trash_empty_body), art = R.drawable.illus_book)
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(list, key = { it.entry.id }) { summary ->
                    Column {
                        EntryRow(summary, onOpen = {}, onPlay = {}, onTrash = null)
                        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                stringResource(R.string.trash_deleted_on, epochLabel(summary.entry.deletedAt ?: 0L)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { vm.restore(summary.entry.id) }) { Text(stringResource(R.string.trash_restore)) }
                            TextButton(onClick = { deleting = summary.entry.id }) {
                                Text(stringResource(R.string.trash_delete_forever), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    deleting?.let { id ->
        ConfirmDialog(
            stringResource(R.string.trash_delete_title), stringResource(R.string.trash_delete_body), stringResource(R.string.trash_delete_forever),
            onConfirm = { vm.deleteForever(id); deleting = null }, onDismiss = { deleting = null },
        )
    }
    if (emptying) {
        ConfirmDialog(
            stringResource(R.string.trash_empty_confirm_title), stringResource(R.string.trash_empty_confirm_body), stringResource(R.string.trash_empty_action),
            onConfirm = { vm.emptyTrash(); emptying = false }, onDismiss = { emptying = false },
        )
    }
}

@Composable
private fun ConfirmDialog(title: String, body: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
