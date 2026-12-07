// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HideNotificationsTest {
    private val atHome = Automation(id = "casa", name = "Casa", trigger = AutomationTrigger.HOME_ARRIVE)

    private fun env(atHome: Boolean) = EnvSnapshot(
        atHome = atHome, headphones = false, charging = false, devices = emptySet(), minuteOfDay = 600, dayOfWeek = 1,
    )

    @Test
    fun hiddenWhileAtHomeAndBackWhenLeaving() {
        val saved = Settings(automations = listOf(atHome))
        val change = AutomationOverrides.hideNotifications("com.ringapp/com.ringapp.MainActivity", AutomationTrigger.HOME_ARRIVE)
        assertEquals("com.ringapp", change.value)
        assertTrue(change.restore)
        val started = AutomationOverrides.start(saved, atHome, change, now = 1L)
        // Le impostazioni salvate non cambiano; quelle in uso nascondono Ring
        assertTrue(started.hiddenNotificationApps.isEmpty())
        assertTrue(AutomationOverrides.hidesNotifications(AutomationOverrides.effective(started), "com.ringapp"))
        assertFalse(AutomationOverrides.hidesNotifications(AutomationOverrides.effective(started), "com.whatsapp"))
        // Ancora a casa: resta
        assertEquals(1, AutomationOverrides.prune(started, env(atHome = true), 10L).automationOverrides.size)
        // Uscendo di casa la sostituzione cade e le notifiche tornano
        val left = AutomationOverrides.prune(started, env(atHome = false), 10L)
        assertTrue(left.automationOverrides.isEmpty())
        assertFalse(AutomationOverrides.hidesNotifications(AutomationOverrides.effective(left), "com.ringapp"))
    }

    @Test
    fun twoAppsInTheSameAutomationAreSeparateTargets() {
        val saved = Settings(automations = listOf(atHome))
        val a = AutomationOverrides.hideNotifications("com.ringapp", AutomationTrigger.HOME_ARRIVE)
        val b = AutomationOverrides.hideNotifications("com.other", AutomationTrigger.HOME_ARRIVE)
        val s = AutomationOverrides.start(AutomationOverrides.start(saved, atHome, a, 1L), atHome, b, 2L)
        assertEquals(setOf("com.ringapp", "com.other"), AutomationOverrides.effective(s).hiddenNotificationApps)
    }

    @Test
    fun actionPicksAnAppAndIsOnlyForAutomations() {
        assertEquals(ActionArg.APP, Actions.argOf(GestureAction.HIDE_APP_NOTIFICATIONS))
        assertTrue(Actions.isAutomationOnly(GestureAction.HIDE_APP_NOTIFICATIONS))
        val template = Automations.TEMPLATES.single { it.encoded.any { e -> e.startsWith(GestureAction.HIDE_APP_NOTIFICATIONS.name) } }
        assertEquals(AutomationTrigger.HOME_ARRIVE, template.trigger)
        assertEquals(ActionChoice(GestureAction.HIDE_APP_NOTIFICATIONS, RING_PACKAGE), Actions.decode(template.encoded.single()))
    }
}
