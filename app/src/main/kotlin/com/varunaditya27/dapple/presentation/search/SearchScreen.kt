package com.varunaditya27.dapple.presentation.search

import androidx.compose.foundation.lazy.itemsIndexed
import com.varunaditya27.dapple.core.design.components.appear
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import com.varunaditya27.dapple.core.design.sheen
import com.varunaditya27.dapple.core.design.DappleChip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import com.varunaditya27.dapple.core.design.components.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import com.varunaditya27.dapple.core.design.components.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.presentation.navigation.LocalBarInset
import com.varunaditya27.dapple.core.design.Palette
import com.varunaditya27.dapple.domain.repository.SNIPPET_CLOSE
import com.varunaditya27.dapple.domain.repository.SNIPPET_OPEN
import com.varunaditya27.dapple.presentation.common.EmptyState
import com.varunaditya27.dapple.presentation.common.EntryRow
import com.varunaditya27.dapple.presentation.common.ScreenTitle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(onOpenEntry: (id: String, play: Boolean) -> Unit) {
    val vm: SearchViewModel = viewModel(factory = SearchViewModel.Factory)
    val query by vm.query.collectAsStateWithLifecycle()
    val from by vm.from.collectAsStateWithLifecycle()
    val to by vm.to.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    var picking by rememberSaveable { mutableStateOf(false) }
    val format = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

    Column(Modifier.fillMaxSize()) {
        ScreenTitle(stringResource(R.string.nav_search))
        OutlinedTextField(
            query,
            onValueChange = { vm.query.value = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surface).sheen(),
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { vm.query.value = "" }) { Icon(Icons.Outlined.Close, stringResource(R.string.search_clear)) }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedBorderColor = Palette.Flame,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
        Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val active = from != null
            DappleChip(
                selected = active,
                onClick = { picking = true },
                label = {
                    Text(
                        if (from == null) stringResource(R.string.search_dates)
                        else if (from == to) from!!.format(format) else "${from!!.format(format)} - ${to!!.format(format)}",
                    )
                },
                leading = { Icon(Icons.Outlined.DateRange, null, Modifier.size(18.dp)) },
            )
            if (active) {
                TextButton(onClick = { vm.setRange(null, null) }) { Text(stringResource(R.string.search_dates_clear)) }
            }
        }
        val list = results
        when {
            list == null -> EmptyState("", stringResource(R.string.search_start), art = R.drawable.illus_polaroid)
            list.isEmpty() -> EmptyState(stringResource(R.string.search_empty_title), stringResource(R.string.search_empty_body), art = R.drawable.illus_polaroid)
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 4.dp + LocalBarInset.current),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(list, key = { _, it -> it.summary.entry.id }) { index, result ->
                    EntryRow(
                        result.summary,
                        modifier = Modifier.appear(index),
                        onOpen = { onOpenEntry(result.summary.entry.id, false) },
                        onPlay = { onOpenEntry(result.summary.entry.id, true) },
                        onTrash = null,
                        snippet = result.snippet?.let(::highlight),
                    )
                }
            }
        }
    }

    if (picking) {
        val state = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.setRange(state.selectedStartDateMillis?.let(::utcDate), state.selectedEndDateMillis?.let(::utcDate))
                        picking = false
                    },
                    enabled = state.selectedStartDateMillis != null,
                ) { Text(stringResource(R.string.apply)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DateRangePicker(state, modifier = Modifier.weight(1f, fill = false)) }
    }
}

/** Matches are bold and tinted, so they stand out without depending on colour. */
private fun highlight(snippet: String): AnnotatedString = buildAnnotatedString {
    var open = false
    snippet.forEach { c ->
        when (c) {
            SNIPPET_OPEN -> open = true
            SNIPPET_CLOSE -> open = false
            else -> if (open) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, background = Palette.Butter.copy(alpha = 0.55f), color = Palette.Cocoa)) { append(c) }
            } else {
                append(c)
            }
        }
    }
}

private fun utcDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
