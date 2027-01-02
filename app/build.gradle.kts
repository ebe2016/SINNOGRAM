/*
 * File: app/build.gradle.kts
 * Purpose: Build settings for the SINNO MESSENGER Android app.
 * What it does: Sets the package id, Android versions (min 8.0), version name (A017 … A100, then B01 … B99, C01 …; versionCode = letter index * 999 + number), and signs
 *               every build with the fixed key in app/debug.keystore so new versions install
 *               over old ones without uninstalling. A031: androidx.browser (Google sign-in
 *               Custom Tab), androidx.security-crypto (encrypted sign-in session) and
 *               androidx.core (FileProvider for sharing the backup file). The Supabase
 *               URL and public (anon) key come from gradle.properties into BuildConfig.
 *               A074: FEATURE_URL / FEATURE_TOKEN (Suggest a feature) from the build environment.
 * Created: 2026-12-05
 * Changed: 2026-12-25 (B02): version name B02, versionCode 1001.
 * Changed: 2026-12-25 (B03): version name B03, versionCode 1002.
 * Changed: 2026-12-25 (B04): version name B04, versionCode 1003.
 * Changed: 2026-12-25 (B05): version name B05, versionCode 1004.
 * Changed: 2026-12-26 (B06): version name B06, versionCode 1005.
 * Changed: 2026-12-27 (B07): version name B07, versionCode 1006.
 * Changed: 2026-12-27 (B08): version name B08, versionCode 1007; Credential Manager + Google ID for SIN-A13.
 * Changed: 2026-12-27 (B09): version name B09, versionCode 1008.
 * Changed: 2026-12-28 (B10): version name B10, versionCode 1009.
 * Changed: 2026-12-28 (B11): version name B11, versionCode 1010.
 * Changed: 2026-12-29 (B12): version name B12, versionCode 1011.
 * Changed: 2026-12-29 (B13): version name B13, versionCode 1012.
 * Changed: 2026-12-29 (B14): version name B14, versionCode 1013.
 * Changed: 2026-12-29 (B15): version name B15, versionCode 1014.
 * Changed: 2026-12-29 (B16): version name B16, versionCode 1015.
 * Changed: 2026-12-29 (B17): version name B17, versionCode 1016.
 * Changed: 2026-12-30 (B18): version name B18, versionCode 1017.
 * Changed: 2027-01-02 (B19): version name B19, versionCode 1018.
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
        versionCode = 1018
        versionName = "B19"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"   // only for tools/ui-check.sh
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
        // SIN-A08 (A099): the project sheets link is pasted on the phone, never built in – the app file is public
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
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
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
    // B08 (SIN-A13): Sign in with Google for the owner's approvals (Credential Manager)
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    // Screen walk on GitHub (check-pr.yml); not part of the released app
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
