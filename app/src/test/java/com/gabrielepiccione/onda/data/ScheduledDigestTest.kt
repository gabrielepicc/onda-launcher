// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ScheduledDigestTest {
    private val zone = ZoneId.of("Europe/Rome")
    private fun at(day: Int, h: Int, m: Int = 0) = ZonedDateTime.of(2026, 12, day, h, m, 0, 0, zone)
    private val three = ScheduledDigest.slots(3)

    @Test
    fun `quali notifiche si trattengono`() {
        val s = Settings(digestApps = setOf("news"), digestIncludeSilent = false)
        assertTrue(ScheduledDigest.shouldHold("news", "onda", ongoing = false, silent = false, settings = s))
        assertFalse(ScheduledDigest.shouldHold("chat", "onda", ongoing = false, silent = false, settings = s))
        assertFalse(ScheduledDigest.shouldHold("news", "onda", ongoing = true, silent = false, settings = s))
        assertFalse(ScheduledDigest.shouldHold("news", "onda", ongoing = false, silent = true, settings = s))
        assertTrue(ScheduledDigest.shouldHold("news", "onda", ongoing = false, silent = true, settings = s.copy(digestIncludeSilent = true)))
        assertFalse(ScheduledDigest.shouldHold("onda", "onda", ongoing = false, silent = false, settings = s.copy(digestApps = setOf("onda"))))
    }

    @Test
    fun `chiamate, sveglie e conversazioni arrivano subito`() {
        val s = Settings(digestApps = setOf("app"))
        assertFalse(ScheduledDigest.shouldHold("app", "onda", false, false, s, category = "call"))
        assertFalse(ScheduledDigest.shouldHold("app", "onda", false, false, s, category = "alarm"))
        assertTrue(ScheduledDigest.shouldHold("app", "onda", false, false, s, category = "promo"))
        assertFalse(ScheduledDigest.shouldHold("app", "onda", false, false, s, conversation = true))
        assertTrue(ScheduledDigest.shouldHold("app", "onda", false, false, s.copy(digestExcludeConversations = false), conversation = true))
        assertEquals("13:00", ScheduledDigest.nextDeliveryLabel(at(8, 9), three))
    }

    @Test
    fun `prossima consegna, anche il giorno dopo`() {
        assertEquals(at(8, 13), ScheduledDigest.nextDelivery(at(8, 9, 30), three))
        assertEquals(at(9, 8), ScheduledDigest.nextDelivery(at(8, 19), three))
        assertEquals(at(9, 8), ScheduledDigest.nextDelivery(at(8, 23, 59), three))
        assertEquals(at(8, 9), ScheduledDigest.nextDelivery(at(8, 7), ScheduledDigest.slots(2)))
    }

    @Test
    fun `consegna dovuta solo dopo un orario e una volta sola`() {
        val now = at(8, 13, 5).toInstant().toEpochMilli()
        val delivered8 = at(8, 8, 1).toInstant().toEpochMilli()
        assertTrue(ScheduledDigest.isDue(3, delivered8, now, zone, three))
        val delivered13 = at(8, 13, 2).toInstant().toEpochMilli()
        assertFalse(ScheduledDigest.isDue(3, delivered13, now, zone, three))
        assertFalse(ScheduledDigest.isDue(0, delivered8, now, zone, three))
        // Prima delle 8: l'ultimo orario è quello di ieri sera
        val early = at(9, 6).toInstant().toEpochMilli()
        assertFalse(ScheduledDigest.isDue(3, at(8, 19, 1).toInstant().toEpochMilli(), early, zone, three))
    }

    @Test
    fun `stessa notifica aggiornata, righe per app`() {
        val a = HeldNotification("k1", "news", "Titolo 1", "", 1)
        val b = HeldNotification("k2", "news", "Titolo 2", "", 3)
        val c = HeldNotification("k1", "news", "Titolo 1 bis", "", 4)
        val d = HeldNotification("k3", "shop", "", "Offerta", 2)
        val held = listOf(a, b, d, c).fold(emptyList<HeldNotification>()) { acc, n -> ScheduledDigest.add(acc, n) }
        assertEquals(listOf("k1", "k2", "k3"), held.map { it.key })
        assertEquals(listOf("News (2): Titolo 1 bis", "Shop: Offerta"), ScheduledDigest.summaryLines(held) { it.replaceFirstChar(Char::uppercase) })
    }
}
