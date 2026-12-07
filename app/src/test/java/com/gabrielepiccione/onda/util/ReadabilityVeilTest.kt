// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadabilityVeilTest {
    @Test
    fun `ricerca con testo chiaro - sfondo chiaro vela di più`() {
        val bright = ReadabilityVeil.searchAlpha(0.9f, darkVeil = true)
        val dark = ReadabilityVeil.searchAlpha(0.1f, darkVeil = true)
        assertTrue(bright > dark)
        assertEquals(ReadabilityVeil.SEARCH_MAX, ReadabilityVeil.searchAlpha(1f, darkVeil = true), 0.001f)
        assertEquals(ReadabilityVeil.SEARCH_MIN, ReadabilityVeil.searchAlpha(0f, darkVeil = true), 0.001f)
    }

    @Test
    fun `ricerca con testo scuro - è lo sfondo scuro a velare di più`() {
        assertTrue(ReadabilityVeil.searchAlpha(0.1f, darkVeil = false) > ReadabilityVeil.searchAlpha(0.9f, darkVeil = false))
    }

    @Test
    fun `senza luminosità si usa il valore fisso`() {
        assertEquals(ReadabilityVeil.SEARCH_UNKNOWN, ReadabilityVeil.searchAlpha(null, darkVeil = true), 0f)
        assertEquals(0.2f, ReadabilityVeil.homeAlpha(0.2f, null, darkVeil = true), 0f)
    }

    @Test
    fun `la home non tocca il velo scelto quando il contrasto basta`() {
        assertEquals(0f, ReadabilityVeil.homeAlpha(0f, 0.3f, darkVeil = true), 0f)
        assertEquals(0.5f, ReadabilityVeil.homeAlpha(0.5f, 1f, darkVeil = true), 0f)
    }

    @Test
    fun `la home aggiunge velo su uno sfondo bianco con testo chiaro`() {
        assertEquals(ReadabilityVeil.HOME_AUTO_MAX, ReadabilityVeil.homeAlpha(0f, 1f, darkVeil = true), 0.001f)
        assertTrue(ReadabilityVeil.homeAlpha(0f, 0.8f, darkVeil = true) in 0.01f..ReadabilityVeil.HOME_AUTO_MAX)
    }

    @Test
    fun `ombra automatica solo quando lo sfondo somiglia al testo`() {
        assertTrue(ReadabilityVeil.needsShadow(0.9f, darkVeil = true))
        assertTrue(!ReadabilityVeil.needsShadow(0.2f, darkVeil = true))
        assertTrue(ReadabilityVeil.needsShadow(0.1f, darkVeil = false))
        assertTrue(!ReadabilityVeil.needsShadow(null, darkVeil = true))
    }
}
