package com.varunaditya27.dapple

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.varunaditya27.dapple.core.design.DappleTheme
import com.varunaditya27.dapple.data.AppSettings
import com.varunaditya27.dapple.presentation.navigation.DappleApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** A FragmentActivity because BiometricPrompt requires one. */
class MainActivity : FragmentActivity() {
    private val pendingAction = mutableStateOf<String?>(null)
    private val container get() = (application as DappleApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        if (savedInstanceState == null) pendingAction.value = intent.action
        setContent {
            val settings by container.settings.settings.collectAsState(initial = AppSettings())
            DappleTheme(settings.theme) {
                DappleApp(pendingAction = pendingAction.value, onActionHandled = { pendingAction.value = null })
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch { container.appLock.onStart(container.settings.settings.first()) }
    }

    override fun onStop() {
        container.appLock.onStop()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingAction.value = intent.action
    }

    companion object {
        const val ACTION_OPEN_RECORDING = "com.varunaditya27.dapple.OPEN_RECORDING"
        const val ACTION_CONFIRM_DISCARD = "com.varunaditya27.dapple.CONFIRM_DISCARD"
        const val ACTION_START_RECORDING = "com.varunaditya27.dapple.START_RECORDING"
    }
}
