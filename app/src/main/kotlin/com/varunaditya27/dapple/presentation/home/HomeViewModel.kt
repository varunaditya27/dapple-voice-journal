package com.varunaditya27.dapple.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.varunaditya27.dapple.domain.model.EntrySummary
import com.varunaditya27.dapple.domain.repository.EntryRepository
import com.varunaditya27.dapple.presentation.common.container
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val repository: EntryRepository) : ViewModel() {
    /** Enough to cover a day of recordings; the Home list shows the first few. */
    val recent: StateFlow<List<EntrySummary>> = repository.observeRecent(RECENT_COUNT)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun trash(id: String) = viewModelScope.launch { repository.moveToTrash(id) }
    fun restore(id: String) = viewModelScope.launch { repository.restore(id) }

    companion object {
        private const val RECENT_COUNT = 30
        val Factory = viewModelFactory { initializer { HomeViewModel(container.entries) } }
    }
}
