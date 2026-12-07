// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

/**
 * Cosa sta in una cartella: app e scorciatoie, senza dipendenze Android (testabile su JVM). Una scorciatoia in una
 * cartella è una [PinnedShortcut] (fissata nel sistema come quelle della home) con la voce [SHORTCUT_PREFIX] + chiave
 * nell'elenco della cartella, ma senza comparire tra i preferiti.
 */
object FolderContents {
    fun isShortcut(entry: String): Boolean = entry.startsWith(SHORTCUT_PREFIX)

    /** Aggiunge le app [keys] in fondo alla cartella; un'app sta in una sola cartella e lascia i preferiti, come «Sposta in cartella». */
    fun addApps(s: Settings, folderId: String, keys: List<String>): Settings {
        val target = s.folders[folderId] ?: return s
        val add = keys.distinct().filterNot { it in target.apps }
        if (add.isEmpty()) return s
        val cleaned = s.folders.mapValues { (id, f) -> if (id == folderId) f else f.copy(apps = f.apps - add.toSet()) }
        return s.copy(
            folders = cleaned + (folderId to target.copy(apps = target.apps + add)),
            favorites = s.favorites - add.toSet(),
        )
    }

    /**
     * Toglie una voce dalla cartella. Un'app torna tra i preferiti (non sparisce dalla home); una scorciatoia sparisce
     * anche dall'elenco delle scorciatoie fissate se non è più usata altrove.
     */
    fun remove(s: Settings, folderId: String, entry: String): Settings {
        val f = s.folders[folderId] ?: return s
        if (entry !in f.apps) return s
        val folders = s.folders + (folderId to f.copy(apps = f.apps - entry))
        if (!isShortcut(entry)) {
            return s.copy(folders = folders, favorites = if (entry in s.favorites) s.favorites else s.favorites + entry)
        }
        val key = entry.removePrefix(SHORTCUT_PREFIX)
        val stillUsed = entry in s.favorites || folders.values.any { entry in it.apps }
        return s.copy(folders = folders, pinnedShortcuts = if (stillUsed) s.pinnedShortcuts else s.pinnedShortcuts.filterNot { it.key == key })
    }

    /** Aggiunge una scorciatoia alla cartella (in fondo), senza metterla tra i preferiti; senza doppioni. */
    fun addShortcut(s: Settings, folderId: String, shortcut: PinnedShortcut): Settings {
        val f = s.folders[folderId] ?: return s
        val entry = SHORTCUT_PREFIX + shortcut.key
        return s.copy(
            pinnedShortcuts = s.pinnedShortcuts.filterNot { it.key == shortcut.key } + shortcut,
            folders = s.folders + (folderId to if (entry in f.apps) f else f.copy(apps = f.apps + entry)),
        )
    }

    /** Le app che si possono ancora aggiungere: non già in questa cartella, non nascoste, in ordine di nome. */
    fun candidates(allKeys: List<String>, folder: Folder): List<String> = allKeys.filterNot { it in folder.apps }
}

/** Gesti dei widget: nei caroselli la pressione lunga aspetta di più, così uno scorrimento lento non apre il menu. */
object WidgetGestures {
    const val CAROUSEL_LONG_PRESS_FACTOR = 2f

    fun longPressMs(baseMs: Long, inCarousel: Boolean): Long =
        if (inCarousel) (baseMs * CAROUSEL_LONG_PRESS_FACTOR).toLong() else baseMs
}
