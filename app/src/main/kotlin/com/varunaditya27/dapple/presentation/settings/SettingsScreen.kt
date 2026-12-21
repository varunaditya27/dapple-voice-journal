package com.varunaditya27.dapple.presentation.settings

import com.varunaditya27.dapple.core.design.DappleChip
import com.varunaditya27.dapple.core.design.DappleSwitch
import com.varunaditya27.dapple.core.design.sheen
import android.text.format.Formatter
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import com.varunaditya27.dapple.core.design.components.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.varunaditya27.dapple.core.design.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.varunaditya27.dapple.BuildConfig
import com.varunaditya27.dapple.core.design.components.BrushStroke
import com.varunaditya27.dapple.core.design.Palette
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.data.AppSettings
import com.varunaditya27.dapple.domain.model.ThemeMode
import com.varunaditya27.dapple.security.Biometrics

@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenTrash: () -> Unit) {
    val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
    val settings by vm.settings.collectAsStateWithLifecycle()
    val storage by vm.storage.collectAsStateWithLifecycle()
    val failedJobs by vm.failedJobs.collectAsStateWithLifecycle()
    val models by vm.models.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val notice by vm.notice.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = LocalActivity.current as? FragmentActivity
    val lockConfirm = stringResource(R.string.lock_confirm)
    val cancelLabel = stringResource(R.string.cancel)
    var askExportPassword by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        vm.refreshModels()
        onPauseOrDispose {}
    }

    val exportTarget = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri?.let(vm::export)
    }
    val importSource = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.import(it) }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back)) }
            Column {
                Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(2.dp))
                BrushStroke(length = 56.dp)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
            Section(R.string.section_appearance) {
                Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ThemeMode.SYSTEM to R.string.theme_system, ThemeMode.LIGHT to R.string.theme_light, ThemeMode.DARK to R.string.theme_dark)
                        .forEach { (mode, label) ->
                            DappleChip(selected = settings.theme == mode, onClick = { vm.setTheme(mode) }, label = { Text(stringResource(label)) })
                        }
                }
                NameField(settings.displayName, vm::setName)
            }

            Section(R.string.section_privacy) {
                SwitchRow(R.string.lock_title, R.string.lock_hint, settings.biometricLock) { enable ->
                    if (!enable) {
                        vm.setLock(false)
                    } else if (activity == null || !Biometrics.isAvailable(context)) {
                        vm.showNotice(Notice.LockUnavailable)
                    } else {
                        Biometrics.prompt(activity, lockConfirm, cancelLabel, onSuccess = { vm.setLock(true) })
                    }
                }
                if (settings.biometricLock) {
                    Text(stringResource(R.string.lock_timeout), Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 60, 300, 900).forEach { seconds ->
                            DappleChip(
                                selected = settings.lockTimeoutSeconds == seconds,
                                onClick = { vm.setLockTimeout(seconds) },
                                label = {
                                    Text(if (seconds == 0) stringResource(R.string.lock_timeout_now) else stringResource(R.string.lock_timeout_minutes, seconds / 60))
                                },
                            )
                        }
                    }
                }
            }

            Section(R.string.section_transcription) {
                AppSettings.MODELS.forEach { model ->
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.RadioButton) { vm.setModel(model) }.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = settings.whisperModel == model, onClick = null, modifier = Modifier.padding(8.dp))
                        Column(Modifier.padding(vertical = 8.dp)) {
                            Text(stringResource(modelName(model)), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(modelHint(model)) + " · " +
                                    stringResource(if (models[model] == true) R.string.model_ready else R.string.model_missing),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (models[settings.whisperModel] != true) {
                    Text(
                        stringResource(R.string.model_missing_hint, settings.whisperModel, context.packageName),
                        Modifier.padding(horizontal = 20.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (failedJobs > 0) {
                    Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(pluralStringResource(R.plurals.failed_jobs, failedJobs, failedJobs), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = vm::retryAllFailed) { Text(stringResource(R.string.retry_all)) }
                    }
                }
            }

            Section(R.string.section_storage) {
                storage?.let {
                    Text(
                        pluralStringResource(R.plurals.storage_summary, it.entryCount, it.entryCount, Formatter.formatShortFileSize(context, it.audioBytes)),
                        Modifier.padding(horizontal = 20.dp),
                    )
                }
            }

            Section(R.string.section_backup) {
                Text(stringResource(R.string.backup_hint), Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ActionRow(R.string.export_title, R.string.export_hint, enabled = !busy) { askExportPassword = true }
                ActionRow(R.string.import_title, R.string.import_hint, enabled = !busy) { importSource.launch(arrayOf("application/zip", "application/octet-stream")) }
                ActionRow(R.string.check_title, R.string.check_hint, enabled = !busy, onClick = vm::checkArchive)
                ActionRow(R.string.settings_trash, R.string.settings_trash_hint, onClick = onOpenTrash)
            }

            Section(R.string.section_about) {
                Text(stringResource(R.string.about_privacy_title), Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.about_privacy_body), Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (busy) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CircularProgressIndicator(Modifier.height(28.dp))
                    Text(stringResource(R.string.working))
                }
            },
        )
    }
    if (askExportPassword) {
        PasswordDialog(
            title = R.string.export_password_title,
            body = R.string.export_password_body,
            confirm = R.string.export_action,
            onDismiss = { askExportPassword = false },
            onConfirm = { password ->
                askExportPassword = false
                vm.holdExportPassword(password)
                exportTarget.launch(vm.suggestedExportName())
            },
        )
    }
    notice?.let { n -> NoticeDialog(n, onDismiss = vm::dismissNotice, onPassword = { uri, password -> vm.dismissNotice(); vm.import(uri, password) }) }
}

