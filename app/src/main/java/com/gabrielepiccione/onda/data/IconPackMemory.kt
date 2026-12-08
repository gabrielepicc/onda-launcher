// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

/**
 * Icone scelte a mano ricordate per ogni icon pack: cambiando pack le scelte di quello vecchio si mettono da parte
 * e, tornando a un pack usato prima, ritornano quelle fatte allora. Logica pura, testabile su JVM.
 */
object IconPackMemory {
    /**
     * Passa a [newPack] ("" = icone di sistema). Le scelte correnti si archiviano sotto il pack di prima; per il nuovo
     * si riprendono quelle archiviate, oppure, la prima volta, solo le immagini scelte a mano (che non dipendono dal pack).
     */
    fun switchPack(s: Settings, newPack: String): Settings {
        if (newPack == s.iconPack) return s
        val archive = s.iconOverridesByPack + (s.iconPack to s.iconOverrides)
        val restored = archive[newPack] ?: s.iconOverrides.filterValues { it.startsWith(ICON_FILE_PREFIX) }
        return s.copy(
            iconPack = newPack,
            iconOverrides = restored,
            // Archivio senza voci vuote e senza il pack in uso (le sue scelte stanno in iconOverrides)
            iconOverridesByPack = (archive - newPack).filterValues { it.isNotEmpty() },
        )
    }
}
