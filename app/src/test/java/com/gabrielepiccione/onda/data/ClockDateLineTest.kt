// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ClockDateLineTest {
    private val dates = listOf(200f, 120f, 60f)

    @Test
    fun everythingOnOneLineWhenItFits() {
        assertEquals(ClockDateLine.Layout(0, listOf(listOf(0, 1, 2))), ClockDateLine.layout(dates, listOf(40f, 30f), 10f, 400f))
    }

    @Test
    fun extrasWrapWholeWithoutLeadingSeparator() {
        // La data lunga sta da sola: batteria e meteo vanno insieme sulla riga sotto
        assertEquals(ClockDateLine.Layout(0, listOf(listOf(0), listOf(1, 2))), ClockDateLine.layout(dates, listOf(40f, 30f), 10f, 220f))
    }

    @Test
    fun shorterDateWhenTheLongOneDoesNotFit() {
        assertEquals(0, ClockDateLine.layout(dates, emptyList(), 10f, 200f).dateVariant)
        assertEquals(1, ClockDateLine.layout(dates, emptyList(), 10f, 150f).dateVariant)
        // Neanche la più corta sta: si usa comunque quella
        assertEquals(2, ClockDateLine.layout(dates, listOf(40f), 10f, 30f).dateVariant)
    }
}
