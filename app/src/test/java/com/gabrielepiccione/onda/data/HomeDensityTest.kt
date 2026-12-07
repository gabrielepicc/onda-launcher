// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeDensityTest {
    @Test
    fun `le densità vanno dalla più ariosa alla più fitta`() {
        val paddings = HomeDensity.entries.map { it.verticalPaddingDp }
        assertEquals(paddings.sortedDescending(), paddings)
    }

    @Test
    fun `la riga non scende mai sotto i 48 dp`() {
        HomeDensity.entries.forEach { d ->
            // Solo testo, senza icone: circa 30 dp di nome
            assertTrue(d.rowHeightDp(30) >= HomeDensity.MIN_TOUCH_DP)
        }
        assertEquals(50, HomeDensity.COMPACT.rowHeightDp(44))
    }

    @Test
    fun `il predefinito è più fitto dell'aspetto di prima`() {
        assertTrue(Settings().homeDensity.verticalPaddingDp < HomeDensity.SPACIOUS.verticalPaddingDp)
    }
}
