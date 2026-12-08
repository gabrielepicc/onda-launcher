// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.screens

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.gabrielepiccione.onda.ui.components.ClockHeader
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** La riga della data sotto l'orologio non si taglia: in una colonna stretta va a capo intera, senza «·» davanti. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "it-w393dp-h852dp-xxhdpi", application = Application::class)
class ClockScreensTest(private val variant: ScreenshotKit.Variant) {
    @get:Rule val rule = createComposeRule()

    @Test
    fun dataStretta() = ScreenshotKit.shoot(rule, "orologio_data_stretta", variant) {
        Column {
            listOf(393, 220, 150).forEach { w ->
                ClockHeader(event = null, onTime = {}, onDate = {}, onEvent = {}, scale = 0.5f, temperature = 21, modifier = Modifier.width(w.dp))
            }
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants() = ScreenshotKit.VARIANTS.map { arrayOf<Any>(it) }
    }
}
