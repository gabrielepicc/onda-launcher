// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId

class BirthdaysTest {
    @Test
    fun `legge i formati dei contatti`() {
        assertEquals(MonthDay.of(5, 17) to 1990, Birthdays.parse("1990-05-17"))
        assertEquals(MonthDay.of(5, 17) to null, Birthdays.parse("--05-17"))
        assertEquals(MonthDay.of(5, 17) to 1990, Birthdays.parse("19900517"))
        assertEquals(MonthDay.of(5, 17) to 1990, Birthdays.parse("1990-05-17T00:00:00Z"))
        // Anno finto delle rubriche: solo giorno e mese
        assertEquals(MonthDay.of(5, 17) to null, Birthdays.parse("1604-05-17"))
        assertNull(Birthdays.parse("17/05/1990"))
        assertNull(Birthdays.parse("1990-13-40"))
        assertNull(Birthdays.parse(""))
    }

    @Test
    fun `compleanni nei prossimi giorni, anche a cavallo dell'anno`() {
        val luca = Birthday(1, "Luca", MonthDay.of(1, 2), 1990)
        val anna = Birthday(2, "Anna", MonthDay.of(12, 31))
        val marta = Birthday(3, "Marta", MonthDay.of(6, 1))
        val list = Birthdays.between(listOf(luca, anna, marta), LocalDate.of(2026, 12, 30), 7)
        assertEquals(listOf("Anna", "Luca"), list.map { it.birthday.name })
        assertEquals(LocalDate.of(2027, 1, 2), list[1].date)
        assertEquals(37, list[1].age)
        assertNull(list[0].age)
    }

    @Test
    fun `29 febbraio negli anni non bisestili cade il 28`() {
        val b = Birthday(1, "Leo", MonthDay.of(2, 29), 2000)
        val list = Birthdays.between(listOf(b), LocalDate.of(2027, 2, 27), 3)
        assertEquals(LocalDate.of(2027, 2, 28), list.single().date)
    }

    @Test
    fun `evento di tutto il giorno riconoscibile`() {
        val zone = ZoneId.of("Europe/Rome")
        val on = BirthdayOn(Birthday(7, "Luca", MonthDay.of(3, 29)), LocalDate.of(2026, 3, 29), null)
        val e = Birthdays.toEvent(on, "Compleanno di Luca", zone)
        assertTrue(e.allDay)
        assertTrue(Birthdays.isBirthday(e))
        // Giorno del cambio d'ora: 23 ore
        assertEquals(23 * 3600_000L, e.end - e.begin)
    }
}
