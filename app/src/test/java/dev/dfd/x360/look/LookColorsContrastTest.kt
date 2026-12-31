// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.x360.look

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import dev.dfd.xenolith.ui.design.InputMode

class LookColorsContrastTest {

    private fun assertWcagAA(label: String, look: Look, darkSystem: Boolean, mode: InputMode) {
        val c = LookColors.resolve(look, mode, darkSystem, seed = Color(0xFF4C7CF0))
        val bg = c.bg
        val s1 = c.solid(c.s1)
        val s2 = c.solid(c.s2)
        val min = LookColors.MIN_TEXT_CONTRAST
        assertTrue("$label fg vs bg", LookColors.contrastRatio(c.fg, bg) >= min)
        assertTrue("$label fg vs s1", LookColors.contrastRatio(c.fg, s1) >= min)
        assertTrue("$label fg2 vs bg", LookColors.contrastRatio(c.fg2, bg) >= min)
        assertTrue("$label fg2 vs s1", LookColors.contrastRatio(c.fg2, s1) >= min)
        assertTrue("$label fg vs s2", LookColors.contrastRatio(c.fg, s2) >= min)
        assertTrue("$label acc vs s1", LookColors.contrastRatio(c.acc, s1) >= min)
        assertTrue("$label onAcc vs acc", LookColors.contrastRatio(c.onAcc, c.acc) >= min)
    }

    @Test fun allStylesAndBrightModesSatisfyWcagAA() {
        for (style in LookStyle.entries) {
            for (brightness in Brightness.entries) {
                for (glass in listOf(false, true)) {
                    for (amoled in listOf(false, true)) {
                        for (darkSys in listOf(false, true)) {
                            for (mode in InputMode.entries) {
                                val look = Look(style = style, brightness = brightness, glass = glass, amoled = amoled)
                                assertWcagAA("$style/$brightness/g=$glass/a=$amoled/ds=$darkSys/$mode", look, darkSys, mode)
                            }
                        }
                    }
                }
            }
        }
    }

    @Test fun extremeCustomColorsGuaranteeWcagAA() {
        val extremes = listOf(
            0xFFFFFFFFL, // pure white
            0xFF000000L, // pure black
            0xFFFFFF00L, // bright yellow
            0xFF00FF00L, // neon green
            0xFF0000FFL, // pure blue
            0xFFFF00FFL, // magenta
            0xFF808080L, // mid grey
            0xFF107C10L, // xbox green
            0xFFFF3300L, // bright red-orange
        )
        for (argb in extremes) {
            for (brightness in listOf(Brightness.DARK, Brightness.LIGHT)) {
                val solid = Look(style = LookStyle.SOLID, brightness = brightness, solidTone = SolidTone.CUSTOM, customSolidArgb = argb)
                assertWcagAA("solidCustom/#${argb.toString(16)}/$brightness", solid, brightness == Brightness.DARK, InputMode.TOUCH)

                val dyn = Look(style = LookStyle.DYNAMIC, brightness = brightness, dynamicSource = DynamicSource.CUSTOM, customAccentArgb = argb)
                assertWcagAA("dynCustom/#${argb.toString(16)}/$brightness", dyn, brightness == Brightness.DARK, InputMode.TOUCH)
            }
        }
    }
}
