// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReturnPolicyTest {
    @Test
    fun refreshOnlyWhenOlderThanAMinute() {
        assertTrue(ReturnPolicy.shouldRefresh(0L, 1_000L))
        assertFalse(ReturnPolicy.shouldRefresh(10_000L, 69_999L))
        assertTrue(ReturnPolicy.shouldRefresh(10_000L, 70_000L))
        // Orologio tornato indietro: si aggiorna
        assertTrue(ReturnPolicy.shouldRefresh(10_000L, 5_000L))
    }

    /**
     * Simula la MainActivity: il flag «fermato dall'ultimo resume» è true da onStop a onResume, e la decisione
     * su un MAIN si prende in onNewIntent. Restituisce (tasto Home, ritorno da un'app) per ogni MAIN ricevuto.
     */
    private class Sim {
        var stopped = false
        var homePresses = 0
        var returns = 0
        fun onStop() { stopped = true }
        fun onStart() {}
        fun onResume() { stopped = false }
        fun onNewIntent(action: String?) {
            if (ReturnPolicy.isHomePress(action, stopped)) homePresses++
            if (ReturnPolicy.isReturnFromApp(action, stopped)) returns++
        }
    }

    @Test
    fun swipeUpFromAppIsAReturnNotAHomePress() {
        // singleTask: onStop → onRestart → onStart → onNewIntent(MAIN) → onResume
        val a = Sim()
        a.onResume()
        a.onStop(); a.onStart(); a.onNewIntent(ReturnPolicy.ACTION_MAIN); a.onResume()
        assertEquals(1, a.returns)
        assertEquals(0, a.homePresses)
        // Il flag si azzera al resume: il MAIN successivo a launcher aperto è un vero tasto Home
        a.onNewIntent(ReturnPolicy.ACTION_MAIN)
        assertEquals(1, a.returns)
        assertEquals(1, a.homePresses)
    }

    @Test
    fun swipeBackHasNoMainAndNoEntry() {
        val a = Sim()
        a.onResume()
        a.onStop(); a.onStart(); a.onResume()
        assertEquals(0, a.returns)
        assertEquals(0, a.homePresses)
        // Il ritorno con «indietro» non lascia stati: il MAIN dopo è un tasto Home
        a.onNewIntent(ReturnPolicy.ACTION_MAIN)
        assertEquals(1, a.homePresses)
        assertEquals(0, a.returns)
    }

    @Test
    fun otherIntentsAreNeither() {
        assertFalse(ReturnPolicy.isHomePress("android.intent.action.VIEW", stoppedSinceResume = false))
        assertFalse(ReturnPolicy.isReturnFromApp(null, stoppedSinceResume = true))
    }

    @Test
    fun entryAnimationRules() {
        assertTrue(ReturnPolicy.animateEntry(returnFromApp = true, enabled = true, animationScale = 1f))
        assertFalse(ReturnPolicy.animateEntry(returnFromApp = false, enabled = true, animationScale = 1f))
        assertFalse(ReturnPolicy.animateEntry(returnFromApp = true, enabled = false, animationScale = 1f))
        // «Rimuovi animazioni» di sistema: scala 0
        assertFalse(ReturnPolicy.animateEntry(returnFromApp = true, enabled = true, animationScale = 0f))
    }

    @Test
    fun closeInstantlyOnlyOutOfSight() {
        assertTrue(ReturnPolicy.closeInstantly(visible = false))
        assertFalse(ReturnPolicy.closeInstantly(visible = true))
    }

    @Test
    fun keepsTheLastFiveTimes() {
        val times = (1L..7L).fold(emptyList<Long>()) { acc, t -> ReturnPolicy.addTime(acc, t) }
        assertEquals(listOf(3L, 4L, 5L, 6L, 7L), times)
    }

    @Test
    fun firstSignalStartsTheSpringBeforeTheTimeout() {
        val gate = ReturnPolicy.EntryGate()
        assertEquals(ReturnPolicy.EntrySignal.ENTER_COMPLETE, gate.offer(ReturnPolicy.EntrySignal.ENTER_COMPLETE))
        // Il focus (pochi ms dopo) e il timeout non riavviano nulla
        assertEquals(null, gate.offer(ReturnPolicy.EntrySignal.FOCUS))
        assertEquals(null, gate.offer(ReturnPolicy.EntrySignal.TIMEOUT))
        // Se il focus arriva per primo, vince lui
        assertEquals(ReturnPolicy.EntrySignal.FOCUS, ReturnPolicy.EntryGate().offer(ReturnPolicy.EntrySignal.FOCUS))
    }

    @Test
    fun timeoutIsLongerThanTheObservedSystemDelay() {
        // Misurato su realme GT 8 Pro: enter-complete ~860 ms, focus ~885 ms dall'onNewIntent
        assertTrue(ReturnPolicy.ENTRY_TIMEOUT_MS > 885L)
        assertEquals(1_500L, ReturnPolicy.ENTRY_TIMEOUT_MS)
    }

    @Test
    fun noSignalFallsBackToTheTimeoutOnce() {
        val gate = ReturnPolicy.EntryGate()
        assertEquals(ReturnPolicy.EntrySignal.TIMEOUT, gate.offer(ReturnPolicy.EntrySignal.TIMEOUT))
        // Un segnale arrivato dopo il timeout non riavvia la molla
        assertEquals(null, gate.offer(ReturnPolicy.EntrySignal.ENTER_COMPLETE))
    }

    @Test
    fun fixedDelayDefaultsToTheSystemSignals() {
        assertEquals(0, EntryTiming.DELAY_DEFAULT)
        assertEquals(0, EntryTiming.delay(20))
    }

    @Test
    fun `tasto Home - chiude, poi sale in cima, poi apre la ricerca`() {
        assertEquals(ReturnPolicy.HomePress.CLOSE, ReturnPolicy.homePress(somethingOpen = true, atTop = true, opensSearch = true))
        assertEquals(ReturnPolicy.HomePress.SCROLL_TOP, ReturnPolicy.homePress(somethingOpen = false, atTop = false, opensSearch = true))
        assertEquals(ReturnPolicy.HomePress.SEARCH, ReturnPolicy.homePress(somethingOpen = false, atTop = true, opensSearch = true))
        assertEquals(ReturnPolicy.HomePress.SCROLL_TOP, ReturnPolicy.homePress(somethingOpen = false, atTop = true, opensSearch = false))
        // Home non «fermo» (ritorno da un'app): mai la ricerca
        assertEquals(ReturnPolicy.HomePress.SCROLL_TOP, ReturnPolicy.homePress(somethingOpen = false, atTop = true, opensSearch = true, settled = false))
    }

    @Test
    fun `secondo tocco su Home solo con la home ferma`() {
        // Home davanti da 5 s, Home premuto: con o senza la pausa prima dell'intent
        assertTrue(ReturnPolicy.isSettledHomePress(resumed = false, resumedAt = 1_000, pausedAt = 6_000, now = 6_005))
        assertTrue(ReturnPolicy.isSettledHomePress(resumed = true, resumedAt = 1_000, pausedAt = 500, now = 6_000))
        // Ritorno con i gesti: il sistema riattiva il launcher poco prima di mandare MAIN
        assertFalse(ReturnPolicy.isSettledHomePress(resumed = true, resumedAt = 1_000, pausedAt = 500, now = 1_300))
        assertFalse(ReturnPolicy.isSettledHomePress(resumed = false, resumedAt = 1_000, pausedAt = 1_200, now = 1_205))
        // App aperta dal launcher (pausa vecchia) e ritorno prima dello stop
        assertFalse(ReturnPolicy.isSettledHomePress(resumed = false, resumedAt = 1_000, pausedAt = 6_000, now = 9_000))
        // Mai stato in primo piano
        assertFalse(ReturnPolicy.isSettledHomePress(resumed = false, resumedAt = 0, pausedAt = 0, now = 10))
    }
}
