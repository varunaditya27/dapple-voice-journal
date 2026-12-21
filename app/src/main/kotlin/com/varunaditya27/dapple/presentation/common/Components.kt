package com.varunaditya27.dapple.presentation.common

import com.varunaditya27.dapple.core.design.morphs
import com.varunaditya27.dapple.core.design.sheen
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import com.varunaditya27.dapple.core.design.components.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import com.varunaditya27.dapple.core.design.components.BrushStroke
import com.varunaditya27.dapple.core.design.flies
import com.varunaditya27.dapple.core.design.components.pressable
import com.varunaditya27.dapple.core.design.hourColors
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.core.design.DappleText
import com.varunaditya27.dapple.core.design.Palette
import com.varunaditya27.dapple.core.time.formatDuration
import com.varunaditya27.dapple.domain.model.EntryStatus
import com.varunaditya27.dapple.domain.model.EntrySummary
import com.varunaditya27.dapple.domain.model.TranscriptionState

/** State is always words plus an icon, never colour alone. */
@Composable
fun StateLabel(state: TranscriptionState, hasText: Boolean, modifier: Modifier = Modifier) {
    val (icon, label) = stateParts(state, hasText) ?: return
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun stateParts(state: TranscriptionState, hasText: Boolean): Pair<ImageVector, String>? = when (state) {
    TranscriptionState.PENDING -> Icons.Outlined.Schedule to stringResource(R.string.state_pending)
    TranscriptionState.PROCESSING -> Icons.Outlined.Sync to stringResource(R.string.state_processing)
    TranscriptionState.RETRY_PENDING -> Icons.Outlined.Sync to stringResource(R.string.state_retry)
    TranscriptionState.FAILED -> Icons.Outlined.ErrorOutline to stringResource(R.string.state_failed)
    TranscriptionState.COMPLETED -> if (hasText) null else Icons.Outlined.MicOff to stringResource(R.string.state_no_speech)
}

@Composable
fun EntryRow(
    summary: EntrySummary,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onTrash: (() -> Unit)?,
    modifier: Modifier = Modifier,
    snippet: AnnotatedString? = null,
) {
    val entry = summary.entry
    var menu by remember { mutableStateOf(false) }
    val playLabel = stringResource(R.string.play)
    val title = entry.displayTitle()
    val (orbFrom, orbTo) = hourColors(entry.capturedAt().hour)
    Surface(
        modifier.fillMaxWidth().morphs("card-${entry.id}", 24.dp).clip(RoundedCornerShape(24.dp)).clickable(onClick = onOpen),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.sheen().padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .flies("orb-${entry.id}")
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(orbFrom, orbTo)))
                    .pressable(role = null, onClick = onPlay)
                    .semantics { role = Role.Button; contentDescription = playLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, null, tint = Palette.Cocoa)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${entry.timeLabel()}  ·  ${formatDuration(summary.durationMs)}",
                    style = DappleText.Meta,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val preview = summary.preview?.takeIf { it.isNotBlank() }
                if (snippet != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(snippet, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                } else if (preview != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(preview, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (summary.transcriptionState != TranscriptionState.COMPLETED || preview == null) {
                    Spacer(Modifier.height(4.dp))
                    StateLabel(summary.transcriptionState, hasText = preview != null)
                }
                if (entry.status == EntryStatus.INTERRUPTED) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.ErrorOutline, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(stringResource(R.string.state_interrupted), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (onTrash != null) {
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, stringResource(R.string.more_options)) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.move_to_trash)) }, onClick = {
                            menu = false
                            onTrash()
                        })
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    val rule = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val still = com.varunaditya27.dapple.core.design.components.rememberReducedMotion()
    val drawn = remember { androidx.compose.animation.core.Animatable(if (still) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (!still) drawn.animateTo(1f, androidx.compose.animation.core.tween(900, 120, androidx.compose.animation.core.FastOutSlowInEasing)) }
    Row(modifier.fillMaxWidth().padding(start = 6.dp, top = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Canvas(Modifier.weight(1f).height(2.dp).padding(start = 12.dp, end = 6.dp)) {
            drawLine(rule, Offset(0f, 1.dp.toPx()), Offset(size.width * drawn.value, 1.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 7.dp.toPx())))
        }
    }
}

@Composable
fun EmptyState(title: String, body: String, modifier: Modifier = Modifier, @DrawableRes art: Int? = null) {
    Column(modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (art != null) {
            Illustration(art)
            Spacer(Modifier.height(12.dp))
        }
        if (title.isNotBlank()) {
            Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontStyle = FontStyle.Italic), textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
        }
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
fun Illustration(@DrawableRes art: Int, modifier: Modifier = Modifier) {
    Image(painterResource(art), contentDescription = null, contentScale = ContentScale.Fit, modifier = modifier.fillMaxWidth().heightIn(max = 180.dp))
}

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 16.dp)) {
        Text(text, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(4.dp))
        BrushStroke()
    }
}
