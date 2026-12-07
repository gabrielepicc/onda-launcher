// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
package com.gabrielepiccione.onda.data

import androidx.annotation.StringRes
import com.gabrielepiccione.onda.R
import kotlin.math.max

/**
 * Quanto sono fitte le righe dei preferiti in home: margine sopra e sotto la riga e spazio tra icona e nome.
 * "Normale" è più fitta dell'aspetto di prima (che ora si chiama "Ariosa"): più app in vista senza scorrere.
 */
enum class HomeDensity(@StringRes val labelRes: Int, val verticalPaddingDp: Int, val iconGapDp: Int) {
    SPACIOUS(R.string.home_density_spacious, 10, 18),
    NORMAL(R.string.home_density_normal, 6, 16),
    COMPACT(R.string.home_density_compact, 3, 14),
    ;

    /** Altezza della riga con un contenuto alto [contentDp]: mai sotto il bersaglio di tocco minimo. */
    fun rowHeightDp(contentDp: Int): Int = max(contentDp + 2 * verticalPaddingDp, MIN_TOUCH_DP)

    companion object {
        /** Bersaglio di tocco minimo raccomandato da Material. */
        const val MIN_TOUCH_DP = 48
    }
}
