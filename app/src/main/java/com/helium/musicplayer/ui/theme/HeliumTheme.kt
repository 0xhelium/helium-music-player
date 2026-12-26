package com.helium.musicplayer.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.composed
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.helium.musicplayer.core.model.AppColorTheme
import com.helium.musicplayer.core.model.CornerStyle
import com.helium.musicplayer.core.model.ThemeMode
import com.moriafly.salt.ui.SaltConfigs
import com.moriafly.salt.ui.SaltDynamicColors
import com.moriafly.salt.ui.SaltShapes
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.darkSaltColors
import com.moriafly.salt.ui.lightSaltColors

@Immutable
data class HeliumCornerTokens(
    val style: CornerStyle = CornerStyle.SUBTLE,
    val small: Dp = 4.dp,
    val medium: Dp = 8.dp,
    val large: Dp = 12.dp,
    val pill: Dp = 8.dp
) {
    val smallShape get() = RoundedCornerShape(small)
    val cardShape get() = RoundedCornerShape(medium)
    val sheetShape get() = RoundedCornerShape(topStart = large, topEnd = large)
    val pillShape get() = RoundedCornerShape(pill)
}

val LocalHeliumCorners = staticCompositionLocalOf { HeliumCornerTokens() }

@Composable
fun HeliumTheme(
    themeMode: ThemeMode,
    colorTheme: AppColorTheme,
    cornerStyle: CornerStyle = CornerStyle.SUBTLE,
    visuals: com.helium.musicplayer.data.Visuals = com.helium.musicplayer.data.Visuals(),
    tint: Color? = null,
    content: @Composable () -> Unit
) {
    val dynamic = visuals.mode != 0
    val isDark = if (dynamic) visuals.mode == 2 else when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

    // Memoize SaltTheme providers to prevent staticCompositionLocalOf recomposition churn.
    val saltConfigs = remember(isDark) {
        SaltConfigs.default(isDarkTheme = isDark)
    }

    val cornerTokens = remember(cornerStyle) {
        HeliumCornerTokens(
            style = cornerStyle,
            small = cornerStyle.smallDp.dp,
            medium = cornerStyle.mediumDp.dp,
            large = cornerStyle.largeDp.dp,
            pill = cornerStyle.pillDp.dp
        )
    }

    val saltShapes = remember(cornerStyle) {
        SaltShapes(
            small = RoundedCornerShape(cornerStyle.smallDp.dp),
            medium = RoundedCornerShape(cornerStyle.mediumDp.dp),
            large = RoundedCornerShape(cornerStyle.largeDp.dp)
        )
    }

    val base = tint ?: Color(colorTheme.lightAccentHex)
    val dynamicColors = remember(themeMode, colorTheme, visuals, if (dynamic) base else null) {
        val lightAccent = Color(colorTheme.lightAccentHex)
        val darkAccent = Color(colorTheme.darkAccentHex)

        val lightColors = if (colorTheme == AppColorTheme.WARM_SAND_OLIVE) {
            lightSaltColors(
                highlight = lightAccent,
                background = Color(0xFFF5F2EA),
                subBackground = Color(0xFFFFFFFF),
                stroke = Color(0xFFE5DFD0)
            )
        } else {
            lightSaltColors(highlight = lightAccent)
        }

        val darkColors = when {
            themeMode == ThemeMode.AMOLED -> darkSaltColors(
                highlight = darkAccent,
                background = Color(0xFF000000),
                subBackground = Color(0xFF101014)
            )

            colorTheme == AppColorTheme.WARM_SAND_OLIVE -> darkSaltColors(
                highlight = darkAccent,
                background = Color(0xFF171612),
                subBackground = Color(0xFF22201A),
                stroke = Color(0xFF333027)
            )

            else -> darkSaltColors(highlight = darkAccent)
        }

        if (dynamic) {
            val amount = visuals.strength.coerceIn(1,3) * .065f
            val darkBase = androidx.compose.ui.graphics.lerp(Color(0xff0a101a), base, amount)
            val paleBase = androidx.compose.ui.graphics.lerp(Color(0xfff9fafb), base, amount * .62f)
            SaltDynamicColors(
                light = lightSaltColors(background = paleBase,
                    highlight = readableTint(base, false), subBackground = androidx.compose.ui.graphics.lerp(Color.White, base, .04f)),
                dark = darkSaltColors(background = darkBase,
                    highlight = readableTint(base, true), subBackground = androidx.compose.ui.graphics.lerp(darkBase, Color.White, .055f))
            )
        } else SaltDynamicColors(
            light = lightColors,
            dark = darkColors
        )
    }

    CompositionLocalProvider(LocalVisuals provides visuals, LocalTint provides base, LocalHeliumCorners provides cornerTokens) {
        SaltTheme(
            configs = saltConfigs,
            dynamicColors = dynamicColors,
            shapes = saltShapes
        ) {
            // Replace Salt's flat semi-transparent gray press overlay with crisp shape-clipped ripple
            // so rounded cards and pills never show muddy gray blocks or white rim artifacts.
            val cleanRipple = remember { ripple(bounded = true) }
            CompositionLocalProvider(LocalIndication provides cleanRipple) {
                content()
            }
        }
    }
}

internal val LocalVisuals = androidx.compose.runtime.compositionLocalOf { com.helium.musicplayer.data.Visuals() }
internal val LocalTint = androidx.compose.runtime.compositionLocalOf { Color.Gray }

internal fun readableTint(tint: Color, dark: Boolean): Color {
    val fallback = if (dark) Color(0xff84e6da) else Color(0xff006d65)
    val spread = maxOf(tint.red,tint.green,tint.blue) - minOf(tint.red,tint.green,tint.blue)
    val seed = if (spread < .09f) fallback else tint
    return androidx.compose.ui.graphics.lerp(seed, if (dark) Color.White else Color.Black, if (dark) .57f else .62f)
}

internal fun androidx.compose.ui.Modifier.musicSurface() = composed {
    val prefs = LocalVisuals.current
    val bg = SaltTheme.colors.background
    if (prefs.mode == 0 || !prefs.gradient) background(bg) else androidx.compose.runtime.key(prefs.mode) {
        val tint = androidx.compose.animation.animateColorAsState(LocalTint.current,
            androidx.compose.animation.core.tween(if (rememberReducedMotionEnabled()) 0 else 950), label = "ambient")
        val base = androidx.compose.animation.animateColorAsState(bg,
            androidx.compose.animation.core.tween(if (rememberReducedMotionEnabled()) 0 else 950), label = "surface")
        val amount = if (prefs.mode == 2) .049f else .034f
        drawBehind {
            drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(
                androidx.compose.ui.graphics.lerp(base.value, tint.value, amount * prefs.strength.coerceIn(1,3)),
                base.value, base.value)))
        }
    }
}
