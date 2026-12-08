// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.core.icons

/**
 * Come sistemare un'icona «vecchio stile» (non adattiva) perché abbia la stessa grandezza delle altre.
 * Si guarda la parte non trasparente: se è una tessera piena (quadrato, cerchio, quadrato arrotondato)
 * l'icona ha già un suo sfondo e si allarga fino a riempire lo spazio; se è un logo «libero» si mette su
 * uno sfondo nella forma di sistema, come fanno i launcher moderni. Logica pura, testata su JVM.
 */
object LegacyIconFit {
    /** Alfa minimo perché un pixel conti come disegnato. */
    const val ALPHA_MIN = 40

    /** Pieno minimo della tessera: un cerchio riempie il 78,5% del suo quadrato, si lascia un margine. */
    const val TILE_FILL = 0.74

    /** Quanto può essere «non quadrata» una tessera. */
    const val TILE_ASPECT = 1.15

    /** Lato del logo libero rispetto all'icona intera (come l'area sicura delle icone adattive). */
    const val LOGO_SCALE = 0.62f

    enum class Kind { EMPTY, TILE, LOGO }

    data class Fit(val kind: Kind, val left: Int, val top: Int, val right: Int, val bottom: Int)

    /** [argb] è l'icona disegnata in un quadrato [width]×[height]; restituisce il riquadro del disegno e il tipo. */
    fun analyze(argb: IntArray, width: Int, height: Int): Fit {
        var l = width
        var t = height
        var r = -1
        var b = -1
        for (y in 0 until height) for (x in 0 until width) {
            if ((argb[y * width + x] ushr 24) >= ALPHA_MIN) {
                if (x < l) l = x
                if (x > r) r = x
                if (y < t) t = y
                if (y > b) b = y
            }
        }
        if (r < 0) return Fit(Kind.EMPTY, 0, 0, width, height)
        val w = r - l + 1
        val h = b - t + 1
        var opaque = 0
        for (y in t..b) for (x in l..r) if ((argb[y * width + x] ushr 24) >= ALPHA_MIN) opaque++
        val fill = opaque.toDouble() / (w * h)
        val aspect = maxOf(w, h).toDouble() / minOf(w, h)
        val kind = if (fill >= TILE_FILL && aspect <= TILE_ASPECT) Kind.TILE else Kind.LOGO
        return Fit(kind, l, t, r + 1, b + 1)
    }
}
