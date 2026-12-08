// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class IconPackMemoryTest {
    private val image = ICON_FILE_PREFIX + "/data/icons/a.png"

    @Test
    fun `tornando a un pack ritornano le scelte fatte allora`() {
        val start = Settings(iconPack = "pack.a", iconOverrides = mapOf("app1" to "pack.a|ic_one", "app2" to image))
        val onB = IconPackMemory.switchPack(start, "pack.b")
        // Nel pack nuovo restano solo le immagini, che non dipendono dal pack
        assertEquals(mapOf("app2" to image), onB.iconOverrides)
        val onBChanged = onB.copy(iconOverrides = onB.iconOverrides + ("app3" to "pack.b|ic_three"))
        val backToA = IconPackMemory.switchPack(onBChanged, "pack.a")
        assertEquals(start.iconOverrides, backToA.iconOverrides)
        // E le scelte di B sono rimaste da parte
        assertEquals(onBChanged.iconOverrides, backToA.iconOverridesByPack["pack.b"])
        assertTrue("pack.a" !in backToA.iconOverridesByPack)
    }

    @Test
    fun `stesso pack - niente cambia`() {
        val s = Settings(iconPack = "pack.a", iconOverrides = mapOf("app1" to "pack.a|ic_one"))
        assertSame(s, IconPackMemory.switchPack(s, "pack.a"))
    }

    @Test
    fun `icone di sistema contano come un pack`() {
        val s = Settings(iconPack = "", iconOverrides = mapOf("app1" to "pack.x|ic"))
        val back = IconPackMemory.switchPack(IconPackMemory.switchPack(s, "pack.a"), "")
        assertEquals(s.iconOverrides, back.iconOverrides)
    }
}
