// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentInstallsSearchTest {
    private data class A(val name: String, val at: Long)

    @Test
    fun newestInstalledFirstWithoutExcluded() {
        val apps = listOf(A("vecchia", 10), A("nuova", 300), A("protetta", 500), A("media", 200), A("senza data", 0))
        val (list, recent) = RecentInstalls.forSearch(apps, emptyList(), 3, { it.name == "protetta" }) { it.at }
        assertTrue(recent)
        assertEquals(listOf("nuova", "media", "vecchia"), list.map { it.name })
    }

    @Test
    fun withoutInstallDatesFallsBackToMostUsed() {
        val apps = listOf(A("a", 0), A("b", 0))
        val (list, recent) = RecentInstalls.forSearch(apps, listOf(A("b", 0), A("a", 0)), 4, { false }) { it.at }
        assertFalse(recent)
        assertEquals(listOf("b", "a"), list.map { it.name })
    }

    @Test
    fun zeroMeansNoList() {
        assertTrue(RecentInstalls.forSearch(listOf(A("a", 5)), emptyList(), 0, { false }) { it.at }.first.isEmpty())
    }
}
