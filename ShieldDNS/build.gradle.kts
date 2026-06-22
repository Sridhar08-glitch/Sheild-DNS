// Top-level build file. Plugins are declared here with `apply false` and applied
// in the module build scripts. No Google Services / Firebase plugin is present —
// this app ships with zero Google Play dependencies by design.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    // Declared here (with versions) so they're on the classpath once; the app
    // module then applies them versionless. Avoids plugin-resolution clashes.
    alias(libs.plugins.kotlin.parcelize) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.benchmark) apply false
}

tasks.register("clean", Delete::class) {
    delete(rootProject.layout.buildDirectory)
}
