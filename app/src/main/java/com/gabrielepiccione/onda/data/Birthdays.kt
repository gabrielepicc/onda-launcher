// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId

/** Compleanno letto da un contatto: giorno e mese, anno se noto. */
data class Birthday(val contactId: Long, val name: String, val day: MonthDay, val year: Int? = null)

/** Un compleanno in una data precisa, con gli anni compiuti se l'anno di nascita è noto. */
data class BirthdayOn(val birthday: Birthday, val date: LocalDate, val age: Int?)

/**
 * Compleanni dei contatti come eventi di tutto il giorno dell'agenda. Logica pura (testabile su JVM):
 * il repository legge le date, qui si interpretano e si mettono nei giorni giusti.
 */
object Birthdays {
    /** Gli eventi dei compleanni hanno l'id negativo: non vengono dal calendario e non si aprono lì. */
    fun eventId(contactId: Long): Long = -(contactId + 1)

    fun isBirthday(e: CalendarEvent): Boolean = e.eventId < 0

    /**
     * Data del campo START_DATE dei contatti: «1990-05-17», «--05-17» (senza anno), «19900517»,
     * anche con l'ora in coda («1990-05-17T00:00:00Z»). Null se non si legge.
     */
    fun parse(text: String?): Pair<MonthDay, Int?>? {
        val raw = text?.trim()?.substringBefore('T')?.takeIf { it.isNotEmpty() } ?: return null
        val noYear = Regex("""^--(\d{2})-?(\d{2})$""").find(raw)
        val withYear = Regex("""^(\d{4})-?(\d{2})-?(\d{2})$""").find(raw)
        return runCatching {
            when {
                noYear != null -> MonthDay.of(noYear.groupValues[1].toInt(), noYear.groupValues[2].toInt()) to null
                withYear != null -> {
                    val year = withYear.groupValues[1].toInt()
                    // Alcune rubriche salvano un anno finto (1604, 0000) per dire «anno sconosciuto»
                    MonthDay.of(withYear.groupValues[2].toInt(), withYear.groupValues[3].toInt()) to year.takeIf { it in MIN_YEAR..9999 }
                }
                else -> null
            }
        }.getOrNull()
    }

    /** Compleanni da [from] per [days] giorni, in ordine di data. Il 29 febbraio, negli anni non bisestili, cade il 28. */
    fun between(list: List<Birthday>, from: LocalDate, days: Int): List<BirthdayOn> {
        if (days <= 0) return emptyList()
        val end = from.plusDays(days.toLong())
        return list.flatMap { b ->
            listOf(from.year, from.year + 1).map { y -> b.day.atYear(y) }
                .filter { !it.isBefore(from) && it.isBefore(end) }
                .map { d -> BirthdayOn(b, d, b.year?.let { d.year - it }?.takeIf { it in 1..MAX_AGE }) }
        }.distinctBy { it.birthday.contactId to it.date }.sortedWith(compareBy({ it.date }, { it.birthday.name }))
    }

    /** Il compleanno come evento di tutto il giorno, a mezzanotte locale (come gli altri eventi di tutto il giorno). */
    fun toEvent(b: BirthdayOn, title: String, zone: ZoneId): CalendarEvent {
        val begin = b.date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = b.date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return CalendarEvent(title = title, begin = begin, allDay = true, eventId = eventId(b.birthday.contactId), end = end)
    }

    private const val MIN_YEAR = 1900
    private const val MAX_AGE = 130
}
