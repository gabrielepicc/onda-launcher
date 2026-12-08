// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import android.app.PendingIntent
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Notifiche trattenute dal riepilogo programmato, salvate in un file privato dell'app (restano sul telefono).
 * Le azioni originali (PendingIntent) non si possono salvare: si tengono in memoria finché il processo vive,
 * altrimenti il tocco apre l'app.
 */
object DigestStore {
    @Serializable
    private data class Saved(val held: List<HeldNotification> = emptyList(), val lastDelivered: Long = 0L)

    private val json = Json { ignoreUnknownKeys = true }
    private val _held = MutableStateFlow<List<HeldNotification>>(emptyList())
    val held: StateFlow<List<HeldNotification>> = _held.asStateFlow()

    var lastDelivered: Long = 0L
        private set

    private val intents = mutableMapOf<String, PendingIntent>()
    private var loaded = false

    private fun file(context: Context) = File(context.filesDir, "digest.json")

    @Synchronized
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val saved = runCatching { json.decodeFromString<Saved>(file(context).readText()) }.getOrNull() ?: return
        _held.value = saved.held
        lastDelivered = saved.lastDelivered
    }

    @Synchronized
    private fun save(context: Context) {
        runCatching { file(context).writeText(json.encodeToString(Saved.serializer(), Saved(_held.value, lastDelivered))) }
    }

    @Synchronized
    fun hold(context: Context, item: HeldNotification, intent: PendingIntent?) {
        load(context)
        _held.value = ScheduledDigest.add(_held.value, item)
        if (intent != null) intents[item.key] = intent
        save(context)
    }

    @Synchronized
    fun markDelivered(context: Context, now: Long) {
        load(context)
        lastDelivered = now
        save(context)
    }

    /** Toglie una notifica (aperta o scartata). */
    @Synchronized
    fun remove(context: Context, key: String) {
        load(context)
        _held.value = _held.value.filterNot { it.key == key }
        intents.remove(key)
        save(context)
    }

    /** «Svuota»: si riparte da zero. */
    @Synchronized
    fun clear(context: Context) {
        load(context)
        _held.value = emptyList()
        intents.clear()
        save(context)
    }

    fun intentOf(key: String): PendingIntent? = intents[key]
}
