/*
 * File: app/build.gradle.kts
 * Purpose: Build settings for the SINNO MESSENGER Android app.
 * What it does: Sets the package id, Android versions (min 8.0), version name (A017 … A999, then B001 … Z999; versionCode = letter index * 999 + number), and signs
 *               every build with the fixed key in app/debug.keystore so new versions install
 *               over old ones without uninstalling. A031: androidx.browser (Google sign-in
 *               Custom Tab), androidx.security-crypto (encrypted sign-in session) and
 *               androidx.core (FileProvider for sharing the backup file). The Supabase
 *               URL and public (anon) key come from gradle.properties into BuildConfig.
 *               A074: FEATURE_URL / FEATURE_TOKEN (Suggest a feature) from the build environment.
 *               Play Store: release builds (bundleRelease) use the optional upload key from
 *               SINNOGRAM_UPLOAD_* environment variables, else the fixed debug.keystore.
 * Created: 2026-12-05
 */
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "tz.sinnovate.messenger"
    compileSdk = 35

    defaultConfig {
        applicationId = "tz.sinnovate.messenger"
        minSdk = 26
        targetSdk = 34
        versionCode = 98
        versionName = "A098"
        // A031: Supabase project for sign-up. The anon/publishable key is public by design
        // (Row Level Security protects the data); it is kept in gradle.properties.
        buildConfigField("String", "SUPABASE_URL", "\"" + (project.findProperty("sinno.supabaseUrl") ?: "") + "\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"" + (project.findProperty("sinno.supabaseAnonKey") ?: "") + "\"")
        // A074: Suggest a feature receiver (Apps Script web app) – link and secret code come from the GitHub secrets
        // SINNOGRAM_FEATURE_URL / SINNOGRAM_FEATURE_TOKEN (env in build-apk.yml), never from the source. Empty = not set up.
        fun cfg(env: String) = (System.getenv(env) ?: "").replace("\\", "").replace("\"", "").trim()
        buildConfigField("String", "FEATURE_URL", "\"" + cfg("SINNOGRAM_FEATURE_URL") + "\"")
        buildConfigField("String", "FEATURE_TOKEN", "\"" + cfg("SINNOGRAM_FEATURE_TOKEN") + "\"")
        // A087 (LRN-01.09/.11): AI Instruction Register web app – GitHub secrets SINNOGRAM_INSTRUCTION_URL / _TOKEN
        buildConfigField("String", "INSTRUCTION_URL", "\"" + cfg("SINNOGRAM_INSTRUCTION_URL") + "\"")
        buildConfigField("String", "INSTRUCTION_TOKEN", "\"" + cfg("SINNOGRAM_INSTRUCTION_TOKEN") + "\"")
        // IN-002: minutes inbox live sheet – GitHub secrets SINNOGRAM_MINUTES_URL / _TOKEN. Empty = sample only.
        // LiveMinutesSource stays unused while MinutesInboxSources.LIVE_CONNECTION_ENABLED is false.
        buildConfigField("String", "MINUTES_URL", "\"" + cfg("SINNOGRAM_MINUTES_URL") + "\"")
        buildConfigField("String", "MINUTES_TOKEN", "\"" + cfg("SINNOGRAM_MINUTES_TOKEN") + "\"")
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // Play Store: optional upload key for the release App Bundle (bundleRelease), read only from the
        // build environment (GitHub secrets in play-store-aab.yml), never from the source. If it is not
        // set, the release bundle is signed with the same fixed debug.keystore as the direct APK.
        create("playUpload") {
            val ks = System.getenv("SINNOGRAM_UPLOAD_KEYSTORE")?.trim().orEmpty()
            if (ks.isNotEmpty()) {
                storeFile = file(ks)
                storePassword = System.getenv("SINNOGRAM_UPLOAD_STORE_PASSWORD")
                keyAlias = System.getenv("SINNOGRAM_UPLOAD_KEY_ALIAS")
                keyPassword = System.getenv("SINNOGRAM_UPLOAD_KEY_PASSWORD")
            } else {
                storeFile = file("debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }
        getByName("release") {
            isMinifyEnabled = false
            // Direct APK builds use assembleDebug, so this only affects bundleRelease / assembleRelease.
            signingConfig = signingConfigs.getByName("playUpload")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core:1.13.1")
    implementation("androidx.browser:browser:1.8.0")
    implementation("androidx.security:security-crypto:1.0.0")
    // A060: hourly reply review and the daily report (runs late when offline = catches up)
    implementation("androidx.work:work-runtime:2.9.1")
}
