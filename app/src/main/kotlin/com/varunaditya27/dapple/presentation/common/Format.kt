package com.varunaditya27.dapple.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.domain.model.JournalEntry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

// Built on each call so a change of the phone's language or region is picked up.
private fun timeFormat() = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
private fun dayFormat() = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())
private fun dayYearFormat() = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault())
private fun dateTimeFormat() = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)

/** The moment of capture in the time zone the phone was in then, even if the phone has since moved. */
fun JournalEntry.capturedAt(): ZonedDateTime =
    Instant.ofEpochMilli(recordingStartedAt).atZone(runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.systemDefault()))

fun JournalEntry.timeLabel(): String = capturedAt().format(timeFormat())

fun JournalEntry.dateTimeLabel(): String = capturedAt().format(dateTimeFormat())

@Composable
fun JournalEntry.displayTitle(): String =
    title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.untitled, timeLabel())

@Composable
fun dateHeader(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> stringResource(R.string.today)
    today.minusDays(1) -> stringResource(R.string.yesterday)
    else -> date.format(if (date.year == today.year) dayFormat() else dayYearFormat())
}

fun epochLabel(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(dateTimeFormat())
