// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.21" apply false
    id("com.android.library") version "8.7.3" apply false
    id("org.jlleitschuh.gradle.ktlint") version "12.1.2" apply false
    // Screenshot delle schermate nei test JVM (Apache 2.0), senza emulatore
    id("io.github.takahirom.roborazzi") version "1.36.0" apply false
}
