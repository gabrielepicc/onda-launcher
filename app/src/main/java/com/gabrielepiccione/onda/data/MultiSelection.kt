// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

/** Stato della casella «seleziona tutte» rispetto agli elementi visibili (filtrati dalla ricerca). */
enum class AllState { NONE, SOME, ALL }

/** Selezione multipla con «seleziona tutte» che agisce solo sugli elementi visibili. Logica pura, testata su JVM. */
object MultiSelection {
    fun state(chosen: Set<String>, visible: List<String>): AllState {
        val n = visible.count { it in chosen }
        return when {
            n == 0 -> AllState.NONE
            n == visible.size -> AllState.ALL
            else -> AllState.SOME
        }
    }

    /** Se i visibili sono già tutti scelti li toglie, altrimenti li aggiunge tutti; quelli nascosti restano come sono. */
    fun toggleAll(chosen: Set<String>, visible: List<String>): Set<String> =
        if (state(chosen, visible) == AllState.ALL) chosen - visible.toSet() else chosen + visible
}
