package com.varunaditya27.dapple.presentation.memories

import androidx.compose.foundation.lazy.itemsIndexed
import com.varunaditya27.dapple.core.design.components.appear
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material3.Icon
import com.varunaditya27.dapple.core.design.components.IconButton
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.presentation.navigation.LocalBarInset
import com.varunaditya27.dapple.presentation.common.EmptyState
import com.varunaditya27.dapple.presentation.common.EntryRow
import com.varunaditya27.dapple.presentation.common.LocalSnackbar
import com.varunaditya27.dapple.presentation.common.ScreenTitle
import com.varunaditya27.dapple.presentation.common.SectionHeader
import com.varunaditya27.dapple.presentation.common.dateHeader
import kotlinx.coroutines.launch

@Composable
fun MemoriesScreen(onOpenEntry: (id: String, play: Boolean) -> Unit) {
    val vm: MemoriesViewModel = viewModel(factory = MemoriesViewModel.Factory)
    val groups by vm.groups.collectAsStateWithLifecycle()
    val month by vm.month.collectAsStateWithLifecycle()
    val datesWithEntries by vm.datesWithEntries.collectAsStateWithLifecycle()
    var calendar by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbar.current
    val trashedMessage = stringResource(R.string.moved_to_trash)
    val undoLabel = stringResource(R.string.undo)

    androidx.compose.foundation.layout.Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            ScreenTitle(stringResource(R.string.memories_title))
            IconButton(onClick = { calendar = !calendar }, Modifier.padding(end = 8.dp)) {
                Icon(
                    if (calendar) Icons.Outlined.FormatListBulleted else Icons.Outlined.CalendarMonth,
                    stringResource(if (calendar) R.string.calendar_hide else R.string.calendar_show),
                )
            }
        }
        val loaded = groups
        when {
            loaded == null -> Box(Modifier.fillMaxSize())
            loaded.isEmpty() -> EmptyState(stringResource(R.string.memories_empty_title), stringResource(R.string.memories_empty_body), art = R.drawable.illus_book)
            else -> {
                if (calendar) {
                    CalendarGrid(month, datesWithEntries, onShift = vm::shiftMonth, onPick = { date ->
                        val index = loaded.indexOfFirst { it.date == date }
                        if (index >= 0) {
                            calendar = false
                            // Each group is one header plus its rows; scroll once the list is visible again.
                            scope.launch { listState.scrollToItem(loaded.take(index).sumOf { it.entries.size + 1 }) }
                        }
                    })
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 4.dp + LocalBarInset.current),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        loaded.forEach { group ->
                            item(key = group.date.toString()) { SectionHeader(dateHeader(group.date)) }
                            itemsIndexed(group.entries, key = { _, it -> it.entry.id }) { index, summary ->
                                EntryRow(
                                    summary,
                                    modifier = Modifier.animateItem().appear(index),
                                    onOpen = { onOpenEntry(summary.entry.id, false) },
                                    onPlay = { onOpenEntry(summary.entry.id, true) },
                                    onTrash = {
                                        vm.trash(summary.entry.id)
                                        scope.launch {
                                            if (snackbar.showSnackbar(trashedMessage, undoLabel) == SnackbarResult.ActionPerformed) {
                                                vm.restore(summary.entry.id)
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
