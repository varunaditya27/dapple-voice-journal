package com.varunaditya27.dapple.presentation.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.varunaditya27.dapple.data.audio.AudioStorage
import com.varunaditya27.dapple.domain.model.EntryDetail
import com.varunaditya27.dapple.domain.repository.EntryRepository
import com.varunaditya27.dapple.domain.repository.TranscriptionQueue
import com.varunaditya27.dapple.presentation.common.container
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class EntryViewModel(
    private val id: String,
    private val repository: EntryRepository,
    private val queue: TranscriptionQueue,
    private val storage: AudioStorage,
) : ViewModel() {
    val detail: StateFlow<EntryDetail?> = repository.observeDetail(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun audioFile(relativePath: String): File = storage.resolve(relativePath)

    fun setTitle(title: String) = viewModelScope.launch { repository.setTitle(id, title) }
    fun saveTranscript(text: String) = viewModelScope.launch { repository.addRevision(id, text) }
    fun retry() = viewModelScope.launch { queue.retry(id) }
    fun trash() = viewModelScope.launch { repository.moveToTrash(id) }

    companion object {
        fun factory(id: String) = viewModelFactory {
            initializer { EntryViewModel(id, container.entries, container.transcription, container.storage) }
        }
    }
}
