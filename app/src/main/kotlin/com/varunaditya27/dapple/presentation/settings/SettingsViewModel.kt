package com.varunaditya27.dapple.presentation.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.varunaditya27.dapple.AppContainer
import com.varunaditya27.dapple.data.AppSettings
import com.varunaditya27.dapple.data.export.ImportResult
import com.varunaditya27.dapple.data.export.IntegrityReport
import com.varunaditya27.dapple.domain.model.ThemeMode
import com.varunaditya27.dapple.domain.repository.StorageUsage
import com.varunaditya27.dapple.presentation.common.container
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Notice {
    data class ExportDone(val count: Int) : Notice
    data class ExportFailed(val reason: String) : Notice
    data class ImportDone(val imported: Int, val skipped: Int) : Notice
    data class ImportInvalid(val reason: String) : Notice
    data class ImportNeedsPassword(val uri: Uri, val wrong: Boolean) : Notice
    data class Integrity(val report: IntegrityReport) : Notice
    data object LockUnavailable : Notice
}

class SettingsViewModel(private val app: AppContainer) : ViewModel() {
    val settings: StateFlow<AppSettings> = app.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())
    val storage: StateFlow<StorageUsage?> = app.entries.observeStorage()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val failedJobs: StateFlow<Int> = app.transcription.observeFailedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val busy = MutableStateFlow(false)
    val notice = MutableStateFlow<Notice?>(null)
    val models = MutableStateFlow(modelStatus())

    private var exportPassword: CharArray? = null

    fun refreshModels() {
        models.value = modelStatus()
    }

    private fun modelStatus() = AppSettings.MODELS.associateWith { app.whisper.modelFile(it) != null }

    fun suggestedExportName() = app.exporter.suggestedName()
    fun holdExportPassword(password: String) {
        exportPassword = password.takeIf { it.isNotEmpty() }?.toCharArray()
    }

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { app.settings.setTheme(mode) }
    fun setName(name: String) = viewModelScope.launch { app.settings.setDisplayName(name) }
    fun setModel(model: String) = viewModelScope.launch { app.settings.setWhisperModel(model) }
    fun setLockTimeout(seconds: Int) = viewModelScope.launch { app.settings.setLockTimeout(seconds) }
    fun setLock(enabled: Boolean) = viewModelScope.launch {
        app.settings.setBiometricLock(enabled)
        if (!enabled) app.appLock.disable()
    }

    fun retryAllFailed() = viewModelScope.launch { app.transcription.retryAllFailed() }

    fun export(destination: Uri) {
        val password = exportPassword
        exportPassword = null
        runBusy {
            notice.value = try {
                Notice.ExportDone(app.exporter.export(destination, password))
            } catch (e: Exception) {
                Notice.ExportFailed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    fun import(source: Uri, password: String? = null) = runBusy {
        notice.value = when (val result = app.importer.import(source, password?.takeIf { it.isNotEmpty() }?.toCharArray())) {
            is ImportResult.Done -> Notice.ImportDone(result.imported, result.skippedExisting)
            ImportResult.NeedsPassword -> Notice.ImportNeedsPassword(source, wrong = false)
            ImportResult.WrongPassword -> Notice.ImportNeedsPassword(source, wrong = true)
            is ImportResult.Invalid -> Notice.ImportInvalid(result.reason)
        }
    }

    fun checkArchive() = runBusy { notice.value = Notice.Integrity(app.integrity.run()) }

    fun dismissNotice() {
        notice.value = null
    }

    fun showNotice(value: Notice) {
        notice.value = value
    }

    private fun runBusy(block: suspend () -> Unit) = viewModelScope.launch {
        busy.value = true
        try {
            block()
        } finally {
            busy.value = false
        }
    }

    companion object {
        val Factory = viewModelFactory { initializer { SettingsViewModel(container) } }
    }
}
