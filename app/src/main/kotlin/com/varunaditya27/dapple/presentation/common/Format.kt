package com.varunaditya27.dapple.presentation.common

import android.content.Context
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.domain.model.JournalEntry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
private val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())
private val dayYearFormat = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault())
private val dateTimeFormat = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)

/** The moment of capture in the time zone the phone was in then, even if the phone has since moved. */
fun JournalEntry.capturedAt(): ZonedDateTime =
    Instant.ofEpochMilli(recordingStartedAt).atZone(runCatching { ZoneId.of(timezoneId) }.getOrDefault(ZoneId.systemDefault()))

fun JournalEntry.timeLabel(): String = capturedAt().format(timeFormat)

fun JournalEntry.dateTimeLabel(): String = capturedAt().format(dateTimeFormat)

fun JournalEntry.displayTitle(context: Context): String =
    title?.takeIf { it.isNotBlank() } ?: context.getString(R.string.untitled, timeLabel())

fun dateHeader(context: Context, date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> context.getString(R.string.today)
    today.minusDays(1) -> context.getString(R.string.yesterday)
    else -> date.format(if (date.year == today.year) dayFormat else dayYearFormat)
}

fun epochLabel(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(dateTimeFormat)
