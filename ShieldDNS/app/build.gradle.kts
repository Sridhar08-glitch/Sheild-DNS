import java.util.Properties
import java.io.FileInputStream
import java.io.ByteArrayOutputStream
import java.net.URL
import java.net.HttpURLConnection
import java.util.zip.GZIPOutputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    // parcelize + serialization are put on the classpath (with a version) by the
    // root project's `apply false` declarations, so here they are applied WITHOUT
    // a version to avoid the "already on the classpath / needs a version" clash.
    kotlin("plugin.parcelize")
    kotlin("plugin.serialization")
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// --- Release signing -------------------------------------------------------
// The keystore is loaded from keystore.properties (gitignored). If the file is
// absent (e.g. on a clean checkout or CI without secrets) the release build
// falls back to the debug signing config so the build still completes — see
// SIGNING.md for how to create the real keystore.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        load(FileInputStream(keystorePropertiesFile))
    }
}
val hasReleaseKeystore = keystorePropertiesFile.exists() &&
    keystoreProperties.getProperty("storeFile")?.let { rootProject.file(it).exists() } == true

android {
    namespace = "com.sridhar.shielddns"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sridhar.shielddns"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        // AndroidBenchmarkRunner extends AndroidJUnitRunner, so it runs both the
        // normal instrumented tests and the Jetpack Microbenchmark tests.
        testInstrumentationRunner = "androidx.benchmark.junit4.AndroidBenchmarkRunner"
        vectorDrawables { useSupportLibrary = true }

        // Build date is embedded so the About screen can show it without any
        // network call.
        buildConfigField("long", "BUILD_TIMESTAMP", "${System.currentTimeMillis()}L")
        buildConfigField("String", "GITHUB_URL", "\"https://github.com/sridharansridhar22/shielddns\"")

        // Pre-resolved DoH/DoT bootstrap IPs. These are baked in so the VPN can
        // reach its resolver BEFORE the tunnel is established (avoids a chicken-
        // and-egg DNS loop). Each provider exposes primary + backup IPs.
        buildConfigField("String", "DOH_CLOUDFLARE_HOST", "\"cloudflare-dns.com\"")
        buildConfigField("String", "DOH_CLOUDFLARE_URL", "\"https://cloudflare-dns.com/dns-query\"")
        buildConfigField("String", "DOH_CLOUDFLARE_IPS", "\"104.16.249.249,104.16.248.249,1.1.1.1,1.0.0.1\"")

        buildConfigField("String", "DOH_CLOUDFLARE_FAMILY_HOST", "\"family.cloudflare-dns.com\"")
        buildConfigField("String", "DOH_CLOUDFLARE_FAMILY_URL", "\"https://family.cloudflare-dns.com/dns-query\"")
        buildConfigField("String", "DOH_CLOUDFLARE_FAMILY_IPS", "\"104.16.248.249,104.16.249.249,1.1.1.3,1.0.0.3\"")

        buildConfigField("String", "DOH_QUAD9_HOST", "\"dns.quad9.net\"")
        buildConfigField("String", "DOH_QUAD9_URL", "\"https://dns.quad9.net/dns-query\"")
        buildConfigField("String", "DOH_QUAD9_IPS", "\"9.9.9.9,149.112.112.112\"")

        buildConfigField("String", "DOH_ADGUARD_HOST", "\"dns.adguard.com\"")
        buildConfigField("String", "DOH_ADGUARD_URL", "\"https://dns.adguard.com/dns-query\"")
        buildConfigField("String", "DOH_ADGUARD_IPS", "\"94.140.14.14,94.140.15.15\"")

        buildConfigField("String", "DOH_MULLVAD_HOST", "\"base.dns.mullvad.net\"")
        buildConfigField("String", "DOH_MULLVAD_URL", "\"https://base.dns.mullvad.net/dns-query\"")
        buildConfigField("String", "DOH_MULLVAD_IPS", "\"194.242.2.2,193.19.108.2\"")

        buildConfigField("String", "DOH_GOOGLE_HOST", "\"dns.google\"")
        buildConfigField("String", "DOH_GOOGLE_URL", "\"https://dns.google/dns-query\"")
        buildConfigField("String", "DOH_GOOGLE_IPS", "\"8.8.8.8,8.8.4.4\"")

        buildConfigField("String", "DOT_QUAD9_HOST", "\"dns.quad9.net\"")
        buildConfigField("String", "DOT_QUAD9_IPS", "\"9.9.9.9,149.112.112.112\"")
    }

    signingConfigs {
        create("release") {
            if (hasReleaseKeystore) {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = true
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isMinifyEnabled = false
            isShrinkResources = false
            buildConfigField("boolean", "CERT_PINNING_ENABLED", "false")
            buildConfigField("boolean", "LOGGING_ENABLED", "true")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            buildConfigField("boolean", "CERT_PINNING_ENABLED", "true")
            buildConfigField("boolean", "LOGGING_ENABLED", "false")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = false
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs = freeCompilerArgs + listOf(
            "-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi",
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi"
        )
    }

    buildFeatures {
        compose = true
        buildConfig = true
        aidl = true
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/LICENSE*",
                "/META-INF/DEPENDENCIES",
                "/META-INF/*.kotlin_module"
            )
        }
        // Blocklist assets are already compressed; don't double-compress.
        jniLibs { useLegacyPackaging = false }
    }

    androidResources {
        @Suppress("UnstableApiUsage")
        // "gz" assets are already compressed; double-compression corrupts them.
        noCompress += listOf("bin", "dat", "gz")
    }

    testOptions {
        unitTests {
            isReturnDefaultValues = true
            isIncludeAndroidResources = true
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = true
        warningsAsErrors = false
    }
}

