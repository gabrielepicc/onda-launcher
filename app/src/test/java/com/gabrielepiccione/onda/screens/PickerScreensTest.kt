// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.screens

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.gabrielepiccione.onda.ui.components.AppMultiPickerContent
import com.gabrielepiccione.onda.ui.settings.ACCENT_EXTRA
import com.gabrielepiccione.onda.ui.settings.ColorSwatches
import com.gabrielepiccione.onda.ui.theme.AccentChoices
import com.gabrielepiccione.onda.ui.theme.LocalAutoAccent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Screenshot del popup che sceglie più app e dei cerchi dei colori con quello automatico. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "it-w393dp-h852dp-xxhdpi", application = Application::class)
class PickerScreensTest(private val variant: ScreenshotKit.Variant) {
    @get:Rule val rule = createComposeRule()

    @Test
    fun sceltaApp() = ScreenshotKit.shoot(rule, "scelta_app", variant) {
        val apps = listOf(
            ScreenshotKit.app("1010!", 0xFFFF7043.toInt()),
            ScreenshotKit.app("Acadèmia", 0xFF212121.toInt()),
            ScreenshotKit.app("AccuBattery", 0xFF26C281.toInt()),
            ScreenshotKit.app("Aeroitalia", 0xFF03A9F4.toInt()),
            ScreenshotKit.app("AliExpress", 0xFFFF5722.toInt()),
            ScreenshotKit.app("Amazon Alexa", 0xFF00B0FF.toInt()),
        )
        AppMultiPickerContent(
            title = "Scegli le app del riepilogo",
            apps = apps,
            themedIcons = false,
            onConfirm = {},
            onDismiss = {},
            initial = setOf(apps[2].key, apps[4].key),
            allowEmpty = true,
        )
    }

    @Test
    fun coloriAccento() = ScreenshotKit.shoot(rule, "colori_accento", variant) {
        Column(Modifier.padding(24.dp)) {
            ColorSwatches(AccentChoices + ACCENT_EXTRA, 0L, auto = LocalAutoAccent.current) {}
            ColorSwatches(AccentChoices + ACCENT_EXTRA, AccentChoices[1], auto = LocalAutoAccent.current) {}
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants() = ScreenshotKit.VARIANTS.map { arrayOf<Any>(it) }
    }
}
