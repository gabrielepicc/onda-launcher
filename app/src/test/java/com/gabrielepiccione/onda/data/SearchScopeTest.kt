// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchScopeTest {
    private val visible = listOf("mail", "mappe")
    private val hidden = listOf("banca")

    @Test
    fun `di default le nascoste si trovano cercandole`() {
        assertEquals(visible + hidden, SearchScope.candidates(visible, hidden, Settings()))
    }

    @Test
    fun `si possono togliere dalla ricerca`() {
        assertEquals(visible, SearchScope.candidates(visible, hidden, Settings(hiddenInSearch = false)))
    }

    @Test
    fun `protette dallo sblocco non compaiono mai nella ricerca`() {
        assertEquals(visible, SearchScope.candidates(visible, hidden, Settings(protectHidden = true)))
    }
}
