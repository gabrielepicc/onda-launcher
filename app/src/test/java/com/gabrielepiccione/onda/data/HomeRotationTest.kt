// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeRotationTest {
    @Test
    fun `telefono verticale, tablet libero`() {
        assertFalse(HomeRotation.rotates(allowOnPhone = false, smallestWidthDp = 393))
        assertTrue(HomeRotation.rotates(allowOnPhone = true, smallestWidthDp = 393))
        assertTrue(HomeRotation.rotates(allowOnPhone = false, smallestWidthDp = 600))
        assertTrue(HomeRotation.rotates(allowOnPhone = false, smallestWidthDp = 840))
    }
}
