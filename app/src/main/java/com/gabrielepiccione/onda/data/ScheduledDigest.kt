// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** Una notifica trattenuta dal riepilogo: solo il testo che serve a ricordarla, sul telefono. */
@Serializable
data class HeldNotification(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postTime: Long,
)

/**
 * Riepilogo programmato delle notifiche: quelle delle app scelte non suonano subito, si tolgono dalla tendina e
 * arrivano tutte insieme a orari fissi (2 o 3 volte al giorno). Logica pura, testabile su JVM.
 */
object ScheduledDigest {
    /** Notifiche trattenute al massimo: oltre, si tengono le più recenti. */
    const val MAX_HELD = 100

    /** Orari di consegna (minuti dal mezzanotte) per quante volte al giorno. */
    fun slots(timesPerDay: Int): List<Int> = when (timesPerDay) {
        2 -> listOf(9 * 60, 18 * 60)
        else -> listOf(8 * 60, 13 * 60, 19 * 60)
    }

    /** Scelte possibili nelle impostazioni. */
    val TIMES_CHOICES = listOf(2, 3)

    /**
     * Si trattiene se l'app è tra quelle scelte e la notifica non è in corso (musica, navigazione, chiamate) né
     * di Onda stessa. Quelle silenziose si trattengono solo se richiesto: non disturbano comunque.
     */
    fun shouldHold(
        packageName: String,
        ownPackage: String,
        ongoing: Boolean,
        silent: Boolean,
        settings: Settings,
        category: String? = null,
        conversation: Boolean = false,
    ): Boolean =
        packageName != ownPackage &&
            packageName in settings.digestApps &&
            !ongoing &&
            // Chiamate, sveglie, promemoria e timer arrivano sempre subito
            category !in ALWAYS_IMMEDIATE &&
            !(conversation && settings.digestExcludeConversations) &&
            (!silent || settings.digestIncludeSilent)

    /** Categorie di Android (Notification.CATEGORY_*) che non si trattengono mai. */
    val ALWAYS_IMMEDIATE = setOf("call", "alarm", "reminder", "stopwatch", "navigation", "event")

    /** Aggiunge (o aggiorna, a parità di chiave) una notifica trattenuta; la lista resta dalla più recente. */
    fun add(held: List<HeldNotification>, item: HeldNotification): List<HeldNotification> =
        (listOf(item) + held.filterNot { it.key == item.key }).sortedByDescending { it.postTime }.take(MAX_HELD)

    /** Il prossimo orario di consegna dopo [now] (stesso giorno o il giorno dopo). */
    fun nextDelivery(now: ZonedDateTime, slots: List<Int>): ZonedDateTime {
        val today = now.toLocalDate()
        val candidates = (0L..1L).flatMap { d -> slots.sorted().map { today.plusDays(d).atStartOfDay(now.zone).plusMinutes(it.toLong()) } }
        return candidates.first { it.isAfter(now) }
    }

    /** L'ultimo orario di consegna già passato (a [now] o prima). */
    fun lastSlot(now: ZonedDateTime, slots: List<Int>): ZonedDateTime {
        val today = now.toLocalDate()
        val candidates = (-1L..0L).flatMap { d -> slots.sorted().map { today.plusDays(d).atStartOfDay(now.zone).plusMinutes(it.toLong()) } }
        return candidates.last { !it.isAfter(now) }
    }

    /** Testo dell'ora della prossima consegna, «HH:mm». */
    fun nextDeliveryLabel(now: ZonedDateTime, slots: List<Int>): String =
        nextDelivery(now, slots).let { "%02d:%02d".format(it.hour, it.minute) }

    /** È ora di consegnare: c'è qualcosa e l'ultimo orario passato è dopo l'ultima consegna. */
    fun isDue(heldCount: Int, lastDeliveredMs: Long, nowMs: Long, zone: ZoneId, slots: List<Int>): Boolean {
        if (heldCount == 0) return false
        val last = lastSlot(Instant.ofEpochMilli(nowMs).atZone(zone), slots).toInstant().toEpochMilli()
        return lastDeliveredMs < last
    }

    /** Righe della notifica di consegna: per ogni app quante notifiche e l'ultimo titolo, dalle più recenti. */
    fun summaryLines(held: List<HeldNotification>, labelOf: (String) -> String): List<String> =
        held.groupBy { it.packageName }.entries
            .sortedByDescending { e -> e.value.maxOf { it.postTime } }
            .map { (pkg, items) ->
                val latest = items.maxBy { it.postTime }
                val count = if (items.size > 1) " (${items.size})" else ""
                labelOf(pkg) + count + ": " + latest.title.ifBlank { latest.text }
            }
}
