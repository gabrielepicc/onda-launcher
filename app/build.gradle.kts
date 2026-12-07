// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Gabriele Piccione
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jlleitschuh.gradle.ktlint")
    id("io.github.takahirom.roborazzi")
}

android {
    namespace = "com.gabrielepiccione.onda"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gabrielepiccione.onda"
        minSdk = 26
        targetSdk = 35
        versionCode = 10
        versionName = "0.10.0"
    }

    // Chiave di firma fissa per le build di sviluppo/CI, così gli aggiornamenti si installano sopra.
    // NON usarla per pubblicare su store: per F-Droid/Play serve una chiave privata non nel repository.
    signingConfigs {
        create("dev") {
            storeFile = file("onda-dev.keystore")
            storePassword = "onda-dev-pass"
            keyAlias = "onda"
            keyPassword = "onda-dev-pass"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("dev")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Per un'installazione manuale firmiamo la release con la chiave di debug.
            // Sostituisci con una tua signingConfig prima di distribuirla.
            signingConfig = signingConfigs.getByName("dev")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        // Il report viene pubblicato dalla CI; gli errori bloccanti restano tali.
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = true
        disable += setOf("MissingTranslation")
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        // Robolectric legge risorse e temi veri per gli screenshot delle schermate
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    // Glifi per le icone generate (Material Icons, Apache 2.0); R8 rimuove quelli non usati
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.core:core-ktx:1.15.0")
    // Colori della copertina per lo sfondo con la musica (Apache 2.0)
    implementation("androidx.palette:palette-ktx:1.0.0")
    // Forme Material 3 (biscotto, ecc.) dell'orologio: Apache-2.0
    implementation("androidx.graphics:graphics-shapes:1.0.1")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    implementation("androidx.datastore:datastore:1.1.1")
    // Sblocco con impronta/volto/PIN per le app protette (Apache 2.0)
    implementation("androidx.biometric:biometric:1.1.0")
    // biometric porta una Fragment vecchia: serve >= 1.3 per i risultati delle Activity
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    // Backup automatico ogni 24 ore anche a launcher chiuso (Apache 2.0)
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation(project(":core:icons"))

    testImplementation("junit:junit:4.13.2")
    // Screenshot delle schermate su JVM: Robolectric (MIT) + Roborazzi (Apache 2.0), solo nei test
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.36.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.36.0")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
}

// Robolectric scarica Android in esecuzione, un file per test in parallelo (e Maven Central risponde 429):
// lo scarica invece Gradle una volta sola, con la sua cache, e Robolectric lavora offline.
val robolectricAndroid: Configuration by configurations.creating
dependencies {
    // Android 14 per i test (@Config sdk = 34) e Android 15 (compileSdk), che Robolectric carica sempre per le risorse
    robolectricAndroid("org.robolectric:android-all-instrumented:14-robolectric-10818077-i7")
    robolectricAndroid("org.robolectric:android-all-instrumented:15-robolectric-12650502-i7")
}
val robolectricJars = tasks.register<Copy>("robolectricJars") {
    from(robolectricAndroid)
    into(layout.buildDirectory.dir("robolectric-jars"))
}
tasks.withType<Test>().configureEach {
    dependsOn(robolectricJars)
    systemProperty("robolectric.offline", "true")
    systemProperty("robolectric.dependency.dir", layout.buildDirectory.dir("robolectric-jars").get().asFile.absolutePath)
    // Gli screenshot con la grafica nativa chiedono memoria
    maxHeapSize = "2g"
}

ktlint {
    // Segnala lo stile senza bloccare la build: il codice esistente verrà allineato gradualmente.
    ignoreFailures.set(true)
    android.set(true)
}
