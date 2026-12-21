package com.varunaditya27.dapple.presentation.entry

import com.varunaditya27.dapple.core.design.morphs
import com.varunaditya27.dapple.core.design.sheen
import android.net.Uri
import com.varunaditya27.dapple.core.design.hourColors
import com.varunaditya27.dapple.core.design.flies
import com.varunaditya27.dapple.core.design.components.pressable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.produceState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import com.varunaditya27.dapple.data.transcription.PcmDecoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.sqrt
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.varunaditya27.dapple.R
import com.varunaditya27.dapple.core.design.Palette
import com.varunaditya27.dapple.core.time.formatDuration
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun AudioPlayer(file: File, durationMs: Long, autoplay: Boolean, orbKey: String, hour: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val player = remember(file) {
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),
                true,
            )
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
                prepare()
                playWhenReady = autoplay
            }
    }
    var playing by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    player.pause()
                    player.seekTo(0)
                    position = 0
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }
    LaunchedEffect(playing) {
        while (playing) {
            position = player.currentPosition
            delay(200)
        }
    }

    val total = durationMs.coerceAtLeast(1L)
    val peaks by produceState<List<Float>?>(null, file) { value = loadPeaks(file, durationMs) }
    val seekLabel = stringResource(R.string.seek)
    val seek = { fraction: Float ->
        position = (fraction * total).toLong()
        player.seekTo(position)
    }
    Surface(
        modifier.fillMaxWidth().morphs(orbKey.replaceFirst("orb-", "card-"), 40.dp),
        shape = RoundedCornerShape(40.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
    ) {
        Row(Modifier.sheen().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val (orbFrom, orbTo) = hourColors(hour)
            val toggleLabel = stringResource(if (playing) R.string.pause else R.string.play)
            Box(
                Modifier
                    .flies(orbKey)
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(orbFrom, orbTo)))
                    .pressable { if (playing) player.pause() else player.play() }
                    .semantics { contentDescription = toggleLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, tint = Palette.Cocoa)
            }
            val fraction = (position.toFloat() / total).coerceIn(0f, 1f)
            Scrubber(
                peaks,
                fraction,
                seek,
                Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp)
                    .semantics {
                        contentDescription = seekLabel
                        stateDescription = "${formatDuration(position)} / ${formatDuration(total)}"
                        progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                        setProgress { seek(it.coerceIn(0f, 1f)); true }
                    },
            )
            Text("${formatDuration(position)} / ${formatDuration(total)}", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun Scrubber(peaks: List<Float>?, fraction: Float, onSeek: (Float) -> Unit, modifier: Modifier = Modifier) {
    val played = Palette.Flame
    val rest = Palette.Flame.copy(alpha = 0.35f)
    Canvas(
        modifier
            .height(52.dp)
            .pointerInput(Unit) { detectTapGestures { onSeek((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> onSeek((change.position.x / size.width).coerceIn(0f, 1f)) } },
    ) {
        val waveHeight = size.height - 14.dp.toPx()
        peaks?.takeIf { it.isNotEmpty() }?.let { bars ->
            val slot = size.width / bars.size
            val bar = slot * 0.58f
            bars.forEachIndexed { i, peak ->
                val h = max(4.dp.toPx(), peak * waveHeight)
                drawRoundRect(
                    color = if ((i + 0.5f) / bars.size <= fraction) played else rest,
                    topLeft = Offset(i * slot + (slot - bar) / 2, (waveHeight - h) / 2),
                    size = Size(bar, h),
                    cornerRadius = CornerRadius(bar / 2),
                )
            }
        }
        val y = size.height - 4.dp.toPx()
        val x = size.width * fraction
        drawLine(rest, Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), StrokeCap.Round)
        drawLine(played, Offset(0f, y), Offset(x, y), 2.dp.toPx(), StrokeCap.Round)
        drawCircle(played, 5.dp.toPx(), Offset(x, y))
    }
}

/** Waveform bars drawn from the recording itself. Very long recordings skip the bars rather than hold minutes of audio in memory. */
private suspend fun loadPeaks(file: File, durationMs: Long): List<Float>? = withContext(Dispatchers.Default) {
    if (durationMs > MAX_PEAKS_MS) return@withContext null
    runCatching {
        val pcm = PcmDecoder().decode(file, durationMs)
        val samples = pcm.buffer.duplicate().apply { clear() }.order(ByteOrder.nativeOrder()).asFloatBuffer()
        val per = (pcm.sampleCount / PEAK_BARS).coerceAtLeast(1)
        val rms = List(PEAK_BARS) { bar ->
            var sum = 0.0
            val from = bar * per
            val to = minOf(from + per, pcm.sampleCount)
            for (i in from until to) sum += samples.get(i).toDouble().let { it * it }
            if (to > from) sqrt(sum / (to - from)).toFloat() else 0f
        }
        val loudest = rms.max()
        if (loudest <= 0f) rms else rms.map { sqrt(it / loudest) }
    }.getOrNull()
}

private const val PEAK_BARS = 44
private const val MAX_PEAKS_MS = 15 * 60 * 1000L