@Composable
private fun Section(title: Int, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
        Text(
            stringResource(title),
            Modifier.padding(start = 8.dp, bottom = 10.dp),
            style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium),
        )
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.fillMaxWidth().sheen().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
        }
    }
}

@Composable
private fun SwitchRow(title: Int, hint: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DappleSwitch(checked, onChange)
    }
}

@Composable
private fun ActionRow(title: Int, hint: Int, enabled: Boolean = true, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NameField(saved: String, onSave: (String) -> Unit) {
    var text by rememberSaveable(saved) { mutableStateOf(saved) }
    LaunchedEffect(text) {
        if (text != saved) {
            kotlinx.coroutines.delay(600)
            onSave(text)
        }
    }
    OutlinedTextField(
        text,
        onValueChange = { text = it },
        label = { Text(stringResource(R.string.display_name)) },
        supportingText = { Text(stringResource(R.string.display_name_hint)) },
        singleLine = true,
        shape = RoundedCornerShape(20.dp),
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant, focusedBorderColor = Palette.Flame),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
    )
}

@Composable
private fun PasswordDialog(title: Int, body: Int?, confirm: Int, onDismiss: () -> Unit, onConfirm: (String) -> Unit, wrong: Boolean = false) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column {
                if (body != null) Text(stringResource(body))
                if (wrong) Text(stringResource(R.string.import_wrong_password), color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.password)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(password) }) { Text(stringResource(confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun NoticeDialog(notice: Notice, onDismiss: () -> Unit, onPassword: (android.net.Uri, String) -> Unit) {
    if (notice is Notice.ImportNeedsPassword) {
        PasswordDialog(R.string.import_password_title, null, R.string.import_action, onDismiss, { onPassword(notice.uri, it) }, wrong = notice.wrong)
        return
    }
    val message = when (notice) {
        is Notice.ExportDone -> pluralStringResource(R.plurals.notice_export_done, notice.count, notice.count)
        is Notice.ExportFailed -> stringResource(R.string.notice_export_failed, notice.reason)
        is Notice.ImportDone -> pluralStringResource(R.plurals.notice_import_done, notice.imported, notice.imported, notice.skipped)
        is Notice.ImportInvalid -> stringResource(R.string.notice_import_invalid, notice.reason)
        is Notice.Integrity -> notice.report.let {
            if (it.healthy) pluralStringResource(R.plurals.check_healthy, it.checked, it.checked)
            else pluralStringResource(R.plurals.check_problems, it.checked, it.checked, it.missingAudio.size, it.checksumMismatch.size, it.entriesWithoutAudio.size, it.orphanFiles.size)
        }
        Notice.LockUnavailable -> stringResource(R.string.lock_unavailable)
        is Notice.ImportNeedsPassword -> ""
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
    )
}

private fun modelName(model: String) = when (model) {
    "tiny.en" -> R.string.model_fast
    "base.en" -> R.string.model_accurate
    else -> R.string.model_best
}

private fun modelHint(model: String) = when (model) {
    "tiny.en" -> R.string.model_fast_hint
    "base.en" -> R.string.model_accurate_hint
    else -> R.string.model_best_hint
}
