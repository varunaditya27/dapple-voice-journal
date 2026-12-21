package com.varunaditya27.dapple

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.varunaditya27.dapple.core.design.DappleTheme
import com.varunaditya27.dapple.data.AppSettings
import com.varunaditya27.dapple.presentation.navigation.DappleApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as DappleApplication).container
        setContent {
            val settings by container.settings.settings.collectAsState(initial = AppSettings())
            DappleTheme(settings.theme) { DappleApp() }
        }
    }
}
