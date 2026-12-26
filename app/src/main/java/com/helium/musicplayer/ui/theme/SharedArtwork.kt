@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
package com.helium.musicplayer.ui.theme

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed

internal val LocalArtwork = compositionLocalOf<Pair<SharedTransitionScope, AnimatedVisibilityScope>?> { null }

internal fun Modifier.sharedArtwork(key: String) = composed {
    val scopes = LocalArtwork.current
    if (scopes == null) this else with(scopes.first) {
        this@composed.sharedElement(rememberSharedContentState(key), scopes.second,
            boundsTransform = { _, _ -> androidx.compose.animation.core.tween(350) })
    }
}
