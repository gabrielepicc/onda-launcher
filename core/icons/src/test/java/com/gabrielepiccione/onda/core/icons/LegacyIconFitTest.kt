// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.core.icons

import org.junit.Assert.assertEquals
import org.junit.Test

class LegacyIconFitTest {
    private val n = 100
    private fun icon(paint: (Int, Int) -> Boolean) = IntArray(n * n) { i -> if (paint(i % n, i / n)) 0xFF000000.toInt() else 0 }

    @Test
    fun smallSquareWithMarginIsATileToEnlarge() {
        val fit = LegacyIconFit.analyze(icon { x, y -> x in 20..79 && y in 20..79 }, n, n)
        assertEquals(LegacyIconFit.Kind.TILE, fit.kind)
        assertEquals(listOf(20, 20, 80, 80), listOf(fit.left, fit.top, fit.right, fit.bottom))
    }

    @Test
    fun circleIsATile() {
        val fit = LegacyIconFit.analyze(icon { x, y -> (x - 50) * (x - 50) + (y - 50) * (y - 50) <= 40 * 40 }, n, n)
        assertEquals(LegacyIconFit.Kind.TILE, fit.kind)
    }

    @Test
    fun letterOrWideLogoIsALogo() {
        // Una «A» fatta di due aste e una barra: molto vuoto dentro il riquadro
        val letter = icon { x, y -> y in 30..70 && (x in 35..40 || x in 60..65 || (y in 48..52 && x in 35..65)) }
        assertEquals(LegacyIconFit.Kind.LOGO, LegacyIconFit.analyze(letter, n, n).kind)
        val wide = icon { x, y -> x in 5..94 && y in 40..59 }
        assertEquals(LegacyIconFit.Kind.LOGO, LegacyIconFit.analyze(wide, n, n).kind)
    }

    @Test
    fun emptyIcon() {
        assertEquals(LegacyIconFit.Kind.EMPTY, LegacyIconFit.analyze(IntArray(n * n), n, n).kind)
    }
}
