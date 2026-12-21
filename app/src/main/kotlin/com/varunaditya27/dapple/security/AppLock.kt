package com.varunaditya27.dapple.security

import com.varunaditya27.dapple.data.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Decides when the screen is covered. This protects who can open the app; it does not encrypt the
 * files on disk. A cold start always locks; coming back from the background locks once the
 * chosen timeout has passed.
 */
class AppLock(private val elapsedMs: () -> Long) {
    private val _locked = MutableStateFlow(true)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    private var stoppedAt: Long? = null

    fun onStart(settings: AppSettings) {
        val away = stoppedAt?.let { elapsedMs() - it }
        _locked.value = when {
            !settings.biometricLock -> false
            away == null -> true
            away >= settings.lockTimeoutSeconds * 1000L -> true
            else -> _locked.value
        }
    }

    fun onStop() {
        stoppedAt = elapsedMs()
    }

    fun unlock() {
        _locked.value = false
    }

    /** The lock was switched off while the app is open. */
    fun disable() {
        _locked.value = false
    }
}
