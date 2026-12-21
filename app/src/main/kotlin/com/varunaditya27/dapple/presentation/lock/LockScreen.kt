package com.varunaditya27.dapple.presentation.lock

import com.varunaditya27.dapple.core.design.DappleButton
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.core.design.components.BrandLockup
import com.varunaditya27.dapple.security.Biometrics

/** Covers everything and asks for authentication. The memories are not composed behind it for the user to read. */
@Composable
fun LockScreen(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current as? FragmentActivity
    val promptTitle = stringResource(R.string.lock_prompt_title)
    val cancelLabel = stringResource(R.string.cancel)
    val ask = {
        if (activity != null && Biometrics.isAvailable(context)) {
            Biometrics.prompt(activity, promptTitle, cancelLabel, onSuccess = onUnlocked)
        } else {
            // The phone no longer has any screen lock, so there is nothing left to check against.
            onUnlocked()
        }
    }
    LaunchedEffect(Unit) { ask() }
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).clickable(enabled = false) {}.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val lockedLabel = stringResource(R.string.lock_screen_title)
        BrandLockup(Modifier.semantics(mergeDescendants = true) { contentDescription = lockedLabel })
        Spacer(Modifier.height(40.dp))
        DappleButton(onClick = { ask() }) { Text(stringResource(R.string.lock_unlock)) }
    }
}
