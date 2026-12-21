package com.varunaditya27.dapple.presentation.memories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.varunaditya27.dapple.domain.model.EntrySummary
import com.varunaditya27.dapple.domain.repository.EntryRepository
import com.varunaditya27.dapple.presentation.common.container
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class DayGroup(val date: LocalDate, val entries: List<EntrySummary>)

/** Null until the first load, so an empty archive and a loading one look different. */
class MemoriesViewModel(private val repository: EntryRepository) : ViewModel() {
    val groups: StateFlow<List<DayGroup>?> = repository.observeTimeline()
        .map { list -> list.groupBy { it.entry.localDate }.map { (date, entries) -> DayGroup(date, entries) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val month = MutableStateFlow(YearMonth.now())

    @OptIn(ExperimentalCoroutinesApi::class)
    val datesWithEntries: StateFlow<Set<LocalDate>> = month
        .flatMapLatest { repository.observeDatesWithEntries(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun shiftMonth(delta: Long) {
        month.value = month.value.plusMonths(delta)
    }

    fun trash(id: String) = viewModelScope.launch { repository.moveToTrash(id) }
    fun restore(id: String) = viewModelScope.launch { repository.restore(id) }

    companion object {
        val Factory = viewModelFactory { initializer { MemoriesViewModel(container.entries) } }
    }
}
