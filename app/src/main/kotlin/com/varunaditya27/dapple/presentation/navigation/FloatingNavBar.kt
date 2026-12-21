package com.varunaditya27.dapple.presentation.navigation

import com.varunaditya27.dapple.core.design.sheen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.remember
import java.time.LocalTime
import com.varunaditya27.dapple.core.design.Palette
import com.varunaditya27.dapple.core.design.hourColors
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import kotlin.math.roundToInt
import com.varunaditya27.dapple.core.design.components.pressable
import androidx.compose.ui.unit.dp

/** Space the floating bar covers at the bottom, so lists can scroll under it and still end clear of it. */
val LocalBarInset = compositionLocalOf { 0.dp }

class NavItem(val route: String, val label: String, val icon: ImageVector)

/** A rounded bar that floats above the screen edge. The current place is a butter pill that carries its name. */
@Composable
fun FloatingNavBar(items: List<NavItem>, currentRoute: String?, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val ground = MaterialTheme.colorScheme.background
    val hourTint = remember { hourColors(LocalTime.now().hour) }
    Box(
        modifier.fillMaxWidth()
            .background(Brush.verticalGradient(0f to Color.Transparent, 0.22f to ground.copy(alpha = 0.97f), 1f to ground))
            .navigationBarsPadding()
            .padding(start = 28.dp, end = 28.dp, top = 28.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            val spots = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
            val target = spots[currentRoute]
            val pillX by animateFloatAsState(target?.first ?: 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "pillX")
            val pillW by animateFloatAsState(target?.second ?: 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "pillW")
            Box(Modifier.sheen()) {
                if (target != null) {
                    Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 6.dp)
                            .offset { IntOffset(pillX.roundToInt(), 0) }
                            .width(with(LocalDensity.current) { pillW.toDp() })
                            .height(48.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.horizontalGradient(listOf(hourTint.first, hourTint.second))),
                    )
                }
                Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    items.forEach { item ->
                        val selected = item.route == currentRoute
                        val ink by animateColorAsState(
                            if (selected) Palette.Cocoa else MaterialTheme.colorScheme.onSurfaceVariant,
                            MaterialTheme.motionScheme.defaultEffectsSpec(),
                            label = "ink",
                        )
                        val hop = remember { Animatable(0f) }
                        LaunchedEffect(selected) {
                            if (selected && spots.isNotEmpty()) {
                                hop.animateTo(-9f, spring(dampingRatio = 0.5f, stiffness = 900f))
                                hop.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 500f))
                            }
                        }
                        Row(
                            Modifier
                                .onGloballyPositioned { spots[item.route] = it.positionInParent().x to it.size.width.toFloat() }
                                .clip(RoundedCornerShape(26.dp))
                                .pressable(role = Role.Tab) { onSelect(item.route) }
                                .semantics(mergeDescendants = true) { this.selected = selected; contentDescription = item.label }
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(item.icon, null, Modifier.size(22.dp).graphicsLayer { translationY = hop.value.dp.toPx() }, tint = ink)
                            AnimatedVisibility(
                                visible = selected,
                                enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) + expandHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec()),
                                exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                            ) {
                                Text(item.label, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelMedium, color = ink, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
