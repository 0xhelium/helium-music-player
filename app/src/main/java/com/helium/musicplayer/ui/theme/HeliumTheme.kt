package com.helium.musicplayer.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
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
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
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

    val dynamicColors = remember(themeMode, colorTheme) {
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

        SaltDynamicColors(
            light = lightColors,
            dark = darkColors
        )
    }

    CompositionLocalProvider(LocalHeliumCorners provides cornerTokens) {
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
