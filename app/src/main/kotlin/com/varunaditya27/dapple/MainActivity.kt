package com.varunaditya27.dapple

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.varunaditya27.dapple.core.design.DappleTheme
import com.varunaditya27.dapple.data.AppSettings
import com.varunaditya27.dapple.presentation.navigation.DappleApp

class MainActivity : ComponentActivity() {
    private val pendingAction = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as DappleApplication).container
        if (savedInstanceState == null) pendingAction.value = intent.action
        setContent {
            val settings by container.settings.settings.collectAsState(initial = AppSettings())
            DappleTheme(settings.theme) {
                DappleApp(pendingAction = pendingAction.value, onActionHandled = { pendingAction.value = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingAction.value = intent.action
    }

    companion object {
        const val ACTION_OPEN_RECORDING = "com.varunaditya27.dapple.OPEN_RECORDING"
        const val ACTION_CONFIRM_DISCARD = "com.varunaditya27.dapple.CONFIRM_DISCARD"
    }
}
