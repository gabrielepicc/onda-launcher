// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HonestPaletteTest {
    private val samsungBlue = 0xFF3F6FD8.toInt()
    private val autumnOrange = 0xFFD9782B.toInt()
    private val forestGreen = 0xFF2E6B3A.toInt()
    private val grey = 0xFF808080.toInt()

    @Test
    fun `colore di sistema fisso e sfondo di un altro colore - non onesto`() {
        assertFalse(ThemePalette.isHonest(samsungBlue, listOf(autumnOrange, forestGreen)))
        assertEquals(autumnOrange, ThemePalette.seedFromWallpaper(listOf(autumnOrange, forestGreen)))
    }

    @Test
    fun `colore di sistema preso dallo sfondo - onesto`() {
        // Material You schiarisce o scurisce, ma la tinta resta vicina
        assertTrue(ThemePalette.isHonest(0xFFFFB68A.toInt(), listOf(autumnOrange)))
        // Basta che sia vicino a uno dei colori dominanti, non per forza al primo
        assertTrue(ThemePalette.isHonest(0xFF8ED69A.toInt(), listOf(autumnOrange, forestGreen)))
    }

    @Test
    fun `sfondo grigio o sconosciuto - resta il colore di sistema`() {
        assertTrue(ThemePalette.isHonest(samsungBlue, listOf(grey, 0xFF101010.toInt())))
        assertTrue(ThemePalette.isHonest(samsungBlue, emptyList()))
        assertEquals(grey, ThemePalette.seedFromWallpaper(listOf(grey)))
        assertNull(ThemePalette.seedFromWallpaper(emptyList()))
    }

    @Test
    fun `tinte vicine a cavallo dello zero`() {
        assertTrue(ThemePalette.isHonest(0xFFE0304A.toInt(), listOf(0xFFD9285A.toInt(), 0xFFB0203F.toInt())))
    }
}
