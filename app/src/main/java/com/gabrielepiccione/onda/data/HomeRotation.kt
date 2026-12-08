// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

/**
 * Orientamento della home. Sui telefoni resta verticale (come nei launcher di sistema): tornando da un'app
 * orizzontale Android a volte lasciava la home in orizzontale a metà, con lo sfondo disegnato solo in parte.
 * Su tablet e pieghevoli aperti (lato corto ≥ 600 dp) ruota sempre; sui telefoni solo se l'utente lo chiede.
 */
object HomeRotation {
    /** Lato corto da cui uno schermo conta come tablet (dp), come nelle risorse di Android. */
    const val TABLET_SMALLEST_DP = 600

    fun rotates(allowOnPhone: Boolean, smallestWidthDp: Int): Boolean =
        allowOnPhone || smallestWidthDp >= TABLET_SMALLEST_DP
}
