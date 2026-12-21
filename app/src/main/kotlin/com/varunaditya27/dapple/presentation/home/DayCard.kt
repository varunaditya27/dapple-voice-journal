package com.varunaditya27.dapple.presentation.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.varunaditya27.dapple.core.design.DappleText
import com.varunaditya27.dapple.core.design.Palette
import com.varunaditya27.dapple.core.design.hourColors
import com.varunaditya27.dapple.domain.model.EntrySummary
import com.varunaditya27.dapple.presentation.common.capturedAt
import com.varunaditya27.dapple.presentation.common.displayTitle
import com.varunaditya27.dapple.presentation.common.timeLabel
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import com.varunaditya27.dapple.core.design.components.LivingSun
import com.varunaditya27.dapple.core.design.components.pressable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import com.varunaditya27.dapple.core.design.components.rememberReducedMotion
import kotlinx.coroutines.delay
import java.time.LocalTime

/** The record button sits under today's sun path, where each memory is a spot of light at the hour it was spoken. */
@Composable
fun DayCard(todays: List<EntrySummary>, onOpenEntry: (String) -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val dark = MaterialTheme.colorScheme.background.let { it.red + it.green + it.blue } < 1.5f
    Surface(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
    ) {
        Box(Modifier.background(Brush.verticalGradient(listOf(Color.Transparent, if (dark) Palette.Poppy.copy(alpha = 0.10f) else Palette.Peach.copy(alpha = 0.45f))))) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                SunPath(todays, dark, onOpenEntry)
                content()
            }
        }
    }
}

private const val ARC_INSET = 14f   // dp
private const val ARC_HEIGHT = 84f  // dp
private const val BASELINE = 60f    // dp from the top
private const val PEAK = 8f         // dp from the top

/** x is linear in the hour; y rises to noon, so the quiet hours sit low at the ends. */
private fun arcPoint(t: Float, widthDp: Float): Offset {
    val x0 = ARC_INSET
    val x2 = widthDp - ARC_INSET
    val control = 2 * PEAK - BASELINE
    val u = 1 - t
    return Offset(x0 + (x2 - x0) * t, u * u * BASELINE + 2 * u * t * control + t * t * BASELINE)
}

private const val TRAVEL_MS = 1600

@Composable
private fun SunPath(todays: List<EntrySummary>, dark: Boolean, onOpenEntry: (String) -> Unit) {
    val clock = remember { LocalTime.now() }
    val sunT = (clock.hour * 60 + clock.minute) / 1440f
    val night = clock.hour < 5 || clock.hour >= 20
    val line = MaterialTheme.colorScheme.outlineVariant
    val inkSoft = MaterialTheme.colorScheme.onSurfaceVariant
    val still = rememberReducedMotion()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val travel = remember { Animatable(if (still) sunT else 0f) }
    val flare = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (!still) {
            delay(250)
            travel.animateTo(sunT, tween(TRAVEL_MS, easing = FastOutSlowInEasing))
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(ARC_HEIGHT.dp)) {
        val w = maxWidth.value
        Canvas(Modifier.fillMaxSize()) {
            val d = 1.dp.toPx()
            val path = Path().apply {
                val start = arcPoint(0f, w)
                moveTo(start.x * d, start.y * d)
                val end = arcPoint(1f, w)
                quadraticTo(w / 2 * d, (2 * PEAK - BASELINE) * d, end.x * d, end.y * d)
            }
            drawLine(line, Offset(ARC_INSET * d, BASELINE * d), Offset((w - ARC_INSET) * d, BASELINE * d), 1.dp.toPx())
            drawPath(path, Palette.Apricot.copy(alpha = 0.75f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * d, 7f * d))))
            val head = travel.value
            val tail = (head - 0.22f).coerceAtLeast(0f)
            val steps = 28
            for (i in 0..steps) {
                val f = i / steps.toFloat()
                val at = arcPoint(tail + (head - tail) * f, w)
                drawCircle((if (night) Palette.Lilac else Palette.Butter).copy(alpha = 0.55f * f * f), (1f + 3.5f * f) * d, Offset(at.x * d, at.y * d))
            }
        }
        listOf(6 to 0.25f, 12 to 0.5f, 18 to 0.75f).forEach { (hour, t) ->
            val x = arcPoint(t, w).x
            Text(hour.toString(), style = DappleText.Meta.copy(fontSize = androidx.compose.ui.unit.TextUnit(10f, androidx.compose.ui.unit.TextUnitType.Sp)), color = inkSoft, modifier = Modifier.offset(x = (x - 6).dp, y = (BASELINE + 6).dp))
        }
        todays.forEachIndexed { index, summary ->
            val at = summary.entry.capturedAt()
            val entryT = (at.hour * 60 + at.minute) / 1440f
            val point = arcPoint(entryT, w)
            val (from, to) = hourColors(at.hour)
            val label = "${summary.entry.displayTitle()}, ${summary.entry.timeLabel()}"
            val pop = remember(summary.entry.id) { Animatable(0f) }
            LaunchedEffect(summary.entry.id) {
                if (still) pop.snapTo(1f) else {
                    delay(250L + ((entryT / sunT.coerceAtLeast(0.01f)).coerceIn(0f, 1f) * TRAVEL_MS).toLong())
                    pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMediumLow))
                }
            }
            Box(
                Modifier
                    .offset(x = (point.x - 22).dp, y = (point.y - 22).dp)
                    .size(44.dp)
                    .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                    .pressable(role = null) { onOpenEntry(summary.entry.id) }
                    .semantics { role = Role.Button; contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(18.dp).background(Brush.linearGradient(listOf(from, to)), CircleShape).border(2.dp, MaterialTheme.colorScheme.surface, CircleShape))
            }
        }
        val sunAt = arcPoint(travel.value, w)
        LivingSun(
            night = night,
            onLight = !dark,
            flare = flare.value,
            modifier = Modifier
                .offset(x = (sunAt.x - 38).dp, y = (sunAt.y - 38).dp)
                .size(76.dp)
                .pressable(role = null) {
                    haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                    scope.launch {
                        flare.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
                        flare.animateTo(0f, tween(900))
                    }
                },
        )
    }
}
