// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.screens

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import com.gabrielepiccione.onda.SearchResults
import com.gabrielepiccione.onda.data.ContactHit
import com.gabrielepiccione.onda.ui.search.SearchPanel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Screenshot della ricerca: app, azioni, contatti e web devono avere le stesse misure. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "it-w393dp-h852dp-xxhdpi", application = Application::class)
class SearchScreensTest(private val variant: ScreenshotKit.Variant) {
    @get:Rule val rule = createComposeRule()

    @Test
    fun risultatiMisti() = ScreenshotKit.shoot(rule, "ricerca_risultati", variant) {
        SearchPanel(
            results = SearchResults(
                query = "sch",
                term = "sch",
                apps = listOf(ScreenshotKit.app("Schede", 0xFFFF7043.toInt()), ScreenshotKit.app("Scholar", 0xFF5C6BC0.toInt())),
                contacts = listOf(ContactHit(1, "k", "Schiavone Marco", null)),
            ),
            suggestions = emptyList(),
            showIcons = true,
            themedIcons = false,
            contactsPermission = true,
            onQueryChange = {},
            onApp = {},
            onAppLongClick = {},
            onContact = {},
            onWebSearch = {},
            onRequestContacts = {},
            onClose = {},
        )
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun variants() = ScreenshotKit.VARIANTS.map { arrayOf<Any>(it) }
    }
}
