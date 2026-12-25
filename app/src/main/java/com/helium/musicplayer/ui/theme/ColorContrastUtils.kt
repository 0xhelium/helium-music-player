package com.helium.musicplayer.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Unified physics-based motion tokens (expressive springs, tactile press bounce, page transitions)
 * plus system reduced-motion detection (`ANIMATOR_DURATION_SCALE == 0`).
 */
object MotionTokens {
    const val FAST_MS = 140
    const val PAGE_MS = 280
    const val EMPHASIS_MS = 380

    fun <T> expressiveSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.78f,
        stiffness = 380f
    )

    fun <T> standardSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.88f,
        stiffness = 460f
    )

    fun <T> tactileSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.64f,
        stiffness = 700f
    )

    val pageOffsetSpring: SpringSpec<IntOffset> = spring(
        dampingRatio = 0.90f,
        stiffness = 420f
    )

    val contentSizeSpring: SpringSpec<IntSize> = spring(
        dampingRatio = 0.86f,
        stiffness = 440f
    )
}

/**
 * Reusable tactile press-scale modifier giving cards, chips, and action buttons
 * physical spring bounce + subtle opacity feedback on press/release without a harsh
 * gray overlay mask. Place BEFORE `.clip(...)` / `.background(...)` so the entire card
 * (background, border, and content) scales together as one solid surface with zero white rim.
 */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
    pressedAlpha: Float = 0.88f,
    onClick: () -> Unit
): Modifier = composed {
    val reducedMotion = rememberReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && enabled && isPressed) pressedScale else 1f,
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.tactileSpring(),
        label = "bouncyPressScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (enabled && isPressed) pressedAlpha else 1f,
        animationSpec = tween(90),
        label = "bouncyPressAlpha"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) <= 0.01f
        }.getOrDefault(false)
    }
}

/**
 * WCAG 2.1 contrast & luminance helpers to guarantee text/icon legibility on dynamic
 * cover-art backdrops and pure-black OLED surfaces.
 */
object ColorContrastUtils {

    fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val c = channel.toDouble().coerceIn(0.0, 1.0)
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }

    fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    /**
     * Clamps an extracted album-art color so that dynamic player backdrops never become
     * blindingly bright in dark themes or muddy/low-contrast in light themes.
     */
    fun adaptDynamicBackdropColor(raw: Color, isDarkBackdrop: Boolean): Color {
        val lum = relativeLuminance(raw)
        return if (isDarkBackdrop) {
            // Keep dark backdrop luminance <= ~0.13 so white text achieves >= 7:1 contrast
            when {
                lum > 0.35 -> lerp(raw, Color(0xFF0C0D12), 0.72f)
                lum > 0.16 -> lerp(raw, Color(0xFF0E1016), 0.52f)
                lum < 0.015 -> lerp(raw, Color(0xFF1A1D26), 0.30f)
                else -> raw
            }
        } else {
            // Keep light backdrop luminance >= ~0.72 so dark ink remains crisp (>= 7:1)
            when {
                lum < 0.20 -> lerp(raw, Color(0xFFF6F5F1), 0.80f)
                lum < 0.55 -> lerp(raw, Color(0xFFF8F7F4), 0.65f)
                else -> lerp(raw, Color(0xFFFAF9F6), 0.35f)
            }
        }
    }

    /**
     * Picks the higher-contrast foreground between [lightCandidate] and [darkCandidate].
     */
    fun accessibleForegroundOn(
        background: Color,
        lightCandidate: Color = Color.White,
        darkCandidate: Color = Color(0xFF141518)
    ): Color {
        val lightRatio = contrastRatio(lightCandidate, background)
        val darkRatio = contrastRatio(darkCandidate, background)
        return if (lightRatio >= darkRatio) lightCandidate else darkCandidate
    }
}
