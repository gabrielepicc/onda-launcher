// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

/** Quali app può trovare la ricerca. */
object SearchScope {
    /**
     * Le app nascoste si trovano cercandole solo se l'utente lo vuole ([Settings.hiddenInSearch]) e se non sono
     * protette dallo sblocco: con «Proteggi le app nascoste» la ricerca non deve svelarle.
     */
    fun includesHidden(settings: Settings): Boolean = settings.hiddenInSearch && !settings.protectHidden

    fun <T> candidates(visible: List<T>, hidden: List<T>, settings: Settings): List<T> =
        if (includesHidden(settings)) visible + hidden else visible
}
