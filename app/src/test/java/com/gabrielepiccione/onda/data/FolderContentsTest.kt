// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderContentsTest {
    private val base = Settings(
        favorites = listOf("a", "b", FOLDER_PREFIX + "f"),
        folders = mapOf("f" to Folder("f", "Lavoro", listOf("x")), "g" to Folder("g", "Svago", listOf("c"))),
    )

    @Test
    fun addAppsMovesThemIntoTheFolder() {
        val s = FolderContents.addApps(base, "f", listOf("a", "c", "a"))
        assertEquals(listOf("x", "a", "c"), s.folders.getValue("f").apps)
        // «c» lascia l'altra cartella, «a» lascia i preferiti
        assertTrue(s.folders.getValue("g").apps.isEmpty())
        assertFalse("a" in s.favorites)
        // Già dentro o cartella inesistente: nulla cambia
        assertEquals(base, FolderContents.addApps(base, "f", listOf("x")))
        assertEquals(base, FolderContents.addApps(base, "zzz", listOf("a")))
    }

    @Test
    fun removeAnAppPutsItBackOnTheHome() {
        val s = FolderContents.remove(base, "f", "x")
        assertTrue(s.folders.getValue("f").apps.isEmpty())
        assertTrue("x" in s.favorites)
    }

    private val shortcut = PinnedShortcut("com.app", "nuovo", 0L, "Nuovo messaggio")

    @Test
    fun shortcutsLiveInTheFolderButNotAmongFavorites() {
        val s = FolderContents.addShortcut(base, "f", shortcut)
        val entry = SHORTCUT_PREFIX + shortcut.key
        assertEquals(listOf("x", entry), s.folders.getValue("f").apps)
        assertFalse(entry in s.favorites)
        assertEquals(listOf(shortcut), s.pinnedShortcuts)
        assertTrue(FolderContents.isShortcut(entry))
        // Due volte la stessa: nessun doppione
        assertEquals(s, FolderContents.addShortcut(s, "f", shortcut))
        // Togliendola dalla cartella sparisce anche dall'elenco delle scorciatoie fissate
        val removed = FolderContents.remove(s, "f", entry)
        assertEquals(listOf("x"), removed.folders.getValue("f").apps)
        assertTrue(removed.pinnedShortcuts.isEmpty())
        assertFalse(entry in removed.favorites)
    }

    @Test
    fun aShortcutStillOnTheHomeIsKept() {
        val onHome = PinnedShortcuts.add(base, shortcut)
        val both = FolderContents.addShortcut(onHome, "f", shortcut)
        val removed = FolderContents.remove(both, "f", SHORTCUT_PREFIX + shortcut.key)
        assertEquals(listOf(shortcut), removed.pinnedShortcuts)
    }

    @Test
    fun candidatesSkipWhatIsAlreadyInside() {
        assertEquals(listOf("a", "b"), FolderContents.candidates(listOf("a", "x", "b"), base.folders.getValue("f")))
    }

    @Test
    fun carouselLongPressWaitsLonger() {
        assertEquals(1_000L, WidgetGestures.longPressMs(500L, inCarousel = true))
        assertEquals(500L, WidgetGestures.longPressMs(500L, inCarousel = false))
    }
}
