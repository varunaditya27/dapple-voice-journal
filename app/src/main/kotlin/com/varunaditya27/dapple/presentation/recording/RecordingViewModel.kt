package com.varunaditya27.dapple.presentation.recording

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.varunaditya27.dapple.DappleApplication
import com.varunaditya27.dapple.recording.RecordingManager
import com.varunaditya27.dapple.recording.RecordingState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class RecordingViewModel(private val manager: RecordingManager) : ViewModel() {
    val state: StateFlow<RecordingState> = manager.state

    private val _levels = MutableStateFlow(List(HISTORY) { 0f })
    val levels: StateFlow<List<Float>> = _levels.asStateFlow()

    init {
        viewModelScope.launch {
            manager.state.collect { s ->
                if (s is RecordingState.Recording) _levels.value = _levels.value.drop(1) + s.level
                if (s is RecordingState.Idle || s is RecordingState.Preparing) _levels.value = List(HISTORY) { 0f }
            }
        }
    }

    fun stop() = viewModelScope.launch { manager.stop() }
    fun pause() = viewModelScope.launch { manager.pause() }
    fun resume() = viewModelScope.launch { manager.resume() }
    fun discard() = viewModelScope.launch { manager.discard() }
    fun acknowledge() = manager.acknowledge()

    companion object {
        private const val HISTORY = 48

        val Factory = viewModelFactory {
            initializer { RecordingViewModel((this[APPLICATION_KEY] as DappleApplication).container.recording) }
        }
    }
}
