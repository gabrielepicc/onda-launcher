// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.util

/**
 * Velo sopra lo sfondo, regolato su quanto lo sfondo somiglia al testo: con testo chiaro (velo nero) uno sfondo
 * chiaro chiede più velo, uno scuro quasi niente; con testo scuro (velo bianco) l'opposto.
 * [luminance] è la luminosità relativa del colore principale dello sfondo (0 nero, 1 bianco), null se Android non la dà.
 */
object ReadabilityVeil {
    const val SEARCH_MIN = 0.4f
    const val SEARCH_MAX = 0.75f

    /** Velo usato quando la luminosità dello sfondo non si conosce (Android 8.0 o sfondo animato senza colori). */
    const val SEARCH_UNKNOWN = 0.6f

    /** Velo massimo che la home aggiunge da sola sopra quello scelto dall'utente. */
    const val HOME_AUTO_MAX = 0.45f

    /** Sotto questa somiglianza la home non aggiunge velo: il testo si legge già con l'ombra. */
    private const val HOME_THRESHOLD = 0.55f

    /** Quanto lo sfondo somiglia al testo, da 0 (contrasto pieno) a 1 (stesso tono). */
    fun clash(luminance: Float, darkVeil: Boolean): Float {
        val l = luminance.coerceIn(0f, 1f)
        return if (darkVeil) l else 1f - l
    }

    /** Velo del pannello di ricerca. */
    fun searchAlpha(luminance: Float?, darkVeil: Boolean): Float {
        if (luminance == null) return SEARCH_UNKNOWN
        return SEARCH_MIN + (SEARCH_MAX - SEARCH_MIN) * clash(luminance, darkVeil)
    }

    /** Velo della home: quello scelto dall'utente, alzato solo se lo sfondo rende il testo difficile da leggere. */
    fun homeAlpha(userDim: Float, luminance: Float?, darkVeil: Boolean): Float {
        if (luminance == null) return userDim
        val excess = (clash(luminance, darkVeil) - HOME_THRESHOLD) / (1f - HOME_THRESHOLD)
        return maxOf(userDim, excess.coerceIn(0f, 1f) * HOME_AUTO_MAX)
    }

    /** Ombra automatica sotto il testo: serve quando lo sfondo somiglia al testo più della soglia della home. */
    fun needsShadow(luminance: Float?, darkVeil: Boolean): Boolean = luminance != null && clash(luminance, darkVeil) > HOME_THRESHOLD
}