// ---------------------------------------------------------------------------
// Blocklist asset download task.
//
// Run manually:  ./gradlew downloadBlocklistAssets
// It is NOT wired into assemble intentionally — the files are large and only
// need refreshing periodically. Commit the downloaded files to git so offline
// builds work without re-downloading.
//
// Wire into CI builds with:  preBuild.dependsOn("downloadBlocklistAssets")
// ---------------------------------------------------------------------------
tasks.register("downloadBlocklistAssets") {
    group = "shielddns"
    description = "Downloads blocklist assets into assets/blocklists/ (gzip-compressed)."
    doLast {
        val assets = listOf(
            "oisd_small.txt.gz"    to "https://small.oisd.nl/domainswild2",
            "adguard_popup.txt.gz" to "https://filters.adtidy.org/extension/ublock/filters/19.txt",
            "hagezi_tif.txt.gz"    to "https://raw.githubusercontent.com/hagezi/dns-blocklists/main/hosts/tif.txt",
        )
        val assetsDir = file("src/main/assets/blocklists")
        assetsDir.mkdirs()
        assets.forEach { (name, url) ->
            val outFile = File(assetsDir, name)
            println("Downloading $name from $url…")
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "ShieldDNS-Build/1.0")
                conn.connectTimeout = 30_000
                conn.readTimeout   = 120_000
                conn.connect()
                if (conn.responseCode !in 200..299) {
                    println("  WARN: HTTP ${conn.responseCode} — skipping $name")
                    return@forEach
                }
                val raw = conn.inputStream.readBytes()
                conn.disconnect()
                // Wrap in gzip if the response wasn't already compressed.
                val isGzip = raw.size >= 2 && raw[0] == 0x1f.toByte() && raw[1] == 0x8b.toByte()
                val data = if (isGzip) raw else {
                    val baos = ByteArrayOutputStream()
                    GZIPOutputStream(baos).use { it.write(raw) }
                    baos.toByteArray()
                }
                outFile.writeBytes(data)
                println("  OK: ${data.size} bytes → $name")
            } catch (e: Exception) {
                println("  ERROR: ${e.message}")
            }
        }
    }
}

dependencies {
    // --- AndroidX core ---
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.startup)

    // --- DataStore + Security ---
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.security.crypto)

    // --- Compose ---
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // --- DI ---
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.hilt.work)
    ksp(libs.hilt.work.compiler)

    // --- Room ---
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // --- WorkManager ---
    implementation(libs.work.runtime.ktx)

    // --- Networking ---
    implementation(libs.okhttp)
    implementation(libs.retrofit)
    implementation(libs.retrofit.scalars)
    debugImplementation(libs.okhttp.logging)

    // --- UI helpers ---
    implementation(libs.coil.compose)
    implementation(libs.lottie.compose)

    // --- Coroutines ---
    implementation(libs.coroutines.core)
    implementation(libs.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    // --- Logging ---
    implementation(libs.timber)
    debugImplementation(libs.leakcanary)

    // --- Unit tests ---
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.room.testing)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.mockwebserver)

    // --- Instrumented tests ---
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.mockk.android)
    androidTestImplementation(libs.turbine)
    androidTestImplementation(libs.coroutines.test)
    androidTestImplementation(libs.work.testing)
    androidTestImplementation(libs.androidx.benchmark.junit4)
}
