package com.varunaditya27.dapple.presentation.memories

import com.varunaditya27.dapple.core.design.sheen
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import com.varunaditya27.dapple.core.design.components.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.varunaditya27.dapple.core.design.Palette
import com.varunaditya27.dapple.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle

/** A day with memories shows a dot and is tappable; the dot is a shape, so it does not rely on colour. */
@Composable
fun CalendarGrid(
    month: YearMonth,
    datesWithEntries: Set<LocalDate>,
    onShift: (Long) -> Unit,
    onPick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = java.time.temporal.WeekFields.of(locale).firstDayOfWeek
    val offset = (month.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
    val cells = List(offset) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }

    Surface(
        modifier.padding(horizontal = 20.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
    Column(Modifier.sheen().padding(horizontal = 8.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onClick = { onShift(-1) }) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.month_previous)) }
            Text(
                "${month.month.getDisplayName(TextStyle.FULL, locale)} ${month.year}",
                style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic),
            )
            IconButton(onClick = { onShift(1) }) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, stringResource(R.string.month_next)) }
        }
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                val day: DayOfWeek = firstDay.plus(i.toLong())
                Text(
                    day.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date -> DayCell(date, date != null && date in datesWithEntries, onPick, Modifier.weight(1f)) }
                repeat(7 - week.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
    }
}

@Composable
private fun DayCell(date: LocalDate?, hasEntries: Boolean, onPick: (LocalDate) -> Unit, modifier: Modifier) {
    if (date == null) return Box(modifier)
    val today = date == LocalDate.now()
    val label = date.format(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.LONG))
    Box(
        modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(CircleShape)
            .then(if (hasEntries) Modifier.background(Palette.Butter.copy(alpha = 0.45f)) else Modifier)
            .then(if (today) Modifier.border(2.dp, Palette.Flame, CircleShape) else Modifier)
            .then(if (hasEntries) Modifier.clickable { onPick(date) } else Modifier)
            .semantics { contentDescription = if (hasEntries) "$label, has memories" else label },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (hasEntries) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(Modifier.size(5.dp).clip(CircleShape).background(if (hasEntries) Palette.CoralInk else androidx.compose.ui.graphics.Color.Transparent))
        }
    }
}
