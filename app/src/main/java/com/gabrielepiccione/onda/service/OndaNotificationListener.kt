// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.service

import com.gabrielepiccione.onda.data.AutomationOverrides
import com.gabrielepiccione.onda.OndaApp
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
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
        sbn?.let { runCatching { NotificationCounter.record(this, it) } }
        refresh()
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
