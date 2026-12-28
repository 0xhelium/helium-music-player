package com.helium.musicplayer.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorContrastUtilsTest {

    @Test
    fun contrastRatio_blackAndWhiteMeetsMaxContrast() {
        val ratio = ColorContrastUtils.contrastRatio(Color.White, Color.Black)
        assertTrue("Expected ~21:1 contrast, got $ratio", ratio > 20.5)
    }

    @Test
    fun adaptDynamicBackdropColor_keepsWhiteTextLegibleOnBrightCoverInDarkTheme() {
        val adapted = ColorContrastUtils.adaptDynamicBackdropColor(Color.White, isDarkBackdrop = true)
        val ratio = ColorContrastUtils.contrastRatio(Color.White, adapted)
        assertTrue("Expected >= 4.5:1 contrast for white text on adapted dark backdrop, got $ratio", ratio >= 4.5)
    }

    @Test
    fun adaptDynamicBackdropColor_keepsDarkTextLegibleOnBlackCoverInLightTheme() {
        val adapted = ColorContrastUtils.adaptDynamicBackdropColor(Color.Black, isDarkBackdrop = false)
        val ratio = ColorContrastUtils.contrastRatio(Color(0xFF141518), adapted)
        assertTrue("Expected >= 4.5:1 contrast for dark text on adapted light backdrop, got $ratio", ratio >= 4.5)
    }

    @Test
    fun accessibleForegroundOn_selectsHigherContrastColor() {
        assertEquals(Color.White, ColorContrastUtils.accessibleForegroundOn(Color(0xFF101014)))
        assertEquals(Color(0xFF141518), ColorContrastUtils.accessibleForegroundOn(Color(0xFFF5F5F0)))
    }

    @Test
    fun readableTintAndOnHighlight_alwaysAchieveLegibleContrast() {
        val sampleCoverColors = listOf(
            Color(0xFFF3E5C8), // pale sand/cream cover
            Color(0xFFD81B60), // vivid pink
            Color(0xFF1E3A8A), // deep navy
            Color(0xFF2E7D32), // forest green
            Color(0xFF888888), // neutral gray (triggers fallback)
            Color(0xFFFFD54F)  // bright amber
        )
        for (raw in sampleCoverColors) {
            for (dark in listOf(true, false)) {
                val highlight = readableTint(raw, dark = dark)
                val onHighlight = ColorContrastUtils.accessibleForegroundOn(highlight)
                val buttonContrast = ColorContrastUtils.contrastRatio(onHighlight, highlight)
                assertTrue(
                    "Expected >= 4.5:1 button contrast for raw=$raw dark=$dark, got $buttonContrast",
                    buttonContrast >= 4.5
                )
            }
        }
    }
}
