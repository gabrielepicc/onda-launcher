// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetRestoreTest {
    /** Telefono di partenza: widget in home, in una pila, in una cartella, nel pannello e nel popup di un'app, luci. */
    private val backup = Settings(
        widgetIds = listOf(10, 11),
        widgetStacks = listOf(WidgetStack("p", listOf(20, 21))),
        homeLayout = listOf(HomeBlocks.CLOCK, HomeBlocks.widget(10), HomeBlocks.widget(11), HomeBlocks.stack("p")),
        widgetHeights = mapOf(10 to 120),
        folders = mapOf("casa" to Folder(id = "casa", name = "Casa", widgets = listOf(30))),
        appWidgets = mapOf("mail" to 40),
        appPopups = mapOf("meteo" to AppPopup(widgets = listOf(50))),
        homeLightsWidget = 30,
        widgetRules = mapOf(10 to WidgetRule(always = false)),
        widgetSizes = mapOf(WidgetSizing.widgetKey(10) to WidgetSize(widthDp = 200), WidgetSizing.stackKey("p") to WidgetSize(auto = true)),
        widgetProviders = mapOf(
            10 to "com.orologio/.Big", 20 to "com.meteo/.Now", 21 to "com.meteo/.Week",
            30 to "com.casa/.Luci#work", 40 to "com.mail/.Inbox", 50 to "com.meteo/.Now",
        ),
    )

    @Test
    fun `tutti gli id in uso`() {
        assertEquals(setOf(10, 11, 20, 21, 30, 40, 50), WidgetRestore.referencedIds(backup))
    }

    @Test
    fun `al ripristino gli id diventano segnaposto negativi e quelli senza provider spariscono`() {
        val s = WidgetRestore.toPlaceholders(backup)
        val ids = WidgetRestore.referencedIds(s)
        assertTrue(ids.all { it < 0 })
        // 11 non aveva provider: tolto dalla home
        assertEquals(1, s.widgetIds.size)
        assertEquals(6, s.pendingWidgets.size)
        assertTrue(s.widgetProviders.isEmpty())
        assertEquals(s.pendingWidgets.keys, ids)
        assertEquals(listOf(HomeBlocks.CLOCK, HomeBlocks.widget(s.widgetIds[0]), HomeBlocks.stack("p")), s.homeLayout)
        assertEquals("com.casa/.Luci#work", s.pendingWidgets[s.homeLightsWidget])
    }

    @Test
    fun `il ricollegamento sostituisce gli id ovunque`() {
        val mapping = mapOf(10 to 110, 20 to 120, 21 to 121, 30 to 130, 40 to 140, 50 to 150, 11 to 111)
        val s = WidgetRestore.remap(backup, mapping)
        assertEquals(listOf(110, 111), s.widgetIds)
        assertEquals(listOf(120, 121), s.widgetStacks.single().widgets)
        assertEquals(listOf(130), s.folders.getValue("casa").widgets)
        assertEquals(140, s.appWidgets["mail"])
        assertEquals(listOf(150), s.appPopups.getValue("meteo").widgets)
        assertEquals(130, s.homeLightsWidget)
        assertEquals(mapOf(110 to 120), s.widgetHeights)
        assertEquals(setOf(110), s.widgetRules.keys)
        assertEquals(WidgetSize(widthDp = 200), s.widgetSizes[WidgetSizing.widgetKey(110)])
        assertEquals(WidgetSize(auto = true), s.widgetSizes[WidgetSizing.stackKey("p")])
        assertTrue(HomeBlocks.widget(110) in s.homeLayout)
    }

    @Test
    fun `un widget che non si può ricreare sparisce senza lasciare buchi`() {
        val s = WidgetRestore.remap(backup, mapOf(20 to null, 21 to null, 30 to null, 40 to null, 50 to null))
        assertTrue(s.widgetStacks.isEmpty())
        assertTrue(HomeBlocks.stack("p") !in s.homeLayout)
        assertTrue(s.folders.getValue("casa").widgets.isEmpty())
        assertTrue("mail" !in s.appWidgets)
        assertTrue("meteo" !in s.appPopups)
        assertEquals(0, s.homeLightsWidget)
    }

    @Test
    fun `chiave del provider con il profilo di lavoro`() {
        val key = WidgetRestore.providerKey("com.casa/.Luci", work = true)
        assertEquals("com.casa/.Luci", WidgetRestore.component(key))
        assertTrue(WidgetRestore.isWork(key))
    }
}
