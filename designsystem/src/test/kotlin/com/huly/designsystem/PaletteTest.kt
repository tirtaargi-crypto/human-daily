package com.huly.designsystem

import com.huly.domain.DesignStyle
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

class PaletteTest {
    private fun luminance(c: Long): Double {
        fun channel(shift: Int): Double {
            val v = ((c shr shift) and 0xFF) / 255.0
            return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    private fun contrast(a: Long, b: Long): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun check(label: String, fg: Long, bg: Long, min: Double) {
        val ratio = contrast(fg, bg)
        assertTrue("$label: ${"%.2f".format(ratio)} < $min", ratio >= min)
    }

    @Test fun everyCombinationIsReadable() {
        for (style in DesignStyle.entries) for (dark in listOf(false, true)) {
            val p = paletteFor(style, dark)
            val id = "$style dark=$dark"
            for (bg in listOf(p.background, p.surface, p.elevated, p.pressed)) {
                check("$id primary", p.textPrimary, bg, 4.5)
                check("$id secondary", p.textSecondary, bg, 4.5)
                check("$id outline", p.outline, bg, 3.0)
            }
            for (bg in listOf(p.background, p.surface)) {
                check("$id accent", p.accent, bg, 4.5)
                check("$id success", p.success, bg, 4.5)
                check("$id warning", p.warning, bg, 4.5)
                check("$id error", p.error, bg, 4.5)
            }
            check("$id onAccent", p.onAccent, p.accent, 4.5)
            check("$id accentSoft", p.textPrimary, p.accentSoft, 4.5)
        }
    }
}
