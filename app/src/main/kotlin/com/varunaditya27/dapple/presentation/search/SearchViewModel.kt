package com.varunaditya27.dapple.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.varunaditya27.dapple.domain.repository.SearchRepository
import com.varunaditya27.dapple.domain.repository.SearchResult
import com.varunaditya27.dapple.presentation.common.container
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

/** [results] is null while nothing has been asked yet. */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(private val repository: SearchRepository) : ViewModel() {
    val query = MutableStateFlow("")
    val from = MutableStateFlow<LocalDate?>(null)
    val to = MutableStateFlow<LocalDate?>(null)

    val results: StateFlow<List<SearchResult>?> = combine(query, from, to) { q, f, t -> Triple(q, f, t) }
        .debounce(250)
        .mapLatest { (q, f, t) ->
            if (q.isBlank() && f == null && t == null) null else repository.search(q, f, t)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setRange(start: LocalDate?, end: LocalDate?) {
        from.value = start
        to.value = end ?: start
    }

    companion object {
        val Factory = viewModelFactory { initializer { SearchViewModel(container.search) } }
    }
}
