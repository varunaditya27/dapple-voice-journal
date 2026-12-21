package com.varunaditya27.dapple.presentation.common

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.SnackbarHostState
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.varunaditya27.dapple.AppContainer
import com.varunaditya27.dapple.DappleApplication

val CreationExtras.container: AppContainer
    get() = (this[APPLICATION_KEY] as DappleApplication).container

val LocalSnackbar = staticCompositionLocalOf<SnackbarHostState> { error("No SnackbarHostState provided") }
