// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

/**
 * Come disporre la riga sotto l'orologio (data, batteria, meteo) nella larghezza disponibile.
 * Si tiene la data più lunga che sta intera su una riga; gli altri elementi la seguono separati da «·»
 * e vanno a capo interi, senza mai iniziare una riga con il separatore. Logica pura, testata su JVM.
 */
object ClockDateLine {
    /** [dateVariant]: quale forma della data usare; [lines]: per ogni riga gli indici degli elementi (0 = data, 1… = gli altri). */
    data class Layout(val dateVariant: Int, val lines: List<List<Int>>)

    /**
     * [dateWidths]: larghezze delle forme della data, dalla più lunga; [extraWidths]: larghezze degli altri elementi;
     * [separator]: larghezza di « · »; [max]: larghezza disponibile.
     */
    fun layout(dateWidths: List<Float>, extraWidths: List<Float>, separator: Float, max: Float): Layout {
        val variant = dateWidths.indexOfFirst { it <= max }.takeIf { it >= 0 } ?: dateWidths.lastIndex
        val widths = listOf(dateWidths[variant]) + extraWidths
        val lines = mutableListOf<MutableList<Int>>()
        var used = 0f
        widths.forEachIndexed { i, w ->
            val current = lines.lastOrNull()
            if (current != null && used + separator + w <= max) {
                current += i
                used += separator + w
            } else {
                lines += mutableListOf(i)
                used = w
            }
        }
        return Layout(variant, lines)
    }
}
