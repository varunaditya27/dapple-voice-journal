package com.varunaditya27.dapple.core.design

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.OverlayClip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransition = compositionLocalOf<SharedTransitionScope?> { null }
val LocalScreenVisibility = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** A destination that also tells its children which screen transition they are part of. */
fun NavGraphBuilder.screen(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) = composable(route, arguments) { entry ->
    CompositionLocalProvider(LocalScreenVisibility provides this) { content(entry) }
}

/**
 * Marks an element that flies from one screen to the next: the same key on both screens. Outside a navigation
 * transition (a preview, a test) it does nothing.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.flies(key: String): Modifier {
    val scope = LocalSharedTransition.current ?: return this
    val visibility = LocalScreenVisibility.current ?: return this
    return with(scope) { this@flies.sharedElement(rememberSharedContentState(key), visibility) }
}

/**
 * Marks a surface that stretches into another one: a memory's card on the list becomes the player card on its page.
 * The content changes, so both stay visible while the shape moves.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.morphs(key: String, corner: androidx.compose.ui.unit.Dp): Modifier {
    val scope = LocalSharedTransition.current ?: return this
    val visibility = LocalScreenVisibility.current ?: return this
    return with(scope) {
        this@morphs.sharedBounds(
            rememberSharedContentState(key),
            visibility,
            enter = androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.fadeOut(),
            boundsTransform = { _, _ -> androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 380f) },
            clipInOverlayDuringTransition = OverlayClip(androidx.compose.foundation.shape.RoundedCornerShape(corner)),
        )
    }
}
