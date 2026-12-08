// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertEquals
import org.junit.Test

class MultiSelectionTest {
    @Test
    fun stateCountsOnlyVisible() {
        assertEquals(AllState.NONE, MultiSelection.state(setOf("x"), listOf("a", "b")))
        assertEquals(AllState.SOME, MultiSelection.state(setOf("a"), listOf("a", "b")))
        assertEquals(AllState.ALL, MultiSelection.state(setOf("a", "b", "x"), listOf("a", "b")))
        assertEquals(AllState.NONE, MultiSelection.state(emptySet(), emptyList()))
    }

    @Test
    fun toggleAllAddsThenRemovesKeepingHidden() {
        val some = MultiSelection.toggleAll(setOf("a", "x"), listOf("a", "b"))
        assertEquals(setOf("a", "b", "x"), some)
        assertEquals(setOf("x"), MultiSelection.toggleAll(some, listOf("a", "b")))
    }
}
