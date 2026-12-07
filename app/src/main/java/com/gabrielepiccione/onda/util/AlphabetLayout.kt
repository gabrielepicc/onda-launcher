// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.util

/**
 * Geometria dell'alfabeto: la zona di tocco occupa tutta l'altezza del bordo, mentre la colonna
 * delle lettere è compatta e ancorata in basso. Tutte le misure sono in pixel. Testabile su JVM.
 */
object AlphabetLayout {
    /**
     * Zona invisibile sul lato opposto alle lettere (dp): fissa e stretta, solo il bordo dello schermo, così un tocco
     * sulle icone delle app (che iniziano a [ICON_START_DP] dal bordo) non fa mai partire l'alfabeto.
     * Solo la zona del lato delle lettere è regolabile nelle impostazioni.
     */
    const val OPPOSITE_EDGE_DP = 14
    const val ICON_START_DP = 28

    /** Larghezza della zona di tocco: con le lettere almeno 36 dp; senza, quella chiesta (o 28 dp se non è indicata). */
    fun hotWidthDp(requestedDp: Int, showLetters: Boolean): Int = when {
        showLetters -> maxOf(requestedDp, 36)
        requestedDp > 0 -> requestedDp
        else -> 28
    }

    /** Distanza tra due lettere: quella massima, o meno se non ci stanno tutte. */
    fun step(zoneHeight: Float, count: Int, maxStep: Float): Float =
        if (count <= 0) 0f else minOf(maxStep, zoneHeight / count)

    /**
     * Dove inizia la colonna dentro la zona di tocco. [rest] dice dove riposa: 1 = in basso (predefinito),
     * 0 = in cima, 0,5 = al centro.
     */
    fun top(zoneHeight: Float, count: Int, maxStep: Float, rest: Float = 1f): Float =
        (zoneHeight - step(zoneHeight, count, maxStep) * count).coerceAtLeast(0f) * rest.coerceIn(0f, 1f)

    /**
     * Dove si porta la colonna quando il dito si appoggia ad altezza [touchY]. Sulle lettere resta
     * ferma; più in alto sale fino a mettere la voce [anchorIndex] sotto il dito, così lo scorrimento
     * parte da lì. Non esce mai dalla zona di tocco.
     */
    fun anchoredTop(touchY: Float, zoneHeight: Float, count: Int, maxStep: Float, anchorIndex: Int = 0, restFraction: Float = 1f): Float {
        val rest = top(zoneHeight, count, maxStep, restFraction)
        if (touchY >= rest) return rest
        val step = step(zoneHeight, count, maxStep)
        return (touchY - step * (anchorIndex + 0.5f)).coerceIn(0f, rest)
    }

    /** Lettera sotto il dito con la colonna in [top]: sopra la colonna vale la prima, sotto l'ultima. */
    fun indexAt(
        y: Float,
        zoneHeight: Float,
        count: Int,
        maxStep: Float,
        top: Float = top(zoneHeight, count, maxStep),
    ): Int {
        if (count <= 0) return -1
        val step = step(zoneHeight, count, maxStep)
        if (step <= 0f) return 0
        return ((y - top) / step).toInt().coerceIn(0, count - 1)
    }
}
