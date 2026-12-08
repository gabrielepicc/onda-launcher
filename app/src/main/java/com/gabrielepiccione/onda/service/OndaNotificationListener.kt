// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.service

import com.gabrielepiccione.onda.data.AutomationOverrides
import com.gabrielepiccione.onda.OndaApp
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.app.Notification
import android.app.NotificationManager
import com.gabrielepiccione.onda.data.DigestStore
import com.gabrielepiccione.onda.data.HeldNotification
import com.gabrielepiccione.onda.data.ScheduledDigest
import com.gabrielepiccione.onda.data.NotificationCounter
import com.gabrielepiccione.onda.data.NotificationStore

class OndaNotificationListener : NotificationListenerService() {

    private var reminders: UsageReminderEngine? = null

    override fun onListenerConnected() {
        NotificationStore.listener = this
        NotificationStore.setConnected(true)
        refresh()
        reminders?.stop()
        reminders = UsageReminderEngine(this).also { it.start() }
    }

    override fun onListenerDisconnected() {
        if (NotificationStore.listener === this) NotificationStore.listener = null
        NotificationStore.setConnected(false)
        reminders?.stop()
        reminders = null
    }

    override fun onDestroy() {
        reminders?.stop()
        reminders = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // «Nascondi le notifiche di un'app» (automazioni, es. videocamere a casa): si toglie subito
        if (sbn != null && hidden(sbn.packageName)) {
            runCatching { cancelNotification(sbn.key) }
            return
        }
        // Riepilogo programmato: le notifiche delle app scelte si tengono da parte e arrivano più tardi tutte insieme
        if (sbn != null && holdForDigest(sbn)) return
        sbn?.let { runCatching { NotificationCounter.record(this, it) } }
        refresh()
    }

    private fun holdForDigest(sbn: StatusBarNotification): Boolean {
        val settings = (application as? OndaApp)?.settings?.current ?: return false
        if (settings.digestApps.isEmpty()) return false
        val n = sbn.notification
        // Il riassunto di un gruppo non ha testo proprio: si toglie insieme alle sue notifiche
        val groupSummary = n.flags and Notification.FLAG_GROUP_SUMMARY != 0
        val ongoing = !sbn.isClearable || n.flags and Notification.FLAG_FOREGROUND_SERVICE != 0
        val silent = runCatching {
            val ranking = Ranking()
            currentRanking.getRanking(sbn.key, ranking) && ranking.importance <= NotificationManager.IMPORTANCE_LOW
        }.getOrDefault(false)
        // Conversazione: stile «messaggi» o scorciatoia di conversazione (Android 11+)
        val conversation = n.extras.containsKey(Notification.EXTRA_MESSAGES) || n.shortcutId != null || n.category == Notification.CATEGORY_MESSAGE
        if (!ScheduledDigest.shouldHold(sbn.packageName, packageName, ongoing, silent, settings, n.category, conversation)) return false
        if (!groupSummary) {
            val extras = n.extras
            val item = HeldNotification(
                key = sbn.key,
                packageName = sbn.packageName,
                title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
                text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
                postTime = sbn.postTime,
            )
            if (item.title.isNotBlank() || item.text.isNotBlank()) DigestStore.hold(this, item, n.contentIntent)
        }
        runCatching { cancelNotification(sbn.key) }
        return true
    }

    private fun hidden(packageName: String): Boolean {
        val settings = (application as? OndaApp)?.settings?.current ?: return false
        return AutomationOverrides.hidesNotifications(AutomationOverrides.effective(settings), packageName)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()

    private fun refresh() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        // Quelle già presenti quando parte la regola si tolgono al primo aggiornamento
        active.filter { hidden(it.packageName) }.forEach { runCatching { cancelNotification(it.key) } }
        NotificationStore.publish(this, active, packageName)
    }
}
